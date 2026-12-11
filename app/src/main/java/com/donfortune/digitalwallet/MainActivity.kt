package com.donfortune.digitalwallet

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale

private val Ink = Color(0xFFF4F6FA)
private val Teal = Color(0xFFFF8A00)
private val Canvas = Color(0xFF071426)
private val Muted = Color(0xFF9AA9BC)
private val Success = Color(0xFF35C58A)
private val KoboGreenLight = Color(0xFFFFB347)
private val KoboGreenContainer = Color(0xFF25364D)
private val CardSurface = Color(0xFF10243B)
private val ElevatedSurface = Color(0xFF172D46)
private val OutlineColor = Color(0xFF30445D)

private data class WalletService(
    val name: String,
    val symbol: String,
    val description: String,
    val targetLabel: String = "Recipient"
)

private data class TransactionReceipt(
    val transactionType: String,
    val amount: Double,
    val reference: String,
    val dateTime: String,
    val method: String,
    val status: String,
    val note: String
)

private data class WalletTransaction(
    val title: String,
    val detail: String,
    val amount: Double,
    val isCredit: Boolean,
    val status: String = "Demo · Not processed",
    val reference: String? = null,
    val dateTime: String? = null
)

private val walletServices = listOf(
    WalletService("Airtime", "▣", "VTU purchase", "Phone number"),
    WalletService("Data", "◉", "Data bundles", "Phone number"),
    WalletService("E-pin", "▤", "Digital recharge pins", "Product or recipient"),
    WalletService("TV", "▣", "TV subscription", "Smartcard / IUC number"),
    WalletService("Electricity", "ϟ", "Buy meter token", "Meter number"),
    WalletService("Transfer", "↗", "Send to a bank", "10-digit account number"),
    WalletService("Withdraw", "⇩", "Withdraw funds", "10-digit account number"),
    WalletService("Verify account", "✓", "Check account name", "10-digit account number")
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(7, 20, 38)
        window.navigationBarColor = android.graphics.Color.rgb(7, 20, 38)
        window.decorView.systemUiVisibility = 0
        setContent { WalletApp() }
    }
}

