package com.priya.reelgesture.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.Context
import android.graphics.Color
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.media.AudioManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.widget.LinearLayout
import android.widget.TextView
import com.priya.reelgesture.data.GestureAction
import com.priya.reelgesture.data.GestureStateBus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class ReelAccessibilityService : AccessibilityService() {

  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
  private var windowManager: WindowManager? = null
  private var pillContainer: LinearLayout? = null
  private var pillDot: android.view.View? = null
  private var pillText: TextView? = null
  private var flashResetJob: Job? = null
  private var flashLabel: String? = null

  override fun onServiceConnected() {
    super.onServiceConnected()
    windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
    GestureStateBus.setAccessibilityConnected(true)

    serviceScope.launch {
      GestureStateBus.actionEvents.collect { action ->
        handleGestureAction(action)
      }
    }

    serviceScope.launch {
      combine(
        GestureStateBus.isCameraServiceRunning,
        GestureStateBus.isGesturePaused,
        GestureStateBus.settings,
        GestureStateBus.telemetry,
        GestureStateBus.currentForegroundPackage
      ) { running, paused, settings, telemetry, fgPackage ->
        PillUiState(
          visible = running && settings.showFloatingPill,
          paused = paused,
          handDetected = telemetry.handDetected,
          appAllowed = GestureStateBus.isPackageAllowed(fgPackage, packageName)
        )
      }.collect { state ->
        updateFloatingPill(state)
      }
    }
  }

  override fun onAccessibilityEvent(event: AccessibilityEvent?) {
    if (event?.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
      val pkg = event.packageName?.toString()
      if (!pkg.isNullOrBlank() && pkg != "com.android.systemui") {
        GestureStateBus.setCurrentForegroundPackage(pkg)
      }
    }
  }

  override fun onInterrupt() {
    removeFloatingPill()
  }

  override fun onDestroy() {
    GestureStateBus.setAccessibilityConnected(false)
    removeFloatingPill()
    serviceScope.cancel()
    super.onDestroy()
  }

  private fun handleGestureAction(action: GestureAction) {
    if (action == GestureAction.NONE || action == GestureAction.TOGGLE_PAUSE) return

    val fgPkg = GestureStateBus.currentForegroundPackage.value
    if (!GestureStateBus.isPackageAllowed(fgPkg, packageName)) {
      return
    }

    when (action) {
      GestureAction.NEXT_REEL -> dispatchVerticalSwipe(swipeUp = true)
      GestureAction.PREV_REEL -> dispatchVerticalSwipe(swipeUp = false)
      GestureAction.DOUBLE_TAP_LIKE -> dispatchDoubleTap()
      GestureAction.PLAY_PAUSE -> dispatchSingleTap()
      GestureAction.VOLUME_UP -> adjustMediaVolume(AudioManager.ADJUST_RAISE)
      GestureAction.VOLUME_DOWN -> adjustMediaVolume(AudioManager.ADJUST_LOWER)
      GestureAction.TOGGLE_MUTE -> adjustMediaVolume(AudioManager.ADJUST_TOGGLE_MUTE)
      GestureAction.GO_BACK -> performGlobalAction(GLOBAL_ACTION_BACK)
      GestureAction.NONE, GestureAction.TOGGLE_PAUSE -> Unit
    }

    flashActionBadge(action.badgeText)
    if (GestureStateBus.settings.value.hapticFeedback) {
      performHapticTick()
    }
  }

  private fun adjustMediaVolume(direction: Int) {
    val audio = getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
    audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, direction, AudioManager.FLAG_SHOW_UI)
  }

  private fun dispatchVerticalSwipe(swipeUp: Boolean) {
    val (width, height) = screenDimensions()
    val startX = if (swipeUp) width * 0.52f else width * 0.48f
    val endX = if (swipeUp) width * 0.48f else width * 0.52f
    val startY = if (swipeUp) height * 0.76f else height * 0.24f
    val endY = if (swipeUp) height * 0.22f else height * 0.78f

    val path = Path().apply {
      moveTo(startX, startY)
      lineTo(endX, endY)
    }

    val gesture = GestureDescription.Builder()
      .addStroke(GestureDescription.StrokeDescription(path, 0L, 210L))
      .build()

    dispatchGesture(gesture, null, null)
  }

  private fun dispatchDoubleTap() {
    val (width, height) = screenDimensions()
    val tapX = width * 0.5f
    val tapY = height * 0.48f

    val path1 = Path().apply { moveTo(tapX, tapY) }
    val path2 = Path().apply { moveTo(tapX + 4f, tapY - 4f) }

    val gesture = GestureDescription.Builder()
      .addStroke(GestureDescription.StrokeDescription(path1, 0L, 45L))
      .addStroke(GestureDescription.StrokeDescription(path2, 130L, 45L))
      .build()

    dispatchGesture(gesture, null, null)
  }

  private fun dispatchSingleTap() {
    val (width, height) = screenDimensions()
    val path = Path().apply { moveTo(width * 0.5f, height * 0.48f) }
    val gesture = GestureDescription.Builder()
      .addStroke(GestureDescription.StrokeDescription(path, 0L, 50L))
      .build()
    dispatchGesture(gesture, null, null)
  }

  private fun screenDimensions(): Pair<Float, Float> {
    val wm = windowManager ?: return 1080f to 2400f
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
      val bounds = wm.currentWindowMetrics.bounds
      bounds.width().toFloat() to bounds.height().toFloat()
    } else {
      val metrics = resources.displayMetrics
      metrics.widthPixels.toFloat() to metrics.heightPixels.toFloat()
    }
  }

  private fun performHapticTick() {
    val effect = VibrationEffect.createOneShot(28L, VibrationEffect.DEFAULT_AMPLITUDE)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      val vm = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
      vm?.defaultVibrator?.vibrate(effect)
    } else {
      @Suppress("DEPRECATION")
      val vibrator = getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
      vibrator?.vibrate(effect)
    }
  }

  private fun flashActionBadge(label: String) {
    flashLabel = label
    flashResetJob?.cancel()
    flashResetJob = serviceScope.launch {
      delay(1100L)
      flashLabel = null
      updateFloatingPill(
        PillUiState(
          visible = GestureStateBus.isCameraServiceRunning.value &&
            GestureStateBus.settings.value.showFloatingPill,
          paused = GestureStateBus.isGesturePaused.value,
          handDetected = GestureStateBus.telemetry.value.handDetected,
          appAllowed = GestureStateBus.isPackageAllowed(
            GestureStateBus.currentForegroundPackage.value,
            packageName
          )
        )
      )
    }
    pillText?.text = label
  }

  private fun updateFloatingPill(state: PillUiState) {
    if (!state.visible) {
      removeFloatingPill()
      return
    }
    ensureFloatingPillAttached()

    val dotColor = when {
      flashLabel != null -> Color.parseColor("#E040FB")
      state.paused -> Color.parseColor("#FFB300")
      !state.appAllowed -> Color.parseColor("#78909C")
      state.handDetected -> Color.parseColor("#00E676")
      else -> Color.parseColor("#40C4FF")
    }

    (pillDot?.background as? GradientDrawable)?.setColor(dotColor)

    pillText?.text = flashLabel ?: when {
      state.paused -> "Paused"
      !state.appAllowed -> "Standby"
      state.handDetected -> "Hand Ready"
      else -> "Watching"
    }
  }

  private fun ensureFloatingPillAttached() {
    if (pillContainer != null) return
    val wm = windowManager ?: return

    val density = resources.displayMetrics.density
    val padH = (12 * density).toInt()
    val padV = (6 * density).toInt()
    val dotSize = (8 * density).toInt()

    val container = LinearLayout(this).apply {
      orientation = LinearLayout.HORIZONTAL
      gravity = Gravity.CENTER_VERTICAL
      setPadding(padH, padV, padH, padV)
      background = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = 999f
        setColor(Color.argb(210, 18, 18, 26))
        setStroke((1 * density).toInt(), Color.argb(90, 255, 255, 255))
      }
    }

    val dot = android.view.View(this).apply {
      background = GradientDrawable().apply {
        shape = GradientDrawable.OVAL
        setColor(Color.parseColor("#40C4FF"))
      }
    }
    val dotParams = LinearLayout.LayoutParams(dotSize, dotSize).apply {
      marginEnd = (7 * density).toInt()
    }
    container.addView(dot, dotParams)

    val text = TextView(this).apply {
      setTextColor(Color.WHITE)
      setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
      text = "Watching"
    }
    container.addView(text)

    val params = WindowManager.LayoutParams(
      WindowManager.LayoutParams.WRAP_CONTENT,
      WindowManager.LayoutParams.WRAP_CONTENT,
      WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
      WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
        WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
      PixelFormat.TRANSLUCENT
    ).apply {
      gravity = Gravity.TOP or Gravity.END
      x = (16 * density).toInt()
      y = (44 * density).toInt()
    }

    runCatching {
      wm.addView(container, params)
      pillContainer = container
      pillDot = dot
      pillText = text
    }
  }

  private fun removeFloatingPill() {
    val container = pillContainer ?: return
    runCatching { windowManager?.removeView(container) }
    pillContainer = null
    pillDot = null
    pillText = null
  }

  private data class PillUiState(
    val visible: Boolean,
    val paused: Boolean,
    val handDetected: Boolean,
    val appAllowed: Boolean
  )

  companion object {
    fun isEnabledInSettings(context: Context): Boolean {
      val expectedComponent = "${context.packageName}/${ReelAccessibilityService::class.java.name}"
      val enabledServices = Settings.Secure.getString(
        context.contentResolver,
        Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
      ) ?: return false

      val splitter = TextUtils.SimpleStringSplitter(':')
      splitter.setString(enabledServices)
      while (splitter.hasNext()) {
        val component = splitter.next()
        if (component.equals(expectedComponent, ignoreCase = true) ||
          component.equals("${context.packageName}/.service.ReelAccessibilityService", ignoreCase = true)
        ) {
          return true
        }
      }
      return false
    }
  }
}
