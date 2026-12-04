package com.tertiaryinfotech.passportphoto

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Rect
import android.graphics.RectF
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/** One line of the photo check shown on the result screen. */
data class PhotoCheck(
    val id: String,
    val title: String,
    val detail: String,
    val status: Status,
) {
    enum class Status { PASS, WARN, FAIL }
}

/** A finished passport photo plus the checks run on it. */
data class ProcessedPhoto(val bitmap: Bitmap, val checks: List<PhotoCheck>) {
    val worstStatus: PhotoCheck.Status
        get() = checks.maxOfOrNull { it.status } ?: PhotoCheck.Status.PASS
}

/** What the face detector found in the source photo (pixel coordinates). */
data class FaceInfo(
    val faceCount: Int = 0,
    val faceRect: RectF? = null,
    /** Eye line (average of both eye landmarks), if found. */
    val eyeY: Double? = null,
    val rollDegrees: Double? = null,
    val yawDegrees: Double? = null,
    val pitchDegrees: Double? = null,
    /** Lower of the two eye-open probabilities. */
    val eyesOpen: Float? = null,
    val smiling: Float? = null,
)

/** Brightness statistics of an image region, sampled at low resolution. */
data class RegionStats(
    /** Mean luminance, 0 (black) to 1 (white). */
    val mean: Double,
    /** Standard deviation of luminance: low means plain and even. */
    val spread: Double,
    /** Mean colourfulness (max - min channel), 0 for neutral grey/white. */
    val tint: Double,
) {
    companion object {
        fun measure(image: Bitmap, rect: RectF): RegionStats? {
            val r = Rect(
                max(0, rect.left.toInt()), max(0, rect.top.toInt()),
                min(image.width, rect.right.toInt()), min(image.height, rect.bottom.toInt()),
            )
            if (r.width() < 2 || r.height() < 2) return null
            val crop = Bitmap.createBitmap(image, r.left, r.top, r.width(), r.height())
            val small = Bitmap.createScaledBitmap(crop, 32, 32, true)
            val px = IntArray(32 * 32)
            small.getPixels(px, 0, 32, 0, 0, 32, 32)
            var sum = 0.0
            var sumSq = 0.0
            var tint = 0.0
            for (p in px) {
                val rr = Color.red(p) / 255.0
                val gg = Color.green(p) / 255.0
                val bb = Color.blue(p) / 255.0
                val l = 0.299 * rr + 0.587 * gg + 0.114 * bb
                sum += l
                sumSq += l * l
                tint += maxOf(rr, gg, bb) - minOf(rr, gg, bb)
            }
            val n = px.size.toDouble()
            val mean = sum / n
            return RegionStats(mean, sqrt(max(0.0, sumSq / n - mean * mean)), tint / n)
        }
    }
}

/**
 * Turns the detector's measurements into the checklist shown to the user.
 * The checks are a guide: the passport authority makes the final decision.
 */
