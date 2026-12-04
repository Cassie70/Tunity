package com.juni7.tunity.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.sin

class BassPitchDetectorTest {

    private val sampleRate = 44100
    private val bufferSize = 8192 // Buffer size to comfortably hold low frequency periods (~41 Hz)
    private val detector = BassPitchDetector(
        sampleRate = sampleRate,
        minFrequency = 30.0f,
        maxFrequency = 140.0f
    )

    private fun generateSineWave(frequency: Float, sampleCount: Int = bufferSize, amplitude: Float = 0.8f): FloatArray {
        val buffer = FloatArray(sampleCount)
        for (i in 0 until sampleCount) {
            val time = i.toDouble() / sampleRate
            buffer[i] = (amplitude * sin(2.0 * PI * frequency * time)).toFloat()
        }
        return buffer
    }

    private fun generateHarmonicWave(fundamentalFreq: Float, sampleCount: Int = bufferSize): FloatArray {
        val buffer = FloatArray(sampleCount)
        for (i in 0 until sampleCount) {
            val time = i.toDouble() / sampleRate
            // Fundamental (0.5 amp) + Strong 2nd Harmonic Octave (0.8 amp)
            val fund = 0.5 * sin(2.0 * PI * fundamentalFreq * time)
            val harmonic = 0.8 * sin(2.0 * PI * (fundamentalFreq * 2.0) * time)
            buffer[i] = (fund + harmonic).toFloat()
        }
        return buffer
    }

    @Test
    fun detectE1Pitch_returnsAccurateFrequency() {
        val targetFreq = 41.20f
        val audioBuffer = generateSineWave(targetFreq)
        val detected = detector.detectPitch(audioBuffer)

        assertTrue("Expected pitch near 41.20 Hz, got $detected", detected > 0f)
        assertEquals(targetFreq, detected, 1.0f)

        val match = BassNote.findNearestNote(detected)
        assertNotNull(match)
        assertEquals("E1", match?.note?.noteName)
        assertEquals(41.20f, match?.targetFrequency ?: 0f, 0.1f)
    }

    @Test
    fun detectA1Pitch_returnsAccurateFrequency() {
        val targetFreq = 55.00f
        val audioBuffer = generateSineWave(targetFreq)
        val detected = detector.detectPitch(audioBuffer)

        assertTrue("Expected pitch near 55.00 Hz, got $detected", detected > 0f)
        assertEquals(targetFreq, detected, 1.0f)

        val match = BassNote.findNearestNote(detected)
        assertNotNull(match)
        assertEquals("A1", match?.note?.noteName)
    }

    @Test
    fun detectD2Pitch_returnsAccurateFrequency() {
        val targetFreq = 73.42f
        val audioBuffer = generateSineWave(targetFreq)
        val detected = detector.detectPitch(audioBuffer)

        assertTrue("Expected pitch near 73.42 Hz, got $detected", detected > 0f)
        assertEquals(targetFreq, detected, 1.0f)

        val match = BassNote.findNearestNote(detected)
        assertNotNull(match)
        assertEquals("D2", match?.note?.noteName)
    }

    @Test
    fun detectG2Pitch_returnsAccurateFrequency() {
        val targetFreq = 98.00f
        val audioBuffer = generateSineWave(targetFreq)
        val detected = detector.detectPitch(audioBuffer)

        assertTrue("Expected pitch near 98.00 Hz, got $detected", detected > 0f)
        assertEquals(targetFreq, detected, 1.0f)

        val match = BassNote.findNearestNote(detected)
        assertNotNull(match)
        assertEquals("G2", match?.note?.noteName)
    }

    @Test
    fun octaveHarmonic_resolvesToFundamentalE1() {
        val fundamentalFreq = 41.20f
        val audioBuffer = generateHarmonicWave(fundamentalFreq)
        val detected = detector.detectPitch(audioBuffer)

        assertTrue("Expected pitch near fundamental 41.20 Hz, got $detected", detected > 0f)
        assertEquals(fundamentalFreq, detected, 1.5f)

        val match = BassNote.findNearestNote(detected)
        assertNotNull(match)
        assertEquals("E1", match?.note?.noteName)
    }

    @Test
    fun calculateCents_sharpAndFlat_calculatesCorrectly() {
        // Sharp: 43 Hz for E1 (41.20 Hz) -> positive cents
        val sharpMatch = BassNote.findNearestNote(43.0f)
        assertNotNull(sharpMatch)
        assertEquals("E1", sharpMatch?.note?.noteName)
        assertTrue("Sharp pitch should have positive cents", (sharpMatch?.centsOffset ?: 0f) > 0f)

        // Flat: 53 Hz for A1 (55.00 Hz) -> negative cents
        val flatMatch = BassNote.findNearestNote(53.0f)
        assertNotNull(flatMatch)
        assertEquals("A1", flatMatch?.note?.noteName)
        assertTrue("Flat pitch should have negative cents", (flatMatch?.centsOffset ?: 0f) < 0f)
    }

    @Test
    fun silentBuffer_returnsZeroPitch() {
        val silentBuffer = FloatArray(bufferSize) { 0.0f }
        val detected = detector.detectPitch(silentBuffer)
        assertEquals(0.0f, detected, 0.001f)
    }
}
