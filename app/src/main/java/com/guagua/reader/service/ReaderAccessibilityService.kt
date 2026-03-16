package com.guagua.reader.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Path
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.guagua.reader.tts.TTSEngine

/**
 * 无障碍服务 - 静默运行，不显示任何视觉反馈
 * 只在收到语音命令时读取屏幕内容
 */
class ReaderAccessibilityService : AccessibilityService() {

    private var ttsEngine: TTSEngine? = null
    private val handler = Handler(Looper.getMainLooper())
    private var isListening = false
    private var isSpeaking = false
    private var clipboardManager: ClipboardManager? = null
    private var lastClipboardContent: String = ""

    override fun onCreate() {
        super.onCreate()
        android.util.Log.d("ReaderAccessibility", "onCreate")
        ttsEngine = TTSEngine(this)
        clipboardManager = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        android.util.Log.d("ReaderAccessibility", "onServiceConnected")
        // 设置实例，让其他组件可以访问
        setInstance(this)
        // 服务已连接，可以开始监听
        isListening = true
        // 启动剪贴板检查
        startClipboardMonitor()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // 检查剪贴板变化
        checkClipboard()
    }

    override fun onInterrupt() {
        // 服务被中断
    }

    override fun onDestroy() {
        super.onDestroy()
        android.util.Log.d("ReaderAccessibility", "onDestroy")
        ttsEngine?.shutdown()
        isListening = false
        setInstance(null)
        stopClipboardMonitor()
    }

    /**
     * 启动剪贴板监控
     */
    private fun startClipboardMonitor() {
        handler.post(object : Runnable {
            override fun run() {
                checkClipboard()
                handler.postDelayed(this, 1000) // 每秒检查一次
            }
        })
    }

    /**
     * 停止剪贴板监控
     */
    private fun stopClipboardMonitor() {
        handler.removeCallbacksAndMessages(null)
    }

    /**
     * 检查剪贴板是否有新内容
     */
    private fun checkClipboard() {
        try {
            val clip = clipboardManager?.primaryClip
            if (clip != null && clip.itemCount > 0) {
                val text = clip.getItemAt(0).text?.toString()
                if (!text.isNullOrBlank() && text != lastClipboardContent && text.length > 20) {
                    // 有新的长文本被复制
                    android.util.Log.d("ReaderAccessibility", "New clipboard content detected, length: ${text.length}")
                    lastClipboardContent = text

                    // 停止之前的朗读
                    if (isSpeaking) {
                        stopReading()
                    }

                    // 朗读新内容
                    android.util.Log.d("ReaderAccessibility", "Speaking clipboard content...")
                    isSpeaking = true
                    speakContent(text)
                }
            }
        } catch (e: Exception) {
            android.util.Log.e("ReaderAccessibility", "Error checking clipboard: ${e.message}")
        }
    }

    /**
     * 停止朗读
     */
    fun stopReading() {
        android.util.Log.d("ReaderAccessibility", "stopReading called")
        ttsEngine?.stop()
        isSpeaking = false
    }

    /**
     * 读取当前屏幕内容
     * 由语音命令触发
     */
    fun readScreen() {
        android.util.Log.d("ReaderAccessibility", "readScreen called")

        // 先停止之前的朗读
        if (isSpeaking) {
            android.util.Log.d("ReaderAccessibility", "Stopping previous reading")
            stopReading()
        }

        val rootNode = rootInActiveWindow
        android.util.Log.d("ReaderAccessibility", "Root node: ${rootNode != null}")

        if (rootNode == null) {
            android.util.Log.e("ReaderAccessibility", "Root node is null! Accessibility service may not be enabled.")
            return
        }

        android.util.Log.d("ReaderAccessibility", "Root node className: ${rootNode.className}, childCount: ${rootNode.childCount}")

        // 尝试多种方式提取内容
        var content = extractTextContent(rootNode)

        // 如果第一种方式失败，尝试从窗口获取
        if (content.isEmpty()) {
            android.util.Log.d("ReaderAccessibility", "First extraction failed, trying windows...")
            content = extractFromWindows()
        }

        android.util.Log.d("ReaderAccessibility", "Extracted content length: ${content.length}")

        if (content.isNotEmpty()) {
            android.util.Log.d("ReaderAccessibility", "Speaking content...")
            isSpeaking = true
            speakContent(content)
        } else {
            android.util.Log.w("ReaderAccessibility", "No content extracted from screen")
        }
    }

    /**
     * 从所有窗口中提取文本
     */
    private fun extractFromWindows(): String {
        val result = StringBuilder()
        try {
            val windows = windows
            android.util.Log.d("ReaderAccessibility", "Number of windows: ${windows.size}")

            for (window in windows) {
                try {
                    val rootNode = rootInActiveWindow
                    if (rootNode != null) {
                        android.util.Log.d("ReaderAccessibility", "Window root className: ${rootNode.className}, childCount: ${rootNode.childCount}")
                        val windowContent = extractTextContent(rootNode)
                        result.append(windowContent)
                    }
                } catch (e: Exception) {
                    android.util.Log.e("ReaderAccessibility", "Error processing window: ${e.message}")
                }
            }
        } catch (e: Exception) {
            android.util.Log.e("ReaderAccessibility", "Error extracting from windows: ${e.message}")
        }

        return result.toString()
    }

