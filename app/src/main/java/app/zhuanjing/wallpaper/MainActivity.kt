package app.zhuanjing.wallpaper

import android.app.WallpaperManager
import android.app.ActivityManager
import android.content.SharedPreferences
import androidx.core.net.toUri
import android.provider.Settings
import android.content.ComponentName
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.RectF
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.min

class MainActivity: ComponentActivity() {
 private var themeVersion by mutableIntStateOf(0)
 override fun onCreate(savedInstanceState: Bundle?) {
  super.onCreate(savedInstanceState); enableEdgeToEdge()
  setContent { SceneTheme(themeVersion) { SceneApp() } }
 }
 override fun onResume() {
  super.onResume();themeVersion++
  updateRecentVisibility()
  val store=SceneStore(this)
  if(store.keepAliveEnabled && KeepAliveService.notificationAllowed(this)) KeepAliveService.start(this)
 }
 fun updateRecentVisibility() {
  val hidden=SceneStore(this).hideRecents
  getSystemService(ActivityManager::class.java).appTasks.forEach { task -> runCatching { task.setExcludeFromRecents(hidden) } }
 }
}

@Composable fun SceneTheme(version: Int,content: @Composable () -> Unit) {
 val context=LocalContext.current
 val dark=isSystemInDarkTheme()
 val colors=remember(context,dark,LocalConfiguration.current,version) { if(Build.VERSION.SDK_INT>=31) {
  if(dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
 } else if(dark) darkColorScheme(primary=Color(0xFFA8D4AC), secondaryContainer=Color(0xFF344D3C),background=Color(0xFF101510),surface=Color(0xFF101510))
 else lightColorScheme(primary=Color(0xFF315E43),secondaryContainer=Color(0xFFDCEBD9),background=Color(0xFFF7F9F1),surface=Color(0xFFF7F9F1)) }
 MaterialTheme(colorScheme=colors,content=content)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable fun SceneApp() {
 val context=LocalContext.current
 val store=remember { SceneStore(context) }
 var portrait by remember { mutableStateOf(true) }
 var revision by remember { mutableIntStateOf(0) }
 var busy by remember { mutableStateOf(false) }
 var pendingRemoval by remember(portrait) { mutableStateOf<Photo?>(null) }
 var editing by remember { mutableStateOf<Photo?>(null) }
 var about by remember { mutableStateOf(false) }
 var timer by remember { mutableStateOf(store.timerEnabled) }
 var interval by remember { mutableIntStateOf(store.intervalMinutes) }
 var effect by remember { mutableStateOf(store.transition) }
 var duration by remember { mutableIntStateOf(store.transitionMillis) }
 var replayToken by remember { mutableIntStateOf(0) }
 val previewRequester=remember { BringIntoViewRequester() }
 var replayJob by remember { mutableStateOf<Job?>(null) }
 var keepAlive by remember { mutableStateOf(store.keepAliveEnabled) }
 var hideRecents by remember { mutableStateOf(store.hideRecents) }
 DisposableEffect(store) {
  val listener=SharedPreferences.OnSharedPreferenceChangeListener { _,_ ->
   revision++;timer=store.timerEnabled;interval=store.intervalMinutes
   effect=store.transition;duration=store.transitionMillis;keepAlive=store.keepAliveEnabled;hideRecents=store.hideRecents
  }
  store.prefs.registerOnSharedPreferenceChangeListener(listener)
  onDispose { store.prefs.unregisterOnSharedPreferenceChangeListener(listener) }
 }
 val scope=rememberCoroutineScope()
 val snackbar=remember { SnackbarHostState() }
 val window=LocalWindowInfo.current.containerSize
 val portraitAspect=min(window.width,window.height).coerceAtLeast(1).toFloat()/max(window.width,window.height).coerceAtLeast(1)
 val aspect=if(portrait) portraitAspect else 1f/portraitAspect
 val photos=remember(portrait,revision) { store.photos(portrait) }
 val current=photos.getOrNull(store.index(portrait,photos.size))
 val active: Boolean?=remember(revision) { if(Build.VERSION.SDK_INT<34) null else runCatching { WallpaperManager.getInstance(context).wallpaperInfo?.component==ComponentName(context,SceneWallpaperService::class.java) }.getOrNull() }
 val applyLauncher=rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { revision++ }
 fun notify(message: String) { scope.launch { snackbar.showSnackbar(message) } }
 fun replayPreview() {
  replayJob?.cancel()
  replayJob=scope.launch { previewRequester.bringIntoView();replayToken++ }
 }
 fun enableKeepAlive() {
  store.setKeepAlive(true)
  if(!KeepAliveService.start(context)) { store.setKeepAlive(false);notify("系统未允许启动保活，请检查省电设置") }
 }
 val notifications=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { allowed ->
  if(allowed) enableKeepAlive() else notify("未开启保活：需要通知权限显示运行状态")
 }
 val chooser=rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
  if(uris.isNotEmpty()) {
   val selectedPortrait=portrait
   busy=true
   scope.launch {
    val result=withContext(Dispatchers.IO) {
     val existing=store.photos(selectedPortrait)
     val room=(30-existing.size).coerceAtLeast(0)
     var failed=0
     val imported=uris.take(room).mapNotNull { uri -> runCatching { store.import(uri) }.getOrElse { failed++; null } }
     if(imported.isNotEmpty()) store.save(selectedPortrait,existing+imported)
     Triple(imported.size,failed,uris.size-min(room,uris.size))
    }
    busy=false;revision++
    notify("已导入 "+result.first+" 张"+(if(result.second>0) "，"+result.second+" 张无法读取" else "")+(if(result.third>0) "；每个方向最多 30 张" else ""))
   }
  }
 }
 Scaffold(snackbarHost={ SnackbarHost(snackbar) },contentWindowInsets=WindowInsets.safeDrawing) { padding ->
  Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(horizontal=24.dp).widthIn(max=840.dp),verticalArrangement=Arrangement.spacedBy(22.dp)) {
   Spacer(Modifier.height(4.dp))
   Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
    Column(Modifier.weight(1f)) {
     Text("转景",style=MaterialTheme.typography.headlineLarge,fontWeight=FontWeight.Bold)
    }
    TextButton(onClick={about=true}) { Text("关于") }
   }
   Column(verticalArrangement=Arrangement.spacedBy(14.dp)) {
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
     Text("我的壁纸",style=MaterialTheme.typography.titleLarge,fontWeight=FontWeight.SemiBold,modifier=Modifier.weight(1f))
     Text(when(active) { true -> "已启用"; false -> "待启用"; null -> "由系统确认" },color=MaterialTheme.colorScheme.primary,style=MaterialTheme.typography.labelLarge)
    }
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
     SegmentedButton(selected=portrait,onClick={if(!busy)portrait=true},shape=SegmentedButtonDefaults.itemShape(0,2),enabled=!busy) { Text("竖屏 · "+store.photos(true).size+" 张") }
     SegmentedButton(selected=!portrait,onClick={if(!busy)portrait=false},shape=SegmentedButtonDefaults.itemShape(1,2),enabled=!busy) { Text("横屏 · "+store.photos(false).size+" 张") }
    }
    Card(shape=RoundedCornerShape(28.dp),colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surfaceContainer)) {
     Column(Modifier.fillMaxWidth().padding(18.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(14.dp)) {
      Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(6.dp)) {
       Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
        Text("切换效果",style=MaterialTheme.typography.titleMedium,modifier=Modifier.weight(1f))
        TextButton(onClick={replayPreview()},enabled=!busy) { Text("重播预览") }
       }
       Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
        Transition.entries.forEach { transition ->
         FilterChip(selected=effect==transition,onClick={effect=transition;store.setTransition(transition);replayPreview()},label={Text(transition.label)})
        }
       }
       if(effect!=Transition.CUT) Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
        listOf(350 to "快速",650 to "适中",1000 to "舒缓").forEach { (millis,label) ->
         FilterChip(selected=duration==millis,onClick={duration=millis;store.setTransitionMillis(millis);replayPreview()},label={Text(label)})
        }
       }
      }
      Box(Modifier.width(if(portrait) 160.dp else 300.dp).aspectRatio(aspect).bringIntoViewRequester(previewRequester).clip(RoundedCornerShape(20.dp))) {
       ScenePreview(current,photos,portrait,store,effect,duration,replayToken,Modifier.fillMaxSize())
      }
      Text("点选效果即可预览，结束后回到所选图片",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
      Text(if(current==null) "先为这个方向选一张喜欢的图片" else "第 "+(store.index(portrait,photos.size)+1)+" / "+photos.size+" 张 · "+(if(current.fit) "完整显示" else "填满屏幕"),style=MaterialTheme.typography.bodyMedium,color=MaterialTheme.colorScheme.onSurfaceVariant)
      Row(horizontalArrangement=Arrangement.spacedBy(10.dp)) {
       FilledTonalButton(onClick={chooser.launch(arrayOf("image/*"))},enabled=!busy && photos.size<30) { Text(if(busy) "正在导入…" else if(photos.isEmpty()) "选择图片" else "添加图片") }
       OutlinedButton(onClick={editing=current},enabled=current!=null && !busy) { Text("调整裁剪") }
      }
      if(busy) LinearProgressIndicator(Modifier.fillMaxWidth())
     }
    }
    if(photos.isNotEmpty()) {
     LazyRow(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp)) {
      itemsIndexed(photos,key={_,photo -> photo.id}) { i,photo ->
       val selected=current?.id==photo.id
       CompositionLocalProvider(LocalRippleConfiguration provides null) {
        Card(shape=RoundedCornerShape(16.dp),
         border=BorderStroke(3.dp,if(selected) MaterialTheme.colorScheme.primary else Color.Transparent),
         modifier=Modifier.width(88.dp).combinedClickable(
          enabled=!busy,
          onClick={store.select(portrait,photo)},
          onLongClickLabel="移除图片",
          onLongClick={pendingRemoval=photo}
         ).semantics { contentDescription="图片 "+(i+1)+(if(selected) "，已选择" else "，点击选择") }) {
         SceneImage(photo,store,Modifier.fillMaxWidth().height(88.dp),maxEdge=160)
         Text("图片 "+(i+1),Modifier.padding(10.dp),style=MaterialTheme.typography.labelMedium)
        }
       }
      }
     }
     Text("点击缩略图选择壁纸，长按移除",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
    }
   }
   HorizontalDivider(color=MaterialTheme.colorScheme.outlineVariant)
   Column(verticalArrangement=Arrangement.spacedBy(14.dp)) {
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
     Column(Modifier.weight(1f)) { Text("定时轮换",style=MaterialTheme.typography.titleLarge,fontWeight=FontWeight.SemiBold);Text("横竖屏各自按导入顺序播放",style=MaterialTheme.typography.bodyMedium,color=MaterialTheme.colorScheme.onSurfaceVariant) }
     Switch(checked=timer,onCheckedChange={timer=it;store.setTimer(it,interval)})
    }
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
     listOf(1,5,15,30,60,180,1440).forEach { minutes ->
      FilterChip(selected=interval==minutes,onClick={interval=minutes;store.setTimer(timer,minutes)},label={Text(when(minutes) { 60->"1 小时";180->"3 小时";1440->"每天";else->"$minutes 分钟" })})
     }
    }
    Text("仅在壁纸可见时处理轮换，不唤醒设备。熄屏期间暂停绘制，再次显示时按经过的时间更新。",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
   }
   HorizontalDivider(color=MaterialTheme.colorScheme.outlineVariant)
   Column(verticalArrangement=Arrangement.spacedBy(14.dp)) {
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
     Column(Modifier.weight(1f)) { Text("后台保活",style=MaterialTheme.typography.titleMedium);Text("开启后显示运行通知，可从通知停止",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant) }
     Switch(checked=keepAlive,onCheckedChange={ enabled ->
      if(!enabled) { store.setKeepAlive(false);KeepAliveService.stop(context) }
      else if(KeepAliveService.notificationAllowed(context)) enableKeepAlive()
      else notifications.launch(android.Manifest.permission.POST_NOTIFICATIONS)
     })
    }
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
     Column(Modifier.weight(1f)) { Text("隐藏最近任务",style=MaterialTheme.typography.titleMedium);Text("后台任务列表不显示，桌面图标保留",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant) }
     Switch(checked=hideRecents,onCheckedChange={store.setHideRecents(it);(context as? MainActivity)?.updateRecentVisibility()})
    }
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
     Column(Modifier.weight(1f)) { Text("系统壁纸取色",style=MaterialTheme.typography.titleMedium);Text("将裁剪后的主色交给系统主题",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant) }
     Text(if(Build.VERSION.SDK_INT>=27) "已接入" else "系统不支持",style=MaterialTheme.typography.labelMedium,color=MaterialTheme.colorScheme.primary)
    }
    TextButton(onClick={
     runCatching { context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) }
      .onFailure { runCatching { context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,("package:"+context.packageName).toUri())) }.onFailure { notify("当前系统未提供此设置入口") } }
    }) { Text("打开省电设置") }
   }

   Button(onClick={
    val intent=Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER).putExtra(WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,ComponentName(context,SceneWallpaperService::class.java))
    runCatching { applyLauncher.launch(intent) }.onFailure {
     runCatching { applyLauncher.launch(Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER)) }.onFailure { notify("当前系统未提供动态壁纸设置入口") }
    }
   },modifier=Modifier.fillMaxWidth().height(58.dp),shape=RoundedCornerShape(22.dp),enabled=!busy) { Text("设置壁纸",style=MaterialTheme.typography.titleMedium) }
   Text("在系统预览中确认应用。横竖屏切换需桌面支持旋转；锁屏是否支持动态壁纸由系统决定。未选图的方向会显示内置风景。",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
   Text("图片仅保存在本机；不会修改原图。",style=MaterialTheme.typography.labelMedium,color=MaterialTheme.colorScheme.primary)
   Spacer(Modifier.height(16.dp))
  }
 }
 pendingRemoval?.let { photo ->
  RemovePhotoDialog(onDismiss={pendingRemoval=null},onRemove={
   pendingRemoval=null
   store.remove(portrait,photo)
   revision++
  })
 }
 editing?.let { photo -> CropEditor(photo,store,aspect,onDismiss={editing=null},onSave={store.update(portrait,it);revision++;editing=null},onRemove={store.remove(portrait,photo);revision++;editing=null}) }
 if(about) AlertDialog(onDismissRequest={about=false},title={Text("关于转景")},text={Text("转景 0.2.3\n\n免费开源 · Apache-2.0\n没有联网权限、广告 SDK 或统计服务。后台保活为可选功能。\n\n导入时会生成最长边不超过 2560 像素的本地副本，并重新编码，避免保留原图定位等 EXIF 元数据。\n\n横竖屏分别最多 30 张，按顺序轮换。卸载会删除副本和设置，原图不受影响。")},confirmButton={TextButton(onClick={about=false}){Text("知道了")}})
}

