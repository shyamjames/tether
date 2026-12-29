/*
 * SPDX-FileCopyrightText: 2026 Shyam James
 *
 * SPDX-License-Identifier: GPL-2.0-only OR GPL-3.0-only OR LicenseRef-KDE-Accepted-GPL
 */

package org.kde.kdeconnect.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.IOException

@RunWith(RobolectricTestRunner::class)
class UpdateCheckerTest {
    private val url = "https://github.com/shyamjames/tether/releases/download/v1.2.0/Tether-1.2.0.apk"

    private fun release(url: String, digest: String = "\"sha256:ABC123\"") = """
        {"tag_name": "v1.2.0", "body": "- New\r\n", "assets": [
            {"name": "notes.txt", "browser_download_url": "https://example.com/notes.txt", "size": 1},
            {"name": "Tether-1.2.0.apk", "browser_download_url": "$url", "size": 42, "digest": $digest}
        ]}"""

    @Test
    fun comparesVersionsByNumber() {
        assertTrue(UpdateChecker.isNewer("1.0.1", "1.0.0"))
        assertTrue(UpdateChecker.isNewer("1.10.0", "1.9.3"))
        assertTrue(UpdateChecker.isNewer("2.0", "1.9.9"))
        assertTrue(UpdateChecker.isNewer("1.0.1", "1.0.0-debug"))
        assertFalse(UpdateChecker.isNewer("1.0.1", "1.0.1"))
        assertFalse(UpdateChecker.isNewer("1.0", "1.0.0"))
        assertFalse(UpdateChecker.isNewer("1.0.0", "1.0.1"))
        assertFalse(UpdateChecker.isNewer("latest", "1.0.0"))
    }

    @Test
    fun readsRelease() {
        assertEquals(Release("1.2.0", "- New", url, 42, "abc123"), UpdateChecker.parseRelease(release(url)))
        assertNull(UpdateChecker.parseRelease(release(url, digest = "null"))!!.sha256)
    }

    @Test
    fun findsVersionInRedirect() {
        val releases = "https://github.com/shyamjames/tether/releases"
        assertEquals("1.2.0", UpdateChecker.parseVersionFromUrl("$releases/tag/v1.2.0"))
        assertNull(UpdateChecker.parseVersionFromUrl(releases)) // There aren't any releases
        assertNull(UpdateChecker.parseVersionFromUrl("https://example.com/tag/v1.2.0"))
        assertNull(UpdateChecker.parseVersionFromUrl("$releases/tag/v1.2.0/../../x"))
        assertNull(UpdateChecker.parseVersionFromUrl(null))
        assertEquals(url, UpdateChecker.releaseWithoutDetails("1.2.0").apkUrl)
    }

    @Test
    fun ignoresDownloadsFromOtherPlaces() {
        assertNull(UpdateChecker.parseRelease(release("https://example.com/Tether-1.2.0.apk")))
        assertNull(UpdateChecker.parseRelease(release(url.replace("https", "http"))))
    }

    @Test
    fun rejectsUnexpectedAnswers() {
        assertThrows(IOException::class.java) { UpdateChecker.parseRelease("<html>") }
        assertThrows(IOException::class.java) { UpdateChecker.parseRelease("{}") }
    }

    @Test
    fun showsNotesAsPlainText() {
        assertEquals("New\n• Fast and simple", plainNotes("## New\n- **Fast** and [simple](https://example.com)"))
    }
}
