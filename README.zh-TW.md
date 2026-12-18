<div align="center">

<img src="screenshots/icon.svg" width="112" height="112" alt="MoonPair 圖示"/>

# MoonPair

**專為水月雨（Moondrop）藍牙音訊與 USB-C 解碼耳擴 / DSP 打造的開源 Android 伴侶應用程式。**

[![Android](https://img.shields.io/badge/Android-8.0%2B_(API_26)-3DDC84?style=flat-square&logo=android&logoColor=white&labelColor=333333)](https://android.com) [![UI](https://img.shields.io/badge/UI-Jetpack_Compose_%7C_4_套主題-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white&labelColor=333333)](#核心亮點) [![License](https://img.shields.io/badge/License-GPL--3.0-blue?style=flat-square&labelColor=333333)](LICENSE)

[English](README.md) · [简体中文](README.zh-CN.md) · **繁體中文**

</div>

---

> **友情提醒（非官方應用）：** MoonPair 是社群獨立開發的開源專案，與水月雨（成都水月雨科技有限公司）沒有關聯或官方背書，所有產品名稱與商標均歸各自擁有者所有。  
> **硬體與韌體安全：** 韌體檢查嚴格維持**唯讀模式**，絕不會刷寫或修改韌體。所有等化器（PEQ）與 USB DSP 寫入都限制在安全範圍內（`±12 dB`、`20 Hz – 20 kHz`、Q 值 `0.20 – 12.00`）並具備防破音保護；寫入快閃記憶體或恢復原廠設定前仍請依自身需求決定。

---

## 應用程式截圖

### 四大主題

| Material 表現力 | HyperOS | 聲學工作室 | Monolith |
| :---: | :---: | :---: | :---: |
| <img src="screenshots/zh-TW/theme_expressive.png" alt="Material 表現力" width="200"/> | <img src="screenshots/zh-TW/theme_hyperos.png" alt="HyperOS" width="200"/> | <img src="screenshots/zh-TW/theme_studio.png" alt="聲學工作室" width="200"/> | <img src="screenshots/zh-TW/theme_monolith.png" alt="Monolith" width="200"/> |

### 核心功能與系統整合

| 聲學工作室 (PEQ) | 自動連線彈窗 | USB-C 解碼耳擴 (Echo-A) |
| :---: | :---: | :---: |
| <img src="screenshots/zh-TW/sound_studio.png" alt="聲學工作室" width="240"/> | <img src="screenshots/zh-TW/popup.png" alt="連線彈窗" width="240"/> | <img src="screenshots/zh-TW/usb_echo_a.png" alt="USB-C 解碼耳擴 Echo-A" width="240"/> |

| 設定與外觀 | 通知欄快捷控制 | 快速設定圖塊 |
| :---: | :---: | :---: |
| <img src="screenshots/zh-TW/settings.png" alt="設定與外觀" width="240"/> | <img src="screenshots/zh-TW/notification.png" alt="通知欄快捷控制" width="240"/> | <img src="screenshots/zh-TW/quick_settings.png" alt="快速設定圖塊" width="240"/> |

---

## 下載與初次設定

<p><a href="https://rookieenough.github.io/Orion-Data/app/?id=moonpair"><img src="https://raw.githubusercontent.com/RookieEnough/Orion-Store/main/assets/orion-badge.png" height="44" alt="Get it on Orion Store" /></a></p>

1. 從 [GitHub Releases](https://github.com/Reiux/MoonPair/releases) 或 **Orion Store** 下載最新 APK，也能用 **[Obtainium](https://obtainium.imranr.dev/)** 新增 `https://github.com/Reiux/MoonPair` 自動追蹤更新（應用內**關於**頁也能隨時確認新版本）。
2. 開啟 **MoonPair**，跟著**歡迎導覽**順手開啟權限（藍牙耳機需要藍牙權限，通知、懸浮視窗、不受限制電池與使用存取權限都依需求選用）。
3. 在系統藍牙配好耳機，或直接插上 USB-C 解碼耳擴 / DSP 耳機，就能立刻開聽。

---

## 核心亮點

MoonPair 兼顧日常順手與精細調音：平時看電量、切換降噪夠輕巧，想玩參數 EQ 時工具也都齊全。

- **連線彈窗與靠近配對：** 連上藍牙耳機或插上 USB-C 解碼耳擴時自動滑出彈窗（支援鎖定螢幕與橫向隱藏）；未配對的水月雨耳機在手機旁進入配對模式時（Android 12+），點一下提示卡片就能連線。
- **完整藍牙控制：** 左 / 右 / 充電盒電量、降噪 / 通透 / 抗風噪 / 自適應模式、增益、觸控手勢與模式循環自訂、LDAC / LHDC / LC3、空間音訊、硬體配色同步、雙裝置多點連線與唯讀韌體更新提醒。
- **USB-C 解碼耳擴與設備架：** 調整獨立硬體音量、Class-H / Class-AB 擴大模式、增益檔位、DAC 濾波、麥克風增益與 ENC 降噪、即時耳返、聲道平衡、指示燈與內建快閃 EQ。可以在**設備架**裡幫每副耳機各存一套設定，點一下就能切換。
- **聲學工作室與 AutoEQ：** 即時調整 5–32 段參數 EQ，支援 **A / B / 關閉**對比、即時頻響曲線圖、6,900+ 目標曲線、匯入 `.txt` 自訂頻響、5 步驟盲聽偏好測試，還能透過 QR Code、連結、`.txt` 或 `.json` 備份分享調音。
- **自動化與快速設定：** 自選快速設定圖塊動作（**MoonPair 控制**與**MoonPair EQ**）、鎖定保護的通知欄控制，以及選用的依應用程式自動切換（包含降噪、EQ、USB DAC 與通話切換，只需使用存取權限，不需無障礙服務）。
- **四套主題、摺疊機與輕量視覺：** 隨時切換 **Material 表現力**、**HyperOS**（基於 [Miuix](https://github.com/compose-miuix-ui/miuix) 與 [AndroidLiquidGlass](https://github.com/Kyant0/AndroidLiquidGlass)）、**聲學工作室**與 **Monolith**，支援 AMOLED 純黑、摺疊機半摺**桌面模式**，以及為舊機型準備的**輕量視覺模式**。
- **內建說明與三語介面：** 在**關於**頁面隨時檢視 EQ、USB 解碼耳擴、設備架與權限常見解答，支援**繁體中文**、**简体中文**與 **English**。

---

## 支援裝置

### 已實機驗證

| 狀態 | 裝置類型與協定 | 機型 | 已驗證功能 |
|---|---|---|---|
| **已實機驗證** | **藍牙真無線（Bluetrum）** | **Space Travel 2（太空漫遊 2）** | 左右耳電量、降噪 / 標準 / 通透、增益、模式循環、觸控、5 段 PEQ、連線彈窗、靠近配對、圖塊與通知 |
| **已實機驗證** | **藍牙真無線（Jieli · 五模式降噪）** | **Pudding（布丁 MD-TWS-056）** | 左 / 右 / 充電盒電量、五模式降噪（降噪 / 標準 / 通透 / 自適應 / 抗風噪）、增益、LED、雙裝置、提示語音（`v3.3.6+`）、模式循環、觸控、10 段 PEQ |
| **已實機驗證** | **USB-C 解碼耳擴 / DSP（WalkPlay Scheme 11）** | **Echo-A** | 8 段 96 kHz 快閃 PEQ、麥克風增益、麥克風 ENC 降噪、即時耳返監聽 |
| **已實機驗證** ([#3](https://github.com/Reiux/MoonPair/issues/3)) | **USB-C 解碼耳擴 / DSP（SPV）** | **破曉 Pro 2（Dawn Pro 2）** | 8 段 96 kHz PEQ 與前級增益、Class-H / Class-AB 擴大模式、5 檔 DAC 濾波、DAC 指示燈、恢復原廠 |

<details>
<summary>完整協定支援列表（尚未實機測試 · 65 款藍牙與 USB 裝置）</summary>

以下機型採用相同的已驗證藍牙與 USB 協定建構，但尚未在實體機型上逐一實測。

#### 藍牙音訊裝置（真無線耳機、耳罩式耳機與監聽喇叭）
MoonPair 內建 37 套機型專屬藍牙設定檔，面對更新或未列出的機型會自動回退至標準功能偵測。

| 狀態 | 分類 | 機型 | 支援功能 |
|---|---|---|---|
| 協定支援 *(尚未實機測試)* | **真無線耳機（Bluetrum · 5 段 PEQ）** | 太空漫遊、太空漫遊 2 Ultra、夢回、夢回 2、知更鳥、摩卡、超音波、貓餅、可露凱、安野希世乃、Space Force、Moon Travel、戰雙帕彌什聯名、須佐之男 | 左右耳電量、降噪 / 標準 / 通透（依機型支援含抗風噪、空間音訊、配戴偵測與高解析編碼）、增益、模式循環、觸控、5 段 PEQ |
| 協定支援 *(尚未實機測試)* | **真無線耳機（Jieli · 五模式降噪 · 10 段 PEQ）** | Sparxie、Mirage、Dots | 左 / 右 / 充電盒電量、五模式降噪（降噪 / 標準 / 通透 / 自適應 / 抗風噪）、增益、LED、模式循環、觸控、10 段 PEQ |
| 協定支援 *(尚未實機測試)* | **真無線耳機（Airoha · 四模式降噪 · 10 段 PEQ）** | The Garden（園） | 左右耳電量、四模式降噪（降噪 / 標準 / 通透 / 自適應）、增益、LHDC / LDAC / LC3、配戴偵測、雙裝置、提示語音、模式循環、觸控、10 段 PEQ |
| 協定支援 *(尚未實機測試)* | **開放式 / 非降噪真無線** | Block、U.C.T.S、Pill（膠囊）、Alice *(高通)*、Sparks *(高通)*、Laplace-OBA-II、ZZZ-ANGELS-OWS | 電量顯示、增益 / 動態低音 / 觸控（視機型支援）、5 段 PEQ（自動隱藏降噪介面；Block 僅狀態顯示） |
| 協定支援 *(尚未實機測試)* | **耳罩式、耳掛與頸掛** | 羽翼 Edge、羽翼 2 Edge 2 *(自適應降噪)*、Singer 耳罩、比安卡·深痕、Nicole Reeyn *(自適應降噪)*、EVO 2 *(10 段 PEQ)*、Voyager *(高通)*、小白 *(高通)* | 單電量 / 左右電量、降噪 / 標準 / 通透（Edge 2 與 Nicole Reeyn 支援自適應降噪）、增益、5 段 / 10 段 PEQ |
| 協定支援 *(尚未實機測試)* | **主動式監聽喇叭（Bluetrum）** | MM3A | 監聽設定檔、LED、LDAC、提示音、8 段 PEQ |

#### USB-C 解碼耳擴、耳擴與 DSP 線材 / 耳機

| 狀態 | USB 協定家族 | 機型 | 核心硬體控制 |
|---|---|---|---|
| 協定支援 *(尚未實機測試)* | **SPV & JieliUSB 解碼耳擴 / DSP** | 水月之河 3、藍玫瑰、Echo-BP *(32 段)*、FreeDSP Pro、FreeDSP Mini、Rays、X AG Rays、金盞花 Marigold、Position、E.S. combo、DHA15、GM01 Pro *(10 段)*、Gaming Maestro *(10 段)*、ARIA3 *(10 段)*、MD-QT-072、Edge 2 *(USB 僅狀態顯示)* | 8/10/32 段 96 kHz PEQ 與前級增益（支援機型另含 Class-H/AB 擴大模式、三段增益、DAC 濾波、LED、麥克風增益、硬體插槽與恢復原廠；Edge 2 USB 僅狀態顯示） |
| 協定支援 *(尚未實機測試)* | **Comture 純硬體解碼耳擴** | 破曉 Pro、破曉 4.4、破曉 3.5、水月之河 2 Ti | 獨立硬體音量（0–100）、低 / 高增益、DAC 數位濾波、三態指示燈 |
| 協定支援 *(尚未實機測試)* | **Jiu / CDSP** | 竹 2 DSP、CDSP、菊 JIU、Old Fashioned | 5 段 48 kHz 硬體 PEQ |
| 協定支援 *(尚未實機測試)* | **Synopsys / Freeman3** | Echo-B、FreeDSP、梅 May、Dusk-SP、星光 Starlight、Click *(5 段)* | 5/9 段 48 kHz 硬體 PEQ、多取樣率快閃寫入與硬體預設插槽 |

</details>

> **手邊有還沒測過的機型嗎？** 歡迎插上或連上試試看，再到 [Issues](https://github.com/Reiux/MoonPair/issues) 跟我們分享使用情況！若藍牙耳機的降噪或增益指令碼有所差異，可以直接在**設定 → 進階 → GAIA 協定覆寫**中即時重新對應，並附上已自動去識別化的**協定診斷日誌**。

---

## 隱私與安全

MoonPair **全程可離線使用**，沒有帳號、統計追蹤或遙測。只有載入線上目標曲線、快取產品圖或檢查更新時，才會透過嚴格主機檢查的 HTTPS 連線。鎖定螢幕時圖塊與通知會自動隱藏裝置詳情，EQ 備份只留在本機，診斷日誌也會自動移除 MAC 位址、序號與裝置名稱。

<details>
<summary>權限說明與 Android USB「擷取音訊」提示</summary>

| 權限 | 用途 | 是否必需 |
|---|---|---|
| `BLUETOOTH_CONNECT` / `BLUETOOTH_SCAN`（`neverForLocation`） | 與已配對的水月雨藍牙裝置通訊，並用於選用的靠近配對偵測（不要求定位權限） | 藍牙裝置必需 |
| `POST_NOTIFICATIONS` / `FOREGROUND_SERVICE_CONNECTED_DEVICE` | 於通知欄顯示即時電量與降噪快捷按鈕 | 選用 |
| `SYSTEM_ALERT_WINDOW` | 於其他應用程式上方顯示自動連線彈窗 | 選用 |
| `PACKAGE_USAGE_STATS` | 偵測目前前景應用程式以套用依應用程式設定檔 | 僅啟用該功能時 |
| `RECEIVE_BOOT_COMPLETED` | 手機重新開機後自動恢復背景裝置監聽 | 選用 |
| `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` | 選用的不受限制電池引導，確保彈窗穩定觸發 | 選用 |
| `INTERNET` / `ACCESS_NETWORK_STATE` | 選用的線上目標曲線庫、產品圖片與唯讀更新檢查 | 選用 |

**Android USB「擷取音訊」系統提示說明：** 在 Android 10+ 上，向具備麥克風介面的 USB-C 解碼線（如 Echo-A）授予 USB 存取權限時，系統會對未要求麥克風權限的應用顯示標準提示（*「可能透過此 USB 裝置擷取音訊」*）。MoonPair 絕不會錄音或監聽任何音訊，只透過裝置控制介面調整 EQ 與硬體設定。

</details>

---

## 從原始碼建置

<details>
<summary>技術架構與建置指令</summary>

| 元件 | 說明 |
|---|---|
| 語言與建置 | Kotlin `2.4.20` (JVM 21) · AGP `9.4.1` · R8 混淆與資源縮減正式版（約 `3.7 MB`） |
| UI 與主題 | Jetpack Compose · Material 3 Expressive (`1.5.0-alpha15`) · [Miuix](https://github.com/compose-miuix-ui/miuix) (`0.8.8`, `miuix-nav` / `miuix-blur` `0.9.4`) · [AndroidLiquidGlass](https://github.com/Kyant0/AndroidLiquidGlass) · [MaterialKolor](https://github.com/jordond/MaterialKolor) (`material-color-utilities` `4.1.1`) · `androidx.graphics:graphics-shapes` · `androidx.window:window` (`1.5.0`) |
| Android SDK | `minSdk = 26` (Android 8.0) · `compileSdk = 37` · `targetSdk = 37` (Android 17) |
| 專案結構 | 單模組獨立 Android 應用程式 |

```bash
# 執行單元測試
./gradlew testDebugUnitTest

# 建置 Debug 版（以 com.reiux.moonpair.dev 並存安裝）
./gradlew assembleDebug

# 建置已簽署 Release 版（讀取 keystore.properties、~/.gradle/moonpair-keystore.properties 或 MOONPAIR_* 環境變數）
./gradlew assembleRelease

# 選用：建置未簽署本機 Release 版
./gradlew assembleRelease -PallowUnsignedRelease
```

APK 輸出路徑：
- Debug：`app/build/outputs/apk/debug/MoonPair-v<version>-debug.apk`
- Release：`app/build/outputs/apk/release/MoonPair-v<version>-release.apk`

若需於本機簽署正式版，請在專案根目錄建立受 `.gitignore` 忽略的 `keystore.properties`（或 `~/.gradle/moonpair-keystore.properties`）：

```properties
storeFile=/path/to/moonpair-release.jks
storePassword=YOUR_STORE_PASSWORD
keyAlias=moonpair
keyPassword=YOUR_KEY_PASSWORD
```

</details>

---

## 致謝

- **[MoonEar (FxxkMoondrop)](https://github.com/bqj6666/FxxkMoondrop)** by [@bqj6666](https://github.com/bqj6666) — GAIA 降噪、增益、空間追蹤與 PEQ 協定參考與靈感來源。
- **[PuddingPods](https://github.com/lingbai-rong/PuddingPods)** by [@lingbai-rong](https://github.com/lingbai-rong) — 水月雨布丁（MD-TWS-056）GAIA v4 RFCOMM/SPP 協定文件。
- **[Miuix](https://github.com/compose-miuix-ui/miuix)** (Apache-2.0) — Compose HyperOS UI 元件庫、預測性返回轉場與背景模糊引擎。
- **[AndroidLiquidGlass](https://github.com/Kyant0/AndroidLiquidGlass)** by [@Kyant0](https://github.com/Kyant0) (Apache-2.0) — 懸浮導覽列的液態玻璃折射、色散與通透著色器。
- **[AutoEq](https://github.com/jaakkopasanen/AutoEq)** by [@jaakkopasanen](https://github.com/jaakkopasanen) (MIT) — 開源耳機與入耳式頻響量測資料庫與目標曲線。
- **[MaterialKolor](https://github.com/jordond/MaterialKolor)** by [@jordond](https://github.com/jordond) (MIT / Apache-2.0) — 驅動 Material 3 表現力主題的動態色彩與調色盤引擎。
- **開源字型（SIL OFL 1.1）** — 來自 Google Fonts 的 [Plus Jakarta Sans](https://fonts.google.com/specimen/Plus+Jakarta+Sans)、[Space Grotesk](https://fonts.google.com/specimen/Space+Grotesk)、[JetBrains Mono](https://fonts.google.com/specimen/JetBrains+Mono) 與 [Doto](https://fonts.google.com/specimen/Doto)。
- **作者** — [@Reiux](https://github.com/Reiux)

---

## 授權條款

採用 **[GNU 通用公共授權條款 v3.0 (GPL-3.0)](LICENSE)** 釋出。  
內建 Google Fonts 字型另依 **SIL 開放字型授權 1.1 (OFL-1.1)** 授權。
