package io.github.dasomji.impulsemirror.reflection

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Tap-to-speak dictation (docs/adr/0003-speech-on-device.md). Tries, in order: the on-device recognizer
 * (Android 12+, words never leave the phone), the system recognizer asked to stay offline, and finally the
 * system's own voice-typing dialog. A phone that advertises an on-device recognizer often hasn't downloaded
 * the language pack yet; that and every other engine failure moves on to the next engine instead of
 * pretending nothing was heard. Once an engine fails, later taps skip it for the rest of the process.
 */
class SpeechInput(private val context: Context, private val onText: (String) -> Unit) {
    enum class State {
        Idle,
        Listening,
        Transcribing,
        NothingHeard,

        /** The in-app engines failed: the screen should open [dialogIntent]. */
        UseSystemDialog,

        /** No engine on this phone can take dictation. */
        Unavailable
    }

    private enum class Engine { OnDevice, System }

    var state by mutableStateOf(State.Idle)
        private set

    private var recognizer: SpeechRecognizer? = null

    /** The recognizer asked to fetch a language pack; kept alive until the screen goes, so the queued request can run. */
    private var downloader: SpeechRecognizer? = null
    private var remaining: List<Engine> = emptyList()
    private var current: Engine? = null

    private val onDeviceAvailable: Boolean
        get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && SpeechRecognizer.isOnDeviceRecognitionAvailable(context)

    private val dialogAvailable: Boolean
        get() = dialogIntent().resolveActivity(context.packageManager) != null

    val isAvailable: Boolean
        get() = onDeviceAvailable || SpeechRecognizer.isRecognitionAvailable(context) || dialogAvailable

    fun start() {
        stop()
        state = State.Idle
        remaining = buildList {
            if (Engine.OnDevice !in failed && onDeviceAvailable) add(Engine.OnDevice)
            if (Engine.System !in failed && SpeechRecognizer.isRecognitionAvailable(context)) add(Engine.System)
        }
        next()
    }

    /** Stop listening and let the recognizer deliver what it heard. */
    fun finish() {
        if (state == State.Listening) {
            state = State.Transcribing
            recognizer?.stopListening()
        }
    }

    fun stop() {
        // End the session synchronously: a callback already queued by the old recognizer must not start another.
        remaining = emptyList()
        current = null
        release()
        if (state == State.Listening || state == State.Transcribing) state = State.Idle
    }

    /** The screen is gone: also let go of a pending language-pack request. */
    fun dispose() {
        stop()
        downloader?.let { runCatching { it.destroy() } }
        downloader = null
    }

    fun clearNotice() {
        if (state == State.NothingHeard || state == State.Unavailable) state = State.Idle
    }

    /** The screen launched the voice-typing dialog. */
    fun dialogOpened() {
        if (state == State.UseSystemDialog) state = State.Transcribing
    }

    /** What the voice-typing dialog returned; null when it was cancelled or failed. */
    fun dialogResult(text: String?) {
        if (text.isNullOrBlank()) {
            state = State.NothingHeard
        } else {
            state = State.Idle
            onText(text)
        }
    }

    fun dialogIntent(): Intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
        .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        .putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
        .putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)

    private fun next() {
        release()
        val engine = remaining.firstOrNull()
        if (engine == null) {
            current = null
            state = if (dialogAvailable) State.UseSystemDialog else State.Unavailable
            return
        }
        remaining = remaining.drop(1)
        current = engine
        val r = runCatching {
            if (engine == Engine.OnDevice && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                SpeechRecognizer.createOnDeviceSpeechRecognizer(context)
            } else {
                SpeechRecognizer.createSpeechRecognizer(context)
            }
        }.getOrNull()
        if (r == null) {
            failed += engine
            next()
            return
        }
        recognizer = r
        r.setRecognitionListener(Listener(r))
        state = State.Listening
        runCatching { r.startListening(listenIntent()) }.onFailure {
            Log.w(TAG, "$engine could not start", it)
            failed += engine
            next()
        }
    }

    private fun listenIntent() = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
        .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        .putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
        // Google's speech services read this as an Int, although the platform documents a long.
        .putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, SILENCE_MILLIS)

    private fun release() {
        recognizer?.let { runCatching { it.destroy() } }
        recognizer = null
    }

    private fun onEngineError(error: Int) {
        val engine = current
        Log.w(TAG, "$engine error $error")
        val userSilent = error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT
        val stoppedByUser = error == SpeechRecognizer.ERROR_CLIENT && state == State.Transcribing
        if (userSilent || stoppedByUser) {
            release()
            state = State.NothingHeard
            return
        }
        if (engine == Engine.OnDevice && error in LANGUAGE_ERRORS) {
            // Offer the missing pack once per process (the system asks the user), so the private engine works next time.
            val r = recognizer
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !downloadOffered && r != null && downloader == null) {
                downloadOffered = true
                // The request is queued; destroying this recognizer now would crash it (Android 13). Hand it over.
                if (runCatching { r.triggerModelDownload(listenIntent()) }.isSuccess) {
                    downloader = r
                    recognizer = null
                }
            }
        } else if (engine != null) {
            failed += engine
        }
        // The language pack may arrive later; skip on-device only for this tap.
        next()
    }

    /** Callbacks for one recognizer; anything it reports after it stopped being the current one is dropped. */
    private inner class Listener(private val owner: SpeechRecognizer) : RecognitionListener {
        private val live: Boolean get() = owner === recognizer

        override fun onReadyForSpeech(params: Bundle?) = Unit

        override fun onBeginningOfSpeech() = Unit

        override fun onRmsChanged(rmsdB: Float) = Unit

        override fun onBufferReceived(buffer: ByteArray?) = Unit

        override fun onEndOfSpeech() {
            if (live) state = State.Transcribing
        }

        override fun onError(error: Int) {
            if (live) onEngineError(error)
        }

        override fun onResults(results: Bundle?) {
            if (!live) return
            val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
            release()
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

    companion object {
        private const val TAG = "SpeechInput"
        private const val SILENCE_MILLIS = 2500
        private val LANGUAGE_ERRORS = setOf(SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED, SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE)

        /** Engines that failed for reasons other than a missing language pack; skipped until the process ends. */
        private val failed = mutableSetOf<Engine>()
        private var downloadOffered = false
    }
}
