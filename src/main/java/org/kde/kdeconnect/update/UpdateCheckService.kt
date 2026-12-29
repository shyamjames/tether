/*
 * SPDX-FileCopyrightText: 2026 Shyam James
 *
 * SPDX-License-Identifier: GPL-2.0-only OR GPL-3.0-only OR LicenseRef-KDE-Accepted-GPL
 */

package org.kde.kdeconnect.update

import android.Manifest
import android.app.PendingIntent
import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.content.getSystemService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import org.kde.kdeconnect.helpers.NotificationHelper
import org.kde.kdeconnect_tp.R
import java.io.IOException
import java.util.concurrent.TimeUnit

/** Checks for updates once a day, and shows a notification when there's one. */
class UpdateCheckService : JobService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onStartJob(params: JobParameters): Boolean {
        scope.launch {
            val failed = try {
                UpdateChecker.findUpdate()?.let { notifyUpdate(it) }
                false
            } catch (e: IOException) {
                Log.w(TAG, "Couldn't check for updates", e)
                true
            }
            jobFinished(params, failed)
        }
        return true
    }

    override fun onStopJob(params: JobParameters): Boolean = true

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private fun notifyUpdate(release: Release) {
        if (UpdateChecker.wasNotified(this, release)) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            return // Try again tomorrow
        }
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, UpdateActivity::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(this, NotificationHelper.Channels.UPDATES)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(getString(R.string.update_available, release.version))
            .setContentText(getString(R.string.update_notification_text))
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(this).notify(NOTIFICATION_ID, notification)
        UpdateChecker.setNotified(this, release)
    }

    companion object {
        private const val TAG = "UpdateCheckService"
        private const val JOB_ID = 7001
        const val NOTIFICATION_ID = 7001

        /** Starts or stops the daily checks, depending on the settings. */
        fun schedule(context: Context, isEnabled: Boolean = UpdateChecker.isEnabled(context)) {
            val scheduler = context.getSystemService<JobScheduler>() ?: return
            if (!isEnabled) {
                scheduler.cancel(JOB_ID)
                return
            }
            // Scheduling it again would restart the wait
            if (scheduler.allPendingJobs.any { it.id == JOB_ID }) return
            scheduler.schedule(
                JobInfo.Builder(JOB_ID, ComponentName(context, UpdateCheckService::class.java))
                    .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                    .setPeriodic(TimeUnit.DAYS.toMillis(1))
                    .build()
            )
        }
    }
}
