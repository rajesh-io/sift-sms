package com.sift.sms.ui.components

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object DateFormatters {

    fun formatConversationTime(timestamp: Long, now: Long = System.currentTimeMillis()): String {
        if (timestamp <= 0L) return ""
        val calNow = Calendar.getInstance().apply { timeInMillis = now }
        val calMsg = Calendar.getInstance().apply { timeInMillis = timestamp }

        val sameDay = calNow.get(Calendar.YEAR) == calMsg.get(Calendar.YEAR) &&
            calNow.get(Calendar.DAY_OF_YEAR) == calMsg.get(Calendar.DAY_OF_YEAR)
        if (sameDay) {
            return SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(timestamp))
        }

        calNow.add(Calendar.DAY_OF_YEAR, -1)
        val yesterday = calNow.get(Calendar.YEAR) == calMsg.get(Calendar.YEAR) &&
            calNow.get(Calendar.DAY_OF_YEAR) == calMsg.get(Calendar.DAY_OF_YEAR)
        if (yesterday) {
            return "Yesterday"
        }

        val diffDays = ((now - timestamp) / (24 * 60 * 60 * 1000L)).coerceAtLeast(0L)
        if (diffDays < 7) {
            return SimpleDateFormat("EEE", Locale.getDefault()).format(Date(timestamp))
        }

        val sameYear = Calendar.getInstance().apply { timeInMillis = now }.get(Calendar.YEAR) ==
            calMsg.get(Calendar.YEAR)
        return if (sameYear) {
            SimpleDateFormat("d MMM", Locale.getDefault()).format(Date(timestamp))
        } else {
            SimpleDateFormat("dd/MM/yy", Locale.getDefault()).format(Date(timestamp))
        }
    }

    fun formatMessageTime(timestamp: Long): String {
        if (timestamp <= 0L) return ""
        return SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(timestamp))
    }

    fun formatDateSeparator(timestamp: Long, now: Long = System.currentTimeMillis()): String {
        val calNow = Calendar.getInstance().apply { timeInMillis = now }
        val calMsg = Calendar.getInstance().apply { timeInMillis = timestamp }

        if (calNow.get(Calendar.YEAR) == calMsg.get(Calendar.YEAR) &&
            calNow.get(Calendar.DAY_OF_YEAR) == calMsg.get(Calendar.DAY_OF_YEAR)
        ) {
            return "Today"
        }

        calNow.add(Calendar.DAY_OF_YEAR, -1)
        if (calNow.get(Calendar.YEAR) == calMsg.get(Calendar.YEAR) &&
            calNow.get(Calendar.DAY_OF_YEAR) == calMsg.get(Calendar.DAY_OF_YEAR)
        ) {
            return "Yesterday"
        }

        val sameYear = Calendar.getInstance().apply { timeInMillis = now }.get(Calendar.YEAR) ==
            calMsg.get(Calendar.YEAR)
        return if (sameYear) {
            SimpleDateFormat("EEE, d MMMM", Locale.getDefault()).format(Date(timestamp))
        } else {
            SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(Date(timestamp))
        }
    }

    fun isSameDay(a: Long, b: Long): Boolean {
        val ca = Calendar.getInstance().apply { timeInMillis = a }
        val cb = Calendar.getInstance().apply { timeInMillis = b }
        return ca.get(Calendar.YEAR) == cb.get(Calendar.YEAR) &&
            ca.get(Calendar.DAY_OF_YEAR) == cb.get(Calendar.DAY_OF_YEAR)
    }

    fun formatFullTimestamp(timestamp: Long): String =
        SimpleDateFormat("d MMM yyyy, h:mm:ss a", Locale.getDefault()).format(Date(timestamp))
}
