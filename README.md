# auto-sign

自动签到 Android 应用。

这是一个基于 AccessibilityService 的自动点击/自动签到工具，支持在指定时间范围内随机执行任务，并按录制的点击步骤完成签到流程。

## 当前功能

- 任务列表 / 计划 / 设置 三个主页面
- 新 UI 风格的 Compose 界面
- 选择目标应用
- 时间范围执行
- 范围内随机时间执行
- 工作日 / 每天 / 自定义星期选择
- 启动等待时间设置
- 点击步骤录制
- 每步点击后等待时间 `delayAfter`
- 立即执行任务
- 启用 / 禁用任务
- 执行记录保存
- 开机后重新调度任务

## 任务模型

每个任务包含：

- `name` 任务名
- `packageName` 目标应用包名
- `timeRange` 开始/结束时间
- `randomTime` 是否在时间范围内随机执行
- `weekdays` 星期掩码
- `launchDelay` 启动后等待时间
- `steps` 点击步骤列表

关键点：

- 不是固定单点时间，而是保留“时间范围内随机执行”能力
- `TapStep.delayAfter` 默认 1500ms，可按步骤调整

## 项目结构

```text
app/src/main/java/com/autosign/
├── model/       数据模型与本地存储
├── receiver/    闹钟与开机广播接收
├── service/     无障碍执行、调度、录制悬浮窗
└── ui/          Compose UI 与 ViewModel
```

## 构建环境

已验证组合：

- JDK 21
- Android SDK: `~/android-sdk`
- Gradle Wrapper: 项目自带
- minSdk 28
- compileSdk / targetSdk 35

## 本地构建

```bash
cd /home/yrainy/project/autosign
JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64 ANDROID_HOME=$HOME/android-sdk ./gradlew :app:compileDebugKotlin --console=plain
JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64 ANDROID_HOME=$HOME/android-sdk ./gradlew :app:assembleDebug --console=plain
```

APK 输出位置：

```text
app/build/outputs/apk/debug/app-debug.apk
```

## 安装与运行前准备

首次使用前需要开启：

- 无障碍服务
- 悬浮窗权限
- 通知权限（建议）
- 忽略电池优化（建议）
- 开机自启（按机型手动设置）

## 录制说明

- 进入任务编辑页后点击“开始录制”
- 切换到目标 App，按顺序点击要执行的位置
- 返回应用后可继续调整步骤标签、坐标和等待时间

注意：

- 录制会基于当前编辑页草稿开始，不会再把已删除但未保存的旧步骤重新带回来

## 已处理的关键行为

- 任务卡片上的“启用 / 已暂停”标签可直接切换状态，不会误打开配置页
- 录制开始前会先同步当前草稿任务，避免旧步骤残留叠加
- UI 已迁移到新的设计风格，同时保留旧功能逻辑

## 后续计划

可继续扩展：

- Agent 控制接口（立即执行 / 启用 / 禁用任务）
- 局域网 API 或 WebSocket 控制
- GitHub Release 自动发布 APK

## 仓库

- GitHub: https://github.com/yrainyXl/auto-sign
