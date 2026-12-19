package app.zhuanjing.wallpaper

import android.app.ActivityManager
import android.app.WallpaperColors
import android.content.SharedPreferences
import android.content.res.Configuration
import android.graphics.*
import androidx.core.graphics.createBitmap
import android.os.*
import android.service.wallpaper.WallpaperService
import android.view.Choreographer
import android.view.SurfaceHolder
import androidx.annotation.RequiresApi
import java.util.concurrent.CopyOnWriteArraySet
import kotlin.math.max

class SceneWallpaperService: WallpaperService() {
 private val engines=CopyOnWriteArraySet<SceneEngine>()
 override fun onCreateEngine(): Engine = SceneEngine().also { engines.add(it) }
 override fun onConfigurationChanged(newConfig: Configuration) { super.onConfigurationChanged(newConfig);engines.forEach { it.refresh() } }
 inner class SceneEngine: Engine(),SharedPreferences.OnSharedPreferenceChangeListener {
  private val store=SceneStore(this@SceneWallpaperService)
  private val thread=HandlerThread("scene-render").apply { start() }
  private val worker=Handler(thread.looper)
  private val main=Handler(Looper.getMainLooper())
  @Volatile private var alive=true
  @Volatile private var ready=false
  @Volatile private var visible=false
  @Volatile private var resetHardware=true
  @Volatile private var systemColors: WallpaperColors?=null
  // The following presentation and timing fields are confined to scene-render.
  private val choreographer by lazy { Choreographer.getInstance() }
  private var frameQueued=false
  private var hardwareCanvas=true
  private var motion: SceneMotion?=null
  private var startedAt=0L
  private var duration=650
  private var previousWidth=0
  private var previousHeight=0
  private var timerEnabled=false
  private var interval=30*60_000L
  private var lastAt=0L
  private var photoCount=0
  private var colorKey=""
  private val paint=Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
  private val lowRam=getSystemService(ActivityManager::class.java).isLowRamDevice
  private val refreshTask=Runnable { resolveScene() }
  private val timerTask=Runnable { resolveScene() }
  private val vsync=Choreographer.FrameCallback { nanos -> frameQueued=false;drawFrame(nanos) }
  override fun onCreate(holder: SurfaceHolder) {
   super.onCreate(holder);setOffsetNotificationsEnabled(false)
   store.prefs.registerOnSharedPreferenceChangeListener(this)
  }
  override fun onSurfaceChanged(holder: SurfaceHolder,format: Int,width: Int,height: Int) {
   super.onSurfaceChanged(holder,format,width,height);resetHardware=true;ready=true;refresh()
  }
  override fun onVisibilityChanged(value: Boolean) {
   visible=value
   if(value) refresh() else worker.post { stopFrames();motion=motion?.let { SceneMotion(it.target) };startedAt=0L }
  }
  override fun onSurfaceDestroyed(holder: SurfaceHolder) {
   ready=false;worker.post { stopFrames() };super.onSurfaceDestroyed(holder)
  }
  override fun onSharedPreferenceChanged(prefs: SharedPreferences?,key: String?) { refresh() }
  fun refresh() {
   if(alive) { worker.removeCallbacks(refreshTask);worker.post(refreshTask) }
  }
  private fun stopFrames() {
   choreographer.removeFrameCallback(vsync);frameQueued=false
   worker.removeCallbacks(timerTask)
  }
  private fun requestFrame() {
   if(alive && ready && visible && !frameQueued) {
    frameQueued=true;choreographer.postFrameCallback(vsync)
   }
  }
  /** Resolve files/settings once per selection or timer tick, never every animation frame. */
  private fun resolveScene() {
   if(!alive || !ready || !visible) return
   stopFrames()
   if(resetHardware) { hardwareCanvas=true;resetHardware=false }
   val portrait=resources.configuration.orientation!=Configuration.ORIENTATION_LANDSCAPE
   val list=store.photos(portrait)
   val now=System.currentTimeMillis()
   timerEnabled=store.timerEnabled;interval=store.intervalMinutes*60_000L;photoCount=list.size
   if(timerEnabled && list.size>1) {
    val last=store.lastAt(portrait);val steps=CropMath.elapsedSteps(now,last,interval)
    if(last<=0 || now<last) store.advance(portrait,0,now)
    else if(steps>0) store.advance(portrait,steps,last+steps*interval)
   }
   lastAt=store.lastAt(portrait)
   val photo=list.getOrNull(store.index(portrait,list.size))
   val old=motion
   if(old==null || old.target.photo!=photo || old.target.portrait!=portrait) {
    val reusable=listOfNotNull(old?.target,old?.previous).firstOrNull { it.photo?.id==photo?.id && it.bitmap!=null }?.bitmap
    val bitmap=if(photo==null) null else reusable ?: runCatching { loadBitmap(store.file(photo),if(lowRam) 768 else 2560) }.getOrNull()
    if(photo==null || bitmap!=null) {
     val next=SceneFrame(photo,bitmap,portrait)
     duration=store.transitionMillis
     motion=old?.to(next,store.transition,previousWidth,previousHeight,paint,if(lowRam) 768 else 1600) ?: SceneMotion(next)
     startedAt=0L
    } else if(old==null) motion=SceneMotion(SceneFrame(null,null,portrait))
   }
   requestFrame()
  }
  /** Vsync pacing follows the display; a still wallpaper has no repeating frame callback. */
  private fun drawFrame(frameNanos: Long) {
   if(!alive || !ready || !visible) return
   val scene=motion ?: return
   var canvas: Canvas?=null
   var completed=false
   try {
    if(!surfaceHolder.surface.isValid) return
    canvas=if(hardwareCanvas) {
     try { surfaceHolder.lockHardwareCanvas() }
     catch(_: IllegalStateException) { hardwareCanvas=false;surfaceHolder.lockCanvas() }
    } else surfaceHolder.lockCanvas()
    if(canvas==null) return
    val width=canvas.width;val height=canvas.height
    val resized=width!=previousWidth || height!=previousHeight
    if(resized) { motion=SceneMotion(scene.target);startedAt=0L }
    else if(scene.running) {
     if(startedAt==0L) startedAt=frameNanos
     motion=scene.at(TransitionMath.progress((frameNanos-startedAt)/1_000_000L,duration))
    }
    val displayed=motion ?: return
    displayed.draw(canvas,width.toFloat(),height.toFloat(),paint)
    previousWidth=width;previousHeight=height
    if(!displayed.running && Build.VERSION.SDK_INT>=27) publishColors(displayed.target,width,height)
    completed=true
   } catch(_: Exception) { /* The surface can disappear while the device rotates. */ }
   finally { canvas?.let { runCatching { surfaceHolder.unlockCanvasAndPost(it) } } }
   if(!alive || !ready || !visible || !completed) return
   if(motion?.running==true) requestFrame()
   else if(timerEnabled && photoCount>1) {
    val delay=(interval-(System.currentTimeMillis()-lastAt)).coerceIn(1000,interval)
    worker.postDelayed(timerTask,delay)
   }
  }
  @RequiresApi(27)
  private fun publishColors(target: SceneFrame,width: Int,height: Int) {
   val key=target.portrait.toString()+"/"+target.photo+"/"+width+"/"+height
   if(colorKey==key || width<=0 || height<=0) return
   val ratio=128f/max(width,height)
   val sample=createBitmap(max(1,(width*ratio).toInt()),max(1,(height*ratio).toInt()),Bitmap.Config.ARGB_8888)
   try {
    val canvas=Canvas(sample);canvas.scale(sample.width.toFloat()/width,sample.height.toFloat()/height)
    ScenePainter.draw(canvas,target,width.toFloat(),height.toFloat(),paint)
    systemColors=WallpaperColors.fromBitmap(sample);colorKey=key
    main.post { if(alive) notifyColorsChanged() }
   } finally { sample.recycle() }
  }
  @RequiresApi(27)
  override fun onComputeColors(): WallpaperColors?=systemColors
  override fun onDestroy() {
   alive=false;ready=false;engines.remove(this);store.prefs.unregisterOnSharedPreferenceChangeListener(this)
   main.removeCallbacksAndMessages(null);worker.removeCallbacksAndMessages(null)
   worker.post { stopFrames();motion=null;thread.quitSafely() }
   super.onDestroy()
  }
 }
}
