package com.reiux.moonpair.bluetooth

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.asinh
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.log2
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sinh
import kotlin.math.sqrt

/**
 * Codec & DSP engine for Moondrop GAIA Music Processing (0x05) 5-band Parametric EQ:
 *   [0..1]   0x00 0x04 header
 *   [2..3]   preamp (s16be / 60 dB)
 *   For each band i in 0 until N (offset = 2 + 7*i):
 *     [0..1] previous gain (band 0 stores preamp)
 *     [2..3] frequency Hz (u16be)
 *     [4..5] Q factor (u16be / 4096)
 *     [6]    filter type (0 = Peaking, 1 = Low Shelf, 2 = High Shelf)
 *   [2 + 7*N .. 2 + 7*N + 1] last band gain (s16be / 60 dB)
 */
object PeEqCodec {

    private const val GAIN_SCALE = 60f
    private const val Q_SCALE = 4096f
    internal const val MAX_BANDS = 32
    private const val WALKPLAY_SAMPLE_RATE = 96000.0
    private const val WALKPLAY_Q30_SCALE = 1073741824.0 // 2^30

    val ECHO_A_DEFAULT_FREQS = listOf(50, 200, 500, 1000, 2500, 5000, 10000, 15000)
    val SYNOPSYS_DEFAULT_FREQS = listOf(32, 64, 125, 250, 500, 1000, 2000, 4000, 8000)
    val TEN_BAND_DEFAULT_FREQS = listOf(31, 62, 125, 250, 500, 1000, 2000, 4000, 8000, 16000)

    enum class FilterType(val wireCode: Int, val shortLabel: String, val fullLabel: String) {
        PEAKING(0, "PK", "Peaking"),
        LOW_SHELF(1, "LSQ", "Low Shelf"),
        HIGH_SHELF(2, "HSQ", "High Shelf"),
        LOW_PASS(3, "LPF", "Low Pass"),
        HIGH_PASS(4, "HPF", "High Pass");

        companion object {
            fun fromWire(code: Int): FilterType? = entries.firstOrNull { it.wireCode == code }
        }
    }

    enum class TargetCurve(val label: String, val description: String) {
        FLAT("Flat", "Neutral 0 dB reference"),
        VDSF("VDSF", "Moondrop virtual diffuse sound field"),
        HARMAN("Harman", "Sub-bass lift & upper-mid clarity"),
        WARM_BASS("Bass+", "Richer low-end warmth"),
        VOCAL("Vocal", "Forward midrange & crisp presence"),
    }

    data class Band(
        val freq: Int,
        val gainDb: Float,
        val q: Float,
        val filterType: FilterType = FilterType.PEAKING,
    )

    private fun finiteCoerceIn(value: Float, min: Float, max: Float, fallback: Float): Float =
        if (value.isFinite()) value.coerceIn(min, max) else fallback

    data class Profile(
        val preampDb: Float,
        val bands: List<Band>,
    ) {
        fun withAutoPreamp(sampleRate: Double = 48000.0): Profile {
            val safeBasePreamp = finiteCoerceIn(preampDb, -12f, 12f, 0f)
            val safeBands = bands.map { band ->
                band.copy(
                    freq = band.freq.coerceIn(20, 20000),
                    gainDb = finiteCoerceIn(band.gainDb, -12f, 12f, 0f),
                    q = finiteCoerceIn(band.q, 0.2f, 12f, 0.707f),
                )
            }
            val nextPreamp = StudioDspEngine.computeRecommendedPreampDb(safeBands, sampleRate)
            val rounded = if (nextPreamp.isFinite()) {
                nextPreamp.coerceIn(-12f, 12f)
            } else {
                safeBasePreamp
            }
            return copy(preampDb = finiteCoerceIn(rounded, -12f, 12f, 0f), bands = safeBands)
        }
    }

    data class DecodedChunk(
        val startBand: Int,
        val endBand: Int,
        val hasPreamp: Boolean,
        val preampDb: Float,
        val bands: List<Band>,
    )

    fun bandsForSize(size: Int): Int? {
        val body4 = size - 4
        if (body4 > 0 && body4 % 7 == 0) {
            val count = body4 / 7
            if (count in 1..MAX_BANDS) return count
        }
        val body2 = size - 2
        if (body2 > 0 && body2 % 7 == 0) {
            val count = body2 / 7
            if (count in 1..MAX_BANDS) return count
        }
        return null
    }

    private fun gaiaWireForFilter(type: FilterType): Int = when (type) {
        FilterType.PEAKING -> 0
        FilterType.LOW_PASS -> 1
        FilterType.HIGH_PASS -> 2
        FilterType.LOW_SHELF -> 3
        FilterType.HIGH_SHELF -> 4
    }

    private fun gaiaFilterFromWire(code: Int): FilterType? = when (code) {
        0 -> FilterType.PEAKING
        1 -> FilterType.LOW_PASS
        2 -> FilterType.HIGH_PASS
        3 -> FilterType.LOW_SHELF
        4 -> FilterType.HIGH_SHELF
        else -> null
    }

