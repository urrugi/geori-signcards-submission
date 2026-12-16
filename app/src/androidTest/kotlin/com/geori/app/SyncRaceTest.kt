package com.geori.app

import androidx.test.platform.app.InstrumentationRegistry
import com.geori.adapters.local.LocalStudyFactory
import com.geori.application.*
import com.geori.domain.*
import java.time.*
import java.util.UUID
import kotlinx.coroutines.*
import org.junit.Assert.*
import org.junit.Test

class SyncRaceTest {
 @Test fun roomWriterCanUndoWhileHttpIsInflightAndLateAckNeverResurrects()=runBlocking {
  val context=InstrumentationRegistry.getInstrumentation().targetContext
  val now=Instant.parse("2026-10-21T00:00:00Z");val word=WordId("0")
  LocalStudyFactory.open(context,null).use {handle->
   val db=handle.port
   db.transact{write(StudyStore(owner=OwnerToken("account"),version=1,session=StudySession("native-session",StudyBusinessState(listOf(word),listOf(word),StudyMode.LEARN,null,mapOf(word to 0),revealed=true))))}
   val clock=object:ClockPort{override fun instant()=now;override fun zone()=ZoneId.of("Asia/Seoul")}
   val catalog=object:ContentCatalogPort{override fun words()=listOf(WordDefinition(word,"출구","chulgu",Category.TRANSPORT,0,"출구예요","chulguyeyo"))}
   val commands=StudyService(db,catalog,clock,object:IdGeneratorPort{override fun next()=UUID.randomUUID().toString()})
   val before=db.transact{read()};assertNull(commands.execute(StudyInput("rate",before.owner,before.version,"native-session",word),StudyAction.Rate(Rating.GOT)).failure)
   val visible=db.transact{read()};val undoInput=StudyInput("undo",visible.owner,visible.version,"native-session")
   val sessions=SessionService(object:SessionVault{override suspend fun read()=AuthSession("account","a@example.com","token","refresh",now.plusSeconds(3600));override suspend fun write(session:AuthSession?){}},SessionRefreshPort{error("unused")}){now}
   val entered=CompletableDeferred<Unit>();val release=CompletableDeferred<Unit>();var calls=0
   val sync=ProgressSyncService(db,sessions,ProgressSyncRemote{_,_,op->calls++;if(calls==1){entered.complete(Unit);release.await();AuthResult(SyncReply(SyncStatus.APPLIED,0,7,op.progress))}else{assertEquals(OperationKind.UNDO,op.kind);assertEquals(7L,op.expectedServerRevision);AuthResult(SyncReply(SyncStatus.APPLIED,0,8,null))}})
   val sending=async(Dispatchers.IO){sync.step()}
   withTimeout(5000){entered.await()}
   assertNull(commands.execute(undoInput,StudyAction.Undo).failure)
   assertTrue(db.transact{read()}.progress.isEmpty())
   release.complete(Unit);sending.await()
   assertTrue(db.transact{read()}.progress.isEmpty());assertEquals(SyncStep.PROGRESSED,sync.step())
   val final=db.transact{read()};assertTrue(final.progress.isEmpty());assertTrue(final.outbox.isEmpty());assertEquals(RevisionFence(2,8),final.fences[word]);assertEquals(visible.version+1,final.version)
  }
 }
}
