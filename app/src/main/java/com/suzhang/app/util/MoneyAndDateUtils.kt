package com.suzhang.app.util

import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

object MoneyUtils {

    /**
     * 将以「分」为单位的整数格式化为保留两位小数的字符串，如 1250L -> "12.50"，120000L -> "1,200.00"
     */
    fun formatCents(cents: Long, hide: Boolean = false, withGrouping: Boolean = true): String {
        if (hide) return "****"
        val negative = cents < 0
        val absVal = abs(cents)
        val yuan = absVal / 100
        val fen = absVal % 100
        val yuanPart = if (withGrouping) {
            String.format(Locale.US, "%,d", yuan)
        } else {
            yuan.toString()
        }
        val sign = if (negative) "-" else ""
        return String.format(Locale.US, "%s%s.%02d", sign, yuanPart, fen)
    }

    /**
     * 将用户输入的金额字符串或简单加减算式（如 "28+6.5-2"）精确求值为「分」(Long)。
     * 若算式非法或结果 <= 0 则返回 0L（或对于平账场景支持 allowZero / allowNegative）。
     */
    fun evaluateExpressionToCents(expr: String, allowZero: Boolean = false): Long? {
        val cleaned = expr.replace(" ", "").replace("￥", "").replace("¥", "").replace(",", "")
        if (cleaned.isEmpty()) return if (allowZero) 0L else null

        return try {
            var total = BigDecimal.ZERO
            var currentSign = 1
            var i = 0
            val sb = StringBuilder()

            fun flushToken() {
                if (sb.isNotEmpty()) {
                    val tokenStr = sb.toString()
                    if (tokenStr != ".") {
                        val value = BigDecimal(tokenStr)
                        total = if (currentSign >= 0) total.add(value) else total.subtract(value)
                    }
                    sb.clear()
                }
            }

            while (i < cleaned.length) {
                val c = cleaned[i]
                when {
                    c == '+' -> {
                        flushToken()
                        currentSign = 1
                    }
                    c == '-' -> {
                        flushToken()
                        currentSign = -1
                    }
                    c.isDigit() || c == '.' -> {
                        sb.append(c)
                    }
                    else -> return null
                }
                i++
            }
            flushToken()

            val centsDecimal = total.multiply(BigDecimal(100)).setScale(0, RoundingMode.HALF_UP)
            val result = centsDecimal.longValueExact()
            if (!allowZero && result <= 0L) null else if (allowZero && result < 0L) null else result
        } catch (_: Exception) {
            null
        }
    }

    fun hasPendingOperator(expr: String): Boolean {
        val trimmed = expr.trim()
        if (trimmed.isEmpty()) return false
        val body = if (trimmed.startsWith("-")) trimmed.drop(1) else trimmed
        return body.contains('+') || body.contains('-')
    }
}

object DateUtils {
    private val zoneId: ZoneId get() = ZoneId.systemDefault()
    private val dayHeaderFormatter = DateTimeFormatter.ofPattern("M月d日", Locale.CHINA)
    private val fullDateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm", Locale.CHINA)
    private val shortDateFormatter = DateTimeFormatter.ofPattern("M月d日", Locale.CHINA)

    fun yearMonthRangeMillis(ym: YearMonth): Pair<Long, Long> {
        val start = ym.atDay(1).atStartOfDay(zoneId).toInstant().toEpochMilli()
        val end = ym.plusMonths(1).atDay(1).atStartOfDay(zoneId).toInstant().toEpochMilli()
        return start to end
    }

    fun toLocalDate(millis: Long): LocalDate {
        return Instant.ofEpochMilli(millis).atZone(zoneId).toLocalDate()
    }

    fun formatDayGroupHeader(date: LocalDate): String {
        val today = LocalDate.now(zoneId)
        val weekDay = when (date.dayOfWeek.value) {
            1 -> "周一"
            2 -> "周二"
            3 -> "周三"
            4 -> "周四"
            5 -> "周五"
            6 -> "周六"
            else -> "周日"
        }
        val prefix = when (date) {
            today -> "今天 · "
            today.minusDays(1) -> "昨天 · "
            else -> ""
        }
        return "$prefix${date.format(dayHeaderFormatter)} $weekDay"
    }

    fun formatFullDateTime(millis: Long): String {
        return Instant.ofEpochMilli(millis).atZone(zoneId).format(fullDateFormatter)
    }

    fun formatShortDateLabel(millis: Long): String {
        val date = toLocalDate(millis)
        val today = LocalDate.now(zoneId)
        return when (date) {
            today -> "今天"
            today.minusDays(1) -> "昨天"
            else -> date.format(shortDateFormatter)
        }
    }

    fun withReplacedDateKeepingTime(currentMillis: Long, newDate: LocalDate): Long {
        val currentZdt = Instant.ofEpochMilli(currentMillis).atZone(zoneId)
        return newDate.atTime(currentZdt.toLocalTime()).atZone(zoneId).toInstant().toEpochMilli()
    }
}
