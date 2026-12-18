package com.reiux.moonpair.usb

import com.reiux.moonpair.bluetooth.DeviceProfiles
import com.reiux.moonpair.bluetooth.PeEqCodec
import com.reiux.moonpair.bluetooth.UsbCapabilities
import com.reiux.moonpair.bluetooth.UsbGainStyle
import com.reiux.moonpair.bluetooth.UsbLedStyle
import com.reiux.moonpair.bluetooth.UsbProtocolFamily
import com.reiux.moonpair.service.OnConnectScene
import com.reiux.moonpair.service.SceneAutomationEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Permanent behavioral regression tests verifying USB DAC and DSP IEM/cable safety invariants
 * across SPV, Synopsys Freeman3, Comture, Jiu/CDSP, and WalkPlay Echo-A.
 */
class UsbProtocolParityRegressionTest {

    private fun maxPoleRadius(a1: Double, a2: Double): Double {
        val disc = a1 * a1 - 4.0 * a2
        return if (disc >= 0.0) {
            val s = sqrt(disc)
            max(abs((-a1 + s) * 0.5), abs((-a1 - s) * 0.5))
        } else {
            sqrt(max(0.0, a2))
        }
    }

    private fun biquadMagDb(
        b0: Double,
        b1: Double,
        b2: Double,
        a1: Double,
        a2: Double,
        freqHz: Double,
        sampleRate: Double,
    ): Double {
        val w = 2.0 * PI * freqHz / sampleRate
        val c1 = cos(-w)
        val s1 = sin(-w)
        val c2 = cos(-2.0 * w)
        val s2 = sin(-2.0 * w)
        val num = hypot(b0 + b1 * c1 + b2 * c2, b1 * s1 + b2 * s2)
        val den = hypot(1.0 + a1 * c1 + a2 * c2, a1 * s1 + a2 * s2).coerceAtLeast(1e-18)
        return 20.0 * log10((num / den).coerceAtLeast(1e-12))
    }

    private fun unpack5Int32LE(bytes: ByteArray): IntArray = IntArray(5) { i ->
        val o = i * 4
        (bytes[o].toInt() and 0xFF) or
            ((bytes[o + 1].toInt() and 0xFF) shl 8) or
            ((bytes[o + 2].toInt() and 0xFF) shl 16) or
            ((bytes[o + 3].toInt() and 0xFF) shl 24)
    }

    @Test
    fun synopsysSampleRateTable_matchesAllFiveFlashRates44kTo384k() {
        val expected4To8 = listOf(44100, 48000, 96000, 192000, 384000)
        val actual4To8 = (4..8).map { SynopsysUsbProtocol.FREQ_SAMPLE_RATE[it] }
        assertEquals(expected4To8, actual4To8)
        assertEquals(0L, SynopsysUsbProtocol.buildUnbypassEqWords()[0])
    }

    @Test
    fun freeman3Biquad_guaranteesStrictPoleStabilityAcrossAllFiveFlashSampleRates() {
        val rates = doubleArrayOf(44100.0, 48000.0, 96000.0, 192000.0, 384000.0)
        val freqs = intArrayOf(20, 30, 50, 80, 100, 250, 1000, 4000, 12000)
        val gains = floatArrayOf(-12f, -6f, -3f, 3f, 6f, 12f, 18f)
        val qs = floatArrayOf(0.5f, 0.707f, 1.0f, 2.0f, 5.0f, 10.0f)

        for (sr in rates) {
            for (t in PeEqCodec.FilterType.values()) {
                for (f in freqs) {
                    for (g in gains) {
                        for (q in qs) {
                            val c = PeEqCodec.encodeFreeman3Biquad(PeEqCodec.Band(f, g, q, t), sr)
                            val shift = c.gainShift - 2
                            val scale = 2.0.pow(23 - shift)
                            val r = maxPoleRadius(-c.a0 / scale, -c.a1 / scale)
                            assertTrue(
                                "Unstable Freeman3 pole |r|=$r on $t f=$f g=$g q=$q sr=$sr",
                                r < 1.0,
                            )
                        }
                    }
                }
            }
        }
    }

