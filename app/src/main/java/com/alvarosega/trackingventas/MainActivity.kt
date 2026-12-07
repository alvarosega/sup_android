package com.alvarosega.trackingventas

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.alvarosega.trackingventas.data.local.SessionManager
import com.alvarosega.trackingventas.ui.navigation.AppNavGraph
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
        setContent {
            TrackingVentasTheme {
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
