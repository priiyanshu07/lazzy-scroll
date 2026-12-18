package com.priya.reelgesture.data

enum class GestureMode(val label: String, val subtitle: String) {
  AIR_WAVE(
    label = "Air Wave",
    subtitle = "Flick hand up for Next Reel, down for Previous"
  ),
  FINGER_POSE(
    label = "Finger Pose",
    subtitle = "Hold 1 finger up for Next, 2 fingers for Previous"
  ),
  CUSTOM(
    label = "Custom",
    subtitle = "Map any specific gesture to any feature you want"
  )
}

enum class TargetAppFilter(val label: String, val subtitle: String) {
  INSTAGRAM_ONLY(
    label = "Instagram Only",
    subtitle = "Active in Instagram (+ built-in Test Feed)"
  ),
  SHORT_VIDEO_APPS(
    label = "Reels, Shorts & TikTok",
    subtitle = "Active in Instagram, YouTube & TikTok"
  ),
  ALL_APPS(
    label = "Any App",
    subtitle = "Works on any app currently on screen"
  )
}

enum class GestureTrigger(val label: String, val hint: String) {
  WAVE_UP("👋 Wave Up", "Flick hand upward"),
  WAVE_DOWN("👋 Wave Down", "Flick hand downward"),
  INDEX_UP("☝️ 1 Finger", "Point index finger up"),
  PEACE("✌️ 2 Fingers", "Index + middle fingers up"),
  THREE_FINGERS("🤟 3 Fingers", "Index + middle + ring up"),
  THUMBS_UP("👍 Thumbs Up", "Thumb pointing upward"),
  FIST("✊ Closed Fist", "Hold closed fist"),
  OPEN_PALM("✋ Open Palm", "Hold open palm")
}

enum class GestureAction(val label: String, val badgeText: String) {
  NONE("Disabled", ""),
  NEXT_REEL("Next Reel (Swipe Up)", "↑ Next Reel"),
  PREV_REEL("Previous Reel (Swipe Down)", "↓ Prev Reel"),
  DOUBLE_TAP_LIKE("Double-Tap Like", "♥ Liked"),
  PLAY_PAUSE("Play / Pause Video", "⏯ Play/Pause"),
  VOLUME_UP("Volume Up", "🔊 Vol +"),
  VOLUME_DOWN("Volume Down", "🔉 Vol -"),
  TOGGLE_MUTE("Mute / Unmute", "🔇 Mute"),
  GO_BACK("Navigate Back", "↩ Back"),
  TOGGLE_PAUSE("Pause / Resume Detection", "✋ Toggled")
}

fun defaultCustomMappings(): Map<GestureTrigger, GestureAction> = mapOf(
  GestureTrigger.WAVE_UP to GestureAction.NEXT_REEL,
  GestureTrigger.WAVE_DOWN to GestureAction.PREV_REEL,
  GestureTrigger.INDEX_UP to GestureAction.NEXT_REEL,
  GestureTrigger.PEACE to GestureAction.PREV_REEL,
  GestureTrigger.THREE_FINGERS to GestureAction.DOUBLE_TAP_LIKE,
  GestureTrigger.THUMBS_UP to GestureAction.DOUBLE_TAP_LIKE,
  GestureTrigger.FIST to GestureAction.PLAY_PAUSE,
  GestureTrigger.OPEN_PALM to GestureAction.TOGGLE_PAUSE
)

data class GestureSettings(
  val mode: GestureMode = GestureMode.AIR_WAVE,
  val targetFilter: TargetAppFilter = TargetAppFilter.INSTAGRAM_ONLY,
  val sensitivity: Float = 0.65f, // 0.2f (less sensitive) .. 1.0f (very sensitive)
  val cooldownMs: Long = 1100L,
  val enableLikeGesture: Boolean = true,
  val enablePalmPause: Boolean = true,
  val showFloatingPill: Boolean = true,
  val hapticFeedback: Boolean = true,
  val invertScrollDirection: Boolean = false,
  val customMappings: Map<GestureTrigger, GestureAction> = defaultCustomMappings()
)

data class NormalizedPoint(val x: Float, val y: Float)

data class GestureTelemetry(
  val handDetected: Boolean = false,
  val landmarks: List<NormalizedPoint> = emptyList(),
  val activePoseLabel: String = "No hand",
  val verticalVelocity: Float = 0f,
  val lastAction: GestureAction? = null,
  val lastActionTimestampMs: Long = 0L,
  val scrollCount: Int = 0,
  val fps: Int = 0,
  val errorMessage: String? = null
)
