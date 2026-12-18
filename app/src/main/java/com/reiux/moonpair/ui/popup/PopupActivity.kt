package com.reiux.moonpair.ui.popup

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.PredictiveBackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reiux.moonpair.MainActivity
import com.reiux.moonpair.R
import com.reiux.moonpair.bluetooth.AncMode
import com.reiux.moonpair.bluetooth.MoondropDeviceState
import com.reiux.moonpair.bluetooth.MoondropProtocolClient
import com.reiux.moonpair.bluetooth.MoondropStateStore
import com.reiux.moonpair.bluetooth.NearbyPairingManager
import com.reiux.moonpair.bluetooth.NearbyPairingPhase
import com.reiux.moonpair.bluetooth.NearbyPairingUiState
import com.reiux.moonpair.bluetooth.UsbGainStyle
import com.reiux.moonpair.network.DeviceArtworkCache
import com.reiux.moonpair.prefs.AppPreferences
import com.reiux.moonpair.prefs.AppThemeStyle
import com.reiux.moonpair.ui.components.AncModeSelector
import com.reiux.moonpair.ui.components.BatteryStatCard
import com.reiux.moonpair.ui.components.ConnectionStatusPill
import com.reiux.moonpair.ui.components.EarbudProductHero
import com.reiux.moonpair.ui.components.earbudColorFilterFor
import com.reiux.moonpair.ui.components.ThemedHeroBatteryStrip
import com.reiux.moonpair.ui.components.ThemedPrimaryButton
import com.reiux.moonpair.ui.components.ThemedSecondaryButton
import com.reiux.moonpair.ui.theme.DotoDisplayFamily
import com.reiux.moonpair.ui.theme.JetBrainsMonoFamily
import com.reiux.moonpair.ui.theme.LocalWindowPosture
import com.reiux.moonpair.ui.theme.MoondropDesign
import com.reiux.moonpair.ui.theme.MoonPairTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.IconButton as MiuixIconButton
import top.yukonga.miuix.kmp.theme.miuixShape

class PopupActivity : ComponentActivity() {