@Composable
private fun WalletApp() {
    val context = LocalContext.current
    val sessionStore = remember(context) { SecureSessionStore(context) }
    var selectedTab by remember { mutableStateOf("Home") }
    var selectedService by remember { mutableStateOf<WalletService?>(null) }
    var balance by remember { mutableStateOf(0.0) }
    var balanceRefreshing by remember { mutableStateOf(false) }
    var balanceError by remember { mutableStateOf<String?>(null) }
    var balanceUpdatedAt by remember { mutableStateOf<String?>(null) }
    val transactions = remember { mutableStateListOf<WalletTransaction>() }
    val serverTransactions = remember { mutableStateListOf<WalletTransaction>() }
    var historyLoading by remember { mutableStateOf(false) }
    var historyError by remember { mutableStateOf<String?>(null) }
    var historyUpdatedAt by remember { mutableStateOf<String?>(null) }
    var historyRefreshMessage by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    suspend fun refreshServerHistory(token: String) {
        historyLoading = true
        historyError = null
        try {
            val records = WalletApi.getTransactions(token)
            serverTransactions.clear()
            serverTransactions.addAll(records.map { record ->
                WalletTransaction(
                    title = "Paystack deposit",
                    detail = "Ref: ${record.reference} · ${record.createdAt.replace('T', ' ').take(16)}",
                    amount = record.amountKobo / 100.0,
                    isCredit = true,
                    status = when (record.status) {
                        "successful" -> "Successful · Paystack test"
                        "pending" -> "Pending · Paystack test"
                        "failed" -> "Failed · Paystack test"
                        else -> "${record.status.replaceFirstChar { it.uppercase() }} · Paystack test"
                    },
                    reference = record.reference,
                    dateTime = record.createdAt.replace('T', ' ').take(16)
                )
            })
            historyUpdatedAt = java.text.SimpleDateFormat("hh:mm a", Locale.getDefault()).format(java.util.Date())
            historyRefreshMessage = "Updated · ${records.size} transaction${if (records.size == 1) "" else "s"} found."
        } catch (error: Exception) {
            historyError = error.message ?: "Could not load transaction history."
            historyRefreshMessage = null
        } finally {
            historyLoading = false
        }
    }
    var currentUser by remember { mutableStateOf<String?>(null) }
    var authToken by remember { mutableStateOf<String?>(null) }
    var isDemoSession by remember { mutableStateOf(false) }
    var transactionReceipt by remember { mutableStateOf<TransactionReceipt?>(null) }
    var isRestoringSession by remember { mutableStateOf(true) }
    var sessionRestoreMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        val savedSession = sessionStore.load()
        if (savedSession != null) {
            try {
                val restoredBalance = WalletApi.getWalletBalance(savedSession.token)
                authToken = savedSession.token
                currentUser = savedSession.fullName
                balance = restoredBalance
                isDemoSession = false
                refreshServerHistory(savedSession.token)
            } catch (error: Exception) {
                if (error is WalletApiException && error.statusCode == 401) {
                    sessionStore.clear()
                } else {
                    sessionRestoreMessage = "We couldn't reconnect to your saved session. Please sign in again."
                }
            }
        }
        isRestoringSession = false
    }

    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Teal,
            onPrimary = Color.White,
            primaryContainer = KoboGreenContainer,
            onPrimaryContainer = Ink,
            secondary = Color(0xFFFFB347),
            onSecondary = Color(0xFF071426),
            background = Canvas,
            onBackground = Ink,
            surface = CardSurface,
            onSurface = Ink,
            surfaceVariant = ElevatedSurface,
            onSurfaceVariant = Muted,
            outline = OutlineColor
        )
    ) {
        if (currentUser == null) {
            AuthScreen(
                onRegister = { name, email, phone, password ->
                    val session = WalletApi.register(name, email, phone, password)
                    val serverBalance = WalletApi.getWalletBalance(session.token)
                    refreshServerHistory(session.token)
                    sessionStore.save(session)
                    authToken = session.token
                    currentUser = session.fullName
                    isDemoSession = false
                    balance = serverBalance
                },
                onLogin = { identifier, password ->
                    val session = WalletApi.login(identifier, password)
                    val serverBalance = WalletApi.getWalletBalance(session.token)
                    refreshServerHistory(session.token)
                    sessionStore.save(session)
                    authToken = session.token
                    currentUser = session.fullName
                    isDemoSession = false
                    balance = serverBalance
                },
                initialMessage = sessionRestoreMessage,
                isRestoringSession = isRestoringSession,
                onExploreDemo = {
                    sessionStore.clear()
                    authToken = null
                    serverTransactions.clear()
                    transactions.clear()
                    historyError = null
                    isDemoSession = true
                    currentUser = "Demo customer"
                    balance = 125000.0
                }
            )
        } else {
        Scaffold(
            containerColor = Canvas,
            bottomBar = {
                if (selectedService == null && transactionReceipt == null) NavigationBar(containerColor = CardSurface) {
                    listOf("Home" to "⌂", "Wallet" to "▣", "Payments" to "▦", "Profile" to "○").forEach { item ->
                        NavigationBarItem(
                            selected = selectedTab == item.first,
                            onClick = { selectedTab = item.first },
                            icon = { Text(item.second, fontSize = 20.sp) },
                            label = { Text(item.first) }
                        )
                    }
                }
            }
        ) { padding ->
            when {
                transactionReceipt != null -> ReceiptScreen(padding, transactionReceipt!!) { transactionReceipt = null }
                selectedService != null -> {
                    val service = selectedService!!
                    if (service.name == "Add money" && !isDemoSession && authToken != null) {
                        PaystackDepositScreen(padding, authToken!!, { selectedService = null },
                            { WalletApi.getWalletBalance(authToken!!) }) { amount, newBalance, reference ->
                            balance = newBalance
                            transactionReceipt = TransactionReceipt("Deposit", amount, reference,
                                java.text.SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(java.util.Date()),
                                "Paystack test", "Successful", "Test-mode deposit verified by the wallet server.")
                            selectedService = null
                            scope.launch { refreshServerHistory(authToken!!) }
                        }
                    } else ServiceFormScreen(padding, service, balance, { selectedService = null }) { amount, target, isCredit ->
                        if (isDemoSession) { if (isCredit) balance += amount else balance -= amount }
                        val date = java.text.SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(java.util.Date())
                        val ref = if (service.name == "Withdraw") "DEMO-WD-${System.currentTimeMillis()}" else null
                        transactions.add(0, WalletTransaction(service.name, if (target.isBlank()) "Wallet funding" else target,
                            amount, isCredit, "Demo · Not processed", ref, date))
                        selectedService = null
                        if (service.name == "Withdraw" && ref != null) transactionReceipt = TransactionReceipt(
                            "Withdrawal", amount, ref, date, "Bank withdrawal · Demo", "Demo · Not processed",
                            "This is a demonstration receipt only. No withdrawal request was sent to a bank and no funds were transferred.")
                    }
                }
                else -> when (selectedTab) {
                    "Home" -> HomeScreen(padding, balance, currentUser ?: "Customer", isDemoSession,
                        balanceRefreshing, balanceError, balanceUpdatedAt, {
                            if (!isDemoSession) authToken?.let { token -> scope.launch {
                                balanceRefreshing = true; balanceError = null
                                try { balance = WalletApi.getWalletBalance(token); balanceUpdatedAt =
                                    java.text.SimpleDateFormat("hh:mm a", Locale.getDefault()).format(java.util.Date()) }
                                catch (error: Exception) { balanceError = error.message ?: "Could not refresh your wallet balance." }
                                finally { balanceRefreshing = false }
                            } }
                        }) { selectedService = it }
                    "Wallet" -> ActivityScreen(padding, serverTransactions + transactions, isDemoSession,
                        historyLoading, historyError, historyUpdatedAt, historyRefreshMessage,
                        { authToken?.let { token -> scope.launch { refreshServerHistory(token) } } }) { transaction ->
                        if (transaction.reference != null && (transaction.status.startsWith("Successful") || transaction.title == "Withdraw")) {
                            transactionReceipt = if (transaction.title == "Withdraw") TransactionReceipt(
                                "Withdrawal", transaction.amount, transaction.reference, transaction.dateTime ?: "Date unavailable",
                                "Bank withdrawal · Demo", "Demo · Not processed",
                                "This is a demonstration receipt only. No withdrawal request was sent to a bank and no funds were transferred.")
                            else TransactionReceipt("Deposit", transaction.amount, transaction.reference,
                                transaction.dateTime ?: "Date unavailable", "Paystack test", "Successful",
                                "Test-mode deposit verified by the wallet server.")
                        }
                    }
                    "Payments" -> PaymentServicesScreen(padding) { selectedService = it }
                    else -> ProfileScreen(padding, currentUser ?: "Customer") {
                        sessionStore.clear(); authToken = null; currentUser = null; isDemoSession = false
                        balance = 0.0; serverTransactions.clear(); transactions.clear(); historyError = null; selectedTab = "Home"
                    }
                }
            }
        }
    }
}

