# 呱呱 (Guagua) - 智能语音朗读助手 实施计划

> **For agentic workers:** REQUIRED: Use superpowers:subagent-driven-development (if subagents available) or superpowers:executing-plans to implement this plan. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 构建 Android 语音助手应用，支持语音唤醒"呱呱"、文章内容提取和语音朗读功能。

**Architecture:** MVVM 架构 + Kotlin Coroutines。核心模块：HotwordDetector（唤醒词检测）、ContentExtractor（内容提取 via AccessibilityService）、TTSEngine（语音合成）、PlaybackController（播放控制）。使用系统自带组件优先，最小化外部依赖。

**Tech Stack:** Kotlin 1.9+, Android SDK 24+, AndroidX, Coroutines, Material Design 3, 系统TTS

---

## Chunk 1: 项目初始化

### Task 1: 创建 Android 项目基础结构

**Files:**
- Create: `app/src/main/AndroidManifest.xml`
- Create: `app/build.gradle.kts`
- Create: `build.gradle.kts`
- Create: `settings.gradle.kts`
- Create: `gradle.properties`

- [ ] **Step 1: 创建根目录 build.gradle.kts**

```kotlin
// build.gradle.kts
plugins {
    id("com.android.application") version "8.2.0" apply false
    id("org.jetbrains.kotlin.android") version "1.9.20" apply false
}
```

- [ ] **Step 2: 创建 settings.gradle.kts**

```kotlin
// settings.gradle.kts
pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "GuaguaReader"
include(":app")
```

- [ ] **Step 3: 创建 app/build.gradle.kts**

```kotlin
// app/build.gradle.kts
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.guagua.reader"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.guagua.reader"
        minSdk = 24
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        viewBinding = true
    }
}

dependencies {
    // Core Android
    implementation("androidx.core:core-ktx:1.12.0")
    implementation("androidx.appcompat:appcompat:1.6.1")
    implementation("com.google.android.material:material:1.11.0")
    implementation("androidx.constraintlayout:constraintlayout:2.1.4")

    // Lifecycle & ViewModel
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.7.0")
    implementation("androidx.lifecycle:lifecycle-livedata-ktx:2.7.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.7.0")

    // Coroutines
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.7.3")

    // Testing
    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test.ext:junit:1.1.5")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.5.1")
}
```

- [ ] **Step 4: 创建 AndroidManifest.xml**

```xml
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android">

    <!-- 网络权限（用于可选的在线TTS） -->
    <uses-permission android:name="android.permission.INTERNET" />
    <uses-permission android:name="android.permission.ACCESS_NETWORK_STATE" />

    <!-- 前台服务权限 -->
    <uses-permission android:name="android.permission.FOREGROUND_SERVICE" />
    <uses-permission android:name="android.permission.FOREGROUND_SERVICE_MICROPHONE" />

    <!-- 录音权限（用于语音唤醒和识别） -->
    <uses-permission android:name="android.permission.RECORD_AUDIO" />

    <!-- 无障碍服务权限 -->
    <uses-permission android:name="android.permission.BIND_ACCESSIBILITY_SERVICE" />

    <!-- 语音交互服务权限 -->
    <uses-permission android:name="android.permission.BIND_VOICE_INTERACTION_SERVICE" />

    <!-- 通知权限 -->
    <uses-permission android:name="android.permission.POST_NOTIFICATIONS" />

    <!-- Wake Lock 用于保持服务运行 -->
    <uses-permission android:name="android.permission.WAKE_LOCK" />

    <application
        android:allowBackup="true"
        android:icon="@mipmap/ic_launcher"
        android:label="@string/app_name"
        android:roundIcon="@mipmap/ic_launcher_round"
        android:supportsRtl="true"
        android:theme="@style/Theme.GuaguaReader">

        <!-- 主 Activity -->
        <activity
            android:name=".ui.MainActivity"
            android:exported="true"
            android:theme="@style/Theme.GuaguaReader">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>

        <!-- 语音交互服务 -->
        <service
            android:name=".service.VoiceInteractionService"
            android:exported="true"
            android:permission="android.permission.BIND_VOICE_INTERACTION_SERVICE">
            <meta-data
                android:name="android.voice_interaction"
                android:resource="@xml/voice_interaction_service" />
            <intent-filter>
                <action android:name="android.service.voice.VoiceInteractionService" />
            </intent-filter>
        </service>

        <!-- 无障碍服务 -->
        <service
            android:name=".service.ContentAccessibilityService"
            android:exported="true"
            android:permission="android.permission.BIND_ACCESSIBILITY_SERVICE">
            <intent-filter>
                <action android:name="android.accessibilityservice.AccessibilityService" />
            </intent-filter>
            <meta-data
                android:name="android.accessibilityservice"
                android:resource="@xml/accessibility_service_config" />
        </service>

        <!-- 前台服务 - 朗读服务 -->
        <service
            android:name=".service.ReaderService"
            android:exported="false"
            android:foregroundServiceType="mediaPlayback" />

    </application>
</manifest>
```

- [ ] **Step 5: 创建 gradle.properties**

```properties
# gradle.properties
org.gradle.jvmargs=-Xmx2048m -Dfile.encoding=UTF-8
android.useAndroidX=true
android.enableJetifier=true
kotlin.code.style=official
```

- [ ] **Step 6: 创建资源文件目录结构**

```bash
mkdir -p app/src/main/res/{layout,values,xml,drawable,mipmap-hdpi,mipmap-mdpi,mipmap-xhdpi,mipmap-xxhdpi,mipmap-xxxhdpi}
```

