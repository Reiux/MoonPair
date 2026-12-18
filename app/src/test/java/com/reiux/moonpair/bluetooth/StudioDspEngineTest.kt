package com.reiux.moonpair.bluetooth

import com.reiux.moonpair.network.TargetLibraryRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sqrt
import kotlin.random.Random

class StudioDspEngineTest {

    private fun interpLog(points: List<Pair<Double, Double>>, hz: Double): Double {
        if (hz <= points.first().first) return points.first().second
        if (hz >= points.last().first) return points.last().second
        val lh = ln(hz)
        for (i in 0 until points.lastIndex) {
            val (f0, y0) = points[i]
            val (f1, y1) = points[i + 1]
            if (hz in f0..f1) {
                val t = (lh - ln(f0)) / (ln(f1) - ln(f0))
                return y0 + t * (y1 - y0)
            }
        }
        return points.last().second
    }

    @Test
    fun solveCompositeEq_achievesLowRmseAcross5To32BandsAndRespectsHardwareContract() {
        val builtIns = TargetLibraryRepository.builtInReferenceTargets().associateBy { it.id }
        val harman = builtIns["builtin:harman_ie_2019"]!!.builtInPoints!!
        val jm1 = builtIns["builtin:jm1_harman"]!!.builtInPoints!!

        val origAt: (Double) -> Double = { f -> interpLog(harman, f) }
        val targAt: (Double) -> Double = { f -> interpLog(jm1, f) }

        // 5-band shelf+peaking (Space Travel 2)
        val c5 = DspHardwareContract.defaultBt(bandCount = 5)
        val p5 = StudioDspEngine.solveCompositeEq(origAt, targAt, c5)
        assertEquals(5, p5.bands.size)
        val rmse5 = StudioDspEngine.computeResidualRmseDb(p5, origAt, targAt, c5.sampleRateHz)
        assertTrue("Expected 5-band RMSE < 0.45 dB, got $rmse5", rmse5 < 0.45)

        // 32-band Echo-BP (lifts old 10-band clamp)
        val c32 = DspHardwareContract(
            bandCount = 32,
            supportedFilterTypes = DspHardwareContract.ALL_FILTERS,
            supportsPreamp = true,
            sampleRateHz = 96000.0,
        )
        val p32 = StudioDspEngine.solveCompositeEq(origAt, targAt, c32)
        assertEquals(32, p32.bands.size)
        val rmse32 = StudioDspEngine.computeResidualRmseDb(p32, origAt, targAt, c32.sampleRateHz)
        assertTrue("Expected 32-band RMSE < 0.25 dB, got $rmse32", rmse32 < 0.25)

        // Peaking-only, no-preamp contract (Jiu/CDSP) never emits shelves and keeps preamp 0
        val cJiu = DspHardwareContract(
            bandCount = 5,
            supportedFilterTypes = DspHardwareContract.PEAKING_ONLY,
            supportsPreamp = false,
            sampleRateHz = 48000.0,
        )
        val pJiu = StudioDspEngine.solveCompositeEq(origAt, targAt, cJiu)
        assertTrue(pJiu.bands.all { it.filterType == PeEqCodec.FilterType.PEAKING })
        assertEquals(0f, pJiu.preampDb, 0.001f)
    }

    @Test
    fun solveCompositeEq_preservesLockedBandsUnchanged() {
        val locked = PeEqCodec.Band(freq = 85, gainDb = 4.5f, q = 0.71f, filterType = PeEqCodec.FilterType.LOW_SHELF)
        val c5 = DspHardwareContract.defaultBt(bandCount = 5)
        val solved = StudioDspEngine.solveCompositeEq(
            originalAt = { 0.0 },
            targetAt = { f -> PeEqCodec.targetCurveDb(PeEqCodec.TargetCurve.VDSF, f) },
            contract = c5,
            lockedBands = mapOf(0 to locked),
        )
        assertEquals(locked.freq, solved.bands[0].freq)
        assertEquals(locked.gainDb, solved.bands[0].gainDb, 0.01f)
        assertEquals(locked.filterType, solved.bands[0].filterType)
    }

