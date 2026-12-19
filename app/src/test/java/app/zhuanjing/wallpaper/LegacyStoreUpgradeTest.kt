package app.zhuanjing.wallpaper

import android.app.Application
import java.io.File
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[28],manifest=Config.NONE,application=Application::class)
class LegacyStoreUpgradeTest {
 private lateinit var store: SceneStore
 private val a="c49fbba1-84e6-4167-bf75-2fc422794e4d"
 private val b="008336c7-81c7-4184-8bac-05ed88a44520"
 private val c="9f34235d-b876-4af5-881b-9546643574f7"
 private val portrait="""[{"id":"c49fbba1-84e6-4167-bf75-2fc422794e4d","zoom":2.75,"x":-0.375,"y":0.625,"fit":true},{"id":"008336c7-81c7-4184-8bac-05ed88a44520","zoom":1.25,"x":0.5,"y":-0.25,"fit":false}]"""
 private val landscape="""[{"id":"9f34235d-b876-4af5-881b-9546643574f7","zoom":1.75,"x":0.125,"y":-0.5,"fit":true}]"""
 @Before fun installOldLayout() {
  store=SceneStore(RuntimeEnvironment.getApplication())
  listOf(a,b,c).forEach { File(store.directory,it+".jpg").writeText("unchanged-image-payload-"+it) }
  store.prefs.edit().clear().putString("portrait",portrait).putString("landscape",landscape)
   .putInt("portraitIndex",1).putInt("landscapeIndex",0).putLong("portraitAt",123456789L)
   .putLong("landscapeAt",987654321L).putBoolean("timer",true).putInt("interval",15).commit()
 }
 @Test fun openingVersionOneLibraryDoesNotRewriteAnything() {
  val before=store.prefs.all.toMap();val payloads=listOf(a,b,c).map { File(store.directory,it+".jpg").readText() }
  val reopened=SceneStore(RuntimeEnvironment.getApplication())
  assertEquals(Photo(a,2.75f,-.375f,.625f,true),reopened.photos(true)[0])
  assertEquals(Photo(b,1.25f,.5f,-.25f,false),reopened.photos(true)[1])
  assertEquals(Photo(c,1.75f,.125f,-.5f,true),reopened.photos(false)[0])
  assertEquals(1,reopened.index(true,2));assertTrue(reopened.timerEnabled);assertEquals(15,reopened.intervalMinutes)
  reopened.transition;reopened.hideRecents;reopened.keepAliveEnabled
  assertEquals(before,reopened.prefs.all)
  assertEquals(payloads,listOf(a,b,c).map { File(reopened.directory,it+".jpg").readText() })
 }
 @Test fun directSelectionDoesNotChangeAnyCrop() {
  store.select(true,store.photos(true)[0]);assertEquals(0,store.index(true,2))
  assertEquals(portrait,store.prefs.getString("portrait",null));assertEquals(landscape,store.prefs.getString("landscape",null))
 }
 @Test fun editingOneCropKeepsSelectionAndOtherOrientation() {
  val old=store.photos(true)
  store.update(true,old[1].copy(zoom=3f,x=-.5f,y=.75f))
  assertEquals(1,store.index(true,2));assertEquals(old[0],store.photos(true)[0])
  assertEquals(3f,store.photos(true)[1].zoom,0f)
  assertEquals(landscape,store.prefs.getString("landscape",null));assertEquals(987654321L,store.lastAt(false))
 }
 @Test fun changingNewOptionsDoesNotTouchOldLibrary() {
  store.setTransition(Transition.WIPE);store.setHideRecents(false);store.setKeepAlive(true)
  assertEquals(portrait,store.prefs.getString("portrait",null));assertEquals(landscape,store.prefs.getString("landscape",null))
  assertEquals(1,store.index(true,2));assertEquals(123456789L,store.lastAt(true))
 }
}
