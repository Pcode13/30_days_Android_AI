package com.android.day1_llm.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = DarkNotebookPrimary,
    onPrimary = DarkNotebookOnPrimary,
    primaryContainer = DarkNotebookPrimary.copy(alpha = 0.2f),
    onPrimaryContainer = DarkNotebookPrimary,
    secondary = DarkNotebookAccent,
    onSecondary = DarkNotebookOnPrimary,
    secondaryContainer = DarkNotebookAccent.copy(alpha = 0.2f),
    onSecondaryContainer = DarkNotebookAccent,
    tertiary = DarkNotebookWarning,
    onTertiary = DarkNotebookOnPrimary,
    background = DarkNotebookBackground,
    onBackground = DarkNotebookText,
    surface = DarkNotebookSurface,
    onSurface = DarkNotebookText,
    surfaceVariant = DarkNotebookSurfaceVariant,
    onSurfaceVariant = DarkNotebookTextSecondary,
    outline = DarkNotebookBorder,
    outlineVariant = DarkNotebookBorder.copy(alpha = 0.5f)
)

private val LightColorScheme = lightColorScheme(
    primary = NotebookPrimary,
    onPrimary = NotebookOnPrimary,
    primaryContainer = NotebookPrimary.copy(alpha = 0.12f),
    onPrimaryContainer = NotebookPrimary,
    secondary = NotebookAccent,
    onSecondary = Color.White,
    secondaryContainer = NotebookAccent.copy(alpha = 0.12f),
    onSecondaryContainer = NotebookAccent,
    tertiary = NotebookWarning,
    onTertiary = Color.White,
    background = NotebookBackground,
    onBackground = NotebookText,
    surface = NotebookSurface,
    onSurface = NotebookText,
    surfaceVariant = NotebookSurfaceVariant,
    onSurfaceVariant = NotebookTextSecondary,
    outline = NotebookBorder,
    outlineVariant = NotebookBorder.copy(alpha = 0.5f)
)

val ColorScheme.warning: Color
    @Composable get() = if (isSystemInDarkTheme()) DarkNotebookWarning else NotebookWarning

val ColorScheme.accent: Color
    @Composable get() = if (isSystemInDarkTheme()) DarkNotebookAccent else NotebookAccent

@Composable
fun Day1_LLMTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false, // Disable dynamic color to maintain notebook identity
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
