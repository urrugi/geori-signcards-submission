package com.geori.app
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.lifecycle.ViewModelProvider
import com.geori.domain.StudyMode
import com.geori.presentation.GeoriViewModel

internal fun startStudyForTest(ui:AndroidComposeTestRule<*,MainActivity>,mode:StudyMode){
 ui.waitUntil(15000){ui.onAllNodesWithTag("screen-home").fetchSemanticsNodes().isNotEmpty()}
 ui.runOnUiThread{ViewModelProvider(ui.activity)[GeoriViewModel::class.java].start(mode)}
}
