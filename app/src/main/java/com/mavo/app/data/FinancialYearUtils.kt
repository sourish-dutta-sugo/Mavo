package com.mavo.app.data

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

object FinancialYearUtils {

    fun currentFinancialYearCode(zoneId: ZoneId = ZoneId.systemDefault()): String =
        financialYearCodeFor(Instant.now().toEpochMilli(), zoneId)

    fun financialYearCodeFor(timestamp: Long, zoneId: ZoneId = ZoneId.systemDefault()): String {
        val date = Instant.ofEpochMilli(timestamp).atZone(zoneId).toLocalDate()
        return financialYearCodeFor(date)
    }

    fun financialYearCodeFor(date: LocalDate): String {
        val startYear = if (date.monthValue >= 4) date.year else date.year - 1
        val endYear = (startYear + 1) % 100
        return "$startYear-${endYear.toString().padStart(2, '0')}"
    }

    fun startDateFor(code: String): LocalDate {
        val startYear = code.takeWhile { it.isDigit() }.toIntOrNull() ?: 2026
        return LocalDate.of(startYear, 4, 1)
    }

    fun endDateFor(code: String): LocalDate = startDateFor(code).plusYears(1).minusDays(1)

    fun startMillisFor(code: String, zoneId: ZoneId = ZoneId.systemDefault()): Long =
        startDateFor(code).atStartOfDay(zoneId).toInstant().toEpochMilli()

    fun endMillisFor(code: String, zoneId: ZoneId = ZoneId.systemDefault()): Long =
        endDateFor(code).plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli() - 1L

    fun nextFinancialYear(code: String): String {
        val nextStart = startDateFor(code).plusYears(1)
        return financialYearCodeFor(nextStart)
    }

    fun previousFinancialYear(code: String): String {
        val previousStart = startDateFor(code).minusYears(1)
        return financialYearCodeFor(previousStart)
    }

    fun buildGeneratedYears(
        centerCode: String = currentFinancialYearCode(),
        previousCount: Int = 1,
        futureCount: Int = 5
    ): List<String> {
        val years = mutableListOf<String>()
        var cursor = centerCode
        repeat(previousCount) {
            cursor = previousFinancialYear(cursor)
        }
        repeat(previousCount + futureCount + 1) {
            years += cursor
            cursor = nextFinancialYear(cursor)
        }
        return years.distinct()
    }

    fun toDisplayLabel(code: String): String {
        val startYear = code.takeWhile { it.isDigit() }.toIntOrNull() ?: return code
        val endYear = startYear + 1
        return "$startYear to $endYear"
    }
}
