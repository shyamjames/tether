/*
 * SPDX-FileCopyrightText: 2026 The KDE Connect Team
 *
 * SPDX-License-Identifier: GPL-2.0-only OR GPL-3.0-only OR LicenseRef-KDE-Accepted-GPL
 */
package org.kde.kdeconnect.plugins.sms

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SmsOtpCodeDetectorTest {
    @Test
    fun extractsCodesWithCommonOtpLabels() {
        assertEquals("492731", SmsOtpCodeDetector.findCode("Your ExampleBank verification code is 492731."))
        assertEquals("817204", SmsOtpCodeDetector.findCode("Use 817204 as your one-time password to sign in."))
        assertEquals("7305", SmsOtpCodeDetector.findCode("Your OTP: 7305"))
        assertEquals("183642", SmsOtpCodeDetector.findCode("183642 is your login code."))
        assertEquals("561802", SmsOtpCodeDetector.findCode("561802 is your ExampleBank security code."))
    }

    @Test
    fun ignoresNumbersWithoutOtpContext() {
        assertNull(SmsOtpCodeDetector.findCode("Order 492731 costs $89.99. Call 202-555-0173 on 12/29/2026."))
        assertNull(SmsOtpCodeDetector.findCode("Your order code is 492731 and the total is $89.99."))
        assertNull(SmsOtpCodeDetector.findCode("Your verification code is 123456789."))
    }
}
