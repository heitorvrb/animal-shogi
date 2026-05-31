package com.heitorvrb.animalshogi.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Wood = Color(0xFF6D4C41)
private val Forest = Color(0xFF2E7D32)
private val Sky = Color(0xFF1565C0)

private val LightColors = lightColorScheme(
    primary = Wood,
    secondary = Forest,
    tertiary = Sky,
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFBCAAA4),
    secondary = Color(0xFFA5D6A7),
    tertiary = Color(0xFF90CAF9),
)

@Composable
fun AnimalShogiTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content,
    )
}