    private var isPreviewState by mutableStateOf(false)
    private var intentSeq by mutableIntStateOf(0)
    private var awaitingUsbPermission: Boolean = false
    private var userDismissedNearby: Boolean = false

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(com.reiux.moonpair.prefs.LocaleHelper.wrapContext(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AppPreferences.init(this)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }

        isPreviewState = intent?.getBooleanExtra(EXTRA_IS_PREVIEW, false) ?: false

        setContent {
            MoonPairTheme {
                val state by MoondropStateStore.state.collectAsState()
                val nearbyState by NearbyPairingManager.state.collectAsState()
                ExpressiveFastPairPopup(
                    state = state,
                    nearbyState = nearbyState,
                    isPreview = isPreviewState,
                    intentSeq = intentSeq,
                    onSelectAnc = { mode ->
                        MoondropProtocolClient.setAncMode(mode)
                    },
                    onConnectNearby = {
                        NearbyPairingManager.startConnectOrPair(this)
                    },
                    onOpenBluetoothSettings = {
                        NearbyPairingManager.dismissCurrent(this, applyCooldown = false)
                        try {
                            startActivity(
                                Intent(Settings.ACTION_BLUETOOTH_SETTINGS).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                },
                            )
                        } catch (_: ActivityNotFoundException) {
                        }
                        finish()
                    },
                    onDismissNearby = {
                        userDismissedNearby = true
                        NearbyPairingManager.dismissCurrent(this, applyCooldown = true)
                    },
                    onGrantUsbAccess = {
                        val attached = com.reiux.moonpair.usb.UsbEchoAClient.findAttachedSupportedDevices(this)
                        val target = attached.firstOrNull { (dev, _) ->
                            com.reiux.moonpair.usb.UsbEchoAClient.usbAddressFor(dev) == state.macAddress
                        } ?: attached.firstOrNull()
                        if (target != null) {
                            awaitingUsbPermission = true
                            val weakSelf = java.lang.ref.WeakReference(this)
                            com.reiux.moonpair.usb.UsbEchoAClient.connect(
                                context = this,
                                device = target.first,
                                requestPermissionIfNeeded = true,
                            ) { _, _ ->
                                weakSelf.get()?.awaitingUsbPermission = false
                            }
                        }
                    },
                    onOpenApp = {
                        startActivity(
                            Intent(this, MainActivity::class.java).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                            },
                        )
                        finish()
                    },
                    onFinish = { finish() },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val incomingNearby = intent.getBooleanExtra(EXTRA_NEARBY_MODE, false)
        if (!incomingNearby && NearbyPairingManager.state.value?.isSimulated == true) {
            NearbyPairingManager.dismissCurrent(this, applyCooldown = false)
        }
        isPreviewState = intent.getBooleanExtra(EXTRA_IS_PREVIEW, false)
        userDismissedNearby = false
        intentSeq++
    }

    override fun onStart() {
        super.onStart()
        NearbyPairingManager.setPopupVisible(true)
    }

    override fun onResume() {
        super.onResume()
        awaitingUsbPermission = false
        NearbyPairingManager.setPopupVisible(true)
    }

    override fun onStop() {
        super.onStop()
        NearbyPairingManager.setPopupVisible(false)
        val keepAliveForSystemDialog = awaitingUsbPermission || NearbyPairingManager.isAwaitingSystemPairingDialog()
        if (!isChangingConfigurations && !keepAliveForSystemDialog) {
            if (!userDismissedNearby && NearbyPairingManager.state.value != null) {
                NearbyPairingManager.dismissCurrent(this, applyCooldown = true)
            }
            finish()
        }
    }

    override fun onDestroy() {
        NearbyPairingManager.setPopupVisible(false)
        awaitingUsbPermission = false
        super.onDestroy()
    }

    companion object {
        const val EXTRA_IS_PREVIEW = "extra_is_preview"
        const val EXTRA_NEARBY_MODE = "extra_nearby_mode"
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ExpressiveFastPairPopup(
    state: MoondropDeviceState,
    nearbyState: NearbyPairingUiState?,
    isPreview: Boolean,
    intentSeq: Int,
    onSelectAnc: (AncMode) -> Unit,
    onConnectNearby: () -> Unit,
    onOpenBluetoothSettings: () -> Unit,
    onDismissNearby: () -> Unit,
    onGrantUsbAccess: () -> Unit,
    onOpenApp: () -> Unit,
    onFinish: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val motion = MaterialTheme.motionScheme
    val density = LocalDensity.current
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens
    var visible by remember { mutableStateOf(false) }
    var isDismissing by remember { mutableStateOf(false) }
    var dismissJob by remember { mutableStateOf<Job?>(null) }
    val backProgress = remember { Animatable(0f) }

    fun dismissSmoothly() {
        if (isDismissing) return
        isDismissing = true
        val hadNearby = nearbyState != null
        dismissJob?.cancel()
        dismissJob = scope.launch {
            visible = false
            delay(220)
            if (hadNearby) {
                onDismissNearby()
            }
            onFinish()
        }
    }

    PredictiveBackHandler(enabled = visible) { backEvents ->
        try {
            backEvents.collect { event ->
                backProgress.snapTo(event.progress.coerceIn(0f, 1f))
            }
            dismissSmoothly()
        } catch (_: CancellationException) {
            backProgress.animateTo(0f, animationSpec = motion.fastSpatialSpec())
        }
    }

    val context = LocalContext.current
    val usbTopologyVersion by com.reiux.moonpair.usb.UsbEchoAClient.usbTopologyVersion.collectAsState()
    val usbPhysicallyAttached = remember(state.isUsbDevice, state.macAddress, state.isConnected, usbTopologyVersion) {
        if (!state.isUsbDevice || state.isSimulatedDevice) {
            false
        } else {
            com.reiux.moonpair.usb.UsbEchoAClient.findAttachedSupportedDevices(context)
                .any { (dev, _) -> com.reiux.moonpair.usb.UsbEchoAClient.usbAddressFor(dev) == state.macAddress }
        }
    }
    val effectiveConnected = state.isConnected || usbPhysicallyAttached
    val usbNeedsPermission = state.isUsbDevice && !state.isConnected && !state.isConnecting && usbPhysicallyAttached
    val isNearbyMode = nearbyState != null

    var hasObservedActiveConnection by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(intentSeq) {
        dismissJob?.cancel()
        dismissJob = null
        isDismissing = false
        visible = true
        hasObservedActiveConnection = false
    }

    // Complete seamless nearby -> connected handoff once live device state connects
    LaunchedEffect(state.isConnected, state.macAddress, state.deviceName, nearbyState?.macAddress, nearbyState?.phase) {
        val nearby = nearbyState ?: return@LaunchedEffect
        if (!nearby.isSimulated && state.isConnected && !state.isUsbDevice) {
            NearbyPairingManager.onMoondropDeviceConnected(context, state.macAddress, state.deviceName)
        }
    }

    LaunchedEffect(effectiveConnected, state.isConnecting, isNearbyMode, intentSeq) {
        if (!isNearbyMode && (effectiveConnected || state.isConnecting)) {
            hasObservedActiveConnection = true
        }
    }

    // Auto-dismiss once an observed connection disconnects (or USB DAC unplugs), or after a 3.5s grace period if never connected
    LaunchedEffect(effectiveConnected, state.isConnecting, isPreview, isNearbyMode, hasObservedActiveConnection, intentSeq) {
        if (isPreview || isNearbyMode) return@LaunchedEffect
        if (!effectiveConnected && !state.isConnecting) {
            if (!hasObservedActiveConnection) {
                delay(3500)
            }
            visible = false
            delay(220)
            onFinish()
        }
    }

    val posture = LocalWindowPosture.current
    val useTwoPane = posture.isMediumWidth || posture.isBookPosture
    val isWideLayout = useTwoPane
    val floatAtCenter = useTwoPane && posture.isLandscape && !posture.isTabletopPosture

    val sheetShape = when (style) {
        AppThemeStyle.EXPRESSIVE -> MaterialTheme.shapes.extraLarge
        AppThemeStyle.HYPEROS -> miuixShape(28.dp)
        AppThemeStyle.STUDIO -> RoundedCornerShape(26.dp)
        AppThemeStyle.MONOLITH -> RoundedCornerShape(20.dp)
    }
    val sheetColor = when (style) {
        AppThemeStyle.EXPRESSIVE -> MaterialTheme.colorScheme.surfaceContainerHigh
        AppThemeStyle.HYPEROS -> tokens.cardElevated
        AppThemeStyle.STUDIO, AppThemeStyle.MONOLITH -> tokens.cardElevated
    }
    val sheetBorder = when (style) {
        AppThemeStyle.EXPRESSIVE, AppThemeStyle.HYPEROS -> null
        AppThemeStyle.STUDIO -> BorderStroke(0.5.dp, tokens.border)
        AppThemeStyle.MONOLITH -> BorderStroke(1.dp, tokens.border)
    }
    val sheetTonalElevation = 0.dp
    val sheetShadowElevation = when (style) {
        AppThemeStyle.EXPRESSIVE -> 14.dp
        AppThemeStyle.HYPEROS -> 16.dp
        AppThemeStyle.STUDIO -> 16.dp
        AppThemeStyle.MONOLITH -> 10.dp
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { dismissSmoothly() },
            ),
        contentAlignment = if (floatAtCenter) Alignment.Center else Alignment.BottomCenter,
    ) {
        AnimatedVisibility(
            visible = visible,
            enter = if (floatAtCenter) {
                scaleIn(
                    initialScale = 0.92f,
                    animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
                ) + fadeIn(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec())
            } else {
                slideInVertically(
                    animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
                    initialOffsetY = { it },
                ) + fadeIn(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec())
            },
            exit = if (floatAtCenter) {
                scaleOut(
                    targetScale = 0.94f,
                    animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                ) + fadeOut(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec())
            } else {
                slideOutVertically(
                    animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                    targetOffsetY = { it },
                ) + fadeOut(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec())
            },
        ) {
            val bp = backProgress.value
            val pullDownPx = with(density) { (110.dp * bp).toPx() }
            Surface(
                modifier = Modifier
                    .statusBarsPadding()
                    .displayCutoutPadding()
                    .navigationBarsPadding()
                    .then(
                        when {
                            floatAtCenter -> Modifier.widthIn(max = 680.dp).fillMaxWidth(0.92f)
                            useTwoPane -> Modifier.widthIn(max = 680.dp).fillMaxWidth()
                            else -> Modifier.fillMaxWidth()
                        },
                    )
                    .then(
                        if (posture.isTabletopPosture) {
                            Modifier.heightIn(max = posture.tabletopBottomPaneHeight(defaultMinDp = 180.dp))
                        } else {
                            Modifier
                        },
                    )
                    .then(
                        if (style == AppThemeStyle.HYPEROS) {
                            Modifier.padding(
                                start = 12.dp,
                                end = 12.dp,
                                top = if (isWideLayout) 12.dp else 0.dp,
                                bottom = 12.dp,
                            )
                        } else {
                            Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                        },
                    )
                    .graphicsLayer {
                        val s = 1f - (0.05f * bp)
                        scaleX = s
                        scaleY = s
                        translationY = pullDownPx
                        alpha = 1f - (0.18f * bp)
                    }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    ),
                shape = sheetShape,
                color = sheetColor,
                border = sheetBorder,
                tonalElevation = sheetTonalElevation,
                shadowElevation = sheetShadowElevation,
            ) {
                if (style == AppThemeStyle.HYPEROS) {
                    HyperOsFastPairPopupContent(
                        state = state,
                        nearbyState = nearbyState,
                        usbNeedsPermission = usbNeedsPermission,
                        isWideLayout = isWideLayout,
                        onSelectAnc = onSelectAnc,
                        onConnectNearby = onConnectNearby,
                        onOpenBluetoothSettings = onOpenBluetoothSettings,
                        onGrantUsbAccess = onGrantUsbAccess,
                        onOpenApp = onOpenApp,
                        onDismiss = { dismissSmoothly() },
                    )
                } else {
                Box(modifier = Modifier.fillMaxWidth()) {
                    // Theme-specific subtle top wash inside sheet
                    when (style) {
                        AppThemeStyle.STUDIO -> {
                            StudioPopupAuraWash(
                                auraLeft = tokens.auraLeft,
                                auraRight = tokens.auraRight,
                                isDark = tokens.isDark,
                                modifier = Modifier.matchParentSize(),
                            )
                        }
                        AppThemeStyle.MONOLITH -> {
                            MonolithPopupDotWash(
                                dotColor = tokens.fgPrimary.copy(alpha = if (tokens.isDark) 0.12f else 0.10f),
                                modifier = Modifier.matchParentSize(),
                            )
                        }
                        AppThemeStyle.EXPRESSIVE, AppThemeStyle.HYPEROS -> Unit
                    }

                    val activeDisplayName = nearbyState?.displayModel ?: state.deviceName
                    val nearbyIsBusy = nearbyState?.phase == NearbyPairingPhase.PAIRING ||
                        nearbyState?.phase == NearbyPairingPhase.CONNECTING
                    val nearbyStatusConnectingLabel = when (nearbyState?.phase) {
                        NearbyPairingPhase.PAIRING -> stringResource(R.string.nearby_status_pairing)
                        NearbyPairingPhase.CONNECTING -> stringResource(R.string.status_connecting)
                        else -> null
                    }
                    val nearbyStatusIdleLabel = when (nearbyState?.phase) {
                        NearbyPairingPhase.DETECTED -> stringResource(
                            if (nearbyState.isAlreadyBonded) {
                                R.string.nearby_status_ready_to_connect
                            } else {
                                R.string.nearby_status_ready_to_pair
                            },
                        )
                        NearbyPairingPhase.FAILED -> stringResource(
                            if (nearbyState.failureIsCanceled) {
                                R.string.nearby_status_canceled
                            } else {
                                R.string.nearby_status_failed
                            },
                        )
                        else -> null
                    }

                    val morphEffectsSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
                    val statsAndControls: @Composable () -> Unit = {
                        AnimatedContent(
                            targetState = nearbyState != null,
                            transitionSpec = {
                                fadeIn(animationSpec = morphEffectsSpec) togetherWith
                                    fadeOut(animationSpec = morphEffectsSpec)
                            },
                            label = "popupControlsMorph",
                        ) { showingNearby ->
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                if (showingNearby && nearbyState != null) {
                                    NearbyPopupActionButtons(
                                        nearbyState = nearbyState,
                                        style = style,
                                        onConnectNearby = onConnectNearby,
                                        onOpenBluetoothSettings = onOpenBluetoothSettings,
                                    )
                                } else {
                                    when (style) {
                                        AppThemeStyle.EXPRESSIVE -> {
                                            ExpressivePopupStats(state = state, isWideLayout = useTwoPane)
                                        }
                                        AppThemeStyle.HYPEROS -> Unit
                                        AppThemeStyle.STUDIO, AppThemeStyle.MONOLITH -> {
                                            ThemedPopupStatsCapsule(state = state, isMonolith = style == AppThemeStyle.MONOLITH)
                                        }
                                    }

                                    if (state.isUsbDevice && state.isConnected) {
                                        val popupCtx = androidx.compose.ui.platform.LocalContext.current
                                        val popupSettings by com.reiux.moonpair.prefs.AppPreferences.settings.collectAsState()
                                        val activeDacKey = remember(state.macAddress, state.deviceName) {
                                            com.reiux.moonpair.usb.UsbEchoAClient.currentStableDacKey() ?: state.macAddress
                                        }
                                        val availableRigs = remember(popupSettings.iemRigs, activeDacKey) {
                                            com.reiux.moonpair.usb.RigSwitchPlanner.availableRigsForDac(popupSettings.iemRigs, activeDacKey)
                                        }
                                        if (availableRigs.isNotEmpty()) {
                                            com.reiux.moonpair.ui.components.IemGearRackPopupChips(
                                                rigs = availableRigs,
                                                activeRigId = popupSettings.activeRigIdByDac[activeDacKey],
                                                onSelectRig = { rig ->
                                                    com.reiux.moonpair.usb.UsbEchoAClient.applyIemRig(popupCtx, rig)
                                                },
                                            )
                                        }
                                    }

                                    if (!state.isUsbDevice && state.supportedAncModes.isNotEmpty()) {
                                        val popupSettings by com.reiux.moonpair.prefs.AppPreferences.settings.collectAsState()
                                        val effectivePopupAnc = remember(
                                            state.supportedAncModes,
                                            state.supportsWind,
                                            popupSettings.forceShowWindToggle,
                                        ) {
                                            if ((state.supportsWind || popupSettings.forceShowWindToggle) &&
                                                AncMode.WIND !in state.supportedAncModes
                                            ) {
                                                state.supportedAncModes + AncMode.WIND
                                            } else {
                                                state.supportedAncModes
                                            }
                                        }
                                        AncModeSelector(
                                            modes = effectivePopupAnc,
                                            selected = state.ancMode,
                                            onSelect = onSelectAnc,
                                        )
                                    }

                                    if (usbNeedsPermission) {
                                        if (style == AppThemeStyle.EXPRESSIVE) {
                                            Button(
                                                onClick = onGrantUsbAccess,
                                                shapes = ButtonDefaults.shapes(),
                                                modifier = Modifier.fillMaxWidth(),
                                            ) {
                                                Text(stringResource(R.string.usb_grant_access))
                                            }
                                        } else {
                                            ThemedPrimaryButton(
                                                text = stringResource(R.string.usb_grant_access),
                                                onClick = onGrantUsbAccess,
                                                modifier = Modifier.fillMaxWidth(),
                                                height = 48.dp,
                                            )
                                        }
                                    } else {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(if (style == AppThemeStyle.HYPEROS) 12.dp else 10.dp),
                                        ) {
                                            if (style == AppThemeStyle.EXPRESSIVE) {
                                                FilledTonalButton(
                                                    onClick = onOpenApp,
                                                    shapes = ButtonDefaults.shapes(),
                                                    modifier = Modifier.weight(1f),
                                                ) {
                                                    Text(stringResource(R.string.tab_settings))
                                                }
                                                Button(
                                                    onClick = { dismissSmoothly() },
                                                    shapes = ButtonDefaults.shapes(),
                                                    modifier = Modifier.weight(1f),
                                                ) {
                                                    Text(stringResource(R.string.action_done))
                                                }
                                            } else {
                                                val btnHeight = 48.dp
                                                ThemedSecondaryButton(
                                                    text = stringResource(R.string.tab_settings),
                                                    onClick = onOpenApp,
                                                    modifier = Modifier.weight(1f),
                                                    height = btnHeight,
                                                )
                                                ThemedPrimaryButton(
                                                    text = stringResource(R.string.action_done),
                                                    onClick = { dismissSmoothly() },
                                                    modifier = Modifier.weight(1f),
                                                    height = btnHeight,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    val titleTextStyle = when (style) {
                        AppThemeStyle.EXPRESSIVE -> if (useTwoPane) {
                            MaterialTheme.typography.headlineSmallEmphasized
                        } else {
                            MaterialTheme.typography.titleLargeEmphasized
                        }
                        AppThemeStyle.HYPEROS -> MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold)
                        AppThemeStyle.STUDIO -> MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                        AppThemeStyle.MONOLITH -> MaterialTheme.typography.headlineSmall.copy(
                            fontFamily = DotoDisplayFamily,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.6.sp,
                        )
                    }
                    val titleColor = if (style == AppThemeStyle.EXPRESSIVE) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        tokens.fgPrimary
                    }

                    if (useTwoPane) {
                        // Two-pane composition (Title + Status + Earbuds on left; Battery + ANC + Actions on right)
                        val startWeight = if (posture.isBookPosture) posture.twoPaneStartWeight(0.42f) else 0.42f
                        val endWeight = (1f - startWeight).coerceAtLeast(0.42f)
                        val paneGap = posture.twoPaneHorizontalGap(16.dp)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                                .padding(start = 22.dp, end = 22.dp, top = 18.dp, bottom = 18.dp),
                            horizontalArrangement = Arrangement.spacedBy(paneGap),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(
                                modifier = Modifier.weight(startWeight),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = if (style == AppThemeStyle.MONOLITH) activeDisplayName.uppercase() else activeDisplayName,
                                    style = titleTextStyle,
                                    color = titleColor,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                ConnectionStatusPill(
                                    isConnecting = if (nearbyState != null) nearbyIsBusy else state.isConnecting,
                                    isConnected = if (nearbyState != null) false else state.isConnected,
                                    disconnectedLabel = if (nearbyState != null) {
                                        nearbyStatusIdleLabel
                                    } else if (usbNeedsPermission) {
                                        stringResource(R.string.popup_usb_access_needed)
                                    } else {
                                        null
                                    },
                                    connectingLabel = nearbyStatusConnectingLabel,
                                )
                                if (nearbyState != null) {
                                    EarbudProductHero(
                                        deviceName = nearbyState.displayModel,
                                        isConnecting = nearbyIsBusy,
                                        isConnected = false,
                                        fallbackRes = nearbyState.imageRes,
                                        imageHeight = if (posture.isCompactHeight) 92.dp else 128.dp,
                                        maxWidthFraction = 0.88f,
                                    )
                                } else {
                                    PopupProductHero(
                                        state = state,
                                        imageHeight = if (posture.isCompactHeight) 92.dp else 128.dp,
                                        maxWidthFraction = 0.88f,
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier.weight(endWeight),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                statsAndControls()
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                                .padding(
                                    horizontal = if (style == AppThemeStyle.HYPEROS) 20.dp else 16.dp,
                                    vertical = if (style == AppThemeStyle.HYPEROS) 18.dp else 16.dp,
                                ),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Box(modifier = Modifier.fillMaxWidth()) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopCenter)
                                        .padding(top = 2.dp)
                                        .width(
                                            when (style) {
                                                AppThemeStyle.MONOLITH -> 32.dp
                                                AppThemeStyle.HYPEROS -> 40.dp
                                                AppThemeStyle.EXPRESSIVE, AppThemeStyle.STUDIO -> 36.dp
                                            },
                                        )
                                        .height(
                                            when (style) {
                                                AppThemeStyle.MONOLITH, AppThemeStyle.STUDIO -> 1.dp
                                                else -> 4.dp
                                            },
                                        )
                                        .clip(
                                            if (style == AppThemeStyle.MONOLITH || style == AppThemeStyle.STUDIO) {
                                                RoundedCornerShape(0.5.dp)
                                            } else {
                                                CircleShape
                                            },
                                        )
                                        .background(
                                            when (style) {
                                                AppThemeStyle.EXPRESSIVE -> MaterialTheme.colorScheme.outlineVariant
                                                AppThemeStyle.HYPEROS -> tokens.fgMuted.copy(alpha = 0.38f)
                                                AppThemeStyle.STUDIO -> tokens.border
                                                AppThemeStyle.MONOLITH -> tokens.border
                                            },
                                        ),
                                )

                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 14.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = if (style == AppThemeStyle.MONOLITH) activeDisplayName.uppercase() else activeDisplayName,
                                        style = titleTextStyle,
                                        color = titleColor,
                                        textAlign = TextAlign.Center,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    ConnectionStatusPill(
                                        isConnecting = if (nearbyState != null) nearbyIsBusy else state.isConnecting,
                                        isConnected = if (nearbyState != null) false else state.isConnected,
                                        disconnectedLabel = if (nearbyState != null) {
                                            nearbyStatusIdleLabel
                                        } else if (usbNeedsPermission) {
                                            stringResource(R.string.popup_usb_access_needed)
                                        } else {
                                            null
                                        },
                                        connectingLabel = nearbyStatusConnectingLabel,
                                    )
                                }
                            }

                            val heroHeight = if (posture.isCompactHeight) {
                                84.dp
                            } else {
                                when (style) {
                                    AppThemeStyle.EXPRESSIVE -> 116.dp
                                    AppThemeStyle.HYPEROS -> 124.dp
                                    AppThemeStyle.STUDIO, AppThemeStyle.MONOLITH -> 120.dp
                                }
                            }
                            if (nearbyState != null) {
                                EarbudProductHero(
                                    deviceName = nearbyState.displayModel,
                                    isConnecting = nearbyIsBusy,
                                    isConnected = false,
                                    fallbackRes = nearbyState.imageRes,
                                    imageHeight = heroHeight,
                                )
                            } else {
                                PopupProductHero(
                                    state = state,
                                    imageHeight = heroHeight,
                                )
                            }

                            statsAndControls()
                        }
                    }
                }
                }
            }
        }
    }
}

@Composable
private fun rememberPopupCaseBitmap(state: MoondropDeviceState): android.graphics.Bitmap? {
    val context = LocalContext.current
    val artVersion by DeviceArtworkCache.version.collectAsState()
    val wantsCase = !state.isUsbDevice && !state.isSpeaker && (state.supportsCaseBattery || state.caseBattery != null)
    var bmp by remember(state.deviceName, wantsCase, artVersion) {
        mutableStateOf(
            if (wantsCase) DeviceArtworkCache.getCachedCaseBitmap(context, state.deviceName) else null,
        )
    }
    LaunchedEffect(state.deviceName, wantsCase, artVersion) {
        if (wantsCase && bmp == null) {
            bmp = DeviceArtworkCache.ensureCaseArtworkLoaded(context, state.deviceName)
        }
    }
    return bmp
}

/**
 * Shared popup product hero for Material Expressive, Acoustic Studio, and Monolith:
 * shows side-by-side Earbuds (left) + Charging Case (right) for case-battery models
 * (Pudding, Sparxie, Mirage), and the standard centered earbuds hero for all other models.
 */
@Composable
private fun PopupProductHero(
    state: MoondropDeviceState,
    imageHeight: androidx.compose.ui.unit.Dp,
    maxWidthFraction: Float = 1f,
) {
    val caseBmp = rememberPopupCaseBitmap(state)
    val appSettings by AppPreferences.settings.collectAsState()
    val artColorFilter = remember(state.deviceName, state.earbudColorCode, appSettings.dotsColorway) {
        earbudColorFilterFor(state.deviceName, state.earbudColorCode, appSettings.dotsColorway)
    }
    if (caseBmp != null) {
        Row(
            modifier = Modifier
                .fillMaxWidth(maxWidthFraction)
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                val hasAnyBudBat = state.leftBattery != null || state.rightBattery != null
                val popLeftOnline = !state.isConnected || state.isSingleBattery || state.isUsbDevice || state.isSpeaker || !hasAnyBudBat || state.leftBattery != null
                val popRightOnline = !state.isConnected || state.isSingleBattery || state.isUsbDevice || state.isSpeaker || !hasAnyBudBat || state.rightBattery != null
                EarbudProductHero(
                    deviceName = state.deviceName,
                    isConnecting = state.isConnecting,
                    isConnected = state.isConnected,
                    fallbackRes = state.deviceImageRes,
                    imageHeight = imageHeight,
                    maxWidthFraction = 0.94f,
                    earbudColorCode = state.earbudColorCode,
                    leftOnline = popLeftOnline,
                    rightOnline = popRightOnline,
                )
            }
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    bitmap = caseBmp.asImageBitmap(),
                    contentDescription = stringResource(R.string.popup_device_case_cd, state.deviceName),
                    contentScale = ContentScale.Fit,
                    colorFilter = artColorFilter,
                    modifier = Modifier
                        .fillMaxWidth(0.94f)
                        .height(imageHeight),
                )
            }
        }
    } else {
        val hasAnyBudBat = state.leftBattery != null || state.rightBattery != null
        val popLeftOnline = !state.isConnected || state.isSingleBattery || state.isUsbDevice || state.isSpeaker || !hasAnyBudBat || state.leftBattery != null
        val popRightOnline = !state.isConnected || state.isSingleBattery || state.isUsbDevice || state.isSpeaker || !hasAnyBudBat || state.rightBattery != null
        EarbudProductHero(
            deviceName = state.deviceName,
            isConnecting = state.isConnecting,
            isConnected = state.isConnected,
            fallbackRes = state.deviceImageRes,
            imageHeight = imageHeight,
            maxWidthFraction = maxWidthFraction,
            earbudColorCode = state.earbudColorCode,
            leftOnline = popLeftOnline,
            rightOnline = popRightOnline,
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun NearbyPopupActionButtons(
    nearbyState: NearbyPairingUiState,
    style: AppThemeStyle,
    onConnectNearby: () -> Unit,
    onOpenBluetoothSettings: () -> Unit,
) {
    val isBusy = nearbyState.phase == NearbyPairingPhase.PAIRING ||
        nearbyState.phase == NearbyPairingPhase.CONNECTING
    val primaryLabel = when (nearbyState.phase) {
        NearbyPairingPhase.DETECTED -> stringResource(R.string.nearby_action_connect)
        NearbyPairingPhase.PAIRING -> stringResource(R.string.nearby_status_pairing)
        NearbyPairingPhase.CONNECTING -> stringResource(R.string.status_connecting)
        NearbyPairingPhase.FAILED -> stringResource(R.string.nearby_action_try_again)
    }
    val btnHeight = 48.dp

    if (nearbyState.phase == NearbyPairingPhase.FAILED) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(if (style == AppThemeStyle.HYPEROS) 12.dp else 10.dp),
        ) {
            if (style == AppThemeStyle.EXPRESSIVE) {
                FilledTonalButton(
                    onClick = onOpenBluetoothSettings,
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier.weight(1f),
                ) {
                    Text(stringResource(R.string.action_bluetooth))
                }
                Button(
                    onClick = onConnectNearby,
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier.weight(1f),
                ) {
                    Text(primaryLabel)
                }
            } else {
                ThemedSecondaryButton(
                    text = stringResource(R.string.action_bluetooth),
                    onClick = onOpenBluetoothSettings,
                    modifier = Modifier.weight(1f),
                    height = btnHeight,
                )
                ThemedPrimaryButton(
                    text = primaryLabel,
                    onClick = onConnectNearby,
                    modifier = Modifier.weight(1f),
                    height = btnHeight,
                )
            }
        }
    } else {
        if (style == AppThemeStyle.EXPRESSIVE) {
            Button(
                onClick = onConnectNearby,
                enabled = !isBusy,
                shapes = ButtonDefaults.shapes(),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(primaryLabel)
            }
        } else {
            ThemedPrimaryButton(
                text = primaryLabel,
                onClick = onConnectNearby,
                enabled = !isBusy,
                height = btnHeight,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = if (style == AppThemeStyle.HYPEROS) 2.dp else 0.dp),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun HyperOsFastPairPopupContent(
    state: MoondropDeviceState,
    nearbyState: NearbyPairingUiState?,
    usbNeedsPermission: Boolean,
    isWideLayout: Boolean,
    onSelectAnc: (AncMode) -> Unit,
    onConnectNearby: () -> Unit,
    onOpenBluetoothSettings: () -> Unit,
    onGrantUsbAccess: () -> Unit,
    onOpenApp: () -> Unit,
    onDismiss: () -> Unit,
) {
    val posture = LocalWindowPosture.current
    val tokens = MoondropDesign.tokens
    val popupSettings by com.reiux.moonpair.prefs.AppPreferences.settings.collectAsState()
    val caseBmp = rememberPopupCaseBitmap(state)
    val hasSideBySideCase = nearbyState == null && caseBmp != null && !state.isUsbDevice && !state.isSpeaker && (state.supportsCaseBattery || state.caseBattery != null)
    val effectivePopupAnc = remember(
        state.supportedAncModes,
        state.supportsWind,
        popupSettings.forceShowWindToggle,
    ) {
        if (!state.isUsbDevice && state.supportedAncModes.isNotEmpty()) {
            if ((state.supportsWind || popupSettings.forceShowWindToggle) &&
                AncMode.WIND !in state.supportedAncModes
            ) {
                state.supportedAncModes + AncMode.WIND
            } else {
                state.supportedAncModes
            }
        } else {
            emptyList()
        }
    }

    val activeTitle = nearbyState?.displayModel ?: state.deviceName
    val nearbyIsBusy = nearbyState?.phase == NearbyPairingPhase.PAIRING ||
        nearbyState?.phase == NearbyPairingPhase.CONNECTING
    val nearbyStatusConnectingLabel = when (nearbyState?.phase) {
        NearbyPairingPhase.PAIRING -> stringResource(R.string.nearby_status_pairing)
        NearbyPairingPhase.CONNECTING -> stringResource(R.string.status_connecting)
        else -> null
    }
    val nearbyStatusIdleLabel = when (nearbyState?.phase) {
        NearbyPairingPhase.DETECTED -> stringResource(
            if (nearbyState.isAlreadyBonded) {
                R.string.nearby_status_ready_to_connect
            } else {
                R.string.nearby_status_ready_to_pair
            },
        )
        NearbyPairingPhase.FAILED -> stringResource(
            if (nearbyState.failureIsCanceled) {
                R.string.nearby_status_canceled
            } else {
                R.string.nearby_status_failed
            },
        )
        else -> null
    }

    val titleText: @Composable (Modifier) -> Unit = { titleMod ->
        Text(
            text = activeTitle,
            style = MaterialTheme.typography.titleLarge.copy(
                fontSize = 20.sp,
                lineHeight = 26.sp,
                fontWeight = FontWeight.SemiBold,
            ),
            color = tokens.fgPrimary,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = titleMod,
        )
    }

    val settingsButton: @Composable (Modifier) -> Unit = { btnMod ->
        if (!usbNeedsPermission && nearbyState == null) {
            MiuixIconButton(
                onClick = onOpenApp,
                modifier = btnMod.size(44.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = stringResource(R.string.tab_settings),
                    tint = tokens.fgSecondary,
                    modifier = Modifier.size(19.dp),
                )
            }
        }
    }

    val hyperMorphEffectsSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
    val statsAndFooter: @Composable () -> Unit = {
        AnimatedContent(
            targetState = nearbyState != null,
            transitionSpec = {
                fadeIn(animationSpec = hyperMorphEffectsSpec) togetherWith
                    fadeOut(animationSpec = hyperMorphEffectsSpec)
            },
            label = "hyperOsPopupMorph",
        ) { showingNearby ->
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (showingNearby && nearbyState != null) {
                    ConnectionStatusPill(
                        isConnecting = nearbyIsBusy,
                        isConnected = false,
                        disconnectedLabel = nearbyStatusIdleLabel,
                        connectingLabel = nearbyStatusConnectingLabel,
                    )
                    NearbyPopupActionButtons(
                        nearbyState = nearbyState,
                        style = AppThemeStyle.HYPEROS,
                        onConnectNearby = onConnectNearby,
                        onOpenBluetoothSettings = onOpenBluetoothSettings,
                    )
                } else {
                    if (state.isUsbDevice || state.isSpeaker) {
                        ThemedPopupStatsCapsule(state = state, isMonolith = false)
                    } else if (!hasSideBySideCase) {
                        HyperOsPopupBatterySection(state = state)
                    }

                    if (state.isUsbDevice && state.isConnected) {
                        val popupCtx = androidx.compose.ui.platform.LocalContext.current
                        val popupSettings by com.reiux.moonpair.prefs.AppPreferences.settings.collectAsState()
                        val activeDacKey = remember(state.macAddress, state.deviceName) {
                            com.reiux.moonpair.usb.UsbEchoAClient.currentStableDacKey() ?: state.macAddress
                        }
                        val availableRigs = remember(popupSettings.iemRigs, activeDacKey) {
                            com.reiux.moonpair.usb.RigSwitchPlanner.availableRigsForDac(popupSettings.iemRigs, activeDacKey)
                        }
                        if (availableRigs.isNotEmpty()) {
                            com.reiux.moonpair.ui.components.IemGearRackPopupChips(
                                rigs = availableRigs,
                                activeRigId = popupSettings.activeRigIdByDac[activeDacKey],
                                onSelectRig = { rig ->
                                    com.reiux.moonpair.usb.UsbEchoAClient.applyIemRig(popupCtx, rig)
                                },
                            )
                        }
                    }

                    if (!state.isUsbDevice && effectivePopupAnc.isNotEmpty()) {
                        AncModeSelector(
                            modes = effectivePopupAnc,
                            selected = state.ancMode,
                            onSelect = onSelectAnc,
                        )
                    }

                    if (usbNeedsPermission) {
                        ConnectionStatusPill(
                            isConnecting = false,
                            isConnected = false,
                            disconnectedLabel = stringResource(R.string.popup_usb_access_needed),
                        )
                        ThemedPrimaryButton(
                            text = stringResource(R.string.usb_grant_access),
                            onClick = onGrantUsbAccess,
                            height = 48.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 2.dp),
                        )
                    } else {
                        ThemedPrimaryButton(
                            text = stringResource(R.string.action_done),
                            onClick = onDismiss,
                            height = 48.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 2.dp),
                        )
                    }
                }
            }
        }
    }

    val hyperOsHeroBlock: @Composable (androidx.compose.ui.unit.Dp) -> Unit = { heroH ->
        if (nearbyState != null) {
            EarbudProductHero(
                deviceName = nearbyState.displayModel,
                isConnecting = nearbyIsBusy,
                isConnected = false,
                fallbackRes = nearbyState.imageRes,
                imageHeight = heroH,
            )
        } else if (hasSideBySideCase && caseBmp != null) {
            val hasAnyBudBat = state.leftBattery != null || state.rightBattery != null
            val popLeftOnline = !state.isConnected || state.isSingleBattery || state.isUsbDevice || state.isSpeaker || !hasAnyBudBat || state.leftBattery != null
            val popRightOnline = !state.isConnected || state.isSingleBattery || state.isUsbDevice || state.isSpeaker || !hasAnyBudBat || state.rightBattery != null
            val hyperDotsColorway = AppPreferences.settings.collectAsState().value.dotsColorway

            // 1:1 Xiaomi Mi Pop-up: synchronized artwork row above vertically-centered battery row
            // so Left/Right battery icons align cleanly and Case sits centered right between them.
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.Center,
                    ) {
                        EarbudProductHero(
                            deviceName = state.deviceName,
                            isConnecting = state.isConnecting,
                            isConnected = state.isConnected,
                            fallbackRes = state.deviceImageRes,
                            imageHeight = heroH,
                            maxWidthFraction = 0.94f,
                            earbudColorCode = state.earbudColorCode,
                            leftOnline = popLeftOnline,
                            rightOnline = popRightOnline,
                        )
                    }
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            bitmap = caseBmp.asImageBitmap(),
                            contentDescription = stringResource(R.string.popup_device_case_cd, state.deviceName),
                            contentScale = ContentScale.Fit,
                            colorFilter = remember(state.deviceName, state.earbudColorCode, hyperDotsColorway) {
                                earbudColorFilterFor(state.deviceName, state.earbudColorCode, hyperDotsColorway)
                            },
                            modifier = Modifier
                                .fillMaxWidth(0.94f)
                                .height(heroH),
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.Start,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            HyperOsInlineBatteryIndicator(
                                label = stringResource(R.string.device_left),
                                percent = state.displayLeftBattery,
                                labelMinWidth = 38.dp,
                                percentMinWidth = 38.dp,
                            )
                            HyperOsInlineBatteryIndicator(
                                label = stringResource(R.string.device_right),
                                percent = state.displayRightBattery,
                                labelMinWidth = 38.dp,
                                percentMinWidth = 38.dp,
                            )
                        }
                    }
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.Center,
                    ) {
                        HyperOsInlineBatteryIndicator(
                            label = stringResource(R.string.device_case),
                            percent = state.caseBattery,
                        )
                    }
                }
            }
        } else {
            val hasAnyBudBat = state.leftBattery != null || state.rightBattery != null
            val popLeftOnline = !state.isConnected || state.isSingleBattery || state.isUsbDevice || state.isSpeaker || !hasAnyBudBat || state.leftBattery != null
            val popRightOnline = !state.isConnected || state.isSingleBattery || state.isUsbDevice || state.isSpeaker || !hasAnyBudBat || state.rightBattery != null
            EarbudProductHero(
                deviceName = state.deviceName,
                isConnecting = state.isConnecting,
                isConnected = state.isConnected,
                fallbackRes = state.deviceImageRes,
                imageHeight = heroH,
                earbudColorCode = state.earbudColorCode,
                leftOnline = popLeftOnline,
                rightOnline = popRightOnline,
            )
        }
    }

    if (isWideLayout) {
        val startWeight = if (posture.isBookPosture) posture.twoPaneStartWeight(0.46f) else 0.46f
        val endWeight = (1f - startWeight).coerceAtLeast(0.42f)
        val paneGap = posture.twoPaneHorizontalGap(16.dp)
        Box(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 22.dp, end = 22.dp, top = 18.dp, bottom = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(paneGap),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(startWeight),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    titleText(
                        Modifier
                            .fillMaxWidth()
                            .padding(start = 24.dp),
                    )
                    hyperOsHeroBlock(if (posture.isCompactHeight) 88.dp else 118.dp)
                }
                Column(
                    modifier = Modifier.weight(endWeight),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    statsAndFooter()
                }
            }
            settingsButton(
                Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 10.dp, top = 10.dp),
            )
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                settingsButton(Modifier.align(Alignment.CenterStart))
                titleText(
                    Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 36.dp),
                )
            }

            hyperOsHeroBlock(if (posture.isCompactHeight) 84.dp else if (hasSideBySideCase) 116.dp else 136.dp)

            statsAndFooter()
        }
    }
}

