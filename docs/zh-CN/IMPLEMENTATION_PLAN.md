# OpenPocketCine-CN 完整实施方案

> 目标：在 Xiaomi 14 上运行一个深度集成手表中继的 OpenPocketCine Android App，在 Xiaomi Watch S3 上运行一个可安装的 Vela Quick App，实现 **2 秒 1 帧 JPEG 取景 + 拍照 + 开始/停止录制 + 拍照/视频模式切换**。
>
> 本文是实施和验收的唯一主计划。每完成一项，同步更新 `PROGRESS.md`。方案允许根据 Actions、真机和固件结果调整，但不得把低帧率预览宣称为 30fps 直播。

---

## 1. 结论先行

### 1.1 已经确定的技术路线

```text
DJI Osmo Pocket 4 Pro
        │
        │ Bluetooth/DUML + 相机 Wi-Fi
        ▼
OpenPocketCine Android App
  ├─ 真实 CameraStatus / AppModel
  ├─ Watch Relay HTTP Server :8765
  │    ├─ GET  /ping
  │    ├─ GET  /status
  │    ├─ GET  /frame_small.jpg
  │    └─ POST /command
        │
        │ 手机与手表处于同一网络
        ▼
Xiaomi Watch S3 Vela Quick App
  ├─ 视频预览模式：2 秒 1 帧 JPEG
  └─ 操作模式：模式切换 + 拍照/录制 + 计时
```

### 1.2 为什么是 2 秒 1 帧

Watch S3 的 Vela Quick App 目前没有可用的视频播放组件，也没有对第三方开放的实时 HEVC 解码接口。可行的稳定方案是让手机把实时画面采样成 JPEG，手表通过 `<image>` 轮询显示。

因此：

- 固定 **2 秒 1 帧**；
- 不提供 30fps、24fps、6fps 等选项；
- 不承诺音频、连续视频或低延迟图传；
- 2 秒刷新是稳定性优先，不是网络带宽不足。

### 1.3 个人测试版的签名策略

- Android：使用 Gradle debug APK，直接侧载；
- Watch：使用 `aiot build` 自带的 debug RPK 签名；
- 不配置正式签名 Secrets；
- 不上架应用商店；
- 不修改 DJI 固件，不绕过相机激活或账号限制。

---

## 2. 当前仓库状态

仓库地址：

```text
https://github.com/m0ba/OpenPocketCine-CN
```

分支：

```text
cn-integration
```

当前已经具备：

- [x] 上游 OpenPocketCine 源码导入；
- [x] Android App 内置 `watch/` 中继源码；
- [x] Watch S3 页面、状态轮询和命令发送；
- [x] Watch S3 固定 2 秒 1 帧；
- [x] Android 端 `/ping`、`/status`、`/frame_small.jpg`、`/command`；
- [x] Android 端手表中继设置面板（开关、IP、复制地址、状态）；
- [x] Watch RPK GitHub Actions；
- [x] Android debug APK GitHub Actions；
- [x] 手动 Release workflow；
- [x] 中文安装、排错和方案文档初稿；
- [x] Android 最新代码 Actions 编译确认；
- [x] Pre-release 中 APK/RPK/SHA256 可下载确认；
- [x] 测试包 `cn-v0.1.7` 已生成；
- [x] Xiaomi 14 真机安装确认；
- [x] Watch S3 真机安装确认；
- [x] Android 已连接 HaoPocket4pro 并返回真实相机画面；
- [x] `/ping`、`/status`、`/frame_small.jpg` 真机验证通过。
- [x] 拍照、录制、模式切换真机确认；
- [x] 连续运行 30 分钟确认（用户真机确认）；
- [ ] OpenCine 共享 UI 全量汉化确认（独立工作包）。

> 当前最重要的风险不是“能不能编译”，而是相机固件差异、手机到手表网络是否互通、以及 Watch 端 JPEG 刷新稳定性。最终完成标准以真机测试为准。

---

## 3. 目录和职责

```text
OpenPocketCine-CN/
├─ Apps/Android/app/src/main/kotlin/com/opencapture/openpocketcine/
│  ├─ MainActivity.kt
│  └─ watch/
│     ├─ WatchRelayCoordinator.kt   # HTTP、状态、命令、2 秒抓帧
│     └─ WatchRelayPanel.kt         # 手机端设置面板
├─ watch/
│  ├─ src/pages/index/index.ux       # 手表主界面和网络逻辑
│  ├─ src/manifest.json              # Quick App 配置和权限
│  └─ dist/*.rpk                     # 构建产物，不提交构建缓存
├─ .github/workflows/
│  ├─ android-debug.yml              # APK 构建
│  ├─ watch-rpk.yml                  # RPK 构建
│  └─ release-test.yml               # 测试 Pre-release
├─ docs/zh-CN/
│  ├─ IMPLEMENTATION_PLAN.md         # 本文
│  ├─ install-android.md
│  ├─ install-watch.md
│  └─ troubleshooting.md
├─ PROGRESS.md
└─ README.zh-CN.md
```

