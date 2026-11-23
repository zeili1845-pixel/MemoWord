package com.momeword.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.momeword.app.domain.model.AppIconStyle
import com.momeword.app.ui.theme.MomeTheme

/**
 * Calm atmospheric light backdrop behind the open canvas so Apple Liquid Glass
 * surfaces visibly refract soft ambient depth without hurting text contrast.
 */
@Composable
fun LiquidGlassAmbientBackdrop(modifier: Modifier = Modifier) {
    val palette = MomeTheme.palette
    Canvas(modifier = modifier.fillMaxSize()) {
        drawRect(color = palette.background)
        if (palette.isDark) {
            // Subtle abyssal cyan + soft twilight violet ambient washes
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x2038BDF8), Color.Transparent),
                    center = Offset(size.width * 0.88f, size.height * 0.10f),
                    radius = size.width * 0.85f
                ),
                radius = size.width * 0.85f,
                center = Offset(size.width * 0.88f, size.height * 0.10f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x18818CF8), Color.Transparent),
                    center = Offset(size.width * 0.12f, size.height * 0.78f),
                    radius = size.width * 0.80f
                ),
                radius = size.width * 0.80f,
                center = Offset(size.width * 0.12f, size.height * 0.78f)
            )
        } else {
            // Soft daylight glacier-blue + warm pearl ambient washes
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x1E38BDF8), Color.Transparent),
                    center = Offset(size.width * 0.86f, size.height * 0.08f),
                    radius = size.width * 0.82f
                ),
                radius = size.width * 0.82f,
                center = Offset(size.width * 0.86f, size.height * 0.08f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x16818CF8), Color.Transparent),
                    center = Offset(size.width * 0.10f, size.height * 0.82f),
                    radius = size.width * 0.78f
                ),
                radius = size.width * 0.78f,
                center = Offset(size.width * 0.10f, size.height * 0.82f)
            )
        }
    }
}

/**
 * Apple Liquid Glass surface with continuous rounded corners, translucent frosted fill,
 * top-left specular refraction sheen, directional luminous rim border, and soft ambient shadow.
 */
@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    tintColor: Color? = null,
    borderAccent: Color? = null,
    elevation: Dp = 8.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = MomeTheme.palette
    val shape = RoundedCornerShape(cornerRadius)

    val baseFill = tintColor ?: if (palette.isDark) {
        Color(0xB813212C)
    } else {
        Color(0xCCFFFFFF)
    }

    val specularTop = if (palette.isDark) Color(0x28FFFFFF) else Color(0xCCFFFFFF)
    val specularBottom = if (palette.isDark) Color(0x1238BDF8) else Color(0x140A66C2)

    val rimBrush = if (borderAccent != null) {
        Brush.linearGradient(
            colors = listOf(
                borderAccent.copy(alpha = 0.75f),
                specularTop,
                borderAccent.copy(alpha = 0.40f)
            )
        )
    } else if (palette.isDark) {
        Brush.linearGradient(
            colors = listOf(
                Color(0x45FFFFFF),
                Color(0x14FFFFFF),
                Color(0x2E38BDF8)
            )
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                Color(0xEEFFFFFF),
                Color(0x70DCE6F2),
                Color(0x55B8CBE0)
            )
        )
    }

    val shadowColor = if (palette.isDark) Color(0x55000000) else Color(0x220F1F38)

    Box(
        modifier = modifier
            .then(
                if (elevation > 0.dp) {
                    Modifier.shadow(
                        elevation = elevation,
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
                // Diagonal liquid refraction sheen across the glass pane
                drawRoundRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            specularTop,
                            Color.Transparent,
                            specularBottom
                        ),
                        start = Offset(0f, 0f),
                        end = Offset(size.width * 0.85f, size.height)
                    ),
                    cornerRadius = CornerRadius(r)
                )
            }
            .border(width = 1.dp, brush = rimBrush, shape = shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        content = content
    )
}

/**
 * Live crisp vector preview tile of each customizable launcher icon for SettingsScreen.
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
    val shape = RoundedCornerShape(14.dp)

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(bg)
            .border(
                width = 1.dp,
                color = Color(0x30FFFFFF),
                shape = shape
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            // Specular top gloss
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0x22FFFFFF), Color.Transparent),
                    startY = 0f,
                    endY = h * 0.55f
                )
            )
            // Architectural M monogram
            val mPath = Path().apply {
                moveTo(w * 0.28f, h * 0.70f)
                lineTo(w * 0.28f, h * 0.36f)
                lineTo(w * 0.50f, h * 0.55f)
                lineTo(w * 0.72f, h * 0.36f)
                lineTo(w * 0.72f, h * 0.70f)
            }
            drawPath(
                path = mPath,
                color = fg,
                style = Stroke(
                    width = w * 0.068f,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
            // Diamond accent node above M
            val cx = w * 0.50f
            val cy = h * 0.24f
            val r = w * 0.065f
            val diamond = Path().apply {
                moveTo(cx, cy - r)
                lineTo(cx + r, cy)
                lineTo(cx, cy + r)
                lineTo(cx - r, cy)
                close()
            }
            drawPath(diamond, color = accent)
            // Precision underline
            drawLine(
                color = accent,
                start = Offset(w * 0.28f, h * 0.79f),
                end = Offset(w * 0.72f, h * 0.79f),
                strokeWidth = w * 0.032f,
                cap = StrokeCap.Round
            )
        }
    }
}
