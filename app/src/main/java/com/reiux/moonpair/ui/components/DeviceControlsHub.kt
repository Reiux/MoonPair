package com.reiux.moonpair.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeMute
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Balance
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Hearing
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.SpatialAudio
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.SurroundSound
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.reiux.moonpair.R
import com.reiux.moonpair.bluetooth.ComtureLedMode
import com.reiux.moonpair.bluetooth.DacFilterMode
import com.reiux.moonpair.bluetooth.DualConnectedHost
import com.reiux.moonpair.bluetooth.GainLevel
import com.reiux.moonpair.bluetooth.MoondropDeviceState
import com.reiux.moonpair.bluetooth.UsbGainStyle
import com.reiux.moonpair.bluetooth.UsbLedStyle
import com.reiux.moonpair.prefs.AppSettings
import com.reiux.moonpair.prefs.AppThemeStyle
import com.reiux.moonpair.ui.theme.ApplyDeskModeDialogGravity
import com.reiux.moonpair.ui.theme.DeskAwareWindowDialog
import com.reiux.moonpair.ui.theme.DotoDisplayFamily
import com.reiux.moonpair.ui.theme.EdgeToEdgeDialogProperties
import com.reiux.moonpair.ui.theme.JetBrainsMonoFamily
import com.reiux.moonpair.ui.theme.LocalWindowPosture
import com.reiux.moonpair.ui.theme.MoondropDesign
import com.reiux.moonpair.ui.theme.PlusJakartaSansFamily
import com.reiux.moonpair.ui.theme.adaptiveAlertDialogBodyMaxHeight
import com.reiux.moonpair.ui.theme.adaptiveEdgeToEdgeDialogModifier
import com.reiux.moonpair.ui.theme.adaptiveModalSheetModifier
import com.reiux.moonpair.ui.theme.adaptiveSheetContentMaxHeight
import com.reiux.moonpair.ui.theme.adaptiveSheetWindowInsets
import top.yukonga.miuix.kmp.basic.ButtonDefaults as MiuixButtonDefaults
import top.yukonga.miuix.kmp.basic.Card as MiuixCard
import top.yukonga.miuix.kmp.basic.CardDefaults as MiuixCardDefaults
import top.yukonga.miuix.kmp.basic.IconButton as MiuixIconButton
import top.yukonga.miuix.kmp.basic.TextButton as MiuixTextButton
import top.yukonga.miuix.kmp.extra.SuperArrow
import top.yukonga.miuix.kmp.extra.SuperSwitch
import top.yukonga.miuix.kmp.extra.WindowBottomSheet
import top.yukonga.miuix.kmp.extra.WindowDropdown
import top.yukonga.miuix.kmp.theme.miuixShape
import kotlin.math.abs
import kotlin.math.round

private val HUB_PROMPT_HW_STEPS = intArrayOf(
    0, 6, 13, 19, 25, 31, 38, 44, 50, 56, 63, 69, 75, 81, 88, 94, 100,
)

private fun nearestHubPromptStep(percent: Int): Int {
    val clamped = percent.coerceIn(0, 100)
    var bestIdx = 0
    var bestDiff = Int.MAX_VALUE
    for (i in HUB_PROMPT_HW_STEPS.indices) {
        val diff = abs(HUB_PROMPT_HW_STEPS[i] - clamped)
        if (diff < bestDiff) {
            bestDiff = diff
            bestIdx = i
        }
    }
    return bestIdx
}

private data class BentoControlTileModel(
    val key: String,
    val title: String,
    val status: String,
    val icon: ImageVector,
    val active: Boolean,
    val isToggle: Boolean,
    val onClick: () -> Unit,
)

