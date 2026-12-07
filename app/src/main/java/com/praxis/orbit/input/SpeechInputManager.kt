package com.praxis.orbit.input

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import java.util.Locale

sealed interface VoiceEvent {
    data object ListeningStarted : VoiceEvent
    data class PartialTranscript(val text: String) : VoiceEvent
    data class FinalTranscript(val text: String) : VoiceEvent
    data class OfflineUnavailable(val message: String) : VoiceEvent
    data class Error(val message: String) : VoiceEvent
    data object Stopped : VoiceEvent
}

interface VoiceInputController {
    fun startListening(onEvent: (VoiceEvent) -> Unit)
    fun stopListening()
    fun release()
}

/**
 * Privacy-first Android speech input controller.
 * Only uses on-device speech recognition (API 31+); never falls back silently to cloud audio upload.
 */
class SpeechInputManager(
    private val context: Context
) : VoiceInputController {

    private var recognizer: SpeechRecognizer? = null
    private var listenerCallback: ((VoiceEvent) -> Unit)? = null

    override fun startListening(onEvent: (VoiceEvent) -> Unit) {
        listenerCallback = onEvent

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            onEvent(
                VoiceEvent.OfflineUnavailable(
                    "On-device offline speech recognition requires Android 12 or newer. " +
                        "Orbit will not upload audio to the cloud — please type your task below."
                )
            )
            return
        }

        if (!SpeechRecognizer.isOnDeviceRecognitionAvailable(context)) {
            onEvent(
                VoiceEvent.OfflineUnavailable(
                    "Offline speech recognition pack is not available on this phone. " +
                        "To protect your privacy, Orbit never sends audio to the cloud — please use text input."
                )
            )
            return
        }

        releaseRecognizerOnly()

        val activeRecognizer = SpeechRecognizer.createOnDeviceSpeechRecognizer(context)
        recognizer = activeRecognizer
        activeRecognizer.setRecognitionListener(createRecognitionListener())

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault().toLanguageTag())
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
        }

        try {
            activeRecognizer.startListening(intent)
            onEvent(VoiceEvent.ListeningStarted)
        } catch (ex: SecurityException) {
            releaseRecognizerOnly()
            onEvent(VoiceEvent.Error("Microphone access was denied by the system."))
        } catch (ex: Exception) {
            releaseRecognizerOnly()
            onEvent(VoiceEvent.Error("Unable to start voice input on this device."))
        }
    }

    override fun stopListening() {
        try {
            recognizer?.stopListening()
        } catch (_: Exception) {
            // Safe stop guard if recognizer is already torn down.
        }
        listenerCallback?.invoke(VoiceEvent.Stopped)
    }

    override fun release() {
        releaseRecognizerOnly()
        listenerCallback = null
    }

    private fun releaseRecognizerOnly() {
        try {
            recognizer?.destroy()
        } catch (_: Exception) {
            // Ignore teardown errors from vendor speech services.
        } finally {
            recognizer = null
        }
    }

    private fun createRecognitionListener(): RecognitionListener {
        return object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) = Unit

            override fun onBeginningOfSpeech() = Unit

            override fun onRmsChanged(rmsdB: Float) = Unit

            override fun onBufferReceived(buffer: ByteArray?) = Unit

            override fun onEndOfSpeech() = Unit

            override fun onError(error: Int) {
                val message = mapSpeechError(error)
                releaseRecognizerOnly()
                listenerCallback?.invoke(VoiceEvent.Error(message))
            }

            override fun onResults(results: Bundle?) {
                val transcript = results
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                    .orEmpty()

                releaseRecognizerOnly()
                if (transcript.isNotEmpty()) {
                    listenerCallback?.invoke(VoiceEvent.FinalTranscript(transcript))
                } else {
                    listenerCallback?.invoke(VoiceEvent.Error("No speech was detected. Try again or type your task."))
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val partial = partialResults
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                    .orEmpty()
                if (partial.isNotEmpty()) {
                    listenerCallback?.invoke(VoiceEvent.PartialTranscript(partial))
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) = Unit
        }
    }

    private fun mapSpeechError(code: Int): String {
        return when (code) {
            SpeechRecognizer.ERROR_AUDIO -> "Microphone audio error. Check that no other app is recording."
            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission is required for voice input."
            SpeechRecognizer.ERROR_NO_MATCH -> "Didn't catch that. Please try speaking again or type your task."
            SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Listening timed out with no speech detected."
            SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Speech recognizer is busy. Please wait a moment and retry."
            SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED,
            SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE -> "Current language is not available for offline speech recognition."
            SpeechRecognizer.ERROR_CANNOT_CHECK_SUPPORT -> "Unable to verify offline speech support on this device."
            else -> "Voice recognition failed (code $code). Please use text input."
        }
    }
}
