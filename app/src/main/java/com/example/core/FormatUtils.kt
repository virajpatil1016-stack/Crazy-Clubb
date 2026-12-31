package com.example.core

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

object FormatUtils {
    private val indianLocale = Locale("en", "IN")

    fun formatInr(amount: Long): String {
        val formatter = NumberFormat.getCurrencyInstance(indianLocale)
        formatter.maximumFractionDigits = 0
        return formatter.format(amount)
    }

    fun formatInr(amount: Int): String = formatInr(amount.toLong())

    fun formatDate(epochMs: Long): String {
        if (epochMs <= 0L) return "—"
        return SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH).format(Date(epochMs))
    }

    fun formatDateTime(epochMs: Long): String {
        if (epochMs <= 0L) return "—"
        return SimpleDateFormat("dd MMM, hh:mm a", Locale.ENGLISH).format(Date(epochMs))
    }

    fun todayDateKey(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    fun dateKeyFor(epochMs: Long): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(epochMs))

    fun daysRemaining(expiryEpochMs: Long): Long {
        val diff = expiryEpochMs - System.currentTimeMillis()
        return TimeUnit.MILLISECONDS.toDays(diff)
    }

    fun generateGymCode(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return "CC" + (1..4).map { chars.random() }.joinToString("")
    }

    fun generateReceiptNo(): String {
        val suffix = (1000..9999).random()
        val year = SimpleDateFormat("yy", Locale.US).format(Date())
        return "CC-$year-$suffix"
    }
}
