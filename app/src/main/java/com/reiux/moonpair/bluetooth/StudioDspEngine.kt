package com.reiux.moonpair.bluetooth

import androidx.compose.runtime.Immutable
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.log2
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Exact DSP capability contract for the currently connected Bluetooth or USB-C device.
 * Keeps UI controls, AutoEQ compilation, headroom calculation, and band-count adaptation
 * strictly honest to what the hardware silicon actually executes on the wire.
 */
@Immutable
data class DspHardwareContract(
    val bandCount: Int,
    val supportedFilterTypes: Set<PeEqCodec.FilterType>,
    val supportsPreamp: Boolean,
    val sampleRateHz: Double,
    val supportsTrueHardwareBypass: Boolean = false,
) {
    val allowsShelves: Boolean
        get() = PeEqCodec.FilterType.LOW_SHELF in supportedFilterTypes &&
            PeEqCodec.FilterType.HIGH_SHELF in supportedFilterTypes

    companion object {
        val ALL_FILTERS: Set<PeEqCodec.FilterType> = PeEqCodec.FilterType.entries.toSet()
        val SHELF_AND_PEAK: Set<PeEqCodec.FilterType> = setOf(
            PeEqCodec.FilterType.PEAKING,
            PeEqCodec.FilterType.LOW_SHELF,
            PeEqCodec.FilterType.HIGH_SHELF,
        )
        val PEAKING_ONLY: Set<PeEqCodec.FilterType> = setOf(PeEqCodec.FilterType.PEAKING)

        fun defaultBt(bandCount: Int = 5, hasPreamp: Boolean = true, usesAiroha: Boolean = false): DspHardwareContract =
            DspHardwareContract(
                bandCount = bandCount.coerceIn(3, PeEqCodec.MAX_BANDS),
                supportedFilterTypes = if (usesAiroha) PEAKING_ONLY else SHELF_AND_PEAK,
                supportsPreamp = hasPreamp,
                sampleRateHz = 48000.0,
                supportsTrueHardwareBypass = false,
            )

        fun fromDeviceState(state: MoondropDeviceState): DspHardwareContract {
            if (state.isUsbDevice) {
                val caps = state.usbCapabilities
                val count = caps.bandCount.coerceIn(1, PeEqCodec.MAX_BANDS)
                return when (caps.protocolFamily) {
                    UsbProtocolFamily.WALKPLAY_ECHO_A -> DspHardwareContract(
                        bandCount = count,
                        supportedFilterTypes = ALL_FILTERS,
                        supportsPreamp = caps.supportsPreGain,
                        sampleRateHz = 96000.0,
                        supportsTrueHardwareBypass = false,
                    )
                    UsbProtocolFamily.SPV -> DspHardwareContract(
                        bandCount = count,
                        supportedFilterTypes = ALL_FILTERS,
                        supportsPreamp = caps.supportsPreGain,
                        sampleRateHz = 96000.0,
                        supportsTrueHardwareBypass = false,
                    )
                    UsbProtocolFamily.SYNOPSYS -> DspHardwareContract(
                        bandCount = count,
                        supportedFilterTypes = ALL_FILTERS,
                        supportsPreamp = false,
                        sampleRateHz = (state.usbLiveSampleRateHz ?: 48000).toDouble(),
                        supportsTrueHardwareBypass = true,
                    )
                    UsbProtocolFamily.JIU -> DspHardwareContract(
                        bandCount = count,
                        supportedFilterTypes = PEAKING_ONLY,
                        supportsPreamp = false,
                        sampleRateHz = 48000.0,
                        supportsTrueHardwareBypass = false,
                    )
                    UsbProtocolFamily.COMTURE -> DspHardwareContract(
                        bandCount = 0,
                        supportedFilterTypes = emptySet(),
                        supportsPreamp = false,
                        sampleRateHz = 96000.0,
                        supportsTrueHardwareBypass = false,
                    )
                }
            }
            val profile = DeviceProfiles.resolveBt(state.deviceName)
            val bands = state.eqProfile.bands.size.coerceAtLeast(state.maxBandCount.coerceAtLeast(5))
            return defaultBt(
                bandCount = bands,
                hasPreamp = state.btEqHasPreamp,
                usesAiroha = profile.usesAirohaPeq,
            )
        }
    }
}

enum class StudioCompareSlot { A, B, BYPASS }

data class StudioHeadroomReport(
    val peakBoostDb: Double,
    val recommendedPreampDb: Float,
    val appliedPreampDb: Float,
    val isClipping: Boolean,
)

/**
 * Pure immutable Sound Studio workbench reducer: A/B RAM snapshots, Bypass,
 * bounded 20-step Undo/Redo, per-band Lock/Mute, and Auto/Manual preamp trim.
 */