---

## 4. Android 端设计

### 4.1 生命周期

`WatchRelayCoordinator` 由 `MainActivity` 创建：

```text
onCreate  → new WatchRelayCoordinator(activity, model)
onStart   → startIfEnabled()
onStop    → stop()
onDestroy → close()
```

原则：

- App 在前台时才监听端口；
- App 进入后台后停止 HTTP 服务，避免后台耗电和网络暴露；
- 用户关闭“手表遥控”开关后，不在 `onStart()` 自动重新打开；
- 相机未连接时仍可访问 `/ping` 和 `/status`，方便排错；
- 只有相机进入 `LIVE` 后才允许控制命令。

### 4.2 手机端设置面板

在主界面右上角显示一个小型入口：

- 显示是否开启；
- 显示 Relay 是否运行；
- 显示当前可用的手机 IPv4 和端口；
- 复制完整的 `http://手机IP:8765`；
- 显示相机是否连接；
- 开关 `Switch` 控制是否启用；
- 在 Live View 中隐藏面板，避免遮挡相机控制。

IP 获取优先使用 `wlan*` 接口，找不到时再使用第一个非回环 IPv4 地址。手机和手表必须处于同一可路由网络。

### 4.3 HTTP 协议

#### `GET /ping`

成功：

```text
PONG
```

用途：手机浏览器、手表和排错工具快速确认服务存在。

#### `GET /status`

返回 `application/json`：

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

字段约定：

| 字段 | 类型 | 说明 |
|---|---|---|
| `connected` | Bool | 相机是否处于 `LIVE` |
| `recording` | Bool | 是否正在录制 |
| `photo` | Bool | 当前是否拍照模式 |
| `battery` | Int | 相机电量，`-1` 表示未知 |
| `storage` | Int | 相机剩余空间百分比，`-1` 表示未知 |
| `timecode` | Number | 录制秒数；服务端在录制时加 2 秒补偿 |

#### `GET /frame_small.jpg`

返回固定 JPEG：

- 320 × 180；
- 16:9 居中裁切；
- JPEG 质量约 58；
- 画面最多每 2 秒更新一次；
- 响应 `Cache-Control: no-store`，避免手表显示旧缓存；
- 没有有效画面时返回 HTTP 503 和 `NO FRAME`。

#### `POST /command`

请求：

```json
{"action": 1}
```

动作：

| action | 行为 |
|---:|---|
| 1 | 当前为视频模式：开始/停止录制；当前为拍照模式：拍照 |
| 3 | 在 Photo / Video 之间切换；录制中拒绝 |

成功示例：

```json
{"accepted":true,"recording":false,"photo":true,"errorCode":0}
```

拒绝示例：

```json
{"accepted":false,"recording":false,"photo":false,"errorCode":4}
```

### 4.4 画面抓取

当前实现从 OpenCine Live Feed 的 320×180 NV21 face tap 取帧：

1. Live View 主画面已经由 Vulkan/GLES 渲染；
2. `FaceFramePump` 在 Relay 开启时按需请求 320×180 NV21；
3. Android 端把 NV21 复制到后台线程，使用 `YuvImage` 压缩为 JPEG；
4. 缓存最新 JPEG 供 HTTP 线程读取。

约束：

- 不抓取手机 UI，不使用 `SurfaceView` PixelCopy；
- 抓帧固定 2 秒；FaceFramePump 可以更高频请求，但 Relay sink 只接受每 2 秒一帧；
- JPEG 编码在 `Dispatchers.Default`，不阻塞相机 UI 线程；
- 断开或关闭 Relay 时清空缓存帧；
- 该路径避免 PixelCopy 与 Compose/SurfaceView 合成器抢帧造成的全屏闪烁。

### 4.5 命令处理

命令由 HTTP 线程接收，但相机控制切回主线程执行：

```text
HTTP thread
  → validate action
  → validate connection and state
  → runOnUiThread
      → AppModel.pressShutter()
      → 或 AppModel.setShootingMode(raw)
```

