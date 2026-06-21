package com.example.accountbook.recognition

import java.util.regex.Pattern

data class RecognizedExpense(
    val name: String,
    val amount: Double,
    val category: String,
    val date: Long = 0
)

/**
 * Smart recognition engine that parses payment SMS / notification text
 * to extract goods name, amount, and category.
 */
object ExpenseRecognizer {

    // Common Chinese payment keywords
    private val AMOUNT_PATTERN = Pattern.compile(
        """(?:¥|￥|金额[：:]\s*|消费[：:]\s*|支出[：:]\s*|付款[：:]\s*|交易[：:]\s*|扣款[：:]\s*)?(\d+\.?\d{0,2})""".trimIndent()
    )

    // Store / merchant keywords mapped to categories
    private val CATEGORY_KEYWORDS = mapOf(
        "餐饮" to listOf("美团", "饿了么", "麦当劳", "肯德基", "星巴克", "瑞幸", "食堂",
                         "餐厅", "饭店", "火锅", "奶茶", "咖啡", "面包", "外卖", "美食",
                         "cafe", "restaurant", "takeout", "food"),
        "交通" to listOf("滴滴", "出租车", "公交", "地铁", "高铁", "火车", "机票", "加油",
                         "停车场", "高速", "打车", "出行", "共享单车"),
        "购物" to listOf("淘宝", "天猫", "京东", "拼多多", "苏宁", "唯品会", "网购", "电商",
                         "商店", "超市", "便利店", "商场", "mall", "shop", "购买", "下单"),
        "娱乐" to listOf("电影", "游戏", "steam", "腾讯视频", "爱奇艺", "网易云", "bilibili",
                         "抖音", "直播", "打赏", "KTV", "游乐场", "门票"),
        "居住" to listOf("房租", "物业", "水电", "燃气", "暖气", "宽带", "有线电视", "维修"),
        "通讯" to listOf("话费", "流量", "手机费", "中国移动", "中国联通", "中国电信"),
        "医疗" to listOf("医院", "诊所", "药店", "药品", "体检", "牙科", "挂号", "医保"),
        "教育" to listOf("课程", "培训", "学费", "书本", "教材", "考试", "报名"),
        "转账" to listOf("转账", "红包", "微信转账", "支付宝转账", "收款"),
        "服饰" to listOf("服装", "衣服", "鞋子", "包包", "饰品", "穿搭", "优衣库", "zara",
                         "nike", "adidas"),
        "日用" to listOf("日用品", "家居", "洗漱", "清洁", "收纳", "厨房")
    )

    // WeChat / Alipay merchant name extraction patterns (priority ordered)
    private val PAYMENT_MERCHANT_PATTERNS = listOf(
        Regex("""扫二维码付款[-—]\s*给\s*(.+)"""),
        Regex("""付款[-—]\s*给\s*(.+)"""),
        Regex("""转账[-—]\s*给\s*(.+)"""),
        Regex("""收款方[：:]\s*(.+)"""),
        Regex("""商户[：:]\s*(.+)"""),
        Regex("""商品说明[：:]\s*(.+)"""),
        Regex("""对方[：:]\s*(.+)"""),
        Regex("""商品[：:]\s*(.+)"""),
        Regex("""备注[：:]\s*(.+)""")
    )

    fun recognize(text: String): RecognizedExpense? {
        if (text.isBlank()) return null

        val amount = extractAmount(text) ?: return null
        val name = extractName(text, amount)
        val category = classifyCategory(name + text)

        return RecognizedExpense(
            name = name,
            amount = amount,
            category = category
        )
    }

    private fun extractAmount(text: String): Double? {
        val matcher = AMOUNT_PATTERN.matcher(text)
        return if (matcher.find()) {
            try {
                val numStr = matcher.group(1) ?: return null
                val cleaned = numStr.replace(",", "")
                cleaned.toDoubleOrNull()
            } catch (e: NumberFormatException) {
                null
            }
        } else {
            null
        }
    }

    private fun extractName(text: String, amount: Double): String {
        // Try to find merchant or product name before the amount
        val lines = text.split(Regex("[\\n，,。.；;]"))

        for (line in lines) {
            val trimmed = line.trim()
            if (trimmed.contains(amount.toString())) continue

            // Check known keywords
            for ((_, keywords) in CATEGORY_KEYWORDS) {
                for (keyword in keywords) {
                    if (trimmed.contains(keyword, ignoreCase = true)) {
                        return trimmed.take(30)
                    }
                }
            }
        }

        // Try to extract meaningful text: remove numbers, special chars
        val cleaned = text
            .replace(Regex("[¥￥]\\d+\\.?\\d*"), "")
            .replace(Regex("\\d+\\.?\\d{0,2}"), "")
            .replace(Regex("[\\[\\]【】《》（）()（）]"), "")
            .trim()
            .take(30)

        return cleaned.ifBlank { "其他消费" }
    }

