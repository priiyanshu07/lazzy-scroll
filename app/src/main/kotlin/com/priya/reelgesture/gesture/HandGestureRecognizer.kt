package com.priya.reelgesture.gesture

import com.google.mediapipe.tasks.components.containers.NormalizedLandmark
import com.priya.reelgesture.data.GestureAction
import com.priya.reelgesture.data.GestureMode
import com.priya.reelgesture.data.GestureSettings
import com.priya.reelgesture.data.GestureTrigger
import com.priya.reelgesture.data.NormalizedPoint
import kotlin.math.abs
import kotlin.math.hypot

enum class HandPose(val label: String) {
  NONE("No hand"),
  INDEX_UP("☝️ 1 Finger"),
  PEACE("✌️ Peace"),
  THREE_FINGERS("🤟 3 Fingers"),
  THUMBS_UP("👍 Thumbs Up"),
  OPEN_PALM("✋ Open Palm"),
  FIST("✊ Fist"),
  HAND("✋ Hand")
}

data class RecognitionOutput(
  val handDetected: Boolean,
  val landmarks: List<NormalizedPoint>,
  val pose: HandPose,
  val verticalVelocity: Float,
  val triggeredAction: GestureAction?
)

class HandGestureRecognizer {

  private data class MotionSample(val timestampMs: Long, val y: Float)

  private val motionHistory = ArrayDeque<MotionSample>()
  private var lastActionMs: Long = 0L
  private var heldPose: HandPose = HandPose.NONE
  private var heldPoseStartMs: Long = 0L
  private var pauseToggleConsumed: Boolean = false

  fun reset() {
    motionHistory.clear()
    heldPose = HandPose.NONE
    heldPoseStartMs = 0L
    pauseToggleConsumed = false
  }

  fun process(
    landmarks: List<NormalizedLandmark>?,
    timestampMs: Long,
    settings: GestureSettings,
    isPaused: Boolean
  ): RecognitionOutput {
    if (landmarks.isNullOrEmpty() || landmarks.size < 21) {
      motionHistory.clear()
      heldPose = HandPose.NONE
      heldPoseStartMs = 0L
      pauseToggleConsumed = false
      return RecognitionOutput(
        handDetected = false,
        landmarks = emptyList(),
        pose = HandPose.NONE,
        verticalVelocity = 0f,
        triggeredAction = null
      )
    }

    val points = landmarks.map { NormalizedPoint(it.x(), it.y()) }
    val pose = classifyPose(landmarks)

    // Track palm center (wrist + middle MCP) for stable vertical wave detection
    val palmY = (landmarks[0].y() + landmarks[9].y()) * 0.5f
    motionHistory.addLast(MotionSample(timestampMs, palmY))
    while (motionHistory.isNotEmpty() && timestampMs - motionHistory.first().timestampMs > MOTION_WINDOW_MS) {
      motionHistory.removeFirst()
    }

    val velocity = computeVelocity()

    if (pose != heldPose) {
      heldPose = pose
      heldPoseStartMs = timestampMs
      pauseToggleConsumed = false
    }

    val holdDurationMs = timestampMs - heldPoseStartMs
    val inCooldown = (timestampMs - lastActionMs) < settings.cooldownMs

    val pausePoseTrigger = poseToTrigger(pose)
    val isPauseTogglePose = when (settings.mode) {
      GestureMode.CUSTOM ->
        pausePoseTrigger != null && settings.customMappings[pausePoseTrigger] == GestureAction.TOGGLE_PAUSE
      else ->
        settings.enablePalmPause && pose == HandPose.OPEN_PALM
    }

    if (isPauseTogglePose && !pauseToggleConsumed && holdDurationMs >= PALM_HOLD_MS && !inCooldown) {
      lastActionMs = timestampMs
      pauseToggleConsumed = true
      motionHistory.clear()
      return RecognitionOutput(
        handDetected = true,
        landmarks = points,
        pose = pose,
        verticalVelocity = velocity,
        triggeredAction = GestureAction.TOGGLE_PAUSE
      )
    }

    if (isPaused || inCooldown) {
      return RecognitionOutput(
        handDetected = true,
        landmarks = points,
        pose = pose,
        verticalVelocity = velocity,
        triggeredAction = null
      )
    }

    val action = when (settings.mode) {
      GestureMode.AIR_WAVE -> evaluateAirWave(pose, holdDurationMs, settings)
      GestureMode.FINGER_POSE -> evaluateFingerPose(pose, holdDurationMs, settings)
      GestureMode.CUSTOM -> evaluateCustom(pose, holdDurationMs, settings)
    }

    if (action != null && action != GestureAction.NONE) {
      lastActionMs = timestampMs
      motionHistory.clear()
      heldPoseStartMs = timestampMs
      return RecognitionOutput(
        handDetected = true,
        landmarks = points,
        pose = pose,
        verticalVelocity = velocity,
        triggeredAction = action
      )
    }

    return RecognitionOutput(
      handDetected = true,
      landmarks = points,
      pose = pose,
      verticalVelocity = velocity,
      triggeredAction = null
    )
  }

