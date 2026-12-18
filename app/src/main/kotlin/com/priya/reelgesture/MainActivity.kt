package com.priya.reelgesture

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.priya.reelgesture.data.GestureStateBus
import com.priya.reelgesture.data.SettingsStore
import com.priya.reelgesture.ui.theme.ReelGestureTheme

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)

    GestureStateBus.setSettings(SettingsStore(this).load())
    GestureStateBus.setCurrentForegroundPackage(packageName)

    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
      navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
    )

    setContent {
      ReelGestureTheme(darkTheme = true) {
        Surface(
          modifier = Modifier.fillMaxSize(),
          color = Color(0xFF0B0D14)
        ) {
          MainNavigation()
        }
      }
    }
  }
}
