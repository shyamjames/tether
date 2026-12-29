/*
 * SPDX-FileCopyrightText: 2026 Shyam James
 *
 * SPDX-License-Identifier: GPL-2.0-only OR GPL-3.0-only OR LicenseRef-KDE-Accepted-GPL
 */

package org.kde.kdeconnect.update

import android.content.Context
import android.util.Log
import androidx.core.content.edit
import androidx.preference.PreferenceManager
import org.json.JSONException
import org.json.JSONObject
import org.kde.kdeconnect_tp.BuildConfig
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/** A version of Tether that can be downloaded. */
data class Release(
    val version: String,
    val notes: String,
    val apkUrl: String,
    /** In bytes, or 0 if it isn't known. */
    val size: Long,
    /** In hexadecimal, or null if GitHub doesn't provide it. */
    val sha256: String?,
)

/** Looks for new versions of Tether in its releases on GitHub. */
object UpdateChecker {
    private const val TAG = "UpdateChecker"
    private const val LATEST_RELEASE_URL = "https://github.com/shyamjames/tether/releases/latest"
    private const val RELEASE_URL = "https://github.com/shyamjames/tether/releases/tag/v"
    private const val API_RELEASE_URL = "https://api.github.com/repos/shyamjames/tether/releases/tags/v"
    private const val DOWNLOADS_URL = "https://github.com/shyamjames/tether/releases/download/"
    private const val TIMEOUT_MILLIS = 15_000

    const val KEY_ENABLED = "check_for_updates"
    private const val KEY_NOTIFIED_VERSION = "update_notified_version"

    fun isEnabled(context: Context): Boolean =
        !BuildConfig.DEBUG && PreferenceManager.getDefaultSharedPreferences(context).getBoolean(KEY_ENABLED, true)

    /**
     * Must not be called from the main thread.
     *
     * @return the latest release if it's newer than this one
     */
    @Throws(IOException::class)
    fun findUpdate(): Release? {
        val version = findLatestVersion() ?: return null
        if (!isNewer(version, BuildConfig.VERSION_NAME)) return null
        return try {
            fetchRelease(version)
        } catch (e: IOException) {
            Log.w(TAG, "Couldn't get the details of $version", e)
            releaseWithoutDetails(version)
        }
    }

    /**
     * Uses the page of the latest release, which redirects to its version, since the API only answers
     * 60 times per hour to everyone in the same network.
     */
    @Throws(IOException::class)
    private fun findLatestVersion(): String? {
        val connection = open(LATEST_RELEASE_URL)
        try {
            connection.requestMethod = "HEAD"
            connection.instanceFollowRedirects = false
            if (connection.responseCode !in 300..399) throw IOException("GitHub answered ${connection.responseCode}")
            return parseVersionFromUrl(connection.getHeaderField("Location"))
        } finally {
            connection.disconnect()
        }
    }

    @Throws(IOException::class)
    private fun fetchRelease(version: String): Release? {
        val connection = open("$API_RELEASE_URL$version")
        try {
            connection.setRequestProperty("Accept", "application/vnd.github+json")
            if (connection.responseCode != HttpURLConnection.HTTP_OK) throw IOException("GitHub answered ${connection.responseCode}")
            return parseRelease(connection.inputStream.bufferedReader().use { it.readText() })
        } finally {
            connection.disconnect()
        }
    }

    fun parseVersionFromUrl(url: String?): String? =
        url?.takeIf { it.startsWith(RELEASE_URL) }?.removePrefix(RELEASE_URL)?.takeIf { parseVersion(it) != null }

    /** All the releases name their APK like this. */
    fun releaseWithoutDetails(version: String) =
        Release(version, notes = "", apkUrl = "${DOWNLOADS_URL}v$version/Tether-$version.apk", size = 0, sha256 = null)

    @Throws(IOException::class)
    fun open(url: String): HttpURLConnection = (URL(url).openConnection() as HttpURLConnection).apply {
        connectTimeout = TIMEOUT_MILLIS
        readTimeout = TIMEOUT_MILLIS
        setRequestProperty("User-Agent", "Tether")
    }

    /** @return null if the release doesn't have an APK */
    @Throws(IOException::class)
    fun parseRelease(json: String): Release? {
        try {
            val release = JSONObject(json)
            val assets = release.getJSONArray("assets")
            val apk = (0 until assets.length()).map { assets.getJSONObject(it) }.find {
                it.getString("name").endsWith(".apk") && it.getString("browser_download_url").startsWith(DOWNLOADS_URL)
            }
            if (apk == null) {
                Log.w(TAG, "The latest release doesn't have an APK")
                return null
            }
            return Release(
                version = release.getString("tag_name").removePrefix("v"),
                notes = if (release.isNull("body")) "" else release.getString("body").trim(),
                apkUrl = apk.getString("browser_download_url"),
                size = apk.getLong("size"),
                sha256 = apk.optString("digest").takeIf { it.startsWith("sha256:") }?.removePrefix("sha256:")?.lowercase(),
            )
        } catch (e: JSONException) {
            throw IOException("Unexpected answer from GitHub", e)
        }
    }

    /** Compares versions like 1.2.3 number by number. Anything else is never newer. */
    fun isNewer(version: String, installed: String): Boolean {
        val new = parseVersion(version) ?: return false
        val old = parseVersion(installed) ?: return false
        for (i in 0 until maxOf(new.size, old.size)) {
            val difference = new.getOrElse(i) { 0 }.compareTo(old.getOrElse(i) { 0 })
            if (difference != 0) return difference > 0
        }
        return false
    }

    private fun parseVersion(version: String): List<Int>? =
        version.substringBefore('-').split('.').map { it.toIntOrNull() ?: return null }

    /** So that there's a single notification for each version. */
    fun wasNotified(context: Context, release: Release): Boolean =
        PreferenceManager.getDefaultSharedPreferences(context).getString(KEY_NOTIFIED_VERSION, null) == release.version

    fun setNotified(context: Context, release: Release) =
        PreferenceManager.getDefaultSharedPreferences(context).edit { putString(KEY_NOTIFIED_VERSION, release.version) }
}