    @Test
    fun spvBiquad_fullQ30HeadroomEliminates20HzPoleShiftWithoutOverflow() {
        val band = PeEqCodec.Band(20, 12f, 12f, PeEqCodec.FilterType.PEAKING)
        val q30 = unpack5Int32LE(PeEqCodec.encodeSpvBiquad(band, 96000.0))
        val s = 1073741824.0
        val mag20 = biquadMagDb(q30[0] / s, q30[1] / s, q30[2] / s, -q30[3] / s, -q30[4] / s, 20.0, 96000.0)
        val mag125 = biquadMagDb(q30[0] / s, q30[1] / s, q30[2] / s, -q30[3] / s, -q30[4] / s, 125.0, 96000.0)
        assertEquals(12.0, mag20, 0.05)
        assertEquals(0.0, mag125, 0.05)

        // Shelf high-Q edge case must never produce NaN or wraparound
        val shelf = PeEqCodec.Band(100, 12f, 12f, PeEqCodec.FilterType.LOW_SHELF)
        val shelfQ30 = unpack5Int32LE(PeEqCodec.encodeSpvBiquad(shelf, 96000.0))
        assertTrue(shelfQ30[0] > 0)
    }

    @Test
    fun deviceProfiles_fixesPidMisclassificationsAndLocksSafeDefaults() {
        // 0x35D8:0x1495 must resolve as Synopsys Freeman3, never SPV
        val pid1495 = DeviceProfiles.resolveUsbProduct(0x35D8, 0x1495)
        assertNotNull(pid1495)
        assertEquals(UsbProtocolFamily.SYNOPSYS, pid1495!!.protocolFamily)

        // ARIA3 (0x35D8:0x0F01) must use 32-byte COMPACT_OMIT_COEFF with no factory reset or CS43131
        val aria3 = DeviceProfiles.resolveUsbProduct(0x35D8, 0x0F01, "MOONDROP ARIA3", "MOONDROP")
        assertNotNull(aria3)
        assertEquals(32, aria3!!.capabilities.spvPacketSize)
        assertEquals(SpvUsbProtocol.PeqWriteMode.COMPACT_OMIT_COEFF, aria3.capabilities.spvPeqWriteMode)
        assertFalse(aria3.capabilities.supportsFactoryReset)
        assertFalse(aria3.capabilities.supportsAmpMode)

        // EDGE 2 USB (0x35D8:0x0127) must be read-only safe with no CS43131 or flash writes
        val edge2 = DeviceProfiles.resolveUsbProduct(0x35D8, 0x0127, "MOONDROP EDGE 2", "MOONDROP")
        assertNotNull(edge2)
        assertFalse(edge2!!.capabilities.supportsAmpMode)
        assertFalse(edge2.capabilities.supportsFlashSave)
        assertFalse(edge2.capabilities.supportsFactoryReset)

        // Unknown 0x35D8 PID must default to read-only status + RAM-only 8-band PEQ
        val unknown = DeviceProfiles.resolveUsbProduct(0x35D8, 0x7777, "MOONDROP FUTURE", "MOONDROP")
        assertNotNull(unknown)
        assertTrue(unknown!!.capabilities.supportsHardwareEq)
        assertFalse(unknown.capabilities.supportsFlashSave)
        assertFalse(unknown.capabilities.supportsFactoryReset)
        assertFalse(unknown.capabilities.supportsAmpMode)
        assertFalse(unknown.capabilities.supportsDacFilter)
        assertFalse(unknown.capabilities.supportsEqPostGain)
        assertFalse(unknown.capabilities.supportsHardwareEqPresets)
        assertEquals(UsbGainStyle.NONE, unknown.capabilities.gainStyle)
        assertEquals(UsbLedStyle.NONE, unknown.capabilities.ledStyle)

        // Comture DACs with Comtrue/Savitech manufacturer string must resolve exact named model
        val comture = DeviceProfiles.resolveUsbProduct(0x2FC6, 0x0001, "DAWN PRO", "Comtrue")
        assertNotNull(comture)
        assertEquals("DAWN PRO", comture!!.keyword)
        assertEquals(UsbProtocolFamily.COMTURE, comture.protocolFamily)

        // Unrelated Savitech device (DISCDREAM) must remain excluded
        assertNull(DeviceProfiles.resolveUsbProduct(0x2FC6, 0x9999, "DISCDREAM", "Comtrue"))

        // Jiu fallback under 0x31B2 (KTMicro VID)
        val jiu31b2 = DeviceProfiles.resolveUsbProduct(0x31B2, 0x0111)
        assertNotNull(jiu31b2)
        assertEquals(UsbProtocolFamily.JIU, jiu31b2!!.protocolFamily)

        // Debug-only SPV EQ post-gain must be off by default across all shipping USB products
        assertTrue(DeviceProfiles.USB_PRODUCTS.none { it.capabilities.supportsEqPostGain })
    }

