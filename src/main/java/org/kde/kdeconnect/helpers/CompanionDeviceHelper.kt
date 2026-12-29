/*
 * SPDX-FileCopyrightText: 2026 Shyam James
 *
 * SPDX-License-Identifier: GPL-2.0-only OR GPL-3.0-only OR LicenseRef-KDE-Accepted-GPL
 */

package org.kde.kdeconnect.helpers

import android.companion.AssociationInfo
import android.companion.AssociationRequest
import android.companion.BluetoothDeviceFilter
import android.companion.CompanionDeviceManager
import android.content.Context
import android.content.IntentSender
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.core.content.ContextCompat
import androidx.core.content.edit

/**
 * Android 17 and later hide the messages with one-time codes for some hours from the apps that aren't
 * associated with a companion device. The user has to choose the device in a system prompt, which finds it
 * using Bluetooth. Only preinstalled apps can associate the devices that they find themselves.
 */
object CompanionDeviceHelper {
    private const val TAG = "CompanionDeviceHelper"
    private const val PREFERENCES = "companion_devices"
    private const val NO_ID = -1

    /** Whether the system hides one-time codes from us. Any association is enough to avoid it. */
    fun isAssociationMissing(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.CINNAMON_BUN) return false
        return getManager(context)?.myAssociations.isNullOrEmpty()
    }

    /**
     * @param onPrompt called with the system prompt to show to the user
     * @param onFinished called when it was accepted, or if it failed
     */
    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    fun associate(context: Context, deviceId: String, onPrompt: (IntentSender) -> Unit, onFinished: (isAssociated: Boolean) -> Unit) {
        val appContext = context.applicationContext
        val manager = getManager(appContext) ?: return onFinished(false)
        val callback = object : CompanionDeviceManager.Callback() {
            override fun onAssociationPending(intentSender: IntentSender) = onPrompt(intentSender)

            override fun onAssociationCreated(associationInfo: AssociationInfo) {
                getPreferences(appContext).edit { putInt(deviceId, associationInfo.id) }
                onFinished(true)
            }

            override fun onFailure(error: CharSequence?) {
                Log.w(TAG, "Couldn't associate the device: $error")
                onFinished(false)
            }
        }
        val request = AssociationRequest.Builder().addDeviceFilter(BluetoothDeviceFilter.Builder().build()).build()
        try {
            manager.associate(request, ContextCompat.getMainExecutor(appContext), callback)
        } catch (e: RuntimeException) {
            Log.e(TAG, "Couldn't associate the device", e)
            onFinished(false)
        }
    }

    fun disassociate(context: Context, deviceId: String) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        val id = getPreferences(context).getInt(deviceId, NO_ID)
        if (id == NO_ID) return
        getPreferences(context).edit { remove(deviceId) }
        val manager = getManager(context) ?: return
        if (manager.myAssociations.any { it.id == id }) manager.disassociate(id)
    }

    private fun getManager(context: Context): CompanionDeviceManager? =
        if (context.packageManager.hasSystemFeature(PackageManager.FEATURE_COMPANION_DEVICE_SETUP)) {
            context.getSystemService(CompanionDeviceManager::class.java)
        } else null

    private fun getPreferences(context: Context) = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
}
