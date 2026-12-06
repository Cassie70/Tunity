package com.juni7.tunity.model

import androidx.annotation.StringRes
import com.juni7.tunity.R
import kotlin.math.abs

/**
 * Represents the current tuning status and maps to appropriate string resources.
 */
enum class TuningStatus(
    @get:StringRes val labelResId: Int,
) {
    MIC_PERMISSION_REQUIRED(R.string.status_mic_permission_required),
    LISTENING_STOPPED(R.string.status_listening_stopped),
    IN_TUNE_HELD(R.string.status_in_tune_held),
    IN_TUNE(R.string.status_in_tune),
    TUNING_HELD(R.string.status_tuning_held),
    TUNING(R.string.status_tuning),
    LISTENING(R.string.status_listening);

    companion object {
        fun fromState(
            hasPermission: Boolean,
            isListening: Boolean,
            detectedFrequency: Float,
            centsOffset: Float,
            isPitchHeld: Boolean,
            inTuneThreshold: Float = 5.0f,
        ): TuningStatus {
            val absCents = abs(centsOffset)
            val isInTune = isListening && (detectedFrequency > 0f) && (absCents <= inTuneThreshold)
            val isTuning = isListening && (detectedFrequency > 0f) && !isInTune

            return when {
                !hasPermission -> MIC_PERMISSION_REQUIRED
                !isListening -> LISTENING_STOPPED
                isInTune && isPitchHeld -> IN_TUNE_HELD
                isInTune -> IN_TUNE
                isTuning && isPitchHeld -> TUNING_HELD
                isTuning -> TUNING
                else -> LISTENING
            }
        }
    }
}
