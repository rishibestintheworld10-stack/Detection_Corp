package com.example.detectioncorp.ml

import java.util.LinkedList

class TemporalFilter(
    private val maxWindowSize: Int = 30, // Assuming 30fps, this looks at the last 1 second
    private val confidenceThreshold: Float = 0.6f, // Minimum AI confidence to count as a detection
    private val consistencyRequired: Float = 0.7f  // Must be detected in 70% of frames to be "Non-Sporadic"
) {

    // A queue to hold the recent history of frames
    private val historyBuffer = LinkedList<FireObservation>()

    /**
     * Call this every time you process a frame, even if no fire is detected.
     */
    fun addObservation(confidence: Float, distanceMm: Int) {
        val isDetected = confidence >= confidenceThreshold

        val observation = FireObservation(
            isDetected = isDetected,
            confidence = confidence,
            distanceMm = distanceMm
        )

        historyBuffer.addLast(observation)

        // Keep the buffer from growing infinitely
        if (historyBuffer.size > maxWindowSize) {
            historyBuffer.removeFirst()
        }
    }

    /**
     * Analyzes the current buffer and returns the classified state of the fire.
     */
    fun analyzeState(): FireAnalysis {
        if (historyBuffer.isEmpty()) {
            return FireAnalysis(FireState.CLEAR, 0, -1)
        }

        var detectionCount = 0
        var totalDistance = 0L
        var validDistanceCount = 0

        for (obs in historyBuffer) {
            if (obs.isDetected) {
                detectionCount++
                if (obs.distanceMm > 0) {
                    totalDistance += obs.distanceMm
                    validDistanceCount++
                }
            }
        }

        // Calculate consistency (e.g., 25 detections / 30 frames = 0.83)
        val consistencyRatio = detectionCount.toFloat() / historyBuffer.size

        // Calculate average distance of the valid detections
        val averageDistance = if (validDistanceCount > 0) {
            (totalDistance / validDistanceCount).toInt()
        } else {
            -1
        }

        // Classify the fire based on consistency
        val state = when {
            consistencyRatio == 0.0f -> FireState.CLEAR
            consistencyRatio >= consistencyRequired -> FireState.NON_SPORADIC
            else -> FireState.SPORADIC
        }

        return FireAnalysis(
            state = state,
            consistencyScore = (consistencyRatio * 100).toInt(),
            averageDistanceMm = averageDistance
        )
    }

    fun reset() {
        historyBuffer.clear()
    }
}

// --- Data Classes for the Filter ---

data class FireObservation(
    val isDetected: Boolean,
    val confidence: Float,
    val distanceMm: Int
)

enum class FireState {
    CLEAR,          // No fire detected in the window
    SPORADIC,       // Flickering/Inconsistent detection (Possible false positive)
    NON_SPORADIC    // Sustained, confirmed fire (Trigger alert!)
}

data class FireAnalysis(
    val state: FireState,
    val consistencyScore: Int, // 0 to 100%
    val averageDistanceMm: Int
)