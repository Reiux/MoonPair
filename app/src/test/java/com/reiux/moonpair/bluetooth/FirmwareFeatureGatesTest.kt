package com.reiux.moonpair.bluetooth

import com.reiux.moonpair.network.FirmwareUpdateChecker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FirmwareFeatureGatesTest {

    private fun simulatedState(model: String, fw: String?): MoondropDeviceState {
        val profile = DeviceProfiles.resolve(model)
        return MoondropDeviceState(
            deviceName = model,
            activeProfileName = profile.keyword,
            firmwareVersion = fw,
            isConnected = true,
            supportedAncModes = profile.supportedAncModes,
            supportsWind = profile.supportsWind,
            supportsGain = profile.supportsGain,
            supportsLed = profile.supportsLed,
            dualDeviceSupported = profile.supportsDualDevice,
            promptSoundSupported = profile.supportsPromptSound,
            promptVoiceSwitchSupported = profile.supportsPromptVoiceSwitch,
            touchSupported = profile.supportsTouchSettings,
            lhdcSupported = profile.supportsLhdc,
            ldacSupported = profile.supportsLdac,
            lc3Supported = profile.supportsLc3,
            wearDetectionSupported = profile.supportsWearDetection,
            dynamicBassSupported = profile.supportsDynamicBass,
        )
    }

    @Test
    fun versionAtLeastComparison() {
        assertTrue(FirmwareUpdateChecker.isVersionAtLeast("1.2.5", "1.2.4"))
        assertTrue(FirmwareUpdateChecker.isVersionAtLeast("1.2.4", "1.2.4"))
        assertFalse(FirmwareUpdateChecker.isVersionAtLeast("1.1.3", "1.2.4"))
        assertFalse(FirmwareUpdateChecker.isVersionAtLeast("1.0.0", "1.1.3"))
        assertTrue(FirmwareUpdateChecker.isVersionAtLeast("3.5.6", "3.5.5"))
        assertFalse(FirmwareUpdateChecker.isVersionAtLeast("3.5.2", "3.5.5"))
        assertTrue(FirmwareUpdateChecker.isVersionAtLeast("v1.6.0", "1.6.0"))
    }

    @Test
    fun mocaFeatureGatesMatchOfficialMilestones() {
        val v100 = simulatedState("MOONDROP MOCA", "1.0.0")
        assertFalse(v100.effectiveDualDeviceSupported)
        assertFalse(v100.effectiveSupportsLed)
        assertFalse(v100.effectiveWearDetectionSupported)
        assertFalse(v100.effectiveLc3Supported)
        assertFalse(v100.effectivePromptSoundSupported)

        val v113 = simulatedState("MOONDROP MOCA", "1.1.3")
        assertFalse(v113.effectiveDualDeviceSupported)
        assertTrue(v113.effectiveSupportsLed)
        assertTrue(v113.effectiveWearDetectionSupported)
        assertTrue(v113.effectiveLc3Supported)
        assertFalse(v113.effectivePromptSoundSupported)

        val v125 = simulatedState("MOONDROP MOCA", "1.2.5")
        assertTrue(v125.effectiveDualDeviceSupported)
        assertFalse(v125.effectiveDualTimeoutSupported)
        assertTrue(v125.effectiveSupportsLed)
        assertTrue(v125.effectiveWearDetectionSupported)
        assertTrue(v125.effectiveLc3Supported)
        assertFalse(v125.effectivePromptSoundSupported)
    }

    @Test
    fun spaceTravel2AndUltraFeatureGates() {
        val st2v120 = simulatedState("MOONDROP Space Travel 2", "1.2.0")
        assertTrue(st2v120.effectiveDualDeviceSupported)
        assertFalse(st2v120.effectiveDualTimeoutSupported)
        assertFalse(st2v120.effectivePromptSoundSupported)
        assertFalse(st2v120.effectivePeqSupported)
        assertEquals("1.3.0", st2v120.peqRequiredFirmwareVersion)

        val st2v150 = simulatedState("MOONDROP Space Travel 2", "1.5.0")
        assertTrue(st2v150.effectivePeqSupported)
        assertTrue(st2v150.effectiveDualTimeoutSupported)
        assertFalse(st2v150.effectivePromptSoundSupported)

        val st2v160 = simulatedState("MOONDROP Space Travel 2", "1.6.0")
        assertTrue(st2v160.effectivePromptSoundSupported)

        val st2u130 = simulatedState("MOONDROP Space Travel 2 Ultra", "1.3.0")
        assertTrue(st2u130.effectiveDualDeviceSupported)
        assertFalse(st2u130.effectiveDualTimeoutSupported)
        assertFalse(st2u130.effectivePromptSoundSupported)

        val st2u160 = simulatedState("MOONDROP Space Travel 2 Ultra", "1.6.0")
        assertTrue(st2u160.effectiveDualTimeoutSupported)
        assertTrue(st2u160.effectivePromptSoundSupported)
    }

    @Test
    fun puddingFeatureGatesMatchOfficialMilestones() {
        val v303 = simulatedState("MOONDROP Pudding", "3.0.3")
        assertFalse(v303.effectiveDualDeviceSupported)
        assertFalse(v303.effectivePromptSoundSupported)
        assertFalse(v303.effectivePromptVoiceSwitchSupported)
        assertFalse(v303.effectiveSupportsLed)
        assertFalse(v303.effectiveLhdcSupported)
        assertFalse(v303.effectiveTouchSupported)
        assertFalse(v303.effectivePeqSupported)
        assertFalse(AncMode.ADAPTIVE in v303.effectiveSupportedAncModes)
        assertFalse(AncMode.WIND in v303.effectiveSupportedAncModes)

        val v326 = simulatedState("MOONDROP Pudding", "3.2.6")
        assertTrue(v326.effectiveDualDeviceSupported)
        assertTrue(v326.effectivePromptSoundSupported)
        assertFalse(v326.effectivePromptVoiceSwitchSupported)
        assertFalse(v326.effectiveSupportsLed)
        assertTrue(AncMode.ADAPTIVE in v326.effectiveSupportedAncModes)
        assertFalse(AncMode.WIND in v326.effectiveSupportedAncModes)

        val v336 = simulatedState("MOONDROP Pudding", "3.3.6")
        assertTrue(v336.effectivePromptVoiceSwitchSupported)
        assertFalse(v336.effectiveSupportsLed)

        val v352 = simulatedState("MOONDROP Pudding", "3.5.2")
        assertTrue(v352.effectiveSupportsLed)
        assertFalse(AncMode.WIND in v352.effectiveSupportedAncModes)

        val v355 = simulatedState("MOONDROP Pudding", "3.5.5")
        assertTrue(AncMode.WIND in v355.effectiveSupportedAncModes)
    }

    @Test
    fun edgePillGoldenAgesLaplaceAndLegacyModels() {
        val edge111 = simulatedState("MOONDROP EDGE", "1.1.1")
        assertFalse(edge111.effectiveDualDeviceSupported)
        assertFalse(edge111.effectivePeqSupported)
        assertFalse(edge111.effectivePromptSoundSupported)

        val edge122 = simulatedState("MOONDROP EDGE", "1.2.2")
        assertTrue(edge122.effectiveDualDeviceSupported)
        assertFalse(edge122.effectiveDualTimeoutSupported)
        assertFalse(edge122.effectivePeqSupported)

        val edge140 = simulatedState("MOONDROP EDGE", "1.4.0")
        assertTrue(edge140.effectiveDualTimeoutSupported)
        assertTrue(edge140.effectivePeqSupported)

        val pill110 = simulatedState("MOONDROP Pill", "1.1.0")
        assertTrue(pill110.effectiveDualDeviceSupported)
        assertFalse(pill110.effectiveTouchSupported)
        assertFalse(pill110.effectivePeqSupported)
        assertFalse(pill110.effectiveDualTimeoutSupported)
        assertFalse(pill110.effectivePromptSoundSupported)

        val pill160 = simulatedState("MOONDROP Pill", "1.6.0")
        assertTrue(pill160.effectiveTouchSupported)
        assertTrue(pill160.effectivePeqSupported)
        assertTrue(pill160.effectiveDualTimeoutSupported)
        assertTrue(pill160.effectivePromptSoundSupported)

        val ga100 = simulatedState("MOONDROP Golden Ages", "1.0.0")
        assertFalse(ga100.effectiveLdacSupported)
        assertFalse(ga100.effectiveLc3Supported)
        assertFalse(ga100.effectivePeqSupported)
        assertFalse(ga100.effectiveDualDeviceSupported)

        val ga130 = simulatedState("MOONDROP Golden Ages", "1.3.0")
        assertTrue(ga130.effectiveLdacSupported)
        assertTrue(ga130.effectiveLc3Supported)
        assertTrue(ga130.effectivePeqSupported)

        val laplace150 = simulatedState("LAPLACE-OBA-II", "1.5.0")
        assertTrue(laplace150.effectiveDualDeviceSupported)
        assertFalse(laplace150.effectiveDynamicBassSupported)
        assertFalse(laplace150.effectiveDualTimeoutSupported)
        assertFalse(laplace150.effectivePromptSoundSupported)

        val laplace165 = simulatedState("LAPLACE-OBA-II", "1.6.5")
        assertTrue(laplace165.effectiveDynamicBassSupported)
        assertTrue(laplace165.effectiveDualTimeoutSupported)
        assertTrue(laplace165.effectivePromptSoundSupported)

        val st1 = simulatedState("MOONDROP Space Travel", "1.0.0")
        assertFalse(st1.effectiveDualDeviceSupported)
        assertFalse(st1.effectivePromptSoundSupported)

        val garden = simulatedState("MOONDROP The Garden", "1.35.41")
        assertTrue(garden.effectivePromptVoiceSwitchSupported)
    }

    @Test
    fun notificationAncPills_honorFirmwareGatesForAdaptiveAndWind() {
        val v303Pills = BluetoothMonitorService.resolveNotificationAncPills(
            state = simulatedState("MOONDROP Pudding", "3.0.3"),
            forceShowWindToggle = false,
        )
        assertTrue(v303Pills.hasAncRow)
        assertTrue(v303Pills.showAnc)
        assertFalse(v303Pills.showAdaptive)
        assertFalse(v303Pills.showWind)

        val v326Pills = BluetoothMonitorService.resolveNotificationAncPills(
            state = simulatedState("MOONDROP Pudding", "3.2.6"),
            forceShowWindToggle = false,
        )
        assertTrue(v326Pills.showAdaptive)
        assertFalse(v326Pills.showWind)

        val v355Pills = BluetoothMonitorService.resolveNotificationAncPills(
            state = simulatedState("MOONDROP Pudding", "3.5.5"),
            forceShowWindToggle = false,
        )
        assertTrue(v355Pills.showAdaptive)
        assertTrue(v355Pills.showWind)

        val forcedWind = BluetoothMonitorService.resolveNotificationAncPills(
            state = simulatedState("MOONDROP Pudding", "3.0.3"),
            forceShowWindToggle = true,
        )
        assertTrue(forcedWind.showWind)

        val nonAncPills = BluetoothMonitorService.resolveNotificationAncPills(
            state = simulatedState("MOONDROP Block", "1.0.0"),
            forceShowWindToggle = true,
        )
        assertFalse(nonAncPills.hasAncRow)
    }
}
