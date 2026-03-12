package com.guagua.reader.tts

import org.junit.Test
import org.junit.Assert.*

class TTSConfigTest {

    @Test
    fun `TTSConfig should have default values`() {
        // Given
        val config = TTSConfig()

        // Then
        assertEquals(1.0f, config.speechRate, 0.01f)
        assertEquals(1.0f, config.pitch, 0.01f)
        assertEquals("zh-CN", config.language)
        assertFalse(config.useVoiceCloning)
    }

    @Test
    fun `TTSConfig should create custom config`() {
        // Given
        val config = TTSConfig(
            speechRate = 1.5f,
            pitch = 1.2f,
            language = "en-US"
        )

        // Then
        assertEquals(1.5f, config.speechRate, 0.01f)
        assertEquals(1.2f, config.pitch, 0.01f)
        assertEquals("en-US", config.language)
    }
}
