package com.lilarai.daybook.ui.theme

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
    primary = DayBookPrimary,
    onPrimary = Color.White,
    secondary = DayBookSecondary,
    tertiary = DayBookPrimaryVariant,
    background = Color(0xFF091A2F),
    onBackground = Color(0xFFEAF3FF),
    surface = Color(0xFF112746),
    onSurface = Color(0xFFEAF3FF),
    surfaceVariant = Color(0xFF17325A),
    onSurfaceVariant = Color(0xFFACC8F5),
    error = Color(0xFFF87171),
    onError = Color.White
)

private val LightColorScheme = lightColorScheme(
    primary = DayBookPrimary,
    onPrimary = Color.White,
    secondary = DayBookSecondary,
    tertiary = DayBookPrimaryVariant,
    background = DayBookBackground,
    onBackground = Color(0xFF0D1A2A),
    surface = DayBookCard,
    onSurface = Color(0xFF0F1C2D),
    surfaceVariant = Color(0xFFF1F6FF),
    onSurfaceVariant = DayBookMuted,
    outline = DayBookBorder,
    error = Color(0xFFDC2626),
    onError = Color.White
)

@Composable
fun DayBookTheme(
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