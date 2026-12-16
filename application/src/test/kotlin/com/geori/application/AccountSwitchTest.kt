package com.geori.application
import com.geori.domain.*
import com.geori.testing.MemoryStudyStore
import java.time.*
import kotlinx.coroutines.*
import kotlinx.coroutines.test.*
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
class AccountSwitchTest {
 private val time=Instant.parse("2026-10-21T00:00:00Z");private val word=WordId("0");private val p=WordProgress(word,1,time,LocalDate.parse("2026-10-22"),Rating.GOT)
 private class Vault:SessionVault {var value:AuthSession?=null;override suspend fun read()=value;override suspend fun write(session:AuthSession?){value=session}}
 @Test fun failedImportPreservesEntireGuestAndRetryReusesOperationIds()=runTest {
  val initial=StudyStore(progress=mapOf(word to p),stamina=DailyStamina(LocalDate.of(2026,10,21),0),announcedBadgeIds=setOf("words-1"));val db=MemoryStudyStore(initial);val vault=Vault();var failure=true;val ids=mutableListOf<String>()
  val remote=object:AccountRemote{override suspend fun load(session:AuthSession)=AuthResult(AccountSnapshot("account",0,emptyMap(),emptyMap()));override suspend fun merge(session:AuthSession,epoch:Long,progress:Map<WordId,WordProgress>,operations:Map<WordId,String>):AuthResult<AccountSnapshot>{ids+=operations.getValue(word);return if(failure)AuthResult(failure=AuthFailure.NETWORK)else AuthResult(AccountSnapshot("account",0,progress,mapOf(word to 1L)))}}
  val service=AccountSwitchService(db,SessionService(vault,SessionRefreshPort{error("unused")}){time},remote);val session=AuthSession("account","a@x.com","access","refresh",time.plusSeconds(3600))
  assertEquals(AuthFailure.NETWORK,service.activate(session,true).failure);assertEquals(initial,db.changes.value);assertNull(vault.value)
  failure=false;val switched=service.activate(session,true).value!!;assertEquals(initial.stamina,switched.stamina);assertEquals(initial.announcedBadgeIds,switched.announcedBadgeIds);assertEquals(ids[0],ids[1]);assertEquals(p,switched.progress[word]);assertEquals("account",switched.owner.ownerId);assertEquals(1,switched.owner.generation);assertEquals(initial.progress,db.transact{archived("guest")}!!.progress)
 }
 @Test fun accountOnlyDoesNotSendGuestAndRejectsForgedRemoteOwner()=runTest {val db=MemoryStudyStore(StudyStore(progress=mapOf(word to p),announcedBadgeIds=setOf("words-1")));val v=Vault();var owner="forged";val remote=object:AccountRemote{override suspend fun load(session:AuthSession)=AuthResult(AccountSnapshot(owner,0,emptyMap(),emptyMap()));override suspend fun merge(session:AuthSession,epoch:Long,progress:Map<WordId,WordProgress>,operations:Map<WordId,String>):AuthResult<AccountSnapshot> = error("must not upload")};val service=AccountSwitchService(db,SessionService(v,SessionRefreshPort{error("unused")}){time},remote);val session=AuthSession("account","a@x.com","access","refresh",time.plusSeconds(3600));assertEquals(AuthFailure.INVALID_CREDENTIAL,service.activate(session,false).failure);assertEquals("guest",db.changes.value.owner.ownerId);owner="account";val result=service.activate(session,false).value!!;assertTrue(result.progress.isEmpty());assertTrue(result.announcedBadgeIds.isEmpty());assertEquals(mapOf(word to p),db.transact{archived("guest")}!!.progress)}
 @Test fun concurrentLocalChangeCannotBeDiscardedByDelayedRemote()=runTest {val db=MemoryStudyStore();val gate=CompletableDeferred<Unit>();val remote=object:AccountRemote{override suspend fun load(session:AuthSession):AuthResult<AccountSnapshot>{gate.await();return AuthResult(AccountSnapshot("account",0,emptyMap(),emptyMap()))};override suspend fun merge(session:AuthSession,epoch:Long,progress:Map<WordId,WordProgress>,operations:Map<WordId,String>):AuthResult<AccountSnapshot> = error("unused")};val service=AccountSwitchService(db,SessionService(Vault(),SessionRefreshPort{error("unused")}){time},remote);val pending=async{service.activate(AuthSession("account","a@x.com","access","refresh",time.plusSeconds(3600)),false)};runCurrent();db.transact{write(read().copy(version=1,progress=mapOf(word to p)))};gate.complete(Unit);assertEquals(AuthFailure.OWNER_CHANGED,pending.await().failure);assertEquals(p,db.changes.value.progress[word])}
 @Test fun reauthenticationDoesNotResurrectServerUndoTombstone()=runTest {
  val db=MemoryStudyStore(StudyStore(owner=OwnerToken("account"),progress=mapOf(word to p),fences=mapOf(word to RevisionFence(1,2))))
  val remote=object:AccountRemote{override suspend fun load(session:AuthSession)=AuthResult(AccountSnapshot("account",0,emptyMap(),mapOf(word to 3L)));override suspend fun merge(session:AuthSession,epoch:Long,progress:Map<WordId,WordProgress>,operations:Map<WordId,String>):AuthResult<AccountSnapshot> = error("no guest upload")}
  val service=AccountSwitchService(db,SessionService(Vault(),SessionRefreshPort{error("unused")}){time},remote)
  val result=service.activate(AuthSession("account","a@x.com","access","refresh",time.plusSeconds(3600)),false).value!!
  assertTrue(result.progress.isEmpty());assertEquals(3,result.fences.getValue(word).serverRevision)
 }

