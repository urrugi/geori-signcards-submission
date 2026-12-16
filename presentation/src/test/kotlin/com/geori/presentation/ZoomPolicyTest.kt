package com.geori.presentation
import org.junit.Assert.*
import org.junit.Test
class ZoomPolicyTest {
    @Test fun scaleAndPanAreBoundedAndOneScaleHasNoPan() {
        assertEquals(ZoomTransform(3f,400f,-600f),ZoomPolicy.change(ZoomTransform(),9f,999f,-999f,0f,0f,400f,600f))
        assertEquals(ZoomTransform(),ZoomPolicy.change(ZoomTransform(2f,100f,100f),.1f,40f,40f,0f,0f,400f,600f))
    }
    @Test fun doubleTapTogglesOneAndTwoAndResetsPan() {
        assertEquals(ZoomTransform(2f),ZoomPolicy.doubleTap(ZoomTransform()))
        assertEquals(ZoomTransform(),ZoomPolicy.doubleTap(ZoomTransform(2f,20f,30f)))
    }
    @Test fun pinchPreservesCentroidAnchor() {
        assertEquals(ZoomTransform(2f,-50f,-80f),ZoomPolicy.change(ZoomTransform(),2f,0f,0f,50f,80f,400f,600f))
    }
}
