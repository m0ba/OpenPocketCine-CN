# OpenPocketCine-CN 完整实施方案

> 目标：把 Pocket Wrist Bridge 的中继能力深度集成进 OpenPocketCine Android App，并发布一个适合个人测试、可直接安装的开源中文版本；同时提供 Watch S3 手表端 App、GitHub Actions 构建和完整小白安装教程。

---

## 1. 项目定位

### 1.1 目标用户

- 使用 Xiaomi 14 / Android 手机
- 使用 Xiaomi Watch S3
- 使用 DJI Osmo Pocket 4 Pro（兼容 Pocket 4 / Pocket 3）
- 希望手表显示低帧率取景画面，并能控制拍照、录制和模式切换
- 接受测试版软件和个人侧载，不要求上架应用商店

### 1.2 明确不做

- 不做 30fps 视频直播
- 不做手表直连 DJI 相机 Wi-Fi
- 不做正式应用商店签名和上架
- 不修改 DJI 相机固件
- 不绕过 DJI 的账号、激活或固件限制

### 1.3 30fps 限制

Watch S3 的 Vela Quick App 没有 `<video>` 组件，也没有开放视频解码接口。  
当前只能通过 `<image>` + HTTP 获取 JPEG。

因此：

- 预览固定为 **2 秒 1 帧**
- 不提供 30fps 选项
- 如果用户需要 30fps，必须换硬件或使用手机/专业监视器

---

## 2. 总体架构

```text
DJI Osmo Pocket 4 Pro
        │
        │ Wi-Fi + DUML
        ▼
┌─────────────────────────────────────┐
│ OpenPocketCine-CN Android App       │
│                                     │
│  Camera Session                     │
│    ├─ 实时画面                      │
│    ├─ CameraStatus                  │
│    └─ AppModel                      │
│                                     │
│  Watch Relay Module                 │
│    ├─ HTTP Server :8765             │
│    ├─ /status                       │
│    ├─ /frame_small.jpg              │
│    └─ /command                      │
└──────────────────┬──────────────────┘
                   │
                   │ 手机共享网络 / HTTP
                   ▼
┌─────────────────────────────────────┐
│ Xiaomi Watch S3 Vela Quick App      │
│                                     │
│  模式选择                            │
│    ├─ 视频预览                      │
│    └─ 操作模式                      │
│                                     │
│  视频预览：2 秒 1 帧 + 控制          │
│  操作模式：模式按钮 + 开始/停止       │
└─────────────────────────────────────┘
```

### 2.1 为什么不再使用独立 Bridge App

现有独立 Bridge 依赖：

- MediaProjection 屏幕共享
- AccessibilityService 模拟点击
- 第二个手机 App

正式集成后：

- 不需要 MediaProjection
- 不需要无障碍服务
- 不需要第二个 App
- 直接读取 OpenPocketCine 的相机状态
- 直接调用 `AppModel.pressShutter()`
- 直接调用 `AppModel.setShootingMode()`

这比屏幕共享和模拟点击稳定得多。

---

## 3. Android App 集成设计

### 3.1 新增模块

建议新增：

```text
Apps/Android/app/src/main/kotlin/com/opencapture/openpocketcine/watch/
  WatchRelayCoordinator.kt
  WatchRelayServer.kt
  WatchRelayStatus.kt
  WatchRelayFrameSource.kt
  WatchRelayCommandHandler.kt
  WatchRelaySettings.kt
  WatchRelayScreen.kt
```

### 3.2 WatchRelayCoordinator

职责：

- 绑定当前 `AppModel`
- 在相机进入 Live 后启动 HTTP 服务
- 在 App 进入后台或断开相机后停止服务
- 维护当前状态快照
- 处理手表命令
- 控制画面采样频率

建议生命周期：

```text
MainActivity.onStart
  → coordinator.activate()

MainActivity.onStop
  → coordinator.deactivate()

CameraSession LIVE
  → coordinator.setCameraReady(true)

CameraSession 断开
  → coordinator.setCameraReady(false)
```

### 3.3 HTTP 接口

保持当前协议，减少手表端改动：

#### GET /ping

返回：

```text
PONG
```

#### GET /status

返回 JSON：

```json
{
  "connected": true,
  "recording": false,
  "photo": true,
  "battery": 77,
  "storage": 64,
  "timecode": 0
}
```

字段来源：

