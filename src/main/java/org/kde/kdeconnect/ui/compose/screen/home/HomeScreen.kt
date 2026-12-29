/*
 * SPDX-FileCopyrightText: 2026 Shyam James
 *
 * SPDX-License-Identifier: GPL-2.0-only OR GPL-3.0-only OR LicenseRef-KDE-Accepted-GPL
 */

package org.kde.kdeconnect.ui.compose.screen.home

import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.isSystemInDarkTheme
import org.kde.kdeconnect.Device
import org.kde.kdeconnect.DeviceType
import org.kde.kdeconnect.helpers.DeviceHelper
import org.kde.kdeconnect.plugins.mpris.MprisPlugin
import org.kde.kdeconnect.ui.ThemeUtil
import org.kde.kdeconnect_tp.R
import java.util.Calendar

data class HomeDevice(val id: String, val name: String, @get:DrawableRes val iconRes: Int, val isConnected: Boolean) {
    constructor(device: Device) : this(device.deviceId, device.name, device.deviceType.homeIcon(), device.isReachable)
}

class HomeAction(val label: String, @get:DrawableRes val iconRes: Int, val onClick: () -> Unit)

class HomeCommand(val name: String, val onClick: () -> Unit)

class HomeUiState(
    val device: HomeDevice,
    val batteryText: String?,
    val linkText: String?,
    /** The other paired devices. They are only shown when there are any. */
    val otherDevices: List<HomeDevice>,
    val mprisPlugin: MprisPlugin?,
    val actions: List<HomeAction>,
    val commands: List<HomeCommand>,
    val onAllCommands: () -> Unit,
    val menu: List<Pair<String, () -> Unit>>,
)

@DrawableRes
private fun DeviceType.homeIcon(): Int = when (this) {
    DeviceType.PHONE -> R.drawable.ic_home_phone
    DeviceType.TABLET -> R.drawable.ic_home_tablet
    DeviceType.LAPTOP -> R.drawable.ic_home_laptop
    DeviceType.TV -> R.drawable.ic_home_tv
    DeviceType.DESKTOP -> R.drawable.ic_home_desktop
}

/** A soft light in the background. The position and size are fractions of the screen, [falloff] is its opacity from the centre outwards. */
private class Glow(
    val color: Color,
    val x: Float,
    val y: Float,
    val radiusX: Float,
    val radiusY: Float,
    val falloff: List<Float> = listOf(1f, 0f),
)

private class HomeColors(
    val sky: List<Color>,
    val warmGlow: Glow,
    val coolGlow: Glow,
    val ink: Color,
    val muted: Color,
    val faint: Color,
    val edge: Color,
    val line: Color,
    val offline: Color,
    val connected: Color,
    val onSolid: Color,
    val card: GlassColors,
    val solid: GlassColors,
    val inner: GlassColors,
    val noAlbumArt: List<Color>,
)

/** Gold light on neutral white, the counterpart of the silver light on black of the dark theme. */
private val LightColors = HomeColors(
    sky = listOf(Color(0xFFE6E6E6), Color(0xFFF1F1F1), Color(0xFFE6E6E6)),
    // Wide and without a bright centre, so the gold is a tint of the whole screen instead of a spot
    warmGlow = Glow(Color(0xFFE9DAB2), x = 0.60f, y = 0.40f, radiusX = 1.20f, radiusY = 0.46f, falloff = listOf(1f, 0.92f, 0.66f, 0.34f, 0.10f, 0f)),
    coolGlow = Glow(Color(0xFFDADADA), x = 0.08f, y = 0.44f, radiusX = 0.73f, radiusY = 0.30f),
    ink = Color(0xFF0A0A0A), muted = Color(0xFF4D4D4D),
    faint = Color(0x61FFFFFF), edge = Color(0xF2FFFFFF),
    line = Color(0xFFA68A4C), offline = Color(0xFF7D7D7D), connected = Color(0xFF6B5626),
    onSolid = Color(0xFFE6D3A0),
    card = GlassColors(Color(0xA8FFFFFF), Color(0xF2FFFFFF)),
    solid = GlassColors(Color(0xFF0A0A0A)),
    inner = GlassColors(Color(0xB8FFFFFF)),
    noAlbumArt = listOf(Color(0xFF0A0A0A), Color(0xFF6B5626), Color(0xFFE3CF9C)),
)

