package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isDarkThemeEnabled.value,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = BullGreen,
            onPrimary = Color.Black,
            secondary = AccentOrange,
            onSecondary = Color.Black,
            tertiary = BearRed,
            background = BgMidnight,
            surface = SurfaceDark,
            surfaceVariant = SurfaceCard,
            onBackground = TextWhite,
            onSurface = TextWhite,
            onSurfaceVariant = TextMuted,
            outline = BorderNavy
        )
    } else {
        lightColorScheme(
            primary = BullGreen,
            onPrimary = Color.Black,
            secondary = AccentOrange,
            onSecondary = Color.Black,
            tertiary = BearRed,
            background = BgMidnight,
            surface = SurfaceDark,
            surfaceVariant = SurfaceCard,
            onBackground = TextWhite,
            onSurface = TextWhite,
            onSurfaceVariant = TextMuted,
            outline = BorderNavy
        )
    }
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
