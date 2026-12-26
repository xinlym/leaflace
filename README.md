# LeafLace 1.0.0

**简体中文** · [English](README.en.md) · [繁體中文](README.zh-TW.md) · [日本語](README.ja.md)

用单面扫描仪分两次扫完正反面后，LeafLace 会在本地将两批图片配对，按阅读顺序导出为一个 ZIP 压缩包。

| 下载 | 文件 |
| --- | --- |
| Windows x64 | [LeafLace-windows-x64.zip](https://github.com/xinlym/leaflace/releases/download/v1.0.0/LeafLace-windows-x64.zip) |
| macOS Apple Silicon | [LeafLace-macos-arm64.zip](https://github.com/xinlym/leaflace/releases/download/v1.0.0/LeafLace-macos-arm64.zip) |
| macOS Intel | [LeafLace-macos-x64.zip](https://github.com/xinlym/leaflace/releases/download/v1.0.0/LeafLace-macos-x64.zip) |
| Android 8.0 及以上 | [LeafLace-android.apk](https://github.com/xinlym/leaflace/releases/download/v1.0.0/LeafLace-android.apk) |
| SHA-256 校验值 | [SHA256SUMS](https://github.com/xinlym/leaflace/releases/download/v1.0.0/SHA256SUMS) |

![LeafLace 桌面版启动界面，尚未选择正反面扫描件](docs/screens/zh-CN/desktop.png)

<img src="docs/screens/zh-CN/android.png" width="260" alt="LeafLace 安卓版启动界面，等待选择正面和反面图片">

## 安装与校验

计算下载文件的 SHA-256 值，与 `SHA256SUMS` 中同名文件的记录核对。如果不一致，请暂停安装。使用桌面版时，请完整解压 ZIP，保持解压后的目录结构。

- **Windows x64** — 双击 `LeafLace.exe`。可执行文件未签名，Windows 可能会显示安全警告。
- **macOS** — 根据 Mac 的芯片选择版本，打开 `LeafLace.app`。应用仅做了本地临时签名，未经 Apple 公证，可能被 Gatekeeper 拦截。
- **Android 8.0 及以上** — 安装发布版 APK，目标 API 级别为 35。

## 将正反面按页配对

1. 先把所有正面扫到一个文件夹，再翻转整叠纸，把反面扫到另一个文件夹。空白反面也要保留，确保每张正面都有对应的反面。
2. 点击**选择正面**，一次选中所有正面图片，再点击**选择反面**，选中全部反面图片。Android 上建议使用本机“下载”文件夹，长按第一个文件即可开始多选。
3. 在**页序预览**中核对第一对和最后一对。两批图片各自按文件名排序，数字 2 排在 10 前面。翻转整叠纸后通常会先扫到最后一张，因此默认勾选**反面倒序排列**。如果排序后的第一张反面已经对应第一张正面，请取消勾选。
4. 点击**导出 ZIP**，用新文件名保存。看到“ZIP 已保存。”之前，请勿移动原图。

桌面版可用 Tab 切换焦点，按空格键勾选或取消倒序，按回车键操作当前选中的按钮。

选好两批图片后，默认勾选“反面倒序排列”，第 2 页是 `scan-10.png`。

<img src="docs/screens/zh-CN/step-1.png" width="760" alt="反面倒序时，proof-1.png 与 scan-10.png 配对">

如果反面已经按阅读顺序扫描，请取消勾选。第 2 页变为 `scan-1.png`，正面顺序不变。

<img src="docs/screens/zh-CN/step-2.png" width="760" alt="取消倒序后，proof-1.png 与 scan-1.png 配对">

### 用两张纸试一次

开启反面倒序时，第一张正面会和最后一张反面配对。下面四个文件导出后，解压即可按页码查看。

| 正面 | 反面 | ZIP 中的文件顺序 |
| --- | --- | --- |
| `front2.png` | `back10.jpeg` | `0001.png`、`0002.jpg` |
| `front10.png` | `back2.jpeg` | `0003.png`、`0004.jpg` |

关闭倒序后，`front2.png` 会与 `back2.jpeg` 配对。原扩展名为 `.jpeg` 的图片在 ZIP 中也统一使用 `.jpg`。

## 常见问题

**支持哪些图片？数量和大小有什么限制？**

正反面都至少选一张，且数量相同。只接受扩展名与内容相符的 JPEG 或 PNG 图片（`.jpg`、`.jpeg`、`.png`）。**每面最多 500 张，单个文件最多 100 MiB，两批合计最多 2 GiB**。请为 ZIP 结构预留额外空间。同一路径或文档 ID 只能选一次，分到正反面两批也算重复。

**文件名不同，为什么还提示排序相同？**

同一批里的 `Scan02.JPG` 和 `scan2.png` 排序相同。请改成不同编号，再重新选择这一批。排序时会去掉扩展名和主文件名两端的空格，转成小写并按 Unicode NFC 规范化。连续的 ASCII 数字按数值比较，忽略前导零。

主文件名不能为空。完整文件名最多 1,024 个 UTF-16 代码单元，不能包含路径分隔符、控制字符、格式字符、行分隔符或段落分隔符。

**预览能检查漏扫或空白页吗？**

预览会列出文件名和页码，实际内容需要自行核对。LeafLace 检查文件签名、PNG 数据块及其 CRC 校验值和 JPEG 标记结构，不逐像素解码。它不会自动检测空白页、旋转图片、识别文字或生成 PDF。

**ZIP 保存失败怎么办？**

检查剩余空间和写入权限，换个新文件名重试。若原图已无法读取，请重新选图。Android 上请选择能新建空 `.zip` 文件并报告文件大小的本地存储位置。如果存储提供方拒绝删除，可能会留下不完整的文件。

**如何切换语言？**

**语言**默认为**自动**，跟随系统设置。判断中文简繁时优先参考文字体系，其次参考地区。不支持的语言会回退到英语。切换英语、简体中文、繁体中文或日语时，预览和当前提示会保留。自动和手动设置在重启后都有效。

## 数据与隐私

LeafLace 不含联网代码。Android 版不声明任何权限，只通过系统文件选择器获得临时访问授权。系统选择器可能保留最近使用记录。应用只保存语言设置，关闭后可能需要重新选图。

导出时，应用分块读取原图并再次检查，原文件保持不变。ZIP 目录中只显示连续页码和扩展名。**图片的所有字节都会保留，内嵌元数据可能包含身份信息、地理位置或原文件名。** 分享前请检查图片内容和元数据。

## 离线构建与测试

<details>
<summary>构建环境、示例图片、桌面测试及 macOS 打包步骤</summary>

准备 Bash、JDK 21、Go、中日韩字体，以及装有平台 36 和构建工具 36.0.0 的 Android SDK。将 Java 和 Go 加入 `PATH`，把 `ANDROID_HOME` 设为 SDK 目录。在仓库根目录运行以下命令。

```sh
./build.sh
```

脚本会运行核心引擎、本地化、测试样本、无界面 Swing、重启、Android 主机端和启动器测试。Android 检查涵盖应用状态和清单，使用测试替身模拟偏好设置，不涉及真机或存储提供方。

最后一行会打印 `TMPDIR`（默认 `/tmp`）下的输出目录。将 shell 变量 `out` 设为该路径。目录中包含兼容 Java 8 的 JAR、三个启动器，以及已对齐但**未签名**的 APK。

第一条命令启动桌面程序，第二条在 `$out/samples` 下生成 `fronts` 和 `backs` 两个文件夹。可以直接在桌面版选取样本，也可以将两个文件夹复制到 Android 模拟器的“下载”目录。开启反面倒序后，导出的 12 页应依次显示 1 到 12 条横线。

```sh
java -jar "$out/LeafLace.jar"
java -cp "$out/tests" leaflace.Fixtures "$out/samples"
```

单独运行 Robot 测试需要支持图形界面的 JDK、Xvfb 和 xauth。请使用隔离的图形会话。测试会使用该会话的剪贴板，操作桌面控件并验证导出，在 `$out/screenshots` 下保存 `desktop-empty.png` 和 `desktop.png`。

```sh
xvfb-run -a -s '-screen 0 1280x900x24' ./test-xvfb.sh "$out"
```

如果已将 `DISPLAY` 指向专用图形会话，可运行 `RUN_ROBOT=1 ./build.sh`，在构建时一并执行 Robot 测试。

打包、集成运行时和签名需另行完成。制作 macOS 应用时，将 `LeafLace.jar` 和 `runtime` 放入 `LeafLace.app/Contents/Resources`，启动器放入 `Contents/MacOS`，`Info.plist` 放入 `Contents`。签名前运行以下命令。

```sh
macos/link-resources.sh LeafLace.app
```

</details>

## 许可证与运行时源码

此版本未单独注明 LeafLace 源码的许可证。桌面包随附 Eclipse Temurin，完整的 `legal` 目录中包含运行时的许可证和相关声明。[下载 Eclipse Temurin 17.0.21.1+2 源码](https://github.com/adoptium/temurin17-binaries/releases/download/jdk-17.0.21.1%2B2/OpenJDK17U-jdk-sources_17.0.21.1_2.tar.gz)。

AI 协助了开发、测试和文档编写。

<p align="center"><img src="docs/support.png" width="480" alt="通过微信支付或支付宝自愿打赏"><br><a href="https://paypal.me/xinlym">通过 PayPal 自愿打赏</a></p>