    private fun classifyCategory(text: String): String {
        for ((category, keywords) in CATEGORY_KEYWORDS) {
            for (keyword in keywords) {
                if (text.contains(keyword, ignoreCase = true)) {
                    return category
                }
            }
        }
        return "其他"
    }

    /**
     * Pre-defined category list for manual entry
     */
    fun getCategories(): List<String> = listOf(
        "餐饮", "交通", "购物", "娱乐", "居住",
        "通讯", "医疗", "教育", "服饰", "日用", "转账", "其他"
    )

    /**
     * Recognize expense from OCR image text.
     * Image OCR usually produces unstructured multi-line text from payment screenshots.
     */
    fun recognizeFromImage(text: String): RecognizedExpense {
        val lines = text.split("\n").map { it.trim() }.filter { it.isNotBlank() }
        var extractedName = ""
        var extractedAmount = 0.0
        var extractedCategory = "其他"
        var extractedDate = 0L

        // Step 1: Look for labeled transaction time first (most reliable — 交易时间, 支付时间, etc.)
        val labeledTimePatterns = listOf(
            Regex("""交易时间[：:]\s*(.+)"""),
            Regex("""支付时间[：:]\s*(.+)"""),
            Regex("""消费时间[：:]\s*(.+)"""),
            Regex("""创建时间[：:]\s*(.+)"""),
            Regex("""转账时间[：:]\s*(.+)""")
        )
        for (labelPattern in labeledTimePatterns) {
            val match = labelPattern.find(text)
            if (match != null) {
                val dateVal = parseDateFromOcr(match.groupValues[1].trim())
                if (dateVal > 0) {
                    extractedDate = dateVal
                    break
                }
            }
        }

        // Step 2: Scan lines for date patterns, skipping status-bar time (first ~3 lines)
        if (extractedDate == 0L) {
            for ((index, line) in lines.withIndex()) {
                // Skip isolated HH:mm / HH:mm:ss in the first 3 lines (status bar screenshot time)
                val isStatusBarTime = index < 3 &&
                    Regex("""^\s*\d{1,2}[:：]\d{2}([:：]\d{2})?\s*$""").matches(line.trim())
                if (isStatusBarTime) continue

                val datePatterns = listOf(
                    Regex("""(\d{4}[-/年]\d{1,2}[-/月]\d{1,2}[日]?\s*\d{1,2}[:：]\d{2}([:：]\d{2})?)"""),
                    Regex("""(\d{4}[-/.]\d{1,2}[-/.]\d{1,2})"""),
                    Regex("""(\d{1,2}[-/月]\d{1,2}[日]?\s*\d{1,2}[:：]\d{2})"""),
                    Regex("""(\d{2}:\d{2}:\d{2})"""),
                    Regex("""(\d{2}:\d{2})""")
                )
                for (pattern in datePatterns) {
                    val match = pattern.find(line)
                    if (match != null) {
                        val dateVal = parseDateFromOcr(match.groupValues[1])
                        if (dateVal > 0) {
                            extractedDate = dateVal
                            break
                        }
                    }
                }
                if (extractedDate != 0L) break
            }
        }

        // Extract amount - look for ¥ or ￥ followed by numbers
        val amountPatterns = listOf(
            Regex("""[¥￥]\s*(\d+\.?\d{0,2})"""),
            Regex("""合计[：:]\s*(\d+\.?\d{0,2})"""),
            Regex("""总计[：:]\s*(\d+\.?\d{0,2})"""),
            Regex("""金额[：:]\s*(\d+\.?\d{0,2})"""),
            Regex("""应付[：:]\s*(\d+\.?\d{0,2})"""),
            Regex("""实付[：:]\s*(\d+\.?\d{0,2})"""),
            Regex("""(\d+\.\d{2})\s*$""", RegexOption.MULTILINE)
        )
        for (pattern in amountPatterns) {
            val match = pattern.find(text)
            if (match != null) {
                val numStr = match.groupValues[1].replace(",", "")
                val amt = numStr.toDoubleOrNull()
                if (amt != null && amt > 0) {
                    extractedAmount = amt
                    break
                }
            }
        }

        // If no explicit amount pattern found, try the generic extraction
        if (extractedAmount <= 0) {
            val allMatches = Regex("""(\d+\.?\d{0,2})""").findAll(text).toList()
            val amounts = allMatches.mapNotNull { it.groupValues[1].replace(",", "").toDoubleOrNull() }
                .filter { it in 0.01..999999.99 }
            if (amounts.isNotEmpty()) {
                extractedAmount = amounts.max()
            }
        }

        // Extract merchant name — WeChat / Alipay patterns first, then generic fallback
        for (pattern in PAYMENT_MERCHANT_PATTERNS) {
            val match = pattern.find(text)
            if (match != null) {
                val rawName = match.groupValues[1].trim().take(30)
                extractedName = if (rawName.isNotBlank()) rawName else extractedName
                if (extractedName.isNotBlank()) break
            }
        }

        // Generic fallback: first non-empty, non-numeric line
        if (extractedName.isBlank()) {
            for (line in lines) {
                val cleaned = line.replace(Regex("""[\d¥￥.,，。\s:*#]"""), "").trim()
                if (cleaned.length in 2..30 && !cleaned.all { it.isDigit() }) {
                    var isKeyword = false
                    for ((_, keywords) in CATEGORY_KEYWORDS) {
                        if (keywords.any { cleaned.contains(it, ignoreCase = true) }) {
                            isKeyword = true
                            break
                        }
                    }
                    if (!isKeyword) {
                        extractedName = cleaned.take(30)
                        break
                    }
                }
            }
        }
        if (extractedName.isBlank()) {
            for (line in lines) {
                if (line.length in 2..20 && !line.all { it.isDigit() || it in "¥￥., " }) {
                    extractedName = line.take(30)
                    break
                }
            }
        }
        if (extractedName.isBlank()) extractedName = "图片识别消费"

        // Classify category from all text
        extractedCategory = classifyCategory(text + " " + extractedName)
        if (extractedCategory == "其他") {
            for (line in lines) {
                val cat = classifyCategory(line)
                if (cat != "其他") {
                    extractedCategory = cat
                    break
                }
            }
        }

        return RecognizedExpense(
            name = extractedName,
            amount = extractedAmount,
            category = extractedCategory,
            date = extractedDate
        )
    }


