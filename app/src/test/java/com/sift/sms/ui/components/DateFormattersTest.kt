package com.sift.sms.ui.components

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.util.Calendar

class DateFormattersTest {

    @Test
    fun `isSameDay detects matching and different days`() {
        val cal1 = Calendar.getInstance().apply { set(2026, Calendar.DECEMBER, 24, 10, 0, 0) }
        val cal2 = Calendar.getInstance().apply { set(2026, Calendar.DECEMBER, 24, 22, 30, 0) }
        val cal3 = Calendar.getInstance().apply { set(2026, Calendar.DECEMBER, 23, 22, 30, 0) }

        assertThat(DateFormatters.isSameDay(cal1.timeInMillis, cal2.timeInMillis)).isTrue()
        assertThat(DateFormatters.isSameDay(cal1.timeInMillis, cal3.timeInMillis)).isFalse()
    }

    @Test
    fun `formatDateSeparator returns Today and Yesterday`() {
        val now = Calendar.getInstance().apply { set(2026, Calendar.DECEMBER, 24, 14, 0, 0) }.timeInMillis
        val todayEarlier = now - 2 * 60 * 60 * 1000L
        val yesterday = now - 24 * 60 * 60 * 1000L

        assertThat(DateFormatters.formatDateSeparator(todayEarlier, now)).isEqualTo("Today")
        assertThat(DateFormatters.formatDateSeparator(yesterday, now)).isEqualTo("Yesterday")
    }

    @Test
    fun `formatConversationTime returns Yesterday for previous day`() {
        val now = Calendar.getInstance().apply { set(2026, Calendar.DECEMBER, 24, 14, 0, 0) }.timeInMillis
        val yesterday = now - 24 * 60 * 60 * 1000L
        assertThat(DateFormatters.formatConversationTime(yesterday, now)).isEqualTo("Yesterday")
    }

    @Test
    fun `formatMessageTime uses 12-hour format with AM or PM`() {
        val morning = Calendar.getInstance().apply { set(2026, Calendar.DECEMBER, 24, 9, 5, 0) }.timeInMillis
        val afternoon = Calendar.getInstance().apply { set(2026, Calendar.DECEMBER, 24, 14, 30, 0) }.timeInMillis

        assertThat(DateFormatters.formatMessageTime(morning)).isEqualTo("9:05 AM")
        assertThat(DateFormatters.formatMessageTime(afternoon)).isEqualTo("2:30 PM")
    }
}
