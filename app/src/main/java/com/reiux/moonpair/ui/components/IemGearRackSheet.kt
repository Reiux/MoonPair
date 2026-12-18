package com.reiux.moonpair.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ScrollState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Velocity
import kotlinx.coroutines.launch
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.reiux.moonpair.R
import com.reiux.moonpair.bluetooth.DacFilterMode
import com.reiux.moonpair.bluetooth.MoondropDeviceState
import com.reiux.moonpair.bluetooth.UsbGainStyle
import com.reiux.moonpair.prefs.AppThemeStyle
import com.reiux.moonpair.prefs.SavedEqPreset
import com.reiux.moonpair.ui.theme.ApplyDeskModeDialogGravity
import com.reiux.moonpair.ui.theme.DeskAwareWindowDialog
import com.reiux.moonpair.ui.theme.DotoDisplayFamily
import com.reiux.moonpair.ui.theme.EdgeToEdgeDialogProperties
import com.reiux.moonpair.ui.theme.JetBrainsMonoFamily
import com.reiux.moonpair.ui.theme.LocalReducedMotion
import com.reiux.moonpair.ui.theme.LocalWindowPosture
import com.reiux.moonpair.ui.theme.MoondropDesign
import com.reiux.moonpair.ui.theme.PlusJakartaSansFamily
import com.reiux.moonpair.ui.theme.adaptiveEdgeToEdgeDialogModifier
import com.reiux.moonpair.ui.theme.adaptiveModalSheetModifier
import com.reiux.moonpair.ui.theme.adaptiveSheetContentMaxHeight
import com.reiux.moonpair.ui.theme.adaptiveSheetWindowInsets
import com.reiux.moonpair.usb.IemFormFactor
import com.reiux.moonpair.usb.IemRigProfile
import com.reiux.moonpair.usb.RigSwitchPlanner
import top.yukonga.miuix.kmp.basic.Button as MiuixButton
import top.yukonga.miuix.kmp.basic.ButtonDefaults as MiuixButtonDefaults
import top.yukonga.miuix.kmp.basic.Card as MiuixCard
import top.yukonga.miuix.kmp.basic.CardDefaults as MiuixCardDefaults
import top.yukonga.miuix.kmp.basic.IconButton as MiuixIconButton
import top.yukonga.miuix.kmp.extra.SuperSwitch
import top.yukonga.miuix.kmp.extra.WindowBottomSheet
import kotlin.math.roundToInt

private val GearRackEaseOut = CubicBezierEasing(0.23f, 1f, 0.32f, 1f)
private val GearRackBounceSpring = spring<Float>(dampingRatio = 0.82f, stiffness = 950f)

/**
 * Horizontal scroll with `overscrollEffect = null` (eliminates Android's ~600ms EdgeEffect
 * stretch lock) and a short ~130ms GPU-only spring bounce at both ends.
 */
@Composable
private fun Modifier.gearRackHorizontalScroll(scrollState: ScrollState): Modifier {
    val reducedMotion = LocalReducedMotion.current
    if (reducedMotion) {
        return this.horizontalScroll(scrollState, overscrollEffect = null)
    }

    val density = LocalDensity.current
    val maxBouncePx = remember(density) { with(density) { 24.dp.toPx() } }
    val maxKickPx = remember(density) { with(density) { 14.dp.toPx() } }
    val bounceOffset = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(scrollState.isScrollInProgress) {
        if (!scrollState.isScrollInProgress && bounceOffset.value != 0f) {
            bounceOffset.animateTo(0f, GearRackBounceSpring)
        }
    }

    val nestedConnection = remember(scrollState, maxBouncePx, maxKickPx) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                val cur = bounceOffset.value
                if (cur != 0f && source == NestedScrollSource.UserInput && available.x != 0f) {
                    val movingTowardZero = (cur > 0f && available.x < 0f) || (cur < 0f && available.x > 0f)
                    if (movingTowardZero) {
                        val next = if (kotlin.math.abs(available.x) >= kotlin.math.abs(cur)) 0f else cur + available.x
                        val consumedX = cur - next
                        scope.launch { bounceOffset.snapTo(next) }
                        return Offset(consumedX, 0f)
                    }
                }
                return Offset.Zero
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && available.x != 0f) {
                    val next = (bounceOffset.value + available.x * 0.22f).coerceIn(-maxBouncePx, maxBouncePx)
                    scope.launch { bounceOffset.snapTo(next) }
                    return Offset(available.x, 0f)
                }
                return Offset.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                if (available.x != 0f && bounceOffset.value == 0f) {
                    val kick = (available.x * 0.008f).coerceIn(-maxKickPx, maxKickPx)
                    if (kotlin.math.abs(kick) >= 1f) {
                        bounceOffset.snapTo(kick)
                    }
                }
                if (bounceOffset.value != 0f) {
                    bounceOffset.animateTo(0f, GearRackBounceSpring)
                }
                return Velocity.Zero
            }
        }
    }

    return this
        .nestedScroll(nestedConnection)
        .horizontalScroll(scrollState, overscrollEffect = null)
        .graphicsLayer { translationX = bounceOffset.value }
}

