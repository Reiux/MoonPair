package com.reiux.moonpair.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reiux.moonpair.R
import com.reiux.moonpair.bluetooth.KnownMoondropDevice
import com.reiux.moonpair.network.DeviceArtworkCache
import com.reiux.moonpair.prefs.AppPreferences
import com.reiux.moonpair.prefs.AppThemeStyle
import com.reiux.moonpair.ui.theme.DotoDisplayFamily
import com.reiux.moonpair.ui.theme.JetBrainsMonoFamily
import com.reiux.moonpair.ui.theme.LocalWindowPosture
import com.reiux.moonpair.ui.theme.adaptiveModalSheetModifier
import com.reiux.moonpair.ui.theme.adaptiveSheetContentMaxHeight
import com.reiux.moonpair.ui.theme.adaptiveSheetWindowInsets
import com.reiux.moonpair.ui.theme.MoondropDesign
import com.reiux.moonpair.ui.theme.PlusJakartaSansFamily
import top.yukonga.miuix.kmp.basic.Card as MiuixCard
import top.yukonga.miuix.kmp.basic.CardDefaults as MiuixCardDefaults
import top.yukonga.miuix.kmp.basic.IconButton as MiuixIconButton
import top.yukonga.miuix.kmp.basic.SmallTitle as MiuixSmallTitle
import top.yukonga.miuix.kmp.basic.TextField as MiuixTextField
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.extra.SuperArrow
import top.yukonga.miuix.kmp.extra.WindowBottomSheet
import top.yukonga.miuix.kmp.theme.miuixShape

internal fun formatCompactDeviceName(rawName: String): String =
    rawName
        .replace("MOONDROP ", "", ignoreCase = true)
        .trim()
        .let { trimmed ->
            if (trimmed.equals("x YASUNO KIYONO", ignoreCase = true)) {
                "Yasuno Kiyono"
            } else {
                trimmed
            }
        }
        .ifEmpty { rawName }

/**
 * Compact top-bar Devices icon with a live corner count badge so users immediately see when
 * multiple Moondrop devices are detected without adding vertical chrome above the hero.
 */
