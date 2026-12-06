# OpenPocketCine-CN

OpenPocketCine 的非官方中文测试版，面向 Xiaomi 14 + Xiaomi Watch S3 + DJI Osmo Pocket 4 Pro。

## 特点

- OpenPocketCine Android App 内置手表中继
- 不需要独立 Bridge App
- 不需要 MediaProjection
- 不需要无障碍服务
- Watch S3 采用 2 秒 1 帧 JPEG 预览
- 拍照、开始/停止录制、Photo/Video 模式切换
- GitHub Actions 构建 debug APK 和 debug RPK
- 中文安装教程和常见问题

## 重要限制

Watch S3 的 Vela Quick App 没有视频组件和开放视频解码接口，因此**不能实现 30fps 视频直传**。本项目固定使用低帧率 JPEG 预览。

## 当前状态

开发中，详见 [PROGRESS.md](PROGRESS.md) 和 [完整实施方案](docs/zh-CN/IMPLEMENTATION_PLAN.md)。

## 许可

基于 OpenPocketCine，遵循 Apache-2.0。保留上游版权和 NOTICE。
