package com.gastosnap.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.gastosnap.app.ui.navigation.AppNavigation
import com.gastosnap.app.ui.theme.GastoSnapTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as GastoSnapApp).container
        setContent {
            GastoSnapTheme {
                AppNavigation(container)
            }
        }
    }
}
