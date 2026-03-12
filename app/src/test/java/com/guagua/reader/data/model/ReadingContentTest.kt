package com.guagua.reader.data.model

import org.junit.Test
import org.junit.Assert.*

class ReadingContentTest {

    @Test
    fun `ReadingContent should hold text and metadata`() {
        // Given
        val text = "这是一段测试文本"
        val source = "测试应用"

        // When
        val content = ReadingContent(
            id = "test-1",
            text = text,
            source = source,
            timestamp = System.currentTimeMillis()
        )

        // Then
        assertEquals("test-1", content.id)
        assertEquals(text, content.text)
        assertEquals(source, content.source)
        assertTrue(content.timestamp > 0)
    }

    @Test
    fun `ReadingContent should split into paragraphs`() {
        // Given
        val content = ReadingContent(
            id = "test-2",
            text = "第一段\n\n第二段\n\n第三段",
            source = "test",
            timestamp = 0L
        )

        // When
        val paragraphs = content.getParagraphs()

        // Then
        assertEquals(3, paragraphs.size)
        assertEquals("第一段", paragraphs[0])
        assertEquals("第二段", paragraphs[1])
        assertEquals("第三段", paragraphs[2])
    }
}
