package com.reiux.moonpair.ui.screens

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.os.PersistableBundle
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.BluetoothSearching
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.reiux.moonpair.BuildConfig
import com.reiux.moonpair.R
import com.reiux.moonpair.bluetooth.MoondropDeviceState
import com.reiux.moonpair.bluetooth.MoondropProtocolClient
import com.reiux.moonpair.prefs.AppPreferences
import com.reiux.moonpair.prefs.AppSettings
import com.reiux.moonpair.prefs.AppThemeStyle
import com.reiux.moonpair.ui.components.AppThemeBackdrop
import com.reiux.moonpair.ui.components.ExpressiveSwitch
import com.reiux.moonpair.ui.components.ThemedCard
import com.reiux.moonpair.ui.components.ThemedDivider
import com.reiux.moonpair.ui.components.ThemedPrimaryButton
import com.reiux.moonpair.ui.components.ThemedSecondaryButton
import com.reiux.moonpair.ui.components.ThemedSectionHeader
import com.reiux.moonpair.ui.components.ThemedSubScreenTopBar
import com.reiux.moonpair.ui.components.hyperOsScrollPhysics
import com.reiux.moonpair.ui.theme.ApplyDeskModeDialogGravity
import com.reiux.moonpair.ui.theme.DeskAwareWindowDialog
import com.reiux.moonpair.ui.theme.EdgeToEdgeDialogProperties
import com.reiux.moonpair.ui.theme.adaptiveEdgeToEdgeDialogModifier
import com.reiux.moonpair.ui.theme.DotoDisplayFamily
import com.reiux.moonpair.ui.theme.JetBrainsMonoFamily
import com.reiux.moonpair.ui.theme.LocalWindowPosture
import com.reiux.moonpair.ui.theme.MoondropDesign
import com.reiux.moonpair.ui.theme.PlusJakartaSansFamily
import com.reiux.moonpair.ui.theme.adaptiveAlertDialogBodyMaxHeight
import com.reiux.moonpair.ui.theme.rememberDeskTopStageSpec
import top.yukonga.miuix.kmp.basic.ButtonDefaults as MiuixButtonDefaults
import top.yukonga.miuix.kmp.basic.IconButton as MiuixIconButton
import top.yukonga.miuix.kmp.basic.TextButton as MiuixTextButton
import top.yukonga.miuix.kmp.basic.TextField as MiuixTextField
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.extra.SuperArrow
import top.yukonga.miuix.kmp.extra.SuperSwitch
import top.yukonga.miuix.kmp.extra.WindowDropdown
import top.yukonga.miuix.kmp.theme.miuixShape

private val DIAGNOSTICS_MAC_REGEX = Regex("([0-9A-Fa-f]{2}:){5}[0-9A-Fa-f]{2}")
private val DIAGNOSTICS_SERIAL_REGEX = Regex("serial=[^,\\s\\]]+", RegexOption.IGNORE_CASE)

