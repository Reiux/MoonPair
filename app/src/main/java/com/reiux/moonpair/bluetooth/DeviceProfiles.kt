package com.reiux.moonpair.bluetooth

import android.hardware.usb.UsbDevice
import androidx.annotation.DrawableRes
import com.reiux.moonpair.R
import com.reiux.moonpair.usb.SpvUsbProtocol

enum class UsbProtocolFamily(val protocolType: ProtocolType) {
    WALKPLAY_ECHO_A(ProtocolType.USB_HID),
    COMTURE(ProtocolType.USB_COMTURE),
    SPV(ProtocolType.USB_SPV),
    JIU(ProtocolType.USB_JIU),
    SYNOPSYS(ProtocolType.USB_SYNOPSYS),
}

enum class UsbGainStyle {
    NONE,
    TWO_STEP_LOW_HIGH,    // 0 = Low, 1 = High (Echo-A, Comture)
    THREE_STEP_PRESET,    // 0 = Low, 1 = Medium, 2 = High (SPV)
}

enum class UsbLedStyle {
    NONE,
    BINARY_SWITCH,        // 0 = Off, 1 = On (SPV DAC LED)
    THREE_STATE_COMTURE,  // 0 = Always On, 1 = Off (Auto-On), 2 = Always Off (Comture)
}

data class UsbCapabilities(
    val protocolFamily: UsbProtocolFamily = UsbProtocolFamily.WALKPLAY_ECHO_A,
    val supportsVolume: Boolean = false,
    val supportsAmpMode: Boolean = false,
    val gainStyle: UsbGainStyle = UsbGainStyle.NONE,
    val supportsDacFilter: Boolean = false,
    val ledStyle: UsbLedStyle = UsbLedStyle.NONE,
    val supportsChannelBalance: Boolean = false,
    val supportsMicGain: Boolean = false,
    val supportsMicEnc: Boolean = false,
    val supportsMicMonitor: Boolean = false,
    val supportsPreGain: Boolean = false,
    val supportsEqPostGain: Boolean = false,
    val supportsHardwareEq: Boolean = false,
    val supportsHardwareEqPresets: Boolean = false,
    val supportsFactoryReset: Boolean = false,
    val supportsFlashSave: Boolean = true,
    val bandCount: Int = 8,
    val sampleRateLabel: String = "96 kHz",
    val spvPeqWriteMode: SpvUsbProtocol.PeqWriteMode = SpvUsbProtocol.PeqWriteMode.STANDARD_BIQUAD,
    val spvPacketSize: Int = 64,
) {
    companion object {
        val ECHO_A = UsbCapabilities(
            protocolFamily = UsbProtocolFamily.WALKPLAY_ECHO_A,
            supportsMicGain = true,
            supportsMicEnc = true,
            supportsMicMonitor = true,
            supportsPreGain = true,
            supportsHardwareEq = true,
            bandCount = 8,
            sampleRateLabel = "96 kHz",
        )

        val COMTURE_DAC = UsbCapabilities(
            protocolFamily = UsbProtocolFamily.COMTURE,
            supportsVolume = true,
            gainStyle = UsbGainStyle.TWO_STEP_LOW_HIGH,
            supportsDacFilter = true,
            ledStyle = UsbLedStyle.THREE_STATE_COMTURE,
            supportsHardwareEq = false,
            bandCount = 0,
            sampleRateLabel = "USB-C DAC",
        )

        val SPV_FLAGSHIP_DAC = UsbCapabilities(
            protocolFamily = UsbProtocolFamily.SPV,
            supportsAmpMode = true,
            gainStyle = UsbGainStyle.THREE_STEP_PRESET,
            supportsDacFilter = true,
            ledStyle = UsbLedStyle.BINARY_SWITCH,
            supportsPreGain = true,
            supportsEqPostGain = false,
            supportsHardwareEq = true,
            supportsHardwareEqPresets = true,
            supportsFactoryReset = true,
            bandCount = 8,
            sampleRateLabel = "96 kHz",
        )

        val SPV_DAC_MIC = UsbCapabilities(
            protocolFamily = UsbProtocolFamily.SPV,
            supportsAmpMode = true,
            gainStyle = UsbGainStyle.THREE_STEP_PRESET,
            supportsDacFilter = true,
            ledStyle = UsbLedStyle.BINARY_SWITCH,
            supportsMicGain = true,
            supportsPreGain = true,
            supportsEqPostGain = false,
            supportsHardwareEq = true,
            supportsHardwareEqPresets = true,
            supportsFactoryReset = true,
            bandCount = 8,
            sampleRateLabel = "96 kHz",
        )

        val SPV_DSP_IEM = UsbCapabilities(
            protocolFamily = UsbProtocolFamily.SPV,
            supportsMicGain = true,
            supportsPreGain = true,
            supportsEqPostGain = false,
            supportsHardwareEq = true,
            supportsHardwareEqPresets = true,
            supportsFactoryReset = true,
            bandCount = 8,
            sampleRateLabel = "96 kHz",
        )

        val ECHO_BP = UsbCapabilities(
            protocolFamily = UsbProtocolFamily.SPV,
            supportsAmpMode = true,
            gainStyle = UsbGainStyle.THREE_STEP_PRESET,
            supportsDacFilter = true,
            ledStyle = UsbLedStyle.BINARY_SWITCH,
            supportsPreGain = true,
            supportsEqPostGain = false,
            supportsHardwareEq = true,
            supportsHardwareEqPresets = false,
            supportsFactoryReset = true,
            bandCount = 32,
            sampleRateLabel = "96 kHz",
            spvPeqWriteMode = SpvUsbProtocol.PeqWriteMode.LONG_ZERO_BIQUAD_COMMIT_60,
        )

        /**
         * Conservative fallback for unrecognized VID 0x35D8 devices: read-only status plus
         * volatile RAM-only 8-band PEQ (no flash commits, no factory reset, no DAC controls).
         */
        val SPV_UNKNOWN_SAFE = UsbCapabilities(
            protocolFamily = UsbProtocolFamily.SPV,
            supportsHardwareEq = true,
            supportsFlashSave = false,
            supportsFactoryReset = false,
            bandCount = 8,
            sampleRateLabel = "96 kHz",
        )

        val SPV_ARIA3_32B = UsbCapabilities(
            protocolFamily = UsbProtocolFamily.SPV,
            supportsHardwareEq = true,
            supportsFlashSave = true,
            supportsFactoryReset = false,
            bandCount = 10,
            sampleRateLabel = "96 kHz",
            spvPeqWriteMode = SpvUsbProtocol.PeqWriteMode.COMPACT_OMIT_COEFF,
            spvPacketSize = 32,
        )

        val SPV_READONLY_HEADSET = UsbCapabilities(
            protocolFamily = UsbProtocolFamily.SPV,
            supportsHardwareEq = false,
            supportsFlashSave = false,
            supportsFactoryReset = false,
            bandCount = 0,
            sampleRateLabel = "USB Audio",
        )

        val SPV_MD_QT_072 = UsbCapabilities(
            protocolFamily = UsbProtocolFamily.SPV,
            supportsPreGain = true,
            supportsHardwareEq = true,
            supportsFlashSave = true,
            supportsFactoryReset = false,
            bandCount = 8,
            sampleRateLabel = "96 kHz",
        )

        val JIU_DSP = UsbCapabilities(
            protocolFamily = UsbProtocolFamily.JIU,
            supportsHardwareEq = true,
            bandCount = 5,
            sampleRateLabel = "48 kHz",
        )

        val SYNOPSYS_FREEMAN3 = UsbCapabilities(
            protocolFamily = UsbProtocolFamily.SYNOPSYS,
            supportsHardwareEq = true,
            supportsHardwareEqPresets = true,
            bandCount = 9,
            sampleRateLabel = "48 kHz",
        )
    }
}

/**
 * Minimum firmware versions required for specific hardware features on a device,
 * derived from Moondrop's official per-version feature tables and OTA changelogs.
 * A `null` minimum means the feature was supported from initial release firmware.
 */
