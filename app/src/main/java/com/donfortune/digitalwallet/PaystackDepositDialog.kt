package com.donfortune.digitalwallet

import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.math.RoundingMode

@Composable
fun PaystackDepositScreen(
    token: String,
    onBack: () -> Unit,
    onVerified: suspend () -> Double,
    onDepositComplete: (Double, Double, String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var amountText by remember { mutableStateOf("") }
    var reference by remember { mutableStateOf<String?>(null) }
    var checkoutUrl by remember { mutableStateOf<String?>(null) }
    var checkoutFinished by remember { mutableStateOf(false) }
    val checkoutWebView = remember {
        WebView(context).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.allowFileAccess = false
            settings.allowContentAccess = false
            settings.mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView, url: String): Boolean = !url.startsWith("https://")
                override fun onPageStarted(view: WebView, url: String, favicon: android.graphics.Bitmap?) {
                    if (url.startsWith("https://standard.paystack.co/close")) {
                        checkoutFinished = true
                        view.stopLoading()
                    }
                }
            }
        }
    }
    DisposableEffect(checkoutWebView) { onDispose { checkoutWebView.stopLoading(); checkoutWebView.destroy() } }
    BackHandler(enabled = !checkoutFinished && checkoutWebView.canGoBack()) { checkoutWebView.goBack() }
    var message by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxSize().background(Color(0xFF071426)).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        TextButton(onClick = onBack) { Text("‹  Back to MarkPay", color = Color(0xFFFF8A00)) }
        Text("Add money", color = Color(0xFFF4F6FA), fontSize = 26.sp, fontWeight = FontWeight.Bold)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            MpInitialsLogo(44.dp)
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("MARKPAY secure checkout", color = Color(0xFFFF8A00), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text("Payment processing by Paystack · Test mode", color = Color(0xFF9AA9BC), fontSize = 14.sp)
            }
        }
        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color(0xFF10243B))) {
            Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (reference == null) {
                    Text("Enter an amount to open Paystack checkout. Minimum ₦100.", color = Color(0xFFF4F6FA))
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { value -> amountText = value.filter { it.isDigit() || it == '.' }; message = "" },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Amount (₦)") }, singleLine = true
                    )
                } else {
                    Text("Complete payment securely below. Return to this screen and verify the payment after checkout.", color = Color(0xFFF4F6FA), fontSize = 14.sp)
                    Text("Reference: $reference", color = Color(0xFF9AA9BC), fontSize = 13.sp)
                    if (checkoutFinished) {
                        Text("Checkout returned to MARKPAY. Verify the payment before your wallet is credited.",
                            color = Color(0xFFB8C7D8), fontSize = 14.sp)
                    }
                    checkoutUrl?.takeUnless { checkoutFinished }?.let { url ->
                        AndroidView(
                            factory = { checkoutWebView.apply { loadUrl(url) } },
                            update = { view -> if (view.url != url && view.url.isNullOrBlank()) view.loadUrl(url) },
                            modifier = Modifier.fillMaxWidth().height(480.dp)
                        )
                    }
                }
                if (message.isNotBlank()) Text(message, color = Color(0xFFFFB4B4), fontSize = 12.sp)
                Text("TEST MODE ONLY · Paystack processes this test payment; MARKPAY verifies and records the result.", color = Color(0xFF9AA9BC), fontSize = 13.sp)
            }
        }
        Button(
            enabled = !isLoading,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF8A00)),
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
                                val kobo = naira.multiply(BigDecimal(100)).setScale(0, RoundingMode.UNNECESSARY).longValueExact()
                                if (kobo < 10_000L || kobo > 5_000_000_000L) {
                                    message = "Amount must be between ₦100 and ₦50,000,000."
                                } else {
                                    val checkout = WalletApi.initializePaystackDeposit(token, kobo)
                                    reference = checkout.reference
                                    checkoutFinished = false
                                    checkoutUrl = checkout.authorizationUrl
                                }
                            }
                        } else {
                            when (WalletApi.verifyPaystackDeposit(token, currentReference)) {
                                "success" -> {
                                    val newBalance = onVerified()
                                    onDepositComplete(amountText.toDouble(), newBalance, currentReference)
                                }
                                "pending" -> message = "Payment is not confirmed yet. Complete checkout and try verification again."
                                else -> message = "Payment is not confirmed. Your wallet has not been credited."
                            }
                        }
                    } catch (error: Exception) {
                        message = error.message ?: "The payment request could not be completed. Please try again."
                    } finally { isLoading = false }
                }
            }
        ) {
            Text(when { isLoading -> "Please wait..."; reference == null -> "Continue securely"; else -> "Verify payment" }, color = Color.White)
        }
        OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text("Cancel", color = Color(0xFFF4F6FA)) }
    }
}
