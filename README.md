# 呱呱 (Guagua Reader)

一个简洁的Android文章朗读应用，支持浮动按钮一键朗读，让阅读更轻松。

## ✨ 功能特点

- 🎯 **浮动按钮朗读** - 屏幕上显示绿色浮动按钮，点击即可朗读当前文章
- 📱 **智能内容提取** - 自动识别文章正文，过滤评论、按钮等无关内容
- 🔄 **剪贴板监听** - 复制文章后自动朗读（支持微信公众号）
- 🎛️ **语速调节** - 支持0.5x-2.0x语速调整
- ⏸️ **播放控制** - 支持暂停、继续、停止
- 🔊 **系统TTS** - 使用Android系统语音合成，无需联网

## 📸 应用截图

![主界面](screenshots/main.png)
![浮动按钮](screenshots/floating_button.png)

## 🚀 使用方法

### 方式一：浮动按钮朗读（推荐）

1. 打开呱呱app
2. 开启"浮动按钮"开关（首次需要授予悬浮窗权限）
3. 屏幕上会出现绿色圆形按钮
4. 打开任何文章（浏览器、新闻App等）
5. 点一下绿色按钮，开始朗读
6. 切换文章后，再次点击按钮即可朗读新文章

### 方式二：剪贴板监听（适合微信公众号）

1. 开启呱呱的无障碍服务
2. 在微信文章中长按 → 全选 → 复制
3. 呱呱自动检测到复制内容并开始朗读

### 方式三：手动输入

1. 打开呱呱app
2. 在输入框粘贴文章内容
3. 点击"播放"按钮

## ⚙️ 权限说明

- **无障碍服务** - 必需，用于读取屏幕文章内容
- **悬浮窗权限** - 用于显示浮动按钮
- **通知权限** - 用于显示朗读状态

## 🛠️ 技术栈

- **语言**: Kotlin
- **架构**: MVVM + Coroutines
- **UI**: Material Design 3
- **TTS**: Android Speech Synthesis (系统自带)
- **最小SDK**: Android 7.0 (API 24)
- **目标SDK**: Android 14 (API 34)

## 📦 安装方式

### 从源码编译

```bash
git clone https://github.com/Jason52828/guagua-reader.git
cd guagua-reader
./gradlew assembleDebug
adb install app/build/outputs/apk/debug/app-debug.apk
```

### 下载APK

前往 [Releases](https://github.com/Jason52828/guagua-reader/releases) 页面下载最新版本

## 🔧 开发说明

### 项目结构

```
app/
├── src/main/java/com/guagua/reader/
│   ├── ui/
│   │   ├── MainActivity.kt          # 主界面
│   │   └── viewmodel/
│   │       └── MainViewModel.kt     # ViewModel
│   ├── service/
│   │   ├── ReaderAccessibilityService.kt  # 无障碍服务
│   │   ├── FloatingButtonService.kt       # 浮动按钮服务
│   │   ├── ReaderService.kt              # 朗读服务
│   │   └── VoiceWakeService.kt           # 语音唤醒服务
│   ├── tts/
│   │   └── TTSEngine.kt               # TTS引擎封装
│   ├── player/
│   │   └── PlaybackController.kt     # 播放控制器
│   └── data/
│       └── repository/
│           └── ContentRepository.kt   # 数据仓库
├── src/main/res/
│   ├── layout/                      # 布局文件
│   ├── values/                      # 资源文件
│   └── xml/                         # 配置文件
```

### 关键功能实现

#### 无障碍服务
使用Android AccessibilityService读取屏幕内容，智能识别文章正文：
- 过滤评论、点赞、分享等无关内容
- 支持普通网页和微信公众号文章

#### 浮动按钮
通过 WindowManager 显示悬浮窗，支持拖动和点击

#### TTS朗读
使用Android系统自带的Text-to-Speech引擎，无需额外依赖

## 🐛 已知问题

- **微信公众号限制** - 微信的反作弊机制阻止无障碍服务访问，建议使用"在浏览器打开"功能
- **部分应用不支持** - 某些应用可能无法通过无障碍服务读取内容

## 🤝 贡献

欢迎提交 Issue 和 Pull Request！

### 开发环境

- Android Studio Hedgehog | 2023.1.1
- JDK 17
- Gradle 8.2
- Kotlin 1.9.0

## 📄 开源协议

本项目采用 [MIT License](LICENSE) 开源协议。

## 🙏 致谢

- Material Design 3
- Android Speech Synthesis
- JetBrains

## 📮 联系方式

- GitHub: [@Jason52828](https://github.com/Jason52828)
- Email: (待添加)

---

如果这个项目对你有帮助，请给个 ⭐ Star 支持一下！
