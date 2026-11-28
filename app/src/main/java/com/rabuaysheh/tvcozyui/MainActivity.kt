package com.rabuaysheh.tvcozyui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.rabuaysheh.tvcozyui.home.HomeScreen
import com.rabuaysheh.tvcozyui.ui.theme.CozyTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            CozyTheme {
                HomeScreen()
            }
        }
    }
}
