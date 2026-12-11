package com.donfortune.digitalwallet
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.math.RoundingMode

@Composable
fun PaystackDepositScreen(padding: PaddingValues, token: String, onBack: () -> Unit,
    onVerified: suspend () -> Double, onDepositComplete: (Double, Double, String) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var amountText by remember { mutableStateOf("") }
    var reference by remember { mutableStateOf<String?>(null) }
    var message by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().padding(padding).background(Color(0xFF071426)).verticalScroll(rememberScrollState()).padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)) {
        TextButton(onClick = onBack) { Text("← Back", color = Color(0xFFFF8A00)) }
        Text("Add money", color = Color(0xFFF4F6FA), fontSize = 25.sp)
        Text("Paystack secure test checkout", color = Color(0xFF9AA9BC))
        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF10243B)), shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (reference == null) {
                    Text("Enter an amount to open Paystack's secure test checkout. Minimum ₦100.", color = Color.White)
                    OutlinedTextField(amountText, { amountText = it.filter { c -> c.isDigit() || c == '.' }; message = "" },
                        Modifier.fillMaxWidth(), label = { Text("Amount (₦)") }, singleLine = true)
                } else {
                    Text("Checkout opened. Complete the test payment in your browser, return here, then verify it.", color = Color.White)
                    Text("Reference: $reference", color = Color(0xFF9AA9BC))
                }
                if (message.isNotBlank()) Text(message, color = Color(0xFFFF8A80))
                Text("TEST MODE ONLY · No live payment is enabled.", color = Color(0xFFFFB347))
            }
        }
        Button(enabled = !isLoading, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF8A00)),
            onClick = { scope.launch {
                isLoading = true
                try {
                    val current = reference
                    if (current == null) {
                        val naira = amountText.toBigDecimalOrNull()
                        if (naira == null || naira <= BigDecimal.ZERO) message = "Enter a valid amount."
                        else {
                            val kobo = naira.multiply(BigDecimal(100)).setScale(0, RoundingMode.UNNECESSARY).longValueExact()
                            if (kobo < 10000L || kobo > 5000000000L) message = "Amount must be between ₦100 and ₦50,000,000."
                            else {
                                val checkout = WalletApi.initializePaystackDeposit(token, kobo)
                                reference = checkout.reference
                                try { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(checkout.authorizationUrl))) }
                                catch (_: ActivityNotFoundException) { message = "No browser is available to open Paystack checkout." }
                            }
                        }
                    } else when (WalletApi.verifyPaystackDeposit(token, current)) {
                        "success" -> onDepositComplete(amountText.toDouble(), onVerified(), current)
                        "pending" -> message = "Payment is not confirmed yet. Complete checkout and try verification again."
                        else -> message = "Payment is not confirmed. Your wallet has not been credited."
                    }
                } catch (error: Exception) { message = error.message ?: "The payment request could not be completed. Please try again." }
                finally { isLoading = false }
            } }) { Text(when { isLoading -> "Please wait..."; reference == null -> "Continue to Paystack"; else -> "Verify payment" }, color = Color.White) }
        OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text("Back to wallet") }
    }
}
