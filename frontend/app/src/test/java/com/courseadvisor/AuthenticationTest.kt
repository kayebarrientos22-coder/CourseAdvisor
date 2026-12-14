package com.courseadvisor

import com.courseadvisor.data.local.entity.StudentEntity
import com.courseadvisor.data.security.LogoTapTracker
import com.courseadvisor.data.security.PasswordHasher
import com.courseadvisor.data.security.RoleAccessGuard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AuthenticationTest {

    @Test
    fun testPasswordHashingAndVerification() {
        val password = "Advisor2025!"
        val salt = PasswordHasher.generateSalt()
        assertEquals(16, salt.size)

        val hash = PasswordHasher.hashPassword(password, salt)
        val saltB64 = PasswordHasher.saltToBase64(salt)

        assertTrue(hash.isNotBlank())
        assertTrue(saltB64.isNotBlank())

        // Verification with correct password
        val isValid = PasswordHasher.verifyPassword(password, saltB64, hash)
        assertTrue("Verification should succeed with correct password", isValid)

        // Verification with wrong password
        val isInvalid = PasswordHasher.verifyPassword("WrongPassword123", saltB64, hash)
        assertFalse("Verification should fail with wrong password", isInvalid)
    }

    @Test
    fun testDifferentSaltsProduceDifferentHashes() {
        val password = "SecretPassword123"
        val salt1 = PasswordHasher.generateSalt()
        val salt2 = PasswordHasher.generateSalt()

        val hash1 = PasswordHasher.hashPassword(password, salt1)
        val hash2 = PasswordHasher.hashPassword(password, salt2)

        assertNotEquals("Hashes with different salts must be unique", hash1, hash2)
    }

    @Test
    fun testStudentEntityCredentialsFields() {
        val salt = PasswordHasher.generateSalt()
        val saltB64 = PasswordHasher.saltToBase64(salt)
        val hash = PasswordHasher.hashPassword("Fisheries2025!", salt)

        val student = StudentEntity(
            studentId = "2025-0099",
            email = "student@msunaawan.edu.ph",
            passwordHash = hash,
            passwordSalt = saltB64,
            studentName = "Maria Santos",
            degreeProgram = "BS Fisheries"
        )

        assertEquals("2025-0099", student.studentId)
        assertEquals("student@msunaawan.edu.ph", student.email)
        assertEquals("Maria Santos", student.studentName)
        assertEquals("BS Fisheries", student.degreeProgram)
        assertTrue(PasswordHasher.verifyPassword("Fisheries2025!", student.passwordSalt, student.passwordHash))
        assertFalse(PasswordHasher.verifyPassword("WrongPassword", student.passwordSalt, student.passwordHash))
    }

    @Test
    fun testCorruptedSaltOrHashHandling() {
        assertFalse(PasswordHasher.verifyPassword("Password", "", "someHash"))
        assertFalse(PasswordHasher.verifyPassword("Password", "invalidBase64!!", "someHash"))
        assertFalse(PasswordHasher.verifyPassword("Password", "AAAA", ""))
    }

    @Test
    fun testLogoTapTrackerRequiresFiveConsecutiveClicksAndResetsAfterTwoSeconds() {
        val tracker = LogoTapTracker(timeoutMs = 2_000L, requiredClicks = 5)

        // First 4 consecutive taps within 2 seconds must not trigger
        assertFalse(tracker.recordTap(1_000L))
        assertFalse(tracker.recordTap(1_400L))
        assertFalse(tracker.recordTap(1_800L))
        assertFalse(tracker.recordTap(2_200L))
        assertEquals(4, tracker.clickCount)

        // 5th consecutive tap within 2 seconds triggers and resets counter
        assertTrue(tracker.recordTap(2_600L))
        assertEquals(0, tracker.clickCount)

        // If user stops clicking for > 2 seconds after 4 clicks, counter resets
        assertFalse(tracker.recordTap(5_000L))
        assertFalse(tracker.recordTap(5_500L))
        assertFalse(tracker.recordTap(6_000L))
        assertFalse(tracker.recordTap(6_500L))
        assertEquals(4, tracker.clickCount)

        // Pause of 2,001 ms resets the counter to 1 instead of triggering 5th click
        assertFalse(tracker.recordTap(8_501L))
        assertEquals(1, tracker.clickCount)
    }

    @Test
    fun testRoleAccessGuardAllowsOnlyAdminAndBlocksStudentTeacherParentRegular() {
        assertTrue(RoleAccessGuard.isAdminRole("ADMIN"))
        assertTrue(RoleAccessGuard.isAdminRole("admin"))

        assertFalse(RoleAccessGuard.isAdminRole("STUDENT"))
        assertFalse(RoleAccessGuard.isAdminRole("TEACHER"))
        assertFalse(RoleAccessGuard.isAdminRole("PARENT"))
        assertFalse(RoleAccessGuard.isAdminRole("USER"))
        assertFalse(RoleAccessGuard.isAdminRole(null))

        assertTrue(RoleAccessGuard.isRegularUserRole("STUDENT"))
        assertFalse(RoleAccessGuard.isRegularUserRole("ADMIN"))
    }
}