@Composable
private fun TransactionReceiptDialog(
    receipt: TransactionReceipt,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val isSuccess = receipt.status == "Successful"
    val shareText = """
        WALLET ${receipt.transactionType.uppercase()} RECEIPT

        Amount: ₦${formatMoney(receipt.amount)}
        Transaction: ${receipt.transactionType}
        Method: ${receipt.method}
        Status: ${receipt.status}
        Date & time: ${receipt.dateTime}
        Reference: ${receipt.reference}

        ${receipt.note}
    """.trimIndent()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("Transaction receipt", color = Ink, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                Text("WALLET · OFFICIAL TRANSACTION SUMMARY", color = Muted, fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = if (isSuccess) Success else Color(0xFF8A641D)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(if (isSuccess) "✓" else "!", color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Bold)
                        Text(if (isSuccess) "TRANSACTION SUCCESSFUL" else "DEMO RECEIPT · NOT PROCESSED", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text("₦${formatMoney(receipt.amount)}", color = Color.White, fontSize = 29.sp, fontWeight = FontWeight.Bold)
                        Text(receipt.transactionType, color = Color.White.copy(alpha = 0.88f), fontSize = 12.sp)
                    }
                }
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
                    verticalArrangement = Arrangement.spacedBy(11.dp)
                ) {
                    ReceiptDetailRow("Status", receipt.status, if (isSuccess) Success else Color(0xFF8A641D))
                    ReceiptDetailRow("Payment method", receipt.method)
                    ReceiptDetailRow("Date & time", receipt.dateTime)
                    ReceiptDetailRow("Reference", receipt.reference)
                }
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = if (isSuccess) KoboGreenContainer else Color(0xFFFFF4DD)
                ) {
                    Text(receipt.note, modifier = Modifier.padding(12.dp), color = Ink, fontSize = 11.sp)
                }
                Text("Keep this receipt for your records.", color = Muted, fontSize = 10.sp)
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = {
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, "Wallet ${receipt.transactionType.lowercase()} receipt")
                        putExtra(Intent.EXTRA_TEXT, shareText)
                    }
                    context.startActivity(Intent.createChooser(intent, "Share receipt"))
                }) { Text("Share", color = Teal) }
                Button(onClick = onDismiss, colors = ButtonDefaults.buttonColors(containerColor = Teal)) {
                    Text("Done", color = Color.White)
                }
            }
        }
    )
}

