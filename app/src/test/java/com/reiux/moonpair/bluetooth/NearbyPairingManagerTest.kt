package com.reiux.moonpair.bluetooth

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NearbyPairingManagerTest {

    private fun hexToBytes(hex: String): ByteArray {
        val clean = hex.replace(" ", "").removePrefix("0x").removePrefix("0X")
        return ByteArray(clean.length / 2) { i ->
            clean.substring(i * 2, i * 2 + 2).toInt(16).toByte()
        }
    }

    @Test
    fun parseRawBleAdvertisement_decodesRealSpaceTravel2Capture() {
        // Real unpaired Space Travel 2 advertisement captured via nRF Connect:
        // 02 01 02 (Flags: LE General Discoverable, BR/EDR supported)
        // 03 FF 42 06 (Manufacturer: 0x0642 Bluetrum Technology Co., Ltd.)
        // 0F 09 53706163652054726176656C2032 (Complete Local Name: "Space Travel 2")
        val raw = hexToBytes("02010203FF42060F0953706163652054726176656C2032")
        val parsed = NearbySightingTracker.parseRawBleAdvertisement(raw)

        assertEquals(0x02, parsed.flags)
        assertEquals("Space Travel 2", parsed.localName)
        assertEquals(0x0642, parsed.manufacturerCompanyId)
        assertTrue(NearbySightingTracker.isDiscoverableAd(parsed.flags!!))
        assertTrue(DeviceProfiles.isMoondropBtDevice(parsed.localName))
    }

    @Test
    fun isMoondropBtDevice_matchesCatalogBtAndRejectsUsbOnlyProducts() {
        assertTrue(DeviceProfiles.isMoondropBtDevice("Space Travel 2"))
        assertTrue(DeviceProfiles.isMoondropBtDevice("MOONDROP Space Travel 2"))
        assertTrue(DeviceProfiles.isMoondropBtDevice("MOONDROP Pudding"))
        assertTrue(DeviceProfiles.isMoondropBtDevice("MOONDROP Golden Ages 2"))
        assertTrue(DeviceProfiles.isMoondropBtDevice("Robin"))

        // USB-only DACs/cables and unrelated devices must not trigger Bluetooth pairing popups
        assertFalse(DeviceProfiles.isMoondropBtDevice("MOONDROP DAWN PRO 2"))
        assertFalse(DeviceProfiles.isMoondropBtDevice("Echo-A"))
        assertFalse(DeviceProfiles.isMoondropBtDevice("May"))
        assertFalse(DeviceProfiles.isMoondropBtDevice("Samsung Smart AC"))
        assertFalse(DeviceProfiles.isMoondropBtDevice("   "))
    }

    @Test
    fun tracker_requiresTwoHitsWithinWindowAndCalibratedRssi() {
        val tracker = NearbySightingTracker()
        val mac = "25:05:29:B6:63:A3"

        // Distant device (-97 dBm) or invalid RSSI (127) must be ignored
        assertEquals(
            SightingDecision.Ignored,
            tracker.recordSighting(mac, "Space Travel 2", -97, 0x02, isBonded = false, isOsConnected = false, nowMs = 1000L),
        )
        assertEquals(
            SightingDecision.Ignored,
            tracker.recordSighting(mac, "Space Travel 2", 127, 0x02, isBonded = false, isOsConnected = false, nowMs = 1300L),
        )

        // Non-discoverable flag (0x04 BR/EDR Not Supported only) or missing flags (-1) must be ignored
        assertEquals(
            SightingDecision.Ignored,
            tracker.recordSighting(mac, "Space Travel 2", -62, 0x04, isBonded = false, isOsConnected = false, nowMs = 1600L),
        )
        assertEquals(
            SightingDecision.Ignored,
            tracker.recordSighting(mac, "Space Travel 2", -62, -1, isBonded = false, isOsConnected = false, nowMs = 1900L),
        )

        // First valid hit at measured -62 dBm -> waits for confirmation hit
        assertEquals(
            SightingDecision.Ignored,
            tracker.recordSighting(mac, "Space Travel 2", -62, 0x02, isBonded = false, isOsConnected = false, nowMs = 2000L),
        )

        // Second hit ~303ms later -> triggers popup with resolved catalog model
        val decision = tracker.recordSighting(
            mac,
            "Space Travel 2",
            -65,
            0x02,
            isBonded = false,
            isOsConnected = false,
            nowMs = 2303L,
        )
        assertTrue(decision is SightingDecision.TriggerPopup)
        decision as SightingDecision.TriggerPopup
        assertEquals("MOONDROP Space Travel 2", decision.displayModel)

        // Immediate follow-up hits are suppressed during launch cooldown
        assertEquals(
            SightingDecision.Ignored,
            tracker.recordSighting(mac, "Space Travel 2", -60, 0x02, isBonded = false, isOsConnected = false, nowMs = 2606L),
        )
    }

    @Test
    fun tracker_enforcesDismissCooldownAndSkipsAlreadyConnectedDevices() {
        val tracker = NearbySightingTracker()
        val mac = "25:05:29:B6:63:A3"

        // Already OS-connected devices never trigger nearby popup
        assertEquals(
            SightingDecision.Ignored,
            tracker.recordSighting(mac, "Space Travel 2", -55, 0x02, isBonded = true, isOsConnected = true, nowMs = 1000L),
        )
        assertEquals(
            SightingDecision.Ignored,
            tracker.recordSighting(mac, "Space Travel 2", -55, 0x02, isBonded = true, isOsConnected = true, nowMs = 1300L),
        )

        // User dismisses popup -> suppressed for 10 minutes
        tracker.markDismissed(mac, nowMs = 10_000L)
        assertEquals(
            SightingDecision.Ignored,
            tracker.recordSighting(mac, "Space Travel 2", -58, 0x02, isBonded = false, isOsConnected = false, nowMs = 20_000L),
        )
        assertEquals(
            SightingDecision.Ignored,
            tracker.recordSighting(mac, "Space Travel 2", -58, 0x02, isBonded = false, isOsConnected = false, nowMs = 20_300L),
        )

        // After 10-minute cooldown expires, two hits trigger again cleanly
        val afterCooldown = 10_000L + NearbySightingTracker.DEFAULT_DISMISS_COOLDOWN_MS + 1L
        assertEquals(
            SightingDecision.Ignored,
            tracker.recordSighting(mac, "Space Travel 2", -68, 0x02, isBonded = false, isOsConnected = false, nowMs = afterCooldown),
        )
        val retriggered = tracker.recordSighting(
            mac,
            "Space Travel 2",
            -70,
            0x02,
            isBonded = false,
            isOsConnected = false,
            nowMs = afterCooldown + 303L,
        )
        assertTrue(retriggered is SightingDecision.TriggerPopup)
    }

    @Test
    fun tracker_resetsWindowWhenHitsAreTooFarApart() {
        val tracker = NearbySightingTracker()
        val mac = "25:05:29:B6:63:A3"

        assertEquals(
            SightingDecision.Ignored,
            tracker.recordSighting(mac, "Space Travel 2", -62, 0x02, isBonded = false, isOsConnected = false, nowMs = 1000L),
        )
        // Next hit arrives 5 seconds later (> 3.5s hit window) -> starts a fresh window instead of triggering
        assertEquals(
            SightingDecision.Ignored,
            tracker.recordSighting(mac, "Space Travel 2", -62, 0x02, isBonded = false, isOsConnected = false, nowMs = 6000L),
        )
        // Confirming hit within the new window triggers
        val decision = tracker.recordSighting(
            mac,
            "Space Travel 2",
            -62,
            0x02,
            isBonded = false,
            isOsConnected = false,
            nowMs = 6350L,
        )
        assertTrue(decision is SightingDecision.TriggerPopup)
    }
}