    /**
     * Decodes a GAIA Music Processing (0x05) band-config packet per official V3MusicProcessingPlugin (Lem5.B):
     * - 4-byte header (Bluetrum / preamp): `[startBand, endBand, preamp(s16be/60), count * 7B]`
     * - 2-byte header (Qualcomm / no preamp): `[startBand, endBand, count * 7B]`
     * Each 7-byte band entry: `freq(u16be), Q(u16be/4096), filterType(u8 0..4), gain(s16be/60)`.
     */
    fun decodeChunk(raw: ByteArray): DecodedChunk? {
        if (raw.size < 9) return null
        val startBand = raw[0].toInt() and 0xFF
        val endBand = raw[1].toInt() and 0xFF

        val (resolvedStart, resolvedEnd, hasPreamp, headerLen, count) = when {
            startBand in 0 until MAX_BANDS && endBand in startBand until MAX_BANDS -> {
                val c = endBand - startBand + 1
                when (raw.size) {
                    4 + c * 7 -> Quint(startBand, endBand, true, 4, c)
                    2 + c * 7 -> Quint(startBand, endBand, false, 2, c)
                    else -> {
                        // Legacy fallback when a firmware sends 4+N*7 with a fixed header (e.g. 0x00 0x04)
                        val body4 = raw.size - 4
                        if (body4 > 0 && body4 % 7 == 0 && (body4 / 7) in 1..MAX_BANDS) {
                            val fallbackCount = body4 / 7
                            Quint(0, fallbackCount - 1, true, 4, fallbackCount)
                        } else {
                            return null
                        }
                    }
                }
            }
            else -> return null
        }

        for (i in 0 until count) {
            val fCode = raw[headerLen + i * 7 + 4].toInt() and 0xFF
            if (fCode !in 0..4) return null
        }

        fun s16(offset: Int): Int {
            val v = ((raw[offset].toInt() and 0xFF) shl 8) or (raw[offset + 1].toInt() and 0xFF)
            return if (v >= 0x8000) v - 0x10000 else v
        }

        fun u16(offset: Int): Int =
            ((raw[offset].toInt() and 0xFF) shl 8) or (raw[offset + 1].toInt() and 0xFF)

        val preamp = if (hasPreamp) finiteCoerceIn(s16(2) / GAIN_SCALE, -12f, 12f, 0f) else 0f
        val bands = buildList(count) {
            for (i in 0 until count) {
                val base = headerLen + i * 7
                val ft = gaiaFilterFromWire(raw[base + 4].toInt() and 0xFF) ?: FilterType.PEAKING
                add(
                    Band(
                        freq = u16(base).coerceIn(20, 20000),
                        gainDb = finiteCoerceIn(s16(base + 5) / GAIN_SCALE, -12f, 12f, 0f),
                        q = finiteCoerceIn(u16(base + 2) / Q_SCALE, 0.2f, 12f, 1.0f),
                        filterType = ft,
                    ),
                )
            }
        }
        return DecodedChunk(
            startBand = resolvedStart,
            endBand = resolvedEnd,
            hasPreamp = hasPreamp,
            preampDb = preamp,
            bands = bands,
        )
    }

    private data class Quint<A, B, C, D, E>(val a: A, val b: B, val c: C, val d: D, val e: E)

    fun decode(raw: ByteArray): Profile? {
        val chunk = decodeChunk(raw) ?: return null
        return Profile(preampDb = chunk.preampDb, bands = chunk.bands)
    }

    fun encodeChunk(
        preampDb: Float,
        bands: List<Band>,
        startBand: Int = 0,
        hasPreamp: Boolean = true,
    ): ByteArray {
        val count = bands.size
        require(count in 1..MAX_BANDS) { "Invalid band count: $count" }
        require(startBand in 0 until MAX_BANDS && startBand + bands.size <= MAX_BANDS) {
            "Invalid startBand=$startBand for band count=$count"
        }
        val headerLen = if (hasPreamp) 4 else 2
        val out = ByteArray(headerLen + count * 7)
        out[0] = (startBand and 0xFF).toByte()
        out[1] = ((startBand + count - 1) and 0xFF).toByte()

        fun writeS16(offset: Int, value: Float) {
            val safeValue = finiteCoerceIn(value, -12f, 12f, 0f)
            val scaledFloat = safeValue * GAIN_SCALE
            val scaled = if (scaledFloat.isFinite()) {
                scaledFloat.roundToInt().coerceIn(-32768, 32767) and 0xFFFF
            } else {
                0
            }
            out[offset] = ((scaled shr 8) and 0xFF).toByte()
            out[offset + 1] = (scaled and 0xFF).toByte()
        }

        fun writeU16(offset: Int, value: Int) {
            val clamped = value.coerceIn(0, 0xFFFF)
            out[offset] = ((clamped shr 8) and 0xFF).toByte()
            out[offset + 1] = (clamped and 0xFF).toByte()
        }

        if (hasPreamp) {
            writeS16(2, finiteCoerceIn(preampDb, -12f, 12f, 0f))
        }
        for (i in 0 until count) {
            val base = headerLen + i * 7
            val band = bands[i]
            val safeFreq = band.freq.coerceIn(20, 20000)
            val safeQ = finiteCoerceIn(band.q, 0.2f, 12f, 1.0f)
            val scaledQ = safeQ * Q_SCALE
            val qInt = if (scaledQ.isFinite()) scaledQ.roundToInt().coerceIn(0, 0xFFFF) else Q_SCALE.roundToInt()
            writeU16(base, safeFreq)
            writeU16(base + 2, qInt)
            // Bluetrum/Moondrop GAIA 0x05 wire codes:
            // 0x00=Peaking, 0x01=LOW_PASS_2, 0x02=HIGH_PASS_2, 0x03=LOW_SHELF_2, 0x04=HIGH_SHELF_2
            out[base + 4] = gaiaWireForFilter(band.filterType).toByte()
            writeS16(base + 5, band.gainDb)
        }
        return out
    }

    /**
     * Encodes a PEQ profile as one or more GAIA 0x05 cmd 0x06 chunks (max 7 bands per packet),
     * matching official Moondrop Link's SetBluetrumBandGainRequest (Lbp4.w):
     * - 5-band earbuds -> 1 packet `[0x00, 0x04, preamp, 5 * 7B]` (39B)
     * - 10-band earbuds -> 2 packets `[0x00, 0x06, preamp, 7 * 7B]` (53B) + `[0x07, 0x09, preamp, 3 * 7B]` (25B)
     */
    fun encodeChunks(
        profile: Profile,
        maxBandsPerChunk: Int = 7,
        hasPreamp: Boolean = true,
    ): List<ByteArray> {
        val count = profile.bands.size
        require(count in 1..MAX_BANDS) { "Invalid band count: $count" }
        val step = maxBandsPerChunk.coerceIn(1, MAX_BANDS)
        val chunks = mutableListOf<ByteArray>()
        var start = 0
        while (start < count) {
            val endExclusive = minOf(start + step, count)
            chunks.add(
                encodeChunk(
                    preampDb = profile.preampDb,
                    bands = profile.bands.subList(start, endExclusive),
                    startBand = start,
                    hasPreamp = hasPreamp,
                ),
            )
            start = endExclusive
        }
        return chunks
    }

    fun encode(profile: Profile, hasPreamp: Boolean = true): ByteArray =
        encodeChunk(profile.preampDb, profile.bands, startBand = 0, hasPreamp = hasPreamp)

