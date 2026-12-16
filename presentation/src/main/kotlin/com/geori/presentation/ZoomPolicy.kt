package com.geori.presentation
data class ZoomTransform(val scale:Float=1f,val x:Float=0f,val y:Float=0f)
object ZoomPolicy {
    fun change(state:ZoomTransform,factor:Float,panX:Float,panY:Float,centroidX:Float,centroidY:Float,width:Float,height:Float):ZoomTransform {
        require(listOf(state.scale,state.x,state.y,factor,panX,panY,centroidX,centroidY,width,height).all{it.isFinite()})
        require(state.scale in 1f..3f && factor>0 && width>=0 && height>=0)
        val scale=(state.scale*factor).coerceIn(1f,3f)
        if(scale==1f)return ZoomTransform()
        val ratio=scale/state.scale
        val maxX=width*(scale-1)/2;val maxY=height*(scale-1)/2
        return ZoomTransform(scale,((state.x-centroidX)*ratio+centroidX+panX).coerceIn(-maxX,maxX),
            ((state.y-centroidY)*ratio+centroidY+panY).coerceIn(-maxY,maxY))
    }
    fun doubleTap(state:ZoomTransform)=if(state.scale>1f)ZoomTransform()else ZoomTransform(2f)
}
