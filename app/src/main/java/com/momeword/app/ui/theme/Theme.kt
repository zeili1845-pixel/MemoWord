package com.momeword.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.momeword.app.R
import com.momeword.app.domain.model.ThemePreference

@Immutable
data class MomePalette(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val surfaceSubtle: Color,
    val smokedOverlay: Color,
    val hairline: Color,
    val hairlineStrong: Color,
    val inkPrimary: Color,
    val inkSecondary: Color,
    val inkTertiary: Color,
    val watermark: Color,
    val accent: Color,
    val accentSoft: Color,
    val onAccent: Color,
    val accentWarm: Color,
    val accentWarmSoft: Color,
    val accentPlum: Color,
    val accentPlumSoft: Color,
    val ctaFill: Color,
    val ctaInk: Color,
    val safeGreen: Color,
    val safeGreenSoft: Color,
    val warningAmber: Color,
    val warningAmberSoft: Color,
    val dangerCrimson: Color,
    val dangerCrimsonSoft: Color,
    // Archival polarity-inverted sheet palette (for Idiom Origin & deep focus overlays)
    val archivalGround: Color,
    val archivalSurface: Color,
    val archivalInk: Color,
    val archivalInkMuted: Color,
    val archivalHairline: Color,
    val archivalGold: Color
)

/**
 * Editorial Light Porcelain × Botanical Pine-Jade × Burnished Champagne Bronze × Dusk Plum.
 * Eliminates sterile cold-blue monotony for warm, restful long-session reading comfort.
 */
val LightMomePalette = MomePalette(
    isDark = false,
    background = Color(0xFFF6F3EC),
    surface = Color(0xFFFDFBF7),
    surfaceElevated = Color(0xFFFFFFFF),
    surfaceSubtle = Color(0xFFEEEAE0),
    smokedOverlay = Color(0xEB15171A),
    hairline = Color(0xFFE3DDD1),
    hairlineStrong = Color(0xFFCBC3B4),
    inkPrimary = Color(0xFF17191C),
    inkSecondary = Color(0xFF535049),
    inkTertiary = Color(0xFF868076),
    watermark = Color(0x0C17191C),
    accent = Color(0xFF1B6B63),           // Deep Botanical Pine-Jade
    accentSoft = Color(0x161B6B63),
    onAccent = Color(0xFFFFFFFF),
    accentWarm = Color(0xFFB5762C),       // Burnished Champagne Bronze
    accentWarmSoft = Color(0x1AB5762C),
    accentPlum = Color(0xFF6B5A96),       // Muted Wisteria-Slate (AI signature)
    accentPlumSoft = Color(0x166B5A96),
    ctaFill = Color(0xFF1A1D21),
    ctaInk = Color(0xFFF8F5EE),
    safeGreen = Color(0xFF1D7A56),
    safeGreenSoft = Color(0x161D7A56),
    warningAmber = Color(0xFFB86B1A),
    warningAmberSoft = Color(0x18B86B1A),
    dangerCrimson = Color(0xFFB83B4B),
    dangerCrimsonSoft = Color(0x16B83B4B),
    archivalGround = Color(0xFF121518),
    archivalSurface = Color(0xFF1B2024),
    archivalInk = Color(0xFFF2EFE9),
    archivalInkMuted = Color(0xFFA09C94),
    archivalHairline = Color(0x28FFFFFF),
    archivalGold = Color(0xFFE2BE7E)
)

/**
 * Obsidian Espresso-Graphite × Celadon Jade × Champagne Gold × Dusk Amethyst.
 * Warm moonlight typography avoids harsh night-time blue glare.
 */
val DarkMomePalette = MomePalette(
    isDark = true,
    background = Color(0xFF0E1012),
    surface = Color(0xFF15191C),
    surfaceElevated = Color(0xFF1C2126),
    surfaceSubtle = Color(0xFF181D21),
    smokedOverlay = Color(0xE80C0F12),
    hairline = Color(0xFF272D34),
    hairlineStrong = Color(0xFF3C444E),
    inkPrimary = Color(0xFFF2EFE9),
    inkSecondary = Color(0xFFA7A39A),
    inkTertiary = Color(0xFF726F69),
    watermark = Color(0x0EF2EFE9),
    accent = Color(0xFF4DB8A8),           // Luminous Celadon Jade
    accentSoft = Color(0x204DB8A8),
    onAccent = Color(0xFF0A1715),
    accentWarm = Color(0xFFE2B770),       // Warm Champagne Gold
    accentWarmSoft = Color(0x20E2B770),
    accentPlum = Color(0xFFA896E6),       // Soft Dusk Amethyst (AI signature)
    accentPlumSoft = Color(0x20A896E6),
    ctaFill = Color(0xFFEFE6D5),
    ctaInk = Color(0xFF14171A),
    safeGreen = Color(0xFF48CE98),
    safeGreenSoft = Color(0x1E48CE98),
    warningAmber = Color(0xFFF0B45A),
    warningAmberSoft = Color(0x22F0B45A),
    dangerCrimson = Color(0xFFE87A88),
    dangerCrimsonSoft = Color(0x20E87A88),
    archivalGround = Color(0xFF0B0D0F),
    archivalSurface = Color(0xFF14181C),
    archivalInk = Color(0xFFF4F1EB),
    archivalInkMuted = Color(0xFF9E9A92),
    archivalHairline = Color(0x26FFFFFF),
    archivalGold = Color(0xFFE8C98A)
)

