/*
 * SPDX-FileCopyrightText: 2026 Shyam James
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

    @Test
    fun findsCodesInRealisticMessages() {
        val messages = listOf(
            "482913 is your OTP for login. Do not share it with anyone.",
            "482913 is the OTP for your transaction of INR 4500.00 at AMAZON.",
            "OTP for login to your account is 482913.",
            "Your OTP is 482913. Valid for 10 minutes.",
            "OTP is 482913 for txn of Rs 2500 on card ending 1234.",
            "OTP for txn of Rs. 2500 on card ending 1234 is 482913.",
            "Your OTP for order 5521 is 482913",
            "Your OTP for the transaction of 2500 is 482913",
            "Dear Customer, use OTP 482913 to complete your payment.",
            "Your One Time Password (OTP) is 482913",
            "One Time Password for your purchase is 482913.",
            "G-482913 is your Google verification code.",
            "482913 is your WhatsApp code",
            "Your WhatsApp code: 482-913",
            "Your verification code: 482 913",
            "Your verification code is: 482913",
            "Your verification code is\n482913",
            "Use code 482913 to verify your account",
            "<#> Your Shop code is 482913\nFA+9qCX9VSu",
            "Your code is 482913\n\n@shop.example #482913",
            "482913 - OTP to login. Call 18001234 if this wasn't you.",
        )
        for (message in messages) assertEquals(message, "482913", SmsOtpCodeDetector.findCode(message))
        assertEquals("4829", SmsOtpCodeDetector.findCode("Your Uber code is 4829. Never share this code."))
    }

    @Test
    fun ignoresOtherNumbers() {
        val messages = listOf(
            "1234567890 is your account security code reference",
            "Never share your OTP. Call 18001234 for help.",
            "Never share your OTP with anyone, call 18001234 for help",
            "Your parcel arrives 2026. Order 482913 shipped.",
            "Rs 4500 debited from a/c 1234 on 30-12-2026",
            "Rs.4500 paid with OTP from card 1234 on 30/12/2026",
            "Your code is 20261230 for 50% off",
            "Use code 482913 at checkout",
            "Your PIN code is 682039",
            "Your OTP expires on 30-12-2026",
            "Lunch at 1830? Order 551203 is ready.",
            "See you at 1830",
            "",
        )
        for (message in messages) assertNull(message, SmsOtpCodeDetector.findCode(message))
    }
}
