package com.guagua.reader.player

import com.guagua.reader.data.model.PlaybackState
import com.guagua.reader.data.model.ReadingContent
import com.guagua.reader.tts.TTSEngine
import com.guagua.reader.tts.TTSConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class PlaybackController(private val ttsEngine: TTSEngine) {

    private val controllerScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private val _playbackState = MutableStateFlow<PlaybackState>(PlaybackState.Idle)
    val playbackState: StateFlow<PlaybackState> = _playbackState.asStateFlow()

    private val _currentContent = MutableStateFlow<ReadingContent?>(null)
    val currentContent: StateFlow<ReadingContent?> = _currentContent.asStateFlow()

    private val _currentParagraphIndex = MutableStateFlow(0)
    val currentParagraphIndex: StateFlow<Int> = _currentParagraphIndex.asStateFlow()

    private var paragraphs: List<String> = emptyList()
    private var isPaused = false

    fun setContent(content: ReadingContent) {
        _currentContent.value = content
        paragraphs = content.getParagraphs()
        _currentParagraphIndex.value = 0
    }

    fun play() {
        val content = _currentContent.value ?: return

        if (isPaused) {
            // Resume
            isPaused = false
            _playbackState.value = PlaybackState.Playing(_currentParagraphIndex.value)
            playCurrentParagraph()
        } else {
            // Start from beginning
            _playbackState.value = PlaybackState.Playing(0)
            playParagraphs()
        }
    }

    fun pause() {
        isPaused = true
        ttsEngine.pause()
        _playbackState.value = PlaybackState.Paused(_currentParagraphIndex.value)
    }

    fun stop() {
        isPaused = false
        ttsEngine.stop()
        _playbackState.value = PlaybackState.Idle
        _currentParagraphIndex.value = 0
    }

    fun next() {
        if (_currentParagraphIndex.value < paragraphs.size - 1) {
            _currentParagraphIndex.value++
            playCurrentParagraph()
        }
    }

    fun previous() {
        if (_currentParagraphIndex.value > 0) {
            _currentParagraphIndex.value--
            playCurrentParagraph()
        }
    }

    fun setSpeed(speed: Float) {
        ttsEngine.setSpeechRate(speed)
    }

    fun setPitch(pitch: Float) {
        ttsEngine.setPitch(pitch)
    }

    private fun playParagraphs() {
        _currentParagraphIndex.value = 0
        playCurrentParagraph()

        // Auto-advance to next paragraph
        controllerScope.launch {
            ttsEngine.isSpeaking.collect { isSpeaking ->
                if (!isSpeaking && _playbackState.value.isPlaying && !isPaused) {
                    if (_currentParagraphIndex.value < paragraphs.size - 1) {
                        next()
                    } else {
                        _playbackState.value = PlaybackState.Idle
                    }
                }
            }
        }
    }

    private fun playCurrentParagraph() {
        if (_currentParagraphIndex.value < paragraphs.size) {
            val paragraph = paragraphs[_currentParagraphIndex.value]
            ttsEngine.speak(paragraph, "paragraph_$_currentParagraphIndex.value")
            _playbackState.value = PlaybackState.Playing(_currentParagraphIndex.value)
        }
    }

    fun getCurrentParagraph(): String? {
        return paragraphs.getOrNull(_currentParagraphIndex.value)
    }

    fun getTotalParagraphs(): Int = paragraphs.size
}
