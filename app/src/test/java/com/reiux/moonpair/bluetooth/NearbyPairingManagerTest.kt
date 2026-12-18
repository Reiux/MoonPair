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
        assertTrue(DeviceProfiles.isMoondropBtDevice("Block"))
        assertTrue(DeviceProfiles.isMoondropBtDevice("MOONDROP Voyager"))
        assertTrue(DeviceProfiles.isMoondropBtDevice("Voyager"))
        assertTrue(DeviceProfiles.isMoondropBtDevice("MOONDROP EVO 2"))
        assertTrue(DeviceProfiles.isMoondropBtDevice("EVO 2"))

        // USB-only DACs/cables and unrelated devices (including third-party "Voyager"/"Evo 2") must not match
        assertFalse(DeviceProfiles.isMoondropBtDevice("MOONDROP DAWN PRO 2"))
        assertFalse(DeviceProfiles.isMoondropBtDevice("Echo-A"))
        assertFalse(DeviceProfiles.isMoondropBtDevice("May"))
        assertFalse(DeviceProfiles.isMoondropBtDevice("Poly Voyager 5200"))
        assertFalse(DeviceProfiles.isMoondropBtDevice("Audio Evo 2"))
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
    fun tracker_suppressesWhileContinuousAndRetriggersAfterCaseReappearGap() {
        val tracker = NearbySightingTracker()
        val mac = "25:05:29:B6:63:A3"

        // Already-paired (bonded) devices — even while still auto-reconnecting — must never trigger Nearby Pairing
        assertEquals(
            SightingDecision.Ignored,
            tracker.recordSighting(mac, "Space Travel 2", -45, 0x02, isBonded = true, isOsConnected = false, nowMs = 500L),
        )
        assertEquals(
            SightingDecision.Ignored,
            tracker.recordSighting(mac, "Space Travel 2", -45, 0x02, isBonded = true, isOsConnected = false, nowMs = 800L),
        )

        // Already OS-connected devices never trigger nearby popup
        assertEquals(
            SightingDecision.Ignored,
            tracker.recordSighting(mac, "Space Travel 2", -55, 0x02, isBonded = true, isOsConnected = true, nowMs = 1000L),
        )
        assertEquals(
            SightingDecision.Ignored,
            tracker.recordSighting(mac, "Space Travel 2", -55, 0x02, isBonded = true, isOsConnected = true, nowMs = 1300L),
        )

        // User dismisses popup at t = 10_000 ms while buds stay out and keep advertising every ~2s
        tracker.markDismissed(mac, nowMs = 10_000L)
        for (step in 1..20) {
            val t = 10_000L + step * 2_000L // continuous presence for 40 seconds straight
            assertEquals(
                SightingDecision.Ignored,
                tracker.recordSighting(mac, "Space Travel 2", -45, 0x02, isBonded = false, isOsConnected = false, nowMs = t),
            )
        }

        // User puts buds back into case (silence >= 7s) and removes them again at t = 58_000 ms
        val afterCaseGap = 50_000L + NearbySightingTracker.DEFAULT_REAPPEAR_GAP_MS + 100L
        assertEquals(
            SightingDecision.Ignored, // Hit #1 of fresh session
            tracker.recordSighting(mac, "Space Travel 2", -48, 0x02, isBonded = false, isOsConnected = false, nowMs = afterCaseGap),
        )
        val retriggered = tracker.recordSighting(
            mac,
            "Space Travel 2",
            -46,
            0x02,
            isBonded = false,
            isOsConnected = false,
            nowMs = afterCaseGap + 303L,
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
        // Next hit arrives 8 seconds later (> 6.5s hit window) -> starts a fresh window instead of triggering
        assertEquals(
            SightingDecision.Ignored,
            tracker.recordSighting(mac, "Space Travel 2", -62, 0x02, isBonded = false, isOsConnected = false, nowMs = 9000L),
        )
        // Confirming hit within the new window triggers
        val decision = tracker.recordSighting(
            mac,
            "Space Travel 2",
            -62,
            0x02,
            isBonded = false,
            isOsConnected = false,
            nowMs = 9350L,
        )
        assertTrue(decision is SightingDecision.TriggerPopup)
    }

    @Test
    fun classicAudioResolution_distinguishesBluetrumBleMacFromClassicAudioMac() {
        // Space Travel 2 BLE MAC (63:A3): DEVICE_TYPE_DUAL (3), CoD 0x001F00 (Major UNCATEGORIZED = 0x1F00)
        assertTrue(NearbySightingTracker.needsClassicAudioResolution(deviceType = 3, majorDeviceClass = 0x1F00))
        // Pure LE device: always needs Classic audio resolution
        assertTrue(NearbySightingTracker.needsClassicAudioResolution(deviceType = 2, majorDeviceClass = 0x0400))
        // Single-MAC Dual/Classic headset with Major AUDIO_VIDEO (0x0400): can bond directly
        assertFalse(NearbySightingTracker.needsClassicAudioResolution(deviceType = 3, majorDeviceClass = 0x0400))

        // Classic candidate filter accepts 63:F6 ([BR/EDR] type=1, Major AUDIO_VIDEO 0x0400)
        assertTrue(
            NearbySightingTracker.isClassicAudioCandidate(
                candidateName = "Space Travel 2",
                targetName = "Space Travel 2",
                candidateType = 1,
                candidateMajorDeviceClass = 0x0400,
            ),
        )
        // Rejects duplicate 63:A3 ([DUAL] type=3, Major UNCATEGORIZED 0x1F00)
        assertFalse(
            NearbySightingTracker.isClassicAudioCandidate(
                candidateName = "Space Travel 2",
                targetName = "Space Travel 2",
                candidateType = 3,
                candidateMajorDeviceClass = 0x1F00,
            ),
        )
        // Rejects unrelated headset
        assertFalse(
            NearbySightingTracker.isClassicAudioCandidate(
                candidateName = "Sony WH-1000XM5",
                targetName = "Space Travel 2",
                candidateType = 1,
                candidateMajorDeviceClass = 0x0400,
            ),
        )
        // Unlisted Moondrop model (resolves to DeviceProfiles.DEFAULT) MUST NOT match unrelated third-party headset
        assertFalse(
            NearbySightingTracker.isClassicAudioCandidate(
                candidateName = "Sony WH-1000XM5",
                targetName = "MOONDROP Aria TWS",
                candidateType = 1,
                candidateMajorDeviceClass = 0x0400,
            ),
        )
        // Exact name match still succeeds for unlisted Moondrop model
        assertTrue(
            NearbySightingTracker.isClassicAudioCandidate(
                candidateName = "MOONDROP Aria TWS",
                targetName = "MOONDROP Aria TWS",
                candidateType = 1,
                candidateMajorDeviceClass = 0x0400,
            ),
        )
    }

    @Test
    fun unlistedModelName_ouiCorrelation_andRotatedMacSpamCooldown() {
        // 1. OUI correlation accepts Bluetrum dual-MAC pair and rejects random/mismatched MACs
        assertTrue(NearbySightingTracker.sharesOuiPrefix("25:05:29:B6:63:A3", "25:05:29:B6:63:F6"))
        assertFalse(NearbySightingTracker.sharesOuiPrefix("25:05:29:B6:63:A3", "AA:BB:CC:11:22:33"))
        // Locally administered bit (0x02) set on first octet -> random BLE MAC must not OUI-match
        assertFalse(NearbySightingTracker.sharesOuiPrefix("26:05:29:B6:63:A3", "26:05:29:B6:63:F6"))

        // 2. Unlisted Moondrop model preserves its own clean name instead of "MOONDROP Earbuds"
        val tracker = NearbySightingTracker()
        val mac = "25:05:29:11:22:33"
        assertEquals(
            SightingDecision.Ignored,
            tracker.recordSighting(mac, "MOONDROP Aria TWS", -55, 0x02, isBonded = false, isOsConnected = false, nowMs = 1000L),
        )
        val unlisted = tracker.recordSighting(mac, "MOONDROP Aria TWS", -55, 0x02, isBonded = false, isOsConnected = false, nowMs = 1300L)
        assertTrue(unlisted is SightingDecision.TriggerPopup)
        assertEquals("MOONDROP Aria TWS", (unlisted as SightingDecision.TriggerPopup).displayModel)

        // 3. Dismissing blocks rapid randomized-MAC spoofing for the same model during modelDismissCooldownMs
        tracker.markDismissed(mac, nowMs = 2000L, deviceName = "MOONDROP Aria TWS")
        val spoofMac = "6E:11:22:33:44:55"
        assertEquals(
            SightingDecision.Ignored,
            tracker.recordSighting(spoofMac, "MOONDROP Aria TWS", -50, 0x02, isBonded = false, isOsConnected = false, nowMs = 3000L),
        )
        assertEquals(
            SightingDecision.Ignored,
            tracker.recordSighting(spoofMac, "MOONDROP Aria TWS", -50, 0x02, isBonded = false, isOsConnected = false, nowMs = 3300L),
        )
        // Meanwhile, the user's own same-MAC earbuds still re-arm after reappearGapMs (4.5s)
        val afterCaseGap = 2000L + NearbySightingTracker.DEFAULT_REAPPEAR_GAP_MS + 100L
        assertEquals(
            SightingDecision.Ignored,
            tracker.recordSighting(mac, "MOONDROP Aria TWS", -55, 0x02, isBonded = false, isOsConnected = false, nowMs = afterCaseGap),
        )
        val rearmed = tracker.recordSighting(mac, "MOONDROP Aria TWS", -55, 0x02, isBonded = false, isOsConnected = false, nowMs = afterCaseGap + 300L)
        assertTrue(rearmed is SightingDecision.TriggerPopup)
    }

    @Test
    fun cheapPreFilter_rejectsNonMoondropDistantAndNonDiscoverableAds() {
        val tracker = NearbySightingTracker()
        assertTrue(tracker.passesCheapPreFilter("Space Travel 2", rssi = -60, advertiseFlags = 0x02))
        assertFalse(tracker.passesCheapPreFilter("Sony WH-1000XM5", rssi = -50, advertiseFlags = 0x02))
        assertFalse(tracker.passesCheapPreFilter("Space Travel 2", rssi = -97, advertiseFlags = 0x02))
        assertFalse(tracker.passesCheapPreFilter("Space Travel 2", rssi = -60, advertiseFlags = 0x04))
        assertFalse(tracker.passesCheapPreFilter("   ", rssi = -50, advertiseFlags = 0x02))
    }
}