Pocket 4 / 4 Pro 的模式 raw 值：

- Photo：`0x17`；
- Video：`0x01`。

Pocket 3 / Nano 的 Photo raw 值不同（Pocket 3 / Nano 为 `0x05`）。本版手表遥控优先适配 Xiaomi 14 + Pocket 4 Pro，Pocket 3/Nano 的模式切换需要另做机型分支验证。

保护规则：

- 相机不是 `LIVE`：拒绝；
- 录制中切换模式：拒绝；
- 非 1/3 动作：拒绝；
- Watch 端只显示“已发送”，真正的失败以 `/status` 和手表按钮状态为准。

---

## 5. Watch S3 端设计

### 5.1 页面结构

#### 菜单页

- 标题：`POCKET WRIST`；
- 入口一：`视频预览`；
- 入口二：`操作模式`；
- 右上角设置按钮；
- 底部显示连接状态和相机电量。

#### 服务器设置页

- 输入手机 IP 地址；
- 自动补 `http://`；
- 默认端口 `8765`；
- 保存到 `@system.storage`；
- 保存后回到菜单。

#### 视频预览模式

- 顶部返回按钮；
- 固定尺寸 16:9 预览；
- 左上角显示 VIDEO/PHOTO/REC 状态；
- 中间偏下两个按钮：
  - `视频/拍照`：切换模式；
  - `开始/停止/拍照`：执行动作；
- 底部显示连接状态；
- 画面不使用自适应尺寸，避免放大缩小。

#### 操作模式

- 顶部返回按钮；
- 拍照模式：中间大号相机图标，不显示录制时间；
- 视频模式：显示大号计时器和当前模式；
- 下方两个按钮：模式切换、开始/停止；
- 没有多余说明文字；
- 底部状态条保留。

### 5.2 轮询与状态机

手表每秒请求 `/status`：

```text
Poll /status
  ├─ code 200 → 更新 connected / battery / photo / recording / timecode
  ├─ 网络失败 → 显示“连接中”
  └─ 1 秒后继续
```

预览页面每 2 秒请求 `/frame_small.jpg`：

```text
Poll frame
  ├─ 预览页 → 更新 src
  ├─ 非预览页 → 停止 frame timer
  └─ 离开 App → 停止 status/frame timer
```

录制计时：

- 服务端在录制状态返回 `timecode` 时增加 2 秒补偿；
- 手表收到第一次 `recording=true` 后记录本地起始时间；
- 后续显示 `max(服务端时间, 本地计时)`；
- 停止录制后清零；
- 拍照模式不显示计时。

### 5.3 布局原则

- 以 233 设计宽度为基准；
- 所有控件在圆形屏幕安全区域内；
- 固定预览 `190 × 107`，不允许图片比例改变布局；
- 顶部返回条、底部状态条使用绝对定位，避免挤压预览；
- 两个主按钮放在画面下方、接近圆形屏幕中心；
- 预览图片使用 `object-fit: cover`；
- JPEG 更新只在固定尺寸 `<image>` 内替换，避免尺寸抖动。

---

## 6. 本地构建

### 6.1 Watch RPK

```bash
cd watch
npm ci
npm run build
```

产物：

```text
watch/dist/com.opencapture.openpocketcine.watch.debug.0.4.9.rpk
```

本机验证：

```bash
test -s watch/dist/*.rpk
```

### 6.2 Android APK

Android 构建依赖同一源仓库中的 Swift 核心和固定版本的 OpenCine：

```bash
cd Apps/Android
./gradlew :app:assembleDebug
```

产物：

```text
Apps/Android/app/build/outputs/apk/debug/app-debug.apk
```

如果本机没有 OpenCine 兄弟目录，使用 Actions 构建，不要在用户机器上全局安装工具链：

```text
.github/workflows/android-debug.yml
```

### 6.3 不需要签名 Secrets

本测试方案不配置：

- keystore；
- Play 上传签名；
- 正式证书；
- GitHub Secrets。

Debug APK 和 debug RPK 仅用于个人测试。

---

## 7. GitHub Actions 和发布

### 7.1 Watch workflow

手动运行：

```text
Actions → Build Watch RPK → Run workflow → cn-integration
```

验证：

- `npm ci` 成功；
- `npm run build` 成功；
- `watch/dist/*.rpk` 存在；
- artifact `watch-rpk` 可下载。

### 7.2 Android workflow

手动运行：

```text
Actions → Build Android Debug APK → Run workflow → cn-integration
```

验证：

