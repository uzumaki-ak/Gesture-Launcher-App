package com.gesturelauncher

import android.graphics.PointF

data class GestureMapping(
    val id: String = java.util.UUID.randomUUID().toString(),
    val name: String,
    val appPackage: String,
    val appName: String,
    val rawPoints: List<SPoint>,          // original drawn points (for thumbnail preview)
    val normalizedPoints: List<SPoint>,   // processed by $1 recognizer
    val trailStyleName: String = TrailStyle.NEON_CYAN.name
)

/** Serializable PointF (Gson-friendly) */
data class SPoint(val x: Float, val y: Float) {
    fun toPointF() = PointF(x, y)
}

fun PointF.toSPoint() = SPoint(x, y)
