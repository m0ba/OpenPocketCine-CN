# OpenPocketCine-CN

OpenPocketCine 的非官方中文测试版，面向 Xiaomi 14 + Xiaomi Watch S3 + DJI Osmo Pocket 4 Pro。

Pocket 4 / 4 Pro 是本版重点验证机型；Pocket 3/Nano 的 Photo 模式 raw 值不同，手表模式切换尚未纳入本版验收。

## 特点

- OpenPocketCine Android App 内置手表中继
- 不需要独立 Bridge App
- 不需要 MediaProjection
- 不需要无障碍服务
- Watch S3 固定 **2 秒 1 帧 JPEG 预览**
- 拍照、开始/停止录制、Photo/Video 模式切换
- 手机端可直接查看 IP、开关 Relay、复制手表地址
- GitHub Actions 构建 debug APK 和 debug RPK
- 中文安装教程和常见问题
- 个人测试使用，不需要正式签名

## 下载和安装

1. 打开 [cn-v0.1.7 测试版 Release](https://github.com/m0ba/OpenPocketCine-CN/releases/tag/cn-v0.1.7)；
2. 下载 `app-debug.apk` 和 Watch debug RPK；
3. Android：允许未知来源后直接安装 APK；
4. Watch：使用手机上的 Third App Support / 调试页侧载 RPK；
5. 在 Android App 中连接 Pocket 4 Pro；
6. 打开“操作设置”，在“链路”右侧进入“手表遥控”，开启 Relay 并复制服务器地址；
7. 在手表端填入该地址，选择“视频预览”或“操作模式”。

详细步骤：

- [Android 安装](docs/zh-CN/install-android.md)
- [Watch S3 安装](docs/zh-CN/install-watch.md)
- [小白全套安装教程](docs/zh-CN/INSTALL-FULL.md)
- [排错](docs/zh-CN/troubleshooting.md)
- [完整实施方案](docs/zh-CN/IMPLEMENTATION_PLAN.md)
- [实施进度](PROGRESS.md)

## 重要限制

Watch S3 的 Vela Quick App 没有视频组件和开放视频解码接口，因此**不能实现 30fps 视频直传**。本项目固定使用 2 秒 1 帧 JPEG 预览。

手机 App 进入后台后会停止 Relay；测试时请保持 OpenPocketCine 在前台，并确保手机和手表在同一网络。

## 当前状态

测试包已生成，Actions 构建和 Release 产物已验证。真机安装、拍照/录制和 30 分钟稳定性仍待验收，详见 [PROGRESS.md](PROGRESS.md) 和 [完整实施方案](docs/zh-CN/IMPLEMENTATION_PLAN.md)。

## 许可

基于 OpenPocketCine，遵循 Apache-2.0。保留上游版权和 NOTICE。
