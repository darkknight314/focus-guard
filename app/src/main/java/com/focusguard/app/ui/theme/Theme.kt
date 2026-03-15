package com.focusguard.app.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = FocusAccent,
    onPrimary = FocusOnBackground,
    primaryContainer = FocusDarkSurfaceVariant,
    onPrimaryContainer = FocusAccentVariant,
    secondary = PurpleGrey80,
    onSecondary = FocusOnBackground,
    secondaryContainer = FocusDarkSurfaceVariant,
    onSecondaryContainer = PurpleGrey80,
    background = FocusDarkBackground,
    onBackground = FocusOnBackground,
    surface = FocusDarkSurface,
    onSurface = FocusOnSurface,
    surfaceVariant = FocusDarkSurfaceVariant,
    onSurfaceVariant = FocusOnSurface,
    error = FocusError
)

private val LightColorScheme = lightColorScheme(
    primary = Purple40,
    secondary = PurpleGrey40,
    tertiary = Pink40
)

@Composable
fun FocusGuardTheme(
    darkTheme: Boolean = true,      // dark by default
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
