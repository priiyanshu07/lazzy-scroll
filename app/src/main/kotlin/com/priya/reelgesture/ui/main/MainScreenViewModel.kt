package com.priya.reelgesture.ui.main

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.priya.reelgesture.data.GestureAction
import com.priya.reelgesture.data.GestureMode
import com.priya.reelgesture.data.GestureSettings
import com.priya.reelgesture.data.GestureStateBus
import com.priya.reelgesture.data.GestureTrigger
import com.priya.reelgesture.data.SettingsStore
import com.priya.reelgesture.data.TargetAppFilter
import com.priya.reelgesture.data.defaultCustomMappings

class MainScreenViewModel(application: Application) : AndroidViewModel(application) {

  private val store = SettingsStore(application)

  init {
    GestureStateBus.setSettings(store.load())
  }

  val settings = GestureStateBus.settings
  val telemetry = GestureStateBus.telemetry
  val isRunning = GestureStateBus.isCameraServiceRunning
  val isPaused = GestureStateBus.isGesturePaused
  val isAccessibilityConnected = GestureStateBus.isAccessibilityConnected

  fun updateMode(mode: GestureMode) = updateAndSave { it.copy(mode = mode) }

  fun updateTargetFilter(filter: TargetAppFilter) = updateAndSave { it.copy(targetFilter = filter) }

  fun updateSensitivity(sensitivity: Float) = updateAndSave { it.copy(sensitivity = sensitivity) }

  fun updateCooldown(cooldownMs: Long) = updateAndSave { it.copy(cooldownMs = cooldownMs) }

  fun setLikeGestureEnabled(enabled: Boolean) = updateAndSave { it.copy(enableLikeGesture = enabled) }

  fun setPalmPauseEnabled(enabled: Boolean) = updateAndSave { it.copy(enablePalmPause = enabled) }

  fun setFloatingPillEnabled(enabled: Boolean) = updateAndSave { it.copy(showFloatingPill = enabled) }

  fun setHapticEnabled(enabled: Boolean) = updateAndSave { it.copy(hapticFeedback = enabled) }

  fun setInvertScroll(inverted: Boolean) = updateAndSave { it.copy(invertScrollDirection = inverted) }

  fun updateCustomMapping(trigger: GestureTrigger, action: GestureAction) {
    updateAndSave { current ->
      val nextMap = current.customMappings.toMutableMap().apply {
        put(trigger, action)
      }
      current.copy(customMappings = nextMap)
    }
  }

  fun resetCustomMappings() {
    updateAndSave { it.copy(customMappings = defaultCustomMappings()) }
  }

  private fun updateAndSave(transform: (GestureSettings) -> GestureSettings) {
    GestureStateBus.updateSettings { current ->
      val updated = transform(current)
      store.save(updated)
      updated
    }
  }
}