- pinned OpenCine checkout 成功；
- Android SDK 37 / NDK 28.2 安装成功；
- `./gradlew :app:assembleDebug` 成功；
- artifact `android-debug-apk` 可下载。

### 7.3 Pre-release

触发方式：在 Actions 页面手动运行 `Build Test Release`，填写测试 tag，例如：

```text
cn-v0.1.7
```

Release workflow 只使用手动 dispatch，避免 Action 自己创建 tag 后再次触发同一 workflow。

也可以在确认 workflow 不会递归触发的前提下，用 GitHub Release 页面手动创建 tag。

Release 必须包含：

- `OpenPocketCine-CN-*.apk`；
- `*.rpk`；
- `SHA256SUMS.txt`；
- 中文说明。

验证下载：

```bash
sha256sum -c SHA256SUMS.txt
```

---

## 8. Xiaomi 14 安装

1. 从 Pre-release 下载 APK；
2. 在系统设置允许“未知来源”或文件管理器安装；
3. 安装 APK；
4. 打开 App，授予蓝牙、附近设备、Wi-Fi 权限；
5. 打开 Pocket 4 Pro 的蓝牙和 Wi-Fi；
6. 在 OpenPocketCine 中完成配对；
7. 进入 Live View；
8. 打开“操作设置”，在“链路”右侧进入“手表遥控”；
9. 记录服务器地址，例如 `http://192.168.1.100:8765`；
10. 用手机浏览器打开该地址的 `/ping` 和 `/status` 自检；
11. 保持 App 在前台，不要锁屏。

---

## 9. Watch S3 安装

### 9.1 准备

- Watch S3 与 Xiaomi 14 已配对；
- 手机和手表在同一网络；
- 手机开启开发者选项和 USB 调试；
- 使用 `xiaomi-band-development` 或可用的 Mi Fitness Third App Support 调试页；
- 不需要正式签名。

### 9.2 安装 RPK

1. 从 Pre-release 下载 `.rpk`；
2. 打开手机端 Third App Support 调试页；
3. 选择 RPK 文件；
4. 等待手表显示安装成功；
5. 在手表应用列表打开 `OpenPocketCine 手表遥控`。

### 9.3 首次配置

1. 手机 App 打开“操作设置” → “手表遥控”；
2. 复制服务器地址；
3. 手表进入设置页；
4. 粘贴或输入服务器地址；
5. 保存；
6. 返回菜单；
7. 选择“视频预览”；
8. 确认画面每 2 秒更新；
9. 回到操作模式测试按钮。

---

## 10. 真机验收矩阵

### Android

- [x] debug APK 可安装；
- [x] App 启动不崩溃；
- [x] `/ping` 返回 `PONG`；
- [x] `/status` 返回真实相机状态；
- [x] `/frame_small.jpg` 返回 JPEG；
- [x] 拍照命令成功，相机媒体库出现新 JPEG；
- [x] 手表端拍照/视频功能正常（用户真机确认）；
- [x] 录制开始命令成功（`recording=true`）；
- [x] 录制停止命令成功（`recording=false`），相机媒体库出现 0:02 MP4；
- [x] Photo/Video 切换成功（`photo=true/false` 往返）；
- [ ] 断开相机后返回错误而不是假成功。

### Watch

- [x] RPK 可安装；
- [x] 桌面图标/名称正常；
- [ ] 服务器地址保存成功；
- [ ] 预览画面固定大小；
- [x] 画面约每 2 秒刷新（用户真机确认）；
- [ ] 预览页返回按钮可点击；
- [x] 操作模式按钮可用（用户真机确认功能正常）；
- [ ] 拍照模式不显示录制时间；
- [ ] 视频模式计时递增；
- [x] 手表端屏幕常亮已由 0.4.9 增加；
- [ ] 手表端没有因 2 秒刷新重启。

### 端到端

- [ ] 手机 + 手表 + Pocket 4 Pro 同时在线；
- [ ] 拍照一张；
- [ ] 录制 10 秒并停止；
- [ ] 切换 Photo/Video；
- [ ] 手机 IP 变化后重新配置；
- [ ] 断开 Wi-Fi 后重连；
- [x] 连续运行 30 分钟不重启（用户真机确认）。

---

## 11. 已知限制与风险

