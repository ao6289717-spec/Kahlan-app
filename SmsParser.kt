package com.example.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.regex.Pattern

data class ParsedSmsResult(
    val amount: Double,
    val currency: String, // "YER", "SAR", "USD"
    val currencySymbolArabic: String,
    val sourceName: String,
    val senderAddress: String,
    val rawBody: String,
    val referenceNumber: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

object SmsParser {

    private val amountRegexPatterns = listOf(
        // "مبلغ 50,000 ر.ي" or "بمبلغ 50000 ريال" or "50000 YR"
        Pattern.compile("""(?:مبلغ|بمبلغ|قيمة|تحويل|إيداع)?\s*([\d,]+(?:\.\d+)?)\s*(?:ر\.ي|YER|YR|ريال\s*يمني|ريال)""", Pattern.CASE_INSENSITIVE),
        // "مبلغ 200 ر.س" or "200 SAR" or "200 ريال سعودي"
        Pattern.compile("""(?:مبلغ|بمبلغ|قيمة|تحويل|إيداع)?\s*([\d,]+(?:\.\d+)?)\s*(?:ر\.س|SAR|SR|سعودي|ريال\s*سعودي)""", Pattern.CASE_INSENSITIVE),
        // "$150" or "150 $" or "150 USD" or "150 دولار"
        Pattern.compile("""(?:\$|USD|دولار)\s*([\d,]+(?:\.\d+)?)|([\d,]+(?:\.\d+)?)\s*(?:\$|USD|دولار)""", Pattern.CASE_INSENSITIVE),
        // Fallback generic number after words
        Pattern.compile("""(?:مبلغ|قيمة|إيداع|المبلغ)\s*:?\s*([\d,]+(?:\.\d+)?)""", Pattern.CASE_INSENSITIVE)
    )

    private val refRegex = Pattern.compile("""(?:مرجع|المرجع|رقم\s*العملية|حوالة\s*رقم|الرقم\s*المرجعي|Ref)\s*:?\s*([A-Za-z0-9_-]+)""", Pattern.CASE_INSENSITIVE)

    fun parse(sender: String, messageBody: String): ParsedSmsResult {
        var extractedAmount = 0.0
        var detectedCurrency = "YER"
        var currencySymbol = "ر.ي"

        val cleanBody = messageBody.replace("\n", " ").trim()

        // 1. Check for SAR
        if (cleanBody.contains("ر.س") || cleanBody.contains("SAR") || cleanBody.contains("سعودي")) {
            detectedCurrency = "SAR"
            currencySymbol = "ر.س"
        } else if (cleanBody.contains("$") || cleanBody.contains("USD") || cleanBody.contains("دولار")) {
            detectedCurrency = "USD"
            currencySymbol = "$"
        } else {
            detectedCurrency = "YER"
            currencySymbol = "ر.ي"
        }

        // Match amounts
        for (pattern in amountRegexPatterns) {
            val matcher = pattern.matcher(cleanBody)
            if (matcher.find()) {
                val match1 = matcher.group(1)?.replace(",", "")
                val match2 = if (matcher.groupCount() >= 2) matcher.group(2)?.replace(",", "") else null
                val numStr = match1 ?: match2
                val parsed = numStr?.toDoubleOrNull()
                if (parsed != null && parsed > 0) {
                    extractedAmount = parsed
                    break
                }
            }
        }

        // Extract reference number if available
        val refMatcher = refRegex.matcher(cleanBody)
        val ref = if (refMatcher.find()) refMatcher.group(1) ?: "" else ""

        // Detect known entity name from sender or body
        val detectedSource = detectSourceName(sender, cleanBody)

        return ParsedSmsResult(
            amount = extractedAmount,
            currency = detectedCurrency,
            currencySymbolArabic = currencySymbol,
            sourceName = detectedSource,
            senderAddress = sender,
            rawBody = messageBody,
            referenceNumber = ref,
            timestamp = System.currentTimeMillis()
        )
    }

    private fun detectSourceName(sender: String, body: String): String {
        val s = (sender + " " + body).lowercase(Locale.ROOT)
        return when {
            s.contains("kuraimi") || s.contains("كريمي") -> "بنك الكريمي"
            s.contains("jawali") || s.contains("جوالي") -> "محفظة جوالي"
            s.contains("tadhamon") || s.contains("تضامن") -> "بنك التضامن"
            s.contains("onecash") || s.contains("ون كاش") -> "ون كاش"
            s.contains("najm") || s.contains("نجم") -> "النجم للحوالات"
            s.contains("amal") || s.contains("أمل") || s.contains("الأمل") -> "بنك الأمل"
            s.contains("floosak") || s.contains("فلوسك") -> "محفظة فلوسك"
            s.contains("sabafon") || s.contains("سبأفون") -> "سبأفون كاش"
            s.contains("yemenmobile") || s.contains("يمن موبايل") -> "يمن موبايل"
            sender.isNotBlank() -> sender
            else -> "إشعار تحويل وارد"
        }
    }

    fun formatDateTime(timestamp: Long): String {
        val sdf = SimpleDateFormat("yyyy/MM/dd - hh:mm a", Locale("ar"))
        return sdf.format(Date(timestamp))
    }

    fun formatDateOnly(timestamp: Long): String {
        val sdf = SimpleDateFormat("yyyy/MM/dd", Locale("ar"))
        return sdf.format(Date(timestamp))
    }

    fun formatTimeOnly(timestamp: Long): String {
        val sdf = SimpleDateFormat("hh:mm a", Locale("ar"))
        return sdf.format(Date(timestamp))
    }

    fun formatNumber(amount: Double): String {
        return String.format(Locale.US, "%,.2f", amount)
    }
}
