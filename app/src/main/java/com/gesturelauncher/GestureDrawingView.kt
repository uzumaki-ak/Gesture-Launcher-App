package com.gesturelauncher

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import kotlin.math.*
import kotlin.random.Random

/**
 * Full-screen drawing canvas.
 * Captures touch input, renders animated trail in selected style,
 * reports drawn points via callback.
 */
class GestureDrawingView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    var trailStyle: TrailStyle = TrailStyle.NEON_CYAN
    var onDrawingComplete: ((List<PointF>) -> Unit)? = null
    var onDrawingStarted: (() -> Unit)? = null

    private val points = mutableListOf<PointF>()
    private val glowPaint  = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
    private val corePaint  = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
    private val tipPaint   = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val extraPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }

    private val random = Random(System.currentTimeMillis())
    private var frameCount = 0

    fun clearPoints() {
        points.clear()
        invalidate()
    }

    fun getPoints(): List<PointF> = points.toList()

    fun setPoints(pts: List<PointF>) {
        points.clear()
        points.addAll(pts)
        invalidate()
    }

    // ─── Touch ────────────────────────────────────────────────────────────────

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (!isEnabled) return false
        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                points.clear()
                points.add(PointF(event.x, event.y))
                onDrawingStarted?.invoke()
            }
            MotionEvent.ACTION_MOVE -> {
                // Add historical points for smooth trail
                for (i in 0 until event.historySize) {
                    points.add(PointF(event.getHistoricalX(i), event.getHistoricalY(i)))
                }
                points.add(PointF(event.x, event.y))
            }
            MotionEvent.ACTION_UP -> {
                points.add(PointF(event.x, event.y))
                if (points.size >= 5) {
                    onDrawingComplete?.invoke(points.toList())
                }
            }
        }
        frameCount++
        invalidate()
        return true
    }

    // ─── Draw ─────────────────────────────────────────────────────────────────

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (points.size < 2) return

        when (trailStyle.type) {
            TrailStyle.StyleType.GLOW    -> drawGlowTrail(canvas)
            TrailStyle.StyleType.FIRE    -> drawFireTrail(canvas)
            TrailStyle.StyleType.RAINBOW -> drawRainbowTrail(canvas)
            TrailStyle.StyleType.GLITTER -> drawGlitterTrail(canvas)
            TrailStyle.StyleType.GHOST   -> drawGhostTrail(canvas)
            TrailStyle.StyleType.CHALK   -> drawChalkTrail(canvas)
            TrailStyle.StyleType.PLAIN   -> drawPlainTrail(canvas)
        }

        // Glowing tip dot
        if (isEnabled) drawTip(canvas)
    }

    // ─── Style Renderers ──────────────────────────────────────────────────────

    private fun drawGlowTrail(canvas: Canvas) {
        val total = points.size
        for (i in 1 until total) {
            val t = i.toFloat() / total
            val alpha = (t * 255).toInt().coerceIn(20, 255)
            val p1 = points[i - 1]; val p2 = points[i]

            // Outer glow
            glowPaint.apply {
                color = trailStyle.primaryColor
                this.alpha = (alpha * 0.45).toInt()
                strokeWidth = (trailStyle.glowRadius * 2 * t) + 4f
                maskFilter = BlurMaskFilter(trailStyle.glowRadius, BlurMaskFilter.Blur.NORMAL)
            }
            canvas.drawLine(p1.x, p1.y, p2.x, p2.y, glowPaint)

            // Core
            corePaint.apply {
                color = trailStyle.primaryColor
                this.alpha = alpha
                strokeWidth = trailStyle.coreWidth * (0.5f + t * 0.5f)
                maskFilter = null
            }
            canvas.drawLine(p1.x, p1.y, p2.x, p2.y, corePaint)

            // White center at tip portion
            if (t > 0.6f) {
                corePaint.apply {
                    color = Color.WHITE
                    this.alpha = ((t - 0.6f) / 0.4f * 200).toInt()
                    strokeWidth = 2f
                }
                canvas.drawLine(p1.x, p1.y, p2.x, p2.y, corePaint)
            }
        }
    }

    private fun drawFireTrail(canvas: Canvas) {
        val total = points.size
        for (i in 1 until total) {
            val t = i.toFloat() / total
            val alpha = (t * 255).toInt().coerceIn(30, 255)
            val p1 = points[i - 1]; val p2 = points[i]

            // Color: old = red/brown, new = yellow/white
            val r = 255
            val g = (t * 200).toInt().coerceIn(0, 255)
            val b = if (t > 0.8f) ((t - 0.8f) / 0.2f * 180).toInt() else 0
            val fireColor = Color.argb(alpha, r, g, b)

            glowPaint.apply {
                color = fireColor
                this.alpha = (alpha * 0.4).toInt()
                strokeWidth = (18f * (1f - t)) + 4f
                maskFilter = BlurMaskFilter(14f * t + 4f, BlurMaskFilter.Blur.NORMAL)
            }
            canvas.drawLine(p1.x, p1.y, p2.x, p2.y, glowPaint)

            corePaint.apply {
                color = fireColor
                this.alpha = alpha
                strokeWidth = (8f * (1f - t)) + 3f
                maskFilter = null
            }
            canvas.drawLine(p1.x, p1.y, p2.x, p2.y, corePaint)
        }
    }

    private fun drawRainbowTrail(canvas: Canvas) {
        val total = points.size
        for (i in 1 until total) {
            val t = i.toFloat() / total
            val hue = t * 360f
            val alpha = (t * 255).toInt().coerceIn(30, 255)
            val color = Color.HSVToColor(alpha, floatArrayOf(hue, 1f, 1f))
            val p1 = points[i - 1]; val p2 = points[i]

            glowPaint.apply {
                this.color = color
                this.alpha = (alpha * 0.4).toInt()
                strokeWidth = 20f * t + 4f
                maskFilter = BlurMaskFilter(16f, BlurMaskFilter.Blur.NORMAL)
            }
            canvas.drawLine(p1.x, p1.y, p2.x, p2.y, glowPaint)

            corePaint.apply {
                this.color = color
                this.alpha = alpha
                strokeWidth = 5f
                maskFilter = null
            }
            canvas.drawLine(p1.x, p1.y, p2.x, p2.y, corePaint)
        }
    }

    private fun drawGlitterTrail(canvas: Canvas) {
        drawPlainTrail(canvas)  // base white trail

        // Sparkle dots scattered around path
        val step = maxOf(1, points.size / 60)
        for (i in 0 until points.size step step) {
            val t = i.toFloat() / points.size
            if (t < 0.1f) continue
            val p = points[i]
            repeat(3) {
                val ox = random.nextFloat() * 30f - 15f
                val oy = random.nextFloat() * 30f - 15f
                val size = random.nextFloat() * 5f + 1f
                val sparkAlpha = (t * 220).toInt()
                val hue = random.nextFloat() * 60f + 280f // pink-purple sparkles
                extraPaint.color = Color.HSVToColor(sparkAlpha, floatArrayOf(hue, 0.5f, 1f))
                canvas.drawCircle(p.x + ox, p.y + oy, size, extraPaint)
            }
        }
    }

    private fun drawGhostTrail(canvas: Canvas) {
        val total = points.size
        for (i in 1 until total) {
            val t = i.toFloat() / total
            val alpha = (t * 160).toInt().coerceIn(10, 160)
            val p1 = points[i - 1]; val p2 = points[i]

            glowPaint.apply {
                color = Color.WHITE
                this.alpha = (alpha * 0.3).toInt()
                strokeWidth = 20f
                maskFilter = BlurMaskFilter(18f, BlurMaskFilter.Blur.NORMAL)
            }
            canvas.drawLine(p1.x, p1.y, p2.x, p2.y, glowPaint)

            corePaint.apply {
                color = Color.WHITE
                this.alpha = alpha
                strokeWidth = 5f
                maskFilter = null
            }
            canvas.drawLine(p1.x, p1.y, p2.x, p2.y, corePaint)
        }
    }

    private fun drawChalkTrail(canvas: Canvas) {
        val total = points.size
        val step = maxOf(1, total / 200)
        for (i in step until total step step) {
            val t = i.toFloat() / total
            val p1 = points[i - step]; val p2 = points[i]

            // Rough chalk texture — multiple slightly offset strokes
            repeat(3) {
                val ox = (random.nextFloat() - 0.5f) * 6f
                val oy = (random.nextFloat() - 0.5f) * 6f
                val a = (t * 180 * random.nextFloat()).toInt().coerceIn(60, 200)
                corePaint.apply {
                    color = Color.WHITE
                    alpha = a
                    strokeWidth = 3f + random.nextFloat() * 4f
                    maskFilter = null
                }
                canvas.drawLine(p1.x + ox, p1.y + oy, p2.x + ox, p2.y + oy, corePaint)
            }
        }
    }

    private fun drawPlainTrail(canvas: Canvas) {
        val total = points.size
        for (i in 1 until total) {
            val t = i.toFloat() / total
            val alpha = (t * 255).toInt().coerceIn(30, 255)
            val p1 = points[i - 1]; val p2 = points[i]
            corePaint.apply {
                color = Color.WHITE
                this.alpha = alpha
                strokeWidth = 4f
                maskFilter = null
            }
            canvas.drawLine(p1.x, p1.y, p2.x, p2.y, corePaint)
        }
    }

    private fun drawTip(canvas: Canvas) {
        if (points.isEmpty()) return
        val tip = points.last()
        tipPaint.apply {
            color = Color.WHITE
            alpha = 255
            maskFilter = BlurMaskFilter(20f, BlurMaskFilter.Blur.NORMAL)
        }
        canvas.drawCircle(tip.x, tip.y, 10f, tipPaint)
        tipPaint.apply {
            color = trailStyle.primaryColor
            maskFilter = null
        }
        canvas.drawCircle(tip.x, tip.y, 5f, tipPaint)
    }
}
