package com.mavo.app.data

data class HsnResult(
    val hsnCode: String,
    val description: String
)

object HsnLookup {
    // Limited offline search hints, not a complete CBIC tariff catalog. Users confirm exact classification.
    private val HSN_KEYWORD_MAP = mapOf(
        "rice" to "1006",
        "wheat" to "1001",
        "flour" to "1101",
        "atta" to "1101",
        "maida" to "1101",
        "sugar" to "1701",
        "salt" to "2501",
        "groundnut oil" to "1508",
        "coconut oil" to "1513",
        "sunflower" to "1512",
        "mustard" to "1514",
        "milk" to "0401",
        "butter" to "0405",
        "ghee" to "0405",
        "cheese" to "0406",
        "paneer" to "0406",
        "curd" to "0403",
        "biscuit" to "1905",
        "bread" to "1905",
        "cake" to "1905",
        "noodle" to "1902",
        "pasta" to "1902",
        "vermicelli" to "1902",
        "coffee" to "0901",
        "tea" to "0902",
        "chocolate" to "1806",
        "candy" to "1704",
        "namkeen" to "2106",
        "chips" to "2106",
        "pickle" to "2001",
        "sauce" to "2103",
        "ketchup" to "2103",
        "jam" to "2007",
        "honey" to "0409",
        "dal" to "0713",
        "pulses" to "0713",
        "spice" to "0910",
        "masala" to "0910",
        "pepper" to "0904",
        "turmeric" to "0910",
        "soap" to "3401",
        "shampoo" to "3305",
        "toothpaste" to "3306",
        "toothbrush" to "9603",
        "detergent" to "3402",
        "perfume" to "3303",
        "cream" to "3304",
        "lotion" to "3304",
        "powder" to "3304",
        "deo" to "3307",
        "medicine" to "3004",
        "tablet" to "3004",
        "syrup" to "3004",
        "capsule" to "3004",
        "cotton" to "5201",
        "fabric" to "5208",
        "cloth" to "5208",
        "shirt" to "6205",
        "trouser" to "6203",
        "saree" to "5208",
        "kurta" to "6211",
        "shoe" to "6403",
        "sandal" to "6402",
        "chappal" to "6402",
        "bag" to "4202",
        "box" to "4819",
        "bottle" to "3923",
        "plastic" to "3923",
        "paper" to "4802",
        "notebook" to "4820",
        "pen" to "9608",
        "pencil" to "9609",
        "book" to "4901",
        "mobile" to "8517",
        "phone" to "8517",
        "charger" to "8507",
        "earphone" to "8518",
        "cable" to "8544",
        "laptop" to "8471",
        "computer" to "8471",
        "printer" to "8443",
        "fan" to "8414",
        "bulb" to "8539",
        "led" to "8539",
        "wire" to "8544",
        "switch" to "8536",
        "battery" to "8506",
        "motor" to "8501",
        "pump" to "8413",
        "pipe" to "3917",
        "cement" to "2523",
        "brick" to "6901",
        "paint" to "3208",
        "furniture" to "9403",
        "chair" to "9401",
        "table" to "9403",
        "wood" to "4407",
        "steel" to "7208",
        "iron" to "7209",
        "aluminium" to "7606",
        "tyre" to "4011",
        "tube" to "4013",
        "car" to "8703",
        "bicycle" to "8712",
        "tractor" to "8701",
        "gold" to "7108",
        "silver" to "7106",
        "coal" to "2701",
        "petrol" to "2710",
        "diesel" to "2710",
        "lpg" to "2711",
        "fertilizer" to "3102",
        "seed" to "1209",
        "vegetable" to "0709",
        "potato" to "0701",
        "onion" to "0703",
        "tomato" to "0702",
        "banana" to "0803",
        "mango" to "0804",
        "fish" to "0302",
        "chicken" to "0207",
        "meat" to "0201",
        "egg" to "0407",
        "pizza box" to "4819",
        "pizza" to "1905",
        "paper cup" to "4823",
        "plastic container" to "3923",
        "carry bag" to "3923",
        "glass" to "7013",
        "ceramic" to "6911",
        "rubber" to "4016",
        "foam" to "3921",
        "mattress" to "9404",
        "blanket" to "6301",
        "towel" to "6302",
        "curtain" to "6303"
    )

    fun search(keyword: String): List<HsnResult> {
        if (keyword.isBlank()) return emptyList()
        val q = keyword.lowercase().trim()
        return HSN_KEYWORD_MAP.entries
            .filter { (key, _) -> key.contains(q) || q.contains(key) }
            .distinctBy { it.value }
            .take(5)
            .map { (key, code) ->
                HsnResult(
                    hsnCode = code,
                    description = key.replaceFirstChar { it.uppercase() }
                )
            }
    }

}

/**
 * GST services accounting codes (SAC, chapter 99), mirroring [HsnLookup]
 * for goods. Codes are the 6-digit SACs from the GST rate schedule
 * (Notification 11/2017-CT(R) headings 9971–9997); services businesses use
 * these in place of HSN codes on invoices.
 */
