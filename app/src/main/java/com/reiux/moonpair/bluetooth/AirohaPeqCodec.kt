package com.reiux.moonpair.bluetooth

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Clean-room pure-Kotlin parametric EQ biquad encoder for Airoha TWS DSPs
 * (used by MOONDROP The Garden over GAIA Music Processing feature 0x05).
 *
 * Wire framing (observed in Moondrop Link's GAIA Music Processing plugin):
 *  - Four sample-rate blocks packed little-endian:
 *      [sampleRateCount: u16le = 4][0x00, 0x00]
 *      For each (elementId, sampleRateHz) in [(1, 44100), (2, 48000), (6, 96000), (9, 192000)]:
 *        [elementId: u16le][shortCount: u16le][shorts[0 until shortCount]: u16le[]]
 *  - Each sample-rate `ShortArray` has length `bandCount * 10 + 3`:
 *      short[0] = bandCount
 *      For each band sorted by descending gain (ties broken by original band index):
 *        5 quantized 32-bit coefficients (b0@Q31, b1@Q30, b2@Q31, a1@Q30, a2@Q31),
 *        each emitted as two 16-bit halves: high16 first, low16 second.
 *      Last 2 shorts: 32-bit Q26 output rescale gain (high16, low16).
 *  - Transport over GAIA feature 0x05:
 *      1. Command 0x06: stream blob in fixed 64-byte packets `[chunkIdx, 63 payload bytes (zero-padded)]`.
 *      2. Command 0x07: send standard Bluetrum-style band metadata `[0x00, N-1, preamp*60, N*7B]`.
 */
object AirohaPeqCodec {

    private const val HEADROOM_MARGIN = 1.19
    private const val SCALE_Q23 = 8388608.0        // 2^23
    private const val INV_SCALE_Q23 = 1.0 / 8388608.0
    private const val SCALE_Q22 = 4194304.0        // 2^22
    private const val INV_SCALE_Q22 = 1.0 / 4194304.0
    private const val SCALE_Q18 = 262144.0         // 2^18
    private const val INV_SCALE_Q18 = 1.0 / 262144.0
    private const val MIN_S24 = -8388608.0
    private const val MAX_S24 = 8388607.0
    private const val SCALE_Q31 = 2147483648.0     // 2^31
    private const val SCALE_Q30 = 1073741824.0     // 2^30
    private const val SCALE_Q26 = 67108864.0       // 2^26
    private const val CHUNK_PAYLOAD_BYTES = 63
    private const val CHUNK_PACKET_BYTES = 64

    /** Official Moondrop Link sample-rate table `(elementId, sampleRateHz)` in wire order. */
    val SAMPLE_RATES: List<Pair<Int, Double>> = listOf(
        1 to 44100.0,   // R441
        2 to 48000.0,   // R48
        6 to 96000.0,   // R96
        9 to 192000.0,  // R192
    )

    private fun quantize(value: Double, scale: Double, invScale: Double): Double {
        var x = value * scale + 0.5
        if (x <= MIN_S24) {
            x = MIN_S24
        } else if (x >= MAX_S24) {
            x = MAX_S24
        }
        return floor(x) * invScale
    }

    private fun quantizeQ23(value: Double): Double = quantize(value, SCALE_Q23, INV_SCALE_Q23)
    private fun quantizeQ22(value: Double): Double = quantize(value, SCALE_Q22, INV_SCALE_Q22)
    private fun quantizeQ18(value: Double): Double = quantize(value, SCALE_Q18, INV_SCALE_Q18)

    fun encodeSampleRateShorts(
        sampleRateHz: Double,
        bands: List<PeEqCodec.Band>,
    ): ShortArray {
        val n = bands.size
        require(n in 1..32) { "Invalid Airoha PEQ band count: $n" }
        val freqs = DoubleArray(n) { bands[it].freq.coerceIn(20, 20000).toDouble() }
        val gains = DoubleArray(n) {
            val g = bands[it].gainDb
            if (g.isFinite()) g.coerceIn(-12f, 12f).toDouble() else 0.0
        }
        val qs = DoubleArray(n) {
            val q = bands[it].q
            if (q.isFinite()) q.coerceIn(0.2f, 12f).toDouble() else 1.0
        }
        return encodeSampleRateShorts(sampleRateHz, freqs, gains, qs)
    }

    /**
     * Computes the exact Airoha DSP coefficient array (`bandCount * 10 + 3` shorts)
     * for one sample rate [sampleRateHz] from double-precision band parameters.
     */
    fun encodeSampleRateShorts(
        sampleRateHz: Double,
        freqs: DoubleArray,
        gains: DoubleArray,
        qs: DoubleArray,
    ): ShortArray {
        val n = freqs.size
        require(n in 1..32 && gains.size == n && qs.size == n) { "Invalid Airoha PEQ band count: $n" }

        val safeSampleRate = if (sampleRateHz.isFinite()) sampleRateHz.coerceIn(8000.0, 384000.0) else 48000.0
        val maxFreqHz = minOf(20000.0, safeSampleRate * 0.495)
        val m = (safeSampleRate.toInt() / 2).coerceAtLeast(1)
        val step = (2.0 * PI) / safeSampleRate

        // Precompute unit-circle z^-1 = cos(w) - j*sin(w) and z^-2 on the integer-Hz grid [0, fs/2)
        val z1Re = DoubleArray(m)
        val z1Im = DoubleArray(m)
        val z2Re = DoubleArray(m)
        val z2Im = DoubleArray(m)
        for (k in 0 until m) {
            val w = step * k
            val c = cos(w)
            val s = -sin(w)
            z1Re[k] = c
            z1Im[k] = s
            z2Re[k] = c * c - s * s
            z2Im[k] = 2.0 * c * s
        }

        // Compute RBJ peaking biquads for every band
        val safeGains = DoubleArray(n)
        val b0Arr = DoubleArray(n)
        val b1Arr = DoubleArray(n)
        val b2Arr = DoubleArray(n)
        val a1Arr = DoubleArray(n)
        val a2Arr = DoubleArray(n)

        for (i in 0 until n) {
            val freq = if (freqs[i].isFinite()) freqs[i].coerceIn(20.0, maxFreqHz) else 1000.0
            val gainDb = if (gains[i].isFinite()) gains[i].coerceIn(-12.0, 12.0) else 0.0
            val q = if (qs[i].isFinite()) qs[i].coerceIn(0.2, 12.0) else 1.0
            safeGains[i] = gainDb

            val w0 = (2.0 * PI * freq) / safeSampleRate
            val aLin = sqrt(10.0.pow(gainDb / 20.0))
            val alpha = sin(w0) / (2.0 * q)
            val cosW0 = cos(w0)
            val a0 = (1.0 + alpha / aLin).coerceAtLeast(1e-12)

            b0Arr[i] = (1.0 + alpha * aLin) / a0
            b1Arr[i] = (-2.0 * cosW0) / a0
            b2Arr[i] = (1.0 - alpha * aLin) / a0
            a1Arr[i] = (-2.0 * cosW0) / a0
            a2Arr[i] = (1.0 - alpha / aLin) / a0
        }

        // Sort stage indices by descending sanitized gainDb, breaking ties by ascending original index
        val order = (0 until n).sortedWith(compareBy<Int> { -safeGains[it] }.thenBy { it })

        // Pass 1 (streaming): accumulate total frequency response and stage-0 peak without 2D stage matrices
        val totalRe = DoubleArray(m)
        val totalIm = DoubleArray(m)
        var stage0PeakSq = 0.0

        for (stageIdx in 0 until n) {
            val src = order[stageIdx]
            val b0 = b0Arr[src]
            val b1 = b1Arr[src]
            val b2 = b2Arr[src]
            val a1 = a1Arr[src]
            val a2 = a2Arr[src]

            for (k in 0 until m) {
                val c1 = z1Re[k]
                val s1 = z1Im[k]
                val c2 = z2Re[k]
                val s2 = z2Im[k]

                val numRe = b0 + b1 * c1 + b2 * c2
                val numIm = b1 * s1 + b2 * s2
                val denRe = 1.0 + a1 * c1 + a2 * c2
                val denIm = a1 * s1 + a2 * s2
                val denom = (denRe * denRe + denIm * denIm).coerceAtLeast(1e-30)

                val rRe = (numRe * denRe + numIm * denIm) / denom
                val rIm = (numIm * denRe - numRe * denIm) / denom

                if (stageIdx == 0) {
                    totalRe[k] = rRe
                    totalIm[k] = rIm
                    val magSq = rRe * rRe + rIm * rIm
                    if (magSq > stage0PeakSq) stage0PeakSq = magSq
                } else {
                    val prevRe = totalRe[k]
                    val prevIm = totalIm[k]
                    totalRe[k] = prevRe * rRe - prevIm * rIm
                    totalIm[k] = prevRe * rIm + prevIm * rRe
                }
            }
        }

        var peakTotalSq = 0.0
        for (k in 0 until m) {
            val magSq = totalRe[k] * totalRe[k] + totalIm[k] * totalIm[k]
            if (magSq > peakTotalSq) peakTotalSq = magSq
        }
        val peakTotal = sqrt(peakTotalSq).coerceAtLeast(1e-12)
        val baseScale = if (peakTotal < 4.0) 1.0 else peakTotal * 0.25

        val shorts = ShortArray(n * 10 + 3)
        shorts[0] = n.toShort()

        var cumScale = 1.0
        var invCum: Double

        // Stage 0 (reuse totalRe/totalIm as curRe/curIm for streaming cascade below)
        run {
            val src = order[0]
            val b0 = b0Arr[src]
            val b1 = b1Arr[src]
            val b2 = b2Arr[src]
            val a1 = a1Arr[src]
            val a2 = a2Arr[src]

            var bMax = maxOf(abs(b0), abs(b1 * 0.5), abs(b2)).coerceAtLeast(1e-12)
            var stageScale = (bMax * baseScale * HEADROOM_MARGIN).coerceAtLeast(1e-12)
            invCum = 1.0 / stageScale

            if (invCum * sqrt(stage0PeakSq) > 4.0) {
                if (bMax < 1.0) bMax = 1.0
                stageScale = (bMax * baseScale * HEADROOM_MARGIN).coerceAtLeast(1e-12)
                invCum = 1.0 / stageScale
            }

            writeQuantizedStage(
                shorts = shorts,
                stageIndex = 0,
                qb0 = quantizeQ23(b0 / stageScale),
                qb1 = quantizeQ22(b1 / stageScale),
                qb2 = quantizeQ23(b2 / stageScale),
                qa1 = quantizeQ22(a1),
                qa2 = quantizeQ23(a2),
            )
            cumScale *= bMax
        }

        // Stages 1 .. n-1 (streaming cascade reusing totalRe/totalIm buffers)
        if (n > 1) {
            val src0 = order[0]
            val b00 = b0Arr[src0]
            val b10 = b1Arr[src0]
            val b20 = b2Arr[src0]
            val a10 = a1Arr[src0]
            val a20 = a2Arr[src0]
            for (k in 0 until m) {
                val c1 = z1Re[k]
                val s1 = z1Im[k]
                val c2 = z2Re[k]
                val s2 = z2Im[k]
                val numRe = b00 + b10 * c1 + b20 * c2
                val numIm = b10 * s1 + b20 * s2
                val denRe = 1.0 + a10 * c1 + a20 * c2
                val denIm = a10 * s1 + a20 * s2
                val denom = (denRe * denRe + denIm * denIm).coerceAtLeast(1e-30)
                totalRe[k] = (numRe * denRe + numIm * denIm) / denom
                totalIm[k] = (numIm * denRe - numRe * denIm) / denom
            }
        }
        val curRe = totalRe
        val curIm = totalIm
        for (stageIdx in 1 until n) {
            val src = order[stageIdx]
            val b0 = b0Arr[src]
            val b1 = b1Arr[src]
            val b2 = b2Arr[src]
            val a1 = a1Arr[src]
            val a2 = a2Arr[src]

            var bMax = maxOf(abs(b0), abs(b1 * 0.5), abs(b2)).coerceAtLeast(1e-12)
            var curPeakSq = 0.0
            for (k in 0 until m) {
                val c1 = z1Re[k]
                val s1 = z1Im[k]
                val c2 = z2Re[k]
                val s2 = z2Im[k]
                val numRe = b0 + b1 * c1 + b2 * c2
                val numIm = b1 * s1 + b2 * s2
                val denRe = 1.0 + a1 * c1 + a2 * c2
                val denIm = a1 * s1 + a2 * s2
                val denom = (denRe * denRe + denIm * denIm).coerceAtLeast(1e-30)
                val sjRe = (numRe * denRe + numIm * denIm) / denom
                val sjIm = (numIm * denRe - numRe * denIm) / denom

                val prevRe = curRe[k]
                val prevIm = curIm[k]
                val nextRe = prevRe * sjRe - prevIm * sjIm
                val nextIm = prevRe * sjIm + prevIm * sjRe
                curRe[k] = nextRe
                curIm[k] = nextIm
                val magSq = nextRe * nextRe + nextIm * nextIm
                if (magSq > curPeakSq) curPeakSq = magSq
            }

            var nextInvCum = invCum / bMax
            if (nextInvCum * sqrt(curPeakSq) > 4.0) {
                if (bMax < 1.0) bMax = 1.0
                nextInvCum = invCum / bMax
            }
            invCum = nextInvCum

            writeQuantizedStage(
                shorts = shorts,
                stageIndex = stageIdx,
                qb0 = quantizeQ23(b0 / bMax),
                qb1 = quantizeQ22(b1 / bMax),
                qb2 = quantizeQ23(b2 / bMax),
                qa1 = quantizeQ22(a1),
                qa2 = quantizeQ23(a2),
            )
            cumScale *= bMax
        }

        // Output rescale gain (changeRescaleCofe(0, 0.0) -> Q18 quantized, emitted as Q26)
        val rawRescale = (baseScale * cumScale / peakTotal) * HEADROOM_MARGIN
        val rescale = quantizeQ18(rawRescale)
        val rescaleFixed = (rescale * SCALE_Q26).toInt()
        val tail = 1 + n * 10
        shorts[tail] = (rescaleFixed ushr 16).toShort()
        shorts[tail + 1] = (rescaleFixed and 0xFFFF).toShort()

        return shorts
    }

    private fun writeQuantizedStage(
        shorts: ShortArray,
        stageIndex: Int,
        qb0: Double,
        qb1: Double,
        qb2: Double,
        qa1: Double,
        qa2: Double,
    ) {
        val base = 1 + stageIndex * 10
        val w0 = (qb0 * SCALE_Q31).toInt()
        val w1 = (qb1 * SCALE_Q30).toInt()
        val w2 = (qb2 * SCALE_Q31).toInt()
        val w3 = (qa1 * SCALE_Q30).toInt()
        val w4 = (qa2 * SCALE_Q31).toInt()

        shorts[base + 0] = (w0 ushr 16).toShort()
        shorts[base + 1] = (w0 and 0xFFFF).toShort()
        shorts[base + 2] = (w1 ushr 16).toShort()
        shorts[base + 3] = (w1 and 0xFFFF).toShort()
        shorts[base + 4] = (w2 ushr 16).toShort()
        shorts[base + 5] = (w2 and 0xFFFF).toShort()
        shorts[base + 6] = (w3 ushr 16).toShort()
        shorts[base + 7] = (w3 and 0xFFFF).toShort()
        shorts[base + 8] = (w4 ushr 16).toShort()
        shorts[base + 9] = (w4 and 0xFFFF).toShort()
    }

    private fun putU16Le(out: ByteArray, offset: Int, value: Int) {
        out[offset] = (value and 0xFF).toByte()
        out[offset + 1] = ((value ushr 8) and 0xFF).toByte()
    }

    /**
     * Packs all 4 Airoha sample-rate coefficient tables (`44.1 / 48 / 96 / 192 kHz`) into the
     * exact little-endian binary blob expected by GAIA `F_MUSIC_PROCESSING` (`0x05`) cmd `0x06`.
     */
    fun encodeFullBlob(profile: PeEqCodec.Profile): ByteArray {
        val bands = profile.bands
        require(bands.isNotEmpty()) { "Profile must contain at least one band" }
        val freqs = DoubleArray(bands.size) { bands[it].freq.coerceIn(20, 20000).toDouble() }
        val gains = DoubleArray(bands.size) {
            val g = bands[it].gainDb
            if (g.isFinite()) g.coerceIn(-12f, 12f).toDouble() else 0.0
        }
        val qs = DoubleArray(bands.size) {
            val q = bands[it].q
            if (q.isFinite()) q.coerceIn(0.2f, 12f).toDouble() else 1.0
        }
        return encodeFullBlob(freqs, gains, qs)
    }

    fun encodeFullBlob(freqs: DoubleArray, gains: DoubleArray, qs: DoubleArray): ByteArray {
        require(freqs.isNotEmpty() && gains.size == freqs.size && qs.size == freqs.size) {
            "Profile must contain matching non-empty band arrays"
        }
        val shortsPerRate = freqs.size * 10 + 3
        val blockBytes = 4 + shortsPerRate * 2 // elementId(2) + shortCount(2) + shorts
        val out = ByteArray(4 + SAMPLE_RATES.size * blockBytes)
        putU16Le(out, 0, SAMPLE_RATES.size)
        out[2] = 0x00
        out[3] = 0x00

        var cursor = 4
        for ((elementId, sampleRateHz) in SAMPLE_RATES) {
            val shorts = encodeSampleRateShorts(sampleRateHz, freqs, gains, qs)
            putU16Le(out, cursor, elementId)
            putU16Le(out, cursor + 2, shorts.size)
            cursor += 4
            for (s in shorts) {
                putU16Le(out, cursor, s.toInt() and 0xFFFF)
                cursor += 2
            }
        }
        return out
    }

    /**
     * Splits [encodeFullBlob] into fixed 64-byte GAIA `0x05` cmd `0x06` packets:
     * `[chunkIndex (1B), ...up to 63 bytes of blob (zero-padded to 64B)]`.
     */
    fun encodeGaiaChunks(profile: PeEqCodec.Profile): List<ByteArray> {
        val blob = encodeFullBlob(profile)
        val chunkCount = (blob.size + CHUNK_PAYLOAD_BYTES - 1) / CHUNK_PAYLOAD_BYTES
        return List(chunkCount) { chunkIdx ->
            val offset = chunkIdx * CHUNK_PAYLOAD_BYTES
            val copyLen = minOf(CHUNK_PAYLOAD_BYTES, blob.size - offset)
            val pkt = ByteArray(CHUNK_PACKET_BYTES)
            pkt[0] = (chunkIdx and 0xFF).toByte()
            blob.copyInto(pkt, destinationOffset = 1, startIndex = offset, endIndex = offset + copyLen)
            pkt
        }
    }

    /**
     * Encodes the companion band-metadata packet sent on GAIA `0x05` cmd `0x07`
     * right after the cmd `0x06` coefficient chunks complete.
     */
    fun encodeMetadataPacket(profile: PeEqCodec.Profile): ByteArray =
        PeEqCodec.encode(profile, hasPreamp = true)
}