  private fun detectWaveDirection(sensitivity: Float): WaveDirection? {
    if (motionHistory.size < 3) return null
    val oldest = motionHistory.first()
    val newest = motionHistory.last()
    val dt = newest.timestampMs - oldest.timestampMs
    if (dt < MIN_SWIPE_DURATION_MS) return null

    var minSample = motionHistory.first()
    var maxSample = motionHistory.first()
    for (sample in motionHistory) {
      if (sample.y < minSample.y) minSample = sample
      if (sample.y > maxSample.y) maxSample = sample
    }

    val moveThreshold = 0.28f - (sensitivity.coerceIn(0.2f, 1.0f) * 0.16f)
    val delta = maxSample.y - minSample.y
    if (delta < moveThreshold) return null

    return when {
      minSample.timestampMs > maxSample.timestampMs &&
        (minSample.timestampMs - maxSample.timestampMs) >= MIN_SWIPE_DURATION_MS -> WaveDirection.UP
      maxSample.timestampMs > minSample.timestampMs &&
        (maxSample.timestampMs - minSample.timestampMs) >= MIN_SWIPE_DURATION_MS -> WaveDirection.DOWN
      else -> null
    }
  }

  private fun evaluateAirWave(
    pose: HandPose,
    holdDurationMs: Long,
    settings: GestureSettings
  ): GestureAction? {
    when (detectWaveDirection(settings.sensitivity)) {
      WaveDirection.UP ->
        return if (settings.invertScrollDirection) GestureAction.PREV_REEL else GestureAction.NEXT_REEL
      WaveDirection.DOWN ->
        return if (settings.invertScrollDirection) GestureAction.NEXT_REEL else GestureAction.PREV_REEL
      null -> Unit
    }

    if (settings.enableLikeGesture &&
      pose == HandPose.PEACE &&
      holdDurationMs >= LIKE_HOLD_MS &&
      abs(computeVelocity()) < STEADY_VELOCITY_LIMIT
    ) {
      return GestureAction.DOUBLE_TAP_LIKE
    }

    return null
  }

  private fun evaluateFingerPose(
    pose: HandPose,
    holdDurationMs: Long,
    settings: GestureSettings
  ): GestureAction? {
    val poseHoldMs = (440f - settings.sensitivity.coerceIn(0.2f, 1.0f) * 220f).toLong()
    if (holdDurationMs < poseHoldMs) return null

    return when (pose) {
      HandPose.INDEX_UP ->
        if (settings.invertScrollDirection) GestureAction.PREV_REEL else GestureAction.NEXT_REEL
      HandPose.PEACE ->
        if (settings.invertScrollDirection) GestureAction.NEXT_REEL else GestureAction.PREV_REEL
      HandPose.THREE_FINGERS ->
        if (settings.enableLikeGesture) GestureAction.DOUBLE_TAP_LIKE else null
      else -> null
    }
  }

  private fun evaluateCustom(
    pose: HandPose,
    holdDurationMs: Long,
    settings: GestureSettings
  ): GestureAction? {
    val waveDir = detectWaveDirection(settings.sensitivity)
    if (waveDir == WaveDirection.UP) {
      val mapped = settings.customMappings[GestureTrigger.WAVE_UP] ?: GestureAction.NONE
      if (mapped != GestureAction.NONE) return applyInvert(mapped, settings.invertScrollDirection)
    } else if (waveDir == WaveDirection.DOWN) {
      val mapped = settings.customMappings[GestureTrigger.WAVE_DOWN] ?: GestureAction.NONE
      if (mapped != GestureAction.NONE) return applyInvert(mapped, settings.invertScrollDirection)
    }

    val trigger = poseToTrigger(pose) ?: return null
    val mapped = settings.customMappings[trigger] ?: GestureAction.NONE
    if (mapped == GestureAction.NONE || mapped == GestureAction.TOGGLE_PAUSE) return null

    val poseHoldMs = (440f - settings.sensitivity.coerceIn(0.2f, 1.0f) * 220f).toLong()
    val requiredHold = if (mapped == GestureAction.DOUBLE_TAP_LIKE) {
      poseHoldMs.coerceAtLeast(360L)
    } else {
      poseHoldMs
    }

    if (holdDurationMs >= requiredHold && abs(computeVelocity()) < STEADY_VELOCITY_LIMIT) {
      return applyInvert(mapped, settings.invertScrollDirection)
    }
    return null
  }