private fun redactDiagnosticsLine(line: String): String {
    if (com.reiux.moonpair.BuildConfig.DEBUG) return line
    return line
        .replace(DIAGNOSTICS_MAC_REGEX, "**:**:**:**:**:**")
        .replace(DIAGNOSTICS_SERIAL_REGEX, "serial=[redacted]")
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AdvancedSettingsScreen(
    state: MoondropDeviceState,
    settings: AppSettings,
    onUpdateAncMap: (List<Int>) -> Unit,
    onToggleForceShowWind: (Boolean) -> Unit,
    onUpdateGainMap: (List<Int>) -> Unit,
    onUpdateSpatialLabel: (Int, String) -> Unit,
    onToggleSimulateOtherEarbuds: (Boolean) -> Unit,
    onToggleSimulateOfficialUsbDacs: (Boolean) -> Unit,
    onToggleSimulateNoDevices: (Boolean) -> Unit,
    onResetAllMappings: () -> Unit,
    onBack: () -> Unit,
) {
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens
    val posture = LocalWindowPosture.current
    val isExpressive = style == AppThemeStyle.EXPRESSIVE
    val isHyperOs = style == AppThemeStyle.HYPEROS
    val isMonolith = style == AppThemeStyle.MONOLITH
    val dialogShape = when (style) {
        AppThemeStyle.EXPRESSIVE -> MaterialTheme.shapes.extraLarge
        AppThemeStyle.HYPEROS -> miuixShape(24.dp)
        AppThemeStyle.STUDIO, AppThemeStyle.MONOLITH -> RoundedCornerShape(tokens.cardRadius)
    }
    val innerItemShape = when (style) {
        AppThemeStyle.EXPRESSIVE -> MaterialTheme.shapes.medium
        AppThemeStyle.HYPEROS -> miuixShape(tokens.innerRadius)
        AppThemeStyle.STUDIO, AppThemeStyle.MONOLITH -> RoundedCornerShape(tokens.innerRadius)
    }

    val topShape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomStart = 8.dp, bottomEnd = 8.dp)
    val midShape = RoundedCornerShape(8.dp)
    val botShape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = 24.dp, bottomEnd = 24.dp)

    val effectiveAnc = remember(settings.customAncMapEnabled, settings.customAncMap, state.activeProfileName) {
        MoondropProtocolClient.getEffectiveAncList4()
    }
    val effectiveGain = remember(settings.customGainMap, state.activeProfileName) {
        MoondropProtocolClient.getEffectiveGainList3()
    }

    val context = LocalContext.current
    var showResetConfirm by rememberSaveable { mutableStateOf(false) }
    var editingTrackIdx by rememberSaveable { mutableIntStateOf(-1) }
    var lastEditingTrackIdx by rememberSaveable { mutableIntStateOf(0) }
    if (editingTrackIdx in 0..2) {
        lastEditingTrackIdx = editingTrackIdx
    }
    var editingTrackText by rememberSaveable { mutableStateOf("") }
    var expandAncOverrides by rememberSaveable { mutableStateOf(false) }
    var expandGainOverrides by rememberSaveable { mutableStateOf(false) }
    var expandSpatialOverrides by rememberSaveable { mutableStateOf(false) }
    var showLogs by rememberSaveable { mutableStateOf(false) }
    var simulatorExpanded by rememberSaveable { mutableStateOf(false) }
    var quickSettingsExpanded by rememberSaveable { mutableStateOf(false) }
    val hasCustomOverrides = settings.customAncMapEnabled ||
        settings.customGainMap != null ||
        settings.forceShowWindToggle

    if (isHyperOs) {
        DeskAwareWindowDialog(
            show = showResetConfirm,
            title = stringResource(R.string.adv_reset_dialog_title),
            summary = stringResource(R.string.adv_reset_dialog_body),
            onDismissRequest = { showResetConfirm = false },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = posture.adaptiveDialogMaxHeight())
                    .verticalScroll(rememberScrollState())
                    .imePadding(),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    MiuixTextButton(
                        text = stringResource(R.string.action_cancel),
                        onClick = { showResetConfirm = false },
                        colors = MiuixButtonDefaults.textButtonColors(),
                        modifier = Modifier.weight(1f),
                    )
                    MiuixTextButton(
                        text = stringResource(R.string.action_reset),
                        onClick = {
                            onResetAllMappings()
                            showResetConfirm = false
                        },
                        colors = MiuixButtonDefaults.textButtonColorsPrimary(),
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    } else if (isExpressive && showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            properties = EdgeToEdgeDialogProperties,
            modifier = adaptiveEdgeToEdgeDialogModifier(maxWidth = 460.dp),
            shape = dialogShape,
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
                    text = stringResource(R.string.adv_reset_dialog_title),
                    style = MaterialTheme.typography.headlineSmallEmphasized,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            },
            text = {
                ApplyDeskModeDialogGravity()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = adaptiveAlertDialogBodyMaxHeight(hasIcon = false))
                        .verticalScroll(rememberScrollState()),
                ) {
                    Text(
                        text = stringResource(R.string.adv_reset_dialog_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            dismissButton = {
                FilledTonalButton(
                    onClick = { showResetConfirm = false },
                    shapes = ButtonDefaults.shapes(),
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onResetAllMappings()
                        showResetConfirm = false
                    },
                    shapes = ButtonDefaults.shapes(),
                ) {
                    Text(stringResource(R.string.action_reset))
                }
            },
        )
    } else if (showResetConfirm) {
        Dialog(
            onDismissRequest = { showResetConfirm = false },
            properties = EdgeToEdgeDialogProperties,
        ) {
            ApplyDeskModeDialogGravity()
            Surface(
                shape = dialogShape,
                color = tokens.cardElevated,
                border = BorderStroke(if (isMonolith) 1.dp else 0.75.dp, tokens.border),
                tonalElevation = 0.dp,
                shadowElevation = 0.dp,
                modifier = adaptiveEdgeToEdgeDialogModifier(maxWidth = 460.dp),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        val iconShape = RoundedCornerShape(if (isMonolith) 8.dp else 10.dp)
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(iconShape)
                                .background(tokens.accentFill)
                                .border(if (isMonolith) 1.dp else 0.5.dp, tokens.accent.copy(alpha = 0.45f), iconShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.RestartAlt,
                                contentDescription = null,
                                tint = tokens.accent,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                        Text(
                            text = if (isMonolith) {
                                stringResource(R.string.adv_reset_dialog_title).uppercase()
                            } else {
                                stringResource(R.string.adv_reset_dialog_title)
                            },
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = if (isMonolith) DotoDisplayFamily else PlusJakartaSansFamily,
                                fontWeight = if (isMonolith) FontWeight.Bold else FontWeight.SemiBold,
                                letterSpacing = if (isMonolith) 0.6.sp else 0.sp,
                            ),
                            color = tokens.fgPrimary,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    ThemedDivider()
                    Text(
                        text = stringResource(R.string.adv_reset_dialog_body),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = if (isMonolith) JetBrainsMonoFamily else MaterialTheme.typography.bodyMedium.fontFamily,
                        ),
                        color = tokens.fgSecondary,
                    )
                    ThemedDivider()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        ThemedSecondaryButton(
                            text = stringResource(R.string.action_cancel),
                            onClick = { showResetConfirm = false },
                            height = 48.dp,
                            modifier = Modifier.weight(1f),
                        )
                        ThemedPrimaryButton(
                            text = stringResource(R.string.action_reset),
                            onClick = {
                                onResetAllMappings()
                                showResetConfirm = false
                            },
                            height = 48.dp,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }

    if (isHyperOs) {
        DeskAwareWindowDialog(
            show = editingTrackIdx in 0..2,
            title = stringResource(R.string.adv_track_mode_title, lastEditingTrackIdx),
            onDismissRequest = { editingTrackIdx = -1 },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = posture.adaptiveDialogMaxHeight())
                    .verticalScroll(rememberScrollState())
                    .imePadding(),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                MiuixTextField(
                    value = editingTrackText,
                    onValueChange = { editingTrackText = it },
                    label = stringResource(R.string.adv_display_name),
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
                        onClick = { editingTrackIdx = -1 },
                        colors = MiuixButtonDefaults.textButtonColors(),
                        modifier = Modifier.weight(1f),
                    )
                    MiuixTextButton(
                        text = stringResource(R.string.action_save),
                        onClick = {
                            if (editingTrackIdx in 0..2) {
                                onUpdateSpatialLabel(editingTrackIdx, editingTrackText)
                            }
                            editingTrackIdx = -1
                        },
                        colors = MiuixButtonDefaults.textButtonColorsPrimary(),
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    } else if (isExpressive && editingTrackIdx in 0..2) {
        AlertDialog(
            onDismissRequest = { editingTrackIdx = -1 },
            properties = EdgeToEdgeDialogProperties,
            modifier = adaptiveEdgeToEdgeDialogModifier(maxWidth = 460.dp),
            shape = dialogShape,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 0.dp,
            icon = if (posture.isTabletopPosture) null else {
                {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(MaterialShapes.Cookie4Sided.toShape())
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
            },
            title = {
                Text(
                    text = stringResource(R.string.adv_track_mode_title, editingTrackIdx),
                    style = MaterialTheme.typography.headlineSmallEmphasized,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            },
            text = {
                ApplyDeskModeDialogGravity()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = adaptiveAlertDialogBodyMaxHeight(hasIcon = false))
                        .verticalScroll(rememberScrollState()),
                ) {
                    OutlinedTextField(
                        value = editingTrackText,
                        onValueChange = { editingTrackText = it },
                        label = { Text(stringResource(R.string.adv_display_name)) },
                        shape = MaterialTheme.shapes.extraSmall,
                        colors = OutlinedTextFieldDefaults.colors(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            dismissButton = {
                FilledTonalButton(
                    onClick = { editingTrackIdx = -1 },
                    shapes = ButtonDefaults.shapes(),
                ) { Text(stringResource(R.string.action_cancel)) }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateSpatialLabel(editingTrackIdx, editingTrackText)
                        editingTrackIdx = -1
                    },
                    shapes = ButtonDefaults.shapes(),
                ) {
                    Text(stringResource(R.string.action_save))
                }
            },
        )
    } else if (editingTrackIdx in 0..2) {
        Dialog(
            onDismissRequest = { editingTrackIdx = -1 },
            properties = EdgeToEdgeDialogProperties,
        ) {
            ApplyDeskModeDialogGravity()
            Surface(
                shape = dialogShape,
                color = tokens.cardElevated,
                border = BorderStroke(if (isMonolith) 1.dp else 0.75.dp, tokens.border),
                tonalElevation = 0.dp,
                shadowElevation = 0.dp,
                modifier = adaptiveEdgeToEdgeDialogModifier(maxWidth = 460.dp),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        val iconShape = RoundedCornerShape(if (isMonolith) 8.dp else 10.dp)
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(iconShape)
                                .background(tokens.accentFill)
                                .border(if (isMonolith) 1.dp else 0.5.dp, tokens.accent.copy(alpha = 0.45f), iconShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = null,
                                tint = tokens.accent,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                        Text(
                            text = if (isMonolith) {
                                stringResource(R.string.adv_track_mode_title, editingTrackIdx).uppercase()
                            } else {
                                stringResource(R.string.adv_track_mode_title, editingTrackIdx)
                            },
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = if (isMonolith) DotoDisplayFamily else PlusJakartaSansFamily,
                                fontWeight = if (isMonolith) FontWeight.Bold else FontWeight.SemiBold,
                                letterSpacing = if (isMonolith) 0.6.sp else 0.sp,
                            ),
                            color = tokens.fgPrimary,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    ThemedDivider()
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = if (isMonolith) {
                                stringResource(R.string.adv_display_name).uppercase()
                            } else {
                                stringResource(R.string.adv_display_name)
                            },
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = if (isMonolith) JetBrainsMonoFamily else PlusJakartaSansFamily,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = tokens.fgSecondary,
                        )
                        val fieldShape = RoundedCornerShape(tokens.innerRadius)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(fieldShape)
                                .background(tokens.track)
                                .border(if (isMonolith) 1.dp else 0.75.dp, tokens.border, fieldShape)
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                        ) {
                            BasicTextField(
                                value = editingTrackText,
                                onValueChange = { editingTrackText = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyLarge.copy(
                                    color = tokens.fgPrimary,
                                    fontFamily = if (isMonolith) JetBrainsMonoFamily else PlusJakartaSansFamily,
                                ),
                                cursorBrush = SolidColor(tokens.accent),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                    ThemedDivider()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        ThemedSecondaryButton(
                            text = stringResource(R.string.action_cancel),
                            onClick = { editingTrackIdx = -1 },
                            height = 48.dp,
                            modifier = Modifier.weight(1f),
                        )
                        ThemedPrimaryButton(
                            text = stringResource(R.string.action_save),
                            onClick = {
                                onUpdateSpatialLabel(editingTrackIdx, editingTrackText)
                                editingTrackIdx = -1
                            },
                            height = 48.dp,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }

    val ancNames = listOf(
        stringResource(R.string.anc_normal_off),
        stringResource(R.string.anc_anc),
        stringResource(R.string.anc_transparency),
        stringResource(R.string.anc_wind_noise),
    )
    val ancCodeOptions = (0..5).map { stringResource(R.string.adv_code_value, it) }
    val gainNames = listOf(
        stringResource(R.string.gain_low_full),
        stringResource(R.string.gain_medium_full),
        stringResource(R.string.gain_high_full),
    )
    val gainOptions = listOf(stringResource(R.string.adv_hide_level)) + (0..9).map { stringResource(R.string.adv_code_value, it) }

    val ancAccordionContent: @Composable () -> Unit = {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expandAncOverrides = !expandAncOverrides }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.adv_noise_codes_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = if (isExpressive) MaterialTheme.colorScheme.onSurface else tokens.fgPrimary,
                    )
                    Text(
                        text = stringResource(R.string.adv_bytes_summary, effectiveAnc.joinToString(", ")) +
                            if (settings.forceShowWindToggle) stringResource(R.string.adv_force_wind_suffix) else "",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = if (isMonolith) tokens.monoFont else MaterialTheme.typography.bodySmall.fontFamily,
                        ),
                        color = if (isExpressive) MaterialTheme.colorScheme.onSurfaceVariant else tokens.fgSecondary,
                    )
                }
                Icon(
                    imageVector = if (expandAncOverrides) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = if (isExpressive) MaterialTheme.colorScheme.onSurfaceVariant else tokens.fgMuted,
                )
            }
            AnimatedVisibility(
                visible = expandAncOverrides,
                enter = if (isExpressive) {
                    expandVertically(animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec()) +
                        fadeIn(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec())
                } else {
                    expandVertically(animationSpec = spring(0.85f, 450f)) + fadeIn(tween(180))
                },
                exit = if (isExpressive) {
                    shrinkVertically(animationSpec = MaterialTheme.motionScheme.fastSpatialSpec()) +
                        fadeOut(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec())
                } else {
                    shrinkVertically(animationSpec = spring(0.85f, 450f)) + fadeOut(tween(180))
                },
            ) {
                if (isHyperOs) {
                    Column(
                        modifier = Modifier.padding(bottom = 6.dp),
                    ) {
                        ancNames.forEachIndexed { idx, label ->
                            DropdownMappingRow(
                                shape = innerItemShape,
                                title = label,
                                subtitle = stringResource(R.string.adv_gaia_byte_for, label),
                                selectedValueText = stringResource(R.string.adv_code_value, effectiveAnc[idx]),
                                selectedIndex = effectiveAnc[idx],
                                options = ancCodeOptions,
                                onSelectOption = { pickIdx ->
                                    val next = effectiveAnc.toMutableList()
                                    next[idx] = pickIdx
                                    onUpdateAncMap(next)
                                },
                            )
                        }
                        SuperSwitch(
                            checked = settings.forceShowWindToggle,
                            onCheckedChange = onToggleForceShowWind,
                            title = stringResource(R.string.adv_force_wind_title),
                            summary = stringResource(R.string.adv_force_wind_sub),
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (isExpressive) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        } else {
                            ThemedDivider()
                        }
                        ancNames.forEachIndexed { idx, label ->
                            DropdownMappingRow(
                                shape = innerItemShape,
                                title = label,
                                subtitle = stringResource(R.string.adv_gaia_byte_for, label),
                                selectedValueText = stringResource(R.string.adv_code_value, effectiveAnc[idx]),
                                selectedIndex = effectiveAnc[idx],
                                options = ancCodeOptions,
                                onSelectOption = { pickIdx ->
                                    val next = effectiveAnc.toMutableList()
                                    next[idx] = pickIdx
                                    onUpdateAncMap(next)
                                },
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(innerItemShape)
                                .clickable(role = Role.Switch) {
                                    onToggleForceShowWind(!settings.forceShowWindToggle)
                                }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                Text(
                                    text = stringResource(R.string.adv_force_wind_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (isExpressive) MaterialTheme.colorScheme.onSurface else tokens.fgPrimary,
                                )
                                Text(
                                    text = stringResource(R.string.adv_force_wind_sub),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isExpressive) MaterialTheme.colorScheme.onSurfaceVariant else tokens.fgSecondary,
                                )
                            }
                            ExpressiveSwitch(
                                checked = settings.forceShowWindToggle,
                                onCheckedChange = onToggleForceShowWind,
                            )
                        }
                    }
                }
            }
        }
    }

    val gainAccordionContent: @Composable () -> Unit = {
        val offLabel = stringResource(R.string.action_off)
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expandGainOverrides = !expandGainOverrides }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.adv_gain_codes_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = if (isExpressive) MaterialTheme.colorScheme.onSurface else tokens.fgPrimary,
                    )
                    Text(
                        text = effectiveGain.joinToString(", ") { if (it < 0) offLabel else "$it" },
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = if (isMonolith) tokens.monoFont else MaterialTheme.typography.bodySmall.fontFamily,
                        ),
                        color = if (isExpressive) MaterialTheme.colorScheme.onSurfaceVariant else tokens.fgSecondary,
                    )
                }
                Icon(
                    imageVector = if (expandGainOverrides) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = if (isExpressive) MaterialTheme.colorScheme.onSurfaceVariant else tokens.fgMuted,
                )
            }
            AnimatedVisibility(
                visible = expandGainOverrides,
                enter = if (isExpressive) {
                    expandVertically(animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec()) +
                        fadeIn(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec())
                } else {
                    expandVertically(animationSpec = spring(0.85f, 450f)) + fadeIn(tween(180))
                },
                exit = if (isExpressive) {
                    shrinkVertically(animationSpec = MaterialTheme.motionScheme.fastSpatialSpec()) +
                        fadeOut(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec())
                } else {
                    shrinkVertically(animationSpec = spring(0.85f, 450f)) + fadeOut(tween(180))
                },
            ) {
                if (isHyperOs) {
                    Column(
                        modifier = Modifier.padding(bottom = 6.dp),
                    ) {
                        gainNames.forEachIndexed { idx, label ->
                            val code = effectiveGain[idx]
                            DropdownMappingRow(
                                shape = innerItemShape,
                                title = label,
                                subtitle = stringResource(R.string.adv_gaia_byte_for, label),
                                selectedValueText = if (code < 0) stringResource(R.string.adv_hidden) else stringResource(R.string.adv_code_value, code),
                                selectedIndex = if (code < 0) 0 else code + 1,
                                options = gainOptions,
                                onSelectOption = { pickIdx ->
                                    val next = effectiveGain.toMutableList()
                                    next[idx] = if (pickIdx == 0) -1 else pickIdx - 1
                                    onUpdateGainMap(next)
                                },
                            )
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (isExpressive) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        } else {
                            ThemedDivider()
                        }
                        gainNames.forEachIndexed { idx, label ->
                            val code = effectiveGain[idx]
                            DropdownMappingRow(
                                shape = innerItemShape,
                                title = label,
                                subtitle = stringResource(R.string.adv_gaia_byte_for, label),
                                selectedValueText = if (code < 0) stringResource(R.string.adv_hidden) else stringResource(R.string.adv_code_value, code),
                                selectedIndex = if (code < 0) 0 else code + 1,
                                options = gainOptions,
                                onSelectOption = { pickIdx ->
                                    val next = effectiveGain.toMutableList()
                                    next[idx] = if (pickIdx == 0) -1 else pickIdx - 1
                                    onUpdateGainMap(next)
                                },
                            )
                        }
                    }
                }
            }
        }
    }

    val spatialAccordionContent: @Composable () -> Unit = {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expandSpatialOverrides = !expandSpatialOverrides }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.adv_spatial_labels_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = if (isExpressive) MaterialTheme.colorScheme.onSurface else tokens.fgPrimary,
                    )
                    Text(
                        text = settings.spatialTrackingLabels.joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isExpressive) MaterialTheme.colorScheme.onSurfaceVariant else tokens.fgSecondary,
                    )
                }
                Icon(
                    imageVector = if (expandSpatialOverrides) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = if (isExpressive) MaterialTheme.colorScheme.onSurfaceVariant else tokens.fgMuted,
                )
            }
            AnimatedVisibility(
                visible = expandSpatialOverrides,
                enter = if (isExpressive) {
                    expandVertically(animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec()) +
                        fadeIn(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec())
                } else {
                    expandVertically(animationSpec = spring(0.85f, 450f)) + fadeIn(tween(180))
                },
                exit = if (isExpressive) {
                    shrinkVertically(animationSpec = MaterialTheme.motionScheme.fastSpatialSpec()) +
                        fadeOut(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec())
                } else {
                    shrinkVertically(animationSpec = spring(0.85f, 450f)) + fadeOut(tween(180))
                },
            ) {
                if (isHyperOs) {
                    Column(modifier = Modifier.padding(bottom = 6.dp)) {
                        settings.spatialTrackingLabels.forEachIndexed { idx, label ->
                            SuperArrow(
                                title = stringResource(R.string.adv_mode_index, idx),
                                summary = stringResource(R.string.adv_displayed_as, label),
                                onClick = {
                                    editingTrackIdx = idx
                                    editingTrackText = label
                                },
                            )
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (isExpressive) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        } else {
                            ThemedDivider()
                        }
                        settings.spatialTrackingLabels.forEachIndexed { idx, label ->
                            Surface(
                                onClick = {
                                    editingTrackIdx = idx
                                    editingTrackText = label
                                },
                                shape = innerItemShape,
                                color = if (isExpressive) MaterialTheme.colorScheme.surfaceContainerLow else tokens.track,
                                border = when {
                                    isExpressive -> null
                                    isMonolith -> BorderStroke(1.dp, tokens.border)
                                    else -> BorderStroke(0.5.dp, tokens.border)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(innerItemShape),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = stringResource(R.string.adv_mode_index, idx),
                                            style = MaterialTheme.typography.titleSmall,
                                            color = if (isExpressive) MaterialTheme.colorScheme.onSurface else tokens.fgPrimary,
                                        )
                                        Text(
                                            text = stringResource(R.string.adv_displayed_as, label),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (isExpressive) MaterialTheme.colorScheme.onSurfaceVariant else tokens.fgSecondary,
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = stringResource(R.string.cd_edit_label),
                                        tint = if (isExpressive) MaterialTheme.colorScheme.primary else tokens.accent,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val diagnosticsAccordionContent: @Composable () -> Unit = {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showLogs = !showLogs }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.adv_diagnostics_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = if (isExpressive) MaterialTheme.colorScheme.onSurface else tokens.fgPrimary,
                    )
                    Text(
                        text = stringResource(R.string.adv_diagnostics_count, state.logs.size),
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = if (isMonolith) tokens.monoFont else MaterialTheme.typography.bodySmall.fontFamily,
                        ),
                        color = if (isExpressive) MaterialTheme.colorScheme.onSurfaceVariant else tokens.fgSecondary,
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (state.logs.isNotEmpty()) {
                        val copyAction = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            val payload = state.logs.joinToString("\n") { redactDiagnosticsLine(it) }
                            val clip = ClipData.newPlainText(context.getString(R.string.adv_diagnostics_title), payload)
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                clip.description.extras = (clip.description.extras ?: PersistableBundle()).apply {
                                    putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
                                }
                            }
                            cm?.setPrimaryClip(clip)
                            Toast.makeText(context, context.getString(R.string.adv_copied_logs, state.logs.size), Toast.LENGTH_SHORT).show()
                        }
                        if (isExpressive) {
                            FilledTonalIconButton(
                                onClick = copyAction,
                                shapes = IconButtonDefaults.shapes(),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = stringResource(R.string.cd_copy_log),
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        } else if (isHyperOs) {
                            MiuixIconButton(
                                onClick = copyAction,
                                modifier = Modifier.size(44.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = stringResource(R.string.cd_copy_log),
                                    tint = tokens.fgSecondary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        } else {
                            val copyShape = RoundedCornerShape(8.dp)
                            Surface(
                                onClick = copyAction,
                                shape = copyShape,
                                color = tokens.track,
                                border = BorderStroke(if (isMonolith) 1.dp else 0.5.dp, tokens.border),
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(copyShape),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.ContentCopy,
                                        contentDescription = stringResource(R.string.cd_copy_log),
                                        tint = tokens.fgSecondary,
                                        modifier = Modifier.size(17.dp),
                                    )
                                }
                            }
                        }
                    }
                    Icon(
                        imageVector = if (showLogs) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = stringResource(if (showLogs) R.string.action_collapse else R.string.action_expand),
                        tint = if (isExpressive) MaterialTheme.colorScheme.onSurfaceVariant else tokens.fgMuted,
                    )
                }
            }

            AnimatedVisibility(
                visible = showLogs,
                enter = if (isExpressive) {
                    expandVertically(animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec()) +
                        fadeIn(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec())
                } else {
                    expandVertically(animationSpec = spring(0.85f, 450f)) + fadeIn(tween(180))
                },
                exit = if (isExpressive) {
                    shrinkVertically(animationSpec = MaterialTheme.motionScheme.fastSpatialSpec()) +
                        fadeOut(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec())
                } else {
                    shrinkVertically(animationSpec = spring(0.85f, 450f)) + fadeOut(tween(180))
                },
            ) {
                Column(
                    modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (!isExpressive && !isHyperOs) {
                        ThemedDivider()
                    }
                    if (state.logs.isEmpty()) {
                        Text(
                            text = stringResource(R.string.adv_no_events),
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (isExpressive) MaterialTheme.colorScheme.onSurfaceVariant else tokens.fgSecondary,
                        )
                    } else {
                        state.logs.take(40).forEach { line ->
                            Surface(
                                shape = when (style) {
                                    AppThemeStyle.EXPRESSIVE -> MaterialTheme.shapes.small
                                    AppThemeStyle.HYPEROS -> miuixShape(10.dp)
                                    AppThemeStyle.STUDIO, AppThemeStyle.MONOLITH -> RoundedCornerShape(8.dp)
                                },
                                color = if (isExpressive) MaterialTheme.colorScheme.surfaceContainerLowest else tokens.track,
                                border = when {
                                    isExpressive || isHyperOs -> null
                                    isMonolith -> BorderStroke(1.dp, tokens.border)
                                    else -> BorderStroke(0.5.dp, tokens.border)
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = redactDiagnosticsLine(line),
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = if (isExpressive) FontFamily.Monospace else tokens.monoFont,
                                    ),
                                    color = if (isExpressive) MaterialTheme.colorScheme.onSurfaceVariant else tokens.fgSecondary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    val navBottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val horizontalPad = if (isHyperOs) 12.dp else 16.dp
    val isWideSplit = posture.isTwoPaneContent
    val showGaiaOverrides = !state.isUsbDevice && (state.macAddress.isNotEmpty() || state.deviceName.isNotBlank())

    val protocolOverridesSection: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (isExpressive) {
                    AdvancedSectionHeader(stringResource(R.string.adv_section_gaia))
                } else {
                    ThemedSectionHeader(stringResource(R.string.adv_section_gaia))
                }
                if (hasCustomOverrides) {
                    if (isExpressive) {
                        TextButton(
                            onClick = { showResetConfirm = true },
                            shapes = ButtonDefaults.shapes(),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.RestartAlt,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.action_reset),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    } else if (isHyperOs) {
                        MiuixTextButton(
                            text = stringResource(R.string.action_reset),
                            onClick = { showResetConfirm = true },
                            colors = MiuixButtonDefaults.textButtonColors(),
                            insideMargin = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        )
                    } else {
                        val resetChipShape = RoundedCornerShape(8.dp)
                        Surface(
                            onClick = { showResetConfirm = true },
                            shape = resetChipShape,
                            color = tokens.track,
                            border = BorderStroke(if (isMonolith) 1.dp else 0.5.dp, tokens.border),
                            modifier = Modifier
                                .heightIn(min = 36.dp)
                                .clip(resetChipShape),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.RestartAlt,
                                    contentDescription = null,
                                    tint = tokens.accent,
                                    modifier = Modifier.size(15.dp),
                                )
                                Text(
                                    text = if (isMonolith) {
                                        stringResource(R.string.action_reset).uppercase()
                                    } else {
                                        stringResource(R.string.action_reset)
                                    },
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = if (isMonolith) JetBrainsMonoFamily else PlusJakartaSansFamily,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                    color = tokens.accent,
                                )
                            }
                        }
                    }
                }
            }

            if (isExpressive) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Surface(
                        shape = topShape,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) { ancAccordionContent() }
                    Surface(
                        shape = midShape,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) { gainAccordionContent() }
                    Surface(
                        shape = botShape,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) { spatialAccordionContent() }
                }
            } else {
                ThemedCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(0.dp),
                ) {
                    ancAccordionContent()
                    if (!isHyperOs) {
                        ThemedDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    }
                    gainAccordionContent()
                    if (!isHyperOs) {
                        ThemedDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    }
                    spatialAccordionContent()
                }
            }
        }
    }

    val deviceSimulatorSection: @Composable () -> Unit = {
        if (BuildConfig.DEBUG) {
            val simOtherEarbuds = settings.simulateOtherEarbuds || settings.simulateSecondEarbud
            val debugPreviewDeskMode by AppPreferences.debugPreviewDeskMode.collectAsState()
            val debugShowSimulatorPills by AppPreferences.debugShowSimulatorPills.collectAsState()
            val activeSimCount = listOf(
                simOtherEarbuds,
                settings.simulateOfficialUsbDacs,
                settings.simulateNoDevices,
                debugPreviewDeskMode,
            ).count { it }
            val simSummary = if (activeSimCount == 0) "Off" else "$activeSimCount active"

            val simulatorBody: @Composable () -> Unit = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SimulatorSwitchRow(
                        title = stringResource(R.string.adv_sim_bt_title),
                        subtitle = "Pudding, Space Travel 2 Ultra, Golden Ages 2, Sparxie, Mirage, Moca, Robin, Edge 2, Singer, Pill, MM3A & collabs",
                        checked = simOtherEarbuds,
                        onCheckedChange = onToggleSimulateOtherEarbuds,
                    )
                    ThemedDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    SimulatorSwitchRow(
                        title = stringResource(R.string.adv_sim_usb_title),
                        subtitle = stringResource(R.string.adv_sim_usb_sub),
                        checked = settings.simulateOfficialUsbDacs,
                        onCheckedChange = onToggleSimulateOfficialUsbDacs,
                    )
                    ThemedDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    SimulatorSwitchRow(
                        title = stringResource(R.string.adv_sim_empty_title),
                        subtitle = stringResource(R.string.adv_sim_empty_sub),
                        checked = settings.simulateNoDevices,
                        onCheckedChange = onToggleSimulateNoDevices,
                    )
                    ThemedDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    SimulatorSwitchRow(
                        title = "Preview Desk Mode (Tabletop)",
                        subtitle = "Simulate a half-opened foldable hinge on every screen",
                        checked = debugPreviewDeskMode,
                        onCheckedChange = { AppPreferences.setDebugPreviewDeskMode(it) },
                    )
                    ThemedDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    SimulatorSwitchRow(
                        title = "Show Simulator Quick Pills",
                        subtitle = "Show Buds, Touch, Firmware & Notification pills on simulated devices",
                        checked = debugShowSimulatorPills,
                        onCheckedChange = { AppPreferences.setDebugShowSimulatorPills(it) },
                    )
                    ThemedDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ThemedSecondaryButton(
                            text = "FW Notification",
                            icon = Icons.Rounded.NotificationsActive,
                            onClick = {
                                val cur = com.reiux.moonpair.bluetooth.MoondropStateStore.state.value
                                com.reiux.moonpair.network.FirmwareUpdateChecker.postDemoNotificationAsync(
                                    context = context,
                                    deviceName = cur.deviceName,
                                    currentVersion = cur.firmwareVersion,
                                    isUsbDevice = cur.isUsbDevice,
                                )
                            },
                            height = 42.dp,
                            modifier = Modifier.weight(1f),
                        )
                        ThemedSecondaryButton(
                            text = "Nearby Popup",
                            icon = Icons.AutoMirrored.Rounded.BluetoothSearching,
                            onClick = {
                                com.reiux.moonpair.bluetooth.NearbyPairingManager.triggerDebugPreview(context)
                            },
                            height = 42.dp,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (isExpressive) {
                    AdvancedSectionHeader(stringResource(R.string.adv_section_simulator))
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { simulatorExpanded = !simulatorExpanded }
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                    Text(
                                        text = stringResource(R.string.adv_section_simulator),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = simSummary,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (activeSimCount > 0) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                    )
                                }
                                Icon(
                                    imageVector = if (simulatorExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            AnimatedVisibility(visible = simulatorExpanded) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    ThemedDivider(modifier = Modifier.padding(horizontal = 16.dp))
                                    simulatorBody()
                                }
                            }
                        }
                    }
                } else {
                    ThemedSectionHeader(stringResource(R.string.adv_section_simulator))
                    ThemedCard(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(0.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { simulatorExpanded = !simulatorExpanded }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                Text(
                                    text = if (isMonolith) {
                                        stringResource(R.string.adv_section_simulator).uppercase()
                                    } else {
                                        stringResource(R.string.adv_section_simulator)
                                    },
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = if (isMonolith) JetBrainsMonoFamily else MaterialTheme.typography.titleSmall.fontFamily,
                                        fontWeight = if (isMonolith) FontWeight.Bold else FontWeight.SemiBold,
                                    ),
                                    color = tokens.fgPrimary,
                                )
                                Text(
                                    text = simSummary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (activeSimCount > 0) tokens.accent else tokens.fgSecondary,
                                )
                            }
                            Icon(
                                imageVector = if (simulatorExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = null,
                                tint = tokens.fgSecondary,
                            )
                        }
                        AnimatedVisibility(visible = simulatorExpanded) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                ThemedDivider(modifier = Modifier.padding(horizontal = 16.dp))
                                simulatorBody()
                            }
                        }
                    }
                }
            }
        }
    }

    val quickSettingsTilesSection: @Composable () -> Unit = {
        val actions = listOf(
            com.reiux.moonpair.service.QsUsbTileAction.AUTO to R.string.scene_qs_action_auto,
            com.reiux.moonpair.service.QsUsbTileAction.TOGGLE_GAIN to R.string.scene_qs_action_gain,
            com.reiux.moonpair.service.QsUsbTileAction.TOGGLE_AMP_MODE to R.string.scene_qs_action_amp,
            com.reiux.moonpair.service.QsUsbTileAction.CYCLE_DAC_FILTER to R.string.scene_qs_action_filter,
            com.reiux.moonpair.service.QsUsbTileAction.TOGGLE_MIC_MONITOR to R.string.scene_qs_action_mic,
            com.reiux.moonpair.service.QsUsbTileAction.CYCLE_IEM_RIG to R.string.scene_qs_action_rig,
        )
        val selectedActionLabel = stringResource(
            actions.firstOrNull { it.first == settings.qsUsbTileAction }?.second
                ?: R.string.scene_qs_action_auto,
        )
        val favCount = settings.savedEqPresets.count { it.id in settings.qsFavoritePresetIds }
        val qsSummary = if (favCount > 0) "$selectedActionLabel · $favCount EQ" else selectedActionLabel

        val qsBody: @Composable () -> Unit = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = stringResource(R.string.scene_qs_usb_action_label),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = tokens.fgSecondary,
                )
                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    actions.forEach { (act, res) ->
                        com.reiux.moonpair.ui.components.ThemedSelectableChip(
                            label = stringResource(res),
                            selected = settings.qsUsbTileAction == act,
                            onClick = {
                                AppPreferences.setQsUsbTileAction(context, act)
                                com.reiux.moonpair.service.AncTileService.requestRefresh(context)
                            },
                        )
                    }
                }

                if (settings.savedEqPresets.isNotEmpty()) {
                    ThemedDivider()
                    Text(
                        text = stringResource(R.string.scene_qs_fav_ring_label),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = tokens.fgSecondary,
                    )
                    @OptIn(ExperimentalLayoutApi::class)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        settings.savedEqPresets.forEach { preset ->
                            com.reiux.moonpair.ui.components.ThemedSelectableChip(
                                label = preset.name,
                                selected = preset.id in settings.qsFavoritePresetIds,
                                onClick = {
                                    AppPreferences.toggleQsFavoritePreset(context, preset.id)
                                    com.reiux.moonpair.service.EqPresetTileService.requestRefresh(context)
                                },
                            )
                        }
                    }
                }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (isExpressive) {
                AdvancedSectionHeader(stringResource(R.string.scene_qs_section_title))
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { quickSettingsExpanded = !quickSettingsExpanded }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                Text(
                                    text = stringResource(R.string.scene_qs_section_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = qsSummary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            Icon(
                                imageVector = if (quickSettingsExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        AnimatedVisibility(visible = quickSettingsExpanded) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                ThemedDivider(modifier = Modifier.padding(horizontal = 16.dp))
                                qsBody()
                            }
                        }
                    }
                }
            } else {
                ThemedSectionHeader(stringResource(R.string.scene_qs_section_title))
                ThemedCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(0.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { quickSettingsExpanded = !quickSettingsExpanded }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(
                                text = if (isMonolith) {
                                    stringResource(R.string.scene_qs_section_title).uppercase()
                                } else {
                                    stringResource(R.string.scene_qs_section_title)
                                },
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = if (isMonolith) JetBrainsMonoFamily else MaterialTheme.typography.titleSmall.fontFamily,
                                    fontWeight = if (isMonolith) FontWeight.Bold else FontWeight.SemiBold,
                                ),
                                color = tokens.fgPrimary,
                            )
                            Text(
                                text = qsSummary,
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.accent,
                            )
                        }
                        Icon(
                            imageVector = if (quickSettingsExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = null,
                            tint = tokens.fgSecondary,
                        )
                    }
                    AnimatedVisibility(visible = quickSettingsExpanded) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            ThemedDivider(modifier = Modifier.padding(horizontal = 16.dp))
                            qsBody()
                        }
                    }
                }
            }
        }
    }

    val diagnosticsSection: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (isExpressive) {
                AdvancedSectionHeader(stringResource(R.string.adv_section_diagnostics))
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    diagnosticsAccordionContent()
                }
            } else {
                ThemedSectionHeader(stringResource(R.string.adv_section_diagnostics))
                ThemedCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(0.dp),
                ) {
                    diagnosticsAccordionContent()
                }
            }
        }
    }

    AppThemeBackdrop(
        modifier = Modifier.fillMaxSize(),
        showAura = false,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .windowInsetsPadding(
                    WindowInsets.displayCutout
                        .union(WindowInsets.navigationBars)
                        .only(WindowInsetsSides.Horizontal),
                ),
        ) {
            ThemedSubScreenTopBar(
                title = stringResource(R.string.settings_advanced_title),
                subtitle = stringResource(
                    R.string.adv_profile_summary,
                    state.activeProfileName,
                    stringResource(
                        if (settings.customAncMapEnabled || settings.customGainMap != null || settings.forceShowWindToggle) {
                            R.string.adv_custom_overrides_active
                        } else {
                            R.string.adv_profile_defaults
                        },
                    ),
                ),
                onBack = onBack,
            )

            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter,
            ) {
                CompositionLocalProvider(
                    LocalOverscrollFactory provides if (isHyperOs) null else LocalOverscrollFactory.current,
                ) {
                    if (posture.isTabletopPosture) {
                        val (deskMeasureMod, deskTopHeight) = rememberDeskTopStageSpec(posture)
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .then(deskMeasureMod)
                                .widthIn(max = 760.dp)
                                .padding(horizontal = horizontalPad),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(deskTopHeight)
                                    .hyperOsScrollPhysics(isHyperOs),
                                contentPadding = PaddingValues(top = 8.dp, bottom = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(if (isHyperOs) 12.dp else 16.dp),
                            ) {
                                if (showGaiaOverrides) {
                                    item { protocolOverridesSection() }
                                } else {
                                    item { quickSettingsTilesSection() }
                                }
                            }
                            Spacer(Modifier.height(posture.tabletopVerticalGap(12.dp)))
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .hyperOsScrollPhysics(isHyperOs),
                                contentPadding = PaddingValues(
                                    top = 4.dp,
                                    bottom = 16.dp + navBottomPadding,
                                ),
                                verticalArrangement = Arrangement.spacedBy(if (isHyperOs) 12.dp else 20.dp),
                            ) {
                                if (BuildConfig.DEBUG) {
                                    item { deviceSimulatorSection() }
                                }
                                if (showGaiaOverrides) {
                                    item { quickSettingsTilesSection() }
                                }
                                item { diagnosticsSection() }
                            }
                        }
                    } else if (isWideSplit) {
                        val startWeight = posture.twoPaneStartWeight(0.50f)
                        val endWeight = (1f - startWeight).coerceAtLeast(0.35f)
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 1120.dp)
                                .padding(horizontal = horizontalPad),
                            horizontalArrangement = Arrangement.spacedBy(posture.twoPaneHorizontalGap(16.dp)),
                        ) {
                            LazyColumn(
                                modifier = Modifier
                                    .weight(startWeight)
                                    .fillMaxHeight()
                                    .hyperOsScrollPhysics(isHyperOs),
                                contentPadding = PaddingValues(
                                    top = 8.dp,
                                    bottom = 16.dp + navBottomPadding,
                                ),
                                verticalArrangement = Arrangement.spacedBy(if (isHyperOs) 12.dp else 20.dp),
                            ) {
                                if (showGaiaOverrides) {
                                    item { protocolOverridesSection() }
                                } else {
                                    item { quickSettingsTilesSection() }
                                }
                            }
                            LazyColumn(
                                modifier = Modifier
                                    .weight(endWeight)
                                    .fillMaxHeight()
                                    .hyperOsScrollPhysics(isHyperOs),
                                contentPadding = PaddingValues(
                                    top = 8.dp,
                                    bottom = 16.dp + navBottomPadding,
                                ),
                                verticalArrangement = Arrangement.spacedBy(if (isHyperOs) 12.dp else 20.dp),
                            ) {
                                if (com.reiux.moonpair.BuildConfig.DEBUG) {
                                    item { deviceSimulatorSection() }
                                }
                                if (showGaiaOverrides) {
                                    item { quickSettingsTilesSection() }
                                }
                                item { diagnosticsSection() }
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 720.dp)
                                .hyperOsScrollPhysics(isHyperOs),
                            contentPadding = PaddingValues(
                                start = horizontalPad,
                                end = horizontalPad,
                                top = 8.dp,
                                bottom = 16.dp + navBottomPadding,
                            ),
                            verticalArrangement = Arrangement.spacedBy(if (isHyperOs) 12.dp else 20.dp),
                        ) {
                            // Section 1: Collapsible Protocol Overrides (Bluetooth devices only)
                            if (showGaiaOverrides) {
                                item { protocolOverridesSection() }
                            }

                            // Section 2: Quick Settings Tiles
                            item { quickSettingsTilesSection() }

                            // Section 3: Device Simulator (Debug builds only)
                            if (com.reiux.moonpair.BuildConfig.DEBUG) {
                                item { deviceSimulatorSection() }
                            }

                            // Section 4: Protocol Diagnostics
                            item { diagnosticsSection() }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SimulatorSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val style = MoondropDesign.style
    if (style == AppThemeStyle.HYPEROS) {
        SuperSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            title = title,
            summary = subtitle,
        )
        return
    }
    val isExpressive = style == AppThemeStyle.EXPRESSIVE
    val tokens = MoondropDesign.tokens
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (isExpressive) {
                    Modifier
                } else {
                    Modifier.clickable(role = Role.Switch) { onCheckedChange(!checked) }
                },
            )
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = if (isExpressive) MaterialTheme.colorScheme.onSurface else tokens.fgPrimary,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = if (isExpressive) MaterialTheme.colorScheme.onSurfaceVariant else tokens.fgSecondary,
            )
        }
        ExpressiveSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AdvancedSectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLargeEmphasized,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 8.dp),
    )
}

