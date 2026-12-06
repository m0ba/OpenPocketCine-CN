# 汉化说明

## 已完成

- Android App 名称和启动标识中文资源；
- 手表端主要界面中文；
- “手表遥控”已并入手机端“操作设置”，位于“链路”分页之后；
- 中文安装、排错、实施方案和全套教程；
- OpenCine-CN 主界面汉化：
  - 我的相机；
  - 已配对、附近、最近使用、连接、重新连接；
  - 配对新相机、重命名、删除相机；
  - 配对流程主要状态；
  - 操作设置标题和全部分页；
  - 链路状态、当前传输、阶段、相机 Wi-Fi、已保存相机；
  - 连接/扫描/配对/Wi-Fi/数据链路状态；
  - 链路、分享、监看辅助、控制、显示、存储、系统七个原有分页；
  - 假色、斑马纹、波形、RGB 波形、直方图、矢量示波器、信号灯、LUT、ND 等监看工具及帮助正文；
  - 拍摄设置、媒体列表、回放信息、筛选、传输进度和错误提示主要文案；
  - 相机连接、添加连接、Wi-Fi/热点配网、权限提示和配对说明主要文案。

## OpenCine fork

固定版本：

```text
https://github.com/m0ba/OpenCine
commit 592a9c058d047d471fd1bb69b394b97d2615f83c
```

对应本仓库 `opencine-pins.txt`。CI 通过 `scripts/checkout-opencine.sh` 获取这个固定提交。

## 保留英文的技术缩写

ISO、WB、AF-S、AF-C、REC、LUT、H.264、H.265、HEVC、Rec.709、D-Log、D-Log2、IRE、ND、GPU、SDK、Wi-Fi、BLE、HDMI、USB-C 等继续保留，避免技术含义失真。

## 构建验证

`cn-v0.1.13` 的 Android APK、Watch RPK 和 Release 打包已在 GitHub Actions 全部通过。

```text
run: 47660547076
APK SHA256: 20756d05fa23aa95f543be9fec87288b9eca17c4a7bfd02ee9694d22f3c214f4
RPK SHA256: 206c8b48c8ed998439ba7eb3a879bcb3883fd42544dc45ef26391e1972d129fd
```

## 当前未完成

- 少量低频辅助页面和无障碍描述仍待继续审计；
- 个别第三方或协议名称按惯例保留英文；
- 中文截图和安装图尚未生成；
- `cn-v0.1.13` 尚未完成安装后的最终真机回归。

真机回归前不能把上述项目标记为全部完成。