val LocalMomePalette = staticCompositionLocalOf { LightMomePalette }

@OptIn(ExperimentalTextApi::class)
val EditorialSerifFamily = FontFamily(
    Font(
        resId = R.font.source_serif_regular,
        weight = FontWeight.Normal,
        variationSettings = FontVariation.Settings(FontVariation.weight(400))
    ),
    Font(
        resId = R.font.source_serif_regular,
        weight = FontWeight.Medium,
        variationSettings = FontVariation.Settings(FontVariation.weight(500))
    ),
    Font(
        resId = R.font.source_serif_regular,
        weight = FontWeight.SemiBold,
        variationSettings = FontVariation.Settings(FontVariation.weight(600))
    ),
    Font(
        resId = R.font.source_serif_regular,
        weight = FontWeight.Bold,
        variationSettings = FontVariation.Settings(FontVariation.weight(700))
    )
)

@OptIn(ExperimentalTextApi::class)
val EditorialSansFamily = FontFamily(
    Font(
        resId = R.font.manrope_regular,
        weight = FontWeight.Normal,
        variationSettings = FontVariation.Settings(FontVariation.weight(400))
    ),
    Font(
        resId = R.font.manrope_regular,
        weight = FontWeight.Medium,
        variationSettings = FontVariation.Settings(FontVariation.weight(500))
    ),
    Font(
        resId = R.font.manrope_regular,
        weight = FontWeight.SemiBold,
        variationSettings = FontVariation.Settings(FontVariation.weight(600))
    ),
    Font(
        resId = R.font.manrope_regular,
        weight = FontWeight.Bold,
        variationSettings = FontVariation.Settings(FontVariation.weight(700))
    )
)

@OptIn(ExperimentalTextApi::class)
val TabularMonoFamily = FontFamily(
    Font(
        resId = R.font.jetbrains_mono_regular,
        weight = FontWeight.Normal,
        variationSettings = FontVariation.Settings(FontVariation.weight(400))
    ),
    Font(
        resId = R.font.jetbrains_mono_regular,
        weight = FontWeight.Medium,
        variationSettings = FontVariation.Settings(FontVariation.weight(500))
    ),
    Font(
        resId = R.font.jetbrains_mono_regular,
        weight = FontWeight.SemiBold,
        variationSettings = FontVariation.Settings(FontVariation.weight(600))
    )
)

val MomeTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = EditorialSerifFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 42.sp,
        lineHeight = 48.sp,
        letterSpacing = (-0.8).sp
    ),
    displayMedium = TextStyle(
        fontFamily = EditorialSerifFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 34.sp,
        lineHeight = 40.sp,
        letterSpacing = (-0.5).sp
    ),
    headlineLarge = TextStyle(
        fontFamily = EditorialSansFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.3).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = EditorialSansFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 27.sp
    ),
    titleLarge = TextStyle(
        fontFamily = EditorialSansFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp
    ),
    titleMedium = TextStyle(
        fontFamily = EditorialSansFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = EditorialSansFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 23.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = EditorialSansFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 21.sp
    ),
    bodySmall = TextStyle(
        fontFamily = EditorialSansFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 18.sp
    ),
    labelLarge = TextStyle(
        fontFamily = EditorialSansFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontFamily = EditorialSansFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontFamily = TabularMonoFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        fontFeatureSettings = "tnum"
    )
)

object MomeTheme {
    val palette: MomePalette
        @Composable get() = LocalMomePalette.current
}

@Composable
fun MomeWordTheme(
    themePreference: ThemePreference,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themePreference) {
        ThemePreference.SYSTEM -> isSystemInDarkTheme()
        ThemePreference.LIGHT -> false
        ThemePreference.DARK -> true
    }
    val palette = if (darkTheme) DarkMomePalette else LightMomePalette

    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            secondary = palette.ctaFill,
            onSecondary = palette.ctaInk,
            background = palette.background,
            onBackground = palette.inkPrimary,
            surface = palette.surface,
            onSurface = palette.inkPrimary,
            surfaceVariant = palette.surfaceElevated,
            onSurfaceVariant = palette.inkSecondary,
            outline = palette.hairline,
            outlineVariant = palette.hairlineStrong,
            error = palette.dangerCrimson
        )
    } else {
        lightColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            secondary = palette.ctaFill,
            onSecondary = palette.ctaInk,
            background = palette.background,
            onBackground = palette.inkPrimary,
            surface = palette.surface,
            onSurface = palette.inkPrimary,
            surfaceVariant = palette.surfaceElevated,
            onSurfaceVariant = palette.inkSecondary,
            outline = palette.hairline,
            outlineVariant = palette.hairlineStrong,
            error = palette.dangerCrimson
        )
    }

    CompositionLocalProvider(LocalMomePalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = MomeTypography,
            content = content
        )
    }
}
