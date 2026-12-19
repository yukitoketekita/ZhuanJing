package app.zhuanjing.wallpaper
import org.junit.Assert.*
import org.junit.Test

class CropMathTest {
 @Test fun coverNeverLeavesGaps() {
  for(sw in listOf(100,1200,2400)) for(sh in listOf(100,1600,3000)) for(x in listOf(-1f,0f,1f)) {
   val p=CropMath.place(sw,sh,1080f,2400f,1f,x,-x,false)
   assertTrue(p.left<=0.01f);assertTrue(p.top<=0.01f)
   assertTrue(p.left+p.width>=1079.99f);assertTrue(p.top+p.height>=2399.99f)
  }
 }
 @Test fun containKeepsEntirePhoto() {
  val p=CropMath.place(2000,1000,1000f,2000f,1f,0f,0f,true)
  assertEquals(1000f,p.width,0.01f);assertEquals(500f,p.height,0.01f);assertEquals(750f,p.top,0.01f)
 }
 @Test fun rotationUsesIndependentViewport() {
  val p=CropMath.place(2000,1000,1000f,2000f,1f,0f,0f,false)
  val l=CropMath.place(2000,1000,2000f,1000f,1f,0f,0f,false)
  assertEquals(-1500f,p.left,0.01f);assertEquals(0f,l.left,0.01f)
 }
 @Test fun longSleepAdvancesWithoutLooping() {
  assertEquals(2,CropMath.index(0,1000000001L,3))
  assertEquals(0,CropMath.index(5,3,0))
  assertEquals(0,CropMath.index(0,Long.MAX_VALUE,1))
 }
 @Test fun wallClockRollbackDoesNotAdvance() {
  assertEquals(0L,CropMath.elapsedSteps(500,1000,100))
  assertEquals(10L,CropMath.elapsedSteps(2000,1000,100))
 }
}
