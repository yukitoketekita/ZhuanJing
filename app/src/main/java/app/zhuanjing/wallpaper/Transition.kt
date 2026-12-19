package app.zhuanjing.wallpaper

enum class Transition(val label: String) {
 CUT("直接切换"), FADE("淡入淡出"), SLIDE("横向滑动"), WIPE("柔和揭幕"), ZOOM("缩放淡入")
}

object TransitionMath {
 fun progress(elapsed: Long,duration: Int): Float {
  if(duration<=0) return 1f
  val t=(elapsed.toDouble()/duration).coerceIn(0.0,1.0)
  // Zero velocity and acceleration at both ends, shared by preview and wallpaper.
  return (t*t*t*(t*(6.0*t-15.0)+10.0)).toFloat().coerceIn(0f,1f)
 }
 fun incomingScale(progress: Float)=1.06f-.06f*progress.coerceIn(0f,1f)
 fun alpha(progress: Float)=(255*progress.coerceIn(0f,1f)).toInt()
}
