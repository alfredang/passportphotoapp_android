package com.tertiaryinfotech.passportphoto

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import com.google.mlkit.vision.face.FaceLandmark
import com.google.mlkit.vision.segmentation.Segmentation
import com.google.mlkit.vision.segmentation.selfie.SelfieSegmenterOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

class ProcessingException(message: String) : Exception(message)

/**
 * Turns an arbitrary selfie into a compliant passport photo:
 * 1. Isolates the person with an ML Kit selfie-segmentation mask (removes background + distractors).
 * 2. Composites the person onto a pure white background.
 * 3. Crops & scales around the detected face to the chosen spec at 300 DPI.
 *
 * With replaceBackground off, steps 1–2 are skipped and the original pixels are kept
 * (for photos already taken against a plain white wall, and for countries such as the US,
 * UK and Singapore that do not accept digitally altered photos).
 *
 * Every result carries a photo check (pose, expression, framing, lighting, background).
 *
 * Everything runs on-device; nothing is uploaded.
 */
class PassportPhotoProcessor {

    suspend fun process(
        source: Bitmap,
        spec: PhotoSpec,
        replaceBackground: Boolean = true,
    ): ProcessedPhoto = withContext(Dispatchers.Default) {
        val input = downscaleIfNeeded(source, MAX_DIMENSION)
        // Face, pose and expression: used for the crop and for the photo check.
        val face = detectFace(input)
        val cropRect = faceAwareCropRect(face, input, spec)
        if (!replaceBackground) {
            // Keep the original background: crop and scale only (no digital edits).
            val placed = clampedInside(cropRect, input.width, input.height)
            val photo = renderFinal(input, placed, spec)
            return@withContext ProcessedPhoto(
                photo,
                PhotoChecker.checks(face, input, photo, spec, false, cropRect, placed),
            )
        }
        val composited = removeBackground(input)
        val photo = renderFinal(composited, cropRect, spec)
        ProcessedPhoto(photo, PhotoChecker.checks(face, input, photo, spec, true, cropRect, cropRect))
    }

    /**
     * Shifts the crop so it stays inside the photo (no white bars over the original background).
     * A crop larger than the photo is left as is.
     */
    private fun clampedInside(rect: RectF, width: Int, height: Int): RectF {
        var dx = 0f
        var dy = 0f
        if (rect.width() <= width) {
            dx = rect.left.coerceIn(0f, width - rect.width()) - rect.left
        }
        if (rect.height() <= height) {
            dy = rect.top.coerceIn(0f, height - rect.height()) - rect.top
        }
        return RectF(rect.left + dx, rect.top + dy, rect.right + dx, rect.bottom + dy)
    }

    /** Segments the person and composites them over a pure white background. */
    private suspend fun removeBackground(bitmap: Bitmap): Bitmap {
        val segmenter = Segmentation.getClient(
            SelfieSegmenterOptions.Builder()
                .setDetectorMode(SelfieSegmenterOptions.SINGLE_IMAGE_MODE)
                .build()
        )
        val mask = try {
            segmenter.process(InputImage.fromBitmap(bitmap, 0)).await()
        } catch (e: Exception) {
            throw ProcessingException("We couldn't separate you from the background. Try better lighting.")
        } finally {
            segmenter.close()
        }

        val w = bitmap.width
        val h = bitmap.height
        val maskBuffer = mask.buffer
        maskBuffer.rewind()

        val pixels = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)

        // The mask is returned at the input image size in SINGLE_IMAGE_MODE.
        var foregroundConfidenceTotal = 0.0
        for (i in pixels.indices) {
            val confidence = maskBuffer.float
            foregroundConfidenceTotal += confidence
            val p = pixels[i]
            val r = (Color.red(p) * confidence + 255f * (1f - confidence)).roundToInt().coerceIn(0, 255)
            val g = (Color.green(p) * confidence + 255f * (1f - confidence)).roundToInt().coerceIn(0, 255)
            val b = (Color.blue(p) * confidence + 255f * (1f - confidence)).roundToInt().coerceIn(0, 255)
            pixels[i] = Color.rgb(r, g, b)
        }