@Composable
private fun HyperOsPopupBatterySection(
    state: MoondropDeviceState,
    modifier: Modifier = Modifier,
) {
    val tokens = MoondropDesign.tokens
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        when {
            state.isSingleBattery -> {
                HyperOsInlineBatteryIndicator(
                    label = stringResource(R.string.device_battery),
                    percent = state.overallBattery ?: state.leftBattery ?: state.rightBattery,
                )
            }
            state.supportsCaseBattery || state.caseBattery != null -> {
                // Symmetrical 3-column layout: Left | Right | Case
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    listOf(
                        stringResource(R.string.device_left) to state.displayLeftBattery,
                        stringResource(R.string.device_right) to state.displayRightBattery,
                        stringResource(R.string.device_case) to state.caseBattery,
                    ).forEach { (label, pct) ->
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                color = tokens.fgSecondary,
                                maxLines = 1,
                            )
                            HyperOsInlineBatteryIndicator(
                                label = "",
                                percent = pct,
                                isSideSlot = true,
                            )
                        }
                    }
                }
            }
            else -> {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(28.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    HyperOsInlineBatteryIndicator(
                        label = stringResource(R.string.device_left),
                        percent = state.displayLeftBattery,
                    )
                    HyperOsInlineBatteryIndicator(
                        label = stringResource(R.string.device_right),
                        percent = state.displayRightBattery,
                    )
                }
            }
        }
    }
}

