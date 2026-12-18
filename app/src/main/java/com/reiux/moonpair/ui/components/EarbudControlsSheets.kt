package com.reiux.moonpair.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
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
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.zIndex
import com.reiux.moonpair.R
import com.reiux.moonpair.bluetooth.AncMode
import com.reiux.moonpair.bluetooth.AncSwitchOrder
import com.reiux.moonpair.prefs.AppThemeStyle
import com.reiux.moonpair.ui.theme.ApplyDeskModeDialogGravity
import com.reiux.moonpair.ui.theme.DeskAwareWindowDialog
import com.reiux.moonpair.ui.theme.EdgeToEdgeDialogProperties
import com.reiux.moonpair.ui.theme.adaptiveEdgeToEdgeDialogModifier
import com.reiux.moonpair.ui.theme.DotoDisplayFamily
import com.reiux.moonpair.ui.theme.JetBrainsMonoFamily
import com.reiux.moonpair.ui.theme.LocalWindowPosture
import com.reiux.moonpair.ui.theme.adaptiveAlertDialogBodyMaxHeight
import com.reiux.moonpair.ui.theme.adaptiveModalSheetModifier
import com.reiux.moonpair.ui.theme.adaptiveSheetContentMaxHeight
import com.reiux.moonpair.ui.theme.adaptiveSheetWindowInsets
import com.reiux.moonpair.ui.theme.MoondropDesign
import com.reiux.moonpair.ui.theme.PlusJakartaSansFamily
import top.yukonga.miuix.kmp.basic.ButtonDefaults as MiuixButtonDefaults
import top.yukonga.miuix.kmp.basic.Card as MiuixCard
import top.yukonga.miuix.kmp.basic.CardDefaults as MiuixCardDefaults
import top.yukonga.miuix.kmp.basic.Switch as MiuixSwitch
import top.yukonga.miuix.kmp.basic.TextButton as MiuixTextButton
import top.yukonga.miuix.kmp.extra.WindowBottomSheet
import top.yukonga.miuix.kmp.theme.miuixShape

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SingleEarbudUnavailableDialog(
    show: Boolean,
    onDismiss: () -> Unit,
) {
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens
    val posture = LocalWindowPosture.current
    val isMonolith = style == AppThemeStyle.MONOLITH
    val isExpressive = style == AppThemeStyle.EXPRESSIVE

    if (style == AppThemeStyle.HYPEROS) {
        DeskAwareWindowDialog(
            show = show,
            title = stringResource(R.string.touch_settings_title),
            onDismissRequest = onDismiss,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = posture.adaptiveDialogMaxHeight())
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    text = stringResource(R.string.touch_single_earbud_unavailable),
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.fgSecondary,
                )
                MiuixTextButton(
                    text = stringResource(android.R.string.ok),
                    onClick = onDismiss,
                    colors = MiuixButtonDefaults.textButtonColorsPrimary(),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        return
    }

    if (!show) return

    if (isExpressive) {
        AlertDialog(
            onDismissRequest = onDismiss,
            properties = EdgeToEdgeDialogProperties,
            modifier = adaptiveEdgeToEdgeDialogModifier(maxWidth = 460.dp),
            shape = MaterialTheme.shapes.extraLarge,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 0.dp,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            icon = if (posture.isTabletopPosture) null else {
                {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(MaterialShapes.Clover4Leaf.toShape())
                            .background(MaterialTheme.colorScheme.secondaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.TouchApp,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
            },
            title = {
                Text(
                    text = stringResource(R.string.touch_settings_title),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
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
                        text = stringResource(R.string.touch_single_earbud_unavailable),
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = onDismiss,
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = stringResource(android.R.string.ok),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    )
                }
            },
        )
    } else {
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
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(if (isMonolith) 8.dp else 10.dp))
                            .background(if (isMonolith) Color.Transparent else tokens.glass)
                            .border(
                                width = if (isMonolith) 1.dp else 0.5.dp,
                                color = if (isMonolith) tokens.accent else tokens.border,
                                shape = RoundedCornerShape(if (isMonolith) 8.dp else 10.dp),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.TouchApp,
                            contentDescription = null,
                            tint = tokens.accent,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Text(
                        text = if (isMonolith) {
                            stringResource(R.string.touch_settings_title).uppercase()
                        } else {
                            stringResource(R.string.touch_settings_title)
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
                    if (isMonolith) {
                        ThemedDivider()
                    }
                    Text(
                        text = stringResource(R.string.touch_single_earbud_unavailable),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = if (isMonolith) JetBrainsMonoFamily else PlusJakartaSansFamily,
                        ),
                        color = tokens.fgSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    ThemedPrimaryButton(
                        text = stringResource(android.R.string.ok),
                        onClick = onDismiss,
                        height = 48.dp,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)
@Composable
fun AncButtonSettingsSheet(
    show: Boolean,
    supportedModes: List<AncMode>,
    initialOrder: AncSwitchOrder,
    initialEnabledModes: Set<AncMode>,
    initialMasterEnabled: Boolean = true,
    onDismiss: () -> Unit,
    onApply: (AncSwitchOrder, Set<AncMode>, Boolean) -> Unit,
) {
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens
    val posture = LocalWindowPosture.current
    val motion = MaterialTheme.motionScheme
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val spacingPx = with(density) { 8.dp.toPx() }
    val isHyperOs = style == AppThemeStyle.HYPEROS
    val isExpressive = style == AppThemeStyle.EXPRESSIVE
    val isMonolith = style == AppThemeStyle.MONOLITH
    val isStudio = style == AppThemeStyle.STUDIO
    val maxSheetHeight = if (posture.isTabletopPosture) {
        adaptiveSheetContentMaxHeight(isHyperOs = isHyperOs, isExpressive = isExpressive, hasDragHandle = true)
    } else {
        (posture.screenHeightDp * 0.88f).dp
    }

    if (!isHyperOs && !show) return

    val deviceModes = remember(supportedModes) {
        val switchableCore = listOf(AncMode.ANC, AncMode.NORMAL, AncMode.TRANSPARENCY)
        supportedModes.distinct().filter { it in switchableCore }
            .ifEmpty { switchableCore }
    }

    var orderedModes by remember(initialOrder, deviceModes, show) {
        val coreOrdered = initialOrder.modes.filter { it in deviceModes }
        val extras = deviceModes.filter { it !in coreOrdered }
        mutableStateOf(coreOrdered + extras)
    }

    var enabledModes by remember(initialEnabledModes, deviceModes, show) {
        val valid = initialEnabledModes.filter { it in deviceModes }.toSet()
        mutableStateOf(valid.ifEmpty { deviceModes.toSet() })
    }

    var masterEnabled by remember(initialMasterEnabled, show) {
        mutableStateOf(initialMasterEnabled)
    }

    var draggingMode by remember { mutableStateOf<AncMode?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    val rowHeightsPx = remember { mutableStateMapOf<AncMode, Int>() }

    val latestOrderedModes by rememberUpdatedState(orderedModes)
    val latestEnabledModes by rememberUpdatedState(enabledModes)
    val latestMasterEnabled by rememberUpdatedState(masterEnabled)
    val latestOnApply by rememberUpdatedState(onApply)

    fun modeLabel(mode: AncMode): Int = when (mode) {
        AncMode.ANC -> R.string.anc_anc
        AncMode.NORMAL -> R.string.anc_normal
        AncMode.TRANSPARENCY -> R.string.anc_transparency
        AncMode.WIND -> R.string.anc_wind
        AncMode.ADAPTIVE -> R.string.anc_adaptive
    }

    val sheetBody: @Composable () -> Unit = {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = maxSheetHeight)
                .verticalScroll(rememberScrollState(), enabled = draggingMode == null),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (!isHyperOs) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = if (isMonolith) {
                            stringResource(R.string.anc_button_settings_title).uppercase()
                        } else {
                            stringResource(R.string.anc_button_settings_title)
                        },
                        style = when {
                            isExpressive -> MaterialTheme.typography.headlineSmallEmphasized
                            isMonolith -> MaterialTheme.typography.headlineSmall.copy(
                                fontFamily = DotoDisplayFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 20.sp,
                                letterSpacing = 0.8.sp,
                            )
                            else -> MaterialTheme.typography.headlineSmall
                        },
                        color = if (isExpressive) MaterialTheme.colorScheme.onSurface else tokens.fgPrimary,
                    )
                    Text(
                        text = if (isMonolith) {
                            stringResource(R.string.anc_key_sorting_hint).uppercase()
                        } else {
                            stringResource(R.string.anc_key_sorting_hint)
                        },
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = if (isMonolith) JetBrainsMonoFamily else MaterialTheme.typography.bodySmall.fontFamily,
                        ),
                        color = if (isExpressive) MaterialTheme.colorScheme.onSurfaceVariant else tokens.fgSecondary,
                    )
                    if (!isExpressive) {
                        Spacer(modifier = Modifier.height(2.dp))
                        ThemedDivider()
                    }
                }
            } else {
                Text(
                    text = stringResource(R.string.anc_key_sorting_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.fgSecondary,
                )
            }

            // Master enable/disable switch matching the exact 4-theme card geometry below
            val onToggleMaster: (Boolean) -> Unit = { next ->
                masterEnabled = next
                onApply(AncSwitchOrder.fromModes(orderedModes), enabledModes, next)
            }
            if (isHyperOs) {
                MiuixCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = tokens.cardRadius,
                    insideMargin = PaddingValues(0.dp),
                    colors = MiuixCardDefaults.defaultColors(color = tokens.card),
                ) {
                    top.yukonga.miuix.kmp.extra.SuperSwitch(
                        checked = masterEnabled,
                        onCheckedChange = onToggleMaster,
                        title = stringResource(R.string.anc_cycle_master_toggle),
                        summary = stringResource(R.string.anc_cycle_master_sub),
                    )
                }
            } else {
                val masterShape = RoundedCornerShape(tokens.cardRadius)
                Surface(
                    onClick = { onToggleMaster(!masterEnabled) },
                    shape = masterShape,
                    color = if (isExpressive) MaterialTheme.colorScheme.surfaceContainer else tokens.card,
                    border = if (isExpressive) null else BorderStroke(if (isMonolith) 1.dp else 0.5.dp, tokens.border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(masterShape),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = if (isMonolith) {
                                    stringResource(R.string.anc_cycle_master_toggle).uppercase()
                                } else {
                                    stringResource(R.string.anc_cycle_master_toggle)
                                },
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = if (isMonolith) JetBrainsMonoFamily else MaterialTheme.typography.titleSmall.fontFamily,
                                ),
                                color = if (isExpressive) MaterialTheme.colorScheme.onSurface else tokens.fgPrimary,
                            )
                            Text(
                                text = stringResource(R.string.anc_cycle_master_sub),
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isExpressive) MaterialTheme.colorScheme.onSurfaceVariant else tokens.fgSecondary,
                            )
                        }
                        ExpressiveSwitch(checked = masterEnabled, onCheckedChange = onToggleMaster)
                    }
                }
            }

            val activeCycleLabels = orderedModes
                .filter { it in enabledModes }
                .map { stringResource(modeLabel(it)) }
            if (activeCycleLabels.isNotEmpty()) {
                val cycleBannerContent: @Composable () -> Unit = {
                    FlowRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        itemVerticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (isMonolith || isStudio) {
                                stringResource(R.string.anc_cycle_prefix).uppercase()
                            } else {
                                stringResource(R.string.anc_cycle_prefix)
                            },
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = if (isMonolith || isStudio) JetBrainsMonoFamily else MaterialTheme.typography.labelMedium.fontFamily,
                            ),
                            color = if (isExpressive) MaterialTheme.colorScheme.onPrimaryContainer else tokens.accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        activeCycleLabels.forEachIndexed { idx, modeText ->
                            if (idx > 0) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = null,
                                    tint = if (isExpressive) MaterialTheme.colorScheme.onPrimaryContainer else tokens.accent.copy(alpha = 0.85f),
                                    modifier = Modifier.size(13.dp),
                                )
                            }
                            Text(
                                text = if (isMonolith || isStudio) modeText.uppercase() else modeText,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = if (isMonolith || isStudio) JetBrainsMonoFamily else MaterialTheme.typography.labelMedium.fontFamily,
                                ),
                                color = if (isExpressive) MaterialTheme.colorScheme.onPrimaryContainer else tokens.accent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                if (isHyperOs) {
                    MiuixCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 14.dp,
                        insideMargin = PaddingValues(0.dp),
                        colors = MiuixCardDefaults.defaultColors(color = tokens.accentFill),
                    ) {
                        cycleBannerContent()
                    }
                } else {
                    Surface(
                        shape = if (isMonolith) RoundedCornerShape(10.dp) else RoundedCornerShape(12.dp),
                        color = when {
                            isExpressive -> MaterialTheme.colorScheme.primaryContainer
                            isMonolith -> tokens.card
                            else -> tokens.glass
                        },
                        border = when {
                            isMonolith -> BorderStroke(1.dp, tokens.accent)
                            isStudio -> BorderStroke(0.5.dp, tokens.accent.copy(alpha = 0.4f))
                            else -> null
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        cycleBannerContent()
                    }
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                orderedModes.forEachIndexed { index, mode ->
                    key(mode) {
                        val isEnabled = mode in enabledModes
                        val minActive = if (deviceModes.size <= 2) 1 else 2
                        val canDisable = !isEnabled || enabledModes.size > minActive
                        val isDragging = draggingMode == mode

                        val dragElevation by animateDpAsState(
                            targetValue = if (isDragging) 10.dp else 0.dp,
                            animationSpec = motion.fastSpatialSpec(),
                            label = "ancDragElev",
                        )
                        val dragBorder by animateColorAsState(
                            targetValue = if (isDragging) tokens.accent else tokens.border,
                            animationSpec = motion.fastEffectsSpec(),
                            label = "ancDragBorder",
                        )

                        val stepPx = ((rowHeightsPx[mode] ?: 168) + spacingPx).coerceAtLeast(100f)
                        val targetTranslationY = if (isDragging) {
                            val minY = -index * stepPx
                            val maxY = (orderedModes.lastIndex - index) * stepPx
                            dragOffsetY.coerceIn(minY, maxY)
                        } else {
                            0f
                        }
                        val animatedTranslationY by animateFloatAsState(
                            targetValue = targetTranslationY,
                            animationSpec = motion.fastSpatialSpec(),
                            label = "ancRowSnapY",
                        )

                        val rowShape = when {
                            isHyperOs -> miuixShape(tokens.cardRadius)
                            isMonolith -> RoundedCornerShape(10.dp)
                            isStudio -> RoundedCornerShape(12.dp)
                            else -> MaterialTheme.shapes.extraLarge
                        }
                        val badgeShape = when {
                            isHyperOs -> miuixShape(8.dp)
                            isMonolith -> RoundedCornerShape(6.dp)
                            isStudio -> RoundedCornerShape(8.dp)
                            else -> CircleShape
                        }

                        val rowInner: @Composable () -> Unit = {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                val handleShape = if (isHyperOs) miuixShape(10.dp) else RoundedCornerShape(8.dp)
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(handleShape)
                                        .background(
                                            when {
                                                isExpressive -> {
                                                    if (isDragging) MaterialTheme.colorScheme.primaryContainer
                                                    else MaterialTheme.colorScheme.surfaceContainerHigh
                                                }
                                                isMonolith -> {
                                                    if (isDragging) tokens.accent else Color.Transparent
                                                }
                                                isStudio -> {
                                                    if (isDragging) tokens.glass else tokens.track.copy(alpha = 0.65f)
                                                }
                                                else -> {
                                                    if (isDragging) tokens.accentFill else tokens.track.copy(alpha = 0.65f)
                                                }
                                            },
                                        )
                                        .then(
                                            when {
                                                isMonolith -> Modifier.border(
                                                    width = 1.dp,
                                                    color = if (isDragging) tokens.accent else tokens.border,
                                                    shape = handleShape,
                                                )
                                                isStudio -> Modifier.border(
                                                    width = 0.5.dp,
                                                    color = if (isDragging) tokens.accent.copy(alpha = 0.55f) else tokens.border,
                                                    shape = handleShape,
                                                )
                                                else -> Modifier
                                            },
                                        )
                                        .pointerInput(mode) {
                                            awaitEachGesture {
                                                val down = awaitFirstDown(requireUnconsumed = false)
                                                down.consume()
                                                draggingMode = mode
                                                dragOffsetY = 0f
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                var orderChangedDuringDrag = false
                                                try {
                                                    while (true) {
                                                        val event = awaitPointerEvent()
                                                        val change = event.changes.firstOrNull { it.id == down.id }
                                                            ?: event.changes.firstOrNull()
                                                            ?: break
                                                        if (!change.pressed) {
                                                            change.consume()
                                                            break
                                                        }
                                                        val dy = change.positionChange().y
                                                        if (dy != 0f) {
                                                            change.consume()
                                                            dragOffsetY += dy
                                                            val currentList = latestOrderedModes
                                                            val curIdx = currentList.indexOf(mode)
                                                            if (curIdx >= 0) {
                                                                val neighbor = if (dragOffsetY > 0f) {
                                                                    currentList.getOrNull(curIdx + 1)
                                                                } else {
                                                                    currentList.getOrNull(curIdx - 1)
                                                                }
                                                                val sPx = ((rowHeightsPx[neighbor] ?: rowHeightsPx[mode] ?: 168) + spacingPx).coerceAtLeast(100f)
                                                                if (dragOffsetY > sPx * 0.5f && curIdx < currentList.lastIndex) {
                                                                    val mutable = currentList.toMutableList()
                                                                    val moved = mutable.removeAt(curIdx)
                                                                    mutable.add(curIdx + 1, moved)
                                                                    orderedModes = mutable
                                                                    orderChangedDuringDrag = true
                                                                    dragOffsetY -= sPx
                                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                                } else if (dragOffsetY < -sPx * 0.5f && curIdx > 0) {
                                                                    val mutable = currentList.toMutableList()
                                                                    val moved = mutable.removeAt(curIdx)
                                                                    mutable.add(curIdx - 1, moved)
                                                                    orderedModes = mutable
                                                                    orderChangedDuringDrag = true
                                                                    dragOffsetY += sPx
                                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                                }
                                                            }
                                                        }
                                                    }
                                                } finally {
                                                    draggingMode = null
                                                    dragOffsetY = 0f
                                                    if (orderChangedDuringDrag) {
                                                        latestOnApply(
                                                            AncSwitchOrder.fromModes(latestOrderedModes),
                                                            latestEnabledModes,
                                                            latestMasterEnabled,
                                                        )
                                                    }
                                                }
                                            }
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DragHandle,
                                        contentDescription = stringResource(R.string.anc_key_sorting_title),
                                        tint = when {
                                            isExpressive -> {
                                                if (isDragging) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                                            }
                                            isMonolith -> {
                                                if (isDragging) Color.White else tokens.fgSecondary
                                            }
                                            else -> {
                                                if (isDragging) tokens.accent else tokens.fgSecondary
                                            }
                                        },
                                        modifier = Modifier.size(20.dp),
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(badgeShape)
                                        .background(
                                            when {
                                                isExpressive -> {
                                                    if (isEnabled) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh
                                                }
                                                isMonolith -> {
                                                    if (isEnabled) Color(0xFFD71921) else Color.Transparent
                                                }
                                                isStudio -> {
                                                    if (isEnabled) tokens.glass else tokens.track
                                                }
                                                else -> {
                                                    if (isEnabled) tokens.accentFill else tokens.track
                                                }
                                            },
                                        )
                                        .then(
                                            when {
                                                isMonolith -> Modifier.border(
                                                    width = 1.dp,
                                                    color = if (isEnabled) tokens.accent else tokens.border,
                                                    shape = badgeShape,
                                                )
                                                isStudio -> Modifier.border(
                                                    width = 0.5.dp,
                                                    color = if (isEnabled) tokens.accent.copy(alpha = 0.45f) else tokens.border,
                                                    shape = badgeShape,
                                                )
                                                else -> Modifier
                                            },
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = if (isMonolith || isStudio) "0${index + 1}" else "${index + 1}",
                                        style = when {
                                            isExpressive -> MaterialTheme.typography.labelMediumEmphasized
                                            isMonolith -> MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = JetBrainsMonoFamily,
                                                fontSize = 11.sp,
                                            )
                                            isStudio -> MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = JetBrainsMonoFamily,
                                                fontSize = 12.sp,
                                            )
                                            else -> MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp,
                                            )
                                        },
                                        color = when {
                                            isExpressive -> {
                                                if (isEnabled) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                                            }
                                            isMonolith -> {
                                                if (isEnabled) Color.White else tokens.fgMuted
                                            }
                                            else -> {
                                                if (isEnabled) tokens.accent else tokens.fgMuted
                                            }
                                        },
                                    )
                                }

                                Text(
                                    text = if (isMonolith) {
                                        stringResource(modeLabel(mode)).uppercase()
                                    } else {
                                        stringResource(modeLabel(mode))
                                    },
                                    style = when {
                                        isExpressive -> if (isEnabled) MaterialTheme.typography.titleSmallEmphasized else MaterialTheme.typography.titleSmall
                                        isMonolith -> MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily)
                                        else -> MaterialTheme.typography.titleSmall
                                    },
                                    color = if (isExpressive) {
                                        if (isEnabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                                    } else {
                                        if (isEnabled) tokens.fgPrimary else tokens.fgMuted
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )

                                val onToggleMode: (Boolean) -> Unit = { next ->
                                    val updated = if (next) {
                                        enabledModes + mode
                                    } else if (enabledModes.size > minActive) {
                                        enabledModes - mode
                                    } else {
                                        enabledModes
                                    }
                                    if (updated != enabledModes) {
                                        enabledModes = updated
                                        onApply(AncSwitchOrder.fromModes(orderedModes), updated, masterEnabled)
                                    }
                                }

                                if (isHyperOs) {
                                    MiuixSwitch(
                                        checked = isEnabled,
                                        enabled = canDisable,
                                        onCheckedChange = onToggleMode,
                                    )
                                } else {
                                    ExpressiveSwitch(
                                        checked = isEnabled,
                                        enabled = canDisable,
                                        onCheckedChange = onToggleMode,
                                    )
                                }
                            }
                        }

                        if (isHyperOs) {
                            MiuixCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .zIndex(if (isDragging) 10f else 0f)
                                    .onSizeChanged { sz ->
                                        if (sz.height > 0) rowHeightsPx[mode] = sz.height
                                    }
                                    .graphicsLayer {
                                        translationY = if (isDragging) targetTranslationY else animatedTranslationY
                                        clip = false
                                    }
                                    .then(
                                        if (isDragging) Modifier.border(1.5.dp, tokens.accent, rowShape)
                                        else Modifier,
                                    ),
                                cornerRadius = tokens.cardRadius,
                                insideMargin = PaddingValues(0.dp),
                                colors = MiuixCardDefaults.defaultColors(
                                    color = if (isDragging) tokens.cardElevated else tokens.card,
                                ),
                            ) {
                                rowInner()
                            }
                        } else {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .zIndex(if (isDragging) 10f else 0f)
                                    .onSizeChanged { sz ->
                                        if (sz.height > 0) rowHeightsPx[mode] = sz.height
                                    }
                                    .graphicsLayer {
                                        translationY = if (isDragging) targetTranslationY else animatedTranslationY
                                        clip = false
                                    },
                                shape = rowShape,
                                color = if (isExpressive) {
                                    if (isDragging) MaterialTheme.colorScheme.surfaceContainerHighest
                                    else MaterialTheme.colorScheme.surfaceContainer
                                } else {
                                    tokens.card
                                },
                                shadowElevation = dragElevation,
                                border = when {
                                    isDragging && isExpressive -> BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                                    isDragging -> BorderStroke(1.5.dp, dragBorder)
                                    isExpressive -> null
                                    else -> BorderStroke(if (isMonolith) 1.dp else 0.5.dp, dragBorder)
                                },
                            ) {
                                rowInner()
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    if (isHyperOs) {
        WindowBottomSheet(
            show = show,
            title = stringResource(R.string.anc_button_settings_title),
            sheetMaxWidth = posture.adaptiveSheetMaxWidth(600.dp),
            onDismissRequest = onDismiss,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = posture.adaptiveSheetMaxWidth(600.dp))
                    .imePadding(),
            ) {
                sheetBody()
            }
        }
    } else {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = onDismiss,
            modifier = adaptiveModalSheetModifier(),
            sheetState = sheetState,
            sheetMaxWidth = posture.adaptiveSheetMaxWidth(600.dp),
            sheetGesturesEnabled = draggingMode == null,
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
                sheetBody()
            }
        }
    }
}
