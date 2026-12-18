package com.reiux.moonpair.bluetooth

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.reiux.moonpair.BuildConfig
import com.reiux.moonpair.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

enum class AncMode(val label: String, val gaiaV2Value: Byte, @StringRes val labelRes: Int) {
    ANC("ANC", 0x01, R.string.anc_anc),
    NORMAL("Normal", 0x00, R.string.anc_normal),
    TRANSPARENCY("Transparency", 0x02, R.string.anc_transparency),
    WIND("Wind", 0x03, R.string.anc_wind),
    ADAPTIVE("Adaptive", 0x04, R.string.anc_adaptive),
}

enum class GainLevel(val label: String, @StringRes val labelRes: Int) {
    LOW("Low", R.string.gain_low),
    MEDIUM("Medium", R.string.gain_medium),
    HIGH("High", R.string.gain_high),
}

enum class ProtocolType(val label: String) {
    UNKNOWN("Detecting"),
    SYSTEM_BT("Android BT"),
    GAIA_RFCOMM("GAIA SPP"),
    GAIA_BLE("GAIA BLE"),
    USB_HID("USB-C HID"),
    USB_COMTURE("USB-C Comture"),
    USB_SPV("USB-C SPV"),
    USB_JIU("USB-C Jiu DSP"),
    USB_SYNOPSYS("USB-C Synopsys"),
}

enum class DacFilterMode(
    val wireCode: Int,
    val shortName: String,
    val subtitle: String,
    val description: String,
    @StringRes val subtitleRes: Int,
    @StringRes val descriptionRes: Int,
) {
    FAST_LL(1, "FAST-LL", "Fast · Low Latency", "Warm, smooth roll-off suited for vocals", R.string.filter_fast_ll_title, R.string.filter_fast_ll_desc),
    FAST_PC(2, "FAST-PC", "Fast · Phase Comp", "Tight, punchy response for rhythmic tracks", R.string.filter_fast_pc_title, R.string.filter_fast_pc_desc),
    SLOW_LL(3, "SLOW-LL", "Slow · Low Latency", "Open, gentle roll-off for acoustic and live recordings", R.string.filter_slow_ll_title, R.string.filter_slow_ll_desc),
    SLOW_PC(4, "SLOW-PC", "Slow · Phase Comp", "Clean, neutral sound for critical listening", R.string.filter_slow_pc_title, R.string.filter_slow_pc_desc),
    NON_OS(5, "NON OS", "Non-Oversampling", "Bypasses digital oversampling for direct playback", R.string.filter_nos_title, R.string.filter_nos_desc);

    /** Comture DACs encode filters 0..4 instead of 1..5. */
    val comtureWireCode: Int get() = wireCode - 1

    companion object {
        fun fromWire(code: Int): DacFilterMode? = entries.firstOrNull { it.wireCode == code }
        fun fromComtureWire(code: Int): DacFilterMode? = entries.firstOrNull { it.comtureWireCode == code }
    }
}

enum class ComtureLedMode(
    val wireCode: Int,
    val shortLabel: String,
    val description: String,
    @StringRes val labelRes: Int,
    @StringRes val descriptionRes: Int,
) {
    ALWAYS_ON(0, "Always On", "Indicator light stays on", R.string.led_always_on, R.string.led_always_on_desc),
    OFF_AUTO_ON(1, "Auto-On", "Off now; turns back on next time it connects", R.string.led_auto_on, R.string.led_auto_on_desc),
    ALWAYS_OFF(2, "Always Off", "Indicator light stays off", R.string.led_always_off, R.string.led_always_off_desc);

    companion object {
        fun fromWire(code: Int): ComtureLedMode? = entries.firstOrNull { it.wireCode == code }
    }
}

enum class TouchProtocol {
    LEGACY_EARBUD_V1, // GAIA F_EARBUD (0x01) cmd 0x01/0x02/0x03 — Space Travel 2, Robin, Moca, Pill, etc.
    MODERN_V2,        // GAIA F_TOUCHV2 (0x16) cmd 0x01/0x02/0x03 — Pudding, Mirage, Dots, Sparxie, Golden Ages 2, etc.
    MODERN_V3,        // GAIA F_TOUCHV3 (0x1A) cmd 0x01/0x02/0x03 (7-byte)
    MODERN_V4,        // GAIA F_TOUCHV4 (0x1F) cmd 0x03/0x04/0x05 (5-byte, 0..7)
}

enum class LegacyTouchGesture(val code: Int, @StringRes val labelRes: Int) {
    UNDEFINED(0, R.string.touch_action_undefined),
    SINGLE_CLICK(1, R.string.touch_gesture_single),
    DOUBLE_CLICK(2, R.string.touch_gesture_double),
    TRIPLE_CLICK(3, R.string.touch_gesture_triple),
    LONG_PRESS_1S(4, R.string.touch_gesture_long_1s),
    LONG_PRESS_3S(5, R.string.touch_gesture_long_3s);

    companion object {
        fun fromCode(code: Int): LegacyTouchGesture = entries.firstOrNull { it.code == (code and 0x0F) } ?: UNDEFINED
    }
}

enum class LegacyTouchEar(val mask: Int, @StringRes val tagRes: Int) {
    LEFT(0x10, R.string.touch_side_left_tag),
    RIGHT(0x20, R.string.touch_side_right_tag),
    BOTH(0x30, R.string.touch_side_either_tag);

    companion object {
        fun fromByte(raw: Int): LegacyTouchEar = when (raw and 0xF0) {
            0x10 -> LEFT
            0x20 -> RIGHT
            else -> BOTH
        }
    }
}

enum class LegacyTouchSlot(val index: Int, @StringRes val labelRes: Int) {
    PLAY_PAUSE(0, R.string.touch_action_play_pause),
    PREVIOUS(1, R.string.touch_action_previous),
    NEXT(2, R.string.touch_action_next),
    VOLUME_UP(3, R.string.touch_action_volume_up),
    VOLUME_DOWN(4, R.string.touch_action_volume_down),
    ANSWER_END_CALL(5, R.string.touch_action_call),
    DECLINE_CALL(6, R.string.touch_action_decline_call),
    START_VA(7, R.string.touch_action_start_va),
    CLOSE_VA(8, R.string.touch_action_close_va),
    ENABLE_ANC(9, R.string.touch_action_enable_anc),
    DISABLE_ANC(10, R.string.touch_action_disable_anc);
}

data class LegacyTouchEntry(
    val slot: LegacyTouchSlot,
    val ear: LegacyTouchEar,
    val gesture: LegacyTouchGesture,
) {
    fun toWireByte(): Byte = ((ear.mask and 0xF0) or (gesture.code and 0x0F)).toByte()
}

data class LegacyTouchConfig(
    val enabled: Boolean = true,
    val entries: List<LegacyTouchEntry> = defaultEntries(),
) {
    fun withGesture(slot: LegacyTouchSlot, gesture: LegacyTouchGesture): LegacyTouchConfig =
        copy(entries = entries.map { if (it.slot == slot) it.copy(gesture = gesture) else it })

    fun withEntry(slot: LegacyTouchSlot, ear: LegacyTouchEar, gesture: LegacyTouchGesture): LegacyTouchConfig =
        copy(entries = entries.map { if (it.slot == slot) it.copy(ear = ear, gesture = gesture) else it })

    fun toSetPayload(): ByteArray {
        val out = ByteArray(1 + entries.size)
        out[0] = if (enabled) 0x01 else 0x00
        entries.forEachIndexed { idx, e -> out[idx + 1] = e.toWireByte() }
        return out
    }

    companion object {
        fun defaultEntries(): List<LegacyTouchEntry> = listOf(
            LegacyTouchEntry(LegacyTouchSlot.PLAY_PAUSE, LegacyTouchEar.BOTH, LegacyTouchGesture.SINGLE_CLICK),
            LegacyTouchEntry(LegacyTouchSlot.PREVIOUS, LegacyTouchEar.LEFT, LegacyTouchGesture.DOUBLE_CLICK),
            LegacyTouchEntry(LegacyTouchSlot.NEXT, LegacyTouchEar.RIGHT, LegacyTouchGesture.DOUBLE_CLICK),
            LegacyTouchEntry(LegacyTouchSlot.VOLUME_UP, LegacyTouchEar.BOTH, LegacyTouchGesture.UNDEFINED),
            LegacyTouchEntry(LegacyTouchSlot.VOLUME_DOWN, LegacyTouchEar.BOTH, LegacyTouchGesture.UNDEFINED),
            LegacyTouchEntry(LegacyTouchSlot.ANSWER_END_CALL, LegacyTouchEar.BOTH, LegacyTouchGesture.SINGLE_CLICK),
            LegacyTouchEntry(LegacyTouchSlot.DECLINE_CALL, LegacyTouchEar.BOTH, LegacyTouchGesture.LONG_PRESS_3S),
            LegacyTouchEntry(LegacyTouchSlot.START_VA, LegacyTouchEar.BOTH, LegacyTouchGesture.TRIPLE_CLICK),
            LegacyTouchEntry(LegacyTouchSlot.CLOSE_VA, LegacyTouchEar.BOTH, LegacyTouchGesture.TRIPLE_CLICK),
            LegacyTouchEntry(LegacyTouchSlot.ENABLE_ANC, LegacyTouchEar.BOTH, LegacyTouchGesture.LONG_PRESS_3S),
            LegacyTouchEntry(LegacyTouchSlot.DISABLE_ANC, LegacyTouchEar.BOTH, LegacyTouchGesture.LONG_PRESS_3S),
        )

        /** Parses GET_CURRENT_BUTTON_ACTION (cmd 0x02): [enabled, slot_0, ..., slot_N-1]. */
        fun fromCurrentPayload(payload: ByteArray): LegacyTouchConfig? {
            if (payload.size < 2) return null
            val enabled = (payload[0].toInt() and 0xFF) != 0
            val slots = parseSlotBytes(payload.copyOfRange(1, payload.size))
            return LegacyTouchConfig(enabled = enabled, entries = slots)
        }

        /** Parses GET_DEFAULT_BUTTON_ACTION (cmd 0x01): [slot_0, ..., slot_N-1] (no enabled byte). */
        fun fromDefaultPayload(payload: ByteArray): LegacyTouchConfig? {
            if (payload.isEmpty()) return null
            return LegacyTouchConfig(enabled = true, entries = parseSlotBytes(payload))
        }

        private fun parseSlotBytes(slotBytes: ByteArray): List<LegacyTouchEntry> {
            val allSlots = LegacyTouchSlot.entries
            val count = minOf(slotBytes.size, allSlots.size)
            return List(count) { idx ->
                val raw = slotBytes[idx].toInt() and 0xFF
                LegacyTouchEntry(
                    slot = allSlots[idx],
                    ear = LegacyTouchEar.fromByte(raw),
                    gesture = LegacyTouchGesture.fromCode(raw),
                )
            }
        }
    }
}

