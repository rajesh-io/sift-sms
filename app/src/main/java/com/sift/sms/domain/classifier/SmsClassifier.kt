package com.sift.sms.domain.classifier

import com.sift.sms.domain.model.SmsCategory

/**
 * Modular local classification contract.
 * Keeps the codebase ready for a future on-device ML classifier without touching callers.
 */
interface SmsClassifier {
    fun classify(
        sender: String,
        body: String,
        isKnownContact: Boolean = false
    ): ClassificationResult
}

data class ClassificationResult(
    val category: SmsCategory,
    val confidence: Float,
    val otpCode: String? = null,
    val isLikelySpam: Boolean = false
)

/**
 * Helper to normalize phone numbers and Indian DLT alphanumeric sender headers.
 */
object SenderNormalizer {
    // Matches Indian DLT sender headers like AD-HDFCBK, VM-SBIINB-S, AX-AMZNIN-P, etc.
    private val dltHeaderRegex = Regex("^[A-Za-z]{2}-([A-Za-z0-9]{3,11})(?:-[A-Za-z])?$")
    private val nonDigitRegex = Regex("[^0-9+]")

    fun isAlphanumericSender(sender: String): Boolean {
        val trimmed = sender.trim()
        if (dltHeaderRegex.matches(trimmed)) return true
        return trimmed.any { it.isLetter() }
    }

    fun extractDltEntity(sender: String): String? {
        val match = dltHeaderRegex.matchEntire(sender.trim()) ?: return null
        return match.groupValues[1].uppercase()
    }

    fun extractDltSuffix(sender: String): String? {
        val trimmed = sender.trim().uppercase()
        val parts = trimmed.split("-")
        return if (parts.size == 3 && parts[2].length == 1) parts[2] else null
    }

    fun normalizeForKey(sender: String): String {
        val trimmed = sender.trim()
        if (isAlphanumericSender(trimmed)) {
            return extractDltEntity(trimmed) ?: trimmed.uppercase()
        }
        val digits = trimmed.replace(Regex("[^0-9]"), "")
        return if (digits.length > 10) digits.takeLast(10) else digits.ifEmpty { trimmed }
    }

    fun normalizePhoneNumber(raw: String): String =
        raw.trim().replace(nonDigitRegex, "")

    /**
     * Returns false for alphanumeric DLT/service sender IDs (e.g. VM-HDFCBK, AX-AMZNIN)
     * and very short automated codes that do not accept SMS replies.
     */
    fun canReplyToSender(sender: String): Boolean {
        val trimmed = sender.trim()
        if (trimmed.isEmpty()) return false
        if (isAlphanumericSender(trimmed)) return false
        val digits = trimmed.replace(Regex("[^0-9]"), "")
        // Standard replyable phone numbers have at least 7 digits; 1-6 digit codes are typically one-way.
        return digits.length >= 7
    }

    private val urlRegex = Regex(
        """\b((?:https?://|www\.)[^\s<>"{}|\\^`\[\]]+)""",
        RegexOption.IGNORE_CASE
    )

    /** Extracts unique clickable/copyable URLs from an SMS body. */
    fun extractLinks(body: String): List<String> =
        urlRegex.findAll(body)
            .map { it.value.trimEnd('.', ',', ';', ':', ')', ']', '>', '!', '?') }
            .filter { it.length > 4 }
            .distinct()
            .toList()
}

/**
 * Deterministic, offline, rule-based SMS classifier tuned for everyday global
 * and Indian SMS patterns (TRAI DLT headers, UPI, NEFT/IMPS, banks, OTPs, promos).
 */
class RuleBasedSmsClassifier : SmsClassifier {

    private val otpKeywordRegex = Regex(
        """\b(otp|one[\s-]?time[\s-]?(?:password|passcode|pin|code)|verification\s+code|verify\s+(?:your\s+)?(?:account|login|mobile|number|identity)|security\s+code|login\s+code|auth(?:entication)?\s+code|secret\s+code|mpin|cvv|2fa|passcode)\b""",
        RegexOption.IGNORE_CASE
    )
    private val otpCodePatterns = listOf(
        // "OTP is 482913", "code: 482913", "OTP - 4829"
        Regex("""(?:otp|code|pin|passcode)\s*(?:is|:|-|for\s+[\w\s]{1,20}\s+is)?\s*([0-9]{4,8})\b""", RegexOption.IGNORE_CASE),
        // "482913 is your OTP / verification code"
        Regex("""\b([0-9]{4,8})\s+is\s+(?:your\s+|the\s+)?(?:otp|one[\s-]?time|verification|security|login|secret|auth)""", RegexOption.IGNORE_CASE),
        // "Use 482913 to verify / login"
        Regex("""\buse\s+([0-9]{4,8})\s+to\s+(?:verify|login|log\s+in|sign\s+in|confirm|complete|authenticate)""", RegexOption.IGNORE_CASE)
    )
    private val doNotShareRegex = Regex(
        """\b(do\s+not\s+share|never\s+share|don't\s+share|valid\s+for\s+\d+\s*(?:min|sec|minute|second)|expires?\s+in\s+\d+)\b""",
        RegexOption.IGNORE_CASE
    )

