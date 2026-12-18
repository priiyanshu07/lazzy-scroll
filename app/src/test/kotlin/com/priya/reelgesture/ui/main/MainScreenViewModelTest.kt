package com.priya.reelgesture.gesture

import com.google.mediapipe.tasks.components.containers.NormalizedLandmark
import com.priya.reelgesture.data.GestureAction
import com.priya.reelgesture.data.GestureMode
import com.priya.reelgesture.data.GestureSettings
import com.priya.reelgesture.data.GestureTrigger
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HandGestureRecognizerTest {

  private fun makeHandLandmarks(
    wristY: Float = 0.7f,
    indexExtended: Boolean = true,
    middleExtended: Boolean = false,
    ringExtended: Boolean = false,
    pinkyExtended: Boolean = false,
    thumbExtended: Boolean = false
  ): List<NormalizedLandmark> {
    val pts = MutableList(21) { idx ->
      NormalizedLandmark.create(0.5f, wristY - 0.05f, 0f)
    }
    // Wrist & palm
    pts[0] = NormalizedLandmark.create(0.5f, wristY, 0f)
    pts[5] = NormalizedLandmark.create(0.45f, wristY - 0.14f, 0f)
    pts[9] = NormalizedLandmark.create(0.50f, wristY - 0.15f, 0f)
    pts[13] = NormalizedLandmark.create(0.55f, wristY - 0.14f, 0f)
    pts[17] = NormalizedLandmark.create(0.60f, wristY - 0.12f, 0f)

    // Thumb
    pts[2] = NormalizedLandmark.create(0.41f, wristY - 0.06f, 0f)
    pts[3] = NormalizedLandmark.create(0.39f, wristY - 0.10f, 0f)
    pts[4] = if (thumbExtended) {
      NormalizedLandmark.create(0.32f, wristY - 0.14f, 0f)
    } else {
      NormalizedLandmark.create(0.48f, wristY - 0.11f, 0f)
    }

    fun setFinger(mcpIdx: Int, pipIdx: Int, dipIdx: Int, tipIdx: Int, x: Float, extended: Boolean) {
      val mcpY = pts[mcpIdx].y()
      pts[pipIdx] = NormalizedLandmark.create(x, mcpY - 0.06f, 0f)
      if (extended) {
        pts[dipIdx] = NormalizedLandmark.create(x, mcpY - 0.11f, 0f)
        pts[tipIdx] = NormalizedLandmark.create(x, mcpY - 0.16f, 0f)
      } else {
        pts[dipIdx] = NormalizedLandmark.create(x, mcpY - 0.02f, 0f)
        pts[tipIdx] = NormalizedLandmark.create(x, mcpY + 0.02f, 0f)
      }
    }

    setFinger(5, 6, 7, 8, 0.45f, indexExtended)
    setFinger(9, 10, 11, 12, 0.50f, middleExtended)
    setFinger(13, 14, 15, 16, 0.55f, ringExtended)
    setFinger(17, 18, 19, 20, 0.60f, pinkyExtended)

    return pts
  }

  @Test
  fun airWaveUp_triggersNextReel() {
    val recognizer = HandGestureRecognizer()
    val settings = GestureSettings(mode = GestureMode.AIR_WAVE, sensitivity = 0.7f, cooldownMs = 1000L)

    val out1 = recognizer.process(makeHandLandmarks(wristY = 0.75f), 1000L, settings, isPaused = false)
    assertNull(out1.triggeredAction)

    val out2 = recognizer.process(makeHandLandmarks(wristY = 0.62f), 1120L, settings, isPaused = false)
    assertNull(out2.triggeredAction)

    val out3 = recognizer.process(makeHandLandmarks(wristY = 0.45f), 1240L, settings, isPaused = false)
    assertEquals(GestureAction.NEXT_REEL, out3.triggeredAction)
  }

  @Test
  fun airWaveDown_triggersPrevReel() {
    val recognizer = HandGestureRecognizer()
    val settings = GestureSettings(mode = GestureMode.AIR_WAVE, sensitivity = 0.7f, cooldownMs = 1000L)

    recognizer.process(makeHandLandmarks(wristY = 0.40f), 1000L, settings, isPaused = false)
    recognizer.process(makeHandLandmarks(wristY = 0.55f), 1120L, settings, isPaused = false)
    val out3 = recognizer.process(makeHandLandmarks(wristY = 0.72f), 1240L, settings, isPaused = false)
    assertEquals(GestureAction.PREV_REEL, out3.triggeredAction)
  }

  @Test
  fun fingerPose_oneAndTwoFingers_triggerScroll() {
    val recognizer = HandGestureRecognizer()
    val settings = GestureSettings(mode = GestureMode.FINGER_POSE, sensitivity = 0.8f, cooldownMs = 800L)

    val oneFinger = makeHandLandmarks(indexExtended = true, middleExtended = false)
    recognizer.process(oneFinger, 1000L, settings, isPaused = false)
    val nextOut = recognizer.process(oneFinger, 1350L, settings, isPaused = false)
    assertEquals(GestureAction.NEXT_REEL, nextOut.triggeredAction)

    // Within cooldown -> suppressed
    val twoFingers = makeHandLandmarks(indexExtended = true, middleExtended = true)
    val suppressed = recognizer.process(twoFingers, 1600L, settings, isPaused = false)
    assertNull(suppressed.triggeredAction)

    // After cooldown + hold -> PREV_REEL
    val prevOut = recognizer.process(twoFingers, 2250L, settings, isPaused = false)
    assertEquals(GestureAction.PREV_REEL, prevOut.triggeredAction)
  }

  @Test
  fun openPalmHold_togglesPauseEvenWhenPaused() {
    val recognizer = HandGestureRecognizer()
    val settings = GestureSettings(
      mode = GestureMode.AIR_WAVE,
      enablePalmPause = true,
      cooldownMs = 800L
    )

    val palm = makeHandLandmarks(
      indexExtended = true,
      middleExtended = true,
      ringExtended = true,
      pinkyExtended = true,
      thumbExtended = true
    )

    recognizer.process(palm, 1000L, settings, isPaused = true)
    val resumeOut = recognizer.process(palm, 1950L, settings, isPaused = true)
    assertEquals(GestureAction.TOGGLE_PAUSE, resumeOut.triggeredAction)
  }

  @Test
  fun customMode_mapsSpecificFeaturesToSpecificGestures() {
    val recognizer = HandGestureRecognizer()
    val settings = GestureSettings(
      mode = GestureMode.CUSTOM,
      sensitivity = 0.8f,
      cooldownMs = 700L,
      customMappings = mapOf(
        GestureTrigger.FIST to GestureAction.VOLUME_UP,
        GestureTrigger.THUMBS_UP to GestureAction.DOUBLE_TAP_LIKE
      )
    )

    val fist = makeHandLandmarks(indexExtended = false, thumbExtended = false)
    recognizer.process(fist, 1000L, settings, isPaused = false)
    val volOut = recognizer.process(fist, 1320L, settings, isPaused = false)
    assertEquals(GestureAction.VOLUME_UP, volOut.triggeredAction)

    // Thumbs up after cooldown
    val thumbsUp = makeHandLandmarks(indexExtended = false, thumbExtended = true)
    recognizer.process(thumbsUp, 2100L, settings, isPaused = false)
    val likeOut = recognizer.process(thumbsUp, 2500L, settings, isPaused = false)
    assertEquals(GestureAction.DOUBLE_TAP_LIKE, likeOut.triggeredAction)
  }
}
