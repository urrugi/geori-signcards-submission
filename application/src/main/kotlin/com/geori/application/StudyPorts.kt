package com.geori.application

import com.geori.domain.*
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.CancellationException

interface ClockPort {
    fun instant(): Instant
    fun zone(): ZoneId
    val changes: Flow<Unit> get() = kotlinx.coroutines.flow.flowOf(Unit)
}
interface IdGeneratorPort { fun next(): String }
data class StudyStore(
    val owner: OwnerToken = OwnerToken("guest"), val version: Long = 0,
    val session: StudySession? = null, val progress: Map<WordId,WordProgress> = emptyMap(),
    val recentCommands: List<String> = emptyList(),
    val fences: Map<WordId,RevisionFence> = emptyMap(), val undo: UndoBusinessSnapshot? = null,
    val outbox: List<PendingOperation> = emptyList(), val accountAction:PendingAccountAction?=null,
    val stamina:DailyStamina=DailyStamina(),val announcedBadgeIds:Set<String> = emptySet(),
    val completedLessonIds:Set<String>? = null
) {
    init {
        require(version >= 0)
        require(accountAction==null || accountAction.ownerId==owner.ownerId)
        require(progress.all { (id,value) -> id == value.wordId })
        require(recentCommands.size <= 64 && recentCommands.distinct().size == recentCommands.size)
        require(outbox.map { it.id }.distinct().size == outbox.size)
    }
}
data class RevisionFence(val localVersion: Long, val serverRevision: Long = 0) {
    init { require(localVersion >= 0 && serverRevision >= 0) }
}
data class UndoBusinessSnapshot(val sessionId: String, val business: StudyBusinessState, val wordId: WordId, val progress: WordProgress?) {
    init { require(sessionId.isNotBlank()); require(progress == null || progress.wordId == wordId) }
}
enum class OperationKind { UPSERT, UNDO }
data class PendingOperation(val id: String, val wordId: WordId, val localVersion: Long,
    val kind: OperationKind, val progress: WordProgress?, val dependsOn: String? = null, val inFlight: Boolean = false,
    val expectedServerRevision: Long? = null, val retryNotBefore:Instant?=null) {
    init {
        require(id.isNotBlank() && localVersion > 0)
        require(progress == null || progress.wordId == wordId)
        require(kind != OperationKind.UPSERT || progress != null)
        require(expectedServerRevision == null || expectedServerRevision >= 0)
        require(dependsOn != id)
    }
}
interface StudyTransaction { suspend fun deleteOwner(ownerId:String):Unit = error("Owner deletion unsupported"); suspend fun archived(ownerId:String):StudyStore? = null; suspend fun read(): StudyStore; suspend fun write(state: StudyStore) }
interface StudyUnitOfWork {
    val changes: Flow<StudyStore>
    suspend fun <T> transact(block: suspend StudyTransaction.() -> T): T
}
enum class StudyFailure { OWNER_CHANGED, STALE_INPUT, NOT_REVEALED, NO_CANDIDATES, REPLACE_REQUIRED, INVALID_PHASE, DUPLICATE, STORAGE, REMOTE_REQUIRED, ACCOUNT_BUSY, NO_STAMINA }
data class StudyOutcome(val state: StudyStore? = null, val failure: StudyFailure? = null,val newBadgeIds:Set<String> = emptySet())
data class StudyInput(val commandId: String, val owner: OwnerToken, val expectedVersion: Long, val sessionId: String? = null, val wordId: WordId? = null) {
    init { require(commandId.isNotBlank()); require(expectedVersion >= 0) }
}
sealed interface StudyAction {
    data class Start(val mode: StudyMode, val category: Category? = null, val replace: Boolean = false,val lessonId:String?=null): StudyAction
    data object Reveal: StudyAction
    data class Rate(val rating: Rating): StudyAction
    data object Continue: StudyAction
    data object Pause: StudyAction
    data object Resume: StudyAction
    data object Undo: StudyAction
    data object Reset: StudyAction
}
interface StudyCommands { suspend fun execute(input: StudyInput, action: StudyAction): StudyOutcome }
fun interface UnlimitedStaminaPort { fun isOwned(): Boolean }

