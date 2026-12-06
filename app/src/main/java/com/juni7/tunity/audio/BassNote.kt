package com.juni7.tunity.audio

import com.juni7.tunity.model.InstrumentMode
import com.juni7.tunity.model.TuningNote

enum class BassNote(
    val noteName: String,
    val frequency: Float
) {
    E1("E1", 41.20f),
    A1("A1", 55.00f),
    D2("D2", 73.42f),
    G2("G2", 98.00f);

    fun toTuningNote(): TuningNote = InstrumentMode.BASS.notes.first { it.name == noteName }

    companion object {
        val STANDARD_BASS_NOTES = entries.toTypedArray()

        data class PitchMatch(
            val note: BassNote,
            val targetFrequency: Float,
            val centsOffset: Float
        )

        fun findNearestNote(detectedFrequency: Float): PitchMatch? {
            val match = InstrumentMode.BASS.findNearestNote(detectedFrequency) ?: return null
            val bassNote = entries.firstOrNull { it.noteName == match.note.name } ?: E1
            return PitchMatch(
                note = bassNote,
                targetFrequency = match.targetFrequency,
                centsOffset = match.centsOffset
            )
        }

        fun calculateCents(detectedFrequency: Float, targetFrequency: Float): Float {
            return InstrumentMode.calculateCents(detectedFrequency, targetFrequency)
        }
    }
}
