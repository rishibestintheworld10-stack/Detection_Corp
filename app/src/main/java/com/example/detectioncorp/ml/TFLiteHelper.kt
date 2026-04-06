package com.example.detectioncorp.ml

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import org.tensorflow.lite.Interpreter
import org.tensorflow.lite.gpu.CompatibilityList
import org.tensorflow.lite.gpu.GpuDelegate
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.MappedByteBuffer
import java.nio.channels.FileChannel

class TFLiteHelper(context: Context) {

    private var interpreter: Interpreter? = null
    private var gpuDelegate: GpuDelegate? = null

    // Ensure this matches your file name in app/src/main/assets/
    private val MODEL_PATH = "fire_detection_masking.tflite"

    private val INPUT_SIZE = 256
    private val PIXEL_SIZE = 3
    private val IMAGE_MEAN = 0f
    private val IMAGE_STD = 255.0f

    init {
        setupInterpreter(context)
    }

    private fun setupInterpreter(context: Context) {
        val options = Interpreter.Options()

        // 1. Hardware Acceleration Logic
        val compatList = CompatibilityList()
        if (compatList.isDelegateSupportedOnThisDevice) {
            val delegateOptions = compatList.bestOptionsForThisDevice
            gpuDelegate = GpuDelegate(delegateOptions)
            options.addDelegate(gpuDelegate)
            Log.d("TFLite", "GPU Acceleration Enabled")
        } else {
            options.setNumThreads(4)
            Log.d("TFLite", "Falling back to CPU (4 Threads)")
        }

        try {
            val modelBuffer = loadModelFile(context, MODEL_PATH)
            interpreter = Interpreter(modelBuffer, options)
        } catch (e: Exception) {
            Log.e("TFLite", "Model loading failed: ${e.message}")
        }
    }

    private fun loadModelFile(context: Context, modelPath: String): MappedByteBuffer {
        val fileDescriptor = context.assets.openFd(modelPath)
        val inputStream = FileInputStream(fileDescriptor.fileDescriptor)
        val fileChannel = inputStream.channel
        return fileChannel.map(FileChannel.MapMode.READ_ONLY, fileDescriptor.startOffset, fileDescriptor.declaredLength)
    }

    /**
     * Processes a single bitmap frame.
     * Returns the mask (for distance calculation) and detection confidence.
     */
    fun processFrame(bitmap: Bitmap): FireDetectionResult? {
        interpreter?.let { tflite ->
            val inputBuffer = convertBitmapToByteBuffer(bitmap)

            // Adjust these based on your specific TFLite model output shapes
            // Assuming Output 0: [1, 1] (Confidence) | Output 1: [1, 256, 256] (Mask)
            val outputConfidence = Array(1) { FloatArray(1) }
            val outputMask = Array(1) { Array(INPUT_SIZE) { FloatArray(INPUT_SIZE) } }

            val outputMap = mapOf(
                0 to outputConfidence,
                1 to outputMask
            )

            try {
                tflite.runForMultipleInputsOutputs(arrayOf(inputBuffer), outputMap)

                return FireDetectionResult(
                    confidence = outputConfidence[0][0],
                    maskMap = outputMask[0]
                )
            } catch (e: Exception) {
                Log.e("TFLite", "Inference error: ${e.message}")
            }
        }
        return null
    }

    private fun convertBitmapToByteBuffer(bitmap: Bitmap): ByteBuffer {
        val scaledBitmap = Bitmap.createScaledBitmap(bitmap, INPUT_SIZE, INPUT_SIZE, true)
        val byteBuffer = ByteBuffer.allocateDirect(4 * INPUT_SIZE * INPUT_SIZE * PIXEL_SIZE)
        byteBuffer.order(ByteOrder.nativeOrder())

        val intValues = IntArray(INPUT_SIZE * INPUT_SIZE)
        scaledBitmap.getPixels(intValues, 0, scaledBitmap.width, 0, 0, scaledBitmap.width, scaledBitmap.height)

        var pixel = 0
        for (i in 0 until INPUT_SIZE) {
            for (j in 0 until INPUT_SIZE) {
                val valData = intValues[pixel++]
                byteBuffer.putFloat(((valData shr 16 and 0xFF) - IMAGE_MEAN) / IMAGE_STD)
                byteBuffer.putFloat(((valData shr 8 and 0xFF) - IMAGE_MEAN) / IMAGE_STD)
                byteBuffer.putFloat(((valData and 0xFF) - IMAGE_MEAN) / IMAGE_STD)
            }
        }
        return byteBuffer
    }

    fun close() {
        interpreter?.close()
        gpuDelegate?.close() // Prevent memory leaks in the GPU
    }
}

// Data class used by MainActivity to update UI and calculate distance
data class FireDetectionResult(
    val confidence: Float,
    val maskMap: Array<FloatArray>
)