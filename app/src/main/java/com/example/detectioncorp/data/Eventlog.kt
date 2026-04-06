package com.example.detectioncorp.data

import com.google.firebase.database.FirebaseDatabase
import android.util.Log

class EventLog {
    // Reference to your Firebase Realtime Database
    private val database = FirebaseDatabase.getInstance().getReference("fire_logs")

    /**
     * Logs the fire event with state, distance, and GPS coordinates.
     */
    fun logFireDetection(state: String, distance: Double, confidence: Float, lat: Double, lon: Double) {
        val eventId = database.push().key ?: return

        // We use the FireEvent data class (ensure it's in this same 'data' package)
        val event = FireEvent(
            timestamp = System.currentTimeMillis(),
            state = state,
            distanceMeters = distance,
            confidence = confidence,
            latitude = lat,
            longitude = lon
        )

        database.child(eventId).setValue(event)
            .addOnSuccessListener {
                Log.d("EventLog", "Tactical data synced to Firebase successfully.")
            }
            .addOnFailureListener { e ->
                Log.e("EventLog", "Firebase Sync Failed: ${e.message}")
            }
    }
}