/**
 * Compact Gear Rack card displayed on the USB DAC home screen across all 4 themes.
 * Shows the active IEM Rig with instant 1-tap switch chips when multiple Rigs exist.
 */
@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun IemGearRackHomeCard(
    state: MoondropDeviceState,
    dacKey: String,
    rigs: List<IemRigProfile>,
    activeRigId: String?,
    onSelectRig: (IemRigProfile) -> Unit,
    onManageRigs: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens
    val reducedMotion = LocalReducedMotion.current
    val motion = MaterialTheme.motionScheme
    val isExpressive = style == AppThemeStyle.EXPRESSIVE
    val available = remember(rigs, dacKey) { RigSwitchPlanner.availableRigsForDac(rigs, dacKey) }
    val activeRig = remember(available, activeRigId) { available.firstOrNull { it.id == activeRigId } }
    val isMonolith = style == AppThemeStyle.MONOLITH
    val subtitleText = activeRig?.name ?: stringResource(R.string.gear_rack_empty_sub)
    val subtitleColor by animateColorAsState(
        targetValue = if (activeRig != null) tokens.accent else tokens.fgSecondary,
        animationSpec = if (isExpressive && !reducedMotion) {
            motion.fastEffectsSpec()
        } else {
            tween(durationMillis = 160, easing = GearRackEaseOut)
        },
        label = "gearRackSubColor",
    )

    ThemedCard(
        contentPadding = PaddingValues(16.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Headphones,
                    contentDescription = null,
                    tint = tokens.accent,
                    modifier = Modifier.size(20.dp),
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = if (isMonolith) {
                            stringResource(R.string.gear_rack_title).uppercase()
                        } else {
                            stringResource(R.string.gear_rack_title)
                        },
                        style = if (isMonolith) {
                            MaterialTheme.typography.titleSmall.copy(fontFamily = DotoDisplayFamily, fontWeight = FontWeight.Bold)
                        } else {
                            MaterialTheme.typography.titleSmall
                        },
                        color = tokens.fgPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    AnimatedContent(
                        targetState = subtitleText,
                        transitionSpec = {
                            if (reducedMotion) {
                                fadeIn(tween(140)) togetherWith fadeOut(tween(110))
                            } else if (isExpressive) {
                                (fadeIn(motion.fastEffectsSpec()) +
                                    slideInVertically(motion.fastSpatialSpec()) { it / 3 }) togetherWith
                                    (fadeOut(motion.fastEffectsSpec()) +
                                        slideOutVertically(motion.fastSpatialSpec()) { -it / 3 })
                            } else {
                                (fadeIn(tween(170, easing = GearRackEaseOut)) +
                                    slideInVertically(tween(190, easing = GearRackEaseOut)) { it / 3 }) togetherWith
                                    (fadeOut(tween(120, easing = GearRackEaseOut)) +
                                        slideOutVertically(tween(140, easing = GearRackEaseOut)) { -it / 3 })
                            }.using(SizeTransform(clip = false))
                        },
                        label = "gearRackActiveName",
                    ) { text ->
                        Text(
                            text = text,
                            style = MaterialTheme.typography.bodySmall,
                            color = subtitleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                ThemedSecondaryButton(
                    text = if (available.isEmpty()) stringResource(R.string.gear_rack_add_short) else stringResource(R.string.gear_rack_manage),
                    onClick = onManageRigs,
                    enabled = state.isConnected,
                    height = 48.dp,
                )
            }

            AnimatedVisibility(
                visible = available.isNotEmpty(),
                enter = if (reducedMotion) {
                    fadeIn(tween(150))
                } else if (isExpressive) {
                    expandVertically(motion.defaultSpatialSpec()) + fadeIn(motion.fastEffectsSpec())
                } else {
                    expandVertically(tween(210, easing = GearRackEaseOut)) + fadeIn(tween(170, easing = GearRackEaseOut))
                },
                exit = if (reducedMotion) {
                    fadeOut(tween(120))
                } else if (isExpressive) {
                    shrinkVertically(motion.fastSpatialSpec()) + fadeOut(motion.fastEffectsSpec())
                } else {
                    shrinkVertically(tween(170, easing = GearRackEaseOut)) + fadeOut(tween(130, easing = GearRackEaseOut))
                },
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .gearRackHorizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    available.forEach { rig ->
                        val selected = rig.id == activeRigId
                        ThemedSelectableChip(
                            label = rig.name,
                            selected = selected,
                            enabled = state.isConnected,
                            leadingIcon = if (selected) Icons.Rounded.Check else null,
                            onClick = { onSelectRig(rig) },
                        )
                    }
                }
            }
        }
    }
}

