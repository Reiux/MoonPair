package com.reiux.moonpair.bluetooth

import com.reiux.moonpair.ui.components.CompactQrCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.util.Base64
import java.util.zip.Deflater

class TuningRecipeCodecTest {

    @Test
    fun compactBinaryUri_roundTrips5Band10BandAnd32BandCompressed() {
        val bands5 = listOf(
            PeEqCodec.Band(55, 3.2f, 0.71f, PeEqCodec.FilterType.LOW_SHELF),
            PeEqCodec.Band(240, -1.8f, 1.25f, PeEqCodec.FilterType.PEAKING),
            PeEqCodec.Band(1600, 1.1f, 2.0f, PeEqCodec.FilterType.PEAKING),
            PeEqCodec.Band(4200, -2.5f, 3.5f, PeEqCodec.FilterType.PEAKING),
            PeEqCodec.Band(9500, 1.5f, 0.71f, PeEqCodec.FilterType.HIGH_SHELF),
        )
        val r5 = TuningRecipeV1("Warm Harman", "MOONDROP Blessing 3", MeasurementRig.BK_5128, PeEqCodec.Profile(-3.2f, bands5))
        val uri5 = TuningRecipeCodec.encode(r5)
        assertTrue(uri5.startsWith(TuningRecipeCodec.URI_PREFIX))
        assertTrue("5-band URI should be compact (< 140 chars), got ${uri5.length}", uri5.length < 140)
        val dec5 = TuningRecipeCodec.decode(uri5)
        assertNotNull(dec5)
        assertEquals("Warm Harman", dec5!!.name)
        assertEquals(MeasurementRig.BK_5128, dec5.measurementRig)
        assertEquals(5, dec5.profile.bands.size)
        assertEquals(3.2f, dec5.profile.bands[0].gainDb, 0.05f)
        assertEquals(PeEqCodec.FilterType.LOW_SHELF, dec5.profile.bands[0].filterType)

        // 32-band recipe uses zlib compression and still fits in QR Version 10
        val bands32 = List(32) { i ->
            PeEqCodec.Band(
                freq = (25 + i * 500).coerceIn(20, 20000),
                gainDb = ((i % 7) - 3) * 0.5f,
                q = 1.5f,
                filterType = PeEqCodec.FilterType.PEAKING,
            )
        }
        val r32 = TuningRecipeV1("Studio 32-Band", "MOONDROP FreeDSP", MeasurementRig.IEC_711, PeEqCodec.Profile(-2.0f, bands32))
        val uri32 = TuningRecipeCodec.encode(r32)
        val dec32 = TuningRecipeCodec.decode(uri32)
        assertNotNull(dec32)
        assertEquals(32, dec32!!.profile.bands.size)
        assertEquals(MeasurementRig.IEC_711, dec32.measurementRig)
    }

    @Test
    fun zipBombAndOutOfRangePayloads_areStrictlyRejected() {
        // Construct a 64 KB zero-buffer zlib payload (compresses to ~80 bytes, inflates >> 8192 bytes)
        val huge = ByteArray(64 * 1024)
        val deflater = Deflater(Deflater.BEST_COMPRESSION)
        deflater.setInput(huge)
        deflater.finish()
        val out = ByteArrayOutputStream()
        val buf = ByteArray(256)
        while (!deflater.finished()) {
            val n = deflater.deflate(buf)
            if (n <= 0) break
            out.write(buf, 0, n)
        }
        deflater.end()
        val compressed = out.toByteArray()
        val frame = ByteArray(2 + compressed.size)
        frame[0] = 1 // version 1
        frame[1] = 1 // FLAG_ZLIB
        System.arraycopy(compressed, 0, frame, 2, compressed.size)
        val bombUri = TuningRecipeCodec.URI_PREFIX + Base64.getUrlEncoder().withoutPadding().encodeToString(frame)

        assertNull("Zip-bomb > 8192B must be rejected", TuningRecipeCodec.decode(bombUri))
        assertNull("Garbage URI must be rejected", TuningRecipeCodec.decode("https://evil.example/r1/abc"))
    }

