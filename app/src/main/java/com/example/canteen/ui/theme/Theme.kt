package com.example.canteen.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import com.example.canteen.ui.theme.*

val LocalDarkMode = compositionLocalOf { false }
val LocalOnDarkModeToggle = compositionLocalOf { {} }

private val DarkColorScheme = darkColorScheme(
    primary = YellowPrimary,
    onPrimary = Black,
    secondary = YellowLight,
    onSecondary = Black,
    background = Color(0xFF121212),
    onBackground = White,
    surface = Color(0xFF1E1E1E),
    onSurface = White,
    error = RedError,
    onError = White
)

private val LightColorScheme = lightColorScheme(
    primary = YellowPrimary,
    onPrimary = Black,
    secondary = YellowLight,
    onSecondary = Black,
    background = GrayBg,
    onBackground = Black,
    surface = White,
    onSurface = Black,
    error = RedError,
    onError = White
)

@Composable
fun CanteenTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    CompositionLocalProvider(LocalDarkMode provides darkTheme) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}