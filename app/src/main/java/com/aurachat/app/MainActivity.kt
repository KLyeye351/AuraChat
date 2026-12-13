package com.aurachat.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aurachat.app.ui.MainViewModel
import com.aurachat.app.ui.screen.ApiConfigScreen
import com.aurachat.app.ui.screen.ChatScreen
import com.aurachat.app.ui.screen.SettingsScreen
import com.aurachat.app.ui.theme.AuraChatTheme

private enum class AppRoute {
    CHAT,
    API_CONFIG,
    SETTINGS
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: MainViewModel = viewModel()
            val settings by viewModel.settings.collectAsState()
            var currentRoute by rememberSaveable { mutableStateOf(AppRoute.CHAT) }

            AuraChatTheme(themeMode = settings.themeMode) {
                Crossfade(targetState = currentRoute, label = "appRoute") { route ->
                    when (route) {
                        AppRoute.CHAT -> ChatScreen(
                            viewModel = viewModel,
                            onOpenApiConfig = { currentRoute = AppRoute.API_CONFIG },
                            onOpenSettings = { currentRoute = AppRoute.SETTINGS }
                        )

                        AppRoute.API_CONFIG -> ApiConfigScreen(
                            viewModel = viewModel,
                            onBack = { currentRoute = AppRoute.CHAT }
                        )

                        AppRoute.SETTINGS -> SettingsScreen(
                            viewModel = viewModel,
                            onBack = { currentRoute = AppRoute.CHAT }
                        )
                    }
                }
            }
        }
    }
}
