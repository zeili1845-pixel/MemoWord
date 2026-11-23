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

val LightMomePalette = MomePalette(
    isDark = false,
    background = Color(0xFFF4F5F7),
    surface = Color(0xFFFFFFFF),
    surfaceElevated = Color(0xFFFAFBFD),
    surfaceSubtle = Color(0xFFECEFF4),
    smokedOverlay = Color(0xEB10171F),
    hairline = Color(0xFFDCE2EA),
    hairlineStrong = Color(0xFFB7C2D0),
    inkPrimary = Color(0xFF10161D),
    inkSecondary = Color(0xFF4B5768),
    inkTertiary = Color(0xFF7B8797),
    watermark = Color(0x0D10161D),
    accent = Color(0xFF0A66C2),
    accentSoft = Color(0x140A66C2),
    onAccent = Color(0xFFFFFFFF),
    ctaFill = Color(0xFF10161D),
    ctaInk = Color(0xFFF6F8FA),
    safeGreen = Color(0xFF0B805A),
    safeGreenSoft = Color(0x160B805A),
    warningAmber = Color(0xFFB46909),
    warningAmberSoft = Color(0x18B46909),
    dangerCrimson = Color(0xFFC8283E),
    dangerCrimsonSoft = Color(0x16C8283E),
    archivalGround = Color(0xFF0C141A),
    archivalSurface = Color(0xFF131F28),
    archivalInk = Color(0xFFEDF2F7),
    archivalInkMuted = Color(0xFF93A5B4),
    archivalHairline = Color(0x28FFFFFF),
    archivalGold = Color(0xFFE6C88B)
)

val DarkMomePalette = MomePalette(
    isDark = true,
    background = Color(0xFF0A1116),
    surface = Color(0xFF101A21),
    surfaceElevated = Color(0xFF16242E),
    surfaceSubtle = Color(0xFF132029),
    smokedOverlay = Color(0xE60B141A),
    hairline = Color(0xFF1E303C),
    hairlineStrong = Color(0xFF334C5E),
    inkPrimary = Color(0xFFEDF3F8),
    inkSecondary = Color(0xFF95A8B8),
    inkTertiary = Color(0xFF607484),
    watermark = Color(0x0EEDF3F8),
    accent = Color(0xFF38BDF8),
    accentSoft = Color(0x1F38BDF8),
    onAccent = Color(0xFF07131A),
    ctaFill = Color(0xFFF3E9D7),
    ctaInk = Color(0xFF10161D),
    safeGreen = Color(0xFF34D399),
    safeGreenSoft = Color(0x1E34D399),
    warningAmber = Color(0xFFFBBF24),
    warningAmberSoft = Color(0x22FBBF24),
    dangerCrimson = Color(0xFFFB7185),
    dangerCrimsonSoft = Color(0x20FB7185),
    archivalGround = Color(0xFF070D11),
    archivalSurface = Color(0xFF0F1920),
    archivalInk = Color(0xFFF0F4F8),
    archivalInkMuted = Color(0xFF8FA3B3),
    archivalHairline = Color(0x26FFFFFF),
    archivalGold = Color(0xFFEBD099)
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
