package com.geori.application

import com.geori.domain.*
import java.time.Instant
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

enum class SyncStatus { APPLIED, SERVER_WINS, CONFLICT, STALE_EPOCH, CLOCK_SKEW }
class SyncReply(val status:SyncStatus,val epoch:Long,val revision:Long,val progress:WordProgress?)
fun interface ProgressSyncRemote {
    suspend fun send(session:AuthSession,owner:OwnerToken,operation:PendingOperation):AuthResult<SyncReply>
}
enum class SyncStep { IDLE, PROGRESSED, RETRY, NEEDS_AUTH, BLOCKED }
enum class SyncNoticeKind { CONFLICT, RESET, CLOCK }
data class SyncNotice(val id:Long,val owner:OwnerToken,val kind:SyncNoticeKind)
data class SyncObservation(val owner:OwnerToken?=null,val step:SyncStep=SyncStep.IDLE,val verified:Boolean=false)

class ProgressSyncService(
    private val store:StudyUnitOfWork,
    private val sessions:SessionService,
    private val remote:ProgressSyncRemote,
    private val accounts:AccountRemote?=null,
    private val now:()->Instant={Instant.EPOCH}
) {
    private val mutex=Mutex()
    private val mutableStatus=MutableStateFlow(SyncObservation())
    val status=mutableStatus.asStateFlow()
    private val mutableNotice=MutableStateFlow<SyncNotice?>(null)
    val notice=mutableNotice.asStateFlow()
    private var noticeId=0L
    fun dismissNotice(id:Long){mutableNotice.update{if(it?.id==id)null else it}}
    private fun notify(owner:OwnerToken,kind:SyncNoticeKind){
        noticeId=Math.addExact(noticeId,1)
        mutableNotice.value=SyncNotice(noticeId,owner,kind)
    }
    private fun failure(reason:AuthFailure?)=when(reason){
        AuthFailure.NETWORK,AuthFailure.RATE_LIMIT,AuthFailure.SERVER,AuthFailure.STORAGE->SyncStep.RETRY
        AuthFailure.INVALID_CREDENTIAL,AuthFailure.EXPIRED->SyncStep.NEEDS_AUTH
        else->SyncStep.BLOCKED
    }
    private fun ready(op:PendingOperation)=op.dependsOn==null && (op.retryNotBefore==null || op.retryNotBefore<=now())

    suspend fun step():SyncStep {
        val owner=try{store.transact{read().owner}}catch(c:CancellationException){throw c}catch(_:Exception){null}
        val result=runStep();mutableStatus.value=SyncObservation(owner,result);return result
    }
    private suspend fun runStep():SyncStep=mutex.withLock {
        try {
            val before=store.transact{read()}
            if(before.accountAction!=null)return@withLock SyncStep.BLOCKED
            if(before.owner.ownerId=="guest" || before.outbox.isEmpty())return@withLock SyncStep.IDLE
            if(before.outbox.none(::ready))return@withLock if(before.outbox.any{it.retryNotBefore!=null})SyncStep.RETRY else SyncStep.BLOCKED
            val granted=sessions.grant()
            var session=granted.value ?: return@withLock failure(granted.failure)
            if(session.ownerId!=before.owner.ownerId)return@withLock SyncStep.NEEDS_AUTH
            val operation=store.transact {
                val current=read()
                if(current.owner!=before.owner)return@transact null
                val op=current.outbox.firstOrNull(::ready) ?: return@transact null
                // Transport metadata has its own operation/fence identity. It does not invalidate a displayed study command.
                if(!op.inFlight)write(current.copy(outbox=current.outbox.map{if(it.id==op.id)it.copy(inFlight=true)else it}))
                op.copy(inFlight=true)
            } ?: return@withLock SyncStep.IDLE
            var sent=remote.send(session,before.owner,operation)
            if(sent.failure==AuthFailure.INVALID_CREDENTIAL){
                val renewed=sessions.grant(session.accessToken)
                session=renewed.value ?: return@withLock failure(renewed.failure)
                if(session.ownerId!=before.owner.ownerId)return@withLock SyncStep.NEEDS_AUTH
                sent=remote.send(session,before.owner,operation)
            }
            if(sent.failure==AuthFailure.RATE_LIMIT && sent.retryAfterSeconds!=null){
                val until=now().plusSeconds(sent.retryAfterSeconds)
                store.transact {
                    val current=read()
                    if(current.owner==before.owner && current.outbox.any{it.id==operation.id})
                        write(current.copy(outbox=current.outbox.map{if(it.id==operation.id)it.copy(retryNotBefore=until)else it}))
                }
            }
            val reply=sent.value ?: return@withLock failure(sent.failure)
            if(reply.status==SyncStatus.STALE_EPOCH)return@withLock rebase(before.owner,session,reply.epoch)
            if(reply.epoch!=before.owner.progressEpoch)return@withLock SyncStep.BLOCKED
            require(reply.revision>=0 && (reply.progress==null || reply.progress.wordId==operation.wordId))
            if(reply.status!=SyncStatus.CLOCK_SKEW)require(reply.revision>0)
            require(reply.status!=SyncStatus.APPLIED || operation.kind!=OperationKind.UPSERT || reply.progress!=null)
            val accepted=applyReply(before.owner,operation,reply)
            if(accepted!=null){
                if(reply.status==SyncStatus.CLOCK_SKEW)notify(accepted,SyncNoticeKind.CLOCK)
                else if(reply.status==SyncStatus.CONFLICT || (reply.status==SyncStatus.SERVER_WINS && reply.progress!=operation.progress))notify(accepted,SyncNoticeKind.CONFLICT)
            }
            SyncStep.PROGRESSED
        }catch(c:CancellationException){throw c}
        catch(_:Exception){SyncStep.RETRY}
    }

    suspend fun pull():SyncStep {
        val owner=try{store.transact{read().owner}}catch(c:CancellationException){throw c}catch(_:Exception){null}
        var accepted:OwnerToken?=null
        val result=runPull{accepted=it}
        mutableStatus.value=SyncObservation(accepted?:owner,result,accepted!=null)
        return result
    }
    private suspend fun runPull(onConfirmed:(OwnerToken)->Unit):SyncStep=mutex.withLock {
        try {
            val reader=accounts ?: return@withLock SyncStep.IDLE
            val before=store.transact{read()}
            if(before.accountAction!=null)return@withLock SyncStep.BLOCKED
            if(before.owner.ownerId=="guest")return@withLock SyncStep.IDLE
            val granted=sessions.grant()
            val session=granted.value ?: return@withLock failure(granted.failure)
            if(session.ownerId!=before.owner.ownerId)return@withLock SyncStep.NEEDS_AUTH
            val loaded=reader.load(session)
            val snapshot=loaded.value ?: return@withLock failure(loaded.failure)
            if(snapshot.ownerId!=before.owner.ownerId || snapshot.epoch<before.owner.progressEpoch)return@withLock SyncStep.BLOCKED
            val applied=adoptSnapshot(before.owner,snapshot)
            applied?.let(onConfirmed)
            if(applied!=null && applied.progressEpoch!=before.owner.progressEpoch)notify(applied,SyncNoticeKind.RESET)
            SyncStep.IDLE
        }catch(c:CancellationException){throw c}
        catch(_:Exception){SyncStep.RETRY}
    }

    private suspend fun adoptSnapshot(owner:OwnerToken,snapshot:AccountSnapshot):OwnerToken?=store.transact {
        val current=read()
        if(current.owner!=owner)return@transact null
        if(snapshot.epoch>owner.progressEpoch){
            val next=StudyStore(owner=owner.copy(progressEpoch=snapshot.epoch,generation=Math.addExact(owner.generation,1)),
                version=Math.addExact(current.version,1),progress=snapshot.progress,fences=snapshot.revisions.mapValues{RevisionFence(0,it.value)},stamina=current.stamina)
            write(next)
            return@transact next.owner
        }
        val pending=current.outbox.map{it.wordId}.toSet()
        val protected=pending+current.fences.filter{(id,f)->f.serverRevision>(snapshot.revisions[id]?:0)}.keys
        val progress=snapshot.progress.toMutableMap()
        for(id in protected){val local=current.progress[id];if(local==null)progress.remove(id)else progress[id]=local}
        val fences=snapshot.revisions.mapValues{(id,rev)->RevisionFence(current.fences[id]?.localVersion?:0,rev)}.toMutableMap()
        for((id,fence)in current.fences)fences[id]=fence.copy(serverRevision=maxOf(fence.serverRevision,snapshot.revisions[id]?:0))
        val undo=current.undo?.takeUnless{it.wordId !in protected && ((snapshot.revisions[it.wordId]?:0)>(current.fences[it.wordId]?.serverRevision?:0) || progress[it.wordId]!=current.progress[it.wordId])}
        val changed=progress!=current.progress || undo!=current.undo
        val next=current.copy(version=if(changed)Math.addExact(current.version,1)else current.version,progress=progress,fences=fences,undo=undo)
        if(next!=current)write(next)
        current.owner
    }

    private suspend fun rebase(owner:OwnerToken,session:AuthSession,epoch:Long):SyncStep {
        if(epoch<=owner.progressEpoch)return SyncStep.BLOCKED
        val reader=accounts ?: return SyncStep.BLOCKED
        val loaded=reader.load(session)
        val snapshot=loaded.value ?: return failure(loaded.failure)
        if(snapshot.ownerId!=owner.ownerId || snapshot.epoch<epoch)return SyncStep.BLOCKED
        val activated=adoptSnapshot(owner,snapshot)
        activated?.let{notify(it,SyncNoticeKind.RESET)}
        return SyncStep.PROGRESSED
    }

    private suspend fun applyReply(owner:OwnerToken,op:PendingOperation,reply:SyncReply):OwnerToken?=store.transact {
        val current=read()
        if(current.owner!=owner)return@transact null
        if(current.outbox.none{it.id==op.id && it.wordId==op.wordId && it.localVersion==op.localVersion && it.inFlight})return@transact null
        val fence=current.fences[op.wordId] ?: return@transact null
        if(op.localVersion>fence.localVersion)return@transact null
        val base=if(reply.revision>0)AcknowledgementPolicy.apply(current,owner,op.id,op.wordId,op.localVersion,reply.revision)else current
        val discarded=mutableSetOf(op.id)
        val rejectedUndo=mutableListOf<PendingOperation>()
        if(reply.status!=SyncStatus.APPLIED){
            // Rejected writes did not change the server. Do not arm a dependent Undo against its winner.
            do {
                val more=current.outbox.filter{it.id !in discarded && it.wordId==op.wordId && it.kind==OperationKind.UNDO && it.dependsOn in discarded}
                rejectedUndo+=more
                discarded+=more.map{it.id}
            }while(more.isNotEmpty())
        }
        val pending=base.outbox.filterNot{it.id in discarded}.map {
            if(it.dependsOn in discarded)it.copy(dependsOn=null,expectedServerRevision=if(it.kind==OperationKind.UNDO)reply.revision else null)else it
        }
        val coversLatest=fence.localVersion==op.localVersion || rejectedUndo.any{it.localVersion==fence.localVersion}
        val progress=if(coversLatest && reply.revision>=fence.serverRevision){
            if(reply.progress==null)current.progress-op.wordId else current.progress+(op.wordId to reply.progress)
        }else current.progress
        val rejectedLatest=reply.status!=SyncStatus.APPLIED && coversLatest && current.undo?.wordId==op.wordId
        val undo=if(rejectedLatest)null else current.undo
        val businessChanged=progress!=current.progress || undo!=current.undo
        write(current.copy(
            version=if(businessChanged)Math.addExact(current.version,1)else current.version,
            progress=progress,undo=undo,
            fences=current.fences+(op.wordId to fence.copy(serverRevision=maxOf(fence.serverRevision,reply.revision))),
            outbox=pending
        ))
        current.owner
    }
}
