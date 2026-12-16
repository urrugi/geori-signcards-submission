package com.geori.adapters.local
import org.junit.Test
import org.junit.Assert.*
import org.json.JSONObject
import java.io.File
class CatalogDecoderTest {
 private fun source()=File(System.getProperty("catalog.fixture")).readText()
 @Test fun exports134StableWordsAndCategories() { val words=CatalogDecoder().decode(source()); assertEquals(134,words.size); assertEquals(setOf(29,42,34),words.groupingBy{it.category}.eachCount().values.toSet());assertEquals((0..133).map{it.toString()}.toSet(),words.map{it.id.value}.toSet()) }
 @Test fun rejectsDuplicateIds() { val json=JSONObject(source());json.getJSONArray("words").getJSONObject(1).put("wordId","0");assertThrows(IllegalArgumentException::class.java){CatalogDecoder().decode(json.toString())} }
 @Test fun rejectsUnknownCategories() { val json=JSONObject(source());json.getJSONArray("words").getJSONObject(0).put("categoryId","unknown");assertThrows(IllegalArgumentException::class.java){CatalogDecoder().decode(json.toString())} }
 @Test fun rejectsMissingReadingSupport() { val json=JSONObject(source());json.getJSONArray("words").getJSONObject(0).put("exampleRomanization","");assertThrows(IllegalArgumentException::class.java){CatalogDecoder().decode(json.toString())} }
 @Test fun rejectsFractionalOrderInsteadOfTruncatingIt() { val json=JSONObject(source());json.getJSONArray("words").getJSONObject(0).put("difficultyOrder",1.5);assertThrows(IllegalArgumentException::class.java){CatalogDecoder().decode(json.toString())} }
 @Test fun honorsExplicitInactiveWordAndRejectsNonBooleanFlags(){
  val json=JSONObject(source());val first=json.getJSONArray("words").getJSONObject(0);first.put("active",false)
  assertFalse(CatalogDecoder().decode(json.toString()).first().active)
  first.put("active","false");assertThrows(IllegalArgumentException::class.java){CatalogDecoder().decode(json.toString())}
 }
}
