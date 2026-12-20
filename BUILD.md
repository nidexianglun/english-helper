# English Helper APK 编译与使用

## 一、目录结构

```
apk/
├── settings.gradle
├── build.gradle
├── gradle.properties
├── gradle/wrapper/gradle-wrapper.properties
└── app/
    ├── build.gradle
    └── src/main/
        ├── AndroidManifest.xml
        ├── java/com/enghelper/
        │   ├── MainActivity.kt
        │   ├── HelperService.kt    无障碍服务（读题+点击）
        │   ├── FloatingBall.kt    悬浮球 UI
        │   └── AnswerEngine.kt    答题判断规则
        └── res/
            ├── layout/activity_main.xml
            ├── layout/float_ball.xml
            ├── drawable/ball_bg.xml
            ├── drawable/ic_launcher.xml
            ├── values/strings.xml
            ├── values/styles.xml
            └── xml/accessibility_config.xml
```

## 二、编译（三选一）

### 方式 A：Android Studio（推荐）
1. Open → 选 `apk/` 目录
2. 等 Gradle Sync 完成
3. Build → Build Bundle(s)/APK → Build APK(s)
4. 产物在 `app/build/outputs/apk/debug/app-debug.apk`

### 方式 B：命令行 gradle
```bash
cd apk
gradle assembleDebug
# 产物：app/build/outputs/apk/debug/app-debug.apk
```
（需本机已装 JDK 17 + Android SDK，或 `sdk.dir` 指向 SDK）

### 方式 C：无本地环境 → 用 GitHub Actions / 云编译
把 `apk/` 推到 GitHub，配一个 `assembleDebug` 的 workflow 即可产出 APK。

## 三、安装后的使用步骤（关键）

1. 打开 App → 点「1. 开启无障碍服务」→ 系统设置里找到「英语助手」→ 开启
2. 点「2. 授予悬浮窗权限」
3. 点「3. 启动悬浮球」
4. 打开微信/支付宝的目标小程序，切到英语题页面
5. **点一下悬浮球** → 显示「自动答题 ON」→ 自动读题并点击答案

悬浮球显示状态：`已选 xxx · 理由`。

## 四、已知边界（务必知道）

- **只对「选项是可点击节点」的题有效**。若小程序用 Canvas 画题目（无原生控件），
  无障碍读不到文字，需叠加「截图 + OCR」。这是另一条链路，可后续加。
- **规则内核目前覆盖**：be 动词、常见固定搭配、时态信号词。
  更复杂题型（阅读理解、从句、完形逻辑）需接 LLM API 兜底，
  在 `AnswerEngine.solve` 返回 `index == -1` 时调用。
- **答题核心判断正确率**取决于规则覆盖 + 是否接 LLM，不保证 100%。

## 五、扩展 LLM 兜底（可选）

`HelperService.solveFromRoot()` 里，当 `AnswerEngine.solve` 返回 `-1` 时，
把 stem + options 发给 LLM（连 `ocr_answer.py --llm=URL` 同一套 prompt），
拿回答案下标再 `performAction(CLICK)`。加一段 OkHttp POST 即可，需要联网。
