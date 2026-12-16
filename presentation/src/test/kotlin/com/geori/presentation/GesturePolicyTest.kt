package com.geori.presentation
import org.junit.Assert.*
import org.junit.Test

class GesturePolicyTest {
    @Test fun thresholdsRespectInclusiveTwentyPercentAndClamps() {
        for((width,threshold) in listOf(200f to 56f,400f to 80f,600f to 90f)) {
            assertEquals(GestureDecision.BELOW_THRESHOLD,GesturePolicy.release(threshold-.01f,0f,width,true))
            assertEquals(GestureDecision.GOT,GesturePolicy.release(threshold,0f,width,true))
            assertEquals(GestureDecision.AGAIN,GesturePolicy.release(-threshold,0f,width,true))
        }
    }
    @Test fun horizontalDominanceAndSlopSeparateVerticalScroll() {
        assertEquals(GestureDecision.BELOW_THRESHOLD,GesturePolicy.capture(9f,0f))
        assertEquals(GestureDecision.VERTICAL,GesturePolicy.capture(114f,100f))
        assertEquals(GestureDecision.HORIZONTAL,GesturePolicy.capture(116f,100f))
        assertEquals(GestureDecision.VERTICAL,GesturePolicy.release(114f,100f,400f,true))
        assertEquals(GestureDecision.TAP,GesturePolicy.release(2f,2f,400f,true))
    }
    @Test fun lockedCancelledAndDisplayClamped() {
        assertEquals(GestureDecision.LOCKED,GesturePolicy.release(200f,0f,400f,false))
        assertEquals(GestureDecision.CANCEL,GesturePolicy.release(200f,0f,400f,true,true))
        assertEquals(160f,GesturePolicy.display(200f));assertEquals(-160f,GesturePolicy.display(-200f))
    }
}
