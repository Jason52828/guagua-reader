package com.guagua.reader.data.model

sealed class PlaybackState {
    data object Idle : PlaybackState()
    data object Loading : PlaybackState()
    data class Playing(val currentPosition: Int) : PlaybackState()
    data class Paused(val currentPosition: Int) : PlaybackState()
    data object Error : PlaybackState()

    val isPlaying: Boolean
        get() = this is Playing

    val isPaused: Boolean
        get() = this is Paused

    val isIdle: Boolean
        get() = this is Idle
}
