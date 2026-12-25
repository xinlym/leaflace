# LeafLace 1.0.0

[Windows x64](https://github.com/xinlym/leaflace/releases/download/v1.0.0/LeafLace-windows-x64.zip) · [macOS Apple silicon](https://github.com/xinlym/leaflace/releases/download/v1.0.0/LeafLace-macos-arm64.zip) · [macOS Intel](https://github.com/xinlym/leaflace/releases/download/v1.0.0/LeafLace-macos-x64.zip) · [Android APK](https://github.com/xinlym/leaflace/releases/download/v1.0.0/LeafLace-android.apk) · [SHA256SUMS](https://github.com/xinlym/leaflace/releases/download/v1.0.0/SHA256SUMS)

Scan one side of a stack, flip it, then scan the other side. LeafLace pairs the two batches offline and saves the pages in reading order in one ZIP. You can check each filename and page number before saving.

![LeafLace desktop page order](docs/desktop.png)

## Pair your scans

1. Keep the two passes in separate folders. Select **Choose fronts** and select all front images together. Repeat with **Choose backs**. On Android, use local files in Downloads. Touch and hold the first file to start selecting several.
2. Check **Page order**. Each side sorts by filename with numbers in numeric order. **Reverse order of backs** starts on because turning the stack over often puts the last sheet first. Turn it off if the first back already belongs to the first front.
3. Check the first and last pairs. Select **Export ZIP**, pick a new name and wait for **ZIP saved**. Leave the source files in place until export finishes. On desktop, Tab moves focus, Space toggles the checkbox and Enter activates a focused button.

For example, with reversal on, these four files produce two pairs.

| Front | Back | ZIP entries in order |
| --- | --- | --- |
| front2.png | back10.jpeg | `0001.png`, `0002.jpg` |
| front10.png | back2.jpeg | `0003.png`, `0004.jpg` |

<img src="docs/android.png" width="320" alt="LeafLace on Android">

## Limits and privacy

- Select equal, nonempty batches of JPEG or PNG images, up to **500 per side, 100 MiB per file and 2 GiB of input total**. Allow extra free space for ZIP overhead. The app checks extensions, signatures, PNG chunks and CRCs, and JPEG marker structure. It does not decode every pixel, detect blank sides, rotate images, run OCR or create PDFs.
- Within a batch, names such as `Scan02.JPG` and `scan2.png` tie. Give them distinct numbers and choose again. Sorting compares trimmed stems in lowercase, normalizes Unicode to NFC and compares ASCII digit runs without leading zeros. Names must be at most 1,024 UTF-16 units and free of path separators, control and formatting characters. A file selected twice by the same path or document ID is rejected.
- Images are checked again while streaming the ZIP. Originals stay untouched. Only sequential names appear in the ZIP directory. **All image bytes survive, including embedded metadata** that may identify people, locations or original files. Review images before sharing. If saving fails, check free space and access, then retry with a fresh name. A document provider may leave a partial file if it refuses cleanup.
- LeafLace has no network code. Android declares no permissions and uses temporary access granted through the system picker. Choose a local provider that can create a new, empty ZIP and report its size. System pickers may keep recent items. Only the language setting is saved by LeafLace. Closing the app can discard your selection.
- **Language** defaults to **Auto**. Chinese script takes priority over region. Unsupported languages use English. Switching among English, 简体中文, 繁體中文 and 日本語 keeps the preview and any message. Auto and manual choices persist across restarts.

## Install a release

Check the file against **SHA256SUMS**. Extract the entire desktop ZIP and keep its files together. Desktop distributions include Eclipse Temurin and its full `legal` directory.

- **Windows x64** — Open `LeafLace.exe`. The executable is unsigned and Windows may warn you.
- **macOS** — Choose Apple silicon or Intel and open `LeafLace.app`. The app uses an ad hoc signature and is not notarized. Gatekeeper may block it.
- **Android 8.0 or later** — Install the release APK. The app targets API 35.

[Eclipse Temurin 17.0.21.1+2 source / 源码](https://github.com/adoptium/temurin17-binaries/releases/download/jdk-17.0.21.1%2B2/OpenJDK17U-jdk-sources_17.0.21.1_2.tar.gz). AI assisted with development, testing and documentation.

## Build and test offline

Use Bash, JDK 21, Go, fonts including CJK, and the Android SDK with platform 36 and build tools 36.0.0. Put Java and Go on PATH and set ANDROID_HOME. Run `./build.sh` and set `out` to the directory printed on its final line. The build runs engine, localization, fixture, headless Swing, restart, Android host and launcher tests. It produces a Java 8-compatible JAR, three launchers and an aligned **unsigned** APK under TMPDIR. Packaging, runtime bundling and signing are separate. For macOS, stage the JAR and runtime in `Contents/Resources`, the launcher in `Contents/MacOS` and the plist in `Contents`. Run `macos/link-resources.sh LeafLace.app` before signing.

```sh
java -jar "$out/LeafLace.jar"
java -cp "$out/tests" leaflace.Fixtures "$out/samples"
xvfb-run -a -s '-screen 0 1280x900x24' ./test-xvfb.sh "$out"
```

The fixture command creates `fronts` and `backs` for either picker. Copy both folders into an Android emulator’s Downloads to try them there. For the Robot test, use a graphical JDK, Xvfb and xauth in an isolated session. It uses that display’s clipboard, operates the actual desktop controls and saves `desktop-empty.png` and `desktop.png` under `screenshots`. With a private DISPLAY already set, `RUN_ROBOT=1 ./build.sh` includes it in the build.

## 中文

LeafLace 将单面扫描仪分两次扫出的正反面图片离线配对，按阅读顺序导出一个 ZIP。下载链接和校验文件见页首。

1. 将两批图片分开放好。点**选择正面**，一次选中所有正面，再点**选择反面**选中所有反面。Android 可在“下载”中长按第一个文件后多选。
2. 核对**页序预览**。文件名中的数字按数值排序，2 在 10 前面。翻转整叠纸后通常先扫到最后一张，所以默认开启**反面倒序排列**。若第一张反面已对应第一张正面，请关闭倒序。
3. 例如上表中，正面 front2.png 配反面 back10.jpeg，依次导出为 0001.png、0002.jpg。核对首尾后，点**导出 ZIP**，用新文件名保存。出现“ZIP 已保存”前请勿移动原图。桌面端可用 Tab 切换焦点、空格切换倒序、回车操作按钮。

**限制与隐私**

- 只接受扩展名与内容相符的 JPEG、PNG。两面数量相同且均不能为空，每面最多 500 张，每张最多 100 MiB，总计不超过 2 GiB。请为 ZIP 结构预留额外空间。程序检查文件结构、PNG 校验码和 JPEG 标记，不逐像素解码，也不自动识别空白页、旋转、识别文字或生成 PDF。
- 同一批内忽略扩展名、主文件名首尾空格、大小写和数字前导零，采用 Unicode NFC 规范化。若 Scan02.JPG 与 scan2.png 排序相同，请改名后重选。文件名最长 1,024 个 UTF-16 单元，不能包含路径分隔符、控制符或格式字符。请勿重复选择同一文件。
- 导出时重新检查并分块读取，不改动原件。ZIP 目录只含连续页码和扩展名。**图片字节完整保留，内嵌元数据可能包含位置、身份或原文件名**，分享前请检查。保存失败时可检查剩余空间，另选新名称重试。若文件提供方拒绝清理，可能留下不完整的文件。
- 应用不联网，Android 不声明权限，仅临时访问系统选择器授权的文件。请选择能新建空 ZIP 并报告文件大小的本地存储位置。系统选择器可能保留最近记录。应用只保存语言选项，退出后可能需要重新选图。
- **语言**默认自动跟随系统，中文优先参考文字体系，其次参考地区。未支持的语言回退到英文。手动切换英文、简体中文、繁體中文或日语会保留预览和提示，自动及手动选择均会在重启后生效。

**安装与构建**

核对 SHA256SUMS 后完整解压桌面包，保留随附的 Temurin 17.0.21.1+2 运行时和 legal 目录，源码链接见上方。Windows x64 双击 LeafLace.exe，未签名可能触发警告。macOS 按芯片选择版本，打开 LeafLace.app。应用仅做本地临时签名，未经 Apple 公证，系统可能拦截。Android 8.0 及以上可安装发布版 APK，目标 API 为 35。

离线构建需要 Bash、JDK 21、Go、中日韩字体、Android SDK 36 和构建工具 36.0.0。配置 PATH 与 ANDROID_HOME 后运行 `./build.sh`，最后一行是临时输出目录。上方命令可启动桌面程序、生成两端通用样本，在隔离的 Xvfb 中运行实际控件与导出测试并截图。构建产物中的 APK 未签名，运行时打包和签名需另行完成。AI 协助了开发、测试和文档编写。

<p align="center"><img src="docs/support.png" width="480" alt="微信或支付宝自愿打赏"><br><a href="https://paypal.me/xinlym">Support via PayPal · 自愿打赏</a></p>
