package com.guagua.reader.integration

import com.guagua.reader.data.model.ReadingContent
import com.guagua.reader.data.repository.ContentRepository
import org.junit.Test
import org.junit.Assert.*

class ReaderFlowTest {

    @Test
    fun `content repository should store and retrieve content`() {
        // Given
        val repository = ContentRepository.getInstance()
        val content = ReadingContent(
            id = "test-1",
            text = "测试内容",
            source = "test",
            timestamp = System.currentTimeMillis()
        )

        // When
        repository.setCurrentContent(content)
        val retrieved = repository.getCurrentContentOrNull()

        // Then
        assertEquals(content.id, retrieved?.id)
        assertEquals(content.text, retrieved?.text)
    }

    @Test
    fun `reading content should split into sentences`() {
        // Given
        val content = ReadingContent(
            id = "test-2",
            text = "这是第一句话。这是第二句话！这是第三句话？",
            source = "test",
            timestamp = 0L
        )

        // When
        val sentences = content.getSentences()

        // Then
        assertEquals(3, sentences.size)
    }
}
