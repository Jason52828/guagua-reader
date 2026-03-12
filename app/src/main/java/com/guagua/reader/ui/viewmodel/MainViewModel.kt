package com.guagua.reader.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.guagua.reader.data.model.PlaybackState
import com.guagua.reader.data.repository.ContentRepository
import com.guagua.reader.player.PlaybackController
import com.guagua.reader.tts.TTSEngine
import com.guagua.reader.tts.TTSConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class MainViewModel(
    private val contentRepository: ContentRepository,
    private val playbackController: PlaybackController,
    private val ttsEngine: TTSEngine
) : ViewModel() {

    private val _uiState = MutableStateFlow(UiState())
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    init {
        observePlaybackState()
        observeTTSReady()
    }

    private fun observePlaybackState() {
        viewModelScope.launch {
            playbackController.playbackState.collect { state ->
                _uiState.value = _uiState.value.copy(
                    playbackState = state,
                    isPlaying = state is PlaybackState.Playing,
                    isPaused = state is PlaybackState.Paused
                )
            }
        }
    }

    private fun observeTTSReady() {
        viewModelScope.launch {
            ttsEngine.isReady.collect { isReady ->
                _uiState.value = _uiState.value.copy(isTTSReady = isReady)
            }
        }
    }

    fun startReading(text: String, source: String = "unknown") {
        val content = com.guagua.reader.data.model.ReadingContent(
            id = com.guagua.reader.data.model.ReadingContent.createId(),
            text = text,
            source = source,
            timestamp = System.currentTimeMillis()
        )

        contentRepository.setCurrentContent(content)
        playbackController.setContent(content)
        playbackController.play()
    }

    fun pauseReading() {
        playbackController.pause()
    }

    fun resumeReading() {
        playbackController.play()
    }

    fun stopReading() {
        playbackController.stop()
    }

    fun setSpeechRate(rate: Float) {
        playbackController.setSpeed(rate)
        _uiState.value = _uiState.value.copy(speechRate = rate)
    }

    fun setPitch(pitch: Float) {
        playbackController.setPitch(pitch)
        _uiState.value = _uiState.value.copy(pitch = pitch)
    }

    data class UiState(
        val playbackState: PlaybackState = PlaybackState.Idle,
        val isPlaying: Boolean = false,
        val isPaused: Boolean = false,
        val isTTSReady: Boolean = false,
        val speechRate: Float = 1.0f,
        val pitch: Float = 1.0f
    )
}
