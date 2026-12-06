# Android 安装说明

## 适用范围

- Xiaomi 14 / Android 手机
- DJI Osmo Pocket 4 Pro / Pocket 4（Pocket 3/Nano 需另行验证）
- 个人测试版 debug APK

## 安装

1. 从 [最新 Release](https://github.com/m0ba/OpenPocketCine-CN/releases/latest) 下载 `app-debug.apk`
2. 在手机上允许“安装未知应用”
3. 点击 APK 安装
4. 如果提示 `INSTALL_FAILED_UPDATE_INCOMPATIBLE`，先卸载旧的 debug 包再安装（卸载会清除该 App 的本地设置）
5. 首次打开时授予蓝牙、附近设备、Wi-Fi 权限
6. 打开 Pocket 4P 的 Wi-Fi 和蓝牙
7. 在 OpenPocketCine 中连接相机
8. 连接成功后保持 App 在前台

## 手表遥控

App 内已集成手表遥控，不需要另外安装 Bridge App，也不需要 MediaProjection 或无障碍服务。

1. 回到 OpenPocketCine 首页；
2. 打开“操作设置”，在“链路”右侧进入“手表遥控”；
3. 打开开关；
4. 确认面板显示“运行中”；
5. 复制面板中的服务器地址，例如 `http://192.168.1.100:8765`；
6. 把这个地址填到手表端设置页；
7. 保持手机 App 在前台。

在手机上查看当前 Wi-Fi IP，例如：

```text
192.168.1.100
```

手表端填写：

```text
http://192.168.1.100:8765
```

端口固定为 `8765`。手机面板会自动显示当前 Wi-Fi IP，复制后填入手表最稳妥。

要求：

- 手机和手表处于同一网络
- 手机 Wi-Fi 正常
- OpenPocketCine 保持前台
- 不要锁屏
- 手表预览固定 2 秒 1 帧

## 注意

- 这是 debug APK，不是应用商店正式版
- 相机控制基于逆向协议，固件升级后可能失效
- 不支持 30fps 手表视频直传