enum class TouchAction(val code: Int, @StringRes val labelRes: Int) {
    UNDEFINED(0, R.string.touch_action_undefined),
    PLAY_PAUSE(1, R.string.touch_action_play_pause),
    PREVIOUS(2, R.string.touch_action_previous),
    NEXT(3, R.string.touch_action_next),
    VOLUME_UP(4, R.string.touch_action_volume_up),
    VOLUME_DOWN(5, R.string.touch_action_volume_down),
    VOICE_ASSISTANT(6, R.string.touch_action_voice_assistant),
    ANC_SWITCH(7, R.string.touch_action_anc_switch);

    companion object {
        fun fromCode(code: Int): TouchAction = entries.firstOrNull { it.code == (code and 0x0F) } ?: UNDEFINED
    }
}

enum class TouchGestureSlot(val byteIndex: Int, @StringRes val labelRes: Int, val isV3Knock: Boolean = false) {
    SINGLE_CLICK(0, R.string.touch_gesture_single),
    DOUBLE_CLICK(1, R.string.touch_gesture_double),
    TRIPLE_CLICK(2, R.string.touch_gesture_triple),
    LONG_PRESS_1S(3, R.string.touch_gesture_long_1s),
    LONG_PRESS_3S(4, R.string.touch_gesture_long_3s),
    DOUBLE_KNOCK(5, R.string.touch_gesture_double_knock, isV3Knock = true),
    TRIPLE_KNOCK(6, R.string.touch_gesture_triple_knock, isV3Knock = true),
}

data class TouchSideConfig(
    val singleClick: TouchAction = TouchAction.PLAY_PAUSE,
    val doubleClick: TouchAction = TouchAction.NEXT,
    val tripleClick: TouchAction = TouchAction.PREVIOUS,
    val longPress1s: TouchAction = TouchAction.ANC_SWITCH,
    val longPress3s: TouchAction = TouchAction.UNDEFINED,
    val doubleKnock: TouchAction = TouchAction.UNDEFINED,
    val tripleKnock: TouchAction = TouchAction.UNDEFINED,
) {
    fun actionFor(slot: TouchGestureSlot): TouchAction = when (slot) {
        TouchGestureSlot.SINGLE_CLICK -> singleClick
        TouchGestureSlot.DOUBLE_CLICK -> doubleClick
        TouchGestureSlot.TRIPLE_CLICK -> tripleClick
        TouchGestureSlot.LONG_PRESS_1S -> longPress1s
        TouchGestureSlot.LONG_PRESS_3S -> longPress3s
        TouchGestureSlot.DOUBLE_KNOCK -> doubleKnock
        TouchGestureSlot.TRIPLE_KNOCK -> tripleKnock
    }

    fun withAction(slot: TouchGestureSlot, action: TouchAction): TouchSideConfig = when (slot) {
        TouchGestureSlot.SINGLE_CLICK -> copy(singleClick = action)
        TouchGestureSlot.DOUBLE_CLICK -> copy(doubleClick = action)
        TouchGestureSlot.TRIPLE_CLICK -> copy(tripleClick = action)
        // Per-earbud mutual exclusion between Hold (1s) and Hold (3s) matching Moondrop Link
        TouchGestureSlot.LONG_PRESS_1S -> copy(
            longPress1s = action,
            longPress3s = if (action != TouchAction.UNDEFINED) TouchAction.UNDEFINED else longPress3s,
        )
        TouchGestureSlot.LONG_PRESS_3S -> copy(
            longPress3s = action,
            longPress1s = if (action != TouchAction.UNDEFINED) TouchAction.UNDEFINED else longPress1s,
        )
        TouchGestureSlot.DOUBLE_KNOCK -> copy(doubleKnock = action)
        TouchGestureSlot.TRIPLE_KNOCK -> copy(tripleKnock = action)
    }
}

data class TouchConfig(
    val left: TouchSideConfig = TouchSideConfig(
        singleClick = TouchAction.PLAY_PAUSE,
        doubleClick = TouchAction.PREVIOUS,
        tripleClick = TouchAction.VOICE_ASSISTANT,
        longPress1s = TouchAction.ANC_SWITCH,
        longPress3s = TouchAction.UNDEFINED,
    ),
    val right: TouchSideConfig = TouchSideConfig(
        singleClick = TouchAction.PLAY_PAUSE,
        doubleClick = TouchAction.NEXT,
        tripleClick = TouchAction.VOICE_ASSISTANT,
        longPress1s = TouchAction.ANC_SWITCH,
        longPress3s = TouchAction.UNDEFINED,
    ),
) {
    fun toPayload(): ByteArray = byteArrayOf(
        ((left.singleClick.code and 0x0F) shl 4 or (right.singleClick.code and 0x0F)).toByte(),
        ((left.doubleClick.code and 0x0F) shl 4 or (right.doubleClick.code and 0x0F)).toByte(),
        ((left.tripleClick.code and 0x0F) shl 4 or (right.tripleClick.code and 0x0F)).toByte(),
        ((left.longPress1s.code and 0x0F) shl 4 or (right.longPress1s.code and 0x0F)).toByte(),
        ((left.longPress3s.code and 0x0F) shl 4 or (right.longPress3s.code and 0x0F)).toByte(),
    )

    fun toPayloadV3(): ByteArray = byteArrayOf(
        ((left.singleClick.code and 0x0F) shl 4 or (right.singleClick.code and 0x0F)).toByte(),
        ((left.doubleClick.code and 0x0F) shl 4 or (right.doubleClick.code and 0x0F)).toByte(),
        ((left.tripleClick.code and 0x0F) shl 4 or (right.tripleClick.code and 0x0F)).toByte(),
        ((left.longPress1s.code and 0x0F) shl 4 or (right.longPress1s.code and 0x0F)).toByte(),
        ((left.longPress3s.code and 0x0F) shl 4 or (right.longPress3s.code and 0x0F)).toByte(),
        ((left.doubleKnock.code and 0x0F) shl 4 or (right.doubleKnock.code and 0x0F)).toByte(),
        ((left.tripleKnock.code and 0x0F) shl 4 or (right.tripleKnock.code and 0x0F)).toByte(),
    )

    companion object {
        fun fromPayload(bytes: ByteArray): TouchConfig {
            fun side(isLeft: Boolean): TouchSideConfig {
                fun at(idx: Int): TouchAction {
                    val b = bytes.getOrNull(idx)?.toInt()?.and(0xFF) ?: 0
                    val nibble = if (isLeft) (b ushr 4) and 0x0F else b and 0x0F
                    return TouchAction.fromCode(nibble)
                }
                return TouchSideConfig(
                    singleClick = at(0),
                    doubleClick = at(1),
                    tripleClick = at(2),
                    longPress1s = at(3),
                    longPress3s = at(4),
                    doubleKnock = at(5),
                    tripleKnock = at(6),
                )
            }
            return TouchConfig(left = side(true), right = side(false))
        }
    }
}

enum class AncSwitchOrder(val wireCode: Int, val modes: List<AncMode>) {
    ON_OFF_TP(0, listOf(AncMode.ANC, AncMode.NORMAL, AncMode.TRANSPARENCY)),
    OFF_ON_TP(1, listOf(AncMode.NORMAL, AncMode.ANC, AncMode.TRANSPARENCY)),
    TP_ON_OFF(2, listOf(AncMode.TRANSPARENCY, AncMode.ANC, AncMode.NORMAL)),
    ON_TP_OFF(3, listOf(AncMode.ANC, AncMode.TRANSPARENCY, AncMode.NORMAL)),
    OFF_TP_ON(4, listOf(AncMode.NORMAL, AncMode.TRANSPARENCY, AncMode.ANC)),
    TP_OFF_ON(5, listOf(AncMode.TRANSPARENCY, AncMode.NORMAL, AncMode.ANC));

    companion object {
        fun fromWire(code: Int): AncSwitchOrder = entries.firstOrNull { it.wireCode == code } ?: ON_OFF_TP
        fun fromModes(ordered: List<AncMode>): AncSwitchOrder {
            val core = ordered.filter { it == AncMode.ANC || it == AncMode.NORMAL || it == AncMode.TRANSPARENCY }
            return entries.firstOrNull { it.modes == core } ?: ON_OFF_TP
        }
    }
}