data class StudioWorkbenchState(
    val draft: PeEqCodec.Profile,
    val snapshotA: PeEqCodec.Profile = draft,
    val snapshotB: PeEqCodec.Profile? = null,
    val activeSlot: StudioCompareSlot = StudioCompareSlot.A,
    val lastEditSlot: StudioCompareSlot = StudioCompareSlot.A,
    val undoStack: List<PeEqCodec.Profile> = emptyList(),
    val redoStack: List<PeEqCodec.Profile> = emptyList(),
    val lockedBands: Set<Int> = emptySet(),
    val mutedBands: Set<Int> = emptySet(),
    val manualPreampEnabled: Boolean = true,
    val manualPreampDb: Float = draft.preampDb,
) {
    val canUndo: Boolean get() = undoStack.isNotEmpty()
    val canRedo: Boolean get() = redoStack.isNotEmpty()

    fun editDraft(next: PeEqCodec.Profile, recordUndo: Boolean = true): StudioWorkbenchState {
        val nextUndo = if (recordUndo && next != draft) {
            (undoStack + draft).takeLast(MAX_UNDO_STEPS)
        } else {
            undoStack
        }
        val nextRedo = if (recordUndo && next != draft) emptyList() else redoStack
        return when (activeSlot) {
            StudioCompareSlot.A -> copy(
                draft = next,
                snapshotA = next,
                lastEditSlot = StudioCompareSlot.A,
                undoStack = nextUndo,
                redoStack = nextRedo,
            )
            StudioCompareSlot.B -> copy(
                draft = next,
                snapshotB = next,
                lastEditSlot = StudioCompareSlot.B,
                undoStack = nextUndo,
                redoStack = nextRedo,
            )
            StudioCompareSlot.BYPASS -> {
                val target = if (lastEditSlot == StudioCompareSlot.B) StudioCompareSlot.B else StudioCompareSlot.A
                if (target == StudioCompareSlot.B) {
                    copy(
                        draft = next,
                        snapshotB = next,
                        activeSlot = StudioCompareSlot.B,
                        lastEditSlot = StudioCompareSlot.B,
                        undoStack = nextUndo,
                        redoStack = nextRedo,
                    )
                } else {
                    copy(
                        draft = next,
                        snapshotA = next,
                        activeSlot = StudioCompareSlot.A,
                        lastEditSlot = StudioCompareSlot.A,
                        undoStack = nextUndo,
                        redoStack = nextRedo,
                    )
                }
            }
        }
    }

    fun undo(): StudioWorkbenchState {
        if (undoStack.isEmpty()) return this
        val prev = undoStack.last()
        val effectiveSlot = if (activeSlot == StudioCompareSlot.BYPASS) lastEditSlot else activeSlot
        return copy(
            draft = prev,
            activeSlot = effectiveSlot,
            snapshotA = if (effectiveSlot == StudioCompareSlot.A) prev else snapshotA,
            snapshotB = if (effectiveSlot == StudioCompareSlot.B) prev else snapshotB,
            undoStack = undoStack.dropLast(1),
            redoStack = (redoStack + draft).takeLast(MAX_UNDO_STEPS),
        )
    }

    fun redo(): StudioWorkbenchState {
        if (redoStack.isEmpty()) return this
        val next = redoStack.last()
        val effectiveSlot = if (activeSlot == StudioCompareSlot.BYPASS) lastEditSlot else activeSlot
        return copy(
            draft = next,
            activeSlot = effectiveSlot,
            snapshotA = if (effectiveSlot == StudioCompareSlot.A) next else snapshotA,
            snapshotB = if (effectiveSlot == StudioCompareSlot.B) next else snapshotB,
            undoStack = (undoStack + draft).takeLast(MAX_UNDO_STEPS),
            redoStack = redoStack.dropLast(1),
        )
    }

    fun switchSlot(target: StudioCompareSlot): StudioWorkbenchState {
        if (target == activeSlot) return this
        return when (target) {
            StudioCompareSlot.A -> copy(
                activeSlot = StudioCompareSlot.A,
                lastEditSlot = StudioCompareSlot.A,
                draft = snapshotA,
            )
            StudioCompareSlot.B -> {
                val b = snapshotB ?: draft
                copy(
                    activeSlot = StudioCompareSlot.B,
                    lastEditSlot = StudioCompareSlot.B,
                    snapshotB = b,
                    draft = b,
                )
            }
            StudioCompareSlot.BYPASS -> copy(
                activeSlot = StudioCompareSlot.BYPASS,
            )
        }
    }

    fun copyActiveToOtherSlot(): StudioWorkbenchState = when (activeSlot) {
        StudioCompareSlot.A -> copy(snapshotB = draft)
        StudioCompareSlot.B -> copy(snapshotA = draft)
        StudioCompareSlot.BYPASS -> this
    }

    fun toggleBandLock(index: Int): StudioWorkbenchState =
        copy(lockedBands = if (index in lockedBands) lockedBands - index else lockedBands + index)

    fun toggleBandMute(index: Int): StudioWorkbenchState =
        copy(mutedBands = if (index in mutedBands) mutedBands - index else mutedBands + index)

    fun activeAuditionProfile(contract: DspHardwareContract): Pair<PeEqCodec.Profile, StudioHeadroomReport> {
        if (activeSlot == StudioCompareSlot.BYPASS) {
            val flat = PeEqCodec.defaultPreviewProfile(draft.bands.size.coerceAtLeast(contract.bandCount.coerceAtLeast(1)))
            return flat to StudioHeadroomReport(0.0, 0f, 0f, false)
        }
        val bandsWithMutes = draft.bands.mapIndexed { idx, b ->
            if (idx in mutedBands) b.copy(gainDb = 0f, filterType = PeEqCodec.FilterType.PEAKING) else b
        }
        val effectivePreamp = if (manualPreampEnabled && contract.supportsPreamp) manualPreampDb else null
        return StudioDspEngine.finalizeWithHeadroom(
            bands = bandsWithMutes,
            contract = contract,
            manualPreampDb = effectivePreamp,
        )
    }

    companion object {
        const val MAX_UNDO_STEPS = 20
    }
}

