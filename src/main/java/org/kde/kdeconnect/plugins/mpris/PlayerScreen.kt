/*
 * SPDX-FileCopyrightText: 2023 Albert Vaca Cintora <albertvaka@gmail.com>
 * SPDX-FileCopyrightText: 2026 Shyam James
 *
 * SPDX-License-Identifier: GPL-2.0-only OR GPL-3.0-only OR LicenseRef-KDE-Accepted-GPL
 */

package org.kde.kdeconnect.plugins.mpris

import kotlin.math.sin
import kotlin.math.PI
import org.kde.kdeconnect.ui.compose.rememberMenuSource
import org.kde.kdeconnect.ui.compose.menuSource
import org.kde.kdeconnect.ui.compose.glassButton
import org.kde.kdeconnect.ui.compose.MenuSource
import androidx.compose.ui.util.lerp
import androidx.compose.runtime.withFrameMillis
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.togetherWith
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.scaleOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.AnimatedContent
import android.graphics.Bitmap
import androidx.annotation.DrawableRes
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import org.kde.kdeconnect.ui.compose.BlurOverlay
import org.kde.kdeconnect.ui.compose.GlassColors
import org.kde.kdeconnect.ui.compose.LocalTetherColors
import org.kde.kdeconnect.ui.compose.MenuPanel
import org.kde.kdeconnect.ui.compose.glass
import org.kde.kdeconnect_tp.R
import kotlin.random.Random

/** A copy of the state of [player] at some point, since the player itself isn't observable. */
class PlayerUiState(val player: MprisPlugin.MprisPlayer, val playerNames: List<String>) {
    val name = player.playerName
    val title = player.title
    val artist = player.artist
    val albumArt: Bitmap? = player.getAlbumArt()
    val isPlaying = player.isPlaying
    val canPlayPause = if (player.isPlaying) player.isPauseAllowed else player.isPlayAllowed
    val canStop = player.isStopAllowed
    val canGoPrevious = player.isGoPreviousAllowed
    val canGoNext = player.isGoNextAllowed
    val canSeek = player.isSeekAllowed && player.length > 0
    val length = player.length
    val volume = if (player.isSetVolumeAllowed) player.volume else null
    val loopStatus = if (player.isLoopStatusAllowed) player.loopStatus else null
    val shuffle = if (player.isShuffleAllowed) player.shuffle else null
}

@Composable
fun PlayerScreen(
    state: PlayerUiState?,
    deviceName: String,
    seekInterval: Int,
    menu: List<Pair<String, () -> Unit>>,
    onSelectPlayer: (String) -> Unit,
    onBack: () -> Unit,
) {
    var openMenu by remember { mutableStateOf<List<Pair<String, () -> Unit>>>(emptyList()) }
    var isMenuOpen by remember { mutableStateOf(false) }
    val moreSource = rememberMenuSource()
    val playerSource = rememberMenuSource()
    var source by remember { mutableStateOf(moreSource) }
    fun open(items: List<Pair<String, () -> Unit>>, from: MenuSource) {
        openMenu = items
        source = from
        isMenuOpen = true
    }
    BlurOverlay(
        isOpen = isMenuOpen,
        onDismiss = { isMenuOpen = false },
        overlay = { MenuPanel(isMenuOpen, source, openMenu, onDismiss = { isMenuOpen = false }) }
    ) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val choosePlayer = { open(state?.playerNames.orEmpty().map { it to { onSelectPlayer(it) } }, playerSource) }
            if (state == null) {
                NothingPlaying(deviceName, Modifier.align(Alignment.Center))
            } else if (maxWidth > maxHeight) {
                Row(Modifier.fillMaxSize()) {
                    Artwork(state.albumArt, Modifier.weight(1f).fillMaxHeight())
                    Column(
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                            .statusBarsPadding()
                            .padding(20.dp)
                    ) {
                        TrackInfo(state, playerSource, choosePlayer)
                        Spacer(Modifier.height(16.dp))
                        Controls(state, seekInterval)
                    }
                }
            } else {
                Artwork(state.albumArt, Modifier.fillMaxWidth().height(maxHeight * (if (state.canSeek) 0.56f else 0.62f)))
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .widthIn(max = 520.dp)
                        .padding(horizontal = 20.dp)
                        .padding(bottom = 16.dp)
                ) {
                    TrackInfo(state, playerSource, choosePlayer)
                    Spacer(Modifier.height(20.dp))
                    Controls(state, seekInterval)
                }
            }
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                // More opaque than other buttons, since the picture behind them can be of any color
                val surface = GlassColors(if (isSystemInDarkTheme()) Color(0x80000000) else Color(0xD9FFFFFF), LocalTetherColors.current.card.edge)
                RoundButton(R.drawable.ic_home_back, stringResource(androidx.appcompat.R.string.abc_action_bar_up_description), 48.dp, surface, onClick = onBack)
                Box(Modifier.menuSource(moreSource)) {
                    RoundButton(
                        R.drawable.ic_home_more, stringResource(androidx.appcompat.R.string.abc_action_menu_overflow_description), 48.dp, surface,
                        onClick = { open(menu, moreSource) }
                    )
                }
            }
        }
    }
}

