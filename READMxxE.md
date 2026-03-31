# RedNote-AI

RedNote-AI 是一个基于 Android 的移动应用示例，项目采用 Kotlin + Android Gradle 插件构建。该应用模块命名为 `app`，支持 Android SDK 26 以上，目标 SDK 34。

## 项目结构

- `app/` - Android 应用模块
  - `src/main/` - 主源码目录
  - `build.gradle` - 模块构建配置
- `build.gradle` - 根级 Gradle 插件声明
- `settings.gradle` - Gradle 项目设置
- `gradle/` - Gradle 包装器文件

## 功能概览

- Android 视图绑定 (`viewBinding`) 支持
- `RecyclerView` 列表支持
- `OkHttp` 网络请求依赖
- `Lifecycle` ViewModel 与 runtime 支持
- JSON 解析支持

## 环境要求

- Android Studio
- JDK 8 或更高
- Gradle Wrapper（项目内已包含）
- Android SDK 34

## 构建与运行

在项目根目录下执行：

```bash
./gradlew clean assembleDebug
```

在 Windows 上，如果使用命令提示符或 PowerShell：

```powershell
gradlew.bat clean assembleDebug
```

然后在 Android Studio 中打开该项目，或通过 `app` 模块直接运行。

## 依赖项

主要依赖包括：

- `androidx.core:core-ktx`
- `androidx.appcompat:appcompat`
- `com.google.android.material:material`
- `androidx.constraintlayout:constraintlayout`
- `androidx.lifecycle:lifecycle-viewmodel-ktx`
- `androidx.lifecycle:lifecycle-runtime-ktx`
- `com.squareup.okhttp3:okhttp`
- `org.json:json`
- `androidx.recyclerview:recyclerview`
- `androidx.activity:activity-ktx`

## 说明

该仓库适合作为 Android 移动端 AI/笔记类应用的基础模板。根据需要可以继续补充业务逻辑、AI 服务接入、界面优化等。