data class FirmwareFeatureGates(
    val minDualDevice: String? = null,
    val minDualTimeout: String? = null,
    val minPromptSound: String? = null,
    val minPromptVoiceSwitch: String? = null,
    val minLed: String? = null,
    val minWearDetection: String? = null,
    val minLc3: String? = null,
    val minLdac: String? = null,
    val minLhdc: String? = null,
    val minDynamicBass: String? = null,
    val minAdaptiveAnc: String? = null,
    val minWindAnc: String? = null,
    val minTouch: String? = null,
    val minPeq: String? = null,
    val milestoneVersions: List<String> = emptyList(),
)

data class DeviceProfile(
    val keyword: String,
    val displayModel: String,
    @DrawableRes val imageRes: Int = R.drawable.ic_earbud_fallback,
    val originalCurvePath: String? = null,
    val acSetMap: Map<AncMode, Int> = mapOf(
        AncMode.NORMAL to 1,
        AncMode.ANC to 2,
        AncMode.TRANSPARENCY to 4,
        AncMode.WIND to 3,
    ),
    val acGetMap: Map<Int, AncMode>? = mapOf(
        0 to AncMode.NORMAL,
        1 to AncMode.ANC,
        2 to AncMode.TRANSPARENCY,
        3 to AncMode.WIND,
    ),
    val ancV2SetMap: Map<AncMode, Int>? = null,
    val ancV2GetMap: Map<Int, AncMode>? = null,
    val supportedAncModes: List<AncMode> = listOf(AncMode.ANC, AncMode.NORMAL, AncMode.TRANSPARENCY),
    val supportsWind: Boolean = false,
    val supportsGain: Boolean = true,
    val gainFeatureId: Int = 0x0F,
    val gainSetMap: Map<GainLevel, Int> = mapOf(
        GainLevel.LOW to 2,
        GainLevel.MEDIUM to 1,
        GainLevel.HIGH to 0,
    ),
    val supportsLed: Boolean = false,
    val ledFeatureId: Int = 0x13,
    val supportsSpatial: Boolean = false,
    val supportsCaseBattery: Boolean = false,
    val supportsDualDevice: Boolean = false,
    val supportsDualTimeout: Boolean = false,
    val supportsPromptSound: Boolean = false,
    val supportsLhdc: Boolean = false,
    val supportsLdac: Boolean = false,
    val supportsLc3: Boolean = false,
    val supportsWearDetection: Boolean = false,
    val supportsDynamicBass: Boolean = false,
    val isSingleBattery: Boolean = false,
    val isSpeaker: Boolean = false,
    val prefersBleFirst: Boolean = false,
    val isUsbDevice: Boolean = false,
    val supportsPromptVoiceSwitch: Boolean = false,
    val supportsAncSwitchConf: Boolean = !isUsbDevice && !isSpeaker && !isSingleBattery && supportedAncModes.size >= 2,
    val ancSwitchFeatureId: Int = if (ancV2SetMap != null) 0x20 else 0x08,
    val supportsTouchSettings: Boolean = !isUsbDevice && !isSpeaker && !isSingleBattery,
    val hidesSingleTapTouch: Boolean = false,
    val touchProtocol: TouchProtocol = if (ancV2SetMap != null) TouchProtocol.MODERN_V2 else TouchProtocol.LEGACY_EARBUD_V1,
    val touchFeatureId: Int = if (touchProtocol == TouchProtocol.LEGACY_EARBUD_V1) 0x01 else 0x16,
    val defaultBandCount: Int = 5,
    val usesAirohaPeq: Boolean = false,
    val usbCapabilities: UsbCapabilities? = null,
    val firmwareGates: FirmwareFeatureGates = FirmwareFeatureGates(),
) {
    fun allowsFirmware(minVersion: String?, currentFirmware: String?): Boolean {
        if (minVersion.isNullOrBlank() || currentFirmware.isNullOrBlank()) return true
        return com.reiux.moonpair.network.FirmwareUpdateChecker.isVersionAtLeast(currentFirmware, minVersion)
    }
}

data class UsbAudioProduct(
    val keyword: String,
    val displayModel: String,
    val matchNames: List<String>,
    val vendorId: Int? = null,
    val productId: Int? = null,
    val capabilities: UsbCapabilities,
    val originalCurvePath: String? = null,
    @DrawableRes val fallbackImageRes: Int = R.drawable.ic_earbud_fallback,
) {
    val protocolFamily: UsbProtocolFamily get() = capabilities.protocolFamily
    val bandCount: Int get() = capabilities.bandCount
}

object DeviceProfiles {

    const val VID_WALKPLAY = 0x3302
    const val PID_ECHO_A = 0x12C5

    const val VID_MOONDROP = 0x35D8
    const val VID_CHU2_DSP = 0x31B2
    const val PID_CHU2_DSP = 0x0113
    const val VID_COMTURE = 0x2FC6
    const val VID_CONEXANT = 0x0572

    const val PID_SPV_VENDOR_EP0 = 0x012F
    const val PID_ARIA3_32B = 0x0F01
    const val PID_EDGE2_USB = 0x0127
    val PIDS_JIU = setOf(0x0111, 0x0112, 0x0122)
    val PIDS_SYNOPSYS_FREEMAN3 = 0x1495..0x149C

