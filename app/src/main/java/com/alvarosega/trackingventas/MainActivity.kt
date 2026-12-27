package com.alvarosega.trackingventas

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.alvarosega.trackingventas.data.local.SessionManager
import com.alvarosega.trackingventas.ui.navigation.AppNavGraph
import com.alvarosega.trackingventas.ui.theme.LocalNexoThemeController
import com.alvarosega.trackingventas.ui.theme.NexoThemeController
import com.alvarosega.trackingventas.ui.theme.NexoThemeMode
import com.alvarosega.trackingventas.ui.theme.NexoThemePreferences
import com.alvarosega.trackingventas.ui.theme.TrackingVentasTheme
import com.alvarosega.trackingventas.ui.theme.appGlassBackground
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var sessionManager: SessionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                AndroidColor.TRANSPARENT,
                AndroidColor.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.light(
                AndroidColor.TRANSPARENT,
                AndroidColor.TRANSPARENT
            )
        )

        val initialThemeMode = NexoThemePreferences.loadMode(applicationContext)

        setContent {
            val systemDark = isSystemInDarkTheme()
            var themeMode by remember { mutableStateOf(initialThemeMode) }
            val isDarkTheme = when (themeMode) {
                NexoThemeMode.DARK -> true
                NexoThemeMode.LIGHT -> false
                NexoThemeMode.SYSTEM -> systemDark
            }

            // Sincroniza iconos de status bar y navigation bar con el tema activo
            LaunchedEffect(isDarkTheme) {
                val barStyle = if (isDarkTheme) {
                    SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                } else {
                    SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                }
                enableEdgeToEdge(
                    statusBarStyle = barStyle,
                    navigationBarStyle = barStyle
                )
            }

            val themeController = remember(isDarkTheme, themeMode) {
                NexoThemeController(
                    isDark = isDarkTheme,
                    mode = themeMode,
                    onToggleDark = {
                        val nextMode = if (isDarkTheme) NexoThemeMode.LIGHT else NexoThemeMode.DARK
                        themeMode = nextMode
                        NexoThemePreferences.saveMode(applicationContext, nextMode)
                    },
                    onSetMode = { newMode ->
                        themeMode = newMode
                        NexoThemePreferences.saveMode(applicationContext, newMode)
                    }
                )
            }

            CompositionLocalProvider(LocalNexoThemeController provides themeController) {
                TrackingVentasTheme(darkTheme = isDarkTheme) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .appGlassBackground()
                    ) {
                        Surface(
                            modifier = Modifier.fillMaxSize(),
                            color = Color.Transparent
                        ) {
                            AppNavGraph(sessionManager = sessionManager)
                        }
                    }
                }
            }
        }
    }
}
