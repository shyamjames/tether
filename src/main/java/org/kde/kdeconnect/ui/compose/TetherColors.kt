/*
 * SPDX-FileCopyrightText: 2026 Shyam James
 *
 * SPDX-License-Identifier: GPL-2.0-only OR GPL-3.0-only OR LicenseRef-KDE-Accepted-GPL
 */

package org.kde.kdeconnect.ui.compose

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** A soft light in the background. The position and size are fractions of the screen, [falloff] is its opacity from the centre outwards. */
internal class Glow(
    val color: Color,
    val x: Float,
    val y: Float,
    val radiusX: Float,
    val radiusY: Float,
    val falloff: List<Float> = listOf(1f, 0f),
)

internal class TetherColors(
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
internal val LightColors = TetherColors(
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
    noAlbumArt = listOf(Color(0xFFF3EDDD), Color(0xFFE4D6B2), Color(0xFFCDBB8E)),
)

/** Only neutral shades: black, charcoal and silver. */
internal val DarkColors = TetherColors(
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

internal val LocalTetherColors = staticCompositionLocalOf { LightColors }
