package com.reiux.moonpair.service

import com.reiux.moonpair.bluetooth.AncMode
import com.reiux.moonpair.bluetooth.PeEqCodec
import com.reiux.moonpair.prefs.PerAppProfileRule
import com.reiux.moonpair.prefs.SavedEqPreset

/**
 * Programmable Quick Settings action for [AncTileService] when a USB-C DAC is active.
 */
enum class QsUsbTileAction(val wireKey: String) {
    AUTO("auto"),
    TOGGLE_GAIN("toggle_gain"),
    TOGGLE_AMP_MODE("toggle_amp_mode"),
    CYCLE_DAC_FILTER("cycle_dac_filter"),
    TOGGLE_MIC_MONITOR("toggle_mic_monitor"),
    CYCLE_IEM_RIG("cycle_iem_rig"),
    ;

    companion object {
        fun fromKey(raw: String?): QsUsbTileAction =
            entries.firstOrNull { it.wireKey == raw } ?: AUTO
    }
}

/**
 * Optional per-device default scene applied once upon BT/USB connection.
 */
data class OnConnectScene(
    val deviceKey: String,
    val ancModeName: String? = null,
    val eqPresetId: String? = null,
    val eqFlatBypass: Boolean = false,
    val btGainLevelName: String? = null,
    val btSpatialEnabled: Boolean? = null,
    val btDynamicBassEnabled: Boolean? = null,
    val btLedEnabled: Boolean? = null,
    val usbAmpMode: Int? = null,
    val usbGainTier: Int? = null,
    val usbDacFilterIndex: Int? = null,
    val usbMicEnc: Boolean? = null,
    val usbMicMonitor: Boolean? = null,
) {
    fun hasAnyAction(): Boolean =
        !ancModeName.isNullOrBlank() ||
            !eqPresetId.isNullOrBlank() ||
            eqFlatBypass ||
            !btGainLevelName.isNullOrBlank() ||
            btSpatialEnabled != null ||
            btDynamicBassEnabled != null ||
            btLedEnabled != null ||
            usbAmpMode != null ||
            usbGainTier != null ||
            usbDacFilterIndex != null ||
            usbMicEnc != null ||
            usbMicMonitor != null
}

/**
 * Full multi-field hardware snapshot captured before applying a revert-capable scene
 * so exiting an app or ending a voice call restores EVERY modified parameter cleanly.
 */
data class SceneRevertSnapshot(
    val ancMode: AncMode? = null,
    val eqProfile: PeEqCodec.Profile? = null,
    val btGainLevel: Int? = null,
    val btSpatialEnabled: Boolean? = null,
    val btDynamicBassEnabled: Boolean? = null,
    val btLedEnabled: Boolean? = null,
    val usbAmpMode: Int? = null,
    val usbOutputMode: Int? = null,
    val usbPresetGain: Int? = null,
    val usbDacFilterIndex: Int? = null,
    val usbMicEnc: Boolean? = null,
    val usbMicMonitor: Boolean? = null,
)

enum class SceneDecisionType {
    NO_OP,
    APPLY_VOICE_CALL,
    REVERT_VOICE_CALL,
    APPLY_RULE,
    HOLD_PLAYBACK_GRACE,
    REVERT_RULE,
}

data class SceneDecision(
    val type: SceneDecisionType,
    val rule: PerAppProfileRule? = null,
)

/**
 * Pure-JVM state machine & helpers for Feature #3:
 * - Device-scoped & Rig-scoped rule precedence (Rig > Device > Global)
 * - Playback-aware grace-hold preventing ANC/EQ flicker when multitasking while audio plays
 * - Opt-in built-in Voice Call auto-scene (zero extra permissions)
 * - Favorite EQ Ring + Flat/Bypass step planner for Quick Settings Tile
 */
object SceneAutomationEngine {

    const val RIG_SCOPE_PREFIX = "RIG:"

    fun rigScopeKey(rigId: String): String = "$RIG_SCOPE_PREFIX$rigId"

