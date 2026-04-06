package com.example.detectioncorp

import com.example.detectioncorp.R
import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Bundle
import android.util.Log
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.example.detectioncorp.ar.ArCoreManager
import com.example.detectioncorp.ar.DepthCalculator
import com.example.detectioncorp.auth.GmailAlertSender
import com.example.detectioncorp.auth.GoogleAuthManager
import com.example.detectioncorp.data.EventLog
import com.example.detectioncorp.ml.FireState
import com.example.detectioncorp.ml.ImageUtils
import com.example.detectioncorp.ml.TFLiteHelper
import com.example.detectioncorp.ml.TemporalFilter
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.ar.core.exceptions.CameraNotAvailableException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : AppCompatActivity() {

    private lateinit var statusText: TextView
    private lateinit var fabSettings: FloatingActionButton

    // Core Architecture
    private lateinit var tfLiteHelper: TFLiteHelper
    private lateinit var arCoreManager: ArCoreManager
    private val depthCalculator = DepthCalculator()
    private val temporalFilter = TemporalFilter()

    // Auth, Logging & Location
    private lateinit var authManager: GoogleAuthManager
    private lateinit var gmailSender: GmailAlertSender
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private val eventLogger by lazy { EventLog() }

    private var isEmailSending = false
    private var isScanning = false

    private val signInLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)
        if (task.isSuccessful) {
            Toast.makeText(this, "Detection Corp Authorized", Toast.LENGTH_SHORT).show()
        }
    }

    private val requestPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { permissions ->
            if (permissions.values.all { it }) {
                initializeSystems()
            } else {
                Toast.makeText(this, "Permissions (Camera/Location) required.", Toast.LENGTH_LONG).show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        statusText = findViewById(R.id.statusText)
        fabSettings = findViewById(R.id.fabSettings)

        // Initialize Components
        tfLiteHelper = TFLiteHelper(this)
        arCoreManager = ArCoreManager(this)
        authManager = GoogleAuthManager(this)
        gmailSender = GmailAlertSender(this)
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        fabSettings.setOnClickListener {
            if (!authManager.isAuthorized()) {
                signInLauncher.launch(authManager.getSignInIntent())
            } else {
                Toast.makeText(this, "User: ${authManager.getAccount()?.email}", Toast.LENGTH_SHORT).show()
            }
        }

        checkPermissionsAndStart()
    }

    private fun checkPermissionsAndStart() {
        val required = arrayOf(
            Manifest.permission.CAMERA,
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
        if (required.all { ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED }) {
            initializeSystems()
        } else {
            requestPermissionLauncher.launch(required)
        }
    }

    private fun initializeSystems() {
        if (arCoreManager.setupSession()) {
            arCoreManager.resumeSession()
            isScanning = true
            startInferenceLoop()
        } else {
            statusText.text = "ARCore Init Failed"
            statusText.setTextColor(Color.RED)
        }
    }

    private fun startInferenceLoop() {
        lifecycleScope.launch(Dispatchers.Default) {
            while (isActive && isScanning) {
                try {
                    val frame = arCoreManager.session?.update() ?: continue
                    val (cameraImage, depthImage) = arCoreManager.extractFrameData(frame)

                    if (cameraImage != null && depthImage != null) {
                        val bitmap = ImageUtils.convertYuvToBitmap(cameraImage)
                        val result = tfLiteHelper.processFrame(bitmap)

                        if (result != null) {
                            val distanceMm = depthCalculator.calculateFireDistance(depthImage, result.maskMap)
                            temporalFilter.addObservation(result.confidence, distanceMm)
                            val analysis = temporalFilter.analyzeState()

                            withContext(Dispatchers.Main) {
                                updateUI(analysis.state, analysis.averageDistanceMm)
                            }
                        }
                        cameraImage.close()
                        depthImage.close()
                    }
                } catch (e: Exception) {
                    Log.e("MainActivity", "Inference Error: ${e.message}")
                }
            }
        }
    }

    private fun updateUI(state: FireState, distanceMm: Int) {
        val distanceMeters = distanceMm / 1000.0
        val formattedDistance = "%.1f".format(distanceMeters)

        when (state) {
            FireState.CLEAR -> {
                statusText.text = "System Status: Scanning..."
                statusText.setTextColor(Color.WHITE)
                isEmailSending = false
            }

            FireState.SPORADIC, FireState.NON_SPORADIC -> {
                // 1. Update UI Visuals
                if (state == FireState.SPORADIC) {
                    statusText.text = "Warning: Sporadic Anomaly at ${formattedDistance}m"
                    statusText.setTextColor(Color.YELLOW)
                } else {
                    statusText.text = "ALERT: Confirmed Fire at ${formattedDistance}m"
                    statusText.setTextColor(Color.RED)
                }

                // 2. Fetch GPS and Log to Backend (For Both States)
                if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
                    fusedLocationClient.lastLocation.addOnSuccessListener { location ->
                        val lat = location?.latitude ?: 0.0
                        val lon = location?.longitude ?: 0.0

                        // Log to Firebase
                        eventLogger.logFireDetection(state.name, distanceMeters, 0.9f, lat, lon)

                        // 3. Trigger Email Alert ONLY for Non-Sporadic
                        if (state == FireState.NON_SPORADIC && !isEmailSending && authManager.isAuthorized()) {
                            isEmailSending = true
                            sendEmergencyEmail(formattedDistance, lat, lon)
                        }
                    }
                }
            }
        }
    }

    private fun sendEmergencyEmail(distance: String, lat: Double, lon: Double) {
        val userEmail = authManager.getAccount()?.email ?: return
        val mapsLink = "https://www.google.com/maps/search/?api=1&query=$lat,$lon"

        val emailBody = """
            DETECTION CORP: EMERGENCY FIRE ALERT
            ------------------------------------
            Distance: $distance meters
            Coordinates: $lat, $lon
            Google Maps: $mapsLink
        """.trimIndent()

        lifecycleScope.launch {
            val success = gmailSender.sendFireAlert(userEmail, "emergency-contact@example.com", emailBody)
            withContext(Dispatchers.Main) {
                if (success) {
                    Toast.makeText(this@MainActivity, "Emergency Dispatch Sent!", Toast.LENGTH_LONG).show()
                } else {
                    isEmailSending = false // Reset lock on failure to allow retry
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        isScanning = false
        tfLiteHelper.close()
        arCoreManager.closeSession()
    }
}