package com.android.day1_llm.ui.theme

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
    primary = CrorepatiGold,
    onPrimary = CrorepatiDarkBackground,
    primaryContainer = CrorepatiGold.copy(alpha = 0.2f),
    onPrimaryContainer = CrorepatiGold,
    secondary = CrorepatiGold,
    onSecondary = CrorepatiDarkBackground,
    background = CrorepatiDarkBackground,
    onBackground = CrorepatiDarkText,
    surface = CrorepatiDarkSurface,
    onSurface = CrorepatiDarkText,
    surfaceVariant = CrorepatiDarkSurfaceVariant,
    onSurfaceVariant = CrorepatiDarkTextSecondary,
    outline = CrorepatiBorder,
    outlineVariant = CrorepatiBorder.copy(alpha = 0.5f)
)

private val LightColorScheme = lightColorScheme(
    primary = CrorepatiGoldDark,
    onPrimary = Color.White,
    primaryContainer = CrorepatiGoldDark.copy(alpha = 0.15f),
    onPrimaryContainer = CrorepatiGoldDark,
    secondary = CrorepatiGoldDark,
    onSecondary = Color.White,
    background = CrorepatiLightBackground,
    onBackground = CrorepatiLightText,
    surface = CrorepatiLightSurface,
    onSurface = CrorepatiLightText,
    surfaceVariant = CrorepatiLightSurfaceVariant,
    onSurfaceVariant = CrorepatiLightTextSecondary,
    outline = CrorepatiLightBorder,
    outlineVariant = CrorepatiLightBorder.copy(alpha = 0.5f)
)

val ColorScheme.gold: Color
    @Composable get() = if (isSystemInDarkTheme()) CrorepatiGold else CrorepatiGoldDark

val ColorScheme.correct: Color
    @Composable get() = CrorepatiCorrect

val ColorScheme.wrong: Color
    @Composable get() = CrorepatiWrong

@Composable
fun Day1_LLMTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false, // Disable dynamic color to maintain TV quiz identity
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
