package com.neonclickerx

import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.IBinder
import android.view.*
import android.widget.TextView
import android.graphics.drawable.GradientDrawable

/**
 * لایه ضبط تمام‌صفحه: لمس‌های کاربر را ثبت می‌کند؛ در زمان ضبط، لمس‌ها به برنامه زیرین
 * منتقل نمی‌شوند. کاربر با دکمه پایان ضبط، ثبت را تمام می‌کند.
 */
class RecorderOverlayService: Service() {
    private lateinit var wm:WindowManager
    private var overlay:View?=null
    private val strokes= mutableListOf<RecordedStroke>()
    private var downAt=0L
    private var downX=0f
    private var downY=0f
    override fun onBind(intent:Intent?):IBinder?=null
    override fun onStartCommand(intent:Intent?,flags:Int,startId:Int):Int {
        if(overlay!=null) return START_NOT_STICKY
        wm=getSystemService(WINDOW_SERVICE) as WindowManager
        val type=if(android.os.Build.VERSION.SDK_INT>=26) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY else WindowManager.LayoutParams.TYPE_PHONE
        val panel=TextView(this).apply {
            text="● در حال ضبط لمس‌ها  |  پایان ضبط"
            textSize=16f;setTextColor(Color.WHITE);setPadding(24,18,24,18)
            background=GradientDrawable().apply{setColor(0xDD241D32.toInt());cornerRadius=30f}
            gravity=Gravity.CENTER
        }
        panel.setOnClickListener { finishRecording() }
        val panelParams=WindowManager.LayoutParams(WRAP_CONTENT,WRAP_CONTENT,type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,PixelFormat.TRANSLUCENT).apply {
            gravity=Gravity.TOP or Gravity.CENTER_HORIZONTAL;y=80
        }
        val capture=View(this)
        val captureParams=WindowManager.LayoutParams(MATCH_PARENT,MATCH_PARENT,type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT)
        capture.setBackgroundColor(Color.TRANSPARENT)
        capture.setOnTouchListener { _,e ->
            when(e.action) {
                MotionEvent.ACTION_DOWN -> { downAt=System.currentTimeMillis();downX=e.rawX;downY=e.rawY;true }
                MotionEvent.ACTION_UP -> {
                    strokes.add(RecordedStroke(downX,downY,(System.currentTimeMillis()-downAt).coerceAtLeast(100)))
                    true
                }
                else -> true
            }
        }
        try {
            wm.addView(capture,captureParams);wm.addView(panel,panelParams)
            overlay=panel
            capture.tag="capture"
            panel.tag=capture
        } catch (_:Exception) { stopSelf() }
        return START_NOT_STICKY
    }
    private fun finishRecording() {
        val p=ProfileStore.load(this).first
        val idx=getSharedPreferences("neon_clicker_store",0).getInt("selected",0).coerceIn(0,p.lastIndex)
        p[idx].recording.clear();p[idx].recording.addAll(strokes)
        ProfileStore.save(this,p,idx)
        stopSelf()
    }
    override fun onDestroy() {
        val panel=overlay
        val capture=panel?.tag as? View
        try { if(capture!=null) wm.removeView(capture) } catch(_:Exception){}
        try { if(panel!=null) wm.removeView(panel) } catch(_:Exception){}
        overlay=null
        super.onDestroy()
    }
}
