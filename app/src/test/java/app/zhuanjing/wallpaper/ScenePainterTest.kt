package app.zhuanjing.wallpaper

import android.app.Application
import android.app.WallpaperColors
import android.graphics.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[28],manifest=Config.NONE,application=Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ScenePainterTest {
 private fun frame(color: Int)=SceneFrame(Photo("c49fbba1-84e6-4167-bf75-2fc422794e4d"),Bitmap.createBitmap(16,16,Bitmap.Config.ARGB_8888).apply { eraseColor(color) },true)
 private fun render(effect: Transition,progress: Float): Bitmap {
  val old=frame(Color.RED);val next=frame(Color.BLUE)
  val output=Bitmap.createBitmap(64,128,Bitmap.Config.ARGB_8888)
  ScenePainter.transition(Canvas(output),old,next,64f,128f,Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG),effect,progress)
  old.bitmap!!.recycle();next.bitmap!!.recycle()
  return output
 }
 @Test fun allEffectsEndOnExactNewImage() {
  Transition.entries.forEach { effect -> render(effect,1f).let { assertEquals(Color.BLUE,it.getPixel(32,64));assertEquals(Color.BLUE,it.getPixel(1,1));it.recycle() } }
 }
 @Test fun fadeActuallyBlendsBothImages() {
  val image=render(Transition.FADE,.5f);val pixel=image.getPixel(32,64)
  assertTrue(Color.red(pixel) in 125..130);assertTrue(Color.blue(pixel) in 125..130);assertEquals(0,Color.green(pixel));image.recycle()
 }
 @Test fun wipeRevealsOnlyIncomingPart() {
  val image=render(Transition.WIPE,.5f)
  assertEquals(Color.BLUE,image.getPixel(10,64));assertEquals(Color.RED,image.getPixel(54,64));image.recycle()
 }
 @Test fun slideShowsOldLeftAndNewRightAtHalfway() {
  val image=render(Transition.SLIDE,.5f)
  assertEquals(Color.RED,image.getPixel(10,64));assertEquals(Color.BLUE,image.getPixel(54,64));image.recycle()
 }
 @Test fun wipeHasASoftBoundaryInsteadOfAHardSeam() {
  val image=render(Transition.WIPE,.5f)
  val middle=image.getPixel(32,64)
  assertTrue(Color.red(middle)>20);assertTrue(Color.blue(middle)>20)
  assertEquals(Color.BLUE,image.getPixel(10,64));assertEquals(Color.RED,image.getPixel(54,64))
  image.recycle()
 }
 @Test fun systemColorsAreComputedFromCroppedOutput() {
  val output=render(Transition.CUT,1f)
  val primary=WallpaperColors.fromBitmap(output).primaryColor.toArgb()
  assertTrue(Color.blue(primary)>Color.red(primary));output.recycle()
 }
}