@Composable
private fun NothingPlaying(deviceName: String, modifier: Modifier) {
    val colors = LocalTetherColors.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.padding(40.dp)
    ) {
        Icon(painterResource(R.drawable.ic_home_media), contentDescription = null, tint = colors.muted, modifier = Modifier.size(56.dp))
        Text(stringResource(R.string.player_nothing_playing), style = MaterialTheme.typography.headlineSmall, color = colors.ink)
        Text(
            stringResource(R.string.player_nothing_playing_text, deviceName),
            style = MaterialTheme.typography.bodyLarge, color = colors.muted, textAlign = TextAlign.Center
        )
    }
}

/** The cover art, which fades into the background at the bottom. */
@Composable
private fun Artwork(bitmap: Bitmap?, modifier: Modifier) {
    val colors = LocalTetherColors.current
    val statusBarShade = colors.sky.first()
    Crossfade(
        bitmap, label = "artwork",
        modifier = modifier
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                // Keeps the clock and icons of the system readable
                drawRect(Brush.verticalGradient(listOf(statusBarShade.copy(alpha = 0.85f), statusBarShade.copy(alpha = 0f)), endY = 80.dp.toPx()))
                drawRect(Brush.verticalGradient(0.45f to Color.Black, 0.8f to Color.Black.copy(alpha = 0.22f), 1f to Color.Transparent), blendMode = BlendMode.DstIn)
            }
    ) { art ->
        if (art != null) {
            Image(remember(art) { art.asImageBitmap() }, stringResource(R.string.mpris_coverart_description), Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        } else {
            Box(Modifier.fillMaxSize().background(Brush.linearGradient(colors.noAlbumArt)), contentAlignment = Alignment.Center) {
                Icon(painterResource(R.drawable.ic_home_media), contentDescription = null, tint = colors.ink.copy(alpha = 0.6f), modifier = Modifier.size(72.dp))
            }
        }
    }
}

/** Scrolls a line of text that doesn't fit a few times, fading it out at the sides. */
private fun Modifier.scrollWhenLong() = this
    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        val edge = FADE_WIDTH.toPx() / size.width
        drawRect(
            Brush.horizontalGradient(0f to Color.Transparent, edge to Color.Black, 1 - edge to Color.Black, 1f to Color.Transparent),
            blendMode = BlendMode.DstIn
        )
    }
    .basicMarquee()
    .padding(horizontal = FADE_WIDTH)

private val FADE_WIDTH = 20.dp