    val USB_PRODUCTS: List<UsbAudioProduct> = listOf(
        // ── WalkPlay Scheme 11 (derived from com.ttgk.musicbox) ──
        UsbAudioProduct(
            keyword = "ECHO-A",
            displayModel = "MOONDROP Echo-A",
            matchNames = listOf("echo-a", "echo a", "moondrop echo-a"),
            vendorId = VID_WALKPLAY,
            productId = PID_ECHO_A,
            capabilities = UsbCapabilities.ECHO_A,
            fallbackImageRes = R.drawable.ic_echo_a,
        ),

        // ── Official Moondrop JieliUSB (SPV 0x4B transport; compact/web PEQ framing per hub.moondroplab.com) ──
        UsbAudioProduct(
            keyword = "ECHO-BP",
            displayModel = "MOONDROP Echo-BP",
            matchNames = listOf("echo-bp", "echo bp", "echobp"),
            vendorId = VID_MOONDROP,
            productId = 0x0F05,
            capabilities = UsbCapabilities.ECHO_BP,
        ),
        UsbAudioProduct(
            keyword = "GM01 PRO",
            displayModel = "MOONDROP GM01 Pro",
            matchNames = listOf("gm01 pro", "gm01"),
            vendorId = VID_MOONDROP,
            productId = 0x0133,
            capabilities = UsbCapabilities.SPV_DSP_IEM.copy(
                bandCount = 10,
                supportsEqPostGain = false,
                spvPeqWriteMode = SpvUsbProtocol.PeqWriteMode.COMPACT_OMIT_COEFF,
            ),
            originalCurvePath = "freq-response-file/3XkyNbzvHs28hGfKUYfCm.txt",
        ),
        UsbAudioProduct(
            keyword = "GAMING MAESTRO",
            displayModel = "MOONDROP Gaming Maestro",
            matchNames = listOf("gaming maestro"),
            vendorId = VID_MOONDROP,
            productId = 0x012D,
            capabilities = UsbCapabilities.SPV_DSP_IEM.copy(
                bandCount = 10,
                supportsEqPostGain = false,
                spvPeqWriteMode = SpvUsbProtocol.PeqWriteMode.COMPACT_OMIT_COEFF,
            ),
            originalCurvePath = "freq-response-file/2CPm0SqCMvb9bo1gtQaQC.txt",
        ),

        // ── Official Moondrop SPV USB DACs & DSP Cables/IEMs (exact PIDs from hub.moondroplab.com) ──
        UsbAudioProduct(
            keyword = "DAWN PRO 2",
            displayModel = "MOONDROP DAWN PRO 2",
            matchNames = listOf("dawn pro 2", "dawn pro2", "dawnpro2", "dawn pro ii"),
            vendorId = VID_MOONDROP,
            productId = 0x011D,
            // Verified on real DAWN PRO 2 FW 1.5 (Issue #3): Amp Mode (Class-AB/H), 5 DAC Filters,
            // DAC LED, and 8-band 96 kHz PEQ + Auto Pre-Gain work; Preset Gain (0x26), EQ Post-Gain
            // (0x37/0x38), and Hardware EQ Preset Slots (0x0F) are unsupported on FW 1.5.
            capabilities = UsbCapabilities.SPV_FLAGSHIP_DAC.copy(
                gainStyle = UsbGainStyle.NONE,
                supportsEqPostGain = false,
                supportsHardwareEqPresets = false,
            ),
        ),
        UsbAudioProduct(
            keyword = "MOONRIVER 3",
            displayModel = "MOONDROP MOONRIVER 3",
            matchNames = listOf("moonriver 3", "moonriver3"),
            vendorId = VID_MOONDROP,
            productId = 0x43DA,
            capabilities = UsbCapabilities.SPV_FLAGSHIP_DAC,
        ),
        UsbAudioProduct(
            keyword = "BLUE ROSE",
            displayModel = "MOONDROP × ddHiFi Blue Rose",
            matchNames = listOf("blue rose", "bluerose", "moondrop blue rose"),
            vendorId = VID_MOONDROP,
            productId = 0x0131,
            capabilities = UsbCapabilities.SPV_DAC_MIC.copy(supportsHardwareEqPresets = false),
        ),
        UsbAudioProduct(
            keyword = "FREEDSP PRO",
            displayModel = "MOONDROP FreeDSP Pro",
            matchNames = listOf("freedsp pro", "free dsp pro"),
            vendorId = VID_MOONDROP,
            productId = 0x98D3,
            capabilities = UsbCapabilities.SPV_DAC_MIC,
        ),
        UsbAudioProduct(
            keyword = "FREEDSP MINI",
            displayModel = "MOONDROP FreeDSP Mini",
            matchNames = listOf("freedsp mini", "free dsp mini"),
            vendorId = VID_MOONDROP,
            productId = 0x98D4,
            capabilities = UsbCapabilities.SPV_DAC_MIC,
        ),
        UsbAudioProduct(
            keyword = "X AG RAYS",
            displayModel = "MOONDROP X AG Rays",
            matchNames = listOf("x ag rays", "ag rays"),
            vendorId = VID_MOONDROP,
            productId = 0x011E,
            capabilities = UsbCapabilities.SPV_DSP_IEM,
            originalCurvePath = "peq-config-file/Dnb8datepLGBgfnic0W4KmPkJp6zC5IvS1CyLzwi4h003_24.txt",
        ),
        UsbAudioProduct(
            keyword = "RAYS",
            displayModel = "MOONDROP Rays",
            matchNames = listOf("moondrop rays", "rays"),
            vendorId = VID_MOONDROP,
            productId = 0x011B,
            capabilities = UsbCapabilities.SPV_DSP_IEM,
            originalCurvePath = "peq-config-file/mPkJp6zC5IvS1CyLzwi4h003_24.txt",
        ),
        UsbAudioProduct(
            keyword = "MARIGOLD",
            displayModel = "MOONDROP Marigold",
            matchNames = listOf("marigold"),
            vendorId = VID_MOONDROP,
            productId = 0x011C,
            capabilities = UsbCapabilities.SPV_DSP_IEM,
            originalCurvePath = "peq-config-file/yYonPyKuzuMHJ0trhefTedB Average 1_to_dB Average 1.txt",
        ),
        UsbAudioProduct(
            keyword = "POSITION",
            displayModel = "MOONDROP Position",
            matchNames = listOf("moondrop position", "position"),
            vendorId = VID_MOONDROP,
            productId = 0x0123,
            capabilities = UsbCapabilities.SPV_DSP_IEM,
            originalCurvePath = "freq-response-file/8jD3ghXhKEMaIjLand6Yr.txt",
        ),
        UsbAudioProduct(
            keyword = "E.S.COMBO",
            displayModel = "MOONDROP E.S. combo",
            matchNames = listOf("e.s.combo", "e.s. combo", "es combo"),
            vendorId = VID_MOONDROP,
            productId = 0x98D5,
            capabilities = UsbCapabilities.SPV_DSP_IEM,
        ),
        UsbAudioProduct(
            keyword = "DHA15",
            displayModel = "MOONDROP DHA15",
            matchNames = listOf("dha15"),
            vendorId = VID_MOONDROP,
            productId = 0x0120,
            capabilities = UsbCapabilities.SPV_DAC_MIC.copy(supportsHardwareEqPresets = false),
        ),
        UsbAudioProduct(
            keyword = "ARIA3",
            displayModel = "MOONDROP ARIA3",
            matchNames = listOf("aria3", "aria 3"),
            vendorId = VID_MOONDROP,
            productId = PID_ARIA3_32B,
            capabilities = UsbCapabilities.SPV_ARIA3_32B,
        ),
        UsbAudioProduct(
            keyword = "EDGE 2 USB",
            displayModel = "MOONDROP EDGE 2",
            matchNames = listOf("moondrop edge 2", "edge 2"),
            vendorId = VID_MOONDROP,
            productId = PID_EDGE2_USB,
            capabilities = UsbCapabilities.SPV_READONLY_HEADSET,
        ),
        UsbAudioProduct(
            keyword = "MD-QT-072",
            displayModel = "MOONDROP MD-QT-072",
            matchNames = listOf("md-qt-072", "mdqt072"),
            vendorId = VID_MOONDROP,
            productId = PID_SPV_VENDOR_EP0,
            capabilities = UsbCapabilities.SPV_MD_QT_072,
        ),

        // ── Official Moondrop Comture USB DACs ──
        UsbAudioProduct(
            keyword = "DAWN PRO",
            displayModel = "MOONDROP DAWN PRO",
            matchNames = listOf("dawn pro", "dawnpro"),
            capabilities = UsbCapabilities.COMTURE_DAC,
        ),
        UsbAudioProduct(
            keyword = "DAWN 4.4",
            displayModel = "MOONDROP DAWN 4.4",
            matchNames = listOf("dawn 4.4", "dawn4.4"),
            capabilities = UsbCapabilities.COMTURE_DAC,
        ),
        UsbAudioProduct(
            keyword = "DAWN 3.5",
            displayModel = "MOONDROP DAWN 3.5",
            matchNames = listOf("dawn 3.5", "dawn3.5"),
            capabilities = UsbCapabilities.COMTURE_DAC,
        ),
        UsbAudioProduct(
            keyword = "MOONRIVER 2 TI",
            displayModel = "MOONDROP Moonriver2 Ti",
            matchNames = listOf("moonriver2 ti", "moonriver 2 ti", "moonriver2"),
            capabilities = UsbCapabilities.COMTURE_DAC,
        ),

        // ── Official Moondrop Jiu / CDSP 5-band USB DSP ──
        UsbAudioProduct(
            keyword = "CHU2 DSP",
            displayModel = "MOONDROP CHU2 DSP",
            matchNames = listOf("chu2 dsp", "chu ii dsp", "chu 2 dsp", "chu2-dsp"),
            vendorId = VID_CHU2_DSP,
            productId = PID_CHU2_DSP,
            capabilities = UsbCapabilities.JIU_DSP,
            originalCurvePath = "peq-config-file/1i448vja_qozt0j9npr0g竹2 4195.txt",
        ),
        UsbAudioProduct(
            keyword = "CDSP",
            displayModel = "MOONDROP CDSP",
            matchNames = listOf("moondrop cdsp", "cdsp"),
            capabilities = UsbCapabilities.JIU_DSP,
        ),
        UsbAudioProduct(
            keyword = "JIU",
            displayModel = "MOONDROP JIU",
            matchNames = listOf("moondrop jiu", "jiu"),
            capabilities = UsbCapabilities.JIU_DSP,
        ),
        UsbAudioProduct(
            keyword = "OLD FASHIONED",
            displayModel = "Moondrop Old Fashioned",
            matchNames = listOf("old fashioned"),
            vendorId = VID_MOONDROP,
            productId = 0x0122,
            capabilities = UsbCapabilities.JIU_DSP,
            originalCurvePath = "peq-config-file/Ico7M3b8skode3vhfi2df.txt",
        ),

        // ── Official Moondrop Synopsys / Conexant Freeman3 9-band USB DSP ──
        UsbAudioProduct(
            keyword = "ECHO-B",
            displayModel = "MOONDROP ECHO-B",
            matchNames = listOf("echo-b", "echo b"),
            capabilities = UsbCapabilities.SYNOPSYS_FREEMAN3,
        ),
        UsbAudioProduct(
            keyword = "FREEDSP",
            displayModel = "MOONDROP FreeDSP",
            matchNames = listOf("freedsp", "free dsp"),
            capabilities = UsbCapabilities.SYNOPSYS_FREEMAN3,
        ),
        UsbAudioProduct(
            keyword = "MAY",
            displayModel = "MOONDROP MAY",
            matchNames = listOf("moondrop may", "may"),
            capabilities = UsbCapabilities.SYNOPSYS_FREEMAN3,
            originalCurvePath = "peq-config-file/3FSOZOLLnm4B-QiOrtGnQ梅 清泉套 3.5mm BK4195.txt",
        ),
        UsbAudioProduct(
            keyword = "DUSK-SP",
            displayModel = "MOONDROP DUSK-SP",
            matchNames = listOf("dusk-sp", "dusk sp", "dusk"),
            capabilities = UsbCapabilities.SYNOPSYS_FREEMAN3,
            originalCurvePath = "peq-config-file/AGjipaE2fSWKq8KY2-XIZdusk4195 dsp默认.txt",
        ),
        UsbAudioProduct(
            keyword = "STARLIGHT",
            displayModel = "MOONDROP Starlight",
            matchNames = listOf("starlight"),
            capabilities = UsbCapabilities.SYNOPSYS_FREEMAN3,
        ),
        UsbAudioProduct(
            keyword = "CLICK",
            displayModel = "MOONDROP Click",
            matchNames = listOf("moondrop click", "click"),
            capabilities = UsbCapabilities.SYNOPSYS_FREEMAN3.copy(bandCount = 5),
        ),
    )

