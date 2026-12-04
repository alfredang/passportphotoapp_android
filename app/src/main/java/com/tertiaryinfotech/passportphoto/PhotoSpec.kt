package com.tertiaryinfotech.passportphoto

import kotlin.math.roundToInt

/**
 * A passport / ID photo specification for a specific country.
 *
 * Output pixel size is computed from the physical size at 300 DPI, which is the
 * standard print resolution accepted by passport / visa authorities.
 */
data class PhotoSpec(
    val id: String,            // ISO-ish country code
    val country: String,       // "Singapore"
    val flag: String,          // emoji flag
    val widthMM: Double,
    val heightMM: Double,
    /** Target fraction of the photo height that the head (chin → crown) should fill. */
    val headHeightFraction: Double,
    /** Vertical position of the eye line measured from the bottom, as a fraction of height. */
    val eyeLineFromBottom: Double,
    /** Whether the authority accepts digitally edited photos (e.g. a replaced background). */
    val editPolicy: EditPolicy = EditPolicy.STRICT,
    /** The background the authority asks for, e.g. "plain white". */
    val backgroundRule: String = "plain white",
    /** Official photo rules, shown on the result screen. */
    val rulesUrl: String? = null,
) {
    enum class EditPolicy {
        /** Only cropping and resizing are allowed: no background replacement or retouching. */
        STRICT,
        /** Background replacement is accepted. */
        ALLOWED,
    }

    val allowsBackgroundReplacement: Boolean get() = editPolicy == EditPolicy.ALLOWED

    val displayName: String get() = "$flag  $country"

    /** Human-readable physical dimensions, e.g. "35 × 45 mm". */
    val detail: String
        get() {
            val w = if (widthMM % 1.0 == 0.0) widthMM.toInt().toString() else widthMM.toString()
            val h = if (heightMM % 1.0 == 0.0) heightMM.toInt().toString() else heightMM.toString()
            return "$w × $h mm"
        }

    val pixelWidth: Int get() = ((widthMM / MM_PER_INCH) * DPI).roundToInt()
    val pixelHeight: Int get() = ((heightMM / MM_PER_INCH) * DPI).roundToInt()
    val aspectRatio: Double get() = widthMM / heightMM

    companion object {
        const val DPI = 300.0
        private const val MM_PER_INCH = 25.4

        val SINGAPORE = PhotoSpec(
            "SG", "Singapore", "🇸🇬", 35.0, 45.0, 0.72, 0.55,
            EditPolicy.STRICT, "plain white", "https://www.ica.gov.sg/photo-guidelines",
        )
        val UNITED_STATES = PhotoSpec(
            "US", "United States", "🇺🇸", 51.0, 51.0, 0.60, 0.58,
            EditPolicy.STRICT, "plain white or off-white", "https://travel.state.gov/en/passports/apply/help/photos.html",
        )
        val UNITED_KINGDOM = PhotoSpec(
            "GB", "United Kingdom", "🇬🇧", 35.0, 45.0, 0.72, 0.55,
            EditPolicy.STRICT, "plain cream or light grey", "https://www.gov.uk/photos-for-passports",
        )
        val SCHENGEN = PhotoSpec(
            "EU", "EU / Schengen", "🇪🇺", 35.0, 45.0, 0.78, 0.52,
            EditPolicy.STRICT, "plain light-coloured",
        )
        val AUSTRALIA = PhotoSpec(
            "AU", "Australia", "🇦🇺", 35.0, 45.0, 0.72, 0.55,
            EditPolicy.STRICT, "plain white or light grey",
        )
        val CANADA = PhotoSpec(
            "CA", "Canada", "🇨🇦", 50.0, 70.0, 0.45, 0.55,
            EditPolicy.STRICT, "plain white or light-coloured",
        )
        val INDIA = PhotoSpec(
            "IN", "India", "🇮🇳", 35.0, 45.0, 0.72, 0.55,
            EditPolicy.ALLOWED, "plain white",
        )
        val CHINA = PhotoSpec(
            "CN", "China", "🇨🇳", 33.0, 48.0, 0.70, 0.55,
            EditPolicy.ALLOWED, "plain white",
        )
        val JAPAN = PhotoSpec(
            "JP", "Japan", "🇯🇵", 35.0, 45.0, 0.72, 0.55,
            EditPolicy.ALLOWED, "plain, light-coloured",
        )
        val MALAYSIA = PhotoSpec(
            "MY", "Malaysia", "🇲🇾", 35.0, 50.0, 0.70, 0.55,
            EditPolicy.ALLOWED, "plain white",
        )

        /** All supported countries, Singapore first (default). */
        val ALL = listOf(
            SINGAPORE, UNITED_STATES, UNITED_KINGDOM, SCHENGEN, AUSTRALIA,
            CANADA, INDIA, CHINA, JAPAN, MALAYSIA,
        )

        val DEFAULT = SINGAPORE
    }
}
