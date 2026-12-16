package com.geori.domain
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.Assertions.*
class LanguageTest {
 @Test fun `saved choice wins`() { assertEquals(AppLanguage.JA,LocaleSelectionPolicy.select("ja",listOf("en-US"))) }
 @Test fun `Chinese script wins over region`() { assertEquals(AppLanguage.ZH_HANS,LocaleSelectionPolicy.select(null,listOf("zh-Hans-TW")));assertEquals(AppLanguage.ZH_HANT,LocaleSelectionPolicy.select(null,listOf("zh-Hant-CN"))) }
 @Test fun `normalizes supported tags and falls back`() { assertEquals(AppLanguage.JA,LocaleSelectionPolicy.select(null,listOf("ja-JP"))); assertEquals(AppLanguage.ZH_HANT,LocaleSelectionPolicy.select(null,listOf("zh-TW")));assertEquals(AppLanguage.EN,LocaleSelectionPolicy.select(null,listOf("fr-FR")));assertEquals(AppLanguage.ID,LocaleSelectionPolicy.select(null,listOf("in-ID"))) }
}
