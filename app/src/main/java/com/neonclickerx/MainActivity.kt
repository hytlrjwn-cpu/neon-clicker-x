package com.neonclickerx

import android.app.Activity
import android.os.Bundle
import android.content.Intent
import android.provider.Settings
import android.net.Uri
import android.view.*
import android.widget.*
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable

class MainActivity:Activity() {
    private val dark=Color.rgb(13,13,17); private val card=Color.rgb(34,34,43); private val purple=Color.rgb(167,139,250)
    private lateinit var profiles:MutableList<TouchProfile>
    private var selected=0
    private var repeatCount=1
    private lateinit var root:LinearLayout
    private val current get()=profiles[selected]
    override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState)
        val loaded=ProfileStore.load(this);profiles=loaded.first;selected=loaded.second;render()
    }
    private fun render(){
        root=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(18,28,18,18);setBackgroundColor(dark);layoutDirection=View.LAYOUT_DIRECTION_RTL}
        root.addView(text("NEON CLICKER X",26f,Color.WHITE,true,Gravity.CENTER),lp())
        root.addView(text("پنل حرفه‌ای مدیریت لمس",15f,purple,false,Gravity.CENTER),lp())
        val scroll=ScrollView(this);val content=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL}
        scroll.addView(content);root.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))
        content.addView(section("دسترسی‌ها"))
        content.addView(button("فعال‌سازی سرویس لمس") { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) })
        content.addView(button("اجازه پنل شناور و ضبط") {
            if(!Settings.canDrawOverlays(this)) startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
            else toast("مجوز پنل شناور فعال است")
        })
        content.addView(section("پروفایل‌ها"))
        val row=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL}
        val spinner=Spinner(this)
        spinner.adapter=ArrayAdapter(this,android.R.layout.simple_spinner_dropdown_item,profiles.map{it.name})
        spinner.setSelection(selected);spinner.onItemSelectedListener=object:AdapterView.OnItemSelectedListener{
            override fun onNothingSelected(p:AdapterView<*>?){}
            override fun onItemSelected(p:AdapterView<*>?,v:View?,pos:Int,id:Long){if(pos!=selected){selected=pos;persist();render()}}
        }
        row.addView(spinner,LinearLayout.LayoutParams(0,-2,1f))
        row.addView(smallButton("+") { profiles.add(TouchProfile("پروفایل ${profiles.size+1}"));selected=profiles.lastIndex;persist();render() })
        row.addView(smallButton("تغییر نام") { renameProfile() })
        content.addView(row)
        content.addView(section("مدیریت نقاط لمس"))
        current.points.forEachIndexed{index,p->content.addView(pointCard(index,p))}
        content.addView(button("+ افزودن نقطه جدید") {
            current.points.add(TouchPoint("نقطه ${current.points.size+1}",400f,700f,3000,1000));persist();render()
        })
        content.addView(section("ضبط و بازپخش"))
        content.addView(button("شروع ضبط حرکات لمسی") {
            if(!Settings.canDrawOverlays(this)) {toast("ابتدا اجازه پنل شناور را بدهید");return@button}
            startService(Intent(this,RecorderOverlayService::class.java))
            toast("لایه ضبط فعال شد؛ توجه: در زمان ضبط، لمس‌ها به برنامه زیرین نمی‌رسند.")
        })
        content.addView(text("تعداد حرکت‌های ضبط‌شده: ${current.recording.size}",14f,Color.LTGRAY))
        content.addView(button("پخش ضبط فعلی") {
            val svc=TouchAccessibilityService.instance
            if(svc==null) toast("ابتدا سرویس لمس را فعال کنید") else svc.playRecording(current.recording.toList(),repeatCount)
        })
        content.addView(button("پاک کردن ضبط") { current.recording.clear();persist();render() })
        content.addView(section("اجرای خودکار"))
        val repeat=EditText(this).apply{hint="تعداد دور تکرار (۰ = نامحدود)";setText(repeatCount.toString());setTextColor(Color.WHITE);setHintTextColor(Color.GRAY);inputType=android.text.InputType.TYPE_CLASS_NUMBER}
        content.addView(repeat,lp())
        content.addView(button("اجرای پروفایل") {
            repeatCount=(repeat.text.toString().toIntOrNull()?:1).coerceIn(0,100000)
            val svc=TouchAccessibilityService.instance
            if(svc==null) toast("ابتدا سرویس لمس را از تنظیمات فعال کنید")
            else svc.runProfile(current,repeatCount)
        })
        content.addView(button("نمایش پنل شناور") {
            if(!Settings.canDrawOverlays(this)) toast("ابتدا اجازه پنل شناور را فعال کنید")
            else startService(Intent(this,FloatingPanelService::class.java))
        })
        content.addView(button("توقف اضطراری") { TouchAccessibilityService.instance?.stopAll();stopService(Intent(this,FloatingPanelService::class.java));toast("توقف درخواست شد") })
        content.addView(section("آمار"))
        content.addView(text("تعداد لمس‌های اجراشده: ${TouchAccessibilityService.statsTouches}",14f,Color.LTGRAY))
        content.addView(text("تعداد اجرای کامل: ${TouchAccessibilityService.statsRuns}",14f,Color.LTGRAY))
        setContentView(root)
    }
    private fun pointCard(i:Int,p:TouchPoint):View{
        val box=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(14,12,14,12);background=rounded(card,22f)}
        box.addView(text("${p.name}  •  ${if(p.enabled)"فعال" else "غیرفعال"}",18f,Color.WHITE,true))
        box.addView(text("مختصات: X=${p.x.toInt()}  Y=${p.y.toInt()}",13f,Color.LTGRAY))
        box.addView(text("نوع: ${p.action} | نگه‌داشتن: ${p.holdMs}ms | مکث: ${p.pauseMs}ms | تکرار: ${p.repeats}",13f,Color.LTGRAY))
        val r=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL}
        r.addView(smallButton("ویرایش"){editPoint(i)})
        r.addView(smallButton("کپی"){val c=p.copy(name="${p.name} - کپی");current.points.add(i+1,c);persist();render()})
        r.addView(smallButton(if(p.enabled)"خاموش" else "روشن"){p.enabled=!p.enabled;persist();render()})
        r.addView(smallButton("حذف"){current.points.removeAt(i);persist();render()})
        box.addView(r)
        val params=lp();params.bottomMargin=12;box.layoutParams=params;return box
    }
    private fun editPoint(i:Int){
        val p=current.points[i];val form=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(16,0,16,0)}
        fun input(h:String,v:String):EditText {val e=EditText(this).apply{hint=h;setText(v);setTextColor(Color.WHITE);setHintTextColor(Color.GRAY)};form.addView(e,lp());return e}
        val name=input("نام نقطه",p.name);val x=input("مختصات X",p.x.toString());val y=input("مختصات Y",p.y.toString())
        val hold=input("مدت نگه‌داشتن (میلی‌ثانیه)",p.holdMs.toString());val pause=input("مکث (میلی‌ثانیه)",p.pauseMs.toString());val reps=input("تعداد تکرار",p.repeats.toString())
        val action=Spinner(this);action.adapter=ArrayAdapter(this,android.R.layout.simple_spinner_dropdown_item,listOf("نگه‌داشتن","کلیک"));action.setSelection(if(p.action=="کلیک")1 else 0);form.addView(action,lp())
        val enabled=CheckBox(this).apply{text="فعال باشد";isChecked=p.enabled;setTextColor(Color.WHITE)};form.addView(enabled)
        android.app.AlertDialog.Builder(this).setTitle("تنظیمات ${p.name}").setView(form)
            .setPositiveButton("ذخیره"){_,_->
                p.name=name.text.toString().ifBlank{p.name};p.x=x.text.toString().toFloatOrNull()?:p.x;p.y=y.text.toString().toFloatOrNull()?:p.y
                p.holdMs=(hold.text.toString().toLongOrNull()?:p.holdMs).coerceIn(100,60000)
                p.pauseMs=(pause.text.toString().toLongOrNull()?:p.pauseMs).coerceIn(0,600000)
                p.repeats=(reps.text.toString().toIntOrNull()?:1).coerceIn(1,1000)
                p.action=action.selectedItem.toString();p.enabled=enabled.isChecked;persist();render()
            }.setNegativeButton("لغو",null).show()
    }
    private fun renameProfile(){val e=EditText(this).apply{setText(current.name)};android.app.AlertDialog.Builder(this).setTitle("نام پروفایل").setView(e)
        .setPositiveButton("ذخیره"){_,_->current.name=e.text.toString().ifBlank{current.name};persist();render()}.setNegativeButton("لغو",null).show()}
    private fun persist(){ProfileStore.save(this,profiles,selected)}
    private fun section(s:String)=text(s,18f,purple,true).apply{setPadding(0,18,0,8)}
    private fun text(s:String,size:Float,color:Int,bold:Boolean=false,gravity:Int=Gravity.RIGHT)=TextView(this).apply{text=s;textSize=size;setTextColor(color);if(bold)typeface=Typeface.DEFAULT_BOLD;this.gravity=gravity;setPadding(2,7,2,7)}
    private fun button(s:String,on:()->Unit)=Button(this).apply{text=s;setOnClickListener{on()}}
    private fun smallButton(s:String,on:()->Unit)=Button(this).apply{text=s;textSize=12f;setOnClickListener{on()}}
    private fun lp()=LinearLayout.LayoutParams(-1,-2)
    private fun rounded(c:Int,r:Float)=GradientDrawable().apply{setColor(c);cornerRadius=r}
    private fun toast(s:String)=Toast.makeText(this,s,Toast.LENGTH_LONG).show()
}
