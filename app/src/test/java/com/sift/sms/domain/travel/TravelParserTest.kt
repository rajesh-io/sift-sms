package com.sift.sms.domain.travel

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.util.Calendar

class TravelParserTest {

    private val refTime = Calendar.getInstance().apply {
        set(2026, Calendar.DECEMBER, 25, 10, 0, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    @Test
    fun `parses IndiGo flight booking with PNR route date and 24h time`() {
        val body = "Your IndiGo flight 6E-204 from BLR to DEL is confirmed! PNR: X7K9M2. Departs 28 Dec 2026 at 14:30 hrs."
        val reminder = TravelParser.parse(1L, 10L, body, refTime)

        assertThat(reminder).isNotNull()
        assertThat(reminder!!.type).isEqualTo(TravelType.FLIGHT)
        assertThat(reminder.title).isEqualTo("Flight 6E-204")
        assertThat(reminder.pnr).isEqualTo("X7K9M2")
        assertThat(reminder.route).isEqualTo("BLR → DEL")
        assertThat(reminder.departureTimestamp).isNotNull()

        val cal = Calendar.getInstance().apply { timeInMillis = reminder.departureTimestamp!! }
        assertThat(cal.get(Calendar.YEAR)).isEqualTo(2026)
        assertThat(cal.get(Calendar.MONTH)).isEqualTo(Calendar.DECEMBER)
        assertThat(cal.get(Calendar.DAY_OF_MONTH)).isEqualTo(28)
        assertThat(cal.get(Calendar.HOUR_OF_DAY)).isEqualTo(14)
        assertThat(cal.get(Calendar.MINUTE)).isEqualTo(30)
    }

    @Test
    fun `parses IRCTC train confirmation with 10-digit PNR and numeric date`() {
        val body = "IRCTC: Ticket confirmed. PNR:4829130472 Train 12951 Rajdhani Express on 30-12-2026 Dep 16:35 Coach B4 Berth 24."
        val reminder = TravelParser.parse(2L, 11L, body, refTime)

        assertThat(reminder).isNotNull()
        assertThat(reminder!!.type).isEqualTo(TravelType.TRAIN)
        assertThat(reminder.title).isEqualTo("Train 12951")
        assertThat(reminder.pnr).isEqualTo("4829130472")

        val cal = Calendar.getInstance().apply { timeInMillis = reminder.departureTimestamp!! }
        assertThat(cal.get(Calendar.DAY_OF_MONTH)).isEqualTo(30)
        assertThat(cal.get(Calendar.HOUR_OF_DAY)).isEqualTo(16)
        assertThat(cal.get(Calendar.MINUTE)).isEqualTo(35)
    }

    @Test
    fun `parses redBus booking with city route and 12h PM time`() {
        val body = "redBus: Your bus booking is confirmed from Bengaluru to Hyderabad on 2026-12-29 at 9:15 PM. Boarding point: Madiwala."
        val reminder = TravelParser.parse(3L, 12L, body, refTime)

        assertThat(reminder).isNotNull()
        assertThat(reminder!!.type).isEqualTo(TravelType.BUS)
        assertThat(reminder.title).isEqualTo("redBus journey")
        assertThat(reminder.route).isEqualTo("Bengaluru → Hyderabad")

        val cal = Calendar.getInstance().apply { timeInMillis = reminder.departureTimestamp!! }
        assertThat(cal.get(Calendar.YEAR)).isEqualTo(2026)
        assertThat(cal.get(Calendar.MONTH)).isEqualTo(Calendar.DECEMBER)
        assertThat(cal.get(Calendar.DAY_OF_MONTH)).isEqualTo(29)
        assertThat(cal.get(Calendar.HOUR_OF_DAY)).isEqualTo(21)
        assertThat(cal.get(Calendar.MINUTE)).isEqualTo(15)
    }

    @Test
    fun `ignores OTP messages mentioning airline or train`() {
        val body = "482913 is your OTP for IndiGo booking login. Do not share OTP."
        val reminder = TravelParser.parse(4L, 13L, body, refTime)
        assertThat(reminder).isNull()
    }

    @Test
    fun `ignores casual personal message without booking details`() {
        val body = "Hey, are we taking the train tomorrow?"
        val reminder = TravelParser.parse(5L, 14L, body, refTime)
        assertThat(reminder).isNull()
    }
}
