package com.reiux.moonpair.usb

import com.reiux.moonpair.bluetooth.GaiaBatteryDecoder
import com.reiux.moonpair.bluetooth.PeEqCodec
import com.reiux.moonpair.prefs.SavedEqPreset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UsbNvramVaultTest {

    @Test
    fun stableDacKey_hashesSerialAndFallsBackToModelDeterministically() {
        val withSerial1 = UsbDacIdentity.stableKey(0x3302, 0x12C5, "SN-99887766", "MOONDROP Echo-A")
        val withSerial2 = UsbDacIdentity.stableKey(0x3302, 0x12C5, "SN-99887766", "MOONDROP Echo-A")
        val differentSerial = UsbDacIdentity.stableKey(0x3302, 0x12C5, "SN-11223344", "MOONDROP Echo-A")
        assertEquals(withSerial1, withSerial2)
        assertNotEquals(withSerial1, differentSerial)
        assertTrue("Raw serial must be hashed/redacted", !withSerial1.contains("99887766"))

        val noSerial = UsbDacIdentity.stableKey(0x3302, 0x12C5, "000000", "MOONDROP Echo-A")
        assertTrue(noSerial.startsWith("DAC:3302:12C5:M_"))
    }

    @Test
    fun factoryVault_isFirstWriteImmutableAndRoundTripsJson() {
        val factoryProfile = PeEqCodec.Profile(
            preampDb = -2.0f,
            bands = listOf(
                PeEqCodec.Band(60, 2.0f, 0.8f),
                PeEqCodec.Band(1000, -1.0f, 1.2f),
                PeEqCodec.Band(6000, 1.5f, 2.0f),
            ),
        )
        val userOverwrite = factoryProfile.copy(
            bands = factoryProfile.bands.map { it.copy(gainDb = 0f) },
        )
        val key = "DAC:35D8:011D:M_DAWN_PRO_2"
        val afterFirst = UsbNvramVault.captureIfAbsent(emptyMap(), key, 0, factoryProfile, 1000L)
        val afterSecond = UsbNvramVault.captureIfAbsent(afterFirst, key, 0, userOverwrite, 2000L)

        val stored = afterSecond[UsbNvramVault.slotKey(key, 0)]!!
        assertEquals(1000L, stored.capturedAtMs)
        assertEquals(2.0f, stored.profile.bands[0].gainDb, 0.01f)

        val decoded = UsbNvramVault.decodeVaultMap(UsbNvramVault.encodeVaultMap(afterSecond))
        assertEquals(1, decoded.size)
        assertEquals(stored.contentHash, decoded[stored.storageKey]?.contentHash)
    }

    @Test
    fun contentHash_matchesSavedPresetDespitePreampOrFloatJitter() {
        val hw = PeEqCodec.Profile(
            preampDb = 0f,
            bands = listOf(
                PeEqCodec.Band(55, 3.0f, 0.71f, PeEqCodec.FilterType.LOW_SHELF),
                PeEqCodec.Band(2400, -1.5f, 1.8f, PeEqCodec.FilterType.PEAKING),
            ),
        )
        val saved = listOf(
            SavedEqPreset(
                id = "p1",
                name = "Warm Harman",
                preampDb = -3.0f,
                bands = listOf(
                    PeEqCodec.Band(55, 3.01f, 0.711f, PeEqCodec.FilterType.LOW_SHELF),
                    PeEqCodec.Band(2400, -1.49f, 1.801f, PeEqCodec.FilterType.PEAKING),
                ),
            ),
        )
        assertEquals("p1", UsbNvramVault.matchSavedPresetByBands(hw, saved)?.id)
    }

    @Test
    fun comtureMuteAndSpvFineStep_behaveSafelyWithinBounds() {
        val (muted, saved) = UsbNvramVault.toggleMute(64, null)
        assertEquals(0, muted)
        assertEquals(64, saved)

        val (restored, cleared) = UsbNvramVault.toggleMute(muted, saved)
        assertEquals(64, restored)
        assertNull(cleared)

        assertEquals(65, UsbNvramVault.stepVolume(64, +1))
        assertEquals(0, UsbNvramVault.stepVolume(0, -1))
        assertEquals(100, UsbNvramVault.stepVolume(100, +1))

        assertEquals(2.6f, UsbNvramVault.stepPostGainDb(2.5f, +0.1f), 0.001f)
        assertEquals(0.0f, UsbNvramVault.stepPostGainDb(0.0f, -0.1f), 0.001f)
        assertEquals(15.0f, UsbNvramVault.stepPostGainDb(15.0f, +0.1f), 0.001f)
    }

    @Test
    fun gaiaBatteryDecoder_preservesJieliChargingBitWithoutFalseBluetrumFlags() {
        val bluetrumOnline = GaiaBatteryDecoder.decode(85)!!
        assertEquals(85, bluetrumOnline.percent)
        assertNull(bluetrumOnline.isCharging)

        val jieliCharging = GaiaBatteryDecoder.decode(0x80 or 72)!!
        assertEquals(72, jieliCharging.percent)
        assertEquals(true, jieliCharging.isCharging)

        assertNull(GaiaBatteryDecoder.decode(0))
        assertNull(GaiaBatteryDecoder.decode(0xFF))
    }
}
