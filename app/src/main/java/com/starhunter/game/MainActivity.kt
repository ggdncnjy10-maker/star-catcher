package com.starhunter.game

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        setContent {
            val storage = remember { GameStorage(applicationContext) }
            val soundEffects = remember { SoundEffects() }

            val darkScheme = darkColorScheme(
                primary = GameColors.AccentGold,
                background = GameColors.SpaceTop,
                surface = GameColors.CardSurface,
                onPrimary = androidx.compose.ui.graphics.Color(0xFF1A1400),
                onBackground = GameColors.TextPrimary,
                onSurface = GameColors.TextPrimary
            )

            MaterialTheme(colorScheme = darkScheme) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    StarHunterGameScreen(
                        storage = storage,
                        soundEffects = soundEffects
                    )
                }
            }
        }
    }
}
