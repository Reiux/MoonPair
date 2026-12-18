package com.reiux.moonpair.bluetooth

import com.reiux.moonpair.prefs.SavedEqPreset
import com.reiux.moonpair.usb.IemFormFactor
import com.reiux.moonpair.usb.IemRigProfile
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Equalizer APO / Squiglink / AutoEQ `.txt` parser, exporter, band-count adapter,
 * and JSON backup/restore codec for Cross-Device PEQ Library sharing.
 */
object SquiglinkEqParser {

    data class ParseResult(
        val profile: PeEqCodec.Profile,
        val rawBandCount: Int,
        val adaptedNote: String?,
        val suggestedName: String?,
    )

    private const val MAX_PARAMETRIC_LINES = 2000
    private const val MAX_PARAMETRIC_TEXT_LEN = 256 * 1024
    private const val MAX_PARAMETRIC_LINE_LEN = 512
    private const val MAX_PARSED_BANDS = 64
    private const val MAX_IMPORT_PRESETS = 200
    private const val MAX_IMPORT_BANDS_PER_PRESET = 32
    private const val MAX_IMPORT_TEXT_LEN = 128
    private const val MAX_IMPORT_JSON_LEN = 2 * 1024 * 1024

    private val PREAMP_REGEX = Regex(
        """^\s*Preamp\s*:\s*([+-]?\d+(?:\.\d+)?)\s*(?:dB)?""",
        RegexOption.IGNORE_CASE,
    )

    // Matches standard Equalizer APO / Squiglink / Oratory1990 / Crinacle lines:
    //   Filter 1: ON PK Fc 105 Hz Gain 3.8 dB Q 0.71
    //   Filter 2: ON LSC Fc 80 Hz Gain 2.5 dB Q 0.70
    //   Filter 3: ON PEQ Fc 3200 Hz Gain -2.1 dB Q 2.40
    private val FILTER_REGEX = Regex(
        """^\s*Filter\s*\d*\s*:\s*(ON|OFF)\s+([A-Za-z0-9]+)\s+Fc\s+(\d+(?:\.\d+)?)\s*(?:Hz)?\s+Gain\s+([+-]?\d+(?:\.\d+)?)\s*(?:dB)?(?:\s+Q\s+(\d+(?:\.\d+)?))?""",
        RegexOption.IGNORE_CASE,
    )

    fun parseParametricEqText(
        raw: String,
        targetBandCount: Int,
        fallbackName: String? = null,
        peakingOnly: Boolean = false,
    ): ParseResult? {
        if (raw.length > MAX_PARAMETRIC_TEXT_LEN) return null
        var parsedPreamp: Float? = null
        val parsedBands = mutableListOf<PeEqCodec.Band>()
        var headerName: String? = null

        for (rawLine in raw.lineSequence().take(MAX_PARAMETRIC_LINES)) {
            if (rawLine.length > MAX_PARAMETRIC_LINE_LEN) continue
            val line = rawLine.trim()
            if (line.isEmpty()) continue
            if (line.startsWith("#")) {
                if (headerName == null) {
                    val candidate = line.removePrefix("#").trim()
                    if (candidate.length in 2..48 && !candidate.startsWith("http", ignoreCase = true)) {
                        headerName = candidate
                    }
                }
                continue
            }

            PREAMP_REGEX.find(line)?.let { m ->
                parsedPreamp = m.groupValues[1].toFloatOrNull()?.takeIf { it.isFinite() }?.coerceIn(-12f, 12f)
                return@let
            }

            if (parsedBands.size >= MAX_PARSED_BANDS) break

            FILTER_REGEX.find(line)?.let { m ->
                val enabled = m.groupValues[1].equals("ON", ignoreCase = true)
                if (!enabled) return@let
                val typeToken = m.groupValues[2].uppercase(Locale.US)
                val freq = m.groupValues[3].toFloatOrNull()?.takeIf { it.isFinite() }?.roundToInt()?.coerceIn(20, 20000) ?: return@let
                val gain = m.groupValues[4].toFloatOrNull()?.takeIf { it.isFinite() }?.coerceIn(-12f, 12f) ?: return@let
                val q = m.groupValues[5].toFloatOrNull()?.takeIf { it.isFinite() }?.coerceIn(0.2f, 12f) ?: 0.71f
                val parsedType = when (typeToken) {
                    "LS", "LSC", "LSQ" -> PeEqCodec.FilterType.LOW_SHELF
                    "HS", "HSC", "HSQ" -> PeEqCodec.FilterType.HIGH_SHELF
                    "LP", "LPQ", "LPF" -> PeEqCodec.FilterType.LOW_PASS
                    "HP", "HPQ", "HPF" -> PeEqCodec.FilterType.HIGH_PASS
                    else -> PeEqCodec.FilterType.PEAKING
                }
                val filterType = if (peakingOnly) PeEqCodec.FilterType.PEAKING else parsedType
                val adjustedQ = if (peakingOnly && (parsedType == PeEqCodec.FilterType.LOW_SHELF || parsedType == PeEqCodec.FilterType.HIGH_SHELF)) {
                    q.coerceIn(0.45f, 0.75f)
                } else {
                    q
                }
                parsedBands.add(
                    PeEqCodec.Band(
                        freq = freq,
                        gainDb = (gain * 10f).roundToInt() / 10f,
                        q = (adjustedQ * 100f).roundToInt() / 100f,
                        filterType = filterType,
                    ),
                )
            }
            if (parsedBands.size >= MAX_PARSED_BANDS) break
        }

        if (parsedBands.isEmpty()) return null

        val safeTarget = targetBandCount.coerceIn(1, 32)
        val rawCount = parsedBands.size
        val adaptedBands = adaptBands(parsedBands, safeTarget)
        val baseProfile = PeEqCodec.Profile(
            preampDb = parsedPreamp ?: 0f,
            bands = adaptedBands,
        )
        val finalProfile = if (parsedPreamp != null) baseProfile else baseProfile.withAutoPreamp()
        val note = when {
            rawCount > safeTarget -> "Imported $rawCount bands, matched to $safeTarget on this device"
            rawCount < safeTarget -> "Imported $rawCount of $safeTarget bands"
            else -> "Imported $rawCount bands"
        }

        return ParseResult(
            profile = finalProfile,
            rawBandCount = rawCount,
            adaptedNote = note,
            suggestedName = fallbackName?.takeIf { it.isNotBlank() } ?: headerName,
        )
    }

