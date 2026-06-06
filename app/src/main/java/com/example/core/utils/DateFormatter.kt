package com.example.core.utils

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Utility for formatting transaction and bill dates into user-friendly strings.
 */
object DateFormatter {

    private val apiDateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val friendlyDateFormat = SimpleDateFormat("EEE dd MMM", Locale.US)

    /**
     * Parse date string formatted as "yyyy-MM-dd"
     */
    fun parseDateString(dateStr: String): Date? {
        return try {
            apiDateFormat.parse(dateStr)
        } catch (e: Exception) {
            null
        }
    }

    /**
     * Format Date target to string representation "yyyy-MM-dd"
     */
    fun formatDateString(date: Date): String {
        return apiDateFormat.format(date)
    }

    /**
     * Formats a date string "yyyy-MM-dd" dynamically:
     * - Returns "Today" if date matches current day
     * - Returns "Yesterday" if date matches yesterday
     * - Returns "Mon 26 May" otherwise
     */
    fun formatRelative(dateStr: String): String {
        val parsedDate = parseDateString(dateStr) ?: return dateStr
        val today = Calendar.getInstance()
        val target = Calendar.getInstance().apply { time = parsedDate }

        // Clear time fields for perfect date comparisons
        val cleanToday = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val cleanTarget = Calendar.getInstance().apply {
            time = parsedDate
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        val diffInMillis = cleanToday.timeInMillis - cleanTarget.timeInMillis
        val diffInDays = diffInMillis / (24 * 60 * 60 * 1000)

        return when (diffInDays) {
            0L -> "Today"
            1L -> "Yesterday"
            -1L -> "Tomorrow"
            else -> friendlyDateFormat.format(parsedDate)
        }
    }

    /**
     * Returns a pretty string for due days count, e.g. "in 3 days" or "OVERDUE" or "due today"
     */
    fun formatDaysRemaining(dueDateStr: String): String {
        val parsedDate = parseDateString(dueDateStr) ?: return ""
        val today = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val target = Calendar.getInstance().apply {
            time = parsedDate
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        val diffInMillis = target.timeInMillis - today.timeInMillis
        val diffInDays = diffInMillis / (24 * 60 * 60 * 1000)

        return when {
            diffInDays < 0 -> "OVERDUE"
            diffInDays == 0L -> "Due Today"
            diffInDays == 1L -> "in 1 day"
            else -> "in $diffInDays days"
        }
    }
}
