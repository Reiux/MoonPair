package com.reiux.moonpair.bluetooth

import com.reiux.moonpair.network.MeasuredCurve
import java.io.ByteArrayOutputStream
import java.util.Base64
import java.util.Locale
import java.util.zip.Deflater
import java.util.zip.Inflater
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.roundToInt

/**
 * Standard coupler/rig identifiers for Rig-Guarded Cross-Device Acoustic Rebase.
 * Mixing different coupler standards (e.g. IEC 711 vs B&K 5128) yields invalid treble corrections
 * and is therefore strictly blocked with a clear user explanation.
 */
enum class MeasurementRig(val wireTag: String, val displayLabel: String) {
    IEC_711("711", "IEC 60318-4 (711)"),
    BK_5128("5128", "B&K 5128"),
    BK_4128("4128", "B&K 4128"),
    BK_4195("BK4195", "B&K 4195"),
    UNKNOWN("UNKNOWN", "Unknown Rig"),
    ;

    companion object {
        fun fromTag(raw: String?): MeasurementRig {
            val clean = raw?.trim()?.uppercase(Locale.US).orEmpty()
            return when {
                clean.contains("5128") -> BK_5128
                clean.contains("4128") -> BK_4128
                clean.contains("4195") -> BK_4195
                clean.contains("711") || clean.contains("60318") -> IEC_711
                else -> UNKNOWN
            }
        }
    }
}

data class TuningRecipeV1(
    val name: String,
    val sourceDevice: String = "",
    val measurementRig: MeasurementRig = MeasurementRig.UNKNOWN,
    val profile: PeEqCodec.Profile,
)

/**
 * Compact, offline binary codec for `moonpair://r1/<base64url>` Tuning Recipes.
 *
 * Security & hardware safety invariants:
 *  - Rejects URIs > 2048 chars and inflated payloads > 8192 bytes (zip-bomb defense)
 *  - Enforces 1..32 bands, 20..20000 Hz, ±12.0 dB gain/preamp, Q 0.20..12.00
 *  - Uses raw packing for <= 10 bands (shorter & denser QR) and zlib deflate for > 10 bands
 */
object TuningRecipeCodec {

    const val URI_PREFIX = "moonpair://r1/"
    private const val FORMAT_VERSION = 1
    private const val FLAG_ZLIB = 0x01
    private const val MAX_URI_CHARS = 2048
    private const val MAX_INFLATED_BYTES = 8192
    private const val MAX_TEXT_BYTES = 64

    fun encode(recipe: TuningRecipeV1): String {
        val safeBands = recipe.profile.bands.take(PeEqCodec.MAX_BANDS).ifEmpty {
            listOf(PeEqCodec.Band(1000, 0f, 1.0f, PeEqCodec.FilterType.PEAKING))
        }
        val rawBody = packBody(
            name = recipe.name.trim().take(64).ifEmpty { "MoonPair Recipe" },
            sourceDevice = recipe.sourceDevice.trim().take(64),
            rigTag = recipe.measurementRig.wireTag.take(24),
            preampDb = recipe.profile.preampDb.coerceIn(-12f, 12f),
            bands = safeBands,
        )
        val useZlib = safeBands.size > 10
        val payloadBytes: ByteArray
        val flags: Int
        if (useZlib) {
            val deflated = deflateBytes(rawBody)
            if (deflated.size < rawBody.size) {
                payloadBytes = deflated
                flags = FLAG_ZLIB
            } else {
                payloadBytes = rawBody
                flags = 0
            }
        } else {
            payloadBytes = rawBody
            flags = 0
        }

        val frame = ByteArray(2 + payloadBytes.size)
        frame[0] = FORMAT_VERSION.toByte()
        frame[1] = flags.toByte()
        System.arraycopy(payloadBytes, 0, frame, 2, payloadBytes.size)

        val b64 = Base64.getUrlEncoder().withoutPadding().encodeToString(frame)
        return URI_PREFIX + b64
    }

