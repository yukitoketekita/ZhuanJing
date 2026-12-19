package app.zhuanjing.wallpaper

import android.graphics.Bitmap
import androidx.core.graphics.createBitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color as AndroidColor
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.util.LruCache
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

internal class PreviewBitmaps(private val store: SceneStore) {
 private val cache=object: LruCache<String,Bitmap>(16*1024*1024) {
  override fun sizeOf(key: String,value: Bitmap)=value.allocationByteCount
 }
 fun frame(photo: Photo?,portrait: Boolean): SceneFrame {
  val bitmap=photo?.let { item -> cache.get(item.id) ?: loadBitmap(store.file(item),640)?.also { cache.put(item.id,it) } }
  return SceneFrame(photo,bitmap,portrait)
 }
}

/** The large preview uses exactly the wallpaper's renderer, easing and duration. */
@Composable internal fun ScenePreview(
 photo: Photo?,photos: List<Photo>,portrait: Boolean,store: SceneStore,
 effect: Transition,duration: Int,replayToken: Int,modifier: Modifier=Modifier
) {
 val cache=remember(store) { PreviewBitmaps(store) }
 val paint=remember { Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG) }
 var dimensions by remember { mutableStateOf(IntSize.Zero) }
 var motion by remember { mutableStateOf<SceneMotion?>(null) }
 var lastReplay by remember { mutableIntStateOf(replayToken) }
 LaunchedEffect(photo,portrait,replayToken) {
  val rehearse=replayToken!=lastReplay
  lastReplay=replayToken
  val selected=withContext(Dispatchers.IO) { runCatching { cache.frame(photo,portrait) }.getOrNull() } ?: return@LaunchedEffect
  // Keep the last complete presentation if a removed/unreadable file cannot be decoded.
  if(photo!=null && selected.bitmap==null) return@LaunchedEffect
  suspend fun show(next: SceneFrame) {
   val transition=motion?.to(next,effect,dimensions.width,dimensions.height,paint,1024) ?: SceneMotion(next)
   motion=transition
   if(!transition.running) return
   val start=withFrameNanos { it }
   do {
    val elapsed=withFrameNanos { it-start }/1_000_000L
    motion=transition.at(TransitionMath.progress(elapsed,duration))
   } while(motion?.running==true)
  }
  show(selected)
  if(rehearse) {
   val other=photos.firstOrNull { it.id!=photo?.id }
   val demonstration=withContext(Dispatchers.IO) {
    if(other!=null) runCatching { cache.frame(other,portrait) }.getOrNull()?.takeIf { it.bitmap!=null } else null
   } ?: demonstrationFrame(portrait,photo!=null)
   show(demonstration)
   delay(if(effect==Transition.CUT) 450 else 180)
   show(selected)
  }
 }
 Canvas(modifier.onSizeChanged { dimensions=it }.semantics { contentDescription="壁纸与切换效果预览" }) {
  drawIntoCanvas { canvas ->
   val scene=motion ?: SceneMotion(SceneFrame(null,null,portrait))
   scene.draw(canvas.nativeCanvas,size.width,size.height,paint)
  }
 }
}

private fun demonstrationFrame(portrait: Boolean,hasPhoto: Boolean): SceneFrame {
 if(hasPhoto) return SceneFrame(null,null,portrait)
 val bitmap=createBitmap(if(portrait) 320 else 480,if(portrait) 480 else 320,Bitmap.Config.ARGB_8888)
 val canvas=AndroidCanvas(bitmap)
 val paint=Paint(Paint.ANTI_ALIAS_FLAG).apply {
  shader=LinearGradient(0f,0f,bitmap.width.toFloat(),bitmap.height.toFloat(),AndroidColor.rgb(48,64,102),AndroidColor.rgb(166,182,201),Shader.TileMode.CLAMP)
 }
 canvas.drawPaint(paint);paint.shader=null;paint.color=AndroidColor.rgb(238,216,184)
 canvas.drawCircle(bitmap.width*.28f,bitmap.height*.32f,bitmap.width*.15f,paint)
 return SceneFrame(Photo("__effect_demo",fit=true),bitmap,portrait)
}
