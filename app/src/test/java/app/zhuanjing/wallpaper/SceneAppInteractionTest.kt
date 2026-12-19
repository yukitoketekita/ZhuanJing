package app.zhuanjing.wallpaper

import android.graphics.Bitmap
import android.graphics.Color
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[28])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SceneAppInteractionTest {
 @get:Rule val compose=createAndroidComposeRule<MainActivity>()
 private lateinit var store: SceneStore
 @Before fun preparePictures() {
  compose.runOnIdle {
   store=SceneStore(compose.activity)
   store.prefs.edit().clear().commit()
   val photos=listOf(Photo("c49fbba1-84e6-4167-bf75-2fc422794e4d",1.7f,.3f,-.4f),Photo("008336c7-81c7-4184-8bac-05ed88a44520",2.2f,-.5f,.6f,true))
   photos.forEachIndexed { index,photo ->
    val bitmap=Bitmap.createBitmap(48,64,Bitmap.Config.ARGB_8888)
    bitmap.eraseColor(if(index==0) Color.RED else Color.BLUE)
    store.file(photo).outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG,95,it) };bitmap.recycle()
   }
   store.save(true,photos);store.select(true,photos[0])
  }
 }
 @Test fun longPressCanCancelOrRemoveWithoutSelecting() {
  compose.onNodeWithText("点击缩略图选择壁纸，长按移除").performScrollTo()
  val original=compose.runOnIdle { store.photos(true) }
  val second=compose.onNodeWithText("图片 2")
  second.performTouchInput { longClick() }
  compose.onNodeWithText("取消").performClick()
  compose.runOnIdle {
   assertEquals(original,store.photos(true))
   assertEquals(0,store.index(true,2))
   assertTrue(store.file(original[1]).exists())
  }
  second.performTouchInput { longClick() }
  compose.onNodeWithText("移除").performClick()
  compose.runOnIdle {
   assertEquals(original.take(1),store.photos(true))
   assertFalse(store.file(original[1]).exists())
   assertTrue(store.file(original[0]).exists())
  }
  compose.onNodeWithText("图片 2").assertDoesNotExist()
 }
 @Test fun selectedThumbnailKeepsItsOriginalNumber() {
  compose.onNodeWithText("点击缩略图选择壁纸，长按移除").performScrollTo()
  compose.onNodeWithText("图片 2").assertIsDisplayed().performClick()
  compose.onNodeWithText("图片 2").assertExists()
  compose.onAllNodesWithText("已选 2").assertCountEquals(0)
  compose.runOnIdle { assertEquals(1,store.index(true,2)) }
  compose.onNodeWithText("图片 1").performClick()
  compose.onNodeWithText("图片 1").assertExists()
  compose.onAllNodesWithText("已选 1").assertCountEquals(0)
  compose.runOnIdle { assertEquals(0,store.index(true,2)) }
 }
 @Test fun choosingEffectAnimatesTheLargePreviewAndReturnsToSelectedImage() {
  val preview=compose.onNodeWithContentDescription("壁纸与切换效果预览")
  preview.performScrollTo()
  fun center(): androidx.compose.ui.graphics.Color {
   val bounds=preview.fetchSemanticsNode().boundsInRoot
   return compose.runOnIdle {
    val root=compose.activity.window.decorView
    val bitmap=Bitmap.createBitmap(root.width,root.height,Bitmap.Config.ARGB_8888)
    root.draw(android.graphics.Canvas(bitmap))
    val color=androidx.compose.ui.graphics.Color(bitmap.getPixel(bounds.center.x.toInt(),bounds.center.y.toInt()))
    bitmap.recycle();color
   }
  }
  compose.waitUntil(5000) { val c=center();c.red>.9f && c.blue<.1f }
  compose.mainClock.autoAdvance=false
  try {
   compose.onNodeWithText("淡入淡出").performScrollTo().performClick()
   compose.waitUntil(5000) {
    compose.mainClock.advanceTimeBy(16)
    runCatching { center().blue>.2f }.getOrDefault(false)
   }
   compose.waitUntil(5000) {
    compose.mainClock.advanceTimeBy(16)
    runCatching { val c=center();c.red>.9f && c.blue<.1f }.getOrDefault(false)
   }
   compose.runOnIdle { assertEquals(0,store.index(true,2)) }
  } finally { compose.mainClock.autoAdvance=true }
 }
 @Test fun effectSpeedAndReplayLeaveSelectionAndCropUnchanged() {
  val before=store.prefs.getString("portrait",null)
  val beforeIndex=store.index(true,2)
  compose.onNodeWithText("柔和揭幕").performScrollTo().performClick()
  compose.onNodeWithText("舒缓").performScrollTo().performClick()
  compose.onNodeWithText("重播预览").performScrollTo().performClick()
  compose.onNodeWithContentDescription("壁纸与切换效果预览").assertExists()
  compose.runOnIdle {
   assertEquals(Transition.WIPE,store.transition);assertEquals(1000,store.transitionMillis)
   assertEquals(beforeIndex,store.index(true,2))
   assertEquals(before,store.prefs.getString("portrait",null))
  }
 }
}
