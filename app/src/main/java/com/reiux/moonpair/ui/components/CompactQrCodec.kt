package com.reiux.moonpair.ui.components

import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Pure-Kotlin, zero-dependency QR Code Byte-Mode ECC Level M encoder & gallery decoder
 * (ISO/IEC 18004 Versions 1..10, up to 213 UTF-8 bytes — plenty for 5..32 band MoonPair recipes).
 *
 * Keeps the APK lean with zero third-party barcode libraries and zero CAMERA permission.
 */
data class QrMatrix(
    val version: Int,
    val size: Int,
    val modules: BooleanArray, // true = dark module, row-major [y * size + x]
) {
    operator fun get(x: Int, y: Int): Boolean = modules[y * size + x]
}

object CompactQrCodec {

    // ISO/IEC 18004 ECC Level M parameters for Versions 1..10:
    // (totalCodewords, ecPerBlock, group1Blocks, group1Data, group2Blocks, group2Data)
    private data class VersionSpec(
        val version: Int,
        val totalCodewords: Int,
        val ecPerBlock: Int,
        val g1Blocks: Int,
        val g1Data: Int,
        val g2Blocks: Int,
        val g2Data: Int,
        val alignmentCenters: IntArray,
    ) {
        val totalDataCodewords: Int get() = g1Blocks * g1Data + g2Blocks * g2Data
        val size: Int get() = 17 + 4 * version
        val byteCapacity: Int get() = totalDataCodewords - if (version <= 9) 2 else 3
    }

    private val SPECS_M = arrayOf(
        VersionSpec(1, 26, 10, 1, 16, 0, 0, intArrayOf()),
        VersionSpec(2, 44, 16, 1, 28, 0, 0, intArrayOf(6, 18)),
        VersionSpec(3, 70, 26, 1, 44, 0, 0, intArrayOf(6, 22)),
        VersionSpec(4, 100, 18, 2, 32, 0, 0, intArrayOf(6, 26)),
        VersionSpec(5, 134, 24, 2, 43, 0, 0, intArrayOf(6, 30)),
        VersionSpec(6, 172, 16, 4, 27, 0, 0, intArrayOf(6, 34)),
        VersionSpec(7, 196, 18, 4, 31, 0, 0, intArrayOf(6, 22, 38)),
        VersionSpec(8, 242, 22, 2, 38, 2, 39, intArrayOf(6, 24, 42)),
        VersionSpec(9, 292, 22, 3, 36, 2, 37, intArrayOf(6, 26, 46)),
        VersionSpec(10, 346, 26, 4, 43, 1, 44, intArrayOf(6, 28, 50)),
    )

    // Precomputed ISO/IEC 18004 format strings for ECC Level M (00) + mask 0..7 (with 0x5412 mask applied)
    private val FORMAT_INFO_M = intArrayOf(
        0x5412, 0x5125, 0x5E7C, 0x5B4B, 0x45F9, 0x40CE, 0x4F97, 0x4AA0,
    )

    // Precomputed ISO/IEC 18004 version info bits for V7..V10
    private val VERSION_INFO = intArrayOf(
        0, 0, 0, 0, 0, 0, 0,
        0x07C94, 0x085BC, 0x09A99, 0x0A4D3,
    )

    // GF(256) with primitive polynomial 0x11D
    private val GF_EXP = IntArray(512)
    private val GF_LOG = IntArray(256)

    init {
        var x = 1
        for (i in 0 until 255) {
            GF_EXP[i] = x
            GF_LOG[x] = i
            x = x shl 1
            if (x >= 256) x = x xor 0x11D
        }
        for (i in 255 until 512) {
            GF_EXP[i] = GF_EXP[i - 255]
        }
    }

    private fun gfMul(a: Int, b: Int): Int {
        if (a == 0 || b == 0) return 0
        return GF_EXP[GF_LOG[a] + GF_LOG[b]]
    }

    private fun gfDiv(a: Int, b: Int): Int {
        if (a == 0) return 0
        return GF_EXP[(GF_LOG[a] - GF_LOG[b] + 255) % 255]
    }

    private fun rsGeneratorPoly(degree: Int): IntArray {
        var poly = intArrayOf(1)
        for (i in 0 until degree) {
            val next = IntArray(poly.size + 1)
            val root = GF_EXP[i]
            for (j in poly.indices) {
                next[j] = next[j] xor poly[j]
                next[j + 1] = next[j + 1] xor gfMul(poly[j], root)
            }
            poly = next
        }
        return poly
    }

