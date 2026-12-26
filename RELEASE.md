# LeafLace v1.0.0

[Windows x64](https://github.com/xinlym/leaflace/releases/download/v1.0.0/LeafLace-windows-x64.zip) · [macOS Apple silicon](https://github.com/xinlym/leaflace/releases/download/v1.0.0/LeafLace-macos-arm64.zip) · [macOS Intel](https://github.com/xinlym/leaflace/releases/download/v1.0.0/LeafLace-macos-x64.zip) · [Android APK](https://github.com/xinlym/leaflace/releases/download/v1.0.0/LeafLace-android.apk) · [SHA256SUMS](https://github.com/xinlym/leaflace/releases/download/v1.0.0/SHA256SUMS)

## First release

LeafLace interleaves two passes through a single-sided scanner. Choose all fronts, then all backs. On Android use the local Downloads picker and long-press to select multiple files. Review the numbered filename pairs. Reversal starts on. Turn it off when the backs already run first to last. Export to a fresh ZIP name.

For example, fronts 2 and 10 paired with backs 10 and 2 become `0001.png` through `0004.png` for PNG input. JPEG entries use `.jpg`. ZIP entry names omit original names and paths. **Embedded metadata remains in the unchanged image bytes.** Check it before sharing.

- Up to 500 images per side, 100 MiB per image and 2 GiB total. Equal counts are required. Rename ties such as page2.png and Page02.jpg within a batch, then reselect. The app checks image structure without decoding pixels. Check the actual page content yourself.
- Keep sources available during export. If saving fails, check disk space, select an empty local destination with a new name and retry. Providers may leave an incomplete file. Processing is offline with no Android permissions.
- Auto follows system language with English fallback. English, Simplified Chinese, Traditional Chinese and Japanese can be selected at any time. Only the language choice is saved.

## Installation and verification

Compare your download with SHA256SUMS. Extract desktop ZIPs in full. Open LeafLace.exe on Windows x64 (unsigned) or LeafLace.app on the matching Mac (ad hoc signature, not notarized). Security prompts or blocking are possible. Install the release APK on Android 8.0 or later, target API 35.

Desktop bundles include the Temurin runtime and legal notices. [Eclipse Temurin 17.0.21.1+2 source / 源码](https://github.com/adoptium/temurin17-binaries/releases/download/jdk-17.0.21.1%2B2/OpenJDK17U-jdk-sources_17.0.21.1_2.tar.gz).

Source checks cover the shared engine, Swing in headless mode, language restarts, Android state and manifest, and launcher paths. Android host checks use a substitute for preferences. They do not exercise a device or storage provider. See the [build instructions](README.en.md#build-and-test-offline) for the separate Xvfb Robot test. AI assisted with implementation, testing and documentation.

## 中文发布说明

首次发布。用单面扫描仪分两次扫描后，分别多选正面和反面。Android 可在“下载”中长按多选。核对页码与文件名配对，默认反面倒序。若反面已经按从前到后的顺序排列，请关闭倒序。选择新文件名导出 ZIP。

例如，正面 2、10 配反面 10、2，四张 PNG 依次导出为 0001.png 至 0004.png。JPEG 的扩展名统一为 .jpg。ZIP 条目名不含原名和路径，图片字节原样保留，**分享前请注意内嵌元数据**。

- 两面数量必须相同，每面最多 500 张，单张最多 100 MiB，合计最多 2 GiB。同一批中若 page2.png 与 Page02.jpg 排序相同，请改名重选。应用检查文件结构，不逐像素解码，请自行核对图像内容。
- 导出结束前请勿移动原件。若失败，请确认空间充足，换用本地新文件名重试。存储提供方可能留下不完整文件。全程离线，Android 不声明权限。
- 自动跟随系统，不支持的语言回退到英语。可随时切换英语、简体中文、繁體中文和日语，仅保存语言选择。
- 下载后核对页首 SHA256SUMS。完整解压桌面包，Windows x64 打开 LeafLace.exe，未签名。macOS 按芯片选择，打开 LeafLace.app，仅有本地临时签名，未经 Apple 公证。系统可能拦截。桌面包包含 Temurin 17.0.21.1+2 及 legal 声明，源码见上方链接。Android 8.0 及以上可安装发布版 APK，目标 API 35。
- 源码测试涵盖共享引擎、无界面 Swing、语言重启、Android 状态与清单及启动器路径。Android 偏好设置用替身测试，未在设备上验证文件选择器与存储提供方。独立 Xvfb 测试见 README。AI 协助开发、测试与文档编写。
