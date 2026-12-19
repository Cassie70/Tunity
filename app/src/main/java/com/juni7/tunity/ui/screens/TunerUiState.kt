package com.juni7.tunity.ui.screens

import com.juni7.tunity.model.InstrumentMode
import com.juni7.tunity.model.TuningStatus

data class TunerUiState(
    val instrumentMode: InstrumentMode = InstrumentMode.BASS,
    val detectedFrequency: Float = 0f,
    val targetNote: String = "E1",
    val targetFrequency: Float = 41.20f,
    val centsOffset: Float = 0f,
    val hasPermission: Boolean = false,
    val isListening: Boolean = false,
    val isPitchHeld: Boolean = false,
) {
    val tuningStatus: TuningStatus
        get() = TuningStatus.fromState(
            hasPermission = hasPermission,
            isListening = isListening,
            detectedFrequency = detectedFrequency,
            centsOffset = centsOffset,
            isPitchHeld = isPitchHeld
        )
}
