package com.geori.app
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.geori.application.*
import com.geori.testing.MemoryStudyStore
import dagger.hilt.android.testing.*
import javax.inject.Inject
import org.junit.*
@HiltAndroidTest class SwipeTintTest {
 @get:Rule(order=0) val hilt=HiltAndroidRule(this)
 @get:Rule(order=1) val ui=createAndroidComposeRule<MainActivity>()
 @Inject lateinit var store:StudyUnitOfWork
 @Before fun inject(){hilt.inject()}
 // Sample the card body, below the photo. Compare channels rather than exact pixels/fonts.
 private fun greenMinusRed():Float {
  val pixels=ui.onNodeWithTag("swipe-card").captureToImage().toPixelMap()
  var sum=0f;var count=0
  for(y in (pixels.height*.80f).toInt() until (pixels.height*.93f).toInt() step 3)
   for(x in (pixels.width*.4f).toInt() until (pixels.width*.6f).toInt() step 3){val c=pixels[x,y];sum+=c.green-c.red;count++}
  return sum/count
 }
 private fun settle(){ui.mainClock.advanceTimeBy(240);ui.waitForIdle()}
 @Test fun wholeCardGraduallyTurnsGreenOrRedAndClearsOnCancelAndNextCard(){
  ui.waitUntil(15000){ui.onAllNodesWithTag("screen-home").fetchSemanticsNodes().isNotEmpty()}
  startStudyForTest(ui,com.geori.domain.StudyMode.UNSEEN)
  ui.waitUntil(5000){ui.onAllNodesWithTag("screen-study").fetchSemanticsNodes().isNotEmpty()}
  ui.onNodeWithTag("swipe-card").performScrollTo()
  ui.mainClock.autoAdvance=false
  try {
   ui.onNodeWithTag("swipe-card").performTouchInput{down(Offset(width*.5f,height*.75f));moveTo(Offset(width*.72f,height*.75f))}
   settle();Assert.assertTrue("unrevealed card stays neutral",kotlin.math.abs(greenMinusRed())<.035f)
   ui.onNodeWithTag("swipe-card").performTouchInput{cancel()};settle()
   ui.mainClock.autoAdvance=true
   ui.onNodeWithTag("reveal-meaning").performClick()
   ui.waitUntil(5000){ui.onAllNodesWithTag("word-meaning").fetchSemanticsNodes().isNotEmpty()}
   ui.mainClock.autoAdvance=false;settle()
   ui.onNodeWithTag("swipe-card").performScrollTo()
   // The revealed sign plate is yellow. Measure tint relative to its neutral palette,
   // rather than assuming that every untinted card is white.
   val neutral=greenMinusRed()
   ui.onNodeWithTag("swipe-card").performTouchInput{down(Offset(width*.5f,height*.75f));moveTo(Offset(width*.60f,height*.75f))}
   settle();val light=greenMinusRed();Assert.assertTrue("right drag tints the card green",light-neutral>.035f)
   ui.onNodeWithTag("swipe-card").performTouchInput{moveTo(Offset(width*.72f,height*.75f))}
   settle();Assert.assertTrue("green grows with distance",greenMinusRed()>light+.025f)
   ui.onNodeWithTag("swipe-card").performTouchInput{cancel()};settle()
   Assert.assertTrue("cancel removes tint",kotlin.math.abs(greenMinusRed()-neutral)<.035f)
   Assert.assertTrue((store as MemoryStudyStore).changes.value.progress.isEmpty())
   ui.onNodeWithTag("swipe-card").performTouchInput{down(Offset(width*.5f,height*.75f));moveTo(Offset(width*.40f,height*.75f))}
   settle();val red=greenMinusRed();Assert.assertTrue("left drag tints the card red",red-neutral<-.035f)
   ui.onNodeWithTag("swipe-card").performTouchInput{moveTo(Offset(width*.28f,height*.75f))}
   settle();Assert.assertTrue("red grows with distance",greenMinusRed()<red-.025f)
   ui.onNodeWithTag("swipe-card").performTouchInput{moveTo(Offset(width*.72f,height*.75f))}
   settle();Assert.assertTrue("reversing direction changes red to green",greenMinusRed()-neutral>.05f)
   ui.onNodeWithTag("swipe-card").performTouchInput{up()};settle()
   ui.mainClock.autoAdvance=true
   ui.waitUntil(5000){(store as MemoryStudyStore).changes.value.progress.size==1}
   ui.onNodeWithTag("swipe-card").performScrollTo();ui.waitForIdle()
   Assert.assertTrue("next card does not inherit tint",kotlin.math.abs(greenMinusRed())<.035f)
  }finally{ui.mainClock.autoAdvance=true}
 }
}