    /**
     * Adapts any PEQ profile seamlessly across devices with different hardware band counts
     * (e.g., 5-band BT earbud <-> 8-band Echo-A <-> 9-band Synopsys <-> 10/32-band SPV).
     */
    fun adaptProfileToBandCount(
        profile: PeEqCodec.Profile,
        targetBandCount: Int,
        contract: DspHardwareContract? = null,
    ): PeEqCodec.Profile {
        val safeTarget = targetBandCount.coerceIn(1, 32)
        val effectiveContract = contract ?: DspHardwareContract.defaultBt(bandCount = safeTarget)
        if (profile.bands.size > safeTarget || profile.bands.any { it.filterType !in effectiveContract.supportedFilterTypes }) {
            return StudioDspEngine.compileProfileToContract(profile, effectiveContract)
        }
        if (profile.bands.size == safeTarget) return profile.withAutoPreamp(effectiveContract.sampleRateHz)
        val adapted = adaptBands(profile.bands, safeTarget)
        return PeEqCodec.Profile(profile.preampDb, adapted).withAutoPreamp(effectiveContract.sampleRateHz)
    }

    fun adaptBands(source: List<PeEqCodec.Band>, targetBandCount: Int): List<PeEqCodec.Band> {
        val safeTarget = targetBandCount.coerceIn(1, 32)
        val sanitizedSource = source.map { band ->
            band.copy(
                freq = band.freq.coerceIn(20, 20000),
                gainDb = if (band.gainDb.isFinite()) band.gainDb.coerceIn(-12f, 12f) else 0f,
                q = if (band.q.isFinite()) band.q.coerceIn(0.2f, 12f) else 0.707f,
            )
        }
        if (sanitizedSource.size == safeTarget) return sanitizedSource

        if (sanitizedSource.size > safeTarget) {
            // Rank by perceptual impact (|gain| / sqrt(Q)) so the most audible shaping is preserved,
            // then restore ascending frequency order.
            val kept = sanitizedSource
                .mapIndexed { idx, band ->
                    val safeGain = if (band.gainDb.isFinite()) band.gainDb else 0f
                    val safeQ = if (band.q.isFinite()) band.q.coerceAtLeast(0.25f) else 0.707f
                    val impact = abs(safeGain) / sqrt(safeQ)
                    Triple(idx, band, if (impact.isFinite()) impact else 0f)
                }
                .sortedByDescending { it.third }
                .take(safeTarget)
                .map { it.second }
                .sortedBy { it.freq }
            return kept
        }

        // Pad with neutral 0 dB bands at unused default frequencies
        val defaults = PeEqCodec.defaultPreviewProfile(safeTarget).bands
        val out = sanitizedSource.toMutableList()
        for (candidate in defaults) {
            if (out.size >= safeTarget) break
            val alreadyNear = out.any { abs(it.freq - candidate.freq) < (candidate.freq * 0.15f).coerceAtLeast(25f) }
            if (!alreadyNear) {
                out.add(PeEqCodec.Band(freq = candidate.freq, gainDb = 0f, q = 1.0f))
            }
        }
        var fallbackFreq = 1000
        while (out.size < safeTarget) {
            out.add(PeEqCodec.Band(freq = fallbackFreq, gainDb = 0f, q = 1.0f))
            fallbackFreq = (fallbackFreq + 1500).coerceAtMost(18000)
        }
        return out.sortedBy { it.freq }
    }

