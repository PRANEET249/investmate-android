package com.investmate.app.core.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val DarkColorScheme = darkColorScheme(
    primary = PrimaryTeal,
    secondary = SecondaryTeal,
    tertiary = AccentGold,
    background = DarkBg,
    surface = DarkSurface,
    onPrimary = OffWhite,
    onSecondary = DarkBg,
    onBackground = OffWhite,
    onSurface = OffWhite,
    outline = DarkBorder
)

@Composable
fun InvestMateTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkColorScheme,
        typography = Typography,
        content = content
    )
}