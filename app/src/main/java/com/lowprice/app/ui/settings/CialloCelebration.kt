package com.lowprice.app.ui.settings

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin

internal const val GREETING = "Ciallo～(∠・ω< )⌒★"
private const val STAR_AT = 1350f
private const val END = 2520f // Timeline coordinates for the individual glyphs.
private const val DURATION_MS = 1200

private fun Float.unit() = coerceIn(0f, 1f)
private fun bounce(t: Float): Float {
    if (t <= 0f) return 0f
    if (t >= 1f) return 1f
    return 1f - exp(-5.6f * t) * cos(11f * t)
}

@Composable
internal fun CialloCelebration(origin: Offset, onEnd: () -> Unit) {
    val clock = remember { Animatable(0f) }
    val opacity = remember { Animatable(1f) }
    LaunchedEffect(Unit) {
        clock.animateTo(END, tween(DURATION_MS, easing = LinearEasing))
        delay(2000)
        opacity.animateTo(0f, tween(230))
        onEnd()
    }
    val colors = MaterialTheme.colorScheme
    val gold = Color(0xFFF7BA44)
    val paint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create("sans-serif-rounded", Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
    }
    val glyphs = remember { GREETING.map { it.toString() } }
    val widths = remember {
        paint.textSize = 100f
        glyphs.map { paint.measureText(it) / 100f + 0.028f }
    }
    val sparkle = remember { Path() }
    Dialog(onDismissRequest = onEnd,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Box(Modifier.fillMaxSize().graphicsLayer { alpha = opacity.value }
            .background(colors.background.copy(alpha = 0.93f))) {
            Canvas(Modifier.fillMaxSize().semantics { contentDescription = "$GREETING 梦芙" }) {
                val time = clock.value
                val em = min(34.dp.toPx(), (size.width * 0.88f) / widths.sum())
                val baseline = center.y - em * 0.38f
                val mid = Offset(center.x, baseline)
                drawCircle(Brush.radialGradient(
                    listOf(colors.primaryContainer.copy(alpha = 0.98f), Color.Transparent),
                    center = center, radius = em * 7.6f), em * 7.6f, center)
                fun glyph(text: String, x: Float, y: Float, pixels: Float, color: Color, alpha: Float) {
                    if (pixels < 1f) return
                    paint.textSize = pixels
                    paint.color = color.toArgb()
                    paint.alpha = (255 * alpha.unit()).toInt()
                    drawContext.canvas.nativeCanvas.drawText(text, x,
                        y - (paint.ascent() + paint.descent()) / 2f, paint)
                }
                var left = mid.x - widths.sum() * em / 2
                glyphs.forEachIndexed { i, letter ->
                    val width = widths[i] * em
                    val x = left + width / 2
                    left += width
                    when (i) {
                        0 -> {
                            val t = (time / 430f).unit()
                            val arc = sin(PI.toFloat() * t)
                            glyph(letter, origin.x + (x - origin.x) * t,
                                origin.y + (baseline - origin.y) * t - arc * 2.3f * em,
                                em * (0.58f + 0.42f * t + arc * 0.88f), colors.primary, 1f)
                        }
                        glyphs.lastIndex -> {
                            val t = ((time - STAR_AT) / 530f).unit()
                            val phase = ((time - STAR_AT) / (END - STAR_AT)).unit()
                            val flash = sin(phase * 3f * PI.toFloat()).let { it * it }
                            val star = Offset(x, baseline)
                            val glowRadius = em * (1.15f + 0.7f * flash)
                            drawCircle(Brush.radialGradient(listOf(gold.copy(alpha = t * (0.22f + 0.45f * flash)),
                                Color.Transparent), star, glowRadius), glowRadius, star)
                            rotate(100f * (bounce(t) - 1), star) {
                                glyph(letter, x, baseline, em * bounce(t) * (1f + flash * 0.22f),
                                    gold, 0.75f + flash * 0.25f)
                            }
                        }
                        else -> {
                            val t = ((time - 315f - 66f * (i - 1)) / 420f).unit()
                            val spring = bounce(t)
                            glyph(letter, x, baseline + em * (1f - spring) * 0.84f,
                                em * spring, if (i < 6) colors.primary else colors.onSurface, t * 4)
                        }
                    }
                }
                val name = bounce(((time - STAR_AT - 250f) / 590f).unit())
                for ((i, letter) in listOf("梦", "芙").withIndex()) {
                    glyph(letter, center.x + (i - 0.5f) * em * 1.16f,
                        baseline + em * (2.38f - 0.56f * name), em * name * 0.88f, colors.primary, name)
                }
                // Tiny four-point stars bloom in two waves around the wordmark.
                repeat(18) { i ->
                    val t = ((time - STAR_AT - (i % 6) * 72f) / 790f).unit()
                    if (t > 0f && t < 1f) {
                        val angle = (2 * PI * i / 18).toFloat()
                        val x = center.x + cos(angle) * em * (3.9f + 1.25f * t)
                        val y = center.y + sin(angle) * em * (1.7f + 1.32f * t)
                        val radius = em * (0.11f + (i % 3) * 0.064f) * sin(t * PI.toFloat())
                        sparkle.reset()
                        sparkle.moveTo(x, y - radius)
                        sparkle.quadraticTo(x, y, x + radius * 0.75f, y)
                        sparkle.quadraticTo(x, y, x, y + radius)
                        sparkle.quadraticTo(x, y, x - radius * 0.75f, y)
                        sparkle.quadraticTo(x, y, x, y - radius)
                        drawPath(sparkle, if (i % 3 == 0) colors.primary else gold)
                    }
                }
            }
        }
    }
}