- [ ] **Step 7: 创建基础资源文件**

**Create:** `app/src/main/res/values/strings.xml`
```xml
<resources>
    <string name="app_name">呱呱</string>
    <string name="wake_word">呱呱</string>
    <string name="notification_channel_name">朗读控制</string>
    <string name="notification_channel_description">控制文章朗读</string>
    <string name="reader_notification_title">正在朗读</string>
    <string name="reader_notification_content">下拉控制播放</string>
</resources>
```

**Create:** `app/src/main/res/values/themes.xml`
```xml
<resources>
    <style name="Theme.GuaguaReader" parent="android:Theme.Material.Light.NoActionBar">
        <item name="android:statusBarColor">@android:color/transparent</item>
    </style>
</resources>
```

**Create:** `app/src/main/res/xml/voice_interaction_service.xml`
```xml
<?xml version="1.0" encoding="utf-8"?>
<voice-interaction-service xmlns:android="http://schemas.android.com/apk/res/android"
    android:sessionService="com.guagua.reader.service.VoiceInteractionSessionService"
    android:recognitionService="com.guagua.reader.service.VoiceRecognitionService" />
```

**Create:** `app/src/main/res/xml/accessibility_service_config.xml`
```xml
<?xml version="1.0" encoding="utf-8"?>
<accessibility-service xmlns:android="http://schemas.android.com/apk/res/android"
    android:accessibilityEventTypes="typeWindowStateChanged|typeWindowContentChanged"
    android:accessibilityFeedbackType="feedbackGeneric"
    android:accessibilityFlags="flagReportViewIds|flagRetrieveInteractiveWindows"
    android:canPerformGestures="true"
    android:notificationTimeout="100"
    android:description="@string/accessibility_service_description" />
```

- [ ] **Step 8: 初始化 Git 仓库并提交**

```bash
cd C:/Users/jason/projects/guagua-reader
git init
git add .
git commit -m "feat: initialize Android project structure"
```

---

## Chunk 2: 核心数据层

### Task 2: 创建数据模型和仓库

**Files:**
- Create: `app/src/main/java/com/guagua/reader/data/model/ReadingContent.kt`
- Create: `app/src/main/java/com/guagua/reader/data/model/PlaybackState.kt`
- Create: `app/src/main/java/com/guagua/reader/data/repository/ContentRepository.kt`
- Test: `app/src/test/java/com/guagua/reader/data/model/ReadingContentTest.kt`

- [ ] **Step 1: 编写 ReadingContent 模型的测试**

```kotlin
// app/src/test/java/com/guagua/reader/data/model/ReadingContentTest.kt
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
```

- [ ] **Step 2: 运行测试验证失败**

```bash
cd C:/Users/jason/projects/guagua-reader
./gradlew test --tests "ReadingContentTest"
```
Expected: FAIL with "class ReadingContent not found"

- [ ] **Step 3: 实现 ReadingContent 模型**

```kotlin
// app/src/main/java/com/guagua/reader/data/model/ReadingContent.kt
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
```

- [ ] **Step 4: 运行测试验证通过**

```bash
./gradlew test --tests "ReadingContentTest"
```
Expected: PASS

- [ ] **Step 5: 创建 PlaybackState 模型**

```kotlin
// app/src/main/java/com/guagua/reader/data/model/PlaybackState.kt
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
```

- [ ] **Step 6: 创建 ContentRepository**

```kotlin
// app/src/main/java/com/guagua/reader/data/repository/ContentRepository.kt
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
```

- [ ] **Step 7: 提交**

```bash
git add app/src/main/java/com/guagua/reader/data app/src/test/java/com/guagua/reader/data
git commit -m "feat: add data models and repository"
```

---

## Chunk 3: TTS 引擎

### Task 3: 实现 TTS 引擎封装

**Files:**
- Create: `app/src/main/java/com/guagua/reader/tts/TTSEngine.kt`
- Create: `app/src/main/java/com/guagua/reader/tts/TTSConfig.kt`
- Test: `app/src/test/java/com/guagua/reader/tts/TTSConfigTest.kt`

- [ ] **Step 1: 编写 TTSConfig 测试**

```kotlin
// app/src/test/java/com/guagua/reader/tts/TTSConfigTest.kt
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
```

- [ ] **Step 2: 运行测试验证失败**

```bash
./gradlew test --tests "TTSConfigTest"
```
Expected: FAIL

- [ ] **Step 3: 实现 TTSConfig**

```kotlin
// app/src/main/java/com/guagua/reader/tts/TTSConfig.kt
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
```

- [ ] **Step 4: 运行测试验证通过**

```bash
./gradlew test --tests "TTSConfigTest"
```
Expected: PASS

- [ ] **Step 5: 实现 TTSEngine**

