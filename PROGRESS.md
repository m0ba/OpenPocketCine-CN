# OpenPocketCine-CN 实施进度

> 每完成一项就勾选。方案允许根据构建结果调整。真机测试未完成的项目不能提前勾选。

## M0 仓库基线

- [x] 创建 GitHub 仓库 `m0ba/OpenPocketCine-CN`
- [x] fork 上游 OpenPocketCine
- [x] 本地取回 `main` 基线
- [x] 创建 `cn-integration` 分支
- [x] 建立 `PROGRESS.md`

## M1 文档与 Watch 端

- [x] 导入 Vela 手表端源码到 `watch/`
- [x] 中文安装/排错/实施方案文档
- [x] 手表端服务器地址设置页
- [x] 手表端中文文案
- [x] 手表端固定 **2 秒 1 帧**
- [x] 预览页固定 16:9 图片尺寸，避免画面放大缩小
- [x] 视频预览/操作模式
- [x] 拍照、视频、录制按钮和状态
- [x] 拍照模式隐藏时间并显示图标
- [x] 录制本地计时补偿与状态轮询
- [x] 本地 `npm run build` 成功（2026-12-06）
- [x] 设置入口从右上角移到模式按钮上方，菜单按钮缩小
- [x] 设置按钮已在手表真机确认可点击
- [x] 旧 `com.haocode.pocketwrist` 已从手表卸载（Mi Fitness 显示 `uninstallApp success`）

## M2 Android Watch Relay

- [x] 在 OpenPocketCine 内新增 HTTP Relay 源码
- [x] `/ping`
- [x] `/status` 接入真实相机状态
- [x] `/frame_small.jpg` 接入 2 秒节流抓帧
- [x] 移除手表预览 PixelCopy 抓屏，改用 Live Feed 320×180 NV21 采样（修复界面闪烁）
- [x] `/command` 接入 `pressShutter()`
- [x] `/command` 接入 Photo/Video 模式切换
- [x] 核对 Pocket 4 Photo/Video raw 值（Photo `0x17`、Video `0x01`）
- [x] 命令切换到主线程执行
- [x] 录制时间加 2 秒显示补偿
- [x] App 内“手表遥控”设置面板
- [x] 开启/关闭 Relay
- [x] 显示当前 IP、端口、相机连接状态
- [x] 复制服务器地址
- [x] 移除对独立 Bridge App、MediaProjection、AccessibilityService 的运行时依赖
- [x] 修正 HTTP 请求头 CRLF 解析
- [x] 最新 Android 代码 Actions 编译确认

## M3 汉化

- [x] Android App 名称中文资源
- [x] 手表端主要界面中文
- [x] 新增 Android 手表遥控面板中文
- [x] OpenCine-CN 主界面、配对、设置和监看辅助标签主流程汉化
- [x] 中文安装教程
- [x] 中文常见问题
- [x] 中文实施方案
- [x] 小白全套安装教程
- [x] Watch 端 `npm test` 源码协议检查通过
- [ ] OpenPocketCine 主界面全量汉化
- [x] OpenCine 共享 UI 主流程汉化（fork commit `13dc7d3d3a243ad3bb32c988cde719cef14b37d1`）
- [x] OpenCine 七个设置分页及帮助正文汉化（fork commit `2676a801fc42908293b02768cf4420027609d320`）
- [x] 拍摄/媒体列表、回放、相机连接与配网页主要文案汉化
- [x] “手表遥控”加入操作设置，位于“链路”之后
- [x] 问题报告、诊断中心主界面汉化
- [x] 权限、配对、录制确认及主要错误提示汉化
- [ ] 少量低频辅助页面和无障碍描述继续全量审计
- [ ] 中文截图

> 共享 UI 的 600 余处字符串位于固定版本的 OpenCine 兄弟仓库，应通过 `OpenCine-CN` 分支和 pin 更新完成，不能在本仓库直接伪造“已汉化”。

## M4 GitHub Actions

- [x] Watch RPK workflow
- [x] Android Debug APK workflow
- [x] 手动 Release workflow
- [x] Release 上传 APK/RPK/SHA256 配置
- [x] Watch RPK 历史构建成功（run `47623383147`）
- [x] Android Debug APK 历史构建成功（run `47623550300`）
- [x] Watch RPK 0.4.6 构建通过（run `47625757258`，artifact 已验证）
- [x] Watch 0.4.8 本地构建通过，并已通过 Mi Fitness 发送到手表
- [x] Watch 0.4.9 增加前台保持屏幕常亮，已推送到手表
- [x] 历史 Pre-release 的 APK/RPK/SHA256 结构可下载验证（`test-1`）
- [x] 最终版 Android APK 构建通过（run `47626996123`）
- [x] Release workflow 构建通过（run `47627081592`）
- [x] 最终版 Pre-release `cn-v0.1.1` 的 APK/RPK/SHA256 已上传并验证
- [x] `cn-v0.1.2` Release 构建通过，包含 Android 新图标和 Watch 0.4.8
- [x] `cn-v0.1.3` Release 构建通过，包含 Watch 0.4.9 屏幕常亮
- [x] `cn-v0.1.7` Release 构建通过，包含中文主界面和 PixelCopy 闪烁修复
- [x] `cn-v0.1.2` APK/RPK/SHA256 已上传并验证
- [x] `cn-v0.1.3` APK/RPK/SHA256 已上传并验证
- [x] `cn-v0.1.7` APK/RPK/SHA256 已上传并验证
- [x] 最终 APK SHA256 `e3f3822b866b7c2df6c1701b0ad52fab82310978d0989af9e1b5d01b66aa2204`
- [x] 最终 RPK SHA256 `2b2865894a66d90600269277283e875356209d23bae1759602926489ac2f477e`
- [x] 0.1.7 APK SHA256 `8a94386a1f182a5406a18949e582eea0295330d59d0faec0d230873f76a98450`
- [x] 0.1.7 RPK SHA256 `f874127632ba5ede838746b11327d56166ee841f54841ec6f5b3e255238ac061`
- [x] GitHub asset digest 与 `SHA256SUMS.txt` 一致
- [x] `cn-v0.1.10`–`cn-v0.1.13` 迭代构建通过，修复手表分页、链路状态、直播卡片、显示页和媒体页遗漏
- [x] `cn-v0.1.14` 完整 Actions 构建通过（run `47664181330`，Android/Watch/Release 均成功）
- [x] `cn-v0.1.14` APK/RPK/SHA256 已上传
- [x] `cn-v0.1.14` APK SHA256 `b4bf97cace0c39874579af2095f6f87b289a7a4753b02f73ec292f870d147951`
- [x] `cn-v0.1.14` RPK SHA256 `199e6b9cbd3bf01a2f5cba7db4fb2d320e72bbafafef6e9acd4fdb82ccbe6673`
- [x] `cn-v0.1.14` 构建日志确认使用固定 OpenCine `2676a801`，Gradle `BUILD SUCCESSFUL`
- [x] `cn-v0.1.14` 已安装到 Xiaomi 14 并通过用户真机验收
- [x] APK 完整下载后的 SHA256 与 GitHub Release digest 一致

