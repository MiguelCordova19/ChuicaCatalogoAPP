package com.chuica.catalogo.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val ChuicaColorScheme = lightColorScheme(
    primary = SunsetOrange,
    onPrimary = Color.White,
    primaryContainer = OrangeSoft,
    onPrimaryContainer = OilerNavy,
    secondary = Mango,
    onSecondary = Color.White,
    secondaryContainer = MangoSoft,
    onSecondaryContainer = OilerNavy,
    tertiary = BrilliantBlue,
    onTertiary = Color.White,
    tertiaryContainer = OceanWater,
    onTertiaryContainer = OilerNavy,
    background = AppBackground,
    onBackground = OilerNavy,
    surface = Color.White,
    onSurface = OilerNavy,
    surfaceVariant = OceanSoft,
    onSurfaceVariant = TextMuted,
    outline = CardBorder,
    outlineVariant = CardBorder,
    error = ErrorRed,
    onError = Color.White,
)

@Composable
fun ChuicaCatalogoTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ChuicaColorScheme,
        typography = Typography,
        shapes = ChuicaShapes,
        content = content,
    )
}