    fun roundTrips(raw: ByteArray): Boolean {
        val decoded = decodeChunk(raw) ?: return false
        return encodeChunk(
            preampDb = decoded.preampDb,
            bands = decoded.bands,
            startBand = decoded.startBand,
            hasPreamp = decoded.hasPreamp,
        ).contentEquals(raw)
    }

    /** Exact RBJ Cookbook biquad magnitude response (dB) supporting Peaking, Low Shelf, High Shelf. */
    fun magnitudeDb(profile: Profile, hz: Double, sampleRate: Double = 48000.0): Double {
        val safeSampleRate = if (sampleRate.isFinite()) sampleRate.coerceIn(8000.0, 384000.0) else 48000.0
        val safeHz = if (hz.isFinite()) hz.coerceAtLeast(1.0) else 1000.0
        var totalDb = finiteCoerceIn(profile.preampDb, -12f, 12f, 0f).toDouble()
        val w = 2.0 * PI * safeHz / safeSampleRate
        val cw = cos(w)
        val cw2 = cos(2.0 * w)
        val sw = sin(w)
        val sw2 = sin(2.0 * w)

        for (band in profile.bands) {
            val safeGain = finiteCoerceIn(band.gainDb, -12f, 12f, 0f)
            val isPassFilter = band.filterType == FilterType.LOW_PASS || band.filterType == FilterType.HIGH_PASS
            if (!isPassFilter && abs(safeGain) < 0.01f) continue
            val a = 10.0.pow(safeGain.toDouble() / 40.0)
            val w0 = 2.0 * PI * band.freq.coerceIn(20, 20000).toDouble() / safeSampleRate
            val cosW0 = cos(w0)
            val sinW0 = sin(w0)
            val q = finiteCoerceIn(band.q, 0.2f, 12f, 0.707f).toDouble()
            val alpha = sinW0 / (2.0 * q)

            val b0: Double
            val b1: Double
            val b2: Double
            val a0: Double
            val a1: Double
            val a2: Double

            when (band.filterType) {
                FilterType.PEAKING -> {
                    b0 = 1.0 + alpha * a
                    b1 = -2.0 * cosW0
                    b2 = 1.0 - alpha * a
                    a0 = 1.0 + alpha / a
                    a1 = -2.0 * cosW0
                    a2 = 1.0 - alpha / a
                }
                FilterType.LOW_SHELF -> {
                    val twoSqrtAAlpha = 2.0 * sqrt(a) * alpha
                    b0 = a * ((a + 1.0) - (a - 1.0) * cosW0 + twoSqrtAAlpha)
                    b1 = 2.0 * a * ((a - 1.0) - (a + 1.0) * cosW0)
                    b2 = a * ((a + 1.0) - (a - 1.0) * cosW0 - twoSqrtAAlpha)
                    a0 = (a + 1.0) + (a - 1.0) * cosW0 + twoSqrtAAlpha
                    a1 = -2.0 * ((a - 1.0) + (a + 1.0) * cosW0)
                    a2 = (a + 1.0) + (a - 1.0) * cosW0 - twoSqrtAAlpha
                }
                FilterType.HIGH_SHELF -> {
                    val twoSqrtAAlpha = 2.0 * sqrt(a) * alpha
                    b0 = a * ((a + 1.0) + (a - 1.0) * cosW0 + twoSqrtAAlpha)
                    b1 = -2.0 * a * ((a - 1.0) + (a + 1.0) * cosW0)
                    b2 = a * ((a + 1.0) + (a - 1.0) * cosW0 - twoSqrtAAlpha)
                    a0 = (a + 1.0) - (a - 1.0) * cosW0 + twoSqrtAAlpha
                    a1 = 2.0 * ((a - 1.0) - (a + 1.0) * cosW0)
                    a2 = (a + 1.0) - (a - 1.0) * cosW0 - twoSqrtAAlpha
                }
                FilterType.LOW_PASS -> {
                    b0 = (1.0 - cosW0) / 2.0
                    b1 = 1.0 - cosW0
                    b2 = (1.0 - cosW0) / 2.0
                    a0 = 1.0 + alpha
                    a1 = -2.0 * cosW0
                    a2 = 1.0 - alpha
                }
                FilterType.HIGH_PASS -> {
                    b0 = (1.0 + cosW0) / 2.0
                    b1 = -(1.0 + cosW0)
                    b2 = (1.0 + cosW0) / 2.0
                    a0 = 1.0 + alpha
                    a1 = -2.0 * cosW0
                    a2 = 1.0 - alpha
                }
            }

            val numRe = b0 + b1 * cw + b2 * cw2
            val numIm = -(b1 * sw + b2 * sw2)
            val denRe = a0 + a1 * cw + a2 * cw2
            val denIm = -(a1 * sw + a2 * sw2)
            val mag = sqrt(numRe * numRe + numIm * numIm) /
                sqrt((denRe * denRe + denIm * denIm).coerceAtLeast(1e-12))
            totalDb += 20.0 * log10(mag.coerceAtLeast(1e-6))
        }
        return totalDb
    }

    /** Relative target curve delta (dB) at frequency [hz] for visual overlay & offline AutoEQ. */
    fun targetCurveDb(target: TargetCurve, hz: Double): Double {
        val points: List<Pair<Double, Double>> = when (target) {
            TargetCurve.FLAT -> return 0.0
            // Relative VDSF tuning delta (clean sub-bass, balanced lower mids, smooth 3kHz pinna)
            TargetCurve.VDSF -> listOf(
                20.0 to 2.5,
                60.0 to 2.0,
                150.0 to 0.5,
                400.0 to -0.5,
                1000.0 to 0.0,
                2800.0 to 1.5,
                5500.0 to -0.5,
                10000.0 to 1.0,
                20000.0 to 0.0,
            )
            // Harman IE 2019 inspired delta (deeper sub-bass shelf + upper-mid lift)
            TargetCurve.HARMAN -> listOf(
                20.0 to 4.5,
                60.0 to 3.8,
                150.0 to 1.0,
                300.0 to -1.0,
                1000.0 to 0.0,
                3000.0 to 2.5,
                6000.0 to 0.5,
                12000.0 to 0.0,
                20000.0 to -1.0,
            )
            TargetCurve.WARM_BASS -> listOf(
                20.0 to 5.0,
                80.0 to 4.5,
                220.0 to 2.0,
                600.0 to 0.0,
                2500.0 to -0.5,
                8000.0 to -1.0,
                20000.0 to -1.5,
            )
            TargetCurve.VOCAL -> listOf(
                20.0 to -1.0,
                100.0 to -0.5,
                400.0 to 0.5,
                1500.0 to 2.5,
                3200.0 to 3.0,
                7000.0 to 1.5,
                14000.0 to 1.0,
                20000.0 to 0.0,
            )
        }
        val clamped = hz.coerceIn(points.first().first, points.last().first)
        for (i in 0 until points.lastIndex) {
            val (f0, g0) = points[i]
            val (f1, g1) = points[i + 1]
            if (clamped in f0..f1) {
                val t = (ln(clamped) - ln(f0)) / (ln(f1) - ln(f0))
                return g0 + (g1 - g0) * t
            }
        }
        return points.last().second
    }

