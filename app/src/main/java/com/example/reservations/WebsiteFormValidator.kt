package com.example.reservations

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

data class ValidationResult(
    val isValid: Boolean,
    val errorMessage: String? = null
) {
    companion object {
        val Ok = ValidationResult(isValid = true, errorMessage = null)
        fun fail(message: String) = ValidationResult(isValid = false, errorMessage = message)
    }
}

object WebsiteFormValidator {

    private val PHONE_CHAR_REGEX = Regex("^[+0-9()\\-\\s]+$")
    private val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    private val SOCIAL_HANDLE_REGEX = Regex("^[a-zA-Z0-9._\\-]{1,60}$")

    private val SUPPORTED_DATE_PATTERNS = listOf(
        "EEE, dd MMM yyyy",
        "yyyy-MM-dd",
        "dd MMM yyyy"
    )

    fun startOfTodayMillis(nowMillis: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun formatDateChip(dateMillis: Long): String {
        val formatter = SimpleDateFormat("EEE, dd MMM yyyy", Locale.US)
        return formatter.format(dateMillis)
    }

    fun parseReservationDateMillis(raw: String): Long? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        for (pattern in SUPPORTED_DATE_PATTERNS) {
            val sdf = SimpleDateFormat(pattern, Locale.US).apply { isLenient = false }
            val parsed = runCatching { sdf.parse(trimmed) }.getOrNull()
            if (parsed != null) {
                val cal = Calendar.getInstance().apply {
                    time = parsed
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                return cal.timeInMillis
            }
        }
        return null
    }

    fun validatePhoneNumber(raw: String): ValidationResult {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) {
            return ValidationResult.fail("Please enter your phone number.")
        }
        if (trimmed.length !in 7..20 || !PHONE_CHAR_REGEX.matches(trimmed)) {
            return ValidationResult.fail("Enter a valid phone number using digits, spaces, +, -, or parentheses.")
        }
        val digits = trimmed.count { it.isDigit() }
        if (digits !in 7..15) {
            return ValidationResult.fail("Phone number must contain between 7 and 15 digits.")
        }
        return ValidationResult.Ok
    }

    fun validateEmail(raw: String): ValidationResult {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) {
            return ValidationResult.fail("Please enter your email address.")
        }
        if (trimmed.length !in 5..120 || !EMAIL_REGEX.matches(trimmed)) {
            return ValidationResult.fail("Please enter a valid email address (e.g. name@example.com).")
        }
        return ValidationResult.Ok
    }

    fun validateReservationDate(
        raw: String,
        nowMillis: Long = System.currentTimeMillis()
    ): ValidationResult {
        val trimmed = raw.trim()
        if (trimmed.length !in 6..30) {
            return ValidationResult.fail("Please choose a valid dining date.")
        }
        val parsedMillis = parseReservationDateMillis(trimmed)
            ?: return ValidationResult.fail("Use a valid date format (e.g. Sat, 28 Nov 2026 or 2026-11-28).")

        val todayStart = startOfTodayMillis(nowMillis)
        if (parsedMillis < todayStart) {
            return ValidationResult.fail("Preferred date cannot be in the past. Please choose today or a future date.")
        }
        val maxFutureMillis = todayStart + 90L * 24L * 60L * 60L * 1000L
        if (parsedMillis > maxFutureMillis) {
            return ValidationResult.fail("Reservations can be made up to 90 days in advance.")
        }
        return ValidationResult.Ok
    }

    fun validateReservationForm(
        customerName: String,
        phoneNumber: String,
        guestCount: Int,
        preferredDate: String,
        preferredTime: String,
        specialRequests: String,
        existingReservations: List<TableReservation> = emptyList(),
        nowMillis: Long = System.currentTimeMillis()
    ): ValidationResult {
        val cleanName = customerName.trim()
        if (cleanName.length !in 2..80) {
            return ValidationResult.fail("Please enter your full name (2–80 characters).")
        }

        val phoneResult = validatePhoneNumber(phoneNumber)
        if (!phoneResult.isValid) return phoneResult

        if (guestCount !in 1..20) {
            return ValidationResult.fail("Number of guests must be between 1 and 20.")
        }

        val dateResult = validateReservationDate(preferredDate, nowMillis)
        if (!dateResult.isValid) return dateResult

        val cleanTime = preferredTime.trim()
        if (cleanTime.length !in 4..20) {
            return ValidationResult.fail("Please select a preferred dining time.")
        }

        if (specialRequests.trim().length > 300) {
            return ValidationResult.fail("Special requests cannot exceed 300 characters.")
        }

        val cleanDate = preferredDate.trim()
        val hasDuplicate = existingReservations.any { existing ->
            existing.parsedStatus == ReservationStatus.CONFIRMED &&
                existing.preferredDate.trim().equals(cleanDate, ignoreCase = true) &&
                existing.preferredTime.trim().equals(cleanTime, ignoreCase = true)
        }
        if (hasDuplicate) {
            return ValidationResult.fail(
                "You already have a confirmed reservation for $cleanDate at $cleanTime. Choose another time or cancel the existing booking."
            )
        }

        return ValidationResult.Ok
    }

    fun validateContactInquiryForm(
        senderName: String,
        senderEmail: String,
        senderPhone: String,
        message: String
    ): ValidationResult {
        val cleanName = senderName.trim()
        if (cleanName.length !in 2..80) {
            return ValidationResult.fail("Please enter your name (2–80 characters).")
        }

        val emailResult = validateEmail(senderEmail)
        if (!emailResult.isValid) return emailResult

        val cleanPhone = senderPhone.trim()
        if (cleanPhone.isNotEmpty()) {
            val phoneResult = validatePhoneNumber(cleanPhone)
            if (!phoneResult.isValid) return phoneResult
        }

        val cleanMessage = message.trim()
        if (cleanMessage.length !in 10..600) {
            return ValidationResult.fail("Please enter a message between 10 and 600 characters.")
        }

        return ValidationResult.Ok
    }

    fun validateBusinessContactEdits(
        address: String,
        phone: String,
        email: String,
        openingHours: String,
        instagramHandle: String,
        facebookHandle: String
    ): ValidationResult {
        if (address.trim().length > 200) {
            return ValidationResult.fail("Address must be 200 characters or fewer.")
        }
        if (phone.trim().isNotEmpty()) {
            val phoneCheck = validatePhoneNumber(phone)
            if (!phoneCheck.isValid) return phoneCheck
        }
        if (email.trim().isNotEmpty()) {
            val emailCheck = validateEmail(email)
            if (!emailCheck.isValid) return emailCheck
        }
        if (openingHours.trim().length > 120) {
            return ValidationResult.fail("Opening hours must be 120 characters or fewer.")
        }
        val cleanIg = instagramHandle.trim().removePrefix("@")
        if (cleanIg.isNotEmpty() && !SOCIAL_HANDLE_REGEX.matches(cleanIg)) {
            return ValidationResult.fail("Instagram handle may contain only letters, numbers, dots, underscores, or hyphens.")
        }
        val cleanFb = facebookHandle.trim().removePrefix("@")
        if (cleanFb.isNotEmpty() && !SOCIAL_HANDLE_REGEX.matches(cleanFb)) {
            return ValidationResult.fail("Facebook handle may contain only letters, numbers, dots, underscores, or hyphens.")
        }
        return ValidationResult.Ok
    }
}