/**
 * Pure-JVM high-precision DSP solver, composite band-reduction refitter,
 * dense sample-rate-aware headroom scanner, and residual RMSE calculator.
 */
object StudioDspEngine {

    private val GRID_256: DoubleArray = DoubleArray(256) { i ->
        20.0 * 1000.0.pow(i / 255.0)
    }

    private data class TrigPoint(
        val cw: Double,
        val cw2: Double,
        val sw: Double,
        val sw2: Double,
    )

    private fun makeTrigTable(freqs: DoubleArray, sampleRateHz: Double): Array<TrigPoint> =
        Array(freqs.size) { i ->
            val w = 2.0 * PI * freqs[i] / sampleRateHz
            TrigPoint(cos(w), cos(2.0 * w), sin(w), sin(2.0 * w))
        }

    private fun singleBandResponse(
        freq: Double,
        gainDb: Double,
        q: Double,
        filterType: PeEqCodec.FilterType,
        trig: Array<TrigPoint>,
        sampleRateHz: Double,
    ): DoubleArray {
        val out = DoubleArray(trig.size)
        val g = gainDb.coerceIn(-12.0, 12.0)
        val isPass = filterType == PeEqCodec.FilterType.LOW_PASS || filterType == PeEqCodec.FilterType.HIGH_PASS
        if (!isPass && abs(g) < 1e-4) return out

        val a = 10.0.pow(g / 40.0)
        val w0 = 2.0 * PI * freq.coerceIn(20.0, minOf(20000.0, sampleRateHz * 0.48)) / sampleRateHz
        val cosW0 = cos(w0)
        val sinW0 = sin(w0)
        val qSafe = q.coerceIn(0.2, 12.0)
        val alpha = sinW0 / (2.0 * qSafe)

        val b0: Double
        val b1: Double
        val b2: Double
        val a0: Double
        val a1: Double
        val a2: Double
        when (filterType) {
            PeEqCodec.FilterType.PEAKING -> {
                b0 = 1.0 + alpha * a
                b1 = -2.0 * cosW0
                b2 = 1.0 - alpha * a
                a0 = 1.0 + alpha / a
                a1 = -2.0 * cosW0
                a2 = 1.0 - alpha / a
            }
            PeEqCodec.FilterType.LOW_SHELF -> {
                val twoSqrtAAlpha = 2.0 * sqrt(a) * alpha
                b0 = a * ((a + 1.0) - (a - 1.0) * cosW0 + twoSqrtAAlpha)
                b1 = 2.0 * a * ((a - 1.0) - (a + 1.0) * cosW0)
                b2 = a * ((a + 1.0) - (a - 1.0) * cosW0 - twoSqrtAAlpha)
                a0 = (a + 1.0) + (a - 1.0) * cosW0 + twoSqrtAAlpha
                a1 = -2.0 * ((a - 1.0) + (a + 1.0) * cosW0)
                a2 = (a + 1.0) + (a - 1.0) * cosW0 - twoSqrtAAlpha
            }
            PeEqCodec.FilterType.HIGH_SHELF -> {
                val twoSqrtAAlpha = 2.0 * sqrt(a) * alpha
                b0 = a * ((a + 1.0) + (a - 1.0) * cosW0 + twoSqrtAAlpha)
                b1 = -2.0 * a * ((a - 1.0) + (a + 1.0) * cosW0)
                b2 = a * ((a + 1.0) + (a - 1.0) * cosW0 - twoSqrtAAlpha)
                a0 = (a + 1.0) - (a - 1.0) * cosW0 + twoSqrtAAlpha
                a1 = 2.0 * ((a - 1.0) - (a + 1.0) * cosW0)
                a2 = (a + 1.0) - (a - 1.0) * cosW0 - twoSqrtAAlpha
            }
            PeEqCodec.FilterType.LOW_PASS -> {
                b0 = (1.0 - cosW0) / 2.0
                b1 = 1.0 - cosW0
                b2 = (1.0 - cosW0) / 2.0
                a0 = 1.0 + alpha
                a1 = -2.0 * cosW0
                a2 = 1.0 - alpha
            }
            PeEqCodec.FilterType.HIGH_PASS -> {
                b0 = (1.0 + cosW0) / 2.0
                b1 = -(1.0 + cosW0)
                b2 = (1.0 + cosW0) / 2.0
                a0 = 1.0 + alpha
                a1 = -2.0 * cosW0
                a2 = 1.0 - alpha
            }
        }

        for (i in trig.indices) {
            val t = trig[i]
            val nr = b0 + b1 * t.cw + b2 * t.cw2
            val ni = -(b1 * t.sw + b2 * t.sw2)
            val dr = a0 + a1 * t.cw + a2 * t.cw2
            val di = -(a1 * t.sw + a2 * t.sw2)
            val mag = sqrt(nr * nr + ni * ni) / sqrt((dr * dr + di * di).coerceAtLeast(1e-12))
            out[i] = 20.0 * log10(mag.coerceAtLeast(1e-6))
        }
        return out
    }