@Composable
private fun ReceiptDetailRow(
    label: String,
    value: String,
    valueColor: Color = Ink
) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(label.uppercase(), color = Muted, fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
        Text(value, color = valueColor, fontSize = 12.sp, fontWeight = FontWeight.Medium)
    }
}
@Composable
private fun AuthScreen(
    onRegister: suspend (String, String, String, String) -> Unit,
    onLogin: suspend (String, String) -> Unit,
    initialMessage: String?,
    isRestoringSession: Boolean,
    onExploreDemo: () -> Unit
) {
    var isRegister by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var emailOrPhone by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var message by remember(initialMessage) { mutableStateOf(initialMessage.orEmpty()) }
    var isLoading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier.fillMaxSize()
            .background(Canvas)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("WALLET", color = Teal, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))
        Text(
            if (isRegister) "Create your account" else "Welcome back",
            color = Ink, fontSize = 27.sp, fontWeight = FontWeight.Bold
        )
        Text(
            if (isRegister) "Register to get started with your wallet."
            else "Sign in to continue to your wallet.",
            color = Muted, fontSize = 14.sp
        )
        Spacer(Modifier.height(24.dp))
        if (isRestoringSession) {
            Text("Restoring your secure session…", color = Muted, fontSize = 13.sp)
            Spacer(Modifier.height(12.dp))
        }
        if (isRegister) {
            OutlinedTextField(
                value = name, onValueChange = { name = it; message = "" },
                modifier = Modifier.fillMaxWidth(), label = { Text("Full name") }, singleLine = true
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = emailOrPhone, onValueChange = { emailOrPhone = it; message = "" },
                modifier = Modifier.fillMaxWidth(), label = { Text("Email address") }, singleLine = true
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = phone, onValueChange = { phone = it.filter(Char::isDigit).take(11); message = "" },
                modifier = Modifier.fillMaxWidth(), label = { Text("Phone number (11 digits)") }, singleLine = true
            )
        } else {
            OutlinedTextField(
                value = emailOrPhone, onValueChange = { emailOrPhone = it; message = "" },
                modifier = Modifier.fillMaxWidth(), label = { Text("Email or phone number") }, singleLine = true
            )
        }
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = password, onValueChange = { password = it; message = "" },
            modifier = Modifier.fillMaxWidth(), label = { Text("Password") }, singleLine = true,
            visualTransformation = if (passwordVisible) androidx.compose.ui.text.input.VisualTransformation.None
                else androidx.compose.ui.text.input.PasswordVisualTransformation(),
            trailingIcon = {
                TextButton(onClick = { passwordVisible = !passwordVisible }) {
                    Text(if (passwordVisible) "Hide" else "Show")
                }
            }
        )
        if (isRegister) {
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = confirmPassword, onValueChange = { confirmPassword = it; message = "" },
                modifier = Modifier.fillMaxWidth(), label = { Text("Confirm password") }, singleLine = true,
                visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation()
            )
        }
        if (message.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            Text(message, color = Color(0xFFB54747), fontSize = 12.sp)
        }
        Spacer(Modifier.height(18.dp))
        Button(
            onClick = {
                val validEmail = emailOrPhone.trim().matches(Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$"))
                when {
                    isRegister && name.trim().length < 2 -> message = "Enter your full name."
                    isRegister && !validEmail -> message = "Enter a valid email address."
                    isRegister && !WalletValidation.isValidPhoneNumber(phone) -> message = "Enter a valid 11-digit phone number."
                    password.length < 10 -> message = "Password must contain at least 10 characters."
                    password.length > 72 -> message = "Password must not exceed 72 characters."
                    isRegister && password != confirmPassword -> message = "Passwords do not match."
                    isRegister -> scope.launch { isLoading = true; try { onRegister(name.trim(), emailOrPhone.trim(), phone, password) } catch (error: Exception) { message = error.message ?: "Registration failed. Please try again." } finally { isLoading = false } }
                    emailOrPhone.isBlank() -> message = "Enter your email or phone number."
                    else -> scope.launch { isLoading = true; try { onLogin(emailOrPhone, password) } catch (error: Exception) { message = error.message ?: "Login failed. Please check your details." } finally { isLoading = false } }
                }
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = !isLoading && !isRestoringSession,
            colors = ButtonDefaults.buttonColors(containerColor = Teal)
        ) {
            Text(if (isLoading) "Connecting..." else if (isRegister) "Create account" else "Login", color = Color.White)
        }
        TextButton(enabled = !isLoading && !isRestoringSession, onClick = {
            isRegister = !isRegister
            message = ""
        }) {
            Text(if (isRegister) "Already registered? Login" else "New here? Create an account", color = Ink)
        }
        OutlinedButton(onClick = onExploreDemo, enabled = !isRestoringSession, modifier = Modifier.fillMaxWidth()) {
            Text("Explore demo without an account")
        }
        Spacer(Modifier.height(18.dp))
        Text(
            "SECURE BACKEND AUTHENTICATION · Your account is registered and verified by the wallet server. Wallet services are still in prototype mode.",
            color = Muted, fontSize = 11.sp
        )
    }
}