    fun decode(uriOrToken: String): TuningRecipeV1? {
        val trimmed = uriOrToken.trim()
        if (trimmed.isEmpty() || trimmed.length > MAX_URI_CHARS) return null
        val token = when {
            trimmed.startsWith(URI_PREFIX, ignoreCase = true) -> trimmed.substring(URI_PREFIX.length)
            trimmed.startsWith("https://moonpair.app/r1/", ignoreCase = true) -> trimmed.substringAfter("/r1/")
            else -> return null
        }.trim()
        if (token.isEmpty() || !token.all { it.isLetterOrDigit() || it == '-' || it == '_' }) return null

        val frame = try {
            Base64.getUrlDecoder().decode(token)
        } catch (_: Throwable) {
            return null
        }
        if (frame.size < 4) return null
        val version = frame[0].toInt() and 0xFF
        val flags = frame[1].toInt() and 0xFF
        if (version != FORMAT_VERSION) return null

        val compressed = (flags and FLAG_ZLIB) != 0
        val payload = frame.copyOfRange(2, frame.size)
        val body = if (compressed) {
            inflateBounded(payload, MAX_INFLATED_BYTES) ?: return null
        } else {
            if (payload.size > MAX_INFLATED_BYTES) return null
            payload
        }
        return unpackBody(body)
    }

    private fun packBody(
        name: String,
        sourceDevice: String,
        rigTag: String,
        preampDb: Float,
        bands: List<PeEqCodec.Band>,
    ): ByteArray {
        val out = ByteArrayOutputStream()
        writeLenPrefixedUtf8(out, name, MAX_TEXT_BYTES)
        writeLenPrefixedUtf8(out, sourceDevice, MAX_TEXT_BYTES)
        writeLenPrefixedUtf8(out, rigTag, 24)
        val preTenths = (preampDb.coerceIn(-12f, 12f) * 10f).roundToInt().coerceIn(-120, 120)
        out.write((preTenths ushr 8) and 0xFF)
        out.write(preTenths and 0xFF)
        out.write(bands.size.coerceIn(1, PeEqCodec.MAX_BANDS))
        for (b in bands) {
            val f = b.freq.coerceIn(20, 20000)
            val gTenths = (b.gainDb.coerceIn(-12f, 12f) * 10f).roundToInt().coerceIn(-120, 120)
            val qHund = (b.q.coerceIn(0.2f, 12f) * 100f).roundToInt().coerceIn(20, 1200)
            out.write((f ushr 8) and 0xFF)
            out.write(f and 0xFF)
            out.write((gTenths ushr 8) and 0xFF)
            out.write(gTenths and 0xFF)
            out.write((qHund ushr 8) and 0xFF)
            out.write(qHund and 0xFF)
            out.write(b.filterType.wireCode and 0xFF)
        }
        return out.toByteArray()
    }

