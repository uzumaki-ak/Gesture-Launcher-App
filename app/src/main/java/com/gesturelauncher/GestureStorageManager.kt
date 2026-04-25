package com.gesturelauncher

import android.content.Context
import android.content.SharedPreferences
import android.graphics.PointF
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

class GestureStorageManager(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("GestureLauncherPrefs", Context.MODE_PRIVATE)
    private val gson = Gson()

    companion object {
        private const val KEY_GESTURES   = "gesture_mappings"
        private const val KEY_TRAIL_STYLE = "global_trail_style"
        private const val KEY_SENSITIVITY = "recognition_sensitivity"
        private const val KEY_SERVICE_ON  = "service_on"
    }

    // ─── Gestures ──────────────────────────────────────────────────────────────

    fun saveGesture(mapping: GestureMapping) {
        val list = getAllGestures().toMutableList()
        list.removeAll { it.id == mapping.id }
        list.add(mapping)
        saveAll(list)
    }

    fun deleteGesture(id: String) {
        val list = getAllGestures().toMutableList()
        list.removeAll { it.id == id }
        saveAll(list)
    }

    fun getAllGestures(): List<GestureMapping> {
        val json = prefs.getString(KEY_GESTURES, null) ?: return emptyList()
        return try {
            val type = object : TypeToken<List<GestureMapping>>() {}.type
            gson.fromJson(json, type) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun getTemplatesForRecognizer(): List<Pair<String, List<PointF>>> {
        return getAllGestures().map { mapping ->
            Pair(mapping.id, mapping.normalizedPoints.map { it.toPointF() })
        }
    }

    private fun saveAll(list: List<GestureMapping>) {
        prefs.edit().putString(KEY_GESTURES, gson.toJson(list)).apply()
    }

    // ─── Settings ──────────────────────────────────────────────────────────────

    fun getTrailStyle(): TrailStyle {
        val name = prefs.getString(KEY_TRAIL_STYLE, TrailStyle.NEON_CYAN.name)
        return try { TrailStyle.valueOf(name!!) } catch (e: Exception) { TrailStyle.NEON_CYAN }
    }

    fun setTrailStyle(style: TrailStyle) {
        prefs.edit().putString(KEY_TRAIL_STYLE, style.name).apply()
    }

    fun getSensitivity(): Float {
        return prefs.getFloat(KEY_SENSITIVITY, 0.70f)
    }

    fun setSensitivity(value: Float) {
        prefs.edit().putFloat(KEY_SENSITIVITY, value).apply()
    }

    fun isServiceOn(): Boolean = prefs.getBoolean(KEY_SERVICE_ON, false)

    fun setServiceOn(on: Boolean) {
        prefs.edit().putBoolean(KEY_SERVICE_ON, on).apply()
    }
}