    /**
     * Resolves the highest-precedence rule for [packageName]:
     * 1. Active IEM Rig scope (`RIG:<rigId>`)
     * 2. Active Device scope (`<deviceKey>`)
     * 3. Global scope (`deviceScopeKey == null`)
     */
    fun resolveMatchingRule(
        rules: List<PerAppProfileRule>,
        packageName: String,
        activeDeviceKey: String?,
        activeRigId: String?,
    ): PerAppProfileRule? {
        val candidates = rules.filter { it.packageName == packageName }
        if (candidates.isEmpty()) return null
        if (!activeRigId.isNullOrBlank()) {
            val rigKey = rigScopeKey(activeRigId)
            candidates.firstOrNull { it.deviceScopeKey == rigKey }?.let { return it }
        }
        if (!activeDeviceKey.isNullOrBlank()) {
            candidates.firstOrNull { it.deviceScopeKey == activeDeviceKey }?.let { return it }
        }
        return candidates.firstOrNull { it.deviceScopeKey.isNullOrBlank() }
    }

    /**
     * Evaluates a foreground/audio transition without side effects.
     *
     * Priority order:
     * 1. Built-in Voice Call auto-scene (when enabled & in voice call) overrides app rules and reverts cleanly when call ends.
     * 2. Matching per-app rule applies immediately (if not already the active rule).
     * 3. Non-rule app while an active revert-capable rule is held:
     *    - If [playbackGraceHoldEnabled] && [isMediaAudioPlaying] -> HOLD (zero flicker!).
     *    - Otherwise -> REVERT active rule.
     */
    fun evaluateTransition(
        foregroundPackage: String?,
        rules: List<PerAppProfileRule>,
        activeDeviceKey: String?,
        activeRigId: String?,
        activeAppliedRule: PerAppProfileRule?,
        voiceCallAutoSceneEnabled: Boolean,
        isVoiceCallActive: Boolean,
        isVoiceCallSceneActive: Boolean,
        playbackGraceHoldEnabled: Boolean,
        isMediaAudioPlaying: Boolean,
    ): SceneDecision {
        // 1. Voice call auto-scene takes priority and restores when call finishes
        if (voiceCallAutoSceneEnabled && isVoiceCallActive) {
            return if (!isVoiceCallSceneActive) {
                SceneDecision(SceneDecisionType.APPLY_VOICE_CALL)
            } else {
                SceneDecision(SceneDecisionType.NO_OP)
            }
        }
        if (isVoiceCallSceneActive && !isVoiceCallActive) {
            return SceneDecision(SceneDecisionType.REVERT_VOICE_CALL)
        }

        // 2. Match per-app rule for foreground app
        val matched = foregroundPackage?.let {
            resolveMatchingRule(rules, it, activeDeviceKey, activeRigId)
        }
        if (matched != null) {
            return if (activeAppliedRule != matched) {
                SceneDecision(SceneDecisionType.APPLY_RULE, rule = matched)
            } else {
                SceneDecision(SceneDecisionType.NO_OP)
            }
        }

        // 3. No matching rule for foreground app
        if (activeAppliedRule != null) {
            if (activeAppliedRule.revertOnExit) {
                if (playbackGraceHoldEnabled && isMediaAudioPlaying) {
                    return SceneDecision(SceneDecisionType.HOLD_PLAYBACK_GRACE, rule = activeAppliedRule)
                }
                return SceneDecision(SceneDecisionType.REVERT_RULE, rule = activeAppliedRule)
            }
        }

        return SceneDecision(SceneDecisionType.NO_OP)
    }

    sealed class EqTileStep {
        data class Preset(val preset: SavedEqPreset) : EqTileStep()
        data object FlatBypass : EqTileStep()
    }

