package com.example.util

import android.util.Log
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.regex.Pattern

data class ScannedReceiptDetails(
    val merchant: String?,
    val date: Long?,
    val amount: Double?
)

object ReceiptParser {
    private const val TAG = "ReceiptParser"

    fun parse(rawText: String): ScannedReceiptDetails {
        val lines = rawText.split("\n")
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        if (lines.isEmpty()) {
            return ScannedReceiptDetails(null, null, null)
        }

        val merchant = extractMerchant(lines)
        val date = extractDate(rawText)
        val amount = extractAmount(lines, rawText)

        return ScannedReceiptDetails(
            merchant = merchant,
            date = date,
            amount = amount
        )
    }

    private fun extractMerchant(lines: List<String>): String? {
        // The merchant name is usually on the first few lines of the receipt.
        // Let's filter out address lines, phone numbers, tax info, dates, times, and amounts.
        val invalidPatterns = listOf(
            Pattern.compile("\\d{10,}"), // Phone or account numbers
            Pattern.compile("\\d{1,5}\\s+[A-Za-z\\s]+(St|Ave|Rd|Blvd|Way|Drive|Dr|Lane|Ln|Road)", Pattern.CASE_INSENSITIVE), // Address-like
            Pattern.compile("(tel|phone|fax|email|web|http|www|tax|gst|tin|vat|bill|invoice|cashier|terminal|store|receipt|welcome|date|time)", Pattern.CASE_INSENSITIVE),
            Pattern.compile("[@:#]"), // Avoid email or handle-like/address marks
            Pattern.compile("^\\s*\\d+[:.]\\d+\\s*(AM|PM)?\\s*$", Pattern.CASE_INSENSITIVE), // Pure time
            Pattern.compile("^\\s*[$₹€£]?\\s*\\d+([.,]\\d{2})?\\s*$", Pattern.CASE_INSENSITIVE) // Pure prices
        )

        // Inspect the first 5 lines to find the best candidate for merchant
        for (i in 0 until minOf(5, lines.size)) {
            val line = lines[i]
            // Skip short lines or very long lines
            if (line.length < 3 || line.length > 45) continue

            // If it matches any invalid pattern, skip it
            val isInvalid = invalidPatterns.any { it.matcher(line).find() }
            if (isInvalid) continue

            // If it contains only numbers or symbols, skip it
            if (line.all { !it.isLetter() }) continue

            // Found a good candidate!
            return line
        }

        // Fallback to the first line if nothing else was found
        return lines.firstOrNull()?.take(30)
    }

    private fun extractDate(rawText: String): Long? {
        // Common date patterns
        val dateRegexes = listOf(
            // DD/MM/YYYY or MM/DD/YYYY
            Pattern.compile("\\b(\\d{1,2})[-/\\.](\\d{1,2})[-/\\.](\\d{2,4})\\b"),
            // YYYY-MM-DD
            Pattern.compile("\\b(\\d{4})[-/\\.](\\d{1,2})[-/\\.](\\d{1,2})\\b"),
            // DD-MMM-YYYY (e.g., 17-Jul-2026, 17 Jul 2026)
            Pattern.compile("\\b(\\d{1,2})\\s+([A-Za-z]{3,9})\\s+(\\d{2,4})\\b"),
            // MMM DD, YYYY (e.g., Jul 17, 2026)
            Pattern.compile("\\b([A-Za-z]{3,9})\\s+(\\d{1,2})\\s*,?\\s*(\\d{2,4})\\b")
        )

        val dateFormats = listOf(
            "dd/MM/yyyy", "MM/dd/yyyy", "dd-MM-yyyy", "MM-dd-yyyy", "yyyy-MM-dd",
            "dd MMM yyyy", "dd MMMM yyyy", "MMM dd, yyyy", "MMMM dd, yyyy",
            "dd/MM/yy", "MM/dd/yy"
        )

        for (regex in dateRegexes) {
            val matcher = regex.matcher(rawText)
            while (matcher.find()) {
                val matchedStr = matcher.group()
                // Try parsing the matched date string
                for (format in dateFormats) {
                    try {
                        val sdf = SimpleDateFormat(format, Locale.US)
                        sdf.isLenient = false
                        val parsedDate = sdf.parse(matchedStr)
                        if (parsedDate != null) {
                            // Ensure the date is reasonable (not 50 years in the future/past)
                            val cal = Calendar.getInstance().apply { time = parsedDate }
                            val currentYear = Calendar.getInstance().get(Calendar.YEAR)
                            if (cal.get(Calendar.YEAR) in (currentYear - 5)..(currentYear + 1)) {
                                return parsedDate.time
                            }
                        }
                    } catch (e: Exception) {
                        // Keep trying next format
                    }
                }
            }
        }
        return null
    }

    private fun extractAmount(lines: List<String>, rawText: String): Double? {
        // Let's first find lines containing "total", "net", "amount", etc.
        val totalKeywords = listOf("total", "amount", "due", "paid", "gtotal", "g-total", "sum", "charge", "balance")
        val excludeKeywords = listOf("subtotal", "sub total", "tax", "gst", "cgst", "sgst", "vat")

        var bestTotalCandidate: Double? = null

        // Pass 1: Scan for lines with keywords
        for (line in lines) {
            val lowerLine = line.lowercase()
            // Check if it contains any of the total keywords and none of the exclude keywords
            val hasTotal = totalKeywords.any { lowerLine.contains(it) }
            val hasExclude = excludeKeywords.any { lowerLine.contains(it) }

            if (hasTotal && !hasExclude) {
                // Find all floating-point numbers in this line
                val pricePattern = Pattern.compile("[$₹€£]?\\s*(\\d+[,.]\\d{2})\\b")
                val matcher = pricePattern.matcher(line)
                var lastFound: Double? = null
                while (matcher.find()) {
                    try {
                        val valueStr = matcher.group(1).replace(",", ".")
                        val value = valueStr.toDoubleOrNull()
                        if (value != null && value > 0.0) {
                            lastFound = value
                        }
                    } catch (e: Exception) {
                        // Skip
                    }
                }
                if (lastFound != null) {
                    // Usually the last price on a "total" line is the grand total
                    bestTotalCandidate = lastFound
                }
            }
        }

        if (bestTotalCandidate != null) {
            return bestTotalCandidate
        }

        // Pass 2: Fallback to the largest decimal value in the whole receipt
        val allPrices = mutableListOf<Double>()
        val priceRegex = Pattern.compile("\\b(\\d+[,.]\\d{2})\\b")
        val matcher = priceRegex.matcher(rawText)
        while (matcher.find()) {
            try {
                val valueStr = matcher.group(1).replace(",", ".")
                val value = valueStr.toDoubleOrNull()
                if (value != null && value > 0.0 && value < 1000000.0) {
                    // Check if the value isn't part of a phone number, date, or code
                    // If the number is preceded by e.g. "phone", "tel", "date" we can ignore it
                    allPrices.add(value)
                }
            } catch (e: Exception) {
                // Skip
            }
        }

        // Sort ascending and return the largest one
        if (allPrices.isNotEmpty()) {
            val maxPrice = allPrices.maxOrNull()
            if (maxPrice != null && maxPrice > 0.0) {
                return maxPrice
            }
        }

        return null
    }
}
