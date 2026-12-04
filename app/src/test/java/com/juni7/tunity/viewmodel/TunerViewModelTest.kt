package com.juni7.tunity.viewmodel

import com.juni7.tunity.audio.AudioRecordSource
import com.juni7.tunity.audio.BassPitchDetector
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
