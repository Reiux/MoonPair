package com.reiux.moonpair.ui.screens

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.ToggleButtonShapes
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.reiux.moonpair.R
import com.reiux.moonpair.bluetooth.MoondropDeviceState
import com.reiux.moonpair.bluetooth.PeEqCodec
import com.reiux.moonpair.bluetooth.SquiglinkEqParser
import com.reiux.moonpair.bluetooth.UsbProtocolFamily
import com.reiux.moonpair.usb.UsbEchoAClient
import com.reiux.moonpair.usb.UsbNvramVault
import com.reiux.moonpair.network.MeasuredCurve
import com.reiux.moonpair.network.TargetCategory
import com.reiux.moonpair.network.TargetFormFactor
import com.reiux.moonpair.network.TargetLibraryEntry
import com.reiux.moonpair.network.TargetLibraryRepository
import com.reiux.moonpair.prefs.AppPreferences
import com.reiux.moonpair.prefs.AppThemeStyle
import com.reiux.moonpair.prefs.SavedEqPreset
import com.reiux.moonpair.ui.components.ExpressiveSearchBar
import com.reiux.moonpair.ui.components.ThemedCard
import com.reiux.moonpair.ui.components.ThemedDivider
import com.reiux.moonpair.ui.components.ThemedPrimaryButton
import com.reiux.moonpair.ui.components.ThemedSecondaryButton
import com.reiux.moonpair.ui.components.ThemedSectionHeader
import com.reiux.moonpair.ui.components.ThemedSegmentedOptions
import com.reiux.moonpair.ui.components.ThemedSpinner
import com.reiux.moonpair.ui.components.ThemedTextField
import com.reiux.moonpair.ui.components.hyperOsScrollPhysics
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
import com.reiux.moonpair.ui.theme.rememberDeskTopStageSpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import top.yukonga.miuix.kmp.basic.Button as MiuixButton
import top.yukonga.miuix.kmp.basic.ButtonDefaults as MiuixButtonDefaults
import top.yukonga.miuix.kmp.basic.Card as MiuixCard
import top.yukonga.miuix.kmp.basic.CardDefaults as MiuixCardDefaults
import top.yukonga.miuix.kmp.basic.IconButton as MiuixIconButton
import top.yukonga.miuix.kmp.basic.TextButton as MiuixTextButton
import top.yukonga.miuix.kmp.basic.TextField as MiuixTextField
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.extra.SuperArrow
import top.yukonga.miuix.kmp.extra.WindowBottomSheet
import top.yukonga.miuix.kmp.theme.miuixShape
import top.yukonga.miuix.kmp.utils.PressFeedbackType