    /**
     * High-precision peak gain scanner: 256 log-spaced points across 20 Hz–20 kHz
     * augmented with all positive-gain band centers plus local refinement around the top peak,
     * evaluated at the actual hardware sample rate (48 kHz or 96 kHz).
     */
    fun computePeakBoostDb(bands: List<PeEqCodec.Band>, sampleRateHz: Double = 48000.0): Double {
        val safeFs = if (sampleRateHz.isFinite()) sampleRateHz.coerceIn(8000.0, 384000.0) else 48000.0
        val probe = PeEqCodec.Profile(0f, bands)
        var peak = 0.0
        var peakHz = 1000.0

        for (hz in GRID_256) {
            val db = PeEqCodec.magnitudeDb(probe, hz, safeFs)
            if (db.isFinite() && db > peak) {
                peak = db
                peakHz = hz
            }
        }
        for (band in bands) {
            if (band.gainDb.isFinite() && band.gainDb > 0.05f) {
                val f = band.freq.coerceIn(20, 20000).toDouble()
                val db = PeEqCodec.magnitudeDb(probe, f, safeFs)
                if (db.isFinite() && db > peak) {
                    peak = db
                    peakHz = f
                }
            }
        }
        // Fine local refinement around the strongest peak (+/- 2% in 7 steps)
        if (peak > 0.05) {
            for (step in -3..3) {
                val hz = (peakHz * (1.0 + step * 0.006)).coerceIn(20.0, 20000.0)
                val db = PeEqCodec.magnitudeDb(probe, hz, safeFs)
                if (db.isFinite() && db > peak) peak = db
            }
        }
        return peak
    }

    fun computeRecommendedPreampDb(bands: List<PeEqCodec.Band>, sampleRateHz: Double = 48000.0): Float {
        val peak = computePeakBoostDb(bands, sampleRateHz)
        val raw = if (peak > 0.05) -peak.toFloat() else 0f
        return ((raw * 10f).roundToInt() / 10f).coerceIn(-12f, 0f)
    }

    fun finalizeWithHeadroom(
        bands: List<PeEqCodec.Band>,
        contract: DspHardwareContract,
        manualPreampDb: Float? = null,
    ): Pair<PeEqCodec.Profile, StudioHeadroomReport> {
        val safeBands = bands.map { sanitizeBand(it, contract) }
        val peak = computePeakBoostDb(safeBands, contract.sampleRateHz)
        val recPreamp = if (peak > 0.05) {
            (((-peak.toFloat()) * 10f).roundToInt() / 10f).coerceIn(-12f, 0f)
        } else {
            0f
        }
        val appliedPreamp = when {
            !contract.supportsPreamp -> 0f
            manualPreampDb != null && manualPreampDb.isFinite() ->
                ((manualPreampDb * 10f).roundToInt() / 10f).coerceIn(-12f, 12f)
            else -> recPreamp
        }
        val clipping = contract.supportsPreamp && (peak + appliedPreamp > 0.15)
        val profile = PeEqCodec.Profile(preampDb = appliedPreamp, bands = safeBands)
        return profile to StudioHeadroomReport(
            peakBoostDb = peak,
            recommendedPreampDb = recPreamp,
            appliedPreampDb = appliedPreamp,
            isClipping = clipping,
        )
    }

    private fun sanitizeBand(band: PeEqCodec.Band, contract: DspHardwareContract): PeEqCodec.Band {
        val ft = if (band.filterType in contract.supportedFilterTypes) {
            band.filterType
        } else {
            PeEqCodec.FilterType.PEAKING
        }
        return PeEqCodec.Band(
            freq = band.freq.coerceIn(20, 20000),
            gainDb = if (band.gainDb.isFinite()) band.gainDb.coerceIn(-12f, 12f) else 0f,
            q = if (band.q.isFinite()) band.q.coerceIn(0.2f, 12f) else 0.707f,
            filterType = ft,
        )
    }

    /**
     * Weighted residual RMSE (dB) between `(originalAt + profile)` and `targetAt`
     * across 64 log-spaced points 25 Hz–15 kHz (weighted 1.5x in 40 Hz–8 kHz).
     */
    fun computeResidualRmseDb(
        profile: PeEqCodec.Profile,
        originalAt: (Double) -> Double,
        targetAt: (Double) -> Double,
        sampleRateHz: Double = 48000.0,
    ): Double {
        val probe = PeEqCodec.Profile(0f, profile.bands)
        var wSq = 0.0
        var wSum = 0.0
        val n = 64
        for (i in 0 until n) {
            val f = 25.0 * 600.0.pow(i.toDouble() / (n - 1))
            val desired = (targetAt(f) - originalAt(f)).coerceIn(-12.0, 10.0)
            val pred = PeEqCodec.magnitudeDb(probe, f, sampleRateHz)
            val err = pred - desired
            val w = if (f in 40.0..8000.0) 1.5 else 0.6
            wSq += w * err * err
            wSum += w
        }
        return sqrt(wSq / wSum.coerceAtLeast(1e-9))
    }

