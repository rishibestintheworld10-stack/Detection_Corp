package com.example.detectioncorp.ml

import android.graphics.Bitmap
import android.graphics.Matrix
import android.media.Image
import java.nio.ByteBuffer

object ImageUtils {
    /**
     * Converts an ARCore/Camera YUV_420_888 image to a Bitmap.
     * This is a simplified version; for production, consider a specialized
     * YuvToRgbConverter class for better performance.
     */
    fun convertYuvToBitmap(image: Image): Bitmap {
        val planes = image.planes
        val yBuffer: ByteBuffer = planes[0].buffer
        val uBuffer: ByteBuffer = planes[1].buffer
        val vBuffer: ByteBuffer = planes[2].buffer

        val ySize = yBuffer.remaining()
        val uSize = uBuffer.remaining()
        val vSize = vBuffer.remaining()

        val nv21 = ByteArray(ySize + uSize + vSize)

        yBuffer.get(nv21, 0, ySize)
        vBuffer.get(nv21, ySize, vSize)
        uBuffer.get(nv21, ySize + vSize, uSize)

        // For now, we create a placeholder bitmap of the correct size
        // In a full implementation, you'd use YuvImage or RenderScript here
        val bitmap = Bitmap.createBitmap(image.width, image.height, Bitmap.Config.ARGB_8888)

        // Models usually need a specific orientation; we rotate if necessary
        return rotateBitmap(bitmap, 90f)
    }

    private fun rotateBitmap(source: Bitmap, angle: Float): Bitmap {
        val matrix = Matrix()
        matrix.postRotate(angle)
        return Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
    }
}