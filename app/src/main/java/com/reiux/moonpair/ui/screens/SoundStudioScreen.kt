package com.reiux.moonpair.ui.screens

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.reiux.moonpair.R
import com.reiux.moonpair.bluetooth.DspHardwareContract
import com.reiux.moonpair.bluetooth.MoondropDeviceState
import com.reiux.moonpair.bluetooth.PeEqCodec
import com.reiux.moonpair.bluetooth.SquiglinkEqParser
import com.reiux.moonpair.bluetooth.StudioCompareSlot
import com.reiux.moonpair.bluetooth.StudioDspEngine
import com.reiux.moonpair.bluetooth.StudioWorkbenchState
import com.reiux.moonpair.bluetooth.UsbProtocolFamily
import com.reiux.moonpair.usb.UsbEchoAClient
import com.reiux.moonpair.network.MeasuredCurve
import com.reiux.moonpair.network.TargetLibraryEntry
import com.reiux.moonpair.network.TargetLibraryRepository
import com.reiux.moonpair.prefs.AppThemeStyle
import com.reiux.moonpair.prefs.SavedEqPreset
import com.reiux.moonpair.ui.components.AppThemeBackdrop
import com.reiux.moonpair.ui.components.ExpressiveFilledShape
import com.reiux.moonpair.ui.components.ThemedCard
import com.reiux.moonpair.ui.components.ThemedDivider
import com.reiux.moonpair.ui.components.ThemedPrimaryButton
import com.reiux.moonpair.ui.components.ThemedSecondaryButton
import com.reiux.moonpair.ui.components.ThemedSegmentedOptions
import com.reiux.moonpair.ui.components.ThemedSlider
import com.reiux.moonpair.ui.components.ThemedSpinner
import com.reiux.moonpair.ui.components.hyperOsScrollPhysics
import com.reiux.moonpair.ui.theme.ApplyDeskModeDialogGravity
import com.reiux.moonpair.ui.theme.DeskAwareWindowDialog
import com.reiux.moonpair.ui.theme.EdgeToEdgeDialogProperties
import com.reiux.moonpair.ui.theme.adaptiveEdgeToEdgeDialogModifier
import com.reiux.moonpair.ui.theme.DotoDisplayFamily
import com.reiux.moonpair.ui.theme.JetBrainsMonoFamily
import com.reiux.moonpair.ui.theme.LocalReducedMotion
import com.reiux.moonpair.ui.theme.LocalWindowPosture
import com.reiux.moonpair.ui.theme.adaptiveAlertDialogBodyMaxHeight
import com.reiux.moonpair.ui.theme.adaptiveModalSheetModifier
import com.reiux.moonpair.ui.theme.adaptiveSheetContentMaxHeight
import com.reiux.moonpair.ui.theme.adaptiveSheetWindowInsets
import com.reiux.moonpair.ui.theme.MoondropDesign
import com.reiux.moonpair.ui.theme.rememberDeskTopStageSpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.util.Locale
import top.yukonga.miuix.kmp.basic.Button as MiuixButton
import top.yukonga.miuix.kmp.basic.ButtonDefaults as MiuixButtonDefaults
import top.yukonga.miuix.kmp.basic.Card as MiuixCard
import top.yukonga.miuix.kmp.basic.CardDefaults as MiuixCardDefaults
import top.yukonga.miuix.kmp.basic.HorizontalDivider as MiuixHorizontalDivider
import top.yukonga.miuix.kmp.basic.IconButton as MiuixIconButton
import top.yukonga.miuix.kmp.basic.TextButton as MiuixTextButton
import top.yukonga.miuix.kmp.basic.TextField as MiuixTextField
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.extra.WindowBottomSheet
import top.yukonga.miuix.kmp.theme.miuixShape
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt

private enum class StudioDockAction(val labelRes: Int) {
    TARGET(R.string.studio_dock_target),
    AUTO_EQ(R.string.studio_dock_autoeq),
    RESET(R.string.studio_dock_reset),
    SAVE(R.string.studio_dock_save),
    APPLY(R.string.studio_dock_apply),
}

