package com.enghelper

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

/**
 * 主界面：两个引导按钮 + 启动悬浮球。
 * 1. 开机引导开启无障碍服务
 * 2. 引导授予悬浮窗权限
 * 3. 启动悬浮球
 */
class MainActivity : AppCompatActivity() {

    @SuppressLint("SetTextI18n")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val tvHint = findViewById<TextView>(R.id.tv_hint)
        val btnA11y = findViewById<Button>(R.id.btn_a11y)
        val btnOverlay = findViewById<Button>(R.id.btn_overlay)
        val btnStart = findViewById<Button>(R.id.btn_start)

        btnA11y.setOnClickListener {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }

        btnOverlay.setOnClickListener {
            if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(this)) {
                startActivity(
                    Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:$packageName"))
                )
            }
        }

        btnStart.setOnClickListener {
            if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(this)) {
                tvHint.text = "请先授予悬浮窗权限"
                return@setOnClickListener
            }
            startService(Intent(this, FloatingBall::class.java))
            tvHint.text = "悬浮球已启动，点它切换自动答题。去小程序题目页试试。"
        }
    }
}
