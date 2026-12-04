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
 * Dusk Horizon (暮光词境 · 晨雾天幕) × Paper & Chrome Two-Tier Editorial System (Light).
 * Retains the atmospheric Dawn Mist -> Lavender Cloud -> Sunset Peach twilight sky backdrop,
 * paired with crisp matte-porcelain paper cards, deep midnight indigo typography,
 * Sunset Coral focal accents, Warm Sunlit Amber highlights, and Nebula Indigo AI tones.
 */
val LightMomePalette = MomePalette(
    isDark = false,
    background = Color(0xFFEDF0F7),       // Dawn mist twilight sky base
    surface = Color(0xFFFAF8F3),          // Warm archival paper card surface
    surfaceElevated = Color(0xFFFFFFFF),
    surfaceSubtle = Color(0xFFEDEAF1),    // Soft lavender-porcelain subtle tray
    smokedOverlay = Color(0xEB131726),
    hairline = Color(0x1A171C2E),         // Crisp indigo-tinted hairline (10%)
    hairlineStrong = Color(0x2E171C2E),   // Quiet control border (18%)
    inkPrimary = Color(0xFF171C2E),       // Deep midnight indigo ink
    inkSecondary = Color(0xFF565D75),     // Dusk slate secondary ink
    inkTertiary = Color(0xFF838AA3),      // Soft mist grey-indigo
    watermark = Color(0x09171C2E),        // Whisper editorial watermark
    accent = Color(0xFFD96443),           // Sunset Coral (Twilight Primary Accent)
    accentSoft = Color(0x1FD96443),
    onAccent = Color(0xFFFFFFFF),
    accentWarm = Color(0xFFD1861E),       // Warm Sunlit Amber-Gold
    accentWarmSoft = Color(0x1FD1861E),
    accentPlum = Color(0xFF5E68C4),       // Nebula Periwinkle Indigo (AI signature)
    accentPlumSoft = Color(0x1D5E68C4),
    ctaFill = Color(0xFF171C2E),          // Deep Midnight Indigo matte CTA
    ctaInk = Color(0xFFFDFBF6),
    safeGreen = Color(0xFF1E7E5B),
    safeGreenSoft = Color(0x1A1E7E5B),
    warningAmber = Color(0xFFC9781A),
    warningAmberSoft = Color(0x1DC9781A),
    dangerCrimson = Color(0xFFC84355),
    dangerCrimsonSoft = Color(0x1AC84355),
    archivalGround = Color(0xFF0E1220),
    archivalSurface = Color(0xFF171C30),
    archivalInk = Color(0xFFF3F2EC),
    archivalInkMuted = Color(0xFF9EA5BE),
    archivalHairline = Color(0x28FFFFFF),
    archivalGold = Color(0xFFE8C174)
)

/**
 * Dusk Horizon (暮光词境 · 午夜星幕) × Paper & Chrome Two-Tier Editorial System (Dark).
 * Deep midnight indigo -> twilight plum nebula sky, matte starlit paper cards,
 * frost-moonlight typography, Warm Horizon Gold primary accent, and Stardust Lavender AI companion.
 */
val DarkMomePalette = MomePalette(
    isDark = true,
    background = Color(0xFF0B1020),       // Deep midnight twilight sky
    surface = Color(0xFF161B2E),          // Starlit midnight paper card
    surfaceElevated = Color(0xFF1E243C),
    surfaceSubtle = Color(0xFF1C2238),    // Quiet starlit tray
    smokedOverlay = Color(0xEC080B16),
    hairline = Color(0x1CFFFFFF),         // Subtle frost hairline (11%)
    hairlineStrong = Color(0x30FFFFFF),
    inkPrimary = Color(0xFFF3F3F8),       // Frost moonlight ivory
    inkSecondary = Color(0xFFA4ABCA),     // Starlight silver
    inkTertiary = Color(0xFF707796),      // Twilight ash
    watermark = Color(0x0AF3F3F8),
    accent = Color(0xFFF2B668),           // Warm Horizon Amber-Gold
    accentSoft = Color(0x24F2B668),
    onAccent = Color(0xFF14110D),
    accentWarm = Color(0xFFF5C96B),       // Luminous Sunlit Gold
    accentWarmSoft = Color(0x24F5C96B),
    accentPlum = Color(0xFF9EA8FF),       // Stardust Nebula Lavender (AI signature)
    accentPlumSoft = Color(0x249EA8FF),
    ctaFill = Color(0xFFF3EBDD),          // Warm Moonlit Ivory CTA
    ctaInk = Color(0xFF131726),
    safeGreen = Color(0xFF56D4A2),
    safeGreenSoft = Color(0x2056D4A2),
    warningAmber = Color(0xFFF2B668),
    warningAmberSoft = Color(0x24F2B668),
    dangerCrimson = Color(0xFFF07B8B),
    dangerCrimsonSoft = Color(0x22F07B8B),
    archivalGround = Color(0xFF080B16),
    archivalSurface = Color(0xFF12172A),
    archivalInk = Color(0xFFF5F5FA),
    archivalInkMuted = Color(0xFF98A0BC),
    archivalHairline = Color(0x26FFFFFF),
    archivalGold = Color(0xFFEAC87E)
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
