package com.priya.reelgesture.ui.main

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Slideshow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.priya.reelgesture.R
import com.priya.reelgesture.data.GestureAction
import com.priya.reelgesture.data.GestureMode
import com.priya.reelgesture.data.GestureSettings
import com.priya.reelgesture.data.GestureTrigger
import com.priya.reelgesture.data.TargetAppFilter
import com.priya.reelgesture.service.GestureCameraService
import com.priya.reelgesture.service.ReelAccessibilityService
import com.priya.reelgesture.ui.components.HandSkeletonCard
import kotlin.math.roundToInt

private val AccentMagenta = Color(0xFFE1306C)
private val AccentPurple = Color(0xFF833AB4)
private val AccentCyan = Color(0xFF40C4FF)
private val CardBg = Color(0xFF141622)
private val SurfaceDark = Color(0xFF0B0D14)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
  onOpenTestReels: () -> Unit,
  modifier: Modifier = Modifier,
  viewModel: MainScreenViewModel = viewModel()
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current

  val settings by viewModel.settings.collectAsStateWithLifecycle()
  val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
  val isRunning by viewModel.isRunning.collectAsStateWithLifecycle()
  val isPaused by viewModel.isPaused.collectAsStateWithLifecycle()
  val isAccessibilityBound by viewModel.isAccessibilityConnected.collectAsStateWithLifecycle()

  var hasCameraPermission by remember { mutableStateOf(checkCameraPermission(context)) }
  var hasNotificationPermission by remember { mutableStateOf(checkNotificationPermission(context)) }
  var isAccessibilityEnabled by remember { mutableStateOf(ReelAccessibilityService.isEnabledInSettings(context)) }
  var editingTrigger by remember { mutableStateOf<GestureTrigger?>(null) }

  fun refreshStatuses() {
    hasCameraPermission = checkCameraPermission(context)
    hasNotificationPermission = checkNotificationPermission(context)
    isAccessibilityEnabled = ReelAccessibilityService.isEnabledInSettings(context) || isAccessibilityBound
  }

  DisposableEffect(lifecycleOwner, isAccessibilityBound) {
    refreshStatuses()
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        refreshStatuses()
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  val cameraLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.RequestPermission()
  ) { granted ->
    hasCameraPermission = granted
  }

  val notificationLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.RequestPermission()
  ) { granted ->
    hasNotificationPermission = granted
  }

  val accessibilityReady = isAccessibilityEnabled || isAccessibilityBound
  val allReady = hasCameraPermission && accessibilityReady

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = SurfaceDark,
    topBar = {
      TopAppBar(
        title = {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            Image(
              painter = painterResource(id = R.drawable.ic_app_logo),
              contentDescription = "Lazzy Scroll Logo",
              contentScale = ContentScale.Crop,
              modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(10.dp))
            )
            Column {
              Text(
                text = "Lazzy Scroll",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White
              )
              Text(
                text = "Touchless Instagram Reels Controller",
                style = MaterialTheme.typography.labelSmall,
                color = Color(0x99FFFFFF)
              )
            }
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(
          containerColor = SurfaceDark
        )
      )
    }
  ) { innerPadding ->
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
      // 1. Hero Action Card
      item {
        HeroControlCard(
          isRunning = isRunning,
          isPaused = isPaused,
          allReady = allReady,
          onStartStop = {
            if (isRunning) {
              GestureCameraService.stop(context)
            } else {
              if (!hasCameraPermission) {
                cameraLauncher.launch(Manifest.permission.CAMERA)
              } else if (!accessibilityReady) {
                Toast.makeText(context, "Enable Accessibility Service first", Toast.LENGTH_SHORT).show()
                openAccessibilitySettings(context)
              } else {
                GestureCameraService.start(context)
              }
            }
          },
          onTogglePause = {
            val intent = Intent(context, GestureCameraService::class.java).apply {
              action = GestureCameraService.ACTION_TOGGLE_PAUSE
            }
            context.startService(intent)
          },
          onOpenInstagram = { openInstagramApp(context) },
          onOpenTestReels = onOpenTestReels
        )
      }

      // 2. Live Hand Skeleton Visualizer (visible when running)
      item {
        AnimatedVisibility(visible = isRunning) {
          HandSkeletonCard(
            telemetry = telemetry,
            isPaused = isPaused
          )
        }
      }

      // 3. Setup Checklist
      item {
        SetupChecklistCard(
          hasCameraPermission = hasCameraPermission,
          hasNotificationPermission = hasNotificationPermission,
          accessibilityReady = accessibilityReady,
          onRequestCamera = { cameraLauncher.launch(Manifest.permission.CAMERA) },
          onRequestNotifications = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
              notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
          },
          onOpenAccessibility = { openAccessibilitySettings(context) },
          onOpenAppInfo = { openAppInfoSettings(context) }
        )
      }

      // 4. Gesture Guide
      item {
        GestureGuideCard(settings = settings)
      }

      // 5. Controls & Tuning
      item {
        SettingsCard(
          settings = settings,
          onModeChange = viewModel::updateMode,
          onFilterChange = viewModel::updateTargetFilter,
          onSensitivityChange = viewModel::updateSensitivity,
          onCooldownChange = viewModel::updateCooldown,
          onLikeToggle = viewModel::setLikeGestureEnabled,
          onPalmPauseToggle = viewModel::setPalmPauseEnabled,
          onPillToggle = viewModel::setFloatingPillEnabled,
          onHapticToggle = viewModel::setHapticEnabled,
          onInvertToggle = viewModel::setInvertScroll,
          onEditTrigger = { editingTrigger = it },
          onResetCustomMappings = viewModel::resetCustomMappings
        )
      }

      item {
        Spacer(Modifier.height(16.dp))
      }
    }
  }

  editingTrigger?.let { trigger ->
    val currentAction = settings.customMappings[trigger] ?: GestureAction.NONE
    ActionPickerSheet(
      trigger = trigger,
      selectedAction = currentAction,
      onSelectAction = { action ->
        viewModel.updateCustomMapping(trigger, action)
        editingTrigger = null
      },
      onDismiss = { editingTrigger = null }
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ActionPickerSheet(
  trigger: GestureTrigger,
  selectedAction: GestureAction,
  onSelectAction: (GestureAction) -> Unit,
  onDismiss: () -> Unit
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = Color(0xFF171A28),
    contentColor = Color.White
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 20.dp)
        .padding(bottom = 28.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      Text(
        text = "Action for ${trigger.label}",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = Color.White
      )
      Text(
        text = trigger.hint,
        style = MaterialTheme.typography.bodySmall,
        color = Color(0x99FFFFFF)
      )
      Spacer(Modifier.height(6.dp))

      GestureAction.entries.forEach { action ->
        val selected = action == selectedAction
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) Color(0x33E1306C) else Color(0x0DFFFFFF))
            .border(
              width = 1.dp,
              color = if (selected) AccentMagenta else Color.Transparent,
              shape = RoundedCornerShape(12.dp)
            )
            .clickable { onSelectAction(action) }
            .padding(horizontal = 14.dp, vertical = 12.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = action.label,
              style = MaterialTheme.typography.bodyMedium,
              fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
              color = Color.White
            )
          }
          if (selected) {
            Icon(
              imageVector = Icons.Default.Check,
              contentDescription = "Selected",
              tint = AccentMagenta
            )
          }
        }
      }
    }
  }
}