    /**
     * Plans the next step for [EqPresetTileService]:
     * Cycles through the user's Favorite EQ Ring (or all saved presets if no favorites selected),
     * followed by an explicit [EqTileStep.FlatBypass] step.
     */
    fun nextEqTileStep(
        savedPresets: List<SavedEqPreset>,
        favoritePresetIds: Set<String>,
        currentPresetId: String?,
        currentlyFlatBypass: Boolean = false,
    ): EqTileStep? {
        if (savedPresets.isEmpty()) return null
        val favRing = if (favoritePresetIds.isNotEmpty()) {
            savedPresets.filter { it.id in favoritePresetIds }.ifEmpty { savedPresets }
        } else {
            savedPresets
        }
        if (currentlyFlatBypass || currentPresetId == null) {
            return EqTileStep.Preset(favRing.first())
        }
        val idx = favRing.indexOfFirst { it.id == currentPresetId }
        return when {
            idx < 0 -> EqTileStep.Preset(favRing.first())
            idx + 1 < favRing.size -> EqTileStep.Preset(favRing[idx + 1])
            else -> EqTileStep.FlatBypass
        }
    }

    private fun esc(s: String): String =
        s.replace("\\", "\\\\").replace("\t", " ").replace("\n", " ").replace("\r", " ")

    fun encodeOnConnectScenes(map: Map<String, OnConnectScene>): String {
        if (map.isEmpty()) return ""
        return buildString {
            append("CONNECT_V1\n")
            for (s in map.values.take(64)) {
                append(esc(s.deviceKey)).append('\t')
                    .append(esc(s.ancModeName.orEmpty())).append('\t')
                    .append(esc(s.eqPresetId.orEmpty())).append('\t')
                    .append(s.eqFlatBypass).append('\t')
                    .append(esc(s.btGainLevelName.orEmpty())).append('\t')
                    .append(s.btSpatialEnabled?.toString().orEmpty()).append('\t')
                    .append(s.btDynamicBassEnabled?.toString().orEmpty()).append('\t')
                    .append(s.btLedEnabled?.toString().orEmpty()).append('\t')
                    .append(s.usbAmpMode?.toString().orEmpty()).append('\t')
                    .append(s.usbGainTier?.toString().orEmpty()).append('\t')
                    .append(s.usbDacFilterIndex?.toString().orEmpty()).append('\t')
                    .append(s.usbMicEnc?.toString().orEmpty()).append('\t')
                    .append(s.usbMicMonitor?.toString().orEmpty()).append('\n')
            }
        }
    }

    fun decodeOnConnectScenes(raw: String?): Map<String, OnConnectScene> {
        if (raw.isNullOrBlank()) return emptyMap()
        val out = LinkedHashMap<String, OnConnectScene>()
        val lines = raw.lineSequence().filter { it.isNotBlank() }.toList()
        val data = if (lines.firstOrNull()?.trim() == "CONNECT_V1") lines.drop(1) else lines
        for (line in data.take(64)) {
            val c = line.split('\t')
            if (c.size < 13) continue
            val key = c[0].trim()
            if (key.isEmpty()) continue
            val scene = OnConnectScene(
                deviceKey = key,
                ancModeName = c[1].trim().ifEmpty { null },
                eqPresetId = c[2].trim().ifEmpty { null },
                eqFlatBypass = c[3].trim().toBooleanStrictOrNull() ?: false,
                btGainLevelName = c[4].trim().ifEmpty { null },
                btSpatialEnabled = c[5].trim().toBooleanStrictOrNull(),
                btDynamicBassEnabled = c[6].trim().toBooleanStrictOrNull(),
                btLedEnabled = c[7].trim().toBooleanStrictOrNull(),
                usbAmpMode = c[8].trim().toIntOrNull()?.takeIf { it in 0..1 },
                usbGainTier = c[9].trim().toIntOrNull()?.takeIf { it in 0..2 },
                usbDacFilterIndex = c[10].trim().toIntOrNull()?.takeIf { it in 1..5 },
                usbMicEnc = c[11].trim().toBooleanStrictOrNull(),
                usbMicMonitor = c[12].trim().toBooleanStrictOrNull(),
            )
            if (scene.hasAnyAction()) out[key] = scene
        }
        return out
    }
}