@Composable
private fun TrackInfo(state: PlayerUiState, playerSource: MenuSource, onChoosePlayer: () -> Unit) {
    val colors = LocalTetherColors.current
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        AnimatedContent(
            state.title.ifEmpty { state.name } to state.artist, label = "track",
            transitionSpec = { (fadeIn(tween(350, 100)) + slideInVertically(tween(350, 100)) { it / 5 }) togetherWith fadeOut(tween(150)) }
        ) { (title, artist) ->
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Text(
                    title, style = MaterialTheme.typography.headlineMedium, color = colors.ink, maxLines = 1,
                    modifier = Modifier
                        .scrollWhenLong()
                        .semantics { heading() }
                )
                if (artist.isNotEmpty()) {
                    Text(
                        artist, style = MaterialTheme.typography.titleMedium, color = colors.muted, maxLines = 1,
                        modifier = Modifier.padding(top = 4.dp).scrollWhenLong()
                    )
                }
            }
        }
        val canChoose = state.playerNames.size > 1
        if (!canChoose && state.title.isEmpty()) return@Column // The name is already the title
        val chooseLabel = stringResource(R.string.player_choose)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .padding(top = 12.dp)
                .menuSource(playerSource)
                .glass(CircleShape, colors.card)
                .clickable(enabled = canChoose, onClickLabel = chooseLabel, role = Role.DropdownList) { onChoosePlayer() }
                .heightIn(min = if (canChoose) 48.dp else 34.dp)
                .padding(horizontal = 16.dp)
        ) {
            Text(state.name, style = MaterialTheme.typography.labelLarge, color = colors.ink, maxLines = 1)
            if (canChoose) Icon(painterResource(R.drawable.ic_home_down), contentDescription = null, tint = colors.ink, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun Controls(state: PlayerUiState, seekInterval: Int) {
    val colors = LocalTetherColors.current
    val player = state.player
    // The length arrives a bit after the song starts, or never for some players
    var isWaiting by remember(state.name, state.title) { mutableStateOf(true) }
    LaunchedEffect(state.name, state.title) {
        delay(LOADING_TIMEOUT)
        isWaiting = false
    }
    val isLoading = state.length <= 0 && isWaiting
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .glass(RoundedCornerShape(34.dp), colors.card)
            .animateContentSize()
            .padding(horizontal = 20.dp, vertical = 18.dp)
    ) {
        if (state.canSeek || isLoading) Progress(state, isLoading)
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (state.canSeek || isLoading) {
                RoundButton(R.drawable.ic_rewind_black, stringResource(R.string.mpris_rew), 48.dp, colors.inner, isEnabled = !isLoading) { player.sendSeek(-seekInterval) }
            }
            RoundButton(R.drawable.ic_home_next, stringResource(R.string.mpris_previous), 52.dp, colors.inner, state.canGoPrevious, isMirrored = true) { player.sendPrevious() }
            RoundButton(
                if (state.isPlaying) R.drawable.ic_home_pause else R.drawable.ic_home_play,
                stringResource(if (state.isPlaying) R.string.mpris_pause else R.string.mpris_play),
                76.dp, colors.solid, state.canPlayPause, tint = colors.onSolid
            ) { player.sendPlayPause() }
            RoundButton(R.drawable.ic_home_next, stringResource(R.string.mpris_next), 52.dp, colors.inner, state.canGoNext) { player.sendNext() }
            if (state.canSeek || isLoading) {
                RoundButton(R.drawable.ic_fast_forward_black, stringResource(R.string.mpris_ff), 48.dp, colors.inner, isEnabled = !isLoading) { player.sendSeek(seekInterval) }
            }
        }
        if (state.volume != null || state.shuffle != null || state.loopStatus != null || state.canStop) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                if (state.volume != null) {
                    Icon(painterResource(R.drawable.ic_volume), contentDescription = null, tint = colors.muted, modifier = Modifier.size(22.dp))
                    Volume(state.volume, Modifier.weight(1f).padding(horizontal = 8.dp)) { player.sendSetVolume(it) }
                } else {
                    Spacer(Modifier.weight(1f))
                }
                state.shuffle?.let { shuffle ->
                    RoundButton(if (shuffle) R.drawable.ic_shuffle_on_black else R.drawable.ic_shuffle_off_black, stringResource(R.string.mpris_shuffle), 48.dp) {
                        player.sendSetShuffle(!shuffle)
                    }
                }
                state.loopStatus?.let { loopStatus ->
                    val icon = when (loopStatus) {
                        "Track" -> R.drawable.ic_loop_track_black
                        "Playlist" -> R.drawable.ic_loop_playlist_black
                        else -> R.drawable.ic_loop_none_black
                    }
                    RoundButton(icon, stringResource(R.string.mpris_loop), 48.dp) {
                        when (loopStatus) {
                            "None" -> player.sendSetLoopStatus("Track")
                            "Track" -> player.sendSetLoopStatus("Playlist")
                            "Playlist" -> player.sendSetLoopStatus("None")
                        }
                    }
                }
                if (state.canStop) {
                    RoundButton(R.drawable.ic_stop, stringResource(R.string.mpris_stop), 48.dp) { player.sendStop() }
                }
            }
        }
    }
}