```kotlin
// app/src/main/java/com/guagua/reader/tts/TTSEngine.kt
package com.guagua.reader.tts

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

class TTSEngine(context: Context) : TextToSpeech.OnInitListener {

    private val tts = TextToSpeech(context, this)
    private val _isReady = MutableStateFlow(false)
    val isReady: StateFlow<Boolean> = _isReady.asStateFlow()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private var config: TTSConfig = TTSConfig.DEFAULT

    private val utteranceListener = object : UtteranceProgressListener() {
        override fun onStart(utteranceId: String?) {
            _isSpeaking.value = true
        }

        override fun onDone(utteranceId: String?) {
            _isSpeaking.value = false
        }

        override fun onError(utteranceId: String?) {
            _isSpeaking.value = false
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts.language = Locale.CHINA
            tts.setOnUtteranceProgressListener(utteranceListener)
            _isReady.value = true
        }
    }

    fun speak(text: String, utteranceId: String = "utterance_$text") {
        if (_isReady.value) {
            tts.speechRate = config.speechRate
            tts.setPitch(config.pitch)

            tts.speak(
                text,
                TextToSpeech.QUEUE_ADD,
                null,
                utteranceId
            )
        }
    }

    fun speakParagraphs(paragraphs: List<String>, onParagraphComplete: (Int) -> Unit) {
        if (!_isReady.value) return

        paragraphs.forEachIndexed { index, paragraph ->
            tts.speak(
                paragraph,
                TextToSpeech.QUEUE_ADD,
                null,
                "paragraph_$index"
            )
        }
    }

    fun pause() {
        tts.stop()
        _isSpeaking.value = false
    }

    fun resume() {
        // TTS doesn't have native resume, need to track position
        _isSpeaking.value = true
    }

    fun stop() {
        tts.stop()
        _isSpeaking.value = false
    }

    fun setConfig(newConfig: TTSConfig) {
        this.config = newConfig
        if (_isReady.value) {
            tts.speechRate = newConfig.speechRate
            tts.setPitch(newConfig.pitch)
            newConfig.voiceName?.let { voiceName ->
                tts.voices.find { it.name == voiceName }?.let { voice ->
                    tts.voice = voice
                }
            }
        }
    }

    fun setSpeechRate(rate: Float) {
        config = config.copy(speechRate = rate)
        if (_isReady.value) {
            tts.speechRate = rate
        }
    }

    fun setPitch(pitch: Float) {
        config = config.copy(pitch = pitch)
        if (_isReady.value) {
            tts.setPitch(pitch)
        }
    }

    fun shutdown() {
        tts.shutdown()
    }

    fun getAvailableVoices(): List<VoiceInfo> {
        return tts.voices.map { voice ->
            VoiceInfo(
                name = voice.name,
                locale = voice.locale.toString(),
                quality = if (voice.isQualityHigh) "high" else "normal",
                isNetworkConnectionRequired = voice.isNetworkConnectionRequired
            )
        }
    }

    data class VoiceInfo(
        val name: String,
        val locale: String,
        val quality: String,
        val isNetworkConnectionRequired: Boolean
    )
}
```

- [ ] **Step 6: 提交**

```bash
git add app/src/main/java/com/guagua/reader/tts app/src/test/java/com/guagua/reader/tts
git commit -m "feat: implement TTS engine"
```

---

## Chunk 4: 无障碍服务（内容提取）

### Task 4: 实现无障碍服务

**Files:**
- Create: `app/src/main/java/com/guagua/reader/service/ContentAccessibilityService.kt`
- Create: `app/src/main/java/com/guagua/reader/extractor/TextExtractor.kt`

- [ ] **Step 1: 实现 TextExtractor**

```kotlin
// app/src/main/java/com/guagua/reader/extractor/TextExtractor.kt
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
            text = mainText,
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
```

- [ ] **Step 2: 实现 ContentAccessibilityService**

```kotlin
// app/src/main/java/com/guagua/reader/service/ContentAccessibilityService.kt
package com.guagua.reader.service

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import com.guagua.reader.extractor.TextExtractor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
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
```

- [ ] **Step 3: 更新 strings.xml 添加无障碍服务描述**

```xml
<!-- app/src/main/res/values/strings.xml 添加 -->
<string name="accessibility_service_description">呱呱需要无障碍权限来读取屏幕上的文章内容，以便为你朗读。</string>
```

- [ ] **Step 4: 提交**

```bash
git add app/src/main/java/com/guagua/reader/service app/src/main/java/com/guagua/reader/extractor
git commit -m "feat: implement accessibility service for content extraction"
```

---

## Chunk 5: 朗读服务

### Task 5: 实现朗读服务

**Files:**
- Create: `app/src/main/java/com/guagua/reader/service/ReaderService.kt`
- Create: `app/src/main/java/com/guagua/reader/service/ReaderNotificationManager.kt`
- Create: `app/src/main/java/com/guagua/reader/player/PlaybackController.kt`

- [ ] **Step 1: 实现 ReaderNotificationManager**

```kotlin
// app/src/main/java/com/guagua/reader/service/ReaderNotificationManager.kt
package com.guagua.reader.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.guagua.reader.R

class ReaderNotificationManager(private val context: Context) {

    companion object {
        private const val CHANNEL_ID = "reader_channel"
        private const val NOTIFICATION_ID = 1001

        const val ACTION_PAUSE = "action_pause"
        const val ACTION_PLAY = "action_play"
        const val ACTION_STOP = "action_stop"
    }

    private val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    init {
        createNotificationChannel()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = context.getString(R.string.notification_channel_description)
                setShowBadge(false)
            }

            notificationManager.createNotificationChannel(channel)
        }
    }

    fun createPlayingNotification(
        content: String,
        currentPosition: Int
    ): Notification {
        val pauseIntent = createServiceIntent(ACTION_PAUSE)
        val pausePendingIntent = PendingIntent.getService(
            context,
            0,
            pauseIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val stopIntent = createServiceIntent(ACTION_STOP)
        val stopPendingIntent = PendingIntent.getService(
            context,
            0,
            stopIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(context, CHANNEL_ID)
            .setContentTitle(context.getString(R.string.reader_notification_title))
            .setContentText(content.take(50) + if (content.length > 50) "..." else "")
            .setSmallIcon(R.drawable.ic_notification)
            .addAction(R.drawable.ic_pause, "暂停", pausePendingIntent)
            .addAction(R.drawable.ic_stop, "停止", stopPendingIntent)
            .setOngoing(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .build()
    }

    fun createPausedNotification(content: String): Notification {
        val playIntent = createServiceIntent(ACTION_PLAY)
        val playPendingIntent = PendingIntent.getService(
            context,
            0,
            playIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val stopIntent = createServiceIntent(ACTION_STOP)
        val stopPendingIntent = PendingIntent.getService(
            context,
            0,
            stopIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(context, CHANNEL_ID)
            .setContentTitle("已暂停")
            .setContentText(content.take(50) + if (content.length > 50) "..." else "")
            .setSmallIcon(R.drawable.ic_notification)
            .addAction(R.drawable.ic_play, "继续", playPendingIntent)
            .addAction(R.drawable.ic_stop, "停止", stopPendingIntent)
            .setOngoing(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .build()
    }

    private fun createServiceIntent(action: String): Intent {
        return Intent(context, ReaderService::class.java).apply {
            this.action = action
        }
    }

    fun showNotification(notification: Notification) {
        notificationManager.notify(NOTIFICATION_ID, notification)
    }

    fun cancelNotification() {
        notificationManager.cancel(NOTIFICATION_ID)
    }
}
```

