package com.geori.app

import android.app.Activity
import android.graphics.Bitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import com.geori.presentation.StaminaPurchaseState
import com.geori.testing.MemoryStudyStore
import dagger.hilt.android.testing.*
import java.io.File
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

@HiltAndroidTest
@UninstallModules(StaminaBillingBinding::class)
class UnlimitedStaminaScreenTest {
    @get:Rule(order = 0) val hilt = HiltAndroidRule(this)
    @get:Rule(order = 1) val ui = createAndroidComposeRule<MainActivity>()

    @BindValue @JvmField val billing: StaminaBilling = object : StaminaBilling {
        override val state = MutableStateFlow(StaminaPurchaseState(owned = true))
        override fun isOwned() = state.value.owned
        override fun refresh(restore: Boolean) = Unit
        override fun buy(activity: Activity) = error("The test entitlement is already owned")
    }

    private fun waitFor(tag: String) {
        ui.waitUntil(15000) { ui.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty() }
    }

    @Test fun unlimitedBadgeShowsAndFourDifferentLessonsLeaveTheBalanceUntouched() {
        waitFor("screen-home")
        ui.onNodeWithText("∞").assertIsDisplayed()
        if (InstrumentationRegistry.getArguments().getString("captureUnlimitedHome") == "true") {
            val instrumentation = InstrumentationRegistry.getInstrumentation()
            val screenshot = checkNotNull(instrumentation.uiAutomation.takeScreenshot())
            val destination = File(instrumentation.targetContext.cacheDir, "unlimited-stamina-home.png")
            destination.outputStream().use { check(screenshot.compress(Bitmap.CompressFormat.PNG, 100, it)) }
        }
        val store = ui.activity.studyStore as MemoryStudyStore
        val original = store.changes.value.stamina
        assertEquals(3, original.remaining)
        val lessons = listOf("food-find", "food-order", "food-meals", "safety-help")
        for ((index, lesson) in lessons.withIndex()) {
            ui.onNodeWithText("∞").assertIsDisplayed()
            ui.onNodeWithTag("open-lessons").performScrollTo().performClick()
            waitFor("screen-lessons")
            ui.onNodeWithTag("lesson-list").performScrollToNode(hasTestTag("lesson-$lesson"))
            ui.onNodeWithTag("lesson-start-$lesson").performScrollTo().performClick()
            if (index > 0) {
                waitFor("replace-confirm")
                ui.onNodeWithTag("replace-confirm").performClick()
            }
            waitFor("screen-study")
            assertEquals(lesson, store.changes.value.session?.business?.lessonId)
            assertEquals(original, store.changes.value.stamina)
            ui.onNodeWithTag("study-close").performClick()
            ui.onNodeWithTag("pause-confirm").performClick()
            waitFor("screen-home")
        }
    }
}
