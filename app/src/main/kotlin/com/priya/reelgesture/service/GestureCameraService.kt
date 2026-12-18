package com.priya.reelgesture.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.Matrix
import android.os.Build
import android.os.SystemClock
import android.util.Size
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarker
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarkerResult
import com.priya.reelgesture.MainActivity
import com.priya.reelgesture.R
import com.priya.reelgesture.data.GestureStateBus
import com.priya.reelgesture.data.SettingsStore
import com.priya.reelgesture.gesture.HandGestureRecognizer
import kotlinx.coroutines.launch
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class GestureCameraService : LifecycleService() {

  private lateinit var cameraExecutor: ExecutorService
  private var cameraProvider: ProcessCameraProvider? = null
  private var handLandmarker: HandLandmarker? = null
  private val recognizer = HandGestureRecognizer()

  @Volatile
  private var lastProcessedMs: Long = 0L
  private var fpsCounter = 0
  private var fpsWindowStartMs = 0L
  private var currentFps = 0

  override fun onCreate() {
    super.onCreate()
    GestureStateBus.setSettings(SettingsStore(this).load())
    cameraExecutor = Executors.newSingleThreadExecutor()
    createNotificationChannel()

    val notification = buildNotification(paused = GestureStateBus.isGesturePaused.value)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      startForeground(
        NOTIFICATION_ID,
        notification,
        ServiceInfo.FOREGROUND_SERVICE_TYPE_CAMERA
      )
    } else {
      startForeground(NOTIFICATION_ID, notification)
    }

    GestureStateBus.setCameraServiceRunning(true)
    initHandLandmarker()
    startCamera()

    lifecycleScope.launch {
      GestureStateBus.isGesturePaused.collect { paused ->
        val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(NOTIFICATION_ID, buildNotification(paused))
      }
    }
  }

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    super.onStartCommand(intent, flags, startId)
    when (intent?.action) {
      ACTION_STOP -> {
        stopSelf()
        return START_NOT_STICKY
      }
      ACTION_TOGGLE_PAUSE -> {
        GestureStateBus.toggleGesturePaused()
      }
    }
    return START_STICKY
  }

  override fun onDestroy() {
    GestureStateBus.setCameraServiceRunning(false)
    runCatching { cameraProvider?.unbindAll() }
    runCatching { handLandmarker?.close() }
    cameraExecutor.shutdown()
    super.onDestroy()
  }

  private fun initHandLandmarker() {
    runCatching {
      val baseOptions = BaseOptions.builder()
        .setModelAssetPath("hand_landmarker.task")
        .build()

      val options = HandLandmarker.HandLandmarkerOptions.builder()
        .setBaseOptions(baseOptions)
        .setRunningMode(RunningMode.LIVE_STREAM)
        .setNumHands(1)
        .setMinHandDetectionConfidence(0.55f)
        .setMinHandPresenceConfidence(0.55f)
        .setMinTrackingConfidence(0.5f)
        .setResultListener { result, _ -> onHandLandmarkerResult(result) }
        .setErrorListener { error ->
          GestureStateBus.updateTelemetry {
            it.copy(errorMessage = error.message ?: "Hand detector error")
          }
        }
        .build()

      handLandmarker = HandLandmarker.createFromOptions(this, options)
      GestureStateBus.updateTelemetry { it.copy(errorMessage = null) }
    }.onFailure { err ->
      GestureStateBus.updateTelemetry {
        it.copy(errorMessage = "Failed to initialize hand model: ${err.localizedMessage}")
      }
    }
  }

  private fun startCamera() {
    val providerFuture = ProcessCameraProvider.getInstance(this)
    providerFuture.addListener({
      val provider = runCatching { providerFuture.get() }.getOrNull() ?: return@addListener
      cameraProvider = provider

      val resolutionSelector = ResolutionSelector.Builder()
        .setResolutionStrategy(
          ResolutionStrategy(
            Size(480, 360),
            ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER
          )
        )
        .build()

      val imageAnalysis = ImageAnalysis.Builder()
        .setResolutionSelector(resolutionSelector)
        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
        .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
        .build()

      imageAnalysis.setAnalyzer(cameraExecutor) { imageProxy ->
        analyzeFrame(imageProxy)
      }

      val selector = if (provider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA)) {
        CameraSelector.DEFAULT_FRONT_CAMERA
      } else {
        CameraSelector.DEFAULT_BACK_CAMERA
      }

      runCatching {
        provider.unbindAll()
        provider.bindToLifecycle(this, selector, imageAnalysis)
      }.onFailure { err ->
        GestureStateBus.updateTelemetry {
          it.copy(errorMessage = "Camera bind error: ${err.localizedMessage}")
        }
      }
    }, ContextCompat.getMainExecutor(this))
  }

  private fun analyzeFrame(imageProxy: ImageProxy) {
    try {
      val now = SystemClock.uptimeMillis()
      if (now - lastProcessedMs < FRAME_INTERVAL_MS) {
        return
      }
      val landmarker = handLandmarker ?: return
      lastProcessedMs = now

      val rawBitmap = imageProxy.toBitmap()
      val transformed = transformFrontCameraBitmap(rawBitmap, imageProxy.imageInfo.rotationDegrees)
      if (transformed !== rawBitmap) {
        rawBitmap.recycle()
      }

      val mpImage = BitmapImageBuilder(transformed).build()
      landmarker.detectAsync(mpImage, now)
      transformed.recycle()
    } catch (_: Throwable) {
      // Ignore transient frame conversion issues
    } finally {
      imageProxy.close()
    }
  }

  private fun transformFrontCameraBitmap(source: Bitmap, rotationDegrees: Int): Bitmap {
    val matrix = Matrix().apply {
      postRotate(rotationDegrees.toFloat())
      // Mirror front camera horizontally so skeleton visualizer matches user's natural mirror view
      postScale(-1f, 1f)
    }
    return Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, false)
  }

  private fun onHandLandmarkerResult(result: HandLandmarkerResult) {
    val now = SystemClock.uptimeMillis()
    if (fpsWindowStartMs == 0L) fpsWindowStartMs = now
    fpsCounter++
    if (now - fpsWindowStartMs >= 1000L) {
      currentFps = fpsCounter
      fpsCounter = 0
      fpsWindowStartMs = now
    }

    val landmarks = result.landmarks().firstOrNull()
    val settings = GestureStateBus.settings.value
    val isPaused = GestureStateBus.isGesturePaused.value

    val output = recognizer.process(
      landmarks = landmarks,
      timestampMs = now,
      settings = settings,
      isPaused = isPaused
    )

    GestureStateBus.updateTelemetry { prev ->
      prev.copy(
        handDetected = output.handDetected,
        landmarks = output.landmarks,
        activePoseLabel = if (isPaused && output.handDetected) "${output.pose.label} (Paused)" else output.pose.label,
        verticalVelocity = output.verticalVelocity,
        fps = currentFps
      )
    }

    output.triggeredAction?.let { action ->
      GestureStateBus.emitAction(action)
    }
  }

  private fun createNotificationChannel() {
    val channel = NotificationChannel(
      CHANNEL_ID,
      "Hand Gesture Control",
      NotificationManager.IMPORTANCE_LOW
    ).apply {
      description = "Active while detecting hand gestures for Reels scrolling"
      setShowBadge(false)
    }
    val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
    nm.createNotificationChannel(channel)
  }

  private fun buildNotification(paused: Boolean): Notification {
    val openAppIntent = PendingIntent.getActivity(
      this,
      0,
      Intent(this, MainActivity::class.java),
      PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    )

    val toggleIntent = PendingIntent.getService(
      this,
      1,
      Intent(this, GestureCameraService::class.java).apply { action = ACTION_TOGGLE_PAUSE },
      PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    )

    val stopIntent = PendingIntent.getService(
      this,
      2,
      Intent(this, GestureCameraService::class.java).apply { action = ACTION_STOP },
      PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    )

    val statusText = if (paused) {
      "Paused — show open palm ✋ or tap Resume"
    } else {
      "Watching hand gestures for Reels scrolling"
    }

    return NotificationCompat.Builder(this, CHANNEL_ID)
      .setSmallIcon(R.mipmap.ic_launcher)
      .setContentTitle("Lazzy Scroll Active")
      .setContentText(statusText)
      .setOngoing(true)
      .setOnlyAlertOnce(true)
      .setContentIntent(openAppIntent)
      .addAction(0, if (paused) "Resume" else "Pause", toggleIntent)
      .addAction(0, "Stop", stopIntent)
      .build()
  }

  companion object {
    private const val CHANNEL_ID = "reel_gesture_channel"
    private const val NOTIFICATION_ID = 4201
    private const val FRAME_INTERVAL_MS = 55L // ~18 FPS

    const val ACTION_STOP = "com.priya.reelgesture.ACTION_STOP"
    const val ACTION_TOGGLE_PAUSE = "com.priya.reelgesture.ACTION_TOGGLE_PAUSE"

    fun start(context: Context) {
      val intent = Intent(context, GestureCameraService::class.java)
      ContextCompat.startForegroundService(context, intent)
    }

    fun stop(context: Context) {
      val intent = Intent(context, GestureCameraService::class.java).apply {
        action = ACTION_STOP
      }
      context.startService(intent)
    }
  }
}
