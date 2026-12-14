package com.courseadvisor.data.security

import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Cryptographic Password Hasher using PBKDF2-HMAC-SHA256 with cryptographically
 * secure salt and constant-time equality verification to defend against timing attacks.
 */
object PasswordHasher {
    private const val ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val ITERATIONS = 12_000
    private const val KEY_LENGTH = 256
    private const val SALT_LENGTH = 16

    fun generateSalt(): ByteArray {
        val salt = ByteArray(SALT_LENGTH)
        SecureRandom().nextBytes(salt)
        return salt
    }

    fun hashPassword(password: String, salt: ByteArray): String {
        val charArray = password.toCharArray()
        val spec = PBEKeySpec(charArray, salt, ITERATIONS, KEY_LENGTH)
        try {
            val skf = SecretKeyFactory.getInstance(ALGORITHM)
            val hash = skf.generateSecret(spec).encoded
            return Base64.getEncoder().encodeToString(hash)
        } finally {
            spec.clearPassword()
            // Overwrite plaintext chars in memory
            charArray.fill('0')
        }
    }

    fun verifyPassword(password: String, saltBase64: String, expectedHashBase64: String): Boolean {
        if (saltBase64.isBlank() || expectedHashBase64.isBlank()) return false
        val salt = try {
            Base64.getDecoder().decode(saltBase64)
        } catch (e: Exception) {
            return false
        }
        val computedHash = hashPassword(password, salt)
        return constantTimeEquals(computedHash, expectedHashBase64)
    }

    fun saltToBase64(salt: ByteArray): String = Base64.getEncoder().encodeToString(salt)

    fun generateSessionToken(): String {
        val bytes = ByteArray(32)
        SecureRandom().nextBytes(bytes)
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
    }

    fun constantTimeEquals(a: String, b: String): Boolean {
        if (a.length != b.length) return false
        var result = 0
        for (i in a.indices) {
            result = result or (a[i].code xor b[i].code)
        }
        return result == 0
    }
}

/**
 * Tracks consecutive taps on the application logo to unlock the hidden Admin Login page.
 * Triggers only on exactly [requiredClicks] consecutive clicks where the pause between
 * consecutive clicks does not exceed [timeoutMs] (default 2,000 ms).
 */
class LogoTapTracker(
    val timeoutMs: Long = 2_000L,
    val requiredClicks: Int = 5
) {
    var clickCount: Int = 0
        private set
    private var lastClickTimestampMs: Long = 0L

    fun recordTap(nowMs: Long): Boolean {
        if (lastClickTimestampMs != 0L && nowMs - lastClickTimestampMs > timeoutMs) {
            clickCount = 0
        }
        lastClickTimestampMs = nowMs
        clickCount += 1
        if (clickCount == requiredClicks) {
            reset()
            return true
        }
        return false
    }

    fun resetIfExpired(nowMs: Long) {
        if (lastClickTimestampMs != 0L && nowMs - lastClickTimestampMs > timeoutMs) {
            reset()
        }
    }

    fun reset() {
        clickCount = 0
        lastClickTimestampMs = 0L
    }
}

/**
 * Role-based access control (RBAC) verifier ensuring only ADMIN accounts
 * can authenticate into or perform actions in the Admin Portal.
 */
object RoleAccessGuard {
    const val ROLE_ADMIN = "ADMIN"
    const val ROLE_STUDENT = "STUDENT"

    fun isAdminRole(role: String?): Boolean {
        return role?.trim()?.equals(ROLE_ADMIN, ignoreCase = true) == true
    }

    fun isRegularUserRole(role: String?): Boolean {
        if (role.isNullOrBlank()) return false
        return !isAdminRole(role)
    }
}
