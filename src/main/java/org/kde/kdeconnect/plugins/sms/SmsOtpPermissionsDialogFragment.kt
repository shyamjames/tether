/*
 * SPDX-FileCopyrightText: 2026 Shyam James
 *
 * SPDX-License-Identifier: GPL-2.0-only OR GPL-3.0-only OR LicenseRef-KDE-Accepted-GPL
 */

package org.kde.kdeconnect.plugins.sms

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import org.kde.kdeconnect.KdeConnect
import org.kde.kdeconnect.helpers.CompanionDeviceHelper
import org.kde.kdeconnect.ui.AlertDialogFragment
import org.kde.kdeconnect_tp.R

/** Asks for the SMS permission and, if the system needs it, to associate the device. */
class SmsOtpPermissionsDialogFragment : AlertDialogFragment() {

    // Like in PermissionsAlertDialogFragment, the dialog stays open until the results arrive
    private val permissionLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
        if (isGranted) associateIfNeeded() else dismiss()
    }

    private val associationLauncher = registerForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { dismiss() }

    private var launched = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        callback = object : Callback() {
            override fun onPositiveButtonClicked(): Boolean {
                if (launched) return false
                launched = true
                val permission = Manifest.permission.RECEIVE_SMS
                if (ContextCompat.checkSelfPermission(requireContext(), permission) == PackageManager.PERMISSION_GRANTED) {
                    associateIfNeeded()
                } else {
                    permissionLauncher.launch(permission)
                }
                return false
            }
        }
    }

    private fun associateIfNeeded() {
        val context = requireContext().applicationContext
        val device = KdeConnect.getInstance().getDevice(requireArguments().getString(KEY_DEVICE_ID))
        if (device == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            !CompanionDeviceHelper.isAssociationMissing(context)
        ) {
            KdeConnect.getInstance().reloadAllDevicePlugins()
            dismiss()
            return
        }
        CompanionDeviceHelper.associate(
            context, device.deviceId,
            onPrompt = { if (isAdded && !isStateSaved) associationLauncher.launch(IntentSenderRequest.Builder(it).build()) },
            onFinished = { isAssociated ->
                if (isAssociated) {
                    KdeConnect.getInstance().reloadAllDevicePlugins()
                } else {
                    // Also happens when the user rejects it
                    Toast.makeText(context, R.string.sms_otp_association_failed, Toast.LENGTH_LONG).show()
                    if (isAdded) dismissAllowingStateLoss()
                }
            },
        )
    }

    class Builder : AbstractBuilder<Builder, SmsOtpPermissionsDialogFragment>() {
        override fun getThis(): Builder = this

        fun setDeviceId(deviceId: String): Builder {
            args.putString(KEY_DEVICE_ID, deviceId)
            return getThis()
        }

        override fun createFragment() = SmsOtpPermissionsDialogFragment()
    }

    companion object {
        private const val KEY_DEVICE_ID = "DeviceId"
    }
}