    fun formatAsAutoEqText(name: String, profile: PeEqCodec.Profile): String {
        val safeName = name.replace('\r', ' ').replace('\n', ' ').trim().ifBlank { "MoonPair Preset" }
        val safePreamp = if (profile.preampDb.isFinite()) profile.preampDb.coerceIn(-12f, 12f) else 0f
        val sb = StringBuilder()
        sb.appendLine("# $safeName")
        sb.appendLine(String.format(Locale.US, "Preamp: %.1f dB", safePreamp))
        profile.bands.forEachIndexed { idx, band ->
            val typeCode = when (band.filterType) {
                PeEqCodec.FilterType.LOW_SHELF -> "LSC"
                PeEqCodec.FilterType.HIGH_SHELF -> "HSC"
                PeEqCodec.FilterType.LOW_PASS -> "LPQ"
                PeEqCodec.FilterType.HIGH_PASS -> "HPQ"
                PeEqCodec.FilterType.PEAKING -> "PK"
            }
            val safeFreq = band.freq.coerceIn(20, 20000)
            val safeGain = if (band.gainDb.isFinite()) band.gainDb.coerceIn(-12f, 12f) else 0f
            val safeQ = if (band.q.isFinite()) band.q.coerceIn(0.2f, 12f) else 0.707f
            sb.appendLine(
                String.format(
                    Locale.US,
                    "Filter %d: ON %s Fc %d Hz Gain %.1f dB Q %.2f",
                    idx + 1,
                    typeCode,
                    safeFreq,
                    safeGain,
                    safeQ,
                ),
            )
        }
        return sb.toString().trimEnd()
    }

    fun exportLibraryJson(
        presets: List<SavedEqPreset>,
        rigs: List<IemRigProfile> = emptyList(),
    ): String {
        val root = JSONObject()
        root.put("format", "moonpair_peq_library")
        root.put("version", 2)
        val arr = JSONArray()
        for (p in presets) {
            val obj = JSONObject()
            obj.put("id", p.id)
            obj.put("name", p.name)
            val safePreamp = if (p.preampDb.isFinite()) p.preampDb.toDouble() else 0.0
            obj.put("preamp", safePreamp)
            if (!p.sourceDevice.isNullOrBlank()) {
                obj.put("sourceDevice", p.sourceDevice)
            }
            val bArr = JSONArray()
            for (b in p.bands) {
                val bo = JSONObject()
                bo.put("f", b.freq)
                bo.put("g", if (b.gainDb.isFinite()) b.gainDb.toDouble() else 0.0)
                bo.put("q", if (b.q.isFinite() && b.q > 0f) b.q.toDouble() else 1.0)
                bo.put("t", b.filterType.wireCode)
                bArr.put(bo)
            }
            obj.put("bands", bArr)
            arr.put(obj)
        }
        root.put("presets", arr)
        if (rigs.isNotEmpty()) {
            val rArr = JSONArray()
            for (r in rigs) {
                val ro = JSONObject()
                ro.put("id", r.id)
                ro.put("name", r.name)
                ro.put("formFactor", r.formFactor.wireKey)
                r.pinnedDacKey?.let { ro.put("pinnedDacKey", it) }
                r.peqPresetId?.let { ro.put("peqPresetId", it) }
                r.hardwareSlotIndex?.let { ro.put("hardwareSlotIndex", it) }
                r.dacFilterIndex?.let { ro.put("dacFilterIndex", it) }
                r.gainTier?.let { ro.put("gainTier", it) }
                r.ampMode?.let { ro.put("ampMode", it) }
                r.micEncEnabled?.let { ro.put("micEncEnabled", it) }
                r.micMonitorEnabled?.let { ro.put("micMonitorEnabled", it) }
                r.safeVolumeCapPct?.let { ro.put("safeVolumeCapPct", it) }
                r.customFrCurveId?.let { ro.put("customFrCurveId", it) }
                rArr.put(ro)
            }
            root.put("iemRigs", rArr)
        }
        return root.toString(2)
    }

