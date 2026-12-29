/*
 * SPDX-FileCopyrightText: 2026 Shyam James
 *
 * SPDX-License-Identifier: GPL-2.0-only OR GPL-3.0-only OR LicenseRef-KDE-Accepted-GPL
 */

package org.kde.kdeconnect.plugins.sms

/** Finds the one-time code in a message, if there is one. */
internal object SmsOtpCodeDetector {
    private val IGNORE_CASE = setOf(RegexOption.IGNORE_CASE)

    /** 4 to 8 digits, or two groups of 3, that aren't a part of something longer (dates, phone numbers, prices...) */
    private val number = Regex("""(?<![\p{L}\d])(?<!\d[-.,/:+ ])(?:\d{4,8}|\d{3}[- ]\d{3})(?![\p{L}\d])(?![-.,/: ]\d)""")

    /** The dots of these don't end a sentence */
    private val abbreviation = Regex("""\b(rs|no|a/c|ac|acct|ref)\.""", IGNORE_CASE)
    private val sentenceEnd = Regex("""[.!?](?=\s|$)""")

    private const val OTP = """\botp\b|\bone[- ]?time[- ]?(?:password|passcode|code|pin)\b|\bpasscode\b""" +
        """|\b(?:verification|security|authentication|auth|login|log[- ]in|sign[- ]in|confirmation|access|activation|validation)\s+(?:code|pin|password)\b"""
    private val otpLabel = Regex(OTP, IGNORE_CASE)

    /** "Code" can mean many things, so it only counts when nothing says that it's something else */
    private val codeLabel = Regex("""\bcode\b""", IGNORE_CASE)
    private val otherCode = Regex(
        """\b(?:order|promo|promotional|promotion|coupon|discount|gift|voucher|referral|invite|offer|pin|zip|postal|post|area|country|dialling|tracking|booking|product|item|reference|error|branch|store|ifsc|qr|bar|source)\s+code\b""" +
            """|\d\s*%|\boff\b|\bdiscount|\bcoupon|\bvoucher|\bcashback\b|\bcheckout\b|\bsale\b""",
        IGNORE_CASE,
    )

    /** What comes before numbers that are something else */
    private val otherNumber = Regex(
        """(?:[$€£₹¥]|\b(?:rs|inr|usd|eur|gbp|aed|ending(?:\s+(?:in|with))?|a/c|ac|acct|account|card|no|number|txn|transaction|ref|reference|order|invoice|bill|call|dial|contact|helpline|tel|phone|sms|to))[\s:#*-]*$""",
        IGNORE_CASE,
    )
    private val currency = Regex("""^\s*(?:[$€£₹¥%]|(?:rs|inr|usd|eur|gbp|aed)\b)""", IGNORE_CASE)

    private val before = Regex("""(?:\b(?:is|use|using|enter|code|password|pin)|$OTP|[:=)>-])["'\s:=(*-]*$""", IGNORE_CASE)
    private val after = Regex("""^["')*\s]*(?:(?:is|as)\b|(?:-\s*)?(?:$OTP))""", IGNORE_CASE)

    fun findCode(message: String): String? {
        val isOtherCode = otherCode.containsMatchIn(message)
        return message.replace(abbreviation, "$1 ").split(sentenceEnd).firstNotNullOfOrNull { sentence ->
            val hasLabel = otpLabel.containsMatchIn(sentence) || (!isOtherCode && codeLabel.containsMatchIn(sentence))
            if (hasLabel) findCodeInSentence(sentence) else null
        }
    }

    private fun findCodeInSentence(sentence: String): String? {
        val candidates = number.findAll(sentence).map {
            Triple(it.value, sentence.substring(0, it.range.first), sentence.substring(it.range.last + 1))
        }.filter { (_, start, end) -> !otherNumber.containsMatchIn(start) && !currency.containsMatchIn(end) }.toList()
        val code = candidates.firstOrNull { (_, start, _) -> before.containsMatchIn(start) }
            ?: candidates.firstOrNull { (_, _, end) -> after.containsMatchIn(end) }
        return code?.first?.filter { it in '0'..'9' }
    }
}
