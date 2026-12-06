# Watch S3 安装说明

## 准备

- Xiaomi Watch S3
- 小米 14
- Mi Fitness
- USB 数据线
- 最新 Release 中预构建的 `.rpk`
- Mi Fitness 的 Third App Support / 调试页

> 只有从源码自行构建时才需要 Node.js、Android SDK/ADB 和 `xiaomi-band-development`。普通安装不需要 Android Studio。

## AI / 电脑一键安装（推荐）

前提：

- 手机已通过 USB 连接电脑；
- 已打开 USB 调试、USB 调试（安全设置）、USB 安装；
- Mi Fitness 已和 Watch S3 正常连接；
- `adb devices` 显示手机状态为 `device`；
- 电脑装有 Python 3.9 或更高版本。

在仓库根目录运行：

```bash
./scripts/install-watch-rpk.sh --remove-pocketwrist
```

脚本会自动下载并校验最新 RPK、启动 Mi Fitness 隐藏调试页、输入包名、选择 RPK 并等待结果。

只检查环境：

```bash
./scripts/install-watch-rpk.sh --dry-run
```

给 AI 的提示词：

```text
请进入 OpenPocketCine-CN 仓库，运行 ./scripts/install-watch-rpk.sh --remove-pocketwrist，自动检查 ADB、Mi Fitness 和 Xiaomi Watch S3，下载并校验最新 RPK，然后安装手表端。不要修改手机中的其他数据。安装结束后明确告诉我是否成功。
```

## 手动安装预构建 RPK

从 [最新 Release](https://github.com/m0ba/OpenPocketCine-CN/releases/latest) 下载 `.rpk`，不需要自行构建。

## 从源码构建 RPK（可选）

```bash
cd watch
npm ci
npm run build
```

生成：

```text
watch/dist/com.opencapture.openpocketcine.watch.debug.0.4.9.rpk
```

## 安装 RPK

1. 手机开启开发者选项
2. 打开 USB 调试
3. 打开“USB 调试（安全设置）”
4. 打开“USB 安装”
5. 手机连接 Mac
6. 打开 Mi Fitness 的 Third App Support / Quick App 调试页
7. 在手机上选择下载好的 RPK 文件
8. 等手表显示安装成功
9. 手表应用列表中出现“OpenPocketCine 手表遥控”

### 卸载旧 PocketWrist

如果手表里还保留早期的 `PocketWrist` 测试包，可在同一 Third App Support 页面：

1. 点 `click to input package name`；
2. 输入旧包名 `com.haocode.pocketwrist`；
3. 点 `uninstall third app`；
4. 看到 `uninstallApp success` 即表示旧包已删除。

## 首次配置

1. 手机打开 OpenPocketCine 并连接相机
2. 查看手机 Wi-Fi IP
3. 手表打开 App
4. 进入服务器设置
5. 输入 `http://手机IP:8765`
6. 保存
7. 返回首页，选择“视频预览”或“操作模式”

## 验证

1. 手机浏览器打开 `http://手机IP:8765/ping`，应看到 `PONG`；
2. 打开 `http://手机IP:8765/status`，应看到 JSON；
3. 打开 `http://手机IP:8765/frame_small.jpg`，应看到一张 320×180 的相机画面；
4. 手表进入“视频预览”，确认画面固定大小并每 2 秒更新；
5. 进入“操作模式”，测试拍照、录制和模式切换。

## 已知限制

- 固定 2 秒 1 帧
- 不支持 30fps
- 手机 App 必须在手表请求时保持前台
- 第三方 Quick App 侧载不是官方安装方式
- 固件升级后可能需要重新安装
