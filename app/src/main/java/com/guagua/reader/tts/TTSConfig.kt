package com.guagua.reader.tts

data class TTSConfig(
    val speechRate: Float = 1.0f,
    val pitch: Float = 1.0f,
    val language: String = "zh-CN",
    val voiceName: String? = null,
    val useVoiceCloning: Boolean = false
) {
    companion object {
        val DEFAULT = TTSConfig()

        fun fast() = TTSConfig(speechRate = 1.5f)
        fun slow() = TTSConfig(speechRate = 0.75f)
        fun highPitch() = TTSConfig(pitch = 1.3f)
        fun lowPitch() = TTSConfig(pitch = 0.8f)
    }
}
