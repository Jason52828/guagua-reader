package com.guagua.reader.extractor

import android.view.accessibility.AccessibilityNodeInfo

class TextExtractor {

    fun extractText(nodeInfo: AccessibilityNodeInfo?): String {
        if (nodeInfo == null) return ""

        val result = StringBuilder()

        // Extract text from current node
        nodeInfo.text?.let {
            if (it.isNotEmpty()) {
                result.append(it)
                result.append(" ")
            }
        }

        // Extract from content description
        nodeInfo.contentDescription?.let {
            if (it.isNotEmpty()) {
                result.append(it)
                result.append(" ")
            }
        }

        // Recursively extract from children
        for (i in 0 until nodeInfo.childCount) {
            result.append(extractText(nodeInfo.getChild(i)))
        }

        return result.toString().trim()
    }

    fun extractReadableContent(root: AccessibilityNodeInfo?): ExtractedContent {
        if (root == null) {
            return ExtractedContent.empty()
        }

        val fullText = extractText(root)

        // Try to find the main content area
        val mainContent = findMainContent(root) ?: fullText

        return ExtractedContent(
            text = mainContent,
            source = getCurrentPackageName(root),
            timestamp = System.currentTimeMillis()
        )
    }

    private fun findMainContent(node: AccessibilityNodeInfo?): String? {
        // Look for common content view patterns
        if (node == null) return null

        // Check if this is a scrollable container (likely main content)
        if (node.isScrollable) {
            val content = extractTextFromChildren(node)
            if (content.length > 100) { // Minimum content threshold
                return content
            }
        }

        // Check children
        for (i in 0 until node.childCount) {
            val childContent = findMainContent(node.getChild(i))
            if (childContent != null && childContent.length > 100) {
                return childContent
            }
        }

        return null
    }

    private fun extractTextFromChildren(node: AccessibilityNodeInfo): String {
        val result = StringBuilder()
        for (i in 0 until node.childCount) {
            result.append(extractText(node.getChild(i)))
        }
        return result.toString().trim()
    }

    private fun getCurrentPackageName(node: AccessibilityNodeInfo): String {
        return node.packageName?.toString() ?: "unknown"
    }
}

data class ExtractedContent(
    val text: String,
    val source: String,
    val timestamp: Long
) {
    companion object {
        fun empty() = ExtractedContent("", "", 0L)
    }

    val isValid: Boolean
        get() = text.length >= 20 // Minimum meaningful content
}
