package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val DracoDarkColorScheme = darkColorScheme(
    primary = EmberOrange,
    onPrimary = ObsidianBg,
    primaryContainer = DragonCrimson,
    onPrimaryContainer = AshText,
    secondary = MoltenGold,
    onSecondary = ObsidianBg,
    secondaryContainer = ObsidianSurfaceVariant,
    onSecondaryContainer = MoltenGold,
    tertiary = EmeraldFlame,
    onTertiary = ObsidianBg,
    background = ObsidianBg,
    onBackground = AshText,
    surface = ObsidianSurface,
    onSurface = AshText,
    surfaceVariant = ObsidianSurfaceVariant,
    onSurfaceVariant = AshMuted,
    error = HealthCrimson,
    onError = AshText
)

@Composable
fun DracoIgnisTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = DracoDarkColorScheme,
        typography = Typography,
        content = content
    )
}
