package com.juni7.tunity.audio

import com.juni7.tunity.model.InstrumentMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.sin

class TunerPitchDetectorTest {

    private val sampleRate = 44100
    private val bufferSize = 8192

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
            val fund = 0.5 * sin(2.0 * PI * fundamentalFreq * time)
            val harmonic = 0.8 * sin(2.0 * PI * (fundamentalFreq * 2.0) * time)
            buffer[i] = (fund + harmonic).toFloat()
        }
        return buffer
    }

    // --- BASS TUNING TESTS ---

    @Test
    fun detectBassNotes_allNotesDetectedAccurately() {
        val detector = TunerPitchDetector(sampleRate = sampleRate, instrumentMode = InstrumentMode.BASS)

        val bassNotes = listOf(
            "E1" to 41.20f,
            "A1" to 55.00f,
            "D2" to 73.42f,
            "G2" to 98.00f
        )

        for ((name, targetFreq) in bassNotes) {
            val audioBuffer = generateSineWave(targetFreq)
            val detected = detector.detectPitch(audioBuffer)

            assertTrue("Expected pitch near $name ($targetFreq Hz), got $detected", detected > 0f)
            assertEquals(targetFreq, detected, 1.0f)

            val match = InstrumentMode.BASS.findNearestNote(detected)
            assertNotNull("Match should not be null for $name", match)
            assertEquals(name, match?.note?.name)
            assertEquals(targetFreq, match?.targetFrequency ?: 0f, 0.1f)
        }
    }

    @Test
    fun bassOctaveHarmonic_resolvesToFundamentalE1() {
        val detector = TunerPitchDetector(sampleRate = sampleRate, instrumentMode = InstrumentMode.BASS)
        val fundamentalFreq = 41.20f
        val audioBuffer = generateHarmonicWave(fundamentalFreq)
        val detected = detector.detectPitch(audioBuffer)

        assertTrue("Expected pitch near fundamental 41.20 Hz, got $detected", detected > 0f)
        assertEquals(fundamentalFreq, detected, 1.5f)

        val match = InstrumentMode.BASS.findNearestNote(detected)
        assertNotNull(match)
        assertEquals("E1", match?.note?.name)
    }

    // --- GUITAR TUNING TESTS ---

    @Test
    fun detectGuitarNotes_allNotesDetectedAccurately() {
        val detector = TunerPitchDetector(sampleRate = sampleRate, instrumentMode = InstrumentMode.GUITAR)

        val guitarNotes = listOf(
            "E2" to 82.41f,
            "A2" to 110.00f,
            "D3" to 146.83f,
            "G3" to 196.00f,
            "B3" to 246.94f,
            "E4" to 329.63f
        )

        for ((name, targetFreq) in guitarNotes) {
            val audioBuffer = generateSineWave(targetFreq)
            val detected = detector.detectPitch(audioBuffer)

            assertTrue("Expected pitch near $name ($targetFreq Hz), got $detected", detected > 0f)
            assertEquals(targetFreq, detected, 1.5f)

            val match = InstrumentMode.GUITAR.findNearestNote(detected)
            assertNotNull("Match should not be null for $name", match)
            assertEquals(name, match?.note?.name)
            assertEquals(targetFreq, match?.targetFrequency ?: 0f, 0.1f)
        }
    }

    @Test
    fun guitarLowNotes_resolveAccurately() {
        val detector = TunerPitchDetector(sampleRate = sampleRate, instrumentMode = InstrumentMode.GUITAR)
        val fundamentalFreq = 82.41f // E2
        val audioBuffer = generateHarmonicWave(fundamentalFreq)
        val detected = detector.detectPitch(audioBuffer)

        assertTrue("Expected pitch near fundamental E2 (82.41 Hz), got $detected", detected > 0f)
        assertEquals(fundamentalFreq, detected, 1.5f)

        val match = InstrumentMode.GUITAR.findNearestNote(detected)
        assertNotNull(match)
        assertEquals("E2", match?.note?.name)
    }

    // --- DYNAMIC BOUNDS & MODE SWITCHING TESTS ---

    @Test
    fun dynamicModeSwitching_updatesFrequencyBoundsCorrectly() {
        val detector = TunerPitchDetector(sampleRate = sampleRate, instrumentMode = InstrumentMode.BASS)

        // Bass frequency: 41.20 Hz
        val e1Buffer = generateSineWave(41.20f)
        val bassDetected = detector.detectPitch(e1Buffer)
        assertTrue("Bass detector should detect E1", bassDetected > 0f)

        // Switch to Guitar mode (bounds 70 Hz - 360 Hz)
        detector.setMode(InstrumentMode.GUITAR)
        assertEquals(70.0f, detector.minFrequency, 0.001f)
        assertEquals(360.0f, detector.maxFrequency, 0.001f)

        // E1 (41.20 Hz) is out of Guitar bounds -> returns 0.0 Hz
        val outOfBoundsDetected = detector.detectPitch(e1Buffer)
        assertEquals(0.0f, outOfBoundsDetected, 0.001f)

        // High E4 (329.63 Hz) is within Guitar bounds -> detected
        val e4Buffer = generateSineWave(329.63f)
        val guitarDetected = detector.detectPitch(e4Buffer)
        assertTrue("Guitar detector should detect E4", guitarDetected > 0f)
        assertEquals(329.63f, guitarDetected, 1.5f)

        // Switch back to Bass mode -> E4 (329.63 Hz) is out of Bass bounds (30-140 Hz) -> 0.0 Hz
        detector.setMode(InstrumentMode.BASS)
        val e4BassDetected = detector.detectPitch(e4Buffer)
        assertEquals(0.0f, e4BassDetected, 0.001f)
    }

    // --- PITCH MATCHING & CENTS CALCULATION TESTS ---

    @Test
    fun pitchMatchingAndCents_calculateAccurately() {
        // Sharp Guitar match: 112 Hz for A2 (110 Hz) -> positive cents
        val sharpMatch = InstrumentMode.GUITAR.findNearestNote(112.0f)
        assertNotNull(sharpMatch)
        assertEquals("A2", sharpMatch?.note?.name)
        assertTrue("Sharp pitch should have positive cents", (sharpMatch?.centsOffset ?: 0f) > 0f)

        // Flat Guitar match: 108 Hz for A2 (110 Hz) -> negative cents
        val flatMatch = InstrumentMode.GUITAR.findNearestNote(108.0f)
        assertNotNull(flatMatch)
        assertEquals("A2", flatMatch?.note?.name)
        assertTrue("Flat pitch should have negative cents", (flatMatch?.centsOffset ?: 0f) < 0f)

        // Invalid frequency returns null
        assertNull(InstrumentMode.GUITAR.findNearestNote(-10f))
        assertNull(InstrumentMode.BASS.findNearestNote(0f))
    }

    @Test
    fun silentBuffer_returnsZeroPitch() {
        val detector = TunerPitchDetector(sampleRate = sampleRate, instrumentMode = InstrumentMode.GUITAR)
        val silentBuffer = FloatArray(bufferSize) { 0.0f }
        val detected = detector.detectPitch(silentBuffer)
        assertEquals(0.0f, detected, 0.001f)
    }
}
