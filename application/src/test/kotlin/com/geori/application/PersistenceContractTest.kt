package com.geori.application
import com.geori.domain.*
import java.time.*
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

class PersistenceContractTest {
 private val id=WordId("0");private val other=WordId("1")
 private val p=WordProgress(id,1,Instant.EPOCH,LocalDate.of(2026,10,21),Rating.GOT)
 private fun invalid(block:()->Unit){assertThrows(IllegalArgumentException::class.java,block)}
 @Test fun malformedOutboxCannotBeSent(){
  val op=PendingOperation("op",id,1,OperationKind.UPSERT,p)
  invalid{op.copy(id=" ")};invalid{op.copy(localVersion=0)}
  invalid{op.copy(progress=p.copy(wordId=other))};invalid{op.copy(progress=null)}
  invalid{op.copy(expectedServerRevision=-1)};invalid{op.copy(dependsOn="op")}
  assertNull(op.copy(kind=OperationKind.UNDO,progress=null,expectedServerRevision=0).progress)
 }
 @Test fun storageAndUndoRejectCrossWordOrCrossOwnerState(){
  val owner=OwnerToken("a");val s=StudyStore(owner=owner)
  invalid{s.copy(version=-1)}
  invalid{s.copy(progress=mapOf(other to p))}
  invalid{s.copy(recentCommands=List(65){"$it"})};invalid{s.copy(recentCommands=listOf("same","same"))}
  val op=PendingOperation("op",id,1,OperationKind.UPSERT,p)
  invalid{s.copy(outbox=listOf(op,op))}
  invalid{s.copy(accountAction=PendingAccountAction("act","b",0,AccountActionKind.DELETE))}
  invalid{RevisionFence(-1)};invalid{RevisionFence(0,-1)}
  val business=StudyBusinessState(listOf(id),listOf(id),StudyMode.LEARN,null,mapOf(id to 0))
  invalid{UndoBusinessSnapshot("",business,id,p)}
  invalid{UndoBusinessSnapshot("s",business,other,p)}
  assertEquals(p,UndoBusinessSnapshot("s",business,id,p).progress)
  invalid{StudyInput("",owner,0)};invalid{StudyInput("cmd",owner,-1)}
 }
 @Test fun accountActionRequiresARealOwnerAndMonotonicConfirmedReset(){
  val a=PendingAccountAction("op","a",0,AccountActionKind.RESET)
  invalid{a.copy(id="")};invalid{a.copy(ownerId="guest")};invalid{a.copy(ownerId=" ")};invalid{a.copy(epoch=-1)}
  invalid{a.copy(confirmedEpoch=0)};invalid{a.copy(confirmed=true)}
  invalid{a.copy(kind=AccountActionKind.LOGOUT,confirmedEpoch=1)}
  assertEquals(1,a.copy(confirmed=true,confirmedEpoch=1).confirmedEpoch)
  assertTrue(a.copy(kind=AccountActionKind.DELETE,confirmed=true).confirmed)
 }
 @Test fun remoteSnapshotMustMatchWordIdsAndPositiveRevisions(){
  invalid{AccountSnapshot("",0,emptyMap(),emptyMap())};invalid{AccountSnapshot("a",-1,emptyMap(),emptyMap())}
  invalid{AccountSnapshot("a",0,mapOf(other to p),mapOf(other to 1))}
  invalid{AccountSnapshot("a",0,mapOf(id to p),mapOf(id to 0))}
  invalid{AccountSnapshot("a",0,mapOf(id to p),emptyMap())}
  assertEquals(p,AccountSnapshot("a",0,mapOf(id to p),mapOf(id to 1))[id])
 }
 private operator fun AccountSnapshot.get(id:WordId)=progress[id]
 @Test fun wordbookSnapshotCannotMixLanguagesConceptsOrProgressOwners(){
  val word=WordDefinition(id,"출구","chulgu",Category.TRANSPORT,0,"출구예요","chulgu-yeyo")
  val copy=LearningCopy(id,AppLanguage.EN,"Exit","Way out","This is the exit","Read the sign")
  val entry=WordbookEntry(word,copy,p)
  val snapshot=WordbookSnapshot(OwnerToken("a"),0,AppLanguage.EN,listOf(entry))
  invalid{snapshot.copy(version=-1)}
  invalid{snapshot.copy(language=AppLanguage.JA)}
  invalid{snapshot.copy(entries=listOf(entry.copy(copy=copy.copy(conceptId=other))))}
  invalid{snapshot.copy(entries=listOf(entry.copy(progress=p.copy(wordId=other))))}
  assertNull(snapshot.copy(entries=listOf(entry.copy(progress=null))).entries.single().progress)
 }
 @Test fun authResultHasExactlyOneOutcomeAndBoundedRetryHint(){
  invalid{AuthResult<Unit>()};invalid{AuthResult(Unit,AuthFailure.NETWORK)}
  invalid{AuthResult(Unit,retryAfterSeconds=-1)};invalid{AuthResult(Unit,retryAfterSeconds=31536001)}
  assertEquals(0,AuthResult(Unit,retryAfterSeconds=0).retryAfterSeconds)
  assertEquals(31536000,AuthResult<Unit>(failure=AuthFailure.RATE_LIMIT,retryAfterSeconds=31536000).retryAfterSeconds)
 }
}
