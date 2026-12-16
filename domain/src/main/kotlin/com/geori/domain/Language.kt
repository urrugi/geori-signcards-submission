package com.geori.domain
enum class AppLanguage(val tag: String, val nativeName: String, val englishName: String) {
 ZH_HANS("zh-Hans","简体中文","Simplified Chinese"), JA("ja","日本語","Japanese"), ZH_HANT("zh-Hant","繁體中文","Traditional Chinese"), EN("en","English","English"), FIL("fil","Filipino","Filipino"), VI("vi","Tiếng Việt","Vietnamese"), ID("id","Bahasa Indonesia","Indonesian"), TH("th","ไทย","Thai");
 companion object { fun fromTag(tag: String): AppLanguage? = entries.find { it.tag==tag } }
}
data class ConceptDefinition(val wordId: WordId, val korean: String, val scene: Category, val version: Int=1)
object LocaleSelectionPolicy {
 fun select(saved: String?, deviceTags: List<String>): AppLanguage {
  saved?.let { AppLanguage.fromTag(it) }?.let { return it }
  return deviceTags.firstNotNullOfOrNull { normalize(it) } ?: AppLanguage.EN
 }
 private fun normalize(tag: String): AppLanguage? {
  val parts=tag.replace('_','-').lowercase().split('-')
  if(parts.firstOrNull()=="zh") return when {
   "hans" in parts -> AppLanguage.ZH_HANS
   "hant" in parts -> AppLanguage.ZH_HANT
   parts.any{it in listOf("tw","hk","mo")} -> AppLanguage.ZH_HANT
   else -> AppLanguage.ZH_HANS
  }
  val language=when(parts.firstOrNull()) { "in"->"id";"tl"->"fil";else->parts.firstOrNull() }
  return AppLanguage.entries.find { it.tag==language }
 }
}
