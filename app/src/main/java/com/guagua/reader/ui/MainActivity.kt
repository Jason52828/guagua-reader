package com.guagua.reader.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.SeekBar
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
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

        // 启动时自动请求权限
        requestPermissionsIfNeeded()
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
            append("通知权限: ${if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                if (ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.POST_NOTIFICATIONS) ==
                    android.content.pm.PackageManager.PERMISSION_GRANTED) "✓" else "✗"
            } else {
                "✓"
            }}\n")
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
                            icon = ContextCompat.getDrawable(this@MainActivity, R.drawable.ic_pause)
                        } else {
                            text = "继续"
                            icon = ContextCompat.getDrawable(this@MainActivity, R.drawable.ic_play)
                        }
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        ttsEngine.shutdown()
    }

    private fun requestPermissionsIfNeeded() {
        // 自动请求运行时权限
        val missing = permissionsManager.getMissingPermissions()
        if (missing.isNotEmpty()) {
            // 延迟一点请求，让用户先看到界面
            binding.root.postDelayed({
                permissionLauncher.launch(missing.toTypedArray())
            }, 500)
        }

        // 提醒用户开启无障碍服务
        if (!permissionsManager.isAccessibilityServiceEnabled()) {
            binding.root.postDelayed({
                showAccessibilityGuideDialog()
            }, 1000)
        }
    }

    private fun showAccessibilityGuideDialog() {
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("开启无障碍服务")
            .setMessage("呱呱需要无障碍服务权限来读取屏幕上的文章内容。\n\n开启步骤：\n1. 点击下方按钮\n2. 找到「呱呱」\n3. 开启开关")
            .setPositiveButton("去设置") { _, _ ->
                openAccessibilitySettings()
            }
            .setNegativeButton("稍后", null)
            .setCancelable(false)
            .show()
    }
}