@Composable
private fun DropdownMappingRow(
    shape: Shape,
    title: String,
    subtitle: String,
    selectedValueText: String,
    selectedIndex: Int = 0,
    options: List<String>,
    onSelectOption: (Int) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens
    val isExpressive = style == AppThemeStyle.EXPRESSIVE
    val isHyperOs = style == AppThemeStyle.HYPEROS
    val isMonolith = style == AppThemeStyle.MONOLITH

    if (isHyperOs) {
        WindowDropdown(
            items = options,
            selectedIndex = selectedIndex.coerceIn(0, (options.size - 1).coerceAtLeast(0)),
            title = title,
            summary = subtitle,
            showValue = true,
            onSelectedIndexChange = onSelectOption,
            modifier = Modifier.fillMaxWidth(),
        )
        return
    }

    Surface(
        onClick = { expanded = true },
        shape = shape,
        color = if (isExpressive) MaterialTheme.colorScheme.surfaceContainerLow else tokens.track.copy(alpha = 0.65f),
        border = when {
            isExpressive -> null
            isMonolith -> BorderStroke(1.dp, tokens.border)
            else -> BorderStroke(0.5.dp, tokens.border)
        },
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (isExpressive) MaterialTheme.colorScheme.onSurface else tokens.fgPrimary,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isExpressive) MaterialTheme.colorScheme.onSurfaceVariant else tokens.fgSecondary,
                )
            }
            Box {
                Surface(
                    shape = when {
                        isExpressive -> CircleShape
                        isHyperOs -> miuixShape(10.dp)
                        else -> RoundedCornerShape(6.dp)
                    },
                    color = when (style) {
                        AppThemeStyle.EXPRESSIVE -> MaterialTheme.colorScheme.secondaryContainer
                        AppThemeStyle.HYPEROS -> tokens.accentFill
                        AppThemeStyle.STUDIO, AppThemeStyle.MONOLITH -> tokens.cardElevated
                    },
                    border = when (style) {
                        AppThemeStyle.EXPRESSIVE, AppThemeStyle.HYPEROS -> null
                        AppThemeStyle.STUDIO -> BorderStroke(0.5.dp, tokens.border)
                        AppThemeStyle.MONOLITH -> BorderStroke(1.dp, tokens.border)
                    },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = selectedValueText,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = if (isMonolith) tokens.monoFont else MaterialTheme.typography.labelLarge.fontFamily,
                            ),
                            color = when (style) {
                                AppThemeStyle.EXPRESSIVE -> MaterialTheme.colorScheme.onSecondaryContainer
                                AppThemeStyle.HYPEROS -> tokens.accent
                                AppThemeStyle.STUDIO, AppThemeStyle.MONOLITH -> tokens.fgPrimary
                            },
                        )
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = null,
                            tint = when (style) {
                                AppThemeStyle.EXPRESSIVE -> MaterialTheme.colorScheme.onSecondaryContainer
                                AppThemeStyle.HYPEROS -> tokens.accent
                                AppThemeStyle.STUDIO, AppThemeStyle.MONOLITH -> tokens.fgSecondary
                            },
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
                DropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false },
                    containerColor = if (isExpressive) MaterialTheme.colorScheme.surfaceContainerHigh else tokens.cardElevated,
                ) {
                    options.forEachIndexed { idx, opt ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = opt,
                                    color = if (isExpressive) MaterialTheme.colorScheme.onSurface else tokens.fgPrimary,
                                )
                            },
                            onClick = {
                                expanded = false
                                onSelectOption(idx)
                            },
                        )
                    }
                }
            }
        }
    }
}
