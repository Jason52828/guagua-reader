package com.guagua.reader.service

import android.app.Service
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.util.Log
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.ImageView
import com.guagua.reader.R

/**
 * 悬浮按钮服务
 * 在屏幕上显示一个可拖动的按钮，点击即可朗读屏幕内容
 */
class FloatingButtonService : Service() {

    private lateinit var windowManager: WindowManager
    private var floatingButton: View? = null
    private var initialX: Int = 0
    private var initialY: Int = 0
    private var initialTouchX: Float = 0f
    private var initialTouchY: Float = 0f
    private var isDragging = false
    private var downTime: Long = 0
    private val TAG = "FloatingButtonService"

    companion object {
        const val ACTION_SHOW = "com.guagua.reader.SHOW_FLOATING_BUTTON"
        const val ACTION_HIDE = "com.guagua.reader.HIDE_FLOATING_BUTTON"
        private var instance: FloatingButtonService? = null

        fun getInstance(): FloatingButtonService? = instance
    }

    override fun onCreate() {
        super.onCreate()
        Log.d(TAG, "FloatingButtonService onCreate")
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        instance = this
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Log.d(TAG, "onStartCommand, action: ${intent?.action}")
        when (intent?.action) {
            ACTION_SHOW -> showFloatingButton()
            ACTION_HIDE -> hideFloatingButton()
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun showFloatingButton() {
        Log.d(TAG, "showFloatingButton called")
        if (floatingButton != null) {
            Log.d(TAG, "Floating button already exists")
            return
        }

        // 创建浮动按钮
        Log.d(TAG, "Creating floating button view")
        floatingButton = LayoutInflater.from(this).inflate(R.layout.floating_button, null)
        Log.d(TAG, "Floating button view created: ${floatingButton != null}")

        // 设置按钮样式
        val layoutParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE
            },
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        )

        // 设置初始位置（屏幕右侧中间）
        layoutParams.gravity = Gravity.END or Gravity.CENTER_VERTICAL
        layoutParams.x = 20
        layoutParams.y = 0

        // 添加触摸事件（拖动）
        floatingButton?.setOnTouchListener(object : View.OnTouchListener {
            override fun onTouch(view: View, event: MotionEvent): Boolean {
                return when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        initialX = layoutParams.x
                        initialY = layoutParams.y
                        initialTouchX = event.rawX
                        initialTouchY = event.rawY
                        isDragging = false
                        downTime = System.currentTimeMillis()
                        true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val deltaX = Math.abs(event.rawX - initialTouchX)
                        val deltaY = Math.abs(event.rawY - initialTouchY)
                        if (deltaX > 10 || deltaY > 10) {
                            isDragging = true
                            layoutParams.x = initialX + (event.rawX - initialTouchX).toInt()
                            layoutParams.y = initialY + (event.rawY - initialTouchY).toInt()
                            windowManager.updateViewLayout(floatingButton, layoutParams)
                        }
                        true
                    }
                    MotionEvent.ACTION_UP -> {
                        if (!isDragging && System.currentTimeMillis() - downTime < 300) {
                            // 这是点击事件
                            Log.d(TAG, "Floating button clicked!")
                            // 调用无障碍服务读取屏幕
                            val accessibilityService = ReaderAccessibilityService.getInstance()
                            Log.d(TAG, "Accessibility service: ${accessibilityService != null}")
                            accessibilityService?.readScreen()
                        }
                        true
                    }
                    else -> false
                }
            }
        })

        // 添加到窗口
        Log.d(TAG, "Adding floating button to window")
        windowManager.addView(floatingButton, layoutParams)
        Log.d(TAG, "Floating button added successfully")
    }

    private fun hideFloatingButton() {
        if (floatingButton != null) {
            windowManager.removeView(floatingButton)
            floatingButton = null
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        hideFloatingButton()
        instance = null
    }
}
