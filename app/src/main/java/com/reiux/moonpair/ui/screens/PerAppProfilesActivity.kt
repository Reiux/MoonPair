package com.reiux.moonpair.ui.screens

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Hearing
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.reiux.moonpair.R
import com.reiux.moonpair.bluetooth.AncMode
import com.reiux.moonpair.bluetooth.BluetoothMonitorService
import com.reiux.moonpair.bluetooth.MoondropStateStore
import com.reiux.moonpair.prefs.AppPreferences
import com.reiux.moonpair.prefs.AppThemeStyle
import com.reiux.moonpair.prefs.LocaleHelper
import com.reiux.moonpair.prefs.PerAppProfileRule
import com.reiux.moonpair.prefs.SavedEqPreset
import com.reiux.moonpair.service.PerAppProfileMonitor
import com.reiux.moonpair.service.SceneAutomationEngine
import com.reiux.moonpair.ui.components.ThemedSelectableChip
import com.reiux.moonpair.usb.UsbEchoAClient
import com.reiux.moonpair.ui.components.AppThemeBackdrop
import com.reiux.moonpair.ui.components.ExpressiveSearchBar
import com.reiux.moonpair.ui.components.ExpressiveSwitch
import com.reiux.moonpair.ui.components.ThemedCard
import com.reiux.moonpair.ui.components.ThemedDivider
import com.reiux.moonpair.ui.components.ThemedPrimaryButton
import com.reiux.moonpair.ui.components.ThemedSecondaryButton
import com.reiux.moonpair.ui.components.ThemedSectionHeader
import com.reiux.moonpair.ui.components.ThemedSegmentedOptions
import com.reiux.moonpair.ui.components.ThemedSubScreenTopBar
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
import com.reiux.moonpair.ui.theme.MoonPairTheme
import com.reiux.moonpair.ui.theme.PlusJakartaSansFamily
import com.reiux.moonpair.ui.theme.rememberDeskTopStageSpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.Button as MiuixButton
import top.yukonga.miuix.kmp.basic.ButtonDefaults as MiuixButtonDefaults
import top.yukonga.miuix.kmp.basic.Card as MiuixCard
import top.yukonga.miuix.kmp.basic.CardDefaults as MiuixCardDefaults
import top.yukonga.miuix.kmp.basic.IconButton as MiuixIconButton
import top.yukonga.miuix.kmp.basic.TextButton as MiuixTextButton
import top.yukonga.miuix.kmp.basic.TextField as MiuixTextField
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.extra.SuperSwitch
import top.yukonga.miuix.kmp.extra.WindowBottomSheet
import top.yukonga.miuix.kmp.theme.miuixShape

