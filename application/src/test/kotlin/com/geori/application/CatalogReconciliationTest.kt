package com.geori.application
import com.geori.domain.*
import com.geori.testing.MemoryStudyStore
import java.time.*
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.Assertions.*
class CatalogReconciliationTest {
 @Test fun removedOrInactiveWordEndsOnlyInvalidSessionAndRetainsAllProgressFencesAndOutbox()=runTest {
  val a=WordId("0");val b=WordId("1");val p=WordProgress(a,1,Instant.EPOCH,LocalDate.of(1970,1,2),Rating.GOT)
  val business=StudyBusinessState(listOf(a,b),listOf(a,b),StudyMode.LEARN,null,mapOf(a to 0,b to 0))
  for(inactive in listOf(false,true)){
   val catalog=object:ContentCatalogPort{override fun words()=listOf(WordDefinition(b,"출구","chulgu",Category.TRANSPORT,1,"출구예요","chulguyeyo"))+if(inactive)listOf(WordDefinition(a,"입구","ipgu",Category.TRANSPORT,0,"입구예요","ipguyeyo",false))else emptyList()}
   val before=StudyStore(owner=OwnerToken("account",3,7),version=9,session=StudySession("old",business),progress=mapOf(a to p),fences=mapOf(a to RevisionFence(4,9)),undo=UndoBusinessSnapshot("old",business,a,null),outbox=listOf(PendingOperation("queued",a,4,OperationKind.UPSERT,p)))
   val db=MemoryStudyStore(before);val service=CatalogReconciliationService(db,catalog)
   assertNull(service.reconcile().failure)
   assertEquals(before.copy(version=10,session=null,undo=null),db.changes.value)
   assertNull(service.reconcile().failure);assertEquals(10,db.changes.value.version)
  }
 }
 @Test fun unchangedCatalogAndFailedTransactionNeverMutateSavedWork()=runTest {
  val id=WordId("0");val business=StudyBusinessState(listOf(id),listOf(id),StudyMode.LEARN,null,mapOf(id to 0));val before=StudyStore(version=2,session=StudySession("valid",business));val db=MemoryStudyStore(before)
  val catalog=object:ContentCatalogPort{var active=true;override fun words()=listOf(WordDefinition(id,"출구","chulgu",Category.TRANSPORT,0,"출구예요","chulguyeyo",active))}
  val service=CatalogReconciliationService(db,catalog);service.reconcile();assertEquals(before,db.changes.value)
  catalog.active=false;db.failBeforeCommit=true;assertEquals(StudyFailure.STORAGE,service.reconcile().failure);assertEquals(before,db.changes.value)
 }
}
