/*
 * SPDX-FileCopyrightText: 2026 Shyam James
 *
 * SPDX-License-Identifier: GPL-2.0-only OR GPL-3.0-only OR LicenseRef-KDE-Accepted-GPL
 */

package org.kde.kdeconnect.update

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import org.kde.kdeconnect.ui.compose.KdeTheme
import org.kde.kdeconnect.ui.compose.KdeTopAppBar
import org.kde.kdeconnect.ui.compose.LocalTetherColors
import org.kde.kdeconnect.ui.compose.components.GlassCard
import org.kde.kdeconnect.ui.compose.screen.home.Pill
import org.kde.kdeconnect_tp.BuildConfig
import org.kde.kdeconnect_tp.R

/** Checks for updates and installs them. */
class UpdateActivity : AppCompatActivity() {
    private val viewModel: UpdateViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        NotificationManagerCompat.from(this).cancel(UpdateCheckService.NOTIFICATION_ID)
        setContent {
            KdeTheme(this) {
                val state by viewModel.state.collectAsState()
                Scaffold(
                    topBar = {
                        KdeTopAppBar(
                            title = stringResource(R.string.update_title),
                            navIconDescription = stringResource(androidx.appcompat.R.string.abc_action_bar_up_description),
                            navIconOnClick = { onBackPressedDispatcher.onBackPressed() }
                        )
                    }
                ) { padding ->
                    UpdateScreen(state, onCheck = viewModel::check, onInstall = viewModel::install, Modifier.padding(padding))
                }
            }
        }
    }
}

@Composable
private fun UpdateScreen(state: UpdateState, onCheck: () -> Unit, onInstall: (Release) -> Unit, modifier: Modifier) {
    val release = when (state) {
        is UpdateState.Available -> state.release
        is UpdateState.Downloading -> state.release
        is UpdateState.Installing -> state.release
        else -> null
    }
    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        GlassCard(Modifier.fillMaxWidth()) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp)
            ) {
                Image(
                    painterResource(R.drawable.ic_tether), contentDescription = null,
                    modifier = Modifier
                        .padding(bottom = 8.dp)
                        .size(72.dp)
                )
                Text(
                    when {
                        release != null -> stringResource(R.string.update_available, release.version)
                        state == UpdateState.UpToDate -> stringResource(R.string.update_up_to_date)
                        state == UpdateState.CheckFailed -> stringResource(R.string.update_check_failed)
                        else -> stringResource(R.string.update_checking)
                    },
                    style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center
                )
                Text(
                    stringResource(R.string.update_installed_version, BuildConfig.VERSION_NAME),
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                AnimatedContent(state, contentKey = { it::class }, label = "action", modifier = Modifier.padding(top = 12.dp)) {
                    Action(it, onCheck, onInstall)
                }
            }
        }
        if (release != null && release.notes.isNotEmpty()) {
            GlassCard(Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(20.dp)) {
                    Text(stringResource(R.string.update_whats_new), style = MaterialTheme.typography.titleLarge)
                    Text(plainNotes(release.notes), style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

@Composable
private fun Action(state: UpdateState, onCheck: () -> Unit, onInstall: (Release) -> Unit) {
    val colors = LocalTetherColors.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        when (state) {
            UpdateState.Checking -> LinearProgressIndicator(Modifier.fillMaxWidth())

            UpdateState.UpToDate, UpdateState.CheckFailed ->
                Pill(stringResource(R.string.update_check_again), Modifier.fillMaxWidth(), onClick = onCheck)

            is UpdateState.Available -> {
                if (state.hasFailed) {
                    Text(
                        stringResource(R.string.update_failed), style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center
                    )
                }
                Pill(
                    stringResource(R.string.update_install), Modifier.fillMaxWidth(),
                    surface = colors.solid, tint = colors.onSolid, onClick = { onInstall(state.release) }
                )
            }

            is UpdateState.Downloading -> {
                val progress by animateFloatAsState(state.progress, label = "progress")
                LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
                Text(stringResource(R.string.update_downloading, (state.progress * 100).toInt()), style = MaterialTheme.typography.bodyMedium)
            }

            is UpdateState.Installing ->
                Text(stringResource(R.string.update_installing), style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
        }
    }
}

/** Release notes are written in Markdown, but only simple things are used: lists, bold text and links. */
internal fun plainNotes(notes: String): String = notes
    .replace("\r\n", "\n")
    .replace(Regex("""\[([^]]+)]\([^)]+\)"""), "$1")
    .replace("**", "")
    .replace(Regex("(?m)^#+ +"), "")
    .replace(Regex("(?m)^[-*] "), "• ")