## M5 真机验收

- [x] APK 可安装（Xiaomi 14，debug 包 `com.opencapture.openpocketcine.debug`）
- [x] RPK 可安装（Mi Fitness Third App Support 显示安装成功）
- [x] Android App 已连接 HaoPocket4pro 并显示实时画面
- [x] `/ping`、`/status`、`/frame_small.jpg` 已通过 ADB 端口转发验证
- [x] `/frame_small.jpg` 返回 320×180 JPEG 且内容为相机画面
- [x] 旧 `com.haocode.pocketwrist` 已从手表卸载（Mi Fitness 显示 `uninstallApp success`）
- [x] 视频预览底部显示“已连接”，画面约每 2 秒刷新（用户真机确认）
- [x] 视频预览已确认连接并约 2 秒刷新
- [x] 手表保持预览 30 分钟不重启（用户真机确认）
- [x] 拍照命令可用，相机媒体库出现新 JPEG
- [x] 手表端拍视频、拍照功能正常（用户真机确认）
- [x] 录制开始/停止可用，相机媒体库出现 0:02 MP4
- [x] Photo/Video 模式切换可用（状态 photo=true/false 往返验证）
- [x] 操作模式按钮可用（用户真机确认功能正常）
- [x] 连续运行 30 分钟不重启（用户真机确认）
- [x] 中文主流程（OpenCine 主界面、配对和设置）
- [x] v0.1.9 真机确认“手表遥控”页存在，`/ping` 返回 `PONG`
- [x] v0.1.10 真机确认“手表遥控”位于“链路”后，设置内容全部中文
- [x] 链路页 `Link Health`、`Not connected`、`Processing`、`Feed Upscaler` 等遗漏已修复
- [x] 分享页直播卡片、服务说明、按钮和权限提示已汉化
- [x] 监看辅助页的灵敏度、颜色、档位和帮助正文已汉化
- [x] 控制页的云台摇杆左右选项及主要提示已汉化
- [x] 显示页的自动对焦框、纯净视图保留项和说明已汉化
- [x] 媒体页的条目计数、排序、网格/列表视图和缩略图说明已汉化
- [x] 设置页连续 5 张截图像素差分为 `0.000%`，未观察到界面闪烁
- [x] 相机真机连接成功，手表中继状态返回 `connected:true`
- [x] `/frame_small.jpg` 返回 320×180 JPEG
- [x] `cn-v0.1.14` 安装到手机并完成最终页面回归
- [x] 用户确认真机功能可用，手表端 0.4.9 无需继续修改
- [ ] 小白教程从零可完成

## M6 仓库交付整理

- [x] 最终代码和文档同步到 `main`
- [x] GitHub 默认分支设置为 `main`
- [x] 删除 `cn-integration` 等非 `main` 分支，仓库仅保留 `main`
- [x] 根目录 `README.md` 改为完整中文说明
- [x] README 包含手机、手表、相机、Relay、自检和常见故障的小白安装流程
- [x] `README.zh-CN.md` 更新为主 README 导航
- [x] 更新 Android、Watch、全套安装和排错文档
- [x] Release 首页指向最新测试版
- [x] 仓库描述、主页和 Topics 更新为中文项目信息
- [x] Actions 工作流名称和标签示例改为中文说明
- [x] 新增 `scripts/install-watch-rpk.sh` 一键手表安装入口
- [x] 自动获取最新 Release RPK，不依赖 GitHub API 配额
- [x] 自动校验 RPK SHA256 和 `manifest.json` 包名
- [x] ADB、手机锁屏、输入权限、Mi Fitness 安装检查
- [x] 自动启动 Mi Fitness Third App Support 调试页
- [x] 自动输入手表包名并尝试卸载旧 PocketWrist
- [x] 自动选择 RPK 并等待安装结果
- [x] README、Watch 安装文档和全套教程加入 AI 一键安装提示词
- [x] 一键安装器 Python 单元测试和 Shell 语法检查
- [ ] 一键安装器在 Xiaomi 14 + Watch S3 上完成最终端到端验收

## 已知限制

- [x] Watch S3 Vela Quick App 不支持 30fps 视频直传
- [x] 个人测试版不配置正式签名
- [x] Android 使用 debug APK
- [x] 手表使用 debug RPK
- [x] 手机 App 必须在前台时提供 Relay
- [x] 手机与手表必须在同一网络
