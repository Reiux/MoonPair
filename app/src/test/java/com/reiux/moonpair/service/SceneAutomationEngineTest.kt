package com.reiux.moonpair.service

import com.reiux.moonpair.bluetooth.PeEqCodec
import com.reiux.moonpair.prefs.PerAppProfileRule
import com.reiux.moonpair.prefs.SavedEqPreset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SceneAutomationEngineTest {

    @Test
    fun deviceScopedPrecedence_prefersRigOverDeviceOverGlobal() {
        val global = PerAppProfileRule("com.spotify.music", "Spotify", ancModeName = "ANC", deviceScopeKey = null)
        val device = PerAppProfileRule("com.spotify.music", "Spotify", ancModeName = "NORMAL", deviceScopeKey = "AA:BB:CC:DD:EE:FF")
        val rig = PerAppProfileRule(
            "com.spotify.music",
            "Spotify",
            eqPresetId = "p-blessing3",
            deviceScopeKey = SceneAutomationEngine.rigScopeKey("rig-b3"),
        )
        val rules = listOf(global, device, rig)

        // Rig match wins
        assertEquals(
            rig,
            SceneAutomationEngine.resolveMatchingRule(rules, "com.spotify.music", "AA:BB:CC:DD:EE:FF", "rig-b3"),
        )
        // Device match wins when no Rig matches
        assertEquals(
            device,
            SceneAutomationEngine.resolveMatchingRule(rules, "com.spotify.music", "AA:BB:CC:DD:EE:FF", "other-rig"),
        )
        // Global fallback wins on another device
        assertEquals(
            global,
            SceneAutomationEngine.resolveMatchingRule(rules, "com.spotify.music", "11:22:33:44:55:66", null),
        )
    }

    @Test
    fun playbackGraceHold_preventsFlickerWhileAudioPlaysAndRevertsWhenStopped() {
        val spotifyRule = PerAppProfileRule(
            packageName = "com.spotify.music",
            appLabel = "Spotify",
            ancModeName = "ANC",
            eqPresetId = "p1",
            revertOnExit = true,
        )

        // User switches to WhatsApp while Spotify is still playing -> HOLD (no revert!)
        val held = SceneAutomationEngine.evaluateTransition(
            foregroundPackage = "com.whatsapp",
            rules = listOf(spotifyRule),
            activeDeviceKey = "DEV1",
            activeRigId = null,
            activeAppliedRule = spotifyRule,
            voiceCallAutoSceneEnabled = false,
            isVoiceCallActive = false,
            isVoiceCallSceneActive = false,
            playbackGraceHoldEnabled = true,
            isMediaAudioPlaying = true,
        )
        assertEquals(SceneDecisionType.HOLD_PLAYBACK_GRACE, held.type)

        // User pauses Spotify while still in WhatsApp -> REVERT!
        val reverted = SceneAutomationEngine.evaluateTransition(
            foregroundPackage = "com.whatsapp",
            rules = listOf(spotifyRule),
            activeDeviceKey = "DEV1",
            activeRigId = null,
            activeAppliedRule = spotifyRule,
            voiceCallAutoSceneEnabled = false,
            isVoiceCallActive = false,
            isVoiceCallSceneActive = false,
            playbackGraceHoldEnabled = true,
            isMediaAudioPlaying = false,
        )
        assertEquals(SceneDecisionType.REVERT_RULE, reverted.type)
    }

    @Test
    fun voiceCallAutoScene_activatesDuringCallAndRevertsWhenCallEnds() {
        val enter = SceneAutomationEngine.evaluateTransition(
            foregroundPackage = "com.discord",
            rules = emptyList(),
            activeDeviceKey = "DEV1",
            activeRigId = null,
            activeAppliedRule = null,
            voiceCallAutoSceneEnabled = true,
            isVoiceCallActive = true,
            isVoiceCallSceneActive = false,
            playbackGraceHoldEnabled = true,
            isMediaAudioPlaying = false,
        )
        assertEquals(SceneDecisionType.APPLY_VOICE_CALL, enter.type)

        val exit = SceneAutomationEngine.evaluateTransition(
            foregroundPackage = "com.discord",
            rules = emptyList(),
            activeDeviceKey = "DEV1",
            activeRigId = null,
            activeAppliedRule = null,
            voiceCallAutoSceneEnabled = true,
            isVoiceCallActive = false,
            isVoiceCallSceneActive = true,
            playbackGraceHoldEnabled = true,
            isMediaAudioPlaying = false,
        )
        assertEquals(SceneDecisionType.REVERT_VOICE_CALL, exit.type)
    }

    @Test
    fun eqTileRing_cyclesFavoritesThenExplicitFlatBypassThenWraps() {
        val p1 = SavedEqPreset("1", "Harman", 0f, listOf(PeEqCodec.Band(100, 1f, 1f)))
        val p2 = SavedEqPreset("2", "Warm", 0f, listOf(PeEqCodec.Band(100, 2f, 1f)))
        val p3 = SavedEqPreset("3", "Bright", 0f, listOf(PeEqCodec.Band(6000, 2f, 1f)))
        val favs = setOf("1", "3")

        val step1 = SceneAutomationEngine.nextEqTileStep(listOf(p1, p2, p3), favs, null)
        assertEquals(SceneAutomationEngine.EqTileStep.Preset(p1), step1)

        val step2 = SceneAutomationEngine.nextEqTileStep(listOf(p1, p2, p3), favs, "1")
        assertEquals(SceneAutomationEngine.EqTileStep.Preset(p3), step2)

        val step3 = SceneAutomationEngine.nextEqTileStep(listOf(p1, p2, p3), favs, "3")
        assertTrue(step3 is SceneAutomationEngine.EqTileStep.FlatBypass)

        val step4 = SceneAutomationEngine.nextEqTileStep(listOf(p1, p2, p3), favs, null, currentlyFlatBypass = true)
        assertEquals(SceneAutomationEngine.EqTileStep.Preset(p1), step4)
    }

    @Test
    fun onConnectScenes_roundTripSerialization() {
        val scene = OnConnectScene(
            deviceKey = "AA:BB:CC:DD:EE:FF",
            ancModeName = "ANC",
            eqPresetId = "p1",
            btGainLevelName = "HIGH",
            btSpatialEnabled = true,
            usbAmpMode = 1,
            usbDacFilterIndex = 2,
        )
        val encoded = SceneAutomationEngine.encodeOnConnectScenes(mapOf(scene.deviceKey to scene))
        val decoded = SceneAutomationEngine.decodeOnConnectScenes(encoded)
        assertEquals(scene, decoded[scene.deviceKey])
    }
}