    private val KNOWN_USB_VENDORS: Set<Int> = (
        listOf(VID_MOONDROP, VID_CHU2_DSP, VID_COMTURE, VID_CONEXANT, VID_WALKPLAY) +
            USB_PRODUCTS.mapNotNull { it.vendorId }
        ).toSet()

    private fun normalizeUsbName(raw: String?): String =
        raw?.lowercase()?.replace(Regex("[^a-z0-9.]+"), " ")?.trim().orEmpty()

    fun resolveUsbProduct(device: UsbDevice?): UsbAudioProduct? {
        if (device == null) return null
        return resolveUsbProduct(
            vendorId = device.vendorId,
            productId = device.productId,
            productName = device.productName,
            manufacturerName = device.manufacturerName,
        )
    }

    fun resolveUsbProduct(
        vendorId: Int,
        productId: Int,
        productName: String? = null,
        manufacturerName: String? = null,
    ): UsbAudioProduct? {
        // 1. Exact VID + PID match
        USB_PRODUCTS.firstOrNull { it.vendorId == vendorId && it.productId == productId }?.let { return it }

        // 2. Product name match — ONLY for known Moondrop/DAC USB vendor IDs so unrelated
        //    peripherals (keyboards/mice with "click", "may", "rays", etc.) never match.
        val normProd = normalizeUsbName(productName)
        val compactProd = normProd.replace(" ", "")
        val isMoondropMfg = manufacturerName?.contains("moondrop", ignoreCase = true) == true ||
            manufacturerName?.contains("水月雨", ignoreCase = true) == true ||
            productName?.contains("moondrop", ignoreCase = true) == true

        // For shared third-party chipset VIDs (Conexant 0x0572, 0x31B2, WalkPlay 0x3302),
        // require Moondrop branding. Comture (0x2FC6) DACs often report "Comtrue"/"Savitech"
        // as manufacturerName with "DAWN PRO" / "Moonriver2 Ti" as productName, so allow
        // exact named-model matching on VID_COMTURE (unrelated models like DISCDREAM are absent).
        if (vendorId in KNOWN_USB_VENDORS && normProd.isNotEmpty() && (vendorId == VID_MOONDROP || vendorId == VID_COMTURE || isMoondropMfg)) {
            val bestByName = USB_PRODUCTS
                .mapNotNull { product ->
                    val bestLen = product.matchNames.maxOfOrNull { alias ->
                        val normAlias = normalizeUsbName(alias)
                        val compactAlias = normAlias.replace(" ", "")
                        when {
                            normProd == normAlias || compactProd == compactAlias -> normAlias.length + 100
                            normAlias.length >= 4 && (normProd.contains(normAlias) || compactProd.contains(compactAlias)) -> normAlias.length
                            normAlias == "may" && Regex("\\bmay\\b").containsMatchIn(normProd) -> 10
                            normAlias == "jiu" && Regex("\\bjiu\\b").containsMatchIn(normProd) -> 10
                            else -> -1
                        }
                    } ?: -1
                    if (bestLen > 0) product to bestLen else null
                }
                .maxByOrNull { it.second }
                ?.first
            if (bestByName != null) {
                // Guard against Synopsys PIDs matching generic names or vice versa
                return bestByName
            }
        }

        // 3. Official vendor-ID fallbacks matching the official Moondrop APK
        val rawTitle = productName?.trim().takeIf { !it.isNullOrBlank() }

        if (vendorId == VID_MOONDROP) {
            return when {
                productId in PIDS_SYNOPSYS_FREEMAN3 -> UsbAudioProduct(
                    keyword = "SYNOPSYS",
                    displayModel = rawTitle ?: "MOONDROP USB DSP",
                    matchNames = emptyList(),
                    vendorId = vendorId,
                    productId = productId,
                    capabilities = UsbCapabilities.SYNOPSYS_FREEMAN3,
                )
                productId in PIDS_JIU -> UsbAudioProduct(
                    keyword = "JIU",
                    displayModel = rawTitle ?: "MOONDROP CDSP",
                    matchNames = emptyList(),
                    vendorId = vendorId,
                    productId = productId,
                    capabilities = UsbCapabilities.JIU_DSP,
                )
                else -> UsbAudioProduct(
                    keyword = "SPV DAC",
                    displayModel = rawTitle ?: "MOONDROP USB DAC",
                    matchNames = emptyList(),
                    vendorId = vendorId,
                    productId = productId,
                    capabilities = UsbCapabilities.SPV_UNKNOWN_SAFE,
                )
            }
        }

        if (vendorId == VID_CHU2_DSP && productId in PIDS_JIU) {
            return UsbAudioProduct(
                keyword = "JIU",
                displayModel = rawTitle ?: "MOONDROP CDSP",
                matchNames = emptyList(),
                vendorId = vendorId,
                productId = productId,
                capabilities = UsbCapabilities.JIU_DSP,
            )
        }

        if (vendorId == VID_COMTURE && (isMoondropMfg || normProd.contains("dawn") || normProd.contains("moonriver"))) {
            return UsbAudioProduct(
                keyword = "COMTURE DAC",
                displayModel = rawTitle ?: "MOONDROP USB DAC",
                matchNames = emptyList(),
                vendorId = vendorId,
                productId = productId,
                capabilities = UsbCapabilities.COMTURE_DAC,
            )
        }

        if (vendorId == VID_CONEXANT && isMoondropMfg) {
            return UsbAudioProduct(
                keyword = "SYNOPSYS",
                displayModel = rawTitle ?: "MOONDROP FreeDSP",
                matchNames = emptyList(),
                vendorId = vendorId,
                productId = productId,
                capabilities = UsbCapabilities.SYNOPSYS_FREEMAN3,
            )
        }

        return null
    }

    private val USB_DEVICE_PROFILES: List<DeviceProfile> = USB_PRODUCTS.map { prod ->
        DeviceProfile(
            keyword = prod.keyword,
            displayModel = prod.displayModel,
            imageRes = prod.fallbackImageRes,
            originalCurvePath = prod.originalCurvePath,
            supportedAncModes = emptyList(),
            supportsWind = false,
            supportsGain = false,
            supportsLed = false,
            supportsSpatial = false,
            isUsbDevice = true,
            defaultBandCount = prod.bandCount.coerceAtLeast(5),
            usbCapabilities = prod.capabilities,
        )
    }

