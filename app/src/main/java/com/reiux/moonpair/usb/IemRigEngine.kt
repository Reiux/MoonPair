package com.reiux.moonpair.usb

import com.reiux.moonpair.bluetooth.PeEqCodec
import com.reiux.moonpair.bluetooth.UsbCapabilities
import com.reiux.moonpair.bluetooth.UsbGainStyle
import com.reiux.moonpair.prefs.SavedEqPreset
import java.util.UUID
import kotlin.math.roundToInt

enum class IemFormFactor(val wireKey: String) {
    IEM("iem"),
    HEADPHONE("headphone"),
    FLATHEAD("flathead"),
    CUSTOM("custom"),
    ;

    companion object {
        fun fromKey(raw: String?): IemFormFactor =
            entries.firstOrNull { it.wireKey == raw } ?: IEM
    }
}

/**
 * Virtual IEM / Headphone "Gear Rack" profile for USB-C DACs & DSP cables.
 * Defaults to shared across all USB DACs ([pinnedDacKey] == null); per-DAC hardware
 * overrides are strictly filtered against [UsbCapabilities] at switch time.
 */
data class IemRigProfile(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val formFactor: IemFormFactor = IemFormFactor.IEM,
    val pinnedDacKey: String? = null,
    val peqPresetId: String? = null,
    val hardwareSlotIndex: Int? = null,
    val dacFilterIndex: Int? = null,
    val gainTier: Int? = null,
    val ampMode: Int? = null,
    val micEncEnabled: Boolean? = null,
    val micMonitorEnabled: Boolean? = null,
    val safeVolumeCapPct: Int? = null,
    val customFrCurveId: String? = null,
) {
    fun appliesToDac(dacKey: String?): Boolean =
        pinnedDacKey.isNullOrBlank() || (!dacKey.isNullOrBlank() && pinnedDacKey == dacKey)
}

enum class VolumeCapTarget {
    NONE,
    HARDWARE_COMTURE,
    ANDROID_MEDIA_STREAM,
}

/**
 * Deterministic, ordered execution plan emitted by [RigSwitchPlanner].
 * Enforces safety-first ordering: downward-only volume cap ALWAYS executes before
 * gain/amp changes and RAM PEQ writes.
 */
data class RigSwitchPlan(
    val rig: IemRigProfile,
    val volumeCapTarget: VolumeCapTarget = VolumeCapTarget.NONE,
    val targetVolumePct: Int? = null,
    val dacFilterIndex: Int? = null,
    val twoStepOutputMode: Int? = null,
    val threeStepPresetGain: Int? = null,
    val ampMode: Int? = null,
    val micEncEnabled: Boolean? = null,
    val micMonitorEnabled: Boolean? = null,
    val ramPeqPreset: SavedEqPreset? = null,
    val hardwareSlotIndex: Int? = null,
)

object RigSwitchPlanner {

    fun availableRigsForDac(allRigs: List<IemRigProfile>, dacKey: String?): List<IemRigProfile> =
        allRigs.filter { it.appliesToDac(dacKey) }

    /**
     * Computes a strictly downward-only safe volume cap + capability-filtered hardware plan.
     *
     * @param currentHardwareVolPct Current Comture 0..100 volume (when [UsbCapabilities.supportsVolume])
     * @param currentMediaVolPct Current Android STREAM_MUSIC volume scaled 0..100
     */
    fun planSwitch(
        rig: IemRigProfile,
        caps: UsbCapabilities,
        savedPresets: List<SavedEqPreset>,
        currentHardwareVolPct: Int? = null,
        currentMediaVolPct: Int? = null,
    ): RigSwitchPlan {
        val safeCap = rig.safeVolumeCapPct?.coerceIn(10, 100)
        var capTarget = VolumeCapTarget.NONE
        var targetVol: Int? = null

        if (safeCap != null) {
            if (caps.supportsVolume) {
                if (currentHardwareVolPct != null && currentHardwareVolPct > safeCap) {
                    capTarget = VolumeCapTarget.HARDWARE_COMTURE
                    targetVol = safeCap
                }
            } else {
                if (currentMediaVolPct != null && currentMediaVolPct > safeCap) {
                    capTarget = VolumeCapTarget.ANDROID_MEDIA_STREAM
                    targetVol = safeCap
                }
            }
        }

        val filter = rig.dacFilterIndex?.takeIf { caps.supportsDacFilter && it in 1..5 }
        val twoStepGain = when (caps.gainStyle) {
            UsbGainStyle.TWO_STEP_LOW_HIGH -> rig.gainTier?.coerceIn(0, 1)
            else -> null
        }
        val threeStepGain = when (caps.gainStyle) {
            UsbGainStyle.THREE_STEP_PRESET -> rig.gainTier?.coerceIn(0, 2)
            else -> null
        }
        val amp = rig.ampMode?.takeIf { caps.supportsAmpMode && it in 0..1 }
        val enc = rig.micEncEnabled?.takeIf { caps.supportsMicEnc }
        val mon = rig.micMonitorEnabled?.takeIf { caps.supportsMicMonitor }

        val matchedPreset = if (caps.supportsHardwareEq && !rig.peqPresetId.isNullOrBlank()) {
            savedPresets.firstOrNull { it.id == rig.peqPresetId }
        } else {
            null
        }
        val slot = if (matchedPreset == null && caps.supportsHardwareEqPresets) {
            rig.hardwareSlotIndex?.takeIf { it in 0..7 }
        } else {
            null
        }

        return RigSwitchPlan(
            rig = rig,
            volumeCapTarget = capTarget,
            targetVolumePct = targetVol,
            dacFilterIndex = filter,
            twoStepOutputMode = twoStepGain,
            threeStepPresetGain = threeStepGain,
            ampMode = amp,
            micEncEnabled = enc,
            micMonitorEnabled = mon,
            ramPeqPreset = matchedPreset,
            hardwareSlotIndex = slot,
        )
    }