 @Test fun signingBackInRestoresOnlySameEpochUnsentAccountWorkFromArchive()=runTest {
  for(epoch in listOf(0L,1L)){
   val op=PendingOperation("unsent",word,4,OperationKind.UPSERT,p)
   val db=MemoryStudyStore(StudyStore(owner=OwnerToken("account"),progress=mapOf(word to p),fences=mapOf(word to RevisionFence(4,2)),outbox=listOf(op),announcedBadgeIds=setOf("words-1")))
   db.transact{write(StudyStore(owner=OwnerToken("guest",generation=1),version=3))}
   val remote=object:AccountRemote{override suspend fun load(session:AuthSession)=AuthResult(AccountSnapshot("account",epoch,emptyMap(),emptyMap()));override suspend fun merge(session:AuthSession,epoch:Long,progress:Map<WordId,WordProgress>,operations:Map<WordId,String>):AuthResult<AccountSnapshot> = error("account-only must not import")}
   val service=AccountSwitchService(db,SessionService(Vault(),SessionRefreshPort{error("unused")}){time},remote)
   val result=service.activate(AuthSession("account","a@x.com","access","refresh",time.plusSeconds(3600)),false).value!!
   if(epoch==0L){assertEquals(setOf("words-1"),result.announcedBadgeIds);assertEquals(listOf(op),result.outbox);assertEquals(p,result.progress[word]);assertEquals(4,result.fences.getValue(word).localVersion)}
   else {assertTrue(result.announcedBadgeIds.isEmpty());assertTrue(result.outbox.isEmpty());assertTrue(result.progress.isEmpty());assertEquals(epoch,result.owner.progressEpoch)}
  }
 }
 @Test fun previewCountsNeverAdoptsSessionOrMutatesGuestAndRejectsWrongOwner()=runTest {
  val initial=StudyStore(progress=mapOf(word to p));val db=MemoryStudyStore(initial);val vault=Vault();var owner="account"
  val remote=object:AccountRemote{override suspend fun load(session:AuthSession)=AuthResult(AccountSnapshot(owner,0,mapOf(word to p),mapOf(word to 1L)));override suspend fun merge(session:AuthSession,epoch:Long,progress:Map<WordId,WordProgress>,operations:Map<WordId,String>):AuthResult<AccountSnapshot> = error("preview must not import")}
  val service=AccountSwitchService(db,SessionService(vault,SessionRefreshPort{error("unused")}){time},remote);val session=AuthSession("account","a@x.com","access","refresh",time.plusSeconds(3600))
  assertEquals(AccountPreview(1,1),service.preview(session).value);assertEquals(initial,db.changes.value);assertNull(vault.value)
  owner="another-account";assertEquals(AuthFailure.INVALID_CREDENTIAL,service.preview(session).failure);assertEquals(initial,db.changes.value)
 }
}