    private val transactionKeywords = Regex(
        """\b(debited|credited|withdrawn|deposited|txn|transaction|upi|imps|neft|rtgs|a/c|acct|account\s+(?:xx|\*|\d)|avl\s*bal|available\s+balance|bal(?:ance)?\s*(?:is|:|rs|inr|\$|€|£)|emi|bill\s+(?:due|generated|paid)|invoice|statement|refund|cashback\s+credited|payment\s+(?:of|received|successful|failed)|paid\s+(?:rs\.?|inr|₹|\$)|spent\s+(?:on|at)|rs\.?\s*\d|inr\s*\d|₹\s*\d|order\s+(?:confirmed|placed|shipped|delivered|cancelled)|out\s+for\s+delivery|awb|tracking)\b""",
        RegexOption.IGNORE_CASE
    )
    private val financialSenders = setOf(
        "HDFCBK", "HDFC", "ICICIB", "ICICI", "SBIINB", "SBIPSG", "SBIUPI", "CBSSBI",
        "AXISBK", "KOTAKB", "INDUSB", "YESBNK", "PNBSMS", "BOBTXN", "CANBNK", "UNIONB",
        "IDFCFB", "FEDERAL", "RBLBNK", "PAYTM", "PAYTMB", "PHONEPE", "GPAY", "BHIM",
        "AMZPAY", "CRED", "SLICE", "LAZYPAY", "SIMPL", "ZERODH", "GROWW", "UPSTOX",
        "LICIND", "EPFOHO", "UIDAI", "IRCTC", "BESCOM", "TATASK", "AIRTEL", "JIOINF",
        "VODAFO", "VIINDI", "BSNL", "SWIGGY", "ZOMATO", "BLINKT", "ZEPTO", "AMZNIN",
        "FLPKRT", "BLUDRT", "DELHVY", "EKART"
    )

    private val travelBookingRegex = Regex(
        """\b(pnr\s*[:#-]?\s*[a-z0-9]{5,12}|flight\s+(?:no\.?\s*)?(?:6e|ai|uk|qp|sg|ix|g8|ek|qr|ba|lh|\d)|indigo|air\s*india|vistara|akasa|spicejet|irctc|indian\s+railways?|train\s+(?:no\.?\s*)?\d{4,5}|rajdhani|shatabdi|vande\s+bharat|redbus|abhibus|ksrtc|tsrtc|apsrtc|boarding\s+(?:pass|gate|point)|web\s*check[\s-]?in|hotel\s+booking|check[\s-]?in\s+date|booking\s+(?:confirmed|id)\b|makemytrip|goibibo|cleartrip|easemytrip|ixigo|oyo|airbnb|bookmyshow)\b""",
        RegexOption.IGNORE_CASE
    )
    private val promoKeywords = Regex(
        """\b(flat\s+\d+%?\s*off|upto\s+\d+%?\s*off|up\s+to\s+\d+%?\s*off|%\s*off|discount|sale\s+(?:is\s+)?live|mega\s+sale|limited\s+time\s+offer|exclusive\s+offer|special\s+offer|use\s+code|promo\s+code|coupon|shop\s+now|buy\s+now|order\s+now|hurry|last\s+day|flash\s+sale|free\s+delivery|voucher|reward\s+points?\s+expir|unsubscribe|opt\s*out|reply\s+stop|t&c\s+apply|pre[\s-]?approved\s+loan|apply\s+now|instant\s+loan|win\s+cash|jackpot)\b""",
        RegexOption.IGNORE_CASE
    )
    private val spamKeywords = Regex(
        """\b(congratulations!?\s+you\s+(?:have\s+)?won|lottery|claim\s+your\s+prize|urgent:?\s+kyc\s+suspended|account\s+will\s+be\s+blocked\s+today|click\s+here\s+immediately|free\s+gift\s+card|double\s+your\s+money|work\s+from\s+home\s+earn\s+\d)\b""",
        RegexOption.IGNORE_CASE
    )

