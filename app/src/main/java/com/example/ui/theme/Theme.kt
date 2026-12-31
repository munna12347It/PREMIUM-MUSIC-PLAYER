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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

enum class AppThemeMode(val label: String) {
    LUXURY_OBSIDIAN("Obsidian Gold"),
    AMOLED_BLACK("AMOLED Black"),
    MIDNIGHT_PURPLE("Midnight Purple"),
    VELVET_LIGHT("Velvet Light")
}

@Immutable
data class LuxuryColors(
    val gold: Color,
    val goldBright: Color,
    val goldDeep: Color,
    val purpleGlow: Color,
    val orchid: Color,
    val goldBorder: Color,
    val purpleBorder: Color,
    val cardElevated: Color,
    val heroStart: Color,
    val heroEnd: Color,
    val success: Color,
    val danger: Color,
    val isDark: Boolean,
    val goldGradient: Brush,
    val purpleGradient: Brush,
    val screenGradient: Brush
)

private val ObsidianDarkScheme = darkColorScheme(
    primary = RoyalPurple,
    onPrimary = Color.White,
    primaryContainer = RoyalPurpleDeep,
    onPrimaryContainer = SoftLavender,
    secondary = LuxuryGold,
    onSecondary = Color(0xFF1A1104),
    secondaryContainer = Color(0xFF332609),
    onSecondaryContainer = LuxuryGoldBright,
    tertiary = ElectricOrchid,
    onTertiary = Color(0xFF1B0A2E),
    background = ObsidianBg,
    onBackground = ChampagneWhite,
    surface = ObsidianSurface,
    onSurface = ChampagneWhite,
    surfaceVariant = ObsidianSurfaceElevated,
    onSurfaceVariant = MutedLavender,
    surfaceContainerLowest = Color(0xFF06040A),
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceElevated,
    surfaceContainerHigh = ObsidianSurfaceHigh,
    surfaceContainerHighest = Color(0xFF312452),
    outline = Color(0xFF47376E),
    outlineVariant = SubtleBorderDark,
    error = ErrorCoral,
    onError = Color(0xFF28050D)
)

private val AmoledDarkScheme = ObsidianDarkScheme.copy(
    background = AmoledBg,
    surface = AmoledSurface,
    surfaceVariant = AmoledSurfaceElevated,
    surfaceContainerLowest = AmoledBg,
    surfaceContainerLow = Color(0xFF07050B),
    surfaceContainer = AmoledSurface,
    surfaceContainerHigh = AmoledSurfaceElevated,
    surfaceContainerHighest = Color(0xFF1E1730)
)

private val MidnightDarkScheme = ObsidianDarkScheme.copy(
    background = MidnightBg,
    surface = MidnightSurface,
    surfaceVariant = MidnightSurfaceElevated,
    surfaceContainerLowest = Color(0xFF0C051A),
    surfaceContainerLow = MidnightSurface,
    surfaceContainer = MidnightSurfaceElevated,
    surfaceContainerHigh = Color(0xFF331F61),
    surfaceContainerHighest = Color(0xFF3F2675)
)

private val VelvetLightScheme = lightColorScheme(
    primary = DeepRoyalPurple,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE9DBFF),
    onPrimaryContainer = Color(0xFF2C0966),
    secondary = AntiqueGold,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFDF0C8),
    onSecondaryContainer = Color(0xFF422C00),
    tertiary = RoyalPurple,
    onTertiary = Color.White,
    background = IvoryBg,
    onBackground = LightTextPrimary,
    surface = PearlSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = PearlSurfaceElevated,
    onSurfaceVariant = LightTextSecondary,
    surfaceContainerLowest = PearlSurface,
    surfaceContainerLow = Color(0xFFF6F1E9),
    surfaceContainer = PearlSurfaceElevated,
    surfaceContainerHigh = Color(0xFFEBE2F6),
    surfaceContainerHighest = Color(0xFFE2D6F0),
    outline = Color(0xFFCBBBD9),
    outlineVariant = SubtleBorderLight,
    error = Color(0xFFC62845),
    onError = Color.White
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

