/*
 * SPDX-FileCopyrightText: 2021 Maxim Leshchenko <cnmaks90@gmail.com>
 *
 * SPDX-License-Identifier: GPL-2.0-only OR GPL-3.0-only OR LicenseRef-KDE-Accepted-GPL
 */

package org.kde.kdeconnect.ui.about

import org.kde.kdeconnect.ui.compose.KdeTopAppBar
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Box
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import org.kde.kdeconnect.ui.compose.KdeTheme
import org.kde.kdeconnect.ui.compose.screen.aboutkde.AboutKDEScreen
import org.kde.kdeconnect_tp.R

class AboutKDEActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        setContent {
            KdeTheme(this) {
                Scaffold(
                    topBar = {
                        AboutKDETopBar(
                            onNavigateBack = { onBackPressedDispatcher.onBackPressed() }
                        )
                    }
                ) { padding ->
                    // The bar is see-through, so nothing can scroll behind it
                    Box(Modifier.padding(top = padding.calculateTopPadding())) {
                        AboutKDEScreen(
                            contentPadding = PaddingValues(bottom = padding.calculateBottomPadding())
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AboutKDETopBar(
    onNavigateBack: () -> Unit
) {
    KdeTopAppBar(
        title = stringResource(R.string.about_kde),
        navIconDescription = stringResource(androidx.appcompat.R.string.abc_action_bar_up_description),
        navIconOnClick = onNavigateBack
    )
}
