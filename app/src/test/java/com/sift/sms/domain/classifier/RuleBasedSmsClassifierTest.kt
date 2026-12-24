package com.sift.sms.domain.classifier

import com.google.common.truth.Truth.assertThat
import com.sift.sms.domain.model.SmsCategory
import org.junit.Before
import org.junit.Test

class RuleBasedSmsClassifierTest {

    private lateinit var classifier: RuleBasedSmsClassifier

    @Before
    fun setup() {
        classifier = RuleBasedSmsClassifier()
    }

    @Test
    fun `detects OTP with prefix code format from Indian bank DLT header`() {
        val result = classifier.classify(
            sender = "VM-HDFCBK",
            body = "482913 is your OTP for online transaction of INR 2,450.00 at SWIGGY. Valid for 10 mins. Do not share OTP.",
            isKnownContact = false
        )
        assertThat(result.category).isEqualTo(SmsCategory.OTP)
        assertThat(result.otpCode).isEqualTo("482913")
        assertThat(result.confidence).isGreaterThan(0.9f)
        assertThat(result.isLikelySpam).isFalse()
    }

    @Test
    fun `detects OTP with colon format`() {
        val result = classifier.classify(
            sender = "AD-ICICIB-S",
            body = "Your verification code: 774210. Do not share it with anyone.",
            isKnownContact = false
        )
        assertThat(result.category).isEqualTo(SmsCategory.OTP)
        assertThat(result.otpCode).isEqualTo("774210")
    }

    @Test
    fun `detects 4 digit OTP with Use format`() {
        val result = classifier.classify(
            sender = "AX-ZOMATO",
            body = "Use 9182 to verify your login. Expires in 5 minutes.",
            isKnownContact = false
        )
        assertThat(result.category).isEqualTo(SmsCategory.OTP)
        assertThat(result.otpCode).isEqualTo("9182")
    }

    @Test
    fun `classifies bank debit UPI SMS as Transactions`() {
        val result = classifier.classify(
            sender = "AD-ICICIB",
            body = "Acct XX4821 debited for Rs.1,850.00 on 23-Dec-26; UPI: coffee@okicici. Avl Bal: Rs.42,190.50.",
            isKnownContact = false
        )
        assertThat(result.category).isEqualTo(SmsCategory.TRANSACTIONS)
        assertThat(result.otpCode).isNull()
    }

    @Test
    fun `classifies shipping update as Transactions`() {
        val result = classifier.classify(
            sender = "AX-AMZNIN",
            body = "Your Amazon order #408-1928374 has shipped and is expected to be delivered tomorrow by 8 PM.",
            isKnownContact = false
        )
        assertThat(result.category).isEqualTo(SmsCategory.TRANSACTIONS)
    }

    @Test
    fun `classifies DLT promotional suffix P as Promotions`() {
        val result = classifier.classify(
            sender = "BP-MYNTRA-P",
            body = "Weekend Flash Sale is LIVE! Flat 50% OFF + extra 15% off with code SAVE15. Shop now. T&C apply.",
            isKnownContact = false
        )
        assertThat(result.category).isEqualTo(SmsCategory.PROMOTIONS)
    }

    @Test
    fun `classifies spam lottery message as Promotions and likely spam`() {
        val result = classifier.classify(
            sender = "+919000011111",
            body = "Congratulations! You have won a lottery prize! Claim your prize immediately.",
            isKnownContact = false
        )
        assertThat(result.category).isEqualTo(SmsCategory.PROMOTIONS)
        assertThat(result.isLikelySpam).isTrue()
    }

    @Test
    fun `classifies known contact as Personal even with finance words`() {
        val result = classifier.classify(
            sender = "+919876543210",
            body = "Paid Rs. 500 via UPI for lunch, let me know when you get it!",
            isKnownContact = true
        )
        assertThat(result.category).isEqualTo(SmsCategory.PERSONAL)
    }

    @Test
    fun `unknown phone number with casual text defaults conservatively to Personal`() {
        val result = classifier.classify(
            sender = "+919811223344",
            body = "Hey, are we still on for the meeting tomorrow?",
            isKnownContact = false
        )
        assertThat(result.category).isEqualTo(SmsCategory.PERSONAL)
    }

    @Test
    fun `unknown alphanumeric sender with generic text defaults to Other`() {
        val result = classifier.classify(
            sender = "XY-ABCDEF",
            body = "Your appointment has been rescheduled to Friday afternoon.",
            isKnownContact = false
        )
        assertThat(result.category).isEqualTo(SmsCategory.OTHER)
    }

    @Test
    fun `handles unicode and multilingual text cleanly`() {
        val result = classifier.classify(
            sender = "+919876543210",
            body = "नमस्ते! कल मिलते हैं। ☕",
            isKnownContact = true
        )
        assertThat(result.category).isEqualTo(SmsCategory.PERSONAL)
        assertThat(result.isLikelySpam).isFalse()
    }
}