    /** Build a 5-band PEQ profile from Simple Mode (Bass / Mids / Treble in -6..+6 dB). */
    fun fromSimpleMode(
        bassDb: Float,
        midDb: Float,
        trebleDb: Float,
        bandCount: Int = 5,
    ): Profile {
        val count = bandCount.coerceAtLeast(3)
        val baseBands = when {
            count >= 5 -> listOf(
                Band(60, (bassDb * 0.9f).roundHalf(), 0.8f, FilterType.PEAKING),
                Band(180, (bassDb * 0.45f).roundHalf(), 1.0f, FilterType.PEAKING),
                Band(1000, midDb.roundHalf(), 1.1f, FilterType.PEAKING),
                Band(3500, ((midDb * 0.4f) + (trebleDb * 0.6f)).roundHalf(), 1.2f, FilterType.PEAKING),
                Band(9500, trebleDb.roundHalf(), 0.9f, FilterType.PEAKING),
            )
            else -> listOf(
                Band(80, bassDb.roundHalf(), 0.8f, FilterType.PEAKING),
                Band(1000, midDb.roundHalf(), 1.0f, FilterType.PEAKING),
                Band(8000, trebleDb.roundHalf(), 0.9f, FilterType.PEAKING),
            )
        }
        return Profile(0f, baseBands).withAutoPreamp()
    }

    /**
     * Offline AutoEQ: optimizes N peaking bands via coordinate descent so the
     * combined PEQ response matches [target] across 24 log-spaced frequencies (25 Hz – 16 kHz).
     */
    fun autoEqToTarget(target: TargetCurve, bandCount: Int = 5): Profile {
        val count = bandCount.coerceIn(3, 10)
        if (target == TargetCurve.FLAT) {
            return defaultPreviewProfile(count)
        }

        val anchorFreqs = when (count) {
            5 -> listOf(55, 220, 1000, 3000, 9000)
            8 -> ECHO_A_DEFAULT_FREQS
            9 -> SYNOPSYS_DEFAULT_FREQS
            else -> List(count) { idx ->
                (40.0 * (250.0).pow(idx.toDouble() / (count - 1).coerceAtLeast(1))).roundToInt()
            }
        }
        val bands = anchorFreqs.map { f ->
            Band(
                freq = f,
                gainDb = targetCurveDb(target, f.toDouble()).toFloat().coerceIn(-10f, 6f).roundHalf(),
                q = 1.1f,
                filterType = FilterType.PEAKING,
            )
        }.toMutableList()

        val testFreqs = List(24) { i -> 25.0 * (640.0).pow(i / 23.0) }
        val goal = testFreqs.map { targetCurveDb(target, it) }

        fun loss(candidate: List<Band>): Double {
            val pr = Profile(0f, candidate)
            var sum = 0.0
            for (i in testFreqs.indices) {
                val err = magnitudeDb(pr, testFreqs[i]) - goal[i]
                sum += err * err
            }
            return sum
        }

        // Fast 3-pass coordinate descent over gain and Q
        var bestLoss = loss(bands)
        repeat(3) {
            for (i in bands.indices) {
                val cur = bands[i]
                for (deltaG in floatArrayOf(-1.0f, -0.5f, 0.5f, 1.0f)) {
                    val nextG = (cur.gainDb + deltaG).coerceIn(-10f, 6f)
                    bands[i] = cur.copy(gainDb = nextG)
                    val l = loss(bands)
                    if (l < bestLoss) {
                        bestLoss = l
                    } else {
                        bands[i] = cur
                    }
                }
                val curAfterG = bands[i]
                for (nextQ in floatArrayOf(0.7f, 1.0f, 1.4f, 2.0f)) {
                    bands[i] = curAfterG.copy(q = nextQ)
                    val l = loss(bands)
                    if (l < bestLoss) {
                        bestLoss = l
                    } else {
                        bands[i] = curAfterG
                    }
                }
            }
        }

        return Profile(0f, bands.map { it.copy(gainDb = it.gainDb.roundHalf()) }).withAutoPreamp()
    }

    /**
     * AutoEQ against real measured curves: computes the 5-band PEQ that transforms
     * [originalCurve] (e.g. Space Travel 2 5128 FR) to match [targetCurve] (e.g. CHU 3,
     * Starfield III, Harman, or any HuiHiFi curve).
     */
    fun autoEqMeasuredCurve(
        originalAt: (Double) -> Double,
        targetAt: (Double) -> Double,
        bandCount: Int = 5,
        contract: DspHardwareContract? = null,
        lockedBands: Map<Int, Band> = emptyMap(),
    ): Profile {
        val effectiveContract = contract ?: DspHardwareContract.defaultBt(
            bandCount = bandCount.coerceIn(3, MAX_BANDS),
        )
        return StudioDspEngine.solveCompositeEq(
            originalAt = originalAt,
            targetAt = targetAt,
            contract = effectiveContract,
            lockedBands = lockedBands,
        )
    }

    private fun Float.roundHalf(): Float = if (isFinite()) (this * 2f).roundToInt() / 2f else 0f

