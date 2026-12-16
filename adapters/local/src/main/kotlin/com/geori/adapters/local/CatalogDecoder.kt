package com.geori.adapters.local
import com.geori.domain.*
import org.json.JSONObject
import org.json.JSONException
import java.util.Locale
class CatalogDecoder {
 fun decode(json:String):List<WordDefinition> = try{decode(JSONObject(json))}catch(e:JSONException){throw IllegalArgumentException("Invalid catalog",e)}
 internal fun decode(root:JSONObject):List<WordDefinition> = try {
  require(root.get("schemaVersion")==1)
  val array=root.getJSONArray("words");require(array.length()>0)
  val words=(0 until array.length()).map { i ->
   val row=array.getJSONObject(i)
   val id=row.get("wordId") as? String ?: throw IllegalArgumentException("wordId must be a string")
   val order=row.get("difficultyOrder") as? Int ?: throw IllegalArgumentException("Order must be an integer")
   WordDefinition(WordId(id),row.getString("targetText"),row.getString("romanization"),Category.valueOf(row.getString("categoryId").uppercase(Locale.ROOT)),order,row.getString("exampleKorean"),row.getString("exampleRomanization"),if(!row.has("active"))true else (row.get("active") as? Boolean ?: throw IllegalArgumentException("active must be boolean")))
  }
  require(words.map{it.id}.toSet().size==words.size){"Duplicate word ID"}
  words
 } catch(e: JSONException) { throw IllegalArgumentException("Invalid catalog",e) }
}