    private fun unpackBody(bytes: ByteArray): TuningRecipeV1? {
        var pos = 0
        fun readUtf8(maxLen: Int): String? {
            if (pos >= bytes.size) return null
            val len = bytes[pos++].toInt() and 0xFF
            if (len > maxLen || pos + len > bytes.size) return null
            val s = String(bytes, pos, len, Charsets.UTF_8)
            pos += len
            return s
        }
        val name = readUtf8(MAX_TEXT_BYTES)?.trim()?.ifEmpty { "Imported Recipe" } ?: return null
        val sourceDevice = readUtf8(MAX_TEXT_BYTES)?.trim().orEmpty()
        val rigTag = readUtf8(24)?.trim().orEmpty()
        if (pos + 3 > bytes.size) return null
        val preRaw = ((bytes[pos].toInt() and 0xFF) shl 8) or (bytes[pos + 1].toInt() and 0xFF)
        pos += 2
        val preSigned = preRaw.toShort().toInt()
        if (preSigned !in -120..120) return null
        val preampDb = (preSigned / 10f).coerceIn(-12f, 12f)

        val count = bytes[pos++].toInt() and 0xFF
        if (count !in 1..PeEqCodec.MAX_BANDS) return null
        if (pos + count * 7 > bytes.size) return null

        val bands = ArrayList<PeEqCodec.Band>(count)
        repeat(count) {
            val f = ((bytes[pos].toInt() and 0xFF) shl 8) or (bytes[pos + 1].toInt() and 0xFF)
            val gRaw = (((bytes[pos + 2].toInt() and 0xFF) shl 8) or (bytes[pos + 3].toInt() and 0xFF)).toShort().toInt()
            val qHund = ((bytes[pos + 4].toInt() and 0xFF) shl 8) or (bytes[pos + 5].toInt() and 0xFF)
            val fType = PeEqCodec.FilterType.fromWire(bytes[pos + 6].toInt() and 0xFF) ?: PeEqCodec.FilterType.PEAKING
            pos += 7
            if (f !in 20..20000 || gRaw !in -120..120 || qHund !in 20..1200) return null
            bands.add(
                PeEqCodec.Band(
                    freq = f,
                    gainDb = (gRaw / 10f).coerceIn(-12f, 12f),
                    q = (qHund / 100f).coerceIn(0.2f, 12f),
                    filterType = fType,
                ),
            )
        }
        return TuningRecipeV1(
            name = name,
            sourceDevice = sourceDevice,
            measurementRig = MeasurementRig.fromTag(rigTag),
            profile = PeEqCodec.Profile(preampDb = preampDb, bands = bands),
        )
    }

    private fun writeLenPrefixedUtf8(out: ByteArrayOutputStream, text: String, maxBytes: Int) {
        var bytes = text.toByteArray(Charsets.UTF_8)
        if (bytes.size > maxBytes) {
            bytes = bytes.copyOf(maxBytes)
        }
        out.write(bytes.size and 0xFF)
        out.write(bytes)
    }

    private fun deflateBytes(input: ByteArray): ByteArray {
        val deflater = Deflater(Deflater.BEST_COMPRESSION)
        return try {
            deflater.setInput(input)
            deflater.finish()
            val out = ByteArrayOutputStream(input.size)
            val buf = ByteArray(512)
            while (!deflater.finished()) {
                val n = deflater.deflate(buf)
                if (n <= 0) break
                out.write(buf, 0, n)
            }
            out.toByteArray()
        } finally {
            deflater.end()
        }
    }

    internal fun inflateBounded(compressed: ByteArray, maxBytes: Int): ByteArray? {
        val inflater = Inflater()
        return try {
            inflater.setInput(compressed)
            val out = ByteArrayOutputStream()
            val buf = ByteArray(512)
            var total = 0
            while (!inflater.finished()) {
                val n = inflater.inflate(buf)
                if (n == 0) {
                    if (inflater.needsInput() || inflater.needsDictionary()) break
                }
                total += n
                if (total > maxBytes) return null
                out.write(buf, 0, n)
            }
            out.toByteArray()
        } catch (_: Throwable) {
            null
        } finally {
            inflater.end()
        }
    }
}

/**
 * User-imported frequency response measurement curve (.txt / .csv from Squiglink / REW / AutoEq)
 * bound locally to a BT device key or USB IEM Rig ID.
 */
data class CustomFrCurve(
    val id: String,
    val name: String,
    val rig: MeasurementRig,
    val points: List<Pair<Float, Float>>, // (freqHz, normalizedDbAt1kHz)
) {
    fun toMeasuredCurve(): MeasuredCurve =
        MeasuredCurve(
            name = name,
            points = points.map { (f, db) -> f.toDouble() to db.toDouble() },
        )
}

object CustomFrParser {

    const val MAX_FILE_CHARS = 512 * 1024
    private const val MIN_POINTS = 10
    private const val MAX_STORED_POINTS = 240