    private val BT_PROFILES: List<DeviceProfile> = listOf(
        DeviceProfile(
            keyword = "SPACE TRAVEL 2 ULTRA",
            displayModel = "MOONDROP Space Travel 2 Ultra",
            originalCurvePath = "peq-config-file/bIQUfaH5TEThzYPEo0XOn新建 文本文档.txt",
            acSetMap = mapOf(
                AncMode.NORMAL to 1,
                AncMode.ANC to 2,
                AncMode.TRANSPARENCY to 4,
                AncMode.WIND to 3,
            ),
            acGetMap = mapOf(
                0 to AncMode.NORMAL,
                1 to AncMode.ANC,
                2 to AncMode.TRANSPARENCY,
                3 to AncMode.WIND,
            ),
            supportedAncModes = listOf(AncMode.ANC, AncMode.NORMAL, AncMode.TRANSPARENCY),
            supportsWind = false,
            supportsGain = true,
            gainFeatureId = 0x0F,
            gainSetMap = mapOf(
                GainLevel.LOW to 2,
                GainLevel.MEDIUM to 1,
                GainLevel.HIGH to 0,
            ),
            supportsDualDevice = true,
            supportsDualTimeout = true,
            supportsPromptSound = true,
            supportsLdac = true,
            firmwareGates = FirmwareFeatureGates(
                minDualTimeout = "1.5.0",
                minPromptSound = "1.6.0",
                milestoneVersions = listOf("1.3.0", "1.5.0"),
            ),
        ),
        DeviceProfile(
            keyword = "SPACE TRAVEL 2",
            displayModel = "MOONDROP Space Travel 2",
            originalCurvePath = "peq-config-file/1OdHogKr-QaED6Hlw5VwOsp2.txt",
            acSetMap = mapOf(
                AncMode.NORMAL to 1,
                AncMode.ANC to 2,
                AncMode.TRANSPARENCY to 4,
                AncMode.WIND to 3,
            ),
            acGetMap = mapOf(
                0 to AncMode.NORMAL,
                1 to AncMode.ANC,
                2 to AncMode.TRANSPARENCY,
                3 to AncMode.WIND,
            ),
            supportedAncModes = listOf(AncMode.ANC, AncMode.NORMAL, AncMode.TRANSPARENCY),
            supportsWind = false,
            supportsGain = true,
            gainFeatureId = 0x0F,
            gainSetMap = mapOf(
                GainLevel.LOW to 2,
                GainLevel.MEDIUM to 1,
                GainLevel.HIGH to 0,
            ),
            supportsDualDevice = true,
            supportsDualTimeout = true,
            supportsPromptSound = true,
            firmwareGates = FirmwareFeatureGates(
                minPeq = "1.3.0",
                minDualTimeout = "1.5.0",
                minPromptSound = "1.6.0",
                milestoneVersions = listOf("1.2.0", "1.3.0", "1.5.0"),
            ),
        ),
        DeviceProfile(
            keyword = "SPACE TRAVEL",
            displayModel = "MOONDROP Space Travel",
            supportedAncModes = listOf(AncMode.ANC, AncMode.NORMAL, AncMode.TRANSPARENCY),
            supportsGain = true,
        ),
        DeviceProfile(
            keyword = "GOLDEN AGES 2",
            displayModel = "MOONDROP Golden Ages 2",
            originalCurvePath = "peq-config-file/TDSaaW5DKunaXp3QKYhxZ039.txt",
            acSetMap = mapOf(
                AncMode.NORMAL to 1,
                AncMode.ANC to 2,
                AncMode.TRANSPARENCY to 4,
                AncMode.WIND to 3,
            ),
            acGetMap = mapOf(
                0 to AncMode.NORMAL,
                1 to AncMode.ANC,
                2 to AncMode.TRANSPARENCY,
                3 to AncMode.WIND,
            ),
            supportedAncModes = listOf(AncMode.ANC, AncMode.NORMAL, AncMode.TRANSPARENCY),
            supportsWind = true,
            supportsGain = true,
            gainFeatureId = 0x0F,
            gainSetMap = mapOf(
                GainLevel.LOW to 2,
                GainLevel.MEDIUM to 1,
                GainLevel.HIGH to 0,
            ),
            supportsSpatial = true,
            supportsDualDevice = true,
            supportsDualTimeout = true,
            supportsPromptSound = true,
            supportsLhdc = true,
            supportsLdac = true,
            supportsLc3 = true,
            touchProtocol = TouchProtocol.MODERN_V2,
            prefersBleFirst = true,
            firmwareGates = FirmwareFeatureGates(
                milestoneVersions = listOf("1.1.0"),
            ),
        ),
        DeviceProfile(
            keyword = "GOLDEN AGES",
            displayModel = "MOONDROP Golden Ages",
            supportedAncModes = listOf(AncMode.ANC, AncMode.NORMAL, AncMode.TRANSPARENCY),
            supportsGain = true,
            supportsLdac = true,
            supportsLc3 = true,
            touchProtocol = TouchProtocol.LEGACY_EARBUD_V1,
            firmwareGates = FirmwareFeatureGates(
                minLdac = "1.1.0",
                minLc3 = "1.1.0",
                minPeq = "1.3.0",
                milestoneVersions = listOf("1.0.0", "1.1.0", "1.2.0", "1.3.0"),
            ),
        ),
        DeviceProfile(
            keyword = "PUDDING",
            displayModel = "MOONDROP Pudding",
            originalCurvePath = "peq-config-file/OGMRoXyGlwvZfDzDDenzo.txt",
            ancV2SetMap = mapOf(
                AncMode.NORMAL to 0,
                AncMode.ANC to 1,
                AncMode.TRANSPARENCY to 2,
                AncMode.WIND to 3,
                AncMode.ADAPTIVE to 4,
            ),
            ancV2GetMap = mapOf(
                0 to AncMode.NORMAL,
                1 to AncMode.ANC,
                2 to AncMode.TRANSPARENCY,
                3 to AncMode.WIND,
                4 to AncMode.ADAPTIVE,
            ),
            supportedAncModes = listOf(
                AncMode.ANC,
                AncMode.NORMAL,
                AncMode.TRANSPARENCY,
                AncMode.ADAPTIVE,
                AncMode.WIND,
            ),
            supportsWind = true,
            supportsGain = true,
            gainFeatureId = 0x0F,
            gainSetMap = mapOf(
                GainLevel.LOW to 2,
                GainLevel.MEDIUM to 1,
                GainLevel.HIGH to 0,
            ),
            supportsLed = true,
            ledFeatureId = 0x13,
            supportsCaseBattery = true,
            supportsDualDevice = true,
            supportsDualTimeout = true,
            supportsPromptSound = true,
            supportsLhdc = true,
            supportsPromptVoiceSwitch = true,
            supportsAncSwitchConf = true,
            supportsTouchSettings = true,
            touchFeatureId = 0x16,
            defaultBandCount = 10,
            firmwareGates = FirmwareFeatureGates(
                minDualDevice = "3.2.6",
                minDualTimeout = "3.2.6",
                minPromptSound = "3.2.6",
                minLhdc = "3.2.6",
                minAdaptiveAnc = "3.2.6",
                minTouch = "3.2.6",
                minPeq = "3.2.6",
                minPromptVoiceSwitch = "3.3.6",
                minLed = "3.5.2",
                minWindAnc = "3.5.5",
                milestoneVersions = listOf("3.0.3", "3.2.6", "3.3.6", "3.5.2", "3.5.5"),
            ),
        ),
        DeviceProfile(
            keyword = "ROBIN",
            displayModel = "MOONDROP Robin",
            originalCurvePath = "peq-config-file/nZw9gvTTcg-k_U_rbmctH默认4128.txt",
            acSetMap = mapOf(
                AncMode.ANC to 1,
                AncMode.TRANSPARENCY to 2,
            ),
            acGetMap = mapOf(
                1 to AncMode.ANC,
                2 to AncMode.TRANSPARENCY,
            ),
            supportedAncModes = listOf(AncMode.ANC, AncMode.TRANSPARENCY),
            supportsGain = true,
            supportsDualDevice = true,
            supportsLdac = true,
            supportsLc3 = true,
            supportsWearDetection = true,
            firmwareGates = FirmwareFeatureGates(
                minPeq = "1.3.0",
                milestoneVersions = listOf("1.2.1", "1.3.0"),
            ),
        ),
        DeviceProfile(
            keyword = "MOCA",
            displayModel = "MOONDROP Moca",
            supportedAncModes = listOf(AncMode.ANC, AncMode.NORMAL, AncMode.TRANSPARENCY),
            supportsWind = true,
            supportsGain = true,
            supportsLed = true,
            ledFeatureId = 0x13,
            supportsDualDevice = true,
            supportsLc3 = true,
            supportsWearDetection = true,
            firmwareGates = FirmwareFeatureGates(
                minLed = "1.1.3",
                minWearDetection = "1.1.3",
                minLc3 = "1.1.3",
                minDualDevice = "1.2.4",
                milestoneVersions = listOf("1.0.0", "1.1.3", "1.2.4"),
            ),
        ),
        DeviceProfile(
            keyword = "ULTRASONIC",
            displayModel = "MOONDROP Ultrasonic",
            supportedAncModes = listOf(AncMode.ANC, AncMode.NORMAL, AncMode.TRANSPARENCY),
            supportsGain = true,
            supportsLdac = true,
            supportsLc3 = true,
            firmwareGates = FirmwareFeatureGates(
                minPeq = "1.3.0",
                milestoneVersions = listOf("1.1.0", "1.3.0"),
            ),
        ),
        DeviceProfile(
            keyword = "EDGE 2",
            displayModel = "MOONDROP Edge 2",
            ancV2SetMap = mapOf(
                AncMode.NORMAL to 0,
                AncMode.ANC to 1,
                AncMode.TRANSPARENCY to 2,
                AncMode.WIND to 3,
                AncMode.ADAPTIVE to 4,
            ),
            ancV2GetMap = mapOf(
                0 to AncMode.NORMAL,
                1 to AncMode.ANC,
                2 to AncMode.TRANSPARENCY,
                3 to AncMode.WIND,
                4 to AncMode.ADAPTIVE,
            ),
            supportedAncModes = listOf(AncMode.ANC, AncMode.NORMAL, AncMode.TRANSPARENCY, AncMode.ADAPTIVE),
            supportsGain = true,
            supportsDualDevice = true,
            supportsDualTimeout = true,
            supportsPromptSound = true,
            supportsLhdc = true,
            supportsLdac = true,
            supportsWearDetection = true,
            isSingleBattery = true,
            firmwareGates = FirmwareFeatureGates(
                minAdaptiveAnc = "1.2.1",
                milestoneVersions = listOf("1.1.9", "1.2.1"),
            ),
        ),
        DeviceProfile(
            keyword = "EDGE",
            displayModel = "MOONDROP Edge",
            supportedAncModes = listOf(AncMode.ANC, AncMode.NORMAL, AncMode.TRANSPARENCY),
            supportsGain = true,
            supportsDualDevice = true,
            supportsDualTimeout = true,
            supportsLdac = true,
            isSingleBattery = true,
            firmwareGates = FirmwareFeatureGates(
                minDualDevice = "1.2.2",
                minPeq = "1.3.0",
                minDualTimeout = "1.4.0",
                milestoneVersions = listOf("1.1.1", "1.2.2", "1.3.0"),
            ),
        ),
        DeviceProfile(
            keyword = "SINGER HEADPHONE",
            displayModel = "SINGER HEADPHONE",
            supportedAncModes = listOf(AncMode.ANC, AncMode.NORMAL, AncMode.TRANSPARENCY),
            supportsGain = true,
            supportsLdac = true,
            isSingleBattery = true,
        ),
        DeviceProfile(
            keyword = "BIANCA:STIGMATA",
            displayModel = "BIANCA:STIGMATA",
            supportedAncModes = listOf(AncMode.ANC, AncMode.NORMAL, AncMode.TRANSPARENCY),
            supportsGain = true,
            supportsLdac = true,
            isSingleBattery = true,
            firmwareGates = FirmwareFeatureGates(
                minLdac = "1.2.1",
                milestoneVersions = listOf("1.1.1"),
            ),
        ),
        DeviceProfile(
            keyword = "NICOLE REEYN",
            displayModel = "Nicole Reeyn",
            originalCurvePath = "freq-response-file/hdDk9OgA2ccd4l5pUqKEA.txt",
            ancV2SetMap = mapOf(
                AncMode.NORMAL to 0,
                AncMode.ANC to 1,
                AncMode.TRANSPARENCY to 2,
                AncMode.WIND to 3,
                AncMode.ADAPTIVE to 4,
            ),
            ancV2GetMap = mapOf(
                0 to AncMode.NORMAL,
                1 to AncMode.ANC,
                2 to AncMode.TRANSPARENCY,
                3 to AncMode.WIND,
                4 to AncMode.ADAPTIVE,
            ),
            supportedAncModes = listOf(AncMode.ANC, AncMode.NORMAL, AncMode.TRANSPARENCY, AncMode.ADAPTIVE),
            supportsGain = true,
            supportsDualDevice = true,
            supportsDualTimeout = true,
            supportsPromptSound = true,
            supportsLhdc = true,
            supportsLdac = true,
            supportsWearDetection = true,
            isSingleBattery = true,
            firmwareGates = FirmwareFeatureGates(
                milestoneVersions = listOf("1.3.1"),
            ),
        ),
        DeviceProfile(
            keyword = "MM3A",
            displayModel = "MOONDROP MM3A",
            originalCurvePath = "freq-response-file/uWXLfdybbi00Q90ZTYmDL.txt",
            supportedAncModes = emptyList(),
            supportsGain = false,
            supportsLed = true,
            supportsPromptSound = true,
            supportsLdac = true,
            isSpeaker = true,
            defaultBandCount = 8,
            firmwareGates = FirmwareFeatureGates(
                milestoneVersions = listOf("1.2.2"),
            ),
        ),
        DeviceProfile(
            keyword = "SPARXIE",
            displayModel = "MOONDROP Sparxie",
            ancV2SetMap = mapOf(
                AncMode.NORMAL to 0,
                AncMode.ANC to 1,
                AncMode.TRANSPARENCY to 2,
                AncMode.WIND to 3,
                AncMode.ADAPTIVE to 4,
            ),
            ancV2GetMap = mapOf(
                0 to AncMode.NORMAL,
                1 to AncMode.ANC,
                2 to AncMode.TRANSPARENCY,
                3 to AncMode.WIND,
                4 to AncMode.ADAPTIVE,
            ),
            supportedAncModes = listOf(
                AncMode.ANC,
                AncMode.NORMAL,
                AncMode.TRANSPARENCY,
                AncMode.ADAPTIVE,
                AncMode.WIND,
            ),
            supportsWind = true,
            supportsGain = true,
            gainFeatureId = 0x0F,
            gainSetMap = mapOf(
                GainLevel.LOW to 2,
                GainLevel.MEDIUM to 1,
                GainLevel.HIGH to 0,
            ),
            supportsLed = false,
            supportsCaseBattery = true,
            supportsDualDevice = true,
            supportsDualTimeout = true,
            supportsPromptSound = true,
            supportsLhdc = true,
            supportsLc3 = true,
            ancSwitchFeatureId = 0x21,
            defaultBandCount = 10,
        ),
        DeviceProfile(
            keyword = "MIRAGE",
            displayModel = "MOONDROP MIRAGE",
            originalCurvePath = "freq-response-file/qBzhGPB6tda3NQefVNkZ9.txt",
            ancV2SetMap = mapOf(
                AncMode.NORMAL to 0,
                AncMode.ANC to 1,
                AncMode.TRANSPARENCY to 2,
                AncMode.WIND to 3,
                AncMode.ADAPTIVE to 4,
            ),
            ancV2GetMap = mapOf(
                0 to AncMode.NORMAL,
                1 to AncMode.ANC,
                2 to AncMode.TRANSPARENCY,
                3 to AncMode.WIND,
                4 to AncMode.ADAPTIVE,
            ),
            supportedAncModes = listOf(
                AncMode.ANC,
                AncMode.NORMAL,
                AncMode.TRANSPARENCY,
                AncMode.ADAPTIVE,
                AncMode.WIND,
            ),
            supportsWind = true,
            supportsGain = true,
            gainFeatureId = 0x0F,
            gainSetMap = mapOf(
                GainLevel.LOW to 2,
                GainLevel.MEDIUM to 1,
                GainLevel.HIGH to 0,
            ),
            supportsLed = true,
            ledFeatureId = 0x13,
            supportsCaseBattery = true,
            supportsDualDevice = true,
            supportsDualTimeout = true,
            supportsPromptSound = true,
            supportsLhdc = true,
            defaultBandCount = 10,
        ),
        DeviceProfile(
            keyword = "DOTS",
            displayModel = "MOONDROP Dots",
            originalCurvePath = "freq-response-file/o2U3XQnrYtZO2kMOrPZDl.txt",
            ancV2SetMap = mapOf(
                AncMode.NORMAL to 0,
                AncMode.ANC to 1,
                AncMode.TRANSPARENCY to 2,
                AncMode.WIND to 3,
                AncMode.ADAPTIVE to 4,
            ),
            ancV2GetMap = mapOf(
                0 to AncMode.NORMAL,
                1 to AncMode.ANC,
                2 to AncMode.TRANSPARENCY,
                3 to AncMode.WIND,
                4 to AncMode.ADAPTIVE,
            ),
            supportedAncModes = listOf(
                AncMode.ANC,
                AncMode.NORMAL,
                AncMode.TRANSPARENCY,
                AncMode.ADAPTIVE,
                AncMode.WIND,
            ),
            supportsWind = true,
            supportsGain = true,
            gainFeatureId = 0x0F,
            gainSetMap = mapOf(
                GainLevel.LOW to 2,
                GainLevel.MEDIUM to 1,
                GainLevel.HIGH to 0,
            ),
            supportsLed = false,
            supportsCaseBattery = true,
            supportsDualDevice = true,
            supportsDualTimeout = true,
            supportsPromptSound = true,
            supportsLhdc = true,
            supportsLc3 = true,
            ancSwitchFeatureId = 0x21,
            defaultBandCount = 10,
        ),
        DeviceProfile(
            keyword = "THE GARDEN",
            displayModel = "MOONDROP The Garden",
            originalCurvePath = "freq-response-file/puSvob_LagVvsRsyrQwce.txt",
            ancV2SetMap = mapOf(
                AncMode.NORMAL to 0,
                AncMode.ANC to 1,
                AncMode.TRANSPARENCY to 2,
                AncMode.WIND to 3,
                AncMode.ADAPTIVE to 4,
            ),
            ancV2GetMap = mapOf(
                0 to AncMode.NORMAL,
                1 to AncMode.ANC,
                2 to AncMode.TRANSPARENCY,
                3 to AncMode.WIND,
                4 to AncMode.ADAPTIVE,
            ),
            supportedAncModes = listOf(AncMode.ANC, AncMode.NORMAL, AncMode.TRANSPARENCY, AncMode.ADAPTIVE),
            supportsGain = true,
            supportsDualDevice = true,
            supportsDualTimeout = true,
            supportsPromptSound = true,
            supportsPromptVoiceSwitch = true,
            supportsLhdc = true,
            supportsLdac = true,
            supportsLc3 = true,
            supportsWearDetection = true,
            touchProtocol = TouchProtocol.MODERN_V2,
            defaultBandCount = 10,
            // Airoha chipset (official chipType="airoha"): uses clean-room AirohaPeqCodec (cmd 0x06 chunks + 0x07 metadata)
            usesAirohaPeq = true,
        ),
        DeviceProfile(
            keyword = "EVO 2",
            displayModel = "MOONDROP EVO 2",
            supportedAncModes = listOf(AncMode.ANC, AncMode.NORMAL, AncMode.TRANSPARENCY),
            supportsGain = true,
            supportsDualDevice = true,
            supportsDualTimeout = true,
            supportsPromptSound = true,
            supportsLhdc = true,
            supportsLdac = true,
            supportsLc3 = true,
            hidesSingleTapTouch = true,
            touchProtocol = TouchProtocol.MODERN_V2,
            defaultBandCount = 10,
            firmwareGates = FirmwareFeatureGates(
                milestoneVersions = listOf("1.1.0"),
            ),
        ),
        DeviceProfile(
            keyword = "KLUKAI",
            displayModel = "H.I.D.E.404_Klukai",
            originalCurvePath = "peq-config-file/-NtizhqB7wJj-Oe7LbjbR.txt",
            acSetMap = mapOf(
                AncMode.NORMAL to 1,
                AncMode.ANC to 2,
                AncMode.TRANSPARENCY to 4,
                AncMode.WIND to 3,
            ),
            acGetMap = mapOf(
                0 to AncMode.NORMAL,
                1 to AncMode.ANC,
                2 to AncMode.TRANSPARENCY,
                3 to AncMode.WIND,
            ),
            supportedAncModes = listOf(AncMode.ANC, AncMode.NORMAL, AncMode.TRANSPARENCY),
            supportsGain = true,
            gainFeatureId = 0x0F,
            gainSetMap = mapOf(
                GainLevel.LOW to 2,
                GainLevel.MEDIUM to 1,
                GainLevel.HIGH to 0,
            ),
            supportsDualDevice = true,
            supportsDualTimeout = true,
            supportsPromptSound = true,
            supportsLdac = true,
        ),
        DeviceProfile(
            keyword = "YASUNO KIYONO",
            displayModel = "MOONDROP x YASUNO KIYONO",
            supportedAncModes = listOf(AncMode.ANC, AncMode.NORMAL, AncMode.TRANSPARENCY),
            supportsGain = true,
            supportsLdac = true,
            supportsLc3 = true,
        ),
        DeviceProfile(
            keyword = "SPACE FORCE",
            displayModel = "Space Force",
            supportedAncModes = listOf(AncMode.ANC, AncMode.NORMAL, AncMode.TRANSPARENCY),
            supportsGain = true,
        ),
        DeviceProfile(
            keyword = "MOON TRAVEL",
            displayModel = "MOONDROP MOON TRAVEL",
            supportedAncModes = listOf(AncMode.ANC, AncMode.NORMAL, AncMode.TRANSPARENCY),
            supportsGain = true,
        ),
        DeviceProfile(
            keyword = "GRAY RAVEN",
            displayModel = "PUNISHING:GRAY RAVEN",
            supportedAncModes = listOf(AncMode.ANC, AncMode.NORMAL, AncMode.TRANSPARENCY),
            supportsGain = true,
        ),
        DeviceProfile(
            keyword = "SUSANOO",
            displayModel = "SUSANOO TWS",
            supportedAncModes = listOf(AncMode.ANC, AncMode.NORMAL, AncMode.TRANSPARENCY),
            supportsGain = true,
        ),
        DeviceProfile(
            keyword = "LAPLACE-OBA",
            displayModel = "LAPLACE-OBA-II",
            originalCurvePath = "peq-config-file/5bBb6EYQ63aKgKMeV5xac.txt",
            supportedAncModes = emptyList(),
            supportsGain = true,
            supportsDualDevice = true,
            supportsDualTimeout = true,
            supportsPromptSound = true,
            supportsDynamicBass = true,
            firmwareGates = FirmwareFeatureGates(
                minDynamicBass = "1.6.5",
                minDualTimeout = "1.6.5",
                minPromptSound = "1.6.5",
                milestoneVersions = listOf("1.5.0"),
            ),
        ),
        DeviceProfile(
            keyword = "ZZZ-ANGELS",
            displayModel = "ZZZ-ANGELS-OWS",
            originalCurvePath = "freq-response-file/CSzoMAJZCERKJ1AJ-gODC.txt",
            supportedAncModes = emptyList(),
            supportsGain = true,
            supportsDualDevice = true,
            supportsDualTimeout = true,
            supportsPromptSound = true,
            supportsLhdc = true,
            supportsLc3 = true,
            supportsDynamicBass = true,
            hidesSingleTapTouch = true,
            touchProtocol = TouchProtocol.MODERN_V2,
            firmwareGates = FirmwareFeatureGates(
                milestoneVersions = listOf("1.1.0"),
            ),
        ),
        DeviceProfile(
            keyword = "LITTLEWHITE",
            displayModel = "MOONDROP littlewhite",
            supportedAncModes = emptyList(),
            supportsGain = true,
            isSingleBattery = true,
            firmwareGates = FirmwareFeatureGates(
                milestoneVersions = listOf("1.1.4", "1.1.6"),
            ),
        ),
        DeviceProfile(
            keyword = "VOYAGER",
            displayModel = "MOONDROP Voyager",
            originalCurvePath = "peq-config-file/Ut3sEcUavzZrDp8G__fJWCHU_c.txt",
            supportedAncModes = emptyList(),
            supportsGain = true,
            isSingleBattery = true,
            firmwareGates = FirmwareFeatureGates(
                milestoneVersions = listOf("1.1.5"),
            ),
        ),
        DeviceProfile(
            keyword = "ALICE",
            displayModel = "Moondrop Alice",
            supportedAncModes = emptyList(),
            supportsGain = true,
            supportsTouchSettings = false,
            firmwareGates = FirmwareFeatureGates(
                milestoneVersions = listOf("1.2.0", "2.0.1"),
            ),
        ),
        DeviceProfile(
            keyword = "SPARKS",
            displayModel = "Moondrop Sparks",
            supportedAncModes = emptyList(),
            supportsGain = true,
            supportsTouchSettings = false,
            firmwareGates = FirmwareFeatureGates(
                milestoneVersions = listOf("1.1.2", "1.1.9"),
            ),
        ),
        DeviceProfile(
            keyword = "NEKOCAKE",
            displayModel = "MOONDROP Nekocake",
            supportedAncModes = listOf(AncMode.ANC, AncMode.NORMAL, AncMode.TRANSPARENCY),
            supportsGain = true,
        ),
        DeviceProfile(
            keyword = "PILL",
            displayModel = "MOONDROP Pill",
            supportedAncModes = emptyList(),
            supportsGain = true,
            supportsDualDevice = true,
            supportsDualTimeout = true,
            supportsPromptSound = true,
            firmwareGates = FirmwareFeatureGates(
                minTouch = "1.2.0",
                minPeq = "1.3.0",
                minDualTimeout = "1.6.0",
                minPromptSound = "1.6.0",
                milestoneVersions = listOf("1.1.0", "1.2.0", "1.3.0", "1.5.0"),
            ),
        ),
        DeviceProfile(
            keyword = "BLOCK",
            displayModel = "MOONDROP Block",
            supportedAncModes = emptyList(),
            supportsGain = false,
            supportsTouchSettings = false,
        ),
        DeviceProfile(
            keyword = "U.C.T.S",
            displayModel = "MOONDROP U.C.T.S",
            supportedAncModes = emptyList(),
            supportsGain = false,
            supportsDualDevice = true,
            supportsDualTimeout = true,
            supportsPromptSound = true,
            supportsLhdc = true,
            supportsLc3 = true,
            supportsDynamicBass = true,
            hidesSingleTapTouch = true,
            prefersBleFirst = true,
            touchProtocol = TouchProtocol.MODERN_V2,
            firmwareGates = FirmwareFeatureGates(
                milestoneVersions = listOf("1.2.0", "1.3.0"),
            ),
        ),
    )

