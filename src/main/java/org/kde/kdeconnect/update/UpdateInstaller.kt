/*
 * SPDX-FileCopyrightText: 2026 Shyam James
 *
 * SPDX-License-Identifier: GPL-2.0-only OR GPL-3.0-only OR LicenseRef-KDE-Accepted-GPL
 */

package org.kde.kdeconnect.update

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.io.IOException
import java.net.HttpURLConnection
import java.security.MessageDigest

/** Downloads a release and hands it to Android, which only installs it if it's signed with the same key as this app. */
object UpdateInstaller {
    /** Must not be called from the main thread. The result arrives at [UpdateInstallReceiver]. */
    @Throws(IOException::class)
    suspend fun install(context: Context, release: Release, onProgress: (Float) -> Unit) {
        val installer = context.packageManager.packageInstaller
        // From previous downloads that didn't finish
        installer.mySessions.forEach { runCatching { installer.abandonSession(it.sessionId) } }

        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
            setAppPackageName(context.packageName)
            if (release.size > 0) setSize(release.size)
        }
        val sessionId = installer.createSession(params)
        try {
            installer.openSession(sessionId).use { session ->
                download(session, release, onProgress)
                val result = PendingIntent.getBroadcast(
                    context, sessionId, Intent(context, UpdateInstallReceiver::class.java),
                    // Android adds the result to the intent
                    PendingIntent.FLAG_UPDATE_CURRENT or (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0)
                )
                session.commit(result.intentSender)
            }
        } catch (e: Exception) {
            runCatching { installer.abandonSession(sessionId) }
            throw e
        }
    }

    private suspend fun download(session: PackageInstaller.Session, release: Release, onProgress: (Float) -> Unit) {
        val connection = UpdateChecker.open(release.apkUrl)
        try {
            if (connection.responseCode != HttpURLConnection.HTTP_OK) throw IOException("GitHub answered ${connection.responseCode}")
            val digest = MessageDigest.getInstance("SHA-256")
            var received = 0L
            val size = if (release.size > 0) release.size else connection.contentLengthLong // Or -1
            session.openWrite("tether.apk", 0, size).use { output ->
                connection.inputStream.use { input ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val count = input.read(buffer)
                        if (count < 0) break
                        output.write(buffer, 0, count)
                        digest.update(buffer, 0, count)
                        received += count
                        if (size > 0) onProgress((received.toFloat() / size).coerceAtMost(1f))
                    }
                }
                session.fsync(output)
            }
            if (size > 0 && received != size) throw IOException("Received $received bytes of $size")
            val sha256 = digest.digest().joinToString("") { "%02x".format(it) }
            if (release.sha256 != null && release.sha256 != sha256) throw IOException("The checksum of the download is wrong")
        } finally {
            connection.disconnect()
        }
    }
}
