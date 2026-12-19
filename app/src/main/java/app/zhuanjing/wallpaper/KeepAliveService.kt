package app.zhuanjing.wallpaper

import android.Manifest
import android.app.*
import android.content.*
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat

/** User-controlled process priority; no wake lock or work loop. */
class KeepAliveService: Service() {
 companion object {
  private const val CHANNEL="wallpaper_keep_alive"
  private const val ID=42
  private const val STOP="app.zhuanjing.wallpaper.STOP_KEEP_ALIVE"
  fun notificationAllowed(context: Context)=Build.VERSION.SDK_INT<33 || ContextCompat.checkSelfPermission(context,Manifest.permission.POST_NOTIFICATIONS)==PackageManager.PERMISSION_GRANTED
  fun start(context: Context): Boolean = runCatching {
   check(notificationAllowed(context))
   ContextCompat.startForegroundService(context,Intent(context,KeepAliveService::class.java));true
  }.getOrDefault(false)
  fun stop(context: Context) { context.stopService(Intent(context,KeepAliveService::class.java)) }
 }
 override fun onBind(intent: Intent?): IBinder?=null
 override fun onStartCommand(intent: Intent?,flags: Int,startId: Int): Int {
  val store=SceneStore(this)
  if(intent?.action==STOP) store.setKeepAlive(false)
  if(!store.keepAliveEnabled || !notificationAllowed(this)) {
   stopForeground(STOP_FOREGROUND_REMOVE);stopSelf();return START_NOT_STICKY
  }
  val manager=getSystemService(NotificationManager::class.java)
  manager.createNotificationChannel(NotificationChannel(CHANNEL,"壁纸后台保活",NotificationManager.IMPORTANCE_LOW).apply {
   description="开启后台保活时显示运行状态，可随时停止";setShowBadge(false)
  })
  val content=PendingIntent.getActivity(this,0,Intent(this,MainActivity::class.java),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
  val stop=PendingIntent.getService(this,1,Intent(this,KeepAliveService::class.java).setAction(STOP),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
  val notification=NotificationCompat.Builder(this,CHANNEL).setSmallIcon(R.drawable.ic_notification)
   .setContentTitle("转景正在后台保持运行").setContentText("点击打开设置，或停止后台保活")
   .setContentIntent(content).addAction(0,"停止保活",stop).setOngoing(true).setSilent(true)
   .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE).build()
  return try {
   ServiceCompat.startForeground(this,ID,notification,if(Build.VERSION.SDK_INT>=34) ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE else 0)
   START_STICKY
  } catch(_: RuntimeException) {
   store.setKeepAlive(false);stopSelf();START_NOT_STICKY
  }
 }
}

class RestoreReceiver: BroadcastReceiver() {
 override fun onReceive(context: Context,intent: Intent) {
  if(intent.action!=Intent.ACTION_BOOT_COMPLETED && intent.action!=Intent.ACTION_MY_PACKAGE_REPLACED) return
  if(SceneStore(context).keepAliveEnabled && KeepAliveService.notificationAllowed(context)) KeepAliveService.start(context)
 }
}
