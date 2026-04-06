package com.example.detectioncorp

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.detectioncorp.data.FireEvent
import java.text.SimpleDateFormat
import java.util.*

class HistoryAdapter(private val logs: List<FireEvent>) :
    RecyclerView.Adapter<HistoryAdapter.ViewHolder>() {

    // This class "holds" the views for a single row
    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val stateText: TextView = view.findViewById(R.id.logState)
        val detailsText: TextView = view.findViewById(R.id.logDetails)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        // This connects the logic to your item_fire_log.xml layout
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_fire_log, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val log = logs[position]

        // 1. Format the Timestamp (e.g., 06/04/2026 22:30)
        val sdf = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
        val dateString = sdf.format(Date(log.timestamp))

        // 2. Set the State Text and Color
        holder.stateText.text = log.state
        if (log.state == "NON_SPORADIC") {
            holder.stateText.setTextColor(Color.RED)
        } else {
            holder.stateText.setTextColor(Color.YELLOW)
        }

        // 3. Set the Details (Distance and GPS)
        val distance = "%.1f".format(log.distanceMeters)
        val lat = "%.4f".format(log.latitude)
        val lon = "%.4f".format(log.longitude)

        holder.detailsText.text = "Time: $dateString\nDist: ${distance}m | Lat: $lat | Lon: $lon"
    }

    override fun getItemCount(): Int {
        return logs.size
    }
}