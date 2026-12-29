package com.mavo.app.data

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.ParsePosition
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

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

    private val STATE_ALIASES = mapOf(
        "orissa" to "21",
        "odisha" to "21",
        "uttaranchal" to "05",
        "pondicherry" to "34",
        "puducherry" to "34",
        "jammu and kashmir" to "01",
        "jammu & kashmir" to "01",
        "andaman and nicobar" to "35",
        "andaman & nicobar" to "35",
        "andaman and nicobar islands" to "35",
        "dadra and nagar haveli" to "26",
        "dadra & nagar haveli and daman & diu" to "26",
        "daman and diu" to "25",
        "nct of delhi" to "07",
        "new delhi" to "07",
        "delhi" to "07"
    )

    /** Resolves a state name, alias, or 2-digit GST state code to (canonicalName, stateCode). */
    fun resolveIndianStateInfo(stateOrCode: String): Pair<String, String>? {
        val raw = stateOrCode.trim()
        if (raw.isEmpty()) return null
        val digitsOnly = raw.padStart(2, '0')
        if (raw.all { it.isDigit() } && digitsOnly in STATE_NAME_BY_CODE) {
            return STATE_NAME_BY_CODE.getValue(digitsOnly) to digitsOnly
        }
        val normalized = raw.lowercase(Locale.ENGLISH).replace(Regex("\\s+"), " ")
        INDIAN_STATES.firstOrNull { (name, _) ->
            name.removeSuffix(" (old)").equals(normalized, ignoreCase = true) ||
                    name.equals(normalized, ignoreCase = true)
        }?.let { (name, code) ->
            return name.removeSuffix(" (old)") to code
        }
        STATE_ALIASES[normalized]?.let { code ->
            val name = STATE_NAME_BY_CODE[code] ?: return null
            return name to code
        }
        return null
    }

    /** Formats a non-negative integer string using Indian 3-2-2 grouping (1,00,000). */
    private fun formatIndianIntegerPart(intPart: String): String {
        val len = intPart.length
        if (len <= 3) return intPart
        val prefixLen = len - 3
        val sb = StringBuilder(len + (prefixLen + 1) / 2)
        val firstGroup = if (prefixLen % 2 == 0) 2 else 1
        sb.append(intPart, 0, firstGroup)
        var i = firstGroup
        while (i < prefixLen) {
            sb.append(',').append(intPart, i, i + 2)
            i += 2
        }
        sb.append(',').append(intPart, prefixLen, len)
        return sb.toString()
    }

    fun formatIndianNumber(amount: Double): String {
        if (!amount.isFinite()) return "0.00"
        val rounded = BigDecimal.valueOf(abs(amount)).setScale(2, RoundingMode.HALF_UP)
        val plain = rounded.toPlainString()
        val dotIdx = plain.indexOf('.')
        val intPart = if (dotIdx >= 0) plain.substring(0, dotIdx) else plain
        val fracPart = if (dotIdx >= 0) plain.substring(dotIdx + 1).padEnd(2, '0') else "00"
        val isNegative = amount < 0.0 && rounded.compareTo(BigDecimal.ZERO) != 0
        return (if (isNegative) "-" else "") + formatIndianIntegerPart(intPart) + "." + fracPart
    }

    fun formatIndianCurrency(amount: Double): String {
        if (!amount.isFinite()) return "₹0.00"
        val formatted = formatIndianNumber(amount)
        return if (formatted.startsWith("-")) "-₹${formatted.substring(1)}" else "₹$formatted"
    }

    fun formatQtyCompact(value: Double): String =
        if (value % 1.0 == 0.0) value.toLong().toString()
        else String.format(Locale.ENGLISH, "%.3f", value).trimEnd('0').trimEnd('.')

    // Reused per thread: constructing SimpleDateFormat per call is slow and
    // this is called for every date label on screen.
    private val dateFormatter = ThreadLocal.withInitial {
        SimpleDateFormat("dd/MM/yyyy", Locale.ENGLISH)
    }

    fun formatDate(timestamp: Long): String {
        return dateFormatter.get().format(Date(timestamp))
    }

    fun parseShorthandDate(input: String): Long? {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return null
        val currentYear = Calendar.getInstance().get(Calendar.YEAR)
        val normalized = trimmed.replace(".", "/").replace("-", "/")
        val slashCount = normalized.count { it == '/' }
        val candidates: List<Pair<String, String>> = when (slashCount) {
            1 -> {
                val withYear = "$normalized/$currentYear"
                listOf(
                    "dd/MM/yyyy" to withYear,
                    "d/M/yyyy" to withYear,
                    "MM/dd/yyyy" to withYear,
                    "M/d/yyyy" to withYear
                )
            }

            2 -> buildList {
                if (normalized.substringBefore('/').length == 4) {
                    add("yyyy/MM/dd" to normalized)
                }
                addAll(
                    listOf(
                        "dd/MM/yyyy" to normalized,
                        "d/M/yyyy" to normalized,
                        "dd/MM/yy" to normalized,
                        "d/M/yy" to normalized,
                        "MM/dd/yyyy" to normalized,
                        "M/d/yyyy" to normalized,
                        "M/d/yy" to normalized
                    )
                )
            }

            else -> return null
        }
        for ((pattern, value) in candidates) {
            val sdf = SimpleDateFormat(pattern, Locale.ENGLISH).apply { isLenient = false }
            val pos = ParsePosition(0)
            val date = runCatching { sdf.parse(value, pos) }.getOrNull() ?: continue
            if (pos.index != value.length || pos.errorIndex != -1) continue
            val cal = Calendar.getInstance().apply { time = date }
            if (cal.get(Calendar.YEAR) in 1900..2100) {
                return date.time
            }
        }
        return null
    }

    private const val GSTIN_CHARSET = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ"
    private val GSTIN_REGEX = Regex("^[0-9]{2}[A-Z]{5}[0-9]{4}[A-Z][1-9A-Z]Z[0-9A-Z]$")
    private val PAN_REGEX = Regex("^[A-Z]{5}[0-9]{4}[A-Z]$")
    private val IFSC_REGEX = Regex("^[A-Z]{4}0[A-Z0-9]{6}$")
    private val PIN_REGEX = Regex("^[1-9][0-9]{5}$")
    private val PHONE_REGEX = Regex("^[6-9][0-9]{9}$")
    private val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

    fun computeGstinCheckDigit(first14: String): Char? {
        if (first14.length != 14) return null
        var sum = 0
        for (i in 0 until 14) {
            val codePoint = GSTIN_CHARSET.indexOf(first14[i])
            if (codePoint < 0) return null
            val factor = if (i % 2 == 0) 1 else 2
            val product = codePoint * factor
            sum += (product / 36) + (product % 36)
        }
        val checkCodePoint = (36 - (sum % 36)) % 36
        return GSTIN_CHARSET[checkCodePoint]
    }

    fun isValidGstin(raw: String): Boolean {
        val g = raw.trim().uppercase(Locale.ENGLISH)
        if (!GSTIN_REGEX.matches(g)) return false
        val stateCode = g.substring(0, 2)
        if (stateCode !in STATE_NAME_BY_CODE) return false
        val expectedCheck = computeGstinCheckDigit(g.substring(0, 14)) ?: return false
        return g[14] == expectedCheck
    }

    fun isValidPan(raw: String): Boolean = PAN_REGEX.matches(raw.trim().uppercase(Locale.ENGLISH))
    fun isValidIfsc(raw: String): Boolean = IFSC_REGEX.matches(raw.trim().uppercase(Locale.ENGLISH))
    fun isValidPin(raw: String): Boolean = PIN_REGEX.matches(raw.trim())
    fun isValidPhone(raw: String): Boolean {
        val digits = raw.filter { it.isDigit() }.let { d ->
            if (d.length == 12 && d.startsWith("91")) d.substring(2)
            else if (d.length == 11 && d.startsWith("0")) d.substring(1)
            else d
        }
        return PHONE_REGEX.matches(digits)
    }

    fun isValidEmail(raw: String): Boolean = EMAIL_REGEX.matches(raw.trim())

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
        val endYear =
            if (startYear >= 2099) (startYear + 1).toString() else ((startYear + 1) % 100).toString()
                .padStart(2, '0')
        return "$startYear-$endYear"
    }

    fun startDateFor(code: String): LocalDate {
        val digits = code.trim().takeWhile { it.isDigit() }
        val startYear = digits.takeIf { it.length == 4 }?.toIntOrNull()
            ?: throw IllegalArgumentException("Invalid financial year code: $code")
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
        val input = context.contentResolver.openInputStream(uri) ?: return null
        val mimeType = context.contentResolver.getType(uri) ?: "application/octet-stream"
        val ref = input.use { src ->
            com.mavo.app.data.storage.EncryptedFileVault.store(
                context = context,
                logicalPath = fileName,
                input = src,
                originalName = fileName,
                mimeType = mimeType
            )
        }
        // Index asynchronously into disposable mavo_ops.db without blocking callers.
        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
            com.mavo.app.data.storage.EncryptedFileVault.indexIntoOpsDatabase(
                context = context.applicationContext,
                ref = ref,
                legacyPlaintext = false
            )
        }
        ref.token
    } catch (e: Exception) {
        e.printStackTrace()
        null
    }
}