- `connected`：相机当前是否 Live
- `recording`：`CameraStatus.isRecording`
- `photo`：`CameraStatus.isPhoto`
- `battery`：`CameraStatus.batteryPercent`
- `storage`：`storageFreeMb / storageTotalMb`
- `timecode`：`recordElapsedSec`，显示时加 2 秒补偿

#### GET /frame_small.jpg

返回固定尺寸 JPEG：

- 320×179 或 320×180
- 质量约 50–60
- 2 秒更新一次
- 不返回手机 UI，只返回相机预览

#### POST /command

请求：

```json
{"action": 1}
```

动作定义：

| action | 功能 |
|---:|---|
| 1 | 开始/停止录制，或拍照 |
| 3 | Photo / Video 模式切换 |

模式值：

- Video：`ShootingMode.video.rawValue = 0x01`
- Photo：`ShootingMode.photo.rawValue = 0x17`
- 录制中禁止切换模式

### 3.4 画面来源

优先级：

1. OpenPocketCine 自身的实时预览 SurfaceView
2. OpenCine decoder readback
3. 最后才考虑屏幕截图

首选实现：

- 在 Live 页面找到相机的 `SurfaceView`
- 每 2 秒用 `PixelCopy` 取一张画面
- 中心裁切为固定比例
- 缩放为 320×180
- JPEG 压缩
- 写入 `latestJpeg`

如果 PixelCopy 出现黑帧：

- 改接 OpenCine `LiveFeedEffectsSession` 或 decoder readback
- 不要用 MediaProjection 替代
- 不要用反复截图掩盖问题

### 3.5 控制实现

直接调用现有 AppModel：

```kotlin
model.pressShutter()
model.setShootingMode(0x01) // Video
model.setShootingMode(0x17) // Photo
```

注意：

- 录制中不得切换模式
- 拍照模式下 `pressShutter()` 执行拍照
- 视频模式下 `pressShutter()` 执行开始/停止录制
- 保留 OpenPocketCine 原有的录制确认逻辑，或在手表遥控设置中提供“跳过确认”选项

### 3.6 App 内设置页

新增“手表遥控”设置：

- 开启/关闭手表遥控
- 显示本机 IP
- 显示端口 8765
- 显示当前连接状态
- 显示最近一次手表请求时间
- 显示支持的相机型号
- 提供“复制地址”
- 提供“显示配对二维码”作为后续扩展

### 3.7 安全边界

个人测试版可以简化，但仍应：

- 只监听局域网
- 不返回账号、Wi-Fi 密码、相机序列号
- 不把视频原始文件暴露到 HTTP
- HTTP 只提供低清预览和控制命令
- 默认关闭手表遥控，由用户手动开启

---

## 4. Watch S3 端设计

### 4.1 页面结构

```text
首页
  ├─ 视频预览
  └─ 操作模式
```

#### 首页

- 标题：POCKET WRIST
- 两个模式卡片：
  - 视频预览
  - 操作模式
- 底部状态：
  - 已连接
  - 相机电量

#### 视频预览

- 固定尺寸 2 秒/帧 JPEG
- 状态胶囊
- 模式按钮
- 开始/停止/拍照按钮
- 返回按钮放在顶部状态位置

#### 操作模式

- 不显示画面
- 显示录制时间（拍照模式隐藏）
- 拍照模式显示大号相机图标
- 模式按钮
- 开始/停止/拍照按钮
- 底部连接状态

### 4.2 服务器地址

当前硬编码 IP 不可公开使用。

v1 方案：

- 手表设置页提供“服务器地址”
- 输入手机 IP 和端口
- 默认端口 8765
- 使用 `@system.storage` 保存最近一次地址
- 显示最近连接状态

v2 方案：

- 使用 Xiaomi Interconnect 自动下发 IP
- 需要 Quick App 和 Android App 使用相同包名和签名
- 作为后续优化，不阻塞 v1

### 4.3 预览刷新

- 固定 2 秒/帧
- 单图模式，不使用双缓冲
- 固定尺寸和 `object-fit: cover`
- 不使用 `responseType: "file"`
- 图片加载失败时保留上一帧

---

## 5. 完整汉化方案

### 5.1 原则

- 默认英文资源保留
- 新增简体中文资源
- 中文系统自动显示中文
- 技术缩写保留英文：
  - ISO
  - WB
  - AF-C
  - REC
  - LUT
  - H.265
  - 4K
  - 60p

