package com.geori.adapters.local

import android.content.Context
import androidx.room.*
import com.geori.application.*
import com.geori.domain.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import org.json.JSONObject

@Entity(tableName="StudySessionControl")
internal data class ControlRow(@PrimaryKey val slot: Int = 0, val owner: String, val epoch: Long, val generation: Long,
    val version: Long, val session: String?, val recentCommands: String,
    @ColumnInfo(defaultValue="'[]'") val announcedBadges:String="[]", val completedLessons:String?=null)
@Entity(tableName="DailyStamina")
internal data class StaminaRow(@PrimaryKey val slot:Int=0,val date:String?,val remaining:Int)
@Entity(tableName="WordProgress",primaryKeys=["owner","word"])
internal data class ProgressRow(val owner:String,val word:String,val snapshot:String)
@Entity(tableName="WordRevisionFence",primaryKeys=["owner","word"])
internal data class FenceRow(val owner:String,val word:String,val localVersion:Long,val serverRevision:Long)
@Entity(tableName="UndoBusinessSnapshot")
internal data class UndoRow(@PrimaryKey val slot:Int=0,val snapshot:String)
@Entity(tableName="SyncOutbox",indices=[Index("owner","word")])
internal data class OutboxRow(@PrimaryKey val operationId:String,val owner:String,val word:String,val localVersion:Long,
    val kind:String,val snapshot:String?,val dependsOn:String?,val inFlight:Boolean,val expectedServerRevision:Long?,val retryNotBefore:String?)

@Entity(tableName="PendingAccountAction")
internal data class AccountActionRow(@PrimaryKey val slot:Int=0,val ownerId:String,val epoch:Long,val operationId:String,val kind:String,val confirmed:Boolean,val confirmedEpoch:Long?)

@Dao internal interface StudyDao {
    @Query("SELECT * FROM DailyStamina WHERE slot=0") suspend fun stamina():StaminaRow?
    @Insert(onConflict=OnConflictStrategy.REPLACE) suspend fun putStamina(row:StaminaRow)
    @Query("SELECT * FROM PendingAccountAction WHERE slot=0") suspend fun action():AccountActionRow?
    @Query("DELETE FROM PendingAccountAction") suspend fun clearAction()
    @Insert(onConflict=OnConflictStrategy.REPLACE) suspend fun putAction(row:AccountActionRow)
    @Query("DELETE FROM StudySessionControl WHERE owner=:owner") suspend fun clearControlOwner(owner:String)
    @Query("SELECT * FROM StudySessionControl WHERE slot=0") suspend fun control():ControlRow?
    @Query("SELECT * FROM StudySessionControl WHERE owner=:owner AND slot<>0 LIMIT 1") suspend fun archive(owner:String):ControlRow?
    @Query("SELECT COALESCE(MAX(slot),0) FROM StudySessionControl") suspend fun maxSlot():Int
    @Query("SELECT * FROM StudySessionControl WHERE slot=0") fun observe():Flow<ControlRow?>
    @Query("SELECT * FROM WordProgress WHERE owner=:owner ORDER BY CAST(word AS INTEGER)") suspend fun progress(owner:String):List<ProgressRow>
    @Query("SELECT * FROM WordRevisionFence WHERE owner=:owner") suspend fun fences(owner:String):List<FenceRow>
    @Query("SELECT * FROM UndoBusinessSnapshot WHERE slot=0") suspend fun undo():UndoRow?
    @Query("SELECT * FROM SyncOutbox WHERE owner=:owner ORDER BY rowid") suspend fun outbox(owner:String):List<OutboxRow>
    @Query("DELETE FROM WordProgress WHERE owner=:owner") suspend fun clearProgress(owner:String)
    @Query("DELETE FROM WordRevisionFence WHERE owner=:owner") suspend fun clearFences(owner:String)
    @Query("DELETE FROM SyncOutbox WHERE owner=:owner") suspend fun clearOutbox(owner:String)
    @Query("DELETE FROM UndoBusinessSnapshot") suspend fun clearUndo()
    @Insert(onConflict=OnConflictStrategy.REPLACE) suspend fun put(row:ControlRow)
    @Insert(onConflict=OnConflictStrategy.REPLACE) suspend fun putProgress(rows:List<ProgressRow>)
    @Insert(onConflict=OnConflictStrategy.REPLACE) suspend fun putFences(rows:List<FenceRow>)
    @Insert(onConflict=OnConflictStrategy.REPLACE) suspend fun putOutbox(rows:List<OutboxRow>)
    @Insert(onConflict=OnConflictStrategy.REPLACE) suspend fun putUndo(row:UndoRow)
}
@Database(entities=[ControlRow::class,ProgressRow::class,FenceRow::class,UndoRow::class,OutboxRow::class,AccountActionRow::class,StaminaRow::class],version=6,exportSchema=true)
internal abstract class StudyDatabase:RoomDatabase() { abstract fun study():StudyDao }

