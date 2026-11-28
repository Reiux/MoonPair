<div align="center">

<img src="screenshots/icon.svg" width="112" height="112" alt="MoonPair Icon"/>

# MoonPair

**An open-source Android companion app for Moondrop Bluetooth audio & USB-C DAC / DSP hardware.**

[![Android](https://img.shields.io/badge/Android-8.0%2B_(API_26)-3DDC84?style=flat-square&logo=android&logoColor=white&labelColor=333333)](https://android.com) [![UI](https://img.shields.io/badge/UI-Jetpack_Compose_%7C_4_Themes-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white&labelColor=333333)](#appearance) [![License](https://img.shields.io/badge/License-GPL--3.0-blue?style=flat-square&labelColor=333333)](LICENSE)

**English** · [简体中文](README.zh-CN.md) · [繁體中文](README.zh-TW.md)

*Fast connection popups · Multi-Device Switching · Battery & ANC controls · 5–32 Band Parametric EQ · 6,900+ Target Curves & AutoEQ · USB-C DAC & DSP Controls · 4 Switchable Themes*

</div>

---

> **Unofficial Companion App**  
> MoonPair is an independent, community-built Android app for Moondrop Bluetooth audio and USB-C DAC/DSP gear. It isn't affiliated with or endorsed by Moondrop (Chengdu Shuiyueyu Technology Co., Ltd.), and all product names and trademarks belong to their respective owners.
>
> **Hardware & Firmware Safety**  
> Firmware checks are **read-only** — MoonPair never flashes or modifies device firmware. All parametric EQ and USB DSP writes are kept within safe limits (`±12 dB`, `20 Hz – 20 kHz`, Q `0.20 – 12.00`) with built-in headroom protection, though saving EQ profiles to device memory or running a USB DAC factory reset is still done at your own discretion.

---

## What It Does

MoonPair is a fast, offline-friendly Android 8.0+ app for your Moondrop earbuds, headphones, and USB-C DACs/DSP IEMs. Whether you just want instant battery popups and ANC toggles or you like tuning headphones with parametric EQ and Squiglink curves, everything lives in one clean, lightweight app.

### Everyday Controls & System Integration
- **Multi-Device Switching & Instant Connection Popups** — Swipe across the home hero card or open the top-bar **Device Picker** to jump between your paired Bluetooth earbuds and plugged-in USB-C DACs, with one-tap reconnect when a device is offline. Optional popups slide up automatically when you connect earbuds or plug in a USB-C DAC/DSP and close when you disconnect, with toggles to hide them on the lock screen or in landscape.
- **Full Bluetooth Controls** — Works across Bluetrum, Jieli, Qualcomm, and Airoha earbuds and headphones with per-model profiles, automatic feature detection, read-only firmware update checks, and dual-device multipoint management.
- **Touch Controls, Mode Cycle & Audio Toggles** — Remap single, double, triple, and long-press gestures per earbud, customize your **Mode Cycle Settings** (`ANC`, `Normal`, `Transparency`), and toggle model-supported features like LDAC / LHDC / LC3 codecs, Spatial Audio / Head Tracking, In-Ear Detection, Dynamic Bass, Prompt Sound / Voice, and LEDs.
- **Matching Hardware Colorways** — Automatic colorway detection where hardware supports it, plus manual **Earbud / Headphone Colorway** selectors for multi-color models (including Space Travel 1 & 2, Nekocake White / Kuroneko, Pill Green / Red / Black, Moca, Dots, Edge 1 & 2, and Singer) synced across the home screen, connection popup, device picker, and touch controls.
- **Tablets, Foldables & Desk Mode** — Adaptive layouts for phones, tablets, landscape, book-style foldables, and flip phones, including automatic **Desk Mode** when half-folded with a top hardware showcase and lower control deck.
- **Plug-and-Play USB-C DAC & DSP Support** — Plug in your Moondrop USB-C DAC or DSP cable/IEM over USB OTG for hardware volume, Class-H / Class-AB amp switching, gain steps, DAC filters, mic gain, ENC noise reduction, live mic monitoring, channel balance, LEDs, and onboard flash EQ.
- **Read-Only Firmware Update Alerts** — Automatically checks for newer official firmware on both Bluetooth earbuds and supported USB-C DACs/DSPs, showing an in-app banner and a one-time notification with translated release notes and a quick **Open Moondrop Link** button (never flashing firmware).
- **Quick Settings Tiles & Shade Controls** — Control ANC, USB Gain/Amp, or cycle saved EQ presets right from Android Quick Settings (**MoonPair Control** & **MoonPair EQ**) or the ongoing status notification. On locked phones, tiles ask you to unlock first and notifications keep your device details private.
- **Per-App Auto-Profiles (Opt-In)** — Automatically switch ANC or load an EQ preset when you open chosen apps (like Spotify, YouTube, Maps, or games), with *Sticky* or *Revert on exit* modes. Uses Android Usage Access only — no Accessibility Service needed.
- **Multilingual** — Available in **English**, **Simplified Chinese (简体中文)**, and **Traditional Chinese (繁體中文)**, using Android's per-app language setting on stock Android 13+ and an in-app language picker on Android 8–12 and OEM skins like HyperOS or ColorOS.

### Sound Studio & Audiophile EQ
- **Live Parametric EQ (5–32 Bands)** — Hear changes immediately on your earbuds or USB DAC with adjustable Frequency (`20 Hz – 20 kHz`), Gain (`-12 dB` to `+12 dB`), Q factor (`0.20 – 12.00`), and filter types (`Peaking`, `Low Shelf`, `High Shelf`, plus `Low Pass` / `High Pass` on supported USB DSPs). Works across 5-band, 8-band, 10-band, and 32-band hardware — including full open-source EQ for Airoha earbuds with no proprietary binaries. Tap any number to type exact values, with automatic preamp headroom to prevent clipping.
- **Interactive Frequency Response Graph** — See your live EQ curve overlaid against your device's stock response and your chosen target curve in real time, with active band crosshairs.
- **6,900+ Target Curves & AutoEQ** — Built-in offline reference targets plus measured curves from **AutoEq**, **Moondrop**, and **HuiHiFi**. Filter cleanly by device type or source, browse localized target names, and auto-fit your hardware's EQ bands to match any target.
- **Squiglink / Equalizer APO `.txt` Import & Export** — Paste, import, share, or save `.txt` AutoEQ profiles directly to storage (automatically adapted to your device's band count), or back up and restore your entire cross-device EQ library as `.json`.
- **Blind Audio Preference Test** — A 5-step A/B/C/D listening test across Bass, Mids, and Treble that builds and saves a custom EQ curve based on what sounds best to your ears.

### Appearance
Pick from four distinct visual styles anytime in **Settings → Appearance**, with **System / Light / Dark** modes, **AMOLED Black** *(Dark mode)*, and smooth theme transitions that respect Android's *Remove animations* setting:

- **Material Expressive** *(Default)* — Google's Material 3 Expressive look that follows your phone's own wallpaper color palette by default (with optional custom styles and seed colors), paired with bouncy spring motion.
- **HyperOS** *(Auto-selected on HyperOS devices)* — Native HyperOS feel powered by [Miuix](https://github.com/compose-miuix-ui/miuix) and [AndroidLiquidGlass](https://github.com/Kyant0/AndroidLiquidGlass), with smooth rounded cards, spring animations, predictive back, and a frosted floating nav bar on Android 13+ (falling back cleanly to a standard HyperOS nav bar on Android 8–12).
- **Acoustic Studio** — Clean hi-fi deck styling with subtle ambient lighting, crisp technical readouts, and selectable **Champagne Gold** or **Studio Cyan** accents.
- **Monolith** — High-contrast monochrome styling with crisp hairline borders, dot-matrix headings, technical readouts, and bold red accents.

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

## Supported Devices

- **Verified** — Tested directly on real hardware.
- **Protocol-Supported *(Untested)*** — Built on the same verified Bluetooth and USB protocols as our tested models, so they should work out of the box — just not confirmed on a physical unit yet. Community feedback is welcome!

### Bluetooth Audio (TWS, Headphones & Monitors)
MoonPair ships with 35 model-specific Bluetooth profiles and automatically falls back to standard feature detection for newer or unlisted Moondrop models.

| Status | Category | Models | Capabilities |
|---|---|---|---|
| **Verified** | **TWS Earbuds (Bluetrum)** | **Space Travel 2** | L/R battery, ANC / Normal / Transparency, Gain, Mode Cycle, Touch, 5-Band PEQ, Connection Popup, Tiles & Notifications |
| **Verified** | **TWS Earbuds (Jieli · 5-Mode ANC)** | **Pudding (MD-TWS-056)** | L/R/Case battery, 5-mode ANC (ANC / Normal / Transparency / Adaptive / Wind), Gain, LED, Dual-Device, Prompt Voice (`v3.3.6+`), Mode Cycle, Touch, 10-Band PEQ |
| Protocol-Supported *(Untested)* | **TWS Earbuds (Bluetrum · 5-Band PEQ)** | Space Travel, Space Travel 2 Ultra, Golden Ages, Golden Ages 2, Robin, Moca, Ultrasonic, Nekocake, Klukai, Yasuno Kiyono, Space Force, Moon Travel, Gray Raven, Susanoo | L/R battery, ANC / Normal / Transparency (+ Wind, Spatial Audio, Wear Detection & Codecs where supported), Gain, Mode Cycle, Touch, 5-Band PEQ |
| Protocol-Supported *(Untested)* | **TWS Earbuds (Jieli · 5-Mode ANC · 10-Band PEQ)** | Sparxie, Mirage, Dots | L/R/Case battery, 5-mode ANC (ANC / Normal / Transparency / Adaptive / Wind), Gain, LED, Mode Cycle, Touch, 10-Band PEQ |
| Protocol-Supported *(Untested)* | **TWS Earbuds (Airoha · 4-Mode ANC · 10-Band PEQ)** | The Garden | L/R battery, 4-mode ANC (ANC / Normal / Transparency / Adaptive), Gain, LHDC / LDAC / LC3, Wear Detection, Dual-Device, Prompt Voice, Mode Cycle, Touch, 10-Band PEQ |
| Protocol-Supported *(Untested)* | **Open-Wear / Non-ANC TWS** | U.C.T.S, Pill, Alice *(Qualcomm)*, Sparks *(Qualcomm)*, Laplace-OBA-II, ZZZ-ANGELS-OWS | Battery readout, Gain / Dynamic Bass / Touch (where supported), 5-Band PEQ (ANC UI automatically hidden) |
| Protocol-Supported *(Untested)* | **Over-Ear, Earhooks & Neckband** | Edge, Edge 2 *(Adaptive ANC)*, Singer Headphone, Bianca:Stigmata, Nicole Reeyn *(Adaptive ANC)*, EVO 2 *(10-Band PEQ)*, Voyager *(Qualcomm)*, Littlewhite *(Qualcomm)* | Single / L-R battery readout, ANC / Normal / Transparency (+ Adaptive ANC on Edge 2 & Nicole Reeyn), Gain, 5-Band / 10-Band PEQ |
| Protocol-Supported *(Untested)* | **Active Monitors (Bluetrum)** | MM3A | Monitor profile, LED, LDAC, Prompt Sound, 8-Band PEQ |

### USB-C DACs, Amplifiers & DSP Cables / IEMs

| Status | USB Protocol Family | Models | Key Hardware Controls |
|---|---|---|---|
| **Verified** | **WalkPlay Scheme 11 (HID)** | **Echo-A** | 8-Band 96 kHz Flash PEQ, Mic Gain, Mic ENC, Live Mic Monitoring (Sidetone) |
| Protocol-Supported *(Untested)* | **SPV & JieliUSB DAC / DSP** | Dawn Pro 2, Moonriver 3, Blue Rose, Echo-BP *(32-band)*, FreeDSP Pro, FreeDSP Mini, Rays, X AG Rays, Marigold, Position, E.S. combo, DHA15, GM01 Pro *(10-band)*, Gaming Maestro *(10-band)* | 8/10/32-Band 96 kHz PEQ + Hardware Slots, Class-H/AB Amp Mode, 3-Step Gain, DAC Filters, LED, Post-Gain, Factory Reset |
| Protocol-Supported *(Untested)* | **Comture Pure Hardware DAC** | Dawn Pro, Dawn 4.4, Dawn 3.5, Moonriver2 Ti | Independent Hardware Volume (0–100), Low/High Gain, DAC Digital Filters, 3-State LED |
| Protocol-Supported *(Untested)* | **Jiu / CDSP** | Chu 2 DSP, CDSP, JIU, Old Fashioned | 5-Band 48 kHz Hardware PEQ |
| Protocol-Supported *(Untested)* | **Synopsys / Freeman3** | Echo-B, FreeDSP, May, Dusk-SP, Starlight, Click *(5-band)* | 5/9-Band 48 kHz Hardware PEQ + Multi-Rate Flash Save + Hardware Slots |

> **Own an untested model?** Give it a try and open an [Issue](https://github.com/Reiux/MoonPair/issues) to share how it works. If any ANC or Gain codes differ on your model, you can remap them live under **Settings → Advanced → GAIA Protocol Overrides** and copy the redacted **Protocol Diagnostics** log to attach.

---

## Installation & Setup

1. Download the latest APK from [GitHub Releases](https://github.com/Reiux/MoonPair/releases), or track updates automatically with **[Obtainium](https://obtainium.imranr.dev/)** using `https://github.com/Reiux/MoonPair`.
   - You can also check for new releases anytime inside **About → Check for Updates**.
2. Open **MoonPair** — the first-run **Welcome Guide** walks you through permissions and optional Quick Settings tiles:
   - **Bluetooth** *(required for wireless earbuds; **Notifications** can be skipped or enabled separately for shade controls)*
   - **Display Over Other Apps** *(optional — lets the Connection Popup slide over other apps)*
   - **Unrestricted Battery** *(optional — keeps background monitoring & popups reliable)*
   - **Usage Access** *(optional — only needed if you turn on Per-App Auto-Profiles)*
3. Pair your earbuds in Android Bluetooth Settings or plug in your USB-C DAC/DSP — MoonPair picks it up automatically.

---

## Privacy & Security

MoonPair works **completely offline** — no accounts, no analytics, no telemetry. Internet access uses HTTPS only (with strict host checks) and is only touched when you load online Target Response curves, cache product images, or check for app/firmware updates.

- **Protected Connections & Audio Safety:** Bluetooth always uses encrypted paired connections, and all EQ settings are checked and kept within safe limits before being sent to your hardware.
- **Lockscreen & Local Data Privacy:** Quick Settings tiles ask you to unlock first on a locked phone, notifications hide your device details and block quick toggles while locked, hardware EQ caches stay strictly on your device (never uploaded to cloud backups), and diagnostics logs hide hardware MAC addresses, serial numbers, and paired device names.
- **Android USB "Capture Audio" Prompt:** On Android 10+, granting USB access to a DAC/adapter with a microphone (such as Echo-A) triggers Android's standard system warning (*"could capture audio through this USB device"*) for apps that don't request microphone permission. MoonPair never records or listens to audio — it only talks to the device's control interface to adjust EQ and hardware settings.

| Permission | Why It's Used | Required? |
|---|---|---|
| `BLUETOOTH_CONNECT` / `BLUETOOTH_SCAN` (`neverForLocation`) | Talk to paired Moondrop Bluetooth devices (no location access requested) | For BT devices |
| `POST_NOTIFICATIONS` / `FOREGROUND_SERVICE_CONNECTED_DEVICE` | Show live battery & quick ANC controls in the notification shade | Optional |
| `SYSTEM_ALERT_WINDOW` | Show the automatic Connection Popup over other apps | Optional |
| `PACKAGE_USAGE_STATS` | Detect the active app for Per-App Auto-Profiles | Opt-in only |
| `RECEIVE_BOOT_COMPLETED` | Restart background device monitoring after phone reboot | Optional |
| `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` | Optional unrestricted-battery prompt to keep popups reliable | Optional |
| `INTERNET` / `ACCESS_NETWORK_STATE` | Optional Target Response curves, product artwork, and read-only update checks | Optional |

---

## Tech Stack & Building from Source

| Component | Details |
|---|---|
| Language & Build | Kotlin `2.4.20` (JVM 21) · AGP `9.4.1` · R8 minified & resource-shrunk release (`~3.7 MB`) |
| UI & Theming | Jetpack Compose · Material 3 Expressive (`1.5.0-alpha15`) · [Miuix](https://github.com/compose-miuix-ui/miuix) (`0.8.8`, `miuix-nav` / `miuix-blur` `0.9.4`) · [AndroidLiquidGlass](https://github.com/Kyant0/AndroidLiquidGlass) · [MaterialKolor](https://github.com/jordond/MaterialKolor) (`material-color-utilities` `4.1.1`) · `androidx.graphics:graphics-shapes` · `androidx.window:window` (`1.5.0`) |
| Android SDK | `minSdk = 26` (Android 8.0) · `compileSdk = 37` · `targetSdk = 37` (Android 17) |
| Structure | Single-module standalone Android app |

### Build Commands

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