### 5.2 汉化范围

必须覆盖：

- App 首页
- 相机连接/配对
- 实时监看
- 设置
- 录制确认
- 错误提示
- 权限说明
- 手表遥控设置
- 安装教程
- 常见问题

### 5.3 资源结构

```text
app/src/main/res/values/strings.xml
app/src/main/res/values-zh-rCN/strings.xml
```

如果 OpenCine 共享模块存在硬编码：

- 先 fork `OpenCine` 为 `OpenCine-CN`
- 在共享模块增加中文资源
- 将 OpenPocketCine-CN 固定到该 commit
- 不直接修改上游仓库

### 5.4 汉化审计

新增脚本：

```text
tools/audit-strings.py
```

功能：

- 扫描 Kotlin/Swift/Compose 中硬编码英文
- 输出文件、行号、文本
- 标记已翻译/未翻译
- 生成汉化进度报告

---

## 6. 仓库结构

建议仓库：

```text
m0ba/OpenPocketCine-CN
```

结构：

```text
OpenPocketCine-CN/
  Apps/Android/                 OpenPocketCine Android
  watch/                        Watch S3 Vela App
  docs/
    zh-CN/
      install-android.md
      install-watch.md
      troubleshooting.md
      watch-relay.md
      localization.md
  tools/
    bootstrap.sh
    install-watch.sh
    audit-strings.py
    verify-build.sh
  patches/
    opencine-zh-CN/
  .github/workflows/
    android-debug.yml
    watch-rpk.yml
    release-test.yml
  LICENSE
  NOTICE
  README.md
  README.zh-CN.md
  opencine-pins.txt
```

### 6.1 与上游关系

建议：

- fork `erik-sutton95/OpenPocketCine`
- 保留 Apache-2.0 许可证和上游历史
- 增加 `upstream` remote
- 我们的修改放在 `main`
- 后续定期合并上游
- README 明确标注“非官方中文测试版”

### 6.2 OpenCine 依赖

上游要求 sibling checkout：

```text
../OpenCine
```

提供脚本：

```bash
tools/bootstrap.sh
```

自动完成：

- clone OpenPocketCine-CN
- clone OpenCine-CN 到 sibling
- checkout 固定 commit
- 安装 Android SDK / JDK 检查
- 安装 watch npm 依赖

---

## 7. GitHub Actions 方案

个人测试版不需要正式签名。

### 7.1 Android Debug 构建

文件：

```text
.github/workflows/android-debug.yml
```

流程：

- checkout 仓库
- checkout OpenCine-CN 固定 commit
- 安装 JDK 17
- 安装 Android SDK 35
- 运行 `./gradlew :app:assembleDebug`
- 上传 APK artifact

产物：

```text
OpenPocketCine-CN-debug.apk
```

说明：

- APK 仍然会自动使用 Android debug keystore 签名
- 不需要用户提供 release keystore
- 可直接侧载安装

### 7.2 Watch RPK 构建

文件：

```text
.github/workflows/watch-rpk.yml
```

流程：

- Node.js 20
- `cd watch && npm ci`
- `npm run build`
- 上传 RPK artifact

产物：

```text
com.opencapture.openpocketcine.debug.<version>.rpk
```

说明：

- RPK 使用 Vela 工具链默认 debug 签名
- 不需要正式发布证书
- 通过 Mi Fitness 调试页安装

### 7.3 Release 测试包

文件：

```text
.github/workflows/release-test.yml
```

触发：

- 手动 `workflow_dispatch`
- tag `test-v*`

流程：

- 构建 APK
- 构建 RPK
- 生成 SHA256
- 创建 GitHub Pre-release
- 上传：
  - Android debug APK
  - Watch debug RPK
  - 中文安装说明
  - SHA256 文件

不配置任何签名 Secrets。

---

## 8. 本地构建

### 8.1 Android

```bash
cd OpenPocketCine-CN/Apps/Android
./gradlew :app:assembleDebug
```

### 8.2 Watch

```bash
cd OpenPocketCine-CN/watch
npm ci
npm run build
```

### 8.3 一键检查

```bash
tools/verify-build.sh
```

检查：

- Android 编译
- Watch RPK 构建
- 文件存在
- SHA256
- 安装包版本号

---

## 9. 小白安装教程目录