    fun parseDateFromOcr(dateStr: String): Long {
        return try {
            // Normalize: Chinese chars, separators, full-width colon
            val cleaned = dateStr
                .replace("年", "-")
                .replace("月", "-")
                .replace("日", " ")
                .replace("/", "-")
                .replace(".", "-")
                .replace("：", ":")
                .trim()

            // Try formats in order: most specific first
            // Use lenient = true explicitly to handle single-digit month/day
            val formats = listOf(
                "yyyy-MM-dd HH:mm:ss",
                "yyyy-MM-dd HH:mm",
                "yyyy-M-d HH:mm:ss",
                "yyyy-M-d HH:mm",
                "yyyy-MM-dd",
                "yyyy-M-d",
                "MM-dd HH:mm:ss",
                "MM-dd HH:mm",
                "M-d HH:mm:ss",
                "M-d HH:mm",
                "MM-dd",
                "M-d"
            )

            for (fmt in formats) {
                try {
                    val sdf = java.text.SimpleDateFormat(fmt, java.util.Locale.getDefault())
                    sdf.timeZone = java.util.TimeZone.getTimeZone("Asia/Shanghai")
                    sdf.isLenient = true  // explicitly lenient for single-digit month/day
                    val pos = java.text.ParsePosition(0)
                    val parsed = sdf.parse(cleaned, pos)
                    // Only accept if the entire string was consumed
                    if (parsed != null && pos.index >= cleaned.length) {
                        // For M-d / MM-dd only, replace 1970 default with current year
                        if (fmt.startsWith("M-d") || fmt.startsWith("MM-dd")) {
                            val cal = java.util.Calendar.getInstance()
                            cal.timeZone = java.util.TimeZone.getTimeZone("Asia/Shanghai")
                            cal.time = parsed
                            val now = java.util.Calendar.getInstance()
                            now.timeZone = java.util.TimeZone.getTimeZone("Asia/Shanghai")
                            cal.set(java.util.Calendar.YEAR, now.get(java.util.Calendar.YEAR))
                            return cal.timeInMillis
                        }
                        return parsed.time
                    }
                } catch (_: Exception) {
                    // try next format
                }
            }

            0L
        } catch (e: Exception) {
            0L
        }
    }
}