    private val PROFILES: List<DeviceProfile> = BT_PROFILES + USB_DEVICE_PROFILES

    val DEFAULT = DeviceProfile(
        keyword = "MOONDROP",
        displayModel = "MOONDROP Earbuds",
        supportsDualDevice = true,
        supportsDualTimeout = true,
        supportsPromptSound = true,
    )

    private val AMBIGUOUS_SHORT_KEYWORDS = setOf(
        "edge",
        "block",
        "pill",
        "alice",
        "robin",
        "dots",
        "rays",
        "may",
        "click",
        "moca",
        "sparks",
        "singer",
        "voyager",
        "evo 2",
    )

    private val EXACT_AMBIGUOUS_BT_NAMES = setOf(
        "edge",
        "edge 2",
        "edge2",
        "moondropedge2",
        "block",
        "pill",
        "pill gotoh hitori",
        "pill yamada ryo",
        "pill kita ikuyo",
        "pill ijichi nijika",
        "pandaer open air pill",
        "alice",
        "robin",
        "robin's earphones",
        "robins earphones",
        "dots",
        "rays",
        "x ag rays",
        "ag rays",
        "may",
        "click",
        "moca",
        "me 163 komet moca",
        "sparks",
        "singer",
        "singer headphone",
        "voyager",
        "evo 2",
        "evo2",
    )

