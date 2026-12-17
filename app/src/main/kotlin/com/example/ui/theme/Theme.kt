package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val TownColorScheme = darkColorScheme(
    primary = TownColors.GoldAccent,
    onPrimary = TownColors.WoodDeep,
    primaryContainer = TownColors.WoodButtonTop,
    onPrimaryContainer = TownColors.CreamButton,
    secondary = TownColors.TechBtnTop,
    onSecondary = TownColors.CreamText,
    tertiary = TownColors.GreenConfirmTop,
    background = TownColors.SkyBlue,
    onBackground = TownColors.CreamText,
    surface = TownColors.WoodPanelSolid,
    onSurface = TownColors.CreamText,
    surfaceVariant = TownColors.WoodCard,
    onSurfaceVariant = TownColors.ParchmentBody,
    outline = TownColors.GoldBorder
)

@Composable
fun TownBuilderTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = TownColorScheme,
        typography = Typography,
        content = content
    )
}
