# Watch S3 安装说明

## 准备

- Xiaomi Watch S3
- 小米 14
- Mi Fitness
- USB 数据线
- 最新 Release 中预构建的 `.rpk`
- Mi Fitness 的 Third App Support / 调试页

> 只有从源码自行构建时才需要 Node.js、Android SDK/ADB 和 `xiaomi-band-development`。普通安装不需要 Android Studio。

## 安装预构建 RPK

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