@Composable
private fun HomeScreen(
    padding: PaddingValues,
    balance: Double,
    customerName: String,
    isDemoSession: Boolean,
    isBalanceRefreshing: Boolean,
    balanceError: String?,
    balanceUpdatedAt: String?,
    onRefreshBalance: () -> Unit,
    onServiceSelected: (WalletService) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Hello, ${customerName.substringBefore(' ')} 👋", color = Ink, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text("Your money, made simple", color = Muted, fontSize = 14.sp)
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Teal)
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(if (isDemoSession) "AVAILABLE BALANCE  •  DEMO" else "SERVER BALANCE  •  READ ONLY", color = Color(0xFFD4E4EE), fontSize = 12.sp)
                Text(
                    "₦${formatMoney(balance)}",
                    color = Color.White,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        when {
                            isDemoSession -> "Demo balance · not real funds"
                            isBalanceRefreshing -> "Refreshing balance…"
                            balanceUpdatedAt != null -> "Last updated $balanceUpdatedAt"
                            else -> "Live server balance"
                        },
                        color = Color.White.copy(alpha = 0.82f),
                        fontSize = 11.sp
                    )
                    if (!isDemoSession) {
                        TextButton(onClick = onRefreshBalance, enabled = !isBalanceRefreshing) {
                            Text(if (isBalanceRefreshing) "Please wait" else "Refresh", color = Color.White)
                        }
                    }
                }
                if (!balanceError.isNullOrBlank()) {
                    Text(balanceError, color = Color.White, fontSize = 11.sp)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            onServiceSelected(WalletService("Add money", "＋", "Paystack test checkout"))
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Teal)
                    ) { Text("＋ Add money", color = Color.White) }
                    OutlinedButton(
                        onClick = { onServiceSelected(walletServices.first { it.name == "Withdraw" }) },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                    ) { Text("Withdraw") }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Quick services", color = Ink, fontSize = 19.sp, fontWeight = FontWeight.Bold)
            walletServices.take(4).chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    pair.forEach { service ->
                        ServiceTile(
                            service = service,
                            modifier = Modifier.weight(1f),
                            onClick = { onServiceSelected(service) }
                        )
                    }
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = CardSurface),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(if (isDemoSession) "Demo wallet" else "Wallet status", color = Ink, fontWeight = FontWeight.Bold)
                Text(
                    if (isDemoSession) "You can explore the forms and simulate transactions. No bank, biller or payment provider is contacted." else "Wallet deposits use Paystack test checkout and are credited only after server-side payment verification. Transfers and bill services are still simulations.",
                    color = Muted,
                    fontSize = 13.sp
                )
            }
        }
    }
}


