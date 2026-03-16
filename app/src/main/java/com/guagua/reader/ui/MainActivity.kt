package com.guagua.reader.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.SeekBar
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.guagua.reader.R
import kotlinx.coroutines.launch
import com.guagua.reader.data.repository.ContentRepository
import com.guagua.reader.databinding.ActivityMainBinding
import com.guagua.reader.player.PlaybackController
import com.guagua.reader.service.FloatingButtonService
import com.guagua.reader.service.VoiceWakeService
import com.guagua.reader.tts.TTSEngine
import com.guagua.reader.ui.viewmodel.MainViewModel
import android.text.SpannedString

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var viewModel: MainViewModel
    private lateinit var ttsEngine: TTSEngine
    private lateinit var playbackController: PlaybackController
    private lateinit var contentRepository: ContentRepository

    private var isFloatingButtonEnabled = false

    // 悬浮窗权限请求
    private val overlayPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        if (canDrawOverlays()) {
            toggleFloatingButton(true)
        } else {
            Toast.makeText(this, "需要悬浮窗权限才能显示浮动按钮", Toast.LENGTH_LONG).show()
            binding.floatingButtonSwitch.isChecked = false
        }
    }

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

        // 检查并引导开启无障碍服务
        checkAccessibilityService()

        // 检查浮动按钮状态
        isFloatingButtonEnabled = canDrawOverlays()
    }

    private fun setupUI() {
        binding.toolbar.setTitle(R.string.app_name)

        // 浮动按钮开关
        binding.floatingButtonSwitch.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) {
                if (!canDrawOverlays()) {
                    // 请求悬浮窗权限
                    requestOverlayPermission()
                } else {
                    toggleFloatingButton(true)
                }
            } else {
                toggleFloatingButton(false)
            }
        }

        // 恢复浮动按钮开关状态
        binding.floatingButtonSwitch.isChecked = isFloatingButtonEnabled

        // 无障碍服务设置按钮
        binding.accessibilitySettingsButton.setOnClickListener {
            openAccessibilitySettings()
        }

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

    private fun canDrawOverlays(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Settings.canDrawOverlays(this)
        } else {
            true
        }
    }

    private fun requestOverlayPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            )
            overlayPermissionLauncher.launch(intent)
        }
    }

    private fun toggleFloatingButton(enable: Boolean) {
        val intent = Intent(this, FloatingButtonService::class.java)
        intent.action = if (enable) {
            FloatingButtonService.ACTION_SHOW
        } else {
            FloatingButtonService.ACTION_HIDE
        }
        startService(intent)
        isFloatingButtonEnabled = enable

        if (enable) {
            Toast.makeText(this, "浮动按钮已开启，屏幕上会出现一个绿色按钮", Toast.LENGTH_LONG).show()
        }
    }

    private fun openAccessibilitySettings() {
        val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
        startActivity(intent)
        Toast.makeText(this, "请找到\"呱呱\"并开启无障碍服务", Toast.LENGTH_LONG).show()
    }

    private fun checkAccessibilityService() {
        // 检查无障碍服务是否已启用
        // 这里简化处理，实际可以通过系统设置检查
        // 我们通过UI提示用户手动开启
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
