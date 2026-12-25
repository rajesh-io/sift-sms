package com.sift.sms.domain.travel

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

enum class TravelType(val label: String) {
    FLIGHT("Flight"),
    TRAIN("Train"),
    BUS("Bus")
}

data class TravelReminder(
    val messageId: Long,
    val threadId: Long,
    val type: TravelType,
    val title: String,
    val route: String?,
    val pnr: String?,
    val departureTimestamp: Long?,
    val rawSnippet: String,
    val messageTimestamp: Long
)

/**
 * Deterministic, offline parser for flight, train, and bus booking confirmation SMS.
 * Tuned for Indian (IndiGo, Air India, IRCTC, RedBus, AbhiBus, KSRTC) and global formats.
 */
object TravelParser {

    private val flightKeywords = Regex(
        """\b(flight|indigo|air\s*india|vistara|akasa|spicejet|emirates|qatar\s*airways|boarding\s+pass|boarding\s+gate|web\s*check[\s-]?in|terminal\s+\d|airline)\b""",
        RegexOption.IGNORE_CASE
    )
    private val flightCodeRegex = Regex("""\b(6E|AI|UK|QP|SG|IX|G8|EK|QR|BA|LH)[\s-]?(\d{2,4})\b""")

    private val trainKeywords = Regex(
        """\b(irctc|indian\s+railways?|train\s+(?:no\.?\s*)?\d{4,5}|pnr\s*[:#-]?\s*\d{10}|coach\s+[a-z]\d|berth|rajdhani|shatabdi|vande\s+bharat|duronto|express)\b""",
        RegexOption.IGNORE_CASE
    )
    private val trainNumberRegex = Regex("""\b(?:train(?:\s+no\.?)?\s*[:#-]?\s*)(\d{4,5})\b""", RegexOption.IGNORE_CASE)

    private val busKeywords = Regex(
        """\b(redbus|abhibus|ksrtc|tsrtc|apsrtc|msrtc|gsrtc|vrl\s+travels|orange\s+tours|boarding\s+point|dropping\s+point|bus\s+(?:ticket|booking|no|number|confirmed)|sleeper\s+bus)\b""",
        RegexOption.IGNORE_CASE
    )

    private val pnrRegex = Regex(
        """\bPNR\s*(?:NO\.?|NUMBER|:|#|-|\s)\s*([A-Z0-9]{5,12})\b""",
        RegexOption.IGNORE_CASE
    )
    private val bookingConfirmationRegex = Regex(
        """\b(confirmed|booked|booking|ticket|pnr|boarding|departure|dep\s*:|journey|itinerary|e-?ticket|reserved)\b""",
        RegexOption.IGNORE_CASE
    )

    // Route patterns: "BLR to DEL", "BLR-DEL", "Bengaluru - Hyderabad", "NDLS → BCT"
    private val airportRouteRegex = Regex("""\b([A-Z]{3})\s*(?:to|-|->|→)\s*([A-Z]{3})\b""")
    private val cityRouteRegex = Regex(
        """\bfrom\s+([A-Za-z][A-Za-z\s]{2,18}?)\s+to\s+([A-Za-z][A-Za-z\s]{2,18}?)(?:\s+on|\s+at|[.,;\n]|$)""",
        RegexOption.IGNORE_CASE
    )

    // Date patterns
    private val dateTextMonthRegex = Regex(
        """\b(\d{1,2})[\s/-](Jan|Feb|Mar|Apr|May|Jun|Jul|Aug|Sep|Sept|Oct|Nov|Dec)[a-z]*(?:[\s,/-]+(\d{2,4}))?\b""",
        RegexOption.IGNORE_CASE
    )
    private val dateNumericRegex = Regex("""\b(\d{1,2})[/-](\d{1,2})[/-](\d{2,4})\b""")
    private val dateIsoRegex = Regex("""\b(\d{4})-(\d{2})-(\d{2})\b""")

    // Time patterns: "14:30", "14:30 hrs", "2:30 PM", "06:15AM"
    private val time12Regex = Regex("""\b(1[0-2]|0?[1-9]):([0-5]\d)\s*(AM|PM)\b""", RegexOption.IGNORE_CASE)
    private val time24Regex = Regex("""\b([01]?\d|2[0-3]):([0-5]\d)(?:\s*hrs?)?\b""", RegexOption.IGNORE_CASE)

    // Ignore obvious OTP / promotional / cancelled-without-booking messages
    private val otpExcludeRegex = Regex("""\b(is your otp|one[\s-]?time password|verification code)\b""", RegexOption.IGNORE_CASE)

    fun parse(
        messageId: Long,
        threadId: Long,
        body: String,
        messageTimestamp: Long
    ): TravelReminder? {
        val text = body.trim()
        if (text.length < 15) return null
        if (otpExcludeRegex.containsMatchIn(text)) return null
        if (!bookingConfirmationRegex.containsMatchIn(text)) return null

        val type = when {
            flightKeywords.containsMatchIn(text) || flightCodeRegex.containsMatchIn(text) -> TravelType.FLIGHT
            trainKeywords.containsMatchIn(text) -> TravelType.TRAIN
            busKeywords.containsMatchIn(text) -> TravelType.BUS
            else -> return null
        }

        val pnr = pnrRegex.find(text)?.groupValues?.get(1)?.uppercase()
        val route = extractRoute(text)
        val title = buildTitle(type, text)
        val departure = extractDepartureTimestamp(text, messageTimestamp)

        // Require at least a PNR, route, or parsed date to reduce false positives
        if (pnr == null && route == null && departure == null) return null

        return TravelReminder(
            messageId = messageId,
            threadId = threadId,
            type = type,
            title = title,
            route = route,
            pnr = pnr,
            departureTimestamp = departure,
            rawSnippet = text.replace('\n', ' ').take(160),
            messageTimestamp = messageTimestamp
        )
    }

