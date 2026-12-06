# Watch S3 安装说明

## 准备

- Xiaomi Watch S3
- 小米 14
- Mi Fitness
- USB 数据线
- Node.js 20+
- Android SDK / ADB
- `xiaomi-band-development` 部署工具

## 构建 RPK

```bash
cd watch
npm ci
npm run build
```

生成：

```text
watch/dist/com.opencapture.openpocketcine.watch.debug.0.4.5.rpk
```

## 安装 RPK

1. 手机开启开发者选项
2. 打开 USB 调试
3. 打开“USB 调试（安全设置）”
4. 打开“USB 安装”
5. 手机连接 Mac
6. 使用 `xiaomi-band-development` 的隐藏调试页安装 RPK
7. 在手机上选择 RPK 文件
8. 等手表显示安装成功
9. 手表应用列表中出现“OpenPocketCine 手表遥控”

## 首次配置

1. 手机打开 OpenPocketCine 并连接相机
2. 查看手机 Wi-Fi IP
3. 手表打开 App
4. 进入服务器设置
5. 输入 `http://手机IP:8765`
6. 保存
7. 返回首页，选择“视频预览”或“操作模式”

## 已知限制

- 2 秒 1 帧
- 不支持 30fps
- 第三方 Quick App 侧载不是官方安装方式
- 固件升级后可能需要重新安装
