/*
 * SPDX-FileCopyrightText: 2026 Shyam James
 *
 * SPDX-License-Identifier: GPL-2.0-only OR GPL-3.0-only OR LicenseRef-KDE-Accepted-GPL
 */

package org.kde.kdeconnect.ui.compose

import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.key
import androidx.compose.runtime.DisposableEffect
import androidx.compose.foundation.Canvas
import androidx.compose.animation.core.spring
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp

/** Shows [overlay] alone on top of [content], which gets blurred. Tapping outside of the overlay or going back closes it. */
@Composable
fun BlurOverlay(isOpen: Boolean, onDismiss: () -> Unit, overlay: @Composable BoxScope.() -> Unit, content: @Composable () -> Unit) {
    val canBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val radius by animateDpAsState(if (isOpen && canBlur) 22.dp else 0.dp, label = "blur")
    val scrim by animateFloatAsState(if (!isOpen) 0f else if (canBlur) 0.45f else 0.94f, label = "scrim")
    BackHandler(enabled = isOpen, onBack = onDismiss)
    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxSize()
                .then(if (radius > 0.dp) Modifier.blur(radius) else Modifier)
                .then(if (isOpen) Modifier.clearAndSetSemantics {} else Modifier)
        ) { content() }
        if (scrim > 0f) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = scrim))
                    .then(if (isOpen) Modifier.pointerInput(Unit) { detectTapGestures { onDismiss() } } else Modifier)
            )
        }
        overlay()
    }
}

/** Something that stays sharp while the menu it opens blurs everything else, so that it's clear what the menu is for. */
class MenuSource internal constructor(internal val layer: GraphicsLayer) {
    internal var bounds by mutableStateOf(Rect.Zero)

    /** While true, [MenuPanel] draws it instead. */
    internal var isLifted by mutableStateOf(false)
}

@Composable
fun rememberMenuSource(): MenuSource {
    val layer = rememberGraphicsLayer()
    return remember(layer) { MenuSource(layer) }
}

fun Modifier.menuSource(source: MenuSource): Modifier = this
    .onGloballyPositioned { source.bounds = it.boundsInRoot() }
    .drawWithContent {
        source.layer.record { this@drawWithContent.drawContent() }
        if (!source.isLifted) drawLayer(source.layer)
    }

/** A menu for [BlurOverlay] that opens below [source], which moves up if there isn't enough room for the menu. */
@Composable
fun MenuPanel(isOpen: Boolean, source: MenuSource, items: List<Pair<String, () -> Unit>>, onDismiss: () -> Unit) = key(source) {
    val colors = LocalTetherColors.current
    val progress by animateFloatAsState(if (isOpen) 1f else 0f, spring(dampingRatio = 0.85f, stiffness = 380f), label = "menu")
    val isShown = isOpen || progress > 0.001f
    DisposableEffect(isShown) {
        source.isLifted = isShown
        onDispose { source.isLifted = false }
    }
    if (isShown) BoxWithConstraints(Modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val bounds = source.bounds
        val left = with(density) { bounds.left.toDp() }
        val right = with(density) { bounds.right.toDp() }
        val bottom = with(density) { bounds.bottom.toDp() }
        val room = maxHeight - bottom - GAP - BOTTOM_MARGIN
        val highest = with(density) { bounds.top.toDp() } - TOP_MARGIN
        val shift = (ITEM_HEIGHT * items.size + PADDING * 2 - room).coerceAtMost(highest).coerceAtLeast(0.dp)
        Canvas(Modifier.fillMaxSize()) {
            translate(bounds.left, bounds.top - shift.toPx() * progress) { drawLayer(source.layer) }
        }
        val menuTop = bottom - shift + GAP
        // Aligned with whichever side of the screen it's closest to, or centered below things in the middle
        val isCentered = left > MENU_WIDTH / 8 && maxWidth - right > MENU_WIDTH / 8 && right - left < MENU_WIDTH
        val x = if (isCentered) (left + right - MENU_WIDTH) / 2 else right - MENU_WIDTH
        Column(
            modifier = Modifier
                .offset(x = x.coerceIn(16.dp, (maxWidth - MENU_WIDTH - 16.dp).coerceAtLeast(16.dp)), y = menuTop)
                .graphicsLayer {
                    alpha = progress.coerceIn(0f, 1f)
                    scaleX = 0.85f + 0.15f * progress
                    scaleY = scaleX
                    transformOrigin = TransformOrigin(if (isCentered) 0.5f else 1f, 0f)
                }
                .width(MENU_WIDTH)
                .heightIn(max = (maxHeight - menuTop - BOTTOM_MARGIN).coerceAtLeast(ITEM_HEIGHT))
                .glass(RoundedCornerShape(34.dp), colors.card)
                .verticalScroll(rememberScrollState())
                .padding(PADDING)
        ) {
            items.forEach { (name, onClick) ->
                Box(
                    contentAlignment = Alignment.CenterStart,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(26.dp))
                        .clickable(enabled = isOpen, role = Role.Button) {
                            onDismiss()
                            onClick()
                        }
                        .heightIn(min = ITEM_HEIGHT)
                        .padding(horizontal = 18.dp, vertical = 6.dp)
                ) {
                    Text(name, style = MaterialTheme.typography.titleMedium, color = colors.ink)
                }
            }
        }
    }
}

private val MENU_WIDTH = 268.dp
private val ITEM_HEIGHT = 50.dp
private val PADDING = 8.dp
private val GAP = 10.dp
private val TOP_MARGIN = 48.dp
private val BOTTOM_MARGIN = 32.dp
