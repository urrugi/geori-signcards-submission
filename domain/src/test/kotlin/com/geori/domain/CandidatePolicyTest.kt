package com.geori.domain

import java.time.Instant
import java.time.LocalDate
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

class CandidatePolicyTest {
    private val today = LocalDate.of(2026, 10, 21)
    private fun word(id: Int, order: Int = id, category: Category = Category.FOOD, active: Boolean = true) =
        WordDefinition(WordId("$id"), "단어", "daneo", category, order, "예문", "yemun", active)
    private fun progress(id: Int, due: Long, ago: Long = 0) = WordProgress(WordId("$id"), 1,
        Instant.parse("2026-10-20T00:00:00Z").minusSeconds(ago), today.plusDays(due), Rating.GOT)
    private fun select(words: List<WordDefinition>, records: List<WordProgress> = emptyList(),
                       mode: StudyMode = StudyMode.LEARN, category: Category? = null) =
        CandidatePolicy.select(words, records.associateBy { it.wordId }, today, mode, category)
    private fun ids(vararg values: Int) = values.map { WordId("$it") }

    @Test fun `SEL01 and SEL07 count is before ten word cap`() {
        for (n in listOf(0,1,9,10,11)) {
            val result = select((0 until n).map { word(it) })
            assertEquals(n, result.count)
            assertEquals(minOf(n,10), result.selected.size)
            assertEquals(result.selected.size, result.selected.distinct().size)
        }
    }
    @Test fun `SEL02 due then unseen and never future`() {
        val result = select((0..4).map { word(it) }, listOf(progress(0,1),progress(1,0),progress(2,-2)))
        assertEquals(ids(2,1,3,4),result.ids)
    }
    @Test fun `SEL03 equal due uses order then numeric ID`() {
        val result = select(listOf(word(10,0),word(2,0),word(1,1)),
            listOf(progress(10,0),progress(2,0),progress(1,0)))
        assertEquals(ids(2,10,1),result.ids)
    }
    @Test fun `SEL04 unseen is absent progress only`() {
        assertEquals(ids(1,2),select((0..2).map { word(it) },listOf(progress(0,-1)),StudyMode.UNSEEN).ids)
    }
    @Test fun `SEL05 oldest includes future due but excludes unseen`() {
        val result = select((0..3).map { word(it) },listOf(progress(0,4,1),progress(1,0,8),progress(2,-1,8)),StudyMode.OLDEST)
        assertEquals(ids(1,2,0),result.ids)
    }
    @Test fun `SEL06 review includes today and yesterday only`() {
        assertEquals(ids(0,1),select((0..3).map { word(it) },
            listOf(progress(0,-1),progress(1,0),progress(2,1)),StudyMode.REVIEW).ids)
    }
    @Test fun `SEL07 category filters before count and cap`() {
        val result = select((0..11).map { word(it) } + word(20,category=Category.SHOPS),category=Category.FOOD)
        assertEquals(12,result.count); assertEquals(10,result.selected.size)
    }
    @Test fun `SEL08 inactive and unknown IDs excluded`() {
        assertEquals(ids(1),select(listOf(word(0,active=false),word(1)),listOf(progress(0,-1),progress(99,-1))).ids)
    }
}
