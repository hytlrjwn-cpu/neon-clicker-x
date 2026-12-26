package com.neonclickerx

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent

class TouchAccessibilityService : AccessibilityService() {
    private val handler=Handler(Looper.getMainLooper())
    @Volatile private var running=false
    override fun onServiceConnected() { super.onServiceConnected(); instance=this }
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() { stopAll() }

    fun runProfile(profile: TouchProfile, loops: Int) {
        if(running) return
        running=true
        val queue=profile.points.filter { it.enabled }
        if(queue.isEmpty()) { running=false; return }
        var loop=0
        fun nextPoint(index:Int) {
            if(!running) return
            if(index>=queue.size) {
                loop++
                if(loops>0 && loop>=loops) { running=false; statsRuns++; return }
                nextPoint(0); return
            }
            val p=queue[index]
            var n=0
            fun one() {
                if(!running) return
                if(n>=p.repeats.coerceIn(1,1000)) {
                    handler.postDelayed({ nextPoint(index+1) },p.pauseMs.coerceIn(0,600000)); return
                }
                n++
                val path=Path().apply { moveTo(p.x,p.y) }
                val duration=if(p.action=="کلیک") 100L else p.holdMs.coerceIn(100,60000)
                val stroke=GestureDescription.StrokeDescription(path,0,duration)
                val gesture=GestureDescription.Builder().addStroke(stroke).build()
                dispatchGesture(gesture,object:GestureResultCallback(){
                    override fun onCompleted(gestureDescription:GestureDescription?) {
                        statsTouches++
                        handler.postDelayed({ one() }, if(p.action=="کلیک") p.pauseMs.coerceIn(0,600000) else 50L)
                    }
                    override fun onCancelled(gestureDescription:GestureDescription?) {
                        if(running) handler.postDelayed({one()},100)
                    }
                },handler)
            }
            one()
        }
        nextPoint(0)
    }

    fun playRecording(strokes: List<RecordedStroke>, loops: Int=1) {
        if(running || strokes.isEmpty()) return
        running=true
        var loop=0
        fun next(i:Int) {
            if(!running) return
            if(i>=strokes.size) {
                loop++
                if(loops>0 && loop>=loops) { running=false; statsRuns++; return }
                next(0); return
            }
            val s=strokes[i]
            val path=Path().apply { moveTo(s.x,s.y) }
            val gesture=GestureDescription.Builder().addStroke(
                GestureDescription.StrokeDescription(path,0,s.durationMs.coerceIn(100,60000))).build()
            dispatchGesture(gesture,object:GestureResultCallback(){
                override fun onCompleted(gestureDescription:GestureDescription?) {
                    statsTouches++; handler.postDelayed({next(i+1)},80)
                }
                override fun onCancelled(gestureDescription:GestureDescription?) { stopAll() }
            },handler)
        }
        next(0)
    }

    fun stopAll() {
        running=false
        handler.removeCallbacksAndMessages(null)
    }
    override fun onDestroy() { stopAll(); if(instance===this) instance=null; super.onDestroy() }
    companion object {
        var instance:TouchAccessibilityService?=null
        @Volatile var statsTouches=0L
        @Volatile var statsRuns=0L
    }
}
