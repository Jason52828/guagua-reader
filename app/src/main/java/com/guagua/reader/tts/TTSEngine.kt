package com.guagua.reader.tts

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

class TTSEngine(context: Context) : TextToSpeech.OnInitListener {

    private val tts = TextToSpeech(context, this)
    private val _isReady = MutableStateFlow(false)
    val isReady: StateFlow<Boolean> = _isReady.asStateFlow()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private var config: TTSConfig = TTSConfig.DEFAULT

    private val utteranceListener = object : UtteranceProgressListener() {
        override fun onStart(utteranceId: String?) {
            _isSpeaking.value = true
        }

        override fun onDone(utteranceId: String?) {
            _isSpeaking.value = false
        }

        override fun onError(utteranceId: String?) {
            _isSpeaking.value = false
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts.language = Locale.CHINA
            tts.setOnUtteranceProgressListener(utteranceListener)
            _isReady.value = true
        }
    }

    fun speak(text: String, utteranceId: String = "utterance_$text") {
        if (_isReady.value) {
            tts.setSpeechRate(config.speechRate)
            tts.setPitch(config.pitch)

            tts.speak(
                text,
                TextToSpeech.QUEUE_ADD,
                null,
                utteranceId
            )
        }
    }

    fun speakParagraphs(paragraphs: List<String>, onParagraphComplete: (Int) -> Unit) {
        if (!_isReady.value) return

        paragraphs.forEachIndexed { index, paragraph ->
            tts.speak(
                paragraph,
                TextToSpeech.QUEUE_ADD,
                null,
                "paragraph_$index"
            )
        }
    }

    fun pause() {
        tts.stop()
        _isSpeaking.value = false
    }

    fun resume() {
        // TTS doesn't have native resume, need to track position
        _isSpeaking.value = true
    }

    fun stop() {
        tts.stop()
        _isSpeaking.value = false
    }

    fun setConfig(newConfig: TTSConfig) {
        this.config = newConfig
        if (_isReady.value) {
            tts.setSpeechRate(newConfig.speechRate)
            tts.setPitch(newConfig.pitch)
            newConfig.voiceName?.let { voiceName ->
                tts.voices.find { it.name == voiceName }?.let { voice ->
                    tts.voice = voice
                }
            }
        }
    }

    fun setSpeechRate(rate: Float) {
        config = config.copy(speechRate = rate)
        if (_isReady.value) {
            tts.setSpeechRate(rate)
        }
    }

    fun setPitch(pitch: Float) {
        config = config.copy(pitch = pitch)
        if (_isReady.value) {
            tts.setPitch(pitch)
        }
    }

    fun shutdown() {
        tts.shutdown()
    }

    fun getAvailableVoices(): List<VoiceInfo> {
        return tts.voices.map { voice ->
            VoiceInfo(
                name = voice.name,
                locale = voice.locale.toString(),
                quality = "normal",  // Android Voice API doesn't expose quality info
                isNetworkConnectionRequired = voice.isNetworkConnectionRequired
            )
        }
    }

    data class VoiceInfo(
        val name: String,
        val locale: String,
        val quality: String,
        val isNetworkConnectionRequired: Boolean
    )
}
