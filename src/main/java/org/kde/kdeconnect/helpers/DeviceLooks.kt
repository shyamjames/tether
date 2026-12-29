/*
 * SPDX-FileCopyrightText: 2026 Shyam James
 *
 * SPDX-License-Identifier: GPL-2.0-only OR GPL-3.0-only OR LicenseRef-KDE-Accepted-GPL
 */

package org.kde.kdeconnect.helpers

import android.content.Context
import android.content.SharedPreferences
import androidx.annotation.DrawableRes
import androidx.core.content.edit
import org.kde.kdeconnect_tp.R

/** The logos that can be shown for a device instead of the icon of its type. */
enum class DeviceLogo(val label: String, @get:DrawableRes val iconRes: Int) {
    ARCH("Arch Linux", R.drawable.ic_os_archlinux),
    ENDEAVOUROS("EndeavourOS", R.drawable.ic_os_endeavouros),
    MANJARO("Manjaro", R.drawable.ic_os_manjaro),
    DEBIAN("Debian", R.drawable.ic_os_debian),
    UBUNTU("Ubuntu", R.drawable.ic_os_ubuntu),
    MINT("Linux Mint", R.drawable.ic_os_linuxmint),
    POP_OS("Pop!_OS", R.drawable.ic_os_popos),
    FEDORA("Fedora", R.drawable.ic_os_fedora),
    OPENSUSE("openSUSE", R.drawable.ic_os_opensuse),
    NIXOS("NixOS", R.drawable.ic_os_nixos),
    KALI("Kali Linux", R.drawable.ic_os_kalilinux),
    LINUX("Linux", R.drawable.ic_os_linux),
    WINDOWS("Windows", R.drawable.ic_os_windows11),
    APPLE("Apple", R.drawable.ic_os_apple),
    ANDROID("Android", R.drawable.ic_os_android);
}

/** The nickname and logo that the user picked for other devices. They are only used here, the devices don't know about them. */
object DeviceLooks {
    private const val MAX_NICKNAME_LENGTH = 32

    private fun preferences(context: Context): SharedPreferences = context.getSharedPreferences("device_looks", Context.MODE_PRIVATE)

    fun nickname(context: Context, deviceId: String): String? =
        preferences(context).getString("nickname_$deviceId", null)?.takeIf { it.isNotBlank() }

    fun logo(context: Context, deviceId: String): DeviceLogo? {
        val saved = preferences(context).getString("logo_$deviceId", null) ?: return null
        return DeviceLogo.entries.find { it.name == saved }
    }

    fun save(context: Context, deviceId: String, nickname: String, logo: DeviceLogo?) = preferences(context).edit {
        putString("nickname_$deviceId", nickname.trim().take(MAX_NICKNAME_LENGTH).ifEmpty { null })
        putString("logo_$deviceId", logo?.name)
    }
}
