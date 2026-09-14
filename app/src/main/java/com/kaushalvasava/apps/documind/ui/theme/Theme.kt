package com.kaushalvasava.apps.documind.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF8AB4FF),
    onPrimary = Color(0xFF003062),

    primaryContainer = Color(0xFF174A82),
    onPrimaryContainer = Color(0xFFD5E3FF),

    secondary = Color(0xFFB8C7E8),
    onSecondary = Color(0xFF233044),

    secondaryContainer = Color(0xFF3A4961),
    onSecondaryContainer = Color(0xFFD9E3FC),

    tertiary = Color(0xFFD0BCFF),
    onTertiary = Color(0xFF381E72),

    tertiaryContainer = Color(0xFF4F378B),
    onTertiaryContainer = Color(0xFFE9DDFF),

    background = Color(0xFF0B0F19),
    onBackground = Color(0xFFE4E8F0),

    surface = Color(0xFF101624),
    onSurface = Color(0xFFE4E8F0),

    surfaceVariant = Color(0xFF1A233A),
    onSurfaceVariant = Color(0xFFC1C7D4),

    outline = Color(0xFF8B93A5),
    outlineVariant = Color(0xFF414858),

    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),

    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6)
)

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF4F46E5),
    onPrimary = Color.White,

    primaryContainer = Color(0xFFE0E7FF),
    onPrimaryContainer = Color(0xFF1E1B4B),

    secondary = Color(0xFF0284C7),
    onSecondary = Color.White,

    secondaryContainer = Color(0xFFE0F2FE),
    onSecondaryContainer = Color(0xFF082F49),

    tertiary = Color(0xFF9333EA),
    onTertiary = Color.White,

    tertiaryContainer = Color(0xFFF3E8FF),
    onTertiaryContainer = Color(0xFF3B0764),

    background = Color(0xFFF8FAFC),
    onBackground = Color(0xFF0F172A),

    surface = Color.White,
    onSurface = Color(0xFF0F172A),

    surfaceVariant = Color(0xFFE2E8F0),
    onSurfaceVariant = Color(0xFF475569),

    outline = Color(0xFF64748B),
    outlineVariant = Color(0xFFCBD5E1),

    error = Color(0xFFDC2626),
    onError = Color.White,

    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D)
)

@Composable
fun DocumentScannerTheme(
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
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = colorScheme.primary.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
