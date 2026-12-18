package com.reiux.moonpair.usb

import com.reiux.moonpair.bluetooth.PeEqCodec
import com.reiux.moonpair.bluetooth.UsbCapabilities
import com.reiux.moonpair.bluetooth.UsbGainStyle
import com.reiux.moonpair.bluetooth.UsbProtocolFamily
import com.reiux.moonpair.prefs.SavedEqPreset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class IemRigEngineTest {

    private val comtureCaps = UsbCapabilities(
        protocolFamily = UsbProtocolFamily.COMTURE,
        supportsHardwareEq = false,
        supportsVolume = true,
        gainStyle = UsbGainStyle.TWO_STEP_LOW_HIGH,
        supportsDacFilter = true,
    )

    private val spvCaps = UsbCapabilities(
        protocolFamily = UsbProtocolFamily.SPV,
        supportsHardwareEq = true,
        supportsHardwareEqPresets = true,
        bandCount = 10,
        gainStyle = UsbGainStyle.TWO_STEP_LOW_HIGH,
        supportsDacFilter = true,
        supportsAmpMode = true,
    )

    private val echoCaps = UsbCapabilities(
        protocolFamily = UsbProtocolFamily.WALKPLAY_ECHO_A,
        supportsHardwareEq = true,
        bandCount = 5,
    )

    @Test
    fun safeVolumeCap_isStrictlyDownwardOnlyOnBothComtureAndMediaStream() {
        val rig = IemRigProfile(
            id = "r1",
            name = "Blessing 3",
            safeVolumeCapPct = 45,
            gainTier = 1,
        )

        // Comture: current volume 80% > 45% -> lowers to 45%
        val comtureDrop = RigSwitchPlanner.planSwitch(rig, comtureCaps, emptyList(), currentHardwareVolPct = 80)
        assertEquals(VolumeCapTarget.HARDWARE_COMTURE, comtureDrop.volumeCapTarget)
        assertEquals(45, comtureDrop.targetVolumePct)

        // Comture: current volume 30% <= 45% -> MUST NOT raise volume!
        val comtureSafe = RigSwitchPlanner.planSwitch(rig, comtureCaps, emptyList(), currentHardwareVolPct = 30)
        assertEquals(VolumeCapTarget.NONE, comtureSafe.volumeCapTarget)
        assertNull(comtureSafe.targetVolumePct)

        // Non-Comture USB DAC: uses Android STREAM_MUSIC cap, downward-only
        val mediaDrop = RigSwitchPlanner.planSwitch(rig, spvCaps, emptyList(), currentMediaVolPct = 70)
        assertEquals(VolumeCapTarget.ANDROID_MEDIA_STREAM, mediaDrop.volumeCapTarget)
        assertEquals(45, mediaDrop.targetVolumePct)

        val mediaSafe = RigSwitchPlanner.planSwitch(rig, spvCaps, emptyList(), currentMediaVolPct = 40)
        assertEquals(VolumeCapTarget.NONE, mediaSafe.volumeCapTarget)
        assertNull(mediaSafe.targetVolumePct)
    }

    @Test
    fun capabilityFiltering_neverEmitsUnsupportedControlsForEchoAOrComture() {
        val preset = SavedEqPreset(
            id = "eq-1",
            name = "Harman 2019",
            preampDb = -2f,
            bands = listOf(PeEqCodec.Band(100, 2f, 0.8f)),
        )
        val fullRig = IemRigProfile(
            id = "r2",
            name = "Variations",
            peqPresetId = "eq-1",
            dacFilterIndex = 2,
            gainTier = 1,
            ampMode = 1,
            micEncEnabled = true,
            micMonitorEnabled = true,
        )

        // Echo-A has EQ only — no DAC filter, gain, amp, or mic
        val echoPlan = RigSwitchPlanner.planSwitch(fullRig, echoCaps, listOf(preset))
        assertEquals("eq-1", echoPlan.ramPeqPreset?.id)
        assertNull(echoPlan.dacFilterIndex)
        assertNull(echoPlan.twoStepOutputMode)
        assertNull(echoPlan.ampMode)
        assertNull(echoPlan.micEncEnabled)
        assertNull(echoPlan.micMonitorEnabled)

        // Comture has filter + 2-step gain, NO hardware EQ or amp mode
        val comturePlan = RigSwitchPlanner.planSwitch(fullRig, comtureCaps, listOf(preset))
        assertNull(comturePlan.ramPeqPreset)
        assertEquals(2, comturePlan.dacFilterIndex)
        assertEquals(1, comturePlan.twoStepOutputMode)
        assertNull(comturePlan.ampMode)
    }

    @Test
    fun sharedVsPinnedScopeAndPersistence_roundTripsCleanly() {
        val shared = IemRigProfile(id = "shared-1", name = "Chu II", formFactor = IemFormFactor.IEM, safeVolumeCapPct = 50)
        val pinned = IemRigProfile(
            id = "pinned-1",
            name = "HD600",
            formFactor = IemFormFactor.HEADPHONE,
            pinnedDacKey = "DAC:35D8:011D:M_DAWN_PRO_2",
            gainTier = 1,
            ampMode = 1,
            dacFilterIndex = 5, // DacFilterMode.NON_OS.wireCode == 5
            peqPresetId = "preset-hd600",
            customFrCurveId = "fr-hd600",
        )

        val encoded = RigSwitchPlanner.encodeRigs(listOf(shared, pinned))
        val decoded = RigSwitchPlanner.decodeRigs(encoded)
        assertEquals(2, decoded.size)
        assertEquals(pinned, decoded[1])

        val forDawn = RigSwitchPlanner.availableRigsForDac(decoded, "DAC:35D8:011D:M_DAWN_PRO_2")
        assertEquals(2, forDawn.size)
        val forEcho = RigSwitchPlanner.availableRigsForDac(decoded, "DAC:3302:12C5:M_ECHO_A")
        assertEquals(1, forEcho.size)
        assertTrue(forEcho.first().id == "shared-1")
    }
}
