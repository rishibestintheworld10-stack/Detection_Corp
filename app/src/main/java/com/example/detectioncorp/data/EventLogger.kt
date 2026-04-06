package com.example.detectioncorp.data

import com.google.firebase.database.FirebaseDatabase
import android.util.Log

class FireLogManager {
    private val database = FirebaseDatabase.getInstance().getReference("fire_logs")

    fun logFireDetection(state: String, distance: Double, confidence: Float, lat: Double, lon: Double) {
        val eventId = database.push().key ?: return
        val event = FireEvent(
            state = state,
            distanceMeters = distance,
            confidence = confidence,
            latitude = lat,
            longitude = lon
        )
        database.child(eventId).setValue(event)
    }
}