package com.neonclickerx

import android.app.Service
import android.content.Intent
import android.graphics.PixelFormat
import android.os.IBinder
import android.view.*
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.graphics.Color
import android.graphics.drawable.GradientDrawable

class FloatingPanelService: Service() {
    private lateinit var wm:WindowManager
    private var view:View?=null
    override fun onBind(intent:Intent?):IBinder?=null
    override fun onStartCommand(intent:Intent?,flags:Int,startId:Int):Int {
        if(view!=null) return START_NOT_STICKY
        wm=getSystemService(WINDOW_SERVICE) as WindowManager
        val type=if(android.os.Build.VERSION.SDK_INT>=26) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY else WindowManager.LayoutParams.TYPE_PHONE
        val box=LinearLayout(this).apply {
            orientation=LinearLayout.VERTICAL; setPadding(12,10,12,10)
            background=GradientDrawable().apply { setColor(Color.rgb(30,30,40)); cornerRadius=24f }
        }
        box.addView(TextView(this).apply { text="NEON X";setTextColor(Color.WHITE);textSize=14f })
        box.addView(Button(this).apply { text="توقف";setOnClickListener { TouchAccessibilityService.instance?.stopAll() } })
        box.addView(Button(this).apply { text="بستن پنل";setOnClickListener { stopSelf() } })
        val params=WindowManager.LayoutParams(WRAP_CONTENT,WRAP_CONTENT,type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,PixelFormat.TRANSLUCENT).apply {
            gravity=Gravity.TOP or Gravity.END; x=20; y=180
        }
        box.setOnTouchListener(object:View.OnTouchListener {
            var sx=0f; var sy=0f; var px=0; var py=0
            override fun onTouch(v:View,e:MotionEvent):Boolean {
                if(e.action==MotionEvent.ACTION_DOWN){sx=e.rawX;sy=e.rawY;px=params.x;py=params.y;return true}
                if(e.action==MotionEvent.ACTION_MOVE){params.x=px+(sx-e.rawX).toInt();params.y=py+(e.rawY-sy).toInt();wm.updateViewLayout(box,params);return true}
                return false
            }
        })
        view=box
        return try { wm.addView(box,params); START_NOT_STICKY } catch (_:Exception) { view=null; stopSelf(); START_NOT_STICKY }
    }
    override fun onDestroy(){view?.let{try{wm.removeView(it)}catch(_:Exception){}};view=null;super.onDestroy()}
}
