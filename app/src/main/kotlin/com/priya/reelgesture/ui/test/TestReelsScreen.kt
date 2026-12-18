package com.priya.reelgesture.ui.test

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.priya.reelgesture.data.GestureStateBus

private data class SampleReel(
  val handle: String,
  val caption: String,
  val audio: String,
  val likes: Int,
  val comments: String,
  val topColor: Color,
  val bottomColor: Color
)

private val SAMPLE_REELS = listOf(
  SampleReel(
    handle = "@kinetic.labs",
    caption = "Wave your hand UP to scroll to Reel #2 — no touching the screen!",
    audio = "Original Audio • Synth Pulse",
    likes = 14200,
    comments = "412",
    topColor = Color(0xFF3E187A),
    bottomColor = Color(0xFF9921E8)
  ),
  SampleReel(
    handle = "@street.frames",
    caption = "Tokyo rainy neon nights in 60fps. Wave DOWN to go back to Reel #1.",
    audio = "Midnight Drift • Lo-Fi Beats",
    likes = 48900,
    comments = "1.2K",
    topColor = Color(0xFF0F2027),
    bottomColor = Color(0xFF2C5364)
  ),
  SampleReel(
    handle = "@chef.botanica",
    caption = "30-second crispy garlic noodles while your hands are messy in the kitchen!",
    audio = "Kitchen Groove • Acoustic",
    likes = 87300,
    comments = "2.9K",
    topColor = Color(0xFF8E2DE2),
    bottomColor = Color(0xFF4A00E0)
  ),
  SampleReel(
    handle = "@alpine.nomad",
    caption = "Sunrise above the clouds in Dolomites. Try Peace sign (✌️) to Like!",
    audio = "Horizon • Ambient",
    likes = 126400,
    comments = "4.5K",
    topColor = Color(0xFF134E5E),
    bottomColor = Color(0xFF71B280)
  ),
  SampleReel(
    handle = "@pixel.crafted",
    caption = "Clean desk setup + hands-free Reels scrolling on a phone stand.",
    audio = "Deep Focus • Chillhop",
    likes = 31900,
    comments = "680",
    topColor = Color(0xFFCB2D3E),
    bottomColor = Color(0xFFEF473A)
  ),
  SampleReel(
    handle = "@ocean.glide",
    caption = "Freediving through crystal caves. Hold Open Palm (✋) to Pause.",
    audio = "Tidepool • Instrumental",
    likes = 95100,
    comments = "3.1K",
    topColor = Color(0xFF005C97),
    bottomColor = Color(0xFF363795)
  )
)

@Composable
fun TestReelsScreen(
  onBack: () -> Unit,
  modifier: Modifier = Modifier
) {
  val pagerState = rememberPagerState(pageCount = { SAMPLE_REELS.size })
  val likedMap = remember { mutableStateMapOf<Int, Boolean>() }
  val isRunning by GestureStateBus.isCameraServiceRunning.collectAsStateWithLifecycle()
  val telemetry by GestureStateBus.telemetry.collectAsStateWithLifecycle()

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(Color.Black)
  ) {
    VerticalPager(
      state = pagerState,
      modifier = Modifier.fillMaxSize()
    ) { page ->
      val reel = SAMPLE_REELS[page]
      val isLiked = likedMap[page] == true

      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(Brush.verticalGradient(listOf(reel.topColor, reel.bottomColor)))
          .pointerInput(page) {
            detectTapGestures(
              onDoubleTap = {
                likedMap[page] = !(likedMap[page] ?: false)
              }
            )
          }
          .safeDrawingPadding()
      ) {
        // Center indicator
        Column(
          modifier = Modifier
            .align(Alignment.Center)
            .padding(horizontal = 32.dp),
          horizontalAlignment = Alignment.CenterHorizontally
        ) {
          Surface(
            shape = RoundedCornerShape(999.dp),
            color = Color(0x44000000)
          ) {
            Text(
              text = "TEST REEL ${page + 1} / ${SAMPLE_REELS.size}",
              modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = Color.White
            )
          }
          Spacer(Modifier.height(12.dp))
          Text(
            text = if (isRunning) {
              "Pose: ${telemetry.activePoseLabel}"
            } else {
              "Start Hand Control on Home to test hands-free"
            },
            style = MaterialTheme.typography.bodyMedium,
            color = Color(0xDDFFFFFF)
          )
        }

        // Right action rail (Instagram Reels style)
        Column(
          modifier = Modifier
            .align(Alignment.BottomEnd)
            .padding(end = 14.dp, bottom = 28.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
          IconButton(onClick = { likedMap[page] = !isLiked }) {
            Icon(
              imageVector = if (isLiked) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
              contentDescription = "Like",
              tint = if (isLiked) Color(0xFFFF3B6B) else Color.White,
              modifier = Modifier.size(32.dp)
            )
          }
          Text(
            text = "${(reel.likes + if (isLiked) 1 else 0) / 1000}K",
            style = MaterialTheme.typography.labelMedium,
            color = Color.White
          )
          Icon(
            imageVector = Icons.Default.ChatBubbleOutline,
            contentDescription = "Comments",
            tint = Color.White,
            modifier = Modifier.size(28.dp)
          )
          Text(
            text = reel.comments,
            style = MaterialTheme.typography.labelMedium,
            color = Color.White
          )
          Icon(
            imageVector = Icons.AutoMirrored.Filled.Send,
            contentDescription = "Share",
            tint = Color.White,
            modifier = Modifier.size(26.dp)
          )
          Icon(
            imageVector = Icons.Default.BookmarkBorder,
            contentDescription = "Save",
            tint = Color.White,
            modifier = Modifier.size(28.dp)
          )
        }

        // Bottom caption overlay
        Column(
          modifier = Modifier
            .align(Alignment.BottomStart)
            .fillMaxWidth(0.82f)
            .padding(start = 16.dp, bottom = 28.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            Box(
              modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(Color(0x55FFFFFF))
            )
            Text(
              text = reel.handle,
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = Color.White
            )
          }
          Text(
            text = reel.caption,
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White
          )
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            Icon(
              imageVector = Icons.Default.MusicNote,
              contentDescription = null,
              tint = Color.White,
              modifier = Modifier.size(16.dp)
            )
            Text(
              text = reel.audio,
              style = MaterialTheme.typography.labelMedium,
              color = Color(0xCCFFFFFF)
            )
          }
        }
      }
    }

    // Top bar
    Row(
      modifier = Modifier
        .align(Alignment.TopStart)
        .safeDrawingPadding()
        .padding(12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      Surface(
        shape = CircleShape,
        color = Color(0x66000000)
      ) {
        IconButton(onClick = onBack) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = "Back",
            tint = Color.White
          )
        }
      }
      Surface(
        shape = RoundedCornerShape(999.dp),
        color = Color(0x66000000)
      ) {
        Text(
          text = "Test Reels Playground",
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.SemiBold,
          color = Color.White
        )
      }
    }
  }
}