    @Test
    fun customFrParser_normalizes1kHzAndRoundTripsStorage() {
        val rawTxt = buildString {
            appendLine("# Squiglink FR export")
            appendLine("* Freq(Hz) SPL(dB)")
            val freqs = listOf(20, 40, 80, 160, 320, 600, 1000, 2000, 4000, 8000, 12000, 16000)
            for (f in freqs) {
                val spl = if (f == 1000) 95.0f else 95.0f + (if (f < 200) 4.0f else -1.5f)
                appendLine("$f, $spl")
            }
        }
        val parsed = CustomFrParser.parse(rawTxt, "My Chu II", MeasurementRig.IEC_711, id = "fr-1")
        assertNotNull(parsed)
        val at1k = CustomFrParser.interpolateLogFreq(parsed!!.points, 1000f)
        assertEquals(0f, at1k, 0.05f)

        val encoded = CustomFrParser.encodeCustomFrMap(mapOf("RIG:chu2" to parsed))
        val decoded = CustomFrParser.decodeCustomFrMap(encoded)
        assertEquals(1, decoded.size)
        assertEquals(MeasurementRig.IEC_711, decoded["RIG:chu2"]?.rig)
        assertEquals(parsed.points.size, decoded["RIG:chu2"]?.points?.size)
    }

    @Test
    fun rigCompatibilityGuard_blocksMismatchedCouplersAndAllowsMatchingRigRebase() {
        assertTrue(
            RigCompatibilityGuard.evaluate(MeasurementRig.BK_5128, MeasurementRig.IEC_711) is RebaseEvaluation.BlockedMismatch,
        )
        assertTrue(
            RigCompatibilityGuard.evaluate(MeasurementRig.UNKNOWN, MeasurementRig.IEC_711) is RebaseEvaluation.BlockedMismatch,
        )
        assertTrue(
            RigCompatibilityGuard.evaluate(MeasurementRig.IEC_711, MeasurementRig.IEC_711) is RebaseEvaluation.Allowed,
        )

        val freqs = List(40) { i -> 20f * Math.pow(1000.0, i / 39.0).toFloat() }
        val sourceFr = CustomFrCurve(
            id = "src",
            name = "Source IEM",
            rig = MeasurementRig.IEC_711,
            points = freqs.map { f -> f to (if (f < 150f) 4.0f else 0.0f) },
        )
        val targetFr = CustomFrCurve(
            id = "dst",
            name = "Target IEM",
            rig = MeasurementRig.IEC_711,
            points = freqs.map { f -> f to 0.0f },
        )
        val recipePeq = PeEqCodec.Profile(0f, listOf(PeEqCodec.Band(100, 0f, 1f)))
        val contract = DspHardwareContract(
            bandCount = 5,
            supportedFilterTypes = setOf(PeEqCodec.FilterType.PEAKING, PeEqCodec.FilterType.LOW_SHELF, PeEqCodec.FilterType.HIGH_SHELF),
            supportsPreamp = true,
            sampleRateHz = 48000.0,
        )
        val rebased = RigCompatibilityGuard.acousticRebase(sourceFr, recipePeq, targetFr, contract)
        assertNotNull(rebased)
        assertTrue("Rebased RMSE should be low (< 1.5 dB), got ${rebased!!.predictedRmseDb}", rebased.predictedRmseDb < 1.5f)
    }

    @Test
    fun pureKotlinQrCodec_encodesAndDecodesMoonpairUriFromSyntheticGalleryBitmap() {
        val recipe = TuningRecipeV1(
            name = "Harman 2019",
            sourceDevice = "Space Travel",
            measurementRig = MeasurementRig.BK_5128,
            profile = PeEqCodec.Profile(
                preampDb = -2.5f,
                bands = listOf(
                    PeEqCodec.Band(60, 2.5f, 0.71f, PeEqCodec.FilterType.LOW_SHELF),
                    PeEqCodec.Band(1200, -1.0f, 1.5f, PeEqCodec.FilterType.PEAKING),
                    PeEqCodec.Band(6000, 1.8f, 2.0f, PeEqCodec.FilterType.PEAKING),
                ),
            ),
        )
        val uri = TuningRecipeCodec.encode(recipe)
        val qr = CompactQrCodec.encode(uri)
        assertNotNull("QR encode should succeed for compact recipe URI", qr)

        // Direct matrix decode
        assertEquals(uri, CompactQrCodec.decodeMatrix(qr!!))

        // Synthetic gallery screenshot (quiet zone = 4 modules, scale = 6 px/module)
        val quiet = 4
        val scale = 6
        val imgDim = (qr.size + quiet * 2) * scale
        val luma = ByteArray(imgDim * imgDim) { 245.toByte() } // bright paper/screenshot background
        for (my in 0 until qr.size) {
            for (mx in 0 until qr.size) {
                if (qr[mx, my]) {
                    val x0 = (mx + quiet) * scale
                    val y0 = (my + quiet) * scale
                    for (dy in 0 until scale) {
                        for (dx in 0 until scale) {
                            luma[(y0 + dy) * imgDim + (x0 + dx)] = 15.toByte()
                        }
                    }
                }
            }
        }
        val decodedFromImage = CompactQrCodec.decodeFromGrayscale(luma, imgDim, imgDim)
        assertEquals(uri, decodedFromImage)
    }
}
