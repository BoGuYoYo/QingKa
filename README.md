# 轻卡 (QingKa)

一款简洁圆润的 Android 原生饮食热量记录 App（Kotlin + Jetpack Compose），交互风格参考薄荷健康，核心特色为**自带 OpenAI 兼容多模态大模型 API 进行拍照/相册自动估算大卡与营养素**，所有饮食与体重数据仅存于本机 SQLite。

## 核心特性

- **拍照 / 相册 AI 识热量**：调用系统相机或 Android Photo Picker 选图，图片本地压缩（长边 ≤ 1024px，JPEG q80）后直接发送至你配置的视觉大模型，自动估算每道食物的克数、千卡/千焦与碳水/蛋白/脂肪，支持克数步进器实时按比例微调、单项编辑、删除与手动补充。
- **自带 OpenAI 兼容大模型 API**：无自建后端，填写 `Base URL`、`API Key` 与视觉模型名即可使用。内置通义千问、豆包·方舟、硅基流动、OpenRouter、OpenAI、DeepSeek/中转与自定义预设，支持真实识图「测试连接」、Temperature / JSON 模式 / 超时 / 自定义提示词调节。
- **首页饮食与体重看板**：体重进度半环（支持隐私隐藏）、今日「还可吃 = 目标 − 饮食 + 运动」、早餐/午餐/晚餐/加餐/零食五餐分组明细（一次识别合并为整条记录，点开可微调子项，左滑即刻删除）、快捷悬浮菜单与体重历史记录。
- **个人资料与科学热量目标**：首次启动 3 步引导，基于 Mifflin-St Jeor 公式自动计算 BMR、TDEE 与减脂/保持/增重每日热量目标（含安全下限与手动覆盖）。
- **周 / 月趋势统计**：近 7 天 / 近 30 天每日热量柱状图（叠目标虚线）、日均三大营养素占比圆环、体重变化曲线。
- **隐私优先**：所有数据保存在本地 Room 数据库；API Key 使用 Android Keystore AES-256-GCM 加密存储于 DataStore，并关闭系统云备份（`allowBackup=false`）。

## 技术栈

- **UI**：Kotlin + Jetpack Compose + Material 3 + 自定义 Compose Canvas 图表
- **架构与依赖注入**：MVVM + Repository + Hilt（KSP）
- **存储**：Room（SQLite）+ Jetpack DataStore + Android Keystore
- **网络与图片**：OkHttp + kotlinx.serialization + Coil
- **构建**：AGP 9.0 + Gradle 9.1 + Kotlin 2.3（`minSdk 26` / `targetSdk 36`）

## 本地构建与测试

```bash
# 运行单元测试（计算引擎、JSON 容错解析、Endpoint、MockWebServer 客户端测试）
./gradlew testDebugUnitTest

# 静态检查
./gradlew lintDebug

# 构建 Debug / Release APK
./gradlew assembleDebug
./gradlew assembleRelease
```

> 提示：在包含非 ASCII 字符的 Windows 路径下构建时，`gradle.properties` 已默认配置 `android.overridePathCheck=true` 与 `-Dfile.encoding=COMPAT`。
