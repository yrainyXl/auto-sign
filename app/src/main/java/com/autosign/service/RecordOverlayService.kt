package com.autosign.service

import android.annotation.SuppressLint
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.WindowManager
import android.widget.TextView
import android.widget.Toast

/**
 * 悬浮窗录制服务：
 * 1. 全屏透明层捕获点击坐标
 * 2. 捕获后录入坐标，同时通过 AccessibilityService 自动回放点击到底层 app
 * 3. 短暂冷却期（防止重复录入），然后恢复捕获
 * 4. 小悬浮按钮：可拖动，点击停止录制
 */
class RecordOverlayService : Service() {
    private var windowManager: WindowManager? = null
    private var touchLayer: TextView? = null
    private var btnView: TextView? = null
    private var touchParams: WindowManager.LayoutParams? = null
    private val handler = Handler(Looper.getMainLooper())
    private var cooldown = false
    private var lastRecordTime = 0L

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        addTouchLayer()
        addStopButton()
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun addTouchLayer() {
        val wm = windowManager ?: return
        val type = overlayType()

        val layer = TextView(this).apply {
            setBackgroundColor(0x08FF0000)
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT,
        )
        params.gravity = Gravity.TOP or Gravity.START

        layer.setOnTouchListener { _, event ->
            if (event.action == MotionEvent.ACTION_UP && !cooldown) {
                val now = System.currentTimeMillis()
                if (now - lastRecordTime < 2500) return@setOnTouchListener true
                lastRecordTime = now

                val x = event.rawX.toInt()
                val y = event.rawY.toInt()

                // 录入坐标
                onPointRecorded?.invoke(x, y)
                Toast.makeText(this, "录入: ($x, $y)", Toast.LENGTH_SHORT).show()

                // 先进入冷却 + 穿透，让透明层不再拦截触摸
                cooldown = true
                setTouchable(false)

                // 等一帧让 WindowManager 布局生效，再回放点击
                handler.post {
                    SignAccessibilityService.instance?.replayTap(x.toFloat(), y.toFloat())
                }

                // 冷却结束后恢复捕获
                handler.postDelayed({
                    cooldown = false
                    setTouchable(true)
                }, 2500)
            }
            true // 消费事件，不传递
        }

        touchLayer = layer
        touchParams = params
        wm.addView(layer, params)
    }

    private fun setTouchable(touchable: Boolean) {
        val wm = windowManager ?: return
        val layer = touchLayer ?: return
        val params = touchParams ?: return

        params.flags = if (touchable) {
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
        } else {
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
        }
        try { wm.updateViewLayout(layer, params) } catch (_: Exception) { }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun addStopButton() {
        val wm = windowManager ?: return
        val type = overlayType()

        val btn = TextView(this).apply {
            text = "● 录制中 - 点此停止"
            setTextColor(0xFFFFFFFF.toInt())
            setBackgroundColor(0xCCFF0000.toInt())
            setPadding(24, 16, 24, 16)
            textSize = 13f
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT,
        )
        params.gravity = Gravity.TOP or Gravity.END
        params.x = 16
        params.y = 100

        var startX = 0f; var startY = 0f
        var startParamX = 0; var startParamY = 0
        var moved = false

        btn.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    startX = event.rawX; startY = event.rawY
                    startParamX = params.x; startParamY = params.y
                    moved = false; true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (startX - event.rawX).toInt()
                    val dy = (event.rawY - startY).toInt()
                    if (Math.abs(dx) > 10 || Math.abs(dy) > 10) moved = true
                    params.x = startParamX + dx
                    params.y = startParamY + dy
                    wm.updateViewLayout(btn, params)
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) stopSelf(); true
                }
                else -> false
            }
        }

        btnView = btn
        wm.addView(btn, params)
    }

    private fun overlayType(): Int =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        else
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        touchLayer?.let { windowManager?.removeView(it) }
        btnView?.let { windowManager?.removeView(it) }
        touchLayer = null; btnView = null
        onPointRecorded = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        var onPointRecorded: ((x: Int, y: Int) -> Unit)? = null

        fun start(context: Context, callback: (x: Int, y: Int) -> Unit) {
            onPointRecorded = callback
            context.startService(Intent(context, RecordOverlayService::class.java))
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, RecordOverlayService::class.java))
        }
    }
}
