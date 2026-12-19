package com.juni7.tunity.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.juni7.tunity.audio.AudioRecordSource
import com.juni7.tunity.audio.TunerPitchDetector
import com.juni7.tunity.model.InstrumentMode
import com.juni7.tunity.model.TuningNote
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.sample
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.time.Duration.Companion.milliseconds

@OptIn(FlowPreview::class)
class TunerViewModel(
    private val pitchDetector: TunerPitchDetector = TunerPitchDetector(),
    private val audioRecordSource: AudioRecordSource = AudioRecordSource(),
    private val pitchHoldMs: Long = DEFAULT_PITCH_HOLD_MS,
    private val smoothingAlpha: Float = DEFAULT_SMOOTHING_ALPHA,
    private val samplePeriodMs: Long = DEFAULT_SAMPLE_PERIOD_MS,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val timeProvider: () -> Long = { System.currentTimeMillis() }
) : ViewModel() {

    companion object {
        const val DEFAULT_PITCH_HOLD_MS = 2500L
        const val DEFAULT_SMOOTHING_ALPHA = 0.20f
        const val DEFAULT_SAMPLE_PERIOD_MS = 30L
        const val MEDIAN_WINDOW_SIZE = 7
        const val NOTE_LOCK_HYSTERESIS_CENTS = 180.0f
    }

    private val _uiState = MutableStateFlow(TunerUiState())
    val uiState: StateFlow<TunerUiState> = _uiState.asStateFlow()

    private var audioJob: Job? = null
    private var tickerJob: Job? = null

    @Volatile
    private var lastPitchTimeMs: Long = 0L

    @Volatile
    private var lastSmoothedFreq: Float = 0f

    @Volatile
    private var lastSmoothedCents: Float = 0f

    private val medianBuffer = ArrayDeque<Float>()
    private var lockedTargetNote: TuningNote? = null

    fun updatePermission(hasPermission: Boolean) {
        _uiState.update { it.copy(hasPermission = hasPermission) }
        if (!hasPermission) {
            stopListening()
        }
    }

    fun selectInstrumentMode(mode: InstrumentMode) {
        pitchDetector.setMode(mode)
        resetPitchState()
        val defaultNote = mode.notes.first()
        _uiState.update { currentState ->
            currentState.copy(
                instrumentMode = mode,
                targetNote = defaultNote.name,
                targetFrequency = defaultNote.frequency,
                detectedFrequency = 0f,
                centsOffset = 0f,
                isPitchHeld = false
            )
        }
    }

    fun startListening() {
        if (!_uiState.value.hasPermission || _uiState.value.isListening) {
            return
        }

        _uiState.update { it.copy(isListening = true) }

        stopAudioJobs()

        // Periodic ticker to clear pitch hold if silent for longer than pitchHoldMs
        tickerJob = viewModelScope.launch(ioDispatcher) {
            while (isActive) {
                delay(100L.milliseconds)
                val state = _uiState.value
                if (state.isListening && state.detectedFrequency > 0f) {
                    val currentTime = timeProvider()
                    if (lastPitchTimeMs > 0L && (currentTime - lastPitchTimeMs) >= pitchHoldMs) {
                        resetPitchState()
                    }
                }
            }
        }

        audioJob = viewModelScope.launch(ioDispatcher) {
            try {
                val flow = audioRecordSource.audioStream()
                val stream = if (samplePeriodMs > 0L) flow.sample(samplePeriodMs.milliseconds) else flow

                stream.collect { pcmBuffer ->
                    val detectedFreq = pitchDetector.detectPitch(pcmBuffer)
                    val currentTime = timeProvider()

                    if (detectedFreq > 0f) {
                        // 1. Median Filter over 7-frame sliding window
                        medianBuffer.addLast(detectedFreq)
                        if (medianBuffer.size > MEDIAN_WINDOW_SIZE) {
                            medianBuffer.removeFirst()
                        }
                        val medianFreq = calculateMedian(medianBuffer)

                        // 2. Exponential Smoothing for Frequency
                        val smoothedFreq = if (lastSmoothedFreq <= 0f || (currentTime - lastPitchTimeMs) >= pitchHoldMs) {
                            medianFreq
                        } else {
                            smoothingAlpha * medianFreq + (1f - smoothingAlpha) * lastSmoothedFreq
                        }

                        // 3. Note Lock & Hysteresis
                        val candidateMatch = _uiState.value.instrumentMode.findNearestNote(smoothedFreq)
                        if (candidateMatch != null) {
                            val activeNote = lockedTargetNote
                            val targetNoteToUse = if (activeNote == null) {
                                candidateMatch.note
                            } else {
                                val centsToLocked = InstrumentMode.calculateCents(smoothedFreq, activeNote.frequency)
                                if (abs(centsToLocked) > NOTE_LOCK_HYSTERESIS_CENTS) {
                                    candidateMatch.note
                                } else {
                                    activeNote
                                }
                            }
                            lockedTargetNote = targetNoteToUse

                            // Raw Cents relative to locked target note
                            val rawCents = InstrumentMode.calculateCents(smoothedFreq, targetNoteToUse.frequency)

                            // Exponential Smoothing for Cents Offset
                            val smoothedCents = if (lastSmoothedFreq <= 0f || (currentTime - lastPitchTimeMs) >= pitchHoldMs) {
                                rawCents
                            } else {
                                smoothingAlpha * rawCents + (1f - smoothingAlpha) * lastSmoothedCents
                            }

                            lastSmoothedFreq = smoothedFreq
                            lastSmoothedCents = smoothedCents
                            lastPitchTimeMs = currentTime

                            _uiState.update { currentState ->
                                currentState.copy(
                                    detectedFrequency = smoothedFreq,
                                    targetNote = targetNoteToUse.name,
                                    targetFrequency = targetNoteToUse.frequency,
                                    centsOffset = smoothedCents,
                                    isPitchHeld = false
                                )
                            }
                        }
                    } else {
                        // Silent frame: check if last pitch reading can be held within timeout window
                        if (lastPitchTimeMs > 0L && (currentTime - lastPitchTimeMs) < pitchHoldMs) {
                            _uiState.update { currentState ->
                                currentState.copy(isPitchHeld = true)
                            }
                        } else {
                            // Hold expired
                            resetPitchState()
                        }
                    }
                }
            } finally {
                _uiState.update { it.copy(isListening = false, isPitchHeld = false) }
            }
        }
    }

    fun stopListening() {
        stopAudioJobs()
        resetPitchState()
        _uiState.update { it.copy(isListening = false, detectedFrequency = 0f, centsOffset = 0f, isPitchHeld = false) }
    }

    private fun resetPitchState() {
        lastPitchTimeMs = 0L
        lastSmoothedFreq = 0f
        lastSmoothedCents = 0f
        medianBuffer.clear()
        lockedTargetNote = null
        _uiState.update { currentState ->
            currentState.copy(
                detectedFrequency = 0f,
                centsOffset = 0f,
                isPitchHeld = false
            )
        }
    }

    private fun calculateMedian(buffer: List<Float>): Float {
        if (buffer.isEmpty()) return 0f
        val sorted = buffer.sorted()
        val mid = sorted.size / 2
        return if (sorted.size % 2 == 1) {
            sorted[mid]
        } else {
            (sorted[mid - 1] + sorted[mid]) / 2f
        }
    }

    private fun stopAudioJobs() {
        audioJob?.cancel()
        audioJob = null
        tickerJob?.cancel()
        tickerJob = null
    }

    override fun onCleared() {
        stopListening()
    }
}
