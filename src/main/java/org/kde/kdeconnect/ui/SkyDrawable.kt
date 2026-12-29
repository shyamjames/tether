/*
 * SPDX-FileCopyrightText: 2026 Shyam James
 *
 * SPDX-License-Identifier: GPL-2.0-only OR GPL-3.0-only OR LicenseRef-KDE-Accepted-GPL
 */

package org.kde.kdeconnect.ui

import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.Shader
import android.graphics.drawable.Drawable
import androidx.compose.ui.graphics.toArgb
import org.kde.kdeconnect.ui.compose.DarkColors
import org.kde.kdeconnect.ui.compose.Glow
import org.kde.kdeconnect.ui.compose.LightColors

/** The gradient behind every screen. It's the window background, so it stays still while the content changes. */
class SkyDrawable(isDark: Boolean) : Drawable() {
    private val colors = if (isDark) DarkColors else LightColors
    private val paints = List(3) { Paint(Paint.DITHER_FLAG) }

    override fun onBoundsChange(bounds: Rect) {
        if (bounds.isEmpty) return
        val sky = colors.sky.map { it.toArgb() }.toIntArray()
        paints[0].shader = LinearGradient(0f, bounds.top.toFloat(), 0f, bounds.bottom.toFloat(), sky, null, Shader.TileMode.CLAMP)
        paints[1].shader = glowShader(colors.coolGlow, bounds)
        paints[2].shader = glowShader(colors.warmGlow, bounds)
    }

    private fun glowShader(glow: Glow, bounds: Rect): Shader {
        val falloff = glow.falloff.map { glow.color.copy(alpha = it).toArgb() }.toIntArray()
        return RadialGradient(0f, 0f, 1f, falloff, null, Shader.TileMode.CLAMP).apply {
            setLocalMatrix(Matrix().apply {
                setScale(bounds.width() * glow.radiusX, bounds.height() * glow.radiusY)
                postTranslate(bounds.left + bounds.width() * glow.x, bounds.top + bounds.height() * glow.y)
            })
        }
    }

    override fun draw(canvas: Canvas) = paints.forEach { canvas.drawRect(bounds, it) }

    override fun setAlpha(alpha: Int) {}

    override fun setColorFilter(colorFilter: ColorFilter?) {}

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.OPAQUE
}