data class DualConnectedHost(
    val slotIndex: Int,       // 0 = CurrentDevice (cmd 0x05), 1 = CurrentDeviceNext (cmd 0x06)
    val macAddress: String,   // AA:BB:CC:DD:EE:FF
    val name: String,
    val deviceNum: Int = 0,
)

data class KnownMoondropDevice(
    val name: String,
    val macAddress: String,
    val isOsConnected: Boolean,
    val isSimulated: Boolean = false,
    val isUsb: Boolean = false,
)

data class MoondropDeviceState(
    val deviceName: String = "",
    val activeProfileName: String = "DEFAULT",
    @DrawableRes val deviceImageRes: Int = R.drawable.ic_earbud_fallback,
    val macAddress: String = "",
    val isSimulatedDevice: Boolean = false,
    val isUsbDevice: Boolean = false,
    val isSingleBattery: Boolean = false,
    val isSpeaker: Boolean = false,
    val usbCapabilities: UsbCapabilities = UsbCapabilities.ECHO_A,
    val firmwareVersion: String? = null,
    val dacWorkMode: Int? = null,         // 0 = Class-H, 1 = Class-AB (Echo-A & SPV)
    val usbOutputMode: Int? = null,       // 0 = Low Gain, 1 = High Gain (Echo-A & Comture)
    val usbPresetGain: Int? = null,       // 0 = Low, 1 = Medium, 2 = High (SPV)
    val dacFilterIndex: Int? = null,      // 1..5 (DacFilterMode.wireCode)
    val usbVolume: Int? = null,           // 0..100 (Comture)
    val usbLedMode: Int? = null,          // 0..2 (Comture) or 0..1 (SPV DAC LED)
    val usbMicGainDb: Float? = null,      // -12..+12 dB (SPV / Echo-A ADC mic gain)
    val usbMicEncEnabled: Boolean = false, // Echo-A Mic ENC (0x1B)
    val usbMicMonitorEnabled: Boolean = false, // Echo-A Mic Sidetone / Monitoring (0x60)
    val usbEqPostGainDb: Float? = null,   // 0..15 dB (SPV EQ post-gain)
    val usbEqPostGainEnabled: Boolean = false,
    val usbLiveSampleRateHz: Int? = null,
    val usbHardwareEqBypassed: Boolean = false,
    val usbAvailableSlotCount: Int = 4,
    val channelBalance: Int = 0,          // -12..+12 (Echo-A)
    val maxBandCount: Int = 5,
    val knownDevices: List<KnownMoondropDevice> = emptyList(),
    val isConnecting: Boolean = false,
    val isConnected: Boolean = false,
    val isRefreshing: Boolean = false,
    val leftBattery: Int? = null,
    val rightBattery: Int? = null,
    val leftCharging: Boolean? = null,
    val rightCharging: Boolean? = null,
    val caseBattery: Int? = null,
    val supportsCaseBattery: Boolean = false,
    val overallBattery: Int? = null,
    val gaiaBatteryFallbackAllowed: Boolean = false,
    val earbudColorCode: Int? = null,
    val earbudSerial: String? = null,
    val ancMode: AncMode = AncMode.NORMAL,
    val supportedAncModes: List<AncMode> = listOf(AncMode.ANC, AncMode.NORMAL, AncMode.TRANSPARENCY),
    val supportsWind: Boolean = false,
    val gainLevel: GainLevel? = null,
    val supportsGain: Boolean = true,
    val supportsLed: Boolean = false,
    val ledEnabled: Boolean = true,
    val supportsSpatial: Boolean = false,
    val spatialAudioEnabled: Boolean = false,
    val headTrackingMode: Int = 0,
    val dualDeviceSupported: Boolean = true,
    val dualDeviceEnabled: Boolean = false,
    val dualDeviceTimeoutCode: Int = 0,
    val dualDeviceSynced: Boolean = false,
    val dualConnectedHosts: List<DualConnectedHost> = emptyList(),
    val promptSoundSupported: Boolean = false,
    val promptSoundSynced: Boolean = false,
    val promptSoundEnabled: Boolean = true,
    val promptSoundVolume: Int = 50,
    val promptSoundVoiceIndex: Int = 0,
    val promptVoiceSwitchSupported: Boolean = false,
    val ancSwitchConfSupported: Boolean = false,
    val ancSwitchOrder: AncSwitchOrder = AncSwitchOrder.ON_OFF_TP,
    val ancSwitchEnabledModes: Set<AncMode> = setOf(AncMode.ANC, AncMode.NORMAL, AncMode.TRANSPARENCY),
    val ancSwitchMasterEnabled: Boolean = true,
    val touchSupported: Boolean = false,
    val hidesSingleTapTouch: Boolean = false,
    val touchProtocol: TouchProtocol = TouchProtocol.LEGACY_EARBUD_V1,
    val touchConfig: TouchConfig = TouchConfig(),
    val touchDefaultConfig: TouchConfig = TouchConfig(),
    val touchExtraBytesV3: ByteArray = byteArrayOf(0x00, 0x00),
    val touchKnockVolumeEnabled: Boolean = false,
    val legacyTouchConfig: LegacyTouchConfig = LegacyTouchConfig(),
    val legacyTouchDefaultConfig: LegacyTouchConfig = LegacyTouchConfig(),
    val lhdcSupported: Boolean = false,
    val lhdcEnabled: Boolean = false,
    val ldacSupported: Boolean = false,
    val ldacEnabled: Boolean = false,
    val lc3Supported: Boolean = false,
    val lc3Enabled: Boolean = false,
    val wearDetectionSupported: Boolean = false,
    val wearDetectionEnabled: Boolean = false,
    val dynamicBassSupported: Boolean = false,
    val dynamicBassEnabled: Boolean = false,
    val eqPresetIds: List<Int> = listOf(0, 1, 2),
    val currentEqPreset: Int = -1,
    val eqProfile: PeEqCodec.Profile = PeEqCodec.defaultPreviewProfile(),
    val eqHardwareEditable: Boolean = false,
    val btEqHasPreamp: Boolean = true,
    val eqStatusMessage: String? = null,
    val protocolType: ProtocolType = ProtocolType.UNKNOWN,
    val isMonitoring: Boolean = false,
    val logs: List<String> = emptyList(),
) {
    /** True once any real paired/connected Moondrop device (or debug simulator) is present. */
    val hasActiveDevice: Boolean
        get() = isConnected || isSimulatedDevice || macAddress.isNotBlank() || knownDevices.isNotEmpty()

    /**
     * Per-earbud battery for UI display: once GAIA reports at least one earbud's battery,
     * an offline earbud (`null`) stays `null` (displaying "Offline") instead of falling back
     * to Android's HFP `overallBattery` (which mirrors the other online earbud's 100%!).
     * Also avoids mirroring HFP onto both earbuds while GAIA is actively connecting/handshaking
     * on dual-earbud TWS models so single-earbud removal doesn't briefly flash both buds online.
     */
    private val allowHfpBatteryFallback: Boolean
        get() = isSingleBattery || isUsbDevice || isSpeaker || gaiaBatteryFallbackAllowed ||
            (!isConnecting && protocolType != ProtocolType.GAIA_RFCOMM && protocolType != ProtocolType.GAIA_BLE)

    val displayLeftBattery: Int?
        get() = if (leftBattery != null || rightBattery != null) {
            leftBattery
        } else if (allowHfpBatteryFallback) {
            overallBattery
        } else {
            null
        }

    val displayRightBattery: Int?
        get() = if (leftBattery != null || rightBattery != null) {
            rightBattery
        } else if (allowHfpBatteryFallback) {
            overallBattery
        } else {
            null
        }

    private val resolvedProfile: DeviceProfile
        get() = if (isUsbDevice) DeviceProfiles.resolve(deviceName) else DeviceProfiles.resolveBt(deviceName)

    /** Feature flags gated by both model capability and current hardware firmware version. */
    val effectiveDualDeviceSupported: Boolean
        get() = !isUsbDevice &&
            dualDeviceSupported &&
            resolvedProfile.supportsDualDevice &&
            resolvedProfile.allowsFirmware(resolvedProfile.firmwareGates.minDualDevice, firmwareVersion)

    val effectiveDualTimeoutSupported: Boolean
        get() = effectiveDualDeviceSupported &&
            resolvedProfile.supportsDualTimeout &&
            resolvedProfile.allowsFirmware(resolvedProfile.firmwareGates.minDualTimeout, firmwareVersion)

    val effectivePromptSoundSupported: Boolean
        get() = !isUsbDevice &&
            promptSoundSupported &&
            resolvedProfile.supportsPromptSound &&
            resolvedProfile.allowsFirmware(resolvedProfile.firmwareGates.minPromptSound, firmwareVersion)

    val effectivePromptVoiceSwitchSupported: Boolean
        get() = effectivePromptSoundSupported &&
            resolvedProfile.supportsPromptVoiceSwitch &&
            resolvedProfile.allowsFirmware(resolvedProfile.firmwareGates.minPromptVoiceSwitch, firmwareVersion)

    val effectiveSupportsLed: Boolean
        get() = !isUsbDevice &&
            supportsLed &&
            resolvedProfile.allowsFirmware(resolvedProfile.firmwareGates.minLed, firmwareVersion)

    val effectiveWearDetectionSupported: Boolean
        get() = !isUsbDevice &&
            wearDetectionSupported &&
            resolvedProfile.allowsFirmware(resolvedProfile.firmwareGates.minWearDetection, firmwareVersion)

    val effectiveLc3Supported: Boolean
        get() = !isUsbDevice &&
            lc3Supported &&
            resolvedProfile.allowsFirmware(resolvedProfile.firmwareGates.minLc3, firmwareVersion)

    val effectiveLdacSupported: Boolean
        get() = !isUsbDevice &&
            ldacSupported &&
            resolvedProfile.allowsFirmware(resolvedProfile.firmwareGates.minLdac, firmwareVersion)

    val effectiveLhdcSupported: Boolean
        get() = !isUsbDevice &&
            lhdcSupported &&
            resolvedProfile.allowsFirmware(resolvedProfile.firmwareGates.minLhdc, firmwareVersion)

    val effectiveDynamicBassSupported: Boolean
        get() = !isUsbDevice &&
            dynamicBassSupported &&
            resolvedProfile.allowsFirmware(resolvedProfile.firmwareGates.minDynamicBass, firmwareVersion)

    val effectiveTouchSupported: Boolean
        get() = !isUsbDevice &&
            touchSupported &&
            resolvedProfile.allowsFirmware(resolvedProfile.firmwareGates.minTouch, firmwareVersion)

    val effectiveSupportsWind: Boolean
        get() = !isUsbDevice &&
            supportsWind &&
            resolvedProfile.allowsFirmware(resolvedProfile.firmwareGates.minWindAnc, firmwareVersion)

    val effectiveSupportedAncModes: List<AncMode>
        get() {
            if (isUsbDevice) return emptyList()
            val gates = resolvedProfile.firmwareGates
            val allowAdaptive = resolvedProfile.allowsFirmware(gates.minAdaptiveAnc, firmwareVersion)
            val allowWind = resolvedProfile.allowsFirmware(gates.minWindAnc, firmwareVersion)
            return supportedAncModes.filter { mode ->
                when (mode) {
                    AncMode.ADAPTIVE -> allowAdaptive
                    AncMode.WIND -> allowWind
                    else -> true
                }
            }
        }

    val effectivePeqSupported: Boolean
        get() = isUsbDevice || resolvedProfile.allowsFirmware(resolvedProfile.firmwareGates.minPeq, firmwareVersion)

    val peqRequiredFirmwareVersion: String?
        get() = if (!effectivePeqSupported) resolvedProfile.firmwareGates.minPeq else null
}

