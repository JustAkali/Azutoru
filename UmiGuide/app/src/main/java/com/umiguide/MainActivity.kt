package com.umiguide

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.umiguide.navigation.AppNavigation
import com.umiguide.ui.theme.UmiGuideTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            UmiGuideTheme {
                AppNavigation()
            }
        }
    }
}
