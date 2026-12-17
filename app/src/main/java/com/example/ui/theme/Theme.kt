package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

enum class AppThemeMode(val label: String) {
    DARK_FINTECH("Obsidian Gold (Default)"),
    OLED_BLACK("Pure OLED Black"),
    LIGHT_EXECUTIVE("Light Executive")
}

@Immutable
data class ExtendedColors(
    val success: Color,
    val successContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val info: Color,
    val goldAccent: Color,
    val goldSubtle: Color,
    val elevatedSurface: Color,
    val subtleBorder: Color,
    val chartColors: List<Color>,
)

val LocalExtendedColors = staticCompositionLocalOf {
    ExtendedColors(
        success = EmeraldSuccess,
        successContainer = EmeraldSuccessContainer,
        warning = AmberWarning,
        warningContainer = AmberWarningContainer,
        info = CobaltInfo,
        goldAccent = BullionGold,
        goldSubtle = ChampagneGold,
        elevatedSurface = ElevatedCharcoal,
        subtleBorder = CharcoalBorder,
        chartColors = listOf(
            ChartGold, ChartEmerald, ChartCobalt, ChartCoral,
            ChartViolet, ChartTeal, ChartRose, ChartAmber
        )
    )
}

private val FintechDarkColorScheme = darkColorScheme(
    primary = BullionGold,
    onPrimary = ObsidianBackground,
    primaryContainer = DeepAmberContainer,
    onPrimaryContainer = ChampagneGold,
    secondary = ChampagneGold,
    onSecondary = ObsidianBackground,
    secondaryContainer = ElevatedCharcoal,
    onSecondaryContainer = CrispWhite,
    tertiary = EmeraldSuccess,
    onTertiary = ObsidianBackground,
    tertiaryContainer = EmeraldSuccessContainer,
    onTertiaryContainer = EmeraldSuccess,
    background = ObsidianBackground,
    onBackground = CrispWhite,
    surface = CarbonSurface,
    onSurface = CrispWhite,
    surfaceVariant = ElevatedCharcoal,
    onSurfaceVariant = SlateSecondary,
    surfaceContainerLowest = ObsidianBackground,
    surfaceContainerLow = CarbonSurface,
    surfaceContainer = CarbonSurface,
    surfaceContainerHigh = ElevatedCharcoal,
    surfaceContainerHighest = HighestSurface,
    outline = CharcoalBorder,
    outlineVariant = CharcoalBorder.copy(alpha = 0.6f),
    error = CrimsonError,
    onError = CrispWhite,
    errorContainer = CrimsonErrorContainer,
    onErrorContainer = CrimsonError
)

private val OledBlackColorScheme = FintechDarkColorScheme.copy(
    background = PureBlackBackground,
    surface = OledSurface,
    surfaceVariant = OledElevated,
    surfaceContainerLowest = PureBlackBackground,
    surfaceContainerLow = OledSurface,
    surfaceContainer = OledSurface,
    surfaceContainerHigh = OledElevated,
    surfaceContainerHighest = ElevatedCharcoal
)

private val ExecutiveLightColorScheme = lightColorScheme(
    primary = LightPrimaryGold,
    onPrimary = Color.White,
    primaryContainer = LightGoldContainer,
    onPrimaryContainer = LightInkText,
    secondary = LightSecondaryText,
    onSecondary = Color.White,
    secondaryContainer = LightElevatedSurface,
    onSecondaryContainer = LightInkText,
    tertiary = EmeraldSuccess,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFD8F3E8),
    onTertiaryContainer = Color(0xFF0E5A3F),
    background = LightIvoryBackground,
    onBackground = LightInkText,
    surface = LightCardSurface,
    onSurface = LightInkText,
    surfaceVariant = LightElevatedSurface,
    onSurfaceVariant = LightSecondaryText,
    surfaceContainerLowest = LightCardSurface,
    surfaceContainerLow = LightIvoryBackground,
    surfaceContainer = LightCardSurface,
    surfaceContainerHigh = LightElevatedSurface,
    surfaceContainerHighest = Color(0xFFE2E1DC),
    outline = LightOutline,
    outlineVariant = LightOutline.copy(alpha = 0.6f),
    error = CrimsonError,
    onError = Color.White,
    errorContainer = Color(0xFFFADADA),
    onErrorContainer = Color(0xFF8C1D1D)
)

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun BitcoinSplitterTheme(
    themeMode: AppThemeMode = AppThemeMode.DARK_FINTECH,
    content: @Composable () -> Unit
) {
    val colorScheme = when (themeMode) {
        AppThemeMode.DARK_FINTECH -> FintechDarkColorScheme
        AppThemeMode.OLED_BLACK -> OledBlackColorScheme
        AppThemeMode.LIGHT_EXECUTIVE -> ExecutiveLightColorScheme
    }

    val extendedColors = when (themeMode) {
        AppThemeMode.DARK_FINTECH -> ExtendedColors(
            success = EmeraldSuccess,
            successContainer = EmeraldSuccessContainer,
            warning = AmberWarning,
            warningContainer = AmberWarningContainer,
            info = CobaltInfo,
            goldAccent = BullionGold,
            goldSubtle = ChampagneGold,
            elevatedSurface = ElevatedCharcoal,
            subtleBorder = CharcoalBorder,
            chartColors = listOf(
                ChartGold, ChartEmerald, ChartCobalt, ChartCoral,
                ChartViolet, ChartTeal, ChartRose, ChartAmber
            )
        )
        AppThemeMode.OLED_BLACK -> ExtendedColors(
            success = EmeraldSuccess,
            successContainer = EmeraldSuccessContainer,
            warning = AmberWarning,
            warningContainer = AmberWarningContainer,
            info = CobaltInfo,
            goldAccent = BullionGold,
            goldSubtle = ChampagneGold,
            elevatedSurface = OledElevated,
            subtleBorder = CharcoalBorder,
            chartColors = listOf(
                ChartGold, ChartEmerald, ChartCobalt, ChartCoral,
                ChartViolet, ChartTeal, ChartRose, ChartAmber
            )
        )
        AppThemeMode.LIGHT_EXECUTIVE -> ExtendedColors(
            success = Color(0xFF1A8E64),
            successContainer = Color(0xFFD8F3E8),
            warning = Color(0xFFC2820A),
            warningContainer = Color(0xFFFBEECC),
            info = Color(0xFF2B6BD6),
            goldAccent = LightPrimaryGold,
            goldSubtle = Color(0xFF9E6B12),
            elevatedSurface = LightElevatedSurface,
            subtleBorder = LightOutline,
            chartColors = listOf(
                LightPrimaryGold, Color(0xFF1A8E64), Color(0xFF2B6BD6), Color(0xFFD15B3E),
                Color(0xFF7B57D1), Color(0xFF1D9490), Color(0xFFB94D79), Color(0xFFC2820A)
            )
        )
    }

    CompositionLocalProvider(LocalExtendedColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}
