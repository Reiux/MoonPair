package com.reiux.moonpair.bluetooth

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MoondropProtocolTest {

    @Test
    fun spaceTravel2LegacyTouch_realHardwarePacketRoundTrip() {
        // Real 12-byte capture from Space Travel 2 (`F_EARBUD 0x01 cmd 0x02`)
        val raw = byteArrayOf(
            0x01,
            0x31, // pausePlay:   LR | SINGLE
            0x12, // preItem:     L  | DOUBLE
            0x22, // nextItem:    R  | DOUBLE
            0x30, // volumeUp:    LR | UNDEFINED
            0x30, // volumeDown:  LR | UNDEFINED
            0x31, // pickHang:    LR | SINGLE
            0x35, // screenCall:  LR | LONG_3S
            0x33, // startSiri:   LR | TRIPLE
            0x33, // cancelSiri:  LR | TRIPLE
            0x35, // enableANC:   LR | LONG_3S
            0x35, // disableANC:  LR | LONG_3S
        )

        val parsed = LegacyTouchConfig.fromCurrentPayload(raw)!!
        assertTrue(parsed.enabled)
        assertEquals(11, parsed.entries.size)

        val bySlot = parsed.entries.associateBy { it.slot }
        assertEquals(LegacyTouchEar.BOTH, bySlot[LegacyTouchSlot.PLAY_PAUSE]?.ear)
        assertEquals(LegacyTouchGesture.SINGLE_CLICK, bySlot[LegacyTouchSlot.PLAY_PAUSE]?.gesture)
        assertEquals(LegacyTouchEar.LEFT, bySlot[LegacyTouchSlot.PREVIOUS]?.ear)
        assertEquals(LegacyTouchGesture.DOUBLE_CLICK, bySlot[LegacyTouchSlot.PREVIOUS]?.gesture)
        assertEquals(LegacyTouchEar.RIGHT, bySlot[LegacyTouchSlot.NEXT]?.ear)
        assertEquals(LegacyTouchGesture.DOUBLE_CLICK, bySlot[LegacyTouchSlot.NEXT]?.gesture)
        assertEquals(LegacyTouchGesture.UNDEFINED, bySlot[LegacyTouchSlot.VOLUME_UP]?.gesture)
        assertEquals(LegacyTouchGesture.UNDEFINED, bySlot[LegacyTouchSlot.VOLUME_DOWN]?.gesture)
        assertEquals(LegacyTouchGesture.LONG_PRESS_3S, bySlot[LegacyTouchSlot.ENABLE_ANC]?.gesture)

        // Exact byte-for-byte round trip
        assertArrayEquals(raw, parsed.toSetPayload())

        // Modifying a gesture preserves exact ear nibble and 12-byte length
        val updated = parsed
            .withGesture(LegacyTouchSlot.ENABLE_ANC, LegacyTouchGesture.LONG_PRESS_1S)
            .withGesture(LegacyTouchSlot.DISABLE_ANC, LegacyTouchGesture.LONG_PRESS_1S)
        val encoded = updated.toSetPayload()
        assertEquals(12, encoded.size)
        assertEquals(0x34.toByte(), encoded[10])
        assertEquals(0x34.toByte(), encoded[11])
    }

    @Test
    fun touchV2V3V4_nibblePackingAndHoldMutualExclusion() {
        val v2Bytes = byteArrayOf(
            0x12, // single: L=PLAY_PAUSE(1), R=PREVIOUS(2)
            0x34, // double: L=NEXT(3),       R=VOL_UP(4)
            0x56, // triple: L=VOL_DOWN(5),   R=VOICE_ASSISTANT(6)
            0x70, // hold1s: L=ANC_SWITCH(7), R=UNDEFINED(0)
            0x07, // hold3s: L=UNDEFINED(0),  R=ANC_SWITCH(7)
            0x23, // v3 doubleKnock: L=PREV(2), R=NEXT(3)
            0x45, // v3 tripleKnock: L=VOL+(4), R=VOL-(5)
        )
        val parsed = TouchConfig.fromPayload(v2Bytes)
        assertEquals(TouchAction.PLAY_PAUSE, parsed.left.singleClick)
        assertEquals(TouchAction.PREVIOUS, parsed.right.singleClick)
        assertEquals(TouchAction.ANC_SWITCH, parsed.left.longPress1s)
        assertEquals(TouchAction.UNDEFINED, parsed.left.longPress3s)
        assertEquals(TouchAction.PREVIOUS, parsed.left.doubleKnock)
        assertEquals(TouchAction.VOLUME_DOWN, parsed.right.tripleKnock)

        assertArrayEquals(v2Bytes.copyOfRange(0, 5), parsed.toPayload())
        assertArrayEquals(v2Bytes, parsed.toPayloadV3())

        // Verify per-earbud mutual exclusion: setting Hold 3s on Left clears Hold 1s on Left only
        val nextLeft = parsed.left.withAction(TouchGestureSlot.LONG_PRESS_3S, TouchAction.VOICE_ASSISTANT)
        assertEquals(TouchAction.VOICE_ASSISTANT, nextLeft.longPress3s)
        assertEquals(TouchAction.UNDEFINED, nextLeft.longPress1s)

        // Setting Hold 1s on Right clears Hold 3s on Right
        val nextRight = parsed.right.withAction(TouchGestureSlot.LONG_PRESS_1S, TouchAction.ANC_SWITCH)
        assertEquals(TouchAction.ANC_SWITCH, nextRight.longPress1s)
        assertEquals(TouchAction.UNDEFINED, nextRight.longPress3s)
    }

    @Test
    fun ancSwitchOrder_allSixPermutationsRoundTrip() {
        for (order in AncSwitchOrder.entries) {
            assertEquals(order, AncSwitchOrder.fromWire(order.wireCode))
            assertEquals(order, AncSwitchOrder.fromModes(order.modes))
        }
        assertEquals(0, AncSwitchOrder.ON_OFF_TP.wireCode)
        assertEquals(1, AncSwitchOrder.OFF_ON_TP.wireCode)
        assertEquals(2, AncSwitchOrder.TP_ON_OFF.wireCode)
        assertEquals(3, AncSwitchOrder.ON_TP_OFF.wireCode)
        assertEquals(4, AncSwitchOrder.OFF_TP_ON.wireCode)
        assertEquals(5, AncSwitchOrder.TP_OFF_ON.wireCode)
    }

    @Test
    fun displayEarbudBattery_doesNotLeakOverallBatteryIntoOfflineEarbud() {
        // When Right is online (100%) and Left is in-case (null), HFP overallBattery (100%)
        // MUST NOT overwrite Left to 100%!
        val singleRight = MoondropDeviceState(
            leftBattery = null,
            rightBattery = 100,
            overallBattery = 100,
        )
        assertNull(singleRight.displayLeftBattery)
        assertEquals(100, singleRight.displayRightBattery)

        // When Left is online (70%) and Right is offline (null)
        val singleLeft = MoondropDeviceState(
            leftBattery = 70,
            rightBattery = null,
            overallBattery = 70,
        )
        assertEquals(70, singleLeft.displayLeftBattery)
        assertNull(singleLeft.displayRightBattery)

        // Before GAIA reports either side (and not currently handshaking over GAIA), fallback to overallBattery is allowed
        val preGaia = MoondropDeviceState(
            leftBattery = null,
            rightBattery = null,
            overallBattery = 85,
        )
        assertEquals(85, preGaia.displayLeftBattery)
        assertEquals(85, preGaia.displayRightBattery)

        // While GAIA is connecting/handshaking on a dual-earbud TWS model, do NOT mirror HFP overallBattery
        // onto both earbuds (prevents a 1-2s flash of both buds online when only one earbud was removed).
        val handshaking = MoondropDeviceState(
            isConnecting = true,
            leftBattery = null,
            rightBattery = null,
            overallBattery = 100,
        )
        assertNull(handshaking.displayLeftBattery)
        assertNull(handshaking.displayRightBattery)

        val gaiaAwaitingFirstBattery = MoondropDeviceState(
            isConnecting = false,
            protocolType = ProtocolType.GAIA_RFCOMM,
            leftBattery = null,
            rightBattery = null,
            overallBattery = 100,
        )
        assertNull(gaiaAwaitingFirstBattery.displayLeftBattery)
        assertNull(gaiaAwaitingFirstBattery.displayRightBattery)

        // Once GAIA battery fallback is allowed (e.g. firmware lacks F_BATTERY or grace timer elapsed),
        // HFP overallBattery is shown cleanly instead of leaving UI blank.
        val gaiaWithoutBatteryFeature = gaiaAwaitingFirstBattery.copy(gaiaBatteryFallbackAllowed = true)
        assertEquals(100, gaiaWithoutBatteryFeature.displayLeftBattery)
        assertEquals(100, gaiaWithoutBatteryFeature.displayRightBattery)
    }

    @Test
    fun deviceProfiles_touchAndFeatureCapabilitiesMatchMoondropCdn() {
        val st2 = DeviceProfiles.resolve("Space Travel 2")
        assertTrue(st2.supportsTouchSettings)
        assertEquals(TouchProtocol.LEGACY_EARBUD_V1, st2.touchProtocol)
        assertFalse(st2.supportsPromptVoiceSwitch)
        assertEquals(0x08, st2.ancSwitchFeatureId)

        val pudding = DeviceProfiles.resolve("MOONDROP Pudding")
        assertTrue(pudding.supportsTouchSettings)
        assertEquals(TouchProtocol.MODERN_V2, pudding.touchProtocol)
        assertTrue(pudding.supportsPromptVoiceSwitch)
        assertTrue(pudding.supportsLhdc)
        assertTrue(pudding.supportsCaseBattery)
        assertEquals(0x20, pudding.ancSwitchFeatureId)

        val ga2 = DeviceProfiles.resolve("Moondrop Golden Ages 2")
        assertEquals(TouchProtocol.MODERN_V2, ga2.touchProtocol)
        assertTrue(ga2.supportsSpatial)
        assertTrue(ga2.supportsLhdc)
        assertTrue(ga2.supportsLdac)

        val ga1 = DeviceProfiles.resolve("Moondrop Golden Ages")
        assertEquals(TouchProtocol.LEGACY_EARBUD_V1, ga1.touchProtocol)

        val sparks = DeviceProfiles.resolve("Moondrop Sparks")
        assertFalse(sparks.supportsTouchSettings)

        val evo2 = DeviceProfiles.resolve("MOONDROP EVO 2")
        assertEquals(TouchProtocol.MODERN_V2, evo2.touchProtocol)
        assertTrue(evo2.hidesSingleTapTouch)
        assertTrue(evo2.supportsLc3)

        val zzz = DeviceProfiles.resolve("ZZZ-ANGELS-OWS")
        assertEquals(TouchProtocol.MODERN_V2, zzz.touchProtocol)
        assertTrue(zzz.hidesSingleTapTouch)
        assertTrue(zzz.supportsDynamicBass)
        assertTrue(zzz.supportedAncModes.isEmpty())

        val robin = DeviceProfiles.resolve("Robin's earphones")
        assertEquals(TouchProtocol.LEGACY_EARBUD_V1, robin.touchProtocol)
        assertTrue(robin.supportsWearDetection)

        val dots = DeviceProfiles.resolve("MOONDROP Dots")
        assertEquals(0x21, dots.ancSwitchFeatureId)
        assertTrue(dots.supportsLc3)
        assertEquals(TouchProtocol.MODERN_V2, dots.touchProtocol)
    }

    @Test
    fun firmwareUpdateChecker_semverComparison() {
        assertTrue(com.reiux.moonpair.network.FirmwareUpdateChecker.isNewerVersion("1.6.0", "1.5.0"))
        assertTrue(com.reiux.moonpair.network.FirmwareUpdateChecker.isNewerVersion("1.10.0", "1.6.0"))
        assertTrue(com.reiux.moonpair.network.FirmwareUpdateChecker.isNewerVersion("v3.5.6", "3.5.2"))
        assertFalse(com.reiux.moonpair.network.FirmwareUpdateChecker.isNewerVersion("1.6.0", "1.6.0"))
        assertFalse(com.reiux.moonpair.network.FirmwareUpdateChecker.isNewerVersion("1.6.0", "v1.6.0"))
        assertFalse(com.reiux.moonpair.network.FirmwareUpdateChecker.isNewerVersion("1.5.9", "1.6.0"))
        assertFalse(com.reiux.moonpair.network.FirmwareUpdateChecker.isNewerVersion("", "1.6.0"))
    }

    @Test
    fun firmwareUpdateChecker_localeRoutingAndTranslationParser() {
        assertNull(com.reiux.moonpair.network.FirmwareUpdateChecker.targetLangForLocale(java.util.Locale.SIMPLIFIED_CHINESE))
        assertNull(com.reiux.moonpair.network.FirmwareUpdateChecker.targetLangForLocale(java.util.Locale.forLanguageTag("zh-Hans")))
        assertEquals("zh-TW", com.reiux.moonpair.network.FirmwareUpdateChecker.targetLangForLocale(java.util.Locale.TRADITIONAL_CHINESE))
        assertEquals("zh-TW", com.reiux.moonpair.network.FirmwareUpdateChecker.targetLangForLocale(java.util.Locale.forLanguageTag("zh-Hant")))
        assertEquals("en", com.reiux.moonpair.network.FirmwareUpdateChecker.targetLangForLocale(java.util.Locale.US))

        val sampleJson = """[[["Added prompt sound controls\n","增加提示音设置\n",null,null,10],["Fixed dual-device bug","修复双设备问题",null,null,10]]]"""
        assertEquals(
            "Added prompt sound controls\nFixed dual-device bug",
            com.reiux.moonpair.network.FirmwareUpdateChecker.parseTranslateResponse(sampleJson),
        )
    }

    @Test
    fun peEqCodec_fiveBandAndTenBandChunkingMatchOfficialBluetrumAndQualcomm() {
        // 5-band Bluetrum (Space Travel 2): single chunk [0x00, 0x04, preamp, 5*7B] = 39 bytes
        val fiveBands = List(5) { idx ->
            PeEqCodec.Band(
                freq = listOf(60, 230, 910, 3600, 14000)[idx],
                gainDb = (idx - 2) * 1.5f,
                q = 1.0f + idx * 0.25f,
                filterType = if (idx == 0) PeEqCodec.FilterType.LOW_SHELF else PeEqCodec.FilterType.PEAKING,
            )
        }
        val fiveProfile = PeEqCodec.Profile(preampDb = -2.5f, bands = fiveBands)
        val fiveChunks = PeEqCodec.encodeChunks(fiveProfile, maxBandsPerChunk = 7, hasPreamp = true)
        assertEquals(1, fiveChunks.size)
        assertEquals(39, fiveChunks[0].size)
        assertEquals(0x00.toByte(), fiveChunks[0][0])
        assertEquals(0x04.toByte(), fiveChunks[0][1])
        assertTrue(PeEqCodec.roundTrips(fiveChunks[0]))

        // 10-band Bluetrum (Pudding / Mirage / Sparxie / Dots / The Garden / EVO 2):
        // Official Lbp4.w splits into max 7 bands per packet: [0..6]=53B + [7..9]=25B
        val tenBands = PeEqCodec.TEN_BAND_DEFAULT_FREQS.mapIndexed { idx, hz ->
            PeEqCodec.Band(freq = hz, gainDb = ((idx % 5) - 2) * 1.0f, q = 1.41f)
        }
        val tenProfile = PeEqCodec.Profile(preampDb = -3.0f, bands = tenBands)
        val tenChunks = PeEqCodec.encodeChunks(tenProfile, maxBandsPerChunk = 7, hasPreamp = true)
        assertEquals(2, tenChunks.size)
        assertEquals(53, tenChunks[0].size)
        assertEquals(0x00.toByte(), tenChunks[0][0])
        assertEquals(0x06.toByte(), tenChunks[0][1])
        assertEquals(25, tenChunks[1].size)
        assertEquals(0x07.toByte(), tenChunks[1][0])
        assertEquals(0x09.toByte(), tenChunks[1][1])
        assertTrue(PeEqCodec.roundTrips(tenChunks[0]))
        assertTrue(PeEqCodec.roundTrips(tenChunks[1]))

        // Single-packet 10-band readback (74B with header [0x00, 0x09]) must also round-trip as editable
        val singleTen = PeEqCodec.encode(tenProfile, hasPreamp = true)
        assertEquals(74, singleTen.size)
        assertEquals(0x00.toByte(), singleTen[0])
        assertEquals(0x09.toByte(), singleTen[1])
        assertTrue(PeEqCodec.roundTrips(singleTen))

        // 2-byte-header Qualcomm GAIA 0x05 (no preamp, 2 + 5*7 = 37 bytes)
        val qccFive = PeEqCodec.encode(fiveProfile, hasPreamp = false)
        assertEquals(37, qccFive.size)
        val decodedQcc = PeEqCodec.decodeChunk(qccFive)!!
        assertFalse(decodedQcc.hasPreamp)
        assertEquals(0, decodedQcc.startBand)
        assertEquals(4, decodedQcc.endBand)
        assertEquals(5, decodedQcc.bands.size)
        assertTrue(PeEqCodec.roundTrips(qccFive))
    }

    @Test
    fun airohaBleWrapper_wrapAndUnwrapRoundTrips() {
        // Qualcomm vendor 0x001D, F_BASIC (0x00), PDU_RESPONSE (2), C_BASIC_GET_GAIA_VERSION (0x00), payload [0x03]
        val barePdu = byteArrayOf(0x00, 0x1D, 0x01, 0x00, 0x03)
        val wrapped = GaiaBleFraming.wrap(barePdu, useAirohaWrapper = true)
        assertEquals(9, wrapped.size)
        assertEquals(0xFF.toByte(), wrapped[0])
        assertEquals(0x01.toByte(), wrapped[1])
        assertEquals(0x00.toByte(), wrapped[2])
        assertEquals(5.toByte(), wrapped[3])
        assertTrue(GaiaBleFraming.isAirohaWrapped(wrapped))

        val unwrapped = GaiaBleFraming.unwrap(wrapped)
        assertArrayEquals(barePdu, unwrapped)
        // Bare PDU passes through untouched
        assertFalse(GaiaBleFraming.isAirohaWrapped(barePdu))
        assertArrayEquals(barePdu, GaiaBleFraming.unwrap(barePdu))
    }

    @Test
    fun deviceProfiles_edge2SingerAdaptiveAndGainDefaultsFixed() {
        // Official libapp.so advertises "MOONDROPEDGE2" without spaces
        val edge2Compact = DeviceProfiles.resolveBt("MOONDROPEDGE2")
        assertEquals("EDGE 2", edge2Compact.keyword)
        assertEquals(4, edge2Compact.ancV2SetMap?.get(AncMode.ADAPTIVE))
        assertTrue(edge2Compact.isSingleBattery)
        assertFalse(edge2Compact.supportsAncSwitchConf)

        // "Singer" and "MOONDROP Singer" must match SINGER HEADPHONE instead of DEFAULT
        assertEquals("SINGER HEADPHONE", DeviceProfiles.resolveBt("Singer").keyword)
        assertEquals("SINGER HEADPHONE", DeviceProfiles.resolveBt("MOONDROP Singer").keyword)
        assertFalse(DeviceProfiles.resolveBt("Singer").supportsAncSwitchConf)

        // Nicole Reeyn & The Garden now map ADAPTIVE via ancV2SetMap; The Garden uses clean-room AirohaPeqCodec
        assertEquals(4, DeviceProfiles.resolveBt("Nicole Reeyn").ancV2SetMap?.get(AncMode.ADAPTIVE))
        val theGarden = DeviceProfiles.resolveBt("MOONDROP The Garden")
        assertEquals(4, theGarden.ancV2SetMap?.get(AncMode.ADAPTIVE))
        assertTrue(theGarden.usesAirohaPeq)
        val gardenState = MoondropDeviceState(deviceName = "MOONDROP The Garden", isConnected = true)
        assertTrue(gardenState.effectivePeqSupported)
        assertNull(gardenState.peqRequiredFirmwareVersion)
        assertFalse(DeviceProfiles.resolveBt("MOONDROP Pudding").usesAirohaPeq)
        assertFalse(DeviceProfiles.resolveBt("MOONDROP Space Travel 2").usesAirohaPeq)

        // Default gainSetMap matches verified Moondrop GAIA wire order (LOW=2, MEDIUM=1, HIGH=0)
        val moca = DeviceProfiles.resolveBt("MOONDROP Moca")
        assertEquals(2, moca.gainSetMap[GainLevel.LOW])
        assertEquals(1, moca.gainSetMap[GainLevel.MEDIUM])
        assertEquals(0, moca.gainSetMap[GainLevel.HIGH])
        assertEquals(4, moca.acSetMap[AncMode.TRANSPARENCY])
        assertEquals(3, moca.acSetMap[AncMode.WIND])

        // Bluetooth resolution must never collide with short USB DAC keywords like "May"
        assertFalse(DeviceProfiles.resolveBt("May").isUsbDevice)
    }

    @Test
    fun airohaPeqCodec_bitExactFullMultiRateBlobsAndGaiaChunks() {
        fun sha256Hex(bytes: ByteArray): String =
            java.security.MessageDigest.getInstance("SHA-256")
                .digest(bytes)
                .joinToString("") { "%02x".format(it) }

        val f5 = doubleArrayOf(60.0, 230.0, 910.0, 3600.0, 14000.0)
        val q5 = doubleArrayOf(1.0, 1.4, 2.0, 1.2, 0.707)
        val flat5Gains = doubleArrayOf(0.0, 0.0, 0.0, 0.0, 0.0)
        val v5Gains = doubleArrayOf(4.5, -2.0, 0.5, 3.0, -1.5)

        val f10 = doubleArrayOf(31.0, 62.0, 125.0, 250.0, 500.0, 1000.0, 2000.0, 4000.0, 8000.0, 16000.0)
        val q10 = DoubleArray(10) { 1.41 }
        val v10Gains = doubleArrayOf(6.0, 4.5, 2.0, -1.5, -3.0, 0.0, 2.5, 4.0, -2.0, 3.5)
        val hot10Gains = doubleArrayOf(12.0, 10.0, 8.0, 6.0, 4.0, -6.0, 9.0, 11.0, -8.0, 7.0)

        val flat5Blob = AirohaPeqCodec.encodeFullBlob(f5, flat5Gains, q5)
        assertEquals(444, flat5Blob.size)
        assertEquals("8266e5ff34c6e0c6a6e5d723b14800e01afa1734dd55db9acb0b241fd7c30529", sha256Hex(flat5Blob))

        val v5Blob = AirohaPeqCodec.encodeFullBlob(f5, v5Gains, q5)
        assertEquals(444, v5Blob.size)
        assertEquals("836c9f3321df47fdd468a1c532e89083f2be216255391048d498a62017d4bb2d", sha256Hex(v5Blob))

        val v10Blob = AirohaPeqCodec.encodeFullBlob(f10, v10Gains, q10)
        assertEquals(844, v10Blob.size)
        assertEquals("d2d7391a38de908c3455f67eff91329ffd393229d327795222dacb966bc54ab3", sha256Hex(v10Blob))

        val hot10Blob = AirohaPeqCodec.encodeFullBlob(f10, hot10Gains, q10)
        assertEquals(844, hot10Blob.size)
        assertEquals("f4829f94f646e5e414fb19cf6b4545d964a2723264ad051b28e41169eb3fdbc8", sha256Hex(hot10Blob))

        // Verify PeEqCodec.Profile -> 14 x 64-byte GAIA cmd 0x06 chunks + 74-byte cmd 0x07 metadata
        val v10Profile = PeEqCodec.Profile(
            preampDb = -4.0f,
            bands = f10.indices.map { PeEqCodec.Band(f10[it].toInt(), v10Gains[it].toFloat(), 1.41f) },
        )
        val chunks = AirohaPeqCodec.encodeGaiaChunks(v10Profile)
        assertEquals(14, chunks.size)
        chunks.forEachIndexed { idx, pkt ->
            assertEquals(64, pkt.size)
            assertEquals(idx.toByte(), pkt[0])
        }
        assertEquals(0x04.toByte(), chunks[0][1])
        assertEquals(0x00.toByte(), chunks[0][2])
        assertEquals(0x00.toByte(), chunks[0][3])
        assertEquals(0x00.toByte(), chunks[0][4])
        assertEquals(0x01.toByte(), chunks[0][5])
        assertEquals(0x00.toByte(), chunks[0][6])
        assertEquals(103.toByte(), chunks[0][7])
        assertEquals(0x00.toByte(), chunks[0][8])

        val meta = AirohaPeqCodec.encodeMetadataPacket(v10Profile)
        assertEquals(74, meta.size)
        assertEquals(0x00.toByte(), meta[0])
        assertEquals(0x09.toByte(), meta[1])
        assertTrue(PeEqCodec.roundTrips(meta))
    }

    @Test
    fun peEqCodec_rejectsOutOfRangeBandIndicesAndEvaluatesZeroDbPassFilters() {
        // Malformed chunk claiming bands 32..36 must be rejected so persisted EQ never exceeds MAX_BANDS
        val badChunk = ByteArray(4 + 5 * 7)
        badChunk[0] = 32
        badChunk[1] = 36
        assertNull(PeEqCodec.decodeChunk(badChunk))

        // 0 dB LOW_PASS filter at 1000 Hz must attenuate 10 kHz rather than being skipped
        val lpProfile = PeEqCodec.Profile(
            preampDb = 0f,
            bands = listOf(PeEqCodec.Band(freq = 1000, gainDb = 0f, q = 0.707f, filterType = PeEqCodec.FilterType.LOW_PASS)),
        )
        val mag10k = PeEqCodec.magnitudeDb(lpProfile, 10000.0)
        assertTrue("Expected significant low-pass attenuation at 10 kHz, got $mag10k dB", mag10k < -30.0)
    }

    @Test
    fun airohaPeqCodec_handlesNonFiniteInputsAndLowSampleRateWithoutThrowing() {
        val shorts = AirohaPeqCodec.encodeSampleRateShorts(
            sampleRateHz = Double.NaN,
            freqs = doubleArrayOf(Double.NaN, 25000.0),
            gains = doubleArrayOf(Double.NaN, 3.0),
            qs = doubleArrayOf(Double.POSITIVE_INFINITY, 0.0),
        )
        assertEquals(2 * 10 + 3, shorts.size)
        assertEquals(2.toShort(), shorts[0])
    }

    @Test
    fun firmwareUpdateChecker_compactModelKeyMatchesSpacelessAndRomanNumeralCatalogNames() {
        assertEquals(
            com.reiux.moonpair.network.FirmwareUpdateChecker.compactModelKey("DAWN PRO2"),
            com.reiux.moonpair.network.FirmwareUpdateChecker.compactModelKey("MOONDROP Dawn Pro 2"),
        )
        assertEquals(
            com.reiux.moonpair.network.FirmwareUpdateChecker.compactModelKey("Moondrop U.C.T.S."),
            com.reiux.moonpair.network.FirmwareUpdateChecker.compactModelKey("U.C.T.S"),
        )
        assertEquals(
            com.reiux.moonpair.network.FirmwareUpdateChecker.compactModelKey("LAPLACE-OBA-Ⅱ"),
            com.reiux.moonpair.network.FirmwareUpdateChecker.compactModelKey("Laplace-OBA-II"),
        )
        assertEquals(
            com.reiux.moonpair.network.FirmwareUpdateChecker.compactModelKey("E.S.combo"),
            com.reiux.moonpair.network.FirmwareUpdateChecker.compactModelKey("MOONDROP E.S. combo"),
        )
        // Cross-generation isolation: "dawn pro" must NEVER fall back to "dawn pro 2"
        val sampleMap = mapOf(
            "dawn pro 2" to "uuid-dp2",
            "dawnpro2" to "uuid-dp2",
            "space travel 2 ultra" to "uuid-st2u",
            "spacetravel2ultra" to "uuid-st2u",
        )
        assertNull(com.reiux.moonpair.network.FirmwareUpdateChecker.resolveUuidFromMap(sampleMap, "dawn pro"))
        assertNull(com.reiux.moonpair.network.FirmwareUpdateChecker.resolveUuidFromMap(sampleMap, "space travel"))
        assertEquals("uuid-dp2", com.reiux.moonpair.network.FirmwareUpdateChecker.resolveUuidFromMap(sampleMap, "dawn pro 2"))
    }

    @Test
    fun eqPreviewSequence_advancesAcrossAllDevicesAndCancelsSupersededPreview() {
        val sequencer = EqPreviewSequencer()
        val firstSeq = sequencer.next()
        assertTrue(sequencer.isCurrent(firstSeq))

        val secondSeq = sequencer.next()
        assertFalse(sequencer.isCurrent(firstSeq))
        assertTrue(sequencer.isCurrent(secondSeq))
    }

    @Test
    fun customAncOverride_mapsTxAndRxBidirectionallyIncludingAdaptive() {
        val map4 = listOf(10, 20, 30, 40)
        assertEquals(10, CustomAncOverrideMapper.txCode(AncMode.NORMAL, map4))
        assertEquals(20, CustomAncOverrideMapper.txCode(AncMode.ANC, map4))
        assertEquals(30, CustomAncOverrideMapper.txCode(AncMode.TRANSPARENCY, map4))
        assertEquals(40, CustomAncOverrideMapper.txCode(AncMode.WIND, map4))
        assertNull(CustomAncOverrideMapper.txCode(AncMode.ADAPTIVE, map4))

        assertEquals(AncMode.NORMAL, CustomAncOverrideMapper.rxMode(10, map4))
        assertEquals(AncMode.ANC, CustomAncOverrideMapper.rxMode(20, map4))
        assertEquals(AncMode.TRANSPARENCY, CustomAncOverrideMapper.rxMode(30, map4))
        assertEquals(AncMode.WIND, CustomAncOverrideMapper.rxMode(40, map4))
        assertNull(CustomAncOverrideMapper.rxMode(99, map4))

        val map5 = listOf(10, 20, 30, 40, 50)
        assertEquals(50, CustomAncOverrideMapper.txCode(AncMode.ADAPTIVE, map5))
        assertEquals(AncMode.ADAPTIVE, CustomAncOverrideMapper.rxMode(50, map5))
    }

    @Test
    fun deviceProfiles_blockResolvesAsNonAncEarbudNotDefault() {
        val exact = DeviceProfiles.resolveBt("Block")
        assertEquals("BLOCK", exact.keyword)
        assertEquals("MOONDROP Block", exact.displayModel)
        assertTrue(exact.supportedAncModes.isEmpty())
        assertFalse(exact.supportsAncSwitchConf)
        assertFalse(exact.supportsGain)

        val branded = DeviceProfiles.resolveBt("MOONDROP Block")
        assertEquals("BLOCK", branded.keyword)
        assertTrue(DeviceProfiles.isMoondropBtDevice("Block"))
        assertTrue(DeviceProfiles.isMoondropBtDevice("MOONDROP Block"))
        assertFalse(DeviceProfiles.isMoondropBtDevice("Ad Block"))
    }
}
