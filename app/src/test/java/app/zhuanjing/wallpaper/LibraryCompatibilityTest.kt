package app.zhuanjing.wallpaper

import org.junit.Assert.*
import org.junit.Test

class LibraryCompatibilityTest {
 private val a="c49fbba1-84e6-4167-bf75-2fc422794e4d"
 private val b="008336c7-81c7-4184-8bac-05ed88a44520"
 private val c="9f34235d-b876-4af5-881b-9546643574f7"
 @Test fun versionOneCropSurvivesReadAndWrite() {
  val legacy="""[{"id":"c49fbba1-84e6-4167-bf75-2fc422794e4d","zoom":2.75,"x":-0.375,"y":0.625,"fit":true},{"id":"008336c7-81c7-4184-8bac-05ed88a44520","zoom":1.25,"x":0.5,"y":-0.25,"fit":false}]"""
  val photos=PhotoCodec.decode(legacy)
  assertEquals(2,photos.size)
  assertEquals(Photo(a,2.75f,-.375f,.625f,true),photos[0])
  assertEquals(Photo(b,1.25f,.5f,-.25f,false),photos[1])
  assertEquals(photos,PhotoCodec.decode(PhotoCodec.encode(photos)))
 }
 @Test fun missingOptionalFieldsUseOldDefaults() { assertEquals(listOf(Photo(a)),PhotoCodec.decode("""[{"id":"c49fbba1-84e6-4167-bf75-2fc422794e4d"}]""")) }
 @Test fun malformedEntryDoesNotHideValidImages() {
  val text="""[{"id":"../../unexpected"},{"id":"008336c7-81c7-4184-8bac-05ed88a44520","zoom":2}]"""
  assertEquals(listOf(Photo(b,2f)),PhotoCodec.decode(text))
 }
 @Test fun addingPhotosKeepsCurrentSelection() { assertEquals(1,SelectionPolicy.preservedIndex(listOf(a,b),listOf(a,b,c),1)) }
 @Test fun removingAnEarlierPhotoKeepsSelectedIdentity() { assertEquals(0,SelectionPolicy.preservedIndex(listOf(a,b,c),listOf(b,c),1)) }
 @Test fun deletingSelectedLastPhotoFallsBackToExistingPhoto() { assertEquals(0,SelectionPolicy.preservedIndex(listOf(a,b),listOf(a),1)) }
 @Test fun deletingLastPhotoHasSafeEmptyIndex() { assertEquals(0,SelectionPolicy.preservedIndex(listOf(a),emptyList(),0)) }
 @Test fun cropEditKeepsListPosition() {
  val old=listOf(Photo(a),Photo(b),Photo(c));val changed=old.map { if(it.id==b) it.copy(zoom=3f,x=.5f,y=-.5f) else it }
  assertEquals(1,SelectionPolicy.preservedIndex(old.map { it.id },changed.map { it.id },1))
  assertEquals(old[0],changed[0]);assertEquals(old[2],changed[2])
 }
}