@Composable fun SceneImage(photo: Photo?,store: SceneStore,modifier: Modifier=Modifier,maxEdge: Int=768,onBitmap: (Bitmap?)->Unit={}) {
 val bitmap by produceState<Bitmap?>(null,photo?.id,maxEdge) { value=withContext(Dispatchers.IO) { if(photo==null) null else runCatching { loadBitmap(store.file(photo),maxEdge) }.getOrNull() } }
 LaunchedEffect(bitmap) { onBitmap(bitmap) }
 val paint=remember { Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG) }
 Canvas(modifier.semantics { contentDescription=if(photo==null) "内置风景预览" else "壁纸裁剪预览" }) {
  clipRect {
   drawRect(Color(0xFF101713))
   val b=bitmap
   if(b!=null && photo!=null) {
    val p=CropMath.place(b.width,b.height,size.width,size.height,photo.zoom,photo.x,photo.y,photo.fit)
    drawIntoCanvas { it.nativeCanvas.drawBitmap(b,null,RectF(p.left,p.top,p.left+p.width,p.top+p.height),paint) }
   } else {
    drawRect(Brush.linearGradient(listOf(Color(0xFF244436),Color(0xFF7D9E7B),Color(0xFFD9DBB3))))
    drawCircle(Color(0xFFE8D9A5),radius=size.width*.13f,center=Offset(size.width*.72f,size.height*.27f))
    drawOval(Color(0xFF274F3F),topLeft=Offset(-size.width*.4f,size.height*.58f),size=androidx.compose.ui.geometry.Size(size.width*1.5f,size.height*.72f))
   }
  }
 }
}

