package com.guagua.reader.data.model

data class ReadingContent(
    val id: String,
    val text: String,
    val source: String,
    val timestamp: Long
) {
    fun getParagraphs(): List<String> {
        return text.split("\n\n")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
    }

    fun getSentences(): List<String> {
        return text.split(Regex("[。！？.!?]"))
            .map { it.trim() }
            .filter { it.isNotEmpty() }
    }

    companion object {
        fun createId(): String {
            return "content_${System.currentTimeMillis()}"
        }
    }
}