- [ ] **Step 2: 实现 PlaybackController**

```kotlin
// app/src/main/java/com/guagua/reader/player/PlaybackController.kt
package com.guagua.reader.player

import com.guagua.reader.data.model.PlaybackState
import com.guagua.reader.data.model.ReadingContent
import com.guagua.reader.tts.TTSEngine
import com.guagua.reader.tts.TTSConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class PlaybackController(private val ttsEngine: TTSEngine) {

    private val _playbackState = MutableStateFlow<PlaybackState>(PlaybackState.Idle)
    val playbackState: StateFlow<PlaybackState> = _playbackState.asStateFlow()

    private val _currentContent = MutableStateFlow<ReadingContent?>(null)
    val currentContent: StateFlow<ReadingContent?> = _currentContent.asStateFlow()

    private val _currentParagraphIndex = MutableStateFlow(0)
    val currentParagraphIndex: StateFlow<Int> = _currentParagraphIndex.asStateFlow()

    private var paragraphs: List<String> = emptyList()
    private var isPaused = false

    fun setContent(content: ReadingContent) {
        _currentContent.value = content
        paragraphs = content.getParagraphs()
        _currentParagraphIndex.value = 0
    }

    fun play() {
        val content = _currentContent.value ?: return

        if (isPaused) {
            // Resume
            isPaused = false
            _playbackState.value = PlaybackState.Playing(_currentParagraphIndex.value)
            playCurrentParagraph()
        } else {
            // Start from beginning
            _playbackState.value = PlaybackState.Playing(0)
            playParagraphs()
        }
    }

    fun pause() {
        isPaused = true
        ttsEngine.pause()
        _playbackState.value = PlaybackState.Paused(_currentParagraphIndex.value)
    }

    fun stop() {
        isPaused = false
        ttsEngine.stop()
        _playbackState.value = PlaybackState.Idle
        _currentParagraphIndex.value = 0
    }

    fun next() {
        if (_currentParagraphIndex.value < paragraphs.size - 1) {
            _currentParagraphIndex.value++
            playCurrentParagraph()
        }
    }

    fun previous() {
        if (_currentParagraphIndex.value > 0) {
            _currentParagraphIndex.value--
            playCurrentParagraph()
        }
    }

    fun setSpeed(speed: Float) {
        ttsEngine.setSpeechRate(speed)
    }

    fun setPitch(pitch: Float) {
        ttsEngine.setPitch(pitch)
    }

    private fun playParagraphs() {
        _currentParagraphIndex.value = 0
        playCurrentParagraph()

        // Auto-advance to next paragraph
        ttsEngine.isSpeaking.collect { isSpeaking ->
            if (!isSpeaking && _playbackState.value.isPlaying && !isPaused) {
                if (_currentParagraphIndex.value < paragraphs.size - 1) {
                    next()
                } else {
                    _playbackState.value = PlaybackState.Idle
                }
            }
        }
    }

    private fun playCurrentParagraph() {
        if (_currentParagraphIndex.value < paragraphs.size) {
            val paragraph = paragraphs[_currentParagraphIndex.value]
            ttsEngine.speak(paragraph, "paragraph_$_currentParagraphIndex.value")
            _playbackState.value = PlaybackState.Playing(_currentParagraphIndex.value)
        }
    }

    fun getCurrentParagraph(): String? {
        return paragraphs.getOrNull(_currentParagraphIndex.value)
    }

    fun getTotalParagraphs(): Int = paragraphs.size
}
```

- [ ] **Step 3: 实现 ReaderService**

