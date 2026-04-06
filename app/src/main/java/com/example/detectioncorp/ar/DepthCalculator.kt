package com.example.detectioncorp.ar

import android.media.Image
import java.nio.ShortBuffer

class DepthCalculator {

    /**
     * Calculates the average distance (in millimeters) of the fire.
     * @param depthImage The 16-bit depth image from ARCore.
     * @param fireMask The 2D array mask from TFLite (values 0.0 to 1.0).
     * @return Average distance in mm, or -1 if unable to calculate.
     */
    fun calculateFireDistance(depthImage: Image, fireMask: Array<FloatArray>): Int {
        val plane = depthImage.planes[0]
        val shortDepthBuffer: ShortBuffer = plane.buffer.asShortBuffer()

        val depthWidth = depthImage.width
        val depthHeight = depthImage.height

        // Assuming your TFLite mask is a square (e.g., 256x256)
        val maskSize = fireMask.size

        var totalDepth = 0L
        var validPixelCount = 0

        // Iterate through the TFLite mask array
        for (y in 0 until maskSize) {
            for (x in 0 until maskSize) {

                // If the AI says this pixel is fire (confidence > 0.5)
                if (fireMask[y][x] > 0.5f) {

                    // Map the mask coordinate to the ARCore depth image coordinate
                    val depthX = (x.toFloat() / maskSize * depthWidth).toInt()
                    val depthY = (y.toFloat() / maskSize * depthHeight).toInt()

                    // Ensure we are within bounds
                    if (depthX in 0 until depthWidth && depthY in 0 until depthHeight) {

                        // Calculate index in the 1D ShortBuffer
                        val depthIndex = depthY * depthWidth + depthX

                        // Get the 16-bit depth sample
                        val depthSample = shortDepthBuffer.get(depthIndex).toInt()

                        // ARCore Depth format: lower 13 bits are the distance in millimeters
                        val distanceMm = depthSample and 0x1FFF

                        // Only count valid depth readings (0 means ARCore couldn't calculate depth there)
                        if (distanceMm > 0) {
                            totalDepth += distanceMm
                            validPixelCount++
                        }
                    }
                }
            }
        }

        // Return the average distance of the fire, or -1 if no depth was found
        return if (validPixelCount > 0) {
            (totalDepth / validPixelCount).toInt()
        } else {
            -1
        }
    }
}