### Android

1. 下载 APK
2. 允许未知来源安装
3. 安装 OpenPocketCine-CN
4. 连接 Pocket 4P
5. 打开“手表遥控”
6. 记下手机 IP 和端口
7. 保持 App 前台

### Watch

1. 安装 RPK
2. 通过 Mi Fitness 调试页侧载
3. 打开手表 App
4. 输入手机 IP
5. 选择视频预览或操作模式
6. 保持手机和手表连接

### 常见问题

- 手表连接不上
- 手机 IP 变了
- 手表黑屏
- 画面不刷新
- 录制没有反应
- 模式切换失败
- 手表重启
- 固件版本不支持

---

## 10. 测试计划

### 10.1 Android

- 构建成功
- 安装成功
- 相机连接
- 中文资源显示
- HTTP 8756 端口可访问
- `/status` 返回正确
- `/frame_small.jpg` 返回 320×180 JPEG
- `/command` 控制录制/模式

### 10.2 Watch

- RPK 安装成功
- 首页模式选择
- 视频预览显示
- 2 秒刷新
- 操作模式显示
- 拍照模式隐藏时间并显示图标
- 录制时间递增
- 返回按钮可点击
- 连续运行 30 分钟不重启

### 10.3 端到端

- 手机 + 手表 + Pocket 4P
- 拍照
- 开始/停止录制
- Video/Photo 切换
- 网络断开重连
- 手机 IP 变化
- App 后台/前台切换

---

## 11. 风险与应对

| 风险 | 应对 |
|---|---|
| OpenPocketCine 依赖 OpenCine 源码 | 固定 commit + bootstrap 脚本 |
| Android 构建需要 NDK/Swift 工具链 | 复用上游 CI 脚本 |
| 共享 OpenCine 有大量硬编码 | fork OpenCine-CN |
| PixelCopy 黑帧 | 改用 decoder readback |
| 手表 IP 变化 | v1 手动配置，v2 Interconnect |
| 手表高帧率重启 | 固定 2 秒/帧 |
| 上游更新导致冲突 | 保留 upstream remote，分批合并 |
| GitHub Actions 时间过长 | 缓存 Gradle/npm，拆分 Android/Watch workflow |

---

## 12. 里程碑

### M1：仓库和构建基线

- 创建 `OpenPocketCine-CN`
- fork 上游
- 导入 watch 原型
- 跑通 Android Debug 构建
- 跑通 Watch RPK 构建

### M2：深度集成 Watch Relay

- HTTP Server
- 状态
- 画面
- 命令
- App 设置页

### M3：手表正式版

- 2 秒/帧
- 视频预览/操作模式
- IP 配置
- 圆形表盘美化
- 重连

### M4：完整汉化

- Android UI
- OpenCine 共享 UI
- Watch UI
- 教程

### M5：Actions 和发布

- Android Debug workflow
- Watch RPK workflow
- Release Pre-release
- 中文安装文档
- SHA256

---

## 13. 验收标准

满足以下条件才算完成：

- GitHub 仓库可访问
- Actions 可手动触发
- Android debug APK 可安装
- Watch debug RPK 可安装
- 不依赖正式签名
- 手机 App 内含 Watch Relay，不需要独立 Bridge
- 不需要 MediaProjection
- 不需要 AccessibilityService
- 手表 2 秒/帧稳定显示
- 拍照、录制、模式切换可用
- 中文界面覆盖主要用户流程
- 小白教程可从零完成安装
- 30 分钟连续测试不重启

---

## 14. 需要确认的默认项

如果用户没有额外指定，按以下默认执行：

- 仓库名：`OpenPocketCine-CN`
- 可见性：Public
- 来源：fork 上游 `erik-sutton95/OpenPocketCine`
- 英文保留，增加简体中文
- 默认 2 秒/帧
- 不做 30fps
- 不配置正式签名
- Android 使用 debug APK
- Watch 使用 debug RPK
- 服务器地址 v1 手动配置
- GitHub Actions 使用 `workflow_dispatch` 和测试 tag

---

## 15. 备注

- 本项目不是 DJI 官方项目。
- OpenPocketCine-CN 不是 OpenPocketCine 官方中文版。
- 相机控制基于逆向协议，固件更新可能导致失效。
- 所有安装包仅供个人测试，不建议用于商业拍摄或关键任务。
