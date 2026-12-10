package com.indxff.core

import com.indxff.core.model.SUPPORTED_LANGUAGES
import com.indxff.core.util.I18n
import com.indxff.core.util.ValidationUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ValidationAndI18nTest {

    @Test
    fun disposableEmailsAreRejectedAndRealEmailsAccepted() {
        assertTrue(ValidationUtils.isValidRealEmail("player1@gmail.com"))
        assertTrue(ValidationUtils.isValidRealEmail("USER@Outlook.com"))
        assertFalse(ValidationUtils.isValidRealEmail("fake@mailinator.com"))
        assertFalse(ValidationUtils.isValidRealEmail("spam@10minutemail.com"))
        assertFalse(ValidationUtils.isValidRealEmail("invalid-email"))
    }

    @Test
    fun phoneNormalizationAndValidationWork() {
        assertEquals("9876543210", ValidationUtils.normalizePhone("+91 98765-43210"))
        assertTrue(ValidationUtils.isValidPhone("+919876543210"))
        assertFalse(ValidationUtils.isValidPhone("9999999999"))
        assertFalse(ValidationUtils.isValidPhone("12345"))
    }

    @Test
    fun giftCodeFormatExcludesAmbiguousCharsAndNormalizes() {
        repeat(25) {
            val code = ValidationUtils.generateGiftCode()
            assertTrue(code.matches(Regex("^GIFT-[23456789A-HJ-NP-Z]{4}-[23456789A-HJ-NP-Z]{4}$")))
        }
        assertEquals("GIFT-ABCD-2345", ValidationUtils.normalizeGiftCode("abcd2345"))
        assertEquals("GIFT-WXYZ-6789", ValidationUtils.normalizeGiftCode("gift-wxyz-6789"))
    }

    @Test
    fun semanticVersionComparisonHandlesMultiDigitSegments() {
        assertTrue(ValidationUtils.compareVersions("1.2.0", "1.0.9") > 0)
        assertTrue(ValidationUtils.compareVersions("v1.10.0", "1.2.0") > 0)
        assertEquals(0, ValidationUtils.compareVersions("1.0.0", "v1.0"))
        assertTrue(ValidationUtils.compareVersions("1.0.0", "1.0.1") < 0)
    }

    @Test
    fun i18nCoversAllSixSupportedLanguages() {
        val codes = SUPPORTED_LANGUAGES.map { it.code }
        assertEquals(listOf("en", "bn", "hi", "ta", "te", "mr"), codes)
        codes.forEach { lang ->
            assertTrue(I18n.text("wallet", lang).isNotBlank())
            assertTrue(I18n.text("daily_tasks", lang).isNotBlank())
        }
    }

    @Test
    fun admobIdValidationRejectsTestAndMalformedIdsAndAcceptsProductionIds() {
        val validApp = "ca-app-pub-1234567890123456~1234567890"
        val validHigh = "ca-app-pub-1234567890123456/1111111111"
        val validLow = "ca-app-pub-1234567890123456/2222222222"
        assertEquals(null, ValidationUtils.validateAdMobSettings(validApp, validHigh, validLow))
        assertTrue(ValidationUtils.isGoogleTestAdMobId("ca-app-pub-3940256099942544~3347511713"))
        assertFalse(ValidationUtils.isValidAdMobAppId("ca-app-pub-3940256099942544~3347511713"))
        assertFalse(ValidationUtils.isValidAdMobAppId(validHigh)) // slash instead of tilde
        assertFalse(ValidationUtils.isValidAdMobUnitId(validApp)) // tilde instead of slash
        assertTrue(ValidationUtils.validateAdMobSettings(validApp, validHigh, validHigh) != null)
        assertTrue(ValidationUtils.validateAdMobSettings("", validHigh, validLow) != null)
    }
}