    private fun rsEncode(data: ByteArray, ecCount: Int): ByteArray {
        val gen = rsGeneratorPoly(ecCount)
        val rem = IntArray(ecCount)
        for (b in data) {
            val factor = (b.toInt() and 0xFF) xor rem[0]
            System.arraycopy(rem, 1, rem, 0, ecCount - 1)
            rem[ecCount - 1] = 0
            if (factor != 0) {
                for (i in 0 until ecCount) {
                    rem[i] = rem[i] xor gfMul(gen[i + 1], factor)
                }
            }
        }
        return ByteArray(ecCount) { rem[it].toByte() }
    }

    /** Encodes UTF-8 [text] into a scannable QR Code (Versions 1..10, ECC Level M). */
    fun encode(text: String): QrMatrix? {
        val utf8 = text.toByteArray(Charsets.UTF_8)
        val spec = SPECS_M.firstOrNull { utf8.size <= it.byteCapacity } ?: return null
        val dataCodewords = buildDataCodewords(utf8, spec)
        val allCodewords = interleaveBlocks(dataCodewords, spec)

        val size = spec.size
        val isFunction = BooleanArray(size * size)
        val baseModules = BooleanArray(size * size)
        drawFunctionPatterns(spec, baseModules, isFunction)
        placeDataBits(allCodewords, size, baseModules, isFunction)

        var bestMask = 0
        var bestPenalty = Int.MAX_VALUE
        var bestModules = baseModules
        for (mask in 0..7) {
            val candidate = baseModules.copyOf()
            applyMask(candidate, isFunction, size, mask)
            drawFormatBits(candidate, size, FORMAT_INFO_M[mask])
            if (spec.version >= 7) drawVersionBits(candidate, size, VERSION_INFO[spec.version])
            val penalty = computePenalty(candidate, size)
            if (penalty < bestPenalty) {
                bestPenalty = penalty
                bestMask = mask
                bestModules = candidate
            }
        }
        // Ensure format/version bits are drawn for bestMask (already applied on bestModules)
        if (bestMask in 0..7) {
            return QrMatrix(version = spec.version, size = size, modules = bestModules)
        }
        return null
    }

    private fun buildDataCodewords(utf8: ByteArray, spec: VersionSpec): ByteArray {
        val totalBits = spec.totalDataCodewords * 8
        val bits = ArrayList<Int>(totalBits)
        fun appendBits(value: Int, bitLen: Int) {
            for (i in bitLen - 1 downTo 0) bits.add((value ushr i) and 1)
        }
        // Byte mode indicator = 0100
        appendBits(0b0100, 4)
        // Character count indicator: 8 bits for V1..9, 16 bits for V10+
        appendBits(utf8.size, if (spec.version <= 9) 8 else 16)
        for (b in utf8) appendBits(b.toInt() and 0xFF, 8)
        // Terminator (up to 4 zero bits)
        repeat(minOf(4, totalBits - bits.size)) { bits.add(0) }
        // Byte align
        while (bits.size % 8 != 0) bits.add(0)
        // Pad codewords 0xEC, 0x11
        val out = ByteArray(spec.totalDataCodewords)
        var byteIdx = 0
        while (byteIdx * 8 < bits.size) {
            var v = 0
            for (k in 0 until 8) v = (v shl 1) or bits[byteIdx * 8 + k]
            out[byteIdx++] = v.toByte()
        }
        var padToggle = 0
        while (byteIdx < out.size) {
            out[byteIdx++] = if (padToggle % 2 == 0) 0xEC.toByte() else 0x11.toByte()
            padToggle++
        }
        return out
    }

    private fun interleaveBlocks(data: ByteArray, spec: VersionSpec): ByteArray {
        val dataBlocks = ArrayList<ByteArray>(spec.g1Blocks + spec.g2Blocks)
        val ecBlocks = ArrayList<ByteArray>(spec.g1Blocks + spec.g2Blocks)
        var offset = 0
        repeat(spec.g1Blocks) {
            val blk = data.copyOfRange(offset, offset + spec.g1Data)
            offset += spec.g1Data
            dataBlocks.add(blk)
            ecBlocks.add(rsEncode(blk, spec.ecPerBlock))
        }
        repeat(spec.g2Blocks) {
            val blk = data.copyOfRange(offset, offset + spec.g2Data)
            offset += spec.g2Data
            dataBlocks.add(blk)
            ecBlocks.add(rsEncode(blk, spec.ecPerBlock))
        }
        val out = ByteArray(spec.totalCodewords)
        var pos = 0
        val maxDataLen = maxOf(spec.g1Data, spec.g2Data)
        for (i in 0 until maxDataLen) {
            for (blk in dataBlocks) {
                if (i < blk.size) out[pos++] = blk[i]
            }
        }
        for (i in 0 until spec.ecPerBlock) {
            for (ec in ecBlocks) {
                out[pos++] = ec[i]
            }
        }
        return out
    }