    @Test
    fun spvQuirks_mm3aFw124PreGainZeroAndTnHidAnd32ByteCompactFrames() {
        assertEquals(0f, SpvUsbProtocol.resolvePreGainDbForDevice(-4.5f, "MOONDROP MM3A", "1.2.4"), 0.001f)
        assertEquals(0f, SpvUsbProtocol.resolvePreGainDbForDevice(-3.0f, "MM3A", "v01.02.04"), 0.001f)
        assertEquals(-4.5f, SpvUsbProtocol.resolvePreGainDbForDevice(-4.5f, "MOONDROP MM3A", "1.2.5"), 0.001f)
        assertEquals(-4.5f, SpvUsbProtocol.resolvePreGainDbForDevice(-4.5f, "MOONDROP DAWN PRO 2", "1.2.4"), 0.001f)

        val tnDesc = byteArrayOf(
            0x06, 0x02, 0xFF.toByte(), // Usage Page (0xFF02)
            0x09, 0x01,                // Usage (1)
            0xA1.toByte(), 0x01,       // Collection (Application)
            0x85.toByte(), 0x4B,       // Report ID (0x4B)
            0x75, 0x08,                // Report Size (8)
            0x95.toByte(), 63,         // Report Count (63 = 504 bits)
            0x81.toByte(), 0x02,       // Input
            0x91.toByte(), 0x02,       // Output
            0xC0.toByte(),             // End Collection
        )
        assertTrue(SpvUsbProtocol.isTnHidReportDescriptor(tnDesc))
        assertFalse(SpvUsbProtocol.isTnHidReportDescriptor(byteArrayOf(0x05, 0x01, 0x09, 0x06)))

        val aria3Frame = SpvUsbProtocol.buildPeqBandWriteFrame(
            bandIdx = 0,
            rawBand = PeEqCodec.Band(1000, 3.0f, 1.0f),
            writeMode = SpvUsbProtocol.PeqWriteMode.COMPACT_OMIT_COEFF,
            packetSize = 32,
        )
        assertEquals(32, aria3Frame.size)
        assertEquals(11.toByte(), aria3Frame[3])
    }

    @Test
    fun comtureStatusParser_parsesFieldsIndependentlyWhenLedIsUnsupported() {
        val rxLedUnsupported = byteArrayOf(0xC0.toByte(), 0xA5.toByte(), 0xA3.toByte(), 0x01, 0x01, 0xFF.toByte(), 0x00)
        val status = ComtureUsbProtocol.parseStatusFrame(rxLedUnsupported)
        assertNotNull(status)
        assertEquals(2, status!!.filterWire1To5) // FAST-PC
        assertEquals(1, status.gainLow0High1)    // High
        assertNull(status.ledMode0To2)

        val rxAllInvalid = byteArrayOf(0xC0.toByte(), 0xA5.toByte(), 0xA3.toByte(), 0xFF.toByte(), 0xFF.toByte(), 0xFF.toByte(), 0x00)
        assertNull(ComtureUsbProtocol.parseStatusFrame(rxAllInvalid))
    }

    @Test
    fun dacFilterNonOsWireCode5_roundTripsAcrossRigsAndScenes() {
        val rig = IemRigProfile(
            id = "rig-non-os",
            name = "Dawn Pro 2 NON OS",
            formFactor = IemFormFactor.IEM,
            dacFilterIndex = 5,
        )
        val caps = UsbCapabilities.SPV_FLAGSHIP_DAC
        val plan = RigSwitchPlanner.planSwitch(rig, caps, emptyList())
        assertEquals(5, plan.dacFilterIndex)

        val decodedRig = RigSwitchPlanner.decodeRigs(RigSwitchPlanner.encodeRigs(listOf(rig))).single()
        assertEquals(5, decodedRig.dacFilterIndex)

        val scene = OnConnectScene(deviceKey = "DAC:35D8:011D:M_DAWN_PRO_2", usbDacFilterIndex = 5)
        val decodedScene = SceneAutomationEngine.decodeOnConnectScenes(
            SceneAutomationEngine.encodeOnConnectScenes(mapOf(scene.deviceKey to scene)),
        )[scene.deviceKey]
        assertNotNull(decodedScene)
        assertEquals(5, decodedScene!!.usbDacFilterIndex)
    }
}