        // If almost nothing was classified as a person, treat it as "no person detected".
        if (foregroundConfidenceTotal / pixels.size < 0.01) {
            throw ProcessingException("No person was found in the photo. Make sure your face is clearly visible.")
        }

        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(pixels, 0, w, 0, 0, w, h)
        return out
    }

    /** Finds the largest face with its pose, eye line and expression. */
    private suspend fun detectFace(bitmap: Bitmap): FaceInfo {
        val detector = FaceDetection.getClient(
            FaceDetectorOptions.Builder()
                .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_ACCURATE)
                .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_ALL)
                .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_ALL)
                .build()
        )
        val faces = try {
            detector.process(InputImage.fromBitmap(bitmap, 0)).await()
        } catch (e: Exception) {
            emptyList()
        } finally {
            detector.close()
        }
        val face = faces.maxByOrNull { it.boundingBox.width().toLong() * it.boundingBox.height() }
            ?: return FaceInfo(faceCount = 0)
        val leftEye = face.getLandmark(FaceLandmark.LEFT_EYE)?.position
        val rightEye = face.getLandmark(FaceLandmark.RIGHT_EYE)?.position
        val eyesOpen = listOfNotNull(face.leftEyeOpenProbability, face.rightEyeOpenProbability)
        return FaceInfo(
            faceCount = faces.size,
            faceRect = RectF(face.boundingBox),
            eyeY = if (leftEye != null && rightEye != null) (leftEye.y + rightEye.y) / 2.0 else null,
            rollDegrees = face.headEulerAngleZ.toDouble(),
            yawDegrees = face.headEulerAngleY.toDouble(),
            pitchDegrees = face.headEulerAngleX.toDouble(),
            eyesOpen = if (eyesOpen.size == 2) eyesOpen.min() else null,
            smiling = face.smilingProbability,
        )
    }

    /** Computes the crop rectangle in top-left pixel coordinates from face geometry. */
    private fun faceAwareCropRect(face: FaceInfo, bitmap: Bitmap, spec: PhotoSpec): RectF {
        val bb = face.faceRect ?: return centeredCrop(bitmap.width, bitmap.height, spec)

        // ML Kit's box covers roughly forehead → below chin; extend to approximate crown → chin.
        val headHeight = bb.height() * 1.35
        val cropHeight = headHeight / spec.headHeightFraction
        val cropWidth = cropHeight * spec.aspectRatio

        // Prefer real eye landmarks for the eye line; fall back to a fraction of the face box.
        val eyeY = face.eyeY ?: (bb.top + bb.height() * 0.42)
        val faceCenterX = bb.centerX().toDouble()

        val cropTop = eyeY - cropHeight * (1 - spec.eyeLineFromBottom)
        val cropLeft = faceCenterX - cropWidth / 2

        return RectF(
            cropLeft.toFloat(),
            cropTop.toFloat(),
            (cropLeft + cropWidth).toFloat(),
            (cropTop + cropHeight).toFloat(),
        )
    }

    /** Fallback: centered crop to the spec aspect ratio. */
    private fun centeredCrop(width: Int, height: Int, spec: PhotoSpec): RectF {
        val targetAR = spec.aspectRatio
        var cropW = width.toDouble()
        var cropH = cropW / targetAR
        if (cropH > height) {
            cropH = height.toDouble()
            cropW = cropH * targetAR
        }
        val left = (width - cropW) / 2
        val top = (height - cropH) / 2
        return RectF(left.toFloat(), top.toFloat(), (left + cropW).toFloat(), (top + cropH).toFloat())
    }

    /** Draws the composited image into a fixed-size white canvas so the crop rect maps to the full output. */
    private fun renderFinal(image: Bitmap, cropRect: RectF, spec: PhotoSpec): Bitmap {
        val out = Bitmap.createBitmap(spec.pixelWidth, spec.pixelHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        canvas.drawColor(Color.WHITE)

        val scale = spec.pixelHeight / cropRect.height()
        val drawLeft = -cropRect.left * scale
        val drawTop = -cropRect.top * scale
        val dst = RectF(drawLeft, drawTop, drawLeft + image.width * scale, drawTop + image.height * scale)
        val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
        canvas.drawBitmap(image, null, dst, paint)
        return out
    }

    private fun downscaleIfNeeded(bitmap: Bitmap, maxDimension: Int): Bitmap {
        val largest = max(bitmap.width, bitmap.height)
        if (largest <= maxDimension) return bitmap
        val scale = maxDimension.toFloat() / largest
        val w = min((bitmap.width * scale).roundToInt(), maxDimension)
        val h = min((bitmap.height * scale).roundToInt(), maxDimension)
        return Bitmap.createScaledBitmap(bitmap, w, h, true)
    }

    private companion object {
        /** Keeps segmentation + pixel blending fast and memory-safe on large camera images. */
        const val MAX_DIMENSION = 2400
    }
}
