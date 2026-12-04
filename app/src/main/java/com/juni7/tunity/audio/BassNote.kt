package com.juni7.tunity.audio

import kotlin.math.abs
import kotlin.math.log2

enum class BassNote(
    val noteName: String,
    val frequency: Float
) {
    E1("E1", 41.20f),
    A1("A1", 55.00f),
    D2("D2", 73.42f),
    G2("G2", 98.00f);

    companion object {
        val STANDARD_BASS_NOTES = entries.toTypedArray()

        data class PitchMatch(
            val note: BassNote,
            val targetFrequency: Float,
            val centsOffset: Float
        )

        fun findNearestNote(detectedFrequency: Float): PitchMatch? {
            if (detectedFrequency <= 0f || detectedFrequency.isNaN() || detectedFrequency.isInfinite()) {
                return null
            }

            var closestNote = E1
            var minCentsAbs = Float.MAX_VALUE
            var closestCents = 0f

            for (note in STANDARD_BASS_NOTES) {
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

        fun calculateCents(detectedFrequency: Float, targetFrequency: Float): Float {
            if (detectedFrequency <= 0f || targetFrequency <= 0f) return 0f
            return (1200.0 * log2((detectedFrequency / targetFrequency).toDouble())).toFloat()
        }
    }
}