@Composable
private fun HeroControlCard(
  isRunning: Boolean,
  isPaused: Boolean,
  allReady: Boolean,
  onStartStop: () -> Unit,
  onTogglePause: () -> Unit,
  onOpenInstagram: () -> Unit,
  onOpenTestReels: () -> Unit
) {
  Card(
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(containerColor = CardBg)
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = when {
              isRunning && isPaused -> "Gesture Control Paused"
              isRunning -> "Hand Control Active"
              allReady -> "Ready for Hands-Free Reels"
              else -> "Complete Setup Below"
            },
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = Color.White
          )
          Spacer(Modifier.height(2.dp))
          Text(
            text = if (isRunning) {
              "Switch to Instagram Reels and use your configured hand gestures."
            } else {
              "Starts front-camera hand tracking in the background while you watch Reels."
            },
            style = MaterialTheme.typography.bodySmall,
            color = Color(0xAAFFFFFF)
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Button(
          onClick = onStartStop,
          modifier = Modifier
            .weight(1f)
            .height(50.dp),
          shape = RoundedCornerShape(14.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = if (isRunning) Color(0xFFE53935) else AccentMagenta,
            contentColor = Color.White
          )
        ) {
          Icon(
            imageVector = if (isRunning) Icons.Default.Stop else Icons.Default.PlayArrow,
            contentDescription = null
          )
          Spacer(Modifier.width(8.dp))
          Text(
            text = if (isRunning) "Stop Control" else "Start Hand Control",
            fontWeight = FontWeight.Bold
          )
        }

        if (isRunning) {
          OutlinedButton(
            onClick = onTogglePause,
            modifier = Modifier.height(50.dp),
            shape = RoundedCornerShape(14.dp)
          ) {
            Icon(
              imageVector = if (isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
              contentDescription = null,
              tint = Color.White
            )
            Spacer(Modifier.width(6.dp))
            Text(
              text = if (isPaused) "Resume" else "Pause",
              color = Color.White
            )
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        OutlinedButton(
          onClick = onOpenInstagram,
          modifier = Modifier.weight(1f),
          shape = RoundedCornerShape(12.dp)
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            tint = AccentCyan
          )
          Spacer(Modifier.width(6.dp))
          Text("Open Instagram", color = Color.White)
        }

        OutlinedButton(
          onClick = onOpenTestReels,
          modifier = Modifier.weight(1f),
          shape = RoundedCornerShape(12.dp)
        ) {
          Icon(
            imageVector = Icons.Default.Slideshow,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            tint = AccentMagenta
          )
          Spacer(Modifier.width(6.dp))
          Text("Test Feed", color = Color.White)
        }
      }
    }
  }
}

