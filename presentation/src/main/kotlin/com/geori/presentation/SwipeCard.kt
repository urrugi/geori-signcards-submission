package com.geori.presentation

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.LinearEasing
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.layout.*
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import com.geori.domain.Rating
import kotlin.math.abs

@Composable internal fun SwipeCard(cardKey:Any,revealed:Boolean,enabled:Boolean,got:String,again:String,hint:String,zoom:String,
    onRate:(Rating)->Unit,onZoom:()->Unit,content:@Composable (Modifier)->Unit) {
    val density=LocalDensity.current.density
    var dx by remember(cardKey,revealed){mutableFloatStateOf(0f)}
    var showHint by remember(cardKey){mutableStateOf(false)}
    var cardWidth by remember { mutableFloatStateOf(0f) }
    val targetTint=if(revealed && enabled && cardWidth>0f)(dx/GesturePolicy.ratingThreshold(cardWidth)).coerceIn(-1f,1f)else 0f
    // Signed progress passes through neutral when reversing direction. New/locked cards start clean.
    val tint by key(cardKey,revealed,enabled) {
        animateFloatAsState(targetTint,tween(durationMillis=120,easing=LinearEasing),label="swipe-card-tint")
    }
    var root by remember{mutableStateOf<LayoutCoordinates?>(null)}
    var photo by remember{mutableStateOf<LayoutCoordinates?>(null)}
    val rate by rememberUpdatedState(onRate)
    val open by rememberUpdatedState(onZoom)
    Column {
        Box(Modifier.testTag("swipe-card").onGloballyPositioned{root=it;cardWidth=it.size.width/density}.semantics {
            if(revealed && enabled) customActions=listOf(CustomAccessibilityAction(got){rate(Rating.GOT);true},CustomAccessibilityAction(again){rate(Rating.AGAIN);true})
        }.pointerInput(cardKey,revealed,enabled,density) {
            if(!enabled)return@pointerInput
            awaitEachGesture {
                val down=awaitFirstDown(requireUnconsumed=true)
                var captured=false;var vertical=false;var cancelled=false;var totalX=0f;var totalY=0f
                try {
                    while(true) {
                        val event=awaitPointerEvent()
                        val change=event.changes.firstOrNull { it.id==down.id }
                        if(change==null || event.changes.size>1){cancelled=true;break}
                        totalX=(change.position.x-down.position.x)/density
                        totalY=(change.position.y-down.position.y)/density
                        if(change.isConsumed){cancelled=true;break}
                        if(!captured && !vertical) when(GesturePolicy.capture(totalX,totalY)) {
                            GestureDecision.HORIZONTAL -> captured=true
                            GestureDecision.VERTICAL -> vertical=true
                            else -> Unit
                        }
                        if(captured){change.consume();dx=if(revealed)GesturePolicy.display(totalX)else 0f;if(!revealed)showHint=true}
                        if(!change.pressed)break
                    }
                    val decision=GesturePolicy.release(totalX,totalY,size.width/density,revealed,cancelled || vertical)
                    when(decision) {
                        GestureDecision.GOT -> rate(Rating.GOT)
                        GestureDecision.AGAIN -> rate(Rating.AGAIN)
                        GestureDecision.LOCKED -> showHint=true
                        GestureDecision.TAP -> {
                            val parent=root;val image=photo
                            if(parent?.isAttached==true && image?.isAttached==true && parent.localBoundingBoxOf(image).contains(down.position))open()
                        }
                        else -> Unit
                    }
                } finally { dx=0f }
            }
        }) {
            Box(Modifier.graphicsLayer { translationX=dx*density;rotationZ=dx/28f }
                .clip(RoundedCornerShape(8.dp)).drawWithContent {
                    drawContent()
                    // Draw over the photo and body without adding a touch-intercepting overlay.
                    if(tint!=0f)drawRect((if(tint>0f)Color(0xFF16A34A)else Color(0xFFDC2626)).copy(alpha=abs(tint)*.28f))
                }) {
                content(Modifier.onGloballyPositioned{photo=it}.semantics { if(enabled)onClick(label=zoom){open();true} })
            }
            if(revealed && abs(dx)>=10f)Text(if(dx>0)"✓ $got" else "↻ $again",
                Modifier.align(if(dx>0)Alignment.TopEnd else Alignment.TopStart).background(if(dx>0)Color(0xFF006744)else Color(0xFF991B1B)).padding(12.dp).testTag("swipe-feedback").semantics { liveRegion=LiveRegionMode.Polite },color=Color.White)
        }
        if(showHint && !revealed)Text(hint,color=Muted)
    }
}