    /**
     * Hardware-contract-aware composite PEQ solver (3–32 bands):
     * - Shelf + peaking initialization when supported by hardware (`contract.allowsShelves`)
     * - Greedy residual peak placement for remaining bands
     * - Respects `lockedBands` (never mutates user-locked bands)
     * - Multi-scale continuous coordinate refinement with >6 kHz coupler-resonance Q guard
     * - Strict wire safety clamping (±12 dB, 20 Hz–20 kHz, Q 0.2–12.0)
     */
    fun solveCompositeEq(
        originalAt: (Double) -> Double,
        targetAt: (Double) -> Double,
        contract: DspHardwareContract,
        lockedBands: Map<Int, PeEqCodec.Band> = emptyMap(),
    ): PeEqCodec.Profile {
        val count = contract.bandCount.coerceIn(3, PeEqCodec.MAX_BANDS)
        val nPts = if (count > 10) 128 else 64
        val testFreqs = DoubleArray(nPts) { i -> 25.0 * 600.0.pow(i.toDouble() / (nPts - 1)) }
        val trig = makeTrigTable(testFreqs, contract.sampleRateHz)
        val desired = DoubleArray(nPts) { i ->
            val raw = targetAt(testFreqs[i]) - originalAt(testFreqs[i])
            if (raw.isFinite()) raw.coerceIn(-12.0, 10.0) else 0.0
        }
        val weights = DoubleArray(nPts) { i ->
            val f = testFreqs[i]
            when {
                f in 40.0..6000.0 -> 1.5
                f in 6000.0..8000.0 -> 1.1
                else -> 0.55
            }
        }

        // Mutable working arrays
        val freqs = DoubleArray(count)
        val gains = DoubleArray(count)
        val qs = DoubleArray(count)
        val types = Array(count) { PeEqCodec.FilterType.PEAKING }
        val isLocked = BooleanArray(count)

        val residual = desired.copyOf()
        for ((idx, b) in lockedBands) {
            if (idx in 0 until count) {
                val clean = sanitizeBand(b, contract)
                freqs[idx] = clean.freq.toDouble()
                gains[idx] = clean.gainDb.toDouble()
                qs[idx] = clean.q.toDouble()
                types[idx] = clean.filterType
                isLocked[idx] = true
                val c = singleBandResponse(freqs[idx], gains[idx], qs[idx], types[idx], trig, contract.sampleRateHz)
                for (k in 0 until nPts) residual[k] -= c[k]
            }
        }

        val freeIndices = (0 until count).filter { !isLocked[it] }
        var cursor = 0

        if (contract.allowsShelves && freeIndices.size >= 5) {
            // Low Shelf on first free slot
            val lsIdx = freeIndices[cursor++]
            var lowSum = 0.0; var lowN = 0
            var midSum = 0.0; var midN = 0
            for (k in 0 until nPts) {
                if (testFreqs[k] <= 90.0) { lowSum += residual[k]; lowN++ }
                if (testFreqs[k] in 250.0..500.0) { midSum += residual[k]; midN++ }
            }
            val lsG = ((lowSum / lowN.coerceAtLeast(1)) - (midSum / midN.coerceAtLeast(1))).coerceIn(-10.0, 8.0)
            freqs[lsIdx] = 105.0
            gains[lsIdx] = lsG
            qs[lsIdx] = 0.707
            types[lsIdx] = PeEqCodec.FilterType.LOW_SHELF
            val cLs = singleBandResponse(freqs[lsIdx], gains[lsIdx], qs[lsIdx], types[lsIdx], trig, contract.sampleRateHz)
            for (k in 0 until nPts) residual[k] -= cLs[k]

            // High Shelf on second free slot
            val hsIdx = freeIndices[cursor++]
            var hiSum = 0.0; var hiN = 0
            var upSum = 0.0; var upN = 0
            for (k in 0 until nPts) {
                if (testFreqs[k] >= 8000.0) { hiSum += residual[k]; hiN++ }
                if (testFreqs[k] in 1000.0..3000.0) { upSum += residual[k]; upN++ }
            }
            val hsG = ((hiSum / hiN.coerceAtLeast(1)) - (upSum / upN.coerceAtLeast(1))).coerceIn(-10.0, 8.0)
            freqs[hsIdx] = 7500.0
            gains[hsIdx] = hsG
            qs[hsIdx] = 0.707
            types[hsIdx] = PeEqCodec.FilterType.HIGH_SHELF
            val cHs = singleBandResponse(freqs[hsIdx], gains[hsIdx], qs[hsIdx], types[hsIdx], trig, contract.sampleRateHz)
            for (k in 0 until nPts) residual[k] -= cHs[k]
        }

        while (cursor < freeIndices.size) {
            val idx = freeIndices[cursor++]
            var bestK = 0
            var bestScore = -1.0
            for (k in 0 until nPts) {
                val score = weights[k] * abs(residual[k])
                if (score > bestScore) {
                    bestScore = score
                    bestK = k
                }
            }
            val pkF = testFreqs[bestK].coerceIn(30.0, 14000.0)
            val pkG = residual[bestK].coerceIn(-10.0, 8.0)
            val half = 0.5 * abs(pkG)
            var lIdx = bestK
            while (lIdx > 0 && abs(residual[lIdx]) > half && residual[lIdx] * pkG > 0.0) lIdx--
            var rIdx = bestK
            while (rIdx < nPts - 1 && abs(residual[rIdx]) > half && residual[rIdx] * pkG > 0.0) rIdx++
            val octBw = log2(testFreqs[rIdx] / testFreqs[lIdx].coerceAtLeast(20.0)).coerceAtLeast(0.25)
            val maxQ = if (pkF > 6000.0) 3.5 else 6.0
            val estQ = (1.4 / octBw).coerceIn(0.5, maxQ)

            freqs[idx] = pkF
            gains[idx] = pkG
            qs[idx] = estQ
            types[idx] = PeEqCodec.FilterType.PEAKING
            val c = singleBandResponse(pkF, pkG, estQ, types[idx], trig, contract.sampleRateHz)
            for (k in 0 until nPts) residual[k] -= c[k]
        }

        // Precompute per-band and total curves
        val bandCurves = Array(count) { i ->
            singleBandResponse(freqs[i], gains[i], qs[i], types[i], trig, contract.sampleRateHz)
        }
        val total = DoubleArray(nPts) { k ->
            var s = 0.0
            for (i in 0 until count) s += bandCurves[i][k]
            s
        }

        fun evalLoss(tot: DoubleArray): Double {
            var sum = 0.0
            for (k in 0 until nPts) {
                val err = tot[k] - desired[k]
                sum += weights[k] * err * err
            }
            return sum
        }

        var bestLoss = evalLoss(total)
        val baseOther = DoubleArray(nPts)
        val candTotal = DoubleArray(nPts)

        data class Scale(val gSteps: DoubleArray, val fMuls: DoubleArray, val qMuls: DoubleArray, val passes: Int)
        val schedules = listOf(
            Scale(doubleArrayOf(1.5, 0.6), doubleArrayOf(1.28, 1.12), doubleArrayOf(1.35, 1.15), 3),
            Scale(doubleArrayOf(0.4, 0.15), doubleArrayOf(1.08, 1.03), doubleArrayOf(1.12, 1.05), 3),
            Scale(doubleArrayOf(0.1), doubleArrayOf(1.015), doubleArrayOf(1.03), 2),
        )

        for (sc in schedules) {
            for (pass in 0 until sc.passes) {
                var improved = false
                for (i in freeIndices) {
                    for (k in 0 until nPts) baseOther[k] = total[k] - bandCurves[i][k]
                    val ft = types[i]
                    val fLo = when (ft) {
                        PeEqCodec.FilterType.LOW_SHELF -> 35.0
                        PeEqCodec.FilterType.HIGH_SHELF -> 3000.0
                        else -> 25.0
                    }
                    val fHi = when (ft) {
                        PeEqCodec.FilterType.LOW_SHELF -> 350.0
                        PeEqCodec.FilterType.HIGH_SHELF -> 14000.0
                        else -> 14500.0
                    }
                    val qLo = if (ft == PeEqCodec.FilterType.PEAKING) 0.4 else 0.45
                    val qHi = when {
                        ft != PeEqCodec.FilterType.PEAKING -> 1.4
                        freqs[i] > 6000.0 -> 3.5 // >6 kHz coupler-resonance Q guard
                        else -> 7.0
                    }

                    // Gain search
                    for (step in sc.gSteps) {
                        for (sign in doubleArrayOf(-1.0, 1.0)) {
                            val ng = (gains[i] + sign * step).coerceIn(-12.0, 10.0)
                            val c = singleBandResponse(freqs[i], ng, qs[i], ft, trig, contract.sampleRateHz)
                            for (k in 0 until nPts) candTotal[k] = baseOther[k] + c[k]
                            val l = evalLoss(candTotal)
                            if (l + 1e-5 < bestLoss) {
                                bestLoss = l
                                gains[i] = ng
                                bandCurves[i] = c
                                candTotal.copyInto(total)
                                improved = true
                            }
                        }
                    }
                    // Frequency search
                    for (mul in sc.fMuls) {
                        for (factor in doubleArrayOf(1.0 / mul, mul)) {
                            val nf = (freqs[i] * factor).coerceIn(fLo, fHi)
                            val maxQForF = if (ft == PeEqCodec.FilterType.PEAKING && nf > 6000.0) minOf(qs[i], 3.5) else qs[i]
                            val c = singleBandResponse(nf, gains[i], maxQForF, ft, trig, contract.sampleRateHz)
                            for (k in 0 until nPts) candTotal[k] = baseOther[k] + c[k]
                            val l = evalLoss(candTotal)
                            if (l + 1e-5 < bestLoss) {
                                bestLoss = l
                                freqs[i] = nf
                                qs[i] = maxQForF
                                bandCurves[i] = c
                                candTotal.copyInto(total)
                                improved = true
                            }
                        }
                    }
                    // Q search
                    for (mul in sc.qMuls) {
                        for (factor in doubleArrayOf(1.0 / mul, mul)) {
                            val nq = (qs[i] * factor).coerceIn(qLo, qHi)
                            val c = singleBandResponse(freqs[i], gains[i], nq, ft, trig, contract.sampleRateHz)
                            for (k in 0 until nPts) candTotal[k] = baseOther[k] + c[k]
                            val l = evalLoss(candTotal)
                            if (l + 1e-5 < bestLoss) {
                                bestLoss = l
                                qs[i] = nq
                                bandCurves[i] = c
                                candTotal.copyInto(total)
                                improved = true
                            }
                        }
                    }
                }
                if (!improved) break
            }
        }

        val solvedBands = List(count) { i ->
            val qRounded = ((qs[i] * 100.0).roundToInt() / 100.0).toFloat().coerceIn(0.2f, 12f)
            val gRounded = ((gains[i] * 10.0).roundToInt() / 10.0).toFloat().coerceIn(-12f, 12f)
            PeEqCodec.Band(
                freq = freqs[i].roundToInt().coerceIn(20, 20000),
                gainDb = gRounded,
                q = qRounded,
                filterType = types[i],
            )
        }

        // Preserve locked band indices in place; sort free bands ascending by frequency if none locked
        val ordered = if (lockedBands.isEmpty()) solvedBands.sortedBy { it.freq } else solvedBands
        return finalizeWithHeadroom(ordered, contract).first
    }