@Composable
private fun SetupChecklistCard(
  hasCameraPermission: Boolean,
  hasNotificationPermission: Boolean,
  accessibilityReady: Boolean,
  onRequestCamera: () -> Unit,
  onRequestNotifications: () -> Unit,
  onOpenAccessibility: () -> Unit,
  onOpenAppInfo: () -> Unit
) {
  Card(
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = CardBg)
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Text(
        text = "Permissions & Setup",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = Color.White
      )

      ChecklistRow(
        icon = Icons.Default.Videocam,
        title = "Front Camera Access",
        subtitle = "Reads hand motion on-device only",
        done = hasCameraPermission,
        actionLabel = "Allow",
        onClick = onRequestCamera
      )

      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ChecklistRow(
          icon = Icons.Default.Notifications,
          title = "Status Notification",
          subtitle = "Keeps gesture control running cleanly",
          done = hasNotificationPermission,
          actionLabel = "Allow",
          onClick = onRequestNotifications
        )
      }

      ChecklistRow(
        icon = Icons.Default.AccessibilityNew,
        title = "Accessibility Gesture Service",
        subtitle = "Performs swipe & custom actions over Reels",
        done = accessibilityReady,
        actionLabel = if (accessibilityReady) "Enabled" else "Enable",
        onClick = onOpenAccessibility
      )

      if (!accessibilityReady && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = Color(0x1AFFB300)
        ) {
          Column(modifier = Modifier.padding(12.dp)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              Icon(
                imageVector = Icons.Default.Info,
                contentDescription = null,
                tint = Color(0xFFFFCA28),
                modifier = Modifier.size(16.dp)
              )
              Text(
                text = "Android 13+ Sideload Tip",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFFFCA28)
              )
            }
            Spacer(Modifier.height(4.dp))
            Text(
              text = "If \"Lazzy Scroll Hand Scroller\" is greyed out in Accessibility Settings, tap Open App Info → tap the ⋮ menu (top-right) → \"Allow restricted settings\".",
              style = MaterialTheme.typography.bodySmall,
              color = Color(0xCCFFFFFF)
            )
            TextButton(
              onClick = onOpenAppInfo,
              contentPadding = PaddingValues(0.dp)
            ) {
              Text("Open App Info", color = AccentCyan)
            }
          }
        }
      }
    }
  }
}

