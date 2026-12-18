package com.mavo.app.data

import android.content.Context
import android.net.Uri
import java.io.File
import java.io.FileOutputStream
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Calendar
import java.util.Date
import java.util.Locale

object Utils {

    val INDIAN_STATES = listOf(
        "Jammu & Kashmir" to "01",
        "Himachal Pradesh" to "02",
        "Punjab" to "03",
        "Chandigarh" to "04",
        "Uttarakhand" to "05",
        "Haryana" to "06",
        "Delhi" to "07",
        "Rajasthan" to "08",
        "Uttar Pradesh" to "09",
        "Bihar" to "10",
        "Sikkim" to "11",
        "Arunachal Pradesh" to "12",
        "Nagaland" to "13",
        "Manipur" to "14",
        "Mizoram" to "15",
        "Tripura" to "16",
        "Meghalaya" to "17",
        "Assam" to "18",
        "West Bengal" to "19",
        "Jharkhand" to "20",
        "Odisha" to "21",
        "Chhattisgarh" to "22",
        "Madhya Pradesh" to "23",
        "Gujarat" to "24",
        "Daman & Diu" to "25",
        "Dadra & Nagar Haveli" to "26",
        "Maharashtra" to "27",
        "Andhra Pradesh (old)" to "28",
        "Karnataka" to "29",
        "Goa" to "30",
        "Lakshadweep" to "31",
        "Kerala" to "32",
        "Tamil Nadu" to "33",
        "Puducherry" to "34",
        "Andaman & Nicobar Islands" to "35",
        "Telangana" to "36",
        "Andhra Pradesh" to "37",
        "Ladakh" to "38"
    )

    val STATE_CODE_BY_NAME = INDIAN_STATES.toMap()
    val STATE_NAME_BY_CODE = INDIAN_STATES
        .map { it.second to it.first.removeSuffix(" (old)") }
        .toMap()

    fun formatIndianCurrency(amount: Double): String =
        (if (amount < 0) "-" else "") + "₹" + DecimalFormat("#,##,##0.00").format(Math.abs(amount))

    fun formatIndianNumber(amount: Double): String =
        DecimalFormat("#,##,##0.00").format(amount)

    fun formatQtyCompact(value: Double): String =
        if (value % 1.0 == 0.0) value.toLong().toString() else value.toString()

    fun formatDate(timestamp: Long): String {
        return SimpleDateFormat("dd/MM/yyyy", Locale.ENGLISH).format(Date(timestamp))
    }

    fun parseShorthandDate(input: String): Long? {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return null
        val currentYear = Calendar.getInstance().get(Calendar.YEAR)
        val normalized = trimmed.replace(".", "/").replace("-", "/")
        val yearSuffix = "/$currentYear"
        val tryPatterns: (String) -> Long? = { value ->
            val candidates = listOf(
                "dd/MM/yyyy" to value,
                "d/M/yyyy" to value,
                "dd/MM/yy" to value,
                "M/d/yy" to value,
                "MM/dd/yyyy" to value,
                "M/d/yyyy" to value,
                "dd/MM" to value,
                "d/M" to value,
                "MM/dd" to value,
                "M/d" to value,
                "dd/MM" to value + yearSuffix,
                "d/M" to value + yearSuffix,
                "MM/dd" to value + yearSuffix,
                "M/d" to value + yearSuffix
            )
            var result: Long? = null
            for ((pattern, v) in candidates) {
                val parsed = runCatching {
                    SimpleDateFormat(pattern, Locale.ENGLISH).parse(v)?.time
                }.getOrNull() ?: continue
                val cal = Calendar.getInstance().apply { timeInMillis = parsed }
                val day = cal.get(Calendar.DAY_OF_MONTH)
                val month = cal.get(Calendar.MONTH) + 1
                val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
                if (day in 1..maxDay && month in 1..12) {
                    result = parsed
                    break
                }
            }
            result
        }
        tryPatterns(normalized)?.let { return it }
        return null
    }

}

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

fun copyUriToInternalStorage(
    context: Context,
    uri: Uri,
    fileName: String
): String? {
    return try {
        val dir = File(context.filesDir, "Mavo")
        dir.mkdirs()
        val destFile = File(dir, fileName)
        context.contentResolver
            .openInputStream(uri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            }
        destFile.absolutePath
    } catch (e: Exception) {
        e.printStackTrace()
        null
    }
}
