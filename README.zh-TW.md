<div align="center">

<img src="screenshots/icon.svg" width="112" height="112" alt="MoonPair 圖示"/>

# MoonPair

**一款開源的 Android 伴侶應用程式，專為水月雨（Moondrop）藍牙音訊與 USB-C 解碼耳擴 / DSP 硬體打造。**

[![Android](https://img.shields.io/badge/Android-8.0%2B_(API_26)-3DDC84?style=flat-square&logo=android&logoColor=white&labelColor=333333)](https://android.com) [![UI](https://img.shields.io/badge/UI-Jetpack_Compose_%7C_4_套主題-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white&labelColor=333333)](#外觀主題) [![License](https://img.shields.io/badge/License-GPL--3.0-blue?style=flat-square&labelColor=333333)](LICENSE)

[English](README.md) · [简体中文](README.zh-CN.md) · **繁體中文**

*極速連線彈窗 · 多裝置切換 · 電量與降噪控制 · 5–32 段參數等化器 · 6,900+ 目標曲線與 AutoEQ · USB-C 解碼耳擴與 DSP 控制 · 4 套可切換主題*

</div>

---

> **非官方伴侶應用程式**  
> MoonPair 是由社群獨立開發的開源 Android 應用程式，支援水月雨藍牙音訊與 USB-C 解碼耳擴 / DSP 裝置。本應用與水月雨（成都水月雨科技有限公司）無任何關聯或官方背書，所有產品名稱與商標均歸其各自擁有者所有。
>
> **硬體與韌體安全聲明**  
> 韌體更新檢查嚴格維持**唯讀模式**——MoonPair 絕不會刷寫或修改任何裝置韌體。所有參數等化器（PEQ）與 USB DSP 寫入均限制於安全範圍內（`±12 dB`、`20 Hz – 20 kHz`、Q 值 `0.20 – 12.00`）並內建自動前級增益防削波保護；惟將等化器寫入裝置快閃記憶體或執行 USB 解碼器恢復原廠設定仍請自行斟酌。

---

## 核心功能

MoonPair 是一款流暢、離線友善的 Android 8.0+ 伴侶應用程式，涵蓋水月雨真無線耳機、耳罩式耳機與 USB-C 解碼耳擴 / DSP 耳機。無論你只想要開蓋即顯的電量彈窗與降噪捷徑，還是喜愛透過參數等化器與 Squiglink 曲線精細調音，所有功能都整合在一個乾淨輕巧的應用中。

### 日常控制與系統整合
- **多裝置切換與自動連線彈窗** — 在首頁卡片左右滑動或開啟頂部**裝置選擇器**，即可在已配對的藍牙耳機與 USB-C 解碼耳擴之間輕鬆切換，離線裝置支援一鍵重新連線。連上藍牙耳機或插上 USB-C 解碼耳擴時彈窗會自動滑出、斷開時自動關閉，也支援在鎖定螢幕或橫向時隱藏。
- **完整藍牙控制** — 支援中科藍訊、傑理、高通與絡達等方案的水月雨耳機，提供機型專屬控制、自動功能偵測、唯讀韌體更新檢查與雙裝置多點連線管理。
- **觸控手勢、模式循環與音訊開關** — 自訂左右耳單擊、雙擊、三擊與長按手勢，調整**模式循環設定**（降噪、標準、通透），並切換機型支援的 LDAC / LHDC / LC3 編碼、空間音訊與頭部追蹤、入耳偵測、動態低音、提示音 / 語音和指示燈。
- **硬體配色同步** — 支援硬體自動偵測配色，也為多配色機型（包含太空漫遊 1 & 2、貓餅白 / 黑貓、Pill 綠 / 紅 / 黑、摩卡、Dots、羽翼 1 & 2、Singer 等）提供手動**耳機配色**切換，首頁、連線彈窗、裝置選擇器與觸控頁都會同步顯示。
- **平板、摺疊機與桌面模式** — 自動適配手機、平板、橫向、大摺疊與小摺疊螢幕，半摺懸停時自動進入**桌面模式**，上半螢幕展示耳機視覺、下半螢幕提供操作面板。
- **隨插即用 USB-C 解碼耳擴與 DSP** — 插上水月雨 USB-C 解碼耳擴或 DSP 線材 / 耳機，即可直接調整獨立硬體音量、Class-H / Class-AB 擴大模式、增益檔位、DAC 濾波、麥克風增益與 ENC 降噪、即時耳返監聽、左右聲道平衡、指示燈與內建快閃 EQ。
- **唯讀韌體更新提醒** — 自動檢查藍牙耳機與支援的 USB-C 解碼耳擴 / DSP 是否有新版本官方韌體，提供應用內提示卡片與單次通知提醒（附帶自動翻譯的更新日誌及一鍵**開啟 Moondrop Link**按鈕，絕不刷寫韌體）。
- **快速設定圖塊與通知欄控制** — 下拉快速設定（**MoonPair 控制**與**MoonPair EQ**）或通知欄就能切換降噪、USB 增益 / 擴大模式或循環已儲存的 EQ 預設。鎖定時點擊圖塊會先要求解鎖，通知也會自動隱藏裝置詳情。
- **依應用程式自動切換設定（選用）** — 開啟指定應用程式（如音樂、影片、地圖或遊戲）時自動切換降噪或套用 EQ 預設，支援*持續生效*或*離開時還原*。只需使用存取權限，不需要無障礙服務。
- **多語言支援** — 內建**English**、**简体中文**與**繁體中文**，原生 Android 13+ 直接呼叫系統個別應用程式語言，Android 8–12 及 HyperOS / ColorOS 等系統自動提供應用內語言切換。

### 聲學工作室與發燒友級 EQ
- **即時參數等化器（5–32 段）** — 調音即時生效、邊調邊聽，支援調整頻率（`20 Hz – 20 kHz`）、增益（`-12 dB` 至 `+12 dB`）、Q 值（`0.20 – 12.00`）與濾波器類型（峰值、低架、高架，部分 USB DSP 亦支援低通 / 高通）。涵蓋 5 段、8 段、10 段到 32 段硬體——包含針對絡達耳機的完整開源 EQ 支援（不含任何閉源元件）。點擊任何數字即可手動輸入精確數值，並內建防破音前級增益保護。
- **互動式頻響曲線圖** — 即時檢視目前 EQ 曲線、裝置原始頻響與目標曲線的疊加效果，拖動頻段時附帶十字準星定位。
- **6,900+ 目標曲線庫與 AutoEQ** — 內建離線參考目標，並匯整 **AutoEq**、**水月雨**與 **HuiHiFi** 實測曲線；可依耳機形態或來源篩選、瀏覽在地化曲線名稱，一鍵自動擬合你喜歡的聲音走向。
- **Squiglink / Equalizer APO `.txt` 匯入匯出** — 支援貼上、匯入、分享或儲存 `.txt` 調音設定（自動適配目前裝置段數），也能將全部自建 EQ 預設一鍵備份與還原為 `.json`。
- **盲聽偏好測試** — 透過 5 步驟低頻、中頻與高頻 A/B/C/D 盲聽對比，依據你的真實聽感自動生成並儲存專屬調音。

### 外觀主題
隨時可在**設定 → 外觀**切換四套視覺風格，都支援**跟隨系統 / 淺色 / 深色**、**AMOLED 純黑** *(深色模式)*，以及遵循系統*移除動畫*設定的流暢轉場：

- **Material 表現力** *(預設)* — Google Material 3 Expressive 風格，預設直接跟隨你手機本身的桌布配色方案（也可自選調色盤與主題色），搭配輕快的彈簧動效。
- **HyperOS** *(澎湃 OS 裝置預設選用)* — 由 [Miuix](https://github.com/compose-miuix-ui/miuix) 與 [AndroidLiquidGlass](https://github.com/Kyant0/AndroidLiquidGlass) 驅動的原生澎湃 OS 觀感，圓潤卡片、順滑彈簧、預測性返回手勢，以及 Android 13+ 霧面懸浮導覽列（Android 8–12 自動回退至標準底列）。
- **聲學工作室** — 精緻 Hi-Fi 桌面器材風，柔和氛圍光暈、清晰的參數讀數，可選**香檳金**或**工作室青**強調色。
- **Monolith** — 高對比黑白極簡工業風，俐落細邊框、點陣標題字型、清晰讀數與醒目紅色點綴。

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

## 支援裝置列表

- **已實機驗證** — 已於真實硬體上完成測試。
- **協定支援 *(尚未實機測試)*** — 採用相同的已驗證藍牙與 USB 協定建構，理論上隨裝即用，尚未逐一於實體機型驗證，歡迎社群回報！

### 藍牙音訊裝置（真無線耳機、耳罩式耳機與監聽喇叭）
MoonPair 內建 35 套機型專屬藍牙設定檔，面對更新或未列出的水月雨機型會自動回退至標準功能偵測。

| 狀態 | 分類 | 機型 | 支援功能 |
|---|---|---|---|
| **已實機驗證** | **真無線耳機（Bluetrum）** | **Space Travel 2（太空漫遊 2）** | 左右耳電量、降噪 / 標準 / 通透、增益、模式循環、觸控、5 段 PEQ、連線彈窗、圖塊與通知 |
| **已實機驗證** | **真無線耳機（Jieli · 五模式降噪）** | **Pudding（布丁 MD-TWS-056）** | 左 / 右 / 充電盒電量、五模式降噪（降噪 / 標準 / 通透 / 自適應 / 抗風噪）、增益、LED、雙裝置、提示語音（`v3.3.6+`）、模式循環、觸控、10 段 PEQ |
| 協定支援 *(尚未實機測試)* | **真無線耳機（Bluetrum · 5 段 PEQ）** | 太空漫遊、太空漫遊 2 Ultra、夢回、夢回 2、知更鳥、摩卡、超音波、貓餅、可露凱、安野希世乃、Space Force、Moon Travel、戰雙帕彌什聯名、須佐之男 | 左右耳電量、降噪 / 標準 / 通透（依機型支援含抗風噪、空間音訊、配戴偵測與高解析編碼）、增益、模式循環、觸控、5 段 PEQ |
| 協定支援 *(尚未實機測試)* | **真無線耳機（Jieli · 五模式降噪 · 10 段 PEQ）** | Sparxie、Mirage、Dots | 左 / 右 / 充電盒電量、五模式降噪（降噪 / 標準 / 通透 / 自適應 / 抗風噪）、增益、LED、模式循環、觸控、10 段 PEQ |
| 協定支援 *(尚未實機測試)* | **真無線耳機（Airoha · 四模式降噪 · 10 段 PEQ）** | The Garden（園） | 左右耳電量、四模式降噪（降噪 / 標準 / 通透 / 自適應）、增益、LHDC / LDAC / LC3、配戴偵測、雙裝置、提示語音、模式循環、觸控、10 段 PEQ |
| 協定支援 *(尚未實機測試)* | **開放式 / 非降噪真無線** | U.C.T.S、Pill（膠囊）、Alice *(高通)*、Sparks *(高通)*、Laplace-OBA-II、ZZZ-ANGELS-OWS | 電量顯示、增益 / 動態低音 / 觸控（視機型支援）、5 段 PEQ（自動隱藏降噪介面） |
| 協定支援 *(尚未實機測試)* | **耳罩式、耳掛與頸掛** | 羽翼 Edge、羽翼 2 Edge 2 *(自適應降噪)*、Singer 耳罩、比安卡·深痕、Nicole Reeyn *(自適應降噪)*、EVO 2 *(10 段 PEQ)*、Voyager *(高通)*、小白 *(高通)* | 單電量 / 左右電量、降噪 / 標準 / 通透（Edge 2 與 Nicole Reeyn 支援自適應降噪）、增益、5 段 / 10 段 PEQ |
| 協定支援 *(尚未實機測試)* | **主動式監聽喇叭（Bluetrum）** | MM3A | 監聽設定檔、LED、LDAC、提示音、8 段 PEQ |

### USB-C 解碼耳擴、耳擴與 DSP 線材 / 耳機

| 狀態 | USB 協定家族 | 機型 | 核心硬體控制 |
|---|---|---|---|
| **已實機驗證** | **WalkPlay Scheme 11 (HID)** | **Echo-A** | 8 段 96 kHz 快閃 PEQ、麥克風增益、麥克風 ENC 降噪、即時耳返監聽 |
| 協定支援 *(尚未實機測試)* | **SPV & JieliUSB 解碼耳擴 / DSP** | 破曉 Pro 2、水月之河 3、藍玫瑰、Echo-BP *(32 段)*、FreeDSP Pro、FreeDSP Mini、Rays、X AG Rays、金盞花 Marigold、Position、E.S. combo、DHA15、GM01 Pro *(10 段)*、Gaming Maestro *(10 段)* | 8/10/32 段 96 kHz PEQ 與硬體插槽、Class-H/AB 擴大模式、三段增益、DAC 濾波、LED、後級增益、恢復原廠 |
| 協定支援 *(尚未實機測試)* | **Comture 純硬體解碼耳擴** | 破曉 Pro、破曉 4.4、破曉 3.5、水月之河 2 Ti | 獨立硬體音量（0–100）、低 / 高增益、DAC 數位濾波、三態指示燈 |
| 協定支援 *(尚未實機測試)* | **Jiu / CDSP** | 竹 2 DSP、CDSP、菊 JIU、Old Fashioned | 5 段 48 kHz 硬體 PEQ |
| 協定支援 *(尚未實機測試)* | **Synopsys / Freeman3** | Echo-B、FreeDSP、梅 May、Dusk-SP、星光 Starlight、Click *(5 段)* | 5/9 段 48 kHz 硬體 PEQ、多取樣率快閃寫入與硬體預設插槽 |

> **手邊有尚未實測的機型嗎？** 歡迎實際體驗並到 [Issues](https://github.com/Reiux/MoonPair/issues) 分享測試結果！若某款機型的降噪或增益指令碼有所差異，可在**設定 → 進階 → GAIA 協定覆寫**中即時重新對應，並複製已自動去識別化的**協定診斷日誌**附上。

---

## 安裝與初次設定

1. 前往 [GitHub Releases](https://github.com/Reiux/MoonPair/releases) 下載最新 APK，或透過 **[Obtainium](https://obtainium.imranr.dev/)** 新增 `https://github.com/Reiux/MoonPair` 自動追蹤更新。
   - 你也可以隨時於**關於 → 檢查更新**手動確認新版本。
2. 開啟 **MoonPair**，首次啟動的**歡迎導覽**會逐步引導你授予權限與選擇性新增快速設定圖塊：
   - **藍牙權限** *(無線耳機必需；**通知權限**可依需求開啟或略過)*
   - **顯示在其他應用程式上層** *(選用 — 讓連線彈窗浮動顯示於其他應用上方)*
   - **不受限制的電池用量** *(選用 — 維持背景監聽與彈窗穩定運作)*
   - **使用存取權限** *(選用 — 僅在開啟「依應用程式自動設定檔」時需要)*
3. 於 Android 藍牙設定中配對耳機，或直接插上 USB-C 解碼耳擴 / DSP 耳機，MoonPair 便會自動偵測。

---

## 隱私與安全

MoonPair **可完全離線使用**——無帳號登入、無分析追蹤、無遙測回傳。網路連線嚴格限定 HTTPS 並具備主機白名單檢查，僅於載入線上目標頻響曲線、快取產品渲染圖或檢查應用 / 韌體更新時啟用。

- **安全連線與音訊防護：** 藍牙始終使用已配對的加密連線，所有 EQ 參數在發往硬體前都會檢查並限制在安全範圍內。
- **鎖定螢幕與本機資料隱私：** 鎖定時點擊快速圖塊會先要求解鎖，通知會自動隱藏裝置詳情並停用鎖定快捷按鈕；硬體 EQ 快取僅存放於本機（不上傳雲端備份）；診斷日誌會自動隱藏 MAC 位址、序號與已配對裝置名稱。
- **Android USB「擷取音訊」系統提示說明：** 在 Android 10+ 上，向具備麥克風介面的 USB-C 解碼線（如 Echo-A）授予 USB 存取權限時，系統會對未要求麥克風權限的應用顯示標準提示（*「可能透過此 USB 裝置擷取音訊」*）。MoonPair 絕不會錄音或監聽任何音訊，只透過裝置控制介面調整 EQ 與硬體設定。

| 權限 | 用途 | 是否必需 |
|---|---|---|
| `BLUETOOTH_CONNECT` / `BLUETOOTH_SCAN`（`neverForLocation`） | 與已配對的水月雨藍牙裝置通訊（不要求定位權限） | 藍牙裝置必需 |
| `POST_NOTIFICATIONS` / `FOREGROUND_SERVICE_CONNECTED_DEVICE` | 於通知欄顯示即時電量與降噪快捷按鈕 | 選用 |
| `SYSTEM_ALERT_WINDOW` | 於其他應用程式上方顯示自動連線彈窗 | 選用 |
| `PACKAGE_USAGE_STATS` | 偵測目前前景應用程式以套用依應用程式設定檔 | 僅啟用該功能時 |
| `RECEIVE_BOOT_COMPLETED` | 手機重新開機後自動恢復背景裝置監聽 | 選用 |
| `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` | 選用的不受限制電池引導，確保彈窗穩定觸發 | 選用 |
| `INTERNET` / `ACCESS_NETWORK_STATE` | 選用的線上目標曲線庫、產品圖片與唯讀更新檢查 | 選用 |

---

## 技術架構與從原始碼建置

| 元件 | 說明 |
|---|---|
| 語言與建置 | Kotlin `2.4.20` (JVM 21) · AGP `9.4.1` · R8 混淆與資源縮減正式版（約 `3.7 MB`） |
| UI 與主題 | Jetpack Compose · Material 3 Expressive (`1.5.0-alpha15`) · [Miuix](https://github.com/compose-miuix-ui/miuix) (`0.8.8`, `miuix-nav` / `miuix-blur` `0.9.4`) · [AndroidLiquidGlass](https://github.com/Kyant0/AndroidLiquidGlass) · [MaterialKolor](https://github.com/jordond/MaterialKolor) (`material-color-utilities` `4.1.1`) · `androidx.graphics:graphics-shapes` · `androidx.window:window` (`1.5.0`) |
| Android SDK | `minSdk = 26` (Android 8.0) · `compileSdk = 37` · `targetSdk = 37` (Android 17) |
| 專案結構 | 單模組獨立 Android 應用程式 |

### 建置指令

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