/** Only neutral shades: black, charcoal and silver. */
private val DarkColors = HomeColors(
    sky = listOf(Color(0xFF000000), Color(0xFF080808), Color(0xFF121212)),
    warmGlow = Glow(Color(0xFF4A4A4A), x = 0.88f, y = 0.34f, radiusX = 0.74f, radiusY = 0.26f),
    coolGlow = Glow(Color(0xFF2E2E2E), x = 0.08f, y = 0.44f, radiusX = 0.73f, radiusY = 0.30f),
    ink = Color(0xFFF5F5F5), muted = Color(0xFFB5B5B5),
    faint = Color(0x0DFFFFFF), edge = Color(0x29FFFFFF),
    line = Color(0xFFE0E0E0), offline = Color(0xFF8A8A8A), connected = Color(0xFFE0E0E0),
    onSolid = Color(0xFF0A0A0A),
    card = GlassColors(Color(0x17FFFFFF), Color(0x29FFFFFF)),
    solid = GlassColors(Color(0xFFF5F5F5)),
    inner = GlassColors(Color(0x17FFFFFF)),
    noAlbumArt = listOf(Color(0xFF1A1A1A), Color(0xFF5C5C5C), Color(0xFFBDBDBD)),
)

private val LocalHomeColors = staticCompositionLocalOf { LightColors }

@OptIn(ExperimentalTextApi::class)
private val InstrumentSans = FontFamily(
    listOf(FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold).map { weight ->
        Font(R.font.instrument_sans, weight, variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)))
    }
)

private fun textStyle(size: TextUnit, weight: FontWeight = FontWeight.Normal, lineHeight: TextUnit = 1.3.em) =
    TextStyle(fontFamily = InstrumentSans, fontSize = size, fontWeight = weight, lineHeight = lineHeight)

@Composable
fun HomeScreen(
    state: HomeUiState,
    isRefreshing: Boolean,
    onOpenDrawer: (() -> Unit)?,
    onSetDarkTheme: (Boolean) -> Unit,
    onPairNew: () -> Unit,
    onSelectDevice: (String) -> Unit,
    onRetry: () -> Unit,
) {
    val colors = if (isSystemInDarkTheme()) DarkColors else LightColors
    CompositionLocalProvider(LocalHomeColors provides colors) {
        Box(
            contentAlignment = Alignment.TopCenter,
            modifier = Modifier
                .fillMaxSize()
                .drawBehind { drawSky(colors, isBlack = ThemeUtil.isBlack) }
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxSize()
                    .padding(horizontal = 20.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(top = 12.dp, bottom = 16.dp)
                ) {
                    Header(onOpenDrawer, onSetDarkTheme, onPairNew)
                    Greeting(state.device)
                    ThisDevice(isConnected = state.device.isConnected)
                    DeviceCard(state, isRefreshing, onRetry)
                    OtherDevices(state.otherDevices, onSelectDevice)
                }
                if (state.commands.isNotEmpty()) {
                    Commands(state.commands, state.onAllCommands)
                    Spacer(Modifier.height(12.dp))
                }
                if (state.actions.isNotEmpty()) {
                    Dock(state.actions)
                    Spacer(Modifier.height(12.dp))
                }
            }
        }
    }
}

private fun DrawScope.drawSky(colors: HomeColors, isBlack: Boolean) {
    if (isBlack) {
        drawRect(Color.Black)
        return
    }
    drawRect(Brush.verticalGradient(colors.sky))
    drawGlow(colors.coolGlow)
    drawGlow(colors.warmGlow)
}

private fun DrawScope.drawGlow(glow: Glow) {
    val center = Offset(size.width * glow.x, size.height * glow.y)
    val radiusX = size.width * glow.radiusX
    val radiusY = size.height * glow.radiusY
    scale(scaleX = 1f, scaleY = radiusY / radiusX, pivot = center) {
        drawCircle(Brush.radialGradient(glow.falloff.map { glow.color.copy(alpha = it) }, center, radiusX), radiusX, center)
    }
}

@Composable
private fun Header(onOpenDrawer: (() -> Unit)?, onSetDarkTheme: (Boolean) -> Unit, onPairNew: () -> Unit) {
    val isDark = isSystemInDarkTheme()
    Row(modifier = Modifier.fillMaxWidth()) {
        if (onOpenDrawer != null) {
            RoundButton(R.drawable.ic_home_menu, stringResource(R.string.home_menu), onOpenDrawer)
        }
        Spacer(Modifier.weight(1f))
        RoundButton(
            if (isDark) R.drawable.ic_home_sun else R.drawable.ic_home_moon,
            stringResource(if (isDark) R.string.home_use_light_theme else R.string.home_use_dark_theme)
        ) { onSetDarkTheme(!isDark) }
        Spacer(Modifier.width(10.dp))
        RoundButton(R.drawable.ic_home_add, stringResource(R.string.pair_new_device), onPairNew)
    }
}