```kotlin
// app/src/main/java/com/guagua/reader/service/ReaderService.kt
package com.guagua.reader.service

import android.app.Service
import android.content.Intent
import android.os.IBinder
import com.guagua.reader.data.model.ReadingContent
import com.guagua.reader.player.PlaybackController
import com.guagua.reader.tts.TTSEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach

class ReaderService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private lateinit var ttsEngine: TTSEngine
    private lateinit var playbackController: PlaybackController
    private lateinit var notificationManager: ReaderNotificationManager

    override fun onCreate() {
        super.onCreate()

        ttsEngine = TTSEngine(this)
        playbackController = PlaybackController(ttsEngine)
        notificationManager = ReaderNotificationManager(this)

        // Observe playback state and update notification
        playbackController.playbackState
            .onEach { state ->
                updateNotification(state)
            }
            .launchIn(serviceScope)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ReaderNotificationManager.ACTION_PLAY -> {
                playbackController.play()
            }
            ReaderNotificationManager.ACTION_PAUSE -> {
                playbackController.pause()
            }
            ReaderNotificationManager.ACTION_STOP -> {
                playbackController.stop()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
            ACTION_START_READING -> {
                val text = intent.getStringExtra(EXTRA_TEXT) ?: return START_NOT_STICKY
                val source = intent.getStringExtra(EXTRA_SOURCE) ?: "unknown"
                val content = ReadingContent(
                    id = ReadingContent.createId(),
                    text = text,
                    source = source,
                    timestamp = System.currentTimeMillis()
                )
                startReading(content)
            }
        }

        return START_NOT_STICKY
    }

    private fun startReading(content: ReadingContent) {
        playbackController.setContent(content)
        playbackController.play()

        startForeground(ReaderNotificationManager.NOTIFICATION_ID,
            notificationManager.createPlayingNotification(content.text, 0))
    }

    private fun updateNotification(state: com.guagua.reader.data.model.PlaybackState) {
        when (state) {
            is com.guagua.reader.data.model.PlaybackState.Playing -> {
                val content = playbackController.currentContent.value?.text ?: ""
                val notification = notificationManager.createPlayingNotification(
                    content,
                    state.currentPosition
                )
                startForeground(ReaderNotificationManager.NOTIFICATION_ID, notification)
            }
            is com.guagua.reader.data.model.PlaybackState.Paused -> {
                val content = playbackController.currentContent.value?.text ?: ""
                val notification = notificationManager.createPausedNotification(content)
                startForeground(ReaderNotificationManager.NOTIFICATION_ID, notification)
            }
            else -> {
                notificationManager.cancelNotification()
                stopForeground(STOP_FOREGROUND_REMOVE)
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        super.onDestroy()
        playbackController.stop()
        ttsEngine.shutdown()
        serviceScope.cancel()
    }

    companion object {
        const val ACTION_START_READING = "action_start_reading"
        const val EXTRA_TEXT = "extra_text"
        const val EXTRA_SOURCE = "extra_source"
    }
}
```

- [ ] **Step 4: 添加通知图标资源**

```bash
# 创建简单的通知图标
# app/src/main/res/drawable/ic_notification.xml
```

```xml
<!-- app/src/main/res/drawable/ic_notification.xml -->
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="24dp"
    android:height="24dp"
    android:viewportWidth="24"
    android:viewportHeight="24">
    <path
        android:fillColor="#000000"
        android:pathData="M12,2C6.48,2 2,6.48 2,12s4.48,10 10,10 10,-4.48 10,-10S17.52,2 12,2zM12,18c-3.31,0 -6,-2.69 -6,-6s2.69,-6 6,-6 6,2.69 6,6 -2.69,6 -6,6zM11,7h2v5l4.2,2.5 -0.8,1.3 -5.4,-3.2z"/>
</vector>
```

```xml
<!-- app/src/main/res/drawable/ic_play.xml -->
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="24dp"
    android:height="24dp"
    android:viewportWidth="24"
    android:viewportHeight="24">
    <path
        android:fillColor="#000000"
        android:pathData="M8,5v14l11,-7z"/>
</vector>
```

```xml
<!-- app/src/main/res/drawable/ic_pause.xml -->
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="24dp"
    android:height="24dp"
    android:viewportWidth="24"
    android:viewportHeight="24">
    <path
        android:fillColor="#000000"
        android:pathData="M6,19h4V5H6v14zM14,5v14h4V5h-4z"/>
</vector>
```

```xml
<!-- app/src/main/res/drawable/ic_stop.xml -->
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="24dp"
    android:height="24dp"
    android:viewportWidth="24"
    android:viewportHeight="24">
    <path
        android:fillColor="#000000"
        android:pathData="M6,6h12v12H6z"/>
</vector>
```

- [ ] **Step 5: 提交**

```bash
git add app/src/main/java/com/guagua/reader/service app/src/main/java/com/guagua/reader/player app/src/main/res/drawable
git commit -m "feat: implement reader service and playback controller"
```

---

## Chunk 6: 主界面和权限处理

### Task 6: 实现主 Activity

**Files:**
- Create: `app/src/main/java/com/guagua/reader/ui/MainActivity.kt`
- Create: `app/src/main/java/com/guagua/reader/ui/PermissionsManager.kt`
- Create: `app/src/main/res/layout/activity_main.xml`
- Create: `app/src/main/java/com/guagua/reader/ui/viewmodel/MainViewModel.kt`

- [ ] **Step 1: 实现 PermissionsManager**

```kotlin
// app/src/main/java/com/guagua/reader/ui/PermissionsManager.kt
package com.guagua.reader.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat

class PermissionsManager(private val activity: AppCompatActivity) {

    val requiredPermissions = buildList {
        add(Manifest.permission.RECORD_AUDIO)
        add(Manifest.permission.POST_NOTIFICATIONS)
    }

    fun areAllGranted(): Boolean {
        return requiredPermissions.all { permission ->
            ContextCompat.checkSelfPermission(activity, permission) ==
                PackageManager.PERMISSION_GRANTED
        }
    }

    fun getMissingPermissions(): List<String> {
        return requiredPermissions.filter { permission ->
            ContextCompat.checkSelfPermission(activity, permission) !=
                PackageManager.PERMISSION_GRANTED
        }
    }

    fun isAccessibilityServiceEnabled(): Boolean {
        // Check if accessibility service is enabled
        val prefString = android.provider.Settings.Secure.getString(
            activity.contentResolver,
            android.provider.Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        )
        return prefString?.contains("${activity.packageName}/") ?: false
    }
}
```