@Composable
private fun HyperOsInlineBatteryIndicator(
    label: String,
    percent: Int?,
    modifier: Modifier = Modifier,
    isSideSlot: Boolean = false,
    labelMinWidth: androidx.compose.ui.unit.Dp = androidx.compose.ui.unit.Dp.Unspecified,
    percentMinWidth: androidx.compose.ui.unit.Dp = androidx.compose.ui.unit.Dp.Unspecified,
) {
    val tokens = MoondropDesign.tokens
    val outlineColor = tokens.fgMuted.copy(alpha = if (tokens.isDark) 0.55f else 0.45f)

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (label.isNotEmpty()) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 13.sp,
                    lineHeight = 16.sp,
                    fontWeight = FontWeight.Normal,
                ),
                color = tokens.fgSecondary,
                textAlign = if (labelMinWidth != androidx.compose.ui.unit.Dp.Unspecified) TextAlign.End else TextAlign.Start,
                maxLines = 1,
                modifier = if (labelMinWidth != androidx.compose.ui.unit.Dp.Unspecified) {
                    Modifier.widthIn(min = labelMinWidth)
                } else {
                    Modifier
                },
            )
        }
        Canvas(modifier = Modifier.size(width = 24.dp, height = 12.dp)) {
            val strokeWidth = 1.2.dp.toPx()
            val halfStroke = strokeWidth / 2f
            val nubWidth = 1.8.dp.toPx()
            val nubGap = 0.8.dp.toPx()
            val bodyWidth = (size.width - nubWidth - nubGap).coerceAtLeast(0f)
            val bodyRadius = 2.5.dp.toPx()

            drawRoundRect(
                color = outlineColor,
                topLeft = Offset(halfStroke, halfStroke),
                size = Size(
                    width = (bodyWidth - strokeWidth).coerceAtLeast(0f),
                    height = (size.height - strokeWidth).coerceAtLeast(0f),
                ),
                cornerRadius = CornerRadius(bodyRadius, bodyRadius),
                style = Stroke(width = strokeWidth),
            )

            val nubHeight = size.height * 0.44f
            val nubTop = (size.height - nubHeight) / 2f
            val nubRadius = 0.9.dp.toPx()
            drawRoundRect(
                color = outlineColor,
                topLeft = Offset(bodyWidth + nubGap, nubTop),
                size = Size(width = nubWidth, height = nubHeight),
                cornerRadius = CornerRadius(nubRadius, nubRadius),
            )

            if (percent != null) {
                val clamped = percent.coerceIn(0, 100)
                if (clamped > 0) {
                    val fillColor = when {
                        clamped >= 30 -> tokens.batteryGood
                        clamped >= 15 -> tokens.batteryWarn
                        else -> tokens.batteryLow
                    }
                    val inset = strokeWidth + 1.dp.toPx()
                    val maxFillWidth = (bodyWidth - inset * 2f).coerceAtLeast(0f)
                    val fillHeight = (size.height - inset * 2f).coerceAtLeast(0f)
                    val fillWidth = (maxFillWidth * (clamped / 100f))
                        .coerceAtLeast(2.dp.toPx().coerceAtMost(maxFillWidth))
                    val innerRadius = (bodyRadius - 1.dp.toPx()).coerceAtLeast(1.dp.toPx())
                    drawRoundRect(
                        color = fillColor,
                        topLeft = Offset(inset, inset),
                        size = Size(width = fillWidth, height = fillHeight),
                        cornerRadius = CornerRadius(innerRadius, innerRadius),
                    )
                }
            }
        }
        val isSideOffline = percent == null && (isSideSlot || label == stringResource(R.string.device_left) || label == stringResource(R.string.device_right) || label == stringResource(R.string.device_case))
        Text(
            text = percent?.let { "${it.coerceIn(0, 100)}%" } ?: if (isSideOffline) stringResource(R.string.battery_offline) else "--",
            style = MaterialTheme.typography.bodySmall.copy(
                fontSize = 13.sp,
                lineHeight = 16.sp,
                fontWeight = if (isSideOffline) FontWeight.Medium else FontWeight.SemiBold,
                fontFeatureSettings = "tnum",
            ),
            color = if (isSideOffline) tokens.fgMuted else tokens.fgPrimary,
            textAlign = TextAlign.Start,
            maxLines = 1,
            modifier = if (percentMinWidth != androidx.compose.ui.unit.Dp.Unspecified) {
                Modifier.widthIn(min = percentMinWidth)
            } else {
                Modifier
            },
        )
    }
}