@Composable
private fun RoundButton(
    @DrawableRes iconRes: Int,
    description: String,
    size: Dp,
    surface: GlassColors = GlassColors(Color.Transparent),
    isEnabled: Boolean = true,
    isMirrored: Boolean = false,
    tint: Color = LocalTetherColors.current.ink,
    onClick: () -> Unit,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(size)
            .alpha(if (isEnabled) 1f else 0.4f)
            .glassButton(CircleShape, surface, isEnabled, onClick)
            .semantics { contentDescription = description }
    ) {
        AnimatedContent(
            iconRes, label = "icon",
            transitionSpec = { (fadeIn() + scaleIn(initialScale = 0.6f)) togetherWith (fadeOut() + scaleOut(targetScale = 0.6f)) }
        ) { icon ->
            Icon(
                painterResource(icon), contentDescription = null, tint = tint,
                modifier = Modifier
                    .size(if (size > 60.dp) 32.dp else 22.dp)
                    .graphicsLayer { scaleX = if (isMirrored) -1f else 1f }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Volume(volume: Int, modifier: Modifier, onChange: (Int) -> Unit) {
    val colors = LocalTetherColors.current
    var dragged by remember { mutableStateOf<Float?>(null) }
    val label = stringResource(R.string.mpris_volume)
    LaunchedEffect(volume) { dragged = null }
    val sliderColors = SliderDefaults.colors(thumbColor = colors.ink, activeTrackColor = colors.line, inactiveTrackColor = colors.muted.copy(alpha = 0.25f))
    Slider(
        value = dragged ?: volume.toFloat().coerceIn(0f, 100f),
        onValueChange = {
            dragged = it
            onChange(it.toInt())
        },
        valueRange = 0f..100f,
        thumb = { Box(Modifier.size(18.dp).background(colors.ink, CircleShape)) },
        track = {
            SliderDefaults.Track(
                it, Modifier.height(6.dp), colors = sliderColors, drawStopIndicator = null, thumbTrackGapSize = 0.dp
            )
        },
        modifier = modifier.semantics { contentDescription = label }
    )
}

@Composable
private fun Progress(state: PlayerUiState, isLoading: Boolean) {
    val colors = LocalTetherColors.current
    val player = state.player
    var position by remember { mutableLongStateOf(player.position) }
    var dragged by remember { mutableStateOf<Float?>(null) }
    var showRemaining by rememberSaveable { mutableStateOf(true) }
    LaunchedEffect(state) {
        while (true) {
            position = player.position.coerceIn(0, state.length.coerceAtLeast(0))
            if (!state.isPlaying || isLoading) break
            delay(1000)
        }
    }
    val fraction = if (isLoading) 0f else dragged ?: (position.toFloat() / state.length).coerceIn(0f, 1f)
    val shown = (fraction * state.length).toLong()
    val timesAlpha by animateFloatAsState(if (isLoading) 0f else 1f, label = "times")
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth().alpha(timesAlpha)) {
            Text(formatTime(shown), style = MaterialTheme.typography.bodySmall, color = colors.muted)
            Text(
                if (showRemaining) "-" + formatTime(state.length - shown) else formatTime(state.length),
                style = MaterialTheme.typography.bodySmall, color = colors.muted,
                modifier = Modifier.clickable { showRemaining = !showRemaining }
            )
        }
        Waveform(
            seed = state.title, fraction = fraction, isLoading = isLoading,
            onDrag = { dragged = it },
            onSeek = {
                player.sendSetPosition((it * state.length).toInt())
                position = player.position
                dragged = null
            }
        )
    }
}

/**
 * A seek bar that looks like a sound wave. The computer doesn't send the sound, so the shape is made up
 * from the [seed], which makes it always the same for a song. While loading it's a ripple, which then
 * settles into the shape of the song.
 */
@Composable
private fun Waveform(seed: String, fraction: Float, isLoading: Boolean, onDrag: (Float) -> Unit, onSeek: (Float) -> Unit) {
    val colors = LocalTetherColors.current
    val bars = remember(seed) {
        val random = Random(seed.hashCode())
        var level = 0.5f
        List(BAR_COUNT) {
            level = (level + random.nextFloat() * 0.7f - 0.35f).coerceIn(0.15f, 0.9f)
            (level * (0.45f + random.nextFloat() * 0.65f)).coerceIn(0.1f, 1f)
        }
    }
    val ripple by animateFloatAsState(if (isLoading) 1f else 0f, tween(700), label = "ripple")
    // Songs change shape gradually too
    var shown by remember { mutableStateOf(bars) }
    var previous by remember { mutableStateOf(bars) }
    val change = remember { Animatable(1f) }
    LaunchedEffect(bars) {
        if (bars == shown) return@LaunchedEffect
        previous = previous.mapIndexed { i, old -> lerp(old, shown[i], change.value) }
        shown = bars
        change.snapTo(0f)
        change.animateTo(1f, tween(600))
    }
    var phase by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(isLoading) {
        // Until the ripple has faded out
        val start = withFrameMillis { it }
        while (isLoading || ripple > 0f) withFrameMillis { phase = (it - start) / 1400f }
    }
    val currentOnDrag by rememberUpdatedState(onDrag)
    val currentOnSeek by rememberUpdatedState(onSeek)
    val label = stringResource(R.string.player_position)
    var lastDrag by remember { mutableFloatStateOf(0f) }
    Canvas(
        Modifier
            .fillMaxWidth()
            .height(56.dp)
            .semantics {
                contentDescription = label
                progressBarRangeInfo = ProgressBarRangeInfo(fraction, 0f..1f)
                setProgress {
                    currentOnSeek(it.coerceIn(0f, 1f))
                    true
                }
            }
            .pointerInput(isLoading) {
                if (!isLoading) detectTapGestures { currentOnSeek((it.x / size.width).coerceIn(0f, 1f)) }
            }
            .pointerInput(isLoading) {
                if (isLoading) return@pointerInput
                detectHorizontalDragGestures(
                    onDragEnd = { currentOnSeek(lastDrag) },
                    onDragCancel = { currentOnSeek(lastDrag) },
                ) { change, _ ->
                    lastDrag = (change.position.x / size.width).coerceIn(0f, 1f)
                    currentOnDrag(lastDrag)
                }
            }
    ) {
        val step = size.width / BAR_COUNT
        repeat(BAR_COUNT) { i ->
            val x = step * (i + 0.5f)
            val wave = (sin((i / BAR_COUNT.toFloat() * 2.5f - phase) * 2 * PI.toFloat()) + 1) / 2
            val level = lerp(lerp(previous[i], shown[i], change.value), 0.12f + 0.4f * wave, ripple)
            val half = size.height * level / 2
            drawLine(
                if (x <= size.width * fraction) colors.line else colors.muted.copy(alpha = 0.28f + 0.3f * wave * ripple),
                Offset(x, center.y - half), Offset(x, center.y + half), step * 0.5f, StrokeCap.Round
            )
        }
    }
}

private const val BAR_COUNT = 52
private const val LOADING_TIMEOUT = 4000L

private fun formatTime(millis: Long): String {
    val seconds = (millis / 1000).coerceAtLeast(0)
    val hours = seconds / 3600
    val rest = "%02d".format(seconds % 60)
    return if (hours > 0) "$hours:${"%02d".format(seconds / 60 % 60)}:$rest" else "${seconds / 60}:$rest"
}
