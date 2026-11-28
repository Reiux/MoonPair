<div align="center">

<img src="screenshots/icon.svg" width="112" height="112" alt="MoonPair 图标"/>

# MoonPair

**一款开源的 Android 伴侣应用，专为水月雨（Moondrop）蓝牙音频与 USB-C 解码耳放 / DSP 硬件打造。**

[![Android](https://img.shields.io/badge/Android-8.0%2B_(API_26)-3DDC84?style=flat-square&logo=android&logoColor=white&labelColor=333333)](https://android.com) [![UI](https://img.shields.io/badge/UI-Jetpack_Compose_%7C_4_套主题-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white&labelColor=333333)](#外观主题) [![License](https://img.shields.io/badge/License-GPL--3.0-blue?style=flat-square&labelColor=333333)](LICENSE)

[English](README.md) · **简体中文** · [繁體中文](README.zh-TW.md)

*极速连接弹窗 · 多设备切换 · 电量与降噪控制 · 5–32 段参量均衡器 · 6,900+ 目标曲线与 AutoEQ · USB-C 解码耳放与 DSP 控制 · 4 套可切换主题*

</div>

---

> **非官方伴侣应用**  
> MoonPair 是由社区独立开发的开源 Android 应用，面向水月雨蓝牙音频与 USB-C 解码耳放 / DSP 设备。本应用与水月雨（成都水月雨科技有限公司）无任何关联或官方背书，所有产品名称及商标均归其各自所有者所有。
>
> **硬件与固件安全声明**  
> 固件更新检查严格为**只读模式**——MoonPair 绝不会刷写或修改任何设备固件。所有参量均衡器（PEQ）及 USB DSP 写入均限制在安全范围内（`±12 dB`、`20 Hz – 20 kHz`、Q 值 `0.20 – 12.00`）并带有自动前级增益防削波保护；但将均衡器写入设备闪存或执行 USB 解码器恢复出厂设置仍请自行斟酌操作。

---

## 核心功能

MoonPair 是一款流畅、离线友好的 Android 8.0+ 伴侣应用，覆盖水月雨真无线耳机、头戴耳机以及 USB-C 解码耳放 / DSP 耳机。无论你只想要开盖即显的电量弹窗与降噪快捷控制，还是热衷于使用参量均衡器与 Squiglink 曲线精细调音，所有功能都集成在一个清爽轻量的应用中。

### 日常控制与系统集成
- **多设备切换与自动连接弹窗** — 在首页卡片左右滑动或打开顶部**设备选择器**，即可在已配对的蓝牙耳机和 USB-C 解码耳放之间轻松切换，离线设备支持一键重连。连上蓝牙耳机或插上 USB-C 解码耳放时弹窗会自动滑出、断开时自动关闭，也支持在锁屏或横屏时隐藏。
- **完整蓝牙控制** — 支持中科蓝讯、杰理、高通和络达等方案的水月雨耳机，提供机型专属控制、自动功能识别、只读固件更新检查以及双设备多点连接管理。
- **触控手势、模式循环与音频开关** — 自定义左右耳单击、双击、三击和长按手势，调整**模式循环设置**（降噪、标准、通透），并开关机型支持的 LDAC / LHDC / LC3 编码、空间音频与头部追踪、入耳检测、动态低音、提示音 / 语音和指示灯。
- **硬件配色同步** — 支持硬件自动识别配色，也为多配色机型（包括太空漫游 1 & 2、猫饼白 / 黑猫、Pill 绿 / 红 / 黑、摩卡、Dots、羽翼 1 & 2、Singer 等）提供手动**耳机配色**切换，首页、连接弹窗、设备选择器和触控页都会同步显示。
- **平板、折叠屏与桌面模式** — 自动适配手机、平板、横屏、大折叠和小折叠屏，半折悬停时自动进入**桌面模式**，上方展示耳机视觉、下方呈现操作面板。
- **即插即用 USB-C 解码耳放与 DSP** — 插上水月雨 USB-C 解码耳放或 DSP 线 / 耳机，即可直接调节独立硬件音量、Class-H / Class-AB 功放模式、增益档位、DAC 滤波、麦克风增益与 ENC 降噪、实时耳返监听、左右声道平衡、指示灯和板载闪存 EQ。
- **只读固件更新提醒** — 自动检查蓝牙耳机及支持的 USB-C 解码耳放 / DSP 是否有新版本官方固件，提供应用内提示卡片与单次通知提醒（附带自动翻译的更新日志及一键**打开 Moondrop Link**按钮，绝不刷写固件）。
- **快捷设置磁贴与通知栏控制** — 下拉快捷设置（**MoonPair 控制**与**MoonPair EQ**）或通知栏就能切换降噪、USB 增益 / 功放模式或循环已保存 EQ 预设。锁屏时点击磁贴会先请求解锁，通知也会自动隐藏设备详情。
- **按应用自动切换配置（可选）** — 打开指定应用（如音乐、视频、地图或游戏）时自动切换降噪或加载 EQ 预设，支持*保持生效*或*退出恢复*。只需使用情况访问权限，不需要无障碍服务。
- **多语言支持** — 内置**English**、**简体中文**与**繁體中文**，原生 Android 13+ 直接调用系统单应用语言，Android 8–12 及 HyperOS / ColorOS 等系统自动提供应用内语言切换。

### 声学工作室与发烧友级 EQ
- **实时参量均衡器（5–32 段）** — 调音实时生效、边调边听，支持调节频率（`20 Hz – 20 kHz`）、增益（`-12 dB` 至 `+12 dB`）、Q 值（`0.20 – 12.00`）和滤波器类型（峰值、低架、高架，部分 USB DSP 还支持低通 / 高通）。覆盖 5 段、8 段、10 段到 32 段硬件——包括针对络达耳机的完整开源 EQ 支持（不含任何闭源组件）。点击任意数字即可手动输入精确值，并自带防破音前级增益保护。
- **交互式频响曲线图** — 实时查看当前 EQ 曲线、设备原始频响和目标曲线的叠加效果，拖动频段时带十字准星定位。
- **6,900+ 目标曲线库与 AutoEQ** — 内置离线参考目标，并汇集 **AutoEq**、**水月雨**和 **HuiHiFi** 的实测曲线；可按耳机形态或来源筛选、浏览中文曲线名称，一键自动匹配你喜欢的声音风格。
- **Squiglink / Equalizer APO `.txt` 导入导出** — 支持粘贴、导入、分享或保存 `.txt` 调音配置（自动适配当前设备段数），也能把全部自建 EQ 预设一键备份与恢复为 `.json`。
- **盲听偏好测试** — 通过 5 步低频、中频和高频 A/B/C/D 盲听对比，按你的真实听感自动生成并保存专属调音。

### 外观主题
随时在**设置 → 外观**中切换四套视觉风格，都支持**跟随系统 / 浅色 / 深色**、**AMOLED 纯黑** *(深色模式)*，以及遵循系统*移除动画*设置的流畅转场：

- **Material 表现力** *(默认)* — Google Material 3 Expressive 风格，默认直接跟随你手机自身的壁纸配色方案（也可以自选调色板和主题色），搭配轻快的弹簧动效。
- **HyperOS** *(澎湃 OS 设备默认选用)* — 基于 [Miuix](https://github.com/compose-miuix-ui/miuix) 与 [AndroidLiquidGlass](https://github.com/Kyant0/AndroidLiquidGlass) 打造的原生澎湃 OS 观感，圆润卡片、顺滑弹簧、预测性返回手势，以及 Android 13+ 磨砂悬浮底栏（Android 8–12 自动回退至标准底栏）。
- **声学工作室** — 精致 Hi-Fi 桌面器材风，柔和氛围光晕、清晰的参数读数，可选**香槟金**或**工作室青**强调色。
- **Monolith** — 高对比度黑白极简工业风，利落细边框、点阵标题字体、清晰读数和醒目红色点缀。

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

## 支持设备列表

- **已实机验证** — 已在真实硬件上完成测试。
- **协议支持 *(未实机测试)*** — 基于相同的已验证蓝牙与 USB 协议构建，理论上开箱即用，尚未在实体样机上逐一核验，欢迎社区反馈！

### 蓝牙音频设备（真无线耳机、头戴耳机与监听音箱）
MoonPair 内置 35 套机型专属蓝牙配置，对于更新或未列出的水月雨机型会自动回退到标准功能识别。

| 状态 | 分类 | 机型 | 支持能力 |
|---|---|---|---|
| **已实机验证** | **真无线耳机（Bluetrum）** | **Space Travel 2（太空漫游 2）** | 左右耳电量、降噪 / 标准 / 通透、增益、模式循环、触控、5 段 PEQ、连接弹窗、磁贴与通知 |
| **已实机验证** | **真无线耳机（Jieli · 五模式降噪）** | **Pudding（布丁 MD-TWS-056）** | 左 / 右 / 充电盒电量、五模式降噪（降噪 / 标准 / 通透 / 自适应 / 抗风噪）、增益、LED、双设备、提示语音（`v3.3.6+`）、模式循环、触控、10 段 PEQ |
| 协议支持 *(未实机测试)* | **真无线耳机（Bluetrum · 5 段 PEQ）** | 太空漫游、太空漫游 2 Ultra、梦回、梦回 2、知更鸟、摩卡、超声波、猫饼、可露凯、安野希世乃、Space Force、Moon Travel、战双帕弥什联名、须佐之男 | 左右耳电量、降噪 / 标准 / 通透（机型支持时含抗风噪、空间音频、佩戴检测与高清编码）、增益、模式循环、触控、5 段 PEQ |
| 协议支持 *(未实机测试)* | **真无线耳机（Jieli · 五模式降噪 · 10 段 PEQ）** | Sparxie、Mirage、Dots | 左 / 右 / 充电盒电量、五模式降噪（降噪 / 标准 / 通透 / 自适应 / 抗风噪）、增益、LED、模式循环、触控、10 段 PEQ |
| 协议支持 *(未实机测试)* | **真无线耳机（Airoha · 四模式降噪 · 10 段 PEQ）** | The Garden（园） | 左右耳电量、四模式降噪（降噪 / 标准 / 通透 / 自适应）、增益、LHDC / LDAC / LC3、佩戴检测、双设备、提示语音、模式循环、触控、10 段 PEQ |
| 协议支持 *(未实机测试)* | **开放式 / 非降噪真无线** | U.C.T.S、Pill（胶囊）、Alice *(高通)*、Sparks *(高通)*、Laplace-OBA-II、ZZZ-ANGELS-OWS | 电量显示、增益 / 动态低音 / 触控（视机型支持）、5 段 PEQ（自动隐藏降噪界面） |
| 协议支持 *(未实机测试)* | **头戴式、耳挂与颈挂** | 羽翼 Edge、羽翼 2 Edge 2 *(自适应降噪)*、Singer 头戴、比安卡·深痕、Nicole Reeyn *(自适应降噪)*、EVO 2 *(10 段 PEQ)*、Voyager *(高通)*、小白 *(高通)* | 单电量 / 左右电量、降噪 / 标准 / 通透（Edge 2 与 Nicole Reeyn 支持自适应降噪）、增益、5 段 / 10 段 PEQ |
| 协议支持 *(未实机测试)* | **有源监听音箱（Bluetrum）** | MM3A | 监听档案、LED、LDAC、提示音、8 段 PEQ |

### USB-C 解码耳放、耳放与 DSP 线 / 耳机

| 状态 | USB 协议族 | 机型 | 核心硬件控制 |
|---|---|---|---|
| **已实机验证** | **WalkPlay Scheme 11 (HID)** | **Echo-A** | 8 段 96 kHz 闪存 PEQ、麦克风增益、麦克风 ENC 降噪、实时耳返监听 |
| 协议支持 *(未实机测试)* | **SPV & JieliUSB 解码耳放 / DSP** | 破晓 Pro 2、水月之河 3、蓝玫瑰、Echo-BP *(32 段)*、FreeDSP Pro、FreeDSP Mini、Rays、X AG Rays、金盏花 Marigold、Position、E.S. combo、DHA15、GM01 Pro *(10 段)*、Gaming Maestro *(10 段)* | 8/10/32 段 96 kHz PEQ 与硬件槽位、Class-H/AB 功放模式、三档增益、DAC 滤波、LED、后级增益、恢复出厂 |
| 协议支持 *(未实机测试)* | **Comture 纯硬件解码耳放** | 破晓 Pro、破晓 4.4、破晓 3.5、水月之河 2 Ti | 独立硬件音量（0–100）、低 / 高增益、DAC 数字滤波、三态指示灯 |
| 协议支持 *(未实机测试)* | **Jiu / CDSP** | 竹 2 DSP、CDSP、菊 JIU、Old Fashioned | 5 段 48 kHz 硬件 PEQ |
| 协议支持 *(未实机测试)* | **Synopsys / Freeman3** | Echo-B、FreeDSP、梅 May、Dusk-SP、星光 Starlight、Click *(5 段)* | 5/9 段 48 kHz 硬件 PEQ、多采样率闪存写入与硬件预设槽位 |

> **手头有尚未实测的机型？** 欢迎实际体验并在 [Issues](https://github.com/Reiux/MoonPair/issues) 反馈兼容性！如果某款机型的降噪或增益指令码不同，可在**设置 → 高级 → GAIA 协议覆写**中实时重映射，并复制已自动脱敏的**协议诊断日志**附上。

---

## 安装与初次配置

1. 前往 [GitHub Releases](https://github.com/Reiux/MoonPair/releases) 下载最新 APK，或使用 **[Obtainium](https://obtainium.imranr.dev/)** 添加 `https://github.com/Reiux/MoonPair` 自动追踪更新。
   - 你也可以随时在**关于 → 检查更新**中手动检测新版本。
2. 打开 **MoonPair**，首次运行的**欢迎向导**会引导你授予所需权限并按需添加快捷设置磁贴：
   - **蓝牙权限** *(无线耳机必需；**通知权限**可按需开启或跳过)*
   - **显示在其他应用上层** *(可选 — 允许连接弹窗悬浮显示)*
   - **无限制电池优化** *(可选 — 保障后台监听与连接弹窗稳定触发)*
   - **使用情况访问权限** *(可选 — 仅在开启「按应用自动切换配置」时需要)*
3. 在 Android 蓝牙设置中配对耳机，或直接插入 USB-C 解码耳放 / DSP 耳机，MoonPair 即可自动识别。

---

## 隐私与安全

MoonPair **可完全离线运行**——无账号系统、无统计分析、无遥测上报。网络请求严格仅限 HTTPS 并经过主机白名单校验，仅在你加载在线目标频响曲线、缓存产品渲染图或检查应用 / 固件更新时触发。

- **安全连接与音频保护：** 蓝牙始终使用已配对的加密连接，所有 EQ 参数在发往硬件前都会检查并限制在安全范围内。
- **锁屏与本地数据隐私：** 锁屏时点击快捷磁贴会先请求解锁，通知会自动隐藏设备详情并屏蔽锁屏快捷切换；硬件 EQ 缓存仅保留在本机（不上传云端备份）；诊断日志会自动隐藏 MAC 地址、序列号和已配对设备名称。
- **Android USB「录制音频」系统提示说明：** 在 Android 10+ 上，向带麦克风接口的 USB-C 解码线（如 Echo-A）授予 USB 访问权限时，系统会对不申请麦克风权限的应用弹出标准提示（*「可能通过此 USB 设备录制音频」*）。MoonPair 绝不会录音或监听任何音频，只通过设备控制接口调节 EQ 和硬件设置。

| 权限 | 用途 | 是否必需 |
|---|---|---|
| `BLUETOOTH_CONNECT` / `BLUETOOTH_SCAN`（`neverForLocation`） | 与已配对的水月雨蓝牙设备通信（不请求定位权限） | 蓝牙设备需要 |
| `POST_NOTIFICATIONS` / `FOREGROUND_SERVICE_CONNECTED_DEVICE` | 在通知栏显示实时电量与降噪快捷控制 | 可选 |
| `SYSTEM_ALERT_WINDOW` | 在其他应用上方显示自动连接弹窗 | 可选 |
| `PACKAGE_USAGE_STATS` | 检测当前前台应用以触发按应用自动配置 | 仅启用该功能时 |
| `RECEIVE_BOOT_COMPLETED` | 手机重启后自动恢复后台设备监听 | 可选 |
| `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` | 可选的无限制电池引导，提高弹窗稳定性 | 可选 |
| `INTERNET` / `ACCESS_NETWORK_STATE` | 可选的在线目标曲线库、设备渲染图与只读更新检查 | 可选 |

---

## 技术栈与源码构建

| 组件 | 详情 |
|---|---|
| 语言与构建 | Kotlin `2.4.20` (JVM 21) · AGP `9.4.1` · R8 混淆与资源压缩发布版（约 `3.7 MB`） |
| UI 与主题 | Jetpack Compose · Material 3 Expressive (`1.5.0-alpha15`) · [Miuix](https://github.com/compose-miuix-ui/miuix) (`0.8.8`, `miuix-nav` / `miuix-blur` `0.9.4`) · [AndroidLiquidGlass](https://github.com/Kyant0/AndroidLiquidGlass) · [MaterialKolor](https://github.com/jordond/MaterialKolor) (`material-color-utilities` `4.1.1`) · `androidx.graphics:graphics-shapes` · `androidx.window:window` (`1.5.0`) |
| Android SDK | `minSdk = 26` (Android 8.0) · `compileSdk = 37` · `targetSdk = 37` (Android 17) |
| 项目结构 | 单模块独立 Android 应用 |

### 构建命令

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
