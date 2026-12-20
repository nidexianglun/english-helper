package com.enghelper

import android.app.Service
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.TextView

/**
 * 悬浮球 + 状态悬浮条。简洁 UI：
 *  - 一个小圆球，点一下切换自动答题开关
 *  - 拖动可移动位置
 *  - 状态文字显示「已选答案/理由」
 */
class FloatingBall : Service() {

    companion object {
        @Volatile private var statusView: TextView? = null
        @Volatile private var running = false
        private var wm: WindowManager? = null

        fun update(msg: String) {
            statusView?.post { statusView?.text = msg }
        }
        fun isRunning() = running
    }

    private lateinit var ball: View
    private var lp: WindowManager.LayoutParams? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        running = true
        wm = getSystemService(WINDOW_SERVICE) as WindowManager

        // 悬浮球
        val inflater = LayoutInflater.from(this)
        ball = inflater.inflate(R.layout.float_ball, null)
        lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            if (Build.VERSION.SDK_INT >= 26)
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 60; y = 300
        }
        statusView = ball.findViewById(R.id.ball_text)
        wm!!.addView(ball, lp)

        // 点击切换 + 拖动
        ball.setOnClickListener {
            HelperService.instance?.toggle()
        }
        ball.setOnTouchListener(object : View.OnTouchListener {
            private var downX = 0f; private var downY = 0f
            private var moved = false
            override fun onTouch(v: View, e: MotionEvent): Boolean {
                when (e.action) {
                    MotionEvent.ACTION_DOWN -> {
                        downX = e.rawX; downY = e.rawY; moved = false
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val dx = e.rawX - downX; val dy = e.rawY - downY
                        if (dx * dx + dy * dy > 100) moved = true
                        lp?.let {
                            it.x = (it.x + dx).toInt(); it.y = (it.y + dy).toInt()
                            wm?.updateViewLayout(ball, it)
                        }
                        downX = e.rawX; downY = e.rawY
                    }
                    MotionEvent.ACTION_UP -> if (!moved) v.performClick()
                }
                return true
            }
        })
    }

    override fun onDestroy() {
        running = false
        ball?.let { wm?.removeView(it) }
        statusView = null
        super.onDestroy()
    }
}
