package com.juni7.tunity.viewmodel

import com.juni7.tunity.audio.AudioRecordSource
import com.juni7.tunity.audio.BassPitchDetector
import com.juni7.tunity.model.InstrumentMode
import com.juni7.tunity.ui.screens.TunerViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import kotlin.math.PI
import kotlin.math.sin

@OptIn(ExperimentalCoroutinesApi::class)
class TunerViewModelTest {

    private lateinit var viewModel: TunerViewModel
    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        viewModel = TunerViewModel(samplePeriodMs = 0L, ioDispatcher = testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun initialState_isCorrect() {
        val state = viewModel.uiState.value
        assertEquals(0f, state.detectedFrequency, 0.001f)
        assertEquals("E1", state.targetNote)
        assertEquals(41.20f, state.targetFrequency, 0.001f)
        assertEquals(0f, state.centsOffset, 0.001f)
        assertFalse(state.hasPermission)
        assertFalse(state.isListening)
        assertFalse(state.isPitchHeld)
    }

    @Test
    fun selectInstrumentMode_updatesUiStateAndDetectorBounds() {
        // Initial state is BASS
        assertEquals(InstrumentMode.BASS, viewModel.uiState.value.instrumentMode)
        assertEquals("E1", viewModel.uiState.value.targetNote)
        assertEquals(41.20f, viewModel.uiState.value.targetFrequency, 0.001f)

        // Switch to GUITAR
        viewModel.selectInstrumentMode(InstrumentMode.GUITAR)

        val guitarState = viewModel.uiState.value
        assertEquals(InstrumentMode.GUITAR, guitarState.instrumentMode)
        assertEquals("E2", guitarState.targetNote)
        assertEquals(82.41f, guitarState.targetFrequency, 0.001f)
        assertEquals(0f, guitarState.detectedFrequency, 0.001f)
        assertEquals(0f, guitarState.centsOffset, 0.001f)
        assertFalse(guitarState.isPitchHeld)

        // Switch back to BASS
        viewModel.selectInstrumentMode(InstrumentMode.BASS)

        val bassState = viewModel.uiState.value
        assertEquals(InstrumentMode.BASS, bassState.instrumentMode)
        assertEquals("E1", bassState.targetNote)
        assertEquals(41.20f, bassState.targetFrequency, 0.001f)
    }

    @Test
    fun updatePermission_updatesStateCorrectly() {
        viewModel.updatePermission(true)
        assertTrue(viewModel.uiState.value.hasPermission)

        viewModel.updatePermission(false)
        assertFalse(viewModel.uiState.value.hasPermission)
        assertFalse(viewModel.uiState.value.isListening)
    }

    @Test
    fun startListening_withoutPermission_doesNotStart() {
        viewModel.updatePermission(false)
        viewModel.startListening()
        assertFalse(viewModel.uiState.value.isListening)
    }

    @Test
    fun pitchHoldAndSmoothing_holdsPitchDuringSilence_andExpiresAfterTimeout() = runBlocking {
        var mockTime = 1000L
        val audioFlow = MutableSharedFlow<ShortArray>()

        val fakeAudioSource = object : AudioRecordSource() {
            override fun audioStream(): Flow<ShortArray> = audioFlow
        }

        val testViewModel = TunerViewModel(
            pitchDetector = BassPitchDetector(),
            audioRecordSource = fakeAudioSource,
            pitchHoldMs = 2500L,
            smoothingAlpha = 0.5f,
            samplePeriodMs = 0L,
            ioDispatcher = testDispatcher,
            timeProvider = { mockTime }
        )

        testViewModel.updatePermission(true)
        testViewModel.startListening()
        assertTrue(testViewModel.uiState.value.isListening)

        // Generate audio buffer for E1 note (41.2 Hz)
        val e1Buffer = generateSineWaveShorts(41.20f)
        audioFlow.emit(e1Buffer)

        val stateAfterPitch = testViewModel.uiState.value
        assertTrue("Detected frequency should be > 0, got ${stateAfterPitch.detectedFrequency}", stateAfterPitch.detectedFrequency > 0f)
        assertEquals("E1", stateAfterPitch.targetNote)
        assertFalse("Pitch should be active, not held", stateAfterPitch.isPitchHeld)

        val capturedFreq = stateAfterPitch.detectedFrequency

        // Emit silence at 1.0 second after pitch (within 2.5s hold timeout)
        mockTime = 2000L
        val silentBuffer = ShortArray(8192) { 0 }
        audioFlow.emit(silentBuffer)

        val stateDuringHold = testViewModel.uiState.value
        assertEquals(capturedFreq, stateDuringHold.detectedFrequency, 0.001f)
        assertEquals("E1", stateDuringHold.targetNote)
        assertTrue("Pitch should be held during silent frame within timeout window", stateDuringHold.isPitchHeld)

        // Advance time beyond pitchHoldMs (e.g. 4000L - 1000L = 3000ms > 2500ms hold timeout)
        mockTime = 4000L
        audioFlow.emit(silentBuffer)

        val stateAfterExpiration = testViewModel.uiState.value
        assertEquals(0f, stateAfterExpiration.detectedFrequency, 0.001f)
        assertFalse("Pitch hold should be cleared after timeout", stateAfterExpiration.isPitchHeld)

        testViewModel.stopListening()
    }

    @Test
    fun selectInstrumentMode_resetsPitchHoldState_whenPitchIsHeld() = runBlocking {
        var mockTime = 1000L
        val audioFlow = MutableSharedFlow<ShortArray>()

        val fakeAudioSource = object : AudioRecordSource() {
            override fun audioStream(): Flow<ShortArray> = audioFlow
        }

        val testViewModel = TunerViewModel(
            pitchDetector = BassPitchDetector(),
            audioRecordSource = fakeAudioSource,
            pitchHoldMs = 2500L,
            samplePeriodMs = 0L,
            ioDispatcher = testDispatcher,
            timeProvider = { mockTime }
        )

        testViewModel.updatePermission(true)
        testViewModel.startListening()

        // 1. Emit pitch to detect E1
        val e1Buffer = generateSineWaveShorts(41.20f)
        audioFlow.emit(e1Buffer)
        assertTrue(testViewModel.uiState.value.detectedFrequency > 0f)

        // 2. Emit silence to enter pitch hold state
        mockTime = 1500L
        val silentBuffer = ShortArray(8192) { 0 }
        audioFlow.emit(silentBuffer)
        assertTrue("Pitch should be held during silence", testViewModel.uiState.value.isPitchHeld)

        // 3. Switch instrument mode to GUITAR while pitch is held
        testViewModel.selectInstrumentMode(InstrumentMode.GUITAR)

        // 4. Verify pitch hold is reset, detected frequency cleared, and target note updated
        val stateAfterModeSwitch = testViewModel.uiState.value
        assertEquals(InstrumentMode.GUITAR, stateAfterModeSwitch.instrumentMode)
        assertEquals("E2", stateAfterModeSwitch.targetNote)
        assertEquals(82.41f, stateAfterModeSwitch.targetFrequency, 0.001f)
        assertEquals(0f, stateAfterModeSwitch.detectedFrequency, 0.001f)
        assertEquals(0f, stateAfterModeSwitch.centsOffset, 0.001f)
        assertFalse("Pitch hold should be reset when switching instrument mode", stateAfterModeSwitch.isPitchHeld)

        testViewModel.stopListening()
    }

    private fun generateSineWaveShorts(frequency: Float, sampleRate: Int = 44100, count: Int = 8192): ShortArray {
        val shorts = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val sample = (0.8 * sin(2.0 * PI * frequency * t) * 32767).toInt()
            shorts[i] = sample.toShort()
        }
        return shorts
    }
}
