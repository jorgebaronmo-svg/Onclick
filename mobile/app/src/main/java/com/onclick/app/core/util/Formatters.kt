package com.onclick.app.core.util

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object Formatters {
    private val colombiaLocale = Locale("es", "CO")

    fun formatCop(amount: Number): String {
        val formatter = NumberFormat.getCurrencyInstance(colombiaLocale).apply {
            maximumFractionDigits = 0
            minimumFractionDigits = 0
        }
        return formatter.format(amount.toLong())
    }

    fun todayIsoDate(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sdf.format(Date())
    }

    fun millisToIsoDate(utcMillis: Long): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return sdf.format(Date(utcMillis))
    }

    fun formatIsoDateReadable(isoDate: String): String {
        return try {
            val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val date = parser.parse(isoDate) ?: return isoDate
            val out = SimpleDateFormat("EEE d 'de' MMM, yyyy", colombiaLocale)
            out.format(date).replaceFirstChar { it.uppercase(colombiaLocale) }
        } catch (_: Exception) {
            isoDate
        }
    }

    fun formatIsoDateTime(isoDateTime: String?): String {
        if (isoDateTime.isNullOrBlank()) return "—"
        val patterns = listOf(
            "yyyy-MM-dd'T'HH:mm:ssXXX",
            "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd'T'HH:mm:ss",
            "yyyy-MM-dd HH:mm:ss"
        )
        for (pattern in patterns) {
            try {
                val parser = SimpleDateFormat(pattern, Locale.US)
                if (pattern.endsWith("'Z'")) {
                    parser.timeZone = TimeZone.getTimeZone("UTC")
                }
                val parsed = parser.parse(isoDateTime)
                if (parsed != null) {
                    val out = SimpleDateFormat("d MMM yyyy · HH:mm", colombiaLocale)
                    return out.format(parsed)
                }
            } catch (_: Exception) {
                // Probar siguiente formato
            }
        }
        return isoDateTime.take(16).replace("T", " ")
    }

    fun todayStartUtcMillis(): Long {
        val local = Calendar.getInstance()
        val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(local.get(Calendar.YEAR), local.get(Calendar.MONTH), local.get(Calendar.DAY_OF_MONTH))
        }
        return utc.timeInMillis
    }

    fun addHoursToSlot(horaInicio: String, duracion: Int): String {
        val hour = horaInicio.substringBefore(":").toIntOrNull() ?: return horaInicio
        val endHour = hour + duracion
        return String.format(Locale.US, "%02d:00", endHour)
    }

    fun formatCountdown(secondsRemaining: Int): String {
        val safe = secondsRemaining.coerceAtLeast(0)
        val minutes = safe / 60
        val seconds = safe % 60
        return String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }
}
