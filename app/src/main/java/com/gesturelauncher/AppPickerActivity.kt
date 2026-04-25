package com.gesturelauncher

import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

data class AppInfo(val name: String, val packageName: String, val icon: Drawable)

class AppPickerActivity : AppCompatActivity() {

    companion object {
        const val RESULT_PACKAGE  = "result_package"
        const val RESULT_APP_NAME = "result_app_name"
    }

    private lateinit var recycler: RecyclerView
    private lateinit var search: EditText
    private lateinit var progress: ProgressBar
    private var allApps = listOf<AppInfo>()
    private lateinit var adapter: AppAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_app_picker)

        recycler  = findViewById(R.id.appRecycler)
        search    = findViewById(R.id.searchEdit)
        progress  = findViewById(R.id.loadProgress)

        adapter = AppAdapter { app ->
            setResult(RESULT_OK, Intent().apply {
                putExtra(RESULT_PACKAGE, app.packageName)
                putExtra(RESULT_APP_NAME, app.name)
            })
            finish()
        }
        recycler.layoutManager = LinearLayoutManager(this)
        recycler.adapter = adapter

        search.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) { filter(s.toString()) }
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })

        loadApps()
    }

    private fun loadApps() {
        progress.visibility = View.VISIBLE
        Thread {
            val pm = packageManager

            /*
             * FIX FOR ANDROID 11+:
             * Instead of getInstalledApplications() which is restricted on API 30+,
             * we query via a MAIN/LAUNCHER intent. This returns ALL apps that have a
             * launcher icon — including WhatsApp, Instagram, etc. — without needing
             * QUERY_ALL_PACKAGES permission.
             */
            val launcherIntent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
            }

            val resolveFlags = PackageManager.GET_META_DATA
            val resolvedList: List<ResolveInfo> = pm.queryIntentActivities(launcherIntent, resolveFlags)

            val apps = resolvedList
                .mapNotNull { ri ->
                    try {
                        val ai   = ri.activityInfo.applicationInfo
                        val name = pm.getApplicationLabel(ai).toString()
                        val icon = pm.getApplicationIcon(ai.packageName)
                        AppInfo(name, ai.packageName, icon)
                    } catch (e: Exception) {
                        null
                    }
                }
                .distinctBy { it.packageName }          // remove duplicates
                .filter  { it.packageName != packageName } // hide ourselves
                .sortedBy { it.name.lowercase() }

            runOnUiThread {
                allApps = apps
                adapter.setApps(apps)
                progress.visibility = View.GONE
            }
        }.start()
    }

    private fun filter(query: String) {
        val filtered = if (query.isBlank()) allApps
        else allApps.filter { it.name.contains(query, ignoreCase = true) ||
                it.packageName.contains(query, ignoreCase = true) }
        adapter.setApps(filtered)
    }
}

class AppAdapter(private val onClick: (AppInfo) -> Unit) :
    RecyclerView.Adapter<AppAdapter.VH>() {

    private var apps = listOf<AppInfo>()

    fun setApps(list: List<AppInfo>) { apps = list; notifyDataSetChanged() }

    inner class VH(v: View) : RecyclerView.ViewHolder(v) {
        val icon: ImageView = v.findViewById(R.id.appIcon)
        val name: TextView  = v.findViewById(R.id.appName)
        val pkg: TextView   = v.findViewById(R.id.appPackage)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(LayoutInflater.from(parent.context).inflate(R.layout.item_app, parent, false))

    override fun getItemCount() = apps.size

    override fun onBindViewHolder(holder: VH, position: Int) {
        val app = apps[position]
        holder.icon.setImageDrawable(app.icon)
        holder.name.text = app.name
        holder.pkg.text  = app.packageName
        holder.itemView.setOnClickListener { onClick(app) }
    }
}