@Composable
private fun ChecklistRow(
  icon: ImageVector,
  title: String,
  subtitle: String,
  done: Boolean,
  actionLabel: String,
  onClick: () -> Unit
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(12.dp))
      .background(Color(0x0DFFFFFF))
      .clickable(enabled = !done, onClick = onClick)
      .padding(horizontal = 12.dp, vertical = 10.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = if (done) Color(0xFF00E676) else AccentCyan,
      modifier = Modifier.size(22.dp)
    )
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.SemiBold,
        color = Color.White
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = Color(0x99FFFFFF)
      )
    }
    if (done) {
      Icon(
        imageVector = Icons.Default.CheckCircle,
        contentDescription = "Done",
        tint = Color(0xFF00E676)
      )
    } else {
      Surface(
        shape = RoundedCornerShape(999.dp),
        color = AccentMagenta
      ) {
        Text(
          text = actionLabel,
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.Bold,
          color = Color.White
        )
      }
    }
  }
}

@Composable
private fun GestureGuideCard(settings: GestureSettings) {
  Card(
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = CardBg)
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      Text(
        text = "Gesture Guide • ${settings.mode.label}",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = Color.White
      )

      when (settings.mode) {
        GestureMode.AIR_WAVE -> {
          GuideRow("👋 Wave / Flick UP", if (settings.invertScrollDirection) "Previous Reel" else "Next Reel")
          GuideRow("👋 Wave / Flick DOWN", if (settings.invertScrollDirection) "Next Reel" else "Previous Reel")
          if (settings.enableLikeGesture) {
            GuideRow("✌️ Hold Peace (0.6s)", "Double-Tap Like")
          }
          if (settings.enablePalmPause) {
            GuideRow("✋ Hold Open Palm (0.9s)", "Pause / Resume Detection")
          }
        }
        GestureMode.FINGER_POSE -> {
          GuideRow("☝️ Hold 1 Finger", if (settings.invertScrollDirection) "Previous Reel" else "Next Reel")
          GuideRow("✌️ Hold 2 Fingers", if (settings.invertScrollDirection) "Next Reel" else "Previous Reel")
          if (settings.enableLikeGesture) {
            GuideRow("🤟 Hold 3 Fingers", "Double-Tap Like")
          }
          if (settings.enablePalmPause) {
            GuideRow("✋ Hold Open Palm (0.9s)", "Pause / Resume Detection")
          }
        }
        GestureMode.CUSTOM -> {
          val activeEntries = GestureTrigger.entries
            .map { it to (settings.customMappings[it] ?: GestureAction.NONE) }
            .filter { it.second != GestureAction.NONE }

          if (activeEntries.isEmpty()) {
            Text(
              text = "All custom gestures are currently disabled. Assign actions below.",
              style = MaterialTheme.typography.bodySmall,
              color = Color(0x99FFFFFF)
            )
          } else {
            activeEntries.forEach { (trigger, action) ->
              val displayLabel = if (settings.invertScrollDirection) {
                when (action) {
                  GestureAction.NEXT_REEL -> GestureAction.PREV_REEL.label
                  GestureAction.PREV_REEL -> GestureAction.NEXT_REEL.label
                  else -> action.label
                }
              } else {
                action.label
              }
              GuideRow(trigger.label, displayLabel)
            }
          }
        }
      }
    }
  }
}

