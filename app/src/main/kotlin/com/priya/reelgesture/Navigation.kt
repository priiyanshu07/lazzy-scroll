package com.priya.reelgesture

import androidx.compose.runtime.Composable
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.priya.reelgesture.ui.main.MainScreen
import com.priya.reelgesture.ui.test.TestReelsScreen

@Composable
fun MainNavigation() {
  val backStack = rememberNavBackStack(Main)

  NavDisplay(
    backStack = backStack,
    onBack = { backStack.removeLastOrNull() },
    entryProvider = entryProvider {
      entry<Main> {
        MainScreen(
          onOpenTestReels = { backStack.add(TestReels) }
        )
      }
      entry<TestReels> {
        TestReelsScreen(
          onBack = { backStack.removeLastOrNull() }
        )
      }
    }
  )
}
