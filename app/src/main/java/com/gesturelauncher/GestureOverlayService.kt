package com.gesturelauncher

import android.annotation.SuppressLint
import android.app.Service
import android.content.Intent
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.*
import android.widget.FrameLayout
import android.widget.TextView
import android.widget.Toast
import kotlin.math.abs

class GestureOverlayService : Service() {

    private lateinit var windowManager: WindowManager
    private lateinit var storageManager: GestureStorageManager
    private lateinit var notificationHelper: NotificationHelper
    private lateinit var vibrator: Vibrator

    // Orb (activation button)
    private var orbView: View? = null
    private var orbParams: WindowManager.LayoutParams? = null

    // Draw overlay
    private var drawOverlay: FrameLayout? = null
    private var drawingView: GestureDrawingView? = null
    private var feedbackText: TextView? = null
    private var drawParams: WindowManager.LayoutParams? = null

    private val handler = Handler(Looper.getMainLooper())
    private var isDrawMode = false

    private var orbInitialX = 0; private var orbInitialY = 0
    private var orbTouchX = 0f; private var orbTouchY = 0f
    private var orbDragging = false
    private var orbDownTime = 0L

    companion object {
        const val ACTION_STOP = "com.gesturelauncher.STOP"
        private const val RECOGNIZE_DELAY = 600L  // ms after lift finger
    }

