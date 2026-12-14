package io.github.dasomji.impulsemirror.reflection

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Tap-to-speak dictation. Prefers the on-device recognizer (Android 12+) so the words never leave the phone,
 * and asks the system recognizer to stay offline otherwise (docs/adr/0003-speech-on-device.md).
 */
class SpeechInput(private val context: Context, private val onText: (String) -> Unit) {
    enum class State { Idle, Listening, Transcribing, NothingHeard }

    var state by mutableStateOf(State.Idle)
        private set

    private var recognizer: SpeechRecognizer? = null

    val isAvailable: Boolean
        get() = (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && SpeechRecognizer.isOnDeviceRecognitionAvailable(context)) ||
            SpeechRecognizer.isRecognitionAvailable(context)

    fun start() {
        stop()
        val r = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && SpeechRecognizer.isOnDeviceRecognitionAvailable(context)) {
            SpeechRecognizer.createOnDeviceSpeechRecognizer(context)
        } else {
            SpeechRecognizer.createSpeechRecognizer(context)
        }
        recognizer = r
        r.setRecognitionListener(listener)
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
            .putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 2500L)
        state = State.Listening
        r.startListening(intent)
    }

    /** Stop listening and let the recognizer deliver what it heard. */
    fun finish() {
        if (state == State.Listening) {
            state = State.Transcribing
            recognizer?.stopListening()
        }
    }

    fun stop() {
        recognizer?.destroy()
        recognizer = null
        if (state != State.NothingHeard) state = State.Idle
    }

    fun clearNotice() {
        if (state == State.NothingHeard) state = State.Idle
    }

    private val listener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) = Unit

        override fun onBeginningOfSpeech() = Unit

        override fun onRmsChanged(rmsdB: Float) = Unit

        override fun onBufferReceived(buffer: ByteArray?) = Unit

        override fun onEndOfSpeech() {
            state = State.Transcribing
        }

        override fun onError(error: Int) {
            state = State.NothingHeard
            recognizer?.destroy()
            recognizer = null
        }

        override fun onResults(results: Bundle?) {
            val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
            recognizer?.destroy()
            recognizer = null
            if (text.isBlank()) {
                state = State.NothingHeard
            } else {
                state = State.Idle
                onText(text)
            }
        }

        override fun onPartialResults(partialResults: Bundle?) = Unit

        override fun onEvent(eventType: Int, params: Bundle?) = Unit
    }
}