@Composable
private fun GuideRow(gesture: String, effect: String) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(vertical = 2.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically
  ) {
    Text(
      text = gesture,
      style = MaterialTheme.typography.bodyMedium,
      color = Color.White
    )
    Text(
      text = effect,
      style = MaterialTheme.typography.bodySmall,
      fontWeight = FontWeight.SemiBold,
      color = AccentCyan
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SettingsCard(
  settings: GestureSettings,
  onModeChange: (GestureMode) -> Unit,
  onFilterChange: (TargetAppFilter) -> Unit,
  onSensitivityChange: (Float) -> Unit,
  onCooldownChange: (Long) -> Unit,
  onLikeToggle: (Boolean) -> Unit,
  onPalmPauseToggle: (Boolean) -> Unit,
  onPillToggle: (Boolean) -> Unit,
  onHapticToggle: (Boolean) -> Unit,
  onInvertToggle: (Boolean) -> Unit,
  onEditTrigger: (GestureTrigger) -> Unit,
  onResetCustomMappings: () -> Unit
) {
  Card(
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = CardBg)
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      Text(
        text = "Gesture Tuning",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = Color.White
      )

      Text(
        text = "Control Mode",
        style = MaterialTheme.typography.labelMedium,
        color = Color(0xAAFFFFFF)
      )
      FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        GestureMode.entries.forEach { mode ->
          FilterChip(
            selected = settings.mode == mode,
            onClick = { onModeChange(mode) },
            label = { Text(mode.label) },
            colors = FilterChipDefaults.filterChipColors(
              selectedContainerColor = AccentMagenta,
              selectedLabelColor = Color.White,
              labelColor = Color(0xCCFFFFFF)
            )
          )
        }
      }
      Text(
        text = settings.mode.subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = Color(0x88FFFFFF)
      )

      AnimatedVisibility(visible = settings.mode == GestureMode.CUSTOM) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          HorizontalDivider(color = Color(0x1AFFFFFF))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              Icon(
                imageVector = Icons.Default.Tune,
                contentDescription = null,
                tint = AccentCyan,
                modifier = Modifier.size(18.dp)
              )
              Text(
                text = "Custom Gesture Mapping",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = Color.White
              )
            }
            TextButton(
              onClick = onResetCustomMappings,
              contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
            ) {
              Icon(
                imageVector = Icons.Default.Refresh,
                contentDescription = null,
                tint = AccentCyan,
                modifier = Modifier.size(15.dp)
              )
              Spacer(Modifier.width(4.dp))
              Text("Reset", color = AccentCyan, style = MaterialTheme.typography.labelMedium)
            }
          }

          GestureTrigger.entries.forEach { trigger ->
            val mapped = settings.customMappings[trigger] ?: GestureAction.NONE
            CustomMappingRow(
              trigger = trigger,
              action = mapped,
              onClick = { onEditTrigger(trigger) }
            )
          }
        }
      }

      HorizontalDivider(color = Color(0x1AFFFFFF))

      Text(
        text = "Active Apps",
        style = MaterialTheme.typography.labelMedium,
        color = Color(0xAAFFFFFF)
      )
      FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TargetAppFilter.entries.forEach { filter ->
          FilterChip(
            selected = settings.targetFilter == filter,
            onClick = { onFilterChange(filter) },
            label = { Text(filter.label) },
            colors = FilterChipDefaults.filterChipColors(
              selectedContainerColor = AccentPurple,
              selectedLabelColor = Color.White,
              labelColor = Color(0xCCFFFFFF)
            )
          )
        }
      }
      Text(
        text = settings.targetFilter.subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = Color(0x88FFFFFF)
      )

      HorizontalDivider(color = Color(0x1AFFFFFF))

      Column {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Text("Sensitivity", style = MaterialTheme.typography.bodyMedium, color = Color.White)
          Text(
            "${(settings.sensitivity * 100).roundToInt()}%",
            style = MaterialTheme.typography.labelMedium,
            color = AccentCyan
          )
        }
        Slider(
          value = settings.sensitivity,
          onValueChange = onSensitivityChange,
          valueRange = 0.2f..1.0f,
          colors = SliderDefaults.colors(
            thumbColor = AccentMagenta,
            activeTrackColor = AccentMagenta
          )
        )
      }

      Column {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Text("Gesture Cooldown", style = MaterialTheme.typography.bodyMedium, color = Color.White)
          Text(
            String.format("%.1fs", settings.cooldownMs / 1000f),
            style = MaterialTheme.typography.labelMedium,
            color = AccentCyan
          )
        }
        Slider(
          value = settings.cooldownMs.toFloat(),
          onValueChange = { onCooldownChange((it / 100f).roundToInt() * 100L) },
          valueRange = 600f..2500f,
          colors = SliderDefaults.colors(
            thumbColor = AccentCyan,
            activeTrackColor = AccentCyan
          )
        )
      }

      HorizontalDivider(color = Color(0x1AFFFFFF))

      if (settings.mode != GestureMode.CUSTOM) {
        SettingToggleRow(
          title = "Double-Tap Like Gesture",
          subtitle = "Peace sign (or 3 fingers) likes the current Reel",
          checked = settings.enableLikeGesture,
          onCheckedChange = onLikeToggle
        )

        SettingToggleRow(
          title = "Open Palm Pause / Resume",
          subtitle = "Hold open palm ✋ to pause/resume detection",
          checked = settings.enablePalmPause,
          onCheckedChange = onPalmPauseToggle
        )
      }

      SettingToggleRow(
        title = "Floating Status Pill",
        subtitle = "Shows a small indicator badge over Reels",
        checked = settings.showFloatingPill,
        onCheckedChange = onPillToggle
      )

      SettingToggleRow(
        title = "Haptic Feedback",
        subtitle = "Subtle vibration when a gesture triggers",
        checked = settings.hapticFeedback,
        onCheckedChange = onHapticToggle
      )

      SettingToggleRow(
        title = "Invert Swipe Direction",
        subtitle = "Flip Up/Down scroll mapping",
        checked = settings.invertScrollDirection,
        onCheckedChange = onInvertToggle
      )
    }
  }
}