| 风险 | 影响 | 当前处理 |
|---|---|---|
| Vela 无视频组件 | 不能 30fps | 固定 2 秒 JPEG |
| `SurfaceView` 抓取黑帧 | 偶发无画面 | 只选最大可见 Surface；后续可改为 decoder readback |
| 手机 IP 变化 | 手表连不上 | 手机面板显示 IP，手表手动修改 |
| 手表与手机不在同一网络 | HTTP 不通 | 文档要求同网，先浏览器自测 |
| 相机固件差异 | 模式 raw 值或命令无效 | 以 `/status` 为准，固件变化时重新验证 |
| App 进后台 | HTTP 停止 | 保持前台，后续可做前台通知服务 |
| OpenCine 共享 UI 字符串分散 | 全量汉化成本高 | 先完成手表链路和本 App 资源，再单独汉化 OpenCine |
| 没有正式签名 | 系统提示风险 | 个人侧载可接受 |

---

## 12. 全量汉化边界

本仓库可以完成：

- Android App 名称；
- 手表端全部主要文案；
- 中文安装和排错文档；
- 本 App 新增的手表遥控面板。

共享 OpenCine Android UI 的大量文案位于固定的 `OpenCine` 兄弟仓库，直接在本仓库改会破坏 pin 和构建可复现性。正确做法是：

1. 新建或 fork `OpenCine-CN`；
2. 将用户可见高频字符串提取为资源；
3. 更新 `opencine-pins.txt`；
4. 通过 Actions 重新构建 APK；
5. 保留英文资源作为 fallback。

在完成上述步骤前，不能把“共享 UI 已全量汉化”标记为完成。

---

## 13. 实施里程碑

### M0 仓库基线

- [x] 创建 fork；
- [x] 导入上游；
- [x] 创建 `cn-integration`；
- [x] 写进度表。

### M1 Watch 原型

- [x] 页面结构；
- [x] 服务器地址；
- [x] 2 秒 1 帧；
- [x] 模式切换；
- [x] 拍照/录制按钮；
- [x] 计时与模式显示；
- [x] 圆形表盘布局；
- [x] 设置入口移到模式按钮上方并可点击；
- [x] 模式卡片整体缩小。

### M2 Android Relay

- [x] HTTP Server；
- [x] `/ping`；
- [x] `/status`；
- [x] `/frame_small.jpg`；
- [x] `/command`；
- [x] 主线程命令派发；
- [x] 设置面板开关；
- [x] IP 和复制地址；
- [x] 2 秒抓帧节流。

### M3 构建和 Release

- [x] Watch Actions；
- [x] Android Actions；
- [x] Release workflow；
- [x] 最新代码 Actions 编译通过；
- [x] Pre-release 产物可下载；
- [x] APK/RPK 的 GitHub digest 与 `SHA256SUMS.txt` 一致。

### M4 真机验收

- [ ] APK 安装；
- [ ] RPK 安装；
- [ ] 2 秒预览稳定；
- [ ] 拍照；
- [ ] 录制开始/停止；
- [ ] 模式切换；
- [x] 30 分钟稳定（用户真机确认）。

### M5 汉化完善

- [x] Watch 中文；
- [x] 新增 Android 面板中文；
- [x] 安装/排错文档中文；
- [ ] OpenCine 共享界面全量中文；
- [ ] 中文截图。

---

## 14. 完成定义

只有当以下条件全部满足，才可以对外说“可以安装并稳定使用”：

1. GitHub Pre-release 中存在 APK、RPK、SHA256；
2. APK 在 Xiaomi 14 上安装并启动；
3. RPK 在 Watch S3 上安装并启动；
4. 手表能看到 2 秒刷新的画面；
5. 拍照、录制、模式切换至少各有一次真机成功记录；
6. 连续运行 30 分钟没有重启；
7. 文档与实际端口、IP、按钮行为一致；
8. 明确标注不支持 30fps；
9. 明确标注这是个人测试版 debug 包；
10. `PROGRESS.md` 对应项全部勾选。

---

## 15. 下一步

1. 提交本轮 Watch 2 秒修复和 Android Relay 设置面板；
2. 触发 Watch/Android Actions；
3. 修正编译或运行问题；
4. 生成 `test-v0.1.0` Pre-release；
5. 下载两个产物到手机；
6. 按第 10 节逐项打勾；
7. 若相机命令失败，优先检查 `/status`、相机是否 LIVE、固件模式 raw 值；
8. 若画面黑屏，优先检查浏览器 `/frame_small.jpg`，再检查手机 Endpoint 和网络；
9. 若手表闪烁，保持 2 秒，不要提高帧率，先检查图片尺寸和网络超时；
10. 真机全部通过后，再进入 OpenCine 共享 UI 汉化工作包。
