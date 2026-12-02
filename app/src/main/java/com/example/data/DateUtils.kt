package com.example.data

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object DateUtils {
    private fun isoFormat() = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private fun displayFormat() = SimpleDateFormat("MMM d, yyyy", Locale.US)
    private fun shortDayFormat() = SimpleDateFormat("EEE", Locale.US)
    private fun timeFormat() = SimpleDateFormat("h:mm a", Locale.US)

    fun todayIso(): String = isoFormat().format(Date())

    fun daysAgoIso(daysAgo: Int): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -daysAgo)
        return isoFormat().format(cal.time)
    }

    fun monthsFromNowIso(months: Int): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.MONTH, months)
        return isoFormat().format(cal.time)
    }

    fun daysFromNowIso(days: Int): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, days)
        return isoFormat().format(cal.time)
    }

    fun formatDisplayDate(iso: String): String {
        if (iso.isBlank()) return "Not set"
        return try {
            val parsed = isoFormat().parse(iso)
            if (parsed != null) displayFormat().format(parsed) else iso
        } catch (_: Exception) {
            iso
        }
    }

    fun shortWeekdayLabel(iso: String): String {
        return try {
            val parsed = isoFormat().parse(iso)
            if (parsed != null) shortDayFormat().format(parsed) else iso.takeLast(2)
        } catch (_: Exception) {
            iso.takeLast(2)
        }
    }

    fun daysUntil(iso: String): Long? {
        if (iso.isBlank()) return null
        return try {
            val parsed = isoFormat().parse(iso) ?: return null
            val today = isoFormat().parse(todayIso()) ?: return null
            (parsed.time - today.time) / (1000L * 60L * 60L * 24L)
        } catch (_: Exception) {
            null
        }
    }

    fun isValidIsoDate(iso: String): Boolean {
        if (iso.isBlank()) return true
        return Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(iso.trim())
    }

    fun currentTimeLabel(): String = timeFormat().format(Date())

    fun greetingPrefix(): String {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return when {
            hour < 12 -> "Good morning"
            hour < 17 -> "Good afternoon"
            else -> "Good evening"
        }
    }
}
