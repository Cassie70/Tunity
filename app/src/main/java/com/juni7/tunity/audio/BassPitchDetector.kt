package com.juni7.tunity.audio

import kotlin.math.sqrt

/**
 * High-precision YIN pitch detection engine optimized for low frequencies
 * of standard 4-string bass guitar (E1: ~41.20 Hz to G2: ~98.00 Hz, with range 30 Hz - 140 Hz).
 */
class BassPitchDetector(
    val sampleRate: Int = DEFAULT_SAMPLE_RATE,
    val minFrequency: Float = DEFAULT_MIN_FREQ,
    val maxFrequency: Float = DEFAULT_MAX_FREQ,
    val yinThreshold: Float = DEFAULT_YIN_THRESHOLD,
    val rmsSilenceThreshold: Float = DEFAULT_RMS_SILENCE_THRESHOLD
) {

    companion object {
        const val DEFAULT_SAMPLE_RATE = 44100
        const val DEFAULT_MIN_FREQ = 30.0f
        const val DEFAULT_MAX_FREQ = 140.0f
        const val DEFAULT_YIN_THRESHOLD = 0.20f
        const val DEFAULT_RMS_SILENCE_THRESHOLD = 0.003f
    }

    private val minLag: Int = (sampleRate / maxFrequency).toInt().coerceAtLeast(2)
    private val maxLag: Int = (sampleRate / minFrequency).toInt()

    /**
     * Detect fundamental frequency from float samples normalized in [-1.0, 1.0].
     * Returns detected frequency in Hz, or 0.0f if no pitch / below noise threshold.
     */
    fun detectPitch(buffer: FloatArray): Float {
        if (buffer.size < maxLag * 2) {
            val minRequired = maxLag * 2
            if (buffer.size < minRequired) return 0.0f
        }

        // 1. RMS silence check
        val rms = calculateRms(buffer)
        if (rms < rmsSilenceThreshold) {
            return 0.0f
        }

        val windowSize = buffer.size - maxLag
        if (windowSize <= 0) return 0.0f

        // 2. Difference Function d[tau]
        val yinBuffer = FloatArray(maxLag + 1)
        for (tau in 1..maxLag) {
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
        for (tau in 1..maxLag) {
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

        for (tau in minLag..maxLag) {
            if (yinBuffer[tau] < yinThreshold) {
                // Find local minimum
                var t = tau
                while (t + 1 <= maxLag && yinBuffer[t + 1] < yinBuffer[t]) {
                    t++
                }
                tauEstimate = t
                chosenYinValue = yinBuffer[t]
                break
            }
        }

        // If no lag was under threshold, pick global minimum in range
        if (tauEstimate == -1) {
            var globalMin = Float.MAX_VALUE
            var bestTau = -1
            for (tau in minLag..maxLag) {
                if (yinBuffer[tau] < globalMin) {
                    globalMin = yinBuffer[tau]
                    bestTau = tau
                }
            }
            if (globalMin < 0.70f) {
                tauEstimate = bestTau
                chosenYinValue = globalMin
            }
        }

        if (tauEstimate <= 0 || chosenYinValue > 0.70f) {
            return 0.0f
        }

        // 5. Parabolic Interpolation for exact fractional lag refinement
        val betterTau = if (tauEstimate > 1 && tauEstimate < maxLag) {
            val s0 = yinBuffer[tauEstimate - 1]
            val s1 = yinBuffer[tauEstimate]
            val s2 = yinBuffer[tauEstimate + 1]
            val denominator = 2.0f * (2.0f * s1 - s0 - s2)
            if (denominator != 0.0f) {
                tauEstimate + (s2 - s0) / denominator
            } else {
                tauEstimate.toFloat()
            }
        } else {
            tauEstimate.toFloat()
        }

        if (betterTau <= 0f) return 0.0f

        var detectedFreq = sampleRate / betterTau

        // 6. Octave Jump Protection for Low-Frequency Bass Overtone / Harmonic Correction
        // If candidate frequency is ~2x (1.80x .. 2.20x) of standard low bass notes (E1: 41.2Hz, A1: 55Hz),
        // check if fundamental lag 2 * tauEstimate is within maxLag and also has a valid YIN dip.
        for (bassNote in arrayOf(BassNote.E1, BassNote.A1)) {
            val fundFreq = bassNote.frequency
            val ratio = detectedFreq / fundFreq
            if (ratio in 1.80f..2.20f) {
                val fundLag = (sampleRate / fundFreq).toInt()
                if (fundLag in minLag..maxLag) {
                    val searchMargin = 15
                    val searchStart = (fundLag - searchMargin).coerceAtLeast(minLag)
                    val searchEnd = (fundLag + searchMargin).coerceAtMost(maxLag)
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
                        val s2 = yinBuffer[(fundTauBest + 1).coerceAtMost(maxLag)]
                        val denom = 2.0f * (2.0f * s1 - s0 - s2)
                        val refinedFundTau = if (denom != 0.0f) fundTauBest + (s2 - s0) / denom else fundTauBest.toFloat()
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