@Composable
private fun RoundButton(@DrawableRes iconRes: Int, description: String, onClick: () -> Unit) {
    val colors = LocalHomeColors.current
    IconBox(iconRes, description, onClick, tint = colors.ink, surface = colors.card)
}

@Composable
private fun IconBox(
    @DrawableRes iconRes: Int,
    description: String,
    onClick: () -> Unit,
    tint: Color,
    surface: GlassColors? = null,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(48.dp)
            .then(
                if (surface != null) Modifier.glassButton(CircleShape, surface, onClick)
                else Modifier.clip(CircleShape).clickable(role = Role.Button, onClick = onClick)
            )
    ) {
        Icon(painterResource(iconRes), contentDescription = description, tint = tint, modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun Greeting(device: HomeDevice) {
    val colors = LocalHomeColors.current
    val greeting = when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
        in 4..11 -> R.string.home_good_morning
        in 12..16 -> R.string.home_good_afternoon
        else -> R.string.home_good_evening
    }
    Text(
        text = stringResource(greeting),
        style = textStyle(14.sp),
        color = colors.muted,
        modifier = Modifier.padding(top = 18.dp, bottom = 4.dp)
    )
    Text(
        text = stringResource(if (device.isConnected) R.string.home_connected_title else R.string.home_offline_title, device.name),
        style = textStyle(31.sp, FontWeight.Medium, lineHeight = 1.16.em).copy(letterSpacing = (-0.025).em),
        color = colors.ink,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.semantics { heading() }
    )
}

@Composable
private fun ThisDevice(isConnected: Boolean) {
    val colors = LocalHomeColors.current
    val type = DeviceHelper.deviceType
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 20.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .glass(CircleShape, colors.card)
                .heightIn(min = 38.dp)
                .padding(start = 12.dp, end = 16.dp)
        ) {
            Icon(painterResource(type.homeIcon()), contentDescription = null, tint = colors.ink, modifier = Modifier.size(18.dp))
            Text(
                text = stringResource(if (type == DeviceType.PHONE) R.string.home_this_phone else R.string.home_this_device),
                style = textStyle(14.sp, FontWeight.Medium),
                color = colors.ink
            )
        }
        Canvas(
            Modifier
                .size(width = 12.dp, height = 30.dp)
        ) {
            val end = Offset(center.x, size.height - 4.dp.toPx())
            val color = if (isConnected) colors.line else colors.offline
            drawLine(
                color, Offset(center.x, 0f), end, 1.6.dp.toPx(), StrokeCap.Round,
                pathEffect = if (isConnected) null else dotted()
            )
            drawCircle(color, 3.6.dp.toPx(), end)
        }
    }
}

private fun DrawScope.dotted() = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 5.dp.toPx()))

@Composable
private fun DeviceCard(state: HomeUiState, isRefreshing: Boolean, onRetry: () -> Unit) {
    val colors = LocalHomeColors.current
    val device = state.device
    val shape = RoundedCornerShape(32.dp)
    Column(
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .glass(shape, colors.card)
            .padding(start = 12.dp, end = 12.dp, top = 18.dp, bottom = 14.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(start = 6.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .glass(RoundedCornerShape(17.dp), if (device.isConnected) colors.solid else colors.inner)
            ) {
                Icon(
                    painterResource(device.iconRes),
                    contentDescription = null,
                    tint = if (device.isConnected) colors.onSolid else colors.muted,
                    modifier = Modifier.size(25.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    device.name, style = textStyle(20.sp, FontWeight.SemiBold), color = colors.ink,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                Text(
                    stringResource(if (device.isConnected) R.string.home_connected else R.string.home_offline),
                    style = textStyle(14.sp, FontWeight.Medium),
                    color = if (device.isConnected) colors.connected else colors.muted
                )
            }
            DeviceMenu(device.name, state.menu)
        }
        if (device.isConnected) {
            if (state.batteryText != null || state.linkText != null) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(horizontal = 6.dp)
                ) {
                    state.batteryText?.let { Chip(R.drawable.ic_home_battery, it) }
                    state.linkText?.let { Chip(R.drawable.ic_home_wifi, it) }
                }
            }
            state.mprisPlugin?.let { NowPlaying(it, device.name, state.actions.lastOrNull { a -> a.iconRes == R.drawable.ic_home_media }?.onClick) }
        } else {
            Text(
                stringResource(R.string.unreachable_description),
                style = textStyle(14.sp),
                color = colors.muted,
                modifier = Modifier.padding(horizontal = 6.dp)
            )
            Pill(
                stringResource(if (isRefreshing) R.string.home_trying else R.string.home_try_again),
                surface = colors.solid, tint = colors.onSolid,
                modifier = Modifier.fillMaxWidth(),
                onClick = { if (!isRefreshing) onRetry() }
            )
        }
    }
}

