# Android 安装说明

## 适用范围

- Xiaomi 14 / Android 手机
- DJI Osmo Pocket 4 Pro / 4 / 3
- 个人测试版 debug APK

## 安装

1. 从 GitHub Releases 下载 `OpenPocketCine-CN-*.apk`
2. 在手机上允许“安装未知应用”
3. 点击 APK 安装
4. 首次打开时授予蓝牙、附近设备、Wi-Fi 权限
5. 打开 Pocket 4P 的 Wi-Fi 和蓝牙
6. 在 OpenPocketCine 中连接相机
7. 连接成功后保持 App 在前台

## 手表遥控

当前版本会在 App 前台自动开启内置 HTTP 服务，端口为 `8765`。

在手机上查看当前 Wi-Fi IP，例如：

```text
192.168.1.100
```

手表端填写：

```text
http://192.168.1.100:8765
```

要求：

- 手机和手表保持正常连接
- 手机网络正常
- OpenPocketCine 保持前台
- 不要锁屏

## 注意

- 这是 debug APK，不是应用商店正式版
- 相机控制基于逆向协议，固件升级后可能失效
- 不支持 30fps 手表视频直传
