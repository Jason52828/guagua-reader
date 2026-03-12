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
