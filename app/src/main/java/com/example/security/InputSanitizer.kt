package com.example.security

import java.util.Locale

/**
 * Centralized input sanitization and validation helpers to prevent receipt injection,
 * malformed numeric entries, and oversized/control-character payloads.
 */
object InputSanitizer {

    /**
     * Removes control characters (including CR/LF/TAB) to prevent receipt line spoofing
     * or log injection, trims whitespace, and bounds string length.
     */
    fun sanitizeSingleLine(input: String, maxLength: Int): String {
        val cleaned = buildString(input.length) {
            for (ch in input) {
                if (!ch.isISOControl() && ch != '\u2028' && ch != '\u2029') {
                    append(ch)
                } else {
                    append(' ')
                }
            }
        }
        return cleaned
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(maxLength)
    }

    /** Keeps only uppercase ASCII letters and digits for promo codes. */
    fun sanitizePromoCode(input: String): String {
        return input
            .trim()
            .uppercase(Locale.US)
            .filter { it in 'A'..'Z' || it in '0'..'9' }
            .take(16)
    }

    /** Keeps only safe username characters (letters, digits, dot, underscore, hyphen, @). */
    fun sanitizeUsername(input: String): String {
        return input
            .trim()
            .lowercase(Locale.US)
            .filter { it.isLetterOrDigit() || it == '.' || it == '_' || it == '-' || it == '@' }
            .take(32)
    }

    /** Keeps only safe transaction reference characters for UPI / Card payment references. */
    fun sanitizePaymentReference(input: String): String {
        return input
            .trim()
            .uppercase(Locale.US)
            .filter { it.isLetterOrDigit() || it == '-' || it == '_' || it == '/' }
            .take(28)
    }

    /**
     * Filters numeric input as user types so at most one decimal point and two decimal places exist.
     */
    fun filterDecimalInput(input: String, maxDigitsBeforeDecimal: Int = 6): String {
        val sb = StringBuilder()
        var dotSeen = false
        var digitsBefore = 0
        var digitsAfter = 0
        for (ch in input) {
            when {
                ch.isDigit() -> {
                    if (!dotSeen && digitsBefore < maxDigitsBeforeDecimal) {
                        sb.append(ch)
                        digitsBefore++
                    } else if (dotSeen && digitsAfter < 2) {
                        sb.append(ch)
                        digitsAfter++
                    }
                }
                ch == '.' && !dotSeen -> {
                    if (sb.isEmpty()) sb.append('0')
                    sb.append('.')
                    dotSeen = true
                }
            }
        }
        return sb.toString()
    }

    /** Parses and validates a finite decimal amount strictly within [min, max]. */
    fun parseValidAmount(input: String, min: Double, max: Double): Double? {
        val parsed = input.trim().toDoubleOrNull() ?: return null
        if (!parsed.isFinite() || parsed < min || parsed > max) return null
        return parsed
    }

    /** Keeps only ASCII digits for customer mobile numbers (up to 10 digits). */
    fun sanitizeMobile(input: String): String {
        return input.filter { it in '0'..'9' }.take(10)
    }

    /** Validates a standard 10-digit mobile number. */
    fun isValidMobile(mobile: String): Boolean {
        return mobile.length == 10 && mobile.all { it in '0'..'9' }
    }

    /** Escapes HTML special characters for safe printable invoice rendering. */
    fun escapeHtml(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                '&' -> sb.append("&amp;")
                '<' -> sb.append("&lt;")
                '>' -> sb.append("&gt;")
                '"' -> sb.append("&quot;")
                '\'' -> sb.append("&#39;")
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }
}
