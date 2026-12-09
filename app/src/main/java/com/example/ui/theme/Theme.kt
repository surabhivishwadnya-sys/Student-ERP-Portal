package com.example.ui.theme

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

private val DarkColorScheme =
  darkColorScheme(
    primary = Color(0xFF93C5FD), // Light blue accent for primary in dark mode
    secondary = Color(0xFFFCA5A5), // Soft red accent for secondary in dark mode
    background = Color(0xFF111827), // Deep grey/black canvas
    surface = Color(0xFF1F2937), // Solid dark grey surface for cards
    onPrimary = Color(0xFF111827),
    onSecondary = Color(0xFF111827),
    onBackground = Color(0xFFF9FAFB),
    onSurface = Color(0xFFF9FAFB),
    onSurfaceVariant = Color(0xFF9CA3AF)
  )

private val LightColorScheme =
  lightColorScheme(
    primary = SdmPrimary,
    secondary = SdmSecondary,
    background = SdmBackground,
    surface = SdmSurface,
    onPrimary = Color.White,
    onSecondary = Color.White,
    onBackground = SdmOnBackground,
    onSurface = SdmOnSurface,
    onSurfaceVariant = SdmOnSurfaceVariant
  )

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  // For branding, we default dynamicColor to false to keep official college colors
  dynamicColor: Boolean = false,
  content: @Composable () -> Unit,
) {
  val colorScheme =
    when {
      dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
        val context = LocalContext.current
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
      }

      darkTheme -> DarkColorScheme
      else -> LightColorScheme
    }

  MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
}
