package app.zhuanjing.wallpaper

import org.json.JSONArray
import org.json.JSONObject

/** Version 1 schema remains unchanged so installed libraries survive APK upgrades. */
data class Photo(val id: String, val zoom: Float=1f, val x: Float=0f, val y: Float=0f, val fit: Boolean=false)

object PhotoCodec {
 private fun number(o: JSONObject, name: String, fallback: Float, min: Float, max: Float): Float {
  val value=o.optDouble(name,fallback.toDouble()).toFloat()
  return if(value.isFinite()) value.coerceIn(min,max) else fallback
 }
 fun decode(json: String): List<Photo> = runCatching {
  val a=JSONArray(json)
  (0 until a.length()).mapNotNull { i ->
   val o=a.optJSONObject(i) ?: return@mapNotNull null
   val id=o.optString("id")
   if(!id.matches(Regex("[a-f0-9-]{36}"))) null
   else Photo(id,number(o,"zoom",1f,1f,4f),number(o,"x",0f,-1f,1f),number(o,"y",0f,-1f,1f),o.optBoolean("fit",false))
  }
 }.getOrDefault(emptyList())
 fun encode(photos: List<Photo>): String {
  val a=JSONArray()
  photos.forEach { p -> a.put(JSONObject().put("id",p.id).put("zoom",p.zoom.toDouble()).put("x",p.x.toDouble()).put("y",p.y.toDouble()).put("fit",p.fit)) }
  return a.toString()
 }
}

object SelectionPolicy {
 fun preservedIndex(oldIds: List<String>, newIds: List<String>, oldIndex: Int): Int {
  if(newIds.isEmpty()) return 0
  val selected=oldIds.getOrNull(oldIndex)
  val found=newIds.indexOf(selected)
  return if(found>=0) found else oldIndex.coerceIn(0,newIds.lastIndex)
 }
}
