package com.geori.app
import androidx.test.platform.app.InstrumentationRegistry
import com.geori.adapters.local.*
import com.geori.application.*
import com.geori.domain.*
import java.time.*
import java.util.UUID
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.Assert.*
class AccountJournalTest {
 @Test fun confirmedDeleteRecoversOfflineAfterTokenClearAndRoomRollback()=runBlocking {
  val context=InstrumentationRegistry.getInstrumentation().targetContext;val name="account-journal-${UUID.randomUUID()}.db";val time=Instant.parse("2026-10-21T00:00:00Z")
  val guest=WordProgress(WordId("0"),1,time,LocalDate.of(2026,10,22),Rating.GOT);val account=WordProgress(WordId("1"),2,time,LocalDate.of(2026,10,24),Rating.GOT)
  var token:AuthSession?=AuthSession("account","fixture@example.com","fixture-access","fixture-refresh",time.plusSeconds(3600))
  val vault=object:SessionVault{override suspend fun read()=token;override suspend fun write(session:AuthSession?){token=session}}
  val sessions=SessionService(vault,SessionRefreshPort{error("confirmed cleanup must not refresh")}){time}
  val remote=object:AccountMaintenanceRemote{override suspend fun reset(session:AuthSession,epoch:Long,operationId:String):AuthResult<Long> = error("no network");override suspend fun logout(session:AuthSession):AuthResult<Unit> = error("no network");override suspend fun delete(session:AuthSession,operationId:String):AuthResult<Unit> = error("no network");override suspend fun deletionConfirmed(operationId:String,ownerId:String):AuthResult<Boolean> = error("already confirmed")}
  val ids=object:IdGeneratorPort{override fun next()=UUID.randomUUID().toString()}
  try{
   LocalStudyFactory.open(context,name).use{handle->handle.port.transact{write(StudyStore(progress=mapOf(guest.wordId to guest)))};handle.port.transact{write(StudyStore(owner=OwnerToken("account",generation=1),version=2,progress=mapOf(account.wordId to account),accountAction=PendingAccountAction(ids.next(),"account",0,AccountActionKind.DELETE,true)))}}
   LocalStudyFactory.open(context,name,StorageCheckpoint{if(it=="progress")throw java.io.IOException("injected final commit failure")}).use{handle->val result=AccountMaintenanceService(handle.port,sessions,remote,ids).resume();assertEquals(AuthFailure.STORAGE,result.failure);assertNull(token);val current=handle.port.transact{read()};assertEquals(account,current.progress[account.wordId]);assertTrue(current.accountAction!!.confirmed)}
   LocalStudyFactory.open(context,name).use{handle->assertNull(AccountMaintenanceService(handle.port,sessions,remote,ids).resume().failure);val current=handle.port.transact{read()};assertEquals("guest",current.owner.ownerId);assertEquals(guest,current.progress[guest.wordId]);assertFalse(current.progress.containsKey(account.wordId));assertNull(current.accountAction);assertNull(handle.port.transact{archived("account")})}
   android.database.sqlite.SQLiteDatabase.openDatabase(context.getDatabasePath(name).path,null,android.database.sqlite.SQLiteDatabase.OPEN_READONLY).use{db->for(table in listOf("WordProgress","WordRevisionFence","SyncOutbox","StudySessionControl")){db.rawQuery("SELECT COUNT(*) FROM "+table+" WHERE owner=?",arrayOf("account")).use{c->c.moveToFirst();assertEquals(0,c.getInt(0))}}}
  }finally{context.deleteDatabase(name)}
 }
}
