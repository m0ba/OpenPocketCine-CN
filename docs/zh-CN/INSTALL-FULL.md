# OpenPocketCine-CN 小白全套安装教程

> 适用设备：Xiaomi 14 + Xiaomi Watch S3 + DJI Osmo Pocket 4 Pro / Pocket 4。
>
> 当前已验证版本：`cn-v0.1.14`，手表端 `0.4.9`。
>
> 这是个人测试版，Android 使用 debug APK，手表使用 debug RPK，不需要正式签名，也不会上架应用商店。

---

## 一、准备

### 手机和相机

- Xiaomi 14 已升级到可正常连接 Pocket 4 Pro 的系统版本；
- 手机蓝牙、Wi-Fi 打开；
- Pocket 4 Pro 电量充足；
- 先在 DJI Mimo 或相机本体内确认相机能正常拍照和录制。

### 手表

- Watch S3 已和小米 14 配对；
- Mi Fitness 能正常连接手表；
- 手机和手表在同一个可互通网络；
- 如果是第一次侧载第三方 Quick App，先确认手机端有 Third App Support / 调试安装入口。

### 下载文件

打开：

```text
https://github.com/m0ba/OpenPocketCine-CN/releases/latest
```

需要下载：

- `app-debug.apk`；
- `com.opencapture.openpocketcine.watch.debug.0.4.9.rpk` 或最新版 `.rpk`；
- `SHA256SUMS.txt`。

不需要下载源码，不需要 Android Studio，不需要配置签名证书。

---

## 二、安装 Android App

1. 把 APK 传到 Xiaomi 14；
2. 在文件管理器中点击 APK；
3. 如果系统提示“禁止安装未知应用”，进入设置允许当前文件管理器安装；
4. 如果提示与旧版 debug 包签名冲突，先卸载旧版再安装（会清除旧 App 的本地设置）；
5. 完成安装；
6. 打开 `OpenPocketCine 中文版`；
7. 按提示允许蓝牙、附近设备、Wi-Fi 权限；
8. 打开 Pocket 4 Pro 的蓝牙和 Wi-Fi；
9. 在 App 中扫描并连接相机；
10. 进入 Live View，确认手机能看到相机画面；
11. 保持 App 在前台。

如果系统提示 debug 包风险，这是个人测试版的正常提示。

---

## 三、开启手表 Relay

1. 回到 OpenPocketCine 首页；
2. 打开“操作设置”，在“链路”右侧进入“手表遥控”；
3. 打开开关；
4. 确认面板显示“运行中”；
5. 复制面板里的服务器地址；
6. 地址格式应为：

```text
http://192.168.x.x:8765
```

如果地址显示“手机IP”，说明手机没有可用的 Wi-Fi IPv4 地址，先检查 Wi-Fi。

### 手机浏览器自检

在手机上打开：

```text
http://手机IP:8765/ping
```

应显示：

```text
PONG
```

再打开：

```text
http://手机IP:8765/status
```

应看到类似：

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

最后打开：

```text
http://手机IP:8765/frame_small.jpg
```

应显示一张相机画面。如果这里没有画面，先不要安装手表端，优先检查相机连接和 Live View。

---

## 四、安装 Watch RPK

### 推荐：AI / 电脑一键安装

前提：

- 手机通过 USB 连接电脑并保持解锁；
- 打开 USB 调试、USB 调试（安全设置）和 USB 安装；
- Mi Fitness 已连接手表；
- `adb devices` 能看到状态为 `device`；
- 电脑有 Python 3.9 或更高版本。

```bash
./scripts/install-watch-rpk.sh --remove-pocketwrist
```

脚本会自动下载最新 RPK、校验 SHA256、启动 Third App Support、输入包名、选择 RPK，并尝试确认安装结果。

可直接交给 AI 的提示词：

```text
请在 OpenPocketCine-CN 仓库运行 ./scripts/install-watch-rpk.sh --remove-pocketwrist。它会通过 ADB 安装最新手表 RPK；不要修改手机其他数据。完成后告诉我是否成功，以及手表应用列表中是否出现“OpenPocketCine 手表遥控”。
```

