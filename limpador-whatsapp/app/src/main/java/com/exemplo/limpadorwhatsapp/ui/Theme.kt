package com.exemplo.limpadorwhatsapp.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Cores oficiais extraídas da logo WMRepair
val WmNavy = Color(0xFF0B2A4A)        // Azul profundo
val WmPetrol = Color(0xFF0E4F7A)      // Azul petróleo
val WmTeal = Color(0xFF0D7A5F)        // Verde petróleo
val WmGreen = Color(0xFF25D366)       // Verde vibrante (WhatsApp)
val WmCyan = Color(0xFF38BDF8)        // Ciano / Azul claro

private val DarkColorScheme = darkColorScheme(
    primary = WmGreen,
    onPrimary = WmNavy,
    primaryContainer = WmTeal,
    onPrimaryContainer = Color.White,
    secondary = WmCyan,
    onSecondary = WmNavy,
    background = Color(0xFF071A2E),
    onBackground = Color(0xFFE6F0F8),
    surface = Color(0xFF0B2239),
    onSurface = Color(0xFFE6F0F8),
    surfaceVariant = Color(0xFF103252),
    onSurfaceVariant = Color(0xFFB3CBE0),
    error = Color(0xFFFF6B6B),
    errorContainer = Color(0xFF5C1A1A),
    onErrorContainer = Color(0xFFFFDAD6)
)

private val LightColorScheme = lightColorScheme(
    primary = WmPetrol,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD6F5E3),
    onPrimaryContainer = WmNavy,
    secondary = WmTeal,
    onSecondary = Color.White,
    background = Color(0xFFF3F8FC),
    onBackground = WmNavy,
    surface = Color.White,
    onSurface = WmNavy,
    surfaceVariant = Color(0xFFE2EEF7),
    onSurfaceVariant = Color(0xFF355470),
    error = Color(0xFFD32F2F),
    errorContainer = Color(0xFFFFEBEE),
    onErrorContainer = Color(0xFF7F1D1D)
)

@Composable
fun WMRepairTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}
