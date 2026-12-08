package com.praxis.orbit.ui

import com.praxis.orbit.input.TextInputManager
import com.praxis.orbit.input.VoiceEvent
import com.praxis.orbit.input.VoiceInputController
import com.praxis.orbit.intelligence.MockSLMEngine
import com.praxis.orbit.models.InputMode
import com.praxis.orbit.models.ModelStatus
import com.praxis.orbit.models.OrbitScreen
import com.praxis.orbit.models.VoiceRecognitionState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class OrbitViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private class FakeVoiceInputController : VoiceInputController {
        var callback: ((VoiceEvent) -> Unit)? = null
        var stopped = false
        var released = false

        override fun startListening(onEvent: (VoiceEvent) -> Unit) {
            callback = onEvent
        }

        override fun stopListening() {
            stopped = true
            callback?.invoke(VoiceEvent.Stopped)
        }

        override fun release() {
            released = true
        }
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun initializesMockEngineToMockReady() = runTest {
        val voice = FakeVoiceInputController()
        val vm = OrbitViewModel(
            slmEngine = MockSLMEngine(),
            textInputManager = TextInputManager(),
            voiceInputController = voice
        )

        advanceUntilIdle()

        assertEquals(ModelStatus.MOCK_READY, vm.uiState.value.modelStatus)
        assertEquals(OrbitScreen.Home, vm.uiState.value.currentScreen)
    }

    @Test
    fun submitValidInputNavigatesToTaskPreview() = runTest {
        val voice = FakeVoiceInputController()
        val vm = OrbitViewModel(
            slmEngine = MockSLMEngine(),
            textInputManager = TextInputManager(),
            voiceInputController = voice
        )
        advanceUntilIdle()

        vm.onInputTextChanged("Revise Python for 45 minutes")
        vm.onSubmitInput()
        advanceUntilIdle()

        val state = vm.uiState.value
        assertEquals(OrbitScreen.TaskPreview, state.currentScreen)
        assertNotNull(state.lastTaskResponse)
        assertEquals(1, state.lastTaskResponse?.tasks?.size)

        vm.onNavigateHome()
        assertEquals(OrbitScreen.Home, vm.uiState.value.currentScreen)
    }

    @Test
    fun offlineSpeechUnavailableFallsBackToTextModePrivacySafe() = runTest {
        val voice = FakeVoiceInputController()
        val vm = OrbitViewModel(
            slmEngine = MockSLMEngine(),
            textInputManager = TextInputManager(),
            voiceInputController = voice
        )
        advanceUntilIdle()

        vm.startVoiceCapture()
        voice.callback?.invoke(VoiceEvent.OfflineUnavailable("No offline speech pack"))

        val state = vm.uiState.value
        assertEquals(InputMode.TEXT, state.inputMode)
        assertEquals(VoiceRecognitionState.UNAVAILABLE_OFFLINE, state.voiceState)
        assertEquals("No offline speech pack", state.voiceStatusMessage)
    }

    @Test
    fun voicePartialAndFinalTranscriptUpdatePreview() = runTest {
        val voice = FakeVoiceInputController()
        val vm = OrbitViewModel(
            slmEngine = MockSLMEngine(),
            textInputManager = TextInputManager(),
            voiceInputController = voice
        )
        advanceUntilIdle()

        vm.startVoiceCapture()
        voice.callback?.invoke(VoiceEvent.ListeningStarted)
        voice.callback?.invoke(VoiceEvent.PartialTranscript("Study Kotlin"))
        assertEquals("Study Kotlin", vm.uiState.value.previewText)

        voice.callback?.invoke(VoiceEvent.FinalTranscript("Study Kotlin for 1 hour"))
        assertEquals("Study Kotlin for 1 hour", vm.uiState.value.inputText)
        assertEquals(VoiceRecognitionState.IDLE, vm.uiState.value.voiceState)
    }

    @Test
    fun deniedMicPermissionKeepsTextInputActive() = runTest {
        val voice = FakeVoiceInputController()
        val vm = OrbitViewModel(
            slmEngine = MockSLMEngine(),
            textInputManager = TextInputManager(),
            voiceInputController = voice
        )
        advanceUntilIdle()

        vm.onMicPermissionResult(granted = false, shouldShowRationale = true)

        val state = vm.uiState.value
        assertFalse(state.micPermissionGranted)
        assertTrue(state.micPermissionRationaleNeeded)
        assertEquals(VoiceRecognitionState.PERMISSION_DENIED, state.voiceState)
        assertEquals(InputMode.TEXT, state.inputMode)
    }
}