private data class DeviceSnapshot(
    val deviceName: String,
    val activeProfileName: String,
    val isConnected: Boolean,
    val isUsbDevice: Boolean,
    val isSingleBattery: Boolean,
    val isSpeaker: Boolean,
    val usbCapabilities: UsbCapabilities,
    val firmwareVersion: String?,
    val earbudSerial: String?,
    val dacWorkMode: Int?,
    val usbOutputMode: Int?,
    val usbPresetGain: Int?,
    val dacFilterIndex: Int?,
    val usbVolume: Int?,
    val usbLedMode: Int?,
    val usbMicGainDb: Float?,
    val usbMicEncEnabled: Boolean,
    val usbMicMonitorEnabled: Boolean,
    val usbEqPostGainDb: Float?,
    val usbEqPostGainEnabled: Boolean,
    val channelBalance: Int,
    val maxBandCount: Int,
    val leftBattery: Int?,
    val rightBattery: Int?,
    val caseBattery: Int?,
    val supportsCaseBattery: Boolean,
    val overallBattery: Int?,
    val earbudColorCode: Int?,
    val ancMode: AncMode,
    val supportedAncModes: List<AncMode>,
    val supportsWind: Boolean,
    val gainLevel: GainLevel?,
    val supportsGain: Boolean,
    val supportsLed: Boolean,
    val ledEnabled: Boolean,
    val supportsSpatial: Boolean,
    val spatialAudioEnabled: Boolean,
    val headTrackingMode: Int,
    val dualDeviceSupported: Boolean,
    val dualDeviceEnabled: Boolean,
    val dualDeviceTimeoutCode: Int,
    val dualDeviceSynced: Boolean,
    val promptSoundSupported: Boolean,
    val promptSoundSynced: Boolean,
    val promptSoundEnabled: Boolean,
    val promptSoundVolume: Int,
    val promptSoundVoiceIndex: Int,
    val promptVoiceSwitchSupported: Boolean,
    val ancSwitchConfSupported: Boolean,
    val ancSwitchOrder: AncSwitchOrder,
    val ancSwitchEnabledModes: Set<AncMode>,
    val ancSwitchMasterEnabled: Boolean,
    val touchSupported: Boolean,
    val hidesSingleTapTouch: Boolean,
    val touchProtocol: TouchProtocol,
    val touchConfig: TouchConfig,
    val touchDefaultConfig: TouchConfig,
    val touchKnockVolumeEnabled: Boolean,
    val legacyTouchConfig: LegacyTouchConfig,
    val legacyTouchDefaultConfig: LegacyTouchConfig,
    val lhdcSupported: Boolean,
    val lhdcEnabled: Boolean,
    val ldacSupported: Boolean,
    val ldacEnabled: Boolean,
    val lc3Supported: Boolean,
    val lc3Enabled: Boolean,
    val wearDetectionSupported: Boolean,
    val wearDetectionEnabled: Boolean,
    val dynamicBassSupported: Boolean,
    val dynamicBassEnabled: Boolean,
    val eqPresetIds: List<Int>,
    val currentEqPreset: Int,
    val eqProfile: PeEqCodec.Profile,
    val eqHardwareEditable: Boolean,
    val eqStatusMessage: String?,
    val protocolType: ProtocolType,
)

object MoondropStateStore {
    const val SIM_PUDDING_MAC = "SIM:PUDDING:00:01"
    const val SIM_ECHO_A_MAC = "SIM:ECHOA:00:02"
    const val SIM_DAWN_PRO_MAC = "SIM:DAWNPRO:00:03"
    const val SIM_DAWN_PRO_2_MAC = "SIM:DAWNPRO2:00:04"
    const val SIM_CHU2_DSP_MAC = "SIM:CHU2DSP:00:05"
    const val SIM_FREEDSP_MAC = "SIM:FREEDSP:00:06"

    val OTHER_SIM_EARBUD_SPECS: List<Pair<String, String>> = listOf(
        SIM_PUDDING_MAC to "MOONDROP Pudding",
        "SIM:BT:ST2" to "MOONDROP Space Travel 2",
        "SIM:BT:ST2ULTRA" to "MOONDROP Space Travel 2 Ultra",
        "SIM:BT:GA2" to "MOONDROP Golden Ages 2",
        "SIM:BT:SPARXIE" to "MOONDROP Sparxie",
        "SIM:BT:MIRAGE" to "MOONDROP MIRAGE",
        "SIM:BT:DOTS" to "MOONDROP Dots",
        "SIM:BT:GARDEN" to "MOONDROP The Garden",
        "SIM:BT:EVO2" to "MOONDROP EVO 2",
        "SIM:BT:MOCA" to "MOONDROP Moca",
        "SIM:BT:ROBIN" to "MOONDROP Robin",
        "SIM:BT:EDGE2" to "MOONDROP Edge 2",
        "SIM:BT:EDGE" to "MOONDROP Edge",
        "SIM:BT:SINGER" to "SINGER HEADPHONE",
        "SIM:BT:NICOLE" to "Nicole Reeyn",
        "SIM:BT:MM3A" to "MOONDROP MM3A",
        "SIM:BT:PILL" to "MOONDROP Pill",
        "SIM:BT:PILLHITORI" to "Pill Gotoh Hitori",
        "SIM:BT:PILLRYO" to "Pill Yamada Ryo",
        "SIM:BT:PILLKITA" to "Pill Kita Ikuyo",
        "SIM:BT:PILLNIJIKA" to "Pill Ijichi Nijika",
        "SIM:BT:PANDAERPILL" to "PANDAER Open Air Pill",
        "SIM:BT:PANDAERST2" to "PANDAER Space Travel 2",
        "SIM:BT:KOMETMOCA" to "Me 163 Komet MOCA",
        "SIM:BT:NEKOACHT" to "Moondrop Nekocake Acht Acht Limited",
        "SIM:BT:NEKOQBZ" to "Moondrop Nekocake QBZ-191",
        "SIM:BT:UCTS" to "MOONDROP U.C.T.S",
        "SIM:BT:ULTRASONIC" to "MOONDROP Ultrasonic",
        "SIM:BT:GA1" to "MOONDROP Golden Ages",
        "SIM:BT:ST1" to "MOONDROP Space Travel",
        "SIM:BT:NEKOCAKE" to "MOONDROP Nekocake",
        "SIM:BT:VOYAGER" to "MOONDROP Voyager",
        "SIM:BT:LITTLEWHITE" to "MOONDROP littlewhite",
        "SIM:BT:ALICE" to "Moondrop Alice",
        "SIM:BT:SPARKS" to "Moondrop Sparks",
        "SIM:BT:KLUKAI" to "H.I.D.E.404_Klukai",
        "SIM:BT:BIANCA" to "BIANCA:STIGMATA",
        "SIM:BT:LAPLACE" to "LAPLACE-OBA-II",
        "SIM:BT:ZZZOWS" to "ZZZ-ANGELS-OWS",
        "SIM:BT:SPACEFORCE" to "Space Force",
        "SIM:BT:MOONTRAVEL" to "MOONDROP MOON TRAVEL",
        "SIM:BT:GRAYRAVEN" to "PUNISHING:GRAY RAVEN",
        "SIM:BT:SUSANOO" to "SUSANOO TWS",
        "SIM:BT:YASUNO" to "MOONDROP x YASUNO KIYONO",
    )