/**
 * Compact 1-tap Rig switcher chips rendered inside [PopupActivity] on USB DAC attach
 * whenever >= 2 Rigs exist for the connected DAC (auto-applies last-used Rig + instant 1-tap switch).
 */
@Composable
fun IemGearRackPopupChips(
    rigs: List<IemRigProfile>,
    activeRigId: String?,
    onSelectRig: (IemRigProfile) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (rigs.isEmpty()) return
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens
    val isMonolith = style == AppThemeStyle.MONOLITH

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = if (isMonolith) stringResource(R.string.gear_rack_quick_switch).uppercase() else stringResource(R.string.gear_rack_quick_switch),
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = if (isMonolith) JetBrainsMonoFamily else MaterialTheme.typography.labelSmall.fontFamily,
            ),
            color = tokens.fgMuted,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        when (rigs.size) {
            1 -> {
                val rig = rigs.first()
                val selected = rig.id == activeRigId
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                ) {
                    ThemedSelectableChip(
                        label = rig.name,
                        selected = selected,
                        leadingIcon = if (selected) Icons.Rounded.Check else null,
                        onClick = { onSelectRig(rig) },
                    )
                }
            }
            2 -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    rigs.forEach { rig ->
                        val selected = rig.id == activeRigId
                        ThemedSelectableChip(
                            label = rig.name,
                            selected = selected,
                            leadingIcon = if (selected) Icons.Rounded.Check else null,
                            onClick = { onSelectRig(rig) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
            else -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .gearRackHorizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                ) {
                    rigs.forEach { rig ->
                        val selected = rig.id == activeRigId
                        ThemedSelectableChip(
                            label = rig.name,
                            selected = selected,
                            leadingIcon = if (selected) Icons.Rounded.Check else null,
                            onClick = { onSelectRig(rig) },
                        )
                    }
                }
            }
        }
    }
}