    /**
     * Compiles any arbitrary PEQ profile to fit [contract] without losing tonal shape:
     * - If `source` has more bands than `contract.bandCount` OR uses unsupported filter types,
     *   performs composite transfer-function re-fitting instead of heuristic band dropping.
     * - If `source` has fewer bands, pads with neutral 0 dB bands cleanly.
     */
    fun compileProfileToContract(
        source: PeEqCodec.Profile,
        contract: DspHardwareContract,
    ): PeEqCodec.Profile {
        val targetCount = contract.bandCount.coerceIn(1, PeEqCodec.MAX_BANDS)
        val hasUnsupportedFilter = source.bands.any { it.filterType !in contract.supportedFilterTypes }
        if (source.bands.size > targetCount || hasUnsupportedFilter) {
            val probe = PeEqCodec.Profile(0f, source.bands)
            return solveCompositeEq(
                originalAt = { 0.0 },
                targetAt = { f -> PeEqCodec.magnitudeDb(probe, f, contract.sampleRateHz) },
                contract = contract,
            )
        }
        val padded = PeEqCodec.fitBandCount(source, targetCount)
        return finalizeWithHeadroom(padded.bands, contract).first
    }
}

/**
 * Pure-JVM Adaptive 6-Step Binary A/B ("Option 1 vs Option 2") Phoropter Engine.
 *
 * Eliminates both order bias (randomizes Option 1 vs Option 2 per round) and
 * loudness bias (matches IEC 61672 A-weighted pink-noise loudness to <= 0.10 dB
 * with a shared zero-clipping headroom ceiling).
 */
