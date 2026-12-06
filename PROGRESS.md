# OpenPocketCine-CN 实施进度

> 每完成一项就勾选。方案允许根据构建结果调整。

## M0 仓库基线

- [x] 创建 GitHub 仓库 `m0ba/OpenPocketCine-CN`
- [x] fork 上游 OpenPocketCine
- [x] 本地取回 `main` 基线
- [x] 创建 `cn-integration` 分支

## M1 文档与手表端导入

- [x] 导入 Vela 手表端源码到 `watch/`
- [x] 导入完整实施方案
- [x] 中文安装/排错文档初稿
- [x] 手表端服务器地址设置页
- [x] 手表端中文文案整理
- [x] 手表端 2 秒/帧固定

## M2 Android Watch Relay

- [x] 在 OpenPocketCine 内新增 HTTP Relay 源码
- [x] `/status` 接入真实相机状态（待 Actions 编译验证）
- [x] `/frame_small.jpg` 接入实时预览（待 Actions 编译验证）
- [x] `/command` 接入 `pressShutter()`（待 Actions 编译验证）
- [x] `/command` 接入 Photo/Video 模式切换（待 Actions 编译验证）
- [ ] App 设置页/开关
- [x] 移除对独立 Bridge App 的依赖（源码层）

## M3 汉化

- [ ] OpenPocketCine 主要界面汉化
- [ ] OpenCine 共享界面汉化
- [ ] 错误、权限、录制确认汉化
- [ ] 手表端中文文案
- [ ] 中文安装教程
- [ ] 中文常见问题

## M4 GitHub Actions

- [x] Watch RPK workflow
- [x] Android Debug APK workflow
- [x] 手动 Release workflow
- [x] 上传 APK/RPK/SHA256 到 Pre-release（workflow 已编写）
- [ ] Actions 实际构建通过
- [ ] Release 产物可下载验证

## M5 验收

- [ ] APK 可安装
- [ ] RPK 可安装
- [ ] 手表 2 秒/帧稳定
- [ ] 拍照可用
- [ ] 录制开始/停止可用
- [ ] 模式切换可用
- [ ] 连续运行 30 分钟不重启
- [ ] 中文主流程完整
- [ ] 小白教程从零可完成

## 已知限制

- [x] Watch S3 的 Vela Quick App 不支持 30fps 视频直传
- [x] 个人测试版不配置正式签名
- [x] Android 使用 debug APK
- [x] 手表使用 debug RPK