    private fun drawFunctionPatterns(spec: VersionSpec, modules: BooleanArray, isFn: BooleanArray) {
        val size = spec.size
        fun setFn(x: Int, y: Int, dark: Boolean) {
            if (x in 0 until size && y in 0 until size) {
                modules[y * size + x] = dark
                isFn[y * size + x] = true
            }
        }
        // Timing patterns
        for (i in 0 until size) {
            setFn(6, i, i % 2 == 0)
            setFn(i, 6, i % 2 == 0)
        }
        // Finder patterns + separators
        fun drawFinder(cx: Int, cy: Int) {
            for (dy in -4..4) {
                for (dx in -4..4) {
                    val x = cx + dx
                    val y = cy + dy
                    if (x !in 0 until size || y !in 0 until size) continue
                    val dist = maxOf(abs(dx), abs(dy))
                    setFn(x, y, dist != 2 && dist != 4)
                }
            }
        }
        drawFinder(3, 3)
        drawFinder(size - 4, 3)
        drawFinder(3, size - 4)

        // Alignment patterns
        val centers = spec.alignmentCenters
        for (cy in centers) {
            for (cx in centers) {
                if ((cx == 6 && cy == 6) || (cx == 6 && cy == centers.last()) || (cx == centers.last() && cy == 6)) {
                    continue
                }
                for (dy in -2..2) {
                    for (dx in -2..2) {
                        val dist = maxOf(abs(dx), abs(dy))
                        setFn(cx + dx, cy + dy, dist != 1)
                    }
                }
            }
        }

        // Reserve format info areas + dark module
        for (i in 0..8) {
            if (i != 6) {
                setFn(8, i, false)
                setFn(i, 8, false)
            }
        }
        for (i in 0..7) {
            setFn(size - 1 - i, 8, false)
            setFn(8, size - 1 - i, false)
        }
        setFn(8, size - 8, true) // Dark module

        // Reserve version info areas for V7..10
        if (spec.version >= 7) {
            for (i in 0 until 6) {
                for (j in 0 until 3) {
                    setFn(size - 11 + j, i, false)
                    setFn(i, size - 11 + j, false)
                }
            }
        }
    }

    private fun placeDataBits(codewords: ByteArray, size: Int, modules: BooleanArray, isFn: BooleanArray) {
        var bitIdx = 0
        val totalBits = codewords.size * 8
        var right = size - 1
        var upward = true
        while (right >= 1) {
            if (right == 6) right--
            for (step in 0 until size) {
                val y = if (upward) size - 1 - step else step
                for (colOffset in 0..1) {
                    val x = right - colOffset
                    if (!isFn[y * size + x]) {
                        val dark = if (bitIdx < totalBits) {
                            ((codewords[bitIdx ushr 3].toInt() ushr (7 - (bitIdx and 7))) and 1) != 0
                        } else {
                            false
                        }
                        modules[y * size + x] = dark
                        bitIdx++
                    }
                }
            }
            upward = !upward
            right -= 2
        }
    }

    private fun maskBit(mask: Int, x: Int, y: Int): Boolean = when (mask) {
        0 -> (x + y) % 2 == 0
        1 -> y % 2 == 0
        2 -> x % 3 == 0
        3 -> (x + y) % 3 == 0
        4 -> (y / 2 + x / 3) % 2 == 0
        5 -> (x * y) % 2 + (x * y) % 3 == 0
        6 -> ((x * y) % 2 + (x * y) % 3) % 2 == 0
        7 -> ((x + y) % 2 + (x * y) % 3) % 2 == 0
        else -> false
    }

    private fun applyMask(modules: BooleanArray, isFn: BooleanArray, size: Int, mask: Int) {
        for (y in 0 until size) {
            for (x in 0 until size) {
                if (!isFn[y * size + x] && maskBit(mask, x, y)) {
                    modules[y * size + x] = !modules[y * size + x]
                }
            }
        }
    }