    private val UNAMBIGUOUS_KEYWORDS = listOf(
        "space travel",
        "space force",
        "moon travel",
        "golden ages",
        "nekocake",
        "ultrasonic",
        "singer headphone",
        "bianca:stigmata",
        "nicole reeyn",
        "mm3a",
        "pudding",
        "u.c.t.s",
        "evo 2",
        "the garden",
        "sparxie",
        "mirage",
        "klukai",
        "susanoo",
        "gray raven",
        "yasuno kiyono",
        "laplace-oba",
        "zzz-angels",
        "littlewhite",
        "voyager",
        "echo-a",
        "echo a",
        "echo-b",
        "echo-bp",
        "dawn pro",
        "dawn 4.4",
        "dawn 3.5",
        "moonriver",
        "discdream",
        "freedsp",
        "chu2 dsp",
        "cdsp",
        "marigold",
        "dha15",
    )

    private fun hasWordToken(normalizedTokens: String, token: String): Boolean {
        val pattern = "(?:^| )${Regex.escape(token)}(?:$| )"
        return Regex(pattern).containsMatchIn(normalizedTokens)
    }

    fun isMoondropDevice(name: String?): Boolean {
        if (name.isNullOrBlank()) return false
        val normalized = name.trim().lowercase().replace(Regex("\\s+"), " ")
        if (normalized.contains("moondrop") || normalized.contains("水月雨")) {
            return true
        }
        if (normalized in EXACT_AMBIGUOUS_BT_NAMES) {
            return true
        }
        val normalizedTokens = normalized.replace(Regex("[^a-z0-9\\u4e00-\\u9fff]+"), " ").trim()
        return UNAMBIGUOUS_KEYWORDS.any { kw ->
            if (kw.length <= 4) {
                hasWordToken(normalizedTokens, kw)
            } else {
                normalized.contains(kw)
            }
        }
    }