- [ ] **Step 2: 实现 MainViewModel**

```kotlin
// app/src/main/java/com/guagua/reader/ui/viewmodel/MainViewModel.kt
package com.guagua.reader.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.guagua.reader.data.model.PlaybackState
import com.guagua.reader.data.repository.ContentRepository
import com.guagua.reader.player.PlaybackController
import com.guagua.reader.tts.TTSEngine
import com.guagua.reader.tts.TTSConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class MainViewModel(
    private val contentRepository: ContentRepository,
    private val playbackController: PlaybackController,
    private val ttsEngine: TTSEngine
) : ViewModel() {

    private val _uiState = MutableStateFlow(UiState())
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    init {
        observePlaybackState()
        observeTTSReady()
    }

    private fun observePlaybackState() {
        viewModelScope.launch {
            playbackController.playbackState.collect { state ->
                _uiState.value = _uiState.value.copy(
                    playbackState = state,
                    isPlaying = state is PlaybackState.Playing,
                    isPaused = state is PlaybackState.Paused
                )
            }
        }
    }

    private fun observeTTSReady() {
        viewModelScope.launch {
            ttsEngine.isReady.collect { isReady ->
                _uiState.value = _uiState.value.copy(isTTSReady = isReady)
            }
        }
    }

    fun startReading(text: String, source: String = "unknown") {
        val content = com.guagua.reader.data.model.ReadingContent(
            id = com.guagua.reader.data.model.ReadingContent.createId(),
            text = text,
            source = source,
            timestamp = System.currentTimeMillis()
        )

        contentRepository.setCurrentContent(content)
        playbackController.setContent(content)
        playbackController.play()
    }

    fun pauseReading() {
        playbackController.pause()
    }

    fun resumeReading() {
        playbackController.play()
    }

    fun stopReading() {
        playbackController.stop()
    }

    fun setSpeechRate(rate: Float) {
        playbackController.setSpeed(rate)
        _uiState.value = _uiState.value.copy(speechRate = rate)
    }

    fun setPitch(pitch: Float) {
        playbackController.setPitch(pitch)
        _uiState.value = _uiState.value.copy(pitch = pitch)
    }

    data class UiState(
        val playbackState: PlaybackState = PlaybackState.Idle,
        val isPlaying: Boolean = false,
        val isPaused: Boolean = false,
        val isTTSReady: Boolean = false,
        val speechRate: Float = 1.0f,
        val pitch: Float = 1.0f
    )
}
```

- [ ] **Step 3: 实现主布局**

