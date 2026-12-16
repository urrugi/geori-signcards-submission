package com.geori.presentation
import kotlin.math.abs

enum class GestureDecision { TAP, HORIZONTAL, VERTICAL, BELOW_THRESHOLD, LOCKED, GOT, AGAIN, CANCEL }
object GesturePolicy {
    fun capture(dx:Float,dy:Float):GestureDecision = when {
        maxOf(abs(dx),abs(dy)) < 10f -> GestureDecision.BELOW_THRESHOLD
        abs(dx) >= abs(dy)*1.15f -> GestureDecision.HORIZONTAL
        else -> GestureDecision.VERTICAL
    }
    fun release(dx:Float,dy:Float,width:Float,revealed:Boolean,cancelled:Boolean=false):GestureDecision {
        require(width.isFinite() && width > 0 && dx.isFinite() && dy.isFinite())
        if(cancelled) return GestureDecision.CANCEL
        return when(capture(dx,dy)) {
            GestureDecision.BELOW_THRESHOLD -> GestureDecision.TAP
            GestureDecision.VERTICAL -> GestureDecision.VERTICAL
            else -> when {
                !revealed -> GestureDecision.LOCKED
                abs(dx) < ratingThreshold(width) -> GestureDecision.BELOW_THRESHOLD
                dx > 0 -> GestureDecision.GOT
                else -> GestureDecision.AGAIN
            }
        }
    }
    fun ratingThreshold(width:Float)=(width*.2f).coerceIn(56f,90f)
    fun display(dx:Float)=dx.coerceIn(-160f,160f)
}