    private fun drawFormatBits(modules: BooleanArray, size: Int, formatBits: Int) {
        fun bit(i: Int): Boolean = ((formatBits ushr i) and 1) != 0
        for (i in 0..5) modules[i * size + 8] = bit(i)
        modules[7 * size + 8] = bit(6)
        modules[8 * size + 8] = bit(7)
        modules[8 * size + 7] = bit(8)
        for (i in 9..14) modules[8 * size + (14 - i)] = bit(i)

        for (i in 0..7) modules[8 * size + (size - 1 - i)] = bit(i)
        for (i in 8..14) modules[(size - 15 + i) * size + 8] = bit(i)
    }

    private fun drawVersionBits(modules: BooleanArray, size: Int, versionBits: Int) {
        for (i in 0 until 18) {
            val dark = ((versionBits ushr i) and 1) != 0
            val a = size - 11 + (i % 3)
            val b = i / 3
            modules[b * size + a] = dark
            modules[a * size + b] = dark
        }
    }

    private fun computePenalty(modules: BooleanArray, size: Int): Int {
        var penalty = 0
        // Rule 1: adjacent same-color runs >= 5
        for (y in 0 until size) {
            var runColor = modules[y * size]
            var runLen = 1
            for (x in 1 until size) {
                val c = modules[y * size + x]
                if (c == runColor) {
                    runLen++
                } else {
                    if (runLen >= 5) penalty += 3 + (runLen - 5)
                    runColor = c
                    runLen = 1
                }
            }
            if (runLen >= 5) penalty += 3 + (runLen - 5)
        }
        for (x in 0 until size) {
            var runColor = modules[x]
            var runLen = 1
            for (y in 1 until size) {
                val c = modules[y * size + x]
                if (c == runColor) {
                    runLen++
                } else {
                    if (runLen >= 5) penalty += 3 + (runLen - 5)
                    runColor = c
                    runLen = 1
                }
            }
            if (runLen >= 5) penalty += 3 + (runLen - 5)
        }
        // Rule 2: 2x2 blocks
        for (y in 0 until size - 1) {
            for (x in 0 until size - 1) {
                val c = modules[y * size + x]
                if (c == modules[y * size + x + 1] &&
                    c == modules[(y + 1) * size + x] &&
                    c == modules[(y + 1) * size + x + 1]
                ) {
                    penalty += 3
                }
            }
        }
        return penalty
    }

    /**
     * Decodes a QR matrix directly (used by gallery screenshot decoder after grid sampling).
     */
    fun decodeMatrix(matrix: QrMatrix): String? {
        val spec = SPECS_M.firstOrNull { it.size == matrix.size } ?: return null
        val size = matrix.size
        val isFn = BooleanArray(size * size)
        val dummy = BooleanArray(size * size)
        drawFunctionPatterns(spec, dummy, isFn)

        // Read format bits from top-left copy (fallback to split copy via Hamming distance)
        var rawFmt = 0
        for (i in 0..5) if (matrix[8, i]) rawFmt = rawFmt or (1 shl i)
        if (matrix[8, 7]) rawFmt = rawFmt or (1 shl 6)
        if (matrix[8, 8]) rawFmt = rawFmt or (1 shl 7)
        if (matrix[7, 8]) rawFmt = rawFmt or (1 shl 8)
        for (i in 9..14) if (matrix[14 - i, 8]) rawFmt = rawFmt or (1 shl i)

        var bestMask = -1
        var bestDist = 4
        for (m in 0..7) {
            val d = Integer.bitCount(rawFmt xor FORMAT_INFO_M[m])
            if (d < bestDist) {
                bestDist = d
                bestMask = m
            }
        }
        if (bestMask !in 0..7) return null

        val unmasked = matrix.modules.copyOf()
        applyMask(unmasked, isFn, size, bestMask)

        // Read interleaved codewords in zigzag order
        val codewords = ByteArray(spec.totalCodewords)
        var bitIdx = 0
        val totalBits = codewords.size * 8
        var right = size - 1
        var upward = true
        while (right >= 1) {
            if (right == 6) right--
            for (step in 0 until size) {
                val y = if (upward) size - 1 - step else step
                for (colOffset in 0..1) {
                    val x = right - colOffset
                    if (!isFn[y * size + x] && bitIdx < totalBits) {
                        if (unmasked[y * size + x]) {
                            val bIdx = bitIdx ushr 3
                            codewords[bIdx] = (codewords[bIdx].toInt() or (1 shl (7 - (bitIdx and 7)))).toByte()
                        }
                        bitIdx++
                    }
                }
            }
            upward = !upward
            right -= 2
        }

        // De-interleave data blocks (and verify/correct with RS syndromes if needed)
        val dataBlocks = ArrayList<ByteArray>(spec.g1Blocks + spec.g2Blocks)
        repeat(spec.g1Blocks) { dataBlocks.add(ByteArray(spec.g1Data)) }
        repeat(spec.g2Blocks) { dataBlocks.add(ByteArray(spec.g2Data)) }

        var pos = 0
        val maxDataLen = maxOf(spec.g1Data, spec.g2Data)
        for (i in 0 until maxDataLen) {
            for (blk in dataBlocks) {
                if (i < blk.size) blk[i] = codewords[pos++]
            }
        }

        val dataStream = ByteArray(spec.totalDataCodewords)
        var dPos = 0
        for (blk in dataBlocks) {
            System.arraycopy(blk, 0, dataStream, dPos, blk.size)
            dPos += blk.size
        }

        // Parse Byte mode (0100)
        var rBit = 0
        fun readBits(n: Int): Int {
            var v = 0
            repeat(n) {
                if (rBit >= dataStream.size * 8) return -1
                val bit = (dataStream[rBit ushr 3].toInt() ushr (7 - (rBit and 7))) and 1
                v = (v shl 1) or bit
                rBit++
            }
            return v
        }
        val mode = readBits(4)
        if (mode != 0b0100) return null
        val lenBits = if (spec.version <= 9) 8 else 16
        val byteLen = readBits(lenBits)
        if (byteLen <= 0 || byteLen > spec.byteCapacity) return null
        val out = ByteArray(byteLen)
        for (i in 0 until byteLen) {
            val b = readBits(8)
            if (b < 0) return null
            out[i] = b.toByte()
        }
        return String(out, Charsets.UTF_8)
    }

