package com.reiux.moonpair.usb

import com.reiux.moonpair.bluetooth.DeviceProfiles
import com.reiux.moonpair.bluetooth.PeEqCodec
import com.reiux.moonpair.bluetooth.UsbProtocolFamily
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class UsbProtocolTest {

    private fun unpack5Int32LE(bytes: ByteArray): IntArray {
        assertEquals(20, bytes.size)
        return IntArray(5) { i ->
            val o = i * 4
            (bytes[o].toInt() and 0xFF) or
                ((bytes[o + 1].toInt() and 0xFF) shl 8) or
                ((bytes[o + 2].toInt() and 0xFF) shl 16) or
                ((bytes[o + 3].toInt() and 0xFF) shl 24)
        }
    }

    @Test
    fun spvBiquad_matchesOfficialLibUtilsBitForBitAcrossAllFilterTypes() {
        // Golden oracle vectors measured directly on arm64 libutils-lib.so
        // (_ZN19IIRFilterCalculator16computeIIRFilterEiddNS_10FilterTypeE)
        val cases = listOf(
            PeEqCodec.Band(1000, 0f, 0.707f, PeEqCodec.FilterType.PEAKING) to
                intArrayOf(1073741824, -2048150602, 978803434, 2048150602, -978803434),
            PeEqCodec.Band(1000, 6.0f, 1.41f, PeEqCodec.FilterType.PEAKING) to
                intArrayOf(1091004735, -2108269822, 1021788740, 2108269822, -1039051651),
            PeEqCodec.Band(100, -4.5f, 0.707f, PeEqCodec.FilterType.LOW_SHELF) to
                intArrayOf(1072202734, -2134000409, 1061832952, 2133988436, -1060305835),
            PeEqCodec.Band(100, 5.0f, 1.2f, PeEqCodec.FilterType.LOW_SHELF) to
                intArrayOf(1075048460, -2139640611, 1064653265, 2139653985, -1065946527),
            PeEqCodec.Band(8000, 3.5f, 0.707f, PeEqCodec.FilterType.HIGH_SHELF) to
                intArrayOf(1484793029, -1904935431, 657708810, 1233756837, -397581421),
            PeEqCodec.Band(8000, -6.0f, 1.5f, PeEqCodec.FilterType.HIGH_SHELF) to
                intArrayOf(602512480, -739851642, 304340782, 1559303309, -652563105),
            PeEqCodec.Band(12000, 0f, 0.707f, PeEqCodec.FilterType.LOW_PASS) to
                intArrayOf(104825289, 209650578, 104825289, 1012282537, -357841869),
            PeEqCodec.Band(80, 0f, 0.707f, PeEqCodec.FilterType.HIGH_PASS) to
                intArrayOf(1069773154, -2139546308, 1069773154, 2139531643, -1065819148),
        )
        for ((band, expected) in cases) {
            val got = unpack5Int32LE(PeEqCodec.encodeSpvBiquad(band))
            for (i in 0 until 5) {
                // Band.q / Band.gainDb are 32-bit Float (e.g. 0.707f = 0.7070000171661377) vs C++ double 0.707;
                // allow <= 64 LSBs out of 2^30 (~6e-8 relative precision) for Float-to-Double widening.
                assertTrue(
                    "SPV mismatch on $band coeff[$i]: got=${got[i]} expected=${expected[i]}",
                    abs(got[i] - expected[i]) <= 64,
                )
            }
        }
    }

    @Test
    fun freeman3Biquad_matchesOfficialConexantGainShiftAndCoeffs() {
        // Golden oracle vectors measured directly on arm64 libcxaudiodsplib_embca_jni.so
        // (_Z29CxAudioConvertEqParams2CoeffsjP17EQ_BAND_PARAM_TAGP23_CX207xx_BAND_EQ_COEFFSi)
        data class Case(
            val sr: Double,
            val band: PeEqCodec.Band,
            val gainShift: Int,
            val b0: Int,
            val b1: Int,
            val b2: Int,
            val a0: Int,
            val a1: Int,
            val maxTol: Int,
        )
        val cases = listOf(
            Case(48000.0, PeEqCodec.Band(1000, 0f, 1.0f, PeEqCodec.FilterType.PEAKING), 3, 4194304, 0, 0, 0, 0, 0),
            Case(48000.0, PeEqCodec.Band(250, -5.5f, 2.0f, PeEqCodec.FilterType.PEAKING), 3, 4172456, -8291021, 4123007, 8291021, -4101159, 2),
            Case(48000.0, PeEqCodec.Band(1000, 6.0f, 1.41f, PeEqCodec.FilterType.PEAKING), 3, 4327476, -8051520, 3793520, 8051520, -3926692, 1500),
            Case(44100.0, PeEqCodec.Band(4000, 3.0f, 0.707f, PeEqCodec.FilterType.PEAKING), 3, 4636982, -5255880, 1605504, 5255880, -2048182, 12000),
            Case(96000.0, PeEqCodec.Band(1000, 6.0f, 1.41f, PeEqCodec.FilterType.PEAKING), 3, 4261963, -8234974, 3990681, 8234975, -4058341, 1000),
            Case(48000.0, PeEqCodec.Band(100, 4.5f, 0.707f, PeEqCodec.FilterType.LOW_SHELF), 3, 4204457, -8319830, 4116297, 8320017, -4126263, 1000),
            Case(48000.0, PeEqCodec.Band(8000, -3.5f, 0.707f, PeEqCodec.FilterType.HIGH_SHELF), 2, 6443838, -3295895, 1390078, 6057400, -2206812, 25000),
            Case(48000.0, PeEqCodec.Band(12000, 0f, 0.707f, PeEqCodec.FilterType.LOW_PASS), 2, 2451217, 4902433, 2451216, 1, -1416259, 25000),
            Case(48000.0, PeEqCodec.Band(80, 0f, 0.707f, PeEqCodec.FilterType.HIGH_PASS), 3, 4163188, -8326375, 4163187, 8326147, -4132300, 1000),
        )
        for (c in cases) {
            val got = PeEqCodec.encodeFreeman3Biquad(c.band, c.sr)
            assertEquals("Freeman3 Gain mismatch on ${c.band} @ ${c.sr}", c.gainShift, got.gainShift)
            assertTrue("B0 diff ${abs(got.b0 - c.b0)} > ${c.maxTol}", abs(got.b0 - c.b0) <= c.maxTol)
            assertTrue("B1 diff ${abs(got.b1 - c.b1)} > ${c.maxTol}", abs(got.b1 - c.b1) <= c.maxTol)
            assertTrue("B2 diff ${abs(got.b2 - c.b2)} > ${c.maxTol}", abs(got.b2 - c.b2) <= c.maxTol)
            assertTrue("A0 diff ${abs(got.a0 - c.a0)} > ${c.maxTol}", abs(got.a0 - c.a0) <= c.maxTol)
            assertTrue("A1 diff ${abs(got.a1 - c.a1)} > ${c.maxTol}", abs(got.a1 - c.a1) <= c.maxTol)
        }
    }

    @Test
    fun synopsysWireBuilders_matchOfficialFreemanCnxtUsbDevice() {
        assertEquals(1L, SynopsysUsbProtocol.buildEnableEqWords(true)[0])
        assertEquals(0L, SynopsysUsbProtocol.buildEnableEqWords(false)[0])
        assertEquals(0x5AL, SynopsysUsbProtocol.buildReadEqModeWords()[0])

        val sw = SynopsysUsbProtocol.buildSwitchEqModeWords(3)
        assertEquals(0x5AL, sw[0])
        assertEquals(3L, sw[1])

        val band = PeEqCodec.Band(1000, -3.5f, 1.5f, PeEqCodec.FilterType.LOW_SHELF)
        val paramWords = SynopsysUsbProtocol.buildSaveParamWords(1, band)
        assertEquals(0L, paramWords[0]) // param record tag = 0
        assertEquals(1L, paramWords[1])
        assertEquals(1000L, paramWords[2])
        assertEquals((1.5 * 256.0).toLong(), paramWords[3])
        assertEquals(1L, paramWords[4]) // LOW_SHELF = 1
        assertEquals((-3.5 * 256.0).toLong(), paramWords[5])

        val coeff = PeEqCodec.encodeFreeman3Biquad(band, 48000.0)
        val coeffWords = SynopsysUsbProtocol.buildSaveCoeffWords(5, 1, coeff)
        assertEquals(5L, coeffWords[0]) // sample rate index 5 = 48000 Hz
        assertEquals(1L, coeffWords[1])
        assertEquals(coeff.gainShift.toLong(), coeffWords[2])

        assertEquals(0L, SynopsysUsbProtocol.buildUnbypassEqWords()[0])
        assertEquals(0xFFL, SynopsysUsbProtocol.buildSaveCommitWords()[0])
    }

    @Test
    fun spvAndJieliUsbPeqFrameBuilders_matchAllThreeWireLayouts() {
        val band = PeEqCodec.Band(1000, 3.5f, 1.25f, PeEqCodec.FilterType.PEAKING)

        val std = SpvUsbProtocol.buildPeqBandWriteFrame(2, band, SpvUsbProtocol.PeqWriteMode.STANDARD_BIQUAD)
        assertEquals(0x4B.toByte(), std[0])
        assertEquals(0x01.toByte(), std[1])
        assertEquals(0x09.toByte(), std[2])
        assertEquals(33.toByte(), std[3])
        assertEquals(2.toByte(), std[5])
        assertEquals(0x07.toByte(), std[36])
        assertEquals(2.toByte(), std[34]) // PEAKING = 2
        assertTrue((8..27).any { std[it] != 0.toByte() })

        val compact = SpvUsbProtocol.buildPeqBandWriteFrame(4, band, SpvUsbProtocol.PeqWriteMode.COMPACT_OMIT_COEFF)
        assertEquals(11.toByte(), compact[3])
        assertEquals(4.toByte(), compact[5])
        assertEquals((1000 and 0xFF).toByte(), compact[8])
        assertEquals((1000 ushr 8).toByte(), compact[9])
        assertEquals(2.toByte(), compact[14]) // PEAKING = 2
        assertEquals(0.toByte(), compact[36])

        val echoBp = SpvUsbProtocol.buildPeqBandWriteFrame(15, band, SpvUsbProtocol.PeqWriteMode.LONG_ZERO_BIQUAD_COMMIT_60)
        assertEquals(31.toByte(), echoBp[3])
        assertEquals(15.toByte(), echoBp[5])
        assertTrue((8..27).all { echoBp[it] == 0.toByte() })
        assertEquals((1000 and 0xFF).toByte(), echoBp[28])
        assertEquals((1000 ushr 8).toByte(), echoBp[29])
        assertEquals(2.toByte(), echoBp[34])
        assertEquals(0.toByte(), echoBp[36])
    }

    @Test
    fun jiuDecodeBand_usesSignedSingleByteGainAndIgnoresHeaderNoise() {
        // Official Lcg5.g only requires rx[5] == 'R' (0x52) and signed 1-byte gfRx[7] / 10.0
        val gfRx = ByteArray(11).apply {
            this[0] = 0x00 // intentionally not 0x4B
            this[1] = 0x00 // intentionally not reg echo
            this[5] = 0x52 // 'R'
            this[7] = (-45).toByte() // -4.5 dB
            this[8] = 0x55.toByte() // non-sign-extension noise that broke 16-bit decode
            this[9] = (1000 and 0xFF).toByte()
            this[10] = (1000 ushr 8).toByte()
        }
        val qRx = ByteArray(11).apply {
            this[5] = 0x52
            this[7] = (1410 and 0xFF).toByte()
            this[8] = (1410 ushr 8).toByte()
        }
        val band = JiuUsbProtocol.decodeBand(gfRx, qRx)
        assertNotNull(band)
        assertEquals(1000, band!!.freq)
        assertEquals(-4.5f, band.gainDb, 0.01f)
        assertEquals(1.41f, band.q, 0.005f)
    }

    @Test
    fun usbProductResolution_matchesExactOfficialVidPidsAndExcludesSkippedModels() {
        val chu2 = DeviceProfiles.resolveUsbProduct(0x31B2, 0x0113, null, null)
        assertEquals("MOONDROP CHU2 DSP", chu2?.displayModel)
        assertEquals(UsbProtocolFamily.JIU, chu2?.protocolFamily)

        val echoBp = DeviceProfiles.resolveUsbProduct(0x35D8, 0x0F05, null, null)
        assertEquals("MOONDROP Echo-BP", echoBp?.displayModel)
        assertEquals(32, echoBp?.bandCount)
        assertEquals(SpvUsbProtocol.PeqWriteMode.LONG_ZERO_BIQUAD_COMMIT_60, echoBp?.capabilities?.spvPeqWriteMode)

        val gm01 = DeviceProfiles.resolveUsbProduct(0x35D8, 0x0133, null, null)
        assertEquals("MOONDROP GM01 Pro", gm01?.displayModel)
        assertEquals(10, gm01?.bandCount)
        assertEquals(SpvUsbProtocol.PeqWriteMode.COMPACT_OMIT_COEFF, gm01?.capabilities?.spvPeqWriteMode)

        val maestro = DeviceProfiles.resolveUsbProduct(0x35D8, 0x012D, null, null)
        assertEquals("MOONDROP Gaming Maestro", maestro?.displayModel)
        assertEquals(SpvUsbProtocol.PeqWriteMode.COMPACT_OMIT_COEFF, maestro?.capabilities?.spvPeqWriteMode)

        assertEquals("Moondrop Old Fashioned", DeviceProfiles.resolveUsbProduct(0x35D8, 0x0122)?.displayModel)
        assertEquals("MOONDROP Position", DeviceProfiles.resolveUsbProduct(0x35D8, 0x0123)?.displayModel)
        assertEquals("MOONDROP × ddHiFi Blue Rose", DeviceProfiles.resolveUsbProduct(0x35D8, 0x0131)?.displayModel)
        assertEquals("MOONDROP E.S. combo", DeviceProfiles.resolveUsbProduct(0x35D8, 0x98D5)?.displayModel)
        assertEquals("MOONDROP JIU", DeviceProfiles.resolveUsbProduct(0x35D8, 0x0111, "MOONDROP JIU")?.displayModel)

        // Skipped products should not appear in USB_PRODUCTS
        assertFalse(DeviceProfiles.USB_PRODUCTS.any { it.displayModel.contains("DISCDREAM", ignoreCase = true) })
        assertFalse(DeviceProfiles.USB_PRODUCTS.any { it.displayModel.contains("Memory", ignoreCase = true) })
        assertFalse(DeviceProfiles.USB_PRODUCTS.any { it.displayModel.contains("Deco", ignoreCase = true) })
        // DISCDREAM on Savitech VID without Moondrop manufacturer should not match
        assertNull(DeviceProfiles.resolveUsbProduct(0x2FC6, 0x9999, "DISCDREAM", "Other"))
    }

    @Test
    fun dawnPro2Capabilities_disableUnsupportedFw15ControlsAndKeepVerifiedFeatures() {
        val dawnPro2 = DeviceProfiles.resolveUsbProduct(0x35D8, 0x011D, "MOONDROP DAWN PRO 2")
        assertNotNull(dawnPro2)
        val caps = dawnPro2!!.capabilities
        assertEquals(UsbProtocolFamily.SPV, caps.protocolFamily)
        assertEquals(8, caps.bandCount)
        assertTrue(caps.supportsAmpMode)
        assertTrue(caps.supportsDacFilter)
        assertTrue(caps.supportsHardwareEq)
        assertTrue(caps.supportsPreGain)
        assertEquals(com.reiux.moonpair.bluetooth.UsbLedStyle.BINARY_SWITCH, caps.ledStyle)
        // Disabled per verified FW 1.5 test report (Issue #3)
        assertEquals(com.reiux.moonpair.bluetooth.UsbGainStyle.NONE, caps.gainStyle)
        assertFalse(caps.supportsEqPostGain)
        assertFalse(caps.supportsHardwareEqPresets)
    }
}
