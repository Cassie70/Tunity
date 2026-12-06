package com.juni7.tunity.model

import androidx.annotation.StringRes
import com.juni7.tunity.R
import kotlin.math.abs
import kotlin.math.log2

/**
 * Represents supported instruments for tuning along with their target notes and detector frequency bounds.
 */
enum class InstrumentMode(
    @get:StringRes val nameResId: Int,
    @get:StringRes val fullNameResId: Int,
    val minFrequency: Float,
    val maxFrequency: Float,
    val notes: List<TuningNote>
) {
    BASS(
        nameResId = R.string.instrument_bass,
        fullNameResId = R.string.instrument_bass_full,
        minFrequency = 30.0f,
        maxFrequency = 140.0f,
        notes = listOf(
            TuningNote("E1", 41.20f, 4),
            TuningNote("A1", 55.00f, 3),
            TuningNote("D2", 73.42f, 2),
            TuningNote("G2", 98.00f, 1)
        )
    ),
    GUITAR(
        nameResId = R.string.instrument_guitar,
        fullNameResId = R.string.instrument_guitar_full,
        minFrequency = 70.0f,
        maxFrequency = 360.0f,
        notes = listOf(
            TuningNote("E2", 82.41f, 6),
            TuningNote("A2", 110.00f, 5),
            TuningNote("D3", 146.83f, 4),
            TuningNote("G3", 196.00f, 3),
            TuningNote("B3", 246.94f, 2),
            TuningNote("E4", 329.63f, 1)
        )
    );

    /**
     * Finds the nearest target note in this instrument mode for a given detected frequency.
     */
    fun findNearestNote(detectedFrequency: Float): PitchMatch? {
        if (detectedFrequency <= 0.0f || detectedFrequency.isNaN() || detectedFrequency.isInfinite()) {
            return null
        }

        var closestNote = notes.first()
        var minCentsAbs = Float.MAX_VALUE
        var closestCents = 0f

        for (note in notes) {
            val cents = calculateCents(detectedFrequency, note.frequency)
            val absCents = abs(cents)
            if (absCents < minCentsAbs) {
                minCentsAbs = absCents
                closestNote = note
                closestCents = cents
            }
        }

        return PitchMatch(
            note = closestNote,
            targetFrequency = closestNote.frequency,
            centsOffset = closestCents
        )
    }

    companion object {
        /**
         * Calculates cents offset between detected frequency and target frequency.
         */
        fun calculateCents(detectedFrequency: Float, targetFrequency: Float): Float {
            if (detectedFrequency <= 0f || targetFrequency <= 0f) return 0f
            return (1200.0 * log2((detectedFrequency / targetFrequency).toDouble())).toFloat()
        }
    }
}

/**
 * Represents a specific tuning note on an instrument.
 */
data class TuningNote(
    val name: String,
    val frequency: Float,
    val stringNumber: Int
)

/**
 * Represents a pitch match result containing target note, target frequency, and cents offset.
 */
data class PitchMatch(
    val note: TuningNote,
    val targetFrequency: Float,
    val centsOffset: Float
)
