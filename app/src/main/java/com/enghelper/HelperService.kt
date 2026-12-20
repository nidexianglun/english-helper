package com.enghelper

import android.accessibilityservice.AccessibilityService
import android.graphics.Rect
import android.os.Build
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import java.util.LinkedList

/**
 * 无障碍服务：读题 + 自动点击。
 * 悬浮球触发后，遍历当前窗口所有节点，
 * 找到题干（含 "___" 或问句）和选项（A/B/C/D），
 * 调用 AnswerEngine 判断答案，再对目标选项 performAction(CLICK)。
 */
class HelperService : AccessibilityService() {

    companion object {
        @Volatile var instance: HelperService? = null
        @Volatile var autoMode = false   // 悬浮球开关
    }

    override fun onServiceConnected() {
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (!autoMode) return
        // 只在窗口内容变化或滚动时尝试答题（节流靠时间戳）
        if (System.currentTimeMillis() - lastSolve < 1200) return
        solveFromRoot()
    }

    override fun onInterrupt() {}

    override fun onDestroy() {
        instance = null
        autoMode = false
    }

    private var lastSolve = 0L

    /** 从根节点遍历，抽取题干与选项，判断并点击 */
    fun solveFromRoot() {
        val root = rootInActiveWindow ?: return
        val nodes = collect(root)
        val texts = nodes.mapNotNull { it.text?.toString() }.filter { it.isNotBlank() }

        // 题干：含填空或问号，且不是纯选项
        val stem = texts.firstOrNull { t ->
            (t.contains("___") || t.contains("____") || t.endsWith("?")) &&
            !t.matches(Regex("^\\s*[A-D][.、)]?.*", RegexOption.IGNORE_CASE))
        } ?: return

        // 选项：匹配 A/B/C/D 开头
        val options = mutableListOf<Pair<String, AccessibilityNodeInfo>>()
        for (n in nodes) {
            val t = n.text?.toString() ?: continue
            if (t.matches(Regex("^\\s*[A-Da-d][.、):]\\s*.+")) && n.isClickable) {
                options.add(t to n)
            }
        }
        // 若选项本身不可点击，取其 clickable 父节点
        if (options.isEmpty()) {
            for (n in nodes) {
                val t = n.text?.toString() ?: continue
                if (t.matches(Regex("^\\s*[A-Da-d][.、):]\\s*.+"))) {
                    var p = n
                    while (p != null && !p.isClickable && p.parent != null) p = p.parent
                    if (p != null && p.isClickable) options.add(t to p)
                }
            }
        }
        if (options.size < 2) return

        val optTexts = options.map { it.first }
        val result = AnswerEngine.solve(stem, optTexts)
        if (result.index < 0 || result.index >= options.size) return

        lastSolve = System.currentTimeMillis()
        clickNode(options[result.index].second)
        FloatingBall.update("已选 ${result.answerText} · ${result.reason}")
    }

    /** 点击节点优先 performAction，失败则用手势坐标点 */
    private fun clickNode(node: AccessibilityNodeInfo) {
        if (node.performAction(AccessibilityNodeInfo.ACTION_CLICK)) return
        val rect = Rect()
        node.getBoundsInScreen(rect)
        if (rect.isEmpty) return
        val cx = rect.centerX().toFloat()
        val cy = rect.centerY().toFloat()
        dispatchGesture(
            android.accessibilityservice.GestureDescription.Builder()
                .addStroke(
                    android.accessibilityservice.GestureDescription.StrokeDescription(
                        android.graphics.Path().apply { moveTo(cx, cy) }, 0, 80
                    )
                ).build(), null, null
        )
    }

    /** 广度优先收集所有节点 */
    private fun collect(root: AccessibilityNodeInfo): List<AccessibilityNodeInfo> {
        val out = mutableListOf<AccessibilityNodeInfo>()
        val q = LinkedList<AccessibilityNodeInfo>()
        q.add(root)
        while (q.isNotEmpty()) {
            val n = q.poll() ?: continue
            out.add(n)
            for (i in 0 until n.childCount) {
                n.getChild(i)?.let { q.add(it) }
            }
        }
        return out
    }

    /** 主屏悬浮球触发入口 */
    fun toggle() {
        autoMode = !autoMode
        FloatingBall.update(if (autoMode) "自动答题 ON" else "自动答题 OFF")
        if (autoMode) solveFromRoot()
    }
}
