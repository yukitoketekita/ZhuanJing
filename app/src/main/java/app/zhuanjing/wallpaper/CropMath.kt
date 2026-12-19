package app.zhuanjing.wallpaper

import kotlin.math.max
import kotlin.math.min

data class Placement(val left: Float, val top: Float, val width: Float, val height: Float)

/** Shared by the editor and wallpaper renderer; anchors stay in [-1, 1]. */
object CropMath {
 fun place(sw: Int, sh: Int, tw: Float, th: Float, zoom: Float, x: Float, y: Float, fit: Boolean): Placement {
  if (sw <= 0 || sh <= 0 || tw <= 0 || th <= 0) return Placement(0f, 0f, 0f, 0f)
  val base = if (fit) min(tw / sw, th / sh) else max(tw / sw, th / sh)
  val scale = base * zoom.coerceIn(1f, 4f)
  val w = sw * scale; val h = sh * scale
  return Placement((tw-w)/2 - x.coerceIn(-1f,1f)*max(0f,w-tw)/2, (th-h)/2-y.coerceIn(-1f,1f)*max(0f,h-th)/2, w, h)
 }
 fun index(current: Int, steps: Long, count: Int): Int = if(count <= 0) 0 else ((current.toLong() + steps).mod(count.toLong())).toInt()
 fun elapsedSteps(now: Long, last: Long, interval: Long): Long = if (interval <= 0 || last <= 0 || now < last) 0 else (now-last)/interval
}