    fun parse(
        rawText: String,
        name: String,
        rig: MeasurementRig = MeasurementRig.UNKNOWN,
        id: String = "fr_${System.currentTimeMillis()}",
    ): CustomFrCurve? {
        if (rawText.isBlank() || rawText.length > MAX_FILE_CHARS) return null
        val parsed = ArrayList<Pair<Float, Float>>()
        for (line in rawText.lineSequence()) {
            val t = line.trim()
            if (t.isEmpty() || t.startsWith("#") || t.startsWith("*") || t.startsWith("//")) continue
            val parts = t.split(Regex("[,;\\s]+")).filter { it.isNotBlank() }
            if (parts.size < 2) continue
            val freq = parts[0].toFloatOrNull() ?: continue
            val db = parts[1].toFloatOrNull() ?: continue
            if (!freq.isFinite() || !db.isFinite()) continue
            if (freq < 10f || freq > 24000f || abs(db) > 200f) continue
            parsed.add(freq to db)
        }
        if (parsed.size < MIN_POINTS) return null

        val sorted = parsed.sortedBy { it.first }
        // Deduplicate very close frequencies & downsample smoothly if dense REW export
        val deduped = ArrayList<Pair<Float, Float>>(minOf(sorted.size, MAX_STORED_POINTS))
        for (pt in sorted) {
            if (deduped.isEmpty() || abs(pt.first - deduped.last().first) > 0.01f) {
                deduped.add(pt)
            }
        }
        if (deduped.size < MIN_POINTS) return null

        val sampled = if (deduped.size > MAX_STORED_POINTS) {
            val step = (deduped.size - 1).toDouble() / (MAX_STORED_POINTS - 1)
            List(MAX_STORED_POINTS) { i -> deduped[(i * step).roundToInt().coerceIn(0, deduped.lastIndex)] }
        } else {
            deduped
        }

        // Normalize to 0 dB at 1000 Hz using log-frequency linear interpolation
        val ref1k = interpolateLogFreq(sampled, 1000f)
        val normalized = sampled.map { (f, db) -> f to (db - ref1k) }

        return CustomFrCurve(
            id = id,
            name = name.trim().take(64).ifEmpty { "Custom FR" },
            rig = rig,
            points = normalized,
        )
    }

    fun interpolateLogFreq(points: List<Pair<Float, Float>>, freqHz: Float): Float {
        if (points.isEmpty()) return 0f
        if (freqHz <= points.first().first) return points.first().second
        if (freqHz >= points.last().first) return points.last().second
        val targetLn = ln(freqHz.toDouble())
        var lo = 0
        var hi = points.lastIndex
        while (lo + 1 < hi) {
            val mid = (lo + hi) ushr 1
            if (points[mid].first <= freqHz) lo = mid else hi = mid
        }
        val (f0, d0) = points[lo]
        val (f1, d1) = points[hi]
        val ln0 = ln(f0.toDouble())
        val ln1 = ln(f1.toDouble())
        val span = (ln1 - ln0).coerceAtLeast(1e-9)
        val t = ((targetLn - ln0) / span).coerceIn(0.0, 1.0)
        return (d0 + (d1 - d0) * t).toFloat()
    }

    private fun esc(s: String): String =
        s.replace("\\", "\\\\").replace("\t", " ").replace("\n", " ").replace("\r", " ")

    fun encodeCustomFrMap(map: Map<String, CustomFrCurve>): String {
        if (map.isEmpty()) return ""
        return buildString {
            append("FR_V1\n")
            for ((bindingKey, curve) in map) {
                val ptsStr = curve.points.joinToString(";") { (f, db) ->
                    String.format(Locale.US, "%.1f,%.2f", f, db)
                }
                append(esc(bindingKey)).append('\t')
                    .append(esc(curve.id)).append('\t')
                    .append(esc(curve.name)).append('\t')
                    .append(curve.rig.wireTag).append('\t')
                    .append(ptsStr).append('\n')
            }
        }
    }

