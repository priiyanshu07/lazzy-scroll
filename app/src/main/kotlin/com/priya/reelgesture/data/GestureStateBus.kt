package com.priya.reelgesture.data

import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

object GestureStateBus {
  private val _settings = MutableStateFlow(GestureSettings())
  val settings: StateFlow<GestureSettings> = _settings.asStateFlow()

  private val _telemetry = MutableStateFlow(GestureTelemetry())
  val telemetry: StateFlow<GestureTelemetry> = _telemetry.asStateFlow()

  private val _isCameraServiceRunning = MutableStateFlow(false)
  val isCameraServiceRunning: StateFlow<Boolean> = _isCameraServiceRunning.asStateFlow()

  private val _isGesturePaused = MutableStateFlow(false)
  val isGesturePaused: StateFlow<Boolean> = _isGesturePaused.asStateFlow()

  private val _isAccessibilityConnected = MutableStateFlow(false)
  val isAccessibilityConnected: StateFlow<Boolean> = _isAccessibilityConnected.asStateFlow()

  private val _currentForegroundPackage = MutableStateFlow<String?>(null)
  val currentForegroundPackage: StateFlow<String?> = _currentForegroundPackage.asStateFlow()

  private val _actionEvents = MutableSharedFlow<GestureAction>(
    replay = 0,
    extraBufferCapacity = 16,
    onBufferOverflow = BufferOverflow.DROP_OLDEST
  )
  val actionEvents: SharedFlow<GestureAction> = _actionEvents.asSharedFlow()

  fun updateSettings(transform: (GestureSettings) -> GestureSettings) {
    _settings.update(transform)
  }

  fun setSettings(newSettings: GestureSettings) {
    _settings.value = newSettings
  }

  fun updateTelemetry(transform: (GestureTelemetry) -> GestureTelemetry) {
    _telemetry.update(transform)
  }

  fun setCameraServiceRunning(running: Boolean) {
    _isCameraServiceRunning.value = running
    if (!running) {
      _isGesturePaused.value = false
      _telemetry.update {
        it.copy(
          handDetected = false,
          landmarks = emptyList(),
          activePoseLabel = "Stopped",
          verticalVelocity = 0f,
          fps = 0
        )
      }
    }
  }

  fun setGesturePaused(paused: Boolean) {
    _isGesturePaused.value = paused
  }

  fun toggleGesturePaused() {
    _isGesturePaused.update { !it }
  }

  fun setAccessibilityConnected(connected: Boolean) {
    _isAccessibilityConnected.value = connected
  }

  fun setCurrentForegroundPackage(packageName: String?) {
    if (!packageName.isNullOrBlank()) {
      _currentForegroundPackage.value = packageName
    }
  }

  fun emitAction(action: GestureAction) {
    if (action == GestureAction.TOGGLE_PAUSE) {
      toggleGesturePaused()
      _telemetry.update {
        it.copy(
          lastAction = action,
          lastActionTimestampMs = System.currentTimeMillis()
        )
      }
      return
    }
    if (_isGesturePaused.value) return

    _telemetry.update {
      it.copy(
        lastAction = action,
        lastActionTimestampMs = System.currentTimeMillis(),
        scrollCount = if (action == GestureAction.NEXT_REEL || action == GestureAction.PREV_REEL) {
          it.scrollCount + 1
        } else {
          it.scrollCount
        }
      )
    }
    _actionEvents.tryEmit(action)
  }

  fun isPackageAllowed(packageName: String?, ownPackageName: String): Boolean {
    val filter = _settings.value.targetFilter
    if (filter == TargetAppFilter.ALL_APPS) return true
    if (packageName == ownPackageName) return true
    if (packageName == null) return false

    return when (filter) {
      TargetAppFilter.INSTAGRAM_ONLY ->
        packageName == "com.instagram.android" || packageName == "com.instagram.lite"
      TargetAppFilter.SHORT_VIDEO_APPS ->
        packageName in SHORT_VIDEO_PACKAGES
      TargetAppFilter.ALL_APPS -> true
    }
  }

  private val SHORT_VIDEO_PACKAGES = setOf(
    "com.instagram.android",
    "com.instagram.lite",
    "com.google.android.youtube",
    "com.zhiliaoapp.musically",
    "com.ss.android.ugc.trill"
  )
}
