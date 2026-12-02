package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val AtcColorScheme = darkColorScheme(
    primary = AtcPrimary,
    onPrimary = Color.Black,
    secondary = AtcSecondary,
    onSecondary = Color.Black,
    background = AtcBackground,
    onBackground = RadarTextWhite,
    surface = AtcSurface,
    onSurface = RadarTextWhite,
    error = RadarRed,
    onError = Color.White
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = true,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = AtcColorScheme,
        typography = Typography,
        content = content
    )
}
