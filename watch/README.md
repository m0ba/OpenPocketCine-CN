# OpenPocketCine 手表遥控

Xiaomi Watch S3 Vela Quick App，用于 2 秒 1 帧预览和拍照/录制控制。

## 构建

```bash
npm ci
npm run build
```

生成：

```text
dist/com.opencapture.openpocketcine.watch.debug.<version>.rpk
```

## 安装

### AI / 电脑一键安装（推荐）

手机打开 USB 调试、USB 调试（安全设置）和 USB 安装，保持解锁并连接电脑，然后在仓库根目录运行：

```bash
./scripts/install-watch-rpk.sh --remove-pocketwrist
```

脚本会自动下载并校验最新 RPK、启动 Mi Fitness 隐藏调试页、输入包名、选择 RPK 并等待安装结果。

### 手动安装

个人测试版使用 Vela 工具链默认 debug 签名，通过 Mi Fitness 的 Third App Support 调试页侧载安装。

详细步骤见仓库根目录 `docs/zh-CN/install-watch.md`。

## 限制

- 仅支持 2 秒 1 帧 JPEG 预览
- 不支持 30fps 视频流
- 第一次使用前需要把手机 IP 和端口配置到手表端