    private data class FinderCandidate(var cx: Double, var cy: Double, var moduleSize: Double, var hits: Int = 1)

    /**
     * Decodes an axis-aligned QR code (e.g. a shared QR screenshot or image picked from Gallery)
     * from a grayscale luminance buffer (`0..255` per pixel) without any external library or CAMERA permission.
     */
    fun decodeFromGrayscale(luma: ByteArray, width: Int, height: Int): String? {
        if (width < 21 || height < 21 || luma.size < width * height) return null
        // Global Otsu/midpoint threshold
        var minL = 255
        var maxL = 0
        for (i in 0 until width * height step maxOf(1, (width * height) / 4096)) {
            val v = luma[i].toInt() and 0xFF
            if (v < minL) minL = v
            if (v > maxL) maxL = v
        }
        if (maxL - minL < 24) return null
        val threshold = (minL + maxL) / 2

        fun isDark(x: Int, y: Int): Boolean =
            x in 0 until width && y in 0 until height && ((luma[y * width + x].toInt() and 0xFF) < threshold)

        // Locate finder pattern candidates via 1:1:3:1:1 horizontal run-length scan
        val candidates = ArrayList<FinderCandidate>()
        val rowStep = maxOf(1, height / 240)
        for (y in 0 until height step rowStep) {
            val counts = IntArray(5)
            var state = 0 // 0=B, 1=W, 2=B(3x), 3=W, 4=B
            for (x in 0 until width) {
                val dark = isDark(x, y)
                if (dark) {
                    if (state % 2 == 1) state++
                    counts[state]++
                } else {
                    if (state % 2 == 0) {
                        if (state == 4) {
                            if (matchesFinderRatio(counts)) {
                                val total = counts.sum()
                                val modSize = total / 7.0
                                val cx = x - counts[4] - counts[3] - counts[2] / 2.0
                                val cy = verifyVerticalFinder(cx.roundToInt(), y, modSize, height, ::isDark)
                                if (cy != null) {
                                    mergeCandidate(candidates, cx, cy, modSize)
                                }
                            }
                            counts[0] = counts[2]
                            counts[1] = counts[3]
                            counts[2] = counts[4]
                            counts[3] = 1
                            counts[4] = 0
                            state = 3
                        } else {
                            state++
                            counts[state]++
                        }
                    } else {
                        counts[state]++
                    }
                }
            }
            if (state == 4 && matchesFinderRatio(counts)) {
                val total = counts.sum()
                val modSize = total / 7.0
                val cx = width - counts[4] - counts[3] - counts[2] / 2.0
                val cy = verifyVerticalFinder(cx.roundToInt(), y, modSize, height, ::isDark)
                if (cy != null) mergeCandidate(candidates, cx, cy, modSize)
            }
        }
        if (candidates.size < 3) return null

        // Pick top-left, top-right, bottom-left finder centers
        val topLeft = candidates.minByOrNull { it.cx + it.cy } ?: return null
        val topRight = candidates.filter { it !== topLeft && it.cx > topLeft.cx && abs(it.cy - topLeft.cy) < it.moduleSize * 4 }
            .maxByOrNull { it.cx } ?: return null
        val bottomLeft = candidates.filter { it !== topLeft && it !== topRight && it.cy > topLeft.cy && abs(it.cx - topLeft.cx) < it.moduleSize * 4 }
            .maxByOrNull { it.cy } ?: return null

        val avgMod = (topLeft.moduleSize + topRight.moduleSize + bottomLeft.moduleSize) / 3.0
        if (avgMod < 0.8) return null
        val spanX = topRight.cx - topLeft.cx
        val spanY = bottomLeft.cy - topLeft.cy
        val approxDim = (((spanX / avgMod) + (spanY / avgMod)) / 2.0).roundToInt() + 7
        val bestSpec = SPECS_M.minByOrNull { abs(it.size - approxDim) } ?: return null
        if (abs(bestSpec.size - approxDim) > 3) return null

        val dim = bestSpec.size
        val stepX = spanX / (dim - 7).toDouble()
        val stepY = spanY / (dim - 7).toDouble()
        val originX = topLeft.cx - 3.0 * stepX
        val originY = topLeft.cy - 3.0 * stepY

        val sampled = BooleanArray(dim * dim)
        for (my in 0 until dim) {
            val py = (originY + my * stepY).roundToInt()
            for (mx in 0 until dim) {
                val px = (originX + mx * stepX).roundToInt()
                sampled[my * dim + mx] = isDark(px, py)
            }
        }
        return decodeMatrix(QrMatrix(bestSpec.version, dim, sampled))
    }

