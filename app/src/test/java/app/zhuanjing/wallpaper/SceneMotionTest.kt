package app.zhuanjing.wallpaper

import android.app.Application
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
class SceneMotionTest {
 private val paint=Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
 private fun frame(id: String,color: Int)=SceneFrame(Photo(id,zoom=1.4f,x=.3f,y=-.4f),Bitmap.createBitmap(48,32,Bitmap.Config.ARGB_8888).also {
  it.eraseColor(color)
  Canvas(it).drawRect(0f,0f,24f,16f,Paint().apply { this.color=Color.WHITE })
 },true)
 private fun pixels(scene: SceneMotion): IntArray {
  val bitmap=Bitmap.createBitmap(64,128,Bitmap.Config.ARGB_8888)
  scene.draw(Canvas(bitmap),64f,128f,paint)
  val result=IntArray(64*128);bitmap.getPixels(result,0,64,0,0,64,128);bitmap.recycle();return result
 }
 @Test fun changingPicturesStartsOnThePreviousCompleteCrop() {
  val old=frame("old",Color.RED);val next=frame("next",Color.BLUE)
  val before=pixels(SceneMotion(old))
  Transition.entries.filter { it!=Transition.CUT }.forEach { effect ->
   val change=SceneMotion(old).to(next,effect,64,128,paint,128)
   assertArrayEquals(effect.name,before,pixels(change))
   assertArrayEquals(pixels(SceneMotion(next)),pixels(change.at(1f)))
  }
 }
 @Test fun interruptingEveryEffectPreservesTheVisiblePixels() {
  val a=frame("a",Color.RED);val b=frame("b",Color.BLUE);val c=frame("c",Color.GREEN)
  Transition.entries.filter { it!=Transition.CUT }.forEach { effect ->
   val halfway=SceneMotion(a).to(b,effect,64,128,paint,128).at(.37f)
   val interrupted=halfway.to(c,effect,64,128,paint,128)
   assertArrayEquals(effect.name,pixels(halfway),pixels(interrupted))
   assertArrayEquals(pixels(SceneMotion(c)),pixels(interrupted.at(1f)))
  }
 }
 @Test fun repeatedTapsKeepContinuityAndEndOnTheLastPicture() {
  val frames=listOf(frame("a",Color.RED),frame("b",Color.BLUE),frame("c",Color.GREEN))
  var scene=SceneMotion(frames[0])
  repeat(15) { n ->
   val visible=pixels(scene)
   scene=scene.to(frames[(n+1)%3],Transition.FADE,64,128,paint,128)
   assertArrayEquals(visible,pixels(scene))
   scene=scene.at(.2f)
  }
  assertArrayEquals(pixels(SceneMotion(frames[15%3])),pixels(scene.at(1f)))
 }
 @Test fun cutAndOrientationChangesEndOnTheRequestedPicture() {
  val old=frame("old",Color.RED);val next=frame("next",Color.BLUE)
  val cut=SceneMotion(old).to(next,Transition.CUT,64,128,paint,128)
  assertFalse(cut.running);assertArrayEquals(pixels(SceneMotion(next)),pixels(cut))
  val rotated=next.copy(portrait=false)
  assertFalse(SceneMotion(old).to(rotated,Transition.FADE,64,128,paint,128).running)
 }
 @Test fun cropChangesKeepTheirOwnBitmapAndStartOnTheOldCrop() {
  val old=frame("same-id",Color.RED)
  val adjusted=old.copy(photo=old.photo!!.copy(zoom=2.7f,x=-.8f,y=.9f))
  val scene=SceneMotion(old).to(adjusted,Transition.FADE,64,128,paint,128)
  assertArrayEquals(pixels(SceneMotion(old)),pixels(scene))
  assertArrayEquals(pixels(SceneMotion(adjusted)),pixels(scene.at(1f)))
 }
}
