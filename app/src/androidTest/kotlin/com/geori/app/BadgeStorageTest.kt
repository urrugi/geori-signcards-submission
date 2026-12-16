package com.geori.app
import androidx.test.platform.app.InstrumentationRegistry
import com.geori.adapters.local.LocalStudyFactory
import com.geori.application.*
import com.geori.domain.*
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Test
import org.junit.Assert.*
import java.util.UUID

class BadgeStorageTest {
 @Test fun v4MigrationKeepsStaminaAndOwnerScopedBadgeNoticesSurviveReopen()=runBlocking {
  val instrumentation=InstrumentationRegistry.getInstrumentation();val context=instrumentation.targetContext
  val name="badge-migration-${UUID.randomUUID()}.db";val path=context.getDatabasePath(name);path.parentFile!!.mkdirs()
  try{
   val schema=JSONObject(instrumentation.context.assets.open("study-schema-v4.json").bufferedReader().use{it.readText()}).getJSONObject("database")
   android.database.sqlite.SQLiteDatabase.openOrCreateDatabase(path,null).use{old->
    val entities=schema.getJSONArray("entities")
    for(i in 0 until entities.length()){
     val row=entities.getJSONObject(i);val table=row.getString("tableName")
     old.execSQL(row.getString("createSql").replace("${'$'}{TABLE_NAME}",table))
     val indices=row.optJSONArray("indices") ?: org.json.JSONArray()
     for(j in 0 until indices.length())old.execSQL(indices.getJSONObject(j).getString("createSql").replace("${'$'}{TABLE_NAME}",table))
    }
    val setup=schema.getJSONArray("setupQueries");for(i in 0 until setup.length())old.execSQL(setup.getString(i))
    old.execSQL("INSERT INTO StudySessionControl VALUES(0,'guest',0,0,7,NULL,'[]')")
    old.execSQL("INSERT INTO DailyStamina VALUES(0,'2026-10-27',0)");old.version=4
   }
   val earned=setOf("words-1","topic-food")
   LocalStudyFactory.open(context,name).use{handle->
    val before=handle.port.transact{read()};assertEquals(7L,before.version);assertEquals(0,before.stamina.remaining);assertTrue(before.announcedBadgeIds.isEmpty())
    handle.port.transact{write(read().copy(version=8,announcedBadgeIds=earned))}
    try{handle.port.transact{write(read().copy(version=9,announcedBadgeIds=emptySet()));error("rollback")}}catch(_:IllegalStateException){}
    assertEquals(earned,handle.port.transact{read()}.announcedBadgeIds)
   }
   LocalStudyFactory.open(context,name).use{handle->
    val current=handle.port.transact{read()};assertEquals(earned,current.announcedBadgeIds);assertEquals(0,current.stamina.remaining)
    handle.port.transact{write(StudyStore(owner=OwnerToken("account",generation=1),version=9,stamina=current.stamina,announcedBadgeIds=setOf("words-10")))}
    assertEquals(earned,handle.port.transact{archived("guest")}!!.announcedBadgeIds)
   }
   LocalStudyFactory.open(context,name).use{handle->assertEquals(setOf("words-10"),handle.port.transact{read()}.announcedBadgeIds)}
  }finally{context.deleteDatabase(name)}
 }
}