@Composable
fun BadgedDevicesIcon(
    deviceCount: Int,
    tint: Color,
    iconSize: androidx.compose.ui.unit.Dp = 20.dp,
    modifier: Modifier = Modifier,
) {
    val tokens = MoondropDesign.tokens
    val badgeText = if (deviceCount > 99) "99+" else deviceCount.toString()
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Rounded.Devices,
            contentDescription = stringResource(R.string.device_picker_title),
            tint = tint,
            modifier = Modifier.size(iconSize),
        )
        if (deviceCount > 1) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 6.dp, y = (-5).dp)
                    .widthIn(min = 15.dp)
                    .height(15.dp)
                    .clip(CircleShape)
                    .background(tokens.accent)
                    .padding(horizontal = 3.5.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 9.sp,
                        lineHeight = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = if (MoondropDesign.style == AppThemeStyle.MONOLITH || MoondropDesign.style == AppThemeStyle.STUDIO) {
                            JetBrainsMonoFamily
                        } else {
                            MaterialTheme.typography.labelSmall.fontFamily
                        },
                    ),
                    color = tokens.accentOn,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun DeviceMiniThumbnail(
    deviceName: String,
    isUsb: Boolean,
    earbudColorCode: Int? = null,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens
    val artVersion by DeviceArtworkCache.version.collectAsState()
    val appSettings by AppPreferences.settings.collectAsState()

    val useSt2Black = appSettings.spaceTravel2Black && DeviceArtworkCache.isStandardSpaceTravel2(deviceName)
    val useSt1White = appSettings.spaceTravel1White && DeviceArtworkCache.isStandardSpaceTravel1(deviceName)
    val useMocaGrey = appSettings.mocaGrey && DeviceArtworkCache.isStandardMoca(deviceName)
    val useEdgeGrey = appSettings.edgeGrey && DeviceArtworkCache.isStandardEdge(deviceName)
    val useSingerWhite = appSettings.singerWhite && DeviceArtworkCache.isStandardSinger(deviceName)
    val edge2Mode = if (DeviceArtworkCache.isEdge2(deviceName)) appSettings.edge2Colorway else 0
    val pillMode = if (DeviceArtworkCache.isStandardPill(deviceName)) appSettings.pillColorway else 0
    val useNekoBlack = appSettings.nekocakeBlack && DeviceArtworkCache.isStandardNekocake(deviceName)

    val bmp = remember(deviceName, artVersion, useSt2Black, useSt1White, useMocaGrey, useEdgeGrey, useSingerWhite, edge2Mode, pillMode, useNekoBlack) {
        val raw = DeviceArtworkCache.getCachedBitmap(context, deviceName)
        when {
            raw != null && useSt2Black -> DeviceArtworkCache.getSpaceTravel2BlackBitmap(raw, isSingleEarbud = false)
            raw != null && useSt1White -> DeviceArtworkCache.getSpaceTravel1WhiteBitmap(raw)
            raw != null && useMocaGrey -> DeviceArtworkCache.getMocaGreyBitmap(raw)
            raw != null && useEdgeGrey -> DeviceArtworkCache.getEdgeGreyBitmap(raw)
            raw != null && useSingerWhite -> DeviceArtworkCache.getSingerWhiteBitmap(raw)
            raw != null && edge2Mode != 0 -> DeviceArtworkCache.getEdge2ColorwayBitmap(raw, edge2Mode)
            raw != null && pillMode != 0 -> DeviceArtworkCache.getPillColorwayBitmap(raw, pillMode)
            raw != null && useNekoBlack -> DeviceArtworkCache.getNekocakeBlackBitmap(raw)
            else -> raw
        }
    }
    val filter = remember(deviceName, earbudColorCode, appSettings.dotsColorway) {
        earbudColorFilterFor(deviceName, earbudColorCode, appSettings.dotsColorway)
    }

    val boxShape = when (style) {
        AppThemeStyle.HYPEROS -> miuixShape(11.dp)
        AppThemeStyle.MONOLITH -> RoundedCornerShape(8.dp)
        AppThemeStyle.STUDIO -> RoundedCornerShape(10.dp)
        AppThemeStyle.EXPRESSIVE -> CircleShape
    }

    Box(
        modifier = modifier
            .size(38.dp)
            .clip(boxShape)
            .background(tokens.track)
            .then(
                if (style == AppThemeStyle.MONOLITH || style == AppThemeStyle.STUDIO) {
                    Modifier.border(if (style == AppThemeStyle.MONOLITH) 1.dp else 0.5.dp, tokens.border, boxShape)
                } else {
                    Modifier
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                colorFilter = filter,
                modifier = Modifier
                    .size(32.dp)
                    .padding(2.dp),
            )
        } else {
            Icon(
                imageVector = if (isUsb) Icons.Rounded.Usb else Icons.Rounded.Headphones,
                contentDescription = null,
                tint = tokens.accent,
                modifier = Modifier.size(19.dp),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun DevicePickerBottomSheet(
    show: Boolean,
    devices: List<KnownMoondropDevice>,
    activeMacAddress: String,
    activeEarbudColorCode: Int?,
    onSelectDevice: (KnownMoondropDevice) -> Unit,
    onDismiss: () -> Unit,
) {
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens
    val posture = LocalWindowPosture.current
    val isCompactHeight = posture.isCompactHeight
    val listMaxHeight = (posture.screenHeightDp * if (isCompactHeight) 0.48f else 0.62f)
        .dp
        .coerceIn(140.dp, 560.dp)
    val isHyperOs = style == AppThemeStyle.HYPEROS
    val isMonolith = style == AppThemeStyle.MONOLITH
    val isStudio = style == AppThemeStyle.STUDIO
    val isExpressive = style == AppThemeStyle.EXPRESSIVE

    if (!isHyperOs && !show) return

    var query by rememberSaveable(show) { mutableStateOf("") }
    val showSearch = devices.size >= 8

    val filtered = remember(devices, query) {
        val q = query.trim()
        if (q.isEmpty()) devices
        else devices.filter { it.name.contains(q, ignoreCase = true) }
    }

    val connectedDevices = remember(filtered, activeMacAddress) {
        filtered.filter { it.isOsConnected || it.macAddress == activeMacAddress }
            .sortedByDescending { it.macAddress == activeMacAddress }
    }
    val otherBtDevices = remember(filtered, connectedDevices) {
        val connMacs = connectedDevices.mapTo(HashSet()) { it.macAddress }
        filtered.filter { !it.isUsb && it.macAddress !in connMacs }
    }
    val otherUsbDevices = remember(filtered, connectedDevices) {
        val connMacs = connectedDevices.mapTo(HashSet()) { it.macAddress }
        filtered.filter { it.isUsb && it.macAddress !in connMacs }
    }

    val sheetContent: @Composable () -> Unit = {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 8.dp else 12.dp),
        ) {
            if (!isHyperOs) {
                Column(verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 2.dp else 4.dp)) {
                    val baseTitleStyle = if (isCompactHeight) {
                        MaterialTheme.typography.titleMedium
                    } else if (isExpressive) {
                        MaterialTheme.typography.headlineSmallEmphasized
                    } else {
                        MaterialTheme.typography.headlineSmall
                    }
                    Text(
                        text = if (isMonolith) {
                            stringResource(R.string.device_picker_title).uppercase()
                        } else {
                            stringResource(R.string.device_picker_title)
                        },
                        style = if (isExpressive && !isCompactHeight) {
                            baseTitleStyle
                        } else {
                            baseTitleStyle.copy(
                                fontFamily = if (isMonolith) DotoDisplayFamily else baseTitleStyle.fontFamily,
                                fontWeight = if (isMonolith || isCompactHeight) FontWeight.Bold else baseTitleStyle.fontWeight,
                                fontSize = if (isMonolith) (if (isCompactHeight) 17.sp else 20.sp) else baseTitleStyle.fontSize,
                                letterSpacing = if (isMonolith) 0.8.sp else 0.sp,
                            )
                        },
                        color = if (isExpressive) MaterialTheme.colorScheme.onSurface else tokens.fgPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (isMonolith) {
                        if (!isCompactHeight) Spacer(Modifier.height(2.dp))
                        ThemedDivider()
                    }
                }
            }

            if (showSearch) {
                if (isHyperOs) {
                    MiuixTextField(
                        value = query,
                        onValueChange = { query = it },
                        label = stringResource(R.string.device_picker_search_hint),
                        textStyle = MiuixTheme.textStyles.main.copy(color = tokens.fgPrimary),
                        singleLine = true,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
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
                } else if (isExpressive) {
                    ExpressiveSearchBar(
                        query = query,
                        onQueryChange = { query = it },
                        placeholder = stringResource(R.string.device_picker_search_hint),
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    val fieldShape = RoundedCornerShape(if (isMonolith) 10.dp else 12.dp)
                    Surface(
                        shape = fieldShape,
                        color = tokens.card,
                        border = BorderStroke(if (isMonolith) 1.dp else 0.75.dp, tokens.border),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = if (isCompactHeight) 7.dp else 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = tokens.fgSecondary,
                                modifier = Modifier.size(18.dp),
                            )
                            Box(
                                modifier = Modifier.weight(1f),
                                contentAlignment = Alignment.CenterStart,
                            ) {
                                if (query.isEmpty()) {
                                    Text(
                                        text = if (isMonolith) {
                                            stringResource(R.string.device_picker_search_hint).uppercase()
                                        } else {
                                            stringResource(R.string.device_picker_search_hint)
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
                                Surface(
                                    onClick = { query = "" },
                                    shape = RoundedCornerShape(if (isMonolith) 8.dp else 8.dp),
                                    color = if (isMonolith) Color.Transparent else tokens.glass,
                                    border = BorderStroke(if (isMonolith) 1.dp else 0.5.dp, tokens.border),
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

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (posture.isTabletopPosture) {
                            Modifier.weight(1f, fill = false)
                        } else {
                            Modifier.heightIn(max = listMaxHeight)
                        },
                    ),
                verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 8.dp else 10.dp),
                contentPadding = PaddingValues(bottom = 12.dp),
            ) {
                val sections = buildList {
                    if (connectedDevices.isNotEmpty()) {
                        add(R.string.device_picker_section_connected to connectedDevices)
                    }
                    if (otherBtDevices.isNotEmpty()) {
                        add(R.string.device_picker_section_bluetooth to otherBtDevices)
                    }
                    if (otherUsbDevices.isNotEmpty()) {
                        add(R.string.device_picker_section_usb to otherUsbDevices)
                    }
                }

                sections.forEach { (headerRes, list) ->
                    item(key = "hdr_$headerRes") {
                        val headerText = stringResource(headerRes)
                        when (style) {
                            AppThemeStyle.HYPEROS -> MiuixSmallTitle(
                                text = headerText,
                                insideMargin = PaddingValues(start = 6.dp, top = 2.dp, bottom = 0.dp),
                            )
                            AppThemeStyle.MONOLITH, AppThemeStyle.STUDIO -> Text(
                                text = headerText.uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 1.sp,
                                ),
                                color = tokens.fgMuted,
                                modifier = Modifier.padding(start = 4.dp, top = 2.dp),
                            )
                            AppThemeStyle.EXPRESSIVE -> Text(
                                text = headerText,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(start = 4.dp, top = 2.dp),
                            )
                        }
                    }

                    if (isHyperOs) {
                        item(key = "card_$headerRes") {
                            MiuixCard(
                                modifier = Modifier.fillMaxWidth(),
                                cornerRadius = tokens.cardRadius,
                                insideMargin = PaddingValues(0.dp),
                                colors = MiuixCardDefaults.defaultColors(color = tokens.card),
                            ) {
                                list.forEachIndexed { idx, dev ->
                                    val isSelected = dev.macAddress == activeMacAddress
                                    DevicePickerRow(
                                        dev = dev,
                                        isSelected = isSelected,
                                        earbudColorCode = if (isSelected) activeEarbudColorCode else null,
                                        onClick = {
                                            onSelectDevice(dev)
                                            onDismiss()
                                        },
                                    )
                                    if (idx < list.lastIndex) {
                                        ThemedDivider(modifier = Modifier.padding(horizontal = 14.dp))
                                    }
                                }
                            }
                        }
                    } else if (isExpressive) {
                        item(key = "expr_card_$headerRes") {
                            val topShape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomStart = 8.dp, bottomEnd = 8.dp)
                            val midShape = RoundedCornerShape(8.dp)
                            val botShape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = 24.dp, bottomEnd = 24.dp)
                            val singleShape = RoundedCornerShape(24.dp)
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                list.forEachIndexed { idx, dev ->
                                    val isSelected = dev.macAddress == activeMacAddress
                                    val rowShape = when {
                                        list.size == 1 -> singleShape
                                        idx == 0 -> topShape
                                        idx == list.lastIndex -> botShape
                                        else -> midShape
                                    }
                                    Surface(
                                        onClick = {
                                            onSelectDevice(dev)
                                            onDismiss()
                                        },
                                        shape = rowShape,
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.secondaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainer
                                        },
                                        border = null,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        DevicePickerRow(
                                            dev = dev,
                                            isSelected = isSelected,
                                            earbudColorCode = if (isSelected) activeEarbudColorCode else null,
                                            onClick = null,
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        itemsIndexed(list, key = { _, d -> d.macAddress }) { _, dev ->
                            val isSelected = dev.macAddress == activeMacAddress
                            val rowShape = when (style) {
                                AppThemeStyle.MONOLITH -> RoundedCornerShape(12.dp)
                                AppThemeStyle.STUDIO -> RoundedCornerShape(16.dp)
                                else -> RoundedCornerShape(18.dp)
                            }
                            Surface(
                                onClick = {
                                    onSelectDevice(dev)
                                    onDismiss()
                                },
                                shape = rowShape,
                                color = if (isSelected && isStudio) tokens.glass else tokens.card,
                                border = when {
                                    isMonolith -> BorderStroke(if (isSelected) 1.5.dp else 1.dp, if (isSelected) tokens.accent else tokens.border)
                                    isStudio -> BorderStroke(if (isSelected) 0.75.dp else 0.5.dp, if (isSelected) tokens.accent else tokens.border)
                                    else -> null
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                DevicePickerRow(
                                    dev = dev,
                                    isSelected = isSelected,
                                    earbudColorCode = if (isSelected) activeEarbudColorCode else null,
                                    onClick = null,
                                )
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
            title = stringResource(R.string.device_picker_title),
            sheetMaxWidth = posture.adaptiveSheetMaxWidth(620.dp),
            onDismissRequest = onDismiss,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = posture.adaptiveSheetMaxWidth(620.dp))
                    .then(
                        if (posture.isTabletopPosture) {
                            Modifier.heightIn(
                                max = adaptiveSheetContentMaxHeight(
                                    isHyperOs = isHyperOs,
                                    isExpressive = isExpressive,
                                    hasDragHandle = true,
                                ),
                            )
                        } else {
                            Modifier
                        },
                    )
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
            sheetMaxWidth = posture.adaptiveSheetMaxWidth(620.dp),
            contentWindowInsets = { adaptiveSheetWindowInsets(620) },
            dragHandle = {
                if (isExpressive) {
                    BottomSheetDefaults.DragHandle()
                } else {
                    Box(
                        modifier = Modifier
                            .padding(top = 12.dp, bottom = 6.dp)
                            .width(if (isMonolith) 32.dp else 36.dp)
                            .height(if (isStudio) 1.dp else 2.dp)
                            .background(tokens.border),
                    )
                }
            },
            shape = when (style) {
                AppThemeStyle.MONOLITH -> RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
                AppThemeStyle.STUDIO -> RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
                else -> MaterialTheme.shapes.extraLarge
            },
            containerColor = if (isExpressive) MaterialTheme.colorScheme.surfaceContainerLow else tokens.canvas,
            contentColor = if (isExpressive) MaterialTheme.colorScheme.onSurface else tokens.fgPrimary,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (posture.isTabletopPosture) {
                            Modifier.heightIn(
                                max = adaptiveSheetContentMaxHeight(
                                    isHyperOs = isHyperOs,
                                    isExpressive = isExpressive,
                                    hasDragHandle = true,
                                ),
                            )
                        } else {
                            Modifier
                        },
                    )
                    .imePadding()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
            ) {
                sheetContent()
            }
        }
    }
}

@Composable
private fun DevicePickerRow(
    dev: KnownMoondropDevice,
    isSelected: Boolean,
    earbudColorCode: Int?,
    onClick: (() -> Unit)?,
) {
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens
    val isHyperOs = style == AppThemeStyle.HYPEROS
    val isMonolith = style == AppThemeStyle.MONOLITH
    val isStudio = style == AppThemeStyle.STUDIO
    val isExpressive = style == AppThemeStyle.EXPRESSIVE
    val shortName = formatCompactDeviceName(dev.name)

    val rowModifier = Modifier
        .fillMaxWidth()
        .then(if (isHyperOs && isSelected) Modifier.background(tokens.accentFill) else Modifier)
        .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
        .padding(horizontal = 14.dp, vertical = 11.dp)

    Row(
        modifier = rowModifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        DeviceMiniThumbnail(
            deviceName = dev.name,
            isUsb = dev.isUsb,
            earbudColorCode = earbudColorCode,
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = if (isMonolith) shortName.uppercase() else shortName,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        fontFamily = if (isMonolith) JetBrainsMonoFamily else MaterialTheme.typography.titleSmall.fontFamily,
                        fontSize = if (isMonolith) 12.5.sp else MaterialTheme.typography.titleSmall.fontSize,
                    ),
                    color = if (isExpressive) {
                        if (isSelected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface
                    } else {
                        if (isSelected) tokens.accent else tokens.fgPrimary
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (dev.isSimulated) {
                    Surface(
                        shape = when (style) {
                            AppThemeStyle.HYPEROS -> miuixShape(6.dp)
                            AppThemeStyle.MONOLITH, AppThemeStyle.STUDIO -> RoundedCornerShape(6.dp)
                            AppThemeStyle.EXPRESSIVE -> CircleShape
                        },
                        color = when {
                            isExpressive -> MaterialTheme.colorScheme.tertiaryContainer
                            isMonolith -> Color.Transparent
                            else -> tokens.track
                        },
                        border = when {
                            isMonolith -> BorderStroke(1.dp, tokens.border)
                            isStudio -> BorderStroke(0.5.dp, tokens.border)
                            else -> null
                        },
                    ) {
                        Text(
                            text = if (isMonolith || isStudio) stringResource(R.string.status_demo).uppercase() else stringResource(R.string.status_demo),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = if (isMonolith || isStudio) JetBrainsMonoFamily else MaterialTheme.typography.labelSmall.fontFamily,
                            ),
                            color = if (isExpressive) MaterialTheme.colorScheme.onTertiaryContainer else tokens.fgSecondary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                        )
                    }
                } else if (dev.isUsb) {
                    Surface(
                        shape = when (style) {
                            AppThemeStyle.HYPEROS -> miuixShape(6.dp)
                            AppThemeStyle.MONOLITH, AppThemeStyle.STUDIO -> RoundedCornerShape(6.dp)
                            AppThemeStyle.EXPRESSIVE -> CircleShape
                        },
                        color = when {
                            isExpressive -> MaterialTheme.colorScheme.secondaryContainer
                            isMonolith -> Color.Transparent
                            else -> tokens.track
                        },
                        border = when {
                            isMonolith -> BorderStroke(1.dp, tokens.border)
                            isStudio -> BorderStroke(0.5.dp, tokens.border)
                            else -> null
                        },
                    ) {
                        Text(
                            text = stringResource(R.string.status_usb_c),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = if (isMonolith || isStudio) JetBrainsMonoFamily else MaterialTheme.typography.labelSmall.fontFamily,
                            ),
                            color = if (isExpressive) MaterialTheme.colorScheme.onSecondaryContainer else tokens.fgSecondary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                        )
                    }
                }
            }
            if (dev.isOsConnected) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(tokens.batteryGood),
                    )
                    Text(
                        text = if (isMonolith) stringResource(R.string.status_connected).uppercase() else stringResource(R.string.status_connected),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = if (isMonolith || isStudio) JetBrainsMonoFamily else MaterialTheme.typography.labelSmall.fontFamily,
                        ),
                        color = tokens.batteryGood,
                    )
                }
            }
        }
        if (isSelected) {
            if (isMonolith) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(tokens.accent),
                )
            } else if (isStudio) {
                Box(
                    modifier = Modifier
                        .width(16.dp)
                        .height(3.dp)
                        .clip(RoundedCornerShape(1.5.dp))
                        .background(tokens.accent),
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = stringResource(R.string.action_selected),
                    tint = if (isExpressive) MaterialTheme.colorScheme.onSecondaryContainer else tokens.accent,
                    modifier = Modifier.size(19.dp),
                )
            }
        }
    }
}
