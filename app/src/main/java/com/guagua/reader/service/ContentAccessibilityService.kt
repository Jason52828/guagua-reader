package com.guagua.reader.service

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import com.guagua.reader.extractor.TextExtractor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch

class ContentAccessibilityService : AccessibilityService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val textExtractor = TextExtractor()

    private val _contentEvents = MutableSharedFlow<ContentEvent>()
    val contentEvents = _contentEvents.asSharedFlow()

    private var currentPackageName: String? = null

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        event ?: return

        when (event.eventType) {
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED,
            AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED -> {
                handleWindowChange(event)
            }
        }
    }

    private fun handleWindowChange(event: AccessibilityEvent) {
        val packageName = event.packageName?.toString()
        if (packageName != currentPackageName) {
            currentPackageName = packageName
        }

        // Extract content from the root node
        val rootInActiveWindow = rootInActiveWindow ?: return

        serviceScope.launch {
            val extracted = textExtractor.extractReadableContent(rootInActiveWindow)

            if (extracted.isValid) {
                _contentEvents.emit(
                    ContentEvent(
                        text = extracted.text,
                        source = extracted.source,
                        timestamp = extracted.timestamp
                    )
                )
            }
        }
    }

    override fun onInterrupt() {
        // Handle service interruption
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }
}

data class ContentEvent(
    val text: String,
    val source: String,
    val timestamp: Long
)