@Composable
private fun CustomMappingRow(
  trigger: GestureTrigger,
  action: GestureAction,
  onClick: () -> Unit
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(12.dp))
      .background(Color(0x0DFFFFFF))
      .clickable(onClick = onClick)
      .padding(horizontal = 12.dp, vertical = 10.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween
  ) {
    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
      Text(
        text = trigger.label,
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.SemiBold,
        color = Color.White
      )
      Text(
        text = trigger.hint,
        style = MaterialTheme.typography.bodySmall,
        color = Color(0x88FFFFFF)
      )
    }

    Surface(
      shape = RoundedCornerShape(999.dp),
      color = if (action == GestureAction.NONE) Color(0x1AFFFFFF) else Color(0x3340C4FF),
      modifier = Modifier.border(
        width = 1.dp,
        color = if (action == GestureAction.NONE) Color(0x22FFFFFF) else AccentCyan,
        shape = RoundedCornerShape(999.dp)
      )
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
      ) {
        Text(
          text = action.label,
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.SemiBold,
          color = if (action == GestureAction.NONE) Color(0x99FFFFFF) else Color.White
        )
        Icon(
          imageVector = Icons.Default.KeyboardArrowDown,
          contentDescription = "Change",
          tint = if (action == GestureAction.NONE) Color(0x99FFFFFF) else AccentCyan,
          modifier = Modifier.size(16.dp)
        )
      }
    }
  }
}

@Composable
private fun SettingToggleRow(
  title: String,
  subtitle: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween
  ) {
    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
      Text(
        text = title,
        style = MaterialTheme.typography.bodyMedium,
        color = Color.White
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = Color(0x88FFFFFF)
      )
    }
    Switch(checked = checked, onCheckedChange = onCheckedChange)
  }
}

private fun checkCameraPermission(context: Context): Boolean {
  return ContextCompat.checkSelfPermission(
    context,
    Manifest.permission.CAMERA
  ) == PackageManager.PERMISSION_GRANTED
}

private fun checkNotificationPermission(context: Context): Boolean {
  if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
  return ContextCompat.checkSelfPermission(
    context,
    Manifest.permission.POST_NOTIFICATIONS
  ) == PackageManager.PERMISSION_GRANTED
}

private fun openAccessibilitySettings(context: Context) {
  val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
  }
  context.startActivity(intent)
}

private fun openAppInfoSettings(context: Context) {
  val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
    data = Uri.fromParts("package", context.packageName, null)
    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
  }
  context.startActivity(intent)
}

private fun openInstagramApp(context: Context) {
  val pm = context.packageManager
  val launchIntent = pm.getLaunchIntentForPackage("com.instagram.android")
    ?: pm.getLaunchIntentForPackage("com.instagram.lite")
  if (launchIntent != null) {
    launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    context.startActivity(launchIntent)
  } else {
    Toast.makeText(context, "Instagram is not installed on this device", Toast.LENGTH_SHORT).show()
  }
}
