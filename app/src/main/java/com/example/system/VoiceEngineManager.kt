package com.example.system

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.media.PlaybackParams
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale
import kotlin.math.PI
import kotlin.math.sin

private const val TAG = "VoiceEngineManager"

class VoiceEngineManager(private val context: Context) : TextToSpeech.OnInitListener {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(Dispatchers.Main)

    private var tts: TextToSpeech? = null
    private var ttsReady = false

    private var speechRecognizer: SpeechRecognizer? = null
    private var mediaRecorder: MediaRecorder? = null
    private var activeRecordingFile: File? = null
    private var recordTimerJob: Job? = null

    private var voicePlayer: MediaPlayer? = null
    private var musicPlayer: MediaPlayer? = null
    private var ambientTrack: AudioTrack? = null
    private var musicProgressJob: Job? = null

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _rmsAmplitude = MutableStateFlow(0f)
    val rmsAmplitude: StateFlow<Float> = _rmsAmplitude.asStateFlow()

    private val _partialTranscript = MutableStateFlow("")
    val partialTranscript: StateFlow<String> = _partialTranscript.asStateFlow()

    private val _isRecordingSample = MutableStateFlow(false)
    val isRecordingSample: StateFlow<Boolean> = _isRecordingSample.asStateFlow()

    private val _recordingSeconds = MutableStateFlow(0)
    val recordingSeconds: StateFlow<Int> = _recordingSeconds.asStateFlow()

    private val _musicPlaying = MutableStateFlow(false)
    val musicPlaying: StateFlow<Boolean> = _musicPlaying.asStateFlow()

    private val _musicPositionMs = MutableStateFlow(0)
    val musicPositionMs: StateFlow<Int> = _musicPositionMs.asStateFlow()

    private val _musicDurationMs = MutableStateFlow(180_000)
    val musicDurationMs: StateFlow<Int> = _musicDurationMs.asStateFlow()

    init {
        tts = TextToSpeech(appContext, this)
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            ttsReady = true
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    _isSpeaking.value = true
                }