val LocalLuxuryColors = staticCompositionLocalOf {
    LuxuryColors(
        gold = LuxuryGold,
        goldBright = LuxuryGoldBright,
        goldDeep = LuxuryGoldDeep,
        purpleGlow = RoyalPurpleGlow,
        orchid = ElectricOrchid,
        goldBorder = SubtleBorderDark,
        purpleBorder = PurpleBorderDark,
        cardElevated = ObsidianSurfaceElevated,
        heroStart = Color(0xFF2A144D),
        heroEnd = Color(0xFF130B22),
        success = SuccessMint,
        danger = ErrorCoral,
        isDark = true,
        goldGradient = Brush.linearGradient(listOf(LuxuryGoldBright, LuxuryGold, LuxuryGoldDeep)),
        purpleGradient = Brush.linearGradient(listOf(RoyalPurpleGlow, RoyalPurple, RoyalPurpleDeep)),
        screenGradient = Brush.verticalGradient(listOf(Color(0xFF150B29), ObsidianBg, ObsidianBg))
    )
}

object LuxuryTheme {
    val colors: LuxuryColors
        @Composable get() = LocalLuxuryColors.current
}

@Composable
fun PremiumMusicTheme(
    themeMode: AppThemeMode = AppThemeMode.LUXURY_OBSIDIAN,
    content: @Composable () -> Unit
) {
    val colorScheme = when (themeMode) {
        AppThemeMode.LUXURY_OBSIDIAN -> ObsidianDarkScheme
        AppThemeMode.AMOLED_BLACK -> AmoledDarkScheme
        AppThemeMode.MIDNIGHT_PURPLE -> MidnightDarkScheme
        AppThemeMode.VELVET_LIGHT -> VelvetLightScheme
    }

    val isDark = themeMode != AppThemeMode.VELVET_LIGHT

    val luxuryColors = if (isDark) {
        val bgTop = when (themeMode) {
            AppThemeMode.AMOLED_BLACK -> Color(0xFF0A0514)
            AppThemeMode.MIDNIGHT_PURPLE -> Color(0xFF24124A)
            else -> Color(0xFF180D2E)
        }
        val bgMain = colorScheme.background
        LuxuryColors(
            gold = LuxuryGold,
            goldBright = LuxuryGoldBright,
            goldDeep = LuxuryGoldDeep,
            purpleGlow = RoyalPurpleGlow,
            orchid = ElectricOrchid,
            goldBorder = SubtleBorderDark,
            purpleBorder = PurpleBorderDark,
            cardElevated = colorScheme.surfaceVariant,
            heroStart = when (themeMode) {
                AppThemeMode.AMOLED_BLACK -> Color(0xFF1A0D30)
                AppThemeMode.MIDNIGHT_PURPLE -> Color(0xFF3A1A70)
                else -> Color(0xFF2B1554)
            },
            heroEnd = colorScheme.surface,
            success = SuccessMint,
            danger = ErrorCoral,
            isDark = true,
            goldGradient = Brush.linearGradient(listOf(LuxuryGoldBright, LuxuryGold, LuxuryGoldDeep)),
            purpleGradient = Brush.linearGradient(listOf(RoyalPurpleGlow, RoyalPurple, RoyalPurpleDeep)),
            screenGradient = Brush.verticalGradient(listOf(bgTop, bgMain, bgMain))
        )
    } else {
        LuxuryColors(
            gold = AntiqueGold,
            goldBright = LuxuryGold,
            goldDeep = Color(0xFF8C6200),
            purpleGlow = DeepRoyalPurple,
            orchid = RoyalPurple,
            goldBorder = SubtleBorderLight,
            purpleBorder = Color(0x335E21B5),
            cardElevated = PearlSurfaceElevated,
            heroStart = Color(0xFF3C1677),
            heroEnd = Color(0xFF200A44),
            success = Color(0xFF0D9468),
            danger = Color(0xFFC62845),
            isDark = false,
            goldGradient = Brush.linearGradient(listOf(Color(0xFFDDA721), AntiqueGold, Color(0xFF8C6200))),
            purpleGradient = Brush.linearGradient(listOf(RoyalPurple, DeepRoyalPurple, Color(0xFF3C1280))),
            screenGradient = Brush.verticalGradient(listOf(Color(0xFFF3ECFF), IvoryBg, IvoryBg))
        )
    }

    CompositionLocalProvider(LocalLuxuryColors provides luxuryColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}
