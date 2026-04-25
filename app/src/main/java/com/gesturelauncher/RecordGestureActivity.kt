package com.gesturelauncher

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.PointF
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class RecordGestureActivity : AppCompatActivity() {

    companion object {
        const val REQ_PICK_APP = 101
    }

    private lateinit var drawingView: GestureDrawingView
    private lateinit var hintText: TextView
    private lateinit var btnClear: Button
    private lateinit var btnConfirm: Button
    private lateinit var statusText: TextView

    private var drawnPoints = listOf<PointF>()
    private var chosenPackage = ""
    private var chosenAppName = ""
    private lateinit var storageManager: GestureStorageManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_record_gesture)
        supportActionBar?.hide()

        storageManager = GestureStorageManager(this)

        drawingView = findViewById(R.id.recordDrawingView)
        hintText    = findViewById(R.id.hintText)
        btnClear    = findViewById(R.id.btnClear)
        btnConfirm  = findViewById(R.id.btnConfirm)
        statusText  = findViewById(R.id.statusText)

        // Apply current trail style for preview
        drawingView.trailStyle = storageManager.getTrailStyle()

        drawingView.onDrawingStarted = {
            hintText.visibility = View.INVISIBLE
        }

        drawingView.onDrawingComplete = { pts ->
            drawnPoints = pts
            btnConfirm.visibility = View.VISIBLE
            if (chosenPackage.isNotEmpty()) {
                statusText.text = "ENTITY: $chosenAppName\nSTATUS: BUFFER_READY"
            } else {
                statusText.text = "INPUT_CAPTURED\nPROCEED_TO_APPLICATION_SELECTION"
            }
        }

        btnClear.setOnClickListener {
            drawingView.clearPoints()
            drawnPoints = emptyList()
            btnConfirm.visibility = View.GONE
            hintText.visibility = View.VISIBLE
            statusText.text = ""
        }

        btnConfirm.setOnClickListener {
            if (drawnPoints.isEmpty()) return@setOnClickListener
            if (chosenPackage.isEmpty()) {
                // Pick app first
                startActivityForResult(Intent(this, AppPickerActivity::class.java), REQ_PICK_APP)
            } else {
                saveAndFinish()
            }
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQ_PICK_APP && resultCode == Activity.RESULT_OK && data != null) {
            chosenPackage = data.getStringExtra(AppPickerActivity.RESULT_PACKAGE) ?: ""
            chosenAppName = data.getStringExtra(AppPickerActivity.RESULT_APP_NAME) ?: ""
            statusText.text = "ENTITY: $chosenAppName\nSTATUS: READY_FOR_COMMIT"
            if (drawnPoints.isNotEmpty()) {
                btnConfirm.text = "COMMIT_ACTION"
            }
        }
    }

    private fun saveAndFinish() {
        if (drawnPoints.size < 5 || chosenPackage.isEmpty()) return

        val normalized = DollarRecognizer.normalize(drawnPoints)
        val mapping = GestureMapping(
            name = chosenAppName,
            appPackage = chosenPackage,
            appName = chosenAppName,
            rawPoints = drawnPoints.map { it.toSPoint() },
            normalizedPoints = normalized.map { it.toSPoint() },
            trailStyleName = storageManager.getTrailStyle().name
        )
        storageManager.saveGesture(mapping)

        statusText.text = "DATA_COMMITTED"
        statusText.setTextColor(Color.parseColor("#F2F2F2"))
        drawingView.postDelayed({ finish() }, 600)
    }
}