    fun defaultPreviewProfile(bandCount: Int = 5): Profile = Profile(
        preampDb = 0f,
        bands = when (bandCount) {
            5 -> listOf(
                Band(60, 0f, 1.0f, FilterType.PEAKING),
                Band(250, 0f, 1.0f, FilterType.PEAKING),
                Band(1000, 0f, 1.0f, FilterType.PEAKING),
                Band(4000, 0f, 1.0f, FilterType.PEAKING),
                Band(10000, 0f, 1.0f, FilterType.PEAKING),
            )
            8 -> ECHO_A_DEFAULT_FREQS.map { f ->
                Band(f, 0f, 0.75f, FilterType.PEAKING)
            }
            9 -> SYNOPSYS_DEFAULT_FREQS.map { f ->
                Band(f, 0f, 1.0f, FilterType.PEAKING)
            }
            10 -> TEN_BAND_DEFAULT_FREQS.map { f ->
                Band(f, 0f, 1.0f, FilterType.PEAKING)
            }
            else -> {
                val safeCount = bandCount.coerceIn(1, MAX_BANDS)
                List(safeCount) { idx ->
                    val f = (25.0 * (640.0).pow(idx.toDouble() / (safeCount - 1).coerceAtLeast(1))).roundToInt()
                    Band(f.coerceIn(20, 20000), 0f, 1.0f, FilterType.PEAKING)
                }
            }
        },
    )

    /**
     * Adapts any saved PEQ profile to a target hardware band count without altering its response.
     */
    fun fitBandCount(profile: Profile, targetCount: Int): Profile {
        if (targetCount <= 0 && profile.bands.size <= MAX_BANDS) return profile
        val safeTarget = if (targetCount <= 0) MAX_BANDS else targetCount.coerceIn(1, MAX_BANDS)
        if (profile.bands.size == safeTarget) return profile
        val fitted = if (profile.bands.size < safeTarget) {
            val defaults = defaultPreviewProfile(safeTarget).bands
            val padded = profile.bands.toMutableList()
            for (candidate in defaults) {
                if (padded.size >= safeTarget) break
                val freq = if (padded.any { abs(it.freq - candidate.freq) < 25 }) {
                    (candidate.freq + 50).coerceIn(20, 20000)
                } else {
                    candidate.freq
                }
                padded.add(Band(freq = freq, gainDb = 0f, q = candidate.q, filterType = FilterType.PEAKING))
            }
            padded
        } else {
            profile.bands
                .withIndex()
                .sortedByDescending {
                    val g = it.value.gainDb
                    if (g.isFinite()) abs(g) else -1f
                }
                .take(safeTarget)
                .sortedBy { it.value.freq }
                .map { it.value }
        }
        return Profile(profile.preampDb, fitted)
    }

    /**
     * WalkPlay / SPV wire filter type:
     * 1 = Low Shelf, 2 = Peaking, 3 = High Shelf, 4 = Low Pass, 5 = High Pass.
     */
    fun walkPlayFilterWireCode(filterType: FilterType): Int = when (filterType) {
        FilterType.LOW_SHELF -> 1
        FilterType.PEAKING -> 2
        FilterType.HIGH_SHELF -> 3
        FilterType.LOW_PASS -> 4
        FilterType.HIGH_PASS -> 5
    }

    fun filterTypeFromSpvWire(code: Int): FilterType = when (code) {
        1 -> FilterType.LOW_SHELF
        2 -> FilterType.PEAKING
        3 -> FilterType.HIGH_SHELF
        4 -> FilterType.LOW_PASS
        5 -> FilterType.HIGH_PASS
        else -> FilterType.PEAKING
    }

    /**
     * Conexant / Synopsys Freeman3 EQBandParam filter type:
     * 0 = Peaking, 1 = Low Shelf, 2 = High Shelf, 3 = Low Pass, 4 = High Pass.
     */
    fun freeman3FilterWireCode(filterType: FilterType): Int = when (filterType) {
        FilterType.PEAKING -> 0
        FilterType.LOW_SHELF -> 1
        FilterType.HIGH_SHELF -> 2
        FilterType.LOW_PASS -> 3
        FilterType.HIGH_PASS -> 4
    }

    fun filterTypeFromFreeman3Wire(code: Int): FilterType = when (code) {
        0 -> FilterType.PEAKING
        1 -> FilterType.LOW_SHELF
        2 -> FilterType.HIGH_SHELF
        3 -> FilterType.LOW_PASS
        4 -> FilterType.HIGH_PASS
        else -> FilterType.PEAKING
    }

    data class Freeman3BiquadCoeffs(
        val gainShift: Int,
        val b0: Int,
        val b1: Int,
        val b2: Int,
        val a0: Int,
        val a1: Int,
    )

