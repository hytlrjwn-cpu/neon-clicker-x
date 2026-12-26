package com.neonclickerx

import org.json.JSONArray
import org.json.JSONObject

data class TouchPoint(
    var name: String,
    var x: Float,
    var y: Float,
    var holdMs: Long = 1000,
    var pauseMs: Long = 500,
    var repeats: Int = 1,
    var enabled: Boolean = true,
    var action: String = "نگه‌داشتن"
)

data class RecordedStroke(
    var x: Float,
    var y: Float,
    var durationMs: Long
)

data class TouchProfile(
    var name: String,
    var points: MutableList<TouchPoint> = mutableListOf(),
    var recording: MutableList<RecordedStroke> = mutableListOf()
)

object ProfileStore {
    private const val PREFS = "neon_clicker_store"
    private const val KEY = "profiles"
    fun save(context: android.content.Context, profiles: List<TouchProfile>, selected: Int) {
        val arr = JSONArray()
        profiles.forEach { p ->
            val o = JSONObject().put("name", p.name)
            val pts = JSONArray()
            p.points.forEach { t ->
                pts.put(JSONObject().put("name",t.name).put("x",t.x).put("y",t.y)
                    .put("hold",t.holdMs).put("pause",t.pauseMs).put("repeats",t.repeats)
                    .put("enabled",t.enabled).put("action",t.action))
            }
            val rec = JSONArray()
            p.recording.forEach { rec.put(JSONObject().put("x",it.x).put("y",it.y).put("duration",it.durationMs)) }
            o.put("points",pts).put("recording",rec)
            arr.put(o)
        }
        context.getSharedPreferences(PREFS,0).edit().putString(KEY,arr.toString())
            .putInt("selected",selected).apply()
    }
    fun load(context: android.content.Context): Pair<MutableList<TouchProfile>,Int> {
        val prefs=context.getSharedPreferences(PREFS,0)
        val raw=prefs.getString(KEY,null) ?: return mutableListOf(TouchProfile("پروفایل اصلی",
            mutableListOf(TouchPoint("نقطه ۱",400f,700f,10000,2000)),
            mutableListOf())).let { it to 0 }
        return try {
            val arr=JSONArray(raw); val out= mutableListOf<TouchProfile>()
            for(i in 0 until arr.length()) {
                val o=arr.getJSONObject(i); val pts= mutableListOf<TouchPoint>()
                val pa=o.optJSONArray("points") ?: JSONArray()
                for(j in 0 until pa.length()) {
                    val q=pa.getJSONObject(j)
                    pts.add(TouchPoint(q.optString("name","نقطه ${j+1}"),q.optDouble("x",400.0).toFloat(),
                        q.optDouble("y",700.0).toFloat(),q.optLong("hold",1000),q.optLong("pause",500),
                        q.optInt("repeats",1),q.optBoolean("enabled",true),q.optString("action","نگه‌داشتن")))
                }
                val rec= mutableListOf<RecordedStroke>(); val ra=o.optJSONArray("recording") ?: JSONArray()
                for(j in 0 until ra.length()) { val q=ra.getJSONObject(j); rec.add(RecordedStroke(
                    q.optDouble("x",0.0).toFloat(),q.optDouble("y",0.0).toFloat(),q.optLong("duration",500))) }
                out.add(TouchProfile(o.optString("name","پروفایل"),pts,rec))
            }
            if(out.isEmpty()) out.add(TouchProfile("پروفایل اصلی"))
            out to prefs.getInt("selected",0).coerceIn(0,out.lastIndex)
        } catch (_: Exception) { mutableListOf(TouchProfile("پروفایل اصلی")) to 0 }
    }
}
