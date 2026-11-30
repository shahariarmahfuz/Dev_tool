package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.tools.htmlpreviewer.HtmlPreviewerViewModel
import com.example.ui.shell.AppShell
import com.example.ui.theme.DevKitTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val viewModel: HtmlPreviewerViewModel = viewModel()
            val shellState by viewModel.shellState.collectAsStateWithLifecycle()

            LaunchedEffect(shellState.darkMode) {
                val barStyle = if (shellState.darkMode) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
                enableEdgeToEdge(
                    statusBarStyle = barStyle,
                    navigationBarStyle = barStyle
                )
            }

            DevKitTheme(darkTheme = shellState.darkMode) {
                AppShell(viewModel = viewModel)
            }
        }
    }
}
