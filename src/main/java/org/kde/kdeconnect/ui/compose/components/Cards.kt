/*
 * SPDX-FileCopyrightText: 2026 Saul Cintero Chocarro <scintero@gmail.com>
 *
 * SPDX-License-Identifier: GPL-2.0-only OR GPL-3.0-only OR LicenseRef-KDE-Accepted-GPL
 */

package org.kde.kdeconnect.ui.compose.components

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import org.kde.kdeconnect.ui.compose.KdeTheme
import org.kde.kdeconnect.ui.compose.LocalTetherColors
import org.kde.kdeconnect.ui.compose.glass
import org.kde.kdeconnect.ui.compose.glassButton
import org.kde.kdeconnect.ui.compose.model.device.DeviceUiModel

@Composable
fun KdeCard(
    modifier: Modifier = Modifier,
    content: @Composable (ColumnScope.() -> Unit),
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(22.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp)
            .glassButton(shape, LocalTetherColors.current.card, onClick),
        content = content
    )
}

/** The icon, name and problem (if any) of a device, for a [KdeCard]. Reachable devices stand out like on the home screen. */
@Composable
fun DeviceCardContent(device: DeviceUiModel, @StringRes problem: Int = device.summaryRes) {
    val colors = LocalTetherColors.current
    Row(
        modifier = Modifier.padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (device.icon > 0) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .glass(RoundedCornerShape(17.dp), if (device.isReachable) colors.solid else colors.inner)
            ) {
                Icon(
                    imageVector = ImageVector.vectorResource(id = device.icon),
                    contentDescription = null,
                    tint = if (device.isReachable) colors.onSolid else colors.muted,
                    modifier = Modifier.size(26.dp)
                )
            }
        }
        Column {
            Text(text = device.name, style = MaterialTheme.typography.titleMedium, color = colors.ink)
            if (problem > 0) {
                Text(
                    text = stringResource(id = problem),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

/** A see-through card that can't be clicked as a whole. */
@Composable
fun GlassCard(modifier: Modifier = Modifier, content: @Composable (ColumnScope.() -> Unit)) {
    Column(
        modifier = modifier.glass(RoundedCornerShape(26.dp), LocalTetherColors.current.card),
        content = content
    )
}

@PreviewLightDark
@Composable
private fun KdeCardPreview() {
    KdeTheme(context = LocalContext.current) {
        KdeCard(
            modifier = Modifier.fillMaxWidth(),
            content = {
                Text(
                    text = "A very long device name that might wrap into multiple lines",
                    modifier = Modifier.padding(all = 16.dp),
                    style = MaterialTheme.typography.bodyLarge, // textAppearanceMedium
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            onClick = { /* Do nothing */ }
        )
    }
}
