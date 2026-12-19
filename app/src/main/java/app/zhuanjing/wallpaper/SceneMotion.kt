package app.zhuanjing.wallpaper

import android.graphics.Bitmap
import androidx.core.graphics.createBitmap
import android.graphics.Canvas
import android.graphics.Paint
import kotlin.math.max

/** A complete presentation. A new photo is only installed after its pixels are ready. */
internal data class SceneMotion(
 val target: SceneFrame,
 val previous: SceneFrame?=null,
 val effect: Transition=Transition.CUT,
 val progress: Float=1f
) {
 val running: Boolean get()=previous!=null && effect!=Transition.CUT && progress<1f
 fun draw(canvas: Canvas,width: Float,height: Float,paint: Paint) =
  ScenePainter.transition(canvas,previous,target,width,height,paint,effect,progress)

 fun at(value: Float): SceneMotion = if(value>=1f) SceneMotion(target) else copy(progress=value.coerceIn(0f,1f))

 /** Retarget from the last visible blend, including during rapid repeated taps. */
 fun to(next: SceneFrame,transition: Transition,width: Int,height: Int,paint: Paint,maxEdge: Int): SceneMotion {
  if(!running && target==next) return this
  if(transition==Transition.CUT || target.portrait!=next.portrait) return SceneMotion(next)
  val old=if(running && width>0 && height>0) snapshot(width,height,paint,maxEdge) else target
  return SceneMotion(next,old,transition,0f)
 }

 private fun snapshot(width: Int,height: Int,paint: Paint,maxEdge: Int): SceneFrame {
  val scale=(maxEdge.toFloat()/max(width,height)).coerceAtMost(1f)
  val bitmap=createBitmap(max(1,(width*scale).toInt()),max(1,(height*scale).toInt()),Bitmap.Config.ARGB_8888)
  val canvas=Canvas(bitmap)
  canvas.scale(bitmap.width.toFloat()/width,bitmap.height.toFloat()/height)
  draw(canvas,width.toFloat(),height.toFloat(),paint)
  // Transient pixels only: this synthetic photo is never written to SceneStore.
  return SceneFrame(Photo("__visible_frame",fit=true),bitmap,target.portrait)
 }
}
