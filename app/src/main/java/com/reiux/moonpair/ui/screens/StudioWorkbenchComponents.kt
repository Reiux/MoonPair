package com.reiux.moonpair.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.reiux.moonpair.R
import com.reiux.moonpair.bluetooth.DspHardwareContract
import com.reiux.moonpair.bluetooth.StudioCompareSlot
import com.reiux.moonpair.bluetooth.StudioHeadroomReport
import com.reiux.moonpair.bluetooth.StudioWorkbenchState
import com.reiux.moonpair.prefs.AppThemeStyle
import com.reiux.moonpair.ui.components.ThemedCard
import com.reiux.moonpair.ui.components.ThemedDivider
import com.reiux.moonpair.ui.components.ThemedPrimaryButton
import com.reiux.moonpair.ui.components.ThemedSegmentedOptions
import com.reiux.moonpair.ui.components.ThemedSheetDragHandle
import com.reiux.moonpair.ui.components.ThemedSlider
import com.reiux.moonpair.ui.theme.ApplyDeskModeDialogGravity
import com.reiux.moonpair.ui.theme.DeskAwareWindowDialog
import com.reiux.moonpair.ui.theme.DotoDisplayFamily
import com.reiux.moonpair.ui.theme.EdgeToEdgeDialogProperties
import com.reiux.moonpair.ui.theme.JetBrainsMonoFamily
import com.reiux.moonpair.ui.theme.LocalWindowPosture
import com.reiux.moonpair.ui.theme.MoondropDesign
import com.reiux.moonpair.ui.theme.adaptiveAlertDialogBodyMaxHeight
import com.reiux.moonpair.ui.theme.adaptiveEdgeToEdgeDialogModifier
import com.reiux.moonpair.ui.theme.adaptiveModalSheetModifier
import com.reiux.moonpair.ui.theme.adaptiveSheetContentMaxHeight
import com.reiux.moonpair.ui.theme.adaptiveSheetWindowInsets
import top.yukonga.miuix.kmp.basic.ButtonDefaults as MiuixButtonDefaults
import top.yukonga.miuix.kmp.basic.Card as MiuixCard
import top.yukonga.miuix.kmp.basic.CardDefaults as MiuixCardDefaults
import top.yukonga.miuix.kmp.basic.TextButton as MiuixTextButton
import top.yukonga.miuix.kmp.extra.SuperArrow
import top.yukonga.miuix.kmp.extra.WindowBottomSheet
import top.yukonga.miuix.kmp.theme.miuixShape
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Compact 28dp inline A | B | Off segmented pill tucked directly inside the FR Graph card header
 * so switching comparisons costs zero extra vertical height on the Sound Studio canvas.
 */
