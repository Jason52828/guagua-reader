package com.guagua.reader.ui

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.SeekBar
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.guagua.reader.R
import kotlinx.coroutines.launch
import com.guagua.reader.data.repository.ContentRepository
import com.guagua.reader.databinding.ActivityMainBinding
import com.guagua.reader.player.PlaybackController
import com.guagua.reader.tts.TTSEngine
import com.guagua.reader.ui.viewmodel.MainViewModel

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var viewModel: MainViewModel
    private lateinit var ttsEngine: TTSEngine
    private lateinit var playbackController: PlaybackController
    private lateinit var contentRepository: ContentRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Initialize components
        contentRepository = ContentRepository.getInstance()
        ttsEngine = TTSEngine(this)
        playbackController = PlaybackController(ttsEngine)
        viewModel = MainViewModel(contentRepository, playbackController, ttsEngine)

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupUI()
        observeViewModel()

        // 处理分享进来的文本
        handleSharedText()
    }

    private fun setupUI() {
        binding.toolbar.setTitle(R.string.app_name)

        // 播放控制
        binding.playButton.setOnClickListener {
            val text = binding.testTextInput.text?.toString()
            if (text.isNullOrBlank()) {
                Toast.makeText(this, "请先输入或分享文章", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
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

    private fun observeViewModel() {
        lifecycleScope.launch {
            repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    // Update TTS status
                    binding.ttsStatusText.text =
                        if (state.isTTSReady) "✓ 语音引擎已就绪" else "初始化中..."

                    // Update play/pause button
                    binding.pauseButton.apply {
                        if (state.isPlaying) {
                            text = "暂停"
                            icon = getDrawable(R.drawable.ic_pause)
                        } else {
                            text = "继续"
                            icon = getDrawable(R.drawable.ic_play)
                        }
                    }
                }
            }
        }
    }

    private fun handleSharedText() {
        // 检查是否有分享进来的文本
        val sharedText = when {
            intent.action == Intent.ACTION_SEND -> {
                intent.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString()
            }
            else -> null
        }

        if (!sharedText.isNullOrBlank()) {
            // 自动填充到输入框并开始朗读
            binding.testTextInput.setText(sharedText)
            Toast.makeText(this, "已接收分享的文章，点击播放开始朗读", Toast.LENGTH_LONG).show()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        ttsEngine.shutdown()
    }
}
