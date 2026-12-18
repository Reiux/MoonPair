package com.reiux.moonpair.usb

import com.reiux.moonpair.bluetooth.PeEqCodec
import com.reiux.moonpair.prefs.SavedEqPreset
import java.security.MessageDigest
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Stable, privacy-safe USB DAC identity (hashes hardware serial numbers so raw
 * serials never appear in logs or exports, and stays stable across USB replugs/reboots
 * unlike Android's ephemeral `UsbDevice.deviceId`).
 */
object UsbDacIdentity {
    fun stableKey(
        vendorId: Int,
        productId: Int,
        serialNumber: String?,
        modelFallback: String,
    ): String {
        val vp = String.format(Locale.US, "%04X:%04X", vendorId and 0xFFFF, productId and 0xFFFF)
        val cleanSerial = serialNumber?.trim().orEmpty()
        if (cleanSerial.length >= 4 && !cleanSerial.all { it == '0' || it == 'F' || it == 'f' }) {
            val digest = sha256Short("S:$vp:$cleanSerial", 8)
            return "DAC:$vp:S_$digest"
        }
        val cleanModel = modelFallback
            .uppercase(Locale.US)
            .replace(Regex("[^A-Z0-9]+"), "_")
            .trim('_')
            .take(24)
            .ifEmpty { "GENERIC" }
        return "DAC:$vp:M_$cleanModel"
    }

    internal fun sha256Short(input: String, hexChars: Int): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        val sb = StringBuilder(hexChars)
        for (b in bytes) {
            if (sb.length >= hexChars) break
            sb.append(String.format(Locale.US, "%02x", b.toInt() and 0xFF))
        }
        return sb.toString().take(hexChars)
    }
}

/**
 * Immutable first-write-only backup of a USB DSP hardware slot before MoonPair
 * ever overwrites that slot in flash.
 */
data class UsbFactoryVaultEntry(
    val dacKey: String,
    val slotIndex: Int,
    val capturedAtMs: Long,
    val profile: PeEqCodec.Profile,
    val contentHash: String = UsbNvramVault.profileContentHash(profile),
) {
    val storageKey: String get() = UsbNvramVault.slotKey(dacKey, slotIndex)
}

/**
 * Pure-JVM Read-Before-Write Factory Vault, deterministic content-hash preset matcher,
 * and safe Comture mute/step math.
 */
object UsbNvramVault {

    fun slotKey(dacKey: String, slotIndex: Int): String = "$dacKey#$slotIndex"

    /**
     * Deterministic 16-hex SHA-256 digest of a PEQ profile's quantized wire parameters
     * so hardware readbacks match saved local presets regardless of float noise.
     */
    fun profileContentHash(profile: PeEqCodec.Profile): String {
        val sb = StringBuilder()
        val preTenths = (if (profile.preampDb.isFinite()) profile.preampDb.coerceIn(-12f, 12f) else 0f)
            .let { (it * 10f).roundToInt() }
        sb.append("p=").append(preTenths).append(';')
        for (b in profile.bands) {
            val f = b.freq.coerceIn(20, 20000)
            val gTenths = (if (b.gainDb.isFinite()) b.gainDb.coerceIn(-12f, 12f) else 0f)
                .let { (it * 10f).roundToInt() }
            val qHund = (if (b.q.isFinite()) b.q.coerceIn(0.2f, 12f) else 0.707f)
                .let { (it * 100f).roundToInt() }
            sb.append(f).append(',').append(gTenths).append(',').append(qHund).append(',').append(b.filterType.wireCode).append('|')
        }
        return UsbDacIdentity.sha256Short(sb.toString(), 16)
    }

    /** Matches a hardware-read PEQ profile against the user's saved library by band fingerprint. */
    fun matchSavedPresetByBands(
        hardwareProfile: PeEqCodec.Profile,
        savedPresets: List<SavedEqPreset>,
    ): SavedEqPreset? {
        val hwBandHash = profileContentHash(hardwareProfile.copy(preampDb = 0f))
        return savedPresets.firstOrNull { preset ->
            preset.bands.size == hardwareProfile.bands.size &&
                profileContentHash(PeEqCodec.Profile(0f, preset.bands)) == hwBandHash
        }
    }