    val OFFICIAL_SIM_USB_SPECS: List<Pair<String, String>> = listOf(
        SIM_DAWN_PRO_2_MAC to "MOONDROP DAWN PRO 2",
        SIM_ECHO_A_MAC to "MOONDROP Echo-A",
        "SIM:USB:MR3" to "MOONDROP MOONRIVER 3",
        "SIM:USB:BLUEROSE" to "MOONDROP × ddHiFi Blue Rose",
        "SIM:USB:DHA15" to "MOONDROP DHA15",
        "SIM:USB:ECHOBP" to "MOONDROP Echo-BP",
        "SIM:USB:GM01PRO" to "MOONDROP GM01 Pro",
        "SIM:USB:MAESTRO" to "MOONDROP Gaming Maestro",
        "SIM:USB:FREEDSPPRO" to "MOONDROP FreeDSP Pro",
        "SIM:USB:FREEDSPMINI" to "MOONDROP FreeDSP Mini",
        "SIM:USB:RAYS" to "MOONDROP Rays",
        "SIM:USB:AGRAYS" to "MOONDROP X AG Rays",
        "SIM:USB:MARIGOLD" to "MOONDROP Marigold",
        "SIM:USB:POSITION" to "MOONDROP Position",
        "SIM:USB:ESCOMBO" to "MOONDROP E.S. combo",
        SIM_DAWN_PRO_MAC to "MOONDROP DAWN PRO",
        "SIM:USB:MR2TI" to "MOONDROP Moonriver2 Ti",
        "SIM:USB:DAWN44" to "MOONDROP DAWN 4.4",
        "SIM:USB:DAWN35" to "MOONDROP DAWN 3.5",
        SIM_CHU2_DSP_MAC to "MOONDROP CHU2 DSP",
        "SIM:USB:CDSP" to "MOONDROP CDSP",
        "SIM:USB:JIU" to "MOONDROP JIU",
        "SIM:USB:OLDFASH" to "Moondrop Old Fashioned",
        SIM_FREEDSP_MAC to "MOONDROP FreeDSP",
        "SIM:USB:ECHOB" to "MOONDROP ECHO-B",
        "SIM:USB:MAY" to "MOONDROP MAY",
        "SIM:USB:DUSKSP" to "MOONDROP DUSK-SP",
        "SIM:USB:STARLIGHT" to "MOONDROP Starlight",
        "SIM:USB:CLICK" to "MOONDROP Click",
    )

    private val _state = MutableStateFlow(MoondropDeviceState())
    val state: StateFlow<MoondropDeviceState> = _state.asStateFlow()

    private val snapshots = ConcurrentHashMap<String, DeviceSnapshot>()
    private val snapshotLock = Any()
    private val timeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm:ss", Locale.US)
    private val macRedactRegex = Regex("([0-9A-Fa-f]{2}:){5}[0-9A-Fa-f]{2}")
    private val serialKvRedactRegex = Regex("(?i)\\bserial=[^\\s,;)]+")
    private val gaiaSerialRedactRegex = Regex("(GAIA Serial \\([^)]*\\) -> ).+")
    private val hostNameRedactRegex = Regex("name='[^']*'")

    internal fun redactSensitiveLogData(message: String): String {
        return message
            .replace(macRedactRegex, "**:**:**:**:**:**")
            .replace(serialKvRedactRegex, "serial=[redacted]")
            .replace(gaiaSerialRedactRegex, "$1[redacted]")
            .replace(hostNameRedactRegex, "name='[redacted]'")
    }

    fun update(transform: (MoondropDeviceState) -> MoondropDeviceState) {
        synchronized(snapshotLock) {
            _state.update(transform)
        }
    }

    /**
     * Updates state ONLY if the currently selected device matches [expectedMac], preventing
     * background Bluetooth or USB callbacks from contaminating another active device.
     */
    fun updateForDevice(expectedMac: String, transform: (MoondropDeviceState) -> MoondropDeviceState) {
        if (expectedMac.isBlank()) return
        synchronized(snapshotLock) {
            _state.update { cur ->
                if (cur.macAddress == expectedMac) transform(cur) else cur
            }
        }
    }

    fun saveSnapshotForActive() {
        synchronized(snapshotLock) {
            val cur = _state.value
            val mac = cur.macAddress
            if (mac.isBlank()) return
            snapshots[mac] = DeviceSnapshot(
            deviceName = cur.deviceName,
            activeProfileName = cur.activeProfileName,
            isConnected = cur.isConnected,
            isUsbDevice = cur.isUsbDevice,
            isSingleBattery = cur.isSingleBattery,
            isSpeaker = cur.isSpeaker,
            usbCapabilities = cur.usbCapabilities,
            firmwareVersion = cur.firmwareVersion,
            earbudSerial = cur.earbudSerial,
            dacWorkMode = cur.dacWorkMode,
            usbOutputMode = cur.usbOutputMode,
            usbPresetGain = cur.usbPresetGain,
            dacFilterIndex = cur.dacFilterIndex,
            usbVolume = cur.usbVolume,
            usbLedMode = cur.usbLedMode,
            usbMicGainDb = cur.usbMicGainDb,
            usbMicEncEnabled = cur.usbMicEncEnabled,
            usbMicMonitorEnabled = cur.usbMicMonitorEnabled,
            usbEqPostGainDb = cur.usbEqPostGainDb,
            usbEqPostGainEnabled = cur.usbEqPostGainEnabled,
            channelBalance = cur.channelBalance,
            maxBandCount = cur.maxBandCount,
            leftBattery = cur.leftBattery,
            rightBattery = cur.rightBattery,
            caseBattery = cur.caseBattery,
            supportsCaseBattery = cur.supportsCaseBattery,
            overallBattery = cur.overallBattery,
            earbudColorCode = cur.earbudColorCode,
            ancMode = cur.ancMode,
            supportedAncModes = cur.supportedAncModes,
            supportsWind = cur.supportsWind,
            gainLevel = cur.gainLevel,
            supportsGain = cur.supportsGain,
            supportsLed = cur.supportsLed,
            ledEnabled = cur.ledEnabled,
            supportsSpatial = cur.supportsSpatial,
            spatialAudioEnabled = cur.spatialAudioEnabled,
            headTrackingMode = cur.headTrackingMode,
            dualDeviceSupported = cur.dualDeviceSupported,
            dualDeviceEnabled = cur.dualDeviceEnabled,
            dualDeviceTimeoutCode = cur.dualDeviceTimeoutCode,
            dualDeviceSynced = cur.dualDeviceSynced,
            promptSoundSupported = cur.promptSoundSupported,
            promptSoundSynced = cur.promptSoundSynced,
            promptSoundEnabled = cur.promptSoundEnabled,
            promptSoundVolume = cur.promptSoundVolume,
            promptSoundVoiceIndex = cur.promptSoundVoiceIndex,
            promptVoiceSwitchSupported = cur.promptVoiceSwitchSupported,
            ancSwitchConfSupported = cur.ancSwitchConfSupported,
            ancSwitchOrder = cur.ancSwitchOrder,
            ancSwitchEnabledModes = cur.ancSwitchEnabledModes,
            ancSwitchMasterEnabled = cur.ancSwitchMasterEnabled,
            touchSupported = cur.touchSupported,
            hidesSingleTapTouch = cur.hidesSingleTapTouch,
            touchProtocol = cur.touchProtocol,
            touchConfig = cur.touchConfig,
            touchDefaultConfig = cur.touchDefaultConfig,
            touchKnockVolumeEnabled = cur.touchKnockVolumeEnabled,
            legacyTouchConfig = cur.legacyTouchConfig,
            legacyTouchDefaultConfig = cur.legacyTouchDefaultConfig,
            lhdcSupported = cur.lhdcSupported,
            lhdcEnabled = cur.lhdcEnabled,
            ldacSupported = cur.ldacSupported,
            ldacEnabled = cur.ldacEnabled,
            lc3Supported = cur.lc3Supported,
            lc3Enabled = cur.lc3Enabled,
            wearDetectionSupported = cur.wearDetectionSupported,
            wearDetectionEnabled = cur.wearDetectionEnabled,
            dynamicBassSupported = cur.dynamicBassSupported,
            dynamicBassEnabled = cur.dynamicBassEnabled,
            eqPresetIds = cur.eqPresetIds,
            currentEqPreset = cur.currentEqPreset,
            eqProfile = cur.eqProfile,
            eqHardwareEditable = cur.eqHardwareEditable,
            eqStatusMessage = cur.eqStatusMessage,
            protocolType = cur.protocolType,
        )
        }
    }