    private fun matchProfileList(profiles: List<DeviceProfile>, deviceName: String?): DeviceProfile? {
        val raw = deviceName?.trim().orEmpty()
        if (raw.isEmpty()) return null
        val upper = raw.uppercase()
        val normalizedLower = raw.lowercase().replace(Regex("\\s+"), " ")
        val hasBrand = normalizedLower.contains("moondrop") || normalizedLower.contains("水月雨")
        val normalizedTokens = normalizedLower.replace(Regex("[^a-z0-9\\u4e00-\\u9fff]+"), " ").trim()
        val compact = upper.replace(Regex("[^A-Z0-9]+"), "")
        return profiles.firstOrNull { profile ->
            val lowerKw = profile.keyword.lowercase()
            when {
                lowerKw in AMBIGUOUS_SHORT_KEYWORDS -> {
                    val tokenMatch = hasWordToken(normalizedTokens, lowerKw)
                    tokenMatch && (hasBrand || normalizedLower in EXACT_AMBIGUOUS_BT_NAMES)
                }
                lowerKw == "edge 2" -> {
                    (hasWordToken(normalizedTokens, "edge 2") && (hasBrand || normalizedLower == "edge 2")) ||
                        compact == "EDGE2" ||
                        compact == "MOONDROPEDGE2" ||
                        (hasBrand && compact.contains("EDGE2"))
                }
                lowerKw == "singer headphone" -> {
                    upper.contains(profile.keyword) ||
                        compact.contains("SINGERHEADPHONE") ||
                        (hasWordToken(normalizedTokens, "singer") && (hasBrand || normalizedLower == "singer"))
                }
                else -> {
                    upper.contains(profile.keyword) ||
                        (profile.keyword.length >= 4 && compact.contains(profile.keyword.replace(Regex("[^A-Z0-9]+"), "")))
                }
            }
        }
    }

    /**
     * Strict Bluetooth-only Moondrop match for passive BLE nearby discovery.
     * Matches catalog Bluetooth models (including clear-text BLE names like "Space Travel 2")
     * or explicit MOONDROP/水月雨 brand names while excluding USB-only DAC products.
     */
    fun isMoondropBtDevice(name: String?): Boolean {
        if (name.isNullOrBlank()) return false
        if (matchProfileList(BT_PROFILES, name) != null) return true
        val normalized = name.trim().lowercase().replace(Regex("\\s+"), " ")
        if (normalized.contains("moondrop") || normalized.contains("水月雨")) {
            val anyMatch = matchProfileList(PROFILES, name)
            return anyMatch == null || !anyMatch.isUsbDevice
        }
        return false
    }

    /** Resolves Bluetooth devices strictly against [BT_PROFILES] so short USB DAC names never collide. */
    fun resolveBt(deviceName: String?): DeviceProfile =
        matchProfileList(BT_PROFILES, deviceName) ?: DEFAULT

    fun resolve(deviceName: String?): DeviceProfile =
        matchProfileList(PROFILES, deviceName) ?: DEFAULT
}
