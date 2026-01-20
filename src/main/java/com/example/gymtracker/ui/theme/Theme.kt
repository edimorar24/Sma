package com.example.gymtracker.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = NeonGreen,
    onPrimary = Color.Black,
    primaryContainer = NeonGreenDark,
    onPrimaryContainer = Color.Black,

    secondary = NeonGreen,
    onSecondary = Color.Black,

    background = BlackBg,
    onBackground = TextPrimary,

    surface = DarkGrayBg,
    onSurface = TextPrimary,

    surfaceVariant = CardGray,
    onSurfaceVariant = TextSecondary,

    outline = DividerGray,
    error = ErrorRed,
    onError = Color.Black
)

// (opțional – dar păstrăm ceva similar și pentru light, deși probabil vei folosi doar dark)
private val LightColorScheme = lightColorScheme(
    primary = NeonGreen,
    onPrimary = Color.Black,
    primaryContainer = NeonGreenDark,
    onPrimaryContainer = Color.Black,

    secondary = NeonGreen,
    onSecondary = Color.Black,

    background = Color(0xFF0F0F0F),
    onBackground = TextPrimary,

    surface = Color(0xFF171717),
    onSurface = TextPrimary,

    surfaceVariant = CardGray,
    onSurfaceVariant = TextSecondary,

    outline = DividerGray,
    error = ErrorRed,
    onError = Color.Black
)

@Composable
fun GymTrackerTheme(
    darkTheme: Boolean = true, // forțăm dark ca la BeFit
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = Shapes,
        content = content
    )
}
