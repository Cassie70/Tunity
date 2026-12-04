package com.juni7.tunity.viewmodel

data class TunerUiState(
    val detectedFrequency: Float = 0f,
    val targetNote: String = "E1",
    val targetFrequency: Float = 41.20f,
    val centsOffset: Float = 0f,
    val hasPermission: Boolean = false,
    val isListening: Boolean = false,
    val isPitchHeld: Boolean = false
)
