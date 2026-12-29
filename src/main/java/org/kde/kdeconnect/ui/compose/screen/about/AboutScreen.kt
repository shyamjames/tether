/*
 * SPDX-FileCopyrightText: 2026 Tanish Ranjan <tanishranjan4@gmail.com>
 *
 * SPDX-License-Identifier: GPL-2.0-only OR GPL-3.0-only OR LicenseRef-KDE-Accepted-GPL
 */

package org.kde.kdeconnect.ui.compose.screen.about

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.heightIn
import android.content.ClipData
import android.content.ClipboardManager
import android.os.SystemClock
import android.widget.Toast
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.getSystemService
import org.kde.kdeconnect.ui.compose.components.KdeCard
import org.kde.kdeconnect.ui.compose.components.GlassCard
import org.kde.kdeconnect.extensions.safeDrawingBottomPadding
import org.kde.kdeconnect.ui.about.AboutData
import org.kde.kdeconnect.ui.about.AboutPerson
import org.kde.kdeconnect.ui.about.applicationAboutData
import org.kde.kdeconnect.ui.compose.KdeTheme
import org.kde.kdeconnect.ui.compose.components.KdeThemePreviews
import org.kde.kdeconnect_tp.R

@Composable
fun AboutScreen(
    aboutData: AboutData,
    onEasterEggTriggered: () -> Unit,
    onReportBugClicked: () -> Unit,
    onDonateClicked: () -> Unit,
    onSourceCodeClicked: () -> Unit,
    onOriginalSourceCodeClicked: () -> Unit,
    onLicensesClicked: () -> Unit,
    onAboutKdeClicked: () -> Unit,
    onWebsiteClicked: () -> Unit
) {
    val bottomPadding = safeDrawingBottomPadding()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 16.dp,
            bottom = bottomPadding.calculateBottomPadding() + 16.dp
        )
    ) {
        item {
            AppInfoCard(
                aboutData = aboutData,
                onEasterEggTriggered = onEasterEggTriggered
            )
        }

        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(8.dp)) {
                    LinkRow(R.string.report_bug, R.drawable.ic_baseline_bug_report_24, onReportBugClicked)
                    LinkRow(R.string.source_code, R.drawable.ic_baseline_code_24, onSourceCodeClicked)
                    LinkRow(R.string.licenses, R.drawable.ic_baseline_gavel_24, onLicensesClicked)
                }
            }
        }

        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(8.dp)) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 8.dp)
                    ) {
                        Text(stringResource(R.string.about_based_on), style = MaterialTheme.typography.titleLarge)
                        Text(
                            stringResource(R.string.about_based_on_text),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    LinkRow(R.string.about_kde_connect_website, R.drawable.ic_baseline_web_24, onWebsiteClicked)
                    LinkRow(R.string.about_kde_connect_source_code, R.drawable.ic_baseline_code_24, onOriginalSourceCodeClicked)
                    LinkRow(R.string.about_donate_to_kde, R.drawable.ic_baseline_attach_money_24, onDonateClicked)
                    LinkRow(R.string.about_kde, R.drawable.ic_kde_24dp, onAboutKdeClicked)
                }
            }
        }

        item {
            AuthorsCard(aboutData = aboutData)
        }
    }
}

@Composable
private fun AppInfoCard(
    aboutData: AboutData,
    onEasterEggTriggered: () -> Unit
) {
    var tapCount by remember { mutableIntStateOf(0) }
    var firstTapMillis by remember { mutableStateOf<Long?>(null) }
    val context = LocalContext.current

    KdeCard(
        onClick = {
            val clipboard = context.getSystemService<ClipboardManager>()!!
            clipboard.setPrimaryClip(ClipData.newPlainText("Version", aboutData.versionName))
            Toast.makeText(context, R.string.clipboard_toast, Toast.LENGTH_SHORT).show()

            val currentMillis = SystemClock.elapsedRealtime()
            if (firstTapMillis == null) {
                firstTapMillis = currentMillis
            }

            tapCount++

            if (tapCount == 3) {
                if (currentMillis - firstTapMillis!! <= 500) {
                    onEasterEggTriggered()
                }
                tapCount = 0
                firstTapMillis = null
            } else if (currentMillis - firstTapMillis!! > 500) {
                tapCount = 1
                firstTapMillis = currentMillis
            }
        },
        content = {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp)
        ) {
            Image(
                painter = painterResource(id = aboutData.icon),
                contentDescription = null,
                modifier = Modifier
                    .padding(bottom = 8.dp)
                    .size(80.dp)
            )
            Text(stringResource(aboutData.name), style = MaterialTheme.typography.headlineMedium)
            Text(
                stringResource(R.string.version, aboutData.versionName),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                stringResource(R.string.about_tether_description),
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 8.dp)
            )
            Text(
                stringResource(R.string.about_tether_author, "Shyam James"),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        }
    )
}

@Composable
private fun LinkRow(@StringRes textRes: Int, @DrawableRes iconRes: Int, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 52.dp)
            .padding(horizontal = 12.dp)
    ) {
        Icon(painterResource(iconRes), contentDescription = null, modifier = Modifier.size(24.dp))
        Text(stringResource(textRes), style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun AuthorsCard(aboutData: AboutData) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Text(
                text = stringResource(id = R.string.about_kde_connect_authors),
                style = MaterialTheme.typography.titleLarge
            )
            Spacer(modifier = Modifier.height(16.dp))

            aboutData.authors.forEach { author ->
                AuthorItemRow(author = author)
            }

            aboutData.authorsFooterText?.let { footerResId ->
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(id = footerResId),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

@Composable
private fun AuthorItemRow(author: AboutPerson) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
    ) {
        Text(
            text = author.name,
            style = MaterialTheme.typography.bodyLarge
        )
        if (author.task != null) {
            Text(
                text = stringResource(id = author.task),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@KdeThemePreviews
@Composable
private fun AboutScreenPreview() {
    val sampleAboutData = applicationAboutData
    KdeTheme(context = LocalContext.current) {
        Surface {
            AboutScreen(
                aboutData = sampleAboutData,
                onEasterEggTriggered = {},
                onReportBugClicked = {},
                onDonateClicked = {},
                onSourceCodeClicked = {},
                onOriginalSourceCodeClicked = {},
                onLicensesClicked = {},
                onAboutKdeClicked = {},
                onWebsiteClicked = {}
            )
        }
    }
}
