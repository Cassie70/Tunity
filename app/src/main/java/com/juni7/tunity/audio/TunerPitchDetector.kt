package com.juni7.tunity.audio

import com.juni7.tunity.model.InstrumentMode
import kotlin.math.sqrt

/**
 * High-precision YIN pitch detection engine supporting dynamic min/max frequency bounds
 * based on selected [InstrumentMode] (e.g., BASS: 30-140 Hz, GUITAR: 70-360 Hz).
 */
open class TunerPitchDetector(
    val sampleRate: Int = DEFAULT_SAMPLE_RATE,
    val yinThreshold: Float = DEFAULT_YIN_THRESHOLD,
    val rmsSilenceThreshold: Float = DEFAULT_RMS_SILENCE_THRESHOLD,
    instrumentMode: InstrumentMode = InstrumentMode.BASS
) {
    var instrumentMode: InstrumentMode = instrumentMode
        set(value) {
            field = value
            customMinFrequency = null
            customMaxFrequency = null
        }

    private var customMinFrequency: Float? = null
    private var customMaxFrequency: Float? = null

    var minFrequency: Float
        get() = customMinFrequency ?: instrumentMode.minFrequency
        set(value) {
            customMinFrequency = value
        }

    var maxFrequency: Float
        get() = customMaxFrequency ?: instrumentMode.maxFrequency
        set(value) {
            customMaxFrequency = value
        }

    constructor(
        sampleRate: Int = DEFAULT_SAMPLE_RATE,
        minFrequency: Float,
        maxFrequency: Float,
        yinThreshold: Float = DEFAULT_YIN_THRESHOLD,
        rmsSilenceThreshold: Float = DEFAULT_RMS_SILENCE_THRESHOLD,
        instrumentMode: InstrumentMode = InstrumentMode.BASS
    ) : this(sampleRate, yinThreshold, rmsSilenceThreshold, instrumentMode) {
        this.customMinFrequency = minFrequency
        this.customMaxFrequency = maxFrequency
    }

    companion object {
        const val DEFAULT_SAMPLE_RATE = 44100
        const val DEFAULT_YIN_THRESHOLD = 0.20f
        const val DEFAULT_RMS_SILENCE_THRESHOLD = 0.003f
    }

    private val minLag: Int
        get() = (sampleRate / maxFrequency).toInt().coerceAtLeast(2)

    private val maxLag: Int
        get() = (sampleRate / minFrequency).toInt()

    fun setMode(mode: InstrumentMode) {
        this.instrumentMode = mode
    }

    /**
     * Detect fundamental frequency from float samples normalized in [-1.0, 1.0].
     * Returns detected frequency in Hz, or 0.0f if no pitch / below noise threshold.
     */
    fun detectPitch(buffer: FloatArray): Float {
        val currentMaxLag = maxLag
        val currentMinLag = minLag

        if (buffer.size < currentMaxLag * 2) {
            return 0.0f
        }

        // 1. RMS silence check
        val rms = calculateRms(buffer)
        if (rms < rmsSilenceThreshold) {
            return 0.0f
        }

        val windowSize = buffer.size - currentMaxLag
        if (windowSize <= 0) return 0.0f

        // 2. Difference Function d[tau]
        val yinBuffer = FloatArray(currentMaxLag + 1)
        for (tau in 1..currentMaxLag) {
            var sum = 0.0f
            for (i in 0 until windowSize) {
                val delta = buffer[i] - buffer[i + tau]
                sum += delta * delta
            }
            yinBuffer[tau] = sum
        }

        // 3. Cumulative Mean Normalized Difference Function (CMNDF) d'[tau]
        yinBuffer[0] = 1.0f
        var runningSum = 0.0f
        for (tau in 1..currentMaxLag) {
            runningSum += yinBuffer[tau]
            yinBuffer[tau] = if (runningSum > 0f) {
                (yinBuffer[tau] * tau) / runningSum
            } else {
                1.0f
            }
        }

        // 4. Absolute Thresholding
        var tauEstimate = -1
        var chosenYinValue = 1.0f

        for (tau in currentMinLag..currentMaxLag) {
            if (yinBuffer[tau] < yinThreshold) {
                // Find local minimum
                var t = tau
                while (t + 1 <= currentMaxLag && yinBuffer[t + 1] < yinBuffer[t]) {
                    t++
                }
                tauEstimate = t
                chosenYinValue = yinBuffer[t]
                break
            }
        }

        // If no lag was under threshold, pick global minimum in range only if it's a valid local minimum
        if (tauEstimate == -1) {
            var globalMin = Float.MAX_VALUE
            var bestTau = -1
            for (tau in (currentMinLag + 1) until currentMaxLag) {
                if (yinBuffer[tau] < globalMin && yinBuffer[tau] <= yinBuffer[tau - 1] && yinBuffer[tau] <= yinBuffer[tau + 1]) {
                    globalMin = yinBuffer[tau]
                    bestTau = tau
                }
            }
            if (globalMin < 0.70f && bestTau > 0) {
                tauEstimate = bestTau
                chosenYinValue = globalMin
            }
        }

        if (tauEstimate <= 0 || chosenYinValue > 0.70f) {
            return 0.0f
        }

        // Check if candidate tauEstimate is a harmonic of a higher fundamental pitch outside (above) maxFrequency
        for (k in 2..6) {
            val subLag = tauEstimate / k
            if (subLag in 1 until currentMinLag) {
                if (yinBuffer[subLag] < 0.35f) {
                    return 0.0f
                }
            }
        }

        // 6. Parabolic Interpolation for exact fractional lag refinement
        val betterTau = if (tauEstimate > 1 && tauEstimate < currentMaxLag) {
            val s0 = yinBuffer[tauEstimate - 1]
            val s1 = yinBuffer[tauEstimate]
            val s2 = yinBuffer[tauEstimate + 1]
            val denominator = 2.0f * (2.0f * s1 - s0 - s2)
            if (denominator < 0.0f) {
                val delta = ((s2 - s0) / denominator).coerceIn(-0.5f, 0.5f)
                tauEstimate + delta
            } else {
                tauEstimate.toFloat()
            }
        } else {
            tauEstimate.toFloat()
        }

        if (betterTau <= 0f) return 0.0f

        var detectedFreq = sampleRate / betterTau

        // 7. Octave Jump Protection for Low-Frequency Overtone / Harmonic Correction
        for (tuningNote in instrumentMode.notes) {
            val fundFreq = tuningNote.frequency
            if (fundFreq > 120.0f) continue // Only low notes need octave jump correction
            val ratio = detectedFreq / fundFreq
            if (ratio in 1.80f..2.20f) {
                val fundLag = (sampleRate / fundFreq).toInt()
                if (fundLag in currentMinLag..currentMaxLag) {
                    val searchMargin = 15
                    val searchStart = (fundLag - searchMargin).coerceAtLeast(currentMinLag)
                    val searchEnd = (fundLag + searchMargin).coerceAtMost(currentMaxLag)
                    var fundYinMin = Float.MAX_VALUE
                    var fundTauBest = -1
                    for (t in searchStart..searchEnd) {
                        if (yinBuffer[t] < fundYinMin) {
                            fundYinMin = yinBuffer[t]
                            fundTauBest = t
                        }
                    }
                    if (fundTauBest > 0 && fundYinMin < 0.35f) {
                        val s0 = yinBuffer[(fundTauBest - 1).coerceAtLeast(1)]
                        val s1 = yinBuffer[fundTauBest]
                        val s2 = yinBuffer[(fundTauBest + 1).coerceAtMost(currentMaxLag)]
                        val denom = 2.0f * (2.0f * s1 - s0 - s2)
                        val delta = if (denom < 0.0f) ((s2 - s0) / denom).coerceIn(-0.5f, 0.5f) else 0.0f
                        val refinedFundTau = fundTauBest + delta
                        detectedFreq = sampleRate / refinedFundTau
                        break
                    }
                }
            }
        }

        if (detectedFreq < minFrequency || detectedFreq > maxFrequency) {
            return 0.0f
        }

        return detectedFreq
    }

    /**
     * Helper to process PCM 16-bit ShortArray audio buffers.
     */
    fun detectPitch(shorts: ShortArray, readSize: Int = shorts.size): Float {
        val count = readSize.coerceAtMost(shorts.size)
        val floats = FloatArray(count)
        for (i in 0 until count) {
            floats[i] = shorts[i] / 32768.0f
        }
        return detectPitch(floats)
    }

    private fun calculateRms(buffer: FloatArray): Float {
        var sumSquare = 0.0f
        for (sample in buffer) {
            sumSquare += sample * sample
        }
        return sqrt(sumSquare / buffer.size)
    }
}
