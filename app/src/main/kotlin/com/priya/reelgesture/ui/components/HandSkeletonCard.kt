package com.priya.reelgesture.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.priya.reelgesture.data.GestureTelemetry
import com.priya.reelgesture.data.NormalizedPoint

private val HAND_CONNECTIONS = listOf(
  0 to 1, 1 to 2, 2 to 3, 3 to 4,         // Thumb
  0 to 5, 5 to 6, 6 to 7, 7 to 8,         // Index
  5 to 9, 9 to 10, 10 to 11, 11 to 12,    // Middle
  9 to 13, 13 to 14, 14 to 15, 15 to 16,  // Ring
  13 to 17, 17 to 18, 18 to 19, 19 to 20, // Pinky
  0 to 17                                 // Palm base
)

@Composable
fun HandSkeletonCard(
  telemetry: GestureTelemetry,
  isPaused: Boolean,
  modifier: Modifier = Modifier
) {
  Card(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(
      containerColor = Color(0xFF141622)
    )
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          val dotColor = when {
            isPaused -> Color(0xFFFFB300)
            telemetry.handDetected -> Color(0xFF00E676)
            else -> Color(0xFF40C4FF)
          }
          Box(
            modifier = Modifier
              .size(10.dp)
              .clip(CircleShape)
              .background(dotColor)
          )
          Text(
            text = if (isPaused) "Paused (show ✋ to resume)" else telemetry.activePoseLabel,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = Color.White
          )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          MetricChip(text = "${telemetry.fps} FPS")
          MetricChip(text = "${telemetry.scrollCount} Scrolls")
        }
      }

      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(175.dp)
          .clip(RoundedCornerShape(16.dp))
          .background(
            Brush.verticalGradient(
              listOf(Color(0xFF0D0F18), Color(0xFF1A152B))
            )
          )
          .border(1.dp, Color(0x22FFFFFF), RoundedCornerShape(16.dp)),
        contentAlignment = Alignment.Center
      ) {
        if (telemetry.landmarks.size >= 21) {
          HandLandmarksCanvas(
            landmarks = telemetry.landmarks,
            modifier = Modifier
              .fillMaxWidth()
              .height(175.dp)
          )
        } else {
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
              text = "Show your hand to the front camera",
              style = MaterialTheme.typography.bodyMedium,
              color = Color(0xB3FFFFFF)
            )
            Spacer(Modifier.height(4.dp))
            Text(
              text = "Keep hand ~30–60 cm away",
              style = MaterialTheme.typography.bodySmall,
              color = Color(0x73FFFFFF)
            )
          }
        }

        telemetry.lastAction?.let { action ->
          val recent = System.currentTimeMillis() - telemetry.lastActionTimestampMs < 2200L
          if (recent) {
            Surface(
              modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(10.dp),
              shape = RoundedCornerShape(999.dp),
              color = Color(0xCCDF2E8B)
            ) {
              Text(
                text = action.badgeText,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White
              )
            }
          }
        }
      }

      if (!telemetry.errorMessage.isNullOrBlank()) {
        Text(
          text = telemetry.errorMessage,
          style = MaterialTheme.typography.bodySmall,
          color = Color(0xFFFF8A80)
        )
      }
    }
  }
}

@Composable
private fun MetricChip(text: String) {
  Surface(
    shape = RoundedCornerShape(999.dp),
    color = Color(0x1FFFFFFF)
  ) {
    Text(
      text = text,
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
      style = MaterialTheme.typography.labelSmall,
      color = Color(0xCCFFFFFF)
    )
  }
}

@Composable
private fun HandLandmarksCanvas(
  landmarks: List<NormalizedPoint>,
  modifier: Modifier = Modifier
) {
  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height
    val pad = 16f

    fun toOffset(p: NormalizedPoint): Offset {
      return Offset(
        x = pad + p.x.coerceIn(0f, 1f) * (w - pad * 2f),
        y = pad + p.y.coerceIn(0f, 1f) * (h - pad * 2f)
      )
    }

    for ((startIdx, endIdx) in HAND_CONNECTIONS) {
      val a = toOffset(landmarks[startIdx])
      val b = toOffset(landmarks[endIdx])
      drawLine(
        color = Color(0xFF40C4FF),
        start = a,
        end = b,
        strokeWidth = 5f,
        cap = StrokeCap.Round
      )
    }

    landmarks.forEachIndexed { idx, point ->
      val isTip = idx == 4 || idx == 8 || idx == 12 || idx == 16 || idx == 20
      drawCircle(
        color = if (isTip) Color(0xFFFF4081) else Color(0xFFFFFFFF),
        radius = if (isTip) 9f else 5.5f,
        center = toOffset(point)
      )
    }
  }
}