@Composable
private fun PaymentServicesScreen(
    padding: PaddingValues,
    onServiceSelected: (WalletService) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(padding)
            .verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Payments", color = Ink, fontSize = 26.sp, fontWeight = FontWeight.Bold)
        Text("Choose a service", color = Muted, fontSize = 14.sp)
        walletServices.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                pair.forEach { service ->
                    ServiceTile(service, Modifier.weight(1f)) { onServiceSelected(service) }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun ServiceTile(
    service: WalletService,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = modifier.height(112.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = CardSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                modifier = Modifier.size(34.dp),
                shape = RoundedCornerShape(11.dp),
                color = KoboGreenContainer
            ) {
                androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                    Text(service.symbol, color = Teal, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(service.name, color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Text(service.description, color = Muted, fontSize = 10.sp)
            }
        }
    }
}

@Composable
private fun ServiceDialog(
    service: WalletService,
    balance: Double,
    onDismiss: () -> Unit,
    onComplete: (amount: Double, target: String, isCredit: Boolean) -> Unit
) {
    var target by remember(service.name) { mutableStateOf("") }
    var bank by remember(service.name) { mutableStateOf("") }
    var amountText by remember(service.name) { mutableStateOf("") }
    var verified by remember(service.name) { mutableStateOf(false) }
    var message by remember(service.name) { mutableStateOf("") }

    val isVerify = service.name == "Verify account"
    val isAddMoney = service.name == "Add money"
    val needsBank = service.name == "Transfer" || service.name == "Withdraw" || isVerify
    val isCredit = isAddMoney

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(service.name, color = Ink, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(service.description, color = Muted)
                if (!isAddMoney) {
                    OutlinedTextField(
                        value = target,
                        onValueChange = {
                            target = it
                            verified = false
                            message = ""
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(service.targetLabel) },
                        singleLine = true
                    )
                }
                if (needsBank) {
                    OutlinedTextField(
                        value = bank,
                        onValueChange = {
                            bank = it
                            verified = false
                            message = ""
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Bank name") },
                        singleLine = true
                    )
                }
                if (!isVerify) {
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it.filter { char -> char.isDigit() || char == '.' } },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Amount (₦)") },
                        singleLine = true
                    )
                }
                if (isVerify && verified) {
                    Text("DEMO MATCH: Alex Demo Customer", color = Success, fontWeight = FontWeight.SemiBold)
                    Text("This is a sample result, not a bank/provider verification.", color = Muted, fontSize = 12.sp)
                }
                if (message.isNotBlank()) {
                    Text(message, color = Color(0xFFB54747), fontSize = 12.sp)
                }
                Text(
                    "DEMO ONLY · No real payment or bank request is sent.",
                    color = Muted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        },
        confirmButton = {
            if (isVerify) {
                Button(
                    onClick = {
                        if (!WalletValidation.isValidAccountNumber(target)) {
                            message = "Enter a valid 10-digit account number."
                        } else if (bank.isBlank()) {
                            message = "Enter the bank name."
                        } else {
                            verified = true
                            message = ""
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Teal)
                ) { Text("Verify (demo)") }
            } else {
                Button(
                    onClick = {
                        val amount = WalletValidation.parseAmount(amountText)
                        when {
                            amount == null -> message = "Enter an amount greater than zero."
                            !isAddMoney && target.isBlank() -> message = "Enter the required recipient details."
                            needsBank && bank.isBlank() -> message = "Enter the bank name."
                            (service.name == "Transfer" || service.name == "Withdraw") &&
                                !WalletValidation.isValidAccountNumber(target) ->
                                message = "Account number must contain exactly 10 digits."
                            (service.name == "Airtime" || service.name == "Data") &&
                                !WalletValidation.isValidPhoneNumber(target) ->
                                message = "Enter a valid 11-digit Nigerian phone number."
                            !isCredit && amount > balance -> message = "Insufficient demo wallet balance."
                            else -> onComplete(amount, if (needsBank) "$target · $bank" else target, isCredit)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Teal)
                ) { Text(if (isAddMoney) "Add demo funds" else "Simulate payment") }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun ActivityScreen(
    padding: PaddingValues,
    transactions: List<WalletTransaction>,
    isDemoSession: Boolean,
    isLoading: Boolean,
    error: String?,
    updatedAt: String?,
    refreshMessage: String?,
    onRefresh: () -> Unit,
    onReceiptClick: (WalletTransaction) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("All") }
    val visibleTransactions = transactions.filter { transaction ->
        val query = searchQuery.trim().lowercase()
        val matchesSearch = query.isBlank() ||
            listOf(transaction.title, transaction.detail, transaction.reference.orEmpty(),
                transaction.status, transaction.dateTime.orEmpty()).any { it.lowercase().contains(query) }
        val matchesFilter = when (selectedFilter) {
            "Money in" -> transaction.isCredit
            "Money out" -> !transaction.isCredit
            "Successful" -> transaction.status.startsWith("Successful")
            "Pending" -> transaction.status.startsWith("Pending")
            "Failed" -> transaction.status.startsWith("Failed")
            else -> true
        }
        matchesSearch && matchesFilter
    }
    Column(
        modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Wallet", color = Ink, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                Text(if (isDemoSession) "Demo activity on this device" else "Your server-backed wallet activity", color = Muted)
            }
            if (!isDemoSession) TextButton(onClick = onRefresh, enabled = !isLoading) {
                Text(if (isLoading) "Loading…" else "Refresh", color = Teal)
            }
        }
        OutlinedTextField(
            value = searchQuery, onValueChange = { searchQuery = it },
            modifier = Modifier.fillMaxWidth(), singleLine = true,
            label = { Text("Search transactions") },
            placeholder = { Text("Name, reference, status or date") }
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("All", "Money in", "Money out").forEach { filter ->
                if (selectedFilter == filter) Button(onClick = { selectedFilter = filter },
                    colors = ButtonDefaults.buttonColors(containerColor = Teal), contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)) {
                    Text(filter, color = Color.White, fontSize = 11.sp)
                } else OutlinedButton(onClick = { selectedFilter = filter },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)) {
                    Text(filter, fontSize = 11.sp)
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("Successful", "Pending", "Failed").forEach { filter ->
                TextButton(onClick = { selectedFilter = if (selectedFilter == filter) "All" else filter }) {
                    Text(filter, color = if (selectedFilter == filter) Teal else Muted, fontSize = 11.sp)
                }
            }
        }
        if (isLoading) Text("Checking your wallet history…", color = Teal, fontSize = 12.sp)
        else if (error != null) Text(error, color = Color(0xFFFF8A80), fontSize = 12.sp)
        else if (refreshMessage != null) Text("$refreshMessage${updatedAt?.let { " Last checked at $it." } ?: ""}", color = Success, fontSize = 12.sp)
        else if (updatedAt != null) Text("Last checked at $updatedAt", color = Muted, fontSize = 11.sp)

        if (visibleTransactions.isEmpty()) {
            Card(colors = CardDefaults.cardColors(containerColor = CardSurface)) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(if (transactions.isEmpty()) "No transactions yet" else "No matching transactions", color = Ink, fontWeight = FontWeight.SemiBold)
                    Text(if (transactions.isEmpty()) {
                        if (isDemoSession) "Demo activity will appear here and is not processed."
                        else "Verified Paystack deposits and their current statuses will appear here."
                    } else "Try another search term or filter.", color = Muted)
                }
            }
        } else visibleTransactions.forEach { transaction ->
            Card(
                onClick = { onReceiptClick(transaction) },
                enabled = transaction.reference != null &&
                    (transaction.status.startsWith("Successful") || transaction.title == "Withdraw"),
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = CardSurface),
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(transaction.title, color = Ink, fontWeight = FontWeight.SemiBold)
                        Text(transaction.detail, color = Muted, fontSize = 11.sp)
                        Text(transaction.status, color = if (transaction.status.startsWith("Successful")) Success else Muted, fontSize = 11.sp)
                    }
                    Text((if (transaction.isCredit) "+" else "−") + "₦" + formatMoney(transaction.amount),
                        color = if (transaction.isCredit) Success else Ink, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun ProfileScreen(
    padding: PaddingValues,
    customerName: String,
    onLogout: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(padding).padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Profile", color = Ink, fontSize = 26.sp, fontWeight = FontWeight.Bold)
        Card(colors = CardDefaults.cardColors(containerColor = CardSurface)) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(customerName, color = Ink, fontWeight = FontWeight.SemiBold)
                Text("Account setup and identity verification will be introduced with the secure backend.", color = Muted)
                Text(if (customerName == "Demo customer") "Environment: Demo" else "Environment: Backend connected", color = Teal, fontWeight = FontWeight.SemiBold)
                Text("Payments, transfers and bill services are simulations and do not move real money.", color = Muted, fontSize = 12.sp)
                TextButton(onClick = onLogout) { Text("Log out", color = Ink) }
            }
        }
    }
}

private fun formatMoney(amount: Double): String =
    String.format(Locale.US, "%,.2f", amount)

@Composable
private fun ReceiptScreen(padding: PaddingValues, receipt: TransactionReceipt, onBack: () -> Unit) {
    val context = LocalContext.current
    val success = receipt.status == "Successful"
    val shareText = "WALLET ${receipt.transactionType.uppercase()} RECEIPT\nAmount: ₦${formatMoney(receipt.amount)}\nStatus: ${receipt.status}\nReference: ${receipt.reference}\n${receipt.note}"
    Column(Modifier.fillMaxSize().padding(padding).background(Canvas).verticalScroll(rememberScrollState()).padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(15.dp)) {
        TextButton(onClick = onBack) { Text("← Back to wallet", color = Teal) }
        Text("Transaction receipt", color = Ink, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Surface(Modifier.fillMaxWidth(), RoundedCornerShape(18.dp), color = if (success) Success else Color(0xFF8A641D)) {
            Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(if (success) "✓" else "!", color = Color.White, fontSize = 28.sp)
                Text(if (success) "TRANSACTION SUCCESSFUL" else "DEMO RECEIPT · NOT PROCESSED", color = Color.White)
                Text("₦${formatMoney(receipt.amount)}", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
            }
        }
        Card(colors = CardDefaults.cardColors(containerColor = CardSurface)) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ReceiptDetailRow("Status", receipt.status, if (success) Success else Color(0xFFFFB347))
                ReceiptDetailRow("Payment method", receipt.method)
                ReceiptDetailRow("Date & time", receipt.dateTime)
                ReceiptDetailRow("Reference", receipt.reference)
            }
        }
        Text(receipt.note, color = Muted, fontSize = 12.sp)
        Button(onClick = {
            val intent = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, shareText) }
            context.startActivity(Intent.createChooser(intent, "Share receipt"))
        }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Teal)) { Text("Share receipt") }
        OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text("Done") }
    }
}

