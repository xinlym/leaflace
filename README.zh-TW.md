# LeafLace 1.0.0

[简体中文](README.md) · [English](README.en.md) · **繁體中文** · [日本語](README.ja.md)

用單面掃描器分兩次掃描正反面後，LeafLace 會在本機將兩批掃描檔配對，依閱讀順序匯出成一個 ZIP 壓縮檔。

| 下載項目 | 檔案 |
| --- | --- |
| Windows x64 | [LeafLace-windows-x64.zip](https://github.com/xinlym/leaflace/releases/download/v1.0.0/LeafLace-windows-x64.zip) |
| macOS Apple Silicon | [LeafLace-macos-arm64.zip](https://github.com/xinlym/leaflace/releases/download/v1.0.0/LeafLace-macos-arm64.zip) |
| macOS Intel | [LeafLace-macos-x64.zip](https://github.com/xinlym/leaflace/releases/download/v1.0.0/LeafLace-macos-x64.zip) |
| Android 8.0 以上版本 | [LeafLace-android.apk](https://github.com/xinlym/leaflace/releases/download/v1.0.0/LeafLace-android.apk) |
| SHA-256 雜湊值 | [SHA256SUMS](https://github.com/xinlym/leaflace/releases/download/v1.0.0/SHA256SUMS) |

![LeafLace 電腦版啟動畫面，尚未選取正反面掃描檔](docs/screens/zh-TW/desktop.png)

<img src="docs/screens/zh-TW/android.png" width="260" alt="LeafLace Android 版啟動畫面，等待選取正面與反面影像">

## 下載後如何安裝

請先計算下載檔案的 SHA-256 雜湊值，再對照 `SHA256SUMS` 裡相同檔名的那一列。兩者不符時，請先不要安裝。電腦版請將 ZIP 完整解壓縮，保留原有的資料夾結構。

- **Windows x64** — 按兩下 `LeafLace.exe` 即可啟動。執行檔沒有數位簽章，Windows 可能會顯示安全性警告。
- **macOS** — 請依 Mac 的晶片選擇版本，開啟 `LeafLace.app`。應用程式僅採用臨時簽章，未經 Apple 公證，Gatekeeper 可能會阻擋執行。
- **Android 8.0 以上版本** — 安裝上方的正式版 APK。這個版本的目標 API 級別為 35。

## 依頁序整理掃描檔

1. 先掃描整疊紙的正面，存進同一個資料夾。整疊翻面後再掃描反面，另存到其他資料夾。即使反面是空白的，也請保留該張掃描檔，讓每個正面都能配到反面。
2. 按一下「選取正面」，一次選取所有正面影像。接著按「選取反面」，一次選取所有反面影像。在 Android 上，建議到裝置的「下載」資料夾，長按第一個檔案後再點選其餘檔案。
3. 在「頁序預覽」核對第一組和最後一組。兩批影像會各自依檔名排序，數字 2 會排在 10 前面。整疊翻面後，通常會先掃到最後一張紙，因此預設會勾選「反面倒序排列」。如果排序後的第一個反面已經對應第一個正面，請取消勾選。
4. 按「匯出 ZIP」，換個新檔名儲存。等畫面顯示「ZIP 已儲存。」後，再移動原始檔。

電腦版可按 Tab 鍵移動焦點，用空白鍵勾選或取消勾選，按 Enter 鍵執行目前焦點所在的按鈕功能。

選好兩批掃描檔後，預設會勾選「反面倒序排列」，第 2 頁是 `scan-10.png`。

<img src="docs/screens/zh-TW/step-1.png" width="760" alt="反面倒序排列時，proof-1.png 與 scan-10.png 配成一組">

如果反面原本就依頁序掃描，請取消勾選。第 2 頁會改成 `scan-1.png`，正面的順序維持不變。

<img src="docs/screens/zh-TW/step-2.png" width="760" alt="取消倒序後，proof-1.png 與 scan-1.png 配成一組">

### 以兩張雙面文件為例

勾選「反面倒序排列」後，第一個正面會配到最後一個反面。下表列出這四個掃描檔在 ZIP 裡的順序。

| 正面 | 反面 | 匯出後的檔名與順序 |
| --- | --- | --- |
| `front2.png` | `back10.jpeg` | `0001.png`、`0002.jpg` |
| `front10.png` | `back2.jpeg` | `0003.png`、`0004.jpg` |

取消勾選後，`front2.png` 就會配到 `back2.jpeg`。JPEG 影像匯出後的副檔名一律為 `.jpg`，原本使用 `.jpeg` 的檔案也一樣。

## 常見問題

**可以選哪些影像？一次能處理幾張？**

正反面各至少選一張，兩邊張數要一樣。檔案須為 JPEG 或 PNG，副檔名（`.jpg`、`.jpeg` 或 `.png`）須與內容相符。**正反面各限 500 張，每個檔案上限為 100 MiB，兩批合計不得超過 2 GiB**。請另為 ZIP 的檔案結構預留空間。相同路徑或文件識別碼的檔案只能選一次，即使分別選在正面和反面也會視為重複。

**為什麼檔名不同，卻顯示排序相同？**

同一批的 `Scan02.JPG` 和 `scan2.png` 會排在相同位置。請改用不同的編號，再重新選取整批檔案。排序時會略過副檔名，去掉主檔名前後的空格，轉成小寫並以 Unicode NFC 正規化。連續的 ASCII 數字會依數值比較，開頭補的零不影響順序。

主檔名不能留白。完整檔名最多 1,024 個 UTF-16 碼元，不可包含路徑分隔符號、控制字元、格式字元、行分隔符號或段落分隔符號。

**預覽時會檢查每一頁的內容嗎？**

預覽會列出檔名和頁碼，影像內容仍需自行確認。LeafLace 會檢查檔案標頭特徵、PNG 資料區塊與 CRC 檢查碼，以及 JPEG 標記結構，不會逐一解碼像素。程式不會偵測空白頁、旋轉影像、辨識文字或製作 PDF。

**無法儲存 ZIP 時該怎麼辦？**

請確認儲存空間足夠、資料夾允許寫入，再換個新檔名重試。如果讀不到原始檔，請重新選取。在 Android 上，請選擇能建立空白 `.zip` 檔並回報檔案大小的本機儲存位置。如果儲存服務不允許刪除，可能會留下不完整的檔案。

**如何變更顯示語言？**

「語言」預設為「自動」，會跟隨系統設定。判斷中文要顯示繁體或簡體時，會先看系統指定的文字體系，再看地區。若不支援該語言，則顯示英文。切換英文、簡體中文、繁體中文或日文時，會保留頁序預覽和目前的提示訊息。無論選擇自動或手動指定語言，重新啟動後都會沿用設定。

## 資料與隱私權

LeafLace 沒有網路連線功能。Android 版未宣告任何權限，只透過系統檔案選擇器取得暫時的存取權。系統可能會保留最近使用的檔案清單。LeafLace 只會儲存語言設定，關閉程式後可能需要重新選取掃描檔。

匯出時，程式會分段讀取並再次檢查影像，同時寫入 ZIP，原始檔不會變動。ZIP 內的檔名只包含連續頁碼和副檔名。**影像的每個位元組都會原樣保留，內嵌的中繼資料可能透露個人身分、拍攝地點或原始檔名。** 分享前請先檢查影像內容及中繼資料。

## 離線建置與測試

<details>
<summary>建置環境、範例掃描檔、電腦版測試及 macOS 封裝方式</summary>

請備妥 Bash、JDK 21、Go、支援中日韓文字的字型，以及已安裝平台 36 和建置工具 36.0.0 的 Android SDK。將 Java 和 Go 加入 `PATH`，並將 `ANDROID_HOME` 設為 SDK 所在目錄。在原始碼根目錄執行下列指令。

```sh
./build.sh
```

指令稿會測試核心引擎、在地化、測試樣本、無圖形介面的 Swing、重新啟動、Android 主機端功能及啟動器。Android 相關檢查涵蓋應用程式狀態與資訊清單，並以測試替身模擬偏好設定，未涵蓋實機或儲存服務的操作。

最後一行會顯示位於 `TMPDIR`（預設為 `/tmp`）下的輸出目錄。請將殼層變數 `out` 設為這個路徑。建置結果包含與 Java 8 相容的 JAR、三個啟動器，以及已對齊但**尚未簽署**的 APK。

第一行指令會啟動電腦版，第二行會在 `$out/samples` 下建立 `fronts` 和 `backs` 兩個資料夾。可直接在電腦版選取範例檔，也可以把兩個資料夾複製到 Android 模擬器的「下載」資料夾。勾選反面倒序後，匯出的 12 頁應該會從第一頁的 1 條橫線，逐頁增加到最後一頁的 12 條。

```sh
java -jar "$out/LeafLace.jar"
java -cp "$out/tests" leaflace.Fixtures "$out/samples"
```

若要單獨執行 Robot 測試，請準備支援圖形介面的 JDK、Xvfb 和 xauth，並使用獨立的圖形工作階段。測試會用到該工作階段的剪貼簿，實際操作電腦版介面並測試匯出功能，將 `desktop-empty.png` 和 `desktop.png` 存到 `$out/screenshots`。

```sh
xvfb-run -a -s '-screen 0 1280x900x24' ./test-xvfb.sh "$out"
```

若 `DISPLAY` 已指向專用的圖形工作階段，可執行 `RUN_ROBOT=1 ./build.sh`，在建置時一併執行 Robot 測試。

封裝應用程式、整合執行環境及簽署都需另外處理。製作 macOS 版本時，請將 `LeafLace.jar` 和 `runtime` 放在 `LeafLace.app/Contents/Resources`，啟動器放在 `Contents/MacOS`，`Info.plist` 放在 `Contents`。簽署前請執行下列指令。

```sh
macos/link-resources.sh LeafLace.app
```

</details>

## 授權條款與執行環境原始碼

此版本未另行列出 LeafLace 原始碼的授權條款。電腦版隨附 Eclipse Temurin，完整的 `legal` 目錄內含執行環境的授權條款與相關聲明。[下載 Eclipse Temurin 17.0.21.1+2 原始碼](https://github.com/adoptium/temurin17-binaries/releases/download/jdk-17.0.21.1%2B2/OpenJDK17U-jdk-sources_17.0.21.1_2.tar.gz)。

開發、測試與文件撰寫過程中使用了 AI 協助。

<p align="center"><img src="docs/support.png" width="480" alt="可自願透過微信支付或支付寶贊助"><br><a href="https://paypal.me/xinlym">透過 PayPal 自願贊助</a></p>