object SacLookup {
    // Codes verified against the CBIC GST services classification (chapter 99)
    // list at learn.cspratik.com/docs/other-resources/sac-codes-gst/ (2026-12-30).
    private val SAC_KEYWORD_MAP = mapOf(
        "accounting" to "998222",
        "bookkeeping" to "998222",
        "auditing" to "998221",
        "audit" to "998221",
        "payroll" to "998223",
        "tax consulting" to "998231",
        "taxation" to "998231",
        "tax filing" to "998232",
        "legal" to "998212",
        "advocate" to "998212",
        "lawyer" to "998212",
        "consulting" to "998311",
        "management consulting" to "998311",
        "business consulting" to "998312",
        "public relations" to "998312",
        "it consulting" to "998313",
        "software service" to "998313",
        "software development" to "998314",
        "software" to "998314",
        "website hosting" to "998315",
        "hosting" to "998315",
        "website" to "998315",
        "network management" to "998316",
        "data processing" to "998319",
        "advertising" to "998361",
        "marketing" to "998361",
        "market research" to "998371",
        "design" to "998391",
        "interior design" to "998391",
        "fashion design" to "998391",
        "architecture" to "998321",
        "engineering" to "998338",
        "technical testing" to "998346",
        "research" to "998130",
        "rental of machinery" to "997319",
        "machinery rental" to "997319",
        "equipment rental" to "997319",
        "leasing" to "997319",
        "office equipment rental" to "997314",
        "computer rental" to "997315",
        "vehicle rental" to "996601",
        "car rental" to "996601",
        "rent" to "997212",
        "property rental" to "997212",
        "transport" to "996511",
        "goods transport" to "996511",
        "courier" to "996812",
        "cargo handling" to "996719",
        "logistics" to "996719",
        "warehousing" to "996729",
        "storage" to "996729",
        "construction" to "995411",
        "building construction" to "995411",
        "contractor" to "995411",
        "maintenance" to "998717",
        "repair" to "998729",
        "computer repair" to "998713",
        "installation" to "998732",
        "cleaning" to "998533",
        "disinfecting" to "998531",
        "security" to "998525",
        "guard services" to "998525",
        "manpower supply" to "998513",
        "staffing" to "998513",
        "contract staffing" to "998513",
        "placement" to "998512",
        "training" to "999294",
        "coaching" to "999293",
        "education" to "999294",
        "tuition" to "999294",
        "healthcare" to "999312",
        "medical" to "999312",
        "doctor" to "999312",
        "hospital" to "999311",
        "restaurant" to "996331",
        "catering" to "996334",
        "hotel" to "996311",
        "taxi" to "996412",
        "travel" to "998555",
        "tour operator" to "998555",
        "insurance" to "997132",
        "commission agent" to "996111",
        "wholesale commission" to "996111",
        "retail commission" to "996211",
        "franchise" to "997336",
        "royalty" to "997336",
        "telecom" to "998413",
        "mobile telecom" to "998413",
        "internet service" to "998422",
        "internet access" to "998422",
        "photography" to "998387",
        "event photography" to "998383",
        "translation" to "998395",
        "packaging services" to "998540",
        "travel arrangement" to "998559",
        "office administrative" to "998594",
        "event organisation" to "998596"
    )

    fun search(keyword: String): List<HsnResult> {
        if (keyword.isBlank()) return emptyList()
        val q = keyword.lowercase().trim()
        val byKeyword =
            SAC_KEYWORD_MAP.entries.filter { (key, _) -> key.contains(q) || q.contains(key) }
        val byCodeDigits = if (q.any { it.isDigit() }) {
            SAC_KEYWORD_MAP.entries.filter { (_, code) -> code.contains(q.filter(Char::isDigit)) }
        } else emptyList()
        return (byKeyword + byCodeDigits)
            .distinctBy { it.value }
            .take(5)
            .map { (key, code) ->
                HsnResult(
                    hsnCode = code,
                    description = key.replaceFirstChar { it.uppercase() })
            }
    }
}

/** HSN codes are 4/6/8 digits; SAC codes (chapter 99) are exactly 6. */
fun isValidCodeDigits(
    code: String,
    isService: Boolean,
    previousFyAggregateTurnover: Double = 0.0
): Boolean {
    val digits = code.filter(Char::isDigit)
    return digits.length == code.length && if (isService) digits.length == 6
    else digits.length in if (previousFyAggregateTurnover > 50_000_000.0) setOf(6, 8) else setOf(
        4,
        6,
        8
    )
}

fun filterDecimalInput(input: String): String {
    val cleaned = input.filter { it.isDigit() || it == '.' }
    val dotCount = cleaned.count { it == '.' }
    return if (dotCount > 1) {
        val firstDot = cleaned.indexOf('.')
        cleaned.filterIndexed { index, c ->
            c != '.' || index == firstDot
        }
    } else {
        cleaned
    }
}

fun filterHsnInput(input: String): String = input.filter { it.isDigit() }