object BlindPhoropterEngine {

    private val PINK_GRID: DoubleArray = DoubleArray(192) { i ->
        20.0 * 1000.0.pow(i / 191.0)
    }

    private val A_WEIGHT_SQ: DoubleArray = DoubleArray(PINK_GRID.size) { i ->
        val f = PINK_GRID[i]
        val f2 = f * f
        val num = (12194.0 * 12194.0) * (f2 * f2)
        val den = (f2 + 20.6 * 20.6) *
            sqrt((f2 + 107.7 * 107.7) * (f2 + 737.9 * 737.9)) *
            (f2 + 12194.0 * 12194.0)
        val ra = (num / den) / 0.79432823
        ra * ra
    }

    private val A_WEIGHT_SUM: Double = A_WEIGHT_SQ.sum()

    fun aWeightedPinkLoudnessDb(profile: PeEqCodec.Profile, sampleRateHz: Double = 48000.0): Double {
        var power = 0.0
        for (i in PINK_GRID.indices) {
            val db = PeEqCodec.magnitudeDb(profile, PINK_GRID[i], sampleRateHz)
            power += A_WEIGHT_SQ[i] * 10.0.pow(db / 10.0)
        }
        return 10.0 * log10((power / A_WEIGHT_SUM).coerceAtLeast(1e-12))
    }

    /**
     * Loudness-matches a pair of candidate profiles to identical A-weighted loudness
     * with a shared non-clipping headroom ceiling (zero clipping on both).
     */
    fun loudnessMatchPair(
        first: PeEqCodec.Profile,
        second: PeEqCodec.Profile,
        sampleRateHz: Double = 48000.0,
    ): Pair<PeEqCodec.Profile, PeEqCodec.Profile> {
        val fZero = PeEqCodec.Profile(0f, first.bands)
        val sZero = PeEqCodec.Profile(0f, second.bands)
        val l1 = aWeightedPinkLoudnessDb(fZero, sampleRateHz)
        val l2 = aWeightedPinkLoudnessDb(sZero, sampleRateHz)
        val pk1 = StudioDspEngine.computePeakBoostDb(fZero.bands, sampleRateHz)
        val pk2 = StudioDspEngine.computePeakBoostDb(sZero.bands, sampleRateHz)

        val off1 = -l1
        val off2 = -l2
        val worstPeak = maxOf(pk1 + off1, pk2 + off2, 0.0)
        val commonTrim = -worstPeak
        val p1 = (((off1 + commonTrim) * 10.0).roundToInt() / 10.0).toFloat().coerceIn(-12f, 0f)
        val p2 = (((off2 + commonTrim) * 10.0).roundToInt() / 10.0).toFloat().coerceIn(-12f, 0f)
        return first.copy(preampDb = p1) to second.copy(preampDb = p2)
    }

    @Immutable
    data class TonalVector(
        val subBassDb: Float = 0f,   // ~55 Hz low-shelf / sub weight
        val midBassDb: Float = 0f,   // ~180 Hz warmth / body
        val vocalDb: Float = 0f,     // ~2.4 kHz pinna / vocal presence
        val trebleDb: Float = 0f,    // ~8.5 kHz air / sparkle
    )

    @Immutable
    data class RoundPair(
        val roundIndex: Int, // 0..5
        val axisKey: String, // "sub_bass", "warmth", "vocals", "treble"
        val option1Vector: TonalVector,
        val option2Vector: TonalVector,
        val option1Profile: PeEqCodec.Profile,
        val option2Profile: PeEqCodec.Profile,
        val swapped: Boolean,
    )

