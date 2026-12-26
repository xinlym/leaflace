# LeafLace 1.0.0

[简体中文](README.md) · **English** · [繁體中文](README.zh-TW.md) · [日本語](README.ja.md)

LeafLace pairs front and back images from two passes through a single-sided scanner and saves them offline in one ZIP, in reading order.

| Download | File |
| --- | --- |
| Windows x64 | [LeafLace-windows-x64.zip](https://github.com/xinlym/leaflace/releases/download/v1.0.0/LeafLace-windows-x64.zip) |
| macOS Apple Silicon | [LeafLace-macos-arm64.zip](https://github.com/xinlym/leaflace/releases/download/v1.0.0/LeafLace-macos-arm64.zip) |
| macOS Intel | [LeafLace-macos-x64.zip](https://github.com/xinlym/leaflace/releases/download/v1.0.0/LeafLace-macos-x64.zip) |
| Android 8.0 or later | [LeafLace-android.apk](https://github.com/xinlym/leaflace/releases/download/v1.0.0/LeafLace-android.apk) |
| SHA-256 checksums | [SHA256SUMS](https://github.com/xinlym/leaflace/releases/download/v1.0.0/SHA256SUMS) |

![LeafLace desktop preview showing page numbers and scan filenames](docs/desktop.png)

<img src="docs/android.png" width="260" alt="LeafLace page order and ZIP export controls on Android">

## Install LeafLace

Compare the SHA-256 hash of your download with the line for that filename in `SHA256SUMS`. If they differ, stop before installing. On desktop, extract the entire ZIP and keep the files together.

- **Windows x64** — Open `LeafLace.exe`. Windows may warn you because the executable is unsigned.
- **macOS** — Choose the download for your Mac’s processor and open `LeafLace.app`. The app has an ad hoc signature and has not been notarized by Apple. Gatekeeper may block it.
- **Android 8.0 or later** — Install the release APK. It targets API 35.

## Pair your scans

1. Scan all the fronts into one folder. Flip the stack and scan all the backs into another. Keep blank backs so each front has a partner.
2. Select **Choose fronts** and select the whole first batch at once. Repeat with **Choose backs**. On Android, use local files in Downloads. Touch and hold the first file to start a multiple selection.
3. Check the first and last pairs in **Page order**. Each batch sorts by filename, with 2 before 10. **Reverse order of backs** is on by default because flipping the stack often puts the last sheet first. Turn it off if the first back in sorted order belongs to the first front.
4. Select **Export ZIP** and save under a new name. Leave the originals in place until you see **ZIP saved.**

On desktop, press Tab to move focus, Space to toggle the checkbox and Enter to activate a focused button.

With both batches selected, the default reverse order puts `scan-10.png` on page 2. (Simplified Chinese interface)

<img src="docs/step-1.png" width="760" alt="Simplified Chinese interface with reversal on, pairing proof-1.png with scan-10.png">

If you scanned the backs in reading order, clear the checkbox. Page 2 changes to `scan-1.png` and the fronts stay in place. (Simplified Chinese interface)

<img src="docs/step-2.png" width="760" alt="Simplified Chinese interface with reversal off, pairing proof-1.png with scan-1.png">

### Example with two sheets

With reversal on, the first front pairs with the last back. These four scans produce the following ZIP entries in order.

| Front | Back | Pages in the ZIP |
| --- | --- | --- |
| `front2.png` | `back10.jpeg` | `0001.png`, `0002.jpg` |
| `front10.png` | `back2.jpeg` | `0003.png`, `0004.jpg` |

With reversal off, `front2.png` pairs with `back2.jpeg` instead. JPEG entries use `.jpg` even when the original extension is `.jpeg`.

## Frequently asked questions

**Which scans can I use?**

Choose equal, nonempty batches of JPEG or PNG files with matching extensions (`.jpg`, `.jpeg` or `.png`). The limits are **500 images per side, 100 MiB per file and 2 GiB total**. Leave extra space for ZIP overhead. LeafLace rejects duplicate paths or document IDs, even across batches.

**Why do two different filenames have the same sort order?**

Within one batch, `Scan02.JPG` and `scan2.png` tie. Give them distinct numbers and select the batch again. LeafLace drops the extension, trims the stem, converts it to lowercase and normalizes it to Unicode NFC. It compares runs of ASCII digits numerically, ignoring leading zeros. The stem must be nonempty. The full filename is limited to 1,024 UTF-16 code units and cannot contain path separators, control or formatting characters, or line or paragraph separators.

**Does the preview check the page contents?**

Check the images yourself. The preview lists filenames and page numbers. LeafLace checks file signatures, PNG chunks and CRCs, and JPEG marker structure without decoding every pixel. It does not detect blank pages, rotate images, perform OCR or create PDFs.

**What if the ZIP fails to save?**

Check free space and write access, then retry with a new filename. Reselect any scans that can no longer be read. On Android, choose a local storage provider that can create an empty `.zip` file and report its size. If the provider refuses cleanup, an incomplete file may remain.

**How do I change the language?**

**Language** defaults to **Auto**. For Chinese, the system script takes priority over the region. Unsupported languages fall back to English. Switching between English, Simplified Chinese, Traditional Chinese and Japanese keeps the preview and current message. Both automatic and manual settings persist across restarts.

## Data and privacy

LeafLace has no networking code. Android declares no permissions and uses temporary access from the system file picker. The picker may keep a list of recent files. LeafLace saves only the language setting, so you may need to select your scans again after closing the app.

During export, LeafLace rereads and checks the scans as it streams them into the ZIP. It leaves the originals untouched and uses only page numbers and extensions for entry names. **The image bytes are unchanged, including embedded metadata that may reveal identities, locations or original filenames.** Review the images and their metadata before sharing.

## Build and test offline

<details>
<summary>Build requirements, sample scans, desktop tests and macOS packaging</summary>

Use Bash, JDK 21, Go, fonts covering Chinese, Japanese and Korean, and the Android SDK with platform 36 and build tools 36.0.0. Put Java and Go on `PATH` and set `ANDROID_HOME` to the SDK directory. Run this command from the repository root.

```sh
./build.sh
```

The script runs engine, localization, fixture, headless Swing, restart, Android host and launcher tests. Android checks cover state and the manifest, using a stand-in for preferences. They do not exercise a device or its storage provider.

The final line prints the output directory under `TMPDIR` (default `/tmp`). Set the shell variable `out` to that path. The directory contains a Java 8-compatible JAR, three launchers and an aligned **unsigned** APK.

Run the desktop app with the first command below. The second creates `fronts` and `backs` under `$out/samples`. Try them on desktop or copy both folders into an Android emulator’s Downloads. With reversal on, the 12 pages should show one through twelve horizontal lines in order.

```sh
java -jar "$out/LeafLace.jar"
java -cp "$out/tests" leaflace.Fixtures "$out/samples"
```

For the separate Robot test, use a graphical JDK, Xvfb and xauth in an isolated session. The test uses that display’s clipboard, operates the desktop controls, tests export and saves `desktop-empty.png` and `desktop.png` in `$out/screenshots`.

```sh
xvfb-run -a -s '-screen 0 1280x900x24' ./test-xvfb.sh "$out"
```

With a private `DISPLAY` already set, run `RUN_ROBOT=1 ./build.sh` to include the Robot test in the build.

Packaging, bundling the runtime and signing are separate steps. For macOS, put `LeafLace.jar` and `runtime` in `LeafLace.app/Contents/Resources`, the launcher in `Contents/MacOS` and `Info.plist` in `Contents`. Before signing, run the following command.

```sh
macos/link-resources.sh LeafLace.app
```

</details>

## Licensing and runtime source

This release does not specify a separate license for the LeafLace source code. Desktop packages include Eclipse Temurin and its full `legal` directory with runtime licenses and notices. [Download the Eclipse Temurin 17.0.21.1+2 source](https://github.com/adoptium/temurin17-binaries/releases/download/jdk-17.0.21.1%2B2/OpenJDK17U-jdk-sources_17.0.21.1_2.tar.gz).

AI assisted with development, testing and documentation.

<p align="center"><img src="docs/support.png" width="480" alt="Optional donations via WeChat Pay or Alipay"><br><a href="https://paypal.me/xinlym">Make a voluntary donation via PayPal</a></p>
