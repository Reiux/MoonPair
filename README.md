<div align="center">

<img src="screenshots/icon.svg" width="112" height="112" alt="MoonPair Icon"/>

# MoonPair

**Your open-source Android companion for Moondrop Bluetooth audio & USB-C DAC / DSP gear.**

[![Android](https://img.shields.io/badge/Android-8.0%2B_(API_26)-3DDC84?style=flat-square&logo=android&logoColor=white&labelColor=333333)](https://android.com) [![UI](https://img.shields.io/badge/UI-Jetpack_Compose_%7C_4_Themes-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white&labelColor=333333)](#highlights) [![License](https://img.shields.io/badge/License-GPL--3.0-blue?style=flat-square&labelColor=333333)](LICENSE)

**English** · [简体中文](README.zh-CN.md) · [繁體中文](README.zh-TW.md)

</div>

---

> **Friendly Heads-Up (Unofficial App):** MoonPair is an independent, community-built app and isn't affiliated with or endorsed by Moondrop (Chengdu Shuiyueyu Technology Co., Ltd.). All product names and trademarks belong to their respective owners.  
> **Hardware & Firmware Safety:** Firmware checks are strictly **read-only**, so MoonPair never flashes or modifies firmware. All EQ and USB DSP writes stay within safe limits (`±12 dB`, `20 Hz – 20 kHz`, Q `0.20 – 12.00`) with headroom protection. Writing EQ to device memory or running a USB DAC factory reset is still up to you.

---

## Screenshots

### Themes

| Material Expressive | HyperOS | Acoustic Studio | Monolith |
| :---: | :---: | :---: | :---: |
| <img src="screenshots/theme_expressive.png" alt="Material Expressive" width="200"/> | <img src="screenshots/theme_hyperos.png" alt="HyperOS" width="200"/> | <img src="screenshots/theme_studio.png" alt="Acoustic Studio" width="200"/> | <img src="screenshots/theme_monolith.png" alt="Monolith" width="200"/> |

### Features & System Integration

| Sound Studio (PEQ) | Connection Popup | USB-C DAC (Echo-A) |
| :---: | :---: | :---: |
| <img src="screenshots/sound_studio.png" alt="Sound Studio" width="240"/> | <img src="screenshots/popup.png" alt="Connection Popup" width="240"/> | <img src="screenshots/usb_echo_a.png" alt="USB-C DAC Echo-A" width="240"/> |

| Settings & Appearance | Notification Controls | Quick Settings Tiles |
| :---: | :---: | :---: |
| <img src="screenshots/settings.png" alt="Settings & Appearance" width="240"/> | <img src="screenshots/notification.png" alt="Notification Controls" width="240"/> | <img src="screenshots/quick_settings.png" alt="Quick Settings Tiles" width="240"/> |

---

## Download & Setup

<p><a href="https://rookieenough.github.io/Orion-Data/app/?id=moonpair"><img src="https://raw.githubusercontent.com/RookieEnough/Orion-Store/main/assets/orion-badge.png" height="44" alt="Get it on Orion Store" /></a></p>

1. Download the latest APK from [GitHub Releases](https://github.com/Reiux/MoonPair/releases) or **Orion Store**, or track updates automatically with **[Obtainium](https://obtainium.imranr.dev/)** using `https://github.com/Reiux/MoonPair` (you can also check for updates inside **About**).
2. Open **MoonPair** and walk through the **Welcome Guide** to grant permissions (Bluetooth for wireless earbuds, plus optional Notifications, Display Over Other Apps, Unrestricted Battery, and Usage Access).
3. Pair your earbuds in Bluetooth Settings or plug in a USB-C DAC/DSP, and you're ready to listen.

---

## Highlights

MoonPair keeps everyday earbud controls quick and friendly while still giving users full parametric EQ tools when you want to tune.

- **Popups & Nearby Pairing:** Connection popups slide up automatically when earbuds connect or a USB-C DAC plugs in (with options to stay quiet on lock screens or in landscape), and Android 12+ Nearby Pairing lets you connect new Moondrop earbuds in one tap.
- **Full Bluetooth Controls:** L/R/Case battery, ANC / Transparency / Wind / Adaptive modes, gain, custom touch gestures, mode cycle order, LDAC / LHDC / LC3, spatial audio, matching hardware colorways, dual-device multipoint, and read-only firmware update alerts.
- **USB-C DACs & Gear Rack:** Adjust hardware volume, Class-H / Class-AB amp mode, gain steps, DAC filters, mic gain, ENC, live monitoring, channel balance, LEDs, and onboard flash EQ. Use **Gear Rack** to save per-IEM setups and switch between them in one tap from Device Controls, the USB popup, or Quick Settings.
- **Sound Studio & AutoEQ:** Tune live 5–32 band parametric EQ with **A / B / Off** comparison, an interactive frequency response graph, 6,900+ target curves, custom `.txt` FR import, a 5-step blind preference test, and **Share EQ** via QR code, link, `.txt`, or `.json` backup.
- **Automation & Quick Settings:** Customize Quick Settings tiles (**MoonPair Control** & **MoonPair EQ**), use lock-screen-safe shade controls, and turn on Per-App Auto-Profiles for automatic ANC, EQ, USB DAC, or voice-call switching (via Usage Access, with no Accessibility Service).
- **4 Themes, Foldables & Lite Visuals:** Switch anytime between **Material Expressive**, **HyperOS** ([Miuix](https://github.com/compose-miuix-ui/miuix) + [AndroidLiquidGlass](https://github.com/Kyant0/AndroidLiquidGlass)), **Acoustic Studio**, and **Monolith**, with AMOLED Black, automatic **Desk Mode** on foldables, and **Lite visuals** for smooth scrolling on older or budget phones.
- **Built-in Help & 3 Languages:** Find quick answers for EQ, USB DACs, Gear Rack, and permissions under **About**, with full support for **English**, **简体中文**, and **繁體中文**.

---

## Supported Devices

### Verified Hardware

| Status | Type & Protocol | Model | Verified Controls |
|---|---|---|---|
| **Verified** | **Bluetooth TWS (Bluetrum)** | **Space Travel 2** | L/R battery, ANC / Normal / Transparency, Gain, Mode Cycle, Touch, 5-Band PEQ, Connection Popup, Nearby Pairing, Tiles & Notifications |
| **Verified** | **Bluetooth TWS (Jieli · 5-Mode ANC)** | **Pudding (MD-TWS-056)** | L/R/Case battery, 5-mode ANC (ANC / Normal / Transparency / Adaptive / Wind), Gain, LED, Dual-Device, Prompt Voice (`v3.3.6+`), Mode Cycle, Touch, 10-Band PEQ |
| **Verified** | **USB-C DAC / DSP (WalkPlay Scheme 11)** | **Echo-A** | 8-Band 96 kHz Flash PEQ, Mic Gain, Mic ENC, Live Mic Monitoring (Sidetone) |
| **Verified** ([#3](https://github.com/Reiux/MoonPair/issues/3)) | **USB-C DAC / DSP (SPV)** | **Dawn Pro 2** | 8-Band 96 kHz PEQ + Preamp, Class-H / Class-AB Amp Mode, 5 DAC Filters, DAC LED, Factory Reset |

<details>
<summary>Full Protocol-Supported List (Untested · 65 Bluetooth &amp; USB models)</summary>

These models use the same Bluetooth and USB protocols as our verified hardware, though they haven't been tested on physical units yet.

#### Bluetooth Audio (TWS, Headphones & Monitors)
MoonPair ships with 37 model-specific profiles and falls back to standard feature detection for newer or unlisted models.

| Status | Category | Models | Capabilities |
|---|---|---|---|
| Protocol-Supported *(Untested)* | **TWS Earbuds (Bluetrum · 5-Band PEQ)** | Space Travel, Space Travel 2 Ultra, Golden Ages, Golden Ages 2, Robin, Moca, Ultrasonic, Nekocake, Klukai, Yasuno Kiyono, Space Force, Moon Travel, Gray Raven, Susanoo | L/R battery, ANC / Normal / Transparency (+ Wind, Spatial Audio, Wear Detection & Codecs where supported), Gain, Mode Cycle, Touch, 5-Band PEQ |
| Protocol-Supported *(Untested)* | **TWS Earbuds (Jieli · 5-Mode ANC · 10-Band PEQ)** | Sparxie, Mirage, Dots | L/R/Case battery, 5-mode ANC (ANC / Normal / Transparency / Adaptive / Wind), Gain, LED, Mode Cycle, Touch, 10-Band PEQ |
| Protocol-Supported *(Untested)* | **TWS Earbuds (Airoha · 4-Mode ANC · 10-Band PEQ)** | The Garden | L/R battery, 4-mode ANC (ANC / Normal / Transparency / Adaptive), Gain, LHDC / LDAC / LC3, Wear Detection, Dual-Device, Prompt Voice, Mode Cycle, Touch, 10-Band PEQ |
| Protocol-Supported *(Untested)* | **Open-Wear / Non-ANC TWS** | Block, U.C.T.S, Pill, Alice *(Qualcomm)*, Sparks *(Qualcomm)*, Laplace-OBA-II, ZZZ-ANGELS-OWS | Battery readout, Gain / Dynamic Bass / Touch (where supported), 5-Band PEQ (ANC UI automatically hidden; Block is status-only) |
| Protocol-Supported *(Untested)* | **Over-Ear, Earhooks & Neckband** | Edge, Edge 2 *(Adaptive ANC)*, Singer Headphone, Bianca:Stigmata, Nicole Reeyn *(Adaptive ANC)*, EVO 2 *(10-Band PEQ)*, Voyager *(Qualcomm)*, Littlewhite *(Qualcomm)* | Single / L-R battery readout, ANC / Normal / Transparency (+ Adaptive ANC on Edge 2 & Nicole Reeyn), Gain, 5-Band / 10-Band PEQ |
| Protocol-Supported *(Untested)* | **Active Monitors (Bluetrum)** | MM3A | Monitor profile, LED, LDAC, Prompt Sound, 8-Band PEQ |

#### USB-C DACs, Amplifiers & DSP Cables / IEMs

| Status | USB Protocol Family | Models | Key Hardware Controls |
|---|---|---|---|
| Protocol-Supported *(Untested)* | **SPV & JieliUSB DAC / DSP** | Moonriver 3, Blue Rose, Echo-BP *(32-band)*, FreeDSP Pro, FreeDSP Mini, Rays, X AG Rays, Marigold, Position, E.S. combo, DHA15, GM01 Pro *(10-band)*, Gaming Maestro *(10-band)*, ARIA3 *(10-band)*, MD-QT-072, Edge 2 *(USB status)* | 8/10/32-Band 96 kHz PEQ + Preamp (Class-H/AB Amp Mode, 3-Step Gain, DAC Filters, LED, Mic Gain, Hardware Slots & Factory Reset on supported models; Edge 2 is status-only over USB) |
| Protocol-Supported *(Untested)* | **Comture Pure Hardware DAC** | Dawn Pro, Dawn 4.4, Dawn 3.5, Moonriver2 Ti | Independent Hardware Volume (0–100), Low/High Gain, DAC Digital Filters, 3-State LED |
| Protocol-Supported *(Untested)* | **Jiu / CDSP** | Chu 2 DSP, CDSP, JIU, Old Fashioned | 5-Band 48 kHz Hardware PEQ |
| Protocol-Supported *(Untested)* | **Synopsys / Freeman3** | Echo-B, FreeDSP, May, Dusk-SP, Starlight, Click *(5-band)* | 5/9-Band 48 kHz Hardware PEQ + Multi-Rate Flash Save + Hardware Slots |

</details>

> **Own one of the untested models?** Give it a try and tell us how it works in [Issues](https://github.com/Reiux/MoonPair/issues)! If any ANC or Gain codes differ on a Bluetooth model, you can remap them live under **Settings → Advanced → GAIA Protocol Overrides** and attach the redacted **Protocol Diagnostics** log.

---

## Privacy & Permissions

MoonPair runs **completely offline**, with no accounts, analytics, or tracking. HTTPS connections (with strict host checks) only happen when you load online target curves, cache product images, or check for updates. Quick Settings tiles and notifications stay private on lock screens, EQ caches stay on your phone, and diagnostics logs automatically scrub MAC addresses, serial numbers, and device names.

<details>
<summary>Permissions &amp; Android USB "Capture Audio" Notice</summary>

| Permission | Why It's Used | Required? |
|---|---|---|
| `BLUETOOTH_CONNECT` / `BLUETOOTH_SCAN` (`neverForLocation`) | Talk to paired Moondrop Bluetooth devices and detect optional Nearby Pairing (no location access requested) | For BT devices |
| `POST_NOTIFICATIONS` / `FOREGROUND_SERVICE_CONNECTED_DEVICE` | Show live battery & quick ANC controls in the notification shade | Optional |
| `SYSTEM_ALERT_WINDOW` | Show the automatic Connection Popup over other apps | Optional |
| `PACKAGE_USAGE_STATS` | Detect the active app for Per-App Auto-Profiles | Opt-in only |
| `RECEIVE_BOOT_COMPLETED` | Restart background device monitoring after phone reboot | Optional |
| `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` | Optional unrestricted-battery prompt to keep popups reliable | Optional |
| `INTERNET` / `ACCESS_NETWORK_STATE` | Optional Target Response curves, product artwork, and read-only update checks | Optional |

**Android USB "Capture Audio" Prompt:** On Android 10+, granting USB access to a DAC or adapter with a microphone (like Echo-A) triggers Android's standard system warning (*"could capture audio through this USB device"*) for apps that do not request microphone permission. MoonPair never records or listens to audio; it only uses the control interface for EQ and hardware settings.

</details>

---

## Building from Source

<details>
<summary>Tech Stack &amp; Build Commands</summary>

| Component | Details |
|---|---|
| Language & Build | Kotlin `2.4.20` (JVM 21) · AGP `9.4.1` · R8 minified & resource-shrunk release (`~3.7 MB`) |
| UI & Theming | Jetpack Compose · Material 3 Expressive (`1.5.0-alpha15`) · [Miuix](https://github.com/compose-miuix-ui/miuix) (`0.8.8`, `miuix-nav` / `miuix-blur` `0.9.4`) · [AndroidLiquidGlass](https://github.com/Kyant0/AndroidLiquidGlass) · [MaterialKolor](https://github.com/jordond/MaterialKolor) (`material-color-utilities` `4.1.1`) · `androidx.graphics:graphics-shapes` · `androidx.window:window` (`1.5.0`) |
| Android SDK | `minSdk = 26` (Android 8.0) · `compileSdk = 37` · `targetSdk = 37` (Android 17) |
| Structure | Single-module standalone Android app |

```bash
# Run unit tests
./gradlew testDebugUnitTest

# Debug build (installs side-by-side as com.reiux.moonpair.dev)
./gradlew assembleDebug

# Signed Release build (reads keystore.properties, ~/.gradle/moonpair-keystore.properties, or MOONPAIR_* env vars)
./gradlew assembleRelease

# Optional unsigned local release build
./gradlew assembleRelease -PallowUnsignedRelease
```

APK outputs:
- Debug: `app/build/outputs/apk/debug/MoonPair-v<version>-debug.apk`
- Release: `app/build/outputs/apk/release/MoonPair-v<version>-release.apk`

To sign release builds locally, create a gitignored `keystore.properties` in the project root (or `~/.gradle/moonpair-keystore.properties`):

```properties
storeFile=/path/to/moonpair-release.jks
storePassword=YOUR_STORE_PASSWORD
keyAlias=moonpair
keyPassword=YOUR_KEY_PASSWORD
```

</details>

---

## Credits & Acknowledgements

- **[MoonEar (FxxkMoondrop)](https://github.com/bqj6666/FxxkMoondrop)** by [@bqj6666](https://github.com/bqj6666) — GAIA ANC, Gain, spatial tracking, and PEQ protocol reference & inspiration.
- **[PuddingPods](https://github.com/lingbai-rong/PuddingPods)** by [@lingbai-rong](https://github.com/lingbai-rong) — GAIA v4 RFCOMM/SPP protocol documentation for Moondrop Pudding (MD-TWS-056).
- **[Miuix](https://github.com/compose-miuix-ui/miuix)** (Apache-2.0) — Compose HyperOS UI components, predictive back transitions, and backdrop blur engine.
- **[AndroidLiquidGlass](https://github.com/Kyant0/AndroidLiquidGlass)** by [@Kyant0](https://github.com/Kyant0) (Apache-2.0) — Liquid glass lens refraction, dispersion, and vibrancy shaders for the floating navigation bar.
- **[AutoEq](https://github.com/jaakkopasanen/AutoEq)** by [@jaakkopasanen](https://github.com/jaakkopasanen) (MIT) — Open headphone & IEM frequency-response measurement database and target curves.
- **[MaterialKolor](https://github.com/jordond/MaterialKolor)** by [@jordond](https://github.com/jordond) (MIT / Apache-2.0) — Dynamic Material color & palette engine powering Material 3 Expressive themes.
- **Open-Source Fonts (SIL OFL 1.1)** — [Plus Jakarta Sans](https://fonts.google.com/specimen/Plus+Jakarta+Sans), [Space Grotesk](https://fonts.google.com/specimen/Space+Grotesk), [JetBrains Mono](https://fonts.google.com/specimen/JetBrains+Mono), and [Doto](https://fonts.google.com/specimen/Doto) via Google Fonts.
- **Author** — [@Reiux](https://github.com/Reiux)

---

## License

Released under the **[GNU General Public License v3.0 (GPL-3.0)](LICENSE)**.  
Bundled Google Fonts are licensed separately under the **SIL Open Font License 1.1 (OFL-1.1)**.
