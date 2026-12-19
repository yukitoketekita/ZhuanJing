package app.zhuanjing.wallpaper

import android.graphics.*

internal data class SceneFrame(val photo: Photo?,val bitmap: Bitmap?,val portrait: Boolean)

internal object ScenePainter {
 fun draw(canvas: Canvas,frame: SceneFrame,width: Float,height: Float,paint: Paint) {
  val viewport=canvas.save()
  canvas.clipRect(0f,0f,width,height)
  try {
  paint.alpha=255;paint.shader=null;paint.xfermode=null;paint.color=Color.rgb(16,23,19)
  canvas.drawRect(0f,0f,width,height,paint)
  val bitmap=frame.bitmap;val photo=frame.photo
  if(bitmap!=null && photo!=null) {
   val p=CropMath.place(bitmap.width,bitmap.height,width,height,photo.zoom,photo.x,photo.y,photo.fit)
   canvas.drawBitmap(bitmap,null,RectF(p.left,p.top,p.left+p.width,p.top+p.height),paint)
  } else {
   paint.shader=LinearGradient(0f,0f,width,height,intArrayOf(Color.rgb(35,68,54),Color.rgb(125,158,123),Color.rgb(217,219,179)),null,Shader.TileMode.CLAMP)
   canvas.drawRect(0f,0f,width,height,paint);paint.shader=null
   paint.color=Color.rgb(232,217,165);canvas.drawCircle(width*.72f,height*.27f,width*.13f,paint)
   paint.color=Color.rgb(39,79,63);canvas.drawOval(-width*.4f,height*.58f,width*1.1f,height*1.3f,paint)
  }
  } finally { canvas.restoreToCount(viewport) }
 }
 fun transition(canvas: Canvas,old: SceneFrame?,next: SceneFrame,width: Float,height: Float,paint: Paint,effect: Transition,p: Float) {
  if(old==null || effect==Transition.CUT || p>=1f) { draw(canvas,next,width,height,paint);return }
  canvas.drawColor(Color.rgb(16,23,19))
  when(effect) {
   Transition.CUT -> draw(canvas,next,width,height,paint)
   Transition.FADE,Transition.ZOOM -> {
    draw(canvas,old,width,height,paint)
    val checkpoint=canvas.saveLayerAlpha(0f,0f,width,height,TransitionMath.alpha(p))
    if(effect==Transition.ZOOM) {
     val scale=TransitionMath.incomingScale(p);canvas.scale(scale,scale,width/2,height/2)
    }
    draw(canvas,next,width,height,paint);canvas.restoreToCount(checkpoint)
   }
   Transition.SLIDE -> {
    var checkpoint=canvas.save();canvas.translate(-width*p,0f);draw(canvas,old,width,height,paint);canvas.restoreToCount(checkpoint)
    checkpoint=canvas.save();canvas.translate(width*(1-p),0f);draw(canvas,next,width,height,paint);canvas.restoreToCount(checkpoint)
   }
   Transition.WIPE -> {
    draw(canvas,old,width,height,paint)
    val checkpoint=canvas.saveLayer(0f,0f,width,height,null)
    draw(canvas,next,width,height,paint)
    // A feathered mask avoids a hard moving seam. Endpoints remain exact.
    val feather=width*.12f
    val edge=p*(width+feather)-feather
    paint.shader=LinearGradient(edge,0f,edge+feather,0f,Color.WHITE,Color.TRANSPARENT,Shader.TileMode.CLAMP)
    paint.xfermode=PorterDuffXfermode(PorterDuff.Mode.DST_IN)
    canvas.drawRect(0f,0f,width,height,paint)
    paint.xfermode=null;paint.shader=null
    canvas.restoreToCount(checkpoint)
   }
  }
 }
}
