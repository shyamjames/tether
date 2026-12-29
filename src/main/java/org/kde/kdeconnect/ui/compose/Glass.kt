/*
 * SPDX-FileCopyrightText: 2026 Shyam James
 *
 * SPDX-License-Identifier: GPL-2.0-only OR GPL-3.0-only OR LicenseRef-KDE-Accepted-GPL
 */

package org.kde.kdeconnect.ui.compose

import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.composed
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.LocalIndication
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

/** A flat, usually see-through, surface that lets the gradient behind it show. */
internal class GlassColors(val fill: Color, val edge: Color = Color.Transparent)

internal fun Modifier.glass(shape: Shape, colors: GlassColors): Modifier = this
    .clip(shape)
    .background(colors.fill)
    .border(1.dp, colors.edge, shape)

internal fun Modifier.glassButton(shape: Shape, colors: GlassColors, onClick: () -> Unit): Modifier =
    glassButton(shape, colors, isEnabled = true, onClick)

/** A button that shrinks a bit while it's pressed. */
internal fun Modifier.glassButton(shape: Shape, colors: GlassColors, isEnabled: Boolean, onClick: () -> Unit): Modifier = composed {
    val interactions = remember { MutableInteractionSource() }
    val isPressed by interactions.collectIsPressedAsState()
    val scale by animateFloatAsState(if (isPressed) 0.93f else 1f, spring(dampingRatio = 0.55f, stiffness = 600f), label = "press")
    graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
        .glass(shape, colors)
        .clickable(interactions, LocalIndication.current, enabled = isEnabled, role = Role.Button, onClick = onClick)
}
