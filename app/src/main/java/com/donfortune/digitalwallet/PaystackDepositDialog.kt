package com.donfortune.digitalwallet

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.math.RoundingMode

@Composable
fun PaystackDepositDialog(
    token: String,
    onDismiss: () -> Unit,
    onVerified: suspend () -> Double,
    onDepositComplete: (Double, Double, String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var amountText by remember { mutableStateOf("") }
    var reference by remember { mutableStateOf<String?>(null) }
    var message by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add money · Paystack test") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (reference == null) {
                    Text("Enter an amount to open Paystack's secure test checkout. Minimum ₦100.")
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { value ->
                            amountText = value.filter { it.isDigit() || it == '.' }
                            message = ""
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Amount (₦)") },
                        singleLine = true
                    )
                } else {
                    Text("Checkout opened. Complete the test payment in your browser, return here, then verify it.")
                    Text("Reference: $reference", color = Color.Gray)
                }
                if (message.isNotBlank()) Text(message, color = Color(0xFFB54747))
                Text("TEST MODE ONLY · No live payment is enabled.", color = Color(0xFF718096))
            }
        },
        confirmButton = {
            Button(
                enabled = !isLoading,
                onClick = {
                    scope.launch {
                        isLoading = true
                        try {
                            val currentReference = reference
                            if (currentReference == null) {
                                val naira = amountText.toBigDecimalOrNull()
                                if (naira == null || naira <= BigDecimal.ZERO) {
                                    message = "Enter a valid amount."
                                } else {
                                    val kobo = naira.multiply(BigDecimal(100))
                                        .setScale(0, RoundingMode.UNNECESSARY).longValueExact()
                                    if (kobo < 10_000L || kobo > 5_000_000_000L) {
                                        message = "Amount must be between ₦100 and ₦50,000,000."
                                    } else {
                                        val checkout = WalletApi.initializePaystackDeposit(token, kobo)
                                        reference = checkout.reference
                                        try {
                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(checkout.authorizationUrl)))
                                        } catch (_: ActivityNotFoundException) {
                                            message = "No browser is available to open Paystack checkout."
                                        }
                                    }
                                }
                            } else {
                                when (WalletApi.verifyPaystackDeposit(token, currentReference)) {
                                    "success" -> {
                                        val newBalance = onVerified()
                                        onDepositComplete(amountText.toDouble(), newBalance, currentReference)
                                        onDismiss()
                                    }
                                    "pending" -> message = "Payment is not confirmed yet. Complete checkout and try verification again."
                                    else -> message = "Payment is not confirmed. Your wallet has not been credited."
                                }
                            }
                        } catch (error: Exception) {
                            message = error.message ?: "The payment request could not be completed. Please try again."
                        } finally {
                            isLoading = false
                        }
                    }
                }
            ) {
                Text(
                    when {
                        isLoading -> "Please wait..."
                        reference == null -> "Continue to Paystack"
                        else -> "Verify payment"
                    }
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}