    /** Converts a 0..100 percentage cap into an Android AudioManager stream index, rounding down for safety. */
    fun mediaIndexForPercentCap(capPct: Int, maxStreamIndex: Int): Int {
        if (maxStreamIndex <= 0) return 0
        val clamped = capPct.coerceIn(0, 100)
        return ((clamped * maxStreamIndex) / 100.0).toInt().coerceIn(0, maxStreamIndex)
    }

    /** Converts Android AudioManager stream index to 0..100 percent for comparison. */
    fun percentForMediaIndex(currentIndex: Int, maxStreamIndex: Int): Int {
        if (maxStreamIndex <= 0) return 0
        return ((currentIndex.coerceIn(0, maxStreamIndex) * 100.0) / maxStreamIndex).roundToInt().coerceIn(0, 100)
    }

    private fun escape(s: String): String =
        s.replace("\\", "\\\\").replace("\t", " ").replace("\n", " ").replace("\r", " ")

    fun encodeRigs(rigs: List<IemRigProfile>): String {
        if (rigs.isEmpty()) return ""
        return buildString {
            append("RIGS_V1\n")
            for (r in rigs.take(64)) {
                append(escape(r.id)).append('\t')
                    .append(escape(r.name.trim().take(48))).append('\t')
                    .append(r.formFactor.wireKey).append('\t')
                    .append(escape(r.pinnedDacKey.orEmpty())).append('\t')
                    .append(escape(r.peqPresetId.orEmpty())).append('\t')
                    .append(r.hardwareSlotIndex?.toString().orEmpty()).append('\t')
                    .append(r.dacFilterIndex?.toString().orEmpty()).append('\t')
                    .append(r.gainTier?.toString().orEmpty()).append('\t')
                    .append(r.ampMode?.toString().orEmpty()).append('\t')
                    .append(r.micEncEnabled?.toString().orEmpty()).append('\t')
                    .append(r.micMonitorEnabled?.toString().orEmpty()).append('\t')
                    .append(r.safeVolumeCapPct?.toString().orEmpty()).append('\t')
                    .append(escape(r.customFrCurveId.orEmpty())).append('\n')
            }
        }
    }

    fun decodeRigs(raw: String?): List<IemRigProfile> {
        if (raw.isNullOrBlank()) return emptyList()
        val lines = raw.lineSequence().filter { it.isNotBlank() }.toList()
        val data = if (lines.firstOrNull()?.trim() == "RIGS_V1") lines.drop(1) else lines
        return data.take(64).mapNotNull { line ->
            val c = line.split('\t')
            if (c.size < 12) return@mapNotNull null
            val id = c[0].trim()
            val name = c[1].trim().take(48)
            if (id.isEmpty() || name.isEmpty()) return@mapNotNull null
            IemRigProfile(
                id = id,
                name = name,
                formFactor = IemFormFactor.fromKey(c[2].trim()),
                pinnedDacKey = c[3].trim().ifEmpty { null },
                peqPresetId = c[4].trim().ifEmpty { null },
                hardwareSlotIndex = c[5].trim().toIntOrNull()?.takeIf { it in 0..7 },
                dacFilterIndex = c[6].trim().toIntOrNull()?.takeIf { it in 1..5 },
                gainTier = c[7].trim().toIntOrNull()?.takeIf { it in 0..2 },
                ampMode = c[8].trim().toIntOrNull()?.takeIf { it in 0..1 },
                micEncEnabled = c[9].trim().toBooleanStrictOrNull(),
                micMonitorEnabled = c[10].trim().toBooleanStrictOrNull(),
                safeVolumeCapPct = c[11].trim().toIntOrNull()?.coerceIn(10, 100),
                customFrCurveId = c.getOrNull(12)?.trim()?.ifEmpty { null },
            )
        }
    }
}
