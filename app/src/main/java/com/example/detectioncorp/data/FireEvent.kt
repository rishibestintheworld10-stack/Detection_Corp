package com.example.detectioncorp.data

data class FireEvent(
    val timestamp: Long = System.currentTimeMillis(),
    val state: String = "CLEAR", // "SPORADIC" or "NON_SPORADIC"
    val distanceMeters: Double = 0.0,
    val confidence: Float = 0.0f,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0
)