fun interface StorageCheckpoint { suspend fun reached(name:String) }
class LocalStudyHandle internal constructor(val port:StudyUnitOfWork, private val closeAction:()->Unit):AutoCloseable {
    override fun close() = closeAction()
}
object LocalStudyFactory {
    fun open(context:Context,name:String?="study.db",checkpoint:StorageCheckpoint=StorageCheckpoint {}):LocalStudyHandle {
        val db = (if(name==null) Room.inMemoryDatabaseBuilder(context.applicationContext,StudyDatabase::class.java)
            else Room.databaseBuilder(context.applicationContext,StudyDatabase::class.java,name)).addMigrations(object:androidx.room.migration.Migration(1,2){override fun migrate(db:androidx.sqlite.db.SupportSQLiteDatabase){db.execSQL("ALTER TABLE SyncOutbox ADD COLUMN retryNotBefore TEXT")}},object:androidx.room.migration.Migration(2,3){override fun migrate(db:androidx.sqlite.db.SupportSQLiteDatabase){db.execSQL("CREATE TABLE IF NOT EXISTS PendingAccountAction (slot INTEGER NOT NULL, ownerId TEXT NOT NULL, epoch INTEGER NOT NULL, operationId TEXT NOT NULL, kind TEXT NOT NULL, confirmed INTEGER NOT NULL, confirmedEpoch INTEGER, PRIMARY KEY(slot))")}},object:androidx.room.migration.Migration(3,4){override fun migrate(db:androidx.sqlite.db.SupportSQLiteDatabase){db.execSQL("CREATE TABLE IF NOT EXISTS DailyStamina (slot INTEGER NOT NULL, date TEXT, remaining INTEGER NOT NULL, PRIMARY KEY(slot))")}},object:androidx.room.migration.Migration(4,5){override fun migrate(db:androidx.sqlite.db.SupportSQLiteDatabase){db.execSQL("ALTER TABLE StudySessionControl ADD COLUMN announcedBadges TEXT NOT NULL DEFAULT '[]'")}},object:androidx.room.migration.Migration(5,6){override fun migrate(db:androidx.sqlite.db.SupportSQLiteDatabase){db.execSQL("ALTER TABLE StudySessionControl ADD COLUMN completedLessons TEXT")}}).build()
        return LocalStudyHandle(RoomStudyStore(db,checkpoint),db::close)
    }
}
internal class RoomStudyStore(private val db:StudyDatabase,private val checkpoint:StorageCheckpoint):StudyUnitOfWork {
    private val dao = db.study()
    override val changes:Flow<StudyStore> = dao.observe().map { db.withTransaction { readState() } }
    override suspend fun <T> transact(block:suspend StudyTransaction.()->T):T = db.withTransaction {
        val transaction=object:StudyTransaction {
            override suspend fun deleteOwner(ownerId:String){
                require(ownerId!="guest")
                dao.clearProgress(ownerId);dao.clearFences(ownerId);dao.clearOutbox(ownerId);dao.clearControlOwner(ownerId)
            }
            override suspend fun archived(ownerId:String):StudyStore?=dao.archive(ownerId)?.let{readControl(it,false)}
            override suspend fun read()=readState()
            override suspend fun write(state:StudyStore) {
                val owner=state.owner.ownerId
                dao.control()?.takeIf{it.owner!=owner}?.let { previous->
                    val slot=dao.archive(previous.owner)?.slot ?: Math.addExact(dao.maxSlot(),1)
                    dao.put(previous.copy(slot=slot,session=null,recentCommands="[]"))
                }
                dao.clearProgress(owner)
                dao.putProgress(state.progress.map { (word,progress) -> ProgressRow(owner,word.value,StudyJson.progress(progress).toString()) })
                checkpoint.reached("progress")
                dao.putStamina(StaminaRow(date=state.stamina.date?.toString(),remaining=state.stamina.remaining))
                dao.put(ControlRow(owner=owner,epoch=state.owner.progressEpoch,generation=state.owner.generation,
                    version=state.version,session=StudyJson.session(state.session),recentCommands=StudyJson.strings(state.recentCommands),announcedBadges=StudyJson.strings(state.announcedBadgeIds.sorted()),
                    completedLessons=state.completedLessonIds?.let{StudyJson.strings(it.sorted())}))
                checkpoint.reached("session")
                dao.clearFences(owner)
                dao.putFences(state.fences.map { (word,fence) -> FenceRow(owner,word.value,fence.localVersion,fence.serverRevision) })
                dao.clearUndo()
                state.undo?.let { dao.putUndo(UndoRow(snapshot=StudyJson.undo(it))) }
                checkpoint.reached("undo")
                dao.clearOutbox(owner)
                dao.putOutbox(state.outbox.map { OutboxRow(it.id,owner,it.wordId.value,it.localVersion,it.kind.name,
                    it.progress?.let { value -> StudyJson.progress(value).toString() },it.dependsOn,it.inFlight,it.expectedServerRevision,it.retryNotBefore?.toString()) })
                checkpoint.reached("outbox")
                dao.clearAction()
                state.accountAction?.let{dao.putAction(AccountActionRow(ownerId=it.ownerId,epoch=it.epoch,operationId=it.id,kind=it.kind.name,confirmed=it.confirmed,confirmedEpoch=it.confirmedEpoch))}
                checkpoint.reached("accountAction")
            }
        }
        val result=transaction.block()
        checkpoint.reached("commit")
        currentCoroutineContext().ensureActive()
        result
    }
    private suspend fun readState():StudyStore {
        val control=dao.control() ?: run{check(dao.action()==null);return StudyStore(stamina=readStamina())}
        return readControl(control,true)
    }
    private suspend fun readControl(control:ControlRow,active:Boolean):StudyStore {
        return StudyStore(OwnerToken(control.owner,control.epoch,control.generation),control.version,StudyJson.session(control.session),
            dao.progress(control.owner).associate { WordId(it.word) to StudyJson.progress(JSONObject(it.snapshot)) },
            StudyJson.strings(control.recentCommands),
            dao.fences(control.owner).associate { WordId(it.word) to RevisionFence(it.localVersion,it.serverRevision) },
            if(active)dao.undo()?.let { StudyJson.undo(it.snapshot) }else null,
            dao.outbox(control.owner).map { PendingOperation(it.operationId,WordId(it.word),it.localVersion,OperationKind.valueOf(it.kind),
                it.snapshot?.let { json -> StudyJson.progress(JSONObject(json)) },it.dependsOn,it.inFlight,it.expectedServerRevision,it.retryNotBefore?.let(java.time.Instant::parse)) },
            if(active)dao.action()?.let{PendingAccountAction(it.operationId,it.ownerId,it.epoch,AccountActionKind.valueOf(it.kind),it.confirmed,it.confirmedEpoch)}else null,
            readStamina(),StudyJson.strings(control.announcedBadges).toSet(),
            control.completedLessons?.let{StudyJson.strings(it).toSet()})
    }
    private suspend fun readStamina()=dao.stamina()?.let{DailyStamina(it.date?.let(java.time.LocalDate::parse),it.remaining)} ?: DailyStamina()
}