    private fun buildTitle(type: TravelType, text: String): String = when (type) {
        TravelType.FLIGHT -> {
            val code = flightCodeRegex.find(text)?.let { "${it.groupValues[1]}-${it.groupValues[2]}" }
            if (code != null) "Flight $code" else "Flight booking"
        }
        TravelType.TRAIN -> {
            val num = trainNumberRegex.find(text)?.groupValues?.get(1)
            if (num != null) "Train $num" else "Train booking"
        }
        TravelType.BUS -> {
            when {
                text.contains("redbus", ignoreCase = true) -> "redBus journey"
                text.contains("abhibus", ignoreCase = true) -> "AbhiBus journey"
                text.contains("ksrtc", ignoreCase = true) -> "KSRTC bus"
                text.contains("vrl", ignoreCase = true) -> "VRL bus"
                else -> "Bus journey"
            }
        }
    }

    private fun extractRoute(text: String): String? {
        cityRouteRegex.find(text)?.let { m ->
            val from = m.groupValues[1].trim().replaceFirstChar { it.uppercase() }
            val to = m.groupValues[2].trim().replaceFirstChar { it.uppercase() }
            return "$from → $to"
        }
        airportRouteRegex.find(text)?.let { m ->
            val from = m.groupValues[1]
            val to = m.groupValues[2]
            if (from != to && from !in setOf("PNR", "INR", "OTP", "DEP", "ARR", "ETA", "STD")) {
                return "$from → $to"
            }
        }
        return null
    }

    internal fun extractDepartureTimestamp(text: String, referenceTimestamp: Long): Long? {
        val refCal = Calendar.getInstance().apply { timeInMillis = referenceTimestamp }
        var year: Int? = null
        var month: Int? = null // 0-indexed
        var day: Int? = null

        dateIsoRegex.find(text)?.let { m ->
            year = m.groupValues[1].toIntOrNull()
            month = m.groupValues[2].toIntOrNull()?.minus(1)
            day = m.groupValues[3].toIntOrNull()
        }

        if (day == null) {
            dateTextMonthRegex.find(text)?.let { m ->
                day = m.groupValues[1].toIntOrNull()
                month = parseMonth(m.groupValues[2])
                val yRaw = m.groupValues[3]
                year = when {
                    yRaw.length == 4 -> yRaw.toIntOrNull()
                    yRaw.length == 2 -> 2000 + (yRaw.toIntOrNull() ?: 0)
                    else -> refCal.get(Calendar.YEAR)
                }
            }
        }

        if (day == null) {
            dateNumericRegex.find(text)?.let { m ->
                val d = m.groupValues[1].toIntOrNull()
                val mo = m.groupValues[2].toIntOrNull()?.minus(1)
                val yRaw = m.groupValues[3]
                val y = if (yRaw.length == 2) 2000 + (yRaw.toIntOrNull() ?: 0) else yRaw.toIntOrNull()
                if (d != null && d in 1..31 && mo != null && mo in 0..11 && y != null) {
                    day = d
                    month = mo
                    year = y
                }
            }
        }

        if (day == null || month == null || year == null) return null

        var hour = 9
        var minute = 0

        val m12 = time12Regex.find(text)
        if (m12 != null) {
            var h = m12.groupValues[1].toInt()
            minute = m12.groupValues[2].toInt()
            val isPm = m12.groupValues[3].equals("PM", ignoreCase = true)
            if (isPm && h < 12) h += 12
            if (!isPm && h == 12) h = 0
            hour = h
        } else {
            val m24 = time24Regex.find(text)
            if (m24 != null) {
                hour = m24.groupValues[1].toInt()
                minute = m24.groupValues[2].toInt()
            }
        }

        return runCatching {
            Calendar.getInstance().apply {
                set(year!!, month!!, day!!, hour, minute, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
        }.getOrNull()
    }

    private fun parseMonth(token: String): Int? = when (token.lowercase(Locale.US).take(3)) {
        "jan" -> Calendar.JANUARY
        "feb" -> Calendar.FEBRUARY
        "mar" -> Calendar.MARCH
        "apr" -> Calendar.APRIL
        "may" -> Calendar.MAY
        "jun" -> Calendar.JUNE
        "jul" -> Calendar.JULY
        "aug" -> Calendar.AUGUST
        "sep" -> Calendar.SEPTEMBER
        "oct" -> Calendar.OCTOBER
        "nov" -> Calendar.NOVEMBER
        "dec" -> Calendar.DECEMBER
        else -> null
    }

    fun formatDeparture(timestamp: Long): String =
        SimpleDateFormat("EEE, d MMM yyyy · h:mm a", Locale.getDefault()).format(timestamp)
}
