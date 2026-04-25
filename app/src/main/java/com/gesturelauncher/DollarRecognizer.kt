package com.gesturelauncher

import android.graphics.PointF
import android.graphics.RectF
import kotlin.math.*

/**
 * $1 Unistroke Recognizer
 * Compares a drawn gesture against stored templates and returns the best match.
 * Score range: 0.0 (no match) – 1.0 (perfect match).
 * Threshold for a valid match: >= 0.70
 */
object DollarRecognizer {

    private const val N = 64                // resample count
    private const val SQUARE = 250f         // reference square size
    private const val ANGLE_RANGE = 45.0    // degrees search range
    private const val ANGLE_STEP  = 2.0     // degrees step
    private val PHI = 0.5 * (-1.0 + sqrt(5.0))
    private val HALF_DIAG = 0.5 * sqrt(2.0 * SQUARE * SQUARE)

    const val MATCH_THRESHOLD = 0.70

    // ─── Public API ────────────────────────────────────────────────────────────

    /** Normalize raw touch points into a template */
    fun normalize(points: List<PointF>): List<PointF> {
        if (points.size < 2) return points
        var pts = resample(points, N)
        val angle = indicativeAngle(pts)
        pts = rotateBy(pts, -angle)
        pts = scaleTo(pts, SQUARE)
        pts = translateTo(pts, PointF(0f, 0f))
        return pts
    }

    /** Recognize a gesture against templates. Returns (id, score) or null. */
    fun recognize(
        rawPoints: List<PointF>,
        templates: List<Pair<String, List<PointF>>>   // id -> normalized points
    ): Pair<String, Double>? {
        if (templates.isEmpty() || rawPoints.size < 2) return null

        val candidate = normalize(rawPoints)
        var bestScore = Double.MAX_VALUE
        var bestId    = ""

        for ((id, tplPoints) in templates) {
            val d = distanceAtBestAngle(
                candidate, tplPoints,
                Math.toRadians(-ANGLE_RANGE),
                Math.toRadians(ANGLE_RANGE),
                Math.toRadians(ANGLE_STEP)
            )
            if (d < bestScore) {
                bestScore = d
                bestId    = id
            }
        }

        val score = 1.0 - bestScore / HALF_DIAG
        return if (score >= MATCH_THRESHOLD) Pair(bestId, score) else null
    }

    // ─── Core Algorithm ────────────────────────────────────────────────────────

    private fun resample(points: List<PointF>, n: Int): List<PointF> {
        val total = pathLength(points)
        if (total == 0f) return List(n) { PointF(points[0].x, points[0].y) }

        val interval = total / (n - 1)
        val result   = mutableListOf(PointF(points[0].x, points[0].y))
        var D        = 0f
        var segStart = points[0]
        var idx      = 1

        while (idx < points.size && result.size < n) {
            val segEnd = points[idx]
            val segLen = dist(segStart, segEnd)

            if (D + segLen >= interval) {
                val t = (interval - D) / segLen
                val q = PointF(
                    segStart.x + t * (segEnd.x - segStart.x),
                    segStart.y + t * (segEnd.y - segStart.y)
                )
                result.add(q)
                segStart = q     // new point becomes next segment start
                D        = 0f   // reset accumulator — DON'T advance idx
            } else {
                D       += segLen
                segStart = segEnd
                idx++
            }
        }

        while (result.size < n) result.add(PointF(points.last().x, points.last().y))
        return result.take(n)
    }

    private fun indicativeAngle(pts: List<PointF>): Double {
        val c = centroid(pts)
        return atan2((pts[0].y - c.y).toDouble(), (pts[0].x - c.x).toDouble())
    }

    private fun rotateBy(pts: List<PointF>, radians: Double): List<PointF> {
        val c   = centroid(pts)
        val cos = cos(radians).toFloat()
        val sin = sin(radians).toFloat()
        return pts.map { p ->
            PointF(
                (p.x - c.x) * cos - (p.y - c.y) * sin + c.x,
                (p.x - c.x) * sin + (p.y - c.y) * cos + c.y
            )
        }
    }

    private fun scaleTo(pts: List<PointF>, size: Float): List<PointF> {
        val box  = boundingBox(pts)
        val scaleX = if (box.width()  > 0) size / box.width()  else 1f
        val scaleY = if (box.height() > 0) size / box.height() else 1f
        return pts.map { p -> PointF(p.x * scaleX, p.y * scaleY) }
    }

    private fun translateTo(pts: List<PointF>, target: PointF): List<PointF> {
        val c = centroid(pts)
        return pts.map { p -> PointF(p.x + target.x - c.x, p.y + target.y - c.y) }
    }

    private fun distanceAtBestAngle(
        pts: List<PointF>, tpl: List<PointF>,
        a: Double, b: Double, threshold: Double
    ): Double {
        var a = a; var b = b
        var x1 = PHI * a + (1.0 - PHI) * b;  var f1 = pathDistance(rotateBy(pts, x1), tpl)
        var x2 = (1.0 - PHI) * a + PHI * b;  var f2 = pathDistance(rotateBy(pts, x2), tpl)
        while (abs(b - a) > threshold) {
            if (f1 < f2) { b = x2; x2 = x1; f2 = f1; x1 = PHI * a + (1.0 - PHI) * b; f1 = pathDistance(rotateBy(pts, x1), tpl) }
            else         { a = x1; x1 = x2; f1 = f2; x2 = (1.0 - PHI) * a + PHI * b; f2 = pathDistance(rotateBy(pts, x2), tpl) }
        }
        return minOf(f1, f2)
    }

    private fun pathDistance(a: List<PointF>, b: List<PointF>): Double {
        var d = 0.0
        val n = minOf(a.size, b.size)
        for (i in 0 until n) d += dist(a[i], b[i])
        return d / n
    }

    private fun pathLength(pts: List<PointF>): Float {
        var d = 0f
        for (i in 1 until pts.size) d += dist(pts[i - 1], pts[i])
        return d
    }

    private fun dist(a: PointF, b: PointF): Float {
        val dx = b.x - a.x; val dy = b.y - a.y
        return sqrt(dx * dx + dy * dy)
    }

    private fun centroid(pts: List<PointF>): PointF {
        var x = 0f; var y = 0f
        pts.forEach { x += it.x; y += it.y }
        return PointF(x / pts.size, y / pts.size)
    }

    private fun boundingBox(pts: List<PointF>): RectF {
        var minX = Float.MAX_VALUE; var maxX = -Float.MAX_VALUE
        var minY = Float.MAX_VALUE; var maxY = -Float.MAX_VALUE
        pts.forEach { minX = minOf(minX, it.x); maxX = maxOf(maxX, it.x); minY = minOf(minY, it.y); maxY = maxOf(maxY, it.y) }
        return RectF(minX, minY, maxX, maxY)
    }
}