    override fun classify(
        sender: String,
        body: String,
        isKnownContact: Boolean
    ): ClassificationResult {
        val cleanBody = body.trim()
        val isSpam = !isKnownContact && spamKeywords.containsMatchIn(cleanBody)

        // Known contacts default strongly to Personal unless they explicitly forward an OTP.
        val otpCode = extractOtp(cleanBody)
        if (isKnownContact) {
            return ClassificationResult(
                category = SmsCategory.PERSONAL,
                confidence = 0.95f,
                otpCode = otpCode,
                isLikelySpam = false
            )
        }

        val isAlpha = SenderNormalizer.isAlphanumericSender(sender)
        val dltEntity = SenderNormalizer.extractDltEntity(sender)
        val dltSuffix = SenderNormalizer.extractDltSuffix(sender) // P=Promo, T=Trans, S=Service, G=Govt

        // 1. Strong OTP detection takes priority (e.g. "123456 is your OTP for HDFCBK txn")
        val hasOtpKeyword = otpKeywordRegex.containsMatchIn(cleanBody)
        val hasDoNotShare = doNotShareRegex.containsMatchIn(cleanBody)
        if (otpCode != null && (hasOtpKeyword || hasDoNotShare)) {
            return ClassificationResult(
                category = SmsCategory.OTP,
                confidence = 0.96f,
                otpCode = otpCode,
                isLikelySpam = isSpam
            )
        }

        // 2. Explicit Indian DLT Promotional suffix "-P"
        val hasPromoKeyword = promoKeywords.containsMatchIn(cleanBody)
        if (dltSuffix == "P" && !transactionKeywords.containsMatchIn(cleanBody)) {
            return ClassificationResult(
                category = SmsCategory.PROMOTIONS,
                confidence = 0.92f,
                isLikelySpam = isSpam
            )
        }

        // 2.5. Travel & Booking confirmations (flights, trains, buses, hotels, events)
        val promoScore = countMatches(promoKeywords, cleanBody)
        if (travelBookingRegex.containsMatchIn(cleanBody) && promoScore == 0 && !isSpam && dltSuffix != "P") {
            return ClassificationResult(
                category = SmsCategory.TRAVEL,
                confidence = 0.90f,
                otpCode = otpCode,
                isLikelySpam = false
            )
        }

        // 3. Transaction / banking / billing / order updates
        val txnScore = countMatches(transactionKeywords, cleanBody)
        val isKnownFinancialSender = dltEntity != null && financialSenders.any { dltEntity.contains(it) }

        if (txnScore >= 1 && (txnScore >= promoScore || isKnownFinancialSender) &&
            !(hasPromoKeyword && txnScore == 1 && cleanBody.contains("off", ignoreCase = true))
        ) {
            return ClassificationResult(
                category = SmsCategory.TRANSACTIONS,
                confidence = if (isKnownFinancialSender) 0.93f else 0.82f,
                otpCode = otpCode,
                isLikelySpam = isSpam
            )
        }

        // 4. Promotions
        if (promoScore >= 1 || isSpam) {
            return ClassificationResult(
                category = SmsCategory.PROMOTIONS,
                confidence = if (promoScore >= 2) 0.90f else 0.78f,
                isLikelySpam = isSpam
            )
        }

        // 5. Known transactional/service DLT entity without promo keywords
        if (isKnownFinancialSender || dltSuffix == "T" || dltSuffix == "G") {
            return ClassificationResult(
                category = SmsCategory.TRANSACTIONS,
                confidence = 0.65f,
                otpCode = otpCode,
                isLikelySpam = isSpam
            )
        }

        // 6. Conservative handling for unknown senders:
        // Plain phone numbers are likely Personal; alphanumeric headers are Other.
        return if (!isAlpha) {
            ClassificationResult(
                category = SmsCategory.PERSONAL,
                confidence = 0.60f,
                otpCode = otpCode,
                isLikelySpam = isSpam
            )
        } else {
            ClassificationResult(
                category = SmsCategory.OTHER,
                confidence = 0.55f,
                otpCode = otpCode,
                isLikelySpam = isSpam
            )
        }
    }

    internal fun extractOtp(body: String): String? {
        if (!otpKeywordRegex.containsMatchIn(body) && !doNotShareRegex.containsMatchIn(body)) {
            return null
        }
        for (pattern in otpCodePatterns) {
            val match = pattern.find(body)
            if (match != null) {
                val candidate = match.groupValues[1]
                // Filter out obvious years when short-matched standalone
                if (candidate.length == 4 && candidate.toIntOrNull() in 2020..2035 &&
                    body.contains("year", ignoreCase = true)
                ) {
                    continue
                }
                return candidate
            }
        }
        return null
    }

    private fun countMatches(regex: Regex, text: String): Int =
        regex.findAll(text).take(6).count()
}
