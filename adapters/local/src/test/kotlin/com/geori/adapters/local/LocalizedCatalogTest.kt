package com.geori.adapters.local
import com.geori.application.*
import com.geori.domain.*
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import java.io.File
class LocalizedCatalogTest {
 private fun source()=File(System.getProperty("catalog.fixture")).readText()
 @Test fun everyWordHas8DraftCopiesAndUi() { val catalog=LocalizedCatalog(source());for(w in catalog.words())for(l in AppLanguage.entries){val c=catalog.copy(w.id,l);assertTrue(c.meaning.isNotBlank());assertTrue(c.context.isNotBlank());assertTrue(c.exampleMeaning.isNotBlank());assertTrue(c.readingTip.isNotBlank());assertEquals(CopyStatus.DRAFT,c.status);assertTrue(catalog.labels(l).getValue("got").isNotBlank())} }
 @Test fun missingJapaneseExplanationRejectsWholeCatalog() { val json=JSONObject(source());json.getJSONArray("words").getJSONObject(0).getJSONObject("localized").getJSONObject("ja").remove("context");assertThrows(IllegalArgumentException::class.java){LocalizedCatalog(json.toString())} }
 @Test fun englishDoesNotBecomeJapaneseFallback() { val json=JSONObject(source());val copies=json.getJSONArray("words").getJSONObject(0).getJSONObject("localized");copies.put("ja",copies.getJSONObject("en"));assertThrows(IllegalArgumentException::class.java){LocalizedCatalog(json.toString())} }
 @Test fun emptyUiInAllLanguagesCannotPassAsComplete() { val json=JSONObject(source());val ui=json.getJSONObject("ui");for(l in AppLanguage.entries)ui.put(l.tag,JSONObject());assertThrows(IllegalArgumentException::class.java){LocalizedCatalog(json.toString())} }
 @Test fun taxRefundMeaningFixturePreservesTaxAndProductReturnDistinction() {
  val catalog=LocalizedCatalog(File(System.getProperty("catalog.native.fixture")).readText());val id=WordId("113")
  val en=catalog.copy(id,AppLanguage.EN);assertEquals("Tax refund",en.meaning);assertTrue(en.context.contains("eligible purchases"));assertTrue(en.readingTip.contains("not a refund for returning a product"))
  val ja=catalog.copy(id,AppLanguage.JA);assertEquals("税金の払い戻し",ja.meaning);assertTrue(ja.readingTip.contains("商品の返品" ) || ja.readingTip.contains("商品を返品"))
 }
}
