package com.juni7.tunity.audio

import com.juni7.tunity.model.InstrumentMode

/**
 * High-precision YIN pitch detection engine optimized for standard bass guitar (E1: ~41.20 Hz to G2: ~98.00 Hz, 30 Hz - 140 Hz).
 * Extends [TunerPitchDetector] configured by default for [InstrumentMode.BASS].
 */
open class BassPitchDetector(
    sampleRate: Int = DEFAULT_SAMPLE_RATE,
    minFrequency: Float = DEFAULT_MIN_FREQ,
    maxFrequency: Float = DEFAULT_MAX_FREQ,
    yinThreshold: Float = DEFAULT_YIN_THRESHOLD,
    rmsSilenceThreshold: Float = DEFAULT_RMS_SILENCE_THRESHOLD
) : TunerPitchDetector(
    sampleRate = sampleRate,
    minFrequency = minFrequency,
    maxFrequency = maxFrequency,
    yinThreshold = yinThreshold,
    rmsSilenceThreshold = rmsSilenceThreshold,
    instrumentMode = InstrumentMode.BASS
) {
    companion object {
        const val DEFAULT_MIN_FREQ = 30.0f
        const val DEFAULT_MAX_FREQ = 140.0f
    }
}
