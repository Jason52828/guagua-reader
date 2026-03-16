package com.guagua.reader.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.os.IBinder
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import androidx.core.app.NotificationCompat
import com.guagua.reader.R

/**
 * 语音唤醒服务
 * 监听"读一下"命令，触发无障碍服务读取屏幕
 */
class VoiceWakeService : Service() {

    private var speechRecognizer: SpeechRecognizer? = null
    private var isListening = false
    private val TAG = "VoiceWakeService"

    companion object {
        const val CHANNEL_ID = "voice_wake_channel"
        const val NOTIFICATION_ID = 1001
        const val ACTION_START_LISTENING = "com.guagua.reader.START_LISTENING"
        const val ACTION_STOP_LISTENING = "com.guagua.reader.STOP_LISTENING"
    }

    override fun onCreate() {
        super.onCreate()
        Log.d(TAG, "VoiceWakeService onCreate")
        createNotificationChannel()
        setupSpeechRecognizer()
        Log.d(TAG, "SpeechRecognizer created: ${speechRecognizer != null}")
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Log.d(TAG, "onStartCommand, action: ${intent?.action}")
        when (intent?.action) {
            ACTION_START_LISTENING -> {
                Log.d(TAG, "ACTION_START_LISTENING received")
                startForeground(NOTIFICATION_ID, createNotification())
                startListening()
            }
            ACTION_STOP_LISTENING -> {
                Log.d(TAG, "ACTION_STOP_LISTENING received")
                stopListening()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
        return START_STICKY
    }

    override fun onBind(intent: android.content.Intent?): IBinder? = null

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "语音唤醒",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "监听\"读一下\"命令"
        }

        val notificationManager = getSystemService(NotificationManager::class.java)
        notificationManager.createNotificationChannel(channel)
    }

    private fun createNotification(): Notification {
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("呱呱正在监听")
            .setContentText("说\"呱呱\"即可朗读文章")
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setOngoing(true)
            .build()
    }

    private fun setupSpeechRecognizer() {
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this)

        speechRecognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: android.os.Bundle?) {
                Log.d(TAG, "Ready for speech")
            }

            override fun onBeginningOfSpeech() {
                Log.d(TAG, "Beginning of speech")
            }

            override fun onRmsChanged(rmsdB: Float) {}

            override fun onBufferReceived(buffer: ByteArray?) {}

            override fun onEndOfSpeech() {
                Log.d(TAG, "End of speech")
            }

            override fun onError(error: Int) {
                Log.e(TAG, "Speech recognition error: $error")
                // 错误后重新开始监听
                if (isListening) {
                    handler.postDelayed({ startListening() }, 1000)
                }
            }

            override fun onResults(results: android.os.Bundle?) {
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                if (!matches.isNullOrEmpty()) {
                    val command = matches[0].lowercase()
                    Log.d(TAG, "Heard: $command")

                    // 检测"呱呱"关键词
                    if (command.contains("呱呱")) {
                        Log.d(TAG, "Guagua command detected!")
                        triggerReading()
                    }

                    // 继续监听
                    handler.postDelayed({ startListening() }, 500)
                }
            }

            override fun onPartialResults(partialResults: android.os.Bundle?) {}

            override fun onEvent(eventType: Int, params: android.os.Bundle?) {}
        })
    }

    private val handler = android.os.Handler(android.os.Looper.getMainLooper())

    private fun startListening() {
        if (isListening) {
            Log.d(TAG, "Already listening, skipping")
            return
        }

        Log.d(TAG, "startListening called, speechRecognizer: ${speechRecognizer != null}")
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "zh-CN")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }

        try {
            Log.d(TAG, "Calling startListening...")
            speechRecognizer?.startListening(intent)
            isListening = true
            Log.d(TAG, "startListening called successfully, isListening=true")
        } catch (e: Exception) {
            Log.e(TAG, "Error starting speech recognition", e)
        }
    }

    private fun stopListening() {
        try {
            speechRecognizer?.stopListening()
            isListening = false
        } catch (e: Exception) {
            Log.e(TAG, "Error stopping speech recognition", e)
        }
    }

    private fun triggerReading() {
        // 调用无障碍服务读取屏幕
        ReaderAccessibilityService.getInstance()?.readScreen()
    }

    override fun onDestroy() {
        super.onDestroy()
        stopListening()
        speechRecognizer?.destroy()
    }
}
