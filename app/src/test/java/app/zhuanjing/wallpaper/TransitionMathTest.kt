package app.zhuanjing.wallpaper
import org.junit.Assert.*
import org.junit.Test

class TransitionMathTest {
 @Test fun framesStartAndEndExactly() {
  assertEquals(0f,TransitionMath.progress(0,650),0f)
  assertEquals(1f,TransitionMath.progress(650,650),0f)
  assertEquals(1f,TransitionMath.progress(Long.MAX_VALUE,650),0f)
 }
 @Test fun progressNeverRunsBackwardsOrOutOfBounds() {
  var previous=0f
  for(t in -10L..1000L) { val p=TransitionMath.progress(t,650);assertTrue(p>=previous);assertTrue(p in 0f..1f);previous=p }
 }
 @Test fun zoomEndsAtExactTarget() {
  assertEquals(1.06f,TransitionMath.incomingScale(0f),.00001f)
  assertEquals(1f,TransitionMath.incomingScale(1f),.00001f)
  assertEquals(255,TransitionMath.alpha(1f));assertEquals(0,TransitionMath.alpha(0f))
 }
 @Test fun startsAndStopsWithoutASuddenVelocityOrAcceleration() {
  val start=TransitionMath.progress(1,1000)
  val end=TransitionMath.progress(999,1000)
  assertTrue(start<.000001f);assertTrue(1f-end<.000001f)
  assertEquals(.5f,TransitionMath.progress(500,1000),.000001f)
  assertEquals(1f,TransitionMath.progress(250,1000)+TransitionMath.progress(750,1000),.000001f)
 }
 @Test fun zeroDurationIsImmediate() { assertEquals(1f,TransitionMath.progress(0,0),0f) }
}
