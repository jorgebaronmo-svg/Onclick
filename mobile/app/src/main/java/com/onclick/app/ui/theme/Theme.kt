package com.onclick.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val OnclickLightColorScheme = lightColorScheme(
    primary = OnclickPrimary,
    onPrimary = Color.White,
    primaryContainer = OnclickPrimaryContainer,
    onPrimaryContainer = OnclickPrimaryDark,
    secondary = OnclickAccent,
    onSecondary = OnclickOnAccent,
    secondaryContainer = Color(0xFFFFF1C7),
    onSecondaryContainer = OnclickOnAccent,
    tertiary = OnclickPrimaryHover,
    onTertiary = Color.White,
    background = OnclickBackground,
    onBackground = OnclickTextPrimary,
    surface = OnclickSurface,
    onSurface = OnclickTextPrimary,
    surfaceVariant = OnclickSurfaceVariant,
    onSurfaceVariant = OnclickTextSecondary,
    outline = OnclickOutline,
    error = OnclickError,
    onError = Color.White,
    errorContainer = OnclickErrorContainer,
    onErrorContainer = OnclickError
)

@Composable
fun OnclickTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = OnclickLightColorScheme,
        typography = Typography,
        content = content
    )
}