    fun restoreOrInitForDevice(
        name: String,
        macAddress: String,
        isConnected: Boolean,
        isSimulated: Boolean = false,
        isUsb: Boolean = false,
        usbCapabilities: UsbCapabilities? = null,
    ) {
        val isUsbHint = isUsb || com.reiux.moonpair.usb.UsbEchoAClient.isUsbAddress(macAddress)
        val profile = if (isUsbHint) DeviceProfiles.resolve(name) else DeviceProfiles.resolveBt(name)
        val isUsbDev = isUsbHint || (isUsb && profile.isUsbDevice)
        val resolvedUsbCaps = usbCapabilities ?: profile.usbCapabilities ?: UsbCapabilities.ECHO_A
        val cachedEqProfile = if (snapshots[macAddress] == null) {
            com.reiux.moonpair.prefs.AppPreferences.getCachedDeviceEqProfile(macAddress)
        } else {
            null
        }
        synchronized(snapshotLock) {
            val snap = snapshots[macAddress]
            _state.update { cur ->
            if (snap != null) {
                cur.copy(
                    deviceName = name,
                    activeProfileName = profile.keyword,
                    deviceImageRes = profile.imageRes,
                    macAddress = macAddress,
                    isSimulatedDevice = isSimulated,
                    isUsbDevice = isUsbDev,
                    isSingleBattery = if (isUsbDev) false else profile.isSingleBattery,
                    isSpeaker = if (isUsbDev) false else profile.isSpeaker,
                    usbCapabilities = if (isUsbDev) (usbCapabilities ?: snap.usbCapabilities) else UsbCapabilities.ECHO_A,
                    firmwareVersion = snap.firmwareVersion,
                    earbudSerial = if (isUsbDev) null else snap.earbudSerial,
                    dacWorkMode = if (isUsbDev) snap.dacWorkMode else null,
                    usbOutputMode = if (isUsbDev) snap.usbOutputMode else null,
                    usbPresetGain = if (isUsbDev) snap.usbPresetGain else null,
                    dacFilterIndex = if (isUsbDev) snap.dacFilterIndex else null,
                    usbVolume = if (isUsbDev) snap.usbVolume else null,
                    usbLedMode = if (isUsbDev) snap.usbLedMode else null,
                    usbMicGainDb = if (isUsbDev) snap.usbMicGainDb else null,
                    usbMicEncEnabled = if (isUsbDev) snap.usbMicEncEnabled else false,
                    usbMicMonitorEnabled = if (isUsbDev) snap.usbMicMonitorEnabled else false,
                    usbEqPostGainDb = if (isUsbDev) snap.usbEqPostGainDb else null,
                    usbEqPostGainEnabled = if (isUsbDev) snap.usbEqPostGainEnabled else false,
                    channelBalance = if (isUsbDev) snap.channelBalance else 0,
                    maxBandCount = if (isUsbDev) resolvedUsbCaps.bandCount.coerceAtLeast(5) else snap.maxBandCount,
                    isConnecting = false,
                    isConnected = isConnected,
                    leftBattery = if (isConnected && !isUsbDev) snap.leftBattery else null,
                    rightBattery = if (isConnected && !isUsbDev) snap.rightBattery else null,
                    caseBattery = if (isConnected && !isUsbDev) snap.caseBattery else null,
                    supportsCaseBattery = if (isUsbDev) false else (profile.supportsCaseBattery || snap.supportsCaseBattery),
                    overallBattery = if (isConnected && !isUsbDev) snap.overallBattery else null,
                    gaiaBatteryFallbackAllowed = false,
                    earbudColorCode = if (isUsbDev) null else snap.earbudColorCode,
                    ancMode = if (isUsbDev) AncMode.NORMAL else snap.ancMode,
                    supportedAncModes = if (isUsbDev) emptyList() else profile.supportedAncModes,
                    supportsWind = if (isUsbDev) false else profile.supportsWind,
                    gainLevel = if (isUsbDev) null else snap.gainLevel,
                    supportsGain = if (isUsbDev) false else profile.supportsGain,
                    supportsLed = if (isUsbDev) false else profile.supportsLed,
                    ledEnabled = if (isUsbDev) false else snap.ledEnabled,
                    supportsSpatial = if (isUsbDev) false else profile.supportsSpatial,
                    spatialAudioEnabled = if (isUsbDev) false else snap.spatialAudioEnabled,
                    headTrackingMode = if (isUsbDev) 0 else snap.headTrackingMode,
                    dualDeviceSupported = if (isUsbDev) false else snap.dualDeviceSupported,
                    dualDeviceEnabled = if (isUsbDev) false else snap.dualDeviceEnabled,
                    dualDeviceTimeoutCode = if (isUsbDev) 0 else snap.dualDeviceTimeoutCode,
                    dualDeviceSynced = if (isUsbDev) false else snap.dualDeviceSynced,
                    dualConnectedHosts = emptyList(),
                    promptSoundSupported = if (isUsbDev) false else snap.promptSoundSupported,
                    promptSoundSynced = if (isUsbDev) false else snap.promptSoundSynced,
                    promptSoundEnabled = if (isUsbDev) true else snap.promptSoundEnabled,
                    promptSoundVolume = if (isUsbDev) 50 else snap.promptSoundVolume,
                    promptSoundVoiceIndex = if (isUsbDev) 0 else snap.promptSoundVoiceIndex,
                    promptVoiceSwitchSupported = if (isUsbDev) false else profile.supportsPromptVoiceSwitch,
                    ancSwitchConfSupported = if (isUsbDev) false else snap.ancSwitchConfSupported,
                    ancSwitchOrder = if (isUsbDev) AncSwitchOrder.ON_OFF_TP else snap.ancSwitchOrder,
                    ancSwitchEnabledModes = if (isUsbDev) emptySet() else snap.ancSwitchEnabledModes,
                    ancSwitchMasterEnabled = if (isUsbDev) true else snap.ancSwitchMasterEnabled,
                    touchSupported = if (isUsbDev) false else snap.touchSupported,
                    hidesSingleTapTouch = if (isUsbDev) false else profile.hidesSingleTapTouch,
                    touchProtocol = if (isUsbDev) TouchProtocol.LEGACY_EARBUD_V1 else snap.touchProtocol,
                    touchConfig = if (isUsbDev) TouchConfig() else snap.touchConfig,
                    touchDefaultConfig = if (isUsbDev) TouchConfig() else snap.touchDefaultConfig,
                    touchKnockVolumeEnabled = if (isUsbDev) false else snap.touchKnockVolumeEnabled,
                    legacyTouchConfig = if (isUsbDev) LegacyTouchConfig() else snap.legacyTouchConfig,
                    legacyTouchDefaultConfig = if (isUsbDev) LegacyTouchConfig() else snap.legacyTouchDefaultConfig,
                    lhdcSupported = if (isUsbDev) false else snap.lhdcSupported,
                    lhdcEnabled = if (isUsbDev) false else snap.lhdcEnabled,
                    ldacSupported = if (isUsbDev) false else snap.ldacSupported,
                    ldacEnabled = if (isUsbDev) false else snap.ldacEnabled,
                    lc3Supported = if (isUsbDev) false else snap.lc3Supported,
                    lc3Enabled = if (isUsbDev) false else snap.lc3Enabled,
                    wearDetectionSupported = if (isUsbDev) false else snap.wearDetectionSupported,
                    wearDetectionEnabled = if (isUsbDev) false else snap.wearDetectionEnabled,
                    dynamicBassSupported = if (isUsbDev) false else snap.dynamicBassSupported,
                    dynamicBassEnabled = if (isUsbDev) false else snap.dynamicBassEnabled,
                    eqPresetIds = snap.eqPresetIds,
                    currentEqPreset = snap.currentEqPreset,
                    eqProfile = snap.eqProfile,
                    eqHardwareEditable = if (isUsbDev) resolvedUsbCaps.supportsHardwareEq else snap.eqHardwareEditable,
                    eqStatusMessage = snap.eqStatusMessage,
                    protocolType = if (isConnected) snap.protocolType else ProtocolType.UNKNOWN,
                )
            } else {
                val bandCount = if (isUsbDev) resolvedUsbCaps.bandCount.coerceAtLeast(5) else profile.defaultBandCount
                val eqPresets = when {
                    !isUsbDev -> listOf(0, 1, 2)
                    resolvedUsbCaps.supportsHardwareEqPresets -> listOf(0, 1, 2, 3)
                    else -> emptyList()
                }
                cur.copy(
                    deviceName = name,
                    activeProfileName = profile.keyword,
                    deviceImageRes = profile.imageRes,
                    macAddress = macAddress,
                    isSimulatedDevice = isSimulated,
                    isUsbDevice = isUsbDev,
                    isSingleBattery = if (isUsbDev) false else profile.isSingleBattery,
                    isSpeaker = if (isUsbDev) false else profile.isSpeaker,
                    usbCapabilities = resolvedUsbCaps,
                    firmwareVersion = null,
                    earbudSerial = null,
                    dacWorkMode = null,
                    usbOutputMode = null,
                    usbPresetGain = null,
                    dacFilterIndex = null,
                    usbVolume = null,
                    usbLedMode = null,
                    usbMicGainDb = null,
                    usbMicEncEnabled = false,
                    usbMicMonitorEnabled = false,
                    usbEqPostGainDb = null,
                    usbEqPostGainEnabled = false,
                    channelBalance = 0,
                    maxBandCount = bandCount,
                    isConnecting = false,
                    isConnected = isConnected,
                    leftBattery = null,
                    rightBattery = null,
                    caseBattery = null,
                    supportsCaseBattery = if (isUsbDev) false else profile.supportsCaseBattery,
                    overallBattery = null,
                    gaiaBatteryFallbackAllowed = false,
                    ancMode = AncMode.NORMAL,
                    supportedAncModes = if (isUsbDev) emptyList() else profile.supportedAncModes,
                    supportsWind = if (isUsbDev) false else profile.supportsWind,
                    gainLevel = null,
                    supportsGain = if (isUsbDev) false else profile.supportsGain,
                    supportsLed = if (isUsbDev) false else profile.supportsLed,
                    ledEnabled = !isUsbDev,
                    supportsSpatial = if (isUsbDev) false else profile.supportsSpatial,
                    spatialAudioEnabled = false,
                    headTrackingMode = 0,
                    dualDeviceSupported = if (isUsbDev) false else profile.supportsDualDevice,
                    dualDeviceSynced = false,
                    dualConnectedHosts = emptyList(),
                    promptSoundSupported = if (isUsbDev) false else profile.supportsPromptSound,
                    promptSoundSynced = false,
                    promptVoiceSwitchSupported = if (isUsbDev) false else profile.supportsPromptVoiceSwitch,
                    ancSwitchConfSupported = if (isUsbDev) false else profile.supportsAncSwitchConf,
                    ancSwitchOrder = AncSwitchOrder.ON_OFF_TP,
                    ancSwitchEnabledModes = setOf(AncMode.ANC, AncMode.NORMAL, AncMode.TRANSPARENCY),
                    ancSwitchMasterEnabled = true,
                    touchSupported = if (isUsbDev) false else profile.supportsTouchSettings,
                    hidesSingleTapTouch = if (isUsbDev) false else profile.hidesSingleTapTouch,
                    touchProtocol = profile.touchProtocol,
                    touchConfig = TouchConfig(),
                    touchDefaultConfig = TouchConfig(),
                    touchKnockVolumeEnabled = false,
                    legacyTouchConfig = LegacyTouchConfig(),
                    legacyTouchDefaultConfig = LegacyTouchConfig(),
                    lhdcSupported = false,
                    lhdcEnabled = false,
                    ldacSupported = false,
                    ldacEnabled = false,
                    lc3Supported = false,
                    lc3Enabled = false,
                    wearDetectionSupported = false,
                    wearDetectionEnabled = false,
                    dynamicBassSupported = false,
                    dynamicBassEnabled = false,
                    eqPresetIds = eqPresets,
                    eqProfile = cachedEqProfile ?: PeEqCodec.defaultPreviewProfile(bandCount),
                    eqHardwareEditable = isUsbDev && resolvedUsbCaps.supportsHardwareEq,
                    eqStatusMessage = null,
                    protocolType = if (isUsbDev && isConnected) resolvedUsbCaps.protocolFamily.protocolType else ProtocolType.UNKNOWN,
                )
            }
        }
        }
    }

