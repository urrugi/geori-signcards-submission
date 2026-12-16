package com.geori.adapters.local
import com.geori.application.*
import com.geori.domain.*
import org.json.JSONObject
import org.json.JSONException
class LocalizedCatalog(source: String) : ContentCatalogPort, LearningCopyPort, UiCopyPort {
 private val definitions:List<WordDefinition>
 private val lessons:List<LessonDefinition>
 private val copies: Map<Pair<WordId,AppLanguage>,LearningCopy>
 private val ui: Map<AppLanguage,Map<String,String>>
 init {
  try {
   val root=JSONObject(source);definitions=CatalogDecoder().decode(root);val rows=root.getJSONArray("words")
   val lessonRows=root.optJSONArray("lessons")
   lessons=if(lessonRows==null)emptyList()else (0 until lessonRows.length()).map { i->
    val row=lessonRows.getJSONObject(i);val ids=row.getJSONArray("wordIds")
    LessonDefinition(row.getString("id"),LessonTopic.valueOf(row.getString("topic").uppercase(java.util.Locale.ROOT)),(0 until ids.length()).map{WordId(ids.getString(it))},(row.get("order") as? Int) ?: throw IllegalArgumentException("Lesson order must be an integer"))
   }
   require(lessons.map{it.id}.distinct().size==lessons.size)
   val active=definitions.filter{it.active}.map{it.id}.toSet();require(lessons.all{l->l.wordIds.all{it in active}})
   copies=buildMap {
    for(i in 0 until rows.length()) {
     val row=rows.getJSONObject(i);val id=WordId(row.getString("wordId"));val localized=row.getJSONObject("localized")
     val english=localized.getJSONObject("en")
     for(language in AppLanguage.entries){
      val data=localized.getJSONObject(language.tag)
      val fields=listOf("meaning","context","exampleMeaning","readingTip").map { key ->
       val value=data.get(key) as? String ?: throw IllegalArgumentException("Invalid copy type")
       require(value.isNotBlank());value
      }
      require(language==AppLanguage.EN || listOf("context","exampleMeaning","readingTip").any { data.getString(it)!=english.getString(it) }) { "English fallback is forbidden" }
      put(id to language,LearningCopy(id,language,fields[0],fields[1],fields[2],fields[3]))
     }
    }
   }
   val strings=root.getJSONObject("ui");val expected=strings.getJSONObject("en").keys().asSequence().toSet()
   require(expected.containsAll(setOf("home","wordbook","settings","got","again","reveal","where","phrase","tip","listenExample","audioError")))
   require(lessons.all{it.titleKey in expected})
   ui=AppLanguage.entries.associateWith { l ->
    val data=strings.getJSONObject(l.tag);require(data.keys().asSequence().toSet()==expected)
    expected.associateWith { key -> val value=data.get(key) as? String ?: throw IllegalArgumentException("Invalid label type");require(value.isNotBlank());value }
   }
  }catch(e:JSONException){throw IllegalArgumentException("Incomplete language catalog",e)}
 }
 override fun lessons()=lessons
 override fun words()=definitions
 override fun copy(wordId: WordId,language: AppLanguage)=copies.getValue(wordId to language)
 override fun labels(language: AppLanguage)=ui.getValue(language)
}