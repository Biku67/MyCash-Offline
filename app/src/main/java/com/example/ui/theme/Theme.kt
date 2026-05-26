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
    primary = BentoLilacHighlight,
    onPrimary = BentoDarkCard,
    primaryContainer = BentoPurpleText,
    onPrimaryContainer = BentoLilacHighlight,
    secondary = BentoLilacHighlight,
    onSecondary = BentoDarkCard,
    background = BentoDarkCard,
    onBackground = Color.White,
    surface = Color(0xFF232329),
    onSurface = Color.White
  )

private val LightColorScheme =
  lightColorScheme(
    primary = BentoPurpleText,
    onPrimary = Color.White,
    primaryContainer = BentoPrimaryPurple,
    onPrimaryContainer = BentoPurpleText,
    secondary = BentoNavyText,
    onSecondary = Color.White,
    background = BentoBg,
    onBackground = BentoTextDark,
    surface = BentoWhiteCard,
    onSurface = BentoTextDark
  )

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  // Dynamic color is available on Android 12+
  dynamicColor: Boolean = true,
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
