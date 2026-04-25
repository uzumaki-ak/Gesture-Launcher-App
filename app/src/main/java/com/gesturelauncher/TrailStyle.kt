package com.gesturelauncher

import android.graphics.Color

enum class TrailStyle(
    val displayName: String,
    val primaryColor: Int,
    val secondaryColor: Int,
    val glowRadius: Float,
    val coreWidth: Float,
    val type: StyleType
) {
    NEON_CYAN    ("Neon Cyan",    Color.parseColor("#00FFFF"), Color.parseColor("#0088FF"), 22f, 5f, StyleType.GLOW),
    NEON_PINK    ("Neon Pink",    Color.parseColor("#FF00FF"), Color.parseColor("#FF0088"), 22f, 5f, StyleType.GLOW),
    NEON_GREEN   ("Neon Green",   Color.parseColor("#00FF88"), Color.parseColor("#00FF00"), 22f, 5f, StyleType.GLOW),
    LASER_RED    ("Laser Red",    Color.parseColor("#FF2200"), Color.parseColor("#FF6600"), 18f, 3f, StyleType.GLOW),
    ICE          ("Ice Blue",     Color.parseColor("#88DDFF"), Color.parseColor("#FFFFFF"), 20f, 5f, StyleType.GLOW),
    GOLD         ("Gold",         Color.parseColor("#FFD700"), Color.parseColor("#FFA500"), 18f, 5f, StyleType.GLOW),
    MATRIX       ("Matrix",       Color.parseColor("#00FF00"), Color.parseColor("#003300"), 15f, 4f, StyleType.GLOW),
    FIRE         ("Fire",         Color.parseColor("#FF4400"), Color.parseColor("#FFAA00"), 20f, 6f, StyleType.FIRE),
    RAINBOW      ("Rainbow",      Color.RED,                  Color.BLUE,                 18f, 5f, StyleType.RAINBOW),
    GLITTER      ("Glitter",      Color.parseColor("#FFFFFF"), Color.parseColor("#FFAAFF"), 10f, 4f, StyleType.GLITTER),
    GHOST        ("Ghost",        Color.parseColor("#CCFFFFFF"), Color.parseColor("#88AAAAAA"), 12f, 6f, StyleType.GHOST),
    CHALK        ("Chalk",        Color.parseColor("#FFFFFF"), Color.parseColor("#CCCCCC"), 8f,  7f, StyleType.CHALK),
    PLAIN        ("Plain White",  Color.WHITE,                Color.WHITE,                0f,  4f, StyleType.PLAIN);

    enum class StyleType { GLOW, FIRE, RAINBOW, GLITTER, GHOST, CHALK, PLAIN }
}
