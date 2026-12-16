package com.geori.app

import androidx.test.platform.app.InstrumentationRegistry
import com.geori.adapters.local.LocalStudyFactory
import com.geori.application.*
import com.geori.domain.*
import com.geori.testing.MemoryStudyStore
import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.*
import org.junit.Assert.*
import org.junit.Test
import java.util.UUID

class StudyStorageTest {
    private val context get()=InstrumentationRegistry.getInstrumentation().targetContext
    private fun fixture():StudyStore {
        val ids=listOf(WordId("2"),WordId("10"))
        val business=StudyBusinessState(ids,ids,StudyMode.UNSEEN,null,ids.associateWith { 0 },revealed=true)
        val progress=WordProgress(ids[0],1,Instant.parse("2026-10-20T00:00:00Z"),LocalDate.of(2026,10,21),Rating.GOT)
        return StudyStore(version=8,session=StudySession("session",business,recordedLessonCompletion=true),progress=mapOf(ids[0] to progress),recentCommands=listOf("cmd"),
            fences=mapOf(ids[0] to RevisionFence(3,2)),undo=UndoBusinessSnapshot("session",business,ids[0],null),
            outbox=listOf(PendingOperation("op",ids[0],3,OperationKind.UPSERT,progress)),completedLessonIds=setOf("food-find"))
    }
    private suspend fun contract(port:StudyUnitOfWork) {
        val fixture=fixture()
        port.transact { write(fixture) }
        assertEquals(fixture,port.transact { read() })
        try { port.transact { write(fixture.copy(version=9)); error("rollback") } } catch (_:IllegalStateException) {}
        assertEquals(fixture,port.transact { read() })
        val child=CoroutineScope(currentCoroutineContext()).async {
            port.transact { write(fixture.copy(version=10)); currentCoroutineContext().cancel() }
        }
        try { child.await() } catch (_:CancellationException) {}
        assertEquals(fixture,port.transact { read() })
    }
    @Test fun ownerSwitchArchivesGuestAtomicallyAndSurvivesReopen()=runBlocking {
        val name="owner-archive-${UUID.randomUUID()}.db"
        val guest=fixture()
        try {
            LocalStudyFactory.open(context,name).use { handle->
                handle.port.transact{write(guest)}
                try{handle.port.transact{write(StudyStore(owner=OwnerToken("account",generation=1),version=9));error("rollback")}}catch(_:IllegalStateException){}
                assertEquals(guest,handle.port.transact{read()});assertNull(handle.port.transact{archived("guest")})
                handle.port.transact{write(StudyStore(owner=OwnerToken("account",generation=1),version=9))}
            }
            LocalStudyFactory.open(context,name).use { handle->
                assertEquals("account",handle.port.transact{read()}.owner.ownerId)
                val saved=handle.port.transact{archived("guest")}!!
                assertEquals(guest.progress,saved.progress);assertEquals(guest.fences,saved.fences);assertEquals(guest.outbox,saved.outbox);assertNull(saved.session);assertNull(saved.undo)
            }
        }finally{context.deleteDatabase(name)}
    }
    @Test fun v1SchemaMigratesWithoutLosingOutboxOrOwner()=runBlocking {
        val name="migration-${UUID.randomUUID()}.db";val path=context.getDatabasePath(name);path.parentFile!!.mkdirs()
        try{
            val schema=org.json.JSONObject(InstrumentationRegistry.getInstrumentation().context.assets.open("study-schema-v1.json").bufferedReader().use{it.readText()}).getJSONObject("database")
            android.database.sqlite.SQLiteDatabase.openOrCreateDatabase(path,null).use {old->
                val entities=schema.getJSONArray("entities")
                for(i in 0 until entities.length()){val row=entities.getJSONObject(i);old.execSQL(row.getString("createSql").replace("${'$'}{TABLE_NAME}",row.getString("tableName")));val indices=(row.optJSONArray("indices")?:org.json.JSONArray());for(j in 0 until indices.length())old.execSQL(indices.getJSONObject(j).getString("createSql").replace("${'$'}{TABLE_NAME}",row.getString("tableName")))}
                val setup=schema.getJSONArray("setupQueries");for(i in 0 until setup.length())old.execSQL(setup.getString(i))
                old.execSQL("INSERT INTO StudySessionControl VALUES(0,'guest',0,0,3,NULL,'[]')")
                old.execSQL("INSERT INTO SyncOutbox VALUES('pending','guest','0',1,'UNDO',NULL,NULL,1,2)")
                old.version=1
            }
            LocalStudyFactory.open(context,name).use {handle->val state=handle.port.transact{read()};assertEquals("guest",state.owner.ownerId);assertEquals(3L,state.version);assertEquals("pending",state.outbox.single().id);assertNull(state.outbox.single().retryNotBefore)}
        }finally{context.deleteDatabase(name)}
    }
    @Test fun fakeAndRoomShareRollbackAndSnapshotContract()=runBlocking {
        contract(MemoryStudyStore())
        LocalStudyFactory.open(context,null).use { contract(it.port) }
    }
    @Test fun latestProgressAndDetailedSessionSurviveReopen()=runBlocking {
        val name="study-${UUID.randomUUID()}.db"
        try {
            LocalStudyFactory.open(context,name).use { it.port.transact { write(fixture()) } }
            LocalStudyFactory.open(context,name).use { assertEquals(fixture(),it.port.transact { read() }) }
        } finally { context.deleteDatabase(name) }
    }
    @Test fun v2MigrationPreservesOwnerArchiveTombstonesAndRetryDeadline()=runBlocking {
        val name="migration-v2-${UUID.randomUUID()}.db";val source="source-${UUID.randomUUID()}.db"
        val guest=fixture();val tombstone=WordId("999")
        val account=fixture().copy(owner=OwnerToken("account",4,6),fences=fixture().fences+(tombstone to RevisionFence(9,12)),outbox=fixture().outbox.map{it.copy(retryNotBefore=Instant.parse("2026-10-22T00:00:00Z"))},completedLessonIds=null)
        try{
            LocalStudyFactory.open(context,source).use{it.port.transact{write(guest)};it.port.transact{write(account)}}
            val schema=org.json.JSONObject(InstrumentationRegistry.getInstrumentation().context.assets.open("study-schema-v2.json").bufferedReader().use{it.readText()}).getJSONObject("database")
            val path=context.getDatabasePath(name);path.parentFile!!.mkdirs()
            android.database.sqlite.SQLiteDatabase.openDatabase(context.getDatabasePath(source).path,null,android.database.sqlite.SQLiteDatabase.OPEN_READONLY).use{from->
             android.database.sqlite.SQLiteDatabase.openOrCreateDatabase(path,null).use{old->
              val entities=schema.getJSONArray("entities")
              for(i in 0 until entities.length()){
               val row=entities.getJSONObject(i);val table=row.getString("tableName")
               old.execSQL(row.getString("createSql").replace("${'$'}{TABLE_NAME}",table))
               val indices=row.optJSONArray("indices")?:org.json.JSONArray();for(j in 0 until indices.length())old.execSQL(indices.getJSONObject(j).getString("createSql").replace("${'$'}{TABLE_NAME}",table))
               val fields=row.getJSONArray("fields");val columns=(0 until fields.length()).joinToString(","){"`"+fields.getJSONObject(it).getString("columnName")+"`"}
               from.rawQuery("SELECT "+columns+" FROM "+table,null).use{c->while(c.moveToNext()){
                val values=android.content.ContentValues();for(j in 0 until c.columnCount){val key=c.getColumnName(j);when(c.getType(j)){android.database.Cursor.FIELD_TYPE_NULL->values.putNull(key);android.database.Cursor.FIELD_TYPE_INTEGER->values.put(key,c.getLong(j));else->values.put(key,c.getString(j))}}
                old.insertOrThrow(table,null,values)
               }}
              }
              val setup=schema.getJSONArray("setupQueries");for(i in 0 until setup.length())old.execSQL(setup.getString(i));old.version=2
             }
            }
            LocalStudyFactory.open(context,name).use{handle->assertEquals(account,handle.port.transact{read()});assertEquals(guest.progress,handle.port.transact{archived("guest")}!!.progress);assertFalse(handle.port.transact{read()}.progress.containsKey(tombstone))}
        }finally{context.deleteDatabase(name);context.deleteDatabase(source)}
    }
}
