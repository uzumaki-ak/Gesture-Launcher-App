package com.gesturelauncher

import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.PointF
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class GestureAdapter(
    private val onDelete: (GestureMapping) -> Unit
) : RecyclerView.Adapter<GestureAdapter.VH>() {

    private var gestures = listOf<GestureMapping>()

    fun setGestures(list: List<GestureMapping>) { gestures = list; notifyDataSetChanged() }

    inner class VH(v: View) : RecyclerView.ViewHolder(v) {
        val appIcon: ImageView   = v.findViewById(R.id.gAppIcon)
        val appName: TextView    = v.findViewById(R.id.gAppName)
        val styleName: TextView  = v.findViewById(R.id.gStyleName)
        val deleteBtn: ImageButton = v.findViewById(R.id.gDeleteBtn)
        val thumbnailView: GestureDrawingView = v.findViewById(R.id.gThumbnail)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(LayoutInflater.from(parent.context).inflate(R.layout.item_gesture, parent, false))

    override fun getItemCount() = gestures.size

    override fun onBindViewHolder(holder: VH, position: Int) {
        val g   = gestures[position]
        val ctx = holder.itemView.context
        val pm  = ctx.packageManager

        holder.appName.text  = g.appName
        holder.styleName.text = try { TrailStyle.valueOf(g.trailStyleName).displayName } catch (e: Exception) { g.trailStyleName }

        try {
            val icon = pm.getApplicationIcon(g.appPackage)
            holder.appIcon.setImageDrawable(icon)
        } catch (e: PackageManager.NameNotFoundException) {
            holder.appIcon.setImageResource(android.R.drawable.sym_def_app_icon)
        }

        // Render the saved gesture thumbnail
        holder.thumbnailView.isEnabled = false // Disable touch input
        try {
            val style = TrailStyle.valueOf(g.trailStyleName)
            holder.thumbnailView.trailStyle = style
            
            // Convert saved SPoint back to PointF for rendering
            val pts = g.rawPoints.map { PointF(it.x, it.y) }
            holder.thumbnailView.setPoints(scalePointsForThumbnail(pts))
        } catch (e: Exception) { }

        holder.deleteBtn.setOnClickListener { onDelete(g) }
    }

    // Scale and center the gesture to fit the small thumbnail box
    private fun scalePointsForThumbnail(pts: List<PointF>): List<PointF> {
        if (pts.isEmpty()) return pts
        
        var minX = Float.MAX_VALUE; var maxX = Float.MIN_VALUE
        var minY = Float.MAX_VALUE; var maxY = Float.MIN_VALUE
        for (p in pts) {
            minX = minOf(minX, p.x); maxX = maxOf(maxX, p.x)
            minY = minOf(minY, p.y); maxY = maxOf(maxY, p.y)
        }

        val width = maxX - minX; val height = maxY - minY
        val scale = 40f / maxOf(width, height, 1f) // Scale to fit ~40dp

        return pts.map { p ->
            PointF((p.x - minX) * scale + 4f, (p.y - minY) * scale + 4f)
        }
    }
}