    @Test
    fun compileProfileToContract_10To5BandRefitOutperformsNaiveBandDrop() {
        val tenBand = PeEqCodec.Profile(
            preampDb = -4.0f,
            bands = listOf(
                PeEqCodec.Band(32, 3.8f, 0.71f, PeEqCodec.FilterType.LOW_SHELF),
                PeEqCodec.Band(68, -2.2f, 1.4f),
                PeEqCodec.Band(145, -3.6f, 0.9f),
                PeEqCodec.Band(320, -1.8f, 1.1f),
                PeEqCodec.Band(780, 1.4f, 2.0f),
                PeEqCodec.Band(1850, -2.5f, 1.8f),
                PeEqCodec.Band(3100, 3.2f, 2.4f),
                PeEqCodec.Band(5800, -4.1f, 3.5f),
                PeEqCodec.Band(8200, 2.1f, 2.8f),
                PeEqCodec.Band(11000, -2.8f, 0.71f, PeEqCodec.FilterType.HIGH_SHELF),
            ),
        )
        val srcFn: (Double) -> Double = { f -> PeEqCodec.magnitudeDb(PeEqCodec.Profile(0f, tenBand.bands), f) }
        val naive5 = PeEqCodec.Profile(0f, SquiglinkEqParser.adaptBands(tenBand.bands, 5))
        val refit5 = SquiglinkEqParser.adaptProfileToBandCount(tenBand, 5)

        val naiveRmse = StudioDspEngine.computeResidualRmseDb(naive5, { 0.0 }, srcFn)
        val refitRmse = StudioDspEngine.computeResidualRmseDb(refit5, { 0.0 }, srcFn)
        assertEquals(5, refit5.bands.size)
        assertTrue(
            "Expected composite refit ($refitRmse dB) to beat naive drop ($naiveRmse dB) by >=30%",
            refitRmse < naiveRmse * 0.70,
        )
    }

    @Test
    fun computePeakBoostDb_eliminatesHighQClippingMissesAt48kAnd96k() {
        val rng = Random(42)
        val denseTruth = DoubleArray(2048) { i -> 20.0 * 1000.0.pow(i / 2047.0) }
        for (fs in doubleArrayOf(48000.0, 96000.0)) {
            var overHalfDbMisses = 0
            repeat(100) {
                val bands = List(8) {
                    val f = (20.0 * 1000.0.pow(rng.nextDouble())).toInt().coerceIn(20, 20000)
                    val g = (rng.nextFloat() * 18f - 8f).coerceIn(-8f, 10f)
                    val q = (0.5f + rng.nextFloat() * 9.5f).coerceIn(0.5f, 10f)
                    PeEqCodec.Band(f, g, q)
                }
                val probe = PeEqCodec.Profile(0f, bands)
                var truePeak = 0.0
                for (hz in denseTruth) {
                    val db = PeEqCodec.magnitudeDb(probe, hz, fs)
                    if (db > truePeak) truePeak = db
                }
                val detected = StudioDspEngine.computePeakBoostDb(bands, fs)
                if (truePeak - detected > 0.5) overHalfDbMisses++
            }
            assertEquals("Expected 0 misses >0.5 dB at Fs=$fs", 0, overHalfDbMisses)
        }
    }

