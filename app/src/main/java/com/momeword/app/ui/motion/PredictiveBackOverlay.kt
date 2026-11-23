package com.momeword.app.ui.motion

import android.os.Build
import androidx.activity.BackEventCompat
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.momeword.app.ui.theme.MomeTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

/**
 * Interactive full-screen edge-swipe predictive back wrapper:
 * - Android 14-17 (API 34+): hooks native system PredictiveBackHandler on BOTH left & right edges.
 * - Android 9-13 (API 28-33): supplements with a 28dp left-edge interactive drag gesture.
 *
 * While swiping BEFORE releasing the finger:
 * - Foreground screen tracks 1:1 horizontally, scales smoothly (1.0 -> 0.89), and rounds into
 *   a floating Liquid Glass card (0dp -> 30dp) with luminous edge highlight.
 * - Reports continuous progress (0f..1f) via [onProgressChanged] so the live underlying screen
 *   glides into view right beneath it!
 * - Pulling back cancels smoothly with zero-overshoot spring back (随时可撤回).
 */
@Composable
fun InteractivePredictiveBackOverlay(
    enabled: Boolean = true,
    onProgressChanged: (Float) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val palette = MomeTheme.palette
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val edgeZonePx = with(density) { 28.dp.toPx() }

    val progressAnim = remember { Animatable(0f) }
    var swipeFromRight by remember { mutableStateOf(false) }
    var isDraggingEdge by remember { mutableStateOf(false) }

    LaunchedEffect(progressAnim.value) {
        onProgressChanged(progressAnim.value)
    }

    // Native Android 14-17 system full-screen Predictive Back (works on left AND right edge!)
    PredictiveBackHandler(enabled = enabled) { backEvents: Flow<BackEventCompat> ->
        try {
            backEvents.collect { event ->
                swipeFromRight = event.swipeEdge == BackEventCompat.EDGE_RIGHT
                progressAnim.snapTo(event.progress.coerceIn(0f, 1f))
            }
            // User released finger to commit back
            progressAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(175, easing = MotionTokens.EditorialExpoOut)
            )
            onProgressChanged(0f)
            onDismiss()
        } catch (_: CancellationException) {
            // User slid back to cancel (撤回) — silky spring snap back!
            progressAnim.animateTo(
                targetValue = 0f,
                animationSpec = MotionTokens.precisionSpring()
            )
        }
    }

    val p = progressAnim.value.coerceIn(0f, 1f)
    val cornerDp = (30f * p).dp
    val scale = 1f - (0.11f * p)
    val shape = RoundedCornerShape(cornerDp)

    val glassEdgeBrush = Brush.linearGradient(
        colors = if (palette.isDark) {
            listOf(Color(0x66FFFFFF), Color(0x3338BDF8), Color(0x22FFFFFF))
        } else {
            listOf(Color(0xEEFFFFFF), Color(0x660A66C2), Color(0xAAFFFFFF))
        }
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .then(
                // Supplemental left-edge interactive drag for Android 9-13 (and gentle inner swipe)
                if (enabled && Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    Modifier.pointerInput(enabled) {
                        detectHorizontalDragGestures(
                            onDragStart = { startOffset ->
                                isDraggingEdge = startOffset.x <= edgeZonePx
                                if (isDraggingEdge) swipeFromRight = false
                            },
                            onHorizontalDrag = { change, dragAmount ->
                                if (!isDraggingEdge) return@detectHorizontalDragGestures
                                change.consume()
                                val delta = dragAmount / (size.width.toFloat().coerceAtLeast(1f) * 0.72f)
                                scope.launch {
                                    progressAnim.snapTo((progressAnim.value + delta).coerceIn(0f, 1f))
                                }
                            },
                            onDragEnd = {
                                if (!isDraggingEdge) return@detectHorizontalDragGestures
                                isDraggingEdge = false
                                scope.launch {
                                    if (progressAnim.value >= 0.30f) {
                                        progressAnim.animateTo(1f, tween(175, easing = MotionTokens.EditorialExpoOut))
                                        onProgressChanged(0f)
                                        onDismiss()
                                    } else {
                                        progressAnim.animateTo(0f, MotionTokens.precisionSpring())
                                    }
                                }
                            },
                            onDragCancel = {
                                if (!isDraggingEdge) return@detectHorizontalDragGestures
                                isDraggingEdge = false
                                scope.launch {
                                    progressAnim.animateTo(0f, MotionTokens.precisionSpring())
                                }
                            }
                        )
                    }
                } else Modifier
            )
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                val maxShift = size.width * 0.62f
                translationX = if (swipeFromRight) -maxShift * p else maxShift * p
            }
            .then(
                if (p > 0.005f) {
                    Modifier
                        .shadow(
                            elevation = (22f * p).dp,
                            shape = shape,
                            ambientColor = Color(0x55000000),
                            spotColor = Color(0x66000000)
                        )
                        .clip(shape)
                        .border(width = 1.2.dp, brush = glassEdgeBrush, shape = shape)
                } else Modifier
            )
    ) {
        content()
    }
}