object PhotoChecker {
    fun checks(
        face: FaceInfo,
        source: Bitmap,
        output: Bitmap,
        spec: PhotoSpec,
        replacedBackground: Boolean,
        cropRect: RectF,
        placedRect: RectF,
    ): List<PhotoCheck> {
        val list = mutableListOf<PhotoCheck>()
        val pass = PhotoCheck.Status.PASS
        val warn = PhotoCheck.Status.WARN
        val fail = PhotoCheck.Status.FAIL

        // Digital editing.
        list += if (replacedBackground) {
            if (spec.allowsBackgroundReplacement) {
                PhotoCheck("edit", "Background replaced with white", "Accepted for ${spec.country} photos.", pass)
            } else {
                PhotoCheck(
                    "edit", "Background was digitally replaced",
                    "${spec.country} does not accept digitally altered photos. Turn off \"Replace background " +
                        "with white\" and use a photo taken against a ${spec.backgroundRule} wall.",
                    fail,
                )
            }
        } else {
            PhotoCheck("edit", "No digital edits", "Your photo is only cropped and resized.", pass)
        }

        // One face.
        when (face.faceCount) {
            0 -> {
                list += PhotoCheck("face", "No face found", "Make sure your whole face is clearly visible.", fail)
                return list
            }
            1 -> list += PhotoCheck("face", "One face found", "Only you are in the photo.", pass)
            else -> list += PhotoCheck("face", "More than one face", "Only you should be in the photo.", warn)
        }

        // Head pose.
        val roll = abs(face.rollDegrees ?: 0.0)
        val yaw = abs(face.yawDegrees ?: 0.0)
        val pitch = abs(face.pitchDegrees ?: 0.0)
        list += when {
            roll > 8 -> PhotoCheck("pose", "Head is tilted", "Keep your head level, not tilted to one side.", warn)
            yaw > 10 || pitch > 15 ->
                PhotoCheck("pose", "Not facing the camera", "Look straight at the camera with your chin level.", warn)
            else -> PhotoCheck("pose", "Facing the camera", "Head straight and level.", pass)
        }

        // Expression.
        val eyes = face.eyesOpen
        val smile = face.smiling
        when {
            eyes != null && eyes < 0.35f ->
                list += PhotoCheck("eyes", "Eyes may be closed", "Keep both eyes open and looking at the camera.", warn)
            smile != null && smile > 0.6f ->
                list += PhotoCheck("eyes", "Smiling", "Keep a neutral expression with your mouth closed.", warn)
            eyes != null ->
                list += PhotoCheck("eyes", "Eyes open, neutral expression", "", pass)
        }

        // Framing and resolution.
        val outside = cropRect.left < -2 || cropRect.top < -2 ||
            cropRect.right > source.width + 2 || cropRect.bottom > source.height + 2
        val shifted = abs(placedRect.top - cropRect.top) > cropRect.height() * 0.04f ||
            abs(placedRect.left - cropRect.left) > cropRect.width() * 0.04f
        list += when {
            !replacedBackground && (outside || shifted) -> PhotoCheck(
                "frame", "Not enough space around your head",
                "Step back from the camera so your head and the top of your shoulders fit with space above.",
                warn,
            )
            cropRect.height() < spec.pixelHeight * 0.7f ->
                PhotoCheck("frame", "Low resolution", "Move closer or use a sharper photo so it prints clearly.", warn)
            else -> PhotoCheck("frame", "Head size and position", "Sized to ${spec.country} rules.", pass)
        }

        // Lighting: compare the two halves of the face.
        face.faceRect?.let { f ->
            val inner = RectF(
                f.left + f.width() * 0.15f, f.top + f.height() * 0.2f,
                f.right - f.width() * 0.15f, f.bottom - f.height() * 0.2f,
            )
            val left = RectF(inner.left, inner.top, inner.centerX(), inner.bottom)
            val right = RectF(inner.centerX(), inner.top, inner.right, inner.bottom)
            val l = RegionStats.measure(source, left)
            val r = RegionStats.measure(source, right)
            if (l != null && r != null) {
                val darker = min(l.mean, r.mean)
                val brighter = max(l.mean, r.mean)
                list += when {
                    (l.mean + r.mean) / 2 < 0.22 ->
                        PhotoCheck("light", "Face is too dark", "Use brighter, even light facing you.", warn)
                    brighter > 0 && darker / brighter < 0.72 -> PhotoCheck(
                        "light", "Uneven lighting",
                        "One side of your face is in shadow. Face a window or a soft light.", warn,
                    )
                    else -> PhotoCheck("light", "Even lighting", "No strong shadows on your face.", pass)
                }
            }
        }

        // Background, sampled from the finished photo above and beside the head.
        if (!replacedBackground) list += backgroundCheck(output, spec)
        return list
    }

    private fun backgroundCheck(image: Bitmap, spec: PhotoSpec): PhotoCheck {
        val w = image.width.toFloat()
        val h = image.height.toFloat()
        val regions = listOf(
            RectF(w * 0.03f, h * 0.02f, w * 0.97f, h * 0.09f),   // top band
            RectF(w * 0.02f, h * 0.05f, w * 0.11f, h * 0.43f),   // left side
            RectF(w * 0.89f, h * 0.05f, w * 0.98f, h * 0.43f),   // right side
        ).mapNotNull { RegionStats.measure(image, it) }
        if (regions.isEmpty()) {
            return PhotoCheck("bg", "Background", "Couldn't check the background.", PhotoCheck.Status.WARN)
        }
        val means = regions.map { it.mean }
        val mean = means.average()
        val spread = regions.maxOf { it.spread }
        val range = means.max() - means.min()
        val tint = regions.maxOf { it.tint }
        val want = "Use a ${spec.backgroundRule} background."
        return when {
            mean < 0.55 -> PhotoCheck("bg", "Background is too dark", want, PhotoCheck.Status.FAIL)
            spread > 0.08 || range > 0.15 -> PhotoCheck(
                "bg", "Background isn't plain",
                "There are objects, patterns or shadows behind you. $want", PhotoCheck.Status.WARN,
            )
            tint > 0.12 -> PhotoCheck("bg", "Background has a colour tint", want, PhotoCheck.Status.WARN)
            mean < 0.7 -> PhotoCheck(
                "bg", "Background is a little dark", "Light it more evenly. $want", PhotoCheck.Status.WARN,
            )
            else -> PhotoCheck("bg", "Plain, light background", "No editing needed.", PhotoCheck.Status.PASS)
        }
    }
}