                override fun onDone(utteranceId: String?) {
                    _isSpeaking.value = false
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    _isSpeaking.value = false
                }
            })
        }
    }

    fun startSpeechRecognition(
        language: String,
        onResult: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        stopSpeaking()
        if (!SpeechRecognizer.isRecognitionAvailable(appContext)) {
            onError("Speech recognition service is not available on this device.")
            return
        }

        speechRecognizer?.destroy()
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(appContext).apply {
            setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    _isListening.value = true
                    _partialTranscript.value = ""
                }

                override fun onBeginningOfSpeech() {}

                override fun onRmsChanged(rmsdB: Float) {
                    _rmsAmplitude.value = ((rmsdB + 2f) / 12f).coerceIn(0.05f, 1f)
                }

                override fun onBufferReceived(buffer: ByteArray?) {}

                override fun onEndOfSpeech() {
                    _isListening.value = false
                    _rmsAmplitude.value = 0f
                }

                override fun onError(error: Int) {
                    _isListening.value = false
                    _rmsAmplitude.value = 0f
                    val msg = when (error) {
                        SpeechRecognizer.ERROR_NO_MATCH -> "Kuch sunai nahi diya, dobara bolein."
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Listening timed out."
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission required."
                        else -> "Speech recognition error ($error)."
                    }
                    onError(msg)
                }

                override fun onResults(results: Bundle?) {
                    _isListening.value = false
                    _rmsAmplitude.value = 0f
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val text = matches?.firstOrNull().orEmpty()
                    if (text.isNotBlank()) {
                        _partialTranscript.value = text
                        onResult(text)
                    } else {
                        onError("No speech recognized.")
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val text = partialResults
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull().orEmpty()
                    if (text.isNotBlank()) _partialTranscript.value = text
                }

                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
        }

        val localeTag = when (language) {
            "Urdu" -> "ur-PK"
            "Roman Urdu" -> "en-PK"
            else -> "en-US"
        }

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, localeTag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
        }
        speechRecognizer?.startListening(intent)
    }

    fun stopSpeechRecognition() {
        speechRecognizer?.stopListening()
        _isListening.value = false
        _rmsAmplitude.value = 0f
    }

    fun speakWithSystemTts(
        text: String,
        language: String,
        speed: Float,
        pitch: Float
    ) {
        stopSpeaking()
        if (!ttsReady) return
        val locale = if (language == "Urdu") Locale("ur", "PK") else Locale.US
        val res = tts?.setLanguage(locale)
        if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
            tts?.setLanguage(Locale.US)
        }
        tts?.setSpeechRate(speed.coerceIn(0.5f, 2.0f))
        tts?.setPitch(pitch.coerceIn(0.5f, 2.0f))
        _isSpeaking.value = true
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "aladeen_tts_${System.currentTimeMillis()}")
    }

    fun playAudioFile(
        file: File,
        speed: Float = 1.0f,
        pitch: Float = 1.0f,
        onComplete: () -> Unit = {}
    ) {
        stopSpeaking()
        try {
            voicePlayer = MediaPlayer().apply {
                setDataSource(file.absolutePath)
                prepare()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    playbackParams = PlaybackParams()
                        .setSpeed(speed.coerceIn(0.5f, 2.0f))
                        .setPitch(pitch.coerceIn(0.5f, 2.0f))
                }
                setOnCompletionListener {
                    _isSpeaking.value = false
                    onComplete()
                }
                _isSpeaking.value = true
                start()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Audio playback failed", e)
            _isSpeaking.value = false
        }
    }

    fun stopSpeaking() {
        tts?.stop()
        voicePlayer?.runCatching {
            if (isPlaying) stop()
            release()
        }
        voicePlayer = null
        _isSpeaking.value = false
    }

    fun startRecordingSample(label: String): Result<File> {
        return try {
            stopRecordingSample()
            val dir = File(appContext.filesDir, "voice_samples").apply { mkdirs() }
            val file = File(dir, "sample_${System.currentTimeMillis()}.m4a")
            val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(appContext)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            recorder.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioSamplingRate(44100)
                setAudioEncodingBitRate(128000)
                setOutputFile(file.absolutePath)
                prepare()
                start()
            }
            mediaRecorder = recorder
            activeRecordingFile = file
            _isRecordingSample.value = true
            _recordingSeconds.value = 0

            recordTimerJob = scope.launch {
                val start = System.currentTimeMillis()
                while (isActive && _isRecordingSample.value) {
                    _recordingSeconds.value = ((System.currentTimeMillis() - start) / 1000L).toInt()
                    val amp = runCatching { mediaRecorder?.maxAmplitude ?: 0 }.getOrDefault(0)
                    _rmsAmplitude.value = (amp / 18000f).coerceIn(0.05f, 1f)
                    delay(100)
                }
            }
            Result.success(file)
        } catch (e: Exception) {
            _isRecordingSample.value = false
            Result.failure(e)
        }
    }

    fun stopRecordingSample(): Pair<File, Int>? {
        recordTimerJob?.cancel()
        recordTimerJob = null
        val secs = _recordingSeconds.value.coerceAtLeast(1)
        _isRecordingSample.value = false
        _rmsAmplitude.value = 0f

        val recorder = mediaRecorder
        val file = activeRecordingFile
        mediaRecorder = null
        activeRecordingFile = null

        return try {
            recorder?.stop()
            recorder?.release()
            if (file != null && file.exists() && file.length() > 0L) file to secs else null
        } catch (e: Exception) {
            Log.e(TAG, "Stop recording error", e)
            recorder?.release()
            null
        }
    }

    fun copyUriToVoiceSample(uri: Uri): Result<File> {
        return try {
            val dir = File(appContext.filesDir, "voice_samples").apply { mkdirs() }
            val dest = File(dir, "upload_${System.currentTimeMillis()}.m4a")
            appContext.contentResolver.openInputStream(uri)?.use { input ->
                dest.outputStream().use { output -> input.copyTo(output) }
            } ?: return Result.failure(IllegalStateException("Unable to read selected audio file."))
            Result.success(dest)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- Music Player (Local Audio + Ambient Focus Synth) ---
    fun playMusicUri(uri: Uri) {
        stopMusic()
        try {
            musicPlayer = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                )
                setDataSource(appContext, uri)
                prepare()
                _musicDurationMs.value = duration.coerceAtLeast(1000)
                setOnCompletionListener {
                    _musicPlaying.value = false
                    _musicPositionMs.value = 0
                }
                start()
                _musicPlaying.value = true
            }
            startMusicProgressLoop()
        } catch (e: Exception) {
            Log.e(TAG, "Music playback failed", e)
        }
    }

    fun playAmbientFocusTone(frequencyHz: Double = 220.0) {
        stopMusic()
        val sampleRate = 22050
        val count = sampleRate * 2
        val samples = ShortArray(count) { i ->
            val angle = 2.0 * PI * i * frequencyHz / sampleRate
            val harmonic = sin(angle) * 0.55 + sin(angle * 1.5) * 0.25
            (harmonic * Short.MAX_VALUE * 0.25).toInt().toShort()
        }
        try {
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(samples.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(samples, 0, samples.size)
            track.setLoopPoints(0, samples.size, -1)
            track.play()
            ambientTrack = track
            _musicDurationMs.value = 180_000
            _musicPositionMs.value = 0
            _musicPlaying.value = true
            startAmbientProgressLoop()
        } catch (e: Exception) {
            Log.e(TAG, "Ambient synth failed", e)
        }
    }

    fun toggleMusicPauseResume() {
        val mp = musicPlayer
        if (mp != null) {
            if (mp.isPlaying) {
                mp.pause()
                _musicPlaying.value = false
            } else {
                mp.start()
                _musicPlaying.value = true
            }
            return
        }
        val at = ambientTrack
        if (at != null) {
            if (_musicPlaying.value) {
                at.pause()
                _musicPlaying.value = false
            } else {
                at.play()
                _musicPlaying.value = true
            }
        }
    }

    fun seekMusicTo(ms: Int) {
        musicPlayer?.seekTo(ms.coerceIn(0, _musicDurationMs.value))
        _musicPositionMs.value = ms.coerceIn(0, _musicDurationMs.value)
    }

    fun stopMusic() {
        musicProgressJob?.cancel()
        musicProgressJob = null
        musicPlayer?.runCatching {
            if (isPlaying) stop()
            release()
        }
        musicPlayer = null
        ambientTrack?.runCatching {
            stop()
            release()
        }
        ambientTrack = null
        _musicPlaying.value = false
        _musicPositionMs.value = 0
    }

    private fun startMusicProgressLoop() {
        musicProgressJob?.cancel()
        musicProgressJob = scope.launch {
            while (isActive) {
                val mp = musicPlayer ?: break
                if (mp.isPlaying) {
                    _musicPositionMs.value = mp.currentPosition
                }
                delay(400)
            }
        }
    }

    private fun startAmbientProgressLoop() {
        musicProgressJob?.cancel()
        musicProgressJob = scope.launch {
            while (isActive) {
                if (_musicPlaying.value) {
                    val next = _musicPositionMs.value + 500
                    _musicPositionMs.value = if (next >= _musicDurationMs.value) 0 else next
                }
                delay(500)
            }
        }
    }

    fun release() {
        stopSpeechRecognition()
        stopSpeaking()
        stopRecordingSample()
        stopMusic()
        speechRecognizer?.destroy()
        tts?.shutdown()
    }
}