@Composable
private fun ServiceFormScreen(padding: PaddingValues, service: WalletService, balance: Double,
    onBack: () -> Unit, onComplete: (Double, String, Boolean) -> Unit) {
    var target by remember(service.name) { mutableStateOf("") }
    var bank by remember(service.name) { mutableStateOf("") }
    var amountText by remember(service.name) { mutableStateOf("") }
    var verified by remember(service.name) { mutableStateOf(false) }
    var message by remember(service.name) { mutableStateOf("") }
    val verify = service.name == "Verify account"
    val addMoney = service.name == "Add money"
    val needsBank = service.name == "Transfer" || service.name == "Withdraw" || verify
    Column(Modifier.fillMaxSize().padding(padding).background(Canvas).verticalScroll(rememberScrollState()).padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(13.dp)) {
        TextButton(onClick = onBack) { Text("← Back", color = Teal) }
        Text(service.name, color = Ink, fontSize = 25.sp, fontWeight = FontWeight.Bold)
        Text(service.description, color = Muted)
        if (!addMoney) OutlinedTextField(target, { target = it; verified = false; message = "" }, Modifier.fillMaxWidth(),
            label = { Text(service.targetLabel) }, singleLine = true)
        if (needsBank) OutlinedTextField(bank, { bank = it; verified = false; message = "" }, Modifier.fillMaxWidth(),
            label = { Text("Bank name") }, singleLine = true)
        if (!verify) OutlinedTextField(amountText, { amountText = it.filter { c -> c.isDigit() || c == '.' }; message = "" },
            Modifier.fillMaxWidth(), label = { Text("Amount (₦)") }, singleLine = true)
        if (verify && verified) Text("DEMO MATCH: Alex Demo Customer · sample only, not bank verified", color = Success)
        if (message.isNotBlank()) Text(message, color = Color(0xFFFF8A80))
        Card(colors = CardDefaults.cardColors(containerColor = CardSurface)) {
            Text("DEMO ONLY · No real transfer, withdrawal, bill payment or bank request is sent.",
                Modifier.padding(14.dp), color = Muted, fontSize = 12.sp)
        }
        Button(onClick = {
            if (verify) when {
                !WalletValidation.isValidAccountNumber(target) -> message = "Enter a valid 10-digit account number."
                bank.isBlank() -> message = "Enter the bank name."
                else -> { verified = true; message = "" }
            } else {
                val amount = WalletValidation.parseAmount(amountText)
                when {
                    amount == null -> message = "Enter an amount greater than zero."
                    !addMoney && target.isBlank() -> message = "Enter the required recipient details."
                    needsBank && bank.isBlank() -> message = "Enter the bank name."
                    (service.name == "Transfer" || service.name == "Withdraw") && !WalletValidation.isValidAccountNumber(target) -> message = "Account number must contain exactly 10 digits."
                    (service.name == "Airtime" || service.name == "Data") && !WalletValidation.isValidPhoneNumber(target) -> message = "Enter a valid 11-digit Nigerian phone number."
                    !addMoney && amount > balance -> message = "Insufficient demo wallet balance."
                    else -> onComplete(amount, if (needsBank) "$target · $bank" else target, addMoney)
                }
            }
        }, Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Teal)) {
            Text(if (verify) "Verify (demo)" else if (addMoney) "Add demo funds" else "Simulate payment", color = Color.White)
        }
    }
}
