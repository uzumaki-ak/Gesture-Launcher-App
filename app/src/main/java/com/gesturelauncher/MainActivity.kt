package com.gesturelauncher

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {

    private lateinit var storageManager: GestureStorageManager
    private lateinit var toggleButton: Button
    private lateinit var statusText: TextView
    private lateinit var gestureCountText: TextView

    companion object { private const val REQ_OVERLAY = 1001 }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        supportActionBar?.hide()

        storageManager = GestureStorageManager(this)
        toggleButton     = findViewById(R.id.toggleServiceButton)
        statusText       = findViewById(R.id.statusText)
        gestureCountText = findViewById(R.id.gestureCountText)

        toggleButton.setOnClickListener { toggleService() }
        findViewById<Button>(R.id.manageButton).setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }
    }

    override fun onResume() {
        super.onResume()
        updateUI()
    }

    private fun updateUI() {
        val on = storageManager.isServiceOn() && Settings.canDrawOverlays(this)
        toggleButton.text = if (on) "TERMINATE_SYSTEM" else "INITIALIZE_SYSTEM"
        
        statusText.text = if (on) "STATUS: ACTIVE_NODE" else "STATUS: STANDBY"
        statusText.setTextColor(ContextCompat.getColor(this, 
            if (on) R.color.status_green else R.color.status_red
        ))

        val count = storageManager.getAllGestures().size
        gestureCountText.text = String.format("%02d_UNITS", count)
    }

    private fun toggleService() {
        if (!Settings.canDrawOverlays(this)) {
            Toast.makeText(this, "OVERLAY_PERMISSION_REQUIRED", Toast.LENGTH_LONG).show()
            startActivityForResult(
                Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")),
                REQ_OVERLAY
            )
            return
        }

        val on = storageManager.isServiceOn()
        if (on) {
            stopService(Intent(this, GestureOverlayService::class.java))
            storageManager.setServiceOn(false)
        } else {
            ContextCompat.startForegroundService(this, Intent(this, GestureOverlayService::class.java))
            storageManager.setServiceOn(true)
        }
        updateUI()
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQ_OVERLAY) updateUI()
    }
}
