package com.devekene.brickup

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.devekene.brickup.ui.BrickUpViewModel
import com.devekene.brickup.ui.navigation.BrickUpAppShell
import com.devekene.brickup.ui.theme.BrickUpTheme

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.light(
        android.graphics.Color.TRANSPARENT,
        android.graphics.Color.TRANSPARENT,
      ),
      navigationBarStyle = SystemBarStyle.light(
        android.graphics.Color.TRANSPARENT,
        android.graphics.Color.TRANSPARENT,
      ),
    )
    setContent {
      BrickUpTheme {
        val viewModel: BrickUpViewModel = viewModel()
        BrickUpAppShell(viewModel = viewModel)
      }
    }
  }
}
