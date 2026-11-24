package com.xoiper.android.core.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val NeoColorScheme = lightColorScheme(
    primary = NeoColor.Primary,
    background = NeoColor.Background,
    surface = NeoColor.Surface,
    onPrimary = NeoColor.Border,
    onBackground = NeoColor.TextPrimary,
    onSurface = NeoColor.TextPrimary,
    error = NeoColor.Danger,
    onError = NeoColor.Surface
)

@Composable
fun NeoTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = NeoColorScheme,
        content = content
    )
}
