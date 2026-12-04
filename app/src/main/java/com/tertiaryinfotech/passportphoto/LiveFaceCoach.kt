package com.tertiaryinfotech.passportphoto

import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.Face
import com.google.mlkit.vision.face.FaceDetector
import kotlin.math.abs

/** The one-line hint shown over the camera preview. */
data class CaptureGuidance(val message: String, val ready: Boolean) {
    companion object {
        val INITIAL = CaptureGuidance("Center your face in the oval", false)
    }
}

/**
 * Watches camera frames a few times a second and coaches the user into a compliant pose:
 * one face, centred in the oval, the right size, head level and facing the camera.
 * Runs on-device with ML Kit; frames are never stored.
 */
class LiveFaceCoach(
    private val detector: FaceDetector,
    private val onGuidance: (CaptureGuidance) -> Unit,
) : ImageAnalysis.Analyzer {
    private val main = Handler(Looper.getMainLooper())
    private var lastRun = 0L
    private var last: CaptureGuidance? = null

    @ExperimentalGetImage
    override fun analyze(proxy: ImageProxy) {
        val now = SystemClock.elapsedRealtime()
        val image = proxy.image
        if (image == null || now - lastRun < 250) {
            proxy.close()
            return
        }
        lastRun = now
        val rotation = proxy.imageInfo.rotationDegrees
        // ML Kit reports face boxes in the upright (rotated) frame.
        val upright = rotation == 90 || rotation == 270
        val frameW = (if (upright) proxy.height else proxy.width).toFloat()
        val frameH = (if (upright) proxy.width else proxy.height).toFloat()
        detector.process(InputImage.fromMediaImage(image, rotation))
            .addOnSuccessListener { faces -> publish(guidance(faces, frameW, frameH)) }
            .addOnCompleteListener { proxy.close() }
    }

    private fun publish(g: CaptureGuidance) {
        if (g == last) return
        last = g
        main.post { onGuidance(g) }
    }

    companion object {
        /** Turns the detected faces into a hint. Thresholds match the iOS app. */
        fun guidance(faces: List<Face>, frameW: Float, frameH: Float): CaptureGuidance {
            val face = faces.maxByOrNull { it.boundingBox.height() }
                ?: return CaptureGuidance("Center your face in the oval", false)
            if (faces.size > 1) return CaptureGuidance("Only one person in the frame", false)
            val bb = face.boundingBox
            val h = bb.height() / frameH
            if (h < 0.15f) return CaptureGuidance("Move a little closer", false)
            if (h > 0.36f) return CaptureGuidance("Move back a little", false)
            // The oval sits in the upper part of the screen; the face box is brow to chin.
            val cx = bb.exactCenterX() / frameW
            val cy = bb.exactCenterY() / frameH
            if (abs(cx - 0.5f) > 0.09f || abs(cy - 0.40f) > 0.09f) {
                return CaptureGuidance("Center your face in the oval", false)
            }
            if (abs(face.headEulerAngleZ) > 8) return CaptureGuidance("Keep your head level", false)
            if (abs(face.headEulerAngleY) > 10) return CaptureGuidance("Look straight at the camera", false)
            if (abs(face.headEulerAngleX) > 12) return CaptureGuidance("Keep your chin level", false)
            return CaptureGuidance("Looks good. Hold still and take the photo", true)
        }
    }
}