```xml
<?xml version="1.0" encoding="utf-8"?>
<!-- app/src/main/res/layout/activity_main.xml -->
<androidx.coordinatorlayout.widget.CoordinatorLayout
    xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:app="http://schemas.android.com/apk/res-auto"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:background="#F5F5F5">

    <com.google.android.material.appbar.AppBarLayout
        android:layout_width="match_parent"
        android:layout_height="wrap_content">

        <com.google.android.material.appbar.MaterialToolbar
            android:id="@+id/toolbar"
            android:layout_width="match_parent"
            android:layout_height="?attr/actionBarSize"
            app:title="@string/app_name" />

    </com.google.android.material.appbar.AppBarLayout>

    <androidx.core.widget.NestedScrollView
        android:layout_width="match_parent"
        android:layout_height="match_parent"
        app:layout_behavior="@string/appbar_scrolling_view_behavior">

        <LinearLayout
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:orientation="vertical"
            android:padding="16dp">

            <!-- 权限状态卡片 -->
            <com.google.android.material.card.MaterialCardView
                android:id="@+id/permissionsCard"
                android:layout_width="match_parent"
                android:layout_height="wrap_content"
                android:layout_marginBottom="16dp"
                app:cardElevation="2dp">

                <LinearLayout
                    android:layout_width="match_parent"
                    android:layout_height="wrap_content"
                    android:orientation="vertical"
                    android:padding="16dp">

                    <TextView
                        android:layout_width="wrap_content"
                        android:layout_height="wrap_content"
                        android:text="权限状态"
                        android:textSize="14sp"
                        android:textStyle="bold" />

                    <TextView
                        android:id="@+id/permissionsStatusText"
                        android:layout_width="wrap_content"
                        android:layout_height="wrap_content"
                        android:layout_marginTop="8dp"
                        android:text="正在检查..."
                        android:textSize="12sp" />

                    <com.google.android.material.button.MaterialButton
                        android:id="@+id/grantPermissionsButton"
                        android:layout_width="wrap_content"
                        android:layout_height="wrap_content"
                        android:layout_marginTop="8dp"
                        android:text="授予权限"
                        style="@style/Widget.Material3.Button.OutlinedButton" />

                </LinearLayout>

            </com.google.android.material.card.MaterialCardView>

            <!-- TTS 状态卡片 -->
            <com.google.android.material.card.MaterialCardView
                android:id="@+id/ttsStatusCard"
                android:layout_width="match_parent"
                android:layout_height="wrap_content"
                android:layout_marginBottom="16dp"
                app:cardElevation="2dp">

                <LinearLayout
                    android:layout_width="match_parent"
                    android:layout_height="wrap_content"
                    android:orientation="vertical"
                    android:padding="16dp">

                    <TextView
                        android:layout_width="wrap_content"
                        android:layout_height="wrap_content"
                        android:text="语音合成引擎"
                        android:textSize="14sp"
                        android:textStyle="bold" />

                    <TextView
                        android:id="@+id/ttsStatusText"
                        android:layout_width="wrap_content"
                        android:layout_height="wrap_content"
                        android:layout_marginTop="8dp"
                        android:text="初始化中..."
                        android:textSize="12sp" />

                </LinearLayout>

            </com.google.android.material.card.MaterialCardView>

            <!-- 测试输入区域 -->
            <com.google.android.material.card.MaterialCardView
                android:layout_width="match_parent"
                android:layout_height="wrap_content"
                android:layout_marginBottom="16dp"
                app:cardElevation="2dp">

                <LinearLayout
                    android:layout_width="match_parent"
                    android:layout_height="wrap_content"
                    android:orientation="vertical"
                    android:padding="16dp">

                    <TextView
                        android:layout_width="wrap_content"
                        android:layout_height="wrap_content"
                        android:text="测试朗读"
                        android:textSize="14sp"
                        android:textStyle="bold" />

                    <com.google.android.material.textfield.TextInputLayout
                        android:layout_width="match_parent"
                        android:layout_height="wrap_content"
                        android:layout_marginTop="8dp"
                        app:hintEnabled="true">

                        <com.google.android.material.textfield.TextInputEditText
                            android:id="@+id/testTextInput"
                            android:layout_width="match_parent"
                            android:layout_height="wrap_content"
                            android:hint="输入要朗读的文本"
                            android:minHeight="100dp"
                            android:gravity="top"
                            android:text="你好，我是呱呱。很高兴认识你！" />

                    </com.google.android.material.textfield.TextInputLayout>

                    <LinearLayout
                        android:layout_width="match_parent"
                        android:layout_height="wrap_content"
                        android:layout_marginTop="8dp"
                        android:orientation="horizontal"
                        android:gravity="center">

                        <com.google.android.material.button.MaterialButton
                            android:id="@+id/playButton"
                            android:layout_width="wrap_content"
                            android:layout_height="wrap_content"
                            android:layout_marginEnd="8dp"
                            android:text="播放"
                            app:icon="@drawable/ic_play" />

                        <com.google.android.material.button.MaterialButton
                            android:id="@+id/pauseButton"
                            android:layout_width="wrap_content"
                            android:layout_height="wrap_content"
                            android:layout_marginEnd="8dp"
                            android:text="暂停"
                            app:icon="@drawable/ic_pause"
                            style="@style/Widget.Material3.Button.OutlinedButton" />

                        <com.google.android.material.button.MaterialButton
                            android:id="@+id/stopButton"
                            android:layout_width="wrap_content"
                            android:layout_height="wrap_content"
                            android:text="停止"
                            app:icon="@drawable/ic_stop"
                            style="@style/Widget.Material3.Button.OutlinedButton" />

                    </LinearLayout>

                </LinearLayout>

            </com.google.android.material.card.MaterialCardView>

            <!-- 语速调节 -->
            <com.google.android.material.card.MaterialCardView
                android:layout_width="match_parent"
                android:layout_height="wrap_content"
                android:layout_marginBottom="16dp"
                app:cardElevation="2dp">

                <LinearLayout
                    android:layout_width="match_parent"
                    android:layout_height="wrap_content"
                    android:orientation="vertical"
                    android:padding="16dp">

                    <TextView
                        android:layout_width="wrap_content"
                        android:layout_height="wrap_content"
                        android:text="语速调节"
                        android:textSize="14sp"
                        android:textStyle="bold" />

                    <SeekBar
                        android:id="@+id/speedSeekBar"
                        android:layout_width="match_parent"
                        android:layout_height="wrap_content"
                        android:layout_marginTop="8dp"
                        android:min="50"
                        android:max="200"
                        android:progress="100" />

                    <TextView
                        android:id="@+id/speedText"
                        android:layout_width="wrap_content"
                        android:layout_height="wrap_content"
                        android:layout_marginTop="4dp"
                        android:text="1.0x"
                        android:textSize="12sp" />

                </LinearLayout>

            </com.google.android.material.card.MaterialCardView>

        </LinearLayout>

    </androidx.core.widget.NestedScrollView>

</androidx.coordinatorlayout.widget.CoordinatorLayout>
```

- [ ] **Step 4: 实现 MainActivity**