class PerAppProfilesActivity : ComponentActivity() {

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.wrapContext(newBase))
    }

    private var usageGrantedState = mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
        AppPreferences.init(this)
        usageGrantedState.value = PerAppProfileMonitor.hasUsageStatsPermission(this)

        setContent {
            MoonPairTheme {
                val settings by AppPreferences.settings.collectAsState()
                val hasUsageAccess by usageGrantedState

                PerAppProfilesScreen(
                    enabled = settings.perAppProfilesEnabled,
                    hasUsageAccess = hasUsageAccess,
                    rules = settings.perAppRules,
                    savedPresets = settings.savedEqPresets,
                    onToggleEnabled = { next ->
                        AppPreferences.setPerAppProfilesEnabled(this, next)
                        if (next) {
                            if (BluetoothMonitorService.canStartConnectedDeviceFgs(this)) {
                                BluetoothMonitorService.start(this)
                            }
                            PerAppProfileMonitor.start(this)
                        } else {
                            PerAppProfileMonitor.stop()
                        }
                    },
                    onOpenUsageAccessSettings = {
                        try {
                            startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
                        } catch (_: Throwable) {
                        }
                    },
                    onSaveRule = { rule ->
                        AppPreferences.upsertPerAppRule(this, rule)
                        if (settings.perAppProfilesEnabled) {
                            PerAppProfileMonitor.start(this)
                        }
                    },
                    onDeleteRule = { pkg ->
                        AppPreferences.deletePerAppRule(this, pkg)
                    },
                    onBack = { finish() },
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        val granted = PerAppProfileMonitor.hasUsageStatsPermission(this)
        usageGrantedState.value = granted
        if (granted && AppPreferences.settings.value.perAppProfilesEnabled) {
            PerAppProfileMonitor.start(this)
        }
    }
}

@Composable
internal fun PerAppProfilesRoute(
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    val settings by AppPreferences.settings.collectAsState()
    var hasUsageAccess by remember { mutableStateOf(PerAppProfileMonitor.hasUsageStatsPermission(context)) }

    androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                val granted = PerAppProfileMonitor.hasUsageStatsPermission(context)
                hasUsageAccess = granted
                if (granted && AppPreferences.settings.value.perAppProfilesEnabled) {
                    PerAppProfileMonitor.start(context)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    PerAppProfilesScreen(
        enabled = settings.perAppProfilesEnabled,
        hasUsageAccess = hasUsageAccess,
        rules = settings.perAppRules,
        savedPresets = settings.savedEqPresets,
        onToggleEnabled = { next ->
            AppPreferences.setPerAppProfilesEnabled(context, next)
            if (next) {
                if (BluetoothMonitorService.canStartConnectedDeviceFgs(context)) {
                    BluetoothMonitorService.start(context)
                }
                PerAppProfileMonitor.start(context)
            } else {
                PerAppProfileMonitor.stop()
            }
        },
        onOpenUsageAccessSettings = {
            try {
                context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
            } catch (_: Throwable) {
            }
        },
        onSaveRule = { rule ->
            AppPreferences.upsertPerAppRule(context, rule)
            if (settings.perAppProfilesEnabled) {
                PerAppProfileMonitor.start(context)
            }
        },
        onDeleteRule = { pkg ->
            AppPreferences.deletePerAppRule(context, pkg)
        },
        onBack = onBack,
    )
}

private data class LaunchableAppItem(
    val packageName: String,
    val label: String,
    val icon: Bitmap?,
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)
@Composable
private fun PerAppProfilesScreen(
    enabled: Boolean,
    hasUsageAccess: Boolean,
    rules: List<PerAppProfileRule>,
    savedPresets: List<SavedEqPreset>,
    onToggleEnabled: (Boolean) -> Unit,
    onOpenUsageAccessSettings: () -> Unit,
    onSaveRule: (PerAppProfileRule) -> Unit,
    onDeleteRule: (String) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens
    val posture = LocalWindowPosture.current
    val isExpressive = style == AppThemeStyle.EXPRESSIVE
    val isHyperOs = style == AppThemeStyle.HYPEROS
    val isMonolith = style == AppThemeStyle.MONOLITH
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    var showAppPicker by rememberSaveable { mutableStateOf(false) }
    var editingRule by remember { mutableStateOf<PerAppProfileRule?>(null) }
    var lastHyperOsRule by remember { mutableStateOf<PerAppProfileRule?>(null) }
    if (editingRule != null) {
        lastHyperOsRule = editingRule
    }
    var installedApps by remember { mutableStateOf<List<LaunchableAppItem>>(emptyList()) }

    LaunchedEffect(Unit) {
        installedApps = withContext(Dispatchers.IO) {
            loadLaunchableApps(context.packageManager, context.packageName)
        }
    }

    val appIconMap = remember(installedApps) {
        installedApps.associate { it.packageName to it.icon }
    }

    val onPickApp: (LaunchableAppItem) -> Unit = { app ->
        showAppPicker = false
        editingRule = rules.firstOrNull { it.packageName == app.packageName }
            ?: PerAppProfileRule(
                packageName = app.packageName,
                appLabel = app.label,
                ancModeName = null,
                eqPresetId = savedPresets.firstOrNull()?.id,
                revertOnExit = false,
            )
    }

    if (isHyperOs) {
        AppPickerBottomSheet(
            show = showAppPicker,
            apps = installedApps,
            existingPackages = rules.map { it.packageName }.toSet(),
            onPick = onPickApp,
            onDismiss = { showAppPicker = false },
        )
    } else if (showAppPicker) {
        AppPickerBottomSheet(
            show = true,
            apps = installedApps,
            existingPackages = rules.map { it.packageName }.toSet(),
            onPick = onPickApp,
            onDismiss = { showAppPicker = false },
        )
    }

    if (isHyperOs) {
        val activeRule = editingRule ?: lastHyperOsRule
        if (activeRule != null) {
            RuleEditorDialog(
                show = editingRule != null,
                initial = activeRule,
                savedPresets = savedPresets,
                onDismiss = { editingRule = null },
                onDismissFinished = { if (editingRule == null) lastHyperOsRule = null },
                onSave = { updated ->
                    onSaveRule(updated)
                    editingRule = null
                },
            )
        }
    } else {
        editingRule?.let { rule ->
            RuleEditorDialog(
                show = true,
                initial = rule,
                savedPresets = savedPresets,
                onDismiss = { editingRule = null },
                onSave = { updated ->
                    onSaveRule(updated)
                    editingRule = null
                },
            )
        }
    }

    val isWideLayout = posture.isTwoPaneContent
    val navBottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val horizontalPad = if (isHyperOs) 12.dp else 16.dp
    val topShape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomStart = 8.dp, bottomEnd = 8.dp)
    val midShape = RoundedCornerShape(8.dp)
    val botShape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = 24.dp, bottomEnd = 24.dp)

    val controlsPaneItems: LazyListScope.() -> Unit = {
        // Master opt-in switch card
        item {
            if (isExpressive) {
                Surface(
                    onClick = { onToggleEnabled(!enabled) },
                    shape = MaterialTheme.shapes.extraLarge,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.extraLarge),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(MaterialShapes.Cookie9Sided.toShape())
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.per_app_enable_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = stringResource(R.string.per_app_enable_sub),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        ExpressiveSwitch(
                            checked = enabled,
                            onCheckedChange = onToggleEnabled,
                        )
                    }
                }
            } else if (isHyperOs) {
                MiuixCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = tokens.cardRadius,
                    insideMargin = PaddingValues(0.dp),
                    colors = MiuixCardDefaults.defaultColors(color = tokens.cardElevated),
                ) {
                    SuperSwitch(
                        checked = enabled,
                        onCheckedChange = onToggleEnabled,
                        title = stringResource(R.string.per_app_enable_title),
                        summary = stringResource(R.string.per_app_enable_sub),
                        startAction = {
                            Box(
                                modifier = Modifier
                                    .padding(end = 14.dp)
                                    .size(40.dp)
                                    .clip(miuixShape(12.dp))
                                    .background(tokens.accentFill),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = tokens.accent,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        },
                    )
                }
            } else {
                ThemedCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = tokens.cardElevated,
                    contentPadding = PaddingValues(0.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(role = Role.Switch) { onToggleEnabled(!enabled) }
                            .padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        val badgeShape = RoundedCornerShape(10.dp)
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(badgeShape)
                                .background(tokens.accentFill)
                                .border(
                                    width = if (isMonolith) 1.dp else 0.5.dp,
                                    color = tokens.accent.copy(alpha = 0.45f),
                                    shape = badgeShape,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = tokens.accent,
                                modifier = Modifier.size(21.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isMonolith) {
                                    stringResource(R.string.per_app_enable_title).uppercase()
                                } else {
                                    stringResource(R.string.per_app_enable_title)
                                },
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = if (isMonolith) JetBrainsMonoFamily else PlusJakartaSansFamily,
                                    fontWeight = if (isMonolith) FontWeight.Bold else MaterialTheme.typography.titleMedium.fontWeight,
                                ),
                                color = tokens.fgPrimary,
                            )
                            Text(
                                text = stringResource(R.string.per_app_enable_sub),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = if (isMonolith) JetBrainsMonoFamily else MaterialTheme.typography.bodySmall.fontFamily,
                                ),
                                color = tokens.fgSecondary,
                            )
                        }
                        ExpressiveSwitch(
                            checked = enabled,
                            onCheckedChange = onToggleEnabled,
                        )
                    }
                }
            }
        }

        // Behavior switches (Keep active while playing + Switch during calls) matching the active theme symmetrically
        item {
            val sceneSettings by AppPreferences.settings.collectAsState()
            val onToggleVoice: (Boolean) -> Unit = { next ->
                AppPreferences.setVoiceCallAutoSceneEnabled(context, next)
                if (next) PerAppProfileMonitor.start(context)
            }
            if (isHyperOs) {
                MiuixCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = tokens.cardRadius,
                    insideMargin = PaddingValues(0.dp),
                    colors = MiuixCardDefaults.defaultColors(color = tokens.card),
                ) {
                    SuperSwitch(
                        checked = sceneSettings.playbackGraceHoldEnabled,
                        onCheckedChange = { AppPreferences.setPlaybackGraceHoldEnabled(context, it) },
                        title = stringResource(R.string.scene_playback_grace_title),
                        summary = stringResource(R.string.scene_playback_grace_sub),
                    )
                    SuperSwitch(
                        checked = sceneSettings.voiceCallAutoSceneEnabled,
                        onCheckedChange = onToggleVoice,
                        title = stringResource(R.string.scene_voice_call_title),
                        summary = stringResource(R.string.scene_voice_call_sub),
                    )
                }
            } else if (isExpressive) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Surface(
                        onClick = { AppPreferences.setPlaybackGraceHoldEnabled(context, !sceneSettings.playbackGraceHoldEnabled) },
                        shape = topShape,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth().clip(topShape),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.scene_playback_grace_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = stringResource(R.string.scene_playback_grace_sub),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            ExpressiveSwitch(
                                checked = sceneSettings.playbackGraceHoldEnabled,
                                onCheckedChange = { AppPreferences.setPlaybackGraceHoldEnabled(context, it) },
                            )
                        }
                    }
                    Surface(
                        onClick = { onToggleVoice(!sceneSettings.voiceCallAutoSceneEnabled) },
                        shape = botShape,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth().clip(botShape),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.scene_voice_call_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = stringResource(R.string.scene_voice_call_sub),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            ExpressiveSwitch(
                                checked = sceneSettings.voiceCallAutoSceneEnabled,
                                onCheckedChange = onToggleVoice,
                            )
                        }
                    }
                }
            } else {
                ThemedCard(
                    contentPadding = PaddingValues(0.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(topStart = tokens.cardRadius, topEnd = tokens.cardRadius))
                                .clickable(role = Role.Switch) {
                                    AppPreferences.setPlaybackGraceHoldEnabled(context, !sceneSettings.playbackGraceHoldEnabled)
                                }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isMonolith) stringResource(R.string.scene_playback_grace_title).uppercase() else stringResource(R.string.scene_playback_grace_title),
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = if (isMonolith) JetBrainsMonoFamily else MaterialTheme.typography.titleSmall.fontFamily,
                                    ),
                                    color = tokens.fgPrimary,
                                )
                                Text(
                                    text = stringResource(R.string.scene_playback_grace_sub),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.fgSecondary,
                                )
                            }
                            ExpressiveSwitch(
                                checked = sceneSettings.playbackGraceHoldEnabled,
                                onCheckedChange = { AppPreferences.setPlaybackGraceHoldEnabled(context, it) },
                            )
                        }
                        HorizontalDivider(color = tokens.border.copy(alpha = 0.35f))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(bottomStart = tokens.cardRadius, bottomEnd = tokens.cardRadius))
                                .clickable(role = Role.Switch) { onToggleVoice(!sceneSettings.voiceCallAutoSceneEnabled) }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isMonolith) stringResource(R.string.scene_voice_call_title).uppercase() else stringResource(R.string.scene_voice_call_title),
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = if (isMonolith) JetBrainsMonoFamily else MaterialTheme.typography.titleSmall.fontFamily,
                                    ),
                                    color = tokens.fgPrimary,
                                )
                                Text(
                                    text = stringResource(R.string.scene_voice_call_sub),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.fgSecondary,
                                )
                            }
                            ExpressiveSwitch(
                                checked = sceneSettings.voiceCallAutoSceneEnabled,
                                onCheckedChange = onToggleVoice,
                            )
                        }
                    }
                }
            }
        }

        // Usage Access permission card when needed
        if (!hasUsageAccess) {
            item {
                if (isExpressive) {
                    Surface(
                        shape = MaterialTheme.shapes.extraLarge,
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Shield,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                )
                                Text(
                                    text = stringResource(R.string.per_app_usage_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                )
                            }
                            Text(
                                text = stringResource(R.string.per_app_usage_body),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                            )
                            Button(
                                onClick = onOpenUsageAccessSettings,
                                shapes = ButtonDefaults.shapes(),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.tertiary,
                                    contentColor = MaterialTheme.colorScheme.onTertiary,
                                ),
                            ) {
                                Text(stringResource(R.string.per_app_grant_usage))
                            }
                        }
                    }
                } else if (isHyperOs) {
                    MiuixCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = tokens.cardRadius,
                        insideMargin = PaddingValues(18.dp),
                        colors = MiuixCardDefaults.defaultColors(color = tokens.card),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                val shieldShape = miuixShape(11.dp)
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(shieldShape)
                                        .background(tokens.accentFill),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Shield,
                                        contentDescription = null,
                                        tint = tokens.accent,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                Text(
                                    text = stringResource(R.string.per_app_usage_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = tokens.fgPrimary,
                                )
                            }
                            Text(
                                text = stringResource(R.string.per_app_usage_body),
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.fgSecondary,
                            )
                            ThemedPrimaryButton(
                                text = stringResource(R.string.per_app_grant_usage),
                                onClick = onOpenUsageAccessSettings,
                                height = 42.dp,
                            )
                        }
                    }
                } else {
                    ThemedCard(
                        modifier = Modifier.fillMaxWidth(),
                        containerColor = tokens.card,
                        contentPadding = PaddingValues(18.dp),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                val shieldShape = RoundedCornerShape(10.dp)
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(shieldShape)
                                        .background(tokens.accentFill)
                                        .border(
                                            width = if (isMonolith) 1.dp else 0.5.dp,
                                            color = tokens.accent.copy(alpha = 0.45f),
                                            shape = shieldShape,
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Shield,
                                        contentDescription = null,
                                        tint = tokens.accent,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                Text(
                                    text = if (isMonolith) {
                                        stringResource(R.string.per_app_usage_title).uppercase()
                                    } else {
                                        stringResource(R.string.per_app_usage_title)
                                    },
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = if (isMonolith) JetBrainsMonoFamily else PlusJakartaSansFamily,
                                        fontWeight = if (isMonolith) FontWeight.Bold else MaterialTheme.typography.titleMedium.fontWeight,
                                    ),
                                    color = tokens.fgPrimary,
                                )
                            }
                            Text(
                                text = stringResource(R.string.per_app_usage_body),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = if (isMonolith) JetBrainsMonoFamily else MaterialTheme.typography.bodySmall.fontFamily,
                                ),
                                color = tokens.fgSecondary,
                            )
                            ThemedPrimaryButton(
                                text = stringResource(R.string.per_app_grant_usage),
                                onClick = onOpenUsageAccessSettings,
                                height = 42.dp,
                            )
                        }
                    }
                }
            }
        }
    }

    val rulesPaneItems: LazyListScope.() -> Unit = {
        if (rules.isEmpty()) {
            item {
                if (isExpressive) {
                    Surface(
                        shape = MaterialTheme.shapes.extraLarge,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(MaterialShapes.Cookie4Sided.toShape())
                                    .background(MaterialTheme.colorScheme.secondaryContainer),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Apps,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(26.dp),
                                )
                            }
                            Text(
                                text = stringResource(R.string.per_app_empty_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = stringResource(R.string.per_app_empty_body),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.widthIn(max = 280.dp),
                            )
                        }
                    }
                } else if (isHyperOs) {
                    MiuixCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = tokens.cardRadius,
                        insideMargin = PaddingValues(22.dp),
                        colors = MiuixCardDefaults.defaultColors(color = tokens.card),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(miuixShape(14.dp))
                                    .background(tokens.accentFill),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Apps,
                                    contentDescription = null,
                                    tint = tokens.accent,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                            Text(
                                text = stringResource(R.string.per_app_empty_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = tokens.fgPrimary,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = stringResource(R.string.per_app_empty_body),
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.fgSecondary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.widthIn(max = 280.dp),
                            )
                        }
                    }
                } else {
                    ThemedCard(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(22.dp),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            val emptyBadgeShape = RoundedCornerShape(10.dp)
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(emptyBadgeShape)
                                    .background(tokens.track)
                                    .border(
                                        width = if (isMonolith) 1.dp else 0.5.dp,
                                        color = tokens.border,
                                        shape = emptyBadgeShape,
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Apps,
                                    contentDescription = null,
                                    tint = tokens.fgPrimary,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                            Text(
                                text = if (isMonolith) {
                                    stringResource(R.string.per_app_empty_title).uppercase()
                                } else {
                                    stringResource(R.string.per_app_empty_title)
                                },
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = if (isMonolith) JetBrainsMonoFamily else PlusJakartaSansFamily,
                                    fontWeight = if (isMonolith) FontWeight.Bold else MaterialTheme.typography.titleMedium.fontWeight,
                                ),
                                color = tokens.fgPrimary,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = stringResource(R.string.per_app_empty_body),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = if (isMonolith) JetBrainsMonoFamily else MaterialTheme.typography.bodySmall.fontFamily,
                                ),
                                color = tokens.fgSecondary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.widthIn(max = 280.dp),
                            )
                        }
                    }
                }
            }
        } else {
            item {
                if (isExpressive) {
                    Text(
                        text = stringResource(R.string.per_app_configured_header, rules.size),
                        style = MaterialTheme.typography.labelLargeEmphasized,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 6.dp, top = 2.dp),
                    )
                } else {
                    ThemedSectionHeader(title = stringResource(R.string.per_app_configured_header, rules.size))
                }
            }
            item {
                if (isExpressive) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        rules.forEachIndexed { idx, rule ->
                            val shape = when {
                                rules.size == 1 -> RoundedCornerShape(24.dp)
                                idx == 0 -> topShape
                                idx == rules.lastIndex -> botShape
                                else -> midShape
                            }
                            Surface(
                                onClick = { editingRule = rule },
                                shape = shape,
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(shape),
                            ) {
                                RuleRowContent(
                                    rule = rule,
                                    savedPresets = savedPresets,
                                    iconBmp = appIconMap[rule.packageName],
                                    isExpressive = true,
                                    onEdit = { editingRule = rule },
                                    onDelete = { onDeleteRule(rule.packageName) },
                                )
                            }
                        }
                    }
                } else if (isHyperOs) {
                    MiuixCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = tokens.cardRadius,
                        insideMargin = PaddingValues(0.dp),
                        colors = MiuixCardDefaults.defaultColors(color = tokens.card),
                    ) {
                        rules.forEach { rule ->
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { editingRule = rule },
                            ) {
                                RuleRowContent(
                                    rule = rule,
                                    savedPresets = savedPresets,
                                    iconBmp = appIconMap[rule.packageName],
                                    isExpressive = false,
                                    onEdit = { editingRule = rule },
                                    onDelete = { onDeleteRule(rule.packageName) },
                                )
                            }
                        }
                    }
                } else {
                    ThemedCard(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(0.dp),
                    ) {
                        rules.forEachIndexed { idx, rule ->
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { editingRule = rule },
                            ) {
                                RuleRowContent(
                                    rule = rule,
                                    savedPresets = savedPresets,
                                    iconBmp = appIconMap[rule.packageName],
                                    isExpressive = false,
                                    onEdit = { editingRule = rule },
                                    onDelete = { onDeleteRule(rule.packageName) },
                                )
                            }
                            if (idx < rules.lastIndex) {
                                ThemedDivider(modifier = Modifier.padding(horizontal = 14.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    AppThemeBackdrop(
        modifier = Modifier.fillMaxSize(),
        showAura = false,
    ) {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (isExpressive && !isWideLayout && !posture.isCompactHeight && !posture.isTabletopPosture) {
                        Modifier.nestedScroll(scrollBehavior.nestedScrollConnection)
                    } else {
                        Modifier
                    },
                ),
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                if (isExpressive) {
                    if (isWideLayout || posture.isCompactHeight || posture.isTabletopPosture) {
                        TopAppBar(
                            title = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Text(
                                        text = stringResource(R.string.settings_per_app_title),
                                        style = MaterialTheme.typography.titleLargeEmphasized,
                                    )
                                    Surface(
                                        shape = CircleShape,
                                        color = if (enabled) MaterialTheme.colorScheme.secondaryContainer
                                        else MaterialTheme.colorScheme.surfaceContainerHigh,
                                    ) {
                                        Text(
                                            text = if (enabled) stringResource(R.string.per_app_status_on, rules.size)
                                            else stringResource(R.string.action_off),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (enabled) MaterialTheme.colorScheme.onSecondaryContainer
                                            else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                        )
                                    }
                                }
                            },
                            navigationIcon = {
                                FilledTonalIconButton(
                                    onClick = onBack,
                                    shapes = IconButtonDefaults.shapes(),
                                    modifier = Modifier.padding(start = 8.dp, end = 4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                        contentDescription = stringResource(R.string.action_back),
                                    )
                                }
                            },
                            windowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.surface,
                            ),
                        )
                    } else {
                        val isCollapsed = scrollBehavior.state.collapsedFraction > 0.5f
                        LargeFlexibleTopAppBar(
                            title = {
                                Text(
                                    text = stringResource(R.string.settings_per_app_title),
                                    style = if (isCollapsed) {
                                        MaterialTheme.typography.titleLargeEmphasized
                                    } else {
                                        MaterialTheme.typography.headlineMediumEmphasized
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                            navigationIcon = {
                                FilledTonalIconButton(
                                    onClick = onBack,
                                    shapes = IconButtonDefaults.shapes(),
                                    modifier = Modifier.padding(start = 8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                        contentDescription = stringResource(R.string.action_back),
                                    )
                                }
                            },
                            windowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
                            scrollBehavior = scrollBehavior,
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.surface,
                                scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                            ),
                        )
                    }
                } else {
                    ThemedSubScreenTopBar(
                        title = stringResource(R.string.settings_per_app_title),
                        onBack = onBack,
                        modifier = Modifier
                            .statusBarsPadding()
                            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
                    )
                }
            },
            floatingActionButton = {
                Box(
                    modifier = Modifier
                        .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom))
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
                ) {
                    when (style) {
                        AppThemeStyle.EXPRESSIVE -> {
                            ExtendedFloatingActionButton(
                                onClick = { showAppPicker = true },
                                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                                text = { Text(stringResource(R.string.per_app_add_rule)) },
                                shape = MaterialTheme.shapes.large,
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                        AppThemeStyle.HYPEROS -> {
                            MiuixButton(
                                onClick = { showAppPicker = true },
                                cornerRadius = 16.dp,
                                colors = MiuixButtonDefaults.buttonColorsPrimary(),
                                insideMargin = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    tint = tokens.accentOn,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.per_app_add_rule),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = tokens.accentOn,
                                    maxLines = 1,
                                )
                            }
                        }
                        AppThemeStyle.STUDIO -> {
                            Surface(
                                onClick = { showAppPicker = true },
                                shape = RoundedCornerShape(12.dp),
                                color = tokens.accent,
                                border = BorderStroke(0.75.dp, tokens.accentBright.copy(alpha = 0.45f)),
                                shadowElevation = 4.dp,
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = null,
                                        tint = tokens.accentOn,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Text(
                                        text = stringResource(R.string.per_app_add_rule),
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontFamily = PlusJakartaSansFamily,
                                            fontWeight = FontWeight.SemiBold,
                                        ),
                                        color = tokens.accentOn,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                        AppThemeStyle.MONOLITH -> {
                            val monolithFabShape = RoundedCornerShape(10.dp)
                            Surface(
                                onClick = { showAppPicker = true },
                                shape = monolithFabShape,
                                color = tokens.accent,
                                border = BorderStroke(1.dp, tokens.accentOn.copy(alpha = 0.16f)),
                                shadowElevation = 0.dp,
                                modifier = Modifier.clip(monolithFabShape),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = null,
                                        tint = tokens.accentOn,
                                        modifier = Modifier.size(19.dp),
                                    )
                                    Text(
                                        text = stringResource(R.string.per_app_add_rule).uppercase(),
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontFamily = JetBrainsMonoFamily,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.6.sp,
                                        ),
                                        color = tokens.accentOn,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }
            },
        ) { innerPadding ->
            if (posture.isTabletopPosture) {
                val (deskMeasureMod, deskTopHeight) = rememberDeskTopStageSpec(posture)
                CompositionLocalProvider(
                    LocalOverscrollFactory provides if (isHyperOs) null else LocalOverscrollFactory.current,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = innerPadding.calculateTopPadding())
                            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                            .then(deskMeasureMod)
                            .padding(horizontal = horizontalPad),
                    ) {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(deskTopHeight)
                                .hyperOsScrollPhysics(isHyperOs),
                            contentPadding = PaddingValues(top = 8.dp, bottom = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(if (isHyperOs) 12.dp else 14.dp),
                            content = controlsPaneItems,
                        )
                        Spacer(Modifier.height(posture.tabletopVerticalGap(12.dp)))
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .hyperOsScrollPhysics(isHyperOs),
                            contentPadding = PaddingValues(top = 4.dp, bottom = 88.dp + navBottomPadding),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            content = rulesPaneItems,
                        )
                    }
                }
            } else if (isWideLayout) {
                val startWeight = posture.twoPaneStartWeight(0.45f)
                val endWeight = (1f - startWeight).coerceAtLeast(0.35f)
                CompositionLocalProvider(
                    LocalOverscrollFactory provides if (isHyperOs) null else LocalOverscrollFactory.current,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = innerPadding.calculateTopPadding())
                            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                            .padding(horizontal = horizontalPad),
                        horizontalArrangement = Arrangement.spacedBy(posture.twoPaneHorizontalGap(if (isHyperOs) 12.dp else 16.dp)),
                    ) {
                        LazyColumn(
                            modifier = Modifier
                                .weight(startWeight)
                                .fillMaxHeight()
                                .hyperOsScrollPhysics(isHyperOs),
                            contentPadding = PaddingValues(top = 8.dp, bottom = 88.dp + navBottomPadding),
                            verticalArrangement = Arrangement.spacedBy(if (isHyperOs) 12.dp else 14.dp),
                            content = controlsPaneItems,
                        )
                        LazyColumn(
                            modifier = Modifier
                                .weight(endWeight)
                                .fillMaxHeight()
                                .hyperOsScrollPhysics(isHyperOs),
                            contentPadding = PaddingValues(top = 8.dp, bottom = 88.dp + navBottomPadding),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            content = rulesPaneItems,
                        )
                    }
                }
            } else {
                CompositionLocalProvider(
                    LocalOverscrollFactory provides if (isHyperOs) null else LocalOverscrollFactory.current,
                ) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = innerPadding.calculateTopPadding())
                            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                            .hyperOsScrollPhysics(isHyperOs),
                        contentPadding = PaddingValues(
                            start = horizontalPad,
                            end = horizontalPad,
                            top = 8.dp,
                            bottom = 88.dp + navBottomPadding,
                        ),
                        verticalArrangement = Arrangement.spacedBy(if (isHyperOs) 12.dp else 14.dp),
                    ) {
                        controlsPaneItems()
                        rulesPaneItems()
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)
@Composable
private fun RuleRowContent(
    rule: PerAppProfileRule,
    savedPresets: List<SavedEqPreset>,
    iconBmp: Bitmap?,
    isExpressive: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens
    val posture = LocalWindowPosture.current
    val isHyperOs = style == AppThemeStyle.HYPEROS
    val isMonolith = style == AppThemeStyle.MONOLITH
    val isStudio = style == AppThemeStyle.STUDIO
    val chipShape = when (style) {
        AppThemeStyle.EXPRESSIVE -> CircleShape
        AppThemeStyle.HYPEROS -> miuixShape(8.dp)
        AppThemeStyle.STUDIO -> RoundedCornerShape(8.dp)
        AppThemeStyle.MONOLITH -> RoundedCornerShape(6.dp)
    }
    val chipBorderWidth = if (isMonolith) 1.dp else 0.5.dp
    val ancLabel = rule.ancModeName?.let { n ->
        AncMode.entries.firstOrNull { it.name == n }?.let { stringResource(it.labelRes) }
    }
    val presetName = rule.eqPresetId?.let { id ->
        savedPresets.firstOrNull { it.id == id }?.name ?: stringResource(R.string.per_app_deleted_preset)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (iconBmp != null) {
            val iconShape = when (style) {
                AppThemeStyle.EXPRESSIVE -> MaterialTheme.shapes.medium
                AppThemeStyle.HYPEROS -> miuixShape(12.dp)
                AppThemeStyle.STUDIO, AppThemeStyle.MONOLITH -> RoundedCornerShape(12.dp)
            }
            Image(
                bitmap = iconBmp.asImageBitmap(),
                contentDescription = rule.appLabel,
                modifier = Modifier
                    .size(44.dp)
                    .clip(iconShape)
                    .then(
                        if (!isExpressive && !isHyperOs) {
                            Modifier.border(if (isMonolith) 1.dp else 0.5.dp, tokens.border, iconShape)
                        } else {
                            Modifier
                        },
                    ),
            )
        } else {
            val iconShape = when (style) {
                AppThemeStyle.EXPRESSIVE -> MaterialTheme.shapes.medium
                AppThemeStyle.HYPEROS -> miuixShape(12.dp)
                AppThemeStyle.STUDIO, AppThemeStyle.MONOLITH -> RoundedCornerShape(12.dp)
            }
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(iconShape)
                    .background(
                        when (style) {
                            AppThemeStyle.EXPRESSIVE -> MaterialTheme.colorScheme.secondaryContainer
                            AppThemeStyle.HYPEROS -> tokens.accentFill
                            AppThemeStyle.STUDIO, AppThemeStyle.MONOLITH -> tokens.track
                        },
                    )
                    .then(
                        if (!isExpressive && !isHyperOs) {
                            Modifier.border(if (isMonolith) 1.dp else 0.5.dp, tokens.border, iconShape)
                        } else {
                            Modifier
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Apps,
                    contentDescription = null,
                    tint = when (style) {
                        AppThemeStyle.EXPRESSIVE -> MaterialTheme.colorScheme.onSecondaryContainer
                        AppThemeStyle.HYPEROS -> tokens.accent
                        AppThemeStyle.STUDIO, AppThemeStyle.MONOLITH -> tokens.fgPrimary
                    },
                )
            }
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = if (isMonolith) rule.appLabel.uppercase() else rule.appLabel,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = when {
                        isMonolith -> JetBrainsMonoFamily
                        isStudio -> PlusJakartaSansFamily
                        else -> MaterialTheme.typography.titleMedium.fontFamily
                    },
                    fontWeight = if (isMonolith) FontWeight.Bold else MaterialTheme.typography.titleMedium.fontWeight,
                ),
                color = if (isExpressive) MaterialTheme.colorScheme.onSurface else tokens.fgPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (ancLabel != null) {
                    RuleMetaChip(
                        icon = Icons.Rounded.Hearing,
                        label = ancLabel,
                        containerColor = if (isExpressive) MaterialTheme.colorScheme.primaryContainer else tokens.accentFill,
                        contentColor = if (isExpressive) MaterialTheme.colorScheme.onPrimaryContainer else tokens.accent,
                        borderColor = when {
                            isMonolith -> tokens.accent.copy(alpha = 0.45f)
                            isStudio -> tokens.accent.copy(alpha = 0.35f)
                            else -> null
                        },
                        borderWidth = chipBorderWidth,
                        shape = chipShape,
                    )
                }
                if (presetName != null) {
                    RuleMetaChip(
                        icon = Icons.Rounded.Equalizer,
                        label = presetName,
                        containerColor = if (isExpressive) MaterialTheme.colorScheme.tertiaryContainer else tokens.track,
                        contentColor = if (isExpressive) MaterialTheme.colorScheme.onTertiaryContainer else tokens.fgPrimary,
                        borderColor = if (isMonolith || isStudio) tokens.border else null,
                        borderWidth = chipBorderWidth,
                        shape = chipShape,
                    )
                }
                RuleMetaChip(
                    icon = if (rule.revertOnExit) Icons.Rounded.Restore else Icons.Rounded.PushPin,
                    label = if (rule.revertOnExit) stringResource(R.string.per_app_revert_exit)
                    else stringResource(R.string.per_app_sticky),
                    containerColor = if (isExpressive) {
                        if (rule.revertOnExit) MaterialTheme.colorScheme.secondaryContainer
                        else MaterialTheme.colorScheme.surfaceContainerHighest
                    } else {
                        tokens.track
                    },
                    contentColor = if (isExpressive) {
                        if (rule.revertOnExit) MaterialTheme.colorScheme.onSecondaryContainer
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        tokens.fgSecondary
                    },
                    borderColor = if (isMonolith || isStudio) tokens.border else null,
                    borderWidth = chipBorderWidth,
                    shape = chipShape,
                )
            }
        }
        if (isExpressive) {
            IconButton(
                onClick = onDelete,
                shapes = IconButtonDefaults.shapes(),
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = stringResource(R.string.cd_delete_rule),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else if (isHyperOs) {
            MiuixIconButton(
                onClick = onDelete,
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = stringResource(R.string.cd_delete_rule),
                    tint = tokens.fgMuted,
                )
            }
        } else {
            val deleteShape = RoundedCornerShape(10.dp)
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(deleteShape)
                    .clickable(onClick = onDelete),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(deleteShape)
                        .background(if (isMonolith) Color.Transparent else tokens.track)
                        .border(if (isMonolith) 1.dp else 0.5.dp, tokens.border, deleteShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = stringResource(R.string.cd_delete_rule),
                        tint = tokens.fgMuted,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AppPickerBottomSheet(
    show: Boolean,
    apps: List<LaunchableAppItem>,
    existingPackages: Set<String>,
    onPick: (LaunchableAppItem) -> Unit,
    onDismiss: () -> Unit,
) {
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens
    val posture = LocalWindowPosture.current
    val isExpressive = style == AppThemeStyle.EXPRESSIVE
    val isHyperOs = style == AppThemeStyle.HYPEROS
    val isMonolith = style == AppThemeStyle.MONOLITH
    val isWide = posture.isTwoPaneContent
    val listMaxHeight = (posture.screenHeightDp * if (posture.isCompactHeight) 0.36f else 0.55f).dp.coerceIn(120.dp, 420.dp)
    var query by rememberSaveable { mutableStateOf("") }
    val filtered = remember(apps, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) apps
        else apps.filter { it.label.lowercase().contains(q) || it.packageName.lowercase().contains(q) }
    }
    val topShape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomStart = 8.dp, bottomEnd = 8.dp)
    val midShape = RoundedCornerShape(8.dp)
    val botShape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = 24.dp, bottomEnd = 24.dp)

    val searchAndListContent: @Composable ColumnScope.() -> Unit = {
        // Search Bar
        if (isExpressive) {
            ExpressiveSearchBar(
                query = query,
                onQueryChange = { query = it },
                placeholder = stringResource(R.string.per_app_search_hint),
                modifier = Modifier.fillMaxWidth(),
            )
        } else if (isHyperOs) {
            MiuixTextField(
                value = query,
                onValueChange = { query = it },
                label = stringResource(R.string.per_app_search_hint),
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
                trailingIcon = if (query.isNotEmpty()) {
                    {
                        MiuixIconButton(
                            onClick = { query = "" },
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
        } else {
            val fieldShape = RoundedCornerShape(tokens.innerRadius)
            Surface(
                shape = fieldShape,
                color = tokens.track,
                border = BorderStroke(if (isMonolith) 1.dp else 0.75.dp, tokens.border),
                tonalElevation = 0.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = stringResource(R.string.action_search),
                        tint = tokens.fgMuted,
                        modifier = Modifier.size(18.dp),
                    )
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        if (query.isEmpty()) {
                            Text(
                                text = if (isMonolith) {
                                    stringResource(R.string.per_app_search_hint).uppercase()
                                } else {
                                    stringResource(R.string.per_app_search_hint)
                                },
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = if (isMonolith) JetBrainsMonoFamily else PlusJakartaSansFamily,
                                ),
                                color = tokens.fgMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        BasicTextField(
                            value = query,
                            onValueChange = { query = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                color = tokens.fgPrimary,
                                fontFamily = if (isMonolith) JetBrainsMonoFamily else PlusJakartaSansFamily,
                            ),
                            cursorBrush = SolidColor(tokens.accent),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    if (query.isNotEmpty()) {
                        val clearShape = RoundedCornerShape(8.dp)
                        Surface(
                            onClick = { query = "" },
                            shape = clearShape,
                            color = if (isMonolith) Color.Transparent else tokens.card,
                            border = BorderStroke(if (isMonolith) 1.dp else 0.5.dp, tokens.border),
                            modifier = Modifier
                                .size(36.dp)
                                .clip(clearShape),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.action_clear_search),
                                    tint = tokens.fgSecondary,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
        CompositionLocalProvider(
            LocalOverscrollFactory provides if (isHyperOs) null else LocalOverscrollFactory.current,
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (posture.isTabletopPosture) {
                            Modifier.weight(1f, fill = false)
                        } else {
                            Modifier.heightIn(max = listMaxHeight)
                        },
                    )
                    .hyperOsScrollPhysics(isHyperOs),
                verticalArrangement = Arrangement.spacedBy(if (isExpressive) 4.dp else 6.dp),
            ) {
                itemsIndexed(filtered, key = { _, app -> app.packageName }) { idx, app ->
                    val alreadyAdded = app.packageName in existingPackages
                    val rowShape = when (style) {
                        AppThemeStyle.EXPRESSIVE -> when {
                            filtered.size == 1 -> RoundedCornerShape(24.dp)
                            idx == 0 -> topShape
                            idx == filtered.lastIndex -> botShape
                            else -> midShape
                        }
                        AppThemeStyle.HYPEROS -> miuixShape(tokens.innerRadius)
                        AppThemeStyle.STUDIO, AppThemeStyle.MONOLITH -> RoundedCornerShape(tokens.innerRadius)
                    }
                    val iconShape = when (style) {
                        AppThemeStyle.EXPRESSIVE -> MaterialTheme.shapes.medium
                        AppThemeStyle.HYPEROS -> miuixShape(10.dp)
                        AppThemeStyle.STUDIO, AppThemeStyle.MONOLITH -> RoundedCornerShape(10.dp)
                    }
                    val fallbackIconShape = when (style) {
                        AppThemeStyle.EXPRESSIVE -> MaterialTheme.shapes.medium
                        AppThemeStyle.HYPEROS -> miuixShape(10.dp)
                        AppThemeStyle.STUDIO, AppThemeStyle.MONOLITH -> RoundedCornerShape(10.dp)
                    }

                    Surface(
                        onClick = { onPick(app) },
                        shape = rowShape,
                        color = if (isExpressive) {
                            if (alreadyAdded) MaterialTheme.colorScheme.secondaryContainer
                            else MaterialTheme.colorScheme.surfaceContainer
                        } else {
                            if (alreadyAdded) tokens.accentFill else tokens.card
                        },
                        border = when (style) {
                            AppThemeStyle.EXPRESSIVE -> null
                            AppThemeStyle.HYPEROS -> if (alreadyAdded) BorderStroke(1.dp, tokens.accent.copy(alpha = 0.45f)) else null
                            AppThemeStyle.STUDIO -> BorderStroke(0.5.dp, if (alreadyAdded) tokens.accent.copy(alpha = 0.45f) else tokens.border)
                            AppThemeStyle.MONOLITH -> BorderStroke(1.dp, if (alreadyAdded) tokens.accent.copy(alpha = 0.45f) else tokens.border)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(rowShape),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            if (app.icon != null) {
                                Image(
                                    bitmap = app.icon.asImageBitmap(),
                                    contentDescription = app.label,
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(iconShape),
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(fallbackIconShape)
                                        .background(if (isExpressive) MaterialTheme.colorScheme.surfaceContainerHighest else tokens.track),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Apps,
                                        contentDescription = null,
                                        tint = if (isExpressive) MaterialTheme.colorScheme.onSurfaceVariant else tokens.fgPrimary,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = app.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = when {
                                        isExpressive && alreadyAdded -> MaterialTheme.colorScheme.onSecondaryContainer
                                        isExpressive -> MaterialTheme.colorScheme.onSurface
                                        else -> tokens.fgPrimary
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = app.packageName,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = if (isMonolith) tokens.monoFont else MaterialTheme.typography.labelSmall.fontFamily,
                                    ),
                                    color = when {
                                        isExpressive && alreadyAdded -> MaterialTheme.colorScheme.onSecondaryContainer
                                        isExpressive -> MaterialTheme.colorScheme.onSurfaceVariant
                                        else -> tokens.fgMuted
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (alreadyAdded) {
                                val addedShape = when (style) {
                                    AppThemeStyle.EXPRESSIVE -> CircleShape
                                    AppThemeStyle.HYPEROS -> miuixShape(8.dp)
                                    AppThemeStyle.STUDIO -> RoundedCornerShape(8.dp)
                                    AppThemeStyle.MONOLITH -> RoundedCornerShape(6.dp)
                                }
                                Surface(
                                    shape = addedShape,
                                    color = if (isExpressive) MaterialTheme.colorScheme.primaryContainer else tokens.accentFill,
                                    border = when (style) {
                                        AppThemeStyle.MONOLITH -> BorderStroke(1.dp, tokens.accent.copy(alpha = 0.45f))
                                        AppThemeStyle.STUDIO -> BorderStroke(0.5.dp, tokens.accent.copy(alpha = 0.45f))
                                        else -> null
                                    },
                                ) {
                                    Text(
                                        text = if (isMonolith) {
                                            stringResource(R.string.action_active).uppercase()
                                        } else {
                                            stringResource(R.string.action_active)
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = if (isMonolith) JetBrainsMonoFamily else MaterialTheme.typography.labelSmall.fontFamily,
                                            fontWeight = FontWeight.SemiBold,
                                        ),
                                        color = if (isExpressive) MaterialTheme.colorScheme.onPrimaryContainer else tokens.accent,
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

    if (isHyperOs) {
        WindowBottomSheet(
            show = show,
            title = stringResource(R.string.per_app_choose_app),
            sheetMaxWidth = posture.adaptiveSheetMaxWidth(620.dp),
            onDismissRequest = onDismiss,
        ) {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = posture.adaptiveSheetMaxWidth(620.dp))
                        .heightIn(max = adaptiveSheetContentMaxHeight(isHyperOs = isHyperOs, isExpressive = isExpressive, hasDragHandle = !isWide))
                        .imePadding()
                        .padding(bottom = if (isWide) 12.dp else 16.dp),
                    verticalArrangement = Arrangement.spacedBy(if (isWide) 10.dp else 12.dp),
                ) {
                    searchAndListContent()
                }
            }
        }
        return
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        modifier = adaptiveModalSheetModifier(),
        sheetState = sheetState,
        sheetMaxWidth = posture.adaptiveSheetMaxWidth(620.dp),
        contentWindowInsets = { adaptiveSheetWindowInsets(620) },
        shape = when (style) {
            AppThemeStyle.EXPRESSIVE -> MaterialTheme.shapes.extraLarge
            AppThemeStyle.HYPEROS -> miuixShape(26.dp)
            AppThemeStyle.STUDIO, AppThemeStyle.MONOLITH -> RoundedCornerShape(
                topStart = tokens.cardRadius + 4.dp,
                topEnd = tokens.cardRadius + 4.dp,
            )
        },
        containerColor = if (isExpressive) MaterialTheme.colorScheme.surfaceContainerHigh else tokens.cardElevated,
        dragHandle = null,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = posture.adaptiveSheetMaxWidth(620.dp))
                .heightIn(max = adaptiveSheetContentMaxHeight(isHyperOs = isHyperOs, isExpressive = isExpressive, hasDragHandle = !isWide))
                .imePadding()
                .padding(horizontal = 16.dp)
                .padding(top = if (isWide) 14.dp else 0.dp, bottom = if (isWide) 16.dp else 24.dp),
            verticalArrangement = Arrangement.spacedBy(if (isWide) 10.dp else 12.dp),
        ) {
            if (!isWide) {
                com.reiux.moonpair.ui.components.ThemedSheetDragHandle()
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = if (isMonolith) {
                        stringResource(R.string.per_app_choose_app).uppercase()
                    } else {
                        stringResource(R.string.per_app_choose_app)
                    },
                    style = if (isExpressive) {
                        MaterialTheme.typography.headlineSmall
                    } else {
                        MaterialTheme.typography.headlineSmall.copy(
                            fontFamily = if (isMonolith) DotoDisplayFamily else PlusJakartaSansFamily,
                            fontWeight = if (isMonolith) FontWeight.Bold else FontWeight.SemiBold,
                            letterSpacing = if (isMonolith) 0.6.sp else 0.sp,
                        )
                    },
                    color = if (isExpressive) MaterialTheme.colorScheme.onSurface else tokens.fgPrimary,
                )
                if (isExpressive) {
                    IconButton(
                        onClick = onDismiss,
                        shapes = IconButtonDefaults.shapes(),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.action_close),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    Surface(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(8.dp),
                        color = if (isMonolith) Color.Transparent else tokens.track,
                        border = BorderStroke(if (isMonolith) 1.dp else 0.5.dp, tokens.border),
                        modifier = Modifier.size(34.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.action_close),
                                tint = tokens.fgSecondary,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }
            searchAndListContent()
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun RuleEditorDialog(
    show: Boolean,
    initial: PerAppProfileRule,
    savedPresets: List<SavedEqPreset>,
    onDismiss: () -> Unit,
    onDismissFinished: (() -> Unit)? = null,
    onSave: (PerAppProfileRule) -> Unit,
) {
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens
    val posture = LocalWindowPosture.current
    val isExpressive = style == AppThemeStyle.EXPRESSIVE
    val isHyperOs = style == AppThemeStyle.HYPEROS
    val isMonolith = style == AppThemeStyle.MONOLITH
    val isWide = posture.isTwoPaneContent || (posture.isTabletopPosture && posture.isMediumWidth)
    val deskBodyMaxHeight = adaptiveAlertDialogBodyMaxHeight(hasIcon = false)
    val bodyMaxHeight = if (posture.isTabletopPosture) {
        deskBodyMaxHeight
    } else {
        (posture.screenHeightDp * 0.46f).dp.coerceIn(150.dp, 420.dp)
    }

    val devState by MoondropStateStore.state.collectAsState()
    val appSettings by AppPreferences.settings.collectAsState()
    val currentDeviceKey = remember(devState.macAddress, devState.isUsbDevice) {
        if (devState.isUsbDevice) UsbEchoAClient.currentStableDacKey() ?: devState.macAddress
        else devState.macAddress.ifBlank { null }
    }
    val activeRigId = remember(devState.isUsbDevice, currentDeviceKey, appSettings.activeRigIdByDac) {
        if (devState.isUsbDevice && currentDeviceKey != null) appSettings.activeRigIdByDac[currentDeviceKey] else null
    }

    var selectedAnc by remember(initial) { mutableStateOf(initial.ancModeName) }
    var selectedPresetId by remember(initial) { mutableStateOf(initial.eqPresetId) }
    var eqFlatBypass by remember(initial) { mutableStateOf(initial.eqFlatBypass) }
    var selectedScopeKey by remember(initial) { mutableStateOf(initial.deviceScopeKey) }
    var selectedBtSpatial by remember(initial) { mutableStateOf(initial.btSpatialEnabled) }
    var selectedBtBass by remember(initial) { mutableStateOf(initial.btDynamicBassEnabled) }
    var selectedUsbAmp by remember(initial) { mutableStateOf(initial.usbAmpMode) }
    var selectedUsbMicMon by remember(initial) { mutableStateOf(initial.usbMicMonitor) }
    var revertOnExit by remember(initial) { mutableStateOf(initial.revertOnExit) }

    val supportedAncForEditor = remember(devState.isConnected, devState.isUsbDevice, devState.effectiveSupportedAncModes) {
        if (devState.isConnected && !devState.isUsbDevice && devState.effectiveSupportedAncModes.isNotEmpty()) {
            devState.effectiveSupportedAncModes
        } else {
            listOf(AncMode.ANC, AncMode.NORMAL, AncMode.TRANSPARENCY)
        }
    }
    val ancOptions = buildList<Pair<String?, String>> {
        add(null to stringResource(R.string.per_app_keep))
        supportedAncForEditor.forEach { mode ->
            val label = if (mode == AncMode.TRANSPARENCY) {
                stringResource(R.string.anc_transparency_short)
            } else {
                stringResource(mode.labelRes)
            }
            add(mode.name to label)
        }
    }

    val noiseControlSection: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = if (isMonolith) {
                    stringResource(R.string.per_app_noise_section).uppercase()
                } else {
                    stringResource(R.string.per_app_noise_section)
                },
                style = when {
                    isExpressive -> MaterialTheme.typography.labelLargeEmphasized
                    isMonolith -> MaterialTheme.typography.labelLarge.copy(
                        fontFamily = JetBrainsMonoFamily,
                        letterSpacing = 0.6.sp,
                    )
                    else -> MaterialTheme.typography.labelLarge
                },
                color = if (isExpressive) MaterialTheme.colorScheme.primary else tokens.accent,
            )
            if (posture.isCompactWidth) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ancOptions.chunked(2).forEach { row ->
                        if (isExpressive) {
                            ButtonGroup(
                                overflowIndicator = {},
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                            ) {
                                row.forEachIndexed { idx, (code, label) ->
                                    val checked = selectedAnc == code
                                    customItem(
                                        buttonGroupContent = {
                                            val shapes = when {
                                                row.size == 1 -> ToggleButtonDefaults.shapes()
                                                idx == 0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                                                idx == row.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                                                else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                                            }
                                            val interactionSource = remember { MutableInteractionSource() }
                                            ToggleButton(
                                                checked = checked,
                                                onCheckedChange = { selectedAnc = code },
                                                shapes = shapes,
                                                interactionSource = interactionSource,
                                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .animateWidth(interactionSource)
                                                    .defaultMinSize(minHeight = 46.dp),
                                            ) {
                                                Text(
                                                    text = label,
                                                    style = if (checked) {
                                                        MaterialTheme.typography.labelLargeEmphasized
                                                    } else {
                                                        MaterialTheme.typography.labelLarge
                                                    },
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                        },
                                        menuContent = {},
                                    )
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                row.forEach { (code, label) ->
                                    val isSelected = selectedAnc == code
                                    val ancTileShape = if (isHyperOs) miuixShape(tokens.innerRadius) else RoundedCornerShape(tokens.innerRadius)
                                    Surface(
                                        onClick = { selectedAnc = code },
                                        shape = ancTileShape,
                                        color = if (isSelected) tokens.accent else tokens.track,
                                        border = when {
                                            isHyperOs && !isSelected -> null
                                            else -> BorderStroke(
                                                width = if (isMonolith) 1.dp else 0.5.dp,
                                                color = if (isSelected) tokens.accent else tokens.border,
                                            )
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(44.dp)
                                            .clip(ancTileShape),
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(horizontal = 8.dp),
                                        ) {
                                            Text(
                                                text = if (isMonolith) label.uppercase() else label,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = if (isMonolith) tokens.monoFont else MaterialTheme.typography.labelSmall.fontFamily,
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                ),
                                                color = if (isSelected) tokens.accentOn else tokens.fgSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                                if (row.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            } else if (isExpressive) {
                ButtonGroup(
                    overflowIndicator = {},
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                ) {
                    ancOptions.forEachIndexed { idx, (code, label) ->
                        val checked = selectedAnc == code
                        customItem(
                            buttonGroupContent = {
                                val shapes = when {
                                    ancOptions.size == 1 -> ToggleButtonDefaults.shapes()
                                    idx == 0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                                    idx == ancOptions.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                                    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                                }
                                val interactionSource = remember { MutableInteractionSource() }
                                ToggleButton(
                                    checked = checked,
                                    onCheckedChange = { selectedAnc = code },
                                    shapes = shapes,
                                    interactionSource = interactionSource,
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .animateWidth(interactionSource)
                                        .defaultMinSize(minHeight = 48.dp),
                                ) {
                                    Text(
                                        text = label,
                                        style = if (checked) {
                                            MaterialTheme.typography.labelLargeEmphasized
                                        } else {
                                            MaterialTheme.typography.labelLarge
                                        },
                                        maxLines = 1,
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
                    options = ancOptions.map { it.second },
                    selectedIndex = ancOptions.indexOfFirst { it.first == selectedAnc }.coerceAtLeast(0),
                    onSelect = { idx -> selectedAnc = ancOptions[idx].first },
                )
            }
        }
    }

    val eqPresetSection: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = if (isMonolith) {
                    stringResource(R.string.per_app_eq_section).uppercase()
                } else {
                    stringResource(R.string.per_app_eq_section)
                },
                style = when {
                    isExpressive -> MaterialTheme.typography.labelLargeEmphasized
                    isMonolith -> MaterialTheme.typography.labelLarge.copy(
                        fontFamily = JetBrainsMonoFamily,
                        letterSpacing = 0.6.sp,
                    )
                    else -> MaterialTheme.typography.labelLarge
                },
                color = if (isExpressive) MaterialTheme.colorScheme.primary else tokens.accent,
            )
            if (savedPresets.isEmpty()) {
                Text(
                    text = stringResource(R.string.per_app_eq_empty_hint),
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = if (isMonolith) JetBrainsMonoFamily else MaterialTheme.typography.bodySmall.fontFamily,
                    ),
                    color = if (isExpressive) MaterialTheme.colorScheme.onSurfaceVariant else tokens.fgSecondary,
                )
            } else {
                val flatSentinel = "__flat_bypass__"
                val eqChoices = listOf<Pair<String?, String>>(
                    null to stringResource(R.string.per_app_eq_no_change),
                    flatSentinel to stringResource(R.string.scene_eq_flat_bypass),
                ) + savedPresets.map { it.id to it.name }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    eqChoices.chunked(2).forEach { row ->
                        if (isExpressive) {
                            ButtonGroup(
                                overflowIndicator = {},
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                            ) {
                                row.forEachIndexed { idx, (id, label) ->
                                    val isSelected = if (id == flatSentinel) eqFlatBypass else (!eqFlatBypass && selectedPresetId == id)
                                    customItem(
                                        buttonGroupContent = {
                                            val shapes = when {
                                                row.size == 1 -> ToggleButtonDefaults.shapes()
                                                idx == 0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                                                idx == row.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                                                else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                                            }
                                            val interactionSource = remember { MutableInteractionSource() }
                                            ToggleButton(
                                                checked = isSelected,
                                                onCheckedChange = {
                                                    if (id == flatSentinel) {
                                                        eqFlatBypass = true
                                                        selectedPresetId = null
                                                    } else {
                                                        eqFlatBypass = false
                                                        selectedPresetId = id
                                                    }
                                                },
                                                shapes = shapes,
                                                interactionSource = interactionSource,
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .animateWidth(interactionSource)
                                                    .defaultMinSize(minHeight = 48.dp),
                                            ) {
                                                Text(
                                                    text = label,
                                                    style = if (isSelected) {
                                                        MaterialTheme.typography.labelLargeEmphasized
                                                    } else {
                                                        MaterialTheme.typography.labelLarge
                                                    },
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                        },
                                        menuContent = {},
                                    )
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                row.forEach { (id, label) ->
                                    val isSelected = if (id == flatSentinel) eqFlatBypass else (!eqFlatBypass && selectedPresetId == id)
                                    val tileShape = if (isHyperOs) miuixShape(tokens.innerRadius) else RoundedCornerShape(tokens.innerRadius)
                                    Surface(
                                        onClick = {
                                            if (id == flatSentinel) {
                                                eqFlatBypass = true
                                                selectedPresetId = null
                                            } else {
                                                eqFlatBypass = false
                                                selectedPresetId = id
                                            }
                                        },
                                        shape = tileShape,
                                        color = if (isSelected) tokens.accent else tokens.track,
                                        border = when {
                                            isHyperOs && !isSelected -> null
                                            else -> BorderStroke(
                                                width = if (isMonolith) 1.dp else 0.5.dp,
                                                color = if (isSelected) tokens.accent else tokens.border,
                                            )
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(44.dp)
                                            .clip(tileShape),
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(horizontal = 8.dp),
                                        ) {
                                            Text(
                                                text = if (isMonolith) label.uppercase() else label,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = if (isMonolith) tokens.monoFont else MaterialTheme.typography.labelSmall.fontFamily,
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                ),
                                                color = if (isSelected) tokens.accentOn else tokens.fgSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                                if (row.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }

    val revertSection: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // Only show Device / Rig Scope when the user actually has >1 device or an IEM Rig
            val showScopeSelector = (devState.knownDevices.size > 1 || appSettings.iemRigs.isNotEmpty()) && currentDeviceKey != null
            if (showScopeSelector) {
                Text(
                    text = if (isMonolith) stringResource(R.string.scene_scope_section).uppercase() else stringResource(R.string.scene_scope_section),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isExpressive) MaterialTheme.colorScheme.primary else tokens.accent,
                )
                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    ThemedSelectableChip(
                        label = stringResource(R.string.scene_scope_all),
                        selected = selectedScopeKey == null,
                        onClick = { selectedScopeKey = null },
                    )
                    ThemedSelectableChip(
                        label = stringResource(R.string.scene_scope_current_device),
                        selected = selectedScopeKey == currentDeviceKey,
                        onClick = { selectedScopeKey = currentDeviceKey },
                    )
                    if (activeRigId != null) {
                        val rigScope = SceneAutomationEngine.rigScopeKey(activeRigId)
                        ThemedSelectableChip(
                            label = stringResource(R.string.scene_scope_active_rig),
                            selected = selectedScopeKey == rigScope,
                            onClick = { selectedScopeKey = rigScope },
                        )
                    }
                }
            }

            // Extra capability-filtered BT/USB actions (only shown when connected device supports them)
            val showExtraActions = devState.isConnected && (
                (!devState.isUsbDevice && (devState.supportsSpatial || devState.effectiveDynamicBassSupported)) ||
                    (devState.isUsbDevice && (devState.usbCapabilities.supportsAmpMode || devState.usbCapabilities.supportsMicMonitor))
                )
            if (showExtraActions) {
                Text(
                    text = if (isMonolith) stringResource(R.string.scene_extra_actions).uppercase() else stringResource(R.string.scene_extra_actions),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isExpressive) MaterialTheme.colorScheme.primary else tokens.accent,
                )
                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (!devState.isUsbDevice && devState.supportsSpatial) {
                        ThemedSelectableChip(
                            label = stringResource(R.string.device_spatial_audio),
                            selected = selectedBtSpatial == true,
                            onClick = { selectedBtSpatial = if (selectedBtSpatial == true) null else true },
                        )
                    }
                    if (!devState.isUsbDevice && devState.effectiveDynamicBassSupported) {
                        ThemedSelectableChip(
                            label = stringResource(R.string.dynamic_bass_title),
                            selected = selectedBtBass == true,
                            onClick = { selectedBtBass = if (selectedBtBass == true) null else true },
                        )
                    }
                    if (devState.isUsbDevice && devState.usbCapabilities.supportsAmpMode) {
                        ThemedSelectableChip(
                            label = stringResource(R.string.amp_mode_class_ab),
                            selected = selectedUsbAmp == 1,
                            onClick = { selectedUsbAmp = if (selectedUsbAmp == 1) null else 1 },
                        )
                        ThemedSelectableChip(
                            label = stringResource(R.string.amp_mode_class_h),
                            selected = selectedUsbAmp == 0,
                            onClick = { selectedUsbAmp = if (selectedUsbAmp == 0) null else 0 },
                        )
                    }
                    if (devState.isUsbDevice && devState.usbCapabilities.supportsMicMonitor) {
                        ThemedSelectableChip(
                            label = stringResource(R.string.tile_mic_monitor),
                            selected = selectedUsbMicMon == true,
                            onClick = { selectedUsbMicMon = if (selectedUsbMicMon == true) null else true },
                        )
                    }
                }
            }

        if (isHyperOs) {
            MiuixCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 14.dp,
                insideMargin = PaddingValues(0.dp),
                colors = MiuixCardDefaults.defaultColors(color = tokens.track),
            ) {
                SuperSwitch(
                    checked = revertOnExit,
                    onCheckedChange = { revertOnExit = it },
                    title = stringResource(R.string.per_app_revert_title),
                    summary = if (revertOnExit) stringResource(R.string.per_app_revert_on_sub)
                    else stringResource(R.string.per_app_revert_off_sub),
                )
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(role = Role.Switch) { revertOnExit = !revertOnExit }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isMonolith) {
                            stringResource(R.string.per_app_revert_title).uppercase()
                        } else {
                            stringResource(R.string.per_app_revert_title)
                        },
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = if (isMonolith) JetBrainsMonoFamily else MaterialTheme.typography.titleSmall.fontFamily,
                        ),
                        color = if (isExpressive) MaterialTheme.colorScheme.onSurface else tokens.fgPrimary,
                    )
                    Text(
                        text = if (revertOnExit) stringResource(R.string.per_app_revert_on_sub)
                        else stringResource(R.string.per_app_revert_off_sub),
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = if (isMonolith) JetBrainsMonoFamily else MaterialTheme.typography.bodySmall.fontFamily,
                        ),
                        color = if (isExpressive) MaterialTheme.colorScheme.onSurfaceVariant else tokens.fgSecondary,
                    )
                }
                Spacer(Modifier.width(8.dp))
                ExpressiveSwitch(checked = revertOnExit, onCheckedChange = { revertOnExit = it })
            }
        }
        }
    }

    val dialogBadge: @Composable (androidx.compose.ui.unit.Dp, androidx.compose.ui.unit.Dp) -> Unit = { boxSize, iconSize ->
        when (style) {
            AppThemeStyle.EXPRESSIVE -> {
                Box(
                    modifier = Modifier
                        .size(boxSize)
                        .clip(MaterialShapes.Cookie9Sided.toShape())
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(iconSize),
                    )
                }
            }
            AppThemeStyle.HYPEROS -> {
                Box(
                    modifier = Modifier
                        .size(boxSize)
                        .clip(miuixShape(if (boxSize >= 44.dp) 14.dp else 10.dp))
                        .background(tokens.accentFill),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = tokens.accent,
                        modifier = Modifier.size(iconSize),
                    )
                }
            }
            AppThemeStyle.STUDIO, AppThemeStyle.MONOLITH -> {
                val badgeShape = RoundedCornerShape(if (boxSize >= 44.dp) 10.dp else 8.dp)
                Box(
                    modifier = Modifier
                        .size(boxSize)
                        .clip(badgeShape)
                        .background(tokens.accentFill)
                        .border(
                            width = if (isMonolith) 1.dp else 0.5.dp,
                            color = tokens.accent.copy(alpha = 0.45f),
                            shape = badgeShape,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = tokens.accent,
                        modifier = Modifier.size(iconSize),
                    )
                }
            }
        }
    }

    if (isHyperOs) {
        val saveAction = {
            onSave(
                initial.copy(
                    ancModeName = selectedAnc,
                    eqPresetId = selectedPresetId,
                    eqFlatBypass = eqFlatBypass,
                    deviceScopeKey = selectedScopeKey,
                    btSpatialEnabled = selectedBtSpatial,
                    btDynamicBassEnabled = selectedBtBass,
                    usbAmpMode = selectedUsbAmp,
                    usbMicMonitor = selectedUsbMicMon,
                    revertOnExit = revertOnExit,
                ),
            )
        }
        val canSave = selectedAnc != null || selectedPresetId != null || eqFlatBypass ||
            selectedBtSpatial != null || selectedBtBass != null || selectedUsbAmp != null || selectedUsbMicMon != null
        DeskAwareWindowDialog(
            show = show,
            title = initial.appLabel,
            onDismissRequest = onDismiss,
            onDismissFinished = onDismissFinished,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = posture.adaptiveDialogMaxHeight()),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                if (isWide) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = bodyMaxHeight),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(0.50f)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            noiseControlSection()
                            revertSection()
                        }
                        Column(
                            modifier = Modifier
                                .weight(0.50f)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            eqPresetSection()
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = bodyMaxHeight)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        noiseControlSection()
                        ThemedDivider()
                        eqPresetSection()
                        revertSection()
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    MiuixTextButton(
                        text = stringResource(R.string.action_cancel),
                        onClick = onDismiss,
                        colors = MiuixButtonDefaults.textButtonColors(),
                        modifier = Modifier.weight(1f),
                    )
                    MiuixTextButton(
                        text = stringResource(R.string.per_app_save_rule),
                        onClick = saveAction,
                        enabled = canSave,
                        colors = MiuixButtonDefaults.textButtonColorsPrimary(),
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
        return
    }

    val saveAction = {
        onSave(
            initial.copy(
                ancModeName = selectedAnc,
                eqPresetId = selectedPresetId,
                eqFlatBypass = eqFlatBypass,
                deviceScopeKey = selectedScopeKey,
                btSpatialEnabled = selectedBtSpatial,
                btDynamicBassEnabled = selectedBtBass,
                usbAmpMode = selectedUsbAmp,
                usbMicMonitor = selectedUsbMicMon,
                revertOnExit = revertOnExit,
            ),
        )
    }
    val canSave = selectedAnc != null || selectedPresetId != null || eqFlatBypass ||
        selectedBtSpatial != null || selectedBtBass != null || selectedUsbAmp != null || selectedUsbMicMon != null

    if (isExpressive) {
        AlertDialog(
            onDismissRequest = onDismiss,
            properties = EdgeToEdgeDialogProperties,
            modifier = adaptiveEdgeToEdgeDialogModifier(maxWidth = if (isWide) 680.dp else 520.dp),
            shape = MaterialTheme.shapes.extraLarge,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 0.dp,
            icon = if (posture.isTabletopPosture || isWide) null else {
                { dialogBadge(48.dp, 24.dp) }
            },
            title = {
                if (isWide) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        dialogBadge(34.dp, 18.dp)
                        Text(
                            text = initial.appLabel,
                            style = MaterialTheme.typography.titleLargeEmphasized,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                } else {
                    Text(
                        text = initial.appLabel,
                        style = MaterialTheme.typography.headlineSmallEmphasized,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            },
            text = {
                ApplyDeskModeDialogGravity()
                if (isWide) {
                    // Wide 2-Pane Split for Landscape / Tablet / Foldables
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = bodyMaxHeight),
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(0.50f)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            noiseControlSection()
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            revertSection()
                        }
                        Column(
                            modifier = Modifier
                                .weight(0.50f)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            eqPresetSection()
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = bodyMaxHeight)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        noiseControlSection()
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        eqPresetSection()
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        revertSection()
                    }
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
                    onClick = saveAction,
                    enabled = canSave,
                    shapes = ButtonDefaults.shapes(),
                ) {
                    Text(stringResource(R.string.per_app_save_rule))
                }
            },
        )
        return
    }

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
            modifier = adaptiveEdgeToEdgeDialogModifier(maxWidth = if (isWide) 680.dp else 520.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    dialogBadge(38.dp, 19.dp)
                    Text(
                        text = if (isMonolith) initial.appLabel.uppercase() else initial.appLabel,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = if (isMonolith) DotoDisplayFamily else PlusJakartaSansFamily,
                            fontWeight = if (isMonolith) FontWeight.Bold else FontWeight.SemiBold,
                            letterSpacing = if (isMonolith) 0.6.sp else 0.sp,
                        ),
                        color = tokens.fgPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }

                ThemedDivider()

                if (isWide) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = bodyMaxHeight),
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(0.50f)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            noiseControlSection()
                            ThemedDivider()
                            revertSection()
                        }
                        Column(
                            modifier = Modifier
                                .weight(0.50f)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            eqPresetSection()
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = bodyMaxHeight)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        noiseControlSection()
                        ThemedDivider()
                        eqPresetSection()
                        ThemedDivider()
                        revertSection()
                    }
                }

                ThemedDivider()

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
                        text = stringResource(R.string.per_app_save_rule),
                        onClick = saveAction,
                        enabled = canSave,
                        height = 48.dp,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun RuleMetaChip(
    icon: ImageVector,
    label: String,
    containerColor: Color,
    contentColor: Color,
    borderColor: Color? = null,
    borderWidth: Dp = 1.dp,
    shape: Shape = CircleShape,
) {
    val isMonolith = MoondropDesign.style == AppThemeStyle.MONOLITH
    Surface(
        shape = shape,
        color = containerColor,
        border = borderColor?.let { BorderStroke(borderWidth, it) },
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(13.dp),
            )
            Text(
                text = if (isMonolith) label.uppercase() else label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = if (isMonolith) JetBrainsMonoFamily else MaterialTheme.typography.labelSmall.fontFamily,
                ),
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private fun loadLaunchableApps(pm: PackageManager, ownPackage: String): List<LaunchableAppItem> {
    val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    val resolved = pm.queryIntentActivities(intent, 0)
    val seen = HashSet<String>()
    val list = mutableListOf<LaunchableAppItem>()
    for (ri in resolved) {
        val pkg = ri.activityInfo?.packageName ?: continue
        if (pkg == ownPackage || !seen.add(pkg)) continue
        val label = ri.loadLabel(pm)?.toString()?.trim()?.ifEmpty { pkg } ?: pkg
        val iconBmp = try {
            drawableToBitmap(ri.loadIcon(pm))
        } catch (_: Throwable) {
            null
        }
        list.add(LaunchableAppItem(pkg, label, iconBmp))
    }
    return list.sortedBy { it.label.lowercase() }
}

private fun drawableToBitmap(drawable: Drawable?): Bitmap? {
    if (drawable == null) return null
    if (drawable is BitmapDrawable && drawable.bitmap != null) return drawable.bitmap
    val size = 96
    val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    drawable.setBounds(0, 0, size, size)
    drawable.draw(canvas)
    return bmp
}