    @Test
    fun workbenchState_handlesUndoRedoAbSnapshotsMuteAndClippingWarning() {
        val base = PeEqCodec.defaultPreviewProfile(5)
        val c5 = DspHardwareContract.defaultBt(5)
        var wb = StudioWorkbenchState(draft = base)

        val edited1 = base.copy(bands = base.bands.mapIndexed { i, b -> if (i == 0) b.copy(gainDb = 4.0f) else b })
        wb = wb.editDraft(edited1)
        assertTrue(wb.canUndo)
        assertFalse(wb.canRedo)

        // Copy A -> B, switch to B, edit B independently, switch back to A
        wb = wb.copyActiveToOtherSlot().switchSlot(StudioCompareSlot.B)
        val editedB = edited1.copy(bands = edited1.bands.mapIndexed { i, b -> if (i == 4) b.copy(gainDb = -3.0f) else b })
        wb = wb.editDraft(editedB)
        assertEquals(-3.0f, wb.draft.bands[4].gainDb, 0.01f)
        wb = wb.switchSlot(StudioCompareSlot.A)
        assertEquals(0f, wb.draft.bands[4].gainDb, 0.01f)

        // Mute band 0 zeroes it during audition without losing draft value
        wb = wb.toggleBandMute(0)
        val (mutedProf, _) = wb.activeAuditionProfile(c5)
        assertEquals(0f, mutedProf.bands[0].gainDb, 0.01f)
        assertEquals(4.0f, wb.draft.bands[0].gainDb, 0.01f)

        // Unmute and enable manual preamp = 0 dB with +4 dB boost -> triggers clipping flag
        wb = wb.toggleBandMute(0).copy(manualPreampEnabled = true, manualPreampDb = 0f)
        val (_, report) = wb.activeAuditionProfile(c5)
        assertTrue(report.isClipping)

        // Undo & Redo
        wb = wb.undo()
        assertTrue(wb.canRedo)
        wb = wb.redo()
        assertFalse(wb.canRedo)

        // Bypass produces flat 0 dB profile without clobbering A or B snapshots
        val wbBypass = wb.switchSlot(StudioCompareSlot.BYPASS)
        val (bypassed, bypassReport) = wbBypass.activeAuditionProfile(c5)
        assertEquals(StudioCompareSlot.BYPASS, wbBypass.activeSlot)
        assertTrue(bypassed.bands.all { abs(it.gainDb) < 0.01f })
        assertFalse(bypassReport.isClipping)
        // Switching back to A and B preserves both snapshots intact
        val wbBackA = wbBypass.switchSlot(StudioCompareSlot.A)
        assertEquals(4.0f, wbBackA.draft.bands[0].gainDb, 0.01f)
        assertEquals(0f, wbBackA.draft.bands[4].gainDb, 0.01f)
        val wbBackB = wbBackA.switchSlot(StudioCompareSlot.BYPASS).switchSlot(StudioCompareSlot.B)
        assertEquals(4.0f, wbBackB.draft.bands[0].gainDb, 0.01f)
        assertEquals(-3.0f, wbBackB.draft.bands[4].gainDb, 0.01f)
        // Editing while in BYPASS after coming from B returns to B without clobbering A
        val wbEditFromBypass = wbBackB.switchSlot(StudioCompareSlot.BYPASS)
            .editDraft(wbBackB.draft.copy(bands = wbBackB.draft.bands.mapIndexed { i, b -> if (i == 2) b.copy(gainDb = 1.5f) else b }))
        assertEquals(StudioCompareSlot.B, wbEditFromBypass.activeSlot)
        assertEquals(0f, wbEditFromBypass.snapshotA.bands[2].gainDb, 0.01f)
        assertEquals(1.5f, wbEditFromBypass.snapshotB!!.bands[2].gainDb, 0.01f)
    }

    @Test
    fun blindPhoropter_matchesLoudnessWithinPoint15DbAndCompletesIn6Rounds() {
        val c10 = DspHardwareContract.defaultBt(bandCount = 10)
        var session = BlindPhoropterEngine.newSession(c10, Random(7))
        assertFalse(session.isComplete)
        assertTrue("Expected randomized swaps across 6 rounds", session.swaps.any { it } && session.swaps.any { !it })

        for (round in 0 until BlindPhoropterEngine.TOTAL_ROUNDS) {
            val pair = session.activeRoundPair()
            assertEquals(round, pair.roundIndex)
            assertEquals(10, pair.option1Profile.bands.size)
            assertEquals(10, pair.option2Profile.bands.size)

            val l1 = BlindPhoropterEngine.aWeightedPinkLoudnessDb(pair.option1Profile, c10.sampleRateHz)
            val l2 = BlindPhoropterEngine.aWeightedPinkLoudnessDb(pair.option2Profile, c10.sampleRateHz)
            val spread = abs(l1 - l2)
            assertTrue("Round $round loudness spread $spread dB exceeded 0.15 dB", spread <= 0.15)

            // Zero clipping on both candidates
            val pk1 = StudioDspEngine.computePeakBoostDb(pair.option1Profile.bands, c10.sampleRateHz) + pair.option1Profile.preampDb
            val pk2 = StudioDspEngine.computePeakBoostDb(pair.option2Profile.bands, c10.sampleRateHz) + pair.option2Profile.preampDb
            assertTrue("Option 1 clipped ($pk1 dB)", pk1 <= 0.15)
            assertTrue("Option 2 clipped ($pk2 dB)", pk2 <= 0.15)

            session = session.pickOption(round % 2)
        }
        assertTrue(session.isComplete)
        val finalProfile = session.buildFinalProfile()
        assertEquals(10, finalProfile.bands.size)
        assertTrue(session.summaryDescriptor().isNotBlank())

        // Step back works cleanly
        val backed = session.stepBack()
        assertEquals(5, backed.currentRound)
        assertFalse(backed.isComplete)
    }