@Composable
private fun StudioPopupAuraWash(
    auraLeft: Color,
    auraRight: Color,
    isDark: Boolean,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        if (size.width <= 0f || size.height <= 0f) return@Canvas
        val alphaLeft = if (isDark) 0.48f else 0.55f
        val alphaRight = if (isDark) 0.36f else 0.45f
        val radius = size.width * 0.72f
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(auraLeft.copy(alpha = alphaLeft), Color.Transparent),
                center = Offset(size.width * 0.22f, size.height * 0.06f),
                radius = radius,
            ),
            size = size,
        )
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(auraRight.copy(alpha = alphaRight), Color.Transparent),
                center = Offset(size.width * 0.80f, size.height * 0.08f),
                radius = radius,
            ),
            size = size,
        )
    }
}

@Composable
private fun MonolithPopupDotWash(
    dotColor: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val spacing = 12.dp.toPx()
        val dotRadius = 1.dp.toPx()
        val maxY = (size.height * 0.46f).coerceAtLeast(120.dp.toPx())
        var y = spacing * 0.7f
        while (y < maxY) {
            val fade = (1f - (y / maxY)).coerceIn(0f, 1f)
            val rowColor = dotColor.copy(alpha = dotColor.alpha * fade)
            var x = spacing * 0.7f
            while (x < size.width - spacing * 0.3f) {
                drawCircle(
                    color = rowColor,
                    radius = dotRadius,
                    center = Offset(x, y),
                )
                x += spacing
            }
            y += spacing
        }
    }
}