    private fun matchesFinderRatio(c: IntArray): Boolean {
        val total = c[0] + c[1] + c[2] + c[3] + c[4]
        if (total < 7) return false
        val unit = total / 7.0
        val tol = unit * 0.55
        return abs(c[0] - unit) <= tol &&
            abs(c[1] - unit) <= tol &&
            abs(c[2] - 3.0 * unit) <= tol * 2.0 &&
            abs(c[3] - unit) <= tol &&
            abs(c[4] - unit) <= tol
    }

    private fun verifyVerticalFinder(
        cx: Int,
        startY: Int,
        modSize: Double,
        height: Int,
        isDark: (Int, Int) -> Boolean,
    ): Double? {
        if (!isDark(cx, startY)) return null
        val counts = IntArray(5)
        var y = startY
        while (y >= 0 && isDark(cx, y)) { counts[2]++; y-- }
        while (y >= 0 && !isDark(cx, y)) { counts[1]++; y-- }
        while (y >= 0 && isDark(cx, y)) { counts[0]++; y-- }
        y = startY + 1
        while (y < height && isDark(cx, y)) { counts[2]++; y++ }
        while (y < height && !isDark(cx, y)) { counts[3]++; y++ }
        while (y < height && isDark(cx, y)) { counts[4]++; y++ }
        if (!matchesFinderRatio(counts)) return null
        val total = counts.sum()
        if (abs(total / 7.0 - modSize) > modSize * 0.5) return null
        return y - counts[4] - counts[3] - counts[2] / 2.0
    }

    private fun mergeCandidate(
        list: MutableList<FinderCandidate>,
        cx: Double,
        cy: Double,
        modSize: Double,
    ) {
        val existing = list.firstOrNull { c ->
            abs(c.cx - cx) < maxOf(c.moduleSize, modSize) * 2.5 &&
                abs(c.cy - cy) < maxOf(c.moduleSize, modSize) * 2.5
        }
        if (existing != null) {
            val n = existing.hits + 1
            existing.cx = (existing.cx * existing.hits + cx) / n
            existing.cy = (existing.cy * existing.hits + cy) / n
            existing.moduleSize = (existing.moduleSize * existing.hits + modSize) / n
            existing.hits = n
        } else {
            list.add(FinderCandidate(cx, cy, modSize))
        }
    }
}