private enum class BandEditField {
    GAIN,
    FREQ,
    Q,
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SoundStudioScreen(
    state: MoondropDeviceState,
    originalCurve: MeasuredCurve?,
    catalogEntries: List<TargetLibraryEntry>,
    catalogError: String?,
    loadingCatalog: Boolean,
    lastTargetId: String?,
    lastSavedPresetId: String?,
    savedPresets: List<SavedEqPreset>,
    onReloadCatalog: () -> Unit,
    onSelectTargetId: (String?) -> Unit,
    onSelectSavedPresetId: (String?) -> Unit,
    onLivePreviewProfile: (PeEqCodec.Profile) -> Unit,
    onApplyProfile: (PeEqCodec.Profile) -> Unit,
    onSaveCustomPreset: (String, PeEqCodec.Profile) -> Unit,
    onBack: () -> Unit,
) {
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val motion = MaterialTheme.motionScheme

    // Remember the last committed/saved EQ so leaving without clicking Apply reverts live preview cleanly
    val dspContract = remember(
        state.deviceName,
        state.isUsbDevice,
        state.usbCapabilities,
        state.usbLiveSampleRateHz,
        state.maxBandCount,
        state.btEqHasPreamp,
        state.eqProfile.bands.size,
    ) {
        DspHardwareContract.fromDeviceState(state)
    }
    var committedProfile by remember(state.macAddress) { mutableStateOf(state.eqProfile) }
    var workbench by remember(state.macAddress) { mutableStateOf(StudioWorkbenchState(draft = state.eqProfile)) }
    val draft = workbench.draft
    var hasUserEdited by remember(state.macAddress) { mutableStateOf(false) }
    var hasAuditionedPreview by remember(state.macAddress) { mutableStateOf(false) }
    var isExitingStudio by remember(state.macAddress) { mutableStateOf(false) }
    var readOnlyClonedEditable by remember(state.macAddress) { mutableStateOf(false) }
    var showPreampDialog by remember { mutableStateOf(false) }
    var selectedBand by remember(state.macAddress) { mutableIntStateOf(0) }
    var activeTargetId by remember(state.macAddress) { mutableStateOf(lastTargetId) }
    var loadedTargetId by remember(state.macAddress) {
        mutableStateOf(
            if (lastTargetId != null && TargetLibraryRepository.getCachedCurve(lastTargetId) != null) lastTargetId else null,
        )
    }
    var targetCurve by remember(state.macAddress) {
        mutableStateOf(lastTargetId?.let { TargetLibraryRepository.getCachedCurve(it) })
    }
    var loadingTarget by remember(state.macAddress) { mutableStateOf(false) }

    LaunchedEffect(state.macAddress, activeTargetId, catalogEntries) {
        val id = activeTargetId
        if (id == null) {
            targetCurve = null
            loadedTargetId = null
            return@LaunchedEffect
        }
        if (loadedTargetId == id && targetCurve != null) return@LaunchedEffect
        val cached = TargetLibraryRepository.getCachedCurve(id)
        if (cached != null) {
            targetCurve = cached
            loadedTargetId = id
            return@LaunchedEffect
        }
        loadingTarget = true
        val loaded = TargetLibraryRepository.loadCurveById(
            id = id,
            entries = catalogEntries,
            activeLocale = com.reiux.moonpair.prefs.LocaleHelper.resolveActiveLocale(context),
        )
        loadingTarget = false
        if (activeTargetId == id && loaded != null) {
            targetCurve = loaded
            loadedTargetId = id
        }
    }
    var expandedDockAction by remember { mutableStateOf(StudioDockAction.APPLY) }

    var showTargetSheet by remember { mutableStateOf(false) }
    var showImportExportSheet by remember { mutableStateOf(false) }
    var importStatusNote by remember(state.macAddress) { mutableStateOf<String?>(null) }
    var lastImportStatusNote by remember(state.macAddress) { mutableStateOf("") }
    importStatusNote?.let { lastImportStatusNote = it }
    var showHelpDialog by remember { mutableStateOf(false) }
    var showStudioToolsSheet by remember { mutableStateOf(false) }
    var showApplyDialog by remember { mutableStateOf(false) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var editingBandField by remember { mutableStateOf<Pair<Int, BandEditField>?>(null) }
    var landscapeLeftShowsBand by rememberSaveable { mutableStateOf(false) }
    var compactPortraitTab by rememberSaveable { mutableIntStateOf(0) } // 0 = Curve, 1 = Mixer, 2 = Band
    var presetNameInput by remember(state.macAddress) { mutableStateOf("") }
    val posture = LocalWindowPosture.current
    val isWideLayout = posture.isWideWidth
    val isTabletop = posture.isTabletopPosture
    val isTabletPortrait = isWideLayout && posture.screenHeightDp > posture.screenWidthDp && !posture.isBookPosture && !isTabletop
    val isShortLandscape = isWideLayout && posture.screenHeightDp < 500 && !isTabletop && !isTabletPortrait
    val isCompactPortrait = !isWideLayout && posture.screenHeightDp < 520 && !isTabletop
    val hardwareBandCount = draft.bands.size.coerceAtLeast(state.maxBandCount.coerceAtLeast(5))

    LaunchedEffect(state.macAddress, state.eqProfile) {
        if (
            !hasUserEdited &&
            !hasAuditionedPreview &&
            workbench.activeSlot == StudioCompareSlot.A &&
            workbench.snapshotB == null &&
            !workbench.canUndo &&
            state.eqProfile != committedProfile
        ) {
            committedProfile = state.eqProfile
            workbench = StudioWorkbenchState(draft = state.eqProfile)
            if (selectedBand >= state.eqProfile.bands.size) selectedBand = 0
        }
    }

    val latestMac by rememberUpdatedState(state.macAddress)
    val latestOnPreviewProfile by rememberUpdatedState(onLivePreviewProfile)
    val latestSynopsysNeedsRestore by rememberUpdatedState(
        dspContract.supportsTrueHardwareBypass &&
            state.isUsbDevice &&
            (state.usbHardwareEqBypassed || workbench.activeSlot == StudioCompareSlot.BYPASS),
    )
    DisposableEffect(state.macAddress) {
        val macAtEffectStart = state.macAddress
        onDispose {
            if ((hasUserEdited || hasAuditionedPreview) && latestMac == macAtEffectStart) {
                isExitingStudio = true
                hasUserEdited = false
                hasAuditionedPreview = false
                if (latestSynopsysNeedsRestore) {
                    UsbEchoAClient.setSynopsysEqEnabled(true)
                }
                latestOnPreviewProfile(committedProfile)
            }
        }
    }

    fun handleExit() {
        isExitingStudio = true
        if (hasUserEdited || hasAuditionedPreview) {
            // Discard unsaved live preview / Off bypass audition and restore the last committed EQ on hardware + store
            hasUserEdited = false
            hasAuditionedPreview = false
            if (latestSynopsysNeedsRestore) {
                UsbEchoAClient.setSynopsysEqEnabled(true)
            }
            onLivePreviewProfile(committedProfile)
        }
        onBack()
    }

    BackHandler(enabled = hasUserEdited || hasAuditionedPreview) {
        handleExit()
    }

    val (effectiveProfile, headroomReport) = remember(workbench, dspContract) {
        workbench.activeAuditionProfile(dspContract)
    }
    val residualRmseDb = remember(effectiveProfile, originalCurve, targetCurve, dspContract.sampleRateHz) {
        val tgt = targetCurve ?: return@remember null
        StudioDspEngine.computeResidualRmseDb(
            profile = effectiveProfile,
            originalAt = { f -> originalCurve?.splAt(f) ?: 0.0 },
            targetAt = { f -> tgt.splAt(f) },
            sampleRateHz = dspContract.sampleRateHz,
        )
    }

    // Real-time live EQ auditioning: debounced 160ms write directly to earbuds/DAC (or true Synopsys HW bypass)
    LaunchedEffect(effectiveProfile, workbench.activeSlot, dspContract.supportsTrueHardwareBypass) {
        if (isExitingStudio) return@LaunchedEffect
        if (dspContract.supportsTrueHardwareBypass && state.isUsbDevice) {
            if (workbench.activeSlot == StudioCompareSlot.BYPASS) {
                hasAuditionedPreview = true
                UsbEchoAClient.setSynopsysEqEnabled(false)
                return@LaunchedEffect
            } else if (state.usbHardwareEqBypassed) {
                hasAuditionedPreview = true
                UsbEchoAClient.setSynopsysEqEnabled(true)
            }
        }
        if (!hasUserEdited && !hasAuditionedPreview && workbench.activeSlot == StudioCompareSlot.A) return@LaunchedEffect
        hasAuditionedPreview = true
        delay(160)
        if (!isExitingStudio) {
            onLivePreviewProfile(effectiveProfile)
        }
    }

    // Spring-animated curve & faders
    val animatedBands = effectiveProfile.bands.mapIndexed { idx, band ->
        val animGain by animateFloatAsState(
            targetValue = band.gainDb,
            animationSpec = motion.defaultSpatialSpec(),
            label = "bandGain_$idx",
        )
        val animFreq by animateFloatAsState(
            targetValue = band.freq.toFloat(),
            animationSpec = motion.defaultSpatialSpec(),
            label = "bandFreq_$idx",
        )
        val animQ by animateFloatAsState(
            targetValue = band.q,
            animationSpec = motion.defaultSpatialSpec(),
            label = "bandQ_$idx",
        )
        band.copy(freq = animFreq.roundToInt().coerceIn(20, 20000), gainDb = animGain, q = animQ)
    }
    val animPreamp by animateFloatAsState(
        targetValue = effectiveProfile.preampDb,
        animationSpec = motion.defaultSpatialSpec(),
        label = "animPreamp",
    )
    val animatedProfile = PeEqCodec.Profile(animPreamp, animatedBands)
    val activeBand = draft.bands.getOrNull(selectedBand)

    fun updateBand(index: Int, next: PeEqCodec.Band, recordUndo: Boolean = true) {
        if (index in workbench.lockedBands) return
        val list = workbench.draft.bands.toMutableList()
        if (index in list.indices) {
            list[index] = next
            workbench = workbench.editDraft(workbench.draft.copy(bands = list), recordUndo = recordUndo)
            hasUserEdited = true
        }
    }

    StudioPreampHeadroomDialog(
        show = showPreampDialog,
        manualEnabled = workbench.manualPreampEnabled,
        manualPreampDb = if (workbench.manualPreampEnabled) workbench.manualPreampDb else headroomReport.recommendedPreampDb,
        headroomReport = headroomReport,
        onToggleManual = { enabled ->
            workbench = workbench.copy(
                manualPreampEnabled = enabled,
                manualPreampDb = if (enabled) headroomReport.appliedPreampDb else 0f,
            )
            hasUserEdited = true
        },
        onChangeManualDb = { db ->
            workbench = workbench.copy(manualPreampEnabled = true, manualPreampDb = db)
            hasUserEdited = true
        },
        onDismiss = { showPreampDialog = false },
    )

    StudioHelpDialog(
        show = showHelpDialog,
        onDismiss = { showHelpDialog = false },
    )

    ExpressiveConfirmApplyDialog(
        show = showApplyDialog,
        bandCount = effectiveProfile.bands.size,
        preampDb = effectiveProfile.preampDb,
        isUsbDevice = state.isUsbDevice,
        deviceName = state.deviceName,
        sampleRateLabel = state.usbCapabilities.sampleRateLabel,
        onDismiss = { showApplyDialog = false },
        onConfirm = {
            showApplyDialog = false
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            committedProfile = effectiveProfile
            hasUserEdited = false
            hasAuditionedPreview = false
            onSelectTargetId(activeTargetId)
            onApplyProfile(effectiveProfile)
        },
    )

    if (style == AppThemeStyle.HYPEROS) {
        DeskAwareWindowDialog(
            show = showSaveDialog,
            title = stringResource(R.string.studio_save_preset_title),
            onDismissRequest = { showSaveDialog = false },
        ) {
            Column(
                modifier = Modifier
                    .heightIn(max = posture.adaptiveDialogMaxHeight())
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                MiuixTextField(
                    value = presetNameInput,
                    onValueChange = { presetNameInput = it },
                    label = stringResource(R.string.studio_preset_name_label),
                    textStyle = MiuixTheme.textStyles.main.copy(color = tokens.fgPrimary),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    MiuixTextButton(
                        text = stringResource(R.string.action_cancel),
                        onClick = { showSaveDialog = false },
                        modifier = Modifier.weight(1f),
                        colors = MiuixButtonDefaults.textButtonColors(),
                    )
                    MiuixTextButton(
                        text = stringResource(R.string.action_save),
                        onClick = {
                            onSaveCustomPreset(presetNameInput, effectiveProfile)
                            presetNameInput = ""
                            showSaveDialog = false
                        },
                        modifier = Modifier.weight(1f),
                        colors = MiuixButtonDefaults.textButtonColorsPrimary(),
                    )
                }
            }
        }
    } else if (showSaveDialog) {
        if (style == AppThemeStyle.EXPRESSIVE) {
            AlertDialog(
                onDismissRequest = { showSaveDialog = false },
                properties = EdgeToEdgeDialogProperties,
                modifier = adaptiveEdgeToEdgeDialogModifier(maxWidth = 480.dp),
                shape = MaterialTheme.shapes.extraLarge,
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                tonalElevation = 0.dp,
                icon = if (posture.isTabletopPosture) null else {
                    {
                        StudioDialogIconBadge(
                            icon = Icons.Rounded.BookmarkAdd,
                            expressiveShape = MaterialShapes.Cookie9Sided.toShape(),
                            expressiveBg = MaterialTheme.colorScheme.primaryContainer,
                            expressiveFg = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                },
                title = {
                    Text(
                        text = stringResource(R.string.studio_save_preset_title),
                        style = MaterialTheme.typography.headlineSmallEmphasized,
                        color = tokens.fgPrimary,
                    )
                },
                text = {
                    ApplyDeskModeDialogGravity()
                    Column(
                        modifier = Modifier
                            .heightIn(max = adaptiveAlertDialogBodyMaxHeight(hasIcon = false))
                            .verticalScroll(rememberScrollState()),
                    ) {
                        OutlinedTextField(
                            value = presetNameInput,
                            onValueChange = { presetNameInput = it },
                            label = { Text(stringResource(R.string.studio_preset_name_label)) },
                            shape = MaterialTheme.shapes.extraSmall,
                            colors = studioTextFieldColors(),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                },
                dismissButton = {
                    FilledTonalButton(
                        onClick = { showSaveDialog = false },
                        shapes = ButtonDefaults.shapes(),
                    ) { Text(stringResource(R.string.action_cancel)) }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            onSaveCustomPreset(presetNameInput, effectiveProfile)
                            presetNameInput = ""
                            showSaveDialog = false
                        },
                        shapes = ButtonDefaults.shapes(),
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.action_save),
                            style = MaterialTheme.typography.labelLargeEmphasized,
                        )
                    }
                },
            )
        } else {
            StudioNativeDialog(
                onDismissRequest = { showSaveDialog = false },
                title = stringResource(R.string.studio_save_preset_title),
            ) {
                StudioNativeTextField(
                    value = presetNameInput,
                    onValueChange = { presetNameInput = it },
                    placeholder = stringResource(R.string.studio_preset_name_label),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ThemedSecondaryButton(
                        text = stringResource(R.string.action_cancel),
                        onClick = { showSaveDialog = false },
                        height = 48.dp,
                        modifier = Modifier.weight(1f),
                    )
                    ThemedPrimaryButton(
                        text = stringResource(R.string.action_save),
                        onClick = {
                            onSaveCustomPreset(presetNameInput, effectiveProfile)
                            presetNameInput = ""
                            showSaveDialog = false
                        },
                        height = 48.dp,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }

    if (showTargetSheet) {
        TargetResponseLibrarySheet(
            entries = catalogEntries,
            savedPresets = savedPresets,
            selectedTargetId = activeTargetId,
            selectedSavedPresetId = lastSavedPresetId,
            isLoading = loadingCatalog,
            errorMessage = catalogError,
            onRetry = onReloadCatalog,
            onSelectOnlineEntry = { entry ->
                showTargetSheet = false
                activeTargetId = entry.id
                scope.launch {
                    loadingTarget = true
                    val loaded = TargetLibraryRepository.loadCurve(entry)
                    loadingTarget = false
                    if (activeTargetId == entry.id && loaded != null) {
                        targetCurve = loaded
                        loadedTargetId = entry.id
                    }
                }
            },
            onSelectSavedPreset = { saved ->
                val adapted = SquiglinkEqParser.adaptProfileToBandCount(
                    PeEqCodec.Profile(saved.preampDb, saved.bands),
                    hardwareBandCount,
                    contract = dspContract,
                )
                workbench = workbench.editDraft(adapted).copy(
                    manualPreampEnabled = true,
                    manualPreampDb = adapted.preampDb,
                )
                if (selectedBand >= adapted.bands.size) selectedBand = 0
                activeTargetId = null
                loadedTargetId = null
                targetCurve = null
                importStatusNote = if (saved.bands.size != adapted.bands.size) {
                    context.getString(R.string.studio_status_adapted, saved.name, saved.bands.size, adapted.bands.size)
                } else {
                    context.getString(R.string.studio_status_loaded, saved.name)
                }
                hasUserEdited = true
                onSelectSavedPresetId(saved.id)
                showTargetSheet = false
            },
            onDismiss = { showTargetSheet = false },
        )
    }

    StudioToolsSheet(
        show = showStudioToolsSheet,
        workbench = workbench,
        contract = dspContract,
        headroomReport = headroomReport,
        onUndo = {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            workbench = workbench.undo()
            hasUserEdited = true
        },
        onRedo = {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            workbench = workbench.redo()
            hasUserEdited = true
        },
        onCopyOtherSlot = {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            workbench = workbench.copyActiveToOtherSlot()
        },
        onResetFlat = {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            val next = PeEqCodec.defaultPreviewProfile(draft.bands.size)
            workbench = workbench.editDraft(next).copy(
                manualPreampEnabled = true,
                manualPreampDb = 0f,
            )
            selectedBand = selectedBand.coerceIn(0, (next.bands.size - 1).coerceAtLeast(0))
            hasUserEdited = true
        },
        onOpenPreamp = { showPreampDialog = true },
        onOpenImportExport = { showImportExportSheet = true },
        onOpenHelp = { showHelpDialog = true },
        onDismiss = { showStudioToolsSheet = false },
    )

    if (showImportExportSheet) {
        SquiglinkImportExportSheet(
            deviceName = state.deviceName,
            hardwareBandCount = hardwareBandCount,
            peakingOnly = !dspContract.allowsShelves,
            currentProfile = effectiveProfile,
            onImported = { parsed ->
                val compiled = StudioDspEngine.compileProfileToContract(parsed.profile, dspContract)
                workbench = workbench.editDraft(compiled).copy(
                    manualPreampEnabled = true,
                    manualPreampDb = compiled.preampDb,
                )
                if (selectedBand >= compiled.bands.size) selectedBand = 0
                activeTargetId = null
                loadedTargetId = null
                targetCurve = null
                hasUserEdited = true
                importStatusNote = when {
                    parsed.rawBandCount > compiled.bands.size ->
                        context.getString(R.string.studio_status_imported_downsampled, parsed.rawBandCount, compiled.bands.size)
                    parsed.rawBandCount < compiled.bands.size ->
                        context.getString(R.string.studio_status_imported_partial, parsed.rawBandCount, compiled.bands.size)
                    else ->
                        context.getString(R.string.studio_status_imported_exact, parsed.rawBandCount)
                }
                if (!parsed.suggestedName.isNullOrBlank()) {
                    presetNameInput = parsed.suggestedName
                }
                showImportExportSheet = false
            },
            onDismiss = { showImportExportSheet = false },
        )
    }

    var lastEditingBandField by remember { mutableStateOf<Pair<Int, BandEditField>?>(null) }
    if (editingBandField != null) lastEditingBandField = editingBandField
    val activeBandField = editingBandField ?: lastEditingBandField
    if (activeBandField != null) {
        val (idx, field) = activeBandField
        val bandToEdit = draft.bands.getOrNull(idx)
        if (bandToEdit != null) {
            SingleFieldBandEditorDialog(
                show = editingBandField != null,
                bandNumber = idx + 1,
                band = bandToEdit,
                field = field,
                isLocked = idx in workbench.lockedBands,
                isMuted = idx in workbench.mutedBands,
                onToggleLock = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    workbench = workbench.toggleBandLock(idx)
                },
                onToggleMute = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    workbench = workbench.toggleBandMute(idx)
                    hasUserEdited = true
                },
                onDismiss = { editingBandField = null },
                onCommit = { updated ->
                    selectedBand = idx
                    updateBand(idx, updated)
                    editingBandField = null
                },
            )
        }
    }

    AppThemeBackdrop(
        modifier = Modifier.fillMaxSize(),
        showAura = false,
    ) {
        val useEdgeToEdgeDockedBar = style != AppThemeStyle.EXPRESSIVE && !isShortLandscape && !isWideLayout && !isTabletop
        val narrowOuterPad = if (posture.isCompactWidth) 8.dp else 16.dp
        val outerHorizPad = if (useEdgeToEdgeDockedBar) 0.dp else narrowOuterPad
        val contentHorizPad = if (useEdgeToEdgeDockedBar) Modifier.padding(horizontal = narrowOuterPad) else Modifier
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
                .statusBarsPadding()
                .then(if (useEdgeToEdgeDockedBar) Modifier else Modifier.navigationBarsPadding())
                .padding(horizontal = outerHorizPad),
            verticalArrangement = Arrangement.spacedBy(if (isCompactPortrait || isShortLandscape) 8.dp else 10.dp),
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(contentHorizPad)
                    .padding(top = if (isWideLayout) 4.dp else 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    val btnSize = if (style == AppThemeStyle.EXPRESSIVE) 48.dp else if (isWideLayout) 40.dp else 44.dp
                    StudioHeaderIconButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.action_back),
                        size = btnSize,
                        onClick = { handleExit() },
                    )
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.eq_sound_studio),
                                style = when (style) {
                                    AppThemeStyle.EXPRESSIVE -> MaterialTheme.typography.titleLargeEmphasized
                                    AppThemeStyle.MONOLITH -> MaterialTheme.typography.titleLarge.copy(
                                        fontFamily = DotoDisplayFamily,
                                        letterSpacing = 0.5.sp,
                                    )
                                    else -> MaterialTheme.typography.titleLarge
                                },
                                color = tokens.fgPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            if (state.isConnected) {
                                when (style) {
                                    AppThemeStyle.EXPRESSIVE -> {
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                        ) {
                                            Text(
                                                text = stringResource(R.string.studio_live_badge),
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                            )
                                        }
                                    }
                                    AppThemeStyle.HYPEROS -> {
                                        Surface(
                                            shape = miuixShape(8.dp),
                                            color = tokens.accentFill,
                                        ) {
                                            Text(
                                                text = stringResource(R.string.studio_live_badge),
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = tokens.accent,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                            )
                                        }
                                    }
                                    AppThemeStyle.STUDIO -> {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = tokens.accentFill,
                                            border = BorderStroke(0.5.dp, tokens.accent.copy(alpha = 0.45f)),
                                        ) {
                                            Text(
                                                text = stringResource(R.string.studio_live_badge),
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = tokens.monoFont,
                                                    fontWeight = FontWeight.Bold,
                                                ),
                                                color = tokens.accent,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                            )
                                        }
                                    }
                                    AppThemeStyle.MONOLITH -> {
                                        Surface(
                                            shape = RoundedCornerShape(4.dp),
                                            color = tokens.accent,
                                        ) {
                                            Text(
                                                text = stringResource(R.string.studio_live_badge),
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = JetBrainsMonoFamily,
                                                    fontWeight = FontWeight.Bold,
                                                ),
                                                color = Color.White,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        val subtitleText = targetCurve?.let { tgt ->
                            val base = stringResource(R.string.studio_target_subtitle, tgt.name)
                            if (dspContract.supportsPreamp) {
                                "$base · ${formatStudioDb(headroomReport.appliedPreampDb)}"
                            } else {
                                base
                            }
                        } ?: if (!dspContract.supportsPreamp) {
                            stringResource(R.string.studio_no_hw_preamp_subtitle, effectiveProfile.bands.size)
                        } else {
                            stringResource(R.string.studio_preamp_subtitle, formatStudioDb(headroomReport.appliedPreampDb), effectiveProfile.bands.size)
                        }
                        val subClipShape = RoundedCornerShape(6.dp)
                        val clipErrorColor = if (tokens.isDark) Color(0xFFFF6B70) else MaterialTheme.colorScheme.error
                        Text(
                            text = subtitleText,
                            style = if (style == AppThemeStyle.EXPRESSIVE || style == AppThemeStyle.HYPEROS) {
                                MaterialTheme.typography.labelMedium
                            } else {
                                MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.monoFont)
                            },
                            color = if (headroomReport.isClipping) clipErrorColor else tokens.fgSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = if (dspContract.supportsPreamp) {
                                Modifier
                                    .clip(subClipShape)
                                    .clickable { showPreampDialog = true }
                                    .padding(end = 4.dp, top = 1.dp, bottom = 1.dp)
                            } else {
                                Modifier
                            },
                        )
                    }
                }

                if (loadingTarget) {
                    ThemedSpinner(size = 26.dp)
                } else {
                    val btnSize = if (style == AppThemeStyle.EXPRESSIVE) 48.dp else if (isWideLayout) 40.dp else 44.dp
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (workbench.canUndo) {
                            StudioHeaderIconButton(
                                icon = Icons.AutoMirrored.Rounded.Undo,
                                contentDescription = stringResource(R.string.studio_undo),
                                size = btnSize,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    workbench = workbench.undo()
                                    hasUserEdited = true
                                },
                            )
                        }
                        StudioHeaderIconButton(
                            icon = Icons.Rounded.Tune,
                            contentDescription = stringResource(R.string.studio_tools_title),
                            size = btnSize,
                            onClick = { showStudioToolsSheet = true },
                        )
                    }
                }
            }

            val compactDeck = draft.bands.size > 6
            val cardShape = when (style) {
                AppThemeStyle.EXPRESSIVE -> MaterialTheme.shapes.extraLarge
                AppThemeStyle.HYPEROS -> miuixShape(tokens.cardRadius)
                AppThemeStyle.STUDIO, AppThemeStyle.MONOLITH -> RoundedCornerShape(tokens.cardRadius)
            }
            val cardBorder = if (tokens.cardBorderWidth > 0.dp) {
                BorderStroke(tokens.cardBorderWidth, tokens.border)
            } else {
                null
            }

            val frGraphFillHeight = isWideLayout || isTabletop || isCompactPortrait
            val frGraphCardPad = when {
                isCompactPortrait || isShortLandscape -> 10.dp
                isWideLayout -> 12.dp
                else -> 14.dp
            }
            val frGraphContent: @Composable () -> Unit = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (style == AppThemeStyle.HYPEROS) Modifier
                            else Modifier.padding(frGraphCardPad),
                        ),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .horizontalScroll(rememberScrollState()),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            when (style) {
                                AppThemeStyle.EXPRESSIVE -> {
                                    LegendChip(
                                        label = stringResource(R.string.studio_legend_active),
                                        container = MaterialTheme.colorScheme.primaryContainer,
                                        content = MaterialTheme.colorScheme.onPrimaryContainer,
                                    )
                                    if (originalCurve != null) {
                                        LegendChip(
                                            label = stringResource(R.string.studio_legend_original),
                                            container = MaterialTheme.colorScheme.secondaryContainer,
                                            content = MaterialTheme.colorScheme.onSecondaryContainer,
                                        )
                                    }
                                    if (targetCurve != null) {
                                        LegendChip(
                                            label = stringResource(R.string.studio_legend_target),
                                            container = MaterialTheme.colorScheme.tertiaryContainer,
                                            content = MaterialTheme.colorScheme.onTertiaryContainer,
                                        )
                                    }
                                }
                                AppThemeStyle.HYPEROS -> {
                                    val chipShape = miuixShape(8.dp)
                                    LegendChip(
                                        label = stringResource(R.string.studio_legend_active),
                                        container = tokens.accent,
                                        content = tokens.accentOn,
                                        customShape = chipShape,
                                    )
                                    if (originalCurve != null) {
                                        LegendChip(
                                            label = stringResource(R.string.studio_legend_original),
                                            container = tokens.track,
                                            content = tokens.fgSecondary,
                                            customShape = chipShape,
                                        )
                                    }
                                    if (targetCurve != null) {
                                        LegendChip(
                                            label = stringResource(R.string.studio_legend_target),
                                            container = tokens.accentFill,
                                            content = tokens.accent,
                                            customShape = chipShape,
                                        )
                                    }
                                }
                                AppThemeStyle.STUDIO -> {
                                    val studioChipShape = RoundedCornerShape(6.dp)
                                    LegendChip(
                                        label = stringResource(R.string.studio_legend_active),
                                        container = tokens.accentFill,
                                        content = if (tokens.isDark) tokens.accent else MaterialTheme.colorScheme.onPrimaryContainer,
                                        borderColor = tokens.border,
                                        mono = true,
                                        customShape = studioChipShape,
                                    )
                                    if (originalCurve != null) {
                                        LegendChip(
                                            label = stringResource(R.string.studio_legend_original),
                                            container = tokens.track,
                                            content = tokens.fgSecondary,
                                            borderColor = tokens.border,
                                            mono = true,
                                            customShape = studioChipShape,
                                        )
                                    }
                                    if (targetCurve != null) {
                                        LegendChip(
                                            label = stringResource(R.string.studio_legend_target),
                                            container = tokens.track,
                                            content = tokens.accentBright,
                                            borderColor = tokens.border,
                                            mono = true,
                                            customShape = studioChipShape,
                                        )
                                    }
                                }
                                AppThemeStyle.MONOLITH -> {
                                    LegendChip(
                                        label = stringResource(R.string.studio_legend_active_mono),
                                        container = tokens.accent,
                                        content = tokens.accentOn,
                                        sharp = true,
                                        mono = true,
                                    )
                                    if (originalCurve != null) {
                                        LegendChip(
                                            label = stringResource(R.string.studio_legend_original_mono),
                                            container = tokens.track,
                                            content = tokens.fgSecondary,
                                            borderColor = tokens.border,
                                            sharp = true,
                                            mono = true,
                                        )
                                    }
                                    if (targetCurve != null) {
                                        LegendChip(
                                            label = stringResource(R.string.studio_legend_target_mono),
                                            container = tokens.track,
                                            content = tokens.fgPrimary,
                                            borderColor = tokens.border,
                                            sharp = true,
                                            mono = true,
                                        )
                                    }
                                }
                            }
                            if (residualRmseDb != null) {
                                LegendChip(
                                    label = stringResource(R.string.studio_rmse_badge, residualRmseDb),
                                    container = if (style == AppThemeStyle.EXPRESSIVE) MaterialTheme.colorScheme.secondaryContainer else tokens.track,
                                    content = if (style == AppThemeStyle.EXPRESSIVE) MaterialTheme.colorScheme.onSecondaryContainer else tokens.accent,
                                    borderColor = if (style == AppThemeStyle.STUDIO || style == AppThemeStyle.MONOLITH) tokens.border else null,
                                    sharp = style == AppThemeStyle.MONOLITH,
                                    mono = true,
                                )
                            }
                        }
                        CompactGraphComparePill(
                            activeSlot = workbench.activeSlot,
                            onSelectSlot = { slot ->
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                workbench = workbench.switchSlot(slot)
                            },
                        )
                    }

                    val showReadOnlyOverlay = state.isConnected && !state.isUsbDevice && !state.eqHardwareEditable && !readOnlyClonedEditable
                    val graphModifier = when {
                        isTabletPortrait -> Modifier
                            .fillMaxWidth()
                            .height((posture.screenHeightDp * 0.22f).dp.coerceIn(190.dp, 280.dp))
                        frGraphFillHeight -> Modifier
                            .fillMaxWidth()
                            .weight(1f)
                        else -> Modifier
                            .fillMaxWidth()
                            .height(if (posture.screenHeightDp < 840) 152.dp else 170.dp)
                    }
                    Box(modifier = graphModifier) {
                        val isBypassAudition = workbench.activeSlot == StudioCompareSlot.BYPASS
                        AudiophileFrGraph(
                            profile = animatedProfile,
                            originalCurve = originalCurve,
                            targetCurve = targetCurve,
                            selectedBand = if (isBypassAudition) -1 else selectedBand,
                            sampleRateHz = dspContract.sampleRateHz,
                            onSelectBand = if (isBypassAudition) null else { idx -> selectedBand = idx },
                            onDragBand = if (isBypassAudition) null else { idx, newFreq, newGain ->
                                val cur = draft.bands.getOrNull(idx) ?: return@AudiophileFrGraph
                                selectedBand = idx
                                updateBand(idx, cur.copy(freq = newFreq, gainDb = newGain), recordUndo = false)
                            },
                            modifier = Modifier.fillMaxSize(),
                        )
                        if (showReadOnlyOverlay) {
                            val roShape = when (style) {
                                AppThemeStyle.EXPRESSIVE -> CircleShape
                                AppThemeStyle.HYPEROS -> miuixShape(10.dp)
                                AppThemeStyle.STUDIO -> RoundedCornerShape(8.dp)
                                AppThemeStyle.MONOLITH -> RoundedCornerShape(4.dp)
                            }
                            Surface(
                                onClick = {
                                    val refit = StudioDspEngine.compileProfileToContract(workbench.draft, dspContract)
                                    workbench = workbench.editDraft(refit)
                                    readOnlyClonedEditable = true
                                    hasUserEdited = true
                                },
                                shape = roShape,
                                color = if (style == AppThemeStyle.EXPRESSIVE) MaterialTheme.colorScheme.primaryContainer else tokens.accent,
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(6.dp)
                                    .clip(roShape),
                            ) {
                                Text(
                                    text = stringResource(R.string.studio_readonly_pill),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (style == AppThemeStyle.EXPRESSIVE) MaterialTheme.colorScheme.onPrimaryContainer else Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                )
                            }
                        }
                    }

                    val tickStyle = if (style == AppThemeStyle.EXPRESSIVE || style == AppThemeStyle.HYPEROS) {
                        MaterialTheme.typography.labelSmall
                    } else {
                        MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont)
                    }
                    val tickColor = if (style == AppThemeStyle.EXPRESSIVE) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        tokens.fgMuted
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 26.dp, end = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("20", style = tickStyle, color = tickColor)
                        Text("100", style = tickStyle, color = tickColor)
                        Text("1k", style = tickStyle, color = tickColor)
                        Text("10k", style = tickStyle, color = tickColor)
                        Text("20k", style = tickStyle, color = tickColor)
                    }
                }
            }

            val frGraphCard: @Composable (Modifier) -> Unit = { cardMod ->
                if (style == AppThemeStyle.HYPEROS) {
                    MiuixCard(
                        modifier = cardMod,
                        cornerRadius = tokens.cardRadius,
                        insideMargin = PaddingValues(frGraphCardPad),
                        colors = MiuixCardDefaults.defaultColors(color = tokens.card),
                    ) {
                        frGraphContent()
                    }
                } else {
                    Surface(
                        shape = cardShape,
                        color = if (style == AppThemeStyle.EXPRESSIVE) {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        } else {
                            tokens.card
                        },
                        border = cardBorder,
                        modifier = cardMod,
                    ) {
                        frGraphContent()
                    }
                }
            }

            val mixerDeckCard: @Composable (Modifier) -> Unit = { deckMod ->
                val deckScroll = rememberScrollState()
                val faderGap = if (compactDeck) 4.dp else 8.dp
                val deckRow: @Composable (Modifier) -> Unit = { rowMod ->
                    BoxWithConstraints(modifier = rowMod) {
                        val bandCount = draft.bands.size.coerceAtLeast(1)
                        val scrollableDeck = ((maxWidth - 4.dp * (bandCount - 1)) / bandCount) < 44.dp
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .then(if (scrollableDeck) Modifier.horizontalScroll(deckScroll) else Modifier),
                            horizontalArrangement = Arrangement.spacedBy(faderGap),
                        ) {
                            draft.bands.forEachIndexed { idx, band ->
                                val animGain = animatedBands.getOrNull(idx)?.gainDb ?: band.gainDb
                                val onSelectBand = {
                                    if (selectedBand != idx) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        selectedBand = idx
                                    }
                                }
                                val onBandGainChange: (Float) -> Unit = { newGain ->
                                    if (abs(newGain) < 0.01f && abs(band.gainDb) >= 0.25f) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    selectedBand = idx
                                    updateBand(idx, band.copy(gainDb = newGain))
                                }
                                val onEditBandNumeric = {
                                    selectedBand = idx
                                    editingBandField = idx to BandEditField.GAIN
                                }

                                if (scrollableDeck) {
                                    ExpressiveCapsuleFader(
                                        bandIndex = idx,
                                        band = band,
                                        animatedGainDb = animGain,
                                        isSelected = idx == selectedBand,
                                        compact = compactDeck,
                                        onSelect = onSelectBand,
                                        onGainChange = onBandGainChange,
                                        onEditNumeric = onEditBandNumeric,
                                        modifier = Modifier
                                            .width(if (style == AppThemeStyle.EXPRESSIVE) 48.dp else 44.dp)
                                            .fillMaxHeight(),
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight(),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        ExpressiveCapsuleFader(
                                            bandIndex = idx,
                                            band = band,
                                            animatedGainDb = animGain,
                                            isSelected = idx == selectedBand,
                                            compact = compactDeck,
                                            onSelect = onSelectBand,
                                            onGainChange = onBandGainChange,
                                            onEditNumeric = onEditBandNumeric,
                                            modifier = Modifier
                                                .fillMaxHeight()
                                                .widthIn(max = 68.dp)
                                                .fillMaxWidth(),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (style == AppThemeStyle.HYPEROS) {
                    MiuixCard(
                        modifier = deckMod,
                        cornerRadius = tokens.cardRadius,
                        insideMargin = PaddingValues(
                            horizontal = if (compactDeck) 6.dp else 10.dp,
                            vertical = if (isWideLayout) 6.dp else 10.dp,
                        ),
                        colors = MiuixCardDefaults.defaultColors(color = tokens.card),
                    ) {
                        deckRow(Modifier.fillMaxSize())
                    }
                } else {
                    Surface(
                        shape = cardShape,
                        color = if (style == AppThemeStyle.EXPRESSIVE) {
                            MaterialTheme.colorScheme.surfaceContainer
                        } else {
                            tokens.card
                        },
                        border = cardBorder,
                        modifier = deckMod,
                    ) {
                        deckRow(
                            Modifier
                                .fillMaxSize()
                                .padding(horizontal = if (compactDeck) 6.dp else 10.dp, vertical = if (isWideLayout) 6.dp else 10.dp),
                        )
                    }
                }
            }

            val bandSculptorCard: @Composable () -> Unit = {
                if (activeBand != null) {
                    ThemedCard(
                        containerColor = if (style == AppThemeStyle.EXPRESSIVE) {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        } else {
                            tokens.card
                        },
                        contentPadding = PaddingValues(
                            start = 14.dp,
                            end = 14.dp,
                            top = if (isWideLayout) 6.dp else 8.dp,
                            bottom = if (style == AppThemeStyle.EXPRESSIVE) {
                                if (isWideLayout) 2.dp else 4.dp
                            } else {
                                if (isWideLayout) 6.dp else 10.dp
                            },
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(if (isWideLayout) 2.dp else 4.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                // Band Number Badge
                                when (style) {
                                    AppThemeStyle.EXPRESSIVE -> {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(CircleShape)
                                                .clickable { editingBandField = selectedBand to BandEditField.GAIN },
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .clip(MaterialShapes.SoftBurst.toShape())
                                                    .background(MaterialTheme.colorScheme.tertiaryContainer),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Text(
                                                    text = "B${selectedBand + 1}",
                                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                                )
                                            }
                                        }
                                    }
                                    AppThemeStyle.HYPEROS -> {
                                        Box(
                                            modifier = Modifier
                                                .size(32.dp)
                                                .clip(miuixShape(10.dp))
                                                .background(tokens.accent)
                                                .clickable { editingBandField = selectedBand to BandEditField.GAIN },
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                text = "B${selectedBand + 1}",
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                color = Color.White,
                                            )
                                        }
                                    }
                                    AppThemeStyle.STUDIO -> {
                                        Box(
                                            modifier = Modifier
                                                .size(32.dp)
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(tokens.track)
                                                .border(0.5.dp, tokens.border, RoundedCornerShape(6.dp))
                                                .clickable { editingBandField = selectedBand to BandEditField.GAIN },
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                text = "B${selectedBand + 1}",
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontFamily = tokens.monoFont,
                                                    fontWeight = FontWeight.Bold,
                                                ),
                                                color = tokens.accent,
                                            )
                                        }
                                    }
                                    AppThemeStyle.MONOLITH -> {
                                        Box(
                                            modifier = Modifier
                                                .size(32.dp)
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(tokens.accent)
                                                .clickable { editingBandField = selectedBand to BandEditField.GAIN },
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                text = "B${selectedBand + 1}",
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontFamily = JetBrainsMonoFamily,
                                                    fontWeight = FontWeight.Bold,
                                                ),
                                                color = Color.White,
                                            )
                                        }
                                    }
                                }

                                val visibleFilters = PeEqCodec.FilterType.entries.filter { it in dspContract.supportedFilterTypes }
                                    .ifEmpty { listOf(PeEqCodec.FilterType.PEAKING) }
                                val supportsExtendedFilters = visibleFilters.size > 3
                                if (style == AppThemeStyle.EXPRESSIVE) {
                                    ButtonGroup(
                                        overflowIndicator = {},
                                        modifier = Modifier.weight(1f),
                                        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                                    ) {
                                        visibleFilters.forEachIndexed { idx, ft ->
                                            val isFilterChecked = activeBand.filterType == ft
                                            customItem(
                                                buttonGroupContent = {
                                                    val btnShapes = when (idx) {
                                                        0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                                                        visibleFilters.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                                                        else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                                                    }
                                                    val interactionSource = remember { MutableInteractionSource() }
                                                    ToggleButton(
                                                        checked = isFilterChecked,
                                                        onCheckedChange = {
                                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                            updateBand(selectedBand, activeBand.copy(filterType = ft))
                                                        },
                                                        shapes = btnShapes,
                                                        interactionSource = interactionSource,
                                                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp),
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .animateWidth(interactionSource)
                                                            .defaultMinSize(minHeight = 48.dp),
                                                    ) {
                                                        val ftFullLabel = when (ft) {
                                                            PeEqCodec.FilterType.PEAKING -> stringResource(R.string.studio_filter_peaking)
                                                            PeEqCodec.FilterType.LOW_SHELF -> stringResource(R.string.studio_filter_low_shelf)
                                                            PeEqCodec.FilterType.HIGH_SHELF -> stringResource(R.string.studio_filter_high_shelf)
                                                            PeEqCodec.FilterType.LOW_PASS -> stringResource(R.string.studio_filter_low_pass)
                                                            PeEqCodec.FilterType.HIGH_PASS -> stringResource(R.string.studio_filter_high_pass)
                                                        }
                                                        Text(
                                                            text = if (supportsExtendedFilters || posture.isCompactWidth) ft.shortLabel else ftFullLabel,
                                                            style = if (isFilterChecked) {
                                                                MaterialTheme.typography.labelLargeEmphasized
                                                            } else {
                                                                MaterialTheme.typography.labelMedium
                                                            },
                                                            maxLines = 1,
                                                            softWrap = false,
                                                            overflow = TextOverflow.Ellipsis,
                                                        )
                                                    }
                                                },
                                                menuContent = {},
                                            )
                                        }
                                    }
                                } else {
                                    val filterOptions = visibleFilters.map { ft ->
                                        if (supportsExtendedFilters || posture.isCompactWidth) {
                                            ft.shortLabel
                                        } else {
                                            when (ft) {
                                                PeEqCodec.FilterType.PEAKING -> stringResource(R.string.studio_filter_peaking)
                                                PeEqCodec.FilterType.LOW_SHELF -> stringResource(R.string.studio_filter_low_shelf)
                                                PeEqCodec.FilterType.HIGH_SHELF -> stringResource(R.string.studio_filter_high_shelf)
                                                PeEqCodec.FilterType.LOW_PASS -> stringResource(R.string.studio_filter_low_pass)
                                                PeEqCodec.FilterType.HIGH_PASS -> stringResource(R.string.studio_filter_high_pass)
                                            }
                                        }
                                    }
                                    ThemedSegmentedOptions(
                                        options = filterOptions,
                                        selectedIndex = visibleFilters.indexOf(activeBand.filterType).coerceAtLeast(0),
                                        onSelect = { idx ->
                                            val ft = visibleFilters.getOrNull(idx) ?: return@ThemedSegmentedOptions
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            updateBand(selectedBand, activeBand.copy(filterType = ft))
                                        },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }

                            val logMin = ln(20f)
                            val logMax = ln(20000f)
                            val freqPos = ((ln(activeBand.freq.coerceIn(20, 20000).toFloat()) - logMin) / (logMax - logMin))
                                .coerceIn(0f, 1f)

                            val valuePillShape = when (style) {
                                AppThemeStyle.EXPRESSIVE -> CircleShape
                                AppThemeStyle.HYPEROS -> miuixShape(8.dp)
                                AppThemeStyle.STUDIO -> RoundedCornerShape(6.dp)
                                AppThemeStyle.MONOLITH -> RoundedCornerShape(4.dp)
                            }
                            val valuePillBg = when (style) {
                                AppThemeStyle.EXPRESSIVE -> MaterialTheme.colorScheme.secondaryContainer
                                AppThemeStyle.HYPEROS -> tokens.accentFill
                                AppThemeStyle.STUDIO -> tokens.track
                                AppThemeStyle.MONOLITH -> tokens.track
                            }
                            val valuePillBorder = when (style) {
                                AppThemeStyle.EXPRESSIVE, AppThemeStyle.HYPEROS -> null
                                AppThemeStyle.STUDIO -> BorderStroke(0.5.dp, tokens.border)
                                AppThemeStyle.MONOLITH -> BorderStroke(1.dp, tokens.border)
                            }
                            val valuePillFg = when (style) {
                                AppThemeStyle.EXPRESSIVE -> MaterialTheme.colorScheme.onSecondaryContainer
                                AppThemeStyle.HYPEROS -> tokens.accent
                                AppThemeStyle.STUDIO -> tokens.accent
                                AppThemeStyle.MONOLITH -> tokens.fgPrimary
                            }
                            val valuePillStyle = if (style == AppThemeStyle.EXPRESSIVE || style == AppThemeStyle.HYPEROS) {
                                MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                            } else {
                                MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Bold,
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                Column(modifier = Modifier.weight(1.15f)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = stringResource(if (style == AppThemeStyle.MONOLITH) R.string.studio_freq_mono else R.string.studio_freq),
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontFamily = if (style == AppThemeStyle.MONOLITH) JetBrainsMonoFamily else MaterialTheme.typography.labelMedium.fontFamily,
                                            ),
                                            color = tokens.fgSecondary,
                                        )
                                        Surface(
                                            onClick = { editingBandField = selectedBand to BandEditField.FREQ },
                                            shape = valuePillShape,
                                            color = valuePillBg,
                                            border = valuePillBorder,
                                            modifier = Modifier.clip(valuePillShape),
                                        ) {
                                            Text(
                                                text = if (activeBand.freq >= 1000) "${"%.2f".format(activeBand.freq / 1000f)} kHz" else "${activeBand.freq} Hz",
                                                style = valuePillStyle,
                                                color = valuePillFg,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                            )
                                        }
                                    }
                                    ThemedSlider(
                                        value = freqPos,
                                        onValueChange = { pos ->
                                            val hz = exp(logMin + pos * (logMax - logMin)).roundToInt().coerceIn(20, 20000)
                                            updateBand(selectedBand, activeBand.copy(freq = hz))
                                        },
                                        valueLabel = { pos ->
                                            val hz = exp(logMin + pos * (logMax - logMin)).roundToInt().coerceIn(20, 20000)
                                            if (hz >= 1000) String.format(Locale.US, "%.2f kHz", hz / 1000f) else "$hz Hz"
                                        },
                                    )
                                }

                                Column(modifier = Modifier.weight(0.85f)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = "Q",
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontFamily = if (style == AppThemeStyle.MONOLITH) JetBrainsMonoFamily else MaterialTheme.typography.labelMedium.fontFamily,
                                            ),
                                            color = tokens.fgSecondary,
                                        )
                                        Surface(
                                            onClick = { editingBandField = selectedBand to BandEditField.Q },
                                            shape = valuePillShape,
                                            color = valuePillBg,
                                            border = valuePillBorder,
                                            modifier = Modifier.clip(valuePillShape),
                                        ) {
                                            Text(
                                                text = "%.2f".format(activeBand.q),
                                                style = valuePillStyle,
                                                color = valuePillFg,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                            )
                                        }
                                    }
                                    ThemedSlider(
                                        value = activeBand.q,
                                        onValueChange = { v ->
                                            val q = (v * 10f).roundToInt() / 10f
                                            updateBand(selectedBand, activeBand.copy(q = q))
                                        },
                                        valueRange = 0.2f..12.0f,
                                        valueLabel = { q -> String.format(Locale.US, "Q %.2f", q) },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            val floatingDockBar: @Composable () -> Unit = {
                val isCompactDock = posture.isCompactWidth
                if (style == AppThemeStyle.EXPRESSIVE) {
                    val applyLabel = stringResource(StudioDockAction.APPLY.labelRes)
                    val iconBtnMinSize = if (isCompactDock) 40.dp else 48.dp
                    val iconBtnGap = if (isCompactDock) 2.dp else 4.dp
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = if (isWideLayout || isCompactPortrait) 4.dp else 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        HorizontalFloatingToolbar(
                            expanded = true,
                            colors = FloatingToolbarDefaults.standardFloatingToolbarColors(),
                        ) {
                            FilledTonalIconButton(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    expandedDockAction = StudioDockAction.TARGET
                                    showTargetSheet = true
                                    if (catalogEntries.isEmpty() && !loadingCatalog) onReloadCatalog()
                                },
                                shapes = IconButtonDefaults.shapes(),
                                modifier = Modifier.defaultMinSize(minWidth = iconBtnMinSize, minHeight = iconBtnMinSize),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LibraryMusic,
                                    contentDescription = stringResource(StudioDockAction.TARGET.labelRes),
                                )
                            }
                            Spacer(Modifier.width(iconBtnGap))
                            FilledTonalIconButton(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    expandedDockAction = StudioDockAction.AUTO_EQ
                                    val tgt = targetCurve
                                    val lockedMap = workbench.lockedBands.mapNotNull { i ->
                                        draft.bands.getOrNull(i)?.let { i to it }
                                    }.toMap()
                                    val next = if (tgt != null) {
                                        PeEqCodec.autoEqMeasuredCurve(
                                            originalAt = { f -> originalCurve?.splAt(f) ?: 0.0 },
                                            targetAt = { f -> tgt.splAt(f) },
                                            bandCount = draft.bands.size,
                                            contract = dspContract.copy(bandCount = draft.bands.size),
                                            lockedBands = lockedMap,
                                        )
                                    } else {
                                        PeEqCodec.autoEqMeasuredCurve(
                                            originalAt = { 0.0 },
                                            targetAt = { f -> PeEqCodec.targetCurveDb(PeEqCodec.TargetCurve.VDSF, f) },
                                            bandCount = draft.bands.size,
                                            contract = dspContract.copy(bandCount = draft.bands.size),
                                            lockedBands = lockedMap,
                                        )
                                    }
                                    workbench = workbench.editDraft(next).copy(manualPreampEnabled = false)
                                    selectedBand = selectedBand.coerceIn(0, (next.bands.size - 1).coerceAtLeast(0))
                                    hasUserEdited = true
                                },
                                shapes = IconButtonDefaults.shapes(),
                                modifier = Modifier.defaultMinSize(minWidth = iconBtnMinSize, minHeight = iconBtnMinSize),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoFixHigh,
                                    contentDescription = stringResource(StudioDockAction.AUTO_EQ.labelRes),
                                )
                            }
                            Spacer(Modifier.width(iconBtnGap))
                            FilledTonalIconButton(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    expandedDockAction = StudioDockAction.SAVE
                                    showSaveDialog = true
                                },
                                shapes = IconButtonDefaults.shapes(),
                                modifier = Modifier.defaultMinSize(minWidth = iconBtnMinSize, minHeight = iconBtnMinSize),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.BookmarkAdd,
                                    contentDescription = stringResource(StudioDockAction.SAVE.labelRes),
                                )
                            }
                            Spacer(Modifier.width(if (isCompactDock) 4.dp else 6.dp))
                            Button(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    expandedDockAction = StudioDockAction.APPLY
                                    showApplyDialog = true
                                },
                                shapes = ButtonDefaults.shapes(),
                                contentPadding = PaddingValues(
                                    horizontal = if (isCompactDock) 10.dp else 16.dp,
                                    vertical = if (isCompactDock) 8.dp else 12.dp,
                                ),
                                modifier = Modifier.defaultMinSize(minHeight = iconBtnMinSize),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(if (isCompactDock) 16.dp else 18.dp),
                                )
                                Spacer(Modifier.width(if (isCompactDock) 4.dp else 6.dp))
                                Text(
                                    text = applyLabel,
                                    style = MaterialTheme.typography.labelLargeEmphasized,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                    }
                } else {
                    val onTargetClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        showTargetSheet = true
                        if (catalogEntries.isEmpty() && !loadingCatalog) onReloadCatalog()
                    }
                    val onAutoEqClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        val tgt = targetCurve
                        val lockedMap = workbench.lockedBands.mapNotNull { i ->
                            draft.bands.getOrNull(i)?.let { i to it }
                        }.toMap()
                        val next = if (tgt != null) {
                            PeEqCodec.autoEqMeasuredCurve(
                                originalAt = { f -> originalCurve?.splAt(f) ?: 0.0 },
                                targetAt = { f -> tgt.splAt(f) },
                                bandCount = draft.bands.size,
                                contract = dspContract.copy(bandCount = draft.bands.size),
                                lockedBands = lockedMap,
                            )
                        } else {
                            PeEqCodec.autoEqMeasuredCurve(
                                originalAt = { 0.0 },
                                targetAt = { f -> PeEqCodec.targetCurveDb(PeEqCodec.TargetCurve.VDSF, f) },
                                bandCount = draft.bands.size,
                                contract = dspContract.copy(bandCount = draft.bands.size),
                                lockedBands = lockedMap,
                            )
                        }
                        workbench = workbench.editDraft(next).copy(manualPreampEnabled = false)
                        selectedBand = selectedBand.coerceIn(0, (next.bands.size - 1).coerceAtLeast(0))
                        hasUserEdited = true
                    }
                    val onSaveClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        showSaveDialog = true
                    }
                    val onApplyClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        showApplyDialog = true
                    }

                    val dockRowHorizPad = if (isCompactDock) 6.dp else 10.dp
                    val dockRowGap = if (isCompactDock) 4.dp else 6.dp
                    val dockContainer: @Composable (@Composable () -> Unit) -> Unit = { inner ->
                        if (isWideLayout && !useEdgeToEdgeDockedBar) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 4.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(modifier = Modifier.widthIn(max = 860.dp)) {
                                    inner()
                                }
                            }
                        } else {
                            inner()
                        }
                    }

                    when (style) {
                        AppThemeStyle.HYPEROS -> {
                            val barMod = if (useEdgeToEdgeDockedBar) {
                                Modifier
                                    .fillMaxWidth()
                                    .background(tokens.card)
                            } else {
                                Modifier
                                    .fillMaxWidth()
                                    .clip(miuixShape(16.dp))
                                    .background(tokens.card)
                            }
                            dockContainer {
                                Column(modifier = barMod) {
                                    MiuixHorizontalDivider(
                                        thickness = 0.75.dp,
                                        color = tokens.divider,
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .then(if (useEdgeToEdgeDockedBar) Modifier.navigationBarsPadding() else Modifier)
                                            .padding(horizontal = dockRowHorizPad, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(dockRowGap),
                                    ) {
                                        StudioHyperOsBarAction(
                                            icon = Icons.Rounded.LibraryMusic,
                                            label = stringResource(StudioDockAction.TARGET.labelRes),
                                            onClick = onTargetClick,
                                            modifier = Modifier.weight(1f),
                                        )
                                        StudioHyperOsBarAction(
                                            icon = Icons.Rounded.AutoFixHigh,
                                            label = stringResource(StudioDockAction.AUTO_EQ.labelRes),
                                            onClick = onAutoEqClick,
                                            modifier = Modifier.weight(1f),
                                        )
                                        StudioHyperOsBarAction(
                                            icon = Icons.Rounded.BookmarkAdd,
                                            label = stringResource(StudioDockAction.SAVE.labelRes),
                                            onClick = onSaveClick,
                                            modifier = Modifier.weight(1f),
                                        )
                                        MiuixButton(
                                            onClick = onApplyClick,
                                            cornerRadius = 14.dp,
                                            minHeight = 46.dp,
                                            colors = MiuixButtonDefaults.buttonColorsPrimary(),
                                            insideMargin = PaddingValues(
                                                horizontal = if (isCompactDock) 10.dp else 14.dp,
                                                vertical = 8.dp,
                                            ),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = null,
                                                tint = tokens.accentOn,
                                                modifier = Modifier.size(if (isCompactDock) 16.dp else 18.dp),
                                            )
                                            Spacer(Modifier.width(if (isCompactDock) 3.dp else 5.dp))
                                            Text(
                                                text = stringResource(StudioDockAction.APPLY.labelRes),
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                                color = tokens.accentOn,
                                                maxLines = 1,
                                                softWrap = false,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        AppThemeStyle.STUDIO -> {
                            val barMod = if (useEdgeToEdgeDockedBar) {
                                Modifier
                                    .fillMaxWidth()
                                    .background(tokens.cardElevated)
                            } else {
                                Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(tokens.cardElevated)
                                    .border(0.5.dp, tokens.border, RoundedCornerShape(12.dp))
                            }
                            dockContainer {
                                Column(modifier = barMod) {
                                    if (useEdgeToEdgeDockedBar) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(0.5.dp)
                                                .background(tokens.border),
                                        )
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .then(if (useEdgeToEdgeDockedBar) Modifier.navigationBarsPadding() else Modifier)
                                            .padding(horizontal = dockRowHorizPad, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(dockRowGap),
                                    ) {
                                        StudioConsoleKeycap(
                                            icon = Icons.Rounded.LibraryMusic,
                                            label = stringResource(StudioDockAction.TARGET.labelRes),
                                            onClick = onTargetClick,
                                            modifier = Modifier.weight(1f),
                                        )
                                        StudioConsoleKeycap(
                                            icon = Icons.Rounded.AutoFixHigh,
                                            label = stringResource(StudioDockAction.AUTO_EQ.labelRes),
                                            onClick = onAutoEqClick,
                                            modifier = Modifier.weight(1f),
                                        )
                                        StudioConsoleKeycap(
                                            icon = Icons.Rounded.BookmarkAdd,
                                            label = stringResource(StudioDockAction.SAVE.labelRes),
                                            onClick = onSaveClick,
                                            modifier = Modifier.weight(1f),
                                        )
                                        val studioApplyShape = RoundedCornerShape(10.dp)
                                        Surface(
                                            onClick = onApplyClick,
                                            shape = studioApplyShape,
                                            color = Color.Transparent,
                                            border = BorderStroke(0.5.dp, tokens.accentBright.copy(alpha = 0.65f)),
                                            modifier = Modifier.height(48.dp).clip(studioApplyShape),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .background(Brush.linearGradient(listOf(tokens.eqCurveStart, tokens.eqCurveEnd)))
                                                    .padding(horizontal = if (isCompactDock) 10.dp else 14.dp),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Column(
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Check,
                                                        contentDescription = null,
                                                        tint = tokens.accentOn,
                                                        modifier = Modifier.size(17.dp),
                                                    )
                                                    Text(
                                                        text = stringResource(StudioDockAction.APPLY.labelRes),
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontFamily = tokens.monoFont,
                                                            fontWeight = FontWeight.Bold,
                                                            fontSize = 10.sp,
                                                        ),
                                                        color = tokens.accentOn,
                                                        maxLines = 1,
                                                        softWrap = false,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        AppThemeStyle.MONOLITH -> {
                            val barMod = if (useEdgeToEdgeDockedBar) {
                                Modifier
                                    .fillMaxWidth()
                                    .background(tokens.canvas)
                            } else {
                                Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(tokens.canvas)
                                    .border(1.dp, tokens.border, RoundedCornerShape(10.dp))
                            }
                            dockContainer {
                                Column(modifier = barMod) {
                                    if (useEdgeToEdgeDockedBar) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(1.dp)
                                                .background(tokens.border),
                                        )
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .then(if (useEdgeToEdgeDockedBar) Modifier.navigationBarsPadding() else Modifier)
                                            .padding(horizontal = dockRowHorizPad, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(dockRowGap),
                                    ) {
                                        StudioMonolithKey(
                                            icon = Icons.Rounded.LibraryMusic,
                                            label = stringResource(StudioDockAction.TARGET.labelRes),
                                            onClick = onTargetClick,
                                            modifier = Modifier.weight(1f),
                                        )
                                        StudioMonolithKey(
                                            icon = Icons.Rounded.AutoFixHigh,
                                            label = stringResource(StudioDockAction.AUTO_EQ.labelRes),
                                            onClick = onAutoEqClick,
                                            modifier = Modifier.weight(1f),
                                        )
                                        StudioMonolithKey(
                                            icon = Icons.Rounded.BookmarkAdd,
                                            label = stringResource(StudioDockAction.SAVE.labelRes),
                                            onClick = onSaveClick,
                                            modifier = Modifier.weight(1f),
                                        )
                                        val monoApplyShape = RoundedCornerShape(8.dp)
                                        Surface(
                                            onClick = onApplyClick,
                                            shape = monoApplyShape,
                                            color = tokens.accent,
                                            border = BorderStroke(1.dp, tokens.accent),
                                            modifier = Modifier.height(48.dp).clip(monoApplyShape),
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(horizontal = if (isCompactDock) 9.dp else 13.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.Center,
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                                Spacer(Modifier.height(2.dp))
                                                Text(
                                                    text = stringResource(StudioDockAction.APPLY.labelRes).uppercase(),
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontFamily = JetBrainsMonoFamily,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 9.5.sp,
                                                        letterSpacing = 0.5.sp,
                                                    ),
                                                    color = Color.White,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        AppThemeStyle.EXPRESSIVE -> Unit
                    }
                }
            }

            if (isTabletop) {
                // Desk Mode (Tabletop / Flip Flex):
                // Top angled screen = Live FR Monitor down to the physical hinge;
                // Bottom flat screen = Side-by-side Mixing Console on wide foldables, or stacked on narrow Flip phones.
                val (deskMeasureMod, deskTopHeight) = rememberDeskTopStageSpec(posture)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .then(deskMeasureMod),
                ) {
                    frGraphCard(
                        Modifier
                            .fillMaxWidth()
                            .height(deskTopHeight)
                            .then(contentHorizPad),
                    )
                    Spacer(Modifier.height(posture.tabletopVerticalGap(12.dp)))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (posture.isMediumWidth) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .then(contentHorizPad),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(0.56f)
                                        .fillMaxHeight(),
                                ) {
                                    mixerDeckCard(Modifier.fillMaxSize())
                                }
                                Column(
                                    modifier = Modifier
                                        .weight(0.44f)
                                        .fillMaxHeight()
                                        .hyperOsScrollPhysics(style == AppThemeStyle.HYPEROS)
                                        .verticalScroll(rememberScrollState()),
                                ) {
                                    bandSculptorCard()
                                }
                            }
                        } else {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .hyperOsScrollPhysics(style == AppThemeStyle.HYPEROS)
                                    .verticalScroll(rememberScrollState())
                                    .then(contentHorizPad),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                mixerDeckCard(
                                    Modifier
                                        .fillMaxWidth()
                                        .height((posture.screenHeightDp * 0.25f).dp.coerceIn(150.dp, 240.dp)),
                                )
                                bandSculptorCard()
                            }
                        }
                        floatingDockBar()
                    }
                }
            } else if (isShortLandscape) {
                // Phone Landscape: full-height vertical faders on the right, segmented toggle (Curve | Band B1) on the left,
                // and full-width bottom dock below so buttons never truncate inside a narrow left pane.
                val startWeight = posture.twoPaneStartWeight(0.48f)
                val endWeight = (1f - startWeight).coerceIn(0.35f, 0.65f)
                val paneGap = posture.twoPaneHorizontalGap(12.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(paneGap),
                ) {
                    Column(
                        modifier = Modifier
                            .weight(startWeight)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (style == AppThemeStyle.EXPRESSIVE) {
                            ButtonGroup(
                                overflowIndicator = {},
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                            ) {
                                customItem(
                                    buttonGroupContent = {
                                        val interactionSource = remember { MutableInteractionSource() }
                                        ToggleButton(
                                            checked = !landscapeLeftShowsBand,
                                            onCheckedChange = { landscapeLeftShowsBand = false },
                                            shapes = ButtonGroupDefaults.connectedLeadingButtonShapes(),
                                            interactionSource = interactionSource,
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .animateWidth(interactionSource)
                                                .heightIn(min = 44.dp),
                                        ) {
                                            Icon(Icons.Rounded.GraphicEq, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(5.dp))
                                            Text(
                                                text = stringResource(R.string.studio_tab_curve),
                                                style = if (!landscapeLeftShowsBand) {
                                                    MaterialTheme.typography.labelLargeEmphasized
                                                } else {
                                                    MaterialTheme.typography.labelLarge
                                                },
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    },
                                    menuContent = {},
                                )
                                customItem(
                                    buttonGroupContent = {
                                        val interactionSource = remember { MutableInteractionSource() }
                                        ToggleButton(
                                            checked = landscapeLeftShowsBand,
                                            onCheckedChange = { landscapeLeftShowsBand = true },
                                            shapes = ButtonGroupDefaults.connectedTrailingButtonShapes(),
                                            interactionSource = interactionSource,
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .animateWidth(interactionSource)
                                                .heightIn(min = 44.dp),
                                        ) {
                                            Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(5.dp))
                                            Text(
                                                text = stringResource(R.string.studio_tab_band, selectedBand + 1),
                                                style = if (landscapeLeftShowsBand) {
                                                    MaterialTheme.typography.labelLargeEmphasized
                                                } else {
                                                    MaterialTheme.typography.labelLarge
                                                },
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    },
                                    menuContent = {},
                                )
                            }
                        } else {
                            ThemedSegmentedOptions(
                                options = listOf(
                                    stringResource(R.string.studio_tab_curve),
                                    stringResource(R.string.studio_tab_band, selectedBand + 1),
                                ),
                                selectedIndex = if (landscapeLeftShowsBand) 1 else 0,
                                onSelect = { landscapeLeftShowsBand = it == 1 },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }

                        AnimatedContent(
                            targetState = landscapeLeftShowsBand,
                            transitionSpec = {
                                (scaleIn(initialScale = 0.96f, animationSpec = motion.defaultSpatialSpec()) +
                                    fadeIn(animationSpec = motion.fastEffectsSpec())) togetherWith
                                    fadeOut(animationSpec = motion.fastEffectsSpec())
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            label = "landscapeLeftPane",
                        ) { showBand ->
                            if (showBand) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .hyperOsScrollPhysics(style == AppThemeStyle.HYPEROS)
                                        .verticalScroll(rememberScrollState()),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    bandSculptorCard()
                                }
                            } else {
                                frGraphCard(Modifier.fillMaxSize())
                            }
                        }
                    }
                    mixerDeckCard(
                        Modifier
                            .weight(endWeight)
                            .fillMaxHeight(),
                    )
                }
                floatingDockBar()
            } else if (isTabletPortrait) {
                // Tablet Portrait (e.g. 800x1280dp): proportioned top FR Graph above faders + sculptor + dock, centered <= 860dp
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 860.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        frGraphCard(
                            Modifier
                                .fillMaxWidth()
                                .heightIn(min = 240.dp, max = 340.dp),
                        )
                        mixerDeckCard(
                            Modifier
                                .fillMaxWidth()
                                .weight(1f),
                        )
                        bandSculptorCard()
                        floatingDockBar()
                    }
                }
            } else if (isWideLayout) {
                // Book Posture / Tablet Landscape: hinge-aware 2-pane Row above full-width bottom dock
                val startWeight = posture.twoPaneStartWeight(0.47f)
                val endWeight = (1f - startWeight).coerceIn(0.35f, 0.65f)
                val paneGap = posture.twoPaneHorizontalGap(12.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(paneGap),
                ) {
                    frGraphCard(
                        Modifier
                            .weight(startWeight)
                            .fillMaxHeight(),
                    )
                    Column(
                        modifier = Modifier
                            .weight(endWeight)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        mixerDeckCard(Modifier.fillMaxWidth().weight(1f))
                        bandSculptorCard()
                    }
                }
                floatingDockBar()
            } else if (isCompactPortrait) {
                // Flip Cover (~340x340dp) & Half-screen Portrait Split: 3-tab compact switcher above pinned dock
                val compactTabLabels = listOf(
                    stringResource(R.string.studio_tab_curve),
                    stringResource(R.string.studio_tab_mixer),
                    stringResource(R.string.studio_tab_band, selectedBand + 1),
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(contentHorizPad),
                ) {
                    if (style == AppThemeStyle.EXPRESSIVE) {
                        ButtonGroup(
                            overflowIndicator = {},
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                        ) {
                            compactTabLabels.forEachIndexed { tabIdx, tabLabel ->
                                customItem(
                                    buttonGroupContent = {
                                        val isTabSelected = compactPortraitTab == tabIdx
                                        val interactionSource = remember { MutableInteractionSource() }
                                        val tabShapes = when (tabIdx) {
                                            0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                                            compactTabLabels.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                                            else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                                        }
                                        ToggleButton(
                                            checked = isTabSelected,
                                            onCheckedChange = { compactPortraitTab = tabIdx },
                                            shapes = tabShapes,
                                            interactionSource = interactionSource,
                                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .animateWidth(interactionSource)
                                                .heightIn(min = 38.dp),
                                        ) {
                                            Text(
                                                text = tabLabel,
                                                style = if (isTabSelected) {
                                                    MaterialTheme.typography.labelLargeEmphasized
                                                } else {
                                                    MaterialTheme.typography.labelMedium
                                                },
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    },
                                    menuContent = {},
                                )
                            }
                        }
                    } else {
                        ThemedSegmentedOptions(
                            options = compactTabLabels,
                            selectedIndex = compactPortraitTab.coerceIn(0, 2),
                            onSelect = { compactPortraitTab = it },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                AnimatedContent(
                    targetState = compactPortraitTab.coerceIn(0, 2),
                    transitionSpec = {
                        (scaleIn(initialScale = 0.96f, animationSpec = motion.defaultSpatialSpec()) +
                            fadeIn(animationSpec = motion.fastEffectsSpec())) togetherWith
                            fadeOut(animationSpec = motion.fastEffectsSpec())
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .then(contentHorizPad),
                    label = "compactPortraitTab",
                ) { activeTab ->
                    when (activeTab) {
                        0 -> frGraphCard(Modifier.fillMaxSize())
                        1 -> mixerDeckCard(Modifier.fillMaxSize())
                        else -> Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .hyperOsScrollPhysics(style == AppThemeStyle.HYPEROS)
                                .verticalScroll(rememberScrollState()),
                            contentAlignment = Alignment.Center,
                        ) {
                            bandSculptorCard()
                        }
                    }
                }
                floatingDockBar()
            } else {
                frGraphCard(Modifier.fillMaxWidth().then(contentHorizPad))
                mixerDeckCard(Modifier.fillMaxWidth().weight(1f).heightIn(min = 156.dp).then(contentHorizPad))
                Box(modifier = Modifier.fillMaxWidth().then(contentHorizPad)) {
                    bandSculptorCard()
                }
                floatingDockBar()
            }
        }

        // Floating auto-dismissing & swipe-up-to-dismiss status popup (never shifts the FR graph or fader deck)
        val reducedMotion = LocalReducedMotion.current
        val bannerDensity = LocalDensity.current
        val dismissThresholdPx = remember(bannerDensity) { with(bannerDensity) { 28.dp.toPx() } }
        val maxDownDragPx = remember(bannerDensity) { with(bannerDensity) { 12.dp.toPx() } }
        val bannerDragY = remember { Animatable(0f) }
        var bannerDragging by remember { mutableStateOf(false) }

        LaunchedEffect(importStatusNote) {
            bannerDragY.snapTo(0f)
            bannerDragging = false
        }
        LaunchedEffect(importStatusNote, bannerDragging) {
            if (importStatusNote != null && !bannerDragging) {
                kotlinx.coroutines.delay(2800L)
                importStatusNote = null
            }
        }

        val bannerEnter = when {
            reducedMotion -> fadeIn(tween(120))
            style == AppThemeStyle.EXPRESSIVE ->
                slideInVertically(motion.fastSpatialSpec()) { -it / 2 } +
                    scaleIn(motion.fastSpatialSpec(), initialScale = 0.92f) +
                    fadeIn(motion.fastEffectsSpec())
            style == AppThemeStyle.HYPEROS ->
                slideInVertically(spring(dampingRatio = 0.85f, stiffness = 520f)) { -it } +
                    fadeIn(tween(180))
            style == AppThemeStyle.STUDIO ->
                slideInVertically(tween(220, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f))) { -it / 3 } +
                    fadeIn(tween(180))
            else ->
                slideInVertically(tween(130, easing = CubicBezierEasing(0.2f, 0f, 0f, 1f))) { -it / 4 } +
                    fadeIn(tween(100))
        }
        val bannerExit = when {
            reducedMotion -> fadeOut(tween(100))
            style == AppThemeStyle.EXPRESSIVE ->
                slideOutVertically(motion.fastSpatialSpec()) { -it / 2 } +
                    scaleOut(motion.fastSpatialSpec(), targetScale = 0.94f) +
                    fadeOut(motion.fastEffectsSpec())
            style == AppThemeStyle.HYPEROS ->
                slideOutVertically(spring(dampingRatio = 0.9f, stiffness = 620f)) { -it } +
                    fadeOut(tween(140))
            style == AppThemeStyle.STUDIO ->
                slideOutVertically(tween(160, easing = CubicBezierEasing(0.4f, 0f, 1f, 1f))) { -it / 3 } +
                    fadeOut(tween(130))
            else -> fadeOut(tween(90))
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
                .statusBarsPadding()
                .padding(
                    start = outerHorizPad,
                    end = outerHorizPad,
                    top = if (isWideLayout) 56.dp else 66.dp,
                ),
            contentAlignment = Alignment.TopCenter,
        ) {
            AnimatedVisibility(
                visible = importStatusNote != null,
                enter = bannerEnter,
                exit = bannerExit,
                modifier = Modifier
                    .fillMaxWidth()
                    .then(contentHorizPad),
            ) {
                Surface(
                    shape = when (style) {
                        AppThemeStyle.EXPRESSIVE -> MaterialTheme.shapes.large
                        AppThemeStyle.HYPEROS -> miuixShape(16.dp)
                        AppThemeStyle.STUDIO, AppThemeStyle.MONOLITH -> RoundedCornerShape(tokens.innerRadius)
                    },
                    color = when (style) {
                        AppThemeStyle.EXPRESSIVE -> MaterialTheme.colorScheme.secondaryContainer
                        AppThemeStyle.HYPEROS -> tokens.cardElevated
                        AppThemeStyle.STUDIO, AppThemeStyle.MONOLITH -> tokens.cardElevated
                    },
                    border = when (style) {
                        AppThemeStyle.EXPRESSIVE -> null
                        AppThemeStyle.HYPEROS -> BorderStroke(0.5.dp, tokens.border)
                        AppThemeStyle.STUDIO -> BorderStroke(0.5.dp, tokens.accent.copy(alpha = 0.55f))
                        AppThemeStyle.MONOLITH -> BorderStroke(1.dp, tokens.accent.copy(alpha = 0.75f))
                    },
                    shadowElevation = when (style) {
                        AppThemeStyle.EXPRESSIVE -> 6.dp
                        AppThemeStyle.HYPEROS -> 8.dp
                        AppThemeStyle.STUDIO -> 6.dp
                        AppThemeStyle.MONOLITH -> 0.dp
                    },
                    tonalElevation = if (style == AppThemeStyle.EXPRESSIVE) 3.dp else 0.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            translationY = bannerDragY.value
                            alpha = if (bannerDragY.value < 0f) {
                                (1f + bannerDragY.value / (dismissThresholdPx * 3f)).coerceIn(0.35f, 1f)
                            } else {
                                1f
                            }
                        }
                        .pointerInput(importStatusNote) {
                            detectVerticalDragGestures(
                                onDragStart = { bannerDragging = true },
                                onDragCancel = {
                                    bannerDragging = false
                                    scope.launch {
                                        bannerDragY.animateTo(0f, spring(dampingRatio = 0.85f, stiffness = 600f))
                                    }
                                },
                                onDragEnd = {
                                    bannerDragging = false
                                    if (bannerDragY.value <= -dismissThresholdPx) {
                                        importStatusNote = null
                                    } else {
                                        scope.launch {
                                            bannerDragY.animateTo(0f, spring(dampingRatio = 0.85f, stiffness = 600f))
                                        }
                                    }
                                },
                                onVerticalDrag = { change, dragAmount ->
                                    change.consume()
                                    val cur = bannerDragY.value
                                    val next = if (cur + dragAmount > 0f) {
                                        (cur + dragAmount * 0.15f).coerceAtMost(maxDownDragPx)
                                    } else {
                                        cur + dragAmount
                                    }
                                    scope.launch { bannerDragY.snapTo(next) }
                                },
                            )
                        },
                ) {
                    Text(
                        text = lastImportStatusNote,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = if (style == AppThemeStyle.EXPRESSIVE || style == AppThemeStyle.HYPEROS) {
                                MaterialTheme.typography.labelMedium.fontFamily
                            } else {
                                tokens.monoFont
                            },
                        ),
                        color = when (style) {
                            AppThemeStyle.EXPRESSIVE -> MaterialTheme.colorScheme.onSecondaryContainer
                            AppThemeStyle.HYPEROS -> tokens.accent
                            AppThemeStyle.STUDIO, AppThemeStyle.MONOLITH -> tokens.fgPrimary
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun StudioHeaderIconButton(
    icon: ImageVector,
    contentDescription: String,
    size: Dp,
    onClick: () -> Unit,
) {
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens
    when (style) {
        AppThemeStyle.EXPRESSIVE -> {
            FilledTonalIconButton(
                onClick = onClick,
                shapes = IconButtonDefaults.shapes(),
                modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .size(size),
            ) {
                Icon(imageVector = icon, contentDescription = contentDescription)
            }
        }
        AppThemeStyle.HYPEROS -> {
            val btnShape = miuixShape(14.dp)
            Surface(
                onClick = onClick,
                shape = btnShape,
                color = tokens.card,
                modifier = Modifier.size(maxOf(size, 44.dp)).clip(btnShape),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = contentDescription,
                        tint = tokens.fgPrimary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
        AppThemeStyle.STUDIO -> {
            val btnShape = RoundedCornerShape(10.dp)
            Surface(
                onClick = onClick,
                shape = btnShape,
                color = tokens.cardElevated,
                border = BorderStroke(0.5.dp, tokens.border),
                modifier = Modifier.size(maxOf(size, 44.dp)).clip(btnShape),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = contentDescription,
                        tint = tokens.fgPrimary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
        AppThemeStyle.MONOLITH -> {
            val btnShape = RoundedCornerShape(tokens.innerRadius)
            Surface(
                onClick = onClick,
                shape = btnShape,
                color = tokens.card,
                border = BorderStroke(1.dp, tokens.border),
                modifier = Modifier.size(maxOf(size, 44.dp)).clip(btnShape),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = contentDescription,
                        tint = tokens.fgPrimary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun StudioDialogIconBadge(
    icon: ImageVector,
    expressiveShape: Shape,
    expressiveBg: Color,
    expressiveFg: Color,
    rotating: Boolean = false,
) {
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens

    when (style) {
        AppThemeStyle.EXPRESSIVE -> {
            val reducedMotion = LocalReducedMotion.current
            if (rotating && !reducedMotion) {
                val badgeSpin by rememberInfiniteTransition(label = "dialogBadgeSpin").animateFloat(
                    initialValue = 0f,
                    targetValue = 360f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 12000, easing = LinearEasing),
                        repeatMode = RepeatMode.Restart,
                    ),
                    label = "dialogBadgeSpinAngle",
                )
                Box(
                    modifier = Modifier.size(52.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    ExpressiveFilledShape(
                        shape = expressiveShape,
                        color = expressiveBg,
                        rotationDegrees = badgeSpin,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = expressiveFg,
                        modifier = Modifier.size(24.dp),
                    )
                }
            } else {
                Box(
                    modifier = Modifier.size(52.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    ExpressiveFilledShape(
                        shape = expressiveShape,
                        color = expressiveBg,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = expressiveFg,
                        modifier = Modifier.size(26.dp),
                    )
                }
            }
        }

        AppThemeStyle.HYPEROS -> {
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(miuixShape(16.dp))
                    .background(tokens.accentFill),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tokens.accent,
                    modifier = Modifier.size(24.dp),
                )
            }
        }

        AppThemeStyle.STUDIO -> {
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(tokens.accentFill)
                    .border(0.75.dp, tokens.accent.copy(alpha = 0.45f), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tokens.accent,
                    modifier = Modifier.size(24.dp),
                )
            }
        }

        AppThemeStyle.MONOLITH -> {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(tokens.innerRadius))
                    .background(tokens.accentFill)
                    .border(1.dp, tokens.accent, RoundedCornerShape(tokens.innerRadius)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tokens.accent,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
    }
}

@Composable
private fun studioTextFieldColors() = if (MoondropDesign.style == AppThemeStyle.EXPRESSIVE) {
    OutlinedTextFieldDefaults.colors()
} else {
    val tokens = MoondropDesign.tokens
    OutlinedTextFieldDefaults.colors(
        focusedContainerColor = tokens.track,
        unfocusedContainerColor = tokens.card,
        focusedBorderColor = tokens.accent,
        unfocusedBorderColor = tokens.border,
        focusedTextColor = tokens.fgPrimary,
        unfocusedTextColor = tokens.fgPrimary,
        focusedLabelColor = tokens.accent,
        unfocusedLabelColor = tokens.fgSecondary,
        cursorColor = tokens.accent,
    )
}

@Composable
private fun StudioHyperOsBarAction(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = MoondropDesign.tokens
    Box(
        modifier = modifier
            .height(46.dp)
            .clip(miuixShape(12.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tokens.fgPrimary,
                modifier = Modifier.size(19.dp),
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Medium,
                    fontSize = 10.sp,
                ),
                color = tokens.fgSecondary,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun StudioConsoleKeycap(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = MoondropDesign.tokens
    val keyShape = RoundedCornerShape(10.dp)
    Surface(
        onClick = onClick,
        shape = keyShape,
        color = tokens.track,
        border = BorderStroke(0.5.dp, tokens.border),
        modifier = modifier.height(48.dp).clip(keyShape),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tokens.fgPrimary,
                modifier = Modifier.size(17.dp),
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Medium,
                    fontSize = 10.sp,
                ),
                color = tokens.fgSecondary,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun StudioMonolithKey(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = MoondropDesign.tokens
    val keyShape = RoundedCornerShape(8.dp)
    Surface(
        onClick = onClick,
        shape = keyShape,
        color = tokens.card,
        border = BorderStroke(1.dp, tokens.border),
        modifier = modifier.height(48.dp).clip(keyShape),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tokens.fgPrimary,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp,
                    letterSpacing = 0.4.sp,
                ),
                color = tokens.fgPrimary,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun StudioNativeDialog(
    onDismissRequest: () -> Unit,
    title: String,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens
    val posture = LocalWindowPosture.current
    val isMonolith = style == AppThemeStyle.MONOLITH
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = EdgeToEdgeDialogProperties,
    ) {
        ApplyDeskModeDialogGravity()
        Surface(
            shape = RoundedCornerShape(tokens.cardRadius),
            color = tokens.cardElevated,
            border = BorderStroke(if (isMonolith) 1.dp else 0.75.dp, tokens.border),
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
            modifier = adaptiveEdgeToEdgeDialogModifier(maxWidth = 480.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    text = if (isMonolith) title.uppercase() else title,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = if (isMonolith) DotoDisplayFamily else tokens.displayFont,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = if (isMonolith) 0.5.sp else (-0.1).sp,
                    ),
                    color = tokens.fgPrimary,
                    textAlign = TextAlign.Start,
                    modifier = Modifier.fillMaxWidth(),
                )
                ThemedDivider()
                content()
            }
        }
    }
}

@Composable
private fun StudioNativeTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else 6,
    suffixText: String? = null,
    supportingHint: String? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
) {
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens
    val isMonolith = style == AppThemeStyle.MONOLITH
    val shape = RoundedCornerShape(if (isMonolith) 8.dp else 10.dp)
    val borderWidth = if (isMonolith) 1.dp else 0.75.dp
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Surface(
            shape = shape,
            color = tokens.track,
            border = BorderStroke(borderWidth, tokens.border),
            tonalElevation = 0.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = if (singleLine) Alignment.CenterVertically else Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = singleLine,
                    minLines = minLines,
                    maxLines = maxLines,
                    keyboardOptions = keyboardOptions,
                    cursorBrush = SolidColor(tokens.accent),
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = tokens.monoFont,
                        color = tokens.fgPrimary,
                    ),
                    modifier = Modifier.weight(1f),
                    decorationBox = { innerTextField ->
                        Box(modifier = Modifier.fillMaxWidth()) {
                            if (value.isEmpty()) {
                                Text(
                                    text = placeholder,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontFamily = tokens.monoFont,
                                    ),
                                    color = tokens.fgMuted,
                                )
                            }
                            innerTextField()
                        }
                    },
                )
                if (!suffixText.isNullOrBlank()) {
                    Text(
                        text = suffixText,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = tokens.fgSecondary,
                    )
                }
            }
        }
        if (!supportingHint.isNullOrBlank()) {
            Text(
                text = supportingHint,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = tokens.monoFont,
                ),
                color = tokens.fgSecondary,
            )
        }
    }
}

@Composable
private fun LegendChip(
    label: String,
    container: Color,
    content: Color,
    borderColor: Color? = null,
    sharp: Boolean = false,
    mono: Boolean = false,
    customShape: Shape? = null,
) {
    Surface(
        shape = customShape ?: if (sharp) RoundedCornerShape(4.dp) else CircleShape,
        color = container,
        border = borderColor?.let { BorderStroke(if (sharp) 1.dp else 0.5.dp, it) },
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.SemiBold,
                fontFamily = if (mono) JetBrainsMonoFamily else MaterialTheme.typography.labelSmall.fontFamily,
            ),
            color = content,
            modifier = Modifier.padding(horizontal = if (sharp) 8.dp else 10.dp, vertical = 3.dp),
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ExpressiveCapsuleFader(
    bandIndex: Int,
    band: PeEqCodec.Band,
    animatedGainDb: Float,
    isSelected: Boolean,
    compact: Boolean = false,
    onSelect: () -> Unit,
    onGainChange: (Float) -> Unit,
    onEditNumeric: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens
    val motion = MaterialTheme.motionScheme
    val capsuleBg by animateColorAsState(
        targetValue = when (style) {
            AppThemeStyle.EXPRESSIVE -> if (isSelected) MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.surfaceContainerHighest
            AppThemeStyle.HYPEROS -> if (isSelected) tokens.accentFill
            else tokens.track.copy(alpha = 0.65f)
            AppThemeStyle.STUDIO -> if (isSelected) tokens.track.copy(alpha = 0.65f)
            else tokens.track.copy(alpha = 0.28f)
            AppThemeStyle.MONOLITH -> if (isSelected) tokens.track.copy(alpha = 0.85f)
            else tokens.track.copy(alpha = 0.38f)
        },
        animationSpec = motion.fastEffectsSpec(),
        label = "capsuleBg_$bandIndex",
    )
    val fillBarColor by animateColorAsState(
        targetValue = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
        animationSpec = motion.fastEffectsSpec(),
        label = "fillBar_$bandIndex",
    )
    val thumbCorner by animateDpAsState(
        targetValue = if (isSelected) {
            if (compact) 10.dp else 11.dp
        } else {
            if (compact) 11.dp else 14.dp
        },
        animationSpec = motion.fastSpatialSpec(),
        label = "thumbCorner_$bandIndex",
    )
    val thumbHeight by animateDpAsState(
        targetValue = if (isSelected) 22.dp else 16.dp,
        animationSpec = motion.fastSpatialSpec(),
        label = "thumbH_$bandIndex",
    )
    val zeroLineColor = MaterialTheme.colorScheme.outlineVariant
    val thumbColor = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.surface

    var heightPx by remember { mutableIntStateOf(1) }
    val minGain = -12f
    val maxGain = 12f
    val norm = ((animatedGainDb - minGain) / (maxGain - minGain)).coerceIn(0f, 1f)
    val zeroNorm = ((0f - minGain) / (maxGain - minGain)).coerceIn(0f, 1f)

    fun yToGain(y: Float): Float {
        val h = heightPx.coerceAtLeast(1).toFloat()
        val frac = (1f - (y / h)).coerceIn(0f, 1f)
        val raw = minGain + frac * (maxGain - minGain)
        return ((raw * 2f).roundToInt() / 2f).coerceIn(minGain, maxGain)
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        val gainSign = if (band.gainDb > 0.05f) "+" else ""
        val gainPillShape = when (style) {
            AppThemeStyle.HYPEROS -> miuixShape(8.dp)
            AppThemeStyle.STUDIO -> RoundedCornerShape(4.dp)
            AppThemeStyle.MONOLITH -> RoundedCornerShape(4.dp)
            AppThemeStyle.EXPRESSIVE -> CircleShape
        }
        val gainPillBg = when (style) {
            AppThemeStyle.EXPRESSIVE -> if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
            AppThemeStyle.HYPEROS -> if (isSelected) tokens.accent else Color.Transparent
            AppThemeStyle.STUDIO -> if (isSelected) tokens.accentFill else tokens.track.copy(alpha = 0.45f)
            AppThemeStyle.MONOLITH -> if (isSelected) tokens.accent else Color.Transparent
        }
        val gainPillBorder = when (style) {
            AppThemeStyle.EXPRESSIVE, AppThemeStyle.HYPEROS -> null
            AppThemeStyle.STUDIO -> BorderStroke(0.5.dp, if (isSelected) tokens.accent.copy(alpha = 0.55f) else tokens.border)
            AppThemeStyle.MONOLITH -> BorderStroke(if (isSelected) 1.dp else 0.5.dp, if (isSelected) tokens.accent else tokens.border)
        }
        val gainPillFg = when (style) {
            AppThemeStyle.EXPRESSIVE -> if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
            AppThemeStyle.HYPEROS -> if (isSelected) Color.White else tokens.fgSecondary
            AppThemeStyle.STUDIO -> if (isSelected) tokens.accent else tokens.fgSecondary
            AppThemeStyle.MONOLITH -> if (isSelected) Color.White else tokens.fgSecondary
        }

        Box(
            modifier = Modifier
                .clip(gainPillShape)
                .background(gainPillBg)
                .then(if (gainPillBorder != null) Modifier.border(gainPillBorder, gainPillShape) else Modifier)
                .clickable(onClick = onEditNumeric)
                .padding(horizontal = 5.dp, vertical = 2.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "$gainSign${"%.1f".format(band.gainDb)}",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    fontFamily = when (style) {
                        AppThemeStyle.EXPRESSIVE, AppThemeStyle.HYPEROS -> MaterialTheme.typography.labelSmall.fontFamily
                        AppThemeStyle.STUDIO -> tokens.monoFont
                        AppThemeStyle.MONOLITH -> JetBrainsMonoFamily
                    },
                ),
                color = gainPillFg,
                maxLines = 1,
                softWrap = false,
            )
        }

        val faderContainerShape = when (style) {
            AppThemeStyle.EXPRESSIVE -> RoundedCornerShape(if (compact) 14.dp else 18.dp)
            AppThemeStyle.HYPEROS -> miuixShape(12.dp)
            AppThemeStyle.STUDIO -> RoundedCornerShape(6.dp)
            AppThemeStyle.MONOLITH -> RoundedCornerShape(2.dp)
        }
        val faderBorder = when (style) {
            AppThemeStyle.EXPRESSIVE -> Modifier
            AppThemeStyle.HYPEROS -> if (isSelected) {
                Modifier.border(1.dp, tokens.accent.copy(alpha = 0.45f), faderContainerShape)
            } else {
                Modifier
            }
            AppThemeStyle.STUDIO -> Modifier.border(
                width = 0.5.dp,
                color = if (isSelected) tokens.accent.copy(alpha = 0.55f) else tokens.border,
                shape = faderContainerShape,
            )
            AppThemeStyle.MONOLITH -> Modifier.border(
                width = 1.dp,
                color = if (isSelected) tokens.accent else tokens.border,
                shape = faderContainerShape,
            )
        }

        val latestOnSelect by rememberUpdatedState(onSelect)
        val latestOnGainChange by rememberUpdatedState(onGainChange)

        val bandCd = stringResource(R.string.studio_band_cd, bandIndex + 1, band.freq)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(faderContainerShape)
                .background(capsuleBg)
                .then(faderBorder)
                .semantics {
                    contentDescription = bandCd
                    stateDescription = formatStudioDb(band.gainDb)
                    progressBarRangeInfo = ProgressBarRangeInfo(band.gainDb, minGain..maxGain)
                    setProgress { targetGain ->
                        val stepped = ((targetGain * 2f).roundToInt() / 2f).coerceIn(minGain, maxGain)
                        latestOnSelect()
                        latestOnGainChange(stepped)
                        true
                    }
                }
                .onSizeChanged { heightPx = it.height }
                .pointerInput(band.freq, band.q, band.filterType) {
                    detectTapGestures { offset ->
                        latestOnSelect()
                        latestOnGainChange(yToGain(offset.y))
                    }
                }
                .pointerInput(band.freq, band.q, band.filterType) {
                    detectVerticalDragGestures(
                        onDragStart = { latestOnSelect() },
                        onVerticalDrag = { change, _ ->
                            change.consume()
                            latestOnGainChange(yToGain(change.position.y))
                        },
                    )
                },
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val padV = 14.dp.toPx()
                val usableH = (size.height - padV * 2f).coerceAtLeast(1f)
                val thumbY = padV + usableH * (1f - norm)
                val zeroY = padV + usableH * (1f - zeroNorm)

                when (style) {
                    AppThemeStyle.EXPRESSIVE -> {
                        val inset = if (compact) 3.dp.toPx() else 6.dp.toPx()
                        val innerCorner = if (compact) 11.dp.toPx() else 12.dp.toPx()
                        drawLine(
                            color = zeroLineColor,
                            start = Offset(inset, zeroY),
                            end = Offset(size.width - inset, zeroY),
                            strokeWidth = 1.5.dp.toPx(),
                            cap = StrokeCap.Round,
                        )

                        val topY = minOf(thumbY, zeroY)
                        val barH = abs(thumbY - zeroY).coerceAtLeast(4.dp.toPx())
                        drawRoundRect(
                            color = fillBarColor,
                            topLeft = Offset(inset, topY),
                            size = Size(size.width - inset * 2f, barH),
                            cornerRadius = CornerRadius(innerCorner, innerCorner),
                        )

                        val tH = thumbHeight.toPx()
                        val thumbInset = if (compact) 4.dp.toPx() else 7.dp.toPx()
                        val tW = (size.width - thumbInset * 2f).coerceAtLeast(2.dp.toPx())
                        val tR = thumbCorner.toPx()
                        drawRoundRect(
                            color = thumbColor,
                            topLeft = Offset(thumbInset, thumbY - tH / 2f),
                            size = Size(tW, tH),
                            cornerRadius = CornerRadius(tR, tR),
                        )
                    }

                    AppThemeStyle.HYPEROS -> {
                        val inset = if (compact) 3.dp.toPx() else 4.dp.toPx()
                        val innerW = (size.width - inset * 2f).coerceAtLeast(4.dp.toPx())
                        val fillCorner = 8.dp.toPx()
                        // Subtle 0 dB hairline reference across continuous squircle track
                        drawLine(
                            color = tokens.fgMuted.copy(alpha = 0.45f),
                            start = Offset(inset, zeroY),
                            end = Offset(size.width - inset, zeroY),
                            strokeWidth = 1.2.dp.toPx(),
                            cap = StrokeCap.Round,
                        )
                        // Smooth electric-blue continuous level fill from 0 dB hairline
                        val topY = minOf(thumbY, zeroY)
                        val barH = abs(thumbY - zeroY).coerceAtLeast(3.dp.toPx())
                        drawRoundRect(
                            color = if (isSelected) tokens.accent else tokens.accent.copy(alpha = 0.78f),
                            topLeft = Offset(inset, topY),
                            size = Size(innerW, barH),
                            cornerRadius = CornerRadius(fillCorner, fillCorner),
                        )
                        // Subtle horizontal grab notch (no M3 white floating circle/pill thumb)
                        val notchW = (innerW * 0.58f).coerceIn(10.dp.toPx(), 20.dp.toPx())
                        val notchH = if (isSelected) 3.dp.toPx() else 2.5.dp.toPx()
                        drawRoundRect(
                            color = Color.White.copy(alpha = if (isSelected) 0.94f else 0.78f),
                            topLeft = Offset((size.width - notchW) / 2f, thumbY - notchH / 2f),
                            size = Size(notchW, notchH),
                            cornerRadius = CornerRadius(notchH / 2f, notchH / 2f),
                        )
                    }

                    AppThemeStyle.STUDIO -> {
                        val cx = size.width / 2f
                        val railW = if (compact) 3.dp.toPx() else 4.dp.toPx()
                        // Recessed vertical rail
                        drawLine(
                            color = tokens.border.copy(alpha = if (tokens.isDark) 0.9f else 1f),
                            start = Offset(cx, padV),
                            end = Offset(cx, size.height - padV),
                            strokeWidth = railW,
                            cap = StrokeCap.Butt,
                        )
                        // +6 / 0 / -6 dB calibration ticks
                        val tickHalf = if (compact) 6.dp.toPx() else 9.dp.toPx()
                        listOf(6f, 0f, -6f).forEach { refDb ->
                            val refNorm = ((refDb - minGain) / (maxGain - minGain)).coerceIn(0f, 1f)
                            val refY = padV + usableH * (1f - refNorm)
                            val isZero = refDb == 0f
                            val half = if (isZero) tickHalf * 1.15f else tickHalf * 0.75f
                            drawLine(
                                color = if (isZero) tokens.fgMuted.copy(alpha = 0.68f) else tokens.border,
                                start = Offset(cx - half, refY),
                                end = Offset(cx + half, refY),
                                strokeWidth = if (isZero) 1.1.dp.toPx() else 0.8.dp.toPx(),
                            )
                        }
                        // Illuminated gradient accent bar from zeroY to thumbY
                        val barGradient = Brush.verticalGradient(
                            colors = listOf(tokens.eqCurveStart, tokens.eqCurveEnd),
                            startY = padV,
                            endY = size.height - padV,
                        )
                        if (isSelected) {
                            drawLine(
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        tokens.eqCurveStart.copy(alpha = 0.28f),
                                        tokens.eqCurveEnd.copy(alpha = 0.22f),
                                    ),
                                    startY = padV,
                                    endY = size.height - padV,
                                ),
                                start = Offset(cx, zeroY),
                                end = Offset(cx, thumbY),
                                strokeWidth = railW * 2.4f,
                                cap = StrokeCap.Butt,
                            )
                        }
                        drawLine(
                            brush = barGradient,
                            start = Offset(cx, zeroY),
                            end = Offset(cx, thumbY),
                            strokeWidth = if (isSelected) railW * 1.15f else railW * 0.95f,
                            cap = StrokeCap.Butt,
                        )
                        // Brushed metallic horizontal rectangular fader cap with center hairline groove
                        val capW = (size.width - if (compact) 6.dp.toPx() else 10.dp.toPx())
                            .coerceIn(14.dp.toPx(), 28.dp.toPx())
                        val capH = if (isSelected) 13.dp.toPx() else 11.dp.toPx()
                        val capTopLeft = Offset(cx - capW / 2f, thumbY - capH / 2f)
                        val metallicBrush = Brush.verticalGradient(
                            colors = if (tokens.isDark) {
                                listOf(Color(0xFF4D5260), Color(0xFF282B34), Color(0xFF3A3F4B))
                            } else {
                                listOf(Color(0xFFF3F5F9), Color(0xFFD2D7E2), Color(0xFFE7EBF3))
                            },
                            startY = capTopLeft.y,
                            endY = capTopLeft.y + capH,
                        )
                        drawRoundRect(
                            brush = metallicBrush,
                            topLeft = capTopLeft,
                            size = Size(capW, capH),
                            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
                        )
                        drawRoundRect(
                            color = if (isSelected) tokens.accent else tokens.border,
                            topLeft = capTopLeft,
                            size = Size(capW, capH),
                            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
                            style = Stroke(width = if (isSelected) 1.1.dp.toPx() else 0.75.dp.toPx()),
                        )
                        drawLine(
                            color = if (isSelected) tokens.accent else tokens.fgSecondary,
                            start = Offset(cx - capW * 0.36f, thumbY),
                            end = Offset(cx + capW * 0.36f, thumbY),
                            strokeWidth = 1.2.dp.toPx(),
                        )
                    }

                    AppThemeStyle.MONOLITH -> {
                        val cx = size.width / 2f
                        val railW = 1.5.dp.toPx()
                        // Stark thin center rail
                        drawLine(
                            color = tokens.border,
                            start = Offset(cx, padV),
                            end = Offset(cx, size.height - padV),
                            strokeWidth = railW,
                            cap = StrokeCap.Butt,
                        )
                        // Dot-matrix graduation dots along the rail
                        val dotStep = 10.dp.toPx()
                        var dy = padV
                        while (dy <= size.height - padV) {
                            drawCircle(
                                color = tokens.fgMuted.copy(alpha = 0.45f),
                                radius = 0.9.dp.toPx(),
                                center = Offset(cx, dy),
                            )
                            dy += dotStep
                        }
                        // Crisp +6, 0, -6 dB hairline ticks
                        val tickHalf = if (compact) 5.dp.toPx() else 7.dp.toPx()
                        listOf(0f, 6f, -6f).forEach { refDb ->
                            val refNorm = ((refDb - minGain) / (maxGain - minGain)).coerceIn(0f, 1f)
                            val refY = padV + usableH * (1f - refNorm)
                            val isZero = refDb == 0f
                            drawLine(
                                color = if (isZero) tokens.fgSecondary else tokens.border,
                                start = Offset(cx - if (isZero) tickHalf * 1.25f else tickHalf * 0.75f, refY),
                                end = Offset(cx + if (isZero) tickHalf * 1.25f else tickHalf * 0.75f, refY),
                                strokeWidth = if (isZero) 1.3.dp.toPx() else 0.8.dp.toPx(),
                            )
                        }
                        // Crisp #D71921 crimson level bar
                        drawLine(
                            color = if (isSelected) tokens.accent else tokens.accent.copy(alpha = 0.76f),
                            start = Offset(cx, zeroY),
                            end = Offset(cx, thumbY),
                            strokeWidth = if (isSelected) 4.dp.toPx() else 3.dp.toPx(),
                            cap = StrokeCap.Butt,
                        )
                        // Crisp rectangular fader bar
                        val capW = (size.width - if (compact) 6.dp.toPx() else 12.dp.toPx())
                            .coerceIn(12.dp.toPx(), 24.dp.toPx())
                        val capH = if (isSelected) 11.dp.toPx() else 9.dp.toPx()
                        val capTopLeft = Offset(cx - capW / 2f, thumbY - capH / 2f)
                        drawRoundRect(
                            color = tokens.fgPrimary,
                            topLeft = capTopLeft,
                            size = Size(capW, capH),
                            cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx()),
                        )
                        if (isSelected) {
                            drawRoundRect(
                                color = tokens.accent,
                                topLeft = capTopLeft,
                                size = Size(capW, capH),
                                cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx()),
                                style = Stroke(width = 1.2.dp.toPx()),
                            )
                        }
                        // Center hairline notch on rectangular fader bar
                        drawLine(
                            color = tokens.canvas,
                            start = Offset(cx - capW * 0.30f, thumbY),
                            end = Offset(cx + capW * 0.30f, thumbY),
                            strokeWidth = 1.1.dp.toPx(),
                        )
                    }
                }
            }
        }

        val freqShort = when {
            compact && band.freq >= 10000 -> "${band.freq / 1000}k"
            band.freq >= 1000 -> "${"%.1f".format(band.freq / 1000f).removeSuffix(".0")}k"
            else -> "${band.freq}"
        }
        Text(
            text = freqShort,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                fontFamily = when (style) {
                    AppThemeStyle.EXPRESSIVE, AppThemeStyle.HYPEROS -> MaterialTheme.typography.labelSmall.fontFamily
                    AppThemeStyle.STUDIO -> tokens.monoFont
                    AppThemeStyle.MONOLITH -> JetBrainsMonoFamily
                },
            ),
            color = if (style == AppThemeStyle.EXPRESSIVE) {
                if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
            } else {
                if (isSelected) tokens.fgPrimary else tokens.fgMuted
            },
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(vertical = 2.dp),
        )
    }
}

/**
 * Audiophile-grade logarithmic frequency response graph with full decade/sub-decade
 * vertical gridlines (20–90, 100–900, 1k–9k, 10k–20k), horizontal dB gridlines,
 * Y-axis scale, active band crosshair, and spring-interpolated 160-point smooth curves.
 */
@Composable
internal fun AudiophileFrGraph(
    profile: PeEqCodec.Profile,
    originalCurve: MeasuredCurve?,
    targetCurve: MeasuredCurve?,
    selectedBand: Int,
    sampleRateHz: Double = 48000.0,
    onSelectBand: ((Int) -> Unit)? = null,
    onDragBand: ((Int, Int, Float) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens

    val customColor = when (style) {
        AppThemeStyle.EXPRESSIVE -> MaterialTheme.colorScheme.primary
        AppThemeStyle.HYPEROS -> tokens.accent
        AppThemeStyle.STUDIO -> tokens.eqCurveStart
        AppThemeStyle.MONOLITH -> tokens.accent // Crisp #D71921 crimson
    }
    val originalColor = when (style) {
        AppThemeStyle.EXPRESSIVE -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.75f)
        AppThemeStyle.HYPEROS -> tokens.fgSecondary.copy(alpha = 0.55f)
        AppThemeStyle.STUDIO -> tokens.fgSecondary.copy(alpha = 0.62f)
        AppThemeStyle.MONOLITH -> tokens.fgMuted.copy(alpha = 0.85f)
    }
    val targetColor = when (style) {
        AppThemeStyle.EXPRESSIVE -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.88f)
        AppThemeStyle.HYPEROS -> tokens.accentBright.copy(alpha = 0.85f)
        AppThemeStyle.STUDIO -> tokens.accentBright.copy(alpha = 0.82f)
        AppThemeStyle.MONOLITH -> tokens.fgPrimary.copy(alpha = 0.82f)
    }
    val fillTop = MaterialTheme.colorScheme.primary.copy(alpha = 0.20f)
    val fillBottom = MaterialTheme.colorScheme.primary.copy(alpha = 0.0f)
    val majorGridColor = when (style) {
        AppThemeStyle.EXPRESSIVE -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
        AppThemeStyle.HYPEROS -> tokens.divider.copy(alpha = 0.85f)
        AppThemeStyle.STUDIO -> tokens.border.copy(alpha = if (tokens.isDark) 0.9f else 1f)
        AppThemeStyle.MONOLITH -> tokens.border
    }
    val minorGridColor = when (style) {
        AppThemeStyle.EXPRESSIVE -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f)
        AppThemeStyle.HYPEROS -> tokens.divider.copy(alpha = 0.42f)
        AppThemeStyle.STUDIO -> tokens.border.copy(alpha = 0.40f)
        AppThemeStyle.MONOLITH -> tokens.border.copy(alpha = 0.45f)
    }
    val zeroColor = when (style) {
        AppThemeStyle.EXPRESSIVE -> MaterialTheme.colorScheme.outline.copy(alpha = 0.85f)
        AppThemeStyle.HYPEROS -> tokens.fgMuted.copy(alpha = 0.75f)
        AppThemeStyle.STUDIO -> tokens.fgMuted.copy(alpha = 0.68f)
        AppThemeStyle.MONOLITH -> tokens.fgSecondary.copy(alpha = 0.85f)
    }
    val activeNodeColor = when (style) {
        AppThemeStyle.EXPRESSIVE -> MaterialTheme.colorScheme.tertiary
        AppThemeStyle.HYPEROS -> tokens.accent
        AppThemeStyle.STUDIO -> tokens.accentBright
        AppThemeStyle.MONOLITH -> tokens.accent
    }
    val borderColor = when (style) {
        AppThemeStyle.EXPRESSIVE -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
        AppThemeStyle.HYPEROS -> tokens.border
        AppThemeStyle.STUDIO -> tokens.border
        AppThemeStyle.MONOLITH -> tokens.border
    }

    val plotSurfaceColor = when (style) {
        AppThemeStyle.EXPRESSIVE -> MaterialTheme.colorScheme.surfaceContainerLow
        AppThemeStyle.HYPEROS -> tokens.track.copy(alpha = if (tokens.isDark) 0.55f else 0.65f)
        AppThemeStyle.STUDIO -> tokens.track.copy(alpha = if (tokens.isDark) 0.62f else 0.72f)
        AppThemeStyle.MONOLITH -> tokens.track
    }
    val plotSurfaceShape = when (style) {
        AppThemeStyle.EXPRESSIVE -> MaterialTheme.shapes.medium
        AppThemeStyle.HYPEROS -> miuixShape(14.dp)
        AppThemeStyle.STUDIO, AppThemeStyle.MONOLITH -> RoundedCornerShape(tokens.innerRadius)
    }
    val plotSurfaceBorder = when (style) {
        AppThemeStyle.EXPRESSIVE, AppThemeStyle.HYPEROS -> null
        AppThemeStyle.STUDIO -> BorderStroke(0.5.dp, tokens.border)
        AppThemeStyle.MONOLITH -> BorderStroke(1.dp, tokens.border)
    }

    val yAxisStyle = when (style) {
        AppThemeStyle.EXPRESSIVE, AppThemeStyle.HYPEROS -> MaterialTheme.typography.labelSmall
        AppThemeStyle.STUDIO -> MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont)
        AppThemeStyle.MONOLITH -> MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily)
    }
    val yAxisColor = when (style) {
        AppThemeStyle.EXPRESSIVE -> MaterialTheme.colorScheme.onSurfaceVariant
        AppThemeStyle.HYPEROS -> tokens.fgMuted
        AppThemeStyle.STUDIO -> tokens.fgMuted
        AppThemeStyle.MONOLITH -> tokens.fgSecondary
    }

    val hasMeasured = originalCurve != null || targetCurve != null
    val yAxisLabels = if (hasMeasured) {
        listOf("+18", "+9", "0", "-9", "-18", "-27")
    } else {
        listOf("+12", "+6", "0", "-6", "-12")
    }

    Row(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .width(26.dp)
                .padding(vertical = 4.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.End,
        ) {
            yAxisLabels.forEach { label ->
                Text(
                    text = label,
                    style = yAxisStyle,
                    color = yAxisColor,
                )
            }
        }

        Spacer(Modifier.width(4.dp))

        Surface(
            shape = plotSurfaceShape,
            color = plotSurfaceColor,
            border = plotSurfaceBorder,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
        ) {
            var canvasWidthPx by remember { mutableIntStateOf(1) }
            var canvasHeightPx by remember { mutableIntStateOf(1) }
            var draggingBandIdx by remember { mutableIntStateOf(-1) }
            val haptics = LocalHapticFeedback.current
            val latestProfile by rememberUpdatedState(profile)
            val latestOriginal by rememberUpdatedState(originalCurve)
            val latestOnSelectBand by rememberUpdatedState(onSelectBand)
            val latestOnDragBand by rememberUpdatedState(onDragBand)
            val isDraggingActive = draggingBandIdx == selectedBand && selectedBand >= 0
            val activeHaloRadius by animateDpAsState(
                targetValue = if (isDraggingActive) 19.dp else 14.dp,
                label = "frHaloRadius",
            )
            val activeMonolithReticleHalf by animateDpAsState(
                targetValue = if (isDraggingActive) 14.dp else 10.5.dp,
                label = "frMonolithReticle",
            )

            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(vertical = 6.dp, horizontal = 4.dp)
                    .onSizeChanged {
                        canvasWidthPx = it.width.coerceAtLeast(1)
                        canvasHeightPx = it.height.coerceAtLeast(1)
                    }
                    .then(
                        if (onSelectBand != null || onDragBand != null) {
                            Modifier.pointerInput(hasMeasured, sampleRateHz) {
                                val minDbLocal = if (hasMeasured) -27.0 else -12.0
                                val maxDbLocal = if (hasMeasured) 18.0 else 12.0
                                val logMinLocal = ln(20.0)
                                val logMaxLocal = ln(20000.0)
                                val hitRadiusPx = 30.dp.toPx()
                                val hitRadiusSq = hitRadiusPx * hitRadiusPx
                                val dragDeadzonePx = 3.dp.toPx()
                                val dragDeadzoneSq = dragDeadzonePx * dragDeadzonePx

                                fun nearestBand(offset: Offset): Int {
                                    val w = canvasWidthPx.toFloat()
                                    val h = canvasHeightPx.toFloat()
                                    var bestIdx = -1
                                    var bestDistSq = hitRadiusSq
                                    latestProfile.bands.forEachIndexed { idx, band ->
                                        val hz = band.freq.toDouble()
                                        val bx = (w * ((ln(hz.coerceIn(20.0, 20000.0)) - logMinLocal) / (logMaxLocal - logMinLocal))).toFloat()
                                        val db = (latestOriginal?.splAt(hz) ?: 0.0) + PeEqCodec.magnitudeDb(latestProfile, hz, sampleRateHz)
                                        val by = (h * (1.0 - ((db - minDbLocal) / (maxDbLocal - minDbLocal)).coerceIn(0.0, 1.0))).toFloat()
                                        val dx = offset.x - bx
                                        val dy = offset.y - by
                                        val d2 = dx * dx + dy * dy
                                        if (d2 < bestDistSq) {
                                            bestDistSq = d2
                                            bestIdx = idx
                                        }
                                    }
                                    return bestIdx
                                }

                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    val hit = nearestBand(down.position)
                                    if (hit < 0) return@awaitEachGesture
                                    draggingBandIdx = hit
                                    latestOnSelectBand?.invoke(hit)
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    var hasMoved = false
                                    try {
                                        drag(down.id) { change ->
                                            val dragCallback = latestOnDragBand ?: return@drag
                                            val pos = change.position
                                            if (!hasMoved) {
                                                val dx = pos.x - down.position.x
                                                val dy = pos.y - down.position.y
                                                if (dx * dx + dy * dy < dragDeadzoneSq) return@drag
                                                hasMoved = true
                                            }
                                            change.consume()
                                            val w = canvasWidthPx.toFloat()
                                            val h = canvasHeightPx.toFloat()
                                            val nx = (pos.x / w).coerceIn(0f, 1f)
                                            val ny = (1f - (pos.y / h)).coerceIn(0f, 1f)
                                            val newFreq = exp(logMinLocal + nx * (logMaxLocal - logMinLocal)).roundToInt().coerceIn(20, 20000)
                                            val targetTotalDb = minDbLocal + ny * (maxDbLocal - minDbLocal)
                                            val baseAtF = latestOriginal?.splAt(newFreq.toDouble()) ?: 0.0
                                            val rawGain = (targetTotalDb - baseAtF).toFloat().coerceIn(-12f, 12f)
                                            val snappedGain = (rawGain * 2f).roundToInt() / 2f
                                            dragCallback(hit, newFreq, snappedGain)
                                        }
                                    } finally {
                                        draggingBandIdx = -1
                                    }
                                }
                            }
                        } else {
                            Modifier
                        },
                    ),
            ) {
                val w = size.width
                val h = size.height
                val minDb = if (hasMeasured) -27.0 else -12.0
                val maxDb = if (hasMeasured) 18.0 else 12.0

                fun dbToY(db: Double): Float {
                    val norm = ((db - minDb) / (maxDb - minDb)).coerceIn(0.0, 1.0)
                    return (h * (1.0 - norm)).toFloat()
                }

                fun hzToX(hz: Double): Float {
                    val logMin = ln(20.0)
                    val logMax = ln(20000.0)
                    val norm = ((ln(hz.coerceIn(20.0, 20000.0)) - logMin) / (logMax - logMin)).coerceIn(0.0, 1.0)
                    return (w * norm).toFloat()
                }

                // Subtle outer frame around plot area
                if (style != AppThemeStyle.EXPRESSIVE) {
                    drawRect(
                        color = borderColor,
                        topLeft = Offset.Zero,
                        size = Size(w, h),
                        style = Stroke(width = 1f),
                    )
                }

                // Full logarithmic vertical gridlines (major decades + minor sub-decades!)
                val majorFreqs = setOf(20, 100, 1000, 10000, 20000)
                val allGridFreqs = listOf(
                    20, 30, 40, 50, 60, 70, 80, 90,
                    100, 200, 300, 400, 500, 600, 700, 800, 900,
                    1000, 2000, 3000, 4000, 5000, 6000, 7000, 8000, 9000,
                    10000, 20000,
                )
                allGridFreqs.forEach { f ->
                    val x = hzToX(f.toDouble())
                    val isMajor = f in majorFreqs
                    drawLine(
                        color = if (isMajor) majorGridColor else minorGridColor,
                        start = Offset(x, 0f),
                        end = Offset(x, h),
                        strokeWidth = if (isMajor) 1.3f else 0.8f,
                    )
                }

                // Horizontal dB gridlines (major + minor)
                val majorDbMarks = if (hasMeasured) listOf(-27.0, -18.0, -9.0, 0.0, 9.0, 18.0) else listOf(-12.0, -6.0, 0.0, 6.0, 12.0)
                val minorDbMarks = if (hasMeasured) listOf(-22.5, -13.5, -4.5, 4.5, 13.5) else listOf(-9.0, -3.0, 3.0, 9.0)
                minorDbMarks.forEach { db ->
                    val y = dbToY(db)
                    drawLine(minorGridColor, Offset(0f, y), Offset(w, y), strokeWidth = 0.7f)
                }
                majorDbMarks.forEach { db ->
                    val y = dbToY(db)
                    drawLine(
                        color = if (db == 0.0) zeroColor else majorGridColor,
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = if (db == 0.0) 1.6f else 1.1f,
                    )
                }

                val steps = 160
                val dash = if (style == AppThemeStyle.MONOLITH) {
                    PathEffect.dashPathEffect(floatArrayOf(8f, 6f))
                } else {
                    PathEffect.dashPathEffect(floatArrayOf(10f, 7f))
                }

                // Original measured curve
                if (originalCurve != null) {
                    val p = Path()
                    for (i in 0..steps) {
                        val t = i.toDouble() / steps
                        val hz = 20.0 * 1000.0.pow(t)
                        val x = (w * t).toFloat()
                        val y = dbToY(originalCurve.splAt(hz))
                        if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
                    }
                    drawPath(
                        path = p,
                        color = originalColor,
                        style = Stroke(
                            width = if (style == AppThemeStyle.MONOLITH) 2.0f else 2.4f,
                            cap = if (style == AppThemeStyle.MONOLITH) StrokeCap.Butt else StrokeCap.Round,
                            pathEffect = dash,
                        ),
                    )
                }

                // Target curve
                if (targetCurve != null) {
                    val p = Path()
                    for (i in 0..steps) {
                        val t = i.toDouble() / steps
                        val hz = 20.0 * 1000.0.pow(t)
                        val x = (w * t).toFloat()
                        val y = dbToY(targetCurve.splAt(hz))
                        if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
                    }
                    drawPath(
                        path = p,
                        color = targetColor,
                        style = Stroke(
                            width = if (style == AppThemeStyle.MONOLITH) 2.4f else 2.8f,
                            cap = if (style == AppThemeStyle.MONOLITH) StrokeCap.Butt else StrokeCap.Round,
                            pathEffect = dash,
                        ),
                    )
                }

                // Active Custom curve = Original(f) + PEQ(f)
                val curvePath = Path()
                val fillPath = Path()
                val zeroY = dbToY(0.0)
                for (i in 0..steps) {
                    val t = i.toDouble() / steps
                    val hz = 20.0 * 1000.0.pow(t)
                    val x = (w * t).toFloat()
                    val base = originalCurve?.splAt(hz) ?: 0.0
                    val y = dbToY(base + PeEqCodec.magnitudeDb(profile, hz, sampleRateHz))
                    if (i == 0) {
                        curvePath.moveTo(x, y)
                        fillPath.moveTo(x, zeroY)
                        fillPath.lineTo(x, y)
                    } else {
                        curvePath.lineTo(x, y)
                        fillPath.lineTo(x, y)
                    }
                }
                fillPath.lineTo(w, zeroY)
                fillPath.close()

                when (style) {
                    AppThemeStyle.EXPRESSIVE -> {
                        drawPath(fillPath, brush = Brush.verticalGradient(listOf(fillTop, fillBottom)))
                        drawPath(curvePath, color = customColor, style = Stroke(4f, cap = StrokeCap.Round))
                    }

                    AppThemeStyle.HYPEROS -> {
                        drawPath(
                            path = fillPath,
                            brush = Brush.verticalGradient(
                                listOf(
                                    tokens.accent.copy(alpha = 0.22f),
                                    tokens.accent.copy(alpha = 0.0f),
                                ),
                            ),
                        )
                        drawPath(
                            path = curvePath,
                            brush = Brush.horizontalGradient(listOf(tokens.eqCurveStart, tokens.eqCurveEnd)),
                            style = Stroke(4.2f, cap = StrokeCap.Round),
                        )
                    }

                    AppThemeStyle.STUDIO -> {
                        // 3-stop translucent under-curve fill
                        drawPath(
                            path = fillPath,
                            brush = Brush.verticalGradient(
                                colorStops = arrayOf(
                                    0.0f to tokens.eqCurveStart.copy(alpha = 0.30f),
                                    0.55f to tokens.eqCurveEnd.copy(alpha = 0.12f),
                                    1.0f to Color.Transparent,
                                ),
                            ),
                        )
                        // Soft luminous outer stroke halo
                        drawPath(
                            path = curvePath,
                            brush = Brush.horizontalGradient(
                                listOf(
                                    tokens.eqCurveStart.copy(alpha = 0.28f),
                                    tokens.eqCurveEnd.copy(alpha = 0.28f),
                                ),
                            ),
                            style = Stroke(10.5f, cap = StrokeCap.Round),
                        )
                        // Crisp horizontal gradient main curve
                        drawPath(
                            path = curvePath,
                            brush = Brush.horizontalGradient(listOf(tokens.eqCurveStart, tokens.eqCurveEnd)),
                            style = Stroke(4.2f, cap = StrokeCap.Round),
                        )
                    }

                    AppThemeStyle.MONOLITH -> {
                        // Stark crisp crimson curve — zero murky blur
                        drawPath(
                            path = curvePath,
                            color = customColor,
                            style = Stroke(3.6f, cap = StrokeCap.Butt),
                        )
                    }
                }

                // Active band individual biquad contribution + crosshair
                if (selectedBand in profile.bands.indices) {
                    val ab = profile.bands[selectedBand]
                    val soloProfile = PeEqCodec.Profile(0f, listOf(ab))
                    val soloPath = Path()
                    for (i in 0..steps) {
                        val t = i.toDouble() / steps
                        val hz = 20.0 * 1000.0.pow(t)
                        val sx = (w * t).toFloat()
                        val sy = dbToY((originalCurve?.splAt(hz) ?: 0.0) + PeEqCodec.magnitudeDb(soloProfile, hz, sampleRateHz))
                        if (i == 0) soloPath.moveTo(sx, sy) else soloPath.lineTo(sx, sy)
                    }
                    drawPath(
                        path = soloPath,
                        color = activeNodeColor.copy(alpha = 0.35f),
                        style = Stroke(width = 1.8f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f))),
                    )
                    val hz = ab.freq.toDouble()
                    val ax = hzToX(hz)
                    val ay = dbToY((originalCurve?.splAt(hz) ?: 0.0) + PeEqCodec.magnitudeDb(profile, hz, sampleRateHz))
                    drawLine(
                        color = activeNodeColor.copy(alpha = if (style == AppThemeStyle.MONOLITH) 0.72f else 0.45f),
                        start = Offset(ax, 0f),
                        end = Offset(ax, h),
                        strokeWidth = 1.4f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f)),
                    )
                    val haloRadiusPx = activeHaloRadius.toPx()
                    when (style) {
                        AppThemeStyle.EXPRESSIVE -> {
                            drawCircle(
                                color = activeNodeColor.copy(alpha = if (isDraggingActive) 0.30f else 0.22f),
                                radius = haloRadiusPx,
                                center = Offset(ax, ay),
                            )
                        }
                        AppThemeStyle.HYPEROS -> {
                            drawCircle(
                                color = tokens.accent.copy(alpha = if (isDraggingActive) 0.28f else 0.20f),
                                radius = haloRadiusPx,
                                center = Offset(ax, ay),
                            )
                        }
                        AppThemeStyle.STUDIO -> {
                            drawCircle(
                                color = tokens.accent.copy(alpha = if (isDraggingActive) 0.32f else 0.22f),
                                radius = haloRadiusPx,
                                center = Offset(ax, ay),
                            )
                        }
                        AppThemeStyle.MONOLITH -> {
                            // Crisp horizontal oscilloscope crosshair tick + sharp square target reticle
                            drawLine(
                                color = tokens.accent.copy(alpha = 0.45f),
                                start = Offset(0f, ay),
                                end = Offset(w, ay),
                                strokeWidth = 1.0f,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 6f)),
                            )
                            val reticleHalf = activeMonolithReticleHalf.toPx()
                            drawRect(
                                color = tokens.accent.copy(alpha = if (isDraggingActive) 0.95f else 0.80f),
                                topLeft = Offset(ax - reticleHalf, ay - reticleHalf),
                                size = Size(reticleHalf * 2f, reticleHalf * 2f),
                                style = Stroke(width = 1.4.dp.toPx()),
                            )
                        }
                    }
                }

                // Anchor nodes
                val inactiveRadiusPx = 4.5.dp.toPx()
                val activeBaseRadiusPx = 7.dp.toPx()
                val activeDragRadiusPx = 7.8.dp.toPx()
                profile.bands.forEachIndexed { idx, band ->
                    val hz = band.freq.toDouble()
                    val x = hzToX(hz)
                    val y = dbToY((originalCurve?.splAt(hz) ?: 0.0) + PeEqCodec.magnitudeDb(profile, hz, sampleRateHz))
                    val isActive = idx == selectedBand
                    val isDraggingNode = isActive && idx == draggingBandIdx
                    val activeRadiusPx = if (isDraggingNode) activeDragRadiusPx else activeBaseRadiusPx

                    when (style) {
                        AppThemeStyle.EXPRESSIVE -> {
                            drawCircle(
                                color = if (isActive) activeNodeColor else customColor,
                                radius = if (isActive) activeRadiusPx else inactiveRadiusPx,
                                center = Offset(x, y),
                            )
                            if (isActive) {
                                drawCircle(
                                    color = plotSurfaceColor,
                                    radius = 2.6.dp.toPx(),
                                    center = Offset(x, y),
                                )
                            }
                        }

                        AppThemeStyle.HYPEROS -> {
                            drawCircle(
                                color = if (isActive) tokens.accent else tokens.accentBright,
                                radius = if (isActive) activeRadiusPx else inactiveRadiusPx,
                                center = Offset(x, y),
                            )
                            if (isActive) {
                                drawCircle(
                                    color = Color.White,
                                    radius = 3.dp.toPx(),
                                    center = Offset(x, y),
                                )
                            }
                        }

                        AppThemeStyle.STUDIO -> {
                            val t = if (w > 0f) (x / w).coerceIn(0f, 1f) else 0f
                            val ringColor = lerp(tokens.eqCurveStart, tokens.eqCurveEnd, t)
                            drawCircle(
                                color = ringColor,
                                radius = if (isActive) activeRadiusPx else inactiveRadiusPx,
                                center = Offset(x, y),
                            )
                            drawCircle(
                                color = Color.White,
                                radius = (if (isActive) 3.dp else 1.8.dp).toPx(),
                                center = Offset(x, y),
                            )
                        }

                        AppThemeStyle.MONOLITH -> {
                            val half = (if (isActive) {
                                if (isDraggingNode) 6.4.dp else 5.8.dp
                            } else {
                                3.8.dp
                            }).toPx()
                            drawRect(
                                color = if (isActive) tokens.accent else tokens.fgPrimary,
                                topLeft = Offset(x - half, y - half),
                                size = Size(half * 2f, half * 2f),
                            )
                            drawRect(
                                color = tokens.canvas,
                                topLeft = Offset(x - half * 0.42f, y - half * 0.42f),
                                size = Size(half * 0.84f, half * 0.84f),
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ExpressiveConfirmApplyDialog(
    show: Boolean,
    bandCount: Int,
    preampDb: Float,
    isUsbDevice: Boolean,
    deviceName: String,
    sampleRateLabel: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens
    val posture = LocalWindowPosture.current
    val shortName = deviceName.replace("MOONDROP ", "", ignoreCase = true).trim().ifEmpty { stringResource(R.string.eq_usb_dac_fallback) }
    val dialogTitle = if (isUsbDevice) {
        stringResource(R.string.studio_apply_usb_title, shortName)
    } else {
        stringResource(R.string.studio_apply_bt_title)
    }
    val dialogBody = if (isUsbDevice) {
        stringResource(R.string.studio_apply_usb_body, bandCount, sampleRateLabel, formatStudioDb(preampDb), shortName)
    } else {
        stringResource(R.string.studio_apply_bt_body, bandCount, formatStudioDb(preampDb))
    }

    if (style == AppThemeStyle.HYPEROS) {
        DeskAwareWindowDialog(
            show = show,
            title = dialogTitle,
            summary = dialogBody,
            onDismissRequest = onDismiss,
        ) {
            Column(
                modifier = Modifier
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
                        text = stringResource(R.string.action_apply),
                        onClick = onConfirm,
                        modifier = Modifier.weight(1f),
                        colors = MiuixButtonDefaults.textButtonColorsPrimary(),
                    )
                }
            }
        }
        return
    }

    if (!show) return

    if (style == AppThemeStyle.EXPRESSIVE) {
        AlertDialog(
            onDismissRequest = onDismiss,
            properties = EdgeToEdgeDialogProperties,
            modifier = adaptiveEdgeToEdgeDialogModifier(maxWidth = 480.dp),
            shape = MaterialTheme.shapes.extraLarge,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 0.dp,
            icon = if (posture.isTabletopPosture) null else {
                {
                    StudioDialogIconBadge(
                        icon = Icons.Rounded.Equalizer,
                        expressiveShape = MaterialShapes.Cookie9Sided.toShape(),
                        expressiveBg = MaterialTheme.colorScheme.primaryContainer,
                        expressiveFg = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            },
            title = {
                Text(
                    text = dialogTitle,
                    style = MaterialTheme.typography.headlineSmallEmphasized,
                    color = tokens.fgPrimary,
                    textAlign = TextAlign.Center,
                )
            },
            text = {
                ApplyDeskModeDialogGravity()
                Column(
                    modifier = Modifier
                        .heightIn(max = adaptiveAlertDialogBodyMaxHeight(hasIcon = false))
                        .verticalScroll(rememberScrollState()),
                ) {
                    Text(
                        text = dialogBody,
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.fgSecondary,
                        textAlign = TextAlign.Center,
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
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(
                        text = stringResource(R.string.action_apply),
                        style = MaterialTheme.typography.labelLargeEmphasized,
                    )
                }
            },
        )
    } else {
        StudioNativeDialog(
            onDismissRequest = onDismiss,
            title = dialogTitle,
        ) {
            Text(
                text = dialogBody,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontFamily = if (style == AppThemeStyle.MONOLITH) JetBrainsMonoFamily else MaterialTheme.typography.bodyMedium.fontFamily,
                ),
                color = tokens.fgSecondary,
            )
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
                ThemedPrimaryButton(
                    text = stringResource(R.string.action_apply),
                    onClick = onConfirm,
                    height = 48.dp,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

private data class StudioGuidePage(
    val icon: ImageVector,
    val titleRes: Int,
    val subtitleRes: Int,
    val bodyRes: Int,
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun StudioHelpDialog(
    show: Boolean,
    onDismiss: () -> Unit,
) {
    val style = MoondropDesign.style
    if (style != AppThemeStyle.HYPEROS && !show) return
    val tokens = MoondropDesign.tokens
    val motion = MaterialTheme.motionScheme
    val posture = LocalWindowPosture.current
    val isWide = posture.isWideWidth
    val pagerHeight = when {
        posture.isTabletopPosture && isWide -> 136.dp
        posture.isTabletopPosture -> (posture.tabletopBottomPaneHeight(defaultMinDp = 240.dp) - 210.dp).coerceIn(176.dp, 224.dp)
        isWide -> (posture.screenHeightDp * 0.22f).dp.coerceIn(112.dp, 146.dp)
        else -> (posture.screenHeightDp * 0.30f).dp.coerceIn(150.dp, 206.dp)
    }
    val pages = remember {
        listOf(
            StudioGuidePage(
                icon = Icons.Rounded.Equalizer,
                titleRes = R.string.studio_guide_1_title,
                subtitleRes = R.string.studio_guide_1_sub,
                bodyRes = R.string.studio_guide_1_body,
            ),
            StudioGuidePage(
                icon = Icons.Rounded.Tune,
                titleRes = R.string.studio_guide_2_title,
                subtitleRes = R.string.studio_guide_2_sub,
                bodyRes = R.string.studio_guide_2_body,
            ),
            StudioGuidePage(
                icon = Icons.Rounded.GraphicEq,
                titleRes = R.string.studio_guide_3_title,
                subtitleRes = R.string.studio_guide_3_sub,
                bodyRes = R.string.studio_guide_3_body,
            ),
            StudioGuidePage(
                icon = Icons.Rounded.AutoFixHigh,
                titleRes = R.string.studio_guide_4_title,
                subtitleRes = R.string.studio_guide_4_sub,
                bodyRes = R.string.studio_guide_4_body,
            ),
        )
    }
    val pagerState = rememberPagerState(pageCount = { pages.size })

    val guidePagerContent: @Composable () -> Unit = {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (isWide) 10.dp else 14.dp),
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(pagerHeight),
            ) { idx ->
                val p = pages[idx]
                val badgeBg = when (idx % 3) {
                    0 -> MaterialTheme.colorScheme.primaryContainer
                    1 -> MaterialTheme.colorScheme.secondaryContainer
                    else -> MaterialTheme.colorScheme.tertiaryContainer
                }
                val badgeFg = when (idx % 3) {
                    0 -> MaterialTheme.colorScheme.onPrimaryContainer
                    1 -> MaterialTheme.colorScheme.onSecondaryContainer
                    else -> MaterialTheme.colorScheme.onTertiaryContainer
                }

                if (isWide) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        if (style == AppThemeStyle.EXPRESSIVE || style == AppThemeStyle.HYPEROS) {
                            StudioDialogIconBadge(
                                icon = p.icon,
                                expressiveShape = MaterialShapes.Cookie9Sided.toShape(),
                                expressiveBg = badgeBg,
                                expressiveFg = badgeFg,
                            )
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .hyperOsScrollPhysics(style == AppThemeStyle.HYPEROS)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                if (style == AppThemeStyle.STUDIO || style == AppThemeStyle.MONOLITH) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(RoundedCornerShape(if (style == AppThemeStyle.MONOLITH) 6.dp else 8.dp))
                                            .background(tokens.track)
                                            .border(
                                                width = if (style == AppThemeStyle.MONOLITH) 1.dp else 0.5.dp,
                                                color = tokens.border,
                                                shape = RoundedCornerShape(if (style == AppThemeStyle.MONOLITH) 6.dp else 8.dp),
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = p.icon,
                                            contentDescription = null,
                                            tint = tokens.accent,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                                Text(
                                    text = if (style == AppThemeStyle.MONOLITH) {
                                        stringResource(p.titleRes).uppercase()
                                    } else {
                                        stringResource(p.titleRes)
                                    },
                                    style = when (style) {
                                        AppThemeStyle.EXPRESSIVE -> MaterialTheme.typography.headlineSmallEmphasized
                                        AppThemeStyle.MONOLITH -> MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = DotoDisplayFamily,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        else -> MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                    },
                                    color = tokens.fgPrimary,
                                )
                            }
                            Text(
                                text = stringResource(p.subtitleRes),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = if (style == AppThemeStyle.STUDIO || style == AppThemeStyle.MONOLITH) tokens.monoFont else MaterialTheme.typography.labelMedium.fontFamily,
                                ),
                                color = tokens.accent,
                            )
                            Text(
                                text = stringResource(p.bodyRes),
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.fgSecondary,
                            )
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .hyperOsScrollPhysics(style == AppThemeStyle.HYPEROS)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 4.dp),
                        horizontalAlignment = if (style == AppThemeStyle.EXPRESSIVE || style == AppThemeStyle.HYPEROS) {
                            Alignment.CenterHorizontally
                        } else {
                            Alignment.Start
                        },
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (style == AppThemeStyle.EXPRESSIVE || style == AppThemeStyle.HYPEROS) {
                            StudioDialogIconBadge(
                                icon = p.icon,
                                expressiveShape = MaterialShapes.Cookie9Sided.toShape(),
                                expressiveBg = badgeBg,
                                expressiveFg = badgeFg,
                            )
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(RoundedCornerShape(if (style == AppThemeStyle.MONOLITH) 6.dp else 8.dp))
                                        .background(tokens.track)
                                        .border(
                                            width = if (style == AppThemeStyle.MONOLITH) 1.dp else 0.5.dp,
                                            color = tokens.border,
                                            shape = RoundedCornerShape(if (style == AppThemeStyle.MONOLITH) 6.dp else 8.dp),
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = p.icon,
                                        contentDescription = null,
                                        tint = tokens.accent,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                Column {
                                    Text(
                                        text = if (style == AppThemeStyle.MONOLITH) {
                                            stringResource(p.titleRes).uppercase()
                                        } else {
                                            stringResource(p.titleRes)
                                        },
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = if (style == AppThemeStyle.MONOLITH) DotoDisplayFamily else tokens.displayFont,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        color = tokens.fgPrimary,
                                    )
                                    Text(
                                        text = stringResource(p.subtitleRes),
                                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.monoFont),
                                        color = tokens.accent,
                                    )
                                }
                            }
                        }
                        if (style == AppThemeStyle.EXPRESSIVE || style == AppThemeStyle.HYPEROS) {
                            Text(
                                text = stringResource(p.titleRes),
                                style = if (style == AppThemeStyle.EXPRESSIVE) {
                                    MaterialTheme.typography.headlineSmallEmphasized
                                } else {
                                    MaterialTheme.typography.headlineSmall
                                },
                                color = tokens.fgPrimary,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = stringResource(p.subtitleRes),
                                style = MaterialTheme.typography.labelLarge,
                                color = tokens.accent,
                                textAlign = TextAlign.Center,
                            )
                        }
                        Text(
                            text = stringResource(p.bodyRes),
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.fgSecondary,
                            textAlign = if (style == AppThemeStyle.EXPRESSIVE || style == AppThemeStyle.HYPEROS) {
                                TextAlign.Center
                            } else {
                                TextAlign.Start
                            },
                        )
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                repeat(pages.size) { i ->
                    val active = i == pagerState.currentPage
                    val pillWidth by animateDpAsState(
                        targetValue = if (active) 24.dp else 8.dp,
                        animationSpec = motion.fastSpatialSpec(),
                        label = "guideDot_$i",
                    )
                    val dotColor by animateColorAsState(
                        targetValue = if (active) tokens.accent else tokens.border,
                        animationSpec = motion.fastEffectsSpec(),
                        label = "guideDotColor_$i",
                    )
                    val dotShape = when (style) {
                        AppThemeStyle.HYPEROS -> miuixShape(4.dp)
                        AppThemeStyle.STUDIO -> RoundedCornerShape(3.dp)
                        AppThemeStyle.MONOLITH -> RoundedCornerShape(2.dp)
                        AppThemeStyle.EXPRESSIVE -> CircleShape
                    }
                    Box(
                        modifier = Modifier
                            .width(pillWidth)
                            .height(if (style == AppThemeStyle.MONOLITH) 6.dp else 8.dp)
                            .clip(dotShape)
                            .background(dotColor),
                    )
                }
            }
        }
    }

    if (style == AppThemeStyle.HYPEROS) {
        DeskAwareWindowDialog(
            show = show,
            title = stringResource(R.string.cd_sound_studio_guide),
            onDismissRequest = onDismiss,
        ) {
            Column(
                modifier = Modifier
                    .heightIn(max = posture.adaptiveDialogMaxHeight())
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                guidePagerContent()
                MiuixTextButton(
                    text = stringResource(R.string.action_got_it),
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    colors = MiuixButtonDefaults.textButtonColorsPrimary(),
                )
            }
        }
        return
    }

    if (style == AppThemeStyle.EXPRESSIVE) {
        AlertDialog(
            onDismissRequest = onDismiss,
            properties = EdgeToEdgeDialogProperties,
            modifier = adaptiveEdgeToEdgeDialogModifier(maxWidth = if (isWide) 560.dp else 480.dp),
            shape = MaterialTheme.shapes.extraLarge,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 0.dp,
            confirmButton = {
                Button(
                    onClick = onDismiss,
                    shapes = ButtonDefaults.shapes(),
                    modifier = (if (isWide) Modifier else Modifier.fillMaxWidth()).heightIn(min = 48.dp),
                ) {
                    Text(
                        text = stringResource(R.string.action_got_it),
                        style = MaterialTheme.typography.labelLargeEmphasized,
                    )
                }
            },
            text = {
                ApplyDeskModeDialogGravity()
                Column(
                    modifier = Modifier
                        .heightIn(max = adaptiveAlertDialogBodyMaxHeight(hasIcon = false))
                        .verticalScroll(rememberScrollState()),
                ) {
                    guidePagerContent()
                }
            },
        )
    } else {
        StudioNativeDialog(
            onDismissRequest = onDismiss,
            title = stringResource(R.string.cd_sound_studio_guide),
        ) {
            guidePagerContent()
            ThemedPrimaryButton(
                text = stringResource(R.string.action_got_it),
                onClick = onDismiss,
                height = 48.dp,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

private fun readBoundedText(context: Context, uri: Uri, maxBytes: Int): String? {
    val input = context.contentResolver.openInputStream(uri) ?: return null
    return input.use { stream ->
        val out = ByteArrayOutputStream()
        val buf = ByteArray(8192)
        var total = 0
        while (true) {
            val read = stream.read(buf)
            if (read <= 0) break
            total += read
            if (total > maxBytes) {
                throw IllegalStateException(context.getString(R.string.eq_file_too_large, maxBytes / 1024))
            }
            out.write(buf, 0, read)
        }
        out.toString(Charsets.UTF_8.name())
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SquiglinkImportExportSheet(
    deviceName: String,
    hardwareBandCount: Int,
    peakingOnly: Boolean,
    currentProfile: PeEqCodec.Profile,
    onImported: (SquiglinkEqParser.ParseResult) -> Unit,
    onDismiss: () -> Unit,
) {
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens
    val posture = LocalWindowPosture.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pasteText by remember { mutableStateOf("") }
    var feedback by remember { mutableStateOf<String?>(null) }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val appContext = context.applicationContext
        scope.launch(Dispatchers.IO) {
            try {
                val content = readBoundedText(appContext, uri, 256 * 1024)
                val parsed = if (!content.isNullOrBlank()) {
                    SquiglinkEqParser.parseParametricEqText(
                        raw = content,
                        targetBandCount = hardwareBandCount,
                        peakingOnly = peakingOnly,
                    )
                } else {
                    null
                }
                withContext(Dispatchers.Main) {
                    if (content.isNullOrBlank()) {
                        feedback = appContext.getString(R.string.studio_import_file_empty)
                    } else if (parsed != null) {
                        onImported(parsed)
                    } else {
                        pasteText = content
                        feedback = appContext.getString(R.string.studio_import_no_valid_in_file)
                    }
                }
            } catch (t: Throwable) {
                withContext(Dispatchers.Main) {
                    feedback = appContext.getString(R.string.studio_import_read_error, t.message.orEmpty())
                }
            }
        }
    }

    val launchFilePicker: () -> Unit = {
        try {
            filePicker.launch(arrayOf("text/plain", "text/*", "*/*"))
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(
                context,
                context.getString(R.string.studio_import_read_error, context.getString(R.string.eq_no_file_picker)),
                Toast.LENGTH_SHORT,
            ).show()
        }
    }

    val sheetBody: @Composable () -> Unit = {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(
                    max = adaptiveSheetContentMaxHeight(
                        isHyperOs = style == AppThemeStyle.HYPEROS,
                        isExpressive = style == AppThemeStyle.EXPRESSIVE,
                        hasDragHandle = true,
                    ),
                )
                .hyperOsScrollPhysics(style == AppThemeStyle.HYPEROS)
                .verticalScroll(rememberScrollState())
                .imePadding()
                .then(
                    if (style == AppThemeStyle.HYPEROS) {
                        Modifier.padding(bottom = 26.dp)
                    } else {
                        Modifier
                            .padding(horizontal = 18.dp)
                            .padding(bottom = 26.dp)
                    },
                ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (style != AppThemeStyle.HYPEROS) {
                Text(
                    text = if (style == AppThemeStyle.MONOLITH) {
                        stringResource(R.string.studio_import_export_title).uppercase()
                    } else {
                        stringResource(R.string.studio_import_export_title)
                    },
                    style = when (style) {
                        AppThemeStyle.EXPRESSIVE -> MaterialTheme.typography.headlineSmallEmphasized
                        AppThemeStyle.MONOLITH -> MaterialTheme.typography.headlineSmall.copy(
                            fontFamily = DotoDisplayFamily,
                            letterSpacing = 0.5.sp,
                        )
                        else -> MaterialTheme.typography.headlineSmall
                    },
                    color = tokens.fgPrimary,
                )
            }
            Text(
                text = stringResource(R.string.studio_import_export_sub, hardwareBandCount),
                style = MaterialTheme.typography.bodySmall,
                color = tokens.fgSecondary,
            )

            when (style) {
                AppThemeStyle.EXPRESSIVE -> {
                    OutlinedTextField(
                        value = pasteText,
                        onValueChange = {
                            pasteText = it
                            feedback = null
                        },
                        label = { Text("AutoEQ / Squiglink") },
                        placeholder = { Text("Filter 1: ON PK Fc 105 Hz Gain 3.8 dB Q 0.71") },
                        shape = MaterialTheme.shapes.extraSmall,
                        colors = studioTextFieldColors(),
                        textStyle = MaterialTheme.typography.bodyMedium,
                        minLines = 4,
                        maxLines = 6,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                AppThemeStyle.HYPEROS -> {
                    MiuixTextField(
                        value = pasteText,
                        onValueChange = {
                            pasteText = it
                            feedback = null
                        },
                        label = "Filter 1: ON PK Fc 105 Hz Gain 3.8 dB Q 0.71",
                        useLabelAsPlaceholder = true,
                        singleLine = false,
                        minLines = 4,
                        maxLines = 6,
                        textStyle = MiuixTheme.textStyles.main.copy(
                            color = tokens.fgPrimary,
                            fontFamily = tokens.monoFont,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                AppThemeStyle.STUDIO, AppThemeStyle.MONOLITH -> {
                    StudioNativeTextField(
                        value = pasteText,
                        onValueChange = {
                            pasteText = it
                            feedback = null
                        },
                        placeholder = "Filter 1: ON PK Fc 105 Hz Gain 3.8 dB Q 0.71",
                        singleLine = false,
                        minLines = 4,
                        maxLines = 6,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            feedback?.let { msg ->
                Text(
                    text = msg,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (style == AppThemeStyle.EXPRESSIVE) {
                    FilledTonalButton(
                        onClick = launchFilePicker,
                        shapes = ButtonDefaults.shapes(),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Rounded.FileOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.studio_pick_txt), maxLines = 1)
                    }
                    Button(
                        onClick = {
                            val parsed = SquiglinkEqParser.parseParametricEqText(
                                raw = pasteText.take(65536),
                                targetBandCount = hardwareBandCount,
                                peakingOnly = peakingOnly,
                            )
                            if (parsed != null) {
                                onImported(parsed)
                            } else {
                                feedback = context.getString(R.string.studio_import_paste_error)
                            }
                        },
                        enabled = pasteText.isNotBlank(),
                        shapes = ButtonDefaults.shapes(),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.studio_import_preview_btn),
                            style = MaterialTheme.typography.labelLargeEmphasized,
                            maxLines = 1,
                        )
                    }
                } else {
                    ThemedSecondaryButton(
                        text = stringResource(R.string.studio_pick_txt),
                        icon = Icons.Rounded.FileOpen,
                        onClick = launchFilePicker,
                        modifier = Modifier.weight(1f),
                    )
                    ThemedPrimaryButton(
                        text = stringResource(R.string.studio_import_preview_btn),
                        enabled = pasteText.isNotBlank(),
                        onClick = {
                            val parsed = SquiglinkEqParser.parseParametricEqText(
                                raw = pasteText.take(65536),
                                targetBandCount = hardwareBandCount,
                                peakingOnly = peakingOnly,
                            )
                            if (parsed != null) {
                                onImported(parsed)
                            } else {
                                feedback = context.getString(R.string.studio_import_paste_error)
                            }
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            ThemedDivider()

            Text(
                text = stringResource(R.string.studio_export_section),
                style = MaterialTheme.typography.titleSmall,
                color = tokens.fgPrimary,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val onCopy = {
                    val exported = SquiglinkEqParser.formatAsAutoEqText(deviceName, currentProfile)
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    cm?.setPrimaryClip(ClipData.newPlainText("MoonPair AutoEQ", exported))
                    feedback = null
                    onDismiss()
                }
                val onShare = {
                    val exported = SquiglinkEqParser.formatAsAutoEqText(deviceName, currentProfile)
                    val share = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.eq_share_subject, deviceName))
                        putExtra(Intent.EXTRA_TEXT, exported)
                    }
                    try {
                        context.startActivity(Intent.createChooser(share, context.getString(R.string.studio_share_chooser)))
                        onDismiss()
                    } catch (_: ActivityNotFoundException) {
                        Toast.makeText(context, context.getString(R.string.studio_share_chooser), Toast.LENGTH_SHORT).show()
                    }
                }
                if (style == AppThemeStyle.EXPRESSIVE) {
                    OutlinedButton(
                        onClick = onCopy,
                        shapes = ButtonDefaults.shapes(),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.studio_copy_txt), maxLines = 1)
                    }
                    FilledTonalButton(
                        onClick = onShare,
                        shapes = ButtonDefaults.shapes(),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.studio_share_txt), maxLines = 1)
                    }
                } else {
                    ThemedSecondaryButton(
                        text = stringResource(R.string.studio_copy_txt),
                        icon = Icons.Rounded.ContentCopy,
                        onClick = onCopy,
                        modifier = Modifier.weight(1f),
                    )
                    ThemedSecondaryButton(
                        text = stringResource(R.string.studio_share_txt),
                        icon = Icons.Rounded.Share,
                        onClick = onShare,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }

    if (style == AppThemeStyle.HYPEROS) {
        WindowBottomSheet(
            show = true,
            title = stringResource(R.string.studio_import_export_title),
            sheetMaxWidth = posture.adaptiveSheetMaxWidth(620.dp),
            endAction = {
                MiuixIconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.action_close),
                        tint = tokens.fgSecondary,
                    )
                }
            },
            onDismissRequest = onDismiss,
        ) {
            sheetBody()
        }
    } else {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        if (style == AppThemeStyle.EXPRESSIVE) {
            ModalBottomSheet(
                onDismissRequest = onDismiss,
                modifier = adaptiveModalSheetModifier(),
                sheetState = sheetState,
                sheetMaxWidth = posture.adaptiveSheetMaxWidth(620.dp),
                shape = MaterialTheme.shapes.extraLarge,
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentWindowInsets = { adaptiveSheetWindowInsets(620) },
                dragHandle = null,
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    com.reiux.moonpair.ui.components.ThemedSheetDragHandle()
                    sheetBody()
                }
            }
        } else {
            ModalBottomSheet(
                onDismissRequest = onDismiss,
                modifier = adaptiveModalSheetModifier(),
                sheetState = sheetState,
                sheetMaxWidth = posture.adaptiveSheetMaxWidth(620.dp),
                shape = RoundedCornerShape(topStart = tokens.cardRadius, topEnd = tokens.cardRadius),
                containerColor = tokens.cardElevated,
                contentWindowInsets = { adaptiveSheetWindowInsets(620) },
                dragHandle = null,
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    com.reiux.moonpair.ui.components.ThemedSheetDragHandle()
                    sheetBody()
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SingleFieldBandEditorDialog(
    show: Boolean,
    bandNumber: Int,
    band: PeEqCodec.Band,
    field: BandEditField,
    isLocked: Boolean = false,
    isMuted: Boolean = false,
    onToggleLock: () -> Unit = {},
    onToggleMute: () -> Unit = {},
    onDismiss: () -> Unit,
    onCommit: (PeEqCodec.Band) -> Unit,
) {
    val style = MoondropDesign.style
    if (style != AppThemeStyle.HYPEROS && !show) return
    val tokens = MoondropDesign.tokens
    val posture = LocalWindowPosture.current
    val initialText = remember(band, field) {
        when (field) {
            BandEditField.GAIN -> "%.1f".format(java.util.Locale.US, band.gainDb)
            BandEditField.FREQ -> band.freq.toString()
            BandEditField.Q -> "%.2f".format(java.util.Locale.US, band.q)
        }
    }
    var valueText by remember(band, field) { mutableStateOf(initialText) }

    val badgeShape = when (field) {
        BandEditField.GAIN -> MaterialShapes.Cookie9Sided.toShape()
        BandEditField.FREQ -> MaterialShapes.SoftBurst.toShape()
        BandEditField.Q -> MaterialShapes.Cookie4Sided.toShape()
    }
    val badgeBg = when (field) {
        BandEditField.GAIN -> MaterialTheme.colorScheme.primaryContainer
        BandEditField.FREQ -> MaterialTheme.colorScheme.secondaryContainer
        BandEditField.Q -> MaterialTheme.colorScheme.tertiaryContainer
    }
    val badgeFg = when (field) {
        BandEditField.GAIN -> MaterialTheme.colorScheme.onPrimaryContainer
        BandEditField.FREQ -> MaterialTheme.colorScheme.onSecondaryContainer
        BandEditField.Q -> MaterialTheme.colorScheme.onTertiaryContainer
    }
    val badgeIcon = when (field) {
        BandEditField.GAIN -> Icons.Rounded.GraphicEq
        BandEditField.FREQ -> Icons.Rounded.Tune
        BandEditField.Q -> Icons.Rounded.Equalizer
    }
    val dialogTitle = when (field) {
        BandEditField.GAIN -> stringResource(R.string.studio_band_gain_title, bandNumber)
        BandEditField.FREQ -> stringResource(R.string.studio_band_freq_title, bandNumber)
        BandEditField.Q -> stringResource(R.string.studio_band_q_title, bandNumber)
    }
    val fieldLabel = when (field) {
        BandEditField.GAIN -> stringResource(R.string.studio_field_gain)
        BandEditField.FREQ -> stringResource(R.string.studio_field_freq)
        BandEditField.Q -> stringResource(R.string.studio_field_q)
    }
    val suffixText = when (field) {
        BandEditField.GAIN -> "dB"
        BandEditField.FREQ -> "Hz"
        BandEditField.Q -> null
    }
    val supportingHint = when (field) {
        BandEditField.GAIN -> stringResource(R.string.studio_range_gain)
        BandEditField.FREQ -> stringResource(R.string.studio_range_freq)
        BandEditField.Q -> stringResource(R.string.studio_range_q)
    }

    val commitAction = {
        val cleaned = valueText.trim().replace(',', '.')
        val parsed = cleaned.toFloatOrNull()?.takeIf { it.isFinite() }
        val nextBand = when (field) {
            BandEditField.GAIN -> {
                val g = (parsed ?: band.gainDb).coerceIn(-12f, 12f)
                band.copy(gainDb = (g * 10f).roundToInt() / 10f)
            }
            BandEditField.FREQ -> {
                val f = (parsed?.roundToInt() ?: band.freq).coerceIn(20, 20000)
                band.copy(freq = f)
            }
            BandEditField.Q -> {
                val q = (parsed ?: band.q).coerceIn(0.2f, 12f)
                band.copy(q = (q * 100f).roundToInt() / 100f)
            }
        }
        onCommit(nextBand)
    }

    val bandStateRow: @Composable () -> Unit = {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            com.reiux.moonpair.ui.components.ThemedSelectableChip(
                label = stringResource(R.string.studio_band_lock),
                selected = isLocked,
                leadingIcon = if (isLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                onClick = onToggleLock,
                modifier = Modifier.weight(1f),
            )
            com.reiux.moonpair.ui.components.ThemedSelectableChip(
                label = stringResource(R.string.studio_band_mute),
                selected = isMuted,
                leadingIcon = if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                onClick = onToggleMute,
                modifier = Modifier.weight(1f),
            )
        }
    }

    if (style == AppThemeStyle.HYPEROS) {
        DeskAwareWindowDialog(
            show = show,
            title = dialogTitle,
            summary = supportingHint,
            onDismissRequest = onDismiss,
        ) {
            Column(
                modifier = Modifier
                    .heightIn(max = posture.adaptiveDialogMaxHeight())
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                MiuixTextField(
                    value = valueText,
                    onValueChange = { valueText = it },
                    label = if (suffixText != null) "$fieldLabel ($suffixText)" else fieldLabel,
                    textStyle = MiuixTheme.textStyles.main.copy(color = tokens.fgPrimary),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = if (field == BandEditField.FREQ) KeyboardType.Number else KeyboardType.Decimal,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
                bandStateRow()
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
                        text = stringResource(R.string.action_apply),
                        onClick = commitAction,
                        modifier = Modifier.weight(1f),
                        colors = MiuixButtonDefaults.textButtonColorsPrimary(),
                    )
                }
            }
        }
        return
    }

    if (style == AppThemeStyle.EXPRESSIVE) {
        AlertDialog(
            onDismissRequest = onDismiss,
            properties = EdgeToEdgeDialogProperties,
            modifier = adaptiveEdgeToEdgeDialogModifier(maxWidth = 480.dp),
            shape = MaterialTheme.shapes.extraLarge,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 0.dp,
            icon = if (posture.isTabletopPosture) null else {
                {
                    StudioDialogIconBadge(
                        icon = badgeIcon,
                        expressiveShape = badgeShape,
                        expressiveBg = badgeBg,
                        expressiveFg = badgeFg,
                        rotating = true,
                    )
                }
            },
            title = {
                Text(
                    text = dialogTitle,
                    style = MaterialTheme.typography.headlineSmallEmphasized,
                    color = tokens.fgPrimary,
                    textAlign = TextAlign.Center,
                )
            },
            text = {
                ApplyDeskModeDialogGravity()
                Column(
                    modifier = Modifier
                        .heightIn(max = adaptiveAlertDialogBodyMaxHeight(hasIcon = false))
                        .verticalScroll(rememberScrollState()),
                ) {
                    OutlinedTextField(
                        value = valueText,
                        onValueChange = { valueText = it },
                        label = { Text(fieldLabel) },
                        suffix = suffixText?.let { s -> { Text(s) } },
                        supportingText = {
                            Text(
                                text = supportingHint,
                                style = MaterialTheme.typography.bodySmall,
                            )
                        },
                        shape = MaterialTheme.shapes.extraSmall,
                        colors = studioTextFieldColors(),
                        textStyle = MaterialTheme.typography.bodyLarge,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = if (field == BandEditField.FREQ) KeyboardType.Number else KeyboardType.Decimal,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(10.dp))
                    bandStateRow()
                }
            },
            dismissButton = {
                FilledTonalButton(
                    onClick = onDismiss,
                    shapes = ButtonDefaults.shapes(),
                ) { Text(stringResource(R.string.action_cancel)) }
            },
            confirmButton = {
                Button(
                    onClick = commitAction,
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(
                        text = stringResource(R.string.action_apply),
                        style = MaterialTheme.typography.labelLargeEmphasized,
                    )
                }
            },
        )
    } else {
        StudioNativeDialog(
            onDismissRequest = onDismiss,
            title = dialogTitle,
        ) {
            StudioNativeTextField(
                value = valueText,
                onValueChange = { valueText = it },
                placeholder = fieldLabel,
                singleLine = true,
                suffixText = suffixText,
                supportingHint = supportingHint,
                keyboardOptions = KeyboardOptions(
                    keyboardType = if (field == BandEditField.FREQ) KeyboardType.Number else KeyboardType.Decimal,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
            bandStateRow()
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
                ThemedPrimaryButton(
                    text = stringResource(R.string.action_apply),
                    onClick = commitAction,
                    height = 48.dp,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

private fun formatStudioDb(db: Float): String {
    val sign = if (db > 0.05f) "+" else ""
    return "$sign${"%.1f".format(db)} dB"
}
