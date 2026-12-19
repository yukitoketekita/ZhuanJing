package app.zhuanjing.wallpaper

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.net.Uri
import android.os.Build
import androidx.exifinterface.media.ExifInterface
import androidx.core.content.edit
import java.io.File
import java.util.UUID
import kotlin.math.max

class SceneStore(context: Context) {
 private val context = context.applicationContext
 val prefs = this.context.getSharedPreferences("scenes", Context.MODE_PRIVATE)
 val directory: File get() = File(context.filesDir,"images").apply { mkdirs() }
 fun file(photo: Photo) = File(directory,photo.id + ".jpg")
 private fun key(portrait: Boolean) = if(portrait) "portrait" else "landscape"
 fun photos(portrait: Boolean): List<Photo> = PhotoCodec.decode(prefs.getString(key(portrait),"[]") ?: "[]").filter { file(it).isFile }
 fun save(portrait: Boolean, photos: List<Photo>) {
  val old=this.photos(portrait)
  val oldIndex=index(portrait,old.size)
  val next=SelectionPolicy.preservedIndex(old.map { it.id },photos.map { it.id },oldIndex)
  val same=old.getOrNull(oldIndex)?.id == photos.getOrNull(next)?.id
  val at=if(same && lastAt(portrait)>0) lastAt(portrait) else System.currentTimeMillis()
  prefs.edit { putString(key(portrait),PhotoCodec.encode(photos));putInt(key(portrait)+"Index",next);putLong(key(portrait)+"At",at) }
 }
 fun select(portrait: Boolean, photo: Photo) {
  val index=photos(portrait).indexOfFirst { it.id==photo.id }
  if(index>=0) prefs.edit { putInt(key(portrait)+"Index",index);putLong(key(portrait)+"At",System.currentTimeMillis()) }
 }
 fun update(portrait: Boolean, photo: Photo) = save(portrait,photos(portrait).map { if(it.id==photo.id) photo else it })
 fun remove(portrait: Boolean, photo: Photo) {
  save(portrait, photos(portrait).filterNot { it.id==photo.id })
  file(photo).delete()
 }
 fun index(portrait: Boolean, count: Int) = CropMath.index(prefs.getInt(key(portrait)+"Index",0),0,count)
 fun advance(portrait: Boolean, steps: Long=1, at: Long=System.currentTimeMillis()) {
  val count=photos(portrait).size
  prefs.edit { putInt(key(portrait)+"Index",CropMath.index(index(portrait,count),steps,count));putLong(key(portrait)+"At",at) }
 }
 fun lastAt(portrait: Boolean)=prefs.getLong(key(portrait)+"At",0L)
 val intervalMinutes: Int get()=prefs.getInt("interval",30).coerceIn(1,1440)
 val timerEnabled: Boolean get()=prefs.getBoolean("timer",false)
 fun setTimer(enabled: Boolean, minutes: Int=intervalMinutes) {
  val now=System.currentTimeMillis()
  prefs.edit { putBoolean("timer",enabled);putInt("interval",minutes);putLong("portraitAt",now);putLong("landscapeAt",now) }
 }
 val transition: Transition get()=Transition.entries.firstOrNull { it.name==prefs.getString("transition","FADE") } ?: Transition.FADE
 val transitionMillis: Int get()=prefs.getInt("transitionMillis",650).coerceIn(200,1500)
 fun setTransition(effect: Transition) { prefs.edit { putString("transition",effect.name) } }
 fun setTransitionMillis(millis: Int) { prefs.edit { putInt("transitionMillis",millis.coerceIn(200,1500)) } }
 val keepAliveEnabled: Boolean get()=prefs.getBoolean("keepAlive",false)
 fun setKeepAlive(enabled: Boolean) { prefs.edit { putBoolean("keepAlive",enabled) } }
 val hideRecents: Boolean get()=prefs.getBoolean("hideRecents",true)
 fun setHideRecents(enabled: Boolean) { prefs.edit { putBoolean("hideRecents",enabled) } }
 /** Decode and normalize pixels; never retain the original URI or metadata. */
 fun import(uri: Uri): Photo {
  val bitmap = if(Build.VERSION.SDK_INT >= 28) {
   ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver,uri)) { decoder, info, _ ->
    decoder.allocator=ImageDecoder.ALLOCATOR_SOFTWARE
    val scale=(2560f/max(info.size.width, info.size.height)).coerceAtMost(1f)
    decoder.setTargetSize(max(1,(info.size.width*scale).toInt()),max(1,(info.size.height*scale).toInt()))
   }
  } else {
   val options=BitmapFactory.Options().apply { inJustDecodeBounds=true }
   context.contentResolver.openInputStream(uri).use { BitmapFactory.decodeStream(it,null,options) }
   require(options.outWidth > 0 && options.outHeight > 0) { "无法识别图片" }
   var sample=1; while(max(options.outWidth,options.outHeight)/sample > 2560) sample*=2
   val decoded=context.contentResolver.openInputStream(uri).use { BitmapFactory.decodeStream(it,null,BitmapFactory.Options().apply { inSampleSize=sample }) } ?: error("无法读取图片")
   val orientation=context.contentResolver.openInputStream(uri).use { stream -> if(stream==null) 1 else ExifInterface(stream).getAttributeInt(ExifInterface.TAG_ORIENTATION,1) }
   val matrix=Matrix().apply { when(orientation) {
    2 -> setScale(-1f,1f); 3 -> setRotate(180f); 4 -> setScale(1f,-1f)
    5 -> { setRotate(90f); postScale(-1f,1f) }; 6 -> setRotate(90f)
    7 -> { setRotate(270f); postScale(-1f,1f) }; 8 -> setRotate(270f)
   } }
   Bitmap.createBitmap(decoded,0,0,decoded.width,decoded.height,matrix,true).also { if(it!==decoded) decoded.recycle() }
  }
  val photo=Photo(UUID.randomUUID().toString())
  val temp=File(directory,photo.id+".tmp")
  try {
   temp.outputStream().use { require(bitmap.compress(Bitmap.CompressFormat.JPEG,95,it)) { "保存失败" } }
   check(temp.renameTo(file(photo))) { "无法保存图片" }
  } finally { bitmap.recycle(); temp.delete() }
  return photo
 }
}

fun loadBitmap(file: File, maxEdge: Int): Bitmap? {
 val bounds=BitmapFactory.Options().apply { inJustDecodeBounds=true }; BitmapFactory.decodeFile(file.path,bounds)
 var sample=1; while(max(bounds.outWidth,bounds.outHeight)/sample > maxEdge*2) sample*=2
 return BitmapFactory.decodeFile(file.path,BitmapFactory.Options().apply { inSampleSize=sample })
}