@Composable
private fun DeviceMenu(deviceName: String, items: List<Pair<String, () -> Unit>>) {
    val colors = LocalHomeColors.current
    var isOpen by remember { mutableStateOf(false) }
    Box {
        IconBox(
            R.drawable.ic_home_more, stringResource(R.string.home_device_options, deviceName),
            onClick = { isOpen = true }, tint = colors.ink
        )
        DropdownMenu(expanded = isOpen, onDismissRequest = { isOpen = false }) {
            items.forEach { (name, onClick) ->
                DropdownMenuItem(
                    text = { Text(name, style = textStyle(15.sp)) },
                    onClick = {
                        isOpen = false
                        onClick()
                    }
                )
            }
        }
    }
}

@Composable
private fun Chip(@DrawableRes iconRes: Int, text: String) {
    val colors = LocalHomeColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .glass(CircleShape, colors.inner)
            .heightIn(min = 30.dp)
            .padding(start = 9.dp, end = 12.dp)
    ) {
        Icon(painterResource(iconRes), contentDescription = null, tint = colors.ink, modifier = Modifier.size(18.dp))
        Text(text, style = textStyle(13.sp, FontWeight.Medium), color = colors.ink, maxLines = 1)
    }
}

private class NowPlayingState(
    val player: MprisPlugin.MprisPlayer,
    val title: String,
    val isPlaying: Boolean,
    val canGoNext: Boolean,
    val albumArt: Bitmap?,
)

@Composable
private fun rememberNowPlaying(plugin: MprisPlugin): NowPlayingState? {
    var nowPlaying by remember(plugin) { mutableStateOf<NowPlayingState?>(null) }
    DisposableEffect(plugin) {
        val handler = Handler(Looper.getMainLooper())
        // The plugin calls this from other threads
        val update: () -> Unit = {
            handler.post {
                // Keep showing the same player when it gets paused
                val player = plugin.playingPlayer
                    ?: nowPlaying?.player?.takeIf { plugin.hasPlayer(it) }
                    ?: plugin.playerList.firstNotNullOfOrNull { name -> plugin.getPlayerStatus(name)?.takeIf { it.title.isNotEmpty() } }
                nowPlaying = player?.takeIf { it.title.isNotEmpty() }?.let {
                    NowPlayingState(it, it.title, it.isPlaying, it.isGoNextAllowed, it.getAlbumArt())
                }
            }
        }
        plugin.setPlayerStatusUpdatedHandler(MPRIS_HANDLER_ID, update)
        plugin.setPlayerListUpdatedHandler(MPRIS_HANDLER_ID, update)
        onDispose {
            plugin.removePlayerStatusUpdatedHandler(MPRIS_HANDLER_ID)
            plugin.removePlayerListUpdatedHandler(MPRIS_HANDLER_ID)
            handler.removeCallbacksAndMessages(null)
        }
    }
    return nowPlaying
}

private const val MPRIS_HANDLER_ID = "HomeScreen"

@Composable
private fun NowPlaying(plugin: MprisPlugin, deviceName: String, onOpen: (() -> Unit)?) {
    val media = rememberNowPlaying(plugin) ?: return
    val colors = LocalHomeColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .glass(RoundedCornerShape(22.dp), colors.inner)
            .clickable(enabled = onOpen != null, role = Role.Button) { onOpen?.invoke() }
            .padding(10.dp)
    ) {
        val artModifier = Modifier
            .size(50.dp)
            .clip(RoundedCornerShape(14.dp))
        if (media.albumArt != null) {
            Image(remember(media.albumArt) { media.albumArt.asImageBitmap() }, null, artModifier, contentScale = ContentScale.Crop)
        } else {
            Box(artModifier.background(Brush.linearGradient(colors.noAlbumArt)))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                media.title, style = textStyle(15.sp, FontWeight.SemiBold), color = colors.ink,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            Text(
                stringResource(if (media.isPlaying) R.string.home_playing_on else R.string.home_paused_on, deviceName),
                style = textStyle(13.sp), color = colors.muted, maxLines = 1, overflow = TextOverflow.Ellipsis
            )
        }
        IconBox(
            if (media.isPlaying) R.drawable.ic_home_pause else R.drawable.ic_home_play,
            stringResource(if (media.isPlaying) R.string.mpris_pause else R.string.mpris_play),
            onClick = { media.player.sendPlayPause() }, tint = colors.onSolid, surface = colors.solid
        )
        if (media.canGoNext) {
            IconBox(
                R.drawable.ic_home_next, stringResource(R.string.mpris_next),
                onClick = { media.player.sendNext() }, tint = colors.ink
            )
        }
    }
}