  private fun applyInvert(action: GestureAction, invert: Boolean): GestureAction {
    if (!invert) return action
    return when (action) {
      GestureAction.NEXT_REEL -> GestureAction.PREV_REEL
      GestureAction.PREV_REEL -> GestureAction.NEXT_REEL
      else -> action
    }
  }

  private fun poseToTrigger(pose: HandPose): GestureTrigger? = when (pose) {
    HandPose.INDEX_UP -> GestureTrigger.INDEX_UP
    HandPose.PEACE -> GestureTrigger.PEACE
    HandPose.THREE_FINGERS -> GestureTrigger.THREE_FINGERS
    HandPose.THUMBS_UP -> GestureTrigger.THUMBS_UP
    HandPose.FIST -> GestureTrigger.FIST
    HandPose.OPEN_PALM -> GestureTrigger.OPEN_PALM
    HandPose.NONE, HandPose.HAND -> null
  }

  private fun computeVelocity(): Float {
    if (motionHistory.size < 2) return 0f
    val first = motionHistory.first()
    val last = motionHistory.last()
    val dtSec = (last.timestampMs - first.timestampMs).coerceAtLeast(1L) / 1000f
    return (last.y - first.y) / dtSec
  }

  private fun classifyPose(lm: List<NormalizedLandmark>): HandPose {
    val wrist = lm[0]
    val indexMcp = lm[5]
    val pinkyMcp = lm[17]
    val palmSize = dist(wrist, lm[9]).coerceAtLeast(0.05f)

    val indexExtended = isFingerExtended(wrist, lm[5], lm[6], lm[8])
    val middleExtended = isFingerExtended(wrist, lm[9], lm[10], lm[12])
    val ringExtended = isFingerExtended(wrist, lm[13], lm[14], lm[16])
    val pinkyExtended = isFingerExtended(wrist, lm[17], lm[18], lm[20])
    val thumbExtended = dist(pinkyMcp, lm[4]) > dist(pinkyMcp, lm[3]) * 1.12f &&
      dist(indexMcp, lm[4]) > palmSize * 0.45f

    val fingerCount = listOf(indexExtended, middleExtended, ringExtended, pinkyExtended).count { it }

    return when {
      fingerCount == 0 && !thumbExtended -> HandPose.FIST
      fingerCount == 0 && thumbExtended && lm[4].y() < lm[2].y() - 0.03f -> HandPose.THUMBS_UP
      indexExtended && !middleExtended && !ringExtended && !pinkyExtended -> HandPose.INDEX_UP
      indexExtended && middleExtended && !ringExtended && !pinkyExtended -> HandPose.PEACE
      indexExtended && middleExtended && ringExtended && !pinkyExtended -> HandPose.THREE_FINGERS
      fingerCount == 4 -> HandPose.OPEN_PALM
      else -> HandPose.HAND
    }
  }

  private fun isFingerExtended(
    wrist: NormalizedLandmark,
    mcp: NormalizedLandmark,
    pip: NormalizedLandmark,
    tip: NormalizedLandmark
  ): Boolean {
    val wristToTip = dist(wrist, tip)
    val wristToPip = dist(wrist, pip)
    val wristToMcp = dist(wrist, mcp)
    return wristToTip > wristToPip * 1.12f && wristToTip > wristToMcp * 1.25f
  }

  private fun dist(a: NormalizedLandmark, b: NormalizedLandmark): Float {
    return hypot(a.x() - b.x(), a.y() - b.y())
  }

  private enum class WaveDirection { UP, DOWN }

  private companion object {
    const val MOTION_WINDOW_MS = 380L
    const val MIN_SWIPE_DURATION_MS = 65L
    const val LIKE_HOLD_MS = 550L
    const val PALM_HOLD_MS = 850L
    const val STEADY_VELOCITY_LIMIT = 0.28f
  }
}
