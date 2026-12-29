/*
 * SPDX-FileCopyrightText: 2026 The KDE Connect Team
 *
 * SPDX-License-Identifier: GPL-2.0-only OR GPL-3.0-only OR LicenseRef-KDE-Accepted-GPL
 */
package org.kde.kdeconnect.plugins.sms

internal object SmsOtpCodeDetector {
    private val codeBeforeLabel = Regex(
        """(?i)(\d{4,8})\s+(?:(?:is|as)\s+)?(?:your\s+)?(?:[\p{L}\p{N}.-]+\s+){0,2}(?:verification|one[- ]time|security|authentication|auth|login|sign[- ]in|confirmation|access)\s+(?:code|passcode|password)\b"""
    )
    private val labelBeforeCode = Regex(
        """(?i)(?:\b(?:verification|one[- ]time|security|authentication|auth|login|sign[- ]in|confirmation|access)\s+(?:code|passcode|password)\b|\b(?:otp|passcode)\b|\byour\s+code\b)\s*(?:(?:is|as)\s+|[:=]\s*|-?\s*)(\d{4,8})(?!\d)"""
    )

    fun findCode(message: String): String? =
        labelBeforeCode.find(message)?.groupValues?.get(1)
            ?: codeBeforeLabel.find(message)?.groupValues?.get(1)
}