    fun log(message: String) {
        val sanitized = if (BuildConfig.DEBUG) message else redactSensitiveLogData(message)
        val stamp = LocalTime.now().format(timeFormatter)
        synchronized(snapshotLock) {
            _state.update { current ->
                val nextLogs = (listOf("[$stamp] $sanitized") + current.logs).take(250)
                current.copy(logs = nextLogs)
            }
        }
    }

    fun loadDemoSpaceTravel2() {
        if (!BuildConfig.DEBUG) return
        val profile = DeviceProfiles.resolve("MOONDROP Space Travel 2")
        _state.update {
            it.copy(
                deviceName = "MOONDROP Space Travel 2",
                activeProfileName = profile.keyword,
                deviceImageRes = profile.imageRes,
                macAddress = "AA:BB:CC:DD:EE:FF",
                isSimulatedDevice = true,
                isUsbDevice = false,
                firmwareVersion = null,
                dacWorkMode = null,
                usbOutputMode = null,
                usbPresetGain = null,
                dacFilterIndex = null,
                usbVolume = null,
                usbLedMode = null,
                usbMicGainDb = null,
                usbEqPostGainDb = null,
                usbEqPostGainEnabled = false,
                channelBalance = 0,
                maxBandCount = 5,
                isConnecting = false,
                isConnected = true,
                leftBattery = 90,
                rightBattery = 85,
                caseBattery = null,
                supportsCaseBattery = profile.supportsCaseBattery,
                overallBattery = 85,
                ancMode = AncMode.ANC,
                supportedAncModes = profile.supportedAncModes,
                supportsWind = profile.supportsWind,
                gainLevel = GainLevel.MEDIUM,
                supportsGain = profile.supportsGain,
                supportsLed = profile.supportsLed,
                supportsSpatial = profile.supportsSpatial,
                ancSwitchConfSupported = profile.supportsAncSwitchConf,
                touchSupported = profile.supportsTouchSettings,
                protocolType = ProtocolType.GAIA_RFCOMM,
            )
        }
        log("Loaded Space Travel 2 preview state")
    }

    fun loadSimulatedPudding() {
        if (!BuildConfig.DEBUG) return
        val snap = snapshots[SIM_PUDDING_MAC]
        if (snap != null) {
            restoreOrInitForDevice(
                name = "MOONDROP Pudding",
                macAddress = SIM_PUDDING_MAC,
                isConnected = true,
                isSimulated = true,
            )
            return
        }
        val profile = DeviceProfiles.resolve("MOONDROP Pudding")
        _state.update {
            it.copy(
                deviceName = "MOONDROP Pudding",
                activeProfileName = profile.keyword,
                deviceImageRes = profile.imageRes,
                macAddress = SIM_PUDDING_MAC,
                isSimulatedDevice = true,
                isUsbDevice = false,
                firmwareVersion = null,
                dacWorkMode = null,
                usbOutputMode = null,
                usbPresetGain = null,
                dacFilterIndex = null,
                usbVolume = null,
                usbLedMode = null,
                usbMicGainDb = null,
                usbEqPostGainDb = null,
                usbEqPostGainEnabled = false,
                channelBalance = 0,
                maxBandCount = 5,
                isConnecting = false,
                isConnected = true,
                leftBattery = 94,
                rightBattery = 92,
                caseBattery = 78,
                supportsCaseBattery = true,
                overallBattery = 92,
                ancMode = AncMode.ADAPTIVE,
                supportedAncModes = profile.supportedAncModes,
                supportsWind = profile.supportsWind,
                gainLevel = GainLevel.HIGH,
                supportsGain = profile.supportsGain,
                supportsLed = profile.supportsLed,
                ledEnabled = true,
                supportsSpatial = profile.supportsSpatial,
                dualDeviceSupported = true,
                dualDeviceEnabled = true,
                dualDeviceTimeoutCode = 3,
                dualDeviceSynced = true,
                promptSoundSupported = true,
                promptSoundEnabled = true,
                promptSoundVolume = 50,
                promptSoundSynced = true,
                promptVoiceSwitchSupported = profile.supportsPromptVoiceSwitch,
                ancSwitchConfSupported = profile.supportsAncSwitchConf,
                ancSwitchOrder = AncSwitchOrder.ON_OFF_TP,
                ancSwitchEnabledModes = setOf(AncMode.ANC, AncMode.NORMAL, AncMode.TRANSPARENCY),
                ancSwitchMasterEnabled = true,
                touchSupported = profile.supportsTouchSettings,
                touchProtocol = profile.touchProtocol,
                touchConfig = TouchConfig(),
                touchDefaultConfig = TouchConfig(),
                legacyTouchConfig = LegacyTouchConfig(),
                legacyTouchDefaultConfig = LegacyTouchConfig(),
                lhdcSupported = profile.supportsLhdc,
                lhdcEnabled = false,
                protocolType = ProtocolType.GAIA_RFCOMM,
            )
        }
        saveSnapshotForActive()
        log("Switched to simulated MOONDROP Pudding")
    }

    fun loadSimulatedEarbud(macAddress: String, displayName: String) {
        if (!BuildConfig.DEBUG) return
        val snap = snapshots[macAddress]
        if (snap != null) {
            restoreOrInitForDevice(
                name = displayName,
                macAddress = macAddress,
                isConnected = true,
                isSimulated = true,
            )
            return
        }
        val profile = DeviceProfiles.resolve(displayName)
        val defaultAnc = profile.supportedAncModes.firstOrNull() ?: AncMode.NORMAL
        val defaultGain = if (profile.supportsGain) GainLevel.MEDIUM else null
        val proto = if (profile.prefersBleFirst) ProtocolType.GAIA_BLE else ProtocolType.GAIA_RFCOMM
        val caseBat = if (profile.supportsCaseBattery) 82 else null

        _state.update {
            it.copy(
                deviceName = displayName,
                activeProfileName = profile.keyword,
                deviceImageRes = profile.imageRes,
                macAddress = macAddress,
                isSimulatedDevice = true,
                isUsbDevice = false,
                isSingleBattery = profile.isSingleBattery,
                isSpeaker = profile.isSpeaker,
                firmwareVersion = null,
                dacWorkMode = null,
                usbOutputMode = null,
                usbPresetGain = null,
                dacFilterIndex = null,
                usbVolume = null,
                usbLedMode = null,
                usbMicGainDb = null,
                usbMicEncEnabled = false,
                usbMicMonitorEnabled = false,
                usbEqPostGainDb = null,
                usbEqPostGainEnabled = false,
                channelBalance = 0,
                maxBandCount = profile.defaultBandCount,
                isConnecting = false,
                isConnected = true,
                leftBattery = if (profile.isSpeaker || profile.isSingleBattery) null else 92,
                rightBattery = if (profile.isSpeaker || profile.isSingleBattery) null else 88,
                caseBattery = caseBat,
                supportsCaseBattery = profile.supportsCaseBattery,
                overallBattery = if (profile.isSpeaker) null else 88,
                ancMode = defaultAnc,
                supportedAncModes = profile.supportedAncModes,
                supportsWind = profile.supportsWind,
                gainLevel = defaultGain,
                supportsGain = profile.supportsGain,
                supportsLed = profile.supportsLed,
                ledEnabled = true,
                supportsSpatial = profile.supportsSpatial,
                spatialAudioEnabled = profile.supportsSpatial,
                headTrackingMode = if (profile.supportsSpatial) 1 else 0,
                dualDeviceSupported = profile.supportsDualDevice,
                dualDeviceEnabled = profile.supportsDualDevice,
                dualDeviceTimeoutCode = 2,
                dualDeviceSynced = profile.supportsDualDevice,
                promptSoundSupported = profile.supportsPromptSound,
                promptSoundEnabled = true,
                promptSoundVolume = 50,
                promptSoundSynced = profile.supportsPromptSound,
                promptVoiceSwitchSupported = profile.supportsPromptVoiceSwitch,
                ancSwitchConfSupported = profile.supportsAncSwitchConf,
                touchSupported = profile.supportsTouchSettings,
                hidesSingleTapTouch = profile.hidesSingleTapTouch,
                touchProtocol = profile.touchProtocol,
                lhdcSupported = profile.supportsLhdc,
                ldacSupported = profile.supportsLdac,
                lc3Supported = profile.supportsLc3,
                wearDetectionSupported = profile.supportsWearDetection,
                dynamicBassSupported = profile.supportsDynamicBass,
                lhdcEnabled = false,
                eqPresetIds = listOf(0, 1, 2),
                currentEqPreset = 1,
                eqProfile = PeEqCodec.defaultPreviewProfile(profile.defaultBandCount),
                eqHardwareEditable = true,
                eqStatusMessage = "Demo · ${profile.defaultBandCount}-band PEQ ready",
                protocolType = proto,
            )
        }
        saveSnapshotForActive()
        log("Switched to simulated $displayName (${proto.label})")
    }