    /**
     * Computes 24-bit fixed-point biquad coefficients for Conexant / Synopsys Freeman3
     * (FreeDSP, MAY, ECHO-B, DUSK-SP, Starlight, Click):
     *   - Unity/bypass (gainDb == 0 on Peaking/Shelf): Gain = 3, B0 = 2^22 (4194304), others = 0.
     *   - Active band: shift s = floor(log2(maxCoeff)) + 1 (clamped -2..5), scale = 2^(23 - s), Gain = s + 2.
     *   - Enforces post-quantization pole stability (max(|r1|, |r2|) < 1.0) via 4-corner (floor/ceil)
     *     denominator search + inward LSB nudge, with per-rate unity-bypass fallback on extreme hi-res
     *     (>= 192 kHz) 24-bit numerator underflow or > 3 dB nudged deviation.
     */
    fun encodeFreeman3Biquad(band: Band, sampleRate: Double = 48000.0): Freeman3BiquadCoeffs {
        val unity = Freeman3BiquadCoeffs(
            gainShift = 3,
            b0 = 4194304,
            b1 = 0,
            b2 = 0,
            a0 = 0,
            a1 = 0,
        )
        val safeSampleRate = if (sampleRate.isFinite()) sampleRate.coerceIn(8000.0, 384000.0) else 48000.0
        val gainDb = finiteCoerceIn(band.gainDb, -12f, 18f, 0f).toDouble()
        val freq = band.freq.coerceIn(20, 20000).toDouble().coerceAtMost(safeSampleRate * 0.495)
        val q = finiteCoerceIn(band.q, 0.2f, 12f, 0.707f).toDouble()

        val isGainFilter = band.filterType == FilterType.PEAKING ||
            band.filterType == FilterType.LOW_SHELF ||
            band.filterType == FilterType.HIGH_SHELF
        if (isGainFilter && abs(gainDb) < 1e-6) {
            return unity
        }

        val a = 10.0.pow(gainDb / 40.0)
        val w0 = 2.0 * PI * freq / safeSampleRate
        val cosW0 = cos(w0)
        val sinW0 = sin(w0)
        val alpha = sinW0 / (2.0 * q)

        val b0: Double
        val b1: Double
        val b2: Double
        val a0: Double
        val a1: Double
        val a2: Double

        when (band.filterType) {
            FilterType.PEAKING -> {
                val bw = (2.0 / ln(2.0)) * asinh(1.0 / (2.0 * q))
                val peakAlpha = if (abs(sinW0) > 1e-12) {
                    sinW0 * sinh((ln(2.0) / 2.0) * bw * (w0 / sinW0))
                } else {
                    alpha
                }
                b0 = 1.0 + peakAlpha * a
                b1 = -2.0 * cosW0
                b2 = 1.0 - peakAlpha * a
                a0 = 1.0 + peakAlpha / a
                a1 = -2.0 * cosW0
                a2 = 1.0 - peakAlpha / a
            }
            FilterType.LOW_SHELF -> {
                val twoSqrtAAlpha = 2.0 * sqrt(a) * alpha
                b0 = a * ((a + 1.0) - (a - 1.0) * cosW0 + twoSqrtAAlpha)
                b1 = 2.0 * a * ((a - 1.0) - (a + 1.0) * cosW0)
                b2 = a * ((a + 1.0) - (a - 1.0) * cosW0 - twoSqrtAAlpha)
                a0 = (a + 1.0) + (a - 1.0) * cosW0 + twoSqrtAAlpha
                a1 = -2.0 * ((a - 1.0) + (a + 1.0) * cosW0)
                a2 = (a + 1.0) + (a - 1.0) * cosW0 - twoSqrtAAlpha
            }
            FilterType.HIGH_SHELF -> {
                val twoSqrtAAlpha = 2.0 * sqrt(a) * alpha
                b0 = a * ((a + 1.0) + (a - 1.0) * cosW0 + twoSqrtAAlpha)
                b1 = -2.0 * a * ((a - 1.0) + (a + 1.0) * cosW0)
                b2 = a * ((a + 1.0) + (a - 1.0) * cosW0 - twoSqrtAAlpha)
                a0 = (a + 1.0) - (a - 1.0) * cosW0 + twoSqrtAAlpha
                a1 = 2.0 * ((a - 1.0) - (a + 1.0) * cosW0)
                a2 = (a + 1.0) - (a - 1.0) * cosW0 - twoSqrtAAlpha
            }
            FilterType.LOW_PASS -> {
                val passGain = a * a
                b0 = passGain * (1.0 - cosW0) / 2.0
                b1 = passGain * (1.0 - cosW0)
                b2 = passGain * (1.0 - cosW0) / 2.0
                a0 = 1.0 + alpha
                a1 = -2.0 * cosW0
                a2 = 1.0 - alpha
            }
            FilterType.HIGH_PASS -> {
                val passGain = a * a
                b0 = passGain * (1.0 + cosW0) / 2.0
                b1 = -passGain * (1.0 + cosW0)
                b2 = passGain * (1.0 + cosW0) / 2.0
                a0 = 1.0 + alpha
                a1 = -2.0 * cosW0
                a2 = 1.0 - alpha
            }
        }

        val nb0 = b0 / a0
        val nb1 = b1 / a0
        val nb2 = b2 / a0
        val na1 = -(a1 / a0)
        val na2 = -(a2 / a0)

        val maxCoeff = maxOf(abs(nb0), abs(nb1), abs(nb2), abs(na1), abs(na2))
        val shift = if (maxCoeff > 0.0 && maxCoeff.isFinite()) {
            (floor(log2(maxCoeff)).toInt() + 1).coerceIn(-2, 5)
        } else {
            1
        }
        val scale = (1L shl (23 - shift)).toDouble()
        fun clamp24(v: Int): Int = v.coerceIn(-8388608, 8388607)
        fun to24(v: Double): Int = if (v.isFinite()) clamp24((v * scale).roundToInt()) else 0

        val b0q = to24(nb0)
        val b1q = to24(nb1)
        val b2q = to24(nb2)
        if (b0q == 0 && b1q == 0 && b2q == 0) {
            return unity
        }

        fun maxPoleRadius(dA1: Double, dA2: Double): Double {
            val disc = dA1 * dA1 - 4.0 * dA2
            return if (disc >= 0.0) {
                val s = sqrt(disc)
                maxOf(abs((-dA1 + s) * 0.5), abs((-dA1 - s) * 0.5))
            } else {
                sqrt(dA2.coerceAtLeast(0.0))
            }
        }

        fun magDb(cB0: Double, cB1: Double, cB2: Double, cA1: Double, cA2: Double, fHz: Double): Double {
            val w = 2.0 * PI * fHz / safeSampleRate
            val c1 = cos(-w)
            val s1 = sin(-w)
            val c2 = cos(-2.0 * w)
            val s2 = sin(-2.0 * w)
            val nr = cB0 + cB1 * c1 + cB2 * c2
            val ni = cB1 * s1 + cB2 * s2
            val dr = 1.0 + cA1 * c1 + cA2 * c2
            val di = cA1 * s1 + cA2 * s2
            val num = kotlin.math.hypot(nr, ni)
            val den = kotlin.math.hypot(dr, di).coerceAtLeast(1e-18)
            return 20.0 * kotlin.math.log10((num / den).coerceAtLeast(1e-12))
        }

        fun probeMaxErrorDb(ca0: Int, ca1: Int): Double {
            val qB0 = b0q / scale
            val qB1 = b1q / scale
            val qB2 = b2q / scale
            val qA1 = -ca0 / scale
            val qA2 = -ca1 / scale
            val probeFreqs = doubleArrayOf(
                (freq * 0.5).coerceIn(20.0, safeSampleRate * 0.45),
                freq.coerceIn(20.0, safeSampleRate * 0.45),
                (freq * 2.0).coerceIn(20.0, safeSampleRate * 0.45),
            )
            var worst = 0.0
            for (pf in probeFreqs) {
                val err = abs(
                    magDb(nb0, nb1, nb2, -na1, -na2, pf) -
                        magDb(qB0, qB1, qB2, qA1, qA2, pf),
                )
                if (err > worst) worst = err
            }
            return worst
        }

        val candA0 = intArrayOf(
            clamp24(floor(na1 * scale).toInt()),
            clamp24(kotlin.math.ceil(na1 * scale).toInt()),
        ).distinct()
        val candA1 = intArrayOf(
            clamp24(floor(na2 * scale).toInt()),
            clamp24(kotlin.math.ceil(na2 * scale).toInt()),
        ).distinct()

        var bestA0: Int? = null
        var bestA1: Int? = null
        var bestErr = Double.POSITIVE_INFINITY
        for (ca0 in candA0) {
            for (ca1 in candA1) {
                if (maxPoleRadius(-ca0 / scale, -ca1 / scale) < 1.0 - 1e-9) {
                    val err = probeMaxErrorDb(ca0, ca1)
                    if (err < bestErr) {
                        bestErr = err
                        bestA0 = ca0
                        bestA1 = ca1
                    }
                }
            }
        }

        var nudged = false
        if (bestA0 == null || bestA1 == null) {
            val baseA0 = to24(na1)
            val baseA1 = to24(na2)
            for (delta in 1..4) {
                val nudgedA1 = clamp24(baseA1 + delta)
                if (maxPoleRadius(-baseA0 / scale, -nudgedA1 / scale) < 1.0 - 1e-9) {
                    bestA0 = baseA0
                    bestA1 = nudgedA1
                    bestErr = probeMaxErrorDb(baseA0, nudgedA1)
                    nudged = true
                    break
                }
            }
        }

        if (bestA0 == null || bestA1 == null) {
            return unity
        }
        if (safeSampleRate >= 192000.0 && nudged && bestErr > 3.0) {
            return unity
        }

        return Freeman3BiquadCoeffs(
            gainShift = shift + 2,
            b0 = b0q,
            b1 = b1q,
            b2 = b2q,
            a0 = bestA0,
            a1 = bestA1,
        )
    }

