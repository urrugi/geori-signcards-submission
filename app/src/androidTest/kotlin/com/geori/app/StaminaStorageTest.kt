package com.geori.app
import androidx.test.platform.app.InstrumentationRegistry
import com.geori.adapters.local.LocalStudyFactory
import com.geori.domain.*
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Test
import org.junit.Assert.*
import java.time.LocalDate
import java.util.UUID

class StaminaStorageTest {
 @Test fun v3MigrationPreservesRecordsAndStaminaSurvivesReopenAndRollback()=runBlocking {
  val instrumentation=InstrumentationRegistry.getInstrumentation();val context=instrumentation.targetContext
  val name="stamina-migration-${UUID.randomUUID()}.db";val path=context.getDatabasePath(name);path.parentFile!!.mkdirs()
  try {
   val schema=JSONObject(instrumentation.context.assets.open("study-schema-v3.json").bufferedReader().use{it.readText()}).getJSONObject("database")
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
    old.execSQL("INSERT INTO WordProgress VALUES('guest','0',?)",arrayOf("""{"word":"0","stage":1,"last":"2026-10-26T00:00:00Z","due":"2026-10-27","rating":"GOT"}"""))
    old.version=3
   }
   val spent=DailyStamina(LocalDate.of(2026,10,26),1)
   LocalStudyFactory.open(context,name).use{handle->
    val before=handle.port.transact{read()};assertEquals(7L,before.version);assertEquals(1,before.progress.size);assertEquals(DailyStamina(),before.stamina)
    handle.port.transact{write(read().copy(version=8,stamina=spent))}
    try{handle.port.transact{write(read().copy(version=9,stamina=spent.copy(remaining=0)));error("rollback")}}catch(_:IllegalStateException){}
    assertEquals(spent,handle.port.transact{read()}.stamina)
   }
   LocalStudyFactory.open(context,name).use{handle->val state=handle.port.transact{read()};assertEquals(spent,state.stamina);assertEquals(8L,state.version);assertEquals(1,state.progress.size)}
  }finally{context.deleteDatabase(name)}
 }
}
