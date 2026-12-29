/*
 * SPDX-FileCopyrightText: 2026 Shyam James
 *
 * SPDX-License-Identifier: GPL-2.0-only OR GPL-3.0-only OR LicenseRef-KDE-Accepted-GPL
 */

package org.kde.kdeconnect.plugins.sms

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Handler
import android.os.Looper
import android.provider.Telephony
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.DialogFragment
import org.kde.kdeconnect.NetworkPacket
import org.kde.kdeconnect.helpers.CompanionDeviceHelper
import org.kde.kdeconnect.plugins.Plugin
import org.kde.kdeconnect.plugins.PluginFactory.LoadablePlugin
import org.kde.kdeconnect_tp.R

@LoadablePlugin
class SmsOtpPlugin : Plugin() {
    private val smsReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return

            val message = Telephony.Sms.Intents.getMessagesFromIntent(intent)
                ?.joinToString(separator = "") { it.messageBody.orEmpty() }
                .orEmpty()
            val code = SmsOtpCodeDetector.findCode(message) ?: return

            device.sendPacket(NetworkPacket(PACKET_TYPE_CLIPBOARD).apply {
                set("content", code)
            })
            Handler(Looper.getMainLooper()).post {
                Toast.makeText(context, context.getString(R.string.sms_otp_copied, device.name), Toast.LENGTH_SHORT).show()
            }
        }
    }

    override val displayName: String
        get() = context.getString(R.string.pref_plugin_sms_otp)

    override val description: String
        get() = context.getString(R.string.pref_plugin_sms_otp_desc)

    override val isEnabledByDefault: Boolean = false

    override val requiredPermissions: Array<String> = arrayOf(Manifest.permission.RECEIVE_SMS)

    override fun checkRequiredPermissions(): Boolean =
        super.checkRequiredPermissions() && !CompanionDeviceHelper.isAssociationMissing(context)

    override val permissionExplanationDialog: DialogFragment
        get() {
            val needsAssociation = CompanionDeviceHelper.isAssociationMissing(context)
            return SmsOtpPermissionsDialogFragment.Builder()
                .setDeviceId(device.deviceId)
                .setTitle(displayName)
                .setMessage(if (needsAssociation) R.string.sms_otp_association_explanation else R.string.sms_otp_permission_explanation)
                .setPositiveButton(R.string.ok)
                .setNegativeButton(R.string.cancel)
                .create()
        }

    override fun onDeviceUnpaired(context: Context, deviceId: String) =
        CompanionDeviceHelper.disassociate(context, deviceId)

    override val supportedPacketTypes: Array<String> = emptyArray()

    override val outgoingPacketTypes: Array<String> = arrayOf(PACKET_TYPE_CLIPBOARD)

    override fun onCreate() {
        ContextCompat.registerReceiver(
            context,
            smsReceiver,
            IntentFilter(Telephony.Sms.Intents.SMS_RECEIVED_ACTION),
            ContextCompat.RECEIVER_EXPORTED
        )
    }

    override fun onDestroy() {
        context.unregisterReceiver(smsReceiver)
    }

    companion object {
        private const val PACKET_TYPE_CLIPBOARD = "kdeconnect.clipboard"
    }
}