    fun decodeCustomFrMap(raw: String?): Map<String, CustomFrCurve> {
        if (raw.isNullOrBlank()) return emptyMap()
        val out = LinkedHashMap<String, CustomFrCurve>()
        val lines = raw.lineSequence().filter { it.isNotBlank() }.toList()
        val data = if (lines.firstOrNull()?.trim() == "FR_V1") lines.drop(1) else lines
        for (line in data.take(64)) {
            val c = line.split('\t')
            if (c.size < 5) continue
            val bindingKey = c[0].trim()
            val id = c[1].trim()
            val name = c[2].trim()
            val rig = MeasurementRig.fromTag(c[3].trim())
            val pts = c[4].split(';').mapNotNull { tok ->
                val p = tok.split(',')
                if (p.size < 2) return@mapNotNull null
                val f = p[0].toFloatOrNull() ?: return@mapNotNull null
                val d = p[1].toFloatOrNull() ?: return@mapNotNull null
                if (!f.isFinite() || !d.isFinite()) return@mapNotNull null
                f to d
            }
            if (bindingKey.isNotEmpty() && pts.size >= MIN_POINTS) {
                out[bindingKey] = CustomFrCurve(id = id.ifEmpty { bindingKey }, name = name.ifEmpty { "Custom FR" }, rig = rig, points = pts)
            }
        }
        return out
    }
}

sealed class RebaseEvaluation {
    data class Allowed(val rig: MeasurementRig) : RebaseEvaluation()
    data class BlockedMismatch(
        val sourceRig: MeasurementRig,
        val targetRig: MeasurementRig,
        val reason: String,
    ) : RebaseEvaluation()
}

data class AcousticRebaseResult(
    val profile: PeEqCodec.Profile,
    val predictedRmseDb: Float,
)

/**
 * Rig-Guarded Cross-Device Acoustic Rebase:
 * Only allows acoustic rebasing when both source and target measurements come from the
 * exact same known coupler standard (`711` vs `711`, `5128` vs `5128`, etc.).
 */
object RigCompatibilityGuard {

    fun evaluate(sourceRig: MeasurementRig, targetRig: MeasurementRig): RebaseEvaluation {
        if (sourceRig == MeasurementRig.UNKNOWN || targetRig == MeasurementRig.UNKNOWN) {
            return RebaseEvaluation.BlockedMismatch(
                sourceRig = sourceRig,
                targetRig = targetRig,
                reason = "Rig info is missing (${sourceRig.displayLabel} vs ${targetRig.displayLabel}), so cross-device matching is skipped. You can still load the EQ directly.",
            )
        }
        if (sourceRig != targetRig) {
            return RebaseEvaluation.BlockedMismatch(
                sourceRig = sourceRig,
                targetRig = targetRig,
                reason = "These curves use different rigs (${sourceRig.displayLabel} vs ${targetRig.displayLabel}), so treble matching won't line up. You can still load the EQ directly.",
            )
        }
        return RebaseEvaluation.Allowed(sourceRig)
    }

    /**
     * Computes a cross-device acoustic rebase from [sourceFr] + [recipePeq] onto [targetFr]
     * fitted to [contract], only when [evaluate] returns [RebaseEvaluation.Allowed].
     */
    fun acousticRebase(
        sourceFr: CustomFrCurve,
        recipePeq: PeEqCodec.Profile,
        targetFr: CustomFrCurve,
        contract: DspHardwareContract,
    ): AcousticRebaseResult? {
        if (evaluate(sourceFr.rig, targetFr.rig) !is RebaseEvaluation.Allowed) return null
        val targetCurve = targetFr.toMeasuredCurve()
        val sourceCurve = sourceFr.toMeasuredCurve()
        val probeRecipe = PeEqCodec.Profile(0f, recipePeq.bands)
        val originalAt: (Double) -> Double = { hz -> targetCurve.splAt(hz) }
        val targetAt: (Double) -> Double = { hz ->
            sourceCurve.splAt(hz) + PeEqCodec.magnitudeDb(probeRecipe, hz, contract.sampleRateHz)
        }
        val fitted = StudioDspEngine.solveCompositeEq(
            originalAt = originalAt,
            targetAt = targetAt,
            contract = contract,
        )
        val rmse = StudioDspEngine.computeResidualRmseDb(
            profile = fitted,
            originalAt = originalAt,
            targetAt = targetAt,
            sampleRateHz = contract.sampleRateHz,
        ).toFloat()
        return AcousticRebaseResult(profile = fitted, predictedRmseDb = rmse)
    }
}