    fun importRigsFromLibraryJson(raw: String): List<IemRigProfile> {
        if (raw.length > MAX_IMPORT_JSON_LEN) return emptyList()
        return try {
            val trimmed = raw.trim()
            if (!trimmed.startsWith("{")) return emptyList()
            val arr = JSONObject(trimmed).optJSONArray("iemRigs") ?: return emptyList()
            buildList {
                for (i in 0 until minOf(arr.length(), 64)) {
                    val ro = arr.optJSONObject(i) ?: continue
                    val name = ro.optString("name").trim().take(48)
                    if (name.isEmpty()) continue
                    add(
                        IemRigProfile(
                            id = ro.optString("id").trim().ifEmpty { "${System.currentTimeMillis()}_rig_$i" },
                            name = name,
                            formFactor = IemFormFactor.fromKey(ro.optString("formFactor")),
                            pinnedDacKey = ro.optString("pinnedDacKey").trim().ifEmpty { null },
                            peqPresetId = ro.optString("peqPresetId").trim().ifEmpty { null },
                            hardwareSlotIndex = if (ro.has("hardwareSlotIndex")) ro.optInt("hardwareSlotIndex").takeIf { it in 0..7 } else null,
                            dacFilterIndex = if (ro.has("dacFilterIndex")) ro.optInt("dacFilterIndex").takeIf { it in 1..5 } else null,
                            gainTier = if (ro.has("gainTier")) ro.optInt("gainTier").takeIf { it in 0..2 } else null,
                            ampMode = if (ro.has("ampMode")) ro.optInt("ampMode").takeIf { it in 0..1 } else null,
                            micEncEnabled = if (ro.has("micEncEnabled")) ro.optBoolean("micEncEnabled") else null,
                            micMonitorEnabled = if (ro.has("micMonitorEnabled")) ro.optBoolean("micMonitorEnabled") else null,
                            safeVolumeCapPct = if (ro.has("safeVolumeCapPct")) ro.optInt("safeVolumeCapPct").coerceIn(10, 100) else null,
                            customFrCurveId = ro.optString("customFrCurveId").trim().ifEmpty { null },
                        ),
                    )
                }
            }
        } catch (_: Throwable) {
            emptyList()
        }
    }

    fun importLibraryJson(raw: String): List<SavedEqPreset> {
        if (raw.length > MAX_IMPORT_JSON_LEN) return emptyList()
        return try {
            val trimmed = raw.trim()
            val arr = if (trimmed.startsWith("[")) {
                JSONArray(trimmed)
            } else {
                JSONObject(trimmed).optJSONArray("presets") ?: return emptyList()
            }
            buildList {
                val presetLimit = minOf(arr.length(), MAX_IMPORT_PRESETS)
                for (i in 0 until presetLimit) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val name = obj.optString("name").trim().take(MAX_IMPORT_TEXT_LEN).ifEmpty { "Imported EQ ${i + 1}" }
                    val preamp = (obj.optDouble("preamp", 0.0).takeIf { it.isFinite() } ?: 0.0).toFloat().coerceIn(-12f, 12f)
                    val sourceDevice = obj.optString("sourceDevice").trim().take(MAX_IMPORT_TEXT_LEN).ifEmpty { null }
                    val bArr = obj.optJSONArray("bands") ?: continue
                    val bands = buildList {
                        val bandLimit = minOf(bArr.length(), MAX_IMPORT_BANDS_PER_PRESET)
                        for (j in 0 until bandLimit) {
                            val bo = bArr.optJSONObject(j) ?: continue
                            add(
                                PeEqCodec.Band(
                                    freq = bo.optInt("f", 1000).coerceIn(20, 20000),
                                    gainDb = (bo.optDouble("g", 0.0).takeIf { it.isFinite() } ?: 0.0).toFloat().coerceIn(-12f, 12f),
                                    q = (bo.optDouble("q", 1.0).takeIf { it.isFinite() } ?: 1.0).toFloat().coerceIn(0.2f, 12f),
                                    filterType = PeEqCodec.FilterType.fromWire(bo.optInt("t", 0))
                                        ?: PeEqCodec.FilterType.PEAKING,
                                ),
                            )
                        }
                    }
                    if (bands.isNotEmpty()) {
                        val id = obj.optString("id").trim().take(MAX_IMPORT_TEXT_LEN).takeIf { it.isNotBlank() }
                            ?: "${System.currentTimeMillis()}_$i"
                        add(
                            SavedEqPreset(
                                id = id,
                                name = name,
                                preampDb = preamp,
                                bands = bands,
                                sourceDevice = sourceDevice,
                            ),
                        )
                    }
                }
            }
        } catch (_: Throwable) {
            emptyList()
        }
    }
}