    override fun onCreate() {
        super.onCreate()
        windowManager   = getSystemService(WINDOW_SERVICE) as WindowManager
        storageManager  = GestureStorageManager(this)
        notificationHelper = NotificationHelper(this)
        vibrator        = getSystemService(VIBRATOR_SERVICE) as Vibrator
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) { stopSelf(); return START_NOT_STICKY }
        startForeground(NotificationHelper.NOTIFICATION_ID, notificationHelper.buildNotification())
        if (orbView == null) createOrb()
        return START_STICKY
    }

    override fun onDestroy() {
        super.onDestroy()
        removeOrb()
        removeDrawOverlay()
        stopForeground(STOP_FOREGROUND_REMOVE)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    // ─── Floating Orb ─────────────────────────────────────────────────────────

    @SuppressLint("ClickableViewAccessibility")
    private fun createOrb() {
        val orb = View(this)

        // Glowing circle drawable
        val gd = GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(Color.parseColor("#CC00FFFF"), Color.parseColor("#CC0088FF"))
        ).apply {
            shape = GradientDrawable.OVAL
            setStroke(3, Color.WHITE)
            cornerRadius = 100f
        }
        orb.background = gd
        orb.elevation = 20f

        val sizePx = (48 * resources.displayMetrics.density).toInt()
        val overlayType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        else @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE

        val params = WindowManager.LayoutParams(
            sizePx, sizePx, overlayType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = resources.displayMetrics.widthPixels - sizePx - 8
            y = resources.displayMetrics.heightPixels / 2
        }

        orb.setOnTouchListener { v, event -> handleOrbTouch(v, event, params) }

        windowManager.addView(orb, params)
        orbView = orb
        orbParams = params

        // Pulse animation
        orb.animate().scaleX(0.85f).scaleY(0.85f).setDuration(800)
            .withEndAction { orb.animate().scaleX(1f).scaleY(1f).setDuration(800)
                .withEndAction { if (orbView != null) orb.animate().scaleX(0.85f).scaleY(0.85f).setDuration(800) }.start() }.start()
    }

    private fun handleOrbTouch(v: View, event: MotionEvent, params: WindowManager.LayoutParams): Boolean {
        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                orbInitialX = params.x; orbInitialY = params.y
                orbTouchX = event.rawX; orbTouchY = event.rawY
                orbDragging = false; orbDownTime = System.currentTimeMillis()
            }
            MotionEvent.ACTION_MOVE -> {
                val dx = event.rawX - orbTouchX; val dy = event.rawY - orbTouchY
                if (abs(dx) > 10 || abs(dy) > 10) {
                    orbDragging = true
                    params.x = (orbInitialX + dx).toInt()
                    params.y = (orbInitialY + dy).toInt()
                    try { windowManager.updateViewLayout(orbView, params) } catch (e: Exception) { }
                }
            }
            MotionEvent.ACTION_UP -> {
                if (!orbDragging && System.currentTimeMillis() - orbDownTime < 400) {
                    vibrate(40)
                    enterDrawMode()
                }
            }
        }
        return true
    }

    private fun removeOrb() {
        orbView?.let { try { windowManager.removeView(it) } catch (e: Exception) { } }
        orbView = null
    }

    // ─── Draw Mode ────────────────────────────────────────────────────────────

    @SuppressLint("ClickableViewAccessibility")
    private fun enterDrawMode() {
        if (isDrawMode) return
        isDrawMode = true

        val overlayType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        else @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE

        val metrics = resources.displayMetrics

        // Container
        val container = FrameLayout(this)
        container.setBackgroundColor(Color.argb(100, 0, 0, 0))

        // Drawing canvas
        val dv = GestureDrawingView(this).apply {
            trailStyle = storageManager.getTrailStyle()
            onDrawingStarted = { /* hide hint */ feedbackText?.visibility = View.INVISIBLE }
            onDrawingComplete = { pts ->
                handler.removeCallbacksAndMessages(null)
                handler.postDelayed({ recognizeGesture(pts) }, RECOGNIZE_DELAY)
            }
        }

        // Feedback text
        val tv = TextView(this).apply {
            text = "Draw your gesture"
            textSize = 18f
            setTextColor(Color.WHITE)
            setShadowLayer(8f, 0f, 0f, Color.BLACK)
            gravity = Gravity.CENTER
        }
        val tvParams = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.WRAP_CONTENT
        ).apply { gravity = Gravity.CENTER; topMargin = (metrics.heightPixels * 0.1f).toInt() }
        container.addView(dv, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        container.addView(tv, tvParams)

        // Cancel on double tap background
        dv.setOnLongClickListener { exitDrawMode(); true }

        val params = WindowManager.LayoutParams(
            metrics.widthPixels, metrics.heightPixels, overlayType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.TOP or Gravity.START; x = 0; y = 0 }

        windowManager.addView(container, params)
        drawOverlay = container
        drawingView = dv
        feedbackText = tv
        drawParams = params

        // Hide orb while drawing
        orbView?.visibility = View.INVISIBLE
    }

    private fun recognizeGesture(points: List<android.graphics.PointF>) {
        val templates = storageManager.getTemplatesForRecognizer()
        val result = DollarRecognizer.recognize(points, templates)

        if (result != null) {
            val (id, score) = result
            val gesture = storageManager.getAllGestures().find { it.id == id }
            if (gesture != null) {
                showFeedback("Launching ${gesture.appName}", success = true)
                vibrate(80)
                handler.postDelayed({
                    launchApp(gesture.appPackage)
                    exitDrawMode()
                }, 500)
                return
            }
        }

        showFeedback("Not recognized", success = false)
        vibrate(120)
        handler.postDelayed({ exitDrawMode() }, 900)
    }

    private fun showFeedback(msg: String, success: Boolean) {
        feedbackText?.apply {
            text = msg
            setTextColor(if (success) Color.parseColor("#00FF88") else Color.parseColor("#FF4444"))
            visibility = View.VISIBLE
            animate().alpha(1f).setDuration(200).start()
        }
    }

    private fun exitDrawMode() {
        isDrawMode = false
        removeDrawOverlay()
        orbView?.visibility = View.VISIBLE
    }

    private fun removeDrawOverlay() {
        drawOverlay?.let { try { windowManager.removeView(it) } catch (e: Exception) { } }
        drawOverlay = null; drawingView = null; feedbackText = null
    }

    private fun launchApp(packageName: String) {
        try {
            val intent = packageManager.getLaunchIntentForPackage(packageName)
                ?: return
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(this, "Could not launch app", Toast.LENGTH_SHORT).show()
        }
    }

    private fun vibrate(ms: Long) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION") vibrator.vibrate(ms)
            }
        } catch (e: Exception) { }
    }
}
