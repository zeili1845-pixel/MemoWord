package com.momeword.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.momeword.app.R
import com.momeword.app.domain.model.AppIconStyle
import com.momeword.app.ui.motion.MotionTokens
import com.momeword.app.ui.motion.rememberReducedMotionEnabled
import com.momeword.app.ui.theme.EditorialSerifFamily
import com.momeword.app.ui.theme.MomeTheme

/**
 * Dusk Horizon (暮光词境) Full-Bleed Atmospheric Sky Backdrop.
 * GPU-cached via drawWithCache so brushes allocate ONCE per layout size/polarity change —
 * delivering zero frame overhead during scrolling and 120fps predictive back gestures.
 *
 * - Light (晨雾天幕): Dawn Mist Blue-Silver -> Lavender Cloud -> Sunset Peach -> Warm Silk
 *   with soft sunset-peach, periwinkle dawn-mist, and rose-apricot horizon washes.
 * - Dark (午夜星幕): Midnight Sky -> Indigo Zenith -> Twilight Plum Nebula -> Deep Night
 *   with warm horizon amber, nebula periwinkle, and twilight plum glows.
 */
@Composable
fun LiquidGlassAmbientBackdrop(modifier: Modifier = Modifier) {
    val palette = MomeTheme.palette
    val isDark = palette.isDark

    Box(
        modifier = modifier
            .fillMaxSize()
            .drawWithCache {
                val w = size.width.coerceAtLeast(1f)
                val h = size.height.coerceAtLeast(1f)

                val skyBrush = if (isDark) {
                    Brush.linearGradient(
                        colorStops = arrayOf(
                            0.0f to Color(0xFF0B1020),
                            0.44f to Color(0xFF141830),
                            0.78f to Color(0xFF1D1829),
                            1.0f to Color(0xFF10121C)
                        ),
                        start = Offset(w * 0.14f, 0f),
                        end = Offset(w * 0.86f, h)
                    )
                } else {
                    Brush.linearGradient(
                        colorStops = arrayOf(
                            0.0f to Color(0xFFE5ECF8),
                            0.42f to Color(0xFFF2EBF4),
                            0.76f to Color(0xFFF9EFE7),
                            1.0f to Color(0xFFFAF7F3)
                        ),
                        start = Offset(w * 0.12f, 0f),
                        end = Offset(w * 0.88f, h)
                    )
                }

                val c1 = Offset(w * 0.88f, h * 0.10f)
                val r1 = w * 0.84f
                val glow1 = Brush.radialGradient(
                    colors = listOf(if (isDark) Color(0x2EF2B46D) else Color(0x68F4B790), Color.Transparent),
                    center = c1,
                    radius = r1
                )

                val c2 = Offset(w * 0.08f, h * 0.36f)
                val r2 = w * 0.78f
                val glow2 = Brush.radialGradient(
                    colors = listOf(if (isDark) Color(0x327C8AF2) else Color(0x4E9AADEB), Color.Transparent),
                    center = c2,
                    radius = r2
                )

                val c3 = Offset(w * 0.76f, h * 0.80f)
                val r3 = w * 0.74f
                val glow3 = Brush.radialGradient(
                    colors = listOf(if (isDark) Color(0x22A86E9E) else Color(0x36F2C6B0), Color.Transparent),
                    center = c3,
                    radius = r3
                )

                onDrawBehind {
                    drawRect(brush = skyBrush)
                    drawCircle(brush = glow1, radius = r1, center = c1)
                    drawCircle(brush = glow2, radius = r2, center = c2)
                    drawCircle(brush = glow3, radius = r3, center = c3)
                }
            }
    )
}

/**
 * Paper & Chrome — Tier 1 (Editorial Reading Paper Surface over Dusk Horizon).
 * Crisp matte-porcelain paper in Light / starlit obsidian paper in Dark with a 1dp hairline border,
 * subtle top inner highlight, and tactile zero-overshoot spring press feedback.
 * High opacity keeps long reading sessions effortless while letting the twilight sky breathe around cards.
 */
@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 18.dp,
    tintColor: Color? = null,
    borderAccent: Color? = null,
    elevation: Dp = 4.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = MomeTheme.palette
    val reduced = rememberReducedMotionEnabled()
    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val pressScale by animateFloatAsState(
        targetValue = if (onClick != null && pressed && !reduced) 0.986f else 1f,
        animationSpec = MotionTokens.precisionSpring(),
        label = "paperCardPress"
    )

    val baseFill = tintColor ?: if (palette.isDark) {
        Color(0xE0161B2E) // Crisp matte starlit paper (88%)
    } else {
        Color(0xECFFFEFA) // Crisp warm porcelain paper (93%)
    }

    val borderColor = when {
        borderAccent != null -> borderAccent.copy(alpha = if (palette.isDark) 0.62f else 0.52f)
        palette.isDark -> Color(0x22FFFFFF)
        else -> Color(0xB8E6E0D6)
    }

    val topInnerHighlight = if (palette.isDark) Color(0x0DFFFFFF) else Color(0xB3FFFFFF)
    val clampedElevation = if (elevation > 0.dp) elevation.coerceAtMost(5.dp) else 0.dp
    val shadowColor = if (palette.isDark) Color(0x52050712) else Color(0x16171C2E)

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .then(
                if (clampedElevation > 0.dp) {
                    Modifier.shadow(
                        elevation = clampedElevation,
                        shape = shape,
                        ambientColor = shadowColor,
                        spotColor = shadowColor,
                        clip = false
                    )
                } else Modifier
            )
            .clip(shape)
            .background(baseFill)
            .drawBehind {
                val r = cornerRadius.toPx()
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(topInnerHighlight, Color.Transparent),
                        startY = 0f,
                        endY = (size.height * 0.28f).coerceAtLeast(1f)
                    ),
                    cornerRadius = CornerRadius(r)
                )
            }
            .border(width = 1.dp, color = borderColor, shape = shape)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = onClick
                    )
                } else Modifier
            ),
        content = content
    )
}

