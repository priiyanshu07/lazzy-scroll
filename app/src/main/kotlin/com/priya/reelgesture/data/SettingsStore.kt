package com.priya.reelgesture.data

import android.content.Context
import android.content.SharedPreferences

class SettingsStore(context: Context) {
  private val prefs: SharedPreferences =
    context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

  fun load(): GestureSettings {
    val modeName = prefs.getString(KEY_MODE, GestureMode.AIR_WAVE.name)
    val filterName = prefs.getString(KEY_FILTER, TargetAppFilter.INSTAGRAM_ONLY.name)
    val defaults = defaultCustomMappings()
    val loadedMappings = GestureTrigger.entries.associateWith { trigger ->
      val savedActionName = prefs.getString("$KEY_CUSTOM_PREFIX${trigger.name}", null)
      val fallback = defaults[trigger] ?: GestureAction.NONE
      if (savedActionName != null) {
        runCatching { GestureAction.valueOf(savedActionName) }.getOrDefault(fallback)
      } else {
        fallback
      }
    }

    return GestureSettings(
      mode = runCatching { GestureMode.valueOf(modeName ?: "") }.getOrDefault(GestureMode.AIR_WAVE),
      targetFilter = runCatching { TargetAppFilter.valueOf(filterName ?: "") }
        .getOrDefault(TargetAppFilter.INSTAGRAM_ONLY),
      sensitivity = prefs.getFloat(KEY_SENSITIVITY, 0.65f).coerceIn(0.2f, 1.0f),
      cooldownMs = prefs.getLong(KEY_COOLDOWN_MS, 1100L).coerceIn(600L, 2500L),
      enableLikeGesture = prefs.getBoolean(KEY_ENABLE_LIKE, true),
      enablePalmPause = prefs.getBoolean(KEY_ENABLE_PALM_PAUSE, true),
      showFloatingPill = prefs.getBoolean(KEY_FLOATING_PILL, true),
      hapticFeedback = prefs.getBoolean(KEY_HAPTIC, true),
      invertScrollDirection = prefs.getBoolean(KEY_INVERT, false),
      customMappings = loadedMappings
    )
  }

  fun save(settings: GestureSettings) {
    val editor = prefs.edit()
      .putString(KEY_MODE, settings.mode.name)
      .putString(KEY_FILTER, settings.targetFilter.name)
      .putFloat(KEY_SENSITIVITY, settings.sensitivity)
      .putLong(KEY_COOLDOWN_MS, settings.cooldownMs)
      .putBoolean(KEY_ENABLE_LIKE, settings.enableLikeGesture)
      .putBoolean(KEY_ENABLE_PALM_PAUSE, settings.enablePalmPause)
      .putBoolean(KEY_FLOATING_PILL, settings.showFloatingPill)
      .putBoolean(KEY_HAPTIC, settings.hapticFeedback)
      .putBoolean(KEY_INVERT, settings.invertScrollDirection)

    GestureTrigger.entries.forEach { trigger ->
      val action = settings.customMappings[trigger] ?: GestureAction.NONE
      editor.putString("$KEY_CUSTOM_PREFIX${trigger.name}", action.name)
    }

    editor.apply()
  }

  private companion object {
    const val PREFS_NAME = "reel_gesture_settings"
    const val KEY_MODE = "mode"
    const val KEY_FILTER = "target_filter"
    const val KEY_SENSITIVITY = "sensitivity"
    const val KEY_COOLDOWN_MS = "cooldown_ms"
    const val KEY_ENABLE_LIKE = "enable_like"
    const val KEY_ENABLE_PALM_PAUSE = "enable_palm_pause"
    const val KEY_FLOATING_PILL = "show_floating_pill"
    const val KEY_HAPTIC = "haptic"
    const val KEY_INVERT = "invert_scroll"
    const val KEY_CUSTOM_PREFIX = "custom_map_"
  }
}
