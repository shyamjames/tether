/*
 * SPDX-FileCopyrightText: 2024 Albert Vaca Cintora <albertvaka@gmail.com>
 *
 * SPDX-License-Identifier: GPL-2.0-only OR GPL-3.0-only OR LicenseRef-KDE-Accepted-GPL
 */

package org.kde.kdeconnect.ui.compose

import androidx.compose.material3.LocalContentColor
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import android.content.Context
import androidx.annotation.ColorRes
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.core.content.ContextCompat
import org.kde.kdeconnect.ui.ThemeUtil
import org.kde.kdeconnect_tp.R

@Composable
fun KdeTheme(context : Context, content: @Composable () -> Unit) {
    val isDark = isSystemInDarkTheme()
    fun color(@ColorRes id: Int) = Color(ContextCompat.getColor(context, id))
    // The colors are shared with the XML theme, see styles.xml
    val colorScheme = (if (isDark) darkColorScheme() else lightColorScheme()).copy(
        background = Color.Transparent, // The gradient is the window background
        onBackground = color(R.color.tether_on_surface),
        surfaceTint = Color.Transparent,
        primary = color(R.color.tether_primary),
        onPrimary = color(R.color.tether_on_primary),
        primaryContainer = color(R.color.tether_primary_container),
        onPrimaryContainer = color(R.color.tether_on_primary_container),
        secondary = color(R.color.tether_secondary),
        onSecondary = color(R.color.tether_on_secondary),
        secondaryContainer = color(R.color.tether_secondary_container),
        onSecondaryContainer = color(R.color.tether_on_secondary_container),
        tertiary = color(R.color.tether_tertiary),
        onTertiary = color(R.color.tether_on_tertiary),
        tertiaryContainer = color(R.color.tether_tertiary_container),
        onTertiaryContainer = color(R.color.tether_on_tertiary_container),
        error = color(R.color.tether_error),
        onError = color(R.color.tether_on_error),
        errorContainer = color(R.color.tether_error_container),
        onErrorContainer = color(R.color.tether_on_error_container),
        surface = color(R.color.tether_surface),
        onSurface = color(R.color.tether_on_surface),
        surfaceVariant = color(R.color.tether_surface_variant),
        onSurfaceVariant = color(R.color.tether_on_surface_variant),
        outline = color(R.color.tether_outline),
        outlineVariant = color(R.color.tether_outline_variant),
        surfaceContainerLowest = color(R.color.tether_surface_container_lowest),
        surfaceContainerLow = color(R.color.tether_surface_container_low),
        surfaceContainer = color(R.color.tether_surface_container),
        surfaceContainerHigh = color(R.color.tether_surface_container_high),
        surfaceContainerHighest = color(R.color.tether_surface_container_highest),
    ).let { if (ThemeUtil.isBlack) it.copy(surface = Color.Black) else it }
    CompositionLocalProvider(
        LocalTetherColors provides if (isDark) DarkColors else LightColors,
        // Black by default, which can't be read in the dark theme outside of a Surface
        LocalContentColor provides colorScheme.onSurface,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = TetherTypography,
            shapes = MaterialTheme.shapes.copy(extraSmall = RoundedCornerShape(24.dp)), // Used by menus
            content = content,
        )
    }
}
