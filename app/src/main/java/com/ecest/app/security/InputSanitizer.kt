package com.ecest.app.security

/**
 * Validates and sanitizes all user-supplied form inputs before processing or persistence.
 */
object InputSanitizer {

    private val controlCharRegex = Regex("[\\p{Cntrl}&&[^\n\t]]")
    private val htmlTagRegex = Regex("<[^>]*>")
    private val multiSpaceRegex = Regex("\\s{2,}")
    private val usernameRegex = Regex("^[a-zA-Z0-9._-]{3,40}$")
    private val couponCodeRegex = Regex("^[A-Z0-9_-]{3,24}$")

    fun sanitizeText(raw: String, maxLength: Int = 250): String {
        return raw
            .replace(controlCharRegex, "")
            .replace(htmlTagRegex, "")
            .replace(multiSpaceRegex, " ")
            .trim()
            .take(maxLength)
    }

    fun sanitizeUsername(raw: String): String {
        return raw.trim().lowercase().take(40)
    }

    fun validateUsername(username: String): Result<String> {
        val cleaned = sanitizeUsername(username)
        return if (usernameRegex.matches(cleaned)) {
            Result.success(cleaned)
        } else {
            Result.failure(IllegalArgumentException("Username must be 3-40 chars (letters, digits, ., _, -)."))
        }
    }

    fun validatePassword(password: CharArray): Result<Unit> {
        return if (password.size >= 8 && password.size <= 128) {
            Result.success(Unit)
        } else {
            Result.failure(IllegalArgumentException("Password must be 8-128 characters."))
        }
    }

    fun validatePositiveAmount(raw: String, fieldName: String): Result<Double> {
        val parsed = raw.trim().toDoubleOrNull()
            ?: return Result.failure(IllegalArgumentException("$fieldName must be a valid number."))
        if (!parsed.isFinite() || parsed <= 0.0 || parsed > 1_000_000.0) {
            return Result.failure(IllegalArgumentException("$fieldName must be between 0.01 and 1,000,000."))
        }
        return Result.success(parsed)
    }

    fun validateNonNegativeInt(raw: String, fieldName: String): Result<Int> {
        val parsed = raw.trim().toIntOrNull()
            ?: return Result.failure(IllegalArgumentException("$fieldName must be a whole number."))
        if (parsed < 0 || parsed > 100_000) {
            return Result.failure(IllegalArgumentException("$fieldName must be between 0 and 100,000."))
        }
        return Result.success(parsed)
    }

    fun validateCouponCode(raw: String): Result<String> {
        val normalized = sanitizeText(raw, 24).uppercase()
        return if (couponCodeRegex.matches(normalized)) {
            Result.success(normalized)
        } else {
            Result.failure(IllegalArgumentException("Coupon code must be 3-24 uppercase letters, digits, _ or -."))
        }
    }

    fun sanitizeCardLast4(raw: String): Result<String> {
        val digits = raw.filter { it.isDigit() }
        return if (digits.length >= 4) {
            Result.success(digits.takeLast(4))
        } else {
            Result.failure(IllegalArgumentException("Enter valid card reference (at least 4 digits)."))
        }
    }

    fun validateHttpsImageUrl(raw: String): Result<String> {
        val cleaned = raw.replace(controlCharRegex, "").trim().take(500)
        if (cleaned.isEmpty()) {
            return Result.success("")
        }
        val lower = cleaned.lowercase()
        if (!lower.startsWith("https://") || cleaned.any { it.isWhitespace() } || cleaned.length < 12) {
            return Result.failure(IllegalArgumentException("Image URL must be a valid https:// URL."))
        }
        return Result.success(cleaned)
    }
}
