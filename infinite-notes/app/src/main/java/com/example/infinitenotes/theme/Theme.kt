package com.example.infinitenotes.theme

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
    primary = Color(0xFFEDEDED), onPrimary = Color(0xFF1B1B1B),
    background = Color(0xFF121212), onBackground = Color(0xFFEDEDED),
    surface = Color(0xFF121212), onSurface = Color(0xFFEDEDED),
    surfaceContainer = Color(0xFF242424), onSurfaceVariant = Color(0xFFA8A8A8),
    secondaryContainer = Color(0xFF3A3A3A),
  )

private val LightColorScheme =
  lightColorScheme(
    primary = Color(0xFF1B1B1B), onPrimary = Color.White,
    background = Color(0xFFF6F6F4), onBackground = Color(0xFF1B1B1B),
    surface = Color(0xFFF6F6F4), onSurface = Color(0xFF1B1B1B),
    surfaceContainer = Color.White, onSurfaceVariant = Color(0xFF6B6B6B),
    secondaryContainer = Color(0xFFE4E4E2),
  )

@Composable
fun InfiniteNotesTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  // Dynamic color is available on Android 12+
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