    /**
     * 递归提取屏幕文本内容
     * 只读取有意义的文本，忽略按钮、图标等
     */
    private fun extractTextContent(node: AccessibilityNodeInfo): String {
        val result = StringBuilder()

        android.util.Log.d("ReaderAccessibility", "Extracting from node: ${node.className}, childCount: ${node.childCount}, text: ${node.text?.take(30)}")

        // 检查是否是WebView节点
        if (node.className?.toString()?.contains("WebView") == true) {
            android.util.Log.d("ReaderAccessibility", "Found WebView node")
            // 尝试从WebView提取内容
            val webViewText = extractWebViewContent(node)
            if (webViewText.isNotEmpty()) {
                return webViewText
            }
        }

        // 获取当前节点的文本（只有不应该跳过的节点才提取文本）
        if (!shouldSkipNode(node)) {
            val text = node.text?.toString()
            val contentDescription = node.contentDescription?.toString()

            // 降低长度阈值，从20降到10
            if (!text.isNullOrBlank() && text.length > 10 && isMeaningfulText(text)) {
                result.append(text).append("\n")
            } else if (!contentDescription.isNullOrBlank() && contentDescription.length > 10 && isMeaningfulText(contentDescription)) {
                result.append(contentDescription).append("\n")
            }
        }

        // 总是递归遍历子节点（即使当前节点被跳过）
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            result.append(extractTextContent(child))
            child.recycle()
        }

        return result.toString()
    }

    /**
     * 判断是否应该跳过这个节点
     * 只跳过叶子节点（按钮、输入框等），不跳过容器节点
     */
    private fun shouldSkipNode(node: AccessibilityNodeInfo): Boolean {
        val className = node.className?.toString() ?: return false
        val text = node.text?.toString() ?: ""

        // 如果这个节点有子节点，不要跳过（可能是容器）
        if (node.childCount > 0) {
            return false
        }

        // 跳过输入框
        if (className.contains("EditText", ignoreCase = true)) {
            return true
        }

        // 跳过按钮
        if (className.contains("Button", ignoreCase = true)) {
            return true
        }

        // 跳过评论区相关的内容
        val commentKeywords = listOf(
            "条评论", "评论", "回复", "❤️",
            "说点什么", "点赞", "分享",
            "分钟前", "小时前", "天前", "周前",
            "粉丝", "关注", "原创"
        )

        if (commentKeywords.any { text.contains(it, ignoreCase = true) }) {
            android.util.Log.d("ReaderAccessibility", "Skipping comment/related text: $text")
            return true
        }

        // 跳过纯数字（可能是点赞数、评论数等）
        if (text.matches(Regex("^\\d+$")) && text.length < 10) {
            return true
        }

        // 跳过看起来像用户名的短文本
        if (text.length < 20 && text.matches(Regex("^[\\u4e00-\\u9fa5a-zA-Z]{2,10}$"))) {
            android.util.Log.d("ReaderAccessibility", "Skipping possible username: $text")
            return true
        }

        return false
    }

    /**
     * 判断是否是有意义的文本
     */
    private fun isMeaningfulText(text: String): Boolean {
        // 降低长度要求，从20降到10
        if (text.length < 10) return false

        // 过滤掉评论相关内容
        val commentPatterns = listOf(
            "回复", "点赞", "分享", "关注", "粉丝",
            "分钟前", "小时前", "天前", "周前",
            "条评论", "说点什么"
        )

        if (commentPatterns.any { text.contains(it, ignoreCase = true) }) {
            return false
        }

        // 过滤掉纯数字
        if (text.matches(Regex("^[0-9\\s\\p{P}]+$"))) {
            return false
        }

        // 过滤掉看起来像用户名的内容
        if (text.length < 25 && text.matches(Regex("^[\\u4e00-\\u9fa5a-zA-Z]{2,15}[：:：]?[0-9]*$"))) {
            return false
        }

        // 过滤掉看起来像ID或时间戳的短文本
        if (text.length < 30 && text.matches(Regex("^\\d{4}-\\d{2}-\\d{2}"))) {
            return false
        }

        // 过滤掉看起来像评论内容的文本（用户名+短内容）
        if (text.length < 50 && text.matches(Regex("^.+[:：].{0,30}$"))) {
            return false
        }

        return true
    }

    /**
     * 从WebView中提取文本内容
     */
    private fun extractWebViewContent(webViewNode: AccessibilityNodeInfo): String {
        val result = StringBuilder()

        // 递归遍历WebView的所有子节点
        for (i in 0 until webViewNode.childCount) {
            val child = webViewNode.getChild(i) ?: continue
            result.append(extractTextFromNode(child))
            child.recycle()
        }

        val content = result.toString()
        android.util.Log.d("ReaderAccessibility", "WebView content length: ${content.length}")
        return content
    }

    /**
     * 从单个节点提取文本，包括所有后代节点
     */
    private fun extractTextFromNode(node: AccessibilityNodeInfo): String {
        val result = StringBuilder()

        // 跳过不需要的节点
        if (shouldSkipNode(node)) {
            return ""
        }

        // 获取当前节点的文本（降低长度阈值）
        val text = node.text?.toString()
        if (!text.isNullOrBlank() && text.length > 5) {
            result.append(text).append(" ")
        }

        // 递归遍历所有子节点
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            result.append(extractTextFromNode(child))
            child.recycle()
        }

        return result.toString()
    }

    /**
     * 使用TTS朗读内容
     */
    private fun speakContent(text: String) {
        ttsEngine?.speak(text)
    }

    companion object {
        @Volatile
        private var instance: ReaderAccessibilityService? = null

        fun getInstance(): ReaderAccessibilityService? = instance

        fun setInstance(service: ReaderAccessibilityService?) {
            instance = service
        }
    }
}