    @Immutable
    data class SessionState(
        val contract: DspHardwareContract,
        val currentRound: Int = 0, // 0..5 active, 6 = finished
        val vector: TonalVector = TonalVector(),
        val history: List<TonalVector> = emptyList(),
        val swaps: List<Boolean>,
    ) {
        val isComplete: Boolean get() = currentRound >= TOTAL_ROUNDS

        fun activeRoundPair(): RoundPair {
            val r = currentRound.coerceIn(0, TOTAL_ROUNDS - 1)
            val (axisKey, lowVec, highVec) = when (r) {
                0 -> Triple("sub_bass", vector.copy(subBassDb = -1.5f), vector.copy(subBassDb = 3.5f))
                1 -> {
                    val center = vector.subBassDb
                    Triple(
                        "sub_bass",
                        vector.copy(subBassDb = (center - 1.5f).coerceIn(-4f, 6f)),
                        vector.copy(subBassDb = (center + 1.5f).coerceIn(-4f, 6f)),
                    )
                }
                2 -> Triple("warmth", vector.copy(midBassDb = -1.8f), vector.copy(midBassDb = 1.8f))
                3 -> Triple("vocals", vector.copy(vocalDb = -1.5f), vector.copy(vocalDb = 2.2f))
                4 -> Triple("treble", vector.copy(trebleDb = -2.0f), vector.copy(trebleDb = 2.5f))
                else -> {
                    val center = vector.trebleDb
                    Triple(
                        "treble",
                        vector.copy(trebleDb = (center - 1.2f).coerceIn(-4f, 5f)),
                        vector.copy(trebleDb = (center + 1.2f).coerceIn(-4f, 5f)),
                    )
                }
            }
            val swapped = swaps.getOrElse(r) { false }
            val v1 = if (swapped) highVec else lowVec
            val v2 = if (swapped) lowVec else highVec
            val raw1 = vectorToProfile(v1, contract)
            val raw2 = vectorToProfile(v2, contract)
            val (p1, p2) = loudnessMatchPair(raw1, raw2, contract.sampleRateHz)
            return RoundPair(
                roundIndex = r,
                axisKey = axisKey,
                option1Vector = v1,
                option2Vector = v2,
                option1Profile = p1,
                option2Profile = p2,
                swapped = swapped,
            )
        }

        fun pickOption(optionIndex: Int): SessionState {
            if (isComplete) return this
            val pair = activeRoundPair()
            val winner = if (optionIndex == 0) pair.option1Vector else pair.option2Vector
            return copy(
                currentRound = currentRound + 1,
                vector = winner,
                history = history + vector,
            )
        }

        fun stepBack(): SessionState {
            if (currentRound <= 0 || history.isEmpty()) return this
            return copy(
                currentRound = currentRound - 1,
                vector = history.last(),
                history = history.dropLast(1),
            )
        }

        fun buildFinalProfile(): PeEqCodec.Profile = vectorToProfile(vector, contract)

        fun summaryDescriptor(): String {
            val bass = when {
                vector.subBassDb >= 2.5f -> "Full Bass"
                vector.subBassDb <= -1.0f -> "Lean Bass"
                else -> "Balanced Bass"
            }
            val mids = when {
                vector.vocalDb >= 1.0f -> "Forward Vocals"
                vector.vocalDb <= -0.8f -> "Relaxed Vocals"
                else -> "Neutral Mids"
            }
            val treble = when {
                vector.trebleDb >= 1.5f -> "Airy Treble"
                vector.trebleDb <= -1.0f -> "Smooth Treble"
                else -> "Balanced Treble"
            }
            return "$bass · $mids · $treble"
        }
    }

    const val TOTAL_ROUNDS = 6

    fun newSession(contract: DspHardwareContract, random: Random = Random.Default): SessionState =
        SessionState(
            contract = contract,
            swaps = List(TOTAL_ROUNDS) { random.nextBoolean() },
        )

    fun vectorToProfile(v: TonalVector, contract: DspHardwareContract): PeEqCodec.Profile {
        val count = contract.bandCount.coerceIn(5, PeEqCodec.MAX_BANDS)
        val allowShelves = contract.allowsShelves
        val core = mutableListOf(
            PeEqCodec.Band(
                freq = 75,
                gainDb = v.subBassDb.coerceIn(-6f, 6f),
                q = if (allowShelves) 0.707f else 0.8f,
                filterType = if (allowShelves) PeEqCodec.FilterType.LOW_SHELF else PeEqCodec.FilterType.PEAKING,
            ),
            PeEqCodec.Band(freq = 200, gainDb = v.midBassDb.coerceIn(-6f, 6f), q = 0.9f),
            PeEqCodec.Band(freq = 1000, gainDb = 0f, q = 1.0f),
            PeEqCodec.Band(freq = 2400, gainDb = v.vocalDb.coerceIn(-6f, 6f), q = 1.2f),
            PeEqCodec.Band(
                freq = 8500,
                gainDb = v.trebleDb.coerceIn(-6f, 6f),
                q = if (allowShelves) 0.707f else 0.9f,
                filterType = if (allowShelves) PeEqCodec.FilterType.HIGH_SHELF else PeEqCodec.FilterType.PEAKING,
            ),
        )
        // For >= 8-band devices, add subtle harmonic support bands so full band budget is utilized cleanly
        if (count >= 8) {
            core.add(PeEqCodec.Band(freq = 40, gainDb = (v.subBassDb * 0.25f).coerceIn(-3f, 3f), q = 0.9f))
            core.add(PeEqCodec.Band(freq = 4500, gainDb = (v.trebleDb * 0.35f).coerceIn(-3f, 3f), q = 1.4f))
            core.add(PeEqCodec.Band(freq = 12500, gainDb = (v.trebleDb * 0.30f).coerceIn(-3f, 3f), q = 0.9f))
        }
        val fitted = PeEqCodec.fitBandCount(PeEqCodec.Profile(0f, core.sortedBy { it.freq }), count)
        return StudioDspEngine.finalizeWithHeadroom(fitted.bands, contract).first
    }
}
