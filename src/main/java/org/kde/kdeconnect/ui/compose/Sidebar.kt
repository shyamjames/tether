/*
 * SPDX-FileCopyrightText: 2026 Shyam James
 *
 * SPDX-License-Identifier: GPL-2.0-only OR GPL-3.0-only OR LicenseRef-KDE-Accepted-GPL
 */

package org.kde.kdeconnect.ui.compose

import android.os.Build
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.kde.kdeconnect.ui.compose.screen.home.HomeDevice
import org.kde.kdeconnect_tp.R

/** What a row of the [Sidebar] opens. */
sealed interface SidebarItem {
    data class Device(val id: String) : SidebarItem
    data object PairNew : SidebarItem
    data object Settings : SidebarItem
    data object About : SidebarItem
}

class SidebarState {
    var thisDeviceName by mutableStateOf("")
    var devices by mutableStateOf(emptyList<HomeDevice>())
    var selected by mutableStateOf<SidebarItem?>(null)

    /** In pixels. DrawerLayout doesn't pass the window insets on to the sidebar. */
    var topInset by mutableIntStateOf(0)
    var bottomInset by mutableIntStateOf(0)
}

/** A floating panel to move between devices and pages. */
@Composable
fun Sidebar(state: SidebarState, onSelect: (SidebarItem) -> Unit) {
    val density = LocalDensity.current
    val colors = LocalTetherColors.current
    // The page behind it is blurred in versions that can do it, so the panel can be see-through
    val panelAlpha = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) 0.80f else 1f
    val panel = GlassColors(MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = panelAlpha), colors.card.edge)
    Column(
        modifier = Modifier
            .width(312.dp)
            .fillMaxHeight()
            .padding(
                start = 12.dp, end = 12.dp,
                top = with(density) { state.topInset.toDp() } + 8.dp,
                bottom = with(density) { state.bottomInset.toDp() } + 12.dp
            )
            .glass(RoundedCornerShape(34.dp), panel)
            .padding(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(8.dp)
        ) {
            Image(painterResource(R.drawable.ic_tether), contentDescription = null, modifier = Modifier.size(48.dp))
            Column {
                Text(stringResource(R.string.kde_connect), style = MaterialTheme.typography.titleLarge, color = colors.ink)
                Text(
                    state.thisDeviceName, style = MaterialTheme.typography.bodyMedium, color = colors.muted,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
            }
        }
        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(top = 16.dp)
        ) {
            Text(
                stringResource(R.string.devices), style = MaterialTheme.typography.titleSmall, color = colors.muted,
                modifier = Modifier.padding(start = 10.dp, bottom = 2.dp)
            )
            state.devices.forEach { device ->
                SidebarRow(device.iconRes, device.name, state.selected == SidebarItem.Device(device.id)) { onSelect(SidebarItem.Device(device.id)) }
            }
            SidebarRow(R.drawable.ic_home_add, stringResource(R.string.pair_new_device), state.selected == SidebarItem.PairNew) { onSelect(SidebarItem.PairNew) }
        }
        Spacer(Modifier.height(12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            SidebarRow(R.drawable.ic_home_settings, stringResource(R.string.settings), state.selected == SidebarItem.Settings) { onSelect(SidebarItem.Settings) }
            SidebarRow(R.drawable.ic_home_info, stringResource(R.string.about), state.selected == SidebarItem.About) { onSelect(SidebarItem.About) }
        }
    }
}

@Composable
private fun SidebarRow(@DrawableRes iconRes: Int, text: String, isSelected: Boolean, onClick: () -> Unit) {
    val colors = LocalTetherColors.current
    val tint = if (isSelected) colors.onSolid else colors.ink
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .glass(RoundedCornerShape(24.dp), if (isSelected) colors.solid else GlassColors(Color.Transparent))
            .selectable(selected = isSelected, role = Role.Tab, onClick = onClick)
            .heightIn(min = 56.dp)
            .padding(horizontal = 18.dp)
    ) {
        Icon(painterResource(iconRes), contentDescription = null, tint = tint, modifier = Modifier.size(24.dp))
        Text(text, style = MaterialTheme.typography.titleMedium, color = tint, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
