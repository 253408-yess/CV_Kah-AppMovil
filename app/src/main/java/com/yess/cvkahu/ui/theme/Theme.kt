package com.yess.cvkahu.ui.theme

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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val LightColorScheme = lightColorScheme(
    primary = KahuTerracota,
    onPrimary = OnKahuTerracota,
    primaryContainer = KahuSurfaceVariant,
    onPrimaryContainer = KahuOscuro,
    secondary = KahuOscuro,
    onSecondary = KahuCrema,
    secondaryContainer = KahuSurfaceVariant,
    onSecondaryContainer = KahuOscuro,
    background = KahuCrema,
    onBackground = KahuOscuro,
    surface = KahuCrema,
    onSurface = KahuOscuro,
    surfaceVariant = KahuSurfaceVariant,
    onSurfaceVariant = KahuOscuro,
    outline = KahuOscuro
)

private val DarkColorScheme = darkColorScheme(
    primary = KahuTerracota,
    onPrimary = OnKahuTerracota,
    primaryContainer = KahuOscuro,
    onPrimaryContainer = KahuCrema,
    secondary = KahuSurfaceVariant,
    onSecondary = KahuOscuro,
    background = Color(0xFF26180F),
    onBackground = KahuCrema,
    surface = Color(0xFF382317),
    onSurface = KahuCrema,
    surfaceVariant = Color(0xFF4A2F1F),
    onSurfaceVariant = KahuCrema,
    outline = KahuTerracota
)

@Composable
fun KahuTheme(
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
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}

@Composable
fun CVKahuTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    KahuTheme(darkTheme = darkTheme, dynamicColor = dynamicColor, content = content)
}