@Composable
private fun ThemedPopupStatsCapsule(
    state: MoondropDeviceState,
    isMonolith: Boolean,
) {
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens
    val isHyperOs = style == AppThemeStyle.HYPEROS
    val isStudio = style == AppThemeStyle.STUDIO
    val capsuleBorder = when {
        isMonolith -> BorderStroke(1.dp, tokens.border)
        isStudio -> BorderStroke(0.75.dp, tokens.border)
        else -> null
    }
    val capsuleShape = when {
        isHyperOs -> miuixShape(16.dp)
        isMonolith -> RoundedCornerShape(10.dp)
        isStudio -> RoundedCornerShape(14.dp)
        else -> RoundedCornerShape(18.dp)
    }

    if (state.isUsbDevice || state.isSpeaker) {
        val (leftLabel, leftVal, rightLabel, rightVal) = resolveNonBatteryStats(state)
        Surface(
            shape = capsuleShape,
            color = tokens.track,
            border = capsuleBorder,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = if (isMonolith || isStudio) leftLabel.uppercase() else leftLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = if (isMonolith || isStudio) JetBrainsMonoFamily else MaterialTheme.typography.labelSmall.fontFamily,
                            letterSpacing = if (isMonolith || isStudio) 0.6.sp else 0.3.sp,
                        ),
                        color = tokens.fgMuted,
                        maxLines = 1,
                    )
                    Text(
                        text = if (isMonolith) leftVal.uppercase() else leftVal,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = if (isMonolith || isStudio) JetBrainsMonoFamily else MaterialTheme.typography.titleMedium.fontFamily,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = tokens.fgPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(28.dp)
                        .background(tokens.divider),
                )
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = if (isMonolith || isStudio) rightLabel.uppercase() else rightLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = if (isMonolith || isStudio) JetBrainsMonoFamily else MaterialTheme.typography.labelSmall.fontFamily,
                            letterSpacing = if (isMonolith || isStudio) 0.6.sp else 0.3.sp,
                        ),
                        color = tokens.fgMuted,
                        maxLines = 1,
                    )
                    Text(
                        text = if (isMonolith) rightVal.uppercase() else rightVal,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = if (isMonolith || isStudio) JetBrainsMonoFamily else MaterialTheme.typography.titleMedium.fontFamily,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = tokens.fgPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    } else {
        val batteryItems = if (state.isSingleBattery) {
            listOf(
                Triple("B", stringResource(R.string.device_battery), state.overallBattery ?: state.leftBattery ?: state.rightBattery),
            )
        } else {
            val leftLabel = stringResource(R.string.device_left)
            val rightLabel = stringResource(R.string.device_right)
            val caseLabel = stringResource(R.string.device_case)
            buildList {
                add(Triple("L", leftLabel, state.displayLeftBattery))
                add(Triple("R", rightLabel, state.displayRightBattery))
                if (state.supportsCaseBattery || state.caseBattery != null) {
                    add(Triple("C", caseLabel, state.caseBattery))
                }
            }
        }

        Surface(
            shape = capsuleShape,
            color = tokens.track,
            border = capsuleBorder,
            modifier = Modifier.fillMaxWidth(),
        ) {
            ThemedHeroBatteryStrip(
                items = batteryItems,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
            )
        }
    }
}

