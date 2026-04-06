package com.example.detectioncorp.ar

import android.content.Context
import android.media.Image
import android.util.Log
import com.google.ar.core.ArCoreApk
import com.google.ar.core.Config
import com.google.ar.core.Frame
import com.google.ar.core.Session
import com.google.ar.core.exceptions.UnavailableException

class ArCoreManager(private val context: Context) {

    var session: Session? = null
        private set

    private val TAG = "ArCoreManager"

    /**
     * Initializes the ARCore session and configures it for Depth mapping.
     */
    fun setupSession(): Boolean {
        // Check if ARCore is installed and supported
        val availability = ArCoreApk.getInstance().checkAvailability(context)
        if (availability.isTransient) {
            // Re-query if transient
            return false
        }
        if (availability != ArCoreApk.Availability.SUPPORTED_INSTALLED) {
            Log.e(TAG, "ARCore is not installed or supported.")
            return false
        }

        try {
            session = Session(context)
            val config = Config(session)

            // CRITICAL: Enable the Depth API
            if (session!!.isDepthModeSupported(Config.DepthMode.AUTOMATIC)) {
                config.depthMode = Config.DepthMode.AUTOMATIC
                Log.d(TAG, "Depth API is supported and enabled.")
            } else {
                Log.e(TAG, "Depth API is NOT supported on this device.")
                // You might want to fallback to a purely 2D vision mode here
            }

            // Optimize for performance since we are running ML models alongside AR
            config.updateMode = Config.UpdateMode.LATEST_CAMERA_IMAGE
            config.focusMode = Config.FocusMode.AUTO

            session!!.configure(config)
            return true

        } catch (e: UnavailableException) {
            Log.e(TAG, "Failed to create AR session", e)
            return false
        }
    }

    fun resumeSession() {
        try {
            session?.resume()
        } catch (e: Exception) {
            Log.e(TAG, "Failed to resume AR session", e)
        }
    }

    fun pauseSession() {
        session?.pause()
    }

    fun closeSession() {
        session?.close()
        session = null
    }

    /**
     * Extracts the raw camera image and the depth image from the current frame.
     * We will use this in our main loop to feed the TFLite model and calculate distance.
     */
    fun extractFrameData(frame: Frame): Pair<Image?, Image?> {
        var cameraImage: Image? = null
        var depthImage: Image? = null

        try {
            // The visual image for TFLite
            cameraImage = frame.acquireCameraImage()
            // The depth map for distance calculation
            depthImage = frame.acquireDepthImage16Bits()
        } catch (e: Exception) {
            // Images might not be available immediately on startup
            Log.w(TAG, "Failed to acquire images from frame")
        }

        return Pair(cameraImage, depthImage)
    }
}