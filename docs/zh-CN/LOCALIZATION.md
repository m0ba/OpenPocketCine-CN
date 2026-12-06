# 汉化说明

## 已完成

- Android App 名称和启动标识中文资源；
- 手表端主要界面中文；
- 手机端手表遥控面板中文；
- 中文安装、排错、实施方案和全套教程；
- OpenCine-CN 主界面汉化：
  - 我的相机；
  - 已配对、附近、最近使用、连接、重新连接；
  - 配对新相机、重命名、删除相机；
  - 配对流程主要状态；
  - 操作设置标题和主要分区；
  - 链路状态、当前传输、阶段、相机 Wi-Fi、已保存相机；
  - 连接/扫描/配对/Wi-Fi/数据链路状态。

## OpenCine fork

固定版本：

```text
https://github.com/m0ba/OpenCine
commit 13dc7d3d3a243ad3bb32c988cde719cef14b37d1
```

对应本仓库 `opencine-pins.txt`。CI 通过 `scripts/checkout-opencine.sh` 获取这个固定提交。

## 保留英文的技术缩写

ISO、WB、AF-C、REC、LUT、H.265、4K、60p、Wi-Fi、BLE、HDMI、USB-C 等继续保留，避免技术含义失真。

## 当前未完成

- OpenCine 深层辅助工具和帮助正文仍以英文为主；
- 错误提示、权限提示和录制确认尚未全量汉化；
- 中文截图和安装图尚未生成。

这些项目不能标记为“全量汉化”；主流程已经中文显示。