/**
 * Paper & Chrome — Tier 2 (Floating Frosted Chrome Container).
 * Reserved exclusively for floating controls above scrollable content:
 * Bottom Navigation Capsule, Tablet Navigation Rail, and Study Cabin Action Dock.
 */
@Composable
fun ChromeFloatingSurface(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 26.dp,
    tintColor: Color? = null,
    borderBrush: Brush? = null,
    elevation: Dp = 10.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = MomeTheme.palette
    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }

    val baseFill = tintColor ?: if (palette.isDark) {
        Color(0xDE141829)
    } else {
        Color(0xDEFFFDF8)
    }

    val rim = borderBrush ?: if (palette.isDark) {
        Brush.linearGradient(
            colors = listOf(
                Color(0x45FFE28A),
                Color(0x1EFFFFFF),
                Color(0x30F2B450)
            )
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                Color(0xF5FFFFFF),
                Color(0x88F8DFA0),
                Color(0x70E6C87A)
            )
        )
    }

    val shadowColor = if (palette.isDark) Color(0x66040610) else Color(0x221E180C)

    Box(
        modifier = modifier
            .shadow(
                elevation = elevation.coerceAtMost(12.dp),
                shape = shape,
                ambientColor = shadowColor,
                spotColor = shadowColor,
                clip = false
            )
            .clip(shape)
            .background(baseFill)
            .border(width = 1.dp, brush = rim, shape = shape),
        content = content
    )
}

/**
 * Live crisp editorial serif preview tile of each customizable launcher icon for SettingsScreen,
 * matching the momeword-ui redesign & our custom Dusk-Gold adaptive icon system.
 */
@Composable
fun AppIconPreviewBadge(
    style: AppIconStyle,
    size: Dp = 52.dp,
    modifier: Modifier = Modifier
) {
    val bg = Color(style.bgHex)
    val fg = Color(style.fgHex)
    val accent = Color(style.accentHex)
    val shape = remember { RoundedCornerShape(14.dp) }
    val isLightBg = style == AppIconStyle.LIQUID_FROST ||
        style == AppIconStyle.EDITORIAL_PAPER ||
        style == AppIconStyle.CELADON_MIST

    if (style == AppIconStyle.ABYSSAL) {
        Box(
            modifier = modifier
                .size(size)
                .clip(shape)
                .border(width = 1.dp, color = Color(0x40F2C166), shape = shape)
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_momeword_dusk_gold_preview),
                contentDescription = style.labelZh,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        return
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .then(
                when (style) {
                    AppIconStyle.PRISM_AURORA -> Modifier.background(
                        Brush.linearGradient(listOf(Color(0xFF38BDF8), Color(0xFFA78BFA)))
                    )
                    AppIconStyle.ABYSSAL -> Modifier.background(
                        Brush.linearGradient(listOf(Color(0xFF0D111C), Color(0xFF191829)))
                    )
                    else -> Modifier.background(bg)
                }
            )
            .border(
                width = 1.dp,
                color = if (isLightBg) Color(0x2616191A) else Color(0x33FFFFFF),
                shape = shape
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height

            if (style == AppIconStyle.ABYSSAL) {
                // Soft twilight warm amber-gold halo behind the editorial M
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x42F2C166), Color.Transparent),
                        center = Offset(w * 0.5f, h * 0.52f),
                        radius = w * 0.55f
                    ),
                    radius = w * 0.55f,
                    center = Offset(w * 0.5f, h * 0.52f)
                )
            } else {
                // Subtle satin specular glaze
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0x26FFFFFF), Color.Transparent),
                        startY = 0f,
                        endY = h * 0.52f
                    )
                )
            }

            // Crisp 4-point star spark above the editorial serif M
            val cx = w * 0.50f
            val cy = h * 0.21f
            val outer = w * 0.072f
            val inner = outer * 0.28f
            val star = Path().apply {
                moveTo(cx, cy - outer)
                quadraticTo(cx + inner * 0.4f, cy - inner * 0.4f, cx + outer, cy)
                quadraticTo(cx + inner * 0.4f, cy + inner * 0.4f, cx, cy + outer)
                quadraticTo(cx - inner * 0.4f, cy + inner * 0.4f, cx - outer, cy)
                quadraticTo(cx - inner * 0.4f, cy - inner * 0.4f, cx, cy - outer)
                close()
            }
            drawPath(star, color = accent)

            // Delicate horizon hairline underline beneath M
            drawLine(
                color = accent.copy(alpha = 0.78f),
                start = Offset(w * 0.28f, h * 0.82f),
                end = Offset(w * 0.72f, h * 0.82f),
                strokeWidth = w * 0.028f,
                cap = StrokeCap.Round
            )
        }

        // Authentic Source Serif 4 editorial "M" monogram matching momeword-ui_002.html
        Text(
            text = "M",
            fontFamily = EditorialSerifFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (size.value * 0.46f).sp,
            color = fg,
            modifier = Modifier.graphicsLayer { translationY = 1.dp.toPx() }
        )
    }
}