/**
 * Option C — Theme-Native Device Controls Hub:
 * - HyperOS: Single grouped MiuixCard (`SuperArrow` / `SuperSwitch` / `WindowDropdown`).
 * - Material 3 Expressive, Acoustic Studio, Monolith: 2-column Bento grid tailored per theme.
 * Detail controls (Output Gain, Dual-Device, Prompt Sound, Spatial Audio) open focused bottom sheets.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun DeviceControlsHub(
    state: MoondropDeviceState,
    settings: AppSettings,
    visibleGainLevels: List<GainLevel>,
    onSelectGain: (GainLevel) -> Unit,
    onToggleSpatial: (Boolean) -> Unit,
    onSelectTrackingMode: (Int) -> Unit,
    onToggleLed: (Boolean) -> Unit,
    onUpdatePromptSound: (Boolean, Int, Int) -> Unit,
    onToggleLhdc: (Boolean) -> Unit,
    onToggleLdac: (Boolean) -> Unit,
    onToggleLc3: (Boolean) -> Unit,
    onToggleWearDetection: (Boolean) -> Unit,
    onToggleDynamicBass: (Boolean) -> Unit,
    onToggleSt2BlackColorway: (Boolean) -> Unit,
    onToggleSt1WhiteColorway: (Boolean) -> Unit,
    onSelectDotsColorway: (Int) -> Unit,
    onToggleMocaGreyColorway: (Boolean) -> Unit,
    onToggleEdgeGreyColorway: (Boolean) -> Unit,
    onSelectEdge2Colorway: (Int) -> Unit,
    onToggleSingerWhiteColorway: (Boolean) -> Unit,
    onSelectPillColorway: (Int) -> Unit,
    onToggleNekocakeBlackColorway: (Boolean) -> Unit,
    onToggleDualDevice: (Boolean) -> Unit,
    onSelectDualTimeout: (Int) -> Unit,
    onDisconnectDualHost: (String) -> Unit,
    onRefreshDualHosts: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens
    val haptic = LocalHapticFeedback.current

    val showGain = state.supportsGain && visibleGainLevels.isNotEmpty()
    val showDual = state.effectiveDualDeviceSupported
    val showDualTimeout = state.effectiveDualTimeoutSupported
    val showPrompt = state.effectivePromptSoundSupported
    val showSpatial = state.supportsSpatial
    val showLhdc = state.effectiveLhdcSupported
    val showLdac = state.effectiveLdacSupported
    val showLc3 = state.effectiveLc3Supported
    val showWear = state.effectiveWearDetectionSupported
    val showDyBass = state.effectiveDynamicBassSupported
    val showSt2Colorway = com.reiux.moonpair.network.DeviceArtworkCache.isStandardSpaceTravel2(state.deviceName)
    val showSt1Colorway = com.reiux.moonpair.network.DeviceArtworkCache.isStandardSpaceTravel1(state.deviceName)
    val showDotsColorway = state.earbudColorCode == null && isMoondropDotsModel(state.deviceName)
    val showMocaColorway = com.reiux.moonpair.network.DeviceArtworkCache.isStandardMoca(state.deviceName)
    val showEdgeColorway = com.reiux.moonpair.network.DeviceArtworkCache.isStandardEdge(state.deviceName)
    val showEdge2Colorway = com.reiux.moonpair.network.DeviceArtworkCache.isEdge2(state.deviceName)
    val showSingerColorway = com.reiux.moonpair.network.DeviceArtworkCache.isStandardSinger(state.deviceName)
    val showPillColorway = com.reiux.moonpair.network.DeviceArtworkCache.isStandardPill(state.deviceName)
    val showNekocakeColorway = com.reiux.moonpair.network.DeviceArtworkCache.isStandardNekocake(state.deviceName)
    val showLed = state.effectiveSupportsLed

    if (!showGain && !showDual && !showPrompt && !showSpatial && !showLhdc && !showLdac && !showLc3 && !showWear && !showDyBass && !showSt2Colorway && !showSt1Colorway && !showDotsColorway && !showMocaColorway && !showEdgeColorway && !showEdge2Colorway && !showSingerColorway && !showPillColorway && !showNekocakeColorway && !showLed) return

    var showGainSheet by remember { mutableStateOf(false) }
    var showDualSheet by remember { mutableStateOf(false) }
    var showPromptSheet by remember { mutableStateOf(false) }
    var showSpatialSheet by remember { mutableStateOf(false) }

    val gainStatus = state.gainLevel?.let { stringResource(it.labelRes) }
        ?: stringResource(R.string.action_tap_to_set)
    val dualStatus = when {
        state.dualDeviceEnabled && state.dualConnectedHosts.isNotEmpty() ->
            stringResource(R.string.dual_device_connected_count, state.dualConnectedHosts.size)
        state.dualDeviceEnabled -> stringResource(R.string.action_enabled)
        else -> stringResource(R.string.action_off)
    }
    val dualCompactStatus = when {
        state.dualDeviceEnabled && state.dualConnectedHosts.isNotEmpty() ->
            "${stringResource(R.string.action_enabled)} · ${state.dualConnectedHosts.size}"
        state.dualDeviceEnabled -> stringResource(R.string.action_enabled)
        else -> stringResource(R.string.action_off)
    }
    val promptStatus = if (!state.promptSoundEnabled) {
        stringResource(R.string.prompt_sound_muted)
    } else {
        "${state.promptSoundVolume}%"
    }
    val spatialStatus = if (state.spatialAudioEnabled) {
        settings.spatialTrackingLabels.getOrElse(state.headTrackingMode) {
            stringResource(R.string.action_enabled)
        }
    } else {
        stringResource(R.string.action_off)
    }

    if (style == AppThemeStyle.HYPEROS) {
        Column(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ThemedSectionHeader(
                title = stringResource(R.string.device_controls_section),
                modifier = Modifier.padding(horizontal = 4.dp),
            )
            MiuixCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = tokens.cardRadius,
                insideMargin = PaddingValues(0.dp),
                colors = MiuixCardDefaults.defaultColors(color = tokens.card),
            ) {
                if (showGain) {
                    val gainLabels = visibleGainLevels.map { stringResource(it.labelRes) }
                    val selectedIdx = visibleGainLevels.indexOf(state.gainLevel).coerceAtLeast(0)
                    WindowDropdown(
                        items = gainLabels,
                        selectedIndex = selectedIdx,
                        title = stringResource(R.string.device_output_gain),
                        showValue = true,
                        onSelectedIndexChange = { idx ->
                            visibleGainLevels.getOrNull(idx)?.let(onSelectGain)
                        },
                    )
                }
                if (showDual) {
                    SuperArrow(
                        title = stringResource(R.string.dual_device_title),
                        summary = dualStatus,
                        onClick = { showDualSheet = true },
                    )
                }
                if (showPrompt) {
                    SuperArrow(
                        title = stringResource(R.string.prompt_sound_title),
                        summary = promptStatus,
                        onClick = { showPromptSheet = true },
                    )
                }
                if (showSpatial) {
                    SuperArrow(
                        title = stringResource(R.string.device_spatial_audio),
                        summary = spatialStatus,
                        onClick = { showSpatialSheet = true },
                    )
                }
                if (showLhdc) {
                    SuperSwitch(
                        checked = state.lhdcEnabled,
                        onCheckedChange = onToggleLhdc,
                        title = stringResource(R.string.codec_lhdc_title),
                        summary = stringResource(R.string.codec_lhdc_sub),
                    )
                }
                if (showLdac) {
                    SuperSwitch(
                        checked = state.ldacEnabled,
                        onCheckedChange = onToggleLdac,
                        title = stringResource(R.string.codec_ldac_title),
                        summary = stringResource(R.string.codec_ldac_sub),
                    )
                }
                if (showLc3) {
                    SuperSwitch(
                        checked = state.lc3Enabled,
                        onCheckedChange = onToggleLc3,
                        title = stringResource(R.string.codec_lc3_title),
                        summary = stringResource(R.string.codec_lc3_sub),
                    )
                }
                if (showWear) {
                    SuperSwitch(
                        checked = state.wearDetectionEnabled,
                        onCheckedChange = onToggleWearDetection,
                        title = stringResource(R.string.wear_detection_title),
                        summary = stringResource(R.string.wear_detection_sub),
                    )
                }
                if (showDyBass) {
                    SuperSwitch(
                        checked = state.dynamicBassEnabled,
                        onCheckedChange = onToggleDynamicBass,
                        title = stringResource(R.string.dynamic_bass_title),
                        summary = stringResource(R.string.dynamic_bass_sub),
                    )
                }
                if (showSt2Colorway) {
                    val colorwayLabels = listOf(
                        stringResource(R.string.earbud_finish_white),
                        stringResource(R.string.earbud_finish_black),
                    )
                    WindowDropdown(
                        items = colorwayLabels,
                        selectedIndex = if (settings.spaceTravel2Black) 1 else 0,
                        title = stringResource(R.string.earbud_finish_title),
                        showValue = true,
                        onSelectedIndexChange = { idx -> onToggleSt2BlackColorway(idx == 1) },
                    )
                }
                if (showSt1Colorway) {
                    val st1Labels = listOf(
                        stringResource(R.string.earbud_finish_black),
                        stringResource(R.string.earbud_finish_white),
                    )
                    WindowDropdown(
                        items = st1Labels,
                        selectedIndex = if (settings.spaceTravel1White) 1 else 0,
                        title = stringResource(R.string.earbud_finish_title),
                        showValue = true,
                        onSelectedIndexChange = { idx -> onToggleSt1WhiteColorway(idx == 1) },
                    )
                }
                if (showDotsColorway) {
                    val dotsLabels = listOf(
                        stringResource(R.string.earbud_finish_pink),
                        stringResource(R.string.earbud_finish_white),
                        stringResource(R.string.earbud_finish_black),
                    )
                    WindowDropdown(
                        items = dotsLabels,
                        selectedIndex = settings.dotsColorway.coerceIn(0, 2),
                        title = stringResource(R.string.earbud_finish_title),
                        showValue = true,
                        onSelectedIndexChange = { idx -> onSelectDotsColorway(idx) },
                    )
                }
                if (showMocaColorway) {
                    val mocaLabels = listOf(
                        stringResource(R.string.earbud_finish_cream),
                        stringResource(R.string.earbud_finish_grey),
                    )
                    WindowDropdown(
                        items = mocaLabels,
                        selectedIndex = if (settings.mocaGrey) 1 else 0,
                        title = stringResource(R.string.earbud_finish_title),
                        showValue = true,
                        onSelectedIndexChange = { idx -> onToggleMocaGreyColorway(idx == 1) },
                    )
                }
                if (showEdgeColorway) {
                    val edgeLabels = listOf(
                        stringResource(R.string.earbud_finish_cream),
                        stringResource(R.string.earbud_finish_grey),
                    )
                    WindowDropdown(
                        items = edgeLabels,
                        selectedIndex = if (settings.edgeGrey) 1 else 0,
                        title = stringResource(R.string.headphone_finish_title),
                        showValue = true,
                        onSelectedIndexChange = { idx -> onToggleEdgeGreyColorway(idx == 1) },
                    )
                }
                if (showEdge2Colorway) {
                    val edge2Labels = listOf(
                        stringResource(R.string.earbud_finish_grey),
                        stringResource(R.string.earbud_finish_silver),
                        stringResource(R.string.earbud_finish_cream),
                        stringResource(R.string.earbud_finish_burgundy),
                    )
                    WindowDropdown(
                        items = edge2Labels,
                        selectedIndex = settings.edge2Colorway.coerceIn(0, 3),
                        title = stringResource(R.string.headphone_finish_title),
                        showValue = true,
                        onSelectedIndexChange = { idx -> onSelectEdge2Colorway(idx) },
                    )
                }
                if (showSingerColorway) {
                    val singerLabels = listOf(
                        stringResource(R.string.earbud_finish_black),
                        stringResource(R.string.earbud_finish_white),
                    )
                    WindowDropdown(
                        items = singerLabels,
                        selectedIndex = if (settings.singerWhite) 1 else 0,
                        title = stringResource(R.string.headphone_finish_title),
                        showValue = true,
                        onSelectedIndexChange = { idx -> onToggleSingerWhiteColorway(idx == 1) },
                    )
                }
                if (showPillColorway) {
                    val pillLabels = listOf(
                        stringResource(R.string.earbud_finish_green),
                        stringResource(R.string.earbud_finish_red),
                        stringResource(R.string.earbud_finish_black),
                    )
                    WindowDropdown(
                        items = pillLabels,
                        selectedIndex = settings.pillColorway.coerceIn(0, 2),
                        title = stringResource(R.string.earbud_finish_title),
                        showValue = true,
                        onSelectedIndexChange = { idx -> onSelectPillColorway(idx) },
                    )
                }
                if (showNekocakeColorway) {
                    val nekoLabels = listOf(
                        stringResource(R.string.earbud_finish_white),
                        stringResource(R.string.earbud_finish_kuroneko),
                    )
                    WindowDropdown(
                        items = nekoLabels,
                        selectedIndex = if (settings.nekocakeBlack) 1 else 0,
                        title = stringResource(R.string.earbud_finish_title),
                        showValue = true,
                        onSelectedIndexChange = { idx -> onToggleNekocakeBlackColorway(idx == 1) },
                    )
                }
                if (showLed) {
                    SuperSwitch(
                        checked = state.ledEnabled,
                        onCheckedChange = onToggleLed,
                        title = stringResource(R.string.device_indicator_led),
                        summary = stringResource(R.string.device_indicator_led_sub),
                    )
                }
            }
        }
    } else {
        // 2-Column Bento Grid tailored for Material 3 Expressive, Acoustic Studio, and Monolith
        val tiles = buildList {
            if (showGain) {
                add(
                    BentoControlTileModel(
                        key = "gain",
                        title = stringResource(R.string.device_output_gain),
                        status = gainStatus,
                        icon = Icons.Rounded.GraphicEq,
                        active = state.gainLevel != null,
                        isToggle = false,
                        onClick = { showGainSheet = true },
                    ),
                )
            }
            if (showDual) {
                add(
                    BentoControlTileModel(
                        key = "dual",
                        title = stringResource(R.string.dual_device_tile_title),
                        status = dualCompactStatus,
                        icon = Icons.Rounded.Devices,
                        active = state.dualDeviceEnabled,
                        isToggle = false,
                        onClick = { showDualSheet = true },
                    ),
                )
            }
            if (showPrompt) {
                add(
                    BentoControlTileModel(
                        key = "prompt",
                        title = stringResource(R.string.prompt_sound_title),
                        status = promptStatus,
                        icon = Icons.Rounded.NotificationsActive,
                        active = state.promptSoundEnabled,
                        isToggle = false,
                        onClick = { showPromptSheet = true },
                    ),
                )
            }
            if (showSpatial) {
                add(
                    BentoControlTileModel(
                        key = "spatial",
                        title = stringResource(R.string.device_spatial_audio),
                        status = spatialStatus,
                        icon = Icons.Rounded.SpatialAudio,
                        active = state.spatialAudioEnabled,
                        isToggle = false,
                        onClick = { showSpatialSheet = true },
                    ),
                )
            }
            if (showLhdc) {
                add(
                    BentoControlTileModel(
                        key = "lhdc",
                        title = stringResource(R.string.codec_lhdc_title),
                        status = if (state.lhdcEnabled) stringResource(R.string.action_enabled) else stringResource(R.string.action_off),
                        icon = Icons.Rounded.HighQuality,
                        active = state.lhdcEnabled,
                        isToggle = true,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onToggleLhdc(!state.lhdcEnabled)
                        },
                    ),
                )
            }
            if (showLdac) {
                add(
                    BentoControlTileModel(
                        key = "ldac",
                        title = stringResource(R.string.codec_ldac_title),
                        status = if (state.ldacEnabled) stringResource(R.string.action_enabled) else stringResource(R.string.action_off),
                        icon = Icons.Rounded.HighQuality,
                        active = state.ldacEnabled,
                        isToggle = true,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onToggleLdac(!state.ldacEnabled)
                        },
                    ),
                )
            }
            if (showLc3) {
                add(
                    BentoControlTileModel(
                        key = "lc3",
                        title = stringResource(R.string.codec_lc3_title),
                        status = if (state.lc3Enabled) stringResource(R.string.action_enabled) else stringResource(R.string.action_off),
                        icon = Icons.Rounded.SurroundSound,
                        active = state.lc3Enabled,
                        isToggle = true,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onToggleLc3(!state.lc3Enabled)
                        },
                    ),
                )
            }
            if (showWear) {
                add(
                    BentoControlTileModel(
                        key = "wear",
                        title = stringResource(R.string.wear_detection_title),
                        status = if (state.wearDetectionEnabled) stringResource(R.string.action_enabled) else stringResource(R.string.action_off),
                        icon = Icons.Rounded.Hearing,
                        active = state.wearDetectionEnabled,
                        isToggle = true,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onToggleWearDetection(!state.wearDetectionEnabled)
                        },
                    ),
                )
            }
            if (showDyBass) {
                add(
                    BentoControlTileModel(
                        key = "dybass",
                        title = stringResource(R.string.dynamic_bass_title),
                        status = if (state.dynamicBassEnabled) stringResource(R.string.action_enabled) else stringResource(R.string.action_off),
                        icon = Icons.Rounded.Speaker,
                        active = state.dynamicBassEnabled,
                        isToggle = true,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onToggleDynamicBass(!state.dynamicBassEnabled)
                        },
                    ),
                )
            }
            if (showSt2Colorway) {
                add(
                    BentoControlTileModel(
                        key = "st2_finish",
                        title = stringResource(R.string.earbud_finish_title),
                        status = if (settings.spaceTravel2Black) stringResource(R.string.earbud_finish_black) else stringResource(R.string.earbud_finish_white),
                        icon = Icons.Rounded.Palette,
                        active = settings.spaceTravel2Black,
                        isToggle = true,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onToggleSt2BlackColorway(!settings.spaceTravel2Black)
                        },
                    ),
                )
            }
            if (showSt1Colorway) {
                add(
                    BentoControlTileModel(
                        key = "st1_finish",
                        title = stringResource(R.string.earbud_finish_title),
                        status = if (settings.spaceTravel1White) stringResource(R.string.earbud_finish_white) else stringResource(R.string.earbud_finish_black),
                        icon = Icons.Rounded.Palette,
                        active = settings.spaceTravel1White,
                        isToggle = true,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onToggleSt1WhiteColorway(!settings.spaceTravel1White)
                        },
                    ),
                )
            }
            if (showDotsColorway) {
                val curIdx = settings.dotsColorway.coerceIn(0, 2)
                val curLabel = when (curIdx) {
                    1 -> stringResource(R.string.earbud_finish_white)
                    2 -> stringResource(R.string.earbud_finish_black)
                    else -> stringResource(R.string.earbud_finish_pink)
                }
                add(
                    BentoControlTileModel(
                        key = "dots_finish",
                        title = stringResource(R.string.earbud_finish_title),
                        status = curLabel,
                        icon = Icons.Rounded.Palette,
                        active = curIdx != 0,
                        isToggle = true,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectDotsColorway((curIdx + 1) % 3)
                        },
                    ),
                )
            }
            if (showMocaColorway) {
                add(
                    BentoControlTileModel(
                        key = "moca_finish",
                        title = stringResource(R.string.earbud_finish_title),
                        status = if (settings.mocaGrey) stringResource(R.string.earbud_finish_grey) else stringResource(R.string.earbud_finish_cream),
                        icon = Icons.Rounded.Palette,
                        active = settings.mocaGrey,
                        isToggle = true,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onToggleMocaGreyColorway(!settings.mocaGrey)
                        },
                    ),
                )
            }
            if (showEdgeColorway) {
                add(
                    BentoControlTileModel(
                        key = "edge_finish",
                        title = stringResource(R.string.headphone_finish_title),
                        status = if (settings.edgeGrey) stringResource(R.string.earbud_finish_grey) else stringResource(R.string.earbud_finish_cream),
                        icon = Icons.Rounded.Palette,
                        active = settings.edgeGrey,
                        isToggle = true,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onToggleEdgeGreyColorway(!settings.edgeGrey)
                        },
                    ),
                )
            }
            if (showEdge2Colorway) {
                val curIdx = settings.edge2Colorway.coerceIn(0, 3)
                val curLabel = when (curIdx) {
                    1 -> stringResource(R.string.earbud_finish_silver)
                    2 -> stringResource(R.string.earbud_finish_cream)
                    3 -> stringResource(R.string.earbud_finish_burgundy)
                    else -> stringResource(R.string.earbud_finish_grey)
                }
                add(
                    BentoControlTileModel(
                        key = "edge2_finish",
                        title = stringResource(R.string.headphone_finish_title),
                        status = curLabel,
                        icon = Icons.Rounded.Palette,
                        active = curIdx != 0,
                        isToggle = true,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectEdge2Colorway((curIdx + 1) % 4)
                        },
                    ),
                )
            }
            if (showSingerColorway) {
                add(
                    BentoControlTileModel(
                        key = "singer_finish",
                        title = stringResource(R.string.headphone_finish_title),
                        status = if (settings.singerWhite) stringResource(R.string.earbud_finish_white) else stringResource(R.string.earbud_finish_black),
                        icon = Icons.Rounded.Palette,
                        active = settings.singerWhite,
                        isToggle = true,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onToggleSingerWhiteColorway(!settings.singerWhite)
                        },
                    ),
                )
            }
            if (showPillColorway) {
                val curIdx = settings.pillColorway.coerceIn(0, 2)
                val curLabel = when (curIdx) {
                    1 -> stringResource(R.string.earbud_finish_red)
                    2 -> stringResource(R.string.earbud_finish_black)
                    else -> stringResource(R.string.earbud_finish_green)
                }
                add(
                    BentoControlTileModel(
                        key = "pill_finish",
                        title = stringResource(R.string.earbud_finish_title),
                        status = curLabel,
                        icon = Icons.Rounded.Palette,
                        active = curIdx != 0,
                        isToggle = true,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectPillColorway((curIdx + 1) % 3)
                        },
                    ),
                )
            }
            if (showNekocakeColorway) {
                add(
                    BentoControlTileModel(
                        key = "nekocake_finish",
                        title = stringResource(R.string.earbud_finish_title),
                        status = if (settings.nekocakeBlack) stringResource(R.string.earbud_finish_kuroneko) else stringResource(R.string.earbud_finish_white),
                        icon = Icons.Rounded.Palette,
                        active = settings.nekocakeBlack,
                        isToggle = true,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onToggleNekocakeBlackColorway(!settings.nekocakeBlack)
                        },
                    ),
                )
            }
            if (showLed) {
                add(
                    BentoControlTileModel(
                        key = "led",
                        title = stringResource(R.string.device_indicator_led),
                        status = if (state.ledEnabled) stringResource(R.string.action_enabled) else stringResource(R.string.action_off),
                        icon = Icons.Rounded.Lightbulb,
                        active = state.ledEnabled,
                        isToggle = true,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onToggleLed(!state.ledEnabled)
                        },
                    ),
                )
            }
        }

        Column(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ThemedSectionHeader(
                title = stringResource(R.string.device_controls_section),
                modifier = Modifier.padding(horizontal = 2.dp),
            )
            val posture = LocalWindowPosture.current
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val columns = when {
                    maxWidth < 260.dp -> 1
                    maxWidth < 480.dp -> 2
                    maxWidth < 700.dp -> 3
                    else -> 4
                }
                val isNarrow = maxWidth < 340.dp || posture.isCompactWidth
                val rows = tiles.chunked(columns)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    rows.forEach { rowTiles ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Max),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            rowTiles.forEach { tile ->
                                BentoControlTile(
                                    tile = tile,
                                    style = style,
                                    fullWidth = columns == 1 || (columns == 2 && rowTiles.size == 1),
                                    isNarrow = isNarrow,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight(),
                                )
                            }
                            if (columns >= 3 && rowTiles.size < columns) {
                                repeat(columns - rowTiles.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showGain) {
        GainControlSheet(
            show = showGainSheet,
            selected = state.gainLevel,
            visibleLevels = visibleGainLevels,
            onSelect = {
                onSelectGain(it)
                showGainSheet = false
            },
            onDismiss = { showGainSheet = false },
        )
    }

    if (showPrompt) {
        PromptSoundSheet(
            show = showPromptSheet,
            enabled = state.promptSoundEnabled,
            volume = state.promptSoundVolume,
            voiceIndex = state.promptSoundVoiceIndex,
            showVoiceSwitch = state.effectivePromptVoiceSwitchSupported,
            onCommit = onUpdatePromptSound,
            onDismiss = { showPromptSheet = false },
        )
    }

    if (showSpatial) {
        SpatialAudioSheet(
            show = showSpatialSheet,
            enabled = state.spatialAudioEnabled,
            trackingMode = state.headTrackingMode,
            trackingLabels = settings.spatialTrackingLabels,
            onToggleSpatial = onToggleSpatial,
            onSelectTrackingMode = onSelectTrackingMode,
            onDismiss = { showSpatialSheet = false },
        )
    }

    if (showDual) {
        DualDeviceSheet(
            show = showDualSheet,
            enabled = state.dualDeviceEnabled,
            showTimeout = showDualTimeout,
            timeoutCode = state.dualDeviceTimeoutCode,
            connectedHosts = state.dualConnectedHosts,
            onToggleEnabled = onToggleDualDevice,
            onSelectTimeout = onSelectDualTimeout,
            onDisconnectHost = onDisconnectDualHost,
            onRefreshHosts = onRefreshDualHosts,
            onDismiss = { showDualSheet = false },
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun BentoControlTile(
    tile: BentoControlTileModel,
    style: AppThemeStyle,
    fullWidth: Boolean,
    isNarrow: Boolean,
    modifier: Modifier = Modifier,
) {
    val tokens = MoondropDesign.tokens
    val motion = MaterialTheme.motionScheme
    val isExpressive = style == AppThemeStyle.EXPRESSIVE
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val containerColor by animateColorAsState(
        targetValue = when {
            isExpressive && tile.active && tile.isToggle -> MaterialTheme.colorScheme.secondaryContainer
            isExpressive && tile.active -> MaterialTheme.colorScheme.primaryContainer
            isExpressive -> MaterialTheme.colorScheme.surfaceContainer
            else -> tokens.card
        },
        animationSpec = motion.fastEffectsSpec(),
        label = "bentoBg_${tile.key}",
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            isExpressive -> Color.Transparent
            style == AppThemeStyle.STUDIO -> if (tile.active) tokens.accent.copy(alpha = 0.45f) else tokens.border
            style == AppThemeStyle.MONOLITH -> if (tile.active) tokens.accent else tokens.border
            else -> tokens.border
        },
        animationSpec = motion.fastEffectsSpec(),
        label = "bentoBorder_${tile.key}",
    )
    val activeExpressiveContainer = if (tile.isToggle) {
        MaterialTheme.colorScheme.secondaryContainer
    } else {
        MaterialTheme.colorScheme.primaryContainer
    }
    val activeExpressiveOnContainer = if (tile.isToggle) {
        MaterialTheme.colorScheme.onSecondaryContainer
    } else {
        MaterialTheme.colorScheme.onPrimaryContainer
    }
    val iconBadgeColor by animateColorAsState(
        targetValue = when {
            isExpressive && tile.active -> activeExpressiveOnContainer
            isExpressive -> MaterialTheme.colorScheme.surfaceContainerHighest
            style == AppThemeStyle.MONOLITH && tile.active -> tokens.accent
            style == AppThemeStyle.MONOLITH -> Color.Transparent
            style == AppThemeStyle.STUDIO && tile.active -> tokens.glass
            else -> tokens.track
        },
        animationSpec = motion.fastEffectsSpec(),
        label = "bentoBadgeBg_${tile.key}",
    )
    val iconTint by animateColorAsState(
        targetValue = when {
            isExpressive && tile.active -> activeExpressiveContainer
            isExpressive -> MaterialTheme.colorScheme.onSurfaceVariant
            style == AppThemeStyle.MONOLITH && tile.active -> tokens.accentOn
            tile.active -> tokens.accent
            else -> tokens.fgSecondary
        },
        animationSpec = motion.fastEffectsSpec(),
        label = "bentoIcon_${tile.key}",
    )
    val titleColor = when {
        isExpressive && tile.active -> activeExpressiveOnContainer
        isExpressive -> MaterialTheme.colorScheme.onSurface
        else -> tokens.fgPrimary
    }
    val statusColor = when {
        isExpressive && tile.active -> activeExpressiveOnContainer
        isExpressive -> MaterialTheme.colorScheme.onSurfaceVariant
        tile.active -> tokens.accent
        else -> tokens.fgMuted
    }
    val dotColor = when {
        isExpressive && tile.active -> activeExpressiveOnContainer
        isExpressive -> MaterialTheme.colorScheme.outlineVariant
        tile.active -> tokens.accent
        else -> tokens.fgMuted.copy(alpha = 0.28f)
    }

    val expressiveCorner by animateDpAsState(
        targetValue = when {
            isPressed -> 10.dp
            tile.active -> 16.dp
            else -> 22.dp
        },
        animationSpec = motion.fastSpatialSpec(),
        label = "bentoCorner_${tile.key}",
    )
    val shape = when (style) {
        AppThemeStyle.EXPRESSIVE -> RoundedCornerShape(expressiveCorner)
        AppThemeStyle.STUDIO -> RoundedCornerShape(12.dp)
        AppThemeStyle.MONOLITH -> RoundedCornerShape(10.dp)
        AppThemeStyle.HYPEROS -> RoundedCornerShape(tokens.cardRadius)
    }

    Surface(
        onClick = tile.onClick,
        shape = shape,
        color = containerColor,
        border = when {
            isExpressive || borderColor == Color.Transparent -> null
            style == AppThemeStyle.STUDIO -> BorderStroke(0.5.dp, borderColor)
            style == AppThemeStyle.MONOLITH -> BorderStroke(if (tile.active) 1.5.dp else 1.dp, borderColor)
            else -> BorderStroke(1.dp, borderColor)
        },
        interactionSource = interactionSource,
        modifier = modifier.clip(shape),
    ) {
        val statusIndicator: @Composable () -> Unit = {
            when (style) {
                AppThemeStyle.STUDIO -> {
                    // Technics / Acoustic Studio precision linear LED bar
                    Box(
                        modifier = Modifier
                            .width(if (tile.active) 18.dp else 10.dp)
                            .height(3.dp)
                            .clip(RoundedCornerShape(1.5.dp))
                            .background(dotColor),
                    )
                }
                AppThemeStyle.MONOLITH -> {
                    Box(
                        modifier = Modifier
                            .size(if (fullWidth) 8.dp else 7.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(dotColor),
                    )
                }
                else -> {
                    Box(
                        modifier = Modifier
                            .size(if (fullWidth) 8.dp else 7.dp)
                            .clip(CircleShape)
                            .background(dotColor),
                    )
                }
            }
        }
        val iconBadgeShape = when {
            style == AppThemeStyle.MONOLITH -> RoundedCornerShape(8.dp)
            style == AppThemeStyle.STUDIO -> RoundedCornerShape(8.dp)
            isExpressive && tile.active -> when (tile.key) {
                "gain", "dybass", "usb_gain", "usb_amp" -> MaterialShapes.SoftBurst.toShape()
                "dual", "lhdc", "ldac", "lc3", "usb_filter", "usb_post_gain" -> MaterialShapes.Gem.toShape()
                "prompt", "led", "usb_led", "usb_mic_enc" -> MaterialShapes.Sunny.toShape()
                "spatial", "wear", "usb_mic_monitor", "usb_balance" -> MaterialShapes.Clover4Leaf.toShape()
                "st2_finish", "st1_finish", "dots_finish", "moca_finish", "edge_finish", "edge2_finish", "singer_finish", "pill_finish", "nekocake_finish" -> MaterialShapes.Flower.toShape()
                else -> MaterialShapes.Cookie4Sided.toShape()
            }
            else -> CircleShape
        }
        val iconBadgeBorderModifier = when {
            style == AppThemeStyle.STUDIO -> Modifier.border(
                width = 0.5.dp,
                color = if (tile.active) tokens.accent.copy(alpha = 0.45f) else tokens.border,
                shape = iconBadgeShape,
            )
            style == AppThemeStyle.MONOLITH && !tile.active -> Modifier.border(
                width = 1.dp,
                color = tokens.border,
                shape = iconBadgeShape,
            )
            else -> Modifier
        }
        val titleTextStyle = when (style) {
            AppThemeStyle.EXPRESSIVE -> if (tile.active) MaterialTheme.typography.titleSmallEmphasized else MaterialTheme.typography.titleSmall
            AppThemeStyle.MONOLITH -> MaterialTheme.typography.titleSmall.copy(
                fontFamily = JetBrainsMonoFamily,
                fontSize = if (fullWidth) MaterialTheme.typography.titleSmall.fontSize else 12.sp,
                fontWeight = FontWeight.SemiBold,
            )
            AppThemeStyle.STUDIO -> MaterialTheme.typography.titleSmall.copy(
                fontFamily = PlusJakartaSansFamily,
                fontSize = if (fullWidth) MaterialTheme.typography.titleSmall.fontSize else 13.5.sp,
                fontWeight = FontWeight.SemiBold,
            )
            else -> MaterialTheme.typography.titleSmall.copy(
                fontSize = if (fullWidth) MaterialTheme.typography.titleSmall.fontSize else 14.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
        val statusTextStyle = when (style) {
            AppThemeStyle.EXPRESSIVE -> MaterialTheme.typography.bodySmall
            AppThemeStyle.MONOLITH -> MaterialTheme.typography.labelMedium.copy(
                fontFamily = JetBrainsMonoFamily,
                fontSize = if (fullWidth) MaterialTheme.typography.labelMedium.fontSize else 11.sp,
            )
            AppThemeStyle.STUDIO -> MaterialTheme.typography.labelMedium.copy(
                fontFamily = JetBrainsMonoFamily,
                fontSize = if (fullWidth) MaterialTheme.typography.labelMedium.fontSize else 11.5.sp,
            )
            else -> MaterialTheme.typography.labelMedium
        }
        if (fullWidth) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = if (isNarrow) 11.dp else 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(iconBadgeShape)
                        .background(iconBadgeColor)
                        .then(iconBadgeBorderModifier),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = tile.icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(19.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (style == AppThemeStyle.MONOLITH) tile.title.uppercase() else tile.title,
                        style = titleTextStyle,
                        color = titleColor,
                        maxLines = if (isNarrow) 2 else 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (style == AppThemeStyle.MONOLITH || style == AppThemeStyle.STUDIO) tile.status.uppercase() else tile.status,
                        style = statusTextStyle,
                        color = statusColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                statusIndicator()
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = if (isNarrow) 11.dp else 14.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(iconBadgeShape)
                            .background(iconBadgeColor)
                            .then(iconBadgeBorderModifier),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = tile.icon,
                            contentDescription = null,
                            tint = iconTint,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    statusIndicator()
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = if (style == AppThemeStyle.MONOLITH) tile.title.uppercase() else tile.title,
                        style = titleTextStyle,
                        color = titleColor,
                        maxLines = if (isNarrow) 2 else 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (style == AppThemeStyle.MONOLITH || style == AppThemeStyle.STUDIO) tile.status.uppercase() else tile.status,
                        style = statusTextStyle,
                        color = statusColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ThemedControlSheet(
    show: Boolean,
    title: String,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit,
) {
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens
    val posture = LocalWindowPosture.current
    val isExpressive = style == AppThemeStyle.EXPRESSIVE
    if (style == AppThemeStyle.HYPEROS) {
        val hyperSheetMax = if (posture.isTabletopPosture) adaptiveSheetContentMaxHeight(isHyperOs = true) else (posture.screenHeightDp * 0.88f).dp
        WindowBottomSheet(
            show = show,
            title = title,
            sheetMaxWidth = posture.adaptiveSheetMaxWidth(600.dp),
            onDismissRequest = onDismiss,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = posture.adaptiveSheetMaxWidth(600.dp))
                    .heightIn(max = hyperSheetMax)
                    .verticalScroll(rememberScrollState())
                    .imePadding()
                    .padding(bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                content()
            }
        }
    } else if (show) {
        val m3SheetMax = if (posture.isTabletopPosture) adaptiveSheetContentMaxHeight(isHyperOs = false, isExpressive = isExpressive, hasDragHandle = true) else (posture.screenHeightDp * 0.88f).dp
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = onDismiss,
            modifier = adaptiveModalSheetModifier(),
            sheetState = sheetState,
            sheetMaxWidth = posture.adaptiveSheetMaxWidth(600.dp),
            contentWindowInsets = { adaptiveSheetWindowInsets(600) },
            dragHandle = null,
            shape = when (style) {
                AppThemeStyle.MONOLITH -> RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
                AppThemeStyle.STUDIO -> RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
                else -> MaterialTheme.shapes.extraLarge
            },
            containerColor = if (isExpressive) MaterialTheme.colorScheme.surfaceContainerLow else tokens.canvas,
            contentColor = if (isExpressive) MaterialTheme.colorScheme.onSurface else tokens.fgPrimary,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = m3SheetMax)
                    .verticalScroll(rememberScrollState())
                    .imePadding()
                    .padding(start = 20.dp, end = 20.dp, bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                ThemedSheetDragHandle()
                Text(
                    text = if (style == AppThemeStyle.MONOLITH) title.uppercase() else title,
                    style = when (style) {
                        AppThemeStyle.EXPRESSIVE -> MaterialTheme.typography.headlineSmallEmphasized
                        AppThemeStyle.MONOLITH -> MaterialTheme.typography.headlineSmall.copy(
                            fontFamily = DotoDisplayFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            letterSpacing = 0.8.sp,
                        )
                        else -> MaterialTheme.typography.headlineSmall.copy(
                            fontFamily = PlusJakartaSansFamily,
                        )
                    },
                    color = if (isExpressive) MaterialTheme.colorScheme.onSurface else tokens.fgPrimary,
                )
                if (!isExpressive) {
                    ThemedDivider()
                }
                content()
                Spacer(Modifier.height(10.dp))
            }
        }
    }
}

@Composable
private fun GainControlSheet(
    show: Boolean,
    selected: GainLevel?,
    visibleLevels: List<GainLevel>,
    onSelect: (GainLevel) -> Unit,
    onDismiss: () -> Unit,
) {
    ThemedControlSheet(
        show = show,
        title = stringResource(R.string.device_output_gain),
        onDismiss = onDismiss,
    ) {
        GainLevelSelector(
            selected = selected,
            visibleLevels = visibleLevels,
            onSelect = onSelect,
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PromptSoundSheet(
    show: Boolean,
    enabled: Boolean,
    volume: Int,
    voiceIndex: Int,
    showVoiceSwitch: Boolean,
    onCommit: (Boolean, Int, Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens
    var stepIndex by remember(volume, show) { mutableFloatStateOf(nearestHubPromptStep(volume).toFloat()) }
    val displayPercent = HUB_PROMPT_HW_STEPS[stepIndex.toInt().coerceIn(0, HUB_PROMPT_HW_STEPS.lastIndex)]
    val safeVoiceIdx = voiceIndex.coerceIn(0, 1)
    val voiceOptions = listOf(
        stringResource(R.string.prompt_voice_default),
        stringResource(R.string.prompt_voice_yuki),
    )

    ThemedControlSheet(
        show = show,
        title = stringResource(R.string.prompt_sound_title),
        onDismiss = onDismiss,
    ) {
        if (style == AppThemeStyle.HYPEROS) {
            MiuixCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = tokens.cardRadius,
                insideMargin = PaddingValues(0.dp),
                colors = MiuixCardDefaults.defaultColors(color = tokens.card),
            ) {
                SuperSwitch(
                    checked = enabled,
                    onCheckedChange = { next -> onCommit(next, displayPercent, safeVoiceIdx) },
                    title = stringResource(R.string.prompt_sound_title),
                    summary = if (!enabled) stringResource(R.string.prompt_sound_muted) else stringResource(R.string.prompt_sound_volume, displayPercent),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.VolumeMute,
                        contentDescription = stringResource(R.string.cd_lower_prompt_vol),
                        tint = tokens.fgSecondary,
                        modifier = Modifier.size(20.dp),
                    )
                    ThemedSlider(
                        value = stepIndex,
                        onValueChange = { stepIndex = round(it) },
                        onValueChangeFinished = {
                            val exact = HUB_PROMPT_HW_STEPS[stepIndex.toInt().coerceIn(0, HUB_PROMPT_HW_STEPS.lastIndex)]
                            onCommit(enabled, exact, safeVoiceIdx)
                        },
                        valueRange = 0f..16f,
                        steps = 15,
                        enabled = enabled,
                        modifier = Modifier.weight(1f),
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = stringResource(R.string.cd_higher_prompt_vol),
                        tint = tokens.accent,
                        modifier = Modifier.size(20.dp),
                    )
                }
                if (showVoiceSwitch) {
                    val activeVoiceName = voiceOptions.getOrElse(safeVoiceIdx) { voiceOptions.first() }
                    ThemedDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.prompt_voice_label),
                                style = MaterialTheme.typography.titleSmall,
                                color = tokens.fgPrimary,
                            )
                            Text(
                                text = stringResource(R.string.prompt_voice_fw_readonly_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.fgSecondary,
                            )
                        }
                        Surface(
                            shape = miuixShape(8.dp),
                            color = tokens.accentFill,
                            modifier = Modifier.widthIn(max = 140.dp),
                        ) {
                            Text(
                                text = activeVoiceName,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = tokens.accent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }
                    }
                }
            }
        } else {
            val isMonolith = style == AppThemeStyle.MONOLITH
            val isStudio = style == AppThemeStyle.STUDIO
            ThemedCard(
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(role = Role.Switch) { onCommit(!enabled, displayPercent, safeVoiceIdx) }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val volLabel = if (!enabled) stringResource(R.string.prompt_sound_muted) else stringResource(R.string.prompt_sound_volume, displayPercent)
                    Text(
                        text = if (isMonolith) volLabel.uppercase() else volLabel,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = if (isMonolith || isStudio) JetBrainsMonoFamily else MaterialTheme.typography.bodyMedium.fontFamily,
                        ),
                        color = tokens.fgSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    ExpressiveSwitch(
                        checked = enabled,
                        onCheckedChange = { next -> onCommit(next, displayPercent, safeVoiceIdx) },
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.VolumeMute,
                    contentDescription = stringResource(R.string.cd_lower_prompt_vol),
                    tint = tokens.fgSecondary,
                    modifier = Modifier.size(20.dp),
                )
                ThemedSlider(
                    value = stepIndex,
                    onValueChange = { stepIndex = round(it) },
                    onValueChangeFinished = {
                        val exact = HUB_PROMPT_HW_STEPS[stepIndex.toInt().coerceIn(0, HUB_PROMPT_HW_STEPS.lastIndex)]
                        onCommit(enabled, exact, safeVoiceIdx)
                    },
                    valueRange = 0f..16f,
                    steps = 15,
                    enabled = enabled,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                    contentDescription = stringResource(R.string.cd_higher_prompt_vol),
                    tint = tokens.accent,
                    modifier = Modifier.size(20.dp),
                )
            }

            if (showVoiceSwitch) {
                val activeVoiceName = voiceOptions.getOrElse(safeVoiceIdx) { voiceOptions.first() }
                if (style == AppThemeStyle.EXPRESSIVE) {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(MaterialShapes.Sunny.toShape())
                                    .background(MaterialTheme.colorScheme.surfaceContainerLowest),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.RecordVoiceOver,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.prompt_voice_label),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                )
                                Text(
                                    text = stringResource(R.string.prompt_voice_fw_readonly_hint),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.widthIn(max = 140.dp),
                            ) {
                                Text(
                                    text = activeVoiceName,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                                )
                            }
                        }
                    }
                } else {
                    ThemedDivider()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = if (style == AppThemeStyle.MONOLITH) {
                                    stringResource(R.string.prompt_voice_label).uppercase()
                                } else {
                                    stringResource(R.string.prompt_voice_label)
                                },
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = if (style == AppThemeStyle.MONOLITH) JetBrainsMonoFamily else MaterialTheme.typography.titleSmall.fontFamily,
                                ),
                                color = tokens.fgPrimary,
                            )
                            Text(
                                text = stringResource(R.string.prompt_voice_fw_readonly_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.fgSecondary,
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (style == AppThemeStyle.MONOLITH) Color.Transparent else tokens.glass,
                            border = when (style) {
                                AppThemeStyle.MONOLITH -> BorderStroke(1.dp, tokens.accent)
                                AppThemeStyle.STUDIO -> BorderStroke(0.5.dp, tokens.accent.copy(alpha = 0.45f))
                                else -> null
                            },
                            modifier = Modifier.widthIn(max = 140.dp),
                        ) {
                            Text(
                                text = if (style == AppThemeStyle.MONOLITH || style == AppThemeStyle.STUDIO) activeVoiceName.uppercase() else activeVoiceName,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = if (style == AppThemeStyle.MONOLITH || style == AppThemeStyle.STUDIO) JetBrainsMonoFamily else MaterialTheme.typography.labelMedium.fontFamily,
                                ),
                                color = tokens.accent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SpatialAudioSheet(
    show: Boolean,
    enabled: Boolean,
    trackingMode: Int,
    trackingLabels: List<String>,
    onToggleSpatial: (Boolean) -> Unit,
    onSelectTrackingMode: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens
    ThemedControlSheet(
        show = show,
        title = stringResource(R.string.device_spatial_audio),
        onDismiss = onDismiss,
    ) {
        if (style == AppThemeStyle.HYPEROS) {
            MiuixCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = tokens.cardRadius,
                insideMargin = PaddingValues(0.dp),
                colors = MiuixCardDefaults.defaultColors(color = tokens.card),
            ) {
                SuperSwitch(
                    checked = enabled,
                    onCheckedChange = onToggleSpatial,
                    title = stringResource(R.string.device_spatial_audio),
                    summary = if (enabled) stringResource(R.string.action_enabled) else stringResource(R.string.action_off),
                )
                if (enabled) {
                    WindowDropdown(
                        items = trackingLabels,
                        selectedIndex = trackingMode.coerceIn(0, (trackingLabels.size - 1).coerceAtLeast(0)),
                        title = stringResource(R.string.device_head_tracking),
                        showValue = true,
                        onSelectedIndexChange = onSelectTrackingMode,
                    )
                }
            }
        } else {
            val isMonolith = style == AppThemeStyle.MONOLITH
            ThemedCard(
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(role = Role.Switch) { onToggleSpatial(!enabled) }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val statusLabel = if (enabled) stringResource(R.string.action_enabled) else stringResource(R.string.action_off)
                    Text(
                        text = if (isMonolith) statusLabel.uppercase() else statusLabel,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = if (isMonolith || style == AppThemeStyle.STUDIO) JetBrainsMonoFamily else MaterialTheme.typography.bodyMedium.fontFamily,
                        ),
                        color = tokens.fgSecondary,
                    )
                    ExpressiveSwitch(
                        checked = enabled,
                        onCheckedChange = onToggleSpatial,
                    )
                }
            }
            if (enabled) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (isMonolith) {
                            stringResource(R.string.device_head_tracking).uppercase()
                        } else {
                            stringResource(R.string.device_head_tracking)
                        },
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = if (isMonolith) JetBrainsMonoFamily else MaterialTheme.typography.labelLarge.fontFamily,
                        ),
                        color = tokens.fgSecondary,
                    )
                    ThemedSegmentedOptions(
                        options = trackingLabels,
                        selectedIndex = trackingMode,
                        onSelect = onSelectTrackingMode,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun DualDeviceSheet(
    show: Boolean,
    enabled: Boolean,
    showTimeout: Boolean,
    timeoutCode: Int,
    connectedHosts: List<DualConnectedHost>,
    onToggleEnabled: (Boolean) -> Unit,
    onSelectTimeout: (Int) -> Unit,
    onDisconnectHost: (String) -> Unit,
    onRefreshHosts: () -> Unit,
    onDismiss: () -> Unit,
) {
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens
    val timeoutOptions = listOf(
        0 to stringResource(R.string.action_off),
        1 to stringResource(R.string.timeout_min, 10),
        2 to stringResource(R.string.timeout_min, 20),
        3 to stringResource(R.string.timeout_min, 30),
        4 to stringResource(R.string.timeout_min, 60),
    )

    ThemedControlSheet(
        show = show,
        title = stringResource(R.string.dual_device_title),
        onDismiss = onDismiss,
    ) {
        if (style == AppThemeStyle.HYPEROS) {
            MiuixCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = tokens.cardRadius,
                insideMargin = PaddingValues(0.dp),
                colors = MiuixCardDefaults.defaultColors(color = tokens.card),
            ) {
                SuperSwitch(
                    checked = enabled,
                    onCheckedChange = onToggleEnabled,
                    title = stringResource(R.string.dual_device_title),
                    summary = if (enabled) stringResource(R.string.dual_device_sub_enabled) else stringResource(R.string.dual_device_sub_off),
                )
                if (enabled && showTimeout) {
                    WindowDropdown(
                        items = timeoutOptions.map { it.second },
                        selectedIndex = timeoutOptions.indexOfFirst { it.first == timeoutCode }.coerceAtLeast(0),
                        title = stringResource(R.string.dual_device_timeout_label),
                        showValue = true,
                        onSelectedIndexChange = { idx ->
                            timeoutOptions.getOrNull(idx)?.let { onSelectTimeout(it.first) }
                        },
                    )
                }
            }
        } else {
            val isMonolith = style == AppThemeStyle.MONOLITH
            val subText = if (enabled) stringResource(R.string.dual_device_sub_enabled) else stringResource(R.string.dual_device_sub_off)
            ThemedCard(
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(role = Role.Switch) { onToggleEnabled(!enabled) }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (isMonolith) subText.uppercase() else subText,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = if (isMonolith) JetBrainsMonoFamily else MaterialTheme.typography.bodySmall.fontFamily,
                        ),
                        color = tokens.fgSecondary,
                        modifier = Modifier.weight(1f),
                    )
                    ExpressiveSwitch(
                        checked = enabled,
                        onCheckedChange = onToggleEnabled,
                    )
                }
            }
        }

        if (enabled) {
            val isHyperOs = style == AppThemeStyle.HYPEROS
            val isMonolith = style == AppThemeStyle.MONOLITH
            val isExpressive = style == AppThemeStyle.EXPRESSIVE
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (isMonolith) {
                        stringResource(R.string.dual_device_connected_hosts).uppercase()
                    } else {
                        stringResource(R.string.dual_device_connected_hosts)
                    },
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = if (isMonolith) JetBrainsMonoFamily else MaterialTheme.typography.titleSmall.fontFamily,
                    ),
                    color = tokens.fgPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                when {
                    isExpressive -> {
                        IconButton(
                            onClick = onRefreshHosts,
                            shapes = IconButtonDefaults.shapes(),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = stringResource(R.string.cd_refresh_hosts),
                                tint = tokens.accent,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    isHyperOs -> {
                        MiuixIconButton(
                            onClick = onRefreshHosts,
                            modifier = Modifier.size(44.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = stringResource(R.string.cd_refresh_hosts),
                                tint = tokens.accent,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    else -> {
                        val refreshShape = RoundedCornerShape(if (isMonolith) 8.dp else 10.dp)
                        Surface(
                            onClick = onRefreshHosts,
                            shape = refreshShape,
                            color = if (isMonolith) Color.Transparent else tokens.glass,
                            border = BorderStroke(if (isMonolith) 1.dp else 0.5.dp, tokens.border),
                            modifier = Modifier.size(44.dp).clip(refreshShape),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = stringResource(R.string.cd_refresh_hosts),
                                    tint = tokens.accent,
                                    modifier = Modifier.size(17.dp),
                                )
                            }
                        }
                    }
                }
            }
            if (connectedHosts.isNotEmpty()) {
                if (isHyperOs) {
                    MiuixCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = tokens.cardRadius,
                        insideMargin = PaddingValues(0.dp),
                        colors = MiuixCardDefaults.defaultColors(color = tokens.card),
                    ) {
                        connectedHosts.forEachIndexed { idx, host ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = host.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = tokens.fgPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = if (host.slotIndex == 0) {
                                            stringResource(R.string.dual_device_this_host)
                                        } else {
                                            stringResource(R.string.dual_device_secondary_host)
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tokens.fgSecondary,
                                    )
                                }
                                if (host.slotIndex != 0) {
                                    MiuixIconButton(
                                        onClick = { onDisconnectHost(host.macAddress) },
                                        modifier = Modifier.size(44.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = stringResource(R.string.action_disconnect),
                                            tint = tokens.fgSecondary,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                            if (idx < connectedHosts.lastIndex) {
                                ThemedDivider(modifier = Modifier.padding(horizontal = 14.dp))
                            }
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        connectedHosts.forEach { host ->
                            Surface(
                                shape = when (style) {
                                    AppThemeStyle.EXPRESSIVE -> MaterialTheme.shapes.large
                                    AppThemeStyle.MONOLITH -> RoundedCornerShape(10.dp)
                                    else -> RoundedCornerShape(12.dp)
                                },
                                color = if (isExpressive) MaterialTheme.colorScheme.surfaceContainer else tokens.card,
                                border = when {
                                    isExpressive -> null
                                    isMonolith -> BorderStroke(1.dp, tokens.border)
                                    else -> BorderStroke(0.5.dp, tokens.border)
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (isMonolith) host.name.uppercase() else host.name,
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontFamily = if (isMonolith) JetBrainsMonoFamily else MaterialTheme.typography.titleSmall.fontFamily,
                                            ),
                                            color = if (isExpressive) MaterialTheme.colorScheme.onSurface else tokens.fgPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        val hostSub = if (host.slotIndex == 0) {
                                            stringResource(R.string.dual_device_this_host)
                                        } else {
                                            stringResource(R.string.dual_device_secondary_host)
                                        }
                                        Text(
                                            text = if (isMonolith) hostSub.uppercase() else hostSub,
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontFamily = if (isMonolith) JetBrainsMonoFamily else MaterialTheme.typography.bodySmall.fontFamily,
                                            ),
                                            color = if (isExpressive) MaterialTheme.colorScheme.onSurfaceVariant else tokens.fgSecondary,
                                        )
                                    }
                                    if (host.slotIndex != 0) {
                                        if (isExpressive) {
                                            IconButton(
                                                onClick = { onDisconnectHost(host.macAddress) },
                                                shapes = IconButtonDefaults.shapes(),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Close,
                                                    contentDescription = stringResource(R.string.action_disconnect),
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                        } else {
                                            val closeHostShape = RoundedCornerShape(if (isMonolith) 8.dp else 10.dp)
                                            Surface(
                                                onClick = { onDisconnectHost(host.macAddress) },
                                                shape = closeHostShape,
                                                color = if (isMonolith) Color.Transparent else tokens.glass,
                                                border = BorderStroke(if (isMonolith) 1.dp else 0.5.dp, tokens.border),
                                                modifier = Modifier.size(44.dp).clip(closeHostShape),
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Close,
                                                        contentDescription = stringResource(R.string.action_disconnect),
                                                        tint = tokens.fgSecondary,
                                                        modifier = Modifier.size(16.dp),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (style != AppThemeStyle.HYPEROS && showTimeout) {
                ThemedDivider()
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (style == AppThemeStyle.MONOLITH) {
                            stringResource(R.string.dual_device_timeout_label).uppercase()
                        } else {
                            stringResource(R.string.dual_device_timeout_label)
                        },
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = if (style == AppThemeStyle.MONOLITH) JetBrainsMonoFamily else MaterialTheme.typography.titleSmall.fontFamily,
                        ),
                        color = tokens.fgPrimary,
                    )
                    ThemedSegmentedOptions(
                        options = timeoutOptions.map { it.second },
                        selectedIndex = timeoutOptions.indexOfFirst { it.first == timeoutCode }.coerceAtLeast(0),
                        onSelect = { idx ->
                            timeoutOptions.getOrNull(idx)?.let { onSelectTimeout(it.first) }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

/**
 * Theme-Native USB DAC / DSP Controls Hub — 1:1 counterpart to [DeviceControlsHub]:
 * - HyperOS: Single grouped MiuixCard (`WindowDropdown` / `SuperSwitch` / `SuperArrow`).
 * - Material 3 Expressive, Acoustic Studio, Monolith: Responsive 2/3/4-column Bento grid
 *   sharing [BentoControlTile] and [ThemedControlSheet] with TWS devices.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun UsbDeviceControlsHub(
    state: MoondropDeviceState,
    onSelectDacWorkMode: (Int) -> Unit,
    onSelectUsbOutputMode: (Int) -> Unit,
    onSelectSpvPresetGain: (Int) -> Unit,
    onSelectDacFilter: (Int) -> Unit,
    onSelectUsbLedMode: (Int) -> Unit,
    onChangeMicGainDb: (Float) -> Unit,
    onToggleMicEnc: (Boolean) -> Unit,
    onToggleMicMonitor: (Boolean) -> Unit,
    onChangeChannelBalance: (Int) -> Unit,
    onToggleEqPostGain: (Boolean) -> Unit,
    onChangeEqPostGainDb: (Float) -> Unit,
    onFactoryResetUsb: () -> Unit,
    activeGearRackRigName: String? = null,
    onOpenGearRack: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens
    val haptic = LocalHapticFeedback.current
    val caps = state.usbCapabilities

    val showAmp = caps.supportsAmpMode
    val showGain = caps.gainStyle != UsbGainStyle.NONE
    val showFilter = caps.supportsDacFilter
    val showLed = caps.ledStyle != UsbLedStyle.NONE
    val showMicGain = caps.supportsMicGain
    val showMicEnc = caps.supportsMicEnc
    val showMicMonitor = caps.supportsMicMonitor
    val showBalance = caps.supportsChannelBalance
    val showPostGain = caps.supportsEqPostGain
    val showFactoryReset = caps.supportsFactoryReset

    if (!showAmp && !showGain && !showFilter && !showLed && !showMicGain && !showMicEnc && !showMicMonitor && !showBalance && !showPostGain && !showFactoryReset && onOpenGearRack == null) {
        return
    }

    val deviceKey = state.macAddress
    var showGainSheet by remember(deviceKey) { mutableStateOf(false) }
    var showFilterSheet by remember(deviceKey) { mutableStateOf(false) }
    var showLedSheet by remember(deviceKey) { mutableStateOf(false) }
    var showMicGainSheet by remember(deviceKey) { mutableStateOf(false) }
    var showBalanceSheet by remember(deviceKey) { mutableStateOf(false) }
    var showPostGainSheet by remember(deviceKey) { mutableStateOf(false) }
    var showResetConfirm by rememberSaveable(deviceKey) { mutableStateOf(false) }

    val ampStatus = when (state.dacWorkMode) {
        0 -> "Class-H"
        1 -> "Class-AB"
        else -> stringResource(R.string.action_tap_to_set)
    }
    val gainStatus = when (caps.gainStyle) {
        UsbGainStyle.TWO_STEP_LOW_HIGH -> when (state.usbOutputMode) {
            0 -> stringResource(R.string.gain_low)
            1 -> stringResource(R.string.gain_high)
            else -> stringResource(R.string.action_tap_to_set)
        }
        UsbGainStyle.THREE_STEP_PRESET -> when (state.usbPresetGain) {
            0 -> stringResource(R.string.gain_low)
            1 -> stringResource(R.string.gain_medium)
            2 -> stringResource(R.string.gain_high)
            else -> stringResource(R.string.action_tap_to_set)
        }
        UsbGainStyle.NONE -> ""
    }
    val filterStatus = state.dacFilterIndex?.let { DacFilterMode.fromWire(it)?.shortName }
        ?: stringResource(R.string.action_tap_to_set)
    val binaryLedEnabled = (state.usbLedMode ?: 1) != 0
    val comtureLed = ComtureLedMode.fromWire(state.usbLedMode ?: 0) ?: ComtureLedMode.ALWAYS_ON
    val micGainDb = state.usbMicGainDb ?: 0f
    val micGainText = "${if (micGainDb > 0f) "+" else ""}${"%.1f".format(micGainDb)} dB"
    val balanceStatus = when {
        state.channelBalance < 0 -> stringResource(R.string.usb_balance_left, -state.channelBalance)
        state.channelBalance > 0 -> stringResource(R.string.usb_balance_right, state.channelBalance)
        else -> stringResource(R.string.usb_balance_center)
    }
    val postGainDb = state.usbEqPostGainDb ?: 0f
    val postGainStatus = if (state.usbEqPostGainEnabled) {
        stringResource(R.string.usb_eq_post_gain_value, "%.1f".format(postGainDb))
    } else {
        stringResource(R.string.action_off)
    }

    if (style == AppThemeStyle.HYPEROS) {
        Column(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ThemedSectionHeader(
                title = stringResource(R.string.device_controls_section),
                modifier = Modifier.padding(horizontal = 4.dp),
            )
            MiuixCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = tokens.cardRadius,
                insideMargin = PaddingValues(0.dp),
                colors = MiuixCardDefaults.defaultColors(color = tokens.card),
            ) {
                if (showAmp) {
                    WindowDropdown(
                        items = listOf("Class-H", "Class-AB"),
                        selectedIndex = (state.dacWorkMode ?: 0).coerceIn(0, 1),
                        title = stringResource(R.string.usb_amp_mode),
                        showValue = true,
                        onSelectedIndexChange = onSelectDacWorkMode,
                    )
                }
                if (showGain) {
                    if (caps.gainStyle == UsbGainStyle.TWO_STEP_LOW_HIGH) {
                        WindowDropdown(
                            items = listOf(stringResource(R.string.gain_low_full), stringResource(R.string.gain_high_full)),
                            selectedIndex = (state.usbOutputMode ?: 0).coerceIn(0, 1),
                            title = stringResource(R.string.device_output_gain),
                            showValue = true,
                            onSelectedIndexChange = onSelectUsbOutputMode,
                        )
                    } else {
                        WindowDropdown(
                            items = listOf(
                                stringResource(R.string.gain_low),
                                stringResource(R.string.gain_medium),
                                stringResource(R.string.gain_high),
                            ),
                            selectedIndex = (state.usbPresetGain ?: 0).coerceIn(0, 2),
                            title = stringResource(R.string.device_output_gain),
                            showValue = true,
                            onSelectedIndexChange = onSelectSpvPresetGain,
                        )
                    }
                }
                if (showFilter) {
                    val modes = DacFilterMode.entries
                    val selectedIdx = modes.indexOfFirst { it.wireCode == state.dacFilterIndex }.coerceAtLeast(0)
                    WindowDropdown(
                        items = modes.map { "${it.shortName} · ${stringResource(it.subtitleRes)}" },
                        selectedIndex = selectedIdx,
                        title = stringResource(R.string.usb_dac_filter),
                        showValue = true,
                        onSelectedIndexChange = { idx ->
                            modes.getOrNull(idx)?.let { onSelectDacFilter(it.wireCode) }
                        },
                    )
                }
                if (showLed) {
                    if (caps.ledStyle == UsbLedStyle.BINARY_SWITCH) {
                        SuperSwitch(
                            checked = binaryLedEnabled,
                            onCheckedChange = { on -> onSelectUsbLedMode(if (on) 1 else 0) },
                            title = stringResource(R.string.usb_dac_led),
                            summary = if (binaryLedEnabled) stringResource(R.string.usb_dac_led_on) else stringResource(R.string.usb_dac_led_off),
                        )
                    } else {
                        val entries = ComtureLedMode.entries
                        val selectedIdx = entries.indexOfFirst { it.wireCode == state.usbLedMode }.coerceAtLeast(0)
                        WindowDropdown(
                            items = entries.map { stringResource(it.labelRes) },
                            selectedIndex = selectedIdx,
                            title = stringResource(R.string.device_indicator_led),
                            showValue = true,
                            onSelectedIndexChange = { idx ->
                                entries.getOrNull(idx)?.let { onSelectUsbLedMode(it.wireCode) }
                            },
                        )
                    }
                }
                if (showMicGain) {
                    SuperArrow(
                        title = stringResource(R.string.usb_mic_gain),
                        summary = micGainText,
                        onClick = { showMicGainSheet = true },
                    )
                }
                if (showMicEnc) {
                    SuperSwitch(
                        checked = state.usbMicEncEnabled,
                        onCheckedChange = onToggleMicEnc,
                        title = stringResource(R.string.usb_mic_enc),
                        summary = if (state.usbMicEncEnabled) stringResource(R.string.usb_mic_enc_on) else stringResource(R.string.usb_mic_enc_off),
                    )
                }
                if (showMicMonitor) {
                    SuperSwitch(
                        checked = state.usbMicMonitorEnabled,
                        onCheckedChange = onToggleMicMonitor,
                        title = stringResource(R.string.usb_mic_monitor),
                        summary = if (state.usbMicMonitorEnabled) stringResource(R.string.usb_mic_monitor_on) else stringResource(R.string.usb_mic_monitor_off),
                    )
                }
                if (showBalance) {
                    SuperArrow(
                        title = stringResource(R.string.usb_channel_balance),
                        summary = balanceStatus,
                        onClick = { showBalanceSheet = true },
                    )
                }
                if (showPostGain) {
                    SuperArrow(
                        title = stringResource(R.string.usb_eq_post_gain),
                        summary = postGainStatus,
                        onClick = { showPostGainSheet = true },
                    )
                }
                if (onOpenGearRack != null) {
                    SuperArrow(
                        title = stringResource(R.string.gear_rack_title),
                        summary = activeGearRackRigName ?: stringResource(R.string.gear_rack_add_short),
                        onClick = onOpenGearRack,
                    )
                }
                if (showFactoryReset) {
                    SuperArrow(
                        title = stringResource(R.string.usb_factory_reset),
                        summary = stringResource(R.string.usb_factory_reset_sub),
                        onClick = { showResetConfirm = true },
                    )
                }
            }
        }
    } else {
        val tiles = buildList {
            if (showAmp) {
                add(
                    BentoControlTileModel(
                        key = "usb_amp",
                        title = stringResource(R.string.usb_amp_mode),
                        status = ampStatus,
                        icon = Icons.Rounded.Bolt,
                        active = state.dacWorkMode == 1,
                        isToggle = true,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectDacWorkMode(if (state.dacWorkMode == 1) 0 else 1)
                        },
                    ),
                )
            }
            if (showGain) {
                val hasGain = if (caps.gainStyle == UsbGainStyle.TWO_STEP_LOW_HIGH) {
                    state.usbOutputMode != null
                } else {
                    state.usbPresetGain != null
                }
                add(
                    BentoControlTileModel(
                        key = "usb_gain",
                        title = stringResource(R.string.device_output_gain),
                        status = gainStatus,
                        icon = Icons.Rounded.GraphicEq,
                        active = hasGain,
                        isToggle = false,
                        onClick = { showGainSheet = true },
                    ),
                )
            }
            if (showFilter) {
                add(
                    BentoControlTileModel(
                        key = "usb_filter",
                        title = stringResource(R.string.usb_dac_filter),
                        status = filterStatus,
                        icon = Icons.Rounded.Tune,
                        active = state.dacFilterIndex != null,
                        isToggle = false,
                        onClick = { showFilterSheet = true },
                    ),
                )
            }
            if (showLed) {
                if (caps.ledStyle == UsbLedStyle.BINARY_SWITCH) {
                    add(
                        BentoControlTileModel(
                            key = "usb_led",
                            title = stringResource(R.string.usb_dac_led),
                            status = if (binaryLedEnabled) stringResource(R.string.action_enabled) else stringResource(R.string.action_off),
                            icon = Icons.Rounded.Lightbulb,
                            active = binaryLedEnabled,
                            isToggle = true,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectUsbLedMode(if (binaryLedEnabled) 0 else 1)
                            },
                        ),
                    )
                } else {
                    add(
                        BentoControlTileModel(
                            key = "usb_led",
                            title = stringResource(R.string.device_indicator_led),
                            status = stringResource(comtureLed.labelRes),
                            icon = Icons.Rounded.Lightbulb,
                            active = comtureLed != ComtureLedMode.ALWAYS_OFF,
                            isToggle = false,
                            onClick = { showLedSheet = true },
                        ),
                    )
                }
            }
            if (showMicGain) {
                add(
                    BentoControlTileModel(
                        key = "usb_mic_gain",
                        title = stringResource(R.string.usb_mic_gain),
                        status = micGainText,
                        icon = Icons.Rounded.Mic,
                        active = abs(micGainDb) > 0.05f,
                        isToggle = false,
                        onClick = { showMicGainSheet = true },
                    ),
                )
            }
            if (showMicEnc) {
                add(
                    BentoControlTileModel(
                        key = "usb_mic_enc",
                        title = stringResource(R.string.usb_mic_enc),
                        status = if (state.usbMicEncEnabled) stringResource(R.string.action_enabled) else stringResource(R.string.action_off),
                        icon = Icons.Rounded.RecordVoiceOver,
                        active = state.usbMicEncEnabled,
                        isToggle = true,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onToggleMicEnc(!state.usbMicEncEnabled)
                        },
                    ),
                )
            }
            if (showMicMonitor) {
                add(
                    BentoControlTileModel(
                        key = "usb_mic_monitor",
                        title = stringResource(R.string.usb_mic_monitor),
                        status = if (state.usbMicMonitorEnabled) stringResource(R.string.action_enabled) else stringResource(R.string.action_off),
                        icon = Icons.Rounded.Hearing,
                        active = state.usbMicMonitorEnabled,
                        isToggle = true,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onToggleMicMonitor(!state.usbMicMonitorEnabled)
                        },
                    ),
                )
            }
            if (showBalance) {
                add(
                    BentoControlTileModel(
                        key = "usb_balance",
                        title = stringResource(R.string.usb_channel_balance),
                        status = balanceStatus,
                        icon = Icons.Rounded.Balance,
                        active = state.channelBalance != 0,
                        isToggle = false,
                        onClick = { showBalanceSheet = true },
                    ),
                )
            }
            if (showPostGain) {
                add(
                    BentoControlTileModel(
                        key = "usb_post_gain",
                        title = stringResource(R.string.usb_eq_post_gain),
                        status = postGainStatus,
                        icon = Icons.Rounded.Tune,
                        active = state.usbEqPostGainEnabled,
                        isToggle = false,
                        onClick = { showPostGainSheet = true },
                    ),
                )
            }
            if (onOpenGearRack != null) {
                add(
                    BentoControlTileModel(
                        key = "usb_gear_rack",
                        title = stringResource(R.string.gear_rack_title),
                        status = activeGearRackRigName ?: stringResource(R.string.gear_rack_add_short),
                        icon = Icons.Rounded.Headphones,
                        active = activeGearRackRigName != null,
                        isToggle = false,
                        onClick = onOpenGearRack,
                    ),
                )
            }
            if (showFactoryReset) {
                add(
                    BentoControlTileModel(
                        key = "usb_reset",
                        title = stringResource(R.string.usb_factory_reset),
                        status = stringResource(R.string.action_reset),
                        icon = Icons.Rounded.RestartAlt,
                        active = false,
                        isToggle = false,
                        onClick = { showResetConfirm = true },
                    ),
                )
            }
        }

        Column(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ThemedSectionHeader(
                title = stringResource(R.string.device_controls_section),
                modifier = Modifier.padding(horizontal = 2.dp),
            )
            val posture = LocalWindowPosture.current
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val columns = when {
                    maxWidth < 260.dp -> 1
                    maxWidth < 480.dp -> 2
                    maxWidth < 700.dp -> 3
                    else -> 4
                }
                val isNarrow = maxWidth < 340.dp || posture.isCompactWidth
                val rows = tiles.chunked(columns)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    rows.forEach { rowTiles ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Max),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            rowTiles.forEach { tile ->
                                BentoControlTile(
                                    tile = tile,
                                    style = style,
                                    fullWidth = columns == 1 || (columns == 2 && rowTiles.size == 1),
                                    isNarrow = isNarrow,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight(),
                                )
                            }
                            if (columns >= 3 && rowTiles.size < columns) {
                                repeat(columns - rowTiles.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showGain) {
        UsbGainControlSheet(
            show = showGainSheet,
            gainStyle = caps.gainStyle,
            usbOutputMode = state.usbOutputMode,
            usbPresetGain = state.usbPresetGain,
            onSelectUsbOutputMode = {
                onSelectUsbOutputMode(it)
                showGainSheet = false
            },
            onSelectSpvPresetGain = {
                onSelectSpvPresetGain(it)
                showGainSheet = false
            },
            onDismiss = { showGainSheet = false },
        )
    }

    if (showFilter) {
        UsbDacFilterSheet(
            show = showFilterSheet,
            selectedWireCode = state.dacFilterIndex,
            onSelectFilter = {
                onSelectDacFilter(it)
                showFilterSheet = false
            },
            onDismiss = { showFilterSheet = false },
        )
    }

    if (showLed && caps.ledStyle == UsbLedStyle.THREE_STATE_COMTURE) {
        UsbComtureLedSheet(
            show = showLedSheet,
            ledMode = state.usbLedMode,
            onSelectLedMode = {
                onSelectUsbLedMode(it)
                showLedSheet = false
            },
            onDismiss = { showLedSheet = false },
        )
    }

    if (showMicGain) {
        UsbMicGainSheet(
            show = showMicGainSheet,
            micGainDb = micGainDb,
            onChangeMicGainDb = onChangeMicGainDb,
            onDismiss = { showMicGainSheet = false },
        )
    }

    if (showBalance) {
        UsbChannelBalanceSheet(
            show = showBalanceSheet,
            balance = state.channelBalance,
            onChangeBalance = onChangeChannelBalance,
            onDismiss = { showBalanceSheet = false },
        )
    }

    if (showPostGain) {
        UsbPostGainSheet(
            show = showPostGainSheet,
            enabled = state.usbEqPostGainEnabled,
            postGainDb = postGainDb,
            onToggleEnabled = onToggleEqPostGain,
            onChangePostGainDb = onChangeEqPostGainDb,
            onDismiss = { showPostGainSheet = false },
        )
    }

    if (showFactoryReset) {
        UsbFactoryResetDialog(
            show = showResetConfirm,
            deviceName = state.deviceName,
            onConfirm = {
                showResetConfirm = false
                onFactoryResetUsb()
            },
            onDismiss = { showResetConfirm = false },
        )
    }
}

@Composable
private fun UsbGainControlSheet(
    show: Boolean,
    gainStyle: UsbGainStyle,
    usbOutputMode: Int?,
    usbPresetGain: Int?,
    onSelectUsbOutputMode: (Int) -> Unit,
    onSelectSpvPresetGain: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    ThemedControlSheet(
        show = show,
        title = stringResource(R.string.device_output_gain),
        onDismiss = onDismiss,
    ) {
        if (gainStyle == UsbGainStyle.TWO_STEP_LOW_HIGH) {
            ThemedSegmentedOptions(
                options = listOf(stringResource(R.string.gain_low_full), stringResource(R.string.gain_high_full)),
                selectedIndex = usbOutputMode ?: -1,
                onSelect = onSelectUsbOutputMode,
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            ThemedSegmentedOptions(
                options = listOf(
                    stringResource(R.string.gain_low),
                    stringResource(R.string.gain_medium),
                    stringResource(R.string.gain_high),
                ),
                selectedIndex = usbPresetGain ?: -1,
                onSelect = onSelectSpvPresetGain,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun UsbDacFilterSheet(
    show: Boolean,
    selectedWireCode: Int?,
    onSelectFilter: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens
    val isExpressive = style == AppThemeStyle.EXPRESSIVE
    val isMonolith = style == AppThemeStyle.MONOLITH
    val isStudio = style == AppThemeStyle.STUDIO

    ThemedControlSheet(
        show = show,
        title = stringResource(R.string.usb_dac_filter),
        onDismiss = onDismiss,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            DacFilterMode.entries.forEach { mode ->
                val selected = selectedWireCode == mode.wireCode
                val rowBg = when {
                    isExpressive && selected -> MaterialTheme.colorScheme.primaryContainer
                    isExpressive -> MaterialTheme.colorScheme.surfaceContainer
                    isMonolith && selected -> tokens.cardElevated
                    isMonolith -> Color.Transparent
                    isStudio && selected -> tokens.glass
                    selected -> tokens.accentFill
                    else -> tokens.card
                }
                val titleColor = when {
                    isExpressive && selected -> MaterialTheme.colorScheme.onPrimaryContainer
                    isExpressive -> MaterialTheme.colorScheme.onSurface
                    else -> tokens.fgPrimary
                }
                val descColor = when {
                    isExpressive && selected -> MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                    isExpressive -> MaterialTheme.colorScheme.onSurfaceVariant
                    else -> tokens.fgSecondary
                }
                val borderStroke = when {
                    isExpressive -> null
                    isMonolith && selected -> BorderStroke(1.5.dp, tokens.accent)
                    isMonolith -> BorderStroke(1.dp, tokens.border)
                    isStudio && selected -> BorderStroke(0.75.dp, tokens.accent.copy(alpha = 0.7f))
                    isStudio -> BorderStroke(0.5.dp, tokens.border)
                    else -> null
                }
                val filterRowShape = when (style) {
                    AppThemeStyle.HYPEROS -> miuixShape(tokens.innerRadius)
                    AppThemeStyle.MONOLITH -> RoundedCornerShape(10.dp)
                    AppThemeStyle.STUDIO -> RoundedCornerShape(12.dp)
                    AppThemeStyle.EXPRESSIVE -> MaterialTheme.shapes.large
                }
                Surface(
                    onClick = { onSelectFilter(mode.wireCode) },
                    shape = filterRowShape,
                    color = rowBg,
                    border = borderStroke,
                    modifier = Modifier.fillMaxWidth().clip(filterRowShape),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            val modeTitle = "${mode.shortName} · ${stringResource(mode.subtitleRes)}"
                            Text(
                                text = if (isMonolith) modeTitle.uppercase() else modeTitle,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = if (isMonolith) JetBrainsMonoFamily else MaterialTheme.typography.titleSmall.fontFamily,
                                ),
                                color = titleColor,
                            )
                            Text(
                                text = stringResource(mode.descriptionRes),
                                style = MaterialTheme.typography.bodySmall,
                                color = descColor,
                            )
                        }
                        if (selected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = stringResource(R.string.action_selected),
                                tint = if (isExpressive) MaterialTheme.colorScheme.onPrimaryContainer else tokens.accent,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UsbComtureLedSheet(
    show: Boolean,
    ledMode: Int?,
    onSelectLedMode: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val tokens = MoondropDesign.tokens
    val selected = ComtureLedMode.fromWire(ledMode ?: 0) ?: ComtureLedMode.ALWAYS_ON
    val entries = ComtureLedMode.entries

    ThemedControlSheet(
        show = show,
        title = stringResource(R.string.device_indicator_led),
        onDismiss = onDismiss,
    ) {
        Text(
            text = stringResource(selected.descriptionRes),
            style = MaterialTheme.typography.bodyMedium,
            color = tokens.fgSecondary,
        )
        ThemedSegmentedOptions(
            options = entries.map { stringResource(it.labelRes) },
            selectedIndex = entries.indexOf(selected).coerceAtLeast(0),
            onSelect = { idx -> entries.getOrNull(idx)?.let { onSelectLedMode(it.wireCode) } },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun UsbMicGainSheet(
    show: Boolean,
    micGainDb: Float,
    onChangeMicGainDb: (Float) -> Unit,
    onDismiss: () -> Unit,
) {
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens
    val isMonolith = style == AppThemeStyle.MONOLITH
    var draftDb by remember(micGainDb, show) { mutableFloatStateOf(micGainDb.coerceIn(-12f, 12f)) }
    val stepped = (round(draftDb * 2f) / 2f).coerceIn(-12f, 12f)

    ThemedControlSheet(
        show = show,
        title = stringResource(R.string.usb_mic_gain),
        onDismiss = onDismiss,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.usb_mic_gain_sub),
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.fgSecondary,
                modifier = Modifier.weight(1f).padding(end = 12.dp),
            )
            Text(
                text = "${if (stepped > 0f) "+" else ""}${"%.1f".format(stepped)} dB",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontFamily = if (isMonolith || style == AppThemeStyle.STUDIO) JetBrainsMonoFamily else MaterialTheme.typography.titleMedium.fontFamily,
                ),
                color = tokens.accent,
            )
        }
        ThemedSlider(
            value = draftDb,
            onValueChange = { draftDb = round(it * 2f) / 2f },
            onValueChangeFinished = {
                onChangeMicGainDb((round(draftDb * 2f) / 2f).coerceIn(-12f, 12f))
            },
            valueRange = -12f..12f,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun UsbChannelBalanceSheet(
    show: Boolean,
    balance: Int,
    onChangeBalance: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens
    var draftBalance by remember(balance, show) { mutableFloatStateOf(balance.toFloat().coerceIn(-12f, 12f)) }
    val rounded = round(draftBalance).toInt().coerceIn(-12, 12)

    ThemedControlSheet(
        show = show,
        title = stringResource(R.string.usb_channel_balance),
        onDismiss = onDismiss,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = when {
                    rounded < 0 -> stringResource(R.string.usb_balance_left, -rounded)
                    rounded > 0 -> stringResource(R.string.usb_balance_right, rounded)
                    else -> stringResource(R.string.usb_balance_center)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.fgSecondary,
            )
            if (rounded != 0) {
                ThemedSecondaryButton(
                    text = stringResource(R.string.usb_balance_center_btn),
                    onClick = {
                        draftBalance = 0f
                        onChangeBalance(0)
                    },
                    height = 48.dp,
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "L",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = tokens.accent,
            )
            ThemedSlider(
                value = draftBalance,
                onValueChange = { draftBalance = round(it) },
                onValueChangeFinished = {
                    onChangeBalance(round(draftBalance).toInt().coerceIn(-12, 12))
                },
                valueRange = -12f..12f,
                steps = 23,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "R",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = tokens.accentSecondary,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun UsbPostGainSheet(
    show: Boolean,
    enabled: Boolean,
    postGainDb: Float,
    onToggleEnabled: (Boolean) -> Unit,
    onChangePostGainDb: (Float) -> Unit,
    onDismiss: () -> Unit,
) {
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens
    val isMonolith = style == AppThemeStyle.MONOLITH
    var draftPostGain by remember(postGainDb, show) { mutableFloatStateOf(postGainDb.coerceIn(0f, 15f)) }
    val stepped = (round(draftPostGain * 10f) / 10f).coerceIn(0f, 15f)

    ThemedControlSheet(
        show = show,
        title = stringResource(R.string.usb_eq_post_gain),
        onDismiss = onDismiss,
    ) {
        if (style == AppThemeStyle.HYPEROS) {
            MiuixCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = tokens.cardRadius,
                insideMargin = PaddingValues(0.dp),
                colors = MiuixCardDefaults.defaultColors(color = tokens.card),
            ) {
                SuperSwitch(
                    checked = enabled,
                    onCheckedChange = onToggleEnabled,
                    title = stringResource(R.string.usb_eq_post_gain),
                    summary = if (enabled) {
                        stringResource(R.string.usb_eq_post_gain_value, "%.1f".format(stepped))
                    } else {
                        stringResource(R.string.action_off)
                    },
                )
            }
        } else {
            ThemedCard(
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(role = Role.Switch) { onToggleEnabled(!enabled) }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val label = if (enabled) {
                        stringResource(R.string.usb_eq_post_gain_value, "%.1f".format(stepped))
                    } else {
                        stringResource(R.string.action_off)
                    }
                    Text(
                        text = if (isMonolith) label.uppercase() else label,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = if (isMonolith || style == AppThemeStyle.STUDIO) JetBrainsMonoFamily else MaterialTheme.typography.bodyMedium.fontFamily,
                        ),
                        color = tokens.fgSecondary,
                    )
                    ExpressiveSwitch(
                        checked = enabled,
                        onCheckedChange = onToggleEnabled,
                    )
                }
            }
        }
        if (enabled) {
            val stepShape = when (style) {
                AppThemeStyle.EXPRESSIVE -> CircleShape
                AppThemeStyle.HYPEROS -> miuixShape(10.dp)
                AppThemeStyle.STUDIO -> RoundedCornerShape(8.dp)
                AppThemeStyle.MONOLITH -> RoundedCornerShape(4.dp)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val decPostCd = stringResource(R.string.cd_decrease_post_gain)
                val incPostCd = stringResource(R.string.cd_increase_post_gain)
                Surface(
                    onClick = {
                        val next = com.reiux.moonpair.usb.UsbNvramVault.stepPostGainDb(stepped, -0.1f)
                        draftPostGain = next
                        onChangePostGainDb(next)
                    },
                    shape = stepShape,
                    color = tokens.track,
                    border = if (tokens.cardBorderWidth > 0.dp) BorderStroke(tokens.cardBorderWidth, tokens.border) else null,
                    modifier = Modifier
                        .heightIn(min = 44.dp)
                        .clip(stepShape)
                        .semantics { contentDescription = decPostCd },
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                        Text(
                            text = "-0.1",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold),
                            color = tokens.fgPrimary,
                        )
                    }
                }
                ThemedSlider(
                    value = draftPostGain,
                    onValueChange = { draftPostGain = round(it * 2f) / 2f },
                    onValueChangeFinished = {
                        onChangePostGainDb((round(draftPostGain * 10f) / 10f).coerceIn(0f, 15f))
                    },
                    valueRange = 0f..15f,
                    modifier = Modifier.weight(1f),
                )
                Surface(
                    onClick = {
                        val next = com.reiux.moonpair.usb.UsbNvramVault.stepPostGainDb(stepped, +0.1f)
                        draftPostGain = next
                        onChangePostGainDb(next)
                    },
                    shape = stepShape,
                    color = tokens.track,
                    border = if (tokens.cardBorderWidth > 0.dp) BorderStroke(tokens.cardBorderWidth, tokens.border) else null,
                    modifier = Modifier
                        .heightIn(min = 44.dp)
                        .clip(stepShape)
                        .semantics { contentDescription = incPostCd },
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                        Text(
                            text = "+0.1",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold),
                            color = tokens.accent,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun UsbFactoryResetDialog(
    show: Boolean,
    deviceName: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens
    val posture = LocalWindowPosture.current

    if (style == AppThemeStyle.HYPEROS) {
        DeskAwareWindowDialog(
            show = show,
            title = stringResource(R.string.usb_factory_reset_dialog_title),
            summary = stringResource(R.string.usb_factory_reset_dialog_body, deviceName),
            onDismissRequest = onDismiss,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = posture.adaptiveDialogMaxHeight())
                    .verticalScroll(rememberScrollState()),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    MiuixTextButton(
                        text = stringResource(R.string.action_cancel),
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        colors = MiuixButtonDefaults.textButtonColors(),
                    )
                    MiuixTextButton(
                        text = stringResource(R.string.action_reset),
                        onClick = onConfirm,
                        modifier = Modifier.weight(1f),
                        colors = MiuixButtonDefaults.textButtonColors(
                            color = tokens.batteryLow,
                            textColor = Color.White,
                        ),
                    )
                }
            }
        }
    } else if (show && style == AppThemeStyle.EXPRESSIVE) {
        AlertDialog(
            onDismissRequest = onDismiss,
            properties = EdgeToEdgeDialogProperties,
            modifier = adaptiveEdgeToEdgeDialogModifier(maxWidth = 460.dp),
            shape = MaterialTheme.shapes.extraLarge,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 0.dp,
            icon = if (posture.isTabletopPosture) null else {
                {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(MaterialShapes.Cookie9Sided.toShape())
                            .background(MaterialTheme.colorScheme.tertiaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RestartAlt,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onTertiaryContainer,
                        )
                    }
                }
            },
            title = {
                Text(
                    text = stringResource(R.string.usb_factory_reset_dialog_title),
                    style = MaterialTheme.typography.headlineSmallEmphasized,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            },
            text = {
                ApplyDeskModeDialogGravity()
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = adaptiveAlertDialogBodyMaxHeight(hasIcon = false))
                        .verticalScroll(rememberScrollState()),
                ) {
                    Text(
                        text = stringResource(R.string.usb_factory_reset_dialog_body, deviceName),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            dismissButton = {
                FilledTonalButton(
                    onClick = onDismiss,
                    shapes = ButtonDefaults.shapes(),
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
            confirmButton = {
                Button(
                    onClick = onConfirm,
                    shapes = ButtonDefaults.shapes(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                ) {
                    Text(stringResource(R.string.action_reset))
                }
            },
        )
    } else if (show) {
        val isMonolith = style == AppThemeStyle.MONOLITH
        Dialog(
            onDismissRequest = onDismiss,
            properties = EdgeToEdgeDialogProperties,
        ) {
            ApplyDeskModeDialogGravity()
            Surface(
                shape = RoundedCornerShape(if (isMonolith) 14.dp else 18.dp),
                color = tokens.cardElevated,
                tonalElevation = 0.dp,
                border = BorderStroke(if (isMonolith) 1.dp else 0.75.dp, tokens.border),
                modifier = adaptiveEdgeToEdgeDialogModifier(maxWidth = 440.dp),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    val iconShape = RoundedCornerShape(if (isMonolith) 8.dp else 10.dp)
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(iconShape)
                            .background(if (isMonolith) Color.Transparent else tokens.glass)
                            .border(
                                width = if (isMonolith) 1.dp else 0.5.dp,
                                color = if (isMonolith) tokens.accent else tokens.border,
                                shape = iconShape,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RestartAlt,
                            contentDescription = null,
                            tint = tokens.accent,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Text(
                        text = if (isMonolith) {
                            stringResource(R.string.usb_factory_reset_dialog_title).uppercase()
                        } else {
                            stringResource(R.string.usb_factory_reset_dialog_title)
                        },
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = if (isMonolith) DotoDisplayFamily else PlusJakartaSansFamily,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = if (isMonolith) 0.6.sp else 0.sp,
                        ),
                        color = tokens.fgPrimary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    ThemedDivider()
                    Text(
                        text = stringResource(R.string.usb_factory_reset_dialog_body, deviceName),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = if (isMonolith) JetBrainsMonoFamily else PlusJakartaSansFamily,
                        ),
                        color = tokens.fgSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        ThemedSecondaryButton(
                            text = stringResource(R.string.action_cancel),
                            onClick = onDismiss,
                            height = 48.dp,
                            modifier = Modifier.weight(1f),
                        )
                        val destructiveShape = RoundedCornerShape(if (isMonolith) 10.dp else 12.dp)
                        Surface(
                            onClick = onConfirm,
                            shape = destructiveShape,
                            color = tokens.batteryLow,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(destructiveShape),
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = if (isMonolith) stringResource(R.string.action_reset).uppercase() else stringResource(R.string.action_reset),
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontFamily = if (isMonolith) JetBrainsMonoFamily else PlusJakartaSansFamily,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = Color.White,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
