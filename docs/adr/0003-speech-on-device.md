# 0003 · Dictation through the on-device recognizer

iOS transcribes the spoken reason on device. Android's `SpeechRecognizer` is a system service that may be backed by a cloud recognizer.

**Decision:** prefer `SpeechRecognizer.createOnDeviceSpeechRecognizer` when the device has one (Android 12+), otherwise use the system recognizer with `EXTRA_PREFER_OFFLINE` (`app/src/main/java/io/github/dasomji/impulsemirror/reflection/SpeechInput.kt#start`). The app itself has no `INTERNET` permission (`scripts/check.sh` guards the merged manifests). The microphone permission is asked only on the first tap of the mic; denying it leaves typing and the guided buttons.

**Limitation:** on devices without an on-device model, the system speech service may still process audio online; that is the speech service's behaviour, not this app's.