    /**
     * Computes the 20-byte Q2.30 little-endian fixed-point biquad coefficients
     * [b0, b1, b2, -a1, -a2] at Fs = 96 kHz matching official Moondrop SPV
     * libutils-lib.so (IIRFilterCalculator::computeIIRFilter), using real band Q
     * for Low Shelf / High Shelf slope: sqrt((A + 1/A) * (1/Q - 1) + 2).
     */
    fun encodeSpvBiquad(band: Band, sampleRate: Double = WALKPLAY_SAMPLE_RATE): ByteArray {
        val safeSampleRate = if (sampleRate.isFinite()) sampleRate.coerceIn(8000.0, 384000.0) else WALKPLAY_SAMPLE_RATE
        val gainDb = finiteCoerceIn(band.gainDb, -12f, 12f, 0f).toDouble()
        val freq = band.freq.coerceIn(20, 20000).toDouble().coerceAtMost(safeSampleRate * 0.495)
        val q = finiteCoerceIn(band.q, 0.2f, 12f, 0.707f).toDouble()
        val a = 10.0.pow(gainDb / 40.0)
        val w0 = 2.0 * PI * freq / safeSampleRate
        val cosW0 = cos(w0)
        val sinW0 = sin(w0)

        val b0: Double
        val b1: Double
        val b2: Double
        val a0: Double
        val a1: Double
        val a2: Double

        when (band.filterType) {
            FilterType.PEAKING -> {
                val alpha = sinW0 / (2.0 * q)
                b0 = 1.0 + alpha * a
                b1 = -2.0 * cosW0
                b2 = 1.0 - alpha * a
                a0 = 1.0 + alpha / a
                a1 = -2.0 * cosW0
                a2 = 1.0 - alpha / a
            }
            FilterType.LOW_SHELF -> {
                val alpha = (sinW0 / 2.0) * sqrt(((a + 1.0 / a) * (1.0 / q - 1.0) + 2.0).coerceAtLeast(0.0))
                val twoSqrtAAlpha = 2.0 * sqrt(a) * alpha
                b0 = a * ((a + 1.0) - (a - 1.0) * cosW0 + twoSqrtAAlpha)
                b1 = 2.0 * a * ((a - 1.0) - (a + 1.0) * cosW0)
                b2 = a * ((a + 1.0) - (a - 1.0) * cosW0 - twoSqrtAAlpha)
                a0 = (a + 1.0) + (a - 1.0) * cosW0 + twoSqrtAAlpha
                a1 = -2.0 * ((a - 1.0) + (a + 1.0) * cosW0)
                a2 = (a + 1.0) + (a - 1.0) * cosW0 - twoSqrtAAlpha
            }
            FilterType.HIGH_SHELF -> {
                val alpha = (sinW0 / 2.0) * sqrt(((a + 1.0 / a) * (1.0 / q - 1.0) + 2.0).coerceAtLeast(0.0))
                val twoSqrtAAlpha = 2.0 * sqrt(a) * alpha
                b0 = a * ((a + 1.0) + (a - 1.0) * cosW0 + twoSqrtAAlpha)
                b1 = -2.0 * a * ((a - 1.0) + (a + 1.0) * cosW0)
                b2 = a * ((a + 1.0) + (a - 1.0) * cosW0 - twoSqrtAAlpha)
                a0 = (a + 1.0) - (a - 1.0) * cosW0 + twoSqrtAAlpha
                a1 = 2.0 * ((a - 1.0) - (a + 1.0) * cosW0)
                a2 = (a + 1.0) - (a - 1.0) * cosW0 - twoSqrtAAlpha
            }
            FilterType.LOW_PASS -> {
                val alpha = sinW0 / (2.0 * q)
                b0 = (1.0 - cosW0) / 2.0
                b1 = 1.0 - cosW0
                b2 = (1.0 - cosW0) / 2.0
                a0 = 1.0 + alpha
                a1 = -2.0 * cosW0
                a2 = 1.0 - alpha
            }
            FilterType.HIGH_PASS -> {
                val alpha = sinW0 / (2.0 * q)
                b0 = (1.0 + cosW0) / 2.0
                b1 = -(1.0 + cosW0)
                b2 = (1.0 + cosW0) / 2.0
                a0 = 1.0 + alpha
                a1 = -2.0 * cosW0
                a2 = 1.0 - alpha
            }
        }

        return packQ30Biquad(b0 / a0, b1 / a0, b2 / a0, -(a1 / a0), -(a2 / a0))
    }

