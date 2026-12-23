package com.lowprice.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import android.graphics.Typeface
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

internal const val CART_LAUNCH_MS = 1000L
private const val HIT = 0.56f
private const val INK = 0xFF694729.toInt()
private const val GOLD = 0xFFBD793B.toInt()
private fun Float.unit() = coerceIn(0f, 1f)

internal fun cartPosition(t: Float, impact: Float): Float {
    val run = ((t - 0.14f) / (HIT - 0.14f)).unit()
    val after = ((t - HIT) / (1f - HIT)).unit()
    val windup = (t / 0.14f).unit()
    return 37f - 4f * windup + (impact - 33f) * run * run +
        (111f - impact) * (1f - (1f - after) * (1f - after) * (1f - after))
}

/** Shared artwork keeps the widget and the first frame of its transition aligned. */
internal class CartArtwork(count: Int) {
    companion object {
        const val W = 144f
        const val H = 62f
    }

    private val brush = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val background = LinearGradient(0f, 0f, W, H, 0xFFFFF7EB.toInt(), 0xFFFFEDD6.toInt(), Shader.TileMode.CLAMP)
    private val number = count.toString()
    private val type = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = INK
        typeface = Typeface.create("sans-serif", Typeface.BOLD)
        textSize = 28f
        textSize *= min(1f, 54f / measureText(number))
    }
    private val left = 108f - type.measureText(number) / 2f
    private val baseline = 30.5f - (type.ascent() + type.descent()) / 2f
    private val basket = Path().apply {
        moveTo(17f,20f); lineTo(44f,20f); lineTo(39f,32f); lineTo(21f,32f); close()
    }
    private val frame = Path().apply {
        moveTo(11f,14f); lineTo(16f,14f); lineTo(21f,32f); lineTo(39f,32f)
        lineTo(44f,20f); lineTo(18f,20f)
        moveTo(22f,32f); lineTo(20f,35f); quadTo(19f,38f,23f,38f); lineTo(40f,38f)
    }
    private val star = Path().apply {
        moveTo(33f,6f); quadTo(34f,12f,40f,13f); quadTo(34f,14f,33f,19f)
        quadTo(32f,14f,26f,13f); quadTo(32f,12f,33f,6f)
    }

    fun snapshot(time: Float = 0f, scale: Int = 4): Bitmap {
        val image = Bitmap.createBitmap(W.toInt() * scale, H.toInt() * scale, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(image)
        canvas.scale(scale.toFloat(), scale.toFloat())
        draw(canvas, time)
        return image
    }

    private fun draw(c: Canvas, t: Float) {
        val x = cartPosition(t, left - 15f)
        val impact = ((t - HIT) / (1f - HIT)).unit()
        brush.style = Paint.Style.FILL
        brush.color = Color.WHITE
        brush.shader = background
        c.drawRoundRect(0f, 0f, W, H, 20f, 20f, brush)
        brush.shader = null
        brush.color = 0xFFE4CEB8.toInt()
        brush.alpha = (255 * (1f - (t / 0.24f).unit())).toInt()
        brush.strokeWidth = 1f
        c.drawLine(72f, 17f, 72f, 45f, brush)

        if (t < HIT) c.drawText(number, left, baseline, type)
        else shatter(c, impact)

        val speed = ((t - 0.14f) / 0.4f).unit() * (1f - (impact * 1.6f).unit())
        if (speed > 0) {
            for (i in 0..3) {
                val y = 23f + 5.6f * i
                val end = x - 10f
                val streak = (24f + 9f * sin(41f * t + 3.6f * i) + i * 3f) * speed
                brush.color = if (i % 2 == 0) GOLD else 0xFFEBAC56.toInt()
                brush.strokeWidth = 2.1f
                for (k in 0..11) {
                    brush.alpha = (200 * speed * (12 - k) / 12).toInt()
                    c.drawLine(end - k * streak / 12, y, end - (k + 1) * streak / 12, y, brush)
                }
            }
        }
        c.save()
        c.translate(x, 31f)
        c.rotate(-6f * speed + 10f * sin(impact * 2f * PI.toFloat()) * (1f - impact))
        c.translate(-28f, -28f)
        brush.color = 0xFFEBC6A2.toInt()
        c.drawPath(basket, brush)
        brush.style = Paint.Style.STROKE
        brush.color = INK
        brush.strokeWidth = 3.2f
        c.drawPath(frame, brush)
        brush.style = Paint.Style.FILL
        c.drawCircle(23f, 42.6f, 2.6f, brush)
        c.drawCircle(37f, 42.6f, 2.6f, brush)
        brush.color = GOLD
        c.drawPath(star, brush)
        c.restore()
    }

    private data class Shard(val shape: Path, val x: Float, val y: Float,
                             val vx: Float, val vy: Float, val spin: Float)

    // Cut the actual glyph outlines along alternating diagonals, including multi-digit counts.
    private val fragments by lazy {
        val random = Random(73)
        val digits = Path()
        type.getTextPath(number, 0, number.length, left, baseline, digits)
        buildList {
            for (i in 0..9) for (j in 0..4) for (side in 0..1) {
                val x = 81f + i * 6f
                val y = 16f + j * 6f
                val flip = (i + j) % 2 == 0
                val triangle = Path().apply {
                    moveTo(x, if (flip) y else y + 6)
                    lineTo(x + 6, if (flip) y + 6 else y)
                    lineTo(x + side * 6, if (flip == (side == 0)) y + 6 else y)
                    close()
                    op(digits, Path.Op.INTERSECT)
                }
                if (!triangle.isEmpty) add(Shard(triangle, x + 3, y + 3,
                    8 + random.nextFloat() * 42, (y - 30) * 2.2f - 28 + random.nextFloat() * 30,
                    random.nextFloat() * 480 - 240))
            }
        }
    }

    private fun shatter(c: Canvas, t: Float) {
        val flight = t * (2f - t)
        for (part in fragments) {
            c.save()
            c.translate(part.vx * flight, part.vy * flight + 24f * t * t)
            c.rotate(part.spin * flight, part.x, part.y)
            brush.color = INK
            brush.alpha = (255 * (1f - t * t)).toInt()
            c.drawPath(part.shape, brush)
            c.restore()
        }
        repeat(12) { i ->
            val angle = i * PI.toFloat() / 6
            c.save()
            c.rotate(angle * 57.29578f, left, 31f)
            brush.color = if (i % 2 == 0) GOLD else Color.WHITE
            brush.strokeWidth = 1.9f
            brush.alpha = (255 * (1 - t)).toInt()
            val distance = (16 + 5 * (i % 3)) * flight
            c.drawLine(left + distance, 31f, left + distance + 8 * (1 - t), 31f, brush)
            c.restore()
        }
    }
}
