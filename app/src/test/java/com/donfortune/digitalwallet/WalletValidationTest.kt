package com.donfortune.digitalwallet

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WalletValidationTest {
    @Test
    fun parsesOnlyPositiveFiniteAmounts() {
        assertEquals(2500.0, WalletValidation.parseAmount("2500") ?: Double.NaN, 0.0)
        assertNull(WalletValidation.parseAmount(""))
        assertNull(WalletValidation.parseAmount("0"))
        assertNull(WalletValidation.parseAmount("-50"))
        assertNull(WalletValidation.parseAmount("NaN"))
    }

    @Test
    fun validatesTenDigitBankAccountNumbers() {
        assertTrue(WalletValidation.isValidAccountNumber("0123456789"))
        assertFalse(WalletValidation.isValidAccountNumber("123456789"))
        assertFalse(WalletValidation.isValidAccountNumber("01234567890"))
        assertFalse(WalletValidation.isValidAccountNumber("abcdefghij"))
    }

    @Test
    fun validatesNigerianElevenDigitMobileNumbers() {
        assertTrue(WalletValidation.isValidPhoneNumber("08012345678"))
        assertFalse(WalletValidation.isValidPhoneNumber("8012345678"))
        assertFalse(WalletValidation.isValidPhoneNumber("0801234567"))
        assertFalse(WalletValidation.isValidPhoneNumber("0801234567A"))
        assertFalse(WalletValidation.isValidPhoneNumber("06012345678"))
    }
    @Test
    fun validatesSixDigitTransactionPins() {
        assertTrue(WalletValidation.isValidTransactionPin("123456"))
        assertFalse(WalletValidation.isValidTransactionPin("12345"))
        assertFalse(WalletValidation.isValidTransactionPin("1234567"))
        assertFalse(WalletValidation.isValidTransactionPin("12a456"))
        assertFalse(WalletValidation.isValidTransactionPin("１２３４５６"))
    }

    @Test
    fun sessionTimeoutDoesNotExpireBeforeFiveContinuousMinutes() {
        val backgroundAt = 1_000_000L
        assertFalse(SessionInactivityPolicy.isExpired(backgroundAt, backgroundAt + 299_999L))
        assertTrue(SessionInactivityPolicy.isExpired(backgroundAt, backgroundAt + 300_000L))
    }

    @Test
    fun sessionTimeoutIgnoresMissingOrInvalidBackgroundTimestamps() {
        assertFalse(SessionInactivityPolicy.isExpired(0L, 900_000L))
        assertFalse(SessionInactivityPolicy.isExpired(-1L, 900_000L))
        assertFalse(SessionInactivityPolicy.isExpired(900_001L, 900_000L))
    }

}
