package com.donfortune.digitalwallet

object WalletValidation {
    fun parseAmount(value: String): Double? {
        val amount = value.toDoubleOrNull() ?: return null
        return amount.takeIf { it.isFinite() && it > 0.0 }
    }

    fun isValidAccountNumber(value: String): Boolean =
        value.matches(Regex("\\d{10}"))

    fun isValidPhoneNumber(value: String): Boolean =
        value.matches(Regex("0[789][01]\\d{8}"))

    fun isValidTransactionPin(value: String): Boolean =
        value.matches(Regex("\\d{6}"))
}