    fun loadSimulatedOfficialUsb(macAddress: String, displayName: String, savedEq: PeEqCodec.Profile? = null) {
        if (!BuildConfig.DEBUG) return
        val profile = DeviceProfiles.resolve(displayName)
        val caps = profile.usbCapabilities ?: UsbCapabilities.SPV_FLAGSHIP_DAC
        val fw = when (caps.protocolFamily) {
            UsbProtocolFamily.SPV -> "1.2.0"
            UsbProtocolFamily.SYNOPSYS -> "2.1.0.4"
            else -> null
        }
        loadSimulatedUsbDac(
            mac = macAddress,
            displayName = displayName,
            caps = caps,
            fw = fw,
            dacWorkMode = if (caps.supportsAmpMode) 0 else null,
            usbOutputMode = if (caps.gainStyle == UsbGainStyle.TWO_STEP_LOW_HIGH) 1 else null,
            usbPresetGain = if (caps.gainStyle == UsbGainStyle.THREE_STEP_PRESET) 1 else null,
            dacFilterIndex = if (caps.supportsDacFilter) 1 else null,
            usbVolume = if (caps.supportsVolume) 72 else null,
            usbLedMode = when (caps.ledStyle) {
                UsbLedStyle.BINARY_SWITCH -> 1
                UsbLedStyle.THREE_STATE_COMTURE -> 0
                UsbLedStyle.NONE -> null
            },
            usbMicGainDb = if (caps.supportsMicGain) 0f else null,
            usbEqPostGainDb = if (caps.supportsEqPostGain) 0f else null,
            usbEqPostGainEnabled = false,
            currentEqPreset = if (caps.supportsHardwareEqPresets) 0 else -1,
            savedEq = savedEq,
        )
    }

    fun loadSimulatedEchoA(savedEq: PeEqCodec.Profile? = null) {
        if (!BuildConfig.DEBUG) return
        loadSimulatedUsbDac(
            mac = SIM_ECHO_A_MAC,
            displayName = "MOONDROP Echo-A",
            caps = UsbCapabilities.ECHO_A,
            fw = "1.0.2",
            usbMicGainDb = 0f,
            usbMicEncEnabled = false,
            usbMicMonitorEnabled = false,
            savedEq = savedEq,
        )
    }

    fun loadSimulatedDawnPro() {
        if (!BuildConfig.DEBUG) return
        loadSimulatedUsbDac(
            mac = SIM_DAWN_PRO_MAC,
            displayName = "MOONDROP DAWN PRO",
            caps = UsbCapabilities.COMTURE_DAC,
            fw = null,
            usbVolume = 72,
            usbOutputMode = 1,
            dacFilterIndex = 2,
            usbLedMode = 0,
        )
    }

    fun loadSimulatedDawnPro2(savedEq: PeEqCodec.Profile? = null) {
        if (!BuildConfig.DEBUG) return
        val caps = DeviceProfiles.resolve("MOONDROP DAWN PRO 2").usbCapabilities ?: UsbCapabilities.SPV_FLAGSHIP_DAC
        loadSimulatedUsbDac(
            mac = SIM_DAWN_PRO_2_MAC,
            displayName = "MOONDROP DAWN PRO 2",
            caps = caps,
            fw = "1.5",
            dacWorkMode = 1,
            usbPresetGain = null,
            dacFilterIndex = 2,
            usbLedMode = 1,
            usbMicGainDb = null,
            usbEqPostGainDb = null,
            usbEqPostGainEnabled = false,
            currentEqPreset = 0,
            savedEq = savedEq,
        )
    }

    fun loadSimulatedChu2Dsp(savedEq: PeEqCodec.Profile? = null) {
        if (!BuildConfig.DEBUG) return
        loadSimulatedUsbDac(
            mac = SIM_CHU2_DSP_MAC,
            displayName = "MOONDROP CHU2 DSP",
            caps = UsbCapabilities.JIU_DSP,
            fw = null,
            savedEq = savedEq,
        )
    }

    fun loadSimulatedFreeDsp(savedEq: PeEqCodec.Profile? = null) {
        if (!BuildConfig.DEBUG) return
        loadSimulatedUsbDac(
            mac = SIM_FREEDSP_MAC,
            displayName = "MOONDROP FreeDSP",
            caps = UsbCapabilities.SYNOPSYS_FREEMAN3,
            fw = "2.1.0.4",
            currentEqPreset = 0,
            savedEq = savedEq,
        )
    }

    private fun loadSimulatedUsbDac(
        mac: String,
        displayName: String,
        caps: UsbCapabilities,
        fw: String? = null,
        dacWorkMode: Int? = null,
        usbOutputMode: Int? = null,
        usbPresetGain: Int? = null,
        dacFilterIndex: Int? = null,
        usbVolume: Int? = null,
        usbLedMode: Int? = null,
        usbMicGainDb: Float? = null,
        usbMicEncEnabled: Boolean = false,
        usbMicMonitorEnabled: Boolean = false,
        usbEqPostGainDb: Float? = null,
        usbEqPostGainEnabled: Boolean = false,
        currentEqPreset: Int = -1,
        savedEq: PeEqCodec.Profile? = null,
    ) {
        if (!BuildConfig.DEBUG) return
        val snap = snapshots[mac]
        if (snap != null) {
            restoreOrInitForDevice(
                name = displayName,
                macAddress = mac,
                isConnected = true,
                isSimulated = true,
                isUsb = true,
                usbCapabilities = caps,
            )
            return
        }
        val profile = DeviceProfiles.resolve(displayName)
        val bandCount = caps.bandCount.coerceAtLeast(5)
        _state.update {
            it.copy(
                deviceName = displayName,
                activeProfileName = profile.keyword,
                deviceImageRes = profile.imageRes,
                macAddress = mac,
                isSimulatedDevice = true,
                isUsbDevice = true,
                isSingleBattery = false,
                isSpeaker = false,
                usbCapabilities = caps,
                firmwareVersion = fw,
                dacWorkMode = dacWorkMode,
                usbOutputMode = usbOutputMode,
                usbPresetGain = usbPresetGain,
                dacFilterIndex = dacFilterIndex,
                usbVolume = usbVolume,
                usbLedMode = usbLedMode,
                usbMicGainDb = usbMicGainDb,
                usbMicEncEnabled = usbMicEncEnabled,
                usbMicMonitorEnabled = usbMicMonitorEnabled,
                usbEqPostGainDb = usbEqPostGainDb,
                usbEqPostGainEnabled = usbEqPostGainEnabled,
                channelBalance = 0,
                maxBandCount = bandCount,
                isConnecting = false,
                isConnected = true,
                leftBattery = null,
                rightBattery = null,
                caseBattery = null,
                supportsCaseBattery = false,
                overallBattery = null,
                ancMode = AncMode.NORMAL,
                supportedAncModes = emptyList(),
                supportsWind = false,
                gainLevel = null,
                supportsGain = false,
                supportsLed = false,
                supportsSpatial = false,
                dualDeviceSupported = false,
                promptSoundSupported = false,
                eqPresetIds = if (caps.supportsHardwareEqPresets) listOf(0, 1, 2, 3) else emptyList(),
                currentEqPreset = currentEqPreset,
                eqProfile = savedEq ?: PeEqCodec.defaultPreviewProfile(bandCount),
                eqHardwareEditable = caps.supportsHardwareEq,
                eqStatusMessage = if (caps.supportsHardwareEq) {
                    "Demo · ${caps.bandCount}-band DSP ready (${caps.sampleRateLabel})"
                } else {
                    "Demo · Hardware DAC controls active"
                },
                protocolType = caps.protocolFamily.protocolType,
            )
        }
        saveSnapshotForActive()
        log("Switched to live demo $displayName (${caps.protocolFamily.protocolType.label})")
    }
}