@Composable
private fun ExpressivePopupStats(
    state: MoondropDeviceState,
    isWideLayout: Boolean,
) {
    if (state.isUsbDevice || state.isSpeaker) {
        val (leftLabel, leftVal, rightLabel, rightVal) = resolveNonBatteryStats(state)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.weight(1f),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(leftLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = leftVal,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.weight(1f),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(rightLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = rightVal,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    } else if (state.isSingleBattery) {
        BatteryStatCard(
            badgeLetter = "B",
            label = stringResource(R.string.device_battery),
            percent = state.overallBattery ?: state.leftBattery ?: state.rightBattery,
            useTertiaryAccent = false,
            compact = false,
            modifier = Modifier.fillMaxWidth(),
        )
    } else {
        val posture = LocalWindowPosture.current
        val hasCase = state.supportsCaseBattery || state.caseBattery != null
        val useCompact = hasCase || posture.isCompactWidth
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(if (useCompact) 8.dp else 10.dp),
        ) {
            BatteryStatCard(
                badgeLetter = "L",
                label = stringResource(R.string.device_left),
                percent = state.displayLeftBattery,
                useTertiaryAccent = false,
                compact = useCompact,
                modifier = Modifier.weight(1f),
            )
            BatteryStatCard(
                badgeLetter = "R",
                label = stringResource(R.string.device_right),
                percent = state.displayRightBattery,
                useTertiaryAccent = true,
                compact = useCompact,
                modifier = Modifier.weight(1f),
            )
            if (hasCase) {
                BatteryStatCard(
                    badgeLetter = "C",
                    label = stringResource(R.string.device_case),
                    percent = state.caseBattery,
                    useTertiaryAccent = false,
                    compact = true,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

private data class PopupMetricPair(
    val leftLabel: String,
    val leftVal: String,
    val rightLabel: String,
    val rightVal: String,
)

@Composable
private fun resolveNonBatteryStats(state: MoondropDeviceState): PopupMetricPair {
    if (state.isUsbDevice) {
        val caps = state.usbCapabilities
        val leftLabel = when {
            caps.supportsVolume -> stringResource(R.string.device_stat_volume)
            caps.supportsAmpMode -> stringResource(R.string.device_stat_amp_mode)
            else -> stringResource(R.string.device_stat_dsp)
        }
        val leftVal = when {
            caps.supportsVolume -> state.usbVolume?.let { "$it%" } ?: "--"
            caps.supportsAmpMode -> when (state.dacWorkMode) {
                0 -> "Class-H"
                1 -> "Class-AB"
                else -> "--"
            }
            caps.supportsHardwareEq && caps.bandCount > 0 -> stringResource(R.string.status_band_short, caps.bandCount)
            else -> caps.sampleRateLabel
        }
        val rightLabel = when {
            caps.gainStyle != UsbGainStyle.NONE -> stringResource(R.string.device_stat_gain)
            (caps.supportsVolume || caps.supportsAmpMode) && caps.supportsHardwareEq && caps.bandCount > 0 ->
                stringResource(R.string.device_stat_dsp)
            state.usbLiveSampleRateHz != null -> stringResource(R.string.device_stat_sample_rate)
            caps.supportsHardwareEq -> stringResource(R.string.device_stat_dsp)
            else -> stringResource(R.string.device_stat_sample_rate)
        }
        val rightVal = when (caps.gainStyle) {
            UsbGainStyle.TWO_STEP_LOW_HIGH -> when (state.usbOutputMode) {
                0 -> stringResource(R.string.gain_low)
                1 -> stringResource(R.string.gain_high)
                else -> "--"
            }
            UsbGainStyle.THREE_STEP_PRESET -> when (state.usbPresetGain) {
                0 -> stringResource(R.string.gain_low)
                1 -> stringResource(R.string.gain_medium)
                2 -> stringResource(R.string.gain_high)
                else -> "--"
            }
            UsbGainStyle.NONE -> when {
                (caps.supportsVolume || caps.supportsAmpMode) && caps.supportsHardwareEq && caps.bandCount > 0 ->
                    stringResource(R.string.status_band_eq, caps.bandCount)
                state.usbLiveSampleRateHz != null -> {
                    val hz = state.usbLiveSampleRateHz
                    if (hz % 1000 == 0) "${hz / 1000} kHz" else "${"%.1f".format(hz / 1000f)} kHz"
                }
                caps.supportsHardwareEq && caps.sampleRateLabel.endsWith("kHz") ->
                    "${caps.sampleRateLabel} DSP"
                else -> caps.sampleRateLabel
            }
        }
        return PopupMetricPair(leftLabel, leftVal, rightLabel, rightVal)
    }
    return PopupMetricPair(
        leftLabel = stringResource(R.string.device_stat_speaker),
        leftVal = stringResource(R.string.device_stat_active_monitor),
        rightLabel = stringResource(R.string.device_stat_dsp),
        rightVal = stringResource(R.string.status_band_eq, state.maxBandCount),
    )
}