/**
 * Full 4-theme + Desk Mode sheet for creating, editing, deleting, and switching Multi-IEM Rigs.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)
@Composable
fun IemGearRackSheet(
    show: Boolean,
    state: MoondropDeviceState,
    dacKey: String,
    rigs: List<IemRigProfile>,
    activeRigId: String?,
    savedPresets: List<SavedEqPreset>,
    onSelectRig: (IemRigProfile) -> Unit,
    onSaveRig: (IemRigProfile) -> Unit,
    onDeleteRig: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens
    val posture = LocalWindowPosture.current
    val reducedMotion = LocalReducedMotion.current
    val motion = MaterialTheme.motionScheme
    val isHyperOs = style == AppThemeStyle.HYPEROS
    val isExpressive = style == AppThemeStyle.EXPRESSIVE
    val isMonolith = style == AppThemeStyle.MONOLITH
    val isStudio = style == AppThemeStyle.STUDIO

    if (!isHyperOs && !show) return

    var editingRig by remember(show) { mutableStateOf<IemRigProfile?>(null) }
    var isCreatingNew by remember(show) { mutableStateOf(false) }
    var pendingDeleteRig by remember(show) { mutableStateOf<IemRigProfile?>(null) }
    var lastDeleteRig by remember { mutableStateOf<IemRigProfile?>(null) }
    if (pendingDeleteRig != null) lastDeleteRig = pendingDeleteRig

    val maxSheetHeight = if (posture.isTabletopPosture) {
        adaptiveSheetContentMaxHeight(isHyperOs = isHyperOs, isExpressive = isExpressive, hasDragHandle = true)
    } else {
        (posture.screenHeightDp * 0.88f).dp
    }

    val sheetContent: @Composable () -> Unit = {
        val inEditor = editingRig != null || isCreatingNew
        AnimatedContent(
            targetState = inEditor,
            transitionSpec = {
                if (reducedMotion) {
                    fadeIn(tween(150)) togetherWith fadeOut(tween(120))
                } else if (isExpressive) {
                    val enteringEditor = targetState
                    (slideInHorizontally(motion.defaultSpatialSpec()) { full ->
                        if (enteringEditor) full / 8 else -full / 8
                    } + scaleIn(motion.defaultSpatialSpec(), initialScale = 0.96f) +
                        fadeIn(motion.fastEffectsSpec())) togetherWith
                        (slideOutHorizontally(motion.fastSpatialSpec()) { full ->
                            if (enteringEditor) -full / 10 else full / 10
                        } + fadeOut(motion.fastEffectsSpec()))
                } else {
                    val enteringEditor = targetState
                    (slideInHorizontally(tween(220, easing = GearRackEaseOut)) { full ->
                        if (enteringEditor) full / 8 else -full / 8
                    } + scaleIn(tween(220, easing = GearRackEaseOut), initialScale = 0.97f) +
                        fadeIn(tween(180, easing = GearRackEaseOut))) togetherWith
                        (slideOutHorizontally(tween(160, easing = GearRackEaseOut)) { full ->
                            if (enteringEditor) -full / 10 else full / 10
                        } + fadeOut(tween(130, easing = GearRackEaseOut)))
                }.using(
                    SizeTransform(
                        clip = true,
                        sizeAnimationSpec = { _, _ ->
                            if (isExpressive && !reducedMotion) {
                                motion.defaultSpatialSpec()
                            } else {
                                tween(durationMillis = 220, easing = GearRackEaseOut)
                            }
                        },
                    ),
                )
            },
            label = "gearRackSheetPage",
        ) { showEditor ->
            val currentEditor = editingRig
            if (showEditor) {
                IemRigEditorForm(
                    initial = currentEditor,
                    state = state,
                    dacKey = dacKey,
                    savedPresets = savedPresets,
                    onCancel = {
                        editingRig = null
                        isCreatingNew = false
                    },
                    onSave = { saved ->
                        onSaveRig(saved)
                        editingRig = null
                        isCreatingNew = false
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = maxSheetHeight)
                        .verticalScroll(rememberScrollState()),
                )
            } else {
                val available = remember(rigs, dacKey) { RigSwitchPlanner.availableRigsForDac(rigs, dacKey) }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = maxSheetHeight)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (!isHyperOs) {
                        Text(
                            text = if (isMonolith) stringResource(R.string.gear_rack_title).uppercase() else stringResource(R.string.gear_rack_title),
                            style = if (isMonolith) {
                                MaterialTheme.typography.headlineSmall.copy(fontFamily = DotoDisplayFamily, fontWeight = FontWeight.Bold)
                            } else {
                                MaterialTheme.typography.headlineSmall
                            },
                            color = tokens.fgPrimary,
                        )
                    }
                    Text(
                        text = stringResource(R.string.gear_rack_sheet_sub),
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.fgSecondary,
                    )

                    if (available.isEmpty()) {
                        ThemedCard(contentPadding = PaddingValues(16.dp), modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = stringResource(R.string.gear_rack_empty_detail),
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.fgSecondary,
                            )
                        }
                    } else {
                        available.forEach { rig ->
                            val isActive = rig.id == activeRigId
                            val linkedPresetName = remember(rig.peqPresetId, savedPresets) {
                                savedPresets.firstOrNull { it.id == rig.peqPresetId }?.name
                            }
                            val summaryParts = buildList {
                                if (linkedPresetName != null) add(stringResource(R.string.gear_rack_summary_peq, linkedPresetName))
                                else if (rig.hardwareSlotIndex != null) add(stringResource(R.string.gear_rack_summary_slot, rig.hardwareSlotIndex + 1))
                                rig.safeVolumeCapPct?.let { add(stringResource(R.string.gear_rack_summary_cap, it)) }
                                if (rig.pinnedDacKey != null) add(stringResource(R.string.gear_rack_scope_pinned_short))
                                else add(stringResource(R.string.gear_rack_scope_shared_short))
                            }
                            val rowColorSpec = if (isExpressive && !reducedMotion) {
                                motion.fastEffectsSpec<Color>()
                            } else {
                                tween<Color>(durationMillis = 160, easing = GearRackEaseOut)
                            }
                            val rowBg by animateColorAsState(
                                targetValue = if (isActive) tokens.accentFill else tokens.card,
                                animationSpec = rowColorSpec,
                                label = "rigRowBg_${rig.id}",
                            )
                            val rowTitleColor by animateColorAsState(
                                targetValue = if (isActive) tokens.accent else tokens.fgPrimary,
                                animationSpec = rowColorSpec,
                                label = "rigRowFg_${rig.id}",
                            )
                            val rowBorderColor by animateColorAsState(
                                targetValue = if (isActive) tokens.accent else tokens.border,
                                animationSpec = rowColorSpec,
                                label = "rigRowBorder_${rig.id}",
                            )

                            val rowBody: @Composable () -> Unit = {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = if (isMonolith) rig.name.uppercase() else rig.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = rowTitleColor,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = summaryParts.joinToString(" · "),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = tokens.fgSecondary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    when (style) {
                                        AppThemeStyle.HYPEROS -> {
                                            MiuixIconButton(onClick = { editingRig = rig }) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Edit,
                                                    contentDescription = stringResource(R.string.gear_rack_edit),
                                                    tint = tokens.fgSecondary,
                                                    modifier = Modifier.size(19.dp),
                                                )
                                            }
                                            MiuixIconButton(onClick = { pendingDeleteRig = rig }) {
                                                Icon(
                                                    imageVector = Icons.Rounded.DeleteOutline,
                                                    contentDescription = stringResource(R.string.gear_rack_delete),
                                                    tint = tokens.fgSecondary,
                                                    modifier = Modifier.size(19.dp),
                                                )
                                            }
                                        }
                                        AppThemeStyle.EXPRESSIVE -> {
                                            IconButton(
                                                onClick = { editingRig = rig },
                                                shapes = IconButtonDefaults.shapes(),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Edit,
                                                    contentDescription = stringResource(R.string.gear_rack_edit),
                                                    tint = tokens.fgSecondary,
                                                    modifier = Modifier.size(19.dp),
                                                )
                                            }
                                            IconButton(
                                                onClick = { pendingDeleteRig = rig },
                                                shapes = IconButtonDefaults.shapes(),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.DeleteOutline,
                                                    contentDescription = stringResource(R.string.gear_rack_delete),
                                                    tint = tokens.fgSecondary,
                                                    modifier = Modifier.size(19.dp),
                                                )
                                            }
                                        }
                                        else -> {
                                            val iconShape = RoundedCornerShape(10.dp)
                                            Box(
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .clip(iconShape)
                                                    .clickable { editingRig = rig },
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Edit,
                                                    contentDescription = stringResource(R.string.gear_rack_edit),
                                                    tint = tokens.fgSecondary,
                                                    modifier = Modifier.size(19.dp),
                                                )
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .clip(iconShape)
                                                    .clickable { pendingDeleteRig = rig },
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.DeleteOutline,
                                                    contentDescription = stringResource(R.string.gear_rack_delete),
                                                    tint = tokens.fgSecondary,
                                                    modifier = Modifier.size(19.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            if (isHyperOs) {
                                MiuixCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    cornerRadius = tokens.cardRadius,
                                    insideMargin = PaddingValues(0.dp),
                                    colors = MiuixCardDefaults.defaultColors(color = rowBg),
                                    onClick = {
                                        onSelectRig(rig)
                                        onDismiss()
                                    },
                                ) { rowBody() }
                            } else {
                                val rowInteraction = remember { MutableInteractionSource() }
                                val rowPressed by rowInteraction.collectIsPressedAsState()
                                val rowCorner by animateDpAsState(
                                    targetValue = if (isExpressive && !reducedMotion) {
                                        when {
                                            rowPressed -> 12.dp
                                            isActive -> 16.dp
                                            else -> tokens.cardRadius
                                        }
                                    } else {
                                        tokens.cardRadius
                                    },
                                    animationSpec = if (isExpressive && !reducedMotion) {
                                        motion.fastSpatialSpec()
                                    } else {
                                        tween(durationMillis = 120, easing = GearRackEaseOut)
                                    },
                                    label = "rigRowCorner_${rig.id}",
                                )
                                val rowCardShape = RoundedCornerShape(rowCorner)
                                val rowScale by animateFloatAsState(
                                    targetValue = if (!isExpressive && rowPressed && !reducedMotion) 0.98f else 1f,
                                    animationSpec = tween(durationMillis = 120, easing = GearRackEaseOut),
                                    label = "rigRowScale_${rig.id}",
                                )
                                Surface(
                                    onClick = {
                                        onSelectRig(rig)
                                        onDismiss()
                                    },
                                    interactionSource = rowInteraction,
                                    shape = rowCardShape,
                                    color = rowBg,
                                    border = BorderStroke(
                                        width = if (isActive) 1.25.dp else tokens.cardBorderWidth.coerceAtLeast(0.5.dp),
                                        color = rowBorderColor,
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .graphicsLayer {
                                            scaleX = rowScale
                                            scaleY = rowScale
                                        }
                                        .clip(rowCardShape),
                                ) { rowBody() }
                            }
                        }
                    }

                    ThemedPrimaryButton(
                        text = stringResource(R.string.gear_rack_add_rig),
                        onClick = {
                            editingRig = null
                            isCreatingNew = true
                        },
                        modifier = Modifier.fillMaxWidth(),
                        height = 48.dp,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }
            }
        }
    }

    val sheetTitle = when {
        editingRig != null -> stringResource(R.string.gear_rack_edit_rig)
        isCreatingNew -> stringResource(R.string.gear_rack_add_rig)
        else -> stringResource(R.string.gear_rack_title)
    }

    if (isHyperOs) {
        WindowBottomSheet(
            show = show,
            title = sheetTitle,
            sheetMaxWidth = posture.adaptiveSheetMaxWidth(600.dp),
            onDismissRequest = onDismiss,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = posture.adaptiveSheetMaxWidth(600.dp))
                    .imePadding(),
            ) {
                sheetContent()
            }
        }
    } else {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = onDismiss,
            modifier = adaptiveModalSheetModifier(),
            sheetState = sheetState,
            sheetMaxWidth = posture.adaptiveSheetMaxWidth(600.dp),
            contentWindowInsets = { adaptiveSheetWindowInsets(600) },
            dragHandle = null,
            shape = when {
                isMonolith -> RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
                isStudio -> RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
                else -> MaterialTheme.shapes.extraLarge
            },
            containerColor = if (isExpressive) MaterialTheme.colorScheme.surfaceContainerLow else tokens.canvas,
            contentColor = if (isExpressive) MaterialTheme.colorScheme.onSurface else tokens.fgPrimary,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .padding(start = 20.dp, end = 20.dp, bottom = 8.dp),
            ) {
                ThemedSheetDragHandle()
                sheetContent()
            }
        }
    }

    // Delete Rig confirmation dialog (prevents accidental one-tap deletion)
    val confirmRig = pendingDeleteRig ?: lastDeleteRig
    if (confirmRig != null) {
        IemRigDeleteConfirmDialog(
            show = pendingDeleteRig != null,
            rigName = confirmRig.name,
            onDismiss = { pendingDeleteRig = null },
            onConfirm = {
                val id = confirmRig.id
                pendingDeleteRig = null
                onDeleteRig(id)
            },
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun IemRigDeleteConfirmDialog(
    show: Boolean,
    rigName: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens
    val title = stringResource(R.string.gear_rack_delete_confirm_title, rigName)
    val body = stringResource(R.string.gear_rack_delete_confirm_body)

    if (style == AppThemeStyle.HYPEROS) {
        DeskAwareWindowDialog(
            show = show,
            title = title,
            summary = body,
            onDismissRequest = onDismiss,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                MiuixButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                    cornerRadius = 16.dp,
                    minHeight = 48.dp,
                    colors = MiuixButtonDefaults.buttonColors(),
                ) {
                    Text(
                        text = stringResource(R.string.action_cancel),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = tokens.fgPrimary,
                    )
                }
                MiuixButton(
                    onClick = onConfirm,
                    modifier = Modifier.weight(1f),
                    cornerRadius = 16.dp,
                    minHeight = 48.dp,
                    colors = MiuixButtonDefaults.buttonColors(color = tokens.batteryLow),
                ) {
                    Text(
                        text = stringResource(R.string.gear_rack_delete),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White,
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
            modifier = adaptiveEdgeToEdgeDialogModifier(maxWidth = 460.dp),
            shape = MaterialTheme.shapes.extraLarge,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 0.dp,
            title = {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmallEmphasized,
                    textAlign = TextAlign.Center,
                )
            },
            text = {
                ApplyDeskModeDialogGravity()
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            dismissButton = {
                FilledTonalButton(
                    onClick = onDismiss,
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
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
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                ) {
                    Text(stringResource(R.string.gear_rack_delete))
                }
            },
        )
    } else {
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
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = if (isMonolith) title.uppercase() else title,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = if (isMonolith) DotoDisplayFamily else PlusJakartaSansFamily,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = tokens.fgPrimary,
                        textAlign = TextAlign.Center,
                    )
                    ThemedDivider()
                    Text(
                        text = body,
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.fgSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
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
                        val deleteBtnShape = RoundedCornerShape(if (isMonolith) 10.dp else 12.dp)
                        Surface(
                            onClick = onConfirm,
                            shape = deleteBtnShape,
                            color = tokens.batteryLow,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(deleteBtnShape),
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = if (isMonolith) stringResource(R.string.gear_rack_delete).uppercase() else stringResource(R.string.gear_rack_delete),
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

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun IemRigEditorForm(
    initial: IemRigProfile?,
    state: MoondropDeviceState,
    dacKey: String,
    savedPresets: List<SavedEqPreset>,
    onCancel: () -> Unit,
    onSave: (IemRigProfile) -> Unit,
    modifier: Modifier = Modifier,
) {
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens
    val reducedMotion = LocalReducedMotion.current
    val motion = MaterialTheme.motionScheme
    val caps = state.usbCapabilities
    val isHyperOs = style == AppThemeStyle.HYPEROS
    val isExpressive = style == AppThemeStyle.EXPRESSIVE

    var name by remember(initial) { mutableStateOf(initial?.name.orEmpty()) }
    var formFactor by remember(initial) { mutableStateOf(initial?.formFactor ?: IemFormFactor.IEM) }
    // Defaults to Shared across all USB DACs (pinnedDacKey == null) per user decision
    var pinToThisDac by remember(initial) { mutableStateOf(initial?.pinnedDacKey != null) }
    var selectedPresetId by remember(initial) { mutableStateOf(initial?.peqPresetId) }
    var selectedFilter by remember(initial) { mutableStateOf(initial?.dacFilterIndex) }
    var selectedGain by remember(initial) { mutableStateOf(initial?.gainTier) }
    var selectedAmp by remember(initial) { mutableStateOf(initial?.ampMode) }
    var safeCapEnabled by remember(initial) { mutableStateOf(initial?.safeVolumeCapPct != null) }
    var safeCapPct by remember(initial) { mutableStateOf((initial?.safeVolumeCapPct ?: 55).toFloat()) }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (!isHyperOs) {
            Text(
                text = stringResource(if (initial == null) R.string.gear_rack_add_rig else R.string.gear_rack_edit_rig),
                style = MaterialTheme.typography.titleLarge,
                color = tokens.fgPrimary,
            )
        }

        ThemedTextField(
            value = name,
            onValueChange = { name = it.take(48) },
            singleLine = true,
            label = stringResource(R.string.gear_rack_name_label),
            placeholder = stringResource(R.string.gear_rack_name_hint),
            modifier = Modifier.fillMaxWidth(),
        )

        // Form factor chips
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            IemFormFactor.entries.forEach { ff ->
                val labelRes = when (ff) {
                    IemFormFactor.IEM -> R.string.gear_rack_ff_iem
                    IemFormFactor.HEADPHONE -> R.string.gear_rack_ff_headphone
                    IemFormFactor.FLATHEAD -> R.string.gear_rack_ff_flathead
                    IemFormFactor.CUSTOM -> R.string.gear_rack_ff_custom
                }
                ThemedSelectableChip(
                    label = stringResource(labelRes),
                    selected = formFactor == ff,
                    leadingIcon = if (formFactor == ff) Icons.Rounded.Check else null,
                    onClick = { formFactor = ff },
                )
            }
        }

        // Scope toggle: Shared by default vs Pin to this DAC
        if (isHyperOs) {
            MiuixCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 14.dp,
                insideMargin = PaddingValues(0.dp),
                colors = MiuixCardDefaults.defaultColors(color = tokens.card),
            ) {
                SuperSwitch(
                    checked = pinToThisDac,
                    onCheckedChange = { pinToThisDac = it },
                    title = stringResource(R.string.gear_rack_pin_dac_title),
                    summary = stringResource(R.string.gear_rack_pin_dac_sub),
                )
            }
        } else {
            val rowShape = RoundedCornerShape(12.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(rowShape)
                    .clickable { pinToThisDac = !pinToThisDac }
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.gear_rack_pin_dac_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = tokens.fgPrimary,
                    )
                    Text(
                        text = stringResource(R.string.gear_rack_pin_dac_sub),
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.fgSecondary,
                    )
                }
                ExpressiveSwitch(checked = pinToThisDac, onCheckedChange = { pinToThisDac = it })
            }
        }

        // Linked Saved PEQ preset (RAM-only preview on switch, zero flash wear)
        if (caps.supportsHardwareEq && savedPresets.isNotEmpty()) {
            Text(
                text = stringResource(R.string.gear_rack_peq_label),
                style = MaterialTheme.typography.labelLarge,
                color = tokens.fgPrimary,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .gearRackHorizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ThemedSelectableChip(
                    label = stringResource(R.string.gear_rack_none),
                    selected = selectedPresetId == null,
                    leadingIcon = if (selectedPresetId == null) Icons.Rounded.Check else null,
                    onClick = { selectedPresetId = null },
                )
                savedPresets.forEach { preset ->
                    ThemedSelectableChip(
                        label = preset.name,
                        selected = selectedPresetId == preset.id,
                        leadingIcon = if (selectedPresetId == preset.id) Icons.Rounded.Check else null,
                        onClick = { selectedPresetId = preset.id },
                    )
                }
            }
        }

        // Capability-filtered Gain override
        if (caps.gainStyle != UsbGainStyle.NONE) {
            Text(
                text = stringResource(R.string.device_stat_gain),
                style = MaterialTheme.typography.labelLarge,
                color = tokens.fgPrimary,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                ThemedSelectableChip(
                    label = stringResource(R.string.gear_rack_unchanged),
                    selected = selectedGain == null,
                    leadingIcon = if (selectedGain == null) Icons.Rounded.Check else null,
                    onClick = { selectedGain = null },
                )
                val gainOptions = if (caps.gainStyle == UsbGainStyle.THREE_STEP_PRESET) {
                    listOf(0 to R.string.gain_low, 1 to R.string.gain_medium, 2 to R.string.gain_high)
                } else {
                    listOf(0 to R.string.gain_low, 1 to R.string.gain_high)
                }
                gainOptions.forEach { (idx, res) ->
                    ThemedSelectableChip(
                        label = stringResource(res),
                        selected = selectedGain == idx,
                        leadingIcon = if (selectedGain == idx) Icons.Rounded.Check else null,
                        onClick = { selectedGain = idx },
                    )
                }
            }
        }

        // Capability-filtered Amp Mode override
        if (caps.supportsAmpMode) {
            Text(
                text = stringResource(R.string.device_stat_amp),
                style = MaterialTheme.typography.labelLarge,
                color = tokens.fgPrimary,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                ThemedSelectableChip(
                    label = stringResource(R.string.gear_rack_unchanged),
                    selected = selectedAmp == null,
                    leadingIcon = if (selectedAmp == null) Icons.Rounded.Check else null,
                    onClick = { selectedAmp = null },
                )
                ThemedSelectableChip(
                    label = stringResource(R.string.amp_mode_class_h),
                    selected = selectedAmp == 0,
                    leadingIcon = if (selectedAmp == 0) Icons.Rounded.Check else null,
                    onClick = { selectedAmp = 0 },
                )
                ThemedSelectableChip(
                    label = stringResource(R.string.amp_mode_class_ab),
                    selected = selectedAmp == 1,
                    leadingIcon = if (selectedAmp == 1) Icons.Rounded.Check else null,
                    onClick = { selectedAmp = 1 },
                )
            }
        }

        // Capability-filtered DAC Filter override
        if (caps.supportsDacFilter) {
            Text(
                text = stringResource(R.string.device_stat_filter),
                style = MaterialTheme.typography.labelLarge,
                color = tokens.fgPrimary,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .gearRackHorizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ThemedSelectableChip(
                    label = stringResource(R.string.gear_rack_unchanged),
                    selected = selectedFilter == null,
                    leadingIcon = if (selectedFilter == null) Icons.Rounded.Check else null,
                    onClick = { selectedFilter = null },
                )
                DacFilterMode.entries.forEach { mode ->
                    ThemedSelectableChip(
                        label = mode.shortName,
                        selected = selectedFilter == mode.wireCode,
                        leadingIcon = if (selectedFilter == mode.wireCode) Icons.Rounded.Check else null,
                        onClick = { selectedFilter = mode.wireCode },
                    )
                }
            }
        }

        // Downward-only Safe Volume Cap (honest label: HW volume on Comture vs Android Media on others)
        if (isHyperOs) {
            MiuixCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 14.dp,
                insideMargin = PaddingValues(0.dp),
                colors = MiuixCardDefaults.defaultColors(color = tokens.card),
            ) {
                SuperSwitch(
                    checked = safeCapEnabled,
                    onCheckedChange = { safeCapEnabled = it },
                    title = stringResource(R.string.gear_rack_safe_cap_title),
                    summary = stringResource(
                        if (caps.supportsVolume) R.string.gear_rack_safe_cap_hw_sub else R.string.gear_rack_safe_cap_media_sub,
                    ),
                )
            }
        } else {
            val rowShape = RoundedCornerShape(12.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(rowShape)
                    .clickable { safeCapEnabled = !safeCapEnabled }
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Shield,
                    contentDescription = null,
                    tint = tokens.accent,
                    modifier = Modifier.size(18.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.gear_rack_safe_cap_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = tokens.fgPrimary,
                    )
                    Text(
                        text = stringResource(
                            if (caps.supportsVolume) R.string.gear_rack_safe_cap_hw_sub else R.string.gear_rack_safe_cap_media_sub,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.fgSecondary,
                    )
                }
                ExpressiveSwitch(checked = safeCapEnabled, onCheckedChange = { safeCapEnabled = it })
            }
        }
        AnimatedVisibility(
            visible = safeCapEnabled,
            enter = if (reducedMotion) {
                fadeIn(tween(140))
            } else if (isExpressive) {
                expandVertically(motion.defaultSpatialSpec()) + fadeIn(motion.fastEffectsSpec())
            } else {
                expandVertically(tween(200, easing = GearRackEaseOut)) + fadeIn(tween(160, easing = GearRackEaseOut))
            },
            exit = if (reducedMotion) {
                fadeOut(tween(110))
            } else if (isExpressive) {
                shrinkVertically(motion.fastSpatialSpec()) + fadeOut(motion.fastEffectsSpec())
            } else {
                shrinkVertically(tween(160, easing = GearRackEaseOut)) + fadeOut(tween(120, easing = GearRackEaseOut))
            },
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.gear_rack_safe_cap_value, safeCapPct.roundToInt()),
                    style = MaterialTheme.typography.labelMedium,
                    color = tokens.accent,
                )
                ThemedSlider(
                    value = safeCapPct,
                    onValueChange = { safeCapPct = it },
                    valueRange = 10f..100f,
                    valueLabel = { v -> "${v.roundToInt()}%" },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ThemedSecondaryButton(
                text = stringResource(R.string.action_cancel),
                onClick = onCancel,
                height = 48.dp,
                modifier = Modifier.weight(1f),
            )
            ThemedPrimaryButton(
                text = stringResource(R.string.action_save),
                enabled = name.trim().isNotEmpty(),
                onClick = {
                    val result = (initial ?: IemRigProfile(name = name.trim())).copy(
                        name = name.trim(),
                        formFactor = formFactor,
                        pinnedDacKey = if (pinToThisDac) dacKey else null,
                        peqPresetId = selectedPresetId,
                        dacFilterIndex = selectedFilter,
                        gainTier = selectedGain,
                        ampMode = selectedAmp,
                        safeVolumeCapPct = if (safeCapEnabled) safeCapPct.roundToInt().coerceIn(10, 100) else null,
                    )
                    onSave(result)
                },
                height = 48.dp,
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
    }
}