@Composable fun CropEditor(photo: Photo,store: SceneStore,aspect: Float,onDismiss: ()->Unit,onSave: (Photo)->Unit,onRemove: ()->Unit) {
 var draft by remember(photo.id) { mutableStateOf(photo) }
 var bitmap by remember { mutableStateOf<Bitmap?>(null) }
 var dimensions by remember { mutableStateOf(IntSize.Zero) }
 var confirmRemove by remember { mutableStateOf(false) }
 Dialog(onDismissRequest=onDismiss,properties=DialogProperties(usePlatformDefaultWidth=false)) {
  Surface(Modifier.fillMaxSize(),color=MaterialTheme.colorScheme.surface) {
   Column(Modifier.fillMaxSize().systemBarsPadding().padding(24.dp),verticalArrangement=Arrangement.spacedBy(14.dp)) {
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) { Text("调整画面",style=MaterialTheme.typography.headlineMedium,modifier=Modifier.weight(1f));TextButton(onClick=onDismiss){Text("取消")} }
    Text("双指缩放，拖动选择想留下的风景。",style=MaterialTheme.typography.bodyMedium,color=MaterialTheme.colorScheme.onSurfaceVariant)
    BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(),contentAlignment=Alignment.Center) {
     val width=minOf(maxWidth,maxHeight*aspect)
     SceneImage(draft,store,Modifier.width(width).aspectRatio(aspect).clip(RoundedCornerShape(24.dp)).onSizeChanged { dimensions=it }.pointerInput(photo.id) {
      detectTransformGestures { _, pan, zoom, _ ->
       val next=draft.copy(zoom=(draft.zoom*zoom).coerceIn(1f,4f))
       val b=bitmap
       if(b!=null) {
        val p=CropMath.place(b.width,b.height,dimensions.width.toFloat(),dimensions.height.toFloat(),next.zoom,next.x,next.y,next.fit)
        val ox=max(0f,p.width-dimensions.width);val oy=max(0f,p.height-dimensions.height)
        draft=next.copy(x=if(ox>0) (next.x-pan.x*2/ox).coerceIn(-1f,1f) else 0f,y=if(oy>0) (next.y-pan.y*2/oy).coerceIn(-1f,1f) else 0f)
       } else draft=next
      }
     },maxEdge=1280,onBitmap={bitmap=it})
    }
    Row(horizontalArrangement=Arrangement.spacedBy(10.dp)) {
     FilterChip(selected=!draft.fit,onClick={draft=draft.copy(fit=false,zoom=1f,x=0f,y=0f)},label={Text("填满屏幕")})
     FilterChip(selected=draft.fit,onClick={draft=draft.copy(fit=true,zoom=1f,x=0f,y=0f)},label={Text("完整显示")})
     TextButton(onClick={draft=photo.copy(zoom=1f,x=0f,y=0f,fit=false)}) { Text("重置") }
    }
    val zoomState=remember { SliderState(draft.zoom,trackRange=1f..4f) }
    zoomState.value=draft.zoom
    Slider(state=zoomState,onValueChange={draft=draft.copy(zoom=it)},modifier=Modifier.semantics { contentDescription="壁纸缩放" })
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(12.dp)) {
     OutlinedButton(onClick={confirmRemove=true}) { Text("移除图片") }
     Button(onClick={onSave(draft)},Modifier.weight(1f)) { Text("保存裁剪") }
    }
    Text("完整显示可能留下深色边框；预览比例随设备尺寸估算，桌面裁切可能略有不同。",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
   }
  }
  if(confirmRemove) RemovePhotoDialog(onDismiss={confirmRemove=false},onRemove=onRemove)
 }
}

@Composable private fun RemovePhotoDialog(onDismiss: ()->Unit,onRemove: ()->Unit) {
 AlertDialog(onDismissRequest=onDismiss,title={Text("移除这张图片？")},text={Text("仅删除转景中的副本，不会影响原图。")},confirmButton={TextButton(onClick=onRemove){Text("移除")}},dismissButton={TextButton(onClick=onDismiss){Text("取消")}})
}
