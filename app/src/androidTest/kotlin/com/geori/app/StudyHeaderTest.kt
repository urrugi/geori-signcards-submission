package com.geori.app
import androidx.compose.foundation.layout.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.geori.presentation.*
import org.junit.*

class StudyHeaderTest {
 @get:Rule val ui=createComposeRule()
 @Test fun longFilipinoTitleKeepsUndoInside320dpViewport(){
  ui.setContent{GeoriTheme{Box(Modifier.width(320.dp)){StudyHeader("Mga salitang hindi pa naaral","Isara","I-undo",false,true,{}, {})}}}
  val header=ui.onNodeWithTag("study-header").fetchSemanticsNode().boundsInRoot
  val undo=ui.onNodeWithTag("study-undo").fetchSemanticsNode().boundsInRoot
  Assert.assertTrue("Undo must stay inside the header",undo.right<=header.right)
  Assert.assertTrue("Undo must retain a touch target",undo.width>=48*ui.density.density)
 }
}