```kotlin
// app/src/main/java/com/guagua/reader/ui/MainActivity.kt
package com.guagua.reader.ui

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.guagua.reader.R
import com.guagua.reader.data.repository.ContentRepository
import com.guagua.reader.databinding.ActivityMainBinding
import com.guagua.reader.player.PlaybackController
import com.guagua.reader.tts.TTSEngine
import com.guagua.reader.ui.viewmodel.MainViewModel

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var permissionsManager: PermissionsManager
    private lateinit var ttsEngine: TTSEngine
    private lateinit var playbackController: PlaybackController
    private lateinit var contentRepository: ContentRepository

    private val viewModel: MainViewModel by viewModels {
        val tts = TTSEngine(this)
        val controller = PlaybackController(tts)
        val repo = ContentRepository.getInstance()

        this.ttsEngine = tts
        this.playbackController = controller
        this.contentRepository = repo

        MainViewModel(repo, controller, tts)
    }

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        updatePermissionsUI()
    }

    private val accessibilityLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        updatePermissionsUI()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        permissionsManager = PermissionsManager(this)

        setupUI()
        updatePermissionsUI()
        observeViewModel()
    }

    private fun setupUI() {
        binding.toolbar.setTitle(R.string.app_name)

        // Permissions button
        binding.grantPermissionsButton.setOnClickListener {
            requestPermissions()
        }

        // Open accessibility settings
        binding.permissionsCard.setOnClickListener {
            if (!permissionsManager.isAccessibilityServiceEnabled()) {
                openAccessibilitySettings()
            }
        }

        // Playback controls
        binding.playButton.setOnClickListener {
            val text = binding.testTextInput.text?.toString() ?: return@setOnClickListener
            viewModel.startReading(text, "手动输入")
        }

        binding.pauseButton.setOnClickListener {
            if (viewModel.uiState.value.isPlaying) {
                viewModel.pauseReading()
            } else {
                viewModel.resumeReading()
            }
        }

        binding.stopButton.setOnClickListener {
            viewModel.stopReading()
        }

        // Speed control
        binding.speedSeekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                val rate = progress / 100f
                binding.speedText.text = String.format("%.1fx", rate)
                if (fromUser) {
                    viewModel.setSpeechRate(rate)
                }
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })
    }

    private fun requestPermissions() {
        val missing = permissionsManager.getMissingPermissions()
        if (missing.isNotEmpty()) {
            permissionLauncher.launch(missing.toTypedArray())
        }
    }

    private fun openAccessibilitySettings() {
        val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
        accessibilityLauncher.launch(intent)
    }

    private fun updatePermissionsUI() {
        val allGranted = permissionsManager.areAllGranted()
        val accessibilityEnabled = permissionsManager.isAccessibilityServiceEnabled()

        val statusText = buildString {
            append("录音权限: ${if (allGranted) "✓" else "✗"}\n")
            append("通知权限: ${if (allGranted) "✓" else "✗"}\n")
            append("无障碍服务: ${if (accessibilityEnabled) "✓" else "✗"}")
        }

        binding.permissionsStatusText.text = statusText
        binding.grantPermissionsButton.visibility =
            if (allGranted) View.GONE else View.VISIBLE

        // Show accessibility card highlight if not enabled
        if (!accessibilityEnabled) {
            binding.permissionsCard.strokeColor = ContextCompat.getColor(this, android.R.color.holo_red_light)
            binding.permissionsCard.strokeWidth = 2
        } else {
            binding.permissionsCard.strokeWidth = 0
        }
    }

    private fun observeViewModel() {
        viewModel.uiState.collectWithLifecycle { state ->
            // Update TTS status
            binding.ttsStatusText.text =
                if (state.isTTSReady) "✓ 语音引擎已就绪" else "初始化中..."

            // Update play/pause button
            binding.pauseButton.apply {
                if (state.isPlaying) {
                    text = "暂停"
                    icon = ContextCompat.getDrawable(this@MainActivity, R.drawable.ic_pause)
                } else {
                    text = "继续"
                    icon = ContextCompat.getDrawable(this@MainActivity, R.drawable.ic_play)
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        ttsEngine.shutdown()
    }
}
```

- [ ] **Step 5: 添加 SeekBar import**

```kotlin
// 在 MainActivity.kt 顶部添加 import
import android.widget.SeekBar
import androidx.lifecycle.lifecycle.collectWithLifecycle
import android.view.View
```

- [ ] **Step 6: 提交**

```bash
git add app/src/main/java/com/guagua/reader/ui app/src/main/res/layout
git commit -m "feat: implement main activity and permissions handling"
```

---

## Chunk 7: 测试与验证

### Task 7: 添加集成测试

**Files:**
- Create: `app/src/androidTest/java/com/guagua/reader/MainActivityTest.kt`
- Create: `app/src/test/java/com/guagua/reader/integration/ReaderFlowTest.kt`

- [ ] **Step 1: 编写集成测试**

```kotlin
// app/src/androidTest/java/com/guagua/reader/MainActivityTest.kt
package com.guagua.reader

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.rule.ActivityTestRule
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MainActivityTest {

    @get:Rule
    val activityRule = ActivityTestRule(MainActivity::class.java)

    @Test
    fun useAppContext() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        assertEquals("com.guagua.reader", context.packageName)
    }

    @Test
    fun activityLaunchesSuccessfully() {
        val activity = activityRule.activity
        assertNotNull(activity)
    }
}
```

- [ ] **Step 2: 编写流程测试**

```kotlin
// app/src/test/java/com/guagua/reader/integration/ReaderFlowTest.kt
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
```

- [ ] **Step 3: 运行测试**

```bash
./gradlew test
./gradlew connectedAndroidTest
```
Expected: PASS

- [ ] **Step 4: 提交**

```bash
git add app/src/androidTest app/src/test
git commit -m "test: add integration tests"
```

---

## 完成检查清单

在完成所有任务后，验证以下内容：

- [ ] 应用可以正常编译和安装
- [ ] 启动后可以正确检查权限状态
- [ ] 可以授予录音、通知权限
- [ ] TTS 引擎正常初始化
- [ ] 输入文本后可以正常播放
- [ ] 播放控制（暂停/继续/停止）正常工作
- [ ] 语速调节正常工作
- [ ] 无障碍服务可以正常启用（需要手动在设置中启用）
- [ ] 通知栏显示正确的播放控制

---

## 下一步

完成本计划后，可以继续开发：
1. **语音唤醒功能** - 使用 Porcupine 或其他唤醒词检测库
2. **语音指令识别** - 集成 SpeechRecognizer
3. **声音克隆** - 集成 Coqui TTS 或类似服务
4. **离线模式** - 下载并使用本地 TTS 模型
