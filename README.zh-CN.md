<div align="center">

<img src="screenshots/icon.svg" width="112" height="112" alt="MoonPair 图标"/>

# MoonPair

**专为水月雨（Moondrop）蓝牙音频与 USB-C 解码耳放 / DSP 打造的开源 Android 伴侣应用。**

[![Android](https://img.shields.io/badge/Android-8.0%2B_(API_26)-3DDC84?style=flat-square&logo=android&logoColor=white&labelColor=333333)](https://android.com) [![UI](https://img.shields.io/badge/UI-Jetpack_Compose_%7C_4_套主题-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white&labelColor=333333)](#核心亮点) [![License](https://img.shields.io/badge/License-GPL--3.0-blue?style=flat-square&labelColor=333333)](LICENSE)

[English](README.md) · **简体中文** · [繁體中文](README.zh-TW.md)

</div>

---

> **友情提示（非官方应用）：** MoonPair 是社区独立开发的开源项目，与水月雨（成都水月雨科技有限公司）没有关联或官方背书，所有产品名称和商标均归各自所有者所有。  
> **硬件与固件安全：** 固件检查严格保持**只读模式**，绝不会刷写或修改固件。所有均衡器（PEQ）和 USB DSP 写入都限制在安全范围内（`±12 dB`、`20 Hz – 20 kHz`、Q 值 `0.20 – 12.00`）并带防破音保护；写入闪存或恢复出厂设置前可按自己需要决定。

---

## 应用截图

### 四大主题

| Material 表现力 | HyperOS | 声学工作室 | Monolith |
| :---: | :---: | :---: | :---: |
| <img src="screenshots/zh-CN/theme_expressive.png" alt="Material 表现力" width="200"/> | <img src="screenshots/zh-CN/theme_hyperos.png" alt="HyperOS" width="200"/> | <img src="screenshots/zh-CN/theme_studio.png" alt="声学工作室" width="200"/> | <img src="screenshots/zh-CN/theme_monolith.png" alt="Monolith" width="200"/> |

### 核心功能与系统集成

| 声学工作室 (PEQ) | 自动连接弹窗 | USB-C 解码耳放 (Echo-A) |
| :---: | :---: | :---: |
| <img src="screenshots/zh-CN/sound_studio.png" alt="声学工作室" width="240"/> | <img src="screenshots/zh-CN/popup.png" alt="连接弹窗" width="240"/> | <img src="screenshots/zh-CN/usb_echo_a.png" alt="USB-C 解码耳放 Echo-A" width="240"/> |

| 设置与外观 | 通知栏快捷控制 | 快捷设置磁贴 |
| :---: | :---: | :---: |
| <img src="screenshots/zh-CN/settings.png" alt="设置与外观" width="240"/> | <img src="screenshots/zh-CN/notification.png" alt="通知栏快捷控制" width="240"/> | <img src="screenshots/zh-CN/quick_settings.png" alt="快捷设置磁贴" width="240"/> |

---

## 下载与初次配置

<p><a href="https://rookieenough.github.io/Orion-Data/app/?id=moonpair"><img src="https://raw.githubusercontent.com/RookieEnough/Orion-Store/main/assets/orion-badge.png" height="44" alt="Get it on Orion Store" /></a></p>

1. 从 [GitHub Releases](https://github.com/Reiux/MoonPair/releases) 或 **Orion Store** 下载最新 APK，也可以用 **[Obtainium](https://obtainium.imranr.dev/)** 添加 `https://github.com/Reiux/MoonPair` 自动追更（应用内**关于**页也能随时检查更新）。
2. 打开 **MoonPair**，跟着**欢迎向导**顺手开启所需权限（蓝牙耳机需要蓝牙权限，通知、悬浮窗、无限制电池与使用情况访问都按需可选）。
3. 在系统蓝牙里配好耳机，或者直接插上 USB-C 解码耳放 / DSP 耳机，就能开始用了。

---

## 核心亮点

MoonPair 兼顾日常顺手与精细调音：平时看电量、切降噪够轻量，想折腾参量 EQ 时工具也都在手边。

- **连接弹窗与靠近配对：** 连上蓝牙耳机或插上 USB-C 解码耳放时自动滑出弹窗（锁屏和横屏可设不打扰）；未配对的水月雨耳机在手机旁进入配对模式时（Android 12+），点一下提示卡片就能连上。
- **完整蓝牙控制：** 左 / 右 / 充电盒电量、降噪 / 通透 / 抗风噪 / 自适应模式、增益、触控手势与模式循环自定义、LDAC / LHDC / LC3、空间音频、硬件配色同步、双设备多点连接和只读固件更新提醒。
- **USB-C 解码耳放与设备架：** 调节独立硬件音量、Class-H / Class-AB 功放、增益档位、DAC 滤波、麦克风增益与 ENC 降噪、实时耳返、声道平衡、指示灯和板载闪存 EQ。可以在**设备架**里给每副耳机各存一套配置，点一下就能切换。
- **声学工作室与 AutoEQ：** 实时调节 5–32 段参量 EQ，支持 **A / B / 关闭**对比、实时频响曲线图、6,900+ 目标曲线、导入 `.txt` 自定义频响、5 步盲听偏好测试，还能用二维码、链接、`.txt` 或 `.json` 备份分享调音。
- **自动化与快捷设置：** 自选快捷设置磁贴动作（**MoonPair 控制**与**MoonPair EQ**）、锁屏保护的通知栏控制，以及可选的按应用自动切换（包含降噪、EQ、USB DAC 与通话切换，只用使用情况访问权限，不需要无障碍服务）。
- **四套主题、折叠屏与轻量视觉：** 随时切换 **Material 表现力**、**HyperOS**（基于 [Miuix](https://github.com/compose-miuix-ui/miuix) 与 [AndroidLiquidGlass](https://github.com/Kyant0/AndroidLiquidGlass)）、**声学工作室**和 **Monolith**，支持 AMOLED 纯黑、折叠屏半折**桌面模式**，以及为老机型准备的**轻量视觉模式**。
- **内置帮助与三语界面：** 在**关于**页面随时查看 EQ、USB 解码耳放、设备架和权限常见解答，支持**简体中文**、**繁體中文**与 **English**。

---

## 支持设备

### 已实机验证

| 状态 | 设备类型与协议 | 机型 | 已验证功能 |
|---|---|---|---|
| **已实机验证** | **蓝牙真无线（Bluetrum）** | **Space Travel 2（太空漫游 2）** | 左右耳电量、降噪 / 标准 / 通透、增益、模式循环、触控、5 段 PEQ、连接弹窗、靠近配对、磁贴与通知 |
| **已实机验证** | **蓝牙真无线（Jieli · 五模式降噪）** | **Pudding（布丁 MD-TWS-056）** | 左 / 右 / 充电盒电量、五模式降噪（降噪 / 标准 / 通透 / 自适应 / 抗风噪）、增益、LED、双设备、提示语音（`v3.3.6+`）、模式循环、触控、10 段 PEQ |
| **已实机验证** | **USB-C 解码耳放 / DSP（WalkPlay Scheme 11）** | **Echo-A** | 8 段 96 kHz 闪存 PEQ、麦克风增益、麦克风 ENC 降噪、实时耳返监听 |
| **已实机验证** ([#3](https://github.com/Reiux/MoonPair/issues/3)) | **USB-C 解码耳放 / DSP（SPV）** | **破晓 Pro 2（Dawn Pro 2）** | 8 段 96 kHz PEQ 与前级增益、Class-H / Class-AB 功放模式、5 档 DAC 滤波、DAC 指示灯、恢复出厂 |

<details>
<summary>完整协议支持列表（未实机测试 · 65 款蓝牙与 USB 设备）</summary>

以下机型基于相同的已验证蓝牙与 USB 协议构建，但尚未在实体样机上逐一实测。

#### 蓝牙音频设备（真无线耳机、头戴耳机与监听音箱）
MoonPair 内置 37 套机型专属蓝牙配置，对更新或未列出的机型会自动回退到标准功能识别。

| 状态 | 分类 | 机型 | 支持能力 |
|---|---|---|---|
| 协议支持 *(未实机测试)* | **真无线耳机（Bluetrum · 5 段 PEQ）** | 太空漫游、太空漫游 2 Ultra、梦回、梦回 2、知更鸟、摩卡、超声波、猫饼、可露凯、安野希世乃、Space Force、Moon Travel、战双帕弥什联名、须佐之男 | 左右耳电量、降噪 / 标准 / 通透（机型支持时含抗风噪、空间音频、佩戴检测与高清编码）、增益、模式循环、触控、5 段 PEQ |
| 协议支持 *(未实机测试)* | **真无线耳机（Jieli · 五模式降噪 · 10 段 PEQ）** | Sparxie、Mirage、Dots | 左 / 右 / 充电盒电量、五模式降噪（降噪 / 标准 / 通透 / 自适应 / 抗风噪）、增益、LED、模式循环、触控、10 段 PEQ |
| 协议支持 *(未实机测试)* | **真无线耳机（Airoha · 四模式降噪 · 10 段 PEQ）** | The Garden（园） | 左右耳电量、四模式降噪（降噪 / 标准 / 通透 / 自适应）、增益、LHDC / LDAC / LC3、佩戴检测、双设备、提示语音、模式循环、触控、10 段 PEQ |
| 协议支持 *(未实机测试)* | **开放式 / 非降噪真无线** | Block、U.C.T.S、Pill（胶囊）、Alice *(高通)*、Sparks *(高通)*、Laplace-OBA-II、ZZZ-ANGELS-OWS | 电量显示、增益 / 动态低音 / 触控（视机型支持）、5 段 PEQ（自动隐藏降噪界面；Block 仅状态显示） |
| 协议支持 *(未实机测试)* | **头戴式、耳挂与颈挂** | 羽翼 Edge、羽翼 2 Edge 2 *(自适应降噪)*、Singer 头戴、比安卡·深痕、Nicole Reeyn *(自适应降噪)*、EVO 2 *(10 段 PEQ)*、Voyager *(高通)*、小白 *(高通)* | 单电量 / 左右电量、降噪 / 标准 / 通透（Edge 2 与 Nicole Reeyn 支持自适应降噪）、增益、5 段 / 10 段 PEQ |
| 协议支持 *(未实机测试)* | **有源监听音箱（Bluetrum）** | MM3A | 监听档案、LED、LDAC、提示音、8 段 PEQ |

#### USB-C 解码耳放、耳放与 DSP 线 / 耳机

| 状态 | USB 协议族 | 机型 | 核心硬件控制 |
|---|---|---|---|
| 协议支持 *(未实机测试)* | **SPV & JieliUSB 解码耳放 / DSP** | 水月之河 3、蓝玫瑰、Echo-BP *(32 段)*、FreeDSP Pro、FreeDSP Mini、Rays、X AG Rays、金盏花 Marigold、Position、E.S. combo、DHA15、GM01 Pro *(10 段)*、Gaming Maestro *(10 段)*、ARIA3 *(10 段)*、MD-QT-072、Edge 2 *(USB 仅状态显示)* | 8/10/32 段 96 kHz PEQ 与前级增益（支持机型另含 Class-H/AB 功放模式、三档增益、DAC 滤波、LED、麦克风增益、硬件槽位与恢复出厂；Edge 2 USB 仅状态显示） |
| 协议支持 *(未实机测试)* | **Comture 纯硬件解码耳放** | 破晓 Pro、破晓 4.4、破晓 3.5、水月之河 2 Ti | 独立硬件音量（0–100）、低 / 高增益、DAC 数字滤波、三态指示灯 |
| 协议支持 *(未实机测试)* | **Jiu / CDSP** | 竹 2 DSP、CDSP、菊 JIU、Old Fashioned | 5 段 48 kHz 硬件 PEQ |
| 协议支持 *(未实机测试)* | **Synopsys / Freeman3** | Echo-B、FreeDSP、梅 May、Dusk-SP、星光 Starlight、Click *(5 段)* | 5/9 段 48 kHz 硬件 PEQ、多采样率闪存写入与硬件预设槽位 |

</details>

> **手头有还没测过的机型？** 欢迎插上或连上体验一番，再到 [Issues](https://github.com/Reiux/MoonPair/issues) 跟我们分享！如果哪款蓝牙耳机的降噪或增益指令码有出入，可以直接在**设置 → 高级 → GAIA 协议覆写**里实时重映射，并附上已自动脱敏的**协议诊断日志**。

---

## 隐私与安全

MoonPair **全程可离线使用**，没有账号、统计或遥测。只有加载在线目标曲线、缓存产品图或检查更新时才会走严格主机校验的 HTTPS 请求。锁屏时磁贴和通知会自动收起设备详情，EQ 备份只存在手机本地，诊断日志也会自动清理 MAC 地址、序列号和设备名称。

<details>
<summary>权限说明与 Android USB「录制音频」提示</summary>

| 权限 | 用途 | 是否必需 |
|---|---|---|
| `BLUETOOTH_CONNECT` / `BLUETOOTH_SCAN`（`neverForLocation`） | 与已配对的水月雨蓝牙设备通信，并用于可选的靠近配对检测（不请求定位权限） | 蓝牙设备需要 |
| `POST_NOTIFICATIONS` / `FOREGROUND_SERVICE_CONNECTED_DEVICE` | 在通知栏显示实时电量与降噪快捷控制 | 可选 |
| `SYSTEM_ALERT_WINDOW` | 在其他应用上方显示自动连接弹窗 | 可选 |
| `PACKAGE_USAGE_STATS` | 检测当前前台应用以触发按应用自动配置 | 仅启用该功能时 |
| `RECEIVE_BOOT_COMPLETED` | 手机重启后自动恢复后台设备监听 | 可选 |
| `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` | 可选的无限制电池引导，提高弹窗稳定性 | 可选 |
| `INTERNET` / `ACCESS_NETWORK_STATE` | 可选的在线目标曲线库、设备渲染图与只读更新检查 | 可选 |

**Android USB「录制音频」系统提示说明：** 在 Android 10+ 上，向带麦克风接口的 USB-C 解码线（如 Echo-A）授予 USB 访问权限时，系统会对不申请麦克风权限的应用弹出标准提示（*「可能通过此 USB 设备录制音频」*）。MoonPair 绝不会录音或监听任何音频，只通过设备控制接口调节 EQ 和硬件设置。

</details>

---

## 源码构建

<details>
<summary>技术栈与构建命令</summary>

| 组件 | 详情 |
|---|---|
| 语言与构建 | Kotlin `2.4.20` (JVM 21) · AGP `9.4.1` · R8 混淆与资源压缩发布版（约 `3.7 MB`） |
| UI 与主题 | Jetpack Compose · Material 3 Expressive (`1.5.0-alpha15`) · [Miuix](https://github.com/compose-miuix-ui/miuix) (`0.8.8`, `miuix-nav` / `miuix-blur` `0.9.4`) · [AndroidLiquidGlass](https://github.com/Kyant0/AndroidLiquidGlass) · [MaterialKolor](https://github.com/jordond/MaterialKolor) (`material-color-utilities` `4.1.1`) · `androidx.graphics:graphics-shapes` · `androidx.window:window` (`1.5.0`) |
| Android SDK | `minSdk = 26` (Android 8.0) · `compileSdk = 37` · `targetSdk = 37` (Android 17) |
| 项目结构 | 单模块独立 Android 应用 |

```bash
# 运行单元测试
./gradlew testDebugUnitTest

# 构建 Debug 版（以 com.reiux.moonpair.dev 并存安装）
./gradlew assembleDebug

# 构建已签名 Release 版（读取 keystore.properties、~/.gradle/moonpair-keystore.properties 或 MOONPAIR_* 环境变量）
./gradlew assembleRelease

# 可选：构建未签名本地 Release 版
./gradlew assembleRelease -PallowUnsignedRelease
```

APK 输出路径：
- Debug：`app/build/outputs/apk/debug/MoonPair-v<version>-debug.apk`
- Release：`app/build/outputs/apk/release/MoonPair-v<version>-release.apk`

如需在本地签名发布版，请在项目根目录创建被 `.gitignore` 忽略的 `keystore.properties`（或 `~/.gradle/moonpair-keystore.properties`）：

```properties
storeFile=/path/to/moonpair-release.jks
storePassword=YOUR_STORE_PASSWORD
keyAlias=moonpair
keyPassword=YOUR_KEY_PASSWORD
```

</details>

---

## 致谢

- **[MoonEar (FxxkMoondrop)](https://github.com/bqj6666/FxxkMoondrop)** by [@bqj6666](https://github.com/bqj6666) — GAIA 降噪、增益、空间追踪与 PEQ 协议参考与灵感来源。
- **[PuddingPods](https://github.com/lingbai-rong/PuddingPods)** by [@lingbai-rong](https://github.com/lingbai-rong) — 水月雨布丁（MD-TWS-056）GAIA v4 RFCOMM/SPP 协议文档。
- **[Miuix](https://github.com/compose-miuix-ui/miuix)** (Apache-2.0) — Compose HyperOS UI 组件库、预测性返回转场与背景模糊引擎。
- **[AndroidLiquidGlass](https://github.com/Kyant0/AndroidLiquidGlass)** by [@Kyant0](https://github.com/Kyant0) (Apache-2.0) — 悬浮导航栏的液态玻璃折射、色散与通透着色器。
- **[AutoEq](https://github.com/jaakkopasanen/AutoEq)** by [@jaakkopasanen](https://github.com/jaakkopasanen) (MIT) — 开源耳机与入耳式频响测量数据库与目标曲线。
- **[MaterialKolor](https://github.com/jordond/MaterialKolor)** by [@jordond](https://github.com/jordond) (MIT / Apache-2.0) — 驱动 Material 3 表现力主题的动态色彩与调色板引擎。
- **开源字体（SIL OFL 1.1）** — 来自 Google Fonts 的 [Plus Jakarta Sans](https://fonts.google.com/specimen/Plus+Jakarta+Sans)、[Space Grotesk](https://fonts.google.com/specimen/Space+Grotesk)、[JetBrains Mono](https://fonts.google.com/specimen/JetBrains+Mono) 与 [Doto](https://fonts.google.com/specimen/Doto)。
- **作者** — [@Reiux](https://github.com/Reiux)

---

## 开源协议

基于 **[GNU 通用公共许可证 v3.0 (GPL-3.0)](LICENSE)** 发布。  
内置 Google Fonts 字体单独遵循 **SIL 开放字体许可证 1.1 (OFL-1.1)**。
