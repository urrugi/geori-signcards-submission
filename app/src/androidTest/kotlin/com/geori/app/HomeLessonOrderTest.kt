package com.geori.app

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.geori.application.StudyStore
import com.geori.domain.*
import com.geori.testing.MemoryStudyStore
import dagger.hilt.android.testing.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

@HiltAndroidTest class HomeLessonOrderTest {
    @get:Rule(order = 0) val hilt = HiltAndroidRule(this)
    @get:Rule(order = 1) val ui = createAndroidComposeRule<MainActivity>()
    private fun waitFor(tag: String) {
        ui.waitUntil(15000) { ui.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty() }
    }

    @Test fun homeStartsFirstIncompleteAndResumesWithoutSpendingAgain() {
        waitFor("screen-home")
        val store = ui.activity.studyStore as MemoryStudyStore
        val lessons = runBlocking { ui.activity.queries.load() }.lessons.sortedBy { it.order }
        runBlocking {
            store.transact { write(read().copy(version = read().version + 1, completedLessonIds = setOf(lessons[0].id))) }
        }
        val title = runBlocking { ui.activity.queries.load() }.text(
            runBlocking { ui.activity.preferences.initialize() }.language, lessons[1].titleKey)
        ui.waitUntil(10000) { ui.onAllNodesWithText(title).fetchSemanticsNodes().isNotEmpty() }
        ui.onNodeWithTag("home-start").performScrollTo().performClick()
        waitFor("screen-study")
        assertEquals(lessons[1].id, store.changes.value.session?.business?.lessonId)
        val stamina = store.changes.value.stamina
        ui.onNodeWithTag("study-close").performClick()
        ui.onNodeWithTag("pause-confirm").performClick()
        waitFor("resume-study")
        ui.activityRule.scenario.recreate()
        waitFor("resume-study")
        ui.onNodeWithTag("resume-study").performScrollTo().performClick()
        waitFor("screen-study")
        assertEquals(stamina, store.changes.value.stamina)
        assertEquals(lessons[1].id, store.changes.value.session?.business?.lessonId)
    }

    @Test fun allCompletedOpensLessonsWithoutStartingAnotherSession() {
        waitFor("screen-home")
        val store = ui.activity.studyStore as MemoryStudyStore
        val lessons = runBlocking { ui.activity.queries.load() }.lessons
        runBlocking {
            store.transact { write(StudyStore(version = read().version + 1, completedLessonIds = lessons.map { it.id }.toSet())) }
        }
        waitFor("home-all-lessons")
        val before = store.changes.value
        ui.onNodeWithTag("home-all-lessons").performScrollTo().performClick()
        waitFor("screen-lessons")
        assertEquals(before, store.changes.value)
    }
}