class StudyService(private val store: StudyUnitOfWork, private val catalog: ContentCatalogPort,
                   private val clock: ClockPort, private val ids: IdGeneratorPort,
                   private val unlimitedStamina: UnlimitedStaminaPort = UnlimitedStaminaPort { false }): StudyCommands {
    private class Rejected(val reason: StudyFailure): RuntimeException()
    private fun reject(reason: StudyFailure): Nothing = throw Rejected(reason)
    override suspend fun execute(input: StudyInput, action: StudyAction): StudyOutcome = try {
        store.transact {
            val before = read()
            if (before.owner != input.owner) reject(StudyFailure.OWNER_CHANGED)
            if (input.commandId in before.recentCommands) reject(StudyFailure.DUPLICATE)
            if (before.version != input.expectedVersion) reject(StudyFailure.STALE_INPUT)
            if(before.accountAction!=null)reject(StudyFailure.ACCOUNT_BUSY)
            val instant = clock.instant()
            val date = instant.atZone(clock.zone()).toLocalDate()
            val next = if(action==StudyAction.Reset) {
                if(before.owner.ownerId!="guest")reject(StudyFailure.REMOTE_REQUIRED)
                before.copy(owner=before.owner.copy(progressEpoch=Math.addExact(before.owner.progressEpoch,1),generation=Math.addExact(before.owner.generation,1)),
                    session=null,progress=emptyMap(),fences=emptyMap(),undo=null,outbox=emptyList(),announcedBadgeIds=emptySet())
            } else if (action is StudyAction.Start) {
                val selected = if(action.lessonId!=null) {
                    if(action.mode!=StudyMode.LEARN || action.category!=null)reject(StudyFailure.INVALID_PHASE)
                    val lesson=catalog.lessons().firstOrNull{it.id==action.lessonId} ?: reject(StudyFailure.NO_CANDIDATES)
                    val active=catalog.words().filter{it.active}.map{it.id}.toSet()
                    if(lesson.wordIds.any{it !in active})reject(StudyFailure.NO_CANDIDATES)
                    lesson.wordIds
                }else CandidatePolicy.select(catalog.words(),before.progress,date,action.mode,action.category).selected
                if (selected.isEmpty()) reject(StudyFailure.NO_CANDIDATES)
                if (before.session?.business?.phase != null && before.session.business.phase != StudyPhase.RESULT && !action.replace)
                    reject(StudyFailure.REPLACE_REQUIRED)
                val unlimited = unlimitedStamina.isOwned()
                val stamina = if (unlimited) before.stamina
                    else StaminaPolicy.spend(before.stamina,date) ?: reject(StudyFailure.NO_STAMINA)
                before.copy(session=StudySession(ids.next(),StudyBusinessState(selected,selected,action.mode,action.category,
                    selected.associateWith { before.progress[it]?.stage ?: 0 },lessonId=action.lessonId),
                    spentLastFreeStamina = action.lessonId != null && !unlimited && stamina.remaining == 0),
                    undo=null,stamina=stamina)
            } else {
                val session = before.session ?: reject(StudyFailure.STALE_INPUT)
                if (input.sessionId != session.id) reject(StudyFailure.STALE_INPUT)
                val business = session.business
                if (action in listOf(StudyAction.Reveal,StudyAction.Continue) || action is StudyAction.Rate) {
                    val visible = if (business.phase == StudyPhase.DETAIL) business.detailId else business.queue.firstOrNull()
                    if (visible == null || input.wordId != visible) reject(StudyFailure.STALE_INPUT)
                }
                if (business.paused && action != StudyAction.Resume) reject(StudyFailure.INVALID_PHASE)
                var progress = before.progress
                val updated = when (action) {
                    StudyAction.Reveal -> {
                        if (business.phase != StudyPhase.CARD || business.revealed) reject(StudyFailure.INVALID_PHASE)
                        business.copy(revealed=true)
                    }
                    is StudyAction.Rate -> {
                        if (business.phase != StudyPhase.CARD) reject(StudyFailure.INVALID_PHASE)
                        if (!business.revealed) reject(StudyFailure.NOT_REVEALED)
                        val word = business.queue.first()
                        val schedule = RatingPolicy.schedule(business.stagesAtStart.getValue(word),word in business.hadAgain,action.rating,date)
                        progress = progress + (word to WordProgress(word,schedule.stage,instant,schedule.due,action.rating))
                        val queue = QueuePolicy.rate(business.queue,business.appearances,action.rating)
                        business.copy(queue=queue.remaining,appearances=queue.appearances,latest=business.latest+(word to action.rating),
                            hadAgain=if(action.rating==Rating.AGAIN) business.hadAgain+word else business.hadAgain,
                            phase=if(action.rating==Rating.AGAIN) StudyPhase.DETAIL else if(queue.remaining.isEmpty()) StudyPhase.RESULT else StudyPhase.CARD,
                            revealed=false,detailId=if(action.rating==Rating.AGAIN) word else null)
                    }
                    StudyAction.Continue -> {
                        if (business.phase != StudyPhase.DETAIL) reject(StudyFailure.INVALID_PHASE)
                        business.copy(phase=if(business.queue.isEmpty()) StudyPhase.RESULT else StudyPhase.CARD,detailId=null,revealed=false)
                    }
                    StudyAction.Pause -> business.copy(paused=true)
                    StudyAction.Resume -> business.copy(paused=false)
                    StudyAction.Undo -> {
                        val undo=before.undo ?: reject(StudyFailure.INVALID_PHASE)
                        if (undo.sessionId != session.id) reject(StudyFailure.STALE_INPUT)
                        progress=if(undo.progress==null) progress-undo.wordId else progress+(undo.wordId to undo.progress)
                        undo.business.copy(revealed=true,paused=false)
                    }
                    StudyAction.Reset -> reject(StudyFailure.INVALID_PHASE)
                    is StudyAction.Start -> error("handled above")
                }
                if (action is StudyAction.Rate) {
                    val word=business.queue.first()
                    val fence=before.fences[word] ?: RevisionFence(0)
                    val revision=fence.copy(localVersion=Math.addExact(fence.localVersion,1))
                    val pending=before.outbox.filterNot { it.wordId==word && !it.inFlight }
                    val dependency=pending.lastOrNull { it.wordId==word }?.id
                    val operation=PendingOperation(ids.next(),word,revision.localVersion,OperationKind.UPSERT,progress.getValue(word),dependsOn=dependency)
                    before.copy(session=session.copy(business=updated),progress=progress,
                        fences=before.fences+(word to revision),
                        undo=UndoBusinessSnapshot(session.id,business,word,before.progress[word]),outbox=pending+operation)
                } else if (action == StudyAction.Undo) {
                    val undo=before.undo!!
                    val fence=before.fences.getValue(undo.wordId)
                    val revision=fence.copy(localVersion=Math.addExact(fence.localVersion,1))
                    val pending=before.outbox.filterNot { it.wordId==undo.wordId && !it.inFlight }
                    val dependency=pending.lastOrNull { it.wordId==undo.wordId }?.id
                    val unsentRating=before.outbox.any { it.wordId==undo.wordId && it.localVersion==fence.localVersion && !it.inFlight }
                    // An unsent rating never changed the server. Restore by LWW, never CAS-delete a remote winner.
                    val operation=if(unsentRating && undo.progress==null)null else PendingOperation(ids.next(),undo.wordId,revision.localVersion,
                        if(unsentRating)OperationKind.UPSERT else OperationKind.UNDO,undo.progress,
                        dependsOn=dependency,expectedServerRevision=if(!unsentRating && dependency==null)fence.serverRevision else null)
                    before.copy(session=session.copy(business=updated),progress=progress,undo=null,
                        fences=before.fences+(undo.wordId to revision),outbox=pending+listOfNotNull(operation))
                } else before.copy(session=session.copy(business=updated),progress=progress)
            }
            val reachedResult=before.session?.business?.phase!=StudyPhase.RESULT && next.session?.business?.phase==StudyPhase.RESULT
            val newBadges=if(reachedResult)
                BadgePolicy.evaluate(catalog.words(),catalog.lessons(),next.progress.keys).filter{it.earned}.map{it.id}.toSet()-before.announcedBadgeIds
                else emptySet()
            val completed = before.completedLessonIds ?: LessonCompletionPolicy.completed(before,catalog.lessons())
            val lessonId = next.session?.business?.lessonId
            val newlyCompleted = reachedResult && lessonId != null && lessonId !in completed
            val undoneCompletion = action == StudyAction.Undo && before.session?.recordedLessonCompletion == true
            val completedAfter = when {
                action == StudyAction.Reset -> emptySet()
                newlyCompleted && lessonId != null -> completed + lessonId
                undoneCompletion && lessonId != null -> completed - lessonId
                else -> completed
            }
            val committed = next.copy(
                version=Math.addExact(before.version,1),
                recentCommands=(before.recentCommands+input.commandId).takeLast(64),
                announcedBadgeIds=next.announcedBadgeIds+newBadges,
                completedLessonIds=completedAfter,
                session=when {
                    newlyCompleted -> next.session?.copy(recordedLessonCompletion=true)
                    undoneCompletion -> next.session?.copy(recordedLessonCompletion=false)
                    else -> next.session
                },
            )
            write(committed)
            StudyOutcome(state=committed,newBadgeIds=newBadges)
        }
    } catch (cancel: CancellationException) { throw cancel
    } catch (rejected: Rejected) { StudyOutcome(failure=rejected.reason)
    } catch (_: Exception) { StudyOutcome(failure=StudyFailure.STORAGE) }
}
