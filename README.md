<p align="center">
  <img src="assets/app_icon.png" width="128" height="128" alt="AuraChat Logo" />
</p>

<h1 align="center">AuraChat</h1>

<p align="center">
  极简纯净的 Android 原生 AI 聊天客户端 · 自由接入多平台 API · 一键拍照识图 · 内置热门模型图标
</p>

<p align="center">
  <a href="https://github.com/KLyeye351/AuraChat/actions/workflows/build-apk.yml">
    <img src="https://github.com/KLyeye351/AuraChat/actions/workflows/build-apk.yml/badge.svg" alt="Build Android APK" />
  </a>
</p>

---

## 核心特性

- **自由接入多协议 API（BYOK）**
  - **OpenAI 兼容协议**：支持 OpenAI、DeepSeek、通义千问、Kimi、智谱 GLM、Grok、Llama (Groq)、Mistral、豆包、OpenRouter、OneAPI/NewAPI 及本地 Ollama。
  - **Anthropic Claude 原生协议**：支持 `/v1/messages` 流式输出、多模态图片输入与 Thinking 思考块。
  - **Google Gemini 原生协议**：支持 `streamGenerateContent` SSE 流式与 `inlineData` 视觉理解。
  - 支持 **一键拉取远端模型列表** 与 **实时连通性 / 延迟测试**。
- **内置 12 款热门模型官方标准矢量图标**
  - 采用与主流开源生态一致的标准矢量图形（原生 Android `VectorDrawable`）：**OpenAI、Claude、Gemini、DeepSeek、通义千问、Grok、Kimi、智谱 GLM、Meta / Llama、Mistral、豆包、自定义 API**，并自动适配浅色与深色模式。
  - 接入聚合中转站（如 OpenRouter / OneAPI）时自动按模型 ID 识别并匹配对应图标。
- **思考深度一键调节（Thinking Effort）**
  - 对话输入栏内置 **默认 / 关闭 / 浅度 / 中度 / 深度 / 极致** 六档思考深度快捷切换，并在设置页同步保存。
  - 自动适配 DeepSeek V4（`reasoning_effort` + `thinking`）、OpenAI GPT-6 / Grok、Anthropic Claude 5.5 自适应思考（`output_config.effort`）、Google Gemini 4（`thinkingConfig.thinkingLevel`）、通义千问（`enable_thinking` + `thinking_budget`）与智谱 GLM / 豆包。
- **一键调用系统相机与视觉多模态**
  - 集成 Android 原生 `TakePicture` + `FileProvider` + 运行时相机权限申请。
  - 自动读取 EXIF 方向校正、等比压缩、私有目录持久化并 Base64 编码上传，同时支持现代 Photo Picker 多图选择与全屏预览。
- **极简纯净风与本地隐私**
  - 低饱和黑白灰设计语言，支持浅色 / 深色 / 跟随系统无缝切换。
  - 流式实时响应、随时中止生成、`<think>` 与 `reasoning_content` 思考过程折叠卡片、自定义 Markdown 与可一键复制代码块。
  - 所有 API Key、聊天记录与拍摄照片仅保存在本机，请求由手机直连你配置的接口地址。

## 下载与构建

### 方式一：直接下载云端编译的 APK（推荐）

打开仓库顶部的 [**Actions → Build Android APK**](https://github.com/KLyeye351/AuraChat/actions/workflows/build-apk.yml)，点进最新一次成功的构建记录，在底部 **Artifacts** 区域下载 `AuraChat-debug-apk` 解压即可安装到安卓手机。

### 方式二：Android Studio 本地编译

1. 使用 **Android Studio Ladybug (2024.2)+**（JDK 17，Android SDK 35）打开本项目根目录。
2. 等待 Gradle 自动同步 `gradle/libs.versions.toml` 中的依赖。
3. 连接安卓设备点击 **Run**，或通过 **Build → Generate App Bundles or APKs → Build APK(s)** 导出安装包。

## 目录结构

```text
AuraChat/
├── .github/workflows/build-apk.yml  # GitHub Actions 自动编译 Debug APK
├── assets/app_icon.png              # 1024×1024 应用主图标
├── gradle/libs.versions.toml        # 统一依赖版本管理
└── app/src/main/
    ├── AndroidManifest.xml          # 相机 / 网络权限与 FileProvider 声明
    ├── res/                         # 自适应图标、单色主题图标与全密度 mipmap
    └── java/com/aurachat/app/
        ├── data/                    # Room 数据库、DataStore、多协议流式客户端
        ├── util/ImageUtils.kt       # 相机拍照、EXIF 校正、压缩与 Base64 编码
        └── ui/                      # 极简主题、12 款模型矢量图标与全部界面
```