    /**
     * Enforces first-write-only immutability: captures a factory snapshot ONLY if
     * `(dacKey, slotIndex)` is not already present in [existing].
     */
    fun captureIfAbsent(
        existing: Map<String, UsbFactoryVaultEntry>,
        dacKey: String,
        slotIndex: Int,
        hardwareProfile: PeEqCodec.Profile,
        nowMs: Long,
    ): Map<String, UsbFactoryVaultEntry> {
        val key = slotKey(dacKey, slotIndex)
        if (key in existing) return existing
        val entry = UsbFactoryVaultEntry(
            dacKey = dacKey,
            slotIndex = slotIndex,
            capturedAtMs = nowMs,
            profile = hardwareProfile,
        )
        return existing + (key to entry)
    }

    fun encodeVaultMap(entries: Map<String, UsbFactoryVaultEntry>): String {
        if (entries.isEmpty()) return ""
        return buildString {
            append("V1\n")
            for (e in entries.values) {
                val safeKey = e.dacKey.replace("\t", "_").replace("\n", "_")
                val pre = String.format(Locale.US, "%.2f", e.profile.preampDb.coerceIn(-12f, 12f))
                val bandsStr = e.profile.bands.joinToString(";") { b ->
                    String.format(
                        Locale.US,
                        "%d,%.2f,%.3f,%d",
                        b.freq.coerceIn(20, 20000),
                        b.gainDb.coerceIn(-12f, 12f),
                        b.q.coerceIn(0.2f, 12f),
                        b.filterType.wireCode,
                    )
                }
                append(safeKey).append('\t')
                    .append(e.slotIndex).append('\t')
                    .append(e.capturedAtMs).append('\t')
                    .append(e.contentHash).append('\t')
                    .append(pre).append('\t')
                    .append(bandsStr).append('\n')
            }
        }
    }

    fun decodeVaultMap(raw: String?): Map<String, UsbFactoryVaultEntry> {
        if (raw.isNullOrBlank()) return emptyMap()
        val out = LinkedHashMap<String, UsbFactoryVaultEntry>()
        val lines = raw.lineSequence().filter { it.isNotBlank() }.toList()
        val dataLines = if (lines.firstOrNull()?.trim() == "V1") lines.drop(1) else lines
        for (line in dataLines.take(128)) {
            val cols = line.split('\t')
            if (cols.size < 6) continue
            val dacKey = cols[0].trim()
            val slotIndex = cols[1].trim().toIntOrNull() ?: continue
            if (dacKey.isEmpty() || slotIndex !in 0..7) continue
            val capturedAtMs = cols[2].trim().toLongOrNull() ?: 0L
            val hash = cols[3].trim()
            val preamp = (cols[4].trim().toFloatOrNull() ?: 0f).coerceIn(-12f, 12f)
            val bands = cols[5].split(';').mapNotNull { token ->
                val parts = token.split(',')
                if (parts.size < 4) return@mapNotNull null
                val f = parts[0].toIntOrNull()?.coerceIn(20, 20000) ?: return@mapNotNull null
                val g = parts[1].toFloatOrNull()?.coerceIn(-12f, 12f) ?: return@mapNotNull null
                val q = parts[2].toFloatOrNull()?.coerceIn(0.2f, 12f) ?: return@mapNotNull null
                val t = PeEqCodec.FilterType.fromWire(parts[3].toIntOrNull() ?: 0) ?: PeEqCodec.FilterType.PEAKING
                PeEqCodec.Band(f, g, q, t)
            }.take(PeEqCodec.MAX_BANDS)
            if (bands.isNotEmpty()) {
                val prof = PeEqCodec.Profile(preamp, bands)
                val entry = UsbFactoryVaultEntry(
                    dacKey = dacKey,
                    slotIndex = slotIndex,
                    capturedAtMs = capturedAtMs,
                    profile = prof,
                    contentHash = hash.ifBlank { profileContentHash(prof) },
                )
                out[entry.storageKey] = entry
            }
        }
        return out
    }

    /** Pure Comture mute / restore helper: tapping mute saves non-zero volume and sends 0; unmuting restores it. */
    fun toggleMute(currentVolume: Int, savedPreMuteVolume: Int?): Pair<Int, Int?> {
        val safeCur = currentVolume.coerceIn(0, 100)
        return if (safeCur > 0) {
            0 to safeCur
        } else {
            val restored = (savedPreMuteVolume ?: 35).coerceIn(1, 100)
            restored to null
        }
    }

    fun stepVolume(currentVolume: Int, delta: Int): Int =
        (currentVolume + delta).coerceIn(0, 100)

    fun stepPostGainDb(currentDb: Float, deltaDb: Float): Float =
        (((currentDb + deltaDb) * 10f).roundToInt() / 10f).coerceIn(0f, 15f)
}