如果脚本提示无法自动确认，再按下面的手动步骤检查。

### 手动安装

不同系统版本的入口名称可能略有差异，常见路径是：

- Mi Fitness 的第三方应用 / Quick App 调试页；
- Xiaomi Watch 的 Third App Support；
- 开发者选项中的侧载入口；
- `xiaomi-band-development` 提供的调试页。

操作：

1. 在手机打开第三方 App 安装页；
2. 选择下载好的 `.rpk`；
3. 等待手表安装；
4. 手表应用列表出现“OpenPocketCine 手表遥控”；
5. 打开手表 App。

如果找不到侧载入口，不要反复安装 APK；先确认当前手表系统版本和手机的调试页是否支持第三方 Quick App。

---

## 五、配置手表

1. 手表打开“OpenPocketCine 手表遥控”；
2. 点击“视频预览”按钮上方的设置入口；
3. 进入“服务器地址”；
4. 输入手机面板复制的地址；
5. 点“保存”；
6. 返回首页；
7. 选择“视频预览”。

正常表现：

- 顶部显示返回；
- 中间显示固定大小的相机画面；
- 画面约每 2 秒更新一次；
- 底部显示连接状态和电量；
- 画面不会一会儿放大一会儿缩小。

如果连接成功，状态会显示“已连接”。

---

## 六、测试按钮

### 视频预览模式

- 左边按钮：视频/拍照模式切换；
- 右边按钮：
  - 视频模式：开始/停止录制；
  - 拍照模式：拍照。

### 操作模式

- 拍照模式：中间显示相机图标，不显示录制时间；
- 视频模式：显示大号录制时间；
- 下方两个按钮：模式切换、开始/停止；
- 录制中不能切换模式。

### 录制时间

服务端会从约 2 秒开始显示，这是为了补偿相机状态回报滞后。手表端会继续本地计时，不应一直停在 00:00。

---

## 七、推荐验收流程

按顺序测试：

1. `/ping` 返回 `PONG`；
2. `/status` 的 `connected=true`；
3. `/frame_small.jpg` 有画面；
4. 手表看到固定大小画面；
5. 拍照模式拍一张；
6. 视频模式开始录制 10 秒；
7. 停止录制；
8. 切换 Photo/Video；
9. 锁屏/退出 App，确认 Relay 停止；
10. 重新进入 App，确认可以恢复。

---

## 八、常见问题

### 手表显示连接中

- 手机 IP 是否变化；
- 手机和手表是否同一网络；
- 手机浏览器 `/ping` 是否正常；
- App 是否在前台；
- 端口 8765 是否被其他程序占用。

### 手表黑屏

- 先测试手机浏览器 `/frame_small.jpg`；
- 检查相机是否在 Live View；
- 重新打开手表预览页；
- 保持 2 秒刷新，不要改成高帧率。

### 按钮显示已发送但相机没反应

- 检查相机 `connected` 是否为 true；
- 检查相机是否在录制中切换模式；
- 检查相机固件是否支持当前控制命令；
- 在手机端直接点一次拍照/录制，确认相机本身可用。

### 手表重启

- 停止高帧率测试；
- 确认当前是 2 秒 1 帧；
- 重新安装 0.4.9 RPK；
- 检查手表存储和电量。

---

## 九、下载校验

在电脑终端中：

```bash
sha256sum -c SHA256SUMS.txt
```

macOS 没有 `sha256sum` 时使用：

```bash
shasum -a 256 -c SHA256SUMS.txt
```

如果校验失败，重新下载，不要安装损坏的 APK/RPK。

---

## 十、不要做的事

- 不要期待 30fps 视频直播；
- 不要使用 MediaProjection 屏幕共享方案；
- 不要使用无障碍服务模拟点击；
- 不要安装来源不明的同名 APK；
- 不要把个人 IP、调试日志或签名文件提交到仓库；
- 不要用于商业拍摄或关键任务。

---

## 下一步

安装完成后，按 [IMPLEMENTATION_PLAN.md](IMPLEMENTATION_PLAN.md) 的 M5 验收表逐项打勾，并把结果更新到仓库的 `PROGRESS.md`。
