package com.donfortune.digitalwallet

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val HelpInk = Color(0xFFF4F6FA)
private val HelpOrange = Color(0xFFFF8A00)
private val HelpCanvas = Color(0xFF071426)
private val HelpMuted = Color(0xFFB8C7D8)
private val HelpCard = Color(0xFF172D46)

@Composable
internal fun HelpCenterScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var expandedQuestion by remember { mutableStateOf<String?>(null) }
    var remoteSupport by remember { mutableStateOf<CustomerSupport?>(null) }
    var supportError by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        try { remoteSupport = WalletApi.getPublicSupport() } catch (_: Exception) { supportError = true }
    }
    val faqs = listOf(
        "How do I add money?" to "Open Add Money, enter the amount and follow the payment-provider instructions. Your wallet should only be credited after MARKPAY verifies the payment on its server. A successful redirect alone is not proof of credit.",
        "Why has my deposit not appeared?" to "Check Wallet activity and refresh your balance. If the provider reports success but your wallet is not credited, contact support with the transaction reference. Do not make repeated payments while the first one is unresolved.",
        "How do I verify a bank account?" to "Select the bank and enter the account number on a supported bank form. Review the returned account name carefully. Account verification does not send money.",
        "How do I save a beneficiary?" to "Open Saved Beneficiaries in Profile. Confirm the verified account details and explicitly select the save option. Saving an account does not authorize a transfer or withdrawal.",
        "How do I protect my account?" to "Use a unique password, keep your transaction PIN private, and enable biometric app lock in Profile → Security. Never share your password, PIN, one-time code or recovery details.",
        "What if I forget my transaction PIN?" to "Open Profile → Security → Transaction PIN and use the password-based reset option. Follow the in-app verification steps. Repeated incorrect PIN attempts can temporarily lock PIN verification.",
        "Why can't I unlock with biometrics?" to "Make sure fingerprint or face unlock is enrolled and available in your device settings. Use the device screen-lock credential fallback where supported, or sign out and sign in with your password.",
        "How do I report a transaction problem?" to "Open Wallet activity and note the transaction reference, date, amount and displayed status. Contact support with those details. Never include your password, transaction PIN or one-time codes."
    )

    val displayedFaqs = remoteSupport?.faqs?.takeIf { it.isNotEmpty() }?.map { it.question to it.answer } ?: faqs

    Column(
        Modifier.fillMaxSize().background(HelpCanvas).verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        TextButton(onClick = onBack) { Text("‹  Back to profile", color = HelpOrange) }
        Text("Help Center", color = HelpInk, fontSize = 25.sp, fontWeight = FontWeight.Bold)
        Text("Answers and account-safety guidance for MARKPAY customers.", color = HelpMuted, fontSize = 13.sp)
        Text("FREQUENTLY ASKED QUESTIONS", color = HelpOrange, fontSize = 13.sp, fontWeight = FontWeight.Bold)

        displayedFaqs.forEach { (question, answer) ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = HelpCard)
            ) {
                Column(
                    Modifier.fillMaxWidth().padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TextButton(
                        onClick = { expandedQuestion = if (expandedQuestion == question) null else question },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(question, color = HelpInk, fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f))
                            Text(if (expandedQuestion == question) "−" else "+",
                                color = HelpOrange, fontSize = 20.sp)
                        }
                    }
                    if (expandedQuestion == question) {
                        Text(answer, color = HelpMuted, fontSize = 13.sp)
                    }
                }
            }
        }

        remoteSupport?.let { support ->
            val hasEmail = support.email.isNotBlank()
            val hasPhone = support.phone.isNotBlank()
            val hasAddress = support.address.isNotBlank()
            if (hasEmail || hasPhone || hasAddress) {
                Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = HelpCard)) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("MARKPAY support contacts", color = HelpInk, fontWeight = FontWeight.Bold)
                        if (hasEmail) {
                            Text(support.email, color = HelpMuted, fontSize = 13.sp)
                            TextButton(onClick = {
                                val emailIntent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${Uri.encode(support.email)}")).apply {
                                    putExtra(Intent.EXTRA_SUBJECT, "MARKPAY customer support request")
                                    putExtra(Intent.EXTRA_TEXT, "Hello MARKPAY Support,\\n\\nI need help with:\\n\\nTransaction reference (if applicable):\\n\\nThank you.")
                                }
                                context.startActivity(Intent.createChooser(emailIntent, "Email MARKPAY support"))
                            }) { Text("Email support", color = HelpOrange) }
                        }
                        if (hasPhone) {
                            Text(support.phone, color = HelpMuted, fontSize = 13.sp)
                            TextButton(onClick = {
                                val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(support.phone)}"))
                                context.startActivity(Intent.createChooser(dialIntent, "Call MARKPAY support"))
                            }) { Text("Call support", color = HelpOrange) }
                        }
                        if (hasAddress) Text("Address: ${support.address}", color = HelpMuted, fontSize = 13.sp)
                    }
                }
            }
        }
        if (supportError) Text("Live support details could not be loaded. You can still review the help articles below.", color = HelpMuted, fontSize = 12.sp)

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF062543))
        ) {
            Column(
                Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Still need help?", color = HelpInk, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                Text(
                    "Send a support request using an email or messaging app installed on your device. Include a transaction reference if relevant, but never send your password, PIN or one-time code.",
                    color = HelpMuted, fontSize = 13.sp
                )
                Button(
                    onClick = {
                        val email = remoteSupport?.email.orEmpty()
                        val intent = if (email.isNotBlank()) {
                            Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$email")).apply {
                                putExtra(Intent.EXTRA_SUBJECT, "MARKPAY customer support request")
                                putExtra(Intent.EXTRA_TEXT, "Hello MARKPAY Support,\n\nI need help with:\n\nTransaction reference (if applicable):\n\nThank you.")
                            }
                        } else {
                            Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "MARKPAY customer support request")
                                putExtra(Intent.EXTRA_TEXT, "Hello MARKPAY Support,\n\nI need help with:\n\nTransaction reference (if applicable):\n\nThank you.")
                            }
                        }
                        context.startActivity(Intent.createChooser(intent, "Contact MARKPAY support"))
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = HelpOrange)
                ) {
                    Text("Contact support", color = Color.White)
                }
            }
        }
    }
}
