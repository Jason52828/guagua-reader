package com.guagua.reader.data.repository

import com.guagua.reader.data.model.ReadingContent
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class ContentRepository {
    private val _currentContent = MutableStateFlow<ReadingContent?>(null)
    val currentContent: Flow<ReadingContent?> = _currentContent.asStateFlow()

    private val _contentHistory = MutableStateFlow<List<ReadingContent>>(emptyList())
    val contentHistory: Flow<List<ReadingContent>> = _contentHistory.asStateFlow()

    fun setCurrentContent(content: ReadingContent) {
        _currentContent.value = content
        addToHistory(content)
    }

    fun getCurrentContentOrNull(): ReadingContent? {
        return _currentContent.value
    }

    private fun addToHistory(content: ReadingContent) {
        val current = _contentHistory.value.toMutableList()
        current.remove(content) // Remove if exists
        current.add(0, content) // Add to front
        if (current.size > 50) current.removeLast() // Keep max 50
        _contentHistory.value = current
    }

    fun clearHistory() {
        _contentHistory.value = emptyList()
    }

    companion object {
        @Volatile
        private var instance: ContentRepository? = null

        fun getInstance(): ContentRepository {
            return instance ?: synchronized(this) {
                instance ?: ContentRepository().also { instance = it }
            }
        }
    }
}