    /**
     * Computes the 20-byte Q2.30 little-endian fixed-point biquad coefficients
     * [b0, b1, b2, -a1, -a2] at Fs = 96 kHz matching WalkPlay Scheme 11 (Echo-A).
     */
    fun encodeWalkPlayBiquad(band: Band, sampleRate: Double = WALKPLAY_SAMPLE_RATE): ByteArray {
        val safeSampleRate = if (sampleRate.isFinite()) sampleRate.coerceIn(8000.0, 384000.0) else WALKPLAY_SAMPLE_RATE
        val gainDb = finiteCoerceIn(band.gainDb, -12f, 12f, 0f).toDouble()
        val freq = band.freq.coerceIn(20, 20000).toDouble().coerceAtMost(safeSampleRate * 0.495)
        val q = finiteCoerceIn(band.q, 0.2f, 12f, 0.707f).toDouble()
        val a = 10.0.pow(gainDb / 40.0)
        val w0 = 2.0 * PI * freq / safeSampleRate
        val cosW0 = cos(w0)
        val sinW0 = sin(w0)

        val b0: Double
        val b1: Double
        val b2: Double
        val a0: Double
        val a1: Double
        val a2: Double

        when (band.filterType) {
            FilterType.PEAKING -> {
                val alpha = sinW0 / (2.0 * q)
                b0 = 1.0 + alpha * a
                b1 = -2.0 * cosW0
                b2 = 1.0 - alpha * a
                a0 = 1.0 + alpha / a
                a1 = -2.0 * cosW0
                a2 = 1.0 - alpha / a
            }
            FilterType.LOW_SHELF -> {
                val alpha = (sinW0 / 2.0) * sqrt(((a + 1.0 / a) * 0.25 + 2.0).coerceAtLeast(0.0))
                val twoSqrtAAlpha = 2.0 * sqrt(a) * alpha
                b0 = a * ((a + 1.0) - (a - 1.0) * cosW0 + twoSqrtAAlpha)
                b1 = 2.0 * a * ((a - 1.0) - (a + 1.0) * cosW0)
                b2 = a * ((a + 1.0) - (a - 1.0) * cosW0 - twoSqrtAAlpha)
                a0 = (a + 1.0) + (a - 1.0) * cosW0 + twoSqrtAAlpha
                a1 = -2.0 * ((a - 1.0) + (a + 1.0) * cosW0)
                a2 = (a + 1.0) + (a - 1.0) * cosW0 - twoSqrtAAlpha
            }
            FilterType.HIGH_SHELF -> {
                val alpha = (sinW0 / 2.0) * sqrt(((a + 1.0 / a) * 0.414227 + 2.0).coerceAtLeast(0.0))
                val twoSqrtAAlpha = 2.0 * sqrt(a) * alpha
                b0 = a * ((a + 1.0) + (a - 1.0) * cosW0 + twoSqrtAAlpha)
                b1 = -2.0 * a * ((a - 1.0) + (a + 1.0) * cosW0)
                b2 = a * ((a + 1.0) + (a - 1.0) * cosW0 - twoSqrtAAlpha)
                a0 = (a + 1.0) - (a - 1.0) * cosW0 + twoSqrtAAlpha
                a1 = 2.0 * ((a - 1.0) - (a + 1.0) * cosW0)
                a2 = (a + 1.0) - (a - 1.0) * cosW0 - twoSqrtAAlpha
            }
            FilterType.LOW_PASS -> {
                val alpha = sinW0 / (2.0 * q)
                b0 = (1.0 - cosW0) / 2.0
                b1 = 1.0 - cosW0
                b2 = (1.0 - cosW0) / 2.0
                a0 = 1.0 + alpha
                a1 = -2.0 * cosW0
                a2 = 1.0 - alpha
            }
            FilterType.HIGH_PASS -> {
                val alpha = sinW0 / (2.0 * q)
                b0 = (1.0 + cosW0) / 2.0
                b1 = -(1.0 + cosW0)
                b2 = (1.0 + cosW0) / 2.0
                a0 = 1.0 + alpha
                a1 = -2.0 * cosW0
                a2 = 1.0 - alpha
            }
        }

        return packQ30Biquad(b0 / a0, b1 / a0, b2 / a0, -(a1 / a0), -(a2 / a0))
    }

    private fun packQ30Biquad(
        b0In: Double,
        b1In: Double,
        b2In: Double,
        negA1In: Double,
        negA2In: Double,
    ): ByteArray {
        var b0n = b0In
        var b1n = b1In
        var b2n = b2In
        var a1n = negA1In
        var a2n = negA2In

        if (!b0n.isFinite() || !b1n.isFinite() || !b2n.isFinite() || !a1n.isFinite() || !a2n.isFinite()) {
            b0n = 1.0
            b1n = 0.0
            b2n = 0.0
            a1n = 0.0
            a2n = 0.0
        } else {
            // Use full signed Q2.30 headroom [-2.0, Int.MAX_VALUE / 2^30] so low-frequency
            // poles (e.g. 20 Hz @ 96 kHz where -a1 = 1.999944) do not detune upward while
            // still preventing 32-bit signed integer wraparound on extreme boosts.
            val maxQ30 = Int.MAX_VALUE.toDouble() / WALKPLAY_Q30_SCALE
            val minQ30 = Int.MIN_VALUE.toDouble() / WALKPLAY_Q30_SCALE
            val maxNum = maxOf(abs(b0n), abs(b1n), abs(b2n))
            if (maxNum > maxQ30) {
                val scale = maxQ30 / maxNum
                b0n *= scale
                b1n *= scale
                b2n *= scale
            }
            a1n = a1n.coerceIn(minQ30, maxQ30)
            a2n = a2n.coerceIn(minQ30, maxQ30)
        }

        val q30 = IntArray(5)
        q30[0] = (b0n * WALKPLAY_Q30_SCALE).roundToInt()
        q30[1] = (b1n * WALKPLAY_Q30_SCALE).roundToInt()
        q30[2] = (b2n * WALKPLAY_Q30_SCALE).roundToInt()
        q30[3] = (a1n * WALKPLAY_Q30_SCALE).roundToInt()
        q30[4] = (a2n * WALKPLAY_Q30_SCALE).roundToInt()

        val out = ByteArray(20)
        for (i in 0 until 5) {
            val v = q30[i]
            val off = i * 4
            out[off] = (v and 0xFF).toByte()
            out[off + 1] = ((v ushr 8) and 0xFF).toByte()
            out[off + 2] = ((v ushr 16) and 0xFF).toByte()
            out[off + 3] = ((v ushr 24) and 0xFF).toByte()
        }
        return out
    }
}