@Composable
internal fun CompactGraphComparePill(
    activeSlot: StudioCompareSlot,
    onSelectSlot: (StudioCompareSlot) -> Unit,
    modifier: Modifier = Modifier,
) {
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens
    val outerShape = when (style) {
        AppThemeStyle.EXPRESSIVE -> CircleShape
        AppThemeStyle.HYPEROS -> miuixShape(8.dp)
        AppThemeStyle.STUDIO -> RoundedCornerShape(7.dp)
        AppThemeStyle.MONOLITH -> RoundedCornerShape(4.dp)
    }
    val innerShape = when (style) {
        AppThemeStyle.EXPRESSIVE -> CircleShape
        AppThemeStyle.HYPEROS -> miuixShape(6.dp)
        AppThemeStyle.STUDIO -> RoundedCornerShape(5.dp)
        AppThemeStyle.MONOLITH -> RoundedCornerShape(3.dp)
    }
    val trackBg = if (style == AppThemeStyle.EXPRESSIVE) {
        MaterialTheme.colorScheme.surfaceContainerHighest
    } else {
        tokens.track
    }
    val outerBorder = when (style) {
        AppThemeStyle.EXPRESSIVE, AppThemeStyle.HYPEROS -> null
        AppThemeStyle.STUDIO -> BorderStroke(0.5.dp, tokens.border)
        AppThemeStyle.MONOLITH -> BorderStroke(1.dp, tokens.border)
    }
    val labelStyle = MaterialTheme.typography.labelSmall.copy(
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        fontFamily = if (style == AppThemeStyle.STUDIO || style == AppThemeStyle.MONOLITH) {
            tokens.monoFont
        } else {
            MaterialTheme.typography.labelSmall.fontFamily
        },
    )

    val items = listOf(
        StudioCompareSlot.A to stringResource(R.string.studio_slot_a),
        StudioCompareSlot.B to stringResource(R.string.studio_slot_b),
        StudioCompareSlot.BYPASS to stringResource(R.string.studio_slot_off),
    )

    Row(
        modifier = modifier
            .height(30.dp)
            .clip(outerShape)
            .background(trackBg)
            .then(if (outerBorder != null) Modifier.border(outerBorder, outerShape) else Modifier)
            .padding(2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        items.forEach { (slot, label) ->
            val selected = activeSlot == slot
            val bg = when {
                selected && style == AppThemeStyle.EXPRESSIVE -> MaterialTheme.colorScheme.primary
                selected -> tokens.accent
                else -> Color.Transparent
            }
            val fg = when {
                selected && style == AppThemeStyle.EXPRESSIVE -> MaterialTheme.colorScheme.onPrimary
                selected -> tokens.accentOn
                style == AppThemeStyle.EXPRESSIVE -> MaterialTheme.colorScheme.onSurfaceVariant
                else -> tokens.fgSecondary
            }
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .clip(innerShape)
                    .background(bg)
                    .clickable { onSelectSlot(slot) }
                    .padding(horizontal = if (slot == StudioCompareSlot.BYPASS) 8.dp else 9.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (style == AppThemeStyle.MONOLITH) label.uppercase() else label,
                    style = labelStyle,
                    color = fg,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}

/**
 * Clean 4-theme + Desk Mode Studio Tools bottom sheet holding secondary audiophile controls
 * (History, Copy A<->B, Reset flat, Preamp trim, Import/Export, Guide)
 * so the main tuning canvas stays calm and uncluttered.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun StudioToolsSheet(
    show: Boolean,
    workbench: StudioWorkbenchState,
    contract: DspHardwareContract,
    headroomReport: StudioHeadroomReport,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onCopyOtherSlot: () -> Unit,
    onResetFlat: () -> Unit,
    onOpenPreamp: () -> Unit,
    onOpenImportExport: () -> Unit,
    onOpenHelp: () -> Unit,
    onDismiss: () -> Unit,
) {
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens
    val posture = LocalWindowPosture.current
    val isHyperOs = style == AppThemeStyle.HYPEROS
    val isExpressive = style == AppThemeStyle.EXPRESSIVE
    val isMonolith = style == AppThemeStyle.MONOLITH
    val isStudio = style == AppThemeStyle.STUDIO

    if (!isHyperOs && !show) return

    val maxSheetHeight = if (posture.isTabletopPosture) {
        adaptiveSheetContentMaxHeight(isHyperOs = isHyperOs, isExpressive = isExpressive, hasDragHandle = true)
    } else {
        (posture.screenHeightDp * 0.84f).dp
    }

    val copyLabel = if (workbench.activeSlot == StudioCompareSlot.A) {
        stringResource(R.string.studio_copy_to_b)
    } else {
        stringResource(R.string.studio_copy_to_a)
    }
    val preampSummary = if (!contract.supportsPreamp) {
        stringResource(R.string.studio_no_hw_preamp_subtitle, contract.bandCount)
    } else {
        val dbStr = String.format(Locale.US, "%+.1f dB", headroomReport.appliedPreampDb)
        when {
            headroomReport.isClipping -> stringResource(R.string.studio_preamp_clipping, dbStr)
            workbench.manualPreampEnabled -> stringResource(R.string.studio_preamp_manual, dbStr)
            else -> stringResource(R.string.studio_preamp_auto, dbStr)
        }
    }

    val body: @Composable () -> Unit = {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = maxSheetHeight)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (!isHyperOs) {
                Text(
                    text = if (isMonolith) {
                        stringResource(R.string.studio_tools_title).uppercase()
                    } else {
                        stringResource(R.string.studio_tools_title)
                    },
                    style = if (isMonolith) {
                        MaterialTheme.typography.headlineSmall.copy(fontFamily = DotoDisplayFamily, fontWeight = FontWeight.Bold)
                    } else {
                        MaterialTheme.typography.headlineSmall
                    },
                    color = tokens.fgPrimary,
                )
            }

            // Section 1: History & A/B actions (2x2 symmetrical grid)
            Text(
                text = if (isMonolith) stringResource(R.string.studio_tools_history).uppercase() else stringResource(R.string.studio_tools_history),
                style = MaterialTheme.typography.labelLarge,
                color = if (isExpressive) MaterialTheme.colorScheme.primary else tokens.accent,
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    StudioToolActionTile(
                        icon = Icons.AutoMirrored.Rounded.Undo,
                        label = stringResource(R.string.studio_undo),
                        enabled = workbench.canUndo,
                        onClick = onUndo,
                        modifier = Modifier.weight(1f),
                    )
                    StudioToolActionTile(
                        icon = Icons.AutoMirrored.Rounded.Redo,
                        label = stringResource(R.string.studio_redo),
                        enabled = workbench.canRedo,
                        onClick = onRedo,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    StudioToolActionTile(
                        icon = Icons.Rounded.ContentCopy,
                        label = copyLabel,
                        enabled = workbench.activeSlot != StudioCompareSlot.BYPASS,
                        onClick = { onCopyOtherSlot(); onDismiss() },
                        modifier = Modifier.weight(1f),
                    )
                    StudioToolActionTile(
                        icon = Icons.Rounded.Refresh,
                        label = stringResource(R.string.studio_reset_flat),
                        enabled = true,
                        onClick = { onResetFlat(); onDismiss() },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Section 2: Headroom, Import/Export, Guide
            Text(
                text = if (isMonolith) stringResource(R.string.studio_tools_files).uppercase() else stringResource(R.string.studio_tools_files),
                style = MaterialTheme.typography.labelLarge,
                color = if (isExpressive) MaterialTheme.colorScheme.primary else tokens.accent,
            )
            if (isHyperOs) {
                MiuixCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = tokens.cardRadius,
                    insideMargin = PaddingValues(0.dp),
                    colors = MiuixCardDefaults.defaultColors(color = tokens.card),
                ) {
                    if (contract.supportsPreamp) {
                        SuperArrow(
                            title = stringResource(R.string.studio_preamp_dialog_title),
                            summary = preampSummary,
                            onClick = { onDismiss(); onOpenPreamp() },
                        )
                    }
                    SuperArrow(
                        title = stringResource(R.string.cd_import_export_eq),
                        onClick = { onDismiss(); onOpenImportExport() },
                    )
                    SuperArrow(
                        title = stringResource(R.string.cd_sound_studio_guide),
                        onClick = { onDismiss(); onOpenHelp() },
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (contract.supportsPreamp) {
                        StudioToolRowButton(
                            icon = Icons.Rounded.Tune,
                            title = stringResource(R.string.studio_preamp_dialog_title),
                            subtitle = preampSummary,
                            accentWarning = headroomReport.isClipping,
                            onClick = { onDismiss(); onOpenPreamp() },
                        )
                    }
                    StudioToolRowButton(
                        icon = Icons.Rounded.FileOpen,
                        title = stringResource(R.string.cd_import_export_eq),
                        subtitle = null,
                        onClick = { onDismiss(); onOpenImportExport() },
                    )
                    StudioToolRowButton(
                        icon = Icons.AutoMirrored.Rounded.HelpOutline,
                        title = stringResource(R.string.cd_sound_studio_guide),
                        subtitle = null,
                        onClick = { onDismiss(); onOpenHelp() },
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }
    }

    if (isHyperOs) {
        WindowBottomSheet(
            show = show,
            title = stringResource(R.string.studio_tools_title),
            sheetMaxWidth = posture.adaptiveSheetMaxWidth(560.dp),
            onDismissRequest = onDismiss,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = posture.adaptiveSheetMaxWidth(560.dp))
                    .imePadding(),
            ) { body() }
        }
    } else {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = onDismiss,
            modifier = adaptiveModalSheetModifier(),
            sheetState = sheetState,
            sheetMaxWidth = posture.adaptiveSheetMaxWidth(560.dp),
            contentWindowInsets = { adaptiveSheetWindowInsets(560) },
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
                body()
            }
        }
    }
}

@Composable
private fun StudioToolActionTile(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens
    val shape = when (style) {
        AppThemeStyle.EXPRESSIVE -> RoundedCornerShape(14.dp)
        AppThemeStyle.HYPEROS -> miuixShape(12.dp)
        AppThemeStyle.STUDIO -> RoundedCornerShape(10.dp)
        AppThemeStyle.MONOLITH -> RoundedCornerShape(6.dp)
    }
    val bg = if (style == AppThemeStyle.EXPRESSIVE) {
        MaterialTheme.colorScheme.surfaceContainerHigh
    } else {
        tokens.track
    }
    val border = when (style) {
        AppThemeStyle.EXPRESSIVE, AppThemeStyle.HYPEROS -> null
        AppThemeStyle.STUDIO -> BorderStroke(0.5.dp, tokens.border)
        AppThemeStyle.MONOLITH -> BorderStroke(1.dp, tokens.border)
    }
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = shape,
        color = bg,
        border = border,
        modifier = modifier
            .height(44.dp)
            .clip(shape)
            .alpha(if (enabled) 1f else 0.42f),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tokens.fgPrimary,
                modifier = Modifier.size(17.dp),
            )
            Text(
                text = if (style == AppThemeStyle.MONOLITH) label.uppercase() else label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = if (style == AppThemeStyle.MONOLITH) JetBrainsMonoFamily else MaterialTheme.typography.labelLarge.fontFamily,
                ),
                color = tokens.fgPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun StudioToolRowButton(
    icon: ImageVector,
    title: String,
    subtitle: String?,
    accentWarning: Boolean = false,
    onClick: () -> Unit,
) {
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens
    val shape = when (style) {
        AppThemeStyle.EXPRESSIVE -> RoundedCornerShape(16.dp)
        AppThemeStyle.HYPEROS -> miuixShape(14.dp)
        AppThemeStyle.STUDIO -> RoundedCornerShape(12.dp)
        AppThemeStyle.MONOLITH -> RoundedCornerShape(8.dp)
    }
    val bg = if (style == AppThemeStyle.EXPRESSIVE) {
        MaterialTheme.colorScheme.surfaceContainerHigh
    } else {
        tokens.card
    }
    val border = when (style) {
        AppThemeStyle.EXPRESSIVE, AppThemeStyle.HYPEROS -> null
        AppThemeStyle.STUDIO -> BorderStroke(0.5.dp, tokens.border)
        AppThemeStyle.MONOLITH -> BorderStroke(1.dp, tokens.border)
    }
    Surface(
        onClick = onClick,
        shape = shape,
        color = bg,
        border = border,
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (accentWarning) Color(0xFFD71921) else tokens.accent,
                modifier = Modifier.size(20.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (style == AppThemeStyle.MONOLITH) title.uppercase() else title,
                    style = MaterialTheme.typography.titleSmall,
                    color = tokens.fgPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (accentWarning) Color(0xFFD71921) else tokens.fgSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun StudioPreampHeadroomDialog(
    show: Boolean,
    manualEnabled: Boolean,
    manualPreampDb: Float,
    headroomReport: StudioHeadroomReport,
    onToggleManual: (Boolean) -> Unit,
    onChangeManualDb: (Float) -> Unit,
    onDismiss: () -> Unit,
) {
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens
    val title = stringResource(R.string.studio_preamp_dialog_title)

    val bodyContent: @Composable () -> Unit = {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = adaptiveAlertDialogBodyMaxHeight(hasIcon = false))
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            ThemedSegmentedOptions(
                options = listOf(
                    stringResource(R.string.studio_preamp_auto_mode),
                    stringResource(R.string.studio_preamp_manual_mode),
                ),
                selectedIndex = if (manualEnabled) 1 else 0,
                onSelect = { idx -> onToggleManual(idx == 1) },
            )

            val displayDb = if (manualEnabled) manualPreampDb else headroomReport.recommendedPreampDb
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.studio_preamp_dialog_title),
                    style = MaterialTheme.typography.labelLarge,
                    color = tokens.fgSecondary,
                )
                Text(
                    text = String.format(Locale.US, "%+.1f dB", displayDb),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = if (headroomReport.isClipping) MaterialTheme.colorScheme.error else tokens.fgPrimary,
                )
            }

            if (manualEnabled) {
                ThemedSlider(
                    value = manualPreampDb.coerceIn(-12f, 0f),
                    onValueChange = { v ->
                        val q = (v * 10f).roundToInt() / 10f
                        onChangeManualDb(q.coerceIn(-12f, 0f))
                    },
                    valueRange = -12f..0f,
                    valueLabel = { v -> String.format(Locale.US, "%+.1f dB", v) },
                )
            }

            if (headroomReport.isClipping) {
                val clipColor = if (tokens.isDark) Color(0xFFFF6B70) else MaterialTheme.colorScheme.error
                val warnShape = RoundedCornerShape(10.dp)
                Surface(
                    shape = warnShape,
                    color = clipColor.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, clipColor.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Warning,
                            contentDescription = null,
                            tint = clipColor,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = stringResource(
                                R.string.studio_preamp_clipping_warn,
                                String.format(Locale.US, "+%.1f dB", headroomReport.peakBoostDb),
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = clipColor,
                        )
                    }
                }
            }
        }
    }

    if (style == AppThemeStyle.HYPEROS) {
        DeskAwareWindowDialog(
            show = show,
            title = title,
            onDismissRequest = onDismiss,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                bodyContent()
                MiuixTextButton(
                    text = stringResource(R.string.action_done),
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    colors = MiuixButtonDefaults.textButtonColorsPrimary(),
                )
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
            title = {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = tokens.fgPrimary,
                )
            },
            text = {
                ApplyDeskModeDialogGravity()
                bodyContent()
            },
            confirmButton = {
                Button(
                    onClick = onDismiss,
                    shapes = ButtonDefaults.shapes(),
                ) {
                    Text(stringResource(R.string.action_done))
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
                shape = RoundedCornerShape(tokens.cardRadius),
                color = tokens.cardElevated,
                border = BorderStroke(if (isMonolith) 1.dp else 0.75.dp, tokens.border),
                tonalElevation = 0.dp,
                shadowElevation = 0.dp,
                modifier = adaptiveEdgeToEdgeDialogModifier(maxWidth = 460.dp),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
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
                    )
                    ThemedDivider()
                    bodyContent()
                    ThemedPrimaryButton(
                        text = stringResource(R.string.action_done),
                        onClick = onDismiss,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}
