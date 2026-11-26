package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val HabitxLightColorScheme =
  lightColorScheme(
    primary = HabitxRed,
    onPrimary = Color.White,
    secondary = HabitxGreen,
    onSecondary = Color.White,
    background = HabitxBackground,
    onBackground = HabitxTextPrimary,
    surface = Color.White,
    onSurface = HabitxTextPrimary,
    onSurfaceVariant = HabitxTextSecondary,
  )

@Composable
fun HabitXTheme(content: @Composable () -> Unit) {
  MaterialTheme(colorScheme = HabitxLightColorScheme, typography = Typography, content = content)
}
