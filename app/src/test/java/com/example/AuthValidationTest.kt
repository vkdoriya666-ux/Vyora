package com.example

import com.example.core.AuthValidation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class AuthValidationTest {

    @Test
    fun normalizeAndValidateUsername_acceptsValidAndRejectsInvalidOrReserved() {
        assertEquals("nova_explorer7", AuthValidation.normalizeUsername("  Nova_Explorer-7! "))
        assertTrue(AuthValidation.validateUsername("nova_explorer7").isValid)
        assertFalse(AuthValidation.validateUsername("ab").isValid)
        assertFalse(AuthValidation.validateUsername("admin").isValid)
        assertFalse(AuthValidation.validateUsername("superadmin").isValid)
        assertFalse(AuthValidation.validateUsername("vyora").isValid)
        assertFalse(AuthValidation.validateUsername("moderator").isValid)
    }

    @Test
    fun validateEmail_checksFormat() {
        assertTrue(AuthValidation.validateEmail("explorer@vyora.app").isValid)
        assertFalse(AuthValidation.validateEmail("").isValid)
        assertFalse(AuthValidation.validateEmail("not-an-email").isValid)
        assertFalse(AuthValidation.validateEmail("missing@domain").isValid)
    }

    @Test
    fun validatePasswordAndStrength_enforcesComplexity() {
        assertFalse(AuthValidation.validatePassword("weak").isValid)
        assertFalse(AuthValidation.validatePassword("alllowercase1!").isValid)
        assertFalse(AuthValidation.validatePassword("NoDigitsHere!").isValid)
        assertFalse(AuthValidation.validatePassword("NoSymbol123").isValid)
        assertTrue(AuthValidation.validatePassword("Vyora#2026").isValid)
        assertEquals(5, AuthValidation.passwordStrengthScore("Vyora#2026"))
        assertTrue(AuthValidation.validatePasswordMatch("Vyora#2026", "Vyora#2026").isValid)
        assertFalse(AuthValidation.validatePasswordMatch("Vyora#2026", "Different#2026").isValid)
    }

    @Test
    fun formatAndValidatePhoneE164_worksCorrectly() {
        val formatted = AuthValidation.formatE164("+1", "(555) 123-4567")
        assertEquals("+15551234567", formatted)
        assertTrue(AuthValidation.validatePhoneE164(formatted).isValid)
        assertFalse(AuthValidation.validatePhoneE164("5551234567").isValid)
        assertFalse(AuthValidation.validatePhoneE164("+0123").isValid)
    }

    @Test
    fun validateAgeEligibility_enforcesStrict13PlusAndCalendarValidity() {
        val now = Calendar.getInstance().apply {
            clear()
            set(2026, Calendar.JUNE, 15)
        }

        val (under13, underGroup) = AuthValidation.validateAgeEligibility("2015-08-20", now)
        assertFalse(under13.isValid)
        assertNull(underGroup)

        val (teen, teenGroup) = AuthValidation.validateAgeEligibility("2011-01-10", now)
        assertTrue(teen.isValid)
        assertEquals("13_17", teenGroup)

        val (adult, adultGroup) = AuthValidation.validateAgeEligibility("2000-05-01", now)
        assertTrue(adult.isValid)
        assertEquals("18_PLUS", adultGroup)

        val (invalidCal, invalidGroup) = AuthValidation.validateAgeEligibility("2020-02-31", now)
        assertFalse(invalidCal.isValid)
        assertNull(invalidGroup)

        val (future, futureGroup) = AuthValidation.validateAgeEligibility("2030-01-01", now)
        assertFalse(future.isValid)
        assertNull(futureGroup)
    }

    @Test
    fun usernameCooldown_enforces30DayRule() {
        val dayMs = 24L * 60L * 60L * 1000L
        val now = 1_760_000_000_000L
        assertTrue(AuthValidation.canChangeUsername(null, now))
        assertFalse(AuthValidation.canChangeUsername(now - 10 * dayMs, now))
        assertEquals(20, AuthValidation.daysUntilUsernameChange(now - 10 * dayMs, now))
        assertTrue(AuthValidation.canChangeUsername(now - 31 * dayMs, now))
        assertEquals(0, AuthValidation.daysUntilUsernameChange(now - 31 * dayMs, now))
    }

    @Test
    fun mapAuthErrorMessage_returnsFallbackForGenericErrors() {
        val msg = AuthValidation.mapAuthErrorMessage(IllegalStateException("Custom failure detail"))
        assertEquals("Custom failure detail", msg)
    }
}
