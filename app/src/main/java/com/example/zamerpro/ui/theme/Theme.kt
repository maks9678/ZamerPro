package com.example.zamerpro.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF8ED8F8),
    onPrimary = Color(0xFF0A1D29),
    primaryContainer = Color(0xFF1E3A52),
    onPrimaryContainer = Color(0xFFD0EEFC),
    secondary = Color(0xFFA78BFA),
    secondaryContainer = Color(0xFF2A485E),
    onSecondaryContainer = Color(0xFFD8F1FC),
    background = Color(0xFF0F1622),
    onBackground = Color(0xFFF1F5F9),
    surface = Color(0xFF0F1622),
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = Color(0xFF182232),
    onSurfaceVariant = Color(0xFF8FA1B9),
    surfaceContainer = Color(0xFF182232),
    surfaceContainerHigh = Color(0xFF212D40),
    outline = Color(0xFF475569),
    outlineVariant = Color(0xFF2D3B52),
    error = Color(0xFFF87171)
)


private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF8ED8F8),
    onPrimary = Color(0xFF0A1D29),
    primaryContainer = Color(0xFF1E3A52),
    onPrimaryContainer = Color(0xFFD0EEFC),
    secondary = Color(0xFFA78BFA),
    secondaryContainer = Color(0xFF2A485E),
    onSecondaryContainer = Color(0xFFD8F1FC),
    background = Color(0xFF0F1622),
    onBackground = Color(0xFFF1F5F9),
    surface = Color(0xFF0F1622),
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = Color(0xFF182232),
    onSurfaceVariant = Color(0xFF8FA1B9),
    surfaceContainer = Color(0xFF182232),
    surfaceContainerHigh = Color(0xFF212D40),
    outline = Color(0xFF475569),
    outlineVariant = Color(0xFF2D3B52),
    error = Color(0xFFF87171)
)

@Composable
fun ZamerProTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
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