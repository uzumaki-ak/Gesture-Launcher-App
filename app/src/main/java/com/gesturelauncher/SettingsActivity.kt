package com.gesturelauncher

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class SettingsActivity : AppCompatActivity() {

    private lateinit var storageManager: GestureStorageManager
    private lateinit var adapter: GestureAdapter
    private lateinit var recycler: RecyclerView
    private lateinit var emptyText: TextView
    private lateinit var styleSpinner: Spinner
    private lateinit var addButton: com.google.android.material.floatingactionbutton.FloatingActionButton

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)

        storageManager = GestureStorageManager(this)

        recycler    = findViewById(R.id.gestureRecycler)
        emptyText   = findViewById(R.id.emptyText)
        styleSpinner = findViewById(R.id.trailStyleSpinner)
        addButton   = findViewById(R.id.addGestureButton)

        setupStyleSpinner()
        setupRecycler()
        loadGestures()

        addButton.setOnClickListener {
            startActivity(Intent(this, RecordGestureActivity::class.java))
        }
    }

    override fun onResume() {
        super.onResume()
        loadGestures()
    }

    private fun setupStyleSpinner() {
        val styles = TrailStyle.values()
        val names  = styles.map { it.displayName }
        val spinnerAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, names)
        spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        styleSpinner.adapter = spinnerAdapter

        // Select saved style
        val saved = storageManager.getTrailStyle()
        styleSpinner.setSelection(styles.indexOf(saved).coerceAtLeast(0))

        styleSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                storageManager.setTrailStyle(styles[position])
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
    }

    private fun setupRecycler() {
        adapter = GestureAdapter { gesture ->
            AlertDialog.Builder(this)
                .setTitle("Delete Gesture")
                .setMessage("Remove gesture for ${gesture.appName}?")
                .setPositiveButton("Delete") { _, _ ->
                    storageManager.deleteGesture(gesture.id)
                    loadGestures()
                }
                .setNegativeButton("Cancel", null)
                .show()
        }
        recycler.layoutManager = LinearLayoutManager(this)
        recycler.adapter = adapter
    }

    private fun loadGestures() {
        val list = storageManager.getAllGestures()
        adapter.setGestures(list)
        emptyText.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
        recycler.visibility  = if (list.isEmpty()) View.GONE   else View.VISIBLE
    }
}