private fun readBoundedSafText(context: Context, uri: Uri, maxBytes: Int): String? {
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
fun EqScreen(
    state: MoondropDeviceState,
    originalCurve: MeasuredCurve?,
    targetCurve: MeasuredCurve? = null,
    lastSavedPresetId: String?,
    savedPresets: List<SavedEqPreset>,
    onRefreshEq: () -> Unit,
    onSelectHardwarePreset: (Int) -> Unit,
    onResetUsbEq: () -> Unit,
    onOpenAdvancedDsp: () -> Unit,
    onApplySavedPreset: (SavedEqPreset) -> Unit,
    onPreviewProfile: (PeEqCodec.Profile) -> Unit,
    onApplyProfile: (PeEqCodec.Profile) -> Unit,
    onSaveCustomPreset: (String, PeEqCodec.Profile) -> Unit,
    onDeleteCustomPreset: (String) -> Unit,
    onImportPresets: (List<SavedEqPreset>) -> Int = { 0 },
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens
    val appSettings by AppPreferences.settings.collectAsState()
    var showPreferenceTestSheet by remember { mutableStateOf(false) }
    var renameSlotTarget by remember { mutableStateOf<Int?>(null) }
    var renameSlotInput by remember { mutableStateOf("") }
    var showShareRecipeSheet by remember { mutableStateOf(false) }
    var showImportRecipeSheet by remember { mutableStateOf(false) }
    var showCustomFrSheet by remember { mutableStateOf(false) }

    val targetHardwareBands = if (state.isUsbDevice) {
        state.usbCapabilities.bandCount.coerceAtLeast(5)
    } else {
        state.eqProfile.bands.size.coerceAtLeast(state.maxBandCount.coerceAtLeast(5))
    }

    val importTxtLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val appContext = context.applicationContext
        val bandsCount = targetHardwareBands
        scope.launch(Dispatchers.IO) {
            try {
                val content = readBoundedSafText(appContext, uri, 256 * 1024)
                val parsed = content?.let {
                    SquiglinkEqParser.parseParametricEqText(
                        raw = it,
                        targetBandCount = bandsCount,
                        peakingOnly = false,
                    )
                }
                withContext(Dispatchers.Main) {
                    if (parsed != null) {
                        val presetName = parsed.suggestedName ?: appContext.getString(R.string.eq_squiglink_default_name)
                        AppPreferences.setLastTargetId(appContext, null)
                        onSaveCustomPreset(presetName, parsed.profile)
                        onApplyProfile(parsed.profile)
                        val importNote = when {
                            parsed.rawBandCount > parsed.profile.bands.size ->
                                appContext.getString(R.string.studio_status_imported_downsampled, parsed.rawBandCount, parsed.profile.bands.size)
                            parsed.rawBandCount < parsed.profile.bands.size ->
                                appContext.getString(R.string.studio_status_imported_partial, parsed.rawBandCount, parsed.profile.bands.size)
                            else ->
                                appContext.getString(R.string.studio_status_imported_exact, parsed.rawBandCount)
                        }
                        Toast.makeText(appContext, "$presetName · $importNote", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(appContext, appContext.getString(R.string.eq_toast_no_valid_filters), Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (t: Throwable) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(appContext, appContext.getString(R.string.eq_toast_import_failed, t.message.orEmpty()), Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    var pendingTxtExport by rememberSaveable(
        stateSaver = listSaver<Pair<String, String>?, String>(
            save = { item -> if (item == null) emptyList() else listOf(item.first, item.second) },
            restore = { list -> if (list.size == 2) list[0] to list[1] else null },
        ),
    ) { mutableStateOf(null) }

    val exportTxtLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain"),
    ) { uri ->
        val payload = pendingTxtExport
        pendingTxtExport = null
        if (uri == null || payload == null) return@rememberLauncherForActivityResult
        val appContext = context.applicationContext
        scope.launch(Dispatchers.IO) {
            try {
                appContext.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(payload.second) }
                    ?: throw IllegalStateException(appContext.getString(R.string.eq_output_stream_error))
                withContext(Dispatchers.Main) {
                    Toast.makeText(appContext, appContext.getString(R.string.eq_export_txt_success, payload.first), Toast.LENGTH_SHORT).show()
                }
            } catch (_: Throwable) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(appContext, appContext.getString(R.string.eq_export_txt_failed), Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val launchSquiglinkTxtExport: (String, PeEqCodec.Profile) -> Unit = { name, profile ->
        pendingTxtExport = name to SquiglinkEqParser.formatAsAutoEqText(name, profile)
        val safeFile = name.replace(Regex("[^A-Za-z0-9._-]+"), "_").trim('_').ifEmpty { "MoonPair_EQ" }
        try {
            exportTxtLauncher.launch("$safeFile.txt")
        } catch (_: ActivityNotFoundException) {
            pendingTxtExport = null
            Toast.makeText(context, context.getString(R.string.eq_export_txt_failed), Toast.LENGTH_SHORT).show()
        }
    }

    val backupLibraryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val appContext = context.applicationContext
        val presetsSnapshot = savedPresets
        val rigsSnapshot = appSettings.iemRigs
        scope.launch(Dispatchers.IO) {
            try {
                val json = SquiglinkEqParser.exportLibraryJson(presetsSnapshot, rigsSnapshot)
                appContext.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(json) }
                    ?: throw IllegalStateException(appContext.getString(R.string.eq_output_stream_error))
                withContext(Dispatchers.Main) {
                    Toast.makeText(appContext, appContext.getString(R.string.eq_toast_backed_up, presetsSnapshot.size), Toast.LENGTH_SHORT).show()
                }
            } catch (t: Throwable) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(appContext, appContext.getString(R.string.eq_toast_backup_failed, t.message.orEmpty()), Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val restoreLibraryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val appContext = context.applicationContext
        scope.launch(Dispatchers.IO) {
            try {
                val content = readBoundedSafText(appContext, uri, 2 * 1024 * 1024)
                val parsed = content?.let { SquiglinkEqParser.importLibraryJson(it) }.orEmpty()
                val parsedRigs = content?.let { SquiglinkEqParser.importRigsFromLibraryJson(it) }.orEmpty()
                withContext(Dispatchers.Main) {
                    if (parsedRigs.isNotEmpty()) {
                        AppPreferences.importIemRigs(appContext, parsedRigs)
                    }
                    if (parsed.isNotEmpty()) {
                        val added = onImportPresets(parsed)
                        Toast.makeText(appContext, appContext.getString(R.string.eq_toast_restored, added), Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(appContext, appContext.getString(R.string.eq_toast_no_valid_backup), Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (t: Throwable) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(appContext, appContext.getString(R.string.eq_toast_restore_failed, t.message.orEmpty()), Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val launchImportTxt: () -> Unit = {
        try {
            importTxtLauncher.launch(arrayOf("text/plain", "text/*", "*/*"))
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(
                context,
                context.getString(R.string.eq_toast_import_failed, context.getString(R.string.eq_no_file_picker)),
                Toast.LENGTH_SHORT,
            ).show()
        }
    }
    val launchBackupLibrary: () -> Unit = {
        try {
            backupLibraryLauncher.launch("moonpair_peq_library.json")
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(
                context,
                context.getString(R.string.eq_toast_backup_failed, context.getString(R.string.eq_no_file_picker)),
                Toast.LENGTH_SHORT,
            ).show()
        }
    }
    val launchRestoreLibrary: () -> Unit = {
        try {
            restoreLibraryLauncher.launch(arrayOf("application/json", "text/*", "*/*"))
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(
                context,
                context.getString(R.string.eq_toast_restore_failed, context.getString(R.string.eq_no_file_picker)),
                Toast.LENGTH_SHORT,
            ).show()
        }
    }

    val isPureHardwareDac = state.isUsbDevice && !state.usbCapabilities.supportsHardwareEq
    val isHardwareReady = state.isConnected
    val posture = LocalWindowPosture.current
    val isWideLayout = posture.isTwoPaneContent
    val isHyperOs = style == AppThemeStyle.HYPEROS
    val hasBottomFloatingBar = isHyperOs && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && appSettings.hyperOsFloatingNavBar
    val showLeadingRail = posture.showNavigationRail && !hasBottomFloatingBar
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val listBottomPadding = if (hasBottomFloatingBar) 136.dp else 16.dp + navBarBottom

    if (showPreferenceTestSheet && !isPureHardwareDac && isHardwareReady) {
        val preferenceTestContract = remember(
            state.deviceName,
            state.isUsbDevice,
            state.usbCapabilities,
            state.usbLiveSampleRateHz,
            state.maxBandCount,
            state.btEqHasPreamp,
            state.eqProfile.bands.size,
        ) {
            com.reiux.moonpair.bluetooth.DspHardwareContract.fromDeviceState(state)
        }
        AudioPreferenceTestSheet(
            bandCount = state.eqProfile.bands.size,
            contract = preferenceTestContract,
            onPreviewProfile = onPreviewProfile,
            onSaveFinalProfile = { customName, finalProfile ->
                val resolvedName = customName.trim().ifBlank { context.getString(R.string.eq_pref_default_name) }
                AppPreferences.setLastTargetId(context, null)
                onApplyProfile(finalProfile)
                onSaveCustomPreset(resolvedName, finalProfile)
            },
            onDismiss = { showPreferenceTestSheet = false },
        )
    }

    renameSlotTarget?.let { slotIdx ->
        val activeDacKey = remember(state.macAddress, state.deviceName) {
            UsbEchoAClient.currentStableDacKey() ?: state.macAddress
        }
        val renameTitle = stringResource(R.string.eq_usb_slot_rename_title, slotIdx + 1)
        val saveSlotName = {
            AppPreferences.setUsbSlotName(context, activeDacKey, slotIdx, renameSlotInput)
            renameSlotTarget = null
        }
        when (style) {
            AppThemeStyle.HYPEROS -> {
                DeskAwareWindowDialog(
                    show = true,
                    title = renameTitle,
                    onDismissRequest = { renameSlotTarget = null },
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        ThemedTextField(
                            value = renameSlotInput,
                            onValueChange = { renameSlotInput = it.take(32) },
                            singleLine = true,
                            placeholder = stringResource(R.string.eq_usb_slot_rename_hint),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            MiuixTextButton(
                                text = stringResource(R.string.action_cancel),
                                onClick = { renameSlotTarget = null },
                                colors = MiuixButtonDefaults.textButtonColors(),
                                modifier = Modifier.weight(1f),
                            )
                            MiuixTextButton(
                                text = stringResource(R.string.action_save),
                                onClick = saveSlotName,
                                colors = MiuixButtonDefaults.textButtonColorsPrimary(),
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
            AppThemeStyle.EXPRESSIVE -> {
                AlertDialog(
                    onDismissRequest = { renameSlotTarget = null },
                    properties = EdgeToEdgeDialogProperties,
                    modifier = adaptiveEdgeToEdgeDialogModifier(maxWidth = 460.dp),
                    shape = MaterialTheme.shapes.extraLarge,
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    tonalElevation = 0.dp,
                    title = {
                        Text(
                            text = renameTitle,
                            style = MaterialTheme.typography.headlineSmallEmphasized,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    },
                    text = {
                        ApplyDeskModeDialogGravity()
                        ThemedTextField(
                            value = renameSlotInput,
                            onValueChange = { renameSlotInput = it.take(32) },
                            singleLine = true,
                            placeholder = stringResource(R.string.eq_usb_slot_rename_hint),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    },
                    dismissButton = {
                        FilledTonalButton(
                            onClick = { renameSlotTarget = null },
                            shapes = ButtonDefaults.shapes(),
                        ) {
                            Text(stringResource(R.string.action_cancel))
                        }
                    },
                    confirmButton = {
                        Button(
                            onClick = saveSlotName,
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
            }
            AppThemeStyle.STUDIO, AppThemeStyle.MONOLITH -> {
                val isMono = style == AppThemeStyle.MONOLITH
                Dialog(
                    onDismissRequest = { renameSlotTarget = null },
                    properties = EdgeToEdgeDialogProperties,
                ) {
                    ApplyDeskModeDialogGravity()
                    Surface(
                        shape = RoundedCornerShape(tokens.cardRadius),
                        color = tokens.cardElevated,
                        border = BorderStroke(if (isMono) 1.dp else 0.75.dp, tokens.border),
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
                                text = if (isMono) renameTitle.uppercase() else renameTitle,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontFamily = if (isMono) DotoDisplayFamily else tokens.displayFont,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = if (isMono) 0.5.sp else (-0.1).sp,
                                ),
                                color = tokens.fgPrimary,
                            )
                            ThemedDivider()
                            ThemedTextField(
                                value = renameSlotInput,
                                onValueChange = { renameSlotInput = it.take(32) },
                                singleLine = true,
                                placeholder = stringResource(R.string.eq_usb_slot_rename_hint),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                ThemedSecondaryButton(
                                    text = stringResource(R.string.action_cancel),
                                    onClick = { renameSlotTarget = null },
                                    height = 48.dp,
                                    modifier = Modifier.weight(1f),
                                )
                                ThemedPrimaryButton(
                                    text = stringResource(R.string.action_save),
                                    onClick = saveSlotName,
                                    height = 48.dp,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    val activeDeviceBindingKey = remember(state.macAddress, state.isUsbDevice, appSettings.activeRigIdByDac) {
        val baseKey = if (state.isUsbDevice) UsbEchoAClient.currentStableDacKey() ?: state.macAddress else state.macAddress
        val rigId = if (state.isUsbDevice) appSettings.activeRigIdByDac[baseKey] else null
        if (!rigId.isNullOrBlank()) "RIG:$rigId" else baseKey
    }
    val activeCustomFrCurve = remember(activeDeviceBindingKey, appSettings.customFrCurves, state.macAddress, state.isUsbDevice, appSettings.activeRigIdByDac) {
        val baseKey = if (state.isUsbDevice) UsbEchoAClient.currentStableDacKey() ?: state.macAddress else state.macAddress
        val rigId = if (state.isUsbDevice) appSettings.activeRigIdByDac[baseKey] else null
        AppPreferences.resolveCustomFrFor(baseKey, rigId)
    }

    com.reiux.moonpair.ui.components.ShareTuningRecipeSheet(
        show = showShareRecipeSheet,
        recipe = if (showShareRecipeSheet) {
            val activeName = savedPresets.firstOrNull { it.id == lastSavedPresetId }?.name
                ?: state.deviceName.ifBlank { "MoonPair EQ" }
            com.reiux.moonpair.bluetooth.TuningRecipeV1(
                name = activeName,
                sourceDevice = state.deviceName,
                measurementRig = activeCustomFrCurve?.rig ?: com.reiux.moonpair.bluetooth.MeasurementRig.UNKNOWN,
                profile = state.eqProfile,
            )
        } else null,
        onDismiss = { showShareRecipeSheet = false },
    )

    com.reiux.moonpair.ui.components.ImportTuningRecipeSheet(
        show = showImportRecipeSheet,
        initialRecipe = null,
        state = state,
        activeCustomFr = activeCustomFrCurve,
        onPreviewProfile = onPreviewProfile,
        onSaveAndApply = { name, profile ->
            AppPreferences.setLastTargetId(context, null)
            onSaveCustomPreset(name, profile)
            if (state.isConnected) onApplyProfile(profile)
        },
        onDismiss = { showImportRecipeSheet = false },
    )

    com.reiux.moonpair.ui.components.ImportCustomFrSheet(
        show = showCustomFrSheet,
        targetLabel = state.deviceName.ifBlank { stringResource(R.string.app_name) },
        existingCurve = activeCustomFrCurve,
        onSaveCurve = { curve ->
            if (activeDeviceBindingKey.isNotBlank()) {
                AppPreferences.setCustomFrCurve(context, activeDeviceBindingKey, curve)
            }
        },
        onRemoveCurve = {
            if (activeDeviceBindingKey.isNotBlank()) {
                AppPreferences.removeCustomFrCurve(context, activeDeviceBindingKey)
            }
        },
        onDismiss = { showCustomFrSheet = false },
    )

    if (isPureHardwareDac) {
        val noDeviceConnected = stringResource(R.string.eq_no_device_connected)
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter,
        ) {
            CompositionLocalProvider(
                LocalOverscrollFactory provides if (isHyperOs) null else LocalOverscrollFactory.current,
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = posture.adaptiveSheetMaxWidth(680.dp))
                        .hyperOsScrollPhysics(isHyperOs),
                    contentPadding = PaddingValues(
                        start = if (isHyperOs) 12.dp else 16.dp,
                        top = 12.dp,
                        end = if (isHyperOs) 12.dp else 16.dp,
                        bottom = listBottomPadding,
                    ),
                    verticalArrangement = Arrangement.spacedBy(if (isHyperOs) 12.dp else 14.dp),
                ) {
                val shortName = state.deviceName
                    .replace("MOONDROP ", "", ignoreCase = true)
                    .trim()
                    .ifEmpty { noDeviceConnected }
                item {
                    ThemedCard(
                        containerColor = if (style == AppThemeStyle.EXPRESSIVE) {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        } else {
                            tokens.card
                        },
                        contentPadding = PaddingValues(20.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                when (style) {
                                    AppThemeStyle.EXPRESSIVE -> {
                                        Box(
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clip(MaterialShapes.Cookie4Sided.toShape())
                                                .background(MaterialTheme.colorScheme.secondaryContainer),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.GraphicEq,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                                modifier = Modifier.size(24.dp),
                                            )
                                        }
                                    }
                                    AppThemeStyle.HYPEROS -> {
                                        Box(
                                            modifier = Modifier
                                                .size(46.dp)
                                                .clip(miuixShape(14.dp))
                                                .background(tokens.accentFill),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.GraphicEq,
                                                contentDescription = null,
                                                tint = tokens.accent,
                                                modifier = Modifier.size(23.dp),
                                            )
                                        }
                                    }
                                    AppThemeStyle.STUDIO -> {
                                        Box(
                                            modifier = Modifier
                                                .size(46.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(tokens.accentFill)
                                                .border(0.75.dp, tokens.accent.copy(alpha = 0.4f), RoundedCornerShape(10.dp)),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.GraphicEq,
                                                contentDescription = null,
                                                tint = tokens.accent,
                                                modifier = Modifier.size(22.dp),
                                            )
                                        }
                                    }
                                    AppThemeStyle.MONOLITH -> {
                                        Box(
                                            modifier = Modifier
                                                .size(46.dp)
                                                .clip(RoundedCornerShape(tokens.innerRadius))
                                                .background(tokens.track)
                                                .border(1.dp, tokens.border, RoundedCornerShape(tokens.innerRadius)),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.GraphicEq,
                                                contentDescription = null,
                                                tint = tokens.accent,
                                                modifier = Modifier.size(22.dp),
                                            )
                                        }
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.eq_pure_dac_title, shortName),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = tokens.fgPrimary,
                                    )
                                    Text(
                                        text = stringResource(R.string.eq_pure_dac_sub),
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFamily = if (style == AppThemeStyle.EXPRESSIVE || style == AppThemeStyle.HYPEROS) {
                                                MaterialTheme.typography.labelMedium.fontFamily
                                            } else {
                                                tokens.monoFont
                                            },
                                        ),
                                        color = tokens.accent,
                                    )
                                }
                            }
                            Text(
                                text = stringResource(R.string.eq_pure_dac_body),
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.fgSecondary,
                            )
                        }
                    }
                }
            }
            }
        }
        return
    }

    val usbDacFallback = stringResource(R.string.eq_usb_dac_fallback)

    val lockedBannerItems: LazyListScope.() -> Unit = {
        if (!isHardwareReady) {
            item {
                val deviceLabel = state.deviceName
                    .replace("MOONDROP ", "", ignoreCase = true)
                    .trim()
                val bannerTitle = if (state.hasActiveDevice && deviceLabel.isNotEmpty()) {
                    stringResource(R.string.eq_locked_device_disconnected, deviceLabel)
                } else {
                    stringResource(R.string.eq_locked_no_device)
                }
                ThemedCard(
                    containerColor = if (style == AppThemeStyle.EXPRESSIVE) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        tokens.cardElevated
                    },
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(
                                    when (style) {
                                        AppThemeStyle.EXPRESSIVE -> MaterialShapes.Gem.toShape()
                                        AppThemeStyle.HYPEROS -> miuixShape(12.dp)
                                        AppThemeStyle.STUDIO -> RoundedCornerShape(10.dp)
                                        AppThemeStyle.MONOLITH -> RoundedCornerShape(tokens.innerRadius)
                                    },
                                )
                                .background(
                                    if (style == AppThemeStyle.EXPRESSIVE) {
                                        MaterialTheme.colorScheme.surfaceContainerHigh
                                    } else {
                                        tokens.accentFill
                                    },
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = if (style == AppThemeStyle.EXPRESSIVE) {
                                    MaterialTheme.colorScheme.onSurface
                                } else {
                                    tokens.accent
                                },
                                modifier = Modifier.size(19.dp),
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = bannerTitle,
                                style = MaterialTheme.typography.titleSmall,
                                color = if (style == AppThemeStyle.EXPRESSIVE) {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                } else {
                                    tokens.fgPrimary
                                },
                            )
                            Text(
                                text = stringResource(R.string.eq_locked_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = if (style == AppThemeStyle.EXPRESSIVE) {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                } else {
                                    tokens.fgSecondary
                                },
                            )
                        }
                    }
                }
            }
        }
    }

    val frGraphCard: @Composable (Modifier) -> Unit = { cardModifier ->
        ThemedCard(
            containerColor = if (style == AppThemeStyle.EXPRESSIVE) {
                MaterialTheme.colorScheme.surfaceContainerHigh
            } else {
                tokens.card
            },
            contentPadding = PaddingValues(if (posture.isTabletopPosture) 14.dp else 16.dp),
            modifier = cardModifier.alpha(if (isHardwareReady) 1f else 0.68f),
        ) {
            Column(
                modifier = if (posture.isTabletopPosture) Modifier.fillMaxSize() else Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(if (posture.isTabletopPosture) 6.dp else 8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.eq_current_response),
                            style = when (style) {
                                AppThemeStyle.MONOLITH -> MaterialTheme.typography.titleLarge.copy(
                                    fontFamily = DotoDisplayFamily,
                                    letterSpacing = 0.4.sp,
                                )
                                AppThemeStyle.EXPRESSIVE -> MaterialTheme.typography.headlineSmallEmphasized
                                else -> MaterialTheme.typography.titleLarge
                            },
                            color = tokens.fgPrimary,
                        )
                        Text(
                            text = state.eqStatusMessage
                                ?: if (state.isConnected) stringResource(R.string.eq_tap_refresh_sync) else stringResource(R.string.eq_connect_to_sync),
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = if (style == AppThemeStyle.MONOLITH) JetBrainsMonoFamily else MaterialTheme.typography.bodySmall.fontFamily,
                            ),
                            color = tokens.fgSecondary,
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val onExportClick: () -> Unit = {
                            val modelLabel = state.deviceName
                                .replace("MOONDROP ", "", ignoreCase = true)
                                .trim()
                                .ifEmpty { "MoonPair" }
                            launchSquiglinkTxtExport("$modelLabel PEQ", state.eqProfile)
                        }
                        if (style == AppThemeStyle.EXPRESSIVE) {
                            IconButton(
                                onClick = onExportClick,
                                enabled = state.eqProfile.bands.isNotEmpty(),
                                shapes = IconButtonDefaults.shapes(),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Download,
                                    contentDescription = stringResource(R.string.cd_export_txt),
                                    tint = if (state.eqProfile.bands.isNotEmpty()) {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
                                    },
                                )
                            }
                            IconButton(
                                onClick = onRefreshEq,
                                enabled = isHardwareReady,
                                shapes = IconButtonDefaults.shapes(),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = stringResource(R.string.cd_sync_eq),
                                    tint = if (isHardwareReady) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
                                    },
                                )
                            }
                        } else if (style == AppThemeStyle.HYPEROS) {
                            MiuixIconButton(
                                onClick = onExportClick,
                                enabled = state.eqProfile.bands.isNotEmpty(),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Download,
                                    contentDescription = stringResource(R.string.cd_export_txt),
                                    tint = if (state.eqProfile.bands.isNotEmpty()) tokens.fgSecondary else tokens.fgMuted,
                                )
                            }
                            MiuixIconButton(
                                onClick = onRefreshEq,
                                enabled = isHardwareReady,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = stringResource(R.string.cd_sync_eq),
                                    tint = if (isHardwareReady) tokens.accent else tokens.fgMuted,
                                )
                            }
                        } else {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                EqThemedIconButton(
                                    icon = Icons.Rounded.Download,
                                    contentDescription = stringResource(R.string.cd_export_txt),
                                    tint = if (state.eqProfile.bands.isNotEmpty()) tokens.fgSecondary else tokens.fgMuted,
                                    enabled = state.eqProfile.bands.isNotEmpty(),
                                    onClick = onExportClick,
                                )
                                EqThemedIconButton(
                                    icon = Icons.Rounded.Refresh,
                                    contentDescription = stringResource(R.string.cd_sync_eq),
                                    tint = if (isHardwareReady) tokens.accent else tokens.fgMuted,
                                    enabled = isHardwareReady,
                                    onClick = onRefreshEq,
                                )
                            }
                        }
                    }
                }

                val graphModifier = if (posture.isTabletopPosture) {
                    Modifier
                        .fillMaxWidth()
                        .weight(1f)
                } else {
                    val graphHeight = when {
                        posture.isCompactHeight -> 118.dp
                        posture.isExpandedWidth && posture.screenHeightDp >= 600 -> 220.dp
                        posture.isMediumWidth -> 204.dp
                        else -> 162.dp
                    }
                    Modifier
                        .fillMaxWidth()
                        .height(graphHeight)
                }
                AudiophileFrGraph(
                    profile = state.eqProfile,
                    originalCurve = originalCurve,
                    targetCurve = targetCurve,
                    selectedBand = -1,
                    sampleRateHz = com.reiux.moonpair.bluetooth.DspHardwareContract.fromDeviceState(state).sampleRateHz,
                    modifier = graphModifier,
                )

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

                if (style == AppThemeStyle.STUDIO || style == AppThemeStyle.MONOLITH) {
                    AcousticZoneStrip(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 30.dp, end = 4.dp, top = 2.dp),
                    )
                }
            }
        }
    }

    val studioLauncherItems: LazyListScope.() -> Unit = {
        // Studio Mode Entry Cards
        item {
            val isPeqReady = isHardwareReady && state.effectivePeqSupported
            val peqMinFw = state.peqRequiredFirmwareVersion
            Column(verticalArrangement = Arrangement.spacedBy(if (style == AppThemeStyle.HYPEROS) 12.dp else 10.dp)) {
                StudioEntryBannerCard(
                    title = stringResource(R.string.eq_sound_studio),
                    subtitle = when {
                        isPeqReady -> stringResource(R.string.eq_sound_studio_sub, state.eqProfile.bands.size)
                        isHardwareReady && peqMinFw != null -> stringResource(R.string.eq_peq_requires_fw, peqMinFw)
                        else -> stringResource(R.string.eq_sound_studio_locked_sub)
                    },
                    icon = Icons.Rounded.Tune,
                    contentDescription = stringResource(R.string.cd_open_sound_studio),
                    isPrimary = true,
                    enabled = isPeqReady,
                    onClick = onOpenAdvancedDsp,
                )

                StudioEntryBannerCard(
                    title = stringResource(R.string.eq_pref_test_title),
                    subtitle = when {
                        isPeqReady -> stringResource(R.string.eq_pref_test_sub)
                        isHardwareReady && peqMinFw != null -> stringResource(R.string.eq_peq_requires_fw, peqMinFw)
                        else -> stringResource(R.string.eq_pref_test_locked_sub)
                    },
                    icon = Icons.Rounded.GraphicEq,
                    contentDescription = stringResource(R.string.cd_start_pref_test),
                    isPrimary = false,
                    enabled = isPeqReady,
                    onClick = { showPreferenceTestSheet = true },
                )

                // Feature #5: Symmetrical equal-weight QR Share / Import & Custom FR action row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ThemedSecondaryButton(
                        text = stringResource(R.string.recipe_share_btn),
                        onClick = { showShareRecipeSheet = true },
                        enabled = state.eqProfile.bands.isNotEmpty(),
                        height = 38.dp,
                        modifier = Modifier.weight(1f),
                    )
                    ThemedSecondaryButton(
                        text = stringResource(R.string.recipe_import_btn),
                        onClick = { showImportRecipeSheet = true },
                        height = 38.dp,
                        modifier = Modifier.weight(1f),
                    )
                    ThemedSecondaryButton(
                        text = stringResource(R.string.custom_fr_btn),
                        onClick = { showCustomFrSheet = true },
                        enabled = state.macAddress.isNotBlank(),
                        height = 38.dp,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }

    val leftPaneItems: LazyListScope.() -> Unit = {
        lockedBannerItems()
        item {
            frGraphCard(Modifier.fillMaxWidth())
        }
        studioLauncherItems()
    }

    val rightPaneItems: LazyListScope.() -> Unit = {
        // Built-in Hardware Tunings (BT) or USB Hardware DSP / Pure DAC Card
        if (state.isUsbDevice) {
            val caps = state.usbCapabilities
            val shortName = state.deviceName
                .replace("MOONDROP ", "", ignoreCase = true)
                .trim()
                .ifEmpty { usbDacFallback }
            if (caps.supportsHardwareEq) {
                item {
                    val activeDacKey = remember(state.macAddress, state.deviceName) {
                        UsbEchoAClient.currentStableDacKey() ?: state.macAddress
                    }
                    val liveRateLabel = state.usbLiveSampleRateHz?.let { hz ->
                        if (hz % 1000 == 0) "${hz / 1000} kHz" else "${"%.1f".format(hz / 1000f)} kHz"
                    } ?: caps.sampleRateLabel
                    val activeSlot = state.currentEqPreset.coerceIn(0, 7)
                    val activeVaultEntry = appSettings.usbFactoryVault[UsbNvramVault.slotKey(activeDacKey, activeSlot)]
                    val matchedSaved = remember(state.eqProfile, savedPresets) {
                        UsbNvramVault.matchSavedPresetByBands(state.eqProfile, savedPresets)
                    }
                    ThemedCard(
                        contentPadding = PaddingValues(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.eq_usb_hw_dsp_title, shortName),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = tokens.fgPrimary,
                                    )
                                    Text(
                                        text = stringResource(R.string.eq_usb_hw_dsp_sub, caps.bandCount, liveRateLabel),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tokens.fgSecondary,
                                    )
                                }
                                if (style == AppThemeStyle.EXPRESSIVE) {
                                    FilledTonalButton(
                                        onClick = onResetUsbEq,
                                        enabled = state.isConnected,
                                        shapes = ButtonDefaults.shapes(),
                                    ) {
                                        Text(
                                            text = stringResource(R.string.eq_reset_flat),
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                } else {
                                    ThemedSecondaryButton(
                                        text = stringResource(R.string.eq_reset_flat),
                                        onClick = onResetUsbEq,
                                        enabled = state.isConnected,
                                        height = 38.dp,
                                    )
                                }
                            }
                            if (matchedSaved != null || activeVaultEntry != null) {
                                Text(
                                    text = buildString {
                                        if (matchedSaved != null) {
                                            append(stringResource(R.string.eq_usb_slot_matched_preset, matchedSaved.name))
                                        }
                                        if (matchedSaved != null && activeVaultEntry != null) append(" · ")
                                        if (activeVaultEntry != null) {
                                            append(stringResource(R.string.eq_usb_vault_protected))
                                        }
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.accent,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (caps.supportsHardwareEqPresets && state.eqPresetIds.isNotEmpty()) {
                                val slotCount = state.usbAvailableSlotCount.coerceIn(4, 8)
                                val presetRows = state.eqPresetIds.take(slotCount).chunked(2)
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    presetRows.forEach { rowPresets ->
                                        if (style == AppThemeStyle.EXPRESSIVE) {
                                            ButtonGroup(
                                                overflowIndicator = {},
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                                            ) {
                                                rowPresets.forEachIndexed { colIdx, presetId ->
                                                    val isSlotSelected = state.currentEqPreset == presetId
                                                    val customSlotLabel = appSettings.usbSlotNames[UsbNvramVault.slotKey(activeDacKey, presetId)]
                                                    customItem(
                                                        buttonGroupContent = {
                                                            val displaySlotLabel = customSlotLabel ?: if (caps.protocolFamily == com.reiux.moonpair.bluetooth.UsbProtocolFamily.SYNOPSYS) {
                                                                if (presetId == 0) stringResource(R.string.eq_synopsys_slot_custom)
                                                                else stringResource(R.string.eq_synopsys_slot_factory, presetId)
                                                            } else {
                                                                stringResource(R.string.eq_hw_slot, presetId + 1)
                                                            }
                                                            val slotShapes = when {
                                                                rowPresets.size == 1 -> ToggleButtonDefaults.shapes()
                                                                colIdx == 0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                                                                colIdx == rowPresets.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                                                                else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                                                            }
                                                            val interactionSource = remember { MutableInteractionSource() }
                                                            ToggleButton(
                                                                checked = isSlotSelected,
                                                                enabled = isHardwareReady,
                                                                onCheckedChange = { onSelectHardwarePreset(presetId) },
                                                                shapes = slotShapes,
                                                                interactionSource = interactionSource,
                                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                                                modifier = Modifier
                                                                    .weight(1f)
                                                                    .animateWidth(interactionSource)
                                                                    .defaultMinSize(minHeight = 48.dp),
                                                            ) {
                                                                Text(
                                                                    text = displaySlotLabel,
                                                                    style = if (isSlotSelected) {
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
                                                if (rowPresets.size == 1) {
                                                    customItem(
                                                        buttonGroupContent = {
                                                            Spacer(modifier = Modifier.weight(1f))
                                                        },
                                                        menuContent = {},
                                                    )
                                                }
                                            }
                                        } else {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                rowPresets.forEach { presetId ->
                                                    val isSlotSelected = state.currentEqPreset == presetId
                                                    val customSlotLabel = appSettings.usbSlotNames[UsbNvramVault.slotKey(activeDacKey, presetId)]
                                                    val displaySlotLabel = customSlotLabel ?: if (caps.protocolFamily == com.reiux.moonpair.bluetooth.UsbProtocolFamily.SYNOPSYS) {
                                                        if (presetId == 0) stringResource(R.string.eq_synopsys_slot_custom)
                                                        else stringResource(R.string.eq_synopsys_slot_factory, presetId)
                                                    } else {
                                                        stringResource(R.string.eq_hw_slot, presetId + 1)
                                                    }
                                                    ThemedPresetTile(
                                                        label = displaySlotLabel,
                                                        selected = isSlotSelected,
                                                        enabled = isHardwareReady,
                                                        onClick = { onSelectHardwarePreset(presetId) },
                                                        modifier = Modifier.weight(1f),
                                                    )
                                                }
                                                if (rowPresets.size == 1) {
                                                    Spacer(modifier = Modifier.weight(1f))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            if (state.isConnected && (caps.supportsHardwareEqPresets || activeVaultEntry != null)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    if (caps.supportsHardwareEqPresets) {
                                        ThemedSecondaryButton(
                                            text = stringResource(R.string.eq_usb_slot_rename),
                                            onClick = {
                                                renameSlotTarget = activeSlot
                                                renameSlotInput = appSettings.usbSlotNames[UsbNvramVault.slotKey(activeDacKey, activeSlot)].orEmpty()
                                            },
                                            height = 36.dp,
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                    if (activeVaultEntry != null) {
                                        ThemedSecondaryButton(
                                            text = stringResource(R.string.eq_usb_restore_factory),
                                            onClick = {
                                                UsbEchoAClient.restoreFactorySlot(activeSlot)
                                                Toast.makeText(
                                                    context,
                                                    context.getString(R.string.eq_usb_restore_factory_toast, activeSlot + 1),
                                                    Toast.LENGTH_SHORT,
                                                ).show()
                                            },
                                            height = 36.dp,
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                item {
                    ThemedCard(
                        contentPadding = PaddingValues(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = stringResource(R.string.eq_pure_dac_inline_title, shortName),
                                style = MaterialTheme.typography.titleMedium,
                                color = tokens.fgPrimary,
                            )
                            Text(
                                text = stringResource(R.string.eq_pure_dac_inline_body),
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.fgSecondary,
                            )
                        }
                    }
                }
            }
        } else {
            item {
                ThemedCard(
                    contentPadding = PaddingValues(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .alpha(if (isHardwareReady) 1f else 0.55f),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = stringResource(R.string.eq_built_in_tunings),
                            style = MaterialTheme.typography.titleMedium,
                            color = tokens.fgPrimary,
                        )
                        val factoryPresets = listOf(
                            0 to stringResource(R.string.eq_preset_reference),
                            1 to stringResource(R.string.eq_preset_basshead),
                            2 to stringResource(R.string.eq_preset_monitor),
                        )
                        when (style) {
                            AppThemeStyle.EXPRESSIVE -> {
                                ButtonGroup(
                                    overflowIndicator = {},
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                                ) {
                                    factoryPresets.forEachIndexed { idx, (presetId, label) ->
                                        val isPresetChecked = state.currentEqPreset == presetId
                                        customItem(
                                            buttonGroupContent = {
                                                val btnShapes = when (idx) {
                                                    0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                                                    factoryPresets.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                                                    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                                                }
                                                val interactionSource = remember { MutableInteractionSource() }
                                                ToggleButton(
                                                    checked = isPresetChecked,
                                                    enabled = isHardwareReady,
                                                    onCheckedChange = { onSelectHardwarePreset(presetId) },
                                                    shapes = btnShapes,
                                                    interactionSource = interactionSource,
                                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 12.dp),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .animateWidth(interactionSource)
                                                        .defaultMinSize(minHeight = 48.dp),
                                                ) {
                                                    Text(
                                                        text = label,
                                                        style = if (isPresetChecked) {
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
                                }
                            }
                            AppThemeStyle.STUDIO -> {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    factoryPresets.forEach { (presetId, label) ->
                                        ThemedPresetTile(
                                            label = label,
                                            selected = state.currentEqPreset == presetId,
                                            enabled = isHardwareReady,
                                            onClick = { onSelectHardwarePreset(presetId) },
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                }
                            }
                            AppThemeStyle.HYPEROS, AppThemeStyle.MONOLITH -> {
                                ThemedSegmentedOptions(
                                    options = factoryPresets.map { it.second },
                                    selectedIndex = factoryPresets.indexOfFirst { it.first == state.currentEqPreset },
                                    onSelect = { idx ->
                                        factoryPresets.getOrNull(idx)?.let { onSelectHardwarePreset(it.first) }
                                    },
                                    enabled = isHardwareReady,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Cross-Device PEQ Library with Squiglink .txt Import & JSON Backup/Restore
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    ThemedSectionHeader(
                        title = stringResource(R.string.eq_saved_presets),
                        modifier = Modifier.weight(1f),
                    )
                    var libraryMenuOpen by remember { mutableStateOf(false) }
                    Box {
                        when (style) {
                            AppThemeStyle.EXPRESSIVE -> {
                                IconButton(
                                    onClick = { libraryMenuOpen = true },
                                    shapes = IconButtonDefaults.shapes(),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.MoreVert,
                                        contentDescription = stringResource(R.string.cd_library_more),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            AppThemeStyle.HYPEROS -> {
                                MiuixIconButton(
                                    onClick = { libraryMenuOpen = true },
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.MoreVert,
                                        contentDescription = stringResource(R.string.cd_library_more),
                                        tint = tokens.fgSecondary,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                            else -> {
                                EqThemedIconButton(
                                    icon = Icons.Rounded.MoreVert,
                                    contentDescription = stringResource(R.string.cd_library_more),
                                    tint = tokens.fgSecondary,
                                    size = 44.dp,
                                    onClick = { libraryMenuOpen = true },
                                )
                            }
                        }
                        DropdownMenu(
                            expanded = libraryMenuOpen,
                            onDismissRequest = { libraryMenuOpen = false },
                            containerColor = if (style == AppThemeStyle.EXPRESSIVE) {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            } else {
                                tokens.cardElevated
                            },
                        ) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.eq_import_txt), color = tokens.fgPrimary) },
                                leadingIcon = { Icon(Icons.Rounded.FileOpen, contentDescription = null, tint = tokens.fgSecondary) },
                                onClick = {
                                    libraryMenuOpen = false
                                    launchImportTxt()
                                },
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        stringResource(R.string.eq_backup),
                                        color = if (savedPresets.isNotEmpty()) tokens.fgPrimary else tokens.fgMuted,
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        Icons.Rounded.Upload,
                                        contentDescription = null,
                                        tint = if (savedPresets.isNotEmpty()) tokens.fgSecondary else tokens.fgMuted,
                                    )
                                },
                                enabled = savedPresets.isNotEmpty(),
                                onClick = {
                                    libraryMenuOpen = false
                                    launchBackupLibrary()
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.eq_restore), color = tokens.fgPrimary) },
                                leadingIcon = { Icon(Icons.Rounded.Download, contentDescription = null, tint = tokens.fgSecondary) },
                                onClick = {
                                    libraryMenuOpen = false
                                    launchRestoreLibrary()
                                },
                            )
                        }
                    }
                }
            }
        }
        if (savedPresets.isEmpty()) {
            item {
                ThemedCard(
                    containerColor = if (style == AppThemeStyle.EXPRESSIVE) {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    } else {
                        tokens.card
                    },
                    contentPadding = PaddingValues(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = stringResource(R.string.eq_saved_empty_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.fgSecondary,
                    )
                }
            }
        } else if (style == AppThemeStyle.EXPRESSIVE) {
            item(key = "expressive_saved_presets") {
                val topShape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomStart = 8.dp, bottomEnd = 8.dp)
                val midShape = RoundedCornerShape(8.dp)
                val botShape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = 24.dp, bottomEnd = 24.dp)
                val singleShape = RoundedCornerShape(24.dp)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    savedPresets.forEachIndexed { idx, preset ->
                        val isSelected = preset.id == lastSavedPresetId
                        val shortOrigin = preset.sourceDevice?.replace("MOONDROP ", "", ignoreCase = true)?.trim()
                        val baseMeta = stringResource(R.string.eq_preset_meta, preset.bands.size, formatSignedDb(preset.preampDb))
                        val subtitle = if (!shortOrigin.isNullOrBlank()) "$baseMeta · $shortOrigin" else baseMeta
                        val cardShape = when {
                            savedPresets.size == 1 -> singleShape
                            idx == 0 -> topShape
                            idx == savedPresets.lastIndex -> botShape
                            else -> midShape
                        }
                        val cardBg by animateColorAsState(
                            targetValue = if (isSelected) {
                                MaterialTheme.colorScheme.secondaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainer
                            },
                            animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                            label = "savedPresetBg_${preset.id}",
                        )
                        val primaryTextColor = if (isSelected) {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }
                        val secondaryTextColor = if (isSelected) {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }

                        Surface(
                            shape = cardShape,
                            color = cardBg,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(cardShape),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(enabled = isHardwareReady) { onApplySavedPreset(preset) }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                PresetSelectionIndicator(
                                    selected = isSelected,
                                    modifier = Modifier.alpha(if (isHardwareReady) 1f else 0.55f),
                                )
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .alpha(if (isHardwareReady) 1f else 0.72f),
                                ) {
                                    Text(
                                        text = preset.name,
                                        style = if (isSelected) {
                                            MaterialTheme.typography.titleSmallEmphasized
                                        } else {
                                            MaterialTheme.typography.titleSmall
                                        },
                                        color = primaryTextColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = secondaryTextColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                val onExportExpressive = {
                                    launchSquiglinkTxtExport(
                                        preset.name,
                                        PeEqCodec.Profile(preset.preampDb, preset.bands),
                                    )
                                }
                                val onShareExpressive = {
                                    val exported = SquiglinkEqParser.formatAsAutoEqText(
                                        preset.name,
                                        PeEqCodec.Profile(preset.preampDb, preset.bands),
                                    )
                                    val share = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.eq_share_subject, preset.name))
                                        putExtra(Intent.EXTRA_TEXT, exported)
                                    }
                                    try {
                                        context.startActivity(Intent.createChooser(share, context.getString(R.string.eq_share_chooser, preset.name)))
                                    } catch (_: ActivityNotFoundException) {
                                        Toast.makeText(context, context.getString(R.string.eq_share_chooser, preset.name), Toast.LENGTH_SHORT).show()
                                    }
                                }
                                if (posture.isCompactWidth) {
                                    var menuExpanded by remember(preset.id) { mutableStateOf(false) }
                                    Box {
                                        IconButton(
                                            onClick = { menuExpanded = true },
                                            shapes = IconButtonDefaults.shapes(),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.MoreVert,
                                                contentDescription = stringResource(R.string.cd_preset_actions),
                                                tint = secondaryTextColor,
                                            )
                                        }
                                        DropdownMenu(
                                            expanded = menuExpanded,
                                            onDismissRequest = { menuExpanded = false },
                                        ) {
                                            DropdownMenuItem(
                                                text = { Text(stringResource(R.string.eq_export_txt)) },
                                                leadingIcon = { Icon(Icons.Rounded.Download, contentDescription = null) },
                                                onClick = {
                                                    menuExpanded = false
                                                    onExportExpressive()
                                                },
                                            )
                                            DropdownMenuItem(
                                                text = { Text(stringResource(R.string.cd_share_preset)) },
                                                leadingIcon = { Icon(Icons.Rounded.Share, contentDescription = null) },
                                                onClick = {
                                                    menuExpanded = false
                                                    onShareExpressive()
                                                },
                                            )
                                            DropdownMenuItem(
                                                text = { Text(stringResource(R.string.cd_delete_preset)) },
                                                leadingIcon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null) },
                                                onClick = {
                                                    menuExpanded = false
                                                    onDeleteCustomPreset(preset.id)
                                                },
                                            )
                                        }
                                    }
                                } else {
                                    IconButton(
                                        onClick = onExportExpressive,
                                        shapes = IconButtonDefaults.shapes(),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Download,
                                            contentDescription = stringResource(R.string.cd_export_txt),
                                            tint = secondaryTextColor,
                                        )
                                    }
                                    IconButton(
                                        onClick = onShareExpressive,
                                        shapes = IconButtonDefaults.shapes(),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Share,
                                            contentDescription = stringResource(R.string.cd_share_preset),
                                            tint = secondaryTextColor,
                                        )
                                    }
                                    IconButton(
                                        onClick = { onDeleteCustomPreset(preset.id) },
                                        shapes = IconButtonDefaults.shapes(),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = stringResource(R.string.cd_delete_preset),
                                            tint = secondaryTextColor,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            items(savedPresets, key = { it.id }) { preset ->
                val isSelected = preset.id == lastSavedPresetId
                val shortOrigin = preset.sourceDevice?.replace("MOONDROP ", "", ignoreCase = true)?.trim()
                val baseMeta = stringResource(R.string.eq_preset_meta, preset.bands.size, formatSignedDb(preset.preampDb))
                val subtitle = if (!shortOrigin.isNullOrBlank()) "$baseMeta · $shortOrigin" else baseMeta
                val isMonolith = style == AppThemeStyle.MONOLITH
                val isHyperOs = style == AppThemeStyle.HYPEROS
                val cardBg = when (style) {
                    AppThemeStyle.HYPEROS -> if (isSelected) tokens.accentFill else tokens.card
                    AppThemeStyle.STUDIO -> if (isSelected) tokens.accentFill else tokens.card
                    AppThemeStyle.MONOLITH, AppThemeStyle.EXPRESSIVE -> if (isSelected) tokens.cardElevated else tokens.card
                }
                val primaryTextColor = if (isSelected) tokens.accent else tokens.fgPrimary
                val secondaryTextColor = tokens.fgSecondary
                val iconTint = if (isSelected) tokens.accent else tokens.fgSecondary

                val onExportPreset = {
                    launchSquiglinkTxtExport(
                        preset.name,
                        PeEqCodec.Profile(preset.preampDb, preset.bands),
                    )
                }
                val onSharePreset = {
                    val exported = SquiglinkEqParser.formatAsAutoEqText(
                        preset.name,
                        PeEqCodec.Profile(preset.preampDb, preset.bands),
                    )
                    val share = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.eq_share_subject, preset.name))
                        putExtra(Intent.EXTRA_TEXT, exported)
                    }
                    try {
                        context.startActivity(Intent.createChooser(share, context.getString(R.string.eq_share_chooser, preset.name)))
                    } catch (_: ActivityNotFoundException) {
                        Toast.makeText(context, context.getString(R.string.eq_share_chooser, preset.name), Toast.LENGTH_SHORT).show()
                    }
                }

                val presetRowContent: @Composable () -> Unit = {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (isHyperOs) Modifier
                                else Modifier
                                    .clickable(enabled = isHardwareReady) { onApplySavedPreset(preset) }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(if (isHyperOs) 10.dp else 8.dp),
                    ) {
                        PresetSelectionIndicator(
                            selected = isSelected,
                            modifier = Modifier.alpha(if (isHardwareReady) 1f else 0.55f),
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .alpha(if (isHardwareReady) 1f else 0.72f),
                        ) {
                            Text(
                                text = if (isMonolith) preset.name.uppercase() else preset.name,
                                style = if (isMonolith) {
                                    MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.3.sp,
                                    )
                                } else {
                                    MaterialTheme.typography.titleSmall
                                },
                                color = primaryTextColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = if (isMonolith) subtitle.uppercase() else subtitle,
                                style = if (isHyperOs) {
                                    MaterialTheme.typography.bodySmall
                                } else {
                                    MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = tokens.monoFont,
                                        fontSize = if (isMonolith) 10.5.sp else 11.5.sp,
                                    )
                                },
                                color = secondaryTextColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (posture.isCompactWidth) {
                            var menuExpanded by remember(preset.id) { mutableStateOf(false) }
                            Box {
                                if (isHyperOs) {
                                    MiuixIconButton(
                                        onClick = { menuExpanded = true },
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.MoreVert,
                                            contentDescription = stringResource(R.string.cd_preset_actions),
                                            tint = iconTint,
                                            modifier = Modifier.size(19.dp),
                                        )
                                    }
                                } else {
                                    EqThemedIconButton(
                                        icon = Icons.Rounded.MoreVert,
                                        contentDescription = stringResource(R.string.cd_preset_actions),
                                        tint = iconTint,
                                        size = 44.dp,
                                        onClick = { menuExpanded = true },
                                    )
                                }
                                DropdownMenu(
                                    expanded = menuExpanded,
                                    onDismissRequest = { menuExpanded = false },
                                    containerColor = tokens.cardElevated,
                                ) {
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.eq_export_txt)) },
                                        leadingIcon = { Icon(Icons.Rounded.Download, contentDescription = null) },
                                        onClick = {
                                            menuExpanded = false
                                            onExportPreset()
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.cd_share_preset)) },
                                        leadingIcon = { Icon(Icons.Rounded.Share, contentDescription = null) },
                                        onClick = {
                                            menuExpanded = false
                                            onSharePreset()
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.cd_delete_preset)) },
                                        leadingIcon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null) },
                                        onClick = {
                                            menuExpanded = false
                                            onDeleteCustomPreset(preset.id)
                                        },
                                    )
                                }
                            }
                        } else if (isHyperOs) {
                            MiuixIconButton(
                                onClick = onExportPreset,
                                minWidth = 36.dp,
                                minHeight = 36.dp,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Download,
                                    contentDescription = stringResource(R.string.cd_export_txt),
                                    tint = iconTint,
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                            MiuixIconButton(
                                onClick = onSharePreset,
                                minWidth = 36.dp,
                                minHeight = 36.dp,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Share,
                                    contentDescription = stringResource(R.string.cd_share_preset),
                                    tint = iconTint,
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                            MiuixIconButton(
                                onClick = { onDeleteCustomPreset(preset.id) },
                                minWidth = 36.dp,
                                minHeight = 36.dp,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = stringResource(R.string.cd_delete_preset),
                                    tint = tokens.fgSecondary,
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                        } else {
                            EqThemedIconButton(
                                icon = Icons.Rounded.Download,
                                contentDescription = stringResource(R.string.cd_export_txt),
                                tint = iconTint,
                                size = 34.dp,
                                onClick = onExportPreset,
                            )
                            EqThemedIconButton(
                                icon = Icons.Rounded.Share,
                                contentDescription = stringResource(R.string.cd_share_preset),
                                tint = iconTint,
                                size = 34.dp,
                                onClick = onSharePreset,
                            )
                            EqThemedIconButton(
                                icon = Icons.Rounded.DeleteOutline,
                                contentDescription = stringResource(R.string.cd_delete_preset),
                                tint = tokens.fgSecondary,
                                size = 34.dp,
                                onClick = { onDeleteCustomPreset(preset.id) },
                            )
                        }
                    }
                }

                if (isHyperOs) {
                    MiuixCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (isSelected) {
                                    Modifier.border(1.dp, tokens.accent.copy(alpha = 0.45f), miuixShape(tokens.cardRadius))
                                } else {
                                    Modifier
                                },
                            ),
                        cornerRadius = tokens.cardRadius,
                        insideMargin = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                        colors = MiuixCardDefaults.defaultColors(color = cardBg),
                        pressFeedbackType = PressFeedbackType.Tilt,
                        showIndication = isHardwareReady,
                        onClick = { if (isHardwareReady) onApplySavedPreset(preset) },
                    ) {
                        presetRowContent()
                    }
                } else {
                    val cardBorder = when (style) {
                        AppThemeStyle.STUDIO -> BorderStroke(
                            width = if (isSelected) 1.dp else 0.75.dp,
                            color = if (isSelected) tokens.accent else tokens.border,
                        )
                        else -> BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) tokens.accent else tokens.border,
                        )
                    }
                    val presetCardShape = RoundedCornerShape(tokens.cardRadius)
                    Surface(
                        shape = presetCardShape,
                        color = cardBg,
                        border = cardBorder,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(presetCardShape),
                    ) {
                        presetRowContent()
                    }
                }
            }
        }
    }

    if (posture.isTabletopPosture) {
        val horizPad = if (isHyperOs) 12.dp else 16.dp
        val itemSpacing = if (isHyperOs) 12.dp else 14.dp
        val paneGap = if (isHyperOs) 12.dp else 16.dp
        CompositionLocalProvider(
            LocalOverscrollFactory provides if (isHyperOs) null else LocalOverscrollFactory.current,
        ) {
            Box(
                modifier = modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter,
            ) {
                val (deskMeasureMod, deskTopHeight) = rememberDeskTopStageSpec(posture)
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 1120.dp)
                        .padding(horizontal = horizPad)
                        .then(deskMeasureMod),
                ) {
                    frGraphCard(
                        Modifier
                            .fillMaxWidth()
                            .height(deskTopHeight),
                    )
                    Spacer(Modifier.height(posture.tabletopVerticalGap(12.dp)))
                    if (posture.isMediumWidth) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(paneGap),
                        ) {
                            LazyColumn(
                                modifier = Modifier
                                    .weight(0.48f)
                                    .fillMaxHeight()
                                    .hyperOsScrollPhysics(isHyperOs),
                                contentPadding = PaddingValues(bottom = listBottomPadding),
                                verticalArrangement = Arrangement.spacedBy(itemSpacing),
                            ) {
                                lockedBannerItems()
                                studioLauncherItems()
                            }
                            LazyColumn(
                                modifier = Modifier
                                    .weight(0.52f)
                                    .fillMaxHeight()
                                    .hyperOsScrollPhysics(isHyperOs),
                                contentPadding = PaddingValues(bottom = listBottomPadding),
                                verticalArrangement = Arrangement.spacedBy(itemSpacing),
                                content = rightPaneItems,
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .hyperOsScrollPhysics(isHyperOs),
                            contentPadding = PaddingValues(bottom = listBottomPadding),
                            verticalArrangement = Arrangement.spacedBy(itemSpacing),
                        ) {
                            lockedBannerItems()
                            studioLauncherItems()
                            rightPaneItems()
                        }
                    }
                }
            }
        }
    } else if (isWideLayout) {
        val startWeight = posture.twoPaneStartWeight(
            defaultWeight = 0.48f,
            leadingRailDp = if (showLeadingRail) 84.dp else 0.dp,
        )
        val endWeight = (1f - startWeight).coerceIn(0.35f, 0.65f)
        val paneGap = posture.twoPaneHorizontalGap(if (isHyperOs) 12.dp else 16.dp)
        CompositionLocalProvider(
            LocalOverscrollFactory provides if (isHyperOs) null else LocalOverscrollFactory.current,
        ) {
            Box(
                modifier = modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 1120.dp)
                        .padding(horizontal = if (isHyperOs) 12.dp else 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(paneGap),
                ) {
                    LazyColumn(
                        modifier = Modifier
                            .weight(startWeight)
                            .fillMaxHeight()
                            .hyperOsScrollPhysics(isHyperOs),
                        contentPadding = PaddingValues(top = 12.dp, bottom = listBottomPadding),
                        verticalArrangement = Arrangement.spacedBy(if (isHyperOs) 12.dp else 14.dp),
                        content = leftPaneItems,
                    )
                    LazyColumn(
                        modifier = Modifier
                            .weight(endWeight)
                            .fillMaxHeight()
                            .hyperOsScrollPhysics(isHyperOs),
                        contentPadding = PaddingValues(top = 12.dp, bottom = listBottomPadding),
                        verticalArrangement = Arrangement.spacedBy(if (isHyperOs) 12.dp else 14.dp),
                        content = rightPaneItems,
                    )
                }
            }
        }
    } else {
        CompositionLocalProvider(
            LocalOverscrollFactory provides if (isHyperOs) null else LocalOverscrollFactory.current,
        ) {
            Box(
                modifier = modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter,
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = posture.adaptiveSheetMaxWidth(680.dp))
                        .hyperOsScrollPhysics(isHyperOs),
                    contentPadding = PaddingValues(
                        start = if (isHyperOs) 12.dp else 16.dp,
                        top = 12.dp,
                        end = if (isHyperOs) 12.dp else 16.dp,
                        bottom = listBottomPadding,
                    ),
                    verticalArrangement = Arrangement.spacedBy(if (isHyperOs) 12.dp else 14.dp),
                ) {
                    leftPaneItems()
                    rightPaneItems()
                }
            }
        }
    }
}

@Composable
private fun AcousticZoneStrip(modifier: Modifier = Modifier) {
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens
    val zones = listOf(
        Triple(
            stringResource(if (style == AppThemeStyle.MONOLITH) R.string.eq_zone_bass_mono else R.string.eq_zone_bass),
            0.365f,
            tokens.eqCurveStart,
        ),
        Triple(
            stringResource(if (style == AppThemeStyle.MONOLITH) R.string.eq_zone_midrange_mono else R.string.eq_zone_midrange),
            0.401f,
            tokens.accent,
        ),
        Triple(
            stringResource(if (style == AppThemeStyle.MONOLITH) R.string.eq_zone_treble_mono else R.string.eq_zone_treble),
            0.234f,
            tokens.eqCurveEnd,
        ),
    )
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        zones.forEach { (label, weight, barColor) ->
            Column(
                modifier = Modifier.weight(weight),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (style == AppThemeStyle.STUDIO) 2.dp else 1.dp)
                        .clip(RoundedCornerShape(1.dp))
                        .background(
                            if (style == AppThemeStyle.STUDIO) barColor.copy(alpha = 0.42f)
                            else tokens.border,
                        ),
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = tokens.monoFont,
                        fontSize = if (style == AppThemeStyle.MONOLITH) 9.5.sp else 10.sp,
                        letterSpacing = if (style == AppThemeStyle.MONOLITH) 0.8.sp else 0.2.sp,
                    ),
                    color = tokens.fgMuted,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun StudioEntryBannerCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    contentDescription: String,
    isPrimary: Boolean,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens
    val cardAlpha = if (enabled) 1f else 0.48f

    when (style) {
        AppThemeStyle.EXPRESSIVE -> {
            val container = if (isPrimary) MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.tertiaryContainer
            val onContainer = if (isPrimary) MaterialTheme.colorScheme.onPrimaryContainer
            else MaterialTheme.colorScheme.onTertiaryContainer
            val badgeBg = if (isPrimary) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.tertiary
            val badgeFg = if (isPrimary) MaterialTheme.colorScheme.onPrimary
            else MaterialTheme.colorScheme.onTertiary
            val badgeShape = if (isPrimary) MaterialShapes.SoftBurst.toShape()
            else MaterialShapes.Flower.toShape()

            val expressiveBannerShape = MaterialTheme.shapes.extraLarge
            Surface(
                onClick = onClick,
                enabled = enabled,
                shape = expressiveBannerShape,
                color = container,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(expressiveBannerShape)
                    .alpha(cardAlpha),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(badgeShape)
                            .background(badgeBg),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = badgeFg,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = if (isPrimary) {
                                MaterialTheme.typography.titleLargeEmphasized
                            } else {
                                MaterialTheme.typography.titleMedium
                            },
                            color = onContainer,
                        )
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = onContainer,
                        )
                    }
                    Icon(
                        imageVector = if (enabled) Icons.AutoMirrored.Rounded.ArrowForward else Icons.Rounded.Lock,
                        contentDescription = if (enabled) contentDescription else stringResource(R.string.cd_connect_to_unlock),
                        tint = onContainer,
                        modifier = Modifier.size(if (enabled) 24.dp else 20.dp),
                    )
                }
            }
        }

        AppThemeStyle.HYPEROS -> {
            MiuixCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(cardAlpha),
                cornerRadius = tokens.cardRadius,
                insideMargin = PaddingValues(0.dp),
                colors = MiuixCardDefaults.defaultColors(color = tokens.card),
            ) {
                SuperArrow(
                    title = title,
                    summary = subtitle,
                    startAction = {
                        Box(
                            modifier = Modifier
                                .padding(end = 12.dp)
                                .size(38.dp)
                                .clip(miuixShape(11.dp))
                                .background(if (isPrimary) tokens.accent else tokens.accentFill),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = if (enabled) contentDescription else stringResource(R.string.cd_connect_to_unlock),
                                tint = if (isPrimary) Color.White else tokens.accent,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    },
                    endActions = {
                        if (!enabled) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = stringResource(R.string.cd_connect_to_unlock),
                                tint = tokens.fgMuted,
                                modifier = Modifier
                                    .padding(end = 4.dp)
                                    .size(18.dp),
                            )
                        }
                    },
                    enabled = enabled,
                    onClick = onClick,
                )
            }
        }

        AppThemeStyle.STUDIO -> {
            val startColor = if (isPrimary) tokens.bannerPrimaryStart else tokens.bannerSecondaryStart
            val endColor = if (isPrimary) tokens.bannerPrimaryEnd else tokens.bannerSecondaryEnd
            val shape = RoundedCornerShape(tokens.cardRadius)

            Surface(
                onClick = onClick,
                enabled = enabled,
                shape = shape,
                color = Color.Transparent,
                border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.18f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .alpha(cardAlpha),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.linearGradient(listOf(startColor, endColor))),
                ) {
                    Canvas(modifier = Modifier.matchParentSize()) {
                        val center = Offset(size.width * 0.88f, size.height * 0.5f)
                        val baseR = size.height * 0.42f
                        drawCircle(
                            color = Color.White.copy(alpha = 0.12f),
                            radius = baseR,
                            center = center,
                            style = Stroke(width = 1.2.dp.toPx()),
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = 0.08f),
                            radius = baseR * 1.65f,
                            center = center,
                            style = Stroke(width = 1.dp.toPx()),
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = 0.045f),
                            radius = baseR * 2.35f,
                            center = center,
                            style = Stroke(width = 1.dp.toPx()),
                        )
                    }
                    Row(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.16f))
                                .border(0.5.dp, Color.White.copy(alpha = 0.28f), CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                            )
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.82f),
                            )
                        }
                        Icon(
                            imageVector = if (enabled) Icons.AutoMirrored.Rounded.KeyboardArrowRight else Icons.Rounded.Lock,
                            contentDescription = if (enabled) contentDescription else stringResource(R.string.cd_connect_to_unlock),
                            tint = Color.White,
                            modifier = Modifier.size(if (enabled) 26.dp else 20.dp),
                        )
                    }
                }
            }
        }

        AppThemeStyle.MONOLITH -> {
            val shape = RoundedCornerShape(tokens.cardRadius)
            val isCrimsonCard = !isPrimary
            val cardBg = if (isCrimsonCard) tokens.accent else tokens.card
            val cardBorder = if (isCrimsonCard) null else BorderStroke(1.dp, tokens.border)
            val titleColor = if (isCrimsonCard) Color.White else tokens.fgPrimary
            val subColor = if (isCrimsonCard) Color.White.copy(alpha = 0.86f) else tokens.fgSecondary
            val badgeBg = if (isCrimsonCard) Color.White.copy(alpha = 0.16f) else tokens.track
            val badgeBorder = if (isCrimsonCard) Color.White.copy(alpha = 0.30f) else tokens.border
            val badgeIconTint = if (isCrimsonCard) Color.White else tokens.fgPrimary

            Surface(
                onClick = onClick,
                enabled = enabled,
                shape = shape,
                color = cardBg,
                border = cardBorder,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .alpha(cardAlpha),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(tokens.innerRadius))
                            .background(badgeBg)
                            .border(1.dp, badgeBorder, RoundedCornerShape(tokens.innerRadius)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = badgeIconTint,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = DotoDisplayFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.sp,
                                letterSpacing = 0.4.sp,
                            ),
                            color = titleColor,
                        )
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 11.5.sp,
                            ),
                            color = subColor,
                        )
                    }
                    Icon(
                        imageVector = if (enabled) Icons.AutoMirrored.Rounded.KeyboardArrowRight else Icons.Rounded.Lock,
                        contentDescription = if (enabled) contentDescription else stringResource(R.string.cd_connect_to_unlock),
                        tint = titleColor,
                        modifier = Modifier.size(if (enabled) 24.dp else 20.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun EqThemedIconButton(
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    size: Dp = 36.dp,
) {
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens
    val isMonolith = style == AppThemeStyle.MONOLITH
    val iconBtnShape = RoundedCornerShape(if (isMonolith) 8.dp else 10.dp)
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = iconBtnShape,
        color = if (isMonolith) tokens.card else tokens.track,
        border = BorderStroke(if (isMonolith) 1.dp else 0.75.dp, tokens.border),
        modifier = modifier
            .size(maxOf(size, 40.dp))
            .clip(iconBtnShape)
            .alpha(if (enabled) 1f else 0.48f),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun CompactLibraryActionButton(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens
    val posture = LocalWindowPosture.current
    val fg = if (enabled) tokens.fgPrimary else tokens.fgMuted

    if (style == AppThemeStyle.HYPEROS) {
        MiuixButton(
            onClick = onClick,
            enabled = enabled,
            cornerRadius = 12.dp,
            minHeight = 38.dp,
            colors = MiuixButtonDefaults.buttonColors(),
            insideMargin = PaddingValues(
                horizontal = if (posture.isCompactWidth) 5.dp else 8.dp,
                vertical = 6.dp,
            ),
            modifier = modifier
                .height(38.dp)
                .alpha(if (enabled) 1f else 0.5f),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(15.dp),
            )
            Spacer(Modifier.width(if (posture.isCompactWidth) 3.dp else 5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                ),
                color = fg,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
        return
    }

    val isMonolith = style == AppThemeStyle.MONOLITH
    val isStudio = style == AppThemeStyle.STUDIO
    val shape = when (style) {
        AppThemeStyle.MONOLITH -> RoundedCornerShape(tokens.innerRadius)
        AppThemeStyle.STUDIO -> RoundedCornerShape(10.dp)
        AppThemeStyle.HYPEROS -> miuixShape(12.dp)
        AppThemeStyle.EXPRESSIVE -> CircleShape
    }

    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = shape,
        color = if (isStudio) tokens.track else Color.Transparent,
        border = when {
            isMonolith -> BorderStroke(1.dp, tokens.border)
            isStudio -> BorderStroke(0.75.dp, tokens.border)
            else -> BorderStroke(0.5.dp, tokens.border)
        },
        modifier = modifier
            .heightIn(min = 44.dp)
            .clip(shape)
            .alpha(if (enabled) 1f else 0.5f),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = if (posture.isCompactWidth) 5.dp else 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(15.dp),
            )
            Spacer(Modifier.width(if (posture.isCompactWidth) 3.dp else 5.dp))
            Text(
                text = if (isMonolith) label.uppercase() else label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = if (isMonolith || isStudio) tokens.monoFont else MaterialTheme.typography.labelMedium.fontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = if (isMonolith) 10.5.sp else 11.5.sp,
                ),
                color = fg,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ThemedPresetTile(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens
    val shape = if (style == AppThemeStyle.HYPEROS) {
        miuixShape(12.dp)
    } else {
        RoundedCornerShape(tokens.innerRadius)
    }

    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = shape,
        color = Color.Transparent,
        border = when (style) {
            AppThemeStyle.HYPEROS -> null
            AppThemeStyle.STUDIO -> if (selected) null else BorderStroke(0.5.dp, tokens.border)
            AppThemeStyle.MONOLITH -> BorderStroke(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) tokens.accent else tokens.border,
            )
            AppThemeStyle.EXPRESSIVE -> null
        },
        modifier = modifier
            .clip(shape)
            .alpha(if (enabled) 1f else 0.48f),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    when {
                        style == AppThemeStyle.HYPEROS && selected -> Modifier.background(tokens.accent)
                        style == AppThemeStyle.STUDIO && selected -> Modifier.background(
                            Brush.linearGradient(listOf(tokens.eqCurveStart, tokens.eqCurveEnd)),
                        )
                        style == AppThemeStyle.MONOLITH && selected -> Modifier.background(tokens.accent)
                        else -> Modifier.background(tokens.track)
                    },
                )
                .padding(horizontal = 10.dp, vertical = 11.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    fontFamily = if (style == AppThemeStyle.MONOLITH) JetBrainsMonoFamily else MaterialTheme.typography.labelLarge.fontFamily,
                ),
                color = when {
                    selected && style == AppThemeStyle.HYPEROS -> Color.White
                    selected && style == AppThemeStyle.STUDIO -> tokens.accentOn
                    selected && style == AppThemeStyle.MONOLITH -> Color.White
                    style == AppThemeStyle.HYPEROS -> tokens.fgPrimary
                    else -> tokens.fgSecondary
                },
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun PresetSelectionIndicator(
    selected: Boolean,
    modifier: Modifier = Modifier,
) {
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.08f else 1.0f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "presetSelScale",
    )

    when (style) {
        AppThemeStyle.EXPRESSIVE -> {
            if (selected) {
                Box(
                    modifier = modifier
                        .size(26.dp)
                        .scale(scale)
                        .clip(MaterialShapes.Clover4Leaf.toShape())
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = stringResource(R.string.action_active),
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(16.dp),
                    )
                }
            } else {
                Surface(
                    modifier = modifier.size(24.dp),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(2.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {}
            }
        }

        AppThemeStyle.HYPEROS -> {
            val indicatorShape = miuixShape(10.dp)
            if (selected) {
                Box(
                    modifier = modifier
                        .size(24.dp)
                        .scale(scale)
                        .clip(indicatorShape)
                        .background(tokens.accent),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = stringResource(R.string.action_active),
                        tint = Color.White,
                        modifier = Modifier.size(15.dp),
                    )
                }
            } else {
                Surface(
                    modifier = modifier.size(24.dp),
                    shape = indicatorShape,
                    color = Color.Transparent,
                    border = BorderStroke(1.5.dp, tokens.fgMuted.copy(alpha = 0.45f)),
                ) {}
            }
        }

        AppThemeStyle.STUDIO -> {
            val shape = RoundedCornerShape(7.dp)
            if (selected) {
                Box(
                    modifier = modifier
                        .size(24.dp)
                        .scale(scale)
                        .clip(shape)
                        .background(tokens.accent),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = stringResource(R.string.action_active),
                        tint = tokens.accentOn,
                        modifier = Modifier.size(15.dp),
                    )
                }
            } else {
                Surface(
                    modifier = modifier.size(24.dp),
                    shape = shape,
                    color = Color.Transparent,
                    border = BorderStroke(0.75.dp, tokens.border),
                ) {}
            }
        }

        AppThemeStyle.MONOLITH -> {
            val shape = RoundedCornerShape(4.dp)
            if (selected) {
                Box(
                    modifier = modifier
                        .size(24.dp)
                        .clip(shape)
                        .background(tokens.accent)
                        .border(1.dp, tokens.accent, shape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = stringResource(R.string.action_active),
                        tint = Color.White,
                        modifier = Modifier.size(15.dp),
                    )
                }
            } else {
                Surface(
                    modifier = modifier.size(24.dp),
                    shape = shape,
                    color = tokens.track,
                    border = BorderStroke(1.5.dp, tokens.border),
                ) {}
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun TargetResponseLibrarySheet(
    entries: List<TargetLibraryEntry>,
    savedPresets: List<SavedEqPreset>,
    selectedTargetId: String?,
    selectedSavedPresetId: String?,
    isLoading: Boolean,
    errorMessage: String?,
    onRetry: () -> Unit,
    onSelectOnlineEntry: (TargetLibraryEntry) -> Unit,
    onSelectSavedPreset: (SavedEqPreset) -> Unit,
    onDismiss: () -> Unit,
) {
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens
    val posture = LocalWindowPosture.current
    var selectedCategory by rememberSaveable { mutableStateOf(TargetCategory.BRAND) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedMeasurer by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedFormFactor by rememberSaveable { mutableStateOf(TargetFormFactor.ALL) }
    var showTypePickerDialog by remember { mutableStateOf(false) }
    var showSourcePickerDialog by remember { mutableStateOf(false) }

    val categoryEntries = remember(entries, selectedCategory) {
        entries.filter { it.category == selectedCategory }
    }

    val measurerCounts = remember(categoryEntries) {
        categoryEntries.groupingBy { it.measurer }.eachCount()
    }

    val availableMeasurers = remember(measurerCounts) {
        val priorityIndex = TargetLibraryRepository.MEASURER_PRIORITY.withIndex().associate { it.value to it.index }
        measurerCounts.keys.sortedWith(
            compareBy<String> { priorityIndex[it] ?: Int.MAX_VALUE }
                .thenByDescending { measurerCounts[it] ?: 0 }
                .thenBy { it.lowercase() },
        )
    }

    val formCounts = remember(categoryEntries) {
        categoryEntries.groupingBy { it.formFactor }.eachCount()
    }

    val availableForms = remember(formCounts) {
        listOf(TargetFormFactor.IN_EAR, TargetFormFactor.OVER_EAR, TargetFormFactor.EARBUD).filter { form ->
            (formCounts[form] ?: 0) > 0
        }
    }

    val effectiveMeasurer = selectedMeasurer?.takeIf { it in availableMeasurers }
    val effectiveForm = selectedFormFactor.takeIf { it == TargetFormFactor.ALL || it in availableForms } ?: TargetFormFactor.ALL

    val allMatchedOnline = remember(categoryEntries, searchQuery, effectiveMeasurer, effectiveForm) {
        val q = searchQuery.trim().lowercase()
        val qTokens = if (q.isEmpty()) emptyList() else q.split(Regex("\\s+")).filter { it.isNotEmpty() }
        categoryEntries.filter { entry ->
            (effectiveMeasurer == null || entry.measurer == effectiveMeasurer) &&
                (effectiveForm == TargetFormFactor.ALL || entry.formFactor == effectiveForm) &&
                (qTokens.isEmpty() || qTokens.all { tok ->
                    entry.name.lowercase().contains(tok) ||
                        entry.originalName.lowercase().contains(tok) ||
                        entry.measurer.lowercase().contains(tok) ||
                        (entry.brandTitle?.lowercase()?.contains(tok) == true) ||
                        (entry.rig?.lowercase()?.contains(tok) == true)
                })
        }
    }

    val filteredOnline = remember(allMatchedOnline) {
        allMatchedOnline.take(200)
    }

    val filteredSaved = remember(savedPresets, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) savedPresets
        else savedPresets.filter { it.name.lowercase().contains(q) }
    }

    val searchBarContent: @Composable () -> Unit = {
        when (style) {
            AppThemeStyle.EXPRESSIVE -> {
                ExpressiveSearchBar(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    placeholder = stringResource(R.string.eq_target_search_hint),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            AppThemeStyle.HYPEROS -> {
                MiuixTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = stringResource(R.string.eq_target_search_hint),
                    textStyle = MiuixTheme.textStyles.main.copy(color = tokens.fgPrimary),
                    singleLine = true,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = stringResource(R.string.action_search),
                            tint = tokens.fgSecondary,
                            modifier = Modifier
                                .padding(start = 12.dp, end = 4.dp)
                                .size(18.dp),
                        )
                    },
                    trailingIcon = if (searchQuery.isNotEmpty()) {
                        {
                            MiuixIconButton(
                                onClick = { searchQuery = "" },
                                modifier = Modifier.size(34.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.action_clear_search),
                                    tint = tokens.fgSecondary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    } else {
                        null
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            AppThemeStyle.STUDIO, AppThemeStyle.MONOLITH -> {
                val isMonolith = style == AppThemeStyle.MONOLITH
                val searchShape = RoundedCornerShape(if (isMonolith) 8.dp else 10.dp)
                Surface(
                    shape = searchShape,
                    color = tokens.track,
                    border = BorderStroke(if (isMonolith) 1.dp else 0.75.dp, tokens.border),
                    tonalElevation = 0.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = stringResource(R.string.action_search),
                            tint = tokens.fgSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = if (isMonolith) {
                                        stringResource(R.string.eq_target_search_hint).uppercase()
                                    } else {
                                        stringResource(R.string.eq_target_search_hint)
                                    },
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontFamily = if (isMonolith) tokens.monoFont else PlusJakartaSansFamily,
                                    ),
                                    color = tokens.fgMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(
                                    color = tokens.fgPrimary,
                                    fontFamily = if (isMonolith) tokens.monoFont else PlusJakartaSansFamily,
                                ),
                                cursorBrush = SolidColor(tokens.accent),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        if (searchQuery.isNotEmpty()) {
                            Surface(
                                onClick = { searchQuery = "" },
                                shape = RoundedCornerShape(if (isMonolith) 6.dp else 8.dp),
                                color = if (isMonolith) tokens.card else tokens.cardElevated,
                                border = BorderStroke(if (isMonolith) 1.dp else 0.75.dp, tokens.border),
                                modifier = Modifier.size(28.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = stringResource(R.string.action_clear_search),
                                        tint = tokens.fgSecondary,
                                        modifier = Modifier.size(15.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val catModelsLabel = stringResource(R.string.eq_cat_models)
    val catReferenceLabel = stringResource(R.string.eq_cat_reference)
    val catSavedLabel = stringResource(R.string.eq_cat_saved)
    val builtInSourceLabel = stringResource(R.string.eq_source_builtin)
    fun localizedCategoryLabel(cat: TargetCategory): String = when (cat) {
        TargetCategory.BRAND -> catModelsLabel
        TargetCategory.STANDARD -> catReferenceLabel
        TargetCategory.MINE -> catSavedLabel
    }
    fun localizedMeasurerLabel(measurer: String): String = when {
        measurer.equals("Built-in", ignoreCase = true) -> builtInSourceLabel
        measurer.equals("Saved", ignoreCase = true) -> catSavedLabel
        else -> measurer
    }

    val categoryTabsContent: @Composable () -> Unit = {
        if (style == AppThemeStyle.EXPRESSIVE) {
            PrimaryTabRow(
                selectedTabIndex = TargetCategory.entries.indexOf(selectedCategory),
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            ) {
                TargetCategory.entries.forEach { cat ->
                    val isTabSelected = selectedCategory == cat
                    Tab(
                        selected = isTabSelected,
                        onClick = {
                            selectedCategory = cat
                            selectedMeasurer = null
                            selectedFormFactor = TargetFormFactor.ALL
                        },
                        text = {
                            Text(
                                text = localizedCategoryLabel(cat),
                                style = if (isTabSelected) {
                                    MaterialTheme.typography.titleSmallEmphasized
                                } else {
                                    MaterialTheme.typography.titleSmall
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                    )
                }
            }
        } else {
            ThemedSegmentedOptions(
                options = TargetCategory.entries.map { localizedCategoryLabel(it) },
                selectedIndex = TargetCategory.entries.indexOf(selectedCategory),
                onSelect = { idx ->
                    selectedCategory = TargetCategory.entries[idx]
                    selectedMeasurer = null
                    selectedFormFactor = TargetFormFactor.ALL
                },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }

    val filterBarContent: @Composable () -> Unit = {
        val activeTypeLabel = when (effectiveForm) {
            TargetFormFactor.IN_EAR -> stringResource(R.string.eq_filter_in_ear)
            TargetFormFactor.OVER_EAR -> stringResource(R.string.eq_filter_over_ear)
            TargetFormFactor.EARBUD -> stringResource(R.string.eq_filter_earbud)
            TargetFormFactor.ALL -> stringResource(R.string.eq_filter_all_types)
        }
        val activeSourceLabel = effectiveMeasurer?.let { localizedMeasurerLabel(it) }
            ?: stringResource(R.string.eq_filter_all_sources)

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            val hasBothFilters = availableForms.size > 1 && availableMeasurers.size > 1
            if (style == AppThemeStyle.EXPRESSIVE) {
                ButtonGroup(
                    overflowIndicator = {},
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                ) {
                    if (availableForms.size > 1) {
                        customItem(
                            buttonGroupContent = {
                                val interactionSource = remember { MutableInteractionSource() }
                                TargetFilterTriggerButton(
                                    label = activeTypeLabel,
                                    icon = Icons.Rounded.Headphones,
                                    active = effectiveForm != TargetFormFactor.ALL,
                                    onClick = { showTypePickerDialog = true },
                                    shapes = if (hasBothFilters) {
                                        ButtonGroupDefaults.connectedLeadingButtonShapes()
                                    } else {
                                        ToggleButtonDefaults.shapes()
                                    },
                                    interactionSource = interactionSource,
                                    modifier = Modifier
                                        .weight(0.45f)
                                        .animateWidth(interactionSource),
                                )
                            },
                            menuContent = {},
                        )
                    }
                    if (availableMeasurers.size > 1) {
                        customItem(
                            buttonGroupContent = {
                                val interactionSource = remember { MutableInteractionSource() }
                                TargetFilterTriggerButton(
                                    label = activeSourceLabel,
                                    icon = Icons.Rounded.FilterList,
                                    active = effectiveMeasurer != null,
                                    onClick = { showSourcePickerDialog = true },
                                    shapes = if (hasBothFilters) {
                                        ButtonGroupDefaults.connectedTrailingButtonShapes()
                                    } else {
                                        ToggleButtonDefaults.shapes()
                                    },
                                    interactionSource = interactionSource,
                                    modifier = Modifier
                                        .weight(if (availableForms.size > 1) 0.55f else 1f)
                                        .animateWidth(interactionSource),
                                )
                            },
                            menuContent = {},
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (availableForms.size > 1) {
                        TargetFilterTriggerButton(
                            label = activeTypeLabel,
                            icon = Icons.Rounded.Headphones,
                            active = effectiveForm != TargetFormFactor.ALL,
                            onClick = { showTypePickerDialog = true },
                            shapes = if (hasBothFilters) {
                                ButtonGroupDefaults.connectedLeadingButtonShapes()
                            } else {
                                ToggleButtonDefaults.shapes()
                            },
                            modifier = Modifier.weight(0.45f),
                        )
                    }
                    if (availableMeasurers.size > 1) {
                        TargetFilterTriggerButton(
                            label = activeSourceLabel,
                            icon = Icons.Rounded.FilterList,
                            active = effectiveMeasurer != null,
                            onClick = { showSourcePickerDialog = true },
                            shapes = if (hasBothFilters) {
                                ButtonGroupDefaults.connectedTrailingButtonShapes()
                            } else {
                                ToggleButtonDefaults.shapes()
                            },
                            modifier = Modifier.weight(if (availableForms.size > 1) 0.55f else 1f),
                        )
                    }
                }
            }

            val hasActiveFilters = effectiveMeasurer != null || effectiveForm != TargetFormFactor.ALL || searchQuery.isNotBlank()
            if (allMatchedOnline.isNotEmpty() && (hasActiveFilters || allMatchedOnline.size > filteredOnline.size)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (allMatchedOnline.size > filteredOnline.size) {
                            stringResource(R.string.eq_filter_showing_top, filteredOnline.size, allMatchedOnline.size)
                        } else {
                            stringResource(R.string.eq_filter_matches_count, allMatchedOnline.size)
                        },
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = if (style == AppThemeStyle.MONOLITH || style == AppThemeStyle.STUDIO) tokens.monoFont else MaterialTheme.typography.labelSmall.fontFamily,
                        ),
                        color = tokens.fgMuted,
                    )
                    if (hasActiveFilters) {
                        when (style) {
                            AppThemeStyle.EXPRESSIVE -> {
                                TextButton(
                                    onClick = {
                                        selectedMeasurer = null
                                        selectedFormFactor = TargetFormFactor.ALL
                                        searchQuery = ""
                                    },
                                    shapes = ButtonDefaults.shapes(),
                                ) {
                                    Text(
                                        text = stringResource(R.string.eq_filter_clear),
                                        style = MaterialTheme.typography.labelLargeEmphasized,
                                    )
                                }
                            }
                            AppThemeStyle.HYPEROS -> {
                                Text(
                                    text = stringResource(R.string.eq_filter_clear),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = tokens.accent,
                                    modifier = Modifier
                                        .clip(miuixShape(8.dp))
                                        .background(tokens.accentFill)
                                        .clickable {
                                            selectedMeasurer = null
                                            selectedFormFactor = TargetFormFactor.ALL
                                            searchQuery = ""
                                        }
                                        .padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                            AppThemeStyle.STUDIO, AppThemeStyle.MONOLITH -> {
                                val isMonolith = style == AppThemeStyle.MONOLITH
                                Surface(
                                    onClick = {
                                        selectedMeasurer = null
                                        selectedFormFactor = TargetFormFactor.ALL
                                        searchQuery = ""
                                    },
                                    shape = RoundedCornerShape(6.dp),
                                    color = tokens.accentFill,
                                    border = BorderStroke(if (isMonolith) 1.dp else 0.75.dp, tokens.accent.copy(alpha = 0.45f)),
                                ) {
                                    Text(
                                        text = if (isMonolith) {
                                            stringResource(R.string.eq_filter_clear).uppercase()
                                        } else {
                                            stringResource(R.string.eq_filter_clear)
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            fontFamily = tokens.monoFont,
                                        ),
                                        color = tokens.accent,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val loadingStateContent: @Composable () -> Unit = {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ThemedSpinner(size = 32.dp)
            Text(
                text = stringResource(R.string.eq_target_loading),
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.fgSecondary,
            )
        }
    }

    val savedEmptyStateContent: @Composable () -> Unit = {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = if (savedPresets.isEmpty()) {
                    stringResource(R.string.eq_target_saved_empty)
                } else {
                    stringResource(R.string.eq_target_saved_no_match, searchQuery)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.fgSecondary,
                textAlign = TextAlign.Center,
            )
        }
    }

    val topShape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomStart = 8.dp, bottomEnd = 8.dp)
    val midShape = RoundedCornerShape(8.dp)
    val botShape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = 24.dp, bottomEnd = 24.dp)
    val singleShape = RoundedCornerShape(24.dp)

    val savedPresetRowItem: @Composable (Int, SavedEqPreset) -> Unit = { idx, preset ->
        val isSelected = selectedSavedPresetId != null && preset.id == selectedSavedPresetId
        val expressiveRowBg by animateColorAsState(
            targetValue = if (isSelected) {
                MaterialTheme.colorScheme.secondaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainer
            },
            animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
            label = "targetSavedBg_${preset.id}",
        )
        val rowBg = when (style) {
            AppThemeStyle.EXPRESSIVE -> expressiveRowBg
            AppThemeStyle.HYPEROS -> if (isSelected) tokens.accentFill else tokens.card
            AppThemeStyle.STUDIO -> if (isSelected) tokens.accentFill else tokens.card
            AppThemeStyle.MONOLITH -> if (isSelected) tokens.track else tokens.card
        }
        val isMonolith = style == AppThemeStyle.MONOLITH
        val savedRowContent: @Composable () -> Unit = {
            Row(
                modifier = if (style == AppThemeStyle.HYPEROS) Modifier else Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                PresetSelectionIndicator(selected = isSelected)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isMonolith) preset.name.uppercase() else preset.name,
                        style = when (style) {
                            AppThemeStyle.EXPRESSIVE -> if (isSelected) MaterialTheme.typography.titleSmallEmphasized else MaterialTheme.typography.titleSmall
                            AppThemeStyle.MONOLITH -> MaterialTheme.typography.titleMedium.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                            )
                            else -> MaterialTheme.typography.titleMedium
                        },
                        color = if (style == AppThemeStyle.EXPRESSIVE) {
                            if (isSelected) MaterialTheme.colorScheme.onSecondaryContainer
                            else MaterialTheme.colorScheme.onSurface
                        } else {
                            if (isSelected) tokens.accent else tokens.fgPrimary
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val subText = stringResource(R.string.eq_target_saved_sub, preset.bands.size)
                    Text(
                        text = if (isMonolith) subText.uppercase() else subText,
                        style = if (style == AppThemeStyle.EXPRESSIVE || style == AppThemeStyle.HYPEROS) {
                            MaterialTheme.typography.bodySmall
                        } else {
                            MaterialTheme.typography.bodySmall.copy(fontFamily = tokens.monoFont)
                        },
                        color = if (style == AppThemeStyle.EXPRESSIVE) {
                            if (isSelected) MaterialTheme.colorScheme.onSecondaryContainer
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            tokens.fgSecondary
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        if (style == AppThemeStyle.HYPEROS) {
            MiuixCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (isSelected) {
                            Modifier.border(1.dp, tokens.accent.copy(alpha = 0.45f), miuixShape(14.dp))
                        } else {
                            Modifier
                        },
                    ),
                cornerRadius = 14.dp,
                insideMargin = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                colors = MiuixCardDefaults.defaultColors(color = rowBg),
                pressFeedbackType = PressFeedbackType.Tilt,
                showIndication = true,
                onClick = { onSelectSavedPreset(preset) },
            ) {
                savedRowContent()
            }
        } else {
            val rowBorder = when (style) {
                AppThemeStyle.EXPRESSIVE -> null
                AppThemeStyle.HYPEROS -> null
                AppThemeStyle.STUDIO -> BorderStroke(if (isSelected) 1.dp else 0.75.dp, if (isSelected) tokens.accent else tokens.border)
                AppThemeStyle.MONOLITH -> BorderStroke(if (isSelected) 1.5.dp else 1.dp, if (isSelected) tokens.accent else tokens.border)
            }
            val rowShape = when (style) {
                AppThemeStyle.EXPRESSIVE -> when {
                    filteredSaved.size == 1 -> singleShape
                    idx == 0 -> topShape
                    idx == filteredSaved.lastIndex -> botShape
                    else -> midShape
                }
                AppThemeStyle.HYPEROS -> miuixShape(14.dp)
                AppThemeStyle.STUDIO, AppThemeStyle.MONOLITH -> RoundedCornerShape(tokens.innerRadius)
            }
            Surface(
                shape = rowShape,
                color = rowBg,
                border = rowBorder,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelectSavedPreset(preset) },
            ) {
                savedRowContent()
            }
        }
    }

    val onlineEmptyStateContent: @Composable () -> Unit = {
        val hasError = !errorMessage.isNullOrBlank()
        val isOfflineError = hasError && (
            errorMessage.contains("UnknownHostException", ignoreCase = true) ||
                errorMessage.contains("Unable to resolve host", ignoreCase = true) ||
                errorMessage.contains("No address associated", ignoreCase = true) ||
                errorMessage.contains("ConnectException", ignoreCase = true) ||
                errorMessage.contains("NoRouteToHostException", ignoreCase = true) ||
                errorMessage.contains("SocketTimeoutException", ignoreCase = true) ||
                errorMessage.contains("Failed to connect", ignoreCase = true) ||
                errorMessage.contains("ENETUNREACH", ignoreCase = true) ||
                errorMessage.contains("Network", ignoreCase = true)
            )
        val emptyIcon = when {
            isOfflineError -> Icons.Rounded.WifiOff
            hasError -> Icons.Rounded.CloudOff
            else -> Icons.Rounded.SearchOff
        }
        val emptyTitle = when {
            isOfflineError -> stringResource(R.string.eq_target_offline_title)
            hasError -> stringResource(R.string.eq_target_load_error_title)
            else -> stringResource(R.string.eq_target_no_match)
        }
        val emptyBody = when {
            isOfflineError -> stringResource(R.string.eq_target_offline_body)
            hasError -> stringResource(R.string.eq_target_load_error_body)
            else -> null
        }
        val showReferenceShortcut = hasError && selectedCategory != TargetCategory.STANDARD
        val onOpenReference = {
            selectedCategory = TargetCategory.STANDARD
            selectedMeasurer = null
            selectedFormFactor = TargetFormFactor.ALL
            searchQuery = ""
        }

        if (style == AppThemeStyle.EXPRESSIVE) {
            Surface(
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 12.dp),
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 28.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(
                                if (hasError) MaterialShapes.SoftBurst.toShape()
                                else MaterialShapes.Clover4Leaf.toShape(),
                            )
                            .background(
                                if (hasError) MaterialTheme.colorScheme.tertiaryContainer
                                else MaterialTheme.colorScheme.secondaryContainer,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = emptyIcon,
                            contentDescription = null,
                            tint = if (hasError) MaterialTheme.colorScheme.onTertiaryContainer
                            else MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(30.dp),
                        )
                    }
                    Text(
                        text = emptyTitle,
                        style = MaterialTheme.typography.titleLargeEmphasized,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                    )
                    if (emptyBody != null) {
                        Text(
                            text = emptyBody,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    if (showReferenceShortcut) {
                        if (posture.isCompactWidth) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                FilledTonalButton(
                                    onClick = onOpenReference,
                                    shapes = ButtonDefaults.shapes(),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp),
                                ) {
                                    Text(
                                        text = stringResource(R.string.eq_target_open_reference),
                                        style = MaterialTheme.typography.labelLarge,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Button(
                                    onClick = onRetry,
                                    shapes = ButtonDefaults.shapes(),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp),
                                ) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.action_retry),
                                        style = MaterialTheme.typography.labelLargeEmphasized,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                FilledTonalButton(
                                    onClick = onOpenReference,
                                    shapes = ButtonDefaults.shapes(),
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp),
                                ) {
                                    Text(
                                        text = stringResource(R.string.eq_target_open_reference),
                                        style = MaterialTheme.typography.labelLarge,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Button(
                                    onClick = onRetry,
                                    shapes = ButtonDefaults.shapes(),
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp),
                                ) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.action_retry),
                                        style = MaterialTheme.typography.labelLargeEmphasized,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    } else {
                        Button(
                            onClick = onRetry,
                            shapes = ButtonDefaults.shapes(),
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.action_retry),
                                style = MaterialTheme.typography.labelLargeEmphasized,
                            )
                        }
                    }
                }
            }
        } else {
            ThemedCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 24.dp),
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(
                                when (style) {
                                    AppThemeStyle.HYPEROS -> miuixShape(14.dp)
                                    AppThemeStyle.MONOLITH -> RoundedCornerShape(10.dp)
                                    else -> RoundedCornerShape(12.dp)
                                },
                            )
                            .background(tokens.accentFill),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = emptyIcon,
                            contentDescription = null,
                            tint = tokens.accent,
                            modifier = Modifier.size(26.dp),
                        )
                    }
                    Text(
                        text = if (style == AppThemeStyle.MONOLITH) emptyTitle.uppercase() else emptyTitle,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = if (style == AppThemeStyle.MONOLITH) DotoDisplayFamily else MaterialTheme.typography.titleMedium.fontFamily,
                        ),
                        color = tokens.fgPrimary,
                        textAlign = TextAlign.Center,
                    )
                    if (emptyBody != null) {
                        Text(
                            text = emptyBody,
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.fgSecondary,
                            textAlign = TextAlign.Center,
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    if (showReferenceShortcut) {
                        if (posture.isCompactWidth) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                ThemedSecondaryButton(
                                    text = stringResource(R.string.eq_target_open_reference),
                                    onClick = onOpenReference,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                ThemedPrimaryButton(
                                    text = stringResource(R.string.action_retry),
                                    icon = Icons.Rounded.Refresh,
                                    onClick = onRetry,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                ThemedSecondaryButton(
                                    text = stringResource(R.string.eq_target_open_reference),
                                    onClick = onOpenReference,
                                    modifier = Modifier.weight(1f),
                                )
                                ThemedPrimaryButton(
                                    text = stringResource(R.string.action_retry),
                                    icon = Icons.Rounded.Refresh,
                                    onClick = onRetry,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    } else {
                        ThemedPrimaryButton(
                            text = stringResource(R.string.action_retry),
                            icon = Icons.Rounded.Refresh,
                            onClick = onRetry,
                        )
                    }
                }
            }
        }
    }

    val onlineEntryRowItem: @Composable (Int, TargetLibraryEntry) -> Unit = { idx, entry ->
        val isSelected = selectedSavedPresetId == null && entry.id == selectedTargetId
        val expressiveRowBg by animateColorAsState(
            targetValue = if (isSelected) {
                MaterialTheme.colorScheme.secondaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainer
            },
            animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
            label = "targetOnlineBg_${entry.id}",
        )
        val rowBg = when (style) {
            AppThemeStyle.EXPRESSIVE -> expressiveRowBg
            AppThemeStyle.HYPEROS -> if (isSelected) tokens.accentFill else tokens.card
            AppThemeStyle.STUDIO -> if (isSelected) tokens.accentFill else tokens.card
            AppThemeStyle.MONOLITH -> if (isSelected) tokens.track else tokens.card
        }
        val isMonolith = style == AppThemeStyle.MONOLITH
        val onlineRowContent: @Composable () -> Unit = {
            Row(
                modifier = if (style == AppThemeStyle.HYPEROS) Modifier else Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                PresetSelectionIndicator(selected = isSelected)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isMonolith) entry.name.uppercase() else entry.name,
                        style = when {
                            style == AppThemeStyle.EXPRESSIVE && isSelected -> MaterialTheme.typography.titleSmallEmphasized
                            isMonolith -> MaterialTheme.typography.titleSmall.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                            )
                            else -> MaterialTheme.typography.titleSmall
                        },
                        color = if (style == AppThemeStyle.EXPRESSIVE) {
                            if (isSelected) MaterialTheme.colorScheme.onSecondaryContainer
                            else MaterialTheme.colorScheme.onSurface
                        } else {
                            if (isSelected) tokens.accent else tokens.fgPrimary
                        },
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val formTag = when (entry.formFactor) {
                        TargetFormFactor.IN_EAR -> stringResource(R.string.eq_filter_in_ear)
                        TargetFormFactor.OVER_EAR -> stringResource(R.string.eq_filter_over_ear)
                        TargetFormFactor.EARBUD -> stringResource(R.string.eq_filter_earbud)
                        TargetFormFactor.ALL -> null
                    }
                    val metaLine = buildList {
                        add(localizedMeasurerLabel(entry.measurer))
                        if (formTag != null) add(formTag)
                        if (!entry.rig.isNullOrBlank()) add(entry.rig)
                        else if (!entry.brandTitle.isNullOrBlank() && !entry.brandTitle.equals(entry.measurer, ignoreCase = true) && !entry.brandTitle.equals("Standard", ignoreCase = true)) {
                            add(entry.brandTitle)
                        }
                    }.joinToString(" · ")
                    Text(
                        text = if (isMonolith) metaLine.uppercase() else metaLine,
                        style = if (style == AppThemeStyle.EXPRESSIVE || style == AppThemeStyle.HYPEROS) {
                            MaterialTheme.typography.labelSmall
                        } else {
                            MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont)
                        },
                        color = if (style == AppThemeStyle.EXPRESSIVE) {
                            if (isSelected) MaterialTheme.colorScheme.onSecondaryContainer
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            tokens.fgSecondary
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        if (style == AppThemeStyle.HYPEROS) {
            MiuixCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (isSelected) {
                            Modifier.border(1.dp, tokens.accent.copy(alpha = 0.45f), miuixShape(14.dp))
                        } else {
                            Modifier
                        },
                    ),
                cornerRadius = 14.dp,
                insideMargin = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                colors = MiuixCardDefaults.defaultColors(color = rowBg),
                pressFeedbackType = PressFeedbackType.Tilt,
                showIndication = true,
                onClick = { onSelectOnlineEntry(entry) },
            ) {
                onlineRowContent()
            }
        } else {
            val rowBorder = when (style) {
                AppThemeStyle.EXPRESSIVE -> null
                AppThemeStyle.HYPEROS -> null
                AppThemeStyle.STUDIO -> BorderStroke(if (isSelected) 1.dp else 0.75.dp, if (isSelected) tokens.accent else tokens.border)
                AppThemeStyle.MONOLITH -> BorderStroke(if (isSelected) 1.5.dp else 1.dp, if (isSelected) tokens.accent else tokens.border)
            }
            val rowShape = when (style) {
                AppThemeStyle.EXPRESSIVE -> when {
                    filteredOnline.size == 1 -> singleShape
                    idx == 0 -> topShape
                    idx == filteredOnline.lastIndex -> botShape
                    else -> midShape
                }
                AppThemeStyle.HYPEROS -> miuixShape(14.dp)
                AppThemeStyle.STUDIO, AppThemeStyle.MONOLITH -> RoundedCornerShape(tokens.innerRadius)
            }
            Surface(
                shape = rowShape,
                color = rowBg,
                border = rowBorder,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelectOnlineEntry(entry) },
            ) {
                onlineRowContent()
            }
        }
    }

    val useCompactSheetLayout = posture.isCompactHeight || posture.isTabletopPosture
    val sheetBody: @Composable () -> Unit = {
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = posture.adaptiveSheetMaxWidth(700.dp))
                    .then(
                        if (posture.isTabletopPosture) {
                            Modifier.height(
                                adaptiveSheetContentMaxHeight(
                                    isHyperOs = style == AppThemeStyle.HYPEROS,
                                    isExpressive = style == AppThemeStyle.EXPRESSIVE,
                                    hasDragHandle = true,
                                ),
                            )
                        } else {
                            Modifier.fillMaxHeight(if (posture.isCompactHeight) 0.95f else 0.82f)
                        },
                    )
                    .imePadding()
                    .padding(horizontal = if (style == AppThemeStyle.HYPEROS) 0.dp else 16.dp),
                verticalArrangement = Arrangement.spacedBy(if (useCompactSheetLayout) 8.dp else 12.dp),
            ) {
                if (style != AppThemeStyle.HYPEROS) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = if (style == AppThemeStyle.MONOLITH) {
                                stringResource(R.string.eq_target_library_title).uppercase()
                            } else {
                                stringResource(R.string.eq_target_library_title)
                            },
                            style = when (style) {
                                AppThemeStyle.MONOLITH -> MaterialTheme.typography.titleLarge.copy(
                                    fontFamily = DotoDisplayFamily,
                                    letterSpacing = 0.4.sp,
                                )
                                AppThemeStyle.EXPRESSIVE -> MaterialTheme.typography.headlineSmallEmphasized
                                else -> MaterialTheme.typography.titleLarge
                            },
                            color = tokens.fgPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        if (style == AppThemeStyle.EXPRESSIVE) {
                            IconButton(
                                onClick = onDismiss,
                                shapes = IconButtonDefaults.shapes(),
                            ) {
                                Icon(
                                    Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.action_close),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        } else {
                            EqThemedIconButton(
                                icon = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.action_close),
                                tint = tokens.fgSecondary,
                                onClick = onDismiss,
                            )
                        }
                    }
                }

                if (useCompactSheetLayout) {
                    CompositionLocalProvider(
                        LocalOverscrollFactory provides if (style == AppThemeStyle.HYPEROS) null else LocalOverscrollFactory.current,
                    ) {
                        LazyColumn(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .hyperOsScrollPhysics(style == AppThemeStyle.HYPEROS),
                            verticalArrangement = Arrangement.spacedBy(if (style == AppThemeStyle.EXPRESSIVE) 6.dp else 8.dp),
                            contentPadding = PaddingValues(bottom = 24.dp),
                        ) {
                            item(key = "compact_search") { searchBarContent() }
                            item(key = "compact_tabs") { categoryTabsContent() }
                            if (selectedCategory != TargetCategory.MINE && (availableMeasurers.size > 1 || availableForms.size > 1)) {
                                item(key = "compact_filters") { filterBarContent() }
                            }
                            if (isLoading && selectedCategory != TargetCategory.MINE) {
                                item(key = "compact_loading") { loadingStateContent() }
                            } else if (selectedCategory == TargetCategory.MINE) {
                                if (filteredSaved.isEmpty()) {
                                    item(key = "compact_saved_empty") { savedEmptyStateContent() }
                                } else {
                                    itemsIndexed(filteredSaved, key = { _, it -> "saved_${it.id}" }) { idx, preset ->
                                        savedPresetRowItem(idx, preset)
                                    }
                                }
                            } else if (filteredOnline.isEmpty()) {
                                item(key = "compact_online_empty") { onlineEmptyStateContent() }
                            } else {
                                itemsIndexed(filteredOnline, key = { _, it -> it.id }) { idx, entry ->
                                    onlineEntryRowItem(idx, entry)
                                }
                            }
                        }
                    }
                } else {
                    searchBarContent()
                    categoryTabsContent()
                    if (selectedCategory != TargetCategory.MINE && (availableMeasurers.size > 1 || availableForms.size > 1)) {
                        filterBarContent()
                    }

                    if (isLoading && selectedCategory != TargetCategory.MINE) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState()),
                            contentAlignment = Alignment.Center,
                        ) {
                            loadingStateContent()
                        }
                    } else if (selectedCategory == TargetCategory.MINE) {
                        if (filteredSaved.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .verticalScroll(rememberScrollState()),
                                contentAlignment = Alignment.Center,
                            ) {
                                savedEmptyStateContent()
                            }
                        } else {
                            CompositionLocalProvider(
                                LocalOverscrollFactory provides if (style == AppThemeStyle.HYPEROS) null else LocalOverscrollFactory.current,
                            ) {
                                LazyColumn(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                        .hyperOsScrollPhysics(style == AppThemeStyle.HYPEROS),
                                    verticalArrangement = Arrangement.spacedBy(if (style == AppThemeStyle.EXPRESSIVE) 4.dp else 8.dp),
                                    contentPadding = PaddingValues(bottom = 24.dp),
                                ) {
                                    itemsIndexed(filteredSaved, key = { _, it -> it.id }) { idx, preset ->
                                        savedPresetRowItem(idx, preset)
                                    }
                                }
                            }
                        }
                    } else if (filteredOnline.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState()),
                            contentAlignment = Alignment.Center,
                        ) {
                            onlineEmptyStateContent()
                        }
                    } else {
                        CompositionLocalProvider(
                            LocalOverscrollFactory provides if (style == AppThemeStyle.HYPEROS) null else LocalOverscrollFactory.current,
                        ) {
                            LazyColumn(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .hyperOsScrollPhysics(style == AppThemeStyle.HYPEROS),
                                verticalArrangement = Arrangement.spacedBy(if (style == AppThemeStyle.EXPRESSIVE) 4.dp else 8.dp),
                                contentPadding = PaddingValues(bottom = 24.dp),
                            ) {
                                itemsIndexed(filteredOnline, key = { _, it -> it.id }) { idx, entry ->
                                    onlineEntryRowItem(idx, entry)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val allTypesLabel = stringResource(R.string.eq_filter_all_types)
    val inEarLabel = stringResource(R.string.eq_filter_in_ear)
    val overEarLabel = stringResource(R.string.eq_filter_over_ear)
    val earbudLabel = stringResource(R.string.eq_filter_earbud)
    val allSourcesLabel = stringResource(R.string.eq_filter_all_sources)

    val typePickerOptions = remember(categoryEntries.size, availableForms, formCounts, allTypesLabel, inEarLabel, overEarLabel, earbudLabel) {
        buildList {
            add(TargetFilterOption(key = TargetFormFactor.ALL.name, label = allTypesLabel, count = categoryEntries.size))
            availableForms.forEach { form ->
                val lbl = when (form) {
                    TargetFormFactor.IN_EAR -> inEarLabel
                    TargetFormFactor.OVER_EAR -> overEarLabel
                    TargetFormFactor.EARBUD -> earbudLabel
                    TargetFormFactor.ALL -> allTypesLabel
                }
                add(TargetFilterOption(key = form.name, label = lbl, count = formCounts[form] ?: 0))
            }
        }
    }

    val sourcePickerOptions = remember(categoryEntries.size, availableMeasurers, measurerCounts, allSourcesLabel, builtInSourceLabel, catSavedLabel) {
        buildList {
            add(TargetFilterOption(key = "__ALL__", label = allSourcesLabel, count = categoryEntries.size))
            availableMeasurers.forEach { measurer ->
                add(TargetFilterOption(key = measurer, label = localizedMeasurerLabel(measurer), count = measurerCounts[measurer] ?: 0))
            }
        }
    }

    if (style == AppThemeStyle.HYPEROS) {
        WindowBottomSheet(
            show = true,
            title = stringResource(R.string.eq_target_library_title),
            sheetMaxWidth = posture.adaptiveSheetMaxWidth(640.dp),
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
                sheetMaxWidth = posture.adaptiveSheetMaxWidth(640.dp),
                shape = MaterialTheme.shapes.extraLarge,
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentWindowInsets = { adaptiveSheetWindowInsets(640) },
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
                sheetMaxWidth = posture.adaptiveSheetMaxWidth(640.dp),
                shape = RoundedCornerShape(topStart = tokens.cardRadius, topEnd = tokens.cardRadius),
                containerColor = tokens.cardElevated,
                contentWindowInsets = { adaptiveSheetWindowInsets(640) },
                dragHandle = null,
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    com.reiux.moonpair.ui.components.ThemedSheetDragHandle()
                    sheetBody()
                }
            }
        }
    }

    TargetFilterPickerDialog(
        show = showTypePickerDialog,
        title = stringResource(R.string.eq_filter_type_title),
        icon = Icons.Rounded.Headphones,
        isSourceDialog = false,
        options = typePickerOptions,
        selectedKey = effectiveForm.name,
        onSelect = { key ->
            selectedFormFactor = TargetFormFactor.entries.firstOrNull { it.name == key } ?: TargetFormFactor.ALL
            showTypePickerDialog = false
        },
        onDismiss = { showTypePickerDialog = false },
    )

    TargetFilterPickerDialog(
        show = showSourcePickerDialog,
        title = stringResource(R.string.eq_filter_source_title),
        icon = Icons.Rounded.FilterList,
        isSourceDialog = true,
        options = sourcePickerOptions,
        selectedKey = effectiveMeasurer ?: "__ALL__",
        onSelect = { key ->
            selectedMeasurer = if (key == "__ALL__") null else key
            showSourcePickerDialog = false
        },
        onDismiss = { showSourcePickerDialog = false },
    )
}

private data class TargetFilterOption(
    val key: String,
    val label: String,
    val count: Int,
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun TargetFilterTriggerButton(
    label: String,
    icon: ImageVector,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shapes: ToggleButtonShapes = ToggleButtonDefaults.shapes(),
    interactionSource: MutableInteractionSource? = null,
) {
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens
    val posture = LocalWindowPosture.current
    val horizPad = if (posture.isCompactWidth) 8.dp else 12.dp

    if (style == AppThemeStyle.EXPRESSIVE) {
        ToggleButton(
            checked = active,
            onCheckedChange = { onClick() },
            shapes = shapes,
            interactionSource = interactionSource,
            contentPadding = PaddingValues(horizontal = horizPad, vertical = 10.dp),
            modifier = modifier.defaultMinSize(minHeight = 48.dp),
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = if (active) {
                    MaterialTheme.typography.labelLargeEmphasized
                } else {
                    MaterialTheme.typography.labelLarge
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            Spacer(Modifier.width(4.dp))
            Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, modifier = Modifier.size(17.dp))
        }
        return
    }

    val isMonolith = style == AppThemeStyle.MONOLITH
    val isStudio = style == AppThemeStyle.STUDIO
    val btnShape = when (style) {
        AppThemeStyle.HYPEROS -> miuixShape(12.dp)
        AppThemeStyle.MONOLITH -> RoundedCornerShape(10.dp)
        AppThemeStyle.STUDIO -> RoundedCornerShape(10.dp)
        AppThemeStyle.EXPRESSIVE -> CircleShape
    }
    val bgColor = if (active) tokens.accent else tokens.track
    val fgColor = if (active) tokens.accentOn else tokens.fgPrimary
    val border = when {
        active && isStudio -> BorderStroke(0.75.dp, tokens.accentBright.copy(alpha = 0.45f))
        active && isMonolith -> BorderStroke(1.dp, tokens.accent)
        active -> null
        isMonolith -> BorderStroke(1.dp, tokens.border)
        isStudio -> BorderStroke(0.75.dp, tokens.border)
        else -> null
    }

    Surface(
        onClick = onClick,
        shape = btnShape,
        color = bgColor,
        border = border,
        modifier = modifier.height(40.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = horizPad),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fgColor,
                modifier = Modifier.size(15.dp),
            )
            Text(
                text = if (isMonolith) label.uppercase() else label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                    fontFamily = if (isMonolith || isStudio) JetBrainsMonoFamily else MaterialTheme.typography.labelMedium.fontFamily,
                ),
                color = fgColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = null,
                tint = fgColor,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun TargetFilterPickerDialog(
    show: Boolean,
    title: String,
    icon: ImageVector,
    isSourceDialog: Boolean,
    options: List<TargetFilterOption>,
    selectedKey: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens
    val posture = LocalWindowPosture.current
    val isExpressive = style == AppThemeStyle.EXPRESSIVE
    val isMonolith = style == AppThemeStyle.MONOLITH
    val isStudio = style == AppThemeStyle.STUDIO
    val topShape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomStart = 8.dp, bottomEnd = 8.dp)
    val midShape = RoundedCornerShape(8.dp)
    val botShape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = 24.dp, bottomEnd = 24.dp)
    val singleShape = RoundedCornerShape(24.dp)

    val listMaxHeight = if (posture.isTabletopPosture) {
        (posture.tabletopBottomPaneHeight() - 140.dp).coerceIn(110.dp, 220.dp)
    } else {
        (posture.screenHeightDp * 0.42f).dp.coerceIn(130.dp, 360.dp)
    }

    val listContent: @Composable () -> Unit = {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = listMaxHeight)
                .hyperOsScrollPhysics(style == AppThemeStyle.HYPEROS),
            verticalArrangement = Arrangement.spacedBy(if (isExpressive) 4.dp else 6.dp),
        ) {
            itemsIndexed(options, key = { _, opt -> opt.key }) { idx, opt ->
                val isSelected = opt.key == selectedKey
                val expressiveRowBg by animateColorAsState(
                    targetValue = if (isSelected) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainer
                    },
                    animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                    label = "filterOptBg_${opt.key}",
                )
                val rowBg = when {
                    isExpressive -> expressiveRowBg
                    isSelected -> tokens.accentFill
                    else -> tokens.track.copy(alpha = 0.65f)
                }
                val rowShape = when (style) {
                    AppThemeStyle.HYPEROS -> miuixShape(12.dp)
                    AppThemeStyle.MONOLITH -> RoundedCornerShape(10.dp)
                    AppThemeStyle.STUDIO -> RoundedCornerShape(12.dp)
                    AppThemeStyle.EXPRESSIVE -> when {
                        options.size == 1 -> singleShape
                        idx == 0 -> topShape
                        idx == options.lastIndex -> botShape
                        else -> midShape
                    }
                }
                val rowBorder = when {
                    isExpressive -> null
                    isSelected && style == AppThemeStyle.HYPEROS -> BorderStroke(1.dp, tokens.accent.copy(alpha = 0.35f))
                    isMonolith -> BorderStroke(if (isSelected) 1.5.dp else 1.dp, if (isSelected) tokens.accent else tokens.border)
                    isStudio -> BorderStroke(if (isSelected) 1.dp else 0.5.dp, if (isSelected) tokens.accent else tokens.border)
                    else -> null
                }

                Surface(
                    onClick = { onSelect(opt.key) },
                    shape = rowShape,
                    color = rowBg,
                    border = rowBorder,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(rowShape),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 13.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (isExpressive && isSelected) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(MaterialShapes.Clover4Leaf.toShape())
                                    .background(MaterialTheme.colorScheme.primary),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(13.dp),
                                )
                            }
                        } else if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = tokens.accent,
                                modifier = Modifier.size(17.dp),
                            )
                        }
                        Text(
                            text = if (isMonolith) opt.label.uppercase() else opt.label,
                            style = if (isExpressive) {
                                if (isSelected) MaterialTheme.typography.titleSmallEmphasized
                                else MaterialTheme.typography.titleSmall
                            } else {
                                MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                    fontFamily = if (isMonolith) JetBrainsMonoFamily else MaterialTheme.typography.bodyMedium.fontFamily,
                                )
                            },
                            color = when {
                                isExpressive && isSelected -> MaterialTheme.colorScheme.onSecondaryContainer
                                isExpressive -> MaterialTheme.colorScheme.onSurface
                                isSelected -> tokens.accent
                                else -> tokens.fgPrimary
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Surface(
                            shape = when (style) {
                                AppThemeStyle.HYPEROS -> miuixShape(8.dp)
                                AppThemeStyle.STUDIO, AppThemeStyle.MONOLITH -> RoundedCornerShape(6.dp)
                                AppThemeStyle.EXPRESSIVE -> CircleShape
                            },
                            color = when {
                                isExpressive && isSelected -> MaterialTheme.colorScheme.secondary
                                isExpressive -> MaterialTheme.colorScheme.surfaceContainerHigh
                                isSelected -> tokens.accent.copy(alpha = 0.18f)
                                else -> tokens.card
                            },
                            border = when {
                                isMonolith -> BorderStroke(1.dp, if (isSelected) tokens.accent.copy(alpha = 0.55f) else tokens.border)
                                isStudio -> BorderStroke(0.5.dp, if (isSelected) tokens.accent.copy(alpha = 0.45f) else tokens.border)
                                else -> null
                            },
                        ) {
                            Text(
                                text = opt.count.toString(),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = if (isMonolith || isStudio) JetBrainsMonoFamily else MaterialTheme.typography.labelSmall.fontFamily,
                                ),
                                color = when {
                                    isExpressive && isSelected -> MaterialTheme.colorScheme.onSecondary
                                    isExpressive -> MaterialTheme.colorScheme.onSurfaceVariant
                                    isSelected -> tokens.accent
                                    else -> tokens.fgSecondary
                                },
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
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
            Column(
                modifier = Modifier.heightIn(max = posture.adaptiveDialogMaxHeight()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                listContent()
                MiuixTextButton(
                    text = stringResource(R.string.action_cancel),
                    onClick = onDismiss,
                    colors = MiuixButtonDefaults.textButtonColors(),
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
            modifier = adaptiveEdgeToEdgeDialogModifier(maxWidth = 480.dp),
            shape = MaterialTheme.shapes.extraLarge,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 0.dp,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            icon = if (posture.isTabletopPosture) null else {
                {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(if (isSourceDialog) MaterialShapes.SoftBurst.toShape() else MaterialShapes.Gem.toShape())
                            .background(MaterialTheme.colorScheme.secondaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(21.dp),
                        )
                    }
                }
            },
            title = {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmallEmphasized,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            text = {
                ApplyDeskModeDialogGravity()
                Box(modifier = Modifier.heightIn(max = adaptiveAlertDialogBodyMaxHeight(hasIcon = false))) {
                    listContent()
                }
            },
            confirmButton = {
                Button(
                    onClick = onDismiss,
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp),
                ) {
                    Text(
                        text = stringResource(R.string.action_close),
                        style = MaterialTheme.typography.labelLargeEmphasized,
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
                    listContent()
                    ThemedSecondaryButton(
                        text = stringResource(R.string.action_close),
                        onClick = onDismiss,
                        height = 48.dp,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

private fun formatSignedDb(db: Float): String {
    val sign = if (db > 0.05f) "+" else ""
    return "$sign${"%.1f".format(db)} dB"
}
