<div align="center">

<img src="docs/assets/icon.png" alt="OpenPocketCine 图标" width="96" height="96">

# OpenPocketCine-CN

**面向 Xiaomi Watch S3 的非官方中文版 DJI Osmo Pocket 监看与手表遥控工具。**

免费、开源，个人测试使用，不上架应用商店。

[![构建测试版](https://github.com/m0ba/OpenPocketCine-CN/actions/workflows/release-test.yml/badge.svg?branch=main)](https://github.com/m0ba/OpenPocketCine-CN/actions/workflows/release-test.yml)
[![最新 Release](https://img.shields.io/github/v/release/m0ba/OpenPocketCine-CN?include_prereleases&label=最新测试版)](https://github.com/m0ba/OpenPocketCine-CN/releases/latest)
[![License: Apache 2.0](https://img.shields.io/badge/许可证-Apache_2.0-blue.svg)](LICENSE)

[下载最新版](https://github.com/m0ba/OpenPocketCine-CN/releases/latest) ·
[小白安装教程](docs/zh-CN/INSTALL-FULL.md) ·
[进度记录](PROGRESS.md) ·
[上游项目](https://github.com/erik-sutton95/OpenPocketCine)

</div>

> [!NOTE]
> 本项目是个人维护的非官方中文测试版，不是 DJI、小米或 OpenPocketCine 官方产品。
>
> Android App 和手表 RPK 都使用 **debug 签名**。不同电脑或 Actions 构建的 debug 签名可能不同，因此升级时可能需要先卸载旧版。

---

## 这套方案能做什么

- 在 Xiaomi 14 上监看 DJI Osmo Pocket 4 Pro / Pocket 4 的实时画面。
- 使用波形、直方图、矢量示波器、假色、斑马纹、峰值对焦等监看工具。
- 在手机上控制相机的曝光、录制、拍照、云台和媒体库。
- 把 Xiaomi Watch S3 当作简单取景器和遥控器：
  - 固定 **2 秒 1 帧** JPEG 预览；
  - 拍照；
  - 开始/停止录制；
  - 拍照/视频模式切换；
  - 录制计时。
- 手机 App 已内置手表中继，不需要另外安装 Bridge App、MediaProjection 屏幕共享或无障碍服务。

## 重要限制

> [!WARNING]
> Xiaomi Watch S3 的 Vela Quick App 不支持本方案所需的 30fps 视频直传。手表画面固定为 2 秒 1 帧，这不是故障。
>
> 手机 App 必须在前台运行；手机和手表之间必须网络互通。相机控制基于逆向协议，相机固件升级后可能失效。

| 设备 | 支持状态 |
| --- | --- |
| Xiaomi 14 + HyperOS | ✅ 已重点测试 |
| Xiaomi Watch S3 | ✅ 已测试，固定 2 秒 1 帧 |
| DJI Osmo Pocket 4 Pro | ✅ 已重点测试 |
| DJI Osmo Pocket 4 | ✅ 理论兼容，建议自行验证 |
| Pocket 3 / Nano | ⚠️ 部分模式切换尚未纳入本版验收 |

---

## 最快安装流程

如果你只想尽快使用，按下面顺序操作：

1. 打开 [最新 Release](https://github.com/m0ba/OpenPocketCine-CN/releases/latest)。
2. 下载 `app-debug.apk`、手表 `.rpk` 和 `SHA256SUMS.txt`。
3. 在 Xiaomi 14 上安装 APK。
4. 推荐把手机插到电脑上，让 AI 运行一键手表安装脚本；也可以使用 Mi Fitness Third App Support 手动安装。
5. 打开相机，退出附近手机上的 DJI Mimo，并关闭 DJI Frame Tap。
6. 在手机 App 中连接相机。
7. 打开“操作设置”→“手表遥控”，开启 Relay 并复制服务器地址。
8. 在手表 App 中填写该地址，然后选择“视频预览”或“操作模式”。

下面的章节是完整小白步骤。

---

## 一、下载文件

打开：

```text
https://github.com/m0ba/OpenPocketCine-CN/releases/latest
```

下载以下文件：

```text
app-debug.apk
com.opencapture.openpocketcine.watch.debug.0.4.9.rpk
SHA256SUMS.txt
```

文件名可能因版本不同略有变化，但扩展名应当是：

- `.apk`：手机端；
- `.rpk`：手表端；
- `SHA256SUMS.txt`：校验文件。

不需要下载源码，不需要 Android Studio，也不需要自己配置签名。

### 已验证版本

```text
cn-v0.1.14
```

APK：

```text
b4bf97cace0c39874579af2095f6f87b289a7a4753b02f73ec292f870d147951
```

RPK：

```text
199e6b9cbd3bf01a2f5cba7db4fb2d320e72bbafafef6e9acd4fdb82ccbe6673
```

### 校验下载文件

macOS：

```bash
shasum -a 256 -c SHA256SUMS.txt
```

Linux：

```bash
sha256sum -c SHA256SUMS.txt
```

如果校验失败，请重新下载，不要安装损坏文件。

---

## 二、安装手机 App

适用设备：Xiaomi 14，Android 10 或更高版本。

### 1. 安装 APK

1. 把 `app-debug.apk` 传到手机。
2. 在文件管理器中点击 APK。
3. 如果系统阻止安装，按提示允许“安装未知应用”。
4. 继续安装并打开 **OpenPocketCine 中文版**。

### 2. 如果提示签名冲突

如果出现：

```text
INSTALL_FAILED_UPDATE_INCOMPATIBLE
```

说明旧版和新版的 debug 签名不同。

处理方式：

1. 先记录或截图你需要的 App 设置；
2. 卸载旧版 `OpenPocketCine 中文版`；
3. 重新安装新版。

卸载 App 会清除它的本地设置和缓存，但不会删除相机存储卡中的照片或视频。

### 3. 首次权限

首次打开时，请允许：

- 蓝牙 / 附近设备；
- 定位（部分 Android 版本扫描蓝牙或读取 Wi-Fi 名称时需要）；
- 本地网络或 Wi-Fi 相关权限。

拒绝定位权限后，部分系统可能无法读取当前 Wi-Fi 名称。

---

## 三、安装手表 App

适用设备：Xiaomi Watch S3。

> 手表端不是普通 APK，不能直接双击安装。程序需要通过 Mi Fitness 的第三方 Quick App / Third App Support 调试页侧载 RPK。

### 方法 A：让 AI / 电脑一键安装（推荐）

仓库已提供 `scripts/install-watch-rpk.sh`。脚本会：

1. 自动查找或下载最新 Release RPK；
2. 校验 SHA256；
3. 检查 ADB、手机、Mi Fitness 和小米手表；
4. 启动 Mi Fitness 隐藏的 Third App Support 调试页；
5. 自动输入手表包名；
6. 可选卸载旧 PocketWrist；
7. 自动选择 RPK；
8. 等待安装并尽量确认安装结果。

#### 前提

1. Xiaomi 14 已解锁并保持亮屏；
2. 手机已通过 USB 连接电脑；
3. 手机已开启：
   - 开发者选项；
   - USB 调试；
   - USB 调试（安全设置）；
   - USB 安装。
4. 手机弹窗出现时允许 USB 调试；
5. Mi Fitness 已登录，手表已和手机正常连接；
6. 电脑能运行 `adb devices` 并看到状态为 `device`；
7. 电脑装有 Python 3.9 或更高版本。

> 一键安装不需要 Android Studio，也不需要自行准备 JDK/Android SDK；仓库已包含启动 Mi Fitness 调试页所需的 `launch.dex`。

#### 直接运行

```bash
./scripts/install-watch-rpk.sh --remove-pocketwrist
```

如果连接了多台 ADB 设备：

```bash
./scripts/install-watch-rpk.sh --remove-pocketwrist --serial 你的设备序列号
```

只检查环境、不安装：

```bash
./scripts/install-watch-rpk.sh --dry-run
```

安装当前包的新版本前先卸载旧版：

```bash
./scripts/install-watch-rpk.sh --uninstall
```

#### 给 AI 的提示词

把手机插到电脑、保持解锁后，在 Codex/AI 中输入：

```text
请进入 OpenPocketCine-CN 仓库，运行：
./scripts/install-watch-rpk.sh --remove-pocketwrist
自动检查 ADB、Mi Fitness 和 Xiaomi Watch S3，下载并校验最新 RPK，然后安装手表端。不要修改手机中的其他数据；如果出现多条 ADB 设备，先列出设备让我选择。安装结束后，明确告诉我是否成功，以及手表应用列表里是否应出现“OpenPocketCine 手表遥控”。
```

如果脚本最后返回“已提交但无法自动确认”，请查看手机上的 Mi Fitness 调试页，再到手表应用列表确认安装结果。

### 方法 B：手动侧载 RPK

#### 准备工作

- 手表已经和小米 14 在 Mi Fitness 中配对；
- 手表电量充足；
- 手机已安装并打开 Mi Fitness；
- 已下载对应的 `.rpk` 文件。

#### 手机开发者设置

1. 打开手机“设置”→“关于手机”；
2. 连续点击系统版本，启用开发者选项；
3. 进入“开发者选项”；
4. 打开：
   - USB 调试；
   - USB 调试（安全设置）；
   - USB 安装。
5. 用 USB 连接电脑；
6. 手机弹出 RSA 调试授权时选择“允许”。

#### 侧载 RPK

不同 Mi Fitness 版本的入口名称略有不同，常见入口包括：

- Third App Support；
- 第三方应用支持；
- Quick App 调试页；
- `xiaomi-band-development` 提供的调试页。

操作顺序：

1. 打开可用的 Third App Support / 调试页；
2. 选择“安装第三方应用”或类似按钮；
3. 选择已经下载的 `.rpk`；
4. 等待发送到手表；
5. 看到安装成功提示；
6. 在手表应用列表中打开 **OpenPocketCine 手表遥控**。

如果找不到侧载入口，请先确认当前 Mi Fitness 或手表系统仍支持第三方 Quick App，不要反复安装手机 APK。

#### 删除旧 PocketWrist

如果你以前安装过 `PocketWrist`，建议删除旧包，避免打开错误应用：

```text
com.haocode.pocketwrist
```

在 Third App Support 调试页选择卸载第三方应用，输入上面的包名并确认。

当前手表包名：

```text
com.opencapture.openpocketcine.watch.debug
```

---

## 四、连接相机

### 相机准备

1. 给 Pocket 4 Pro 开机；
2. 确认相机已经激活；
3. 打开相机蓝牙和 Wi-Fi；
4. 在相机本体内测试一次拍照和录制；
5. 关闭 DJI Frame Tap；
6. 彻底退出附近所有手机上的 DJI Mimo。

> [!IMPORTANT]
> DJI Mimo 或 Frame Tap 占用相机时，OpenPocketCine 可能无法配对，或者连接成功后很快断开。

### 手机连接

1. 打开 OpenPocketCine；
2. 首页应出现已配对相机或附近相机；
3. 点击“连接”或“重新连接”；
4. 首次配对时留意相机屏幕，按提示确认；
5. 等待蓝牙配对、读取相机网络并加入相机 Wi-Fi；
6. 成功后进入实时监看画面。

正常连接后，手机端可以看到：

- 相机实时画面；
- ISO、快门、白平衡、对焦状态；
- 拍照和录制按钮；
- 电池、存储和格式状态。

如果进入“正在搜索设备”超过一分钟，请先检查相机是否开机、DJI Mimo 是否退出。

---

## 五、开启手表 Relay

1. 在手机 App 中打开“操作设置”；
2. 找到“链路”；
3. 在“链路”右侧进入“手表遥控”；
4. 打开 Relay 开关；
5. 确认状态显示“中继运行中”；
6. 复制面板中的服务器地址。

地址格式类似：

```text
http://192.168.1.100:8765
```

端口固定为：

```text
8765
```

### 网络要求

手机和手表必须网络互通：

- 如果手机和手表连接同一个家庭/片场 Wi-Fi，直接使用手机 IP；
- 如果相机让手机加入相机自己的 Wi-Fi，手表也需要连接同一相机 Wi-Fi；
- 不能依赖云端中转；
- Relay 只在手机 App 前台运行时有效。

### 手机端自检

先不要急着开手表，在手机浏览器中测试。

#### 1. 测试 Relay

```text
http://手机IP:8765/ping
```

应返回：

```text
PONG
```

#### 2. 测试相机状态

```text
http://手机IP:8765/status
```

应返回类似：

```json
{
  "connected": true,
  "recording": false,
  "photo": false,
  "battery": 80,
  "storage": 64,
  "timecode": 0
}
```

重点是：

```text
"connected": true
```

#### 3. 测试预览帧

```text
http://手机IP:8765/frame_small.jpg
```

应看到一张 320×180 的相机画面。

如果 `/ping` 正常，但 `/frame_small.jpg` 没有画面，先检查相机连接和手机实时画面，不要继续排查手表。

---

## 六、配置手表

1. 在手表应用列表打开 **OpenPocketCine 手表遥控**；
2. 点击“视频预览”按钮上方的设置入口；
3. 输入手机端复制的地址，例如：

```text
http://192.168.1.100:8765
```

4. 点击“保存”；
5. 返回模式选择页；
6. 选择“视频预览”。

正常表现：

- 中间显示固定大小的 16:9 画面；
- 画面约每 2 秒更新一次；
- 不会持续放大缩小；
- 底部显示“已连接”；
- 手表不会因为预览而反复重启。

如果画面一直闪烁，先确认版本为最新版，并且没有同时运行旧的 PocketWrist。

---

## 七、两种手表模式

### 视频预览模式

适合把手机画面当取景器：

- 显示低帧率相机预览；
- 下方保留拍照/模式切换和录制按钮；
- 底部显示连接状态。

### 操作模式

适合近距离遥控：

- 中间显示大号状态；
- 拍照模式显示相机图标；
- 视频模式显示录制时间；
- 提供模式切换按钮和开始/结束按钮；
- 录制中不能切换模式。

### 按钮说明

| 按钮 | 操作 |
| --- | --- |
| 模式按钮 | 在“拍照”和“视频”之间切换 |
| 主按钮（拍照） | 拍一张照片 |
| 主按钮（视频） | 开始或停止录制 |
| 返回按钮 | 返回手表模式选择页 |
| 设置入口 | 修改手机 Relay 地址 |

---

## 八、验收清单

安装完成后，按顺序确认：

- [ ] 手机可以正常打开 OpenPocketCine；
- [ ] 手机可以连接 Pocket 4 Pro；
- [ ] 手机实时画面正常；
- [ ] 手机端 `/ping` 返回 `PONG`；
- [ ] 手机端 `/status` 返回 `"connected": true`；
- [ ] `/frame_small.jpg` 返回 320×180 画面；
- [ ] 手表显示固定大小的预览；
- [ ] 预览约每 2 秒刷新；
- [ ] 手表显示“已连接”；
- [ ] 手表拍照成功；
- [ ] 手表开始/停止录像成功；
- [ ] 手表可以切换拍照/视频模式；
- [ ] 录制时间会变化；
- [ ] 连续运行 30 分钟不重启。

---

## 九、常见问题

### 手机提示“无法通过相机 Wi-Fi 连接”

先检查：

1. 相机是否已开机并完成激活；
2. DJI Mimo 是否彻底退出；
3. DJI Frame Tap 是否关闭；
4. 相机 Wi-Fi 是否已经启动；
5. 手机蓝牙是否开启；
6. 是否授予附近设备权限。

如果提示“相机热点可能尚未启动”，等待 10–30 秒后重试。相机刚开机时热点可能需要一段时间才准备好。

### 手机一直显示“正在搜索设备”

- 把相机靠近手机；
- 在相机机身确认蓝牙已开启；
- 重新开关手机蓝牙；
- 关闭其他正在连接相机的手机；
- 回到 App 首页点击“重新连接”。

### 手表连接不到手机

检查：

- 手机端 Relay 是否已开启；
- 手机和手表是否在同一网络；
- 手机 IP 是否变化；
- 手机浏览器 `/ping` 是否正常；
- OpenPocketCine 是否在前台；
- 端口 `8765` 是否被其他程序占用。

### 手表显示“等待 Pocket 4P 预览”或黑屏

1. 打开手机端实时监看；
2. 在手机浏览器测试 `/frame_small.jpg`；
3. 返回手表设置，确认服务器地址完整；
4. 重新打开视频预览；
5. 确认手机和手表网络互通。

### 点手表按钮后显示“已发送”，但相机没动作

- 检查 `/status` 是否仍为 `"connected": true`；
- 在手机端直接点一次拍照/录制；
- 确认相机没有正在进行其他操作；
- 录制中不要切换模式；
- 部分固件可能不支持当前命令。

### 手机 App 界面闪烁

1. 确认安装的是最新版；
2. 卸载非常旧的测试版后重装；
3. 不要同时运行旧 PocketWrist 或外部 Bridge App；
4. 不要使用 MediaProjection 屏幕共享方案。

### 画面一会儿大一会儿小

新版已将手表预览固定为 16:9 尺寸。仍然出现时，请确认没有安装旧的 `PocketWrist`，并重新安装最新版 RPK。

### 手表一直重启

- 确认 RPK 是 0.4.9 或更新版本；
- 确认预览固定为 2 秒 1 帧；
- 检查手表电量；
- 删除旧 PocketWrist；
- 重新侧载 RPK。

### ADB 显示 `unauthorized`

1. 解锁手机；
2. 拔插 USB；
3. 在手机弹窗中允许 USB 调试；
4. 必要时撤销 USB 调试授权后重新授权。

### 安装 APK 时提示签名冲突

卸载旧版 `com.opencapture.openpocketcine.debug`，然后重新安装。相机媒体文件不会因此删除，但 App 本地设置会被清除。

---

## 十、更新与卸载

### 更新手机 App

1. 下载最新 Release 的 APK；
2. 尝试直接覆盖安装；
3. 如果提示签名不一致，卸载旧版后安装；
4. 重新授权蓝牙、附近设备和定位。

### 更新手表 App

通过同一个 Third App Support / 调试页安装新的 `.rpk`。如旧包仍存在，可先卸载旧包再安装。

### 卸载

- 手机 App：长按图标卸载；
- 手表 App：使用 Third App Support 调试页卸载包名 `com.opencapture.openpocketcine.watch.debug`；
- 旧 PocketWrist：卸载包名 `com.haocode.pocketwrist`。

---

## 十一、隐私与安全

- 本方案不上传相机画面到云端；
- Relay 只在本地网络工作；
- 相机 Wi-Fi 密码不会出现在仓库中；
- 不要公开自己的 IP、调试日志、相机序列号或签名文件；
- debug 包仅用于个人测试，不建议用于商业拍摄或关键任务。

---

## 十二、开发者与构建

### 仓库结构

```text
Apps/Android/                  Android 手机 App
watch/                         Watch S3 Vela Quick App
Sources/OpenPocketViewCore/    Swift 核心
Sources/OpenPocketCineAndroidFacade/ Android JNI 桥接
docs/zh-CN/                    中文文档
scripts/                       OpenCine 固定版本检出和构建脚本
```

固定 OpenCine 版本记录在：

```text
opencine-pins.txt
```

### GitHub Actions

仓库只保留 `main` 分支。手动运行工作流：

```text
Actions → Build Test Release → Run workflow
```

输入标签，例如：

```text
cn-v0.1.14
```

工作流会构建：

- Android debug APK；
- Watch debug RPK；
- `SHA256SUMS.txt`；
- GitHub Pre-release。

### 本地构建

Android：

```bash
scripts/checkout-opencine.sh
cd Apps/Android
./gradlew :app:assembleDebug
```

手表：

```bash
cd watch
npm ci
npm run build
```

本地构建需要 Java、Android SDK、NDK、Swift Android 工具链和 Node.js。普通用户不需要执行这些步骤。

---

## 更多文档

- [小白全套安装教程](docs/zh-CN/INSTALL-FULL.md)
- [Android 安装说明](docs/zh-CN/install-android.md)
- [Watch S3 安装说明](docs/zh-CN/install-watch.md)
- [一键手表安装器源码](tools/watch-installer/install_watch.py)
- [常见问题](docs/zh-CN/troubleshooting.md)
- [汉化说明](docs/zh-CN/LOCALIZATION.md)
- [实施进度](PROGRESS.md)

---

## 致谢与许可

本项目基于 [erik-sutton95/OpenPocketCine](https://github.com/erik-sutton95/OpenPocketCine) 修改，并集成固定版本的 OpenCine 共享界面。

保留上游版权、Apache-2.0 许可证和 `NOTICE`。请遵守当地无线电、拍摄、隐私和设备保修相关规定。