@Composable
private fun OtherDevices(devices: List<HomeDevice>, onSelect: (String) -> Unit) {
    if (devices.isEmpty()) return
    val colors = LocalHomeColors.current
    val gap = 14.dp
    Canvas(
        Modifier
            .fillMaxWidth()
            .height(40.dp)
    ) {
        val start = Offset(center.x, 4.dp.toPx())
        val columnCenter = (size.width - gap.toPx()) / 4
        val ends = if (devices.size == 1) listOf(center.x) else listOf(columnCenter, size.width - columnCenter)
        ends.forEachIndexed { i, x ->
            val path = Path().apply {
                moveTo(start.x, start.y)
                cubicTo(start.x, size.height * 0.65f, x, size.height * 0.3f, x, size.height)
            }
            val isConnected = devices[i].isConnected
            drawPath(
                path, if (isConnected) colors.line else colors.offline,
                style = Stroke(1.6.dp.toPx(), cap = StrokeCap.Round, pathEffect = if (isConnected) null else dotted())
            )
        }
        drawCircle(colors.line, 3.6.dp.toPx(), start)
    }
    Column(verticalArrangement = Arrangement.spacedBy(gap)) {
        devices.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                row.forEach { OtherDevice(it, Modifier.weight(1f)) { onSelect(it.id) } }
                if (row.size == 1 && devices.size > 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun OtherDevice(device: HomeDevice, modifier: Modifier, onClick: () -> Unit) {
    val colors = LocalHomeColors.current
    val tint = if (device.isConnected) colors.ink else colors.muted
    val shape = RoundedCornerShape(26.dp)
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .then(
                // Offline devices fade into the background
                if (device.isConnected) Modifier.glassButton(shape, colors.card, onClick)
                else Modifier
                    .clip(shape)
                    .background(colors.faint)
                    .border(1.dp, colors.edge.copy(alpha = colors.edge.alpha * 0.6f), shape)
                    .clickable(role = Role.Button, onClick = onClick)
            )
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Icon(painterResource(device.iconRes), contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        Column {
            Text(
                device.name, style = textStyle(14.sp, FontWeight.SemiBold), color = tint,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            Text(
                stringResource(if (device.isConnected) R.string.home_connected else R.string.home_offline),
                style = textStyle(13.sp), color = if (device.isConnected) colors.connected else colors.muted
            )
        }
    }
}

@Composable
private fun Commands(commands: List<HomeCommand>, onAllCommands: () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        commands.forEach { Pill(it.name, modifier = Modifier.weight(1f), onClick = it.onClick) }
        Pill(stringResource(R.string.home_all_commands), modifier = Modifier.weight(1f), onClick = onAllCommands)
    }
}

@Composable
private fun Pill(
    text: String,
    modifier: Modifier = Modifier,
    surface: GlassColors = LocalHomeColors.current.card,
    tint: Color = LocalHomeColors.current.ink,
    onClick: () -> Unit,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .glassButton(CircleShape, surface, onClick)
            .heightIn(min = 48.dp)
            .padding(horizontal = 10.dp)
    ) {
        Text(text, style = textStyle(14.sp, FontWeight.Medium), color = tint, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun Dock(actions: List<HomeAction>) {
    val colors = LocalHomeColors.current
    val shape = RoundedCornerShape(32.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .glass(shape, colors.card)
            .padding(6.dp)
    ) {
        actions.forEach { action ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(24.dp))
                    .clickable(role = Role.Button, onClick = action.onClick)
                    .heightIn(min = 68.dp)
                    .padding(horizontal = 2.dp)
            ) {
                Icon(painterResource(action.iconRes), contentDescription = null, tint = colors.ink, modifier = Modifier.size(22.dp))
                Text(
                    action.label, style = textStyle(12.sp, FontWeight.Medium), color = colors.ink,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