    @Test
    fun dspHardwareContractAndPhoropterSession_areComposeImmutableToPreventStrongSkippingResets() {
        // Regression guard: without @Immutable, Compose Strong Skipping emits $stable = 8 (unstable)
        // for Set/List properties and uses changedInstance (reference equality ===), causing
        // remember(contract) or remember(session) to wipe an in-progress Audio Preference Test on
        // every preview write. $stable == 0 proves Compose Compiler compiled both as stable/immutable.
        val contractStable = DspHardwareContract::class.java.getDeclaredField("\$stable").getInt(null)
        val sessionStable = BlindPhoropterEngine.SessionState::class.java.getDeclaredField("\$stable").getInt(null)
        assertEquals("DspHardwareContract must compile as Compose stable (\$stable == 0)", 0, contractStable)
        assertEquals("BlindPhoropterEngine.SessionState must compile as Compose stable (\$stable == 0)", 0, sessionStable)

        // Freshly reconstructed contracts from identical state must be structurally equal
        val c1 = DspHardwareContract.defaultBt(bandCount = 8, hasPreamp = true, usesAiroha = false)
        val c2 = DspHardwareContract.defaultBt(bandCount = 8, hasPreamp = true, usesAiroha = false)
        assertEquals(c1, c2)
        assertEquals(c1.hashCode(), c2.hashCode())
    }

    @Test
    fun workbenchState_preservesSavedAndDefaultPreamp_andAutoTrimsOnlyWhenEnabled() {
        val c8 = DspHardwareContract.defaultBt(bandCount = 8, hasPreamp = true, usesAiroha = false)

        // Default workbench preserves 0 dB preamp on manual boost and flags clipping instead of cutting volume
        val flat = PeEqCodec.defaultPreviewProfile(8)
        val boosted = flat.copy(bands = flat.bands.mapIndexed { i, b -> if (i == 0) b.copy(gainDb = 4.0f) else b })
        val manualWb = StudioWorkbenchState(draft = flat).editDraft(boosted)
        val (manualProf, manualReport) = manualWb.activeAuditionProfile(c8)
        assertEquals(0f, manualProf.preampDb, 0.01f)
        assertTrue(manualReport.isClipping)

        // Loading a saved preset with its own preamp preserves that exact preampDb
        val savedPreset = boosted.copy(preampDb = -2.5f)
        val presetWb = StudioWorkbenchState(draft = savedPreset)
        val (presetProf, presetReport) = presetWb.activeAuditionProfile(c8)
        assertEquals(-2.5f, presetProf.preampDb, 0.01f)
        assertTrue(presetReport.isClipping)

        // Enabling Auto-Preamp (used by Auto-EQ) trims full peak headroom and clears clipping
        val autoWb = manualWb.copy(manualPreampEnabled = false)
        val (autoProf, autoReport) = autoWb.activeAuditionProfile(c8)
        assertEquals(autoReport.recommendedPreampDb, autoProf.preampDb, 0.01f)
        assertTrue(autoProf.preampDb <= -3.8f)
        assertFalse(autoReport.isClipping)
    }
}
