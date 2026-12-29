/*
 * SPDX-FileCopyrightText: 2026 Shyam James
 *
 * SPDX-License-Identifier: GPL-2.0-only OR GPL-3.0-only OR LicenseRef-KDE-Accepted-GPL
 */

package org.kde.kdeconnect.ui.compose.screen.home

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import org.kde.kdeconnect.helpers.DeviceLogo
import org.kde.kdeconnect.ui.compose.LocalTetherColors
import org.kde.kdeconnect.ui.compose.glass
import org.kde.kdeconnect_tp.R

private const val COLUMNS = 4

/** Lets the user pick a nickname and a logo for [device]. */
@Composable
internal fun BoxScope.CustomisePanel(isOpen: Boolean, device: HomeDevice, onSave: (nickname: String, logo: DeviceLogo?) -> Unit) {
    AnimatedVisibility(
        visible = isOpen,
        enter = fadeIn() + scaleIn(initialScale = 0.92f),
        exit = fadeOut() + scaleOut(targetScale = 0.95f),
        modifier = Modifier
            .align(Alignment.Center)
            .safeDrawingPadding()
            .imePadding()
    ) {
        val colors = LocalTetherColors.current
        var nickname by remember { mutableStateOf(if (device.name == device.originalName) "" else device.name) }
        var logo by remember { mutableStateOf(device.logo) }
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .padding(20.dp)
                .widthIn(max = 420.dp)
                .glass(RoundedCornerShape(34.dp), colors.card)
                .pointerInput(Unit) { detectTapGestures {} } // Taps between the controls don't close it
                .verticalScroll(rememberScrollState())
                .padding(20.dp)
        ) {
            Text(stringResource(R.string.home_customise), style = MaterialTheme.typography.headlineSmall, color = colors.ink)
            OutlinedTextField(
                value = nickname,
                onValueChange = { nickname = it.take(32) },
                label = { Text(stringResource(R.string.home_nickname)) },
                placeholder = { Text(device.originalName) },
                singleLine = true,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Text(stringResource(R.string.home_logo), style = MaterialTheme.typography.titleSmall, color = colors.muted)
            (listOf(null) + DeviceLogo.entries).chunked(COLUMNS).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { option ->
                        LogoOption(
                            iconRes = option?.iconRes ?: device.typeIconRes,
                            label = option?.label ?: stringResource(R.string.home_logo_default),
                            isSelected = option == logo,
                            onClick = { logo = option },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
            Pill(
                stringResource(R.string.home_save), surface = colors.solid, tint = colors.onSolid,
                modifier = Modifier.fillMaxWidth(), onClick = { onSave(nickname, logo) }
            )
        }
    }
}

@Composable
private fun LogoOption(@DrawableRes iconRes: Int, label: String, isSelected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val colors = LocalTetherColors.current
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .aspectRatio(1.15f)
            .glass(RoundedCornerShape(20.dp), if (isSelected) colors.solid else colors.inner)
            .selectable(selected = isSelected, role = Role.RadioButton, onClick = onClick)
    ) {
        Icon(
            painterResource(iconRes), contentDescription = label,
            tint = if (isSelected) colors.onSolid else colors.ink, modifier = Modifier.size(28.dp)
        )
    }
}
