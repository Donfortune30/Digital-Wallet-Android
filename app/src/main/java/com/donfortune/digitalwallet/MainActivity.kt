package com.donfortune.digitalwallet

import android.content.Intent
import android.os.Bundle
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.Canvas as NativeCanvas
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.io.ByteArrayOutputStream
import androidx.fragment.app.FragmentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.CancellationException
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale

private data class MarkPayPalette(
    val ink: Color, val accent: Color, val canvas: Color, val muted: Color,
    val success: Color, val accentSoft: Color, val accentContainer: Color,
    val card: Color, val elevated: Color, val outline: Color
)
private val DarkMarkPayPalette = MarkPayPalette(
    Color(0xFFF4F6FA), Color(0xFFFF8A00), Color(0xFF071426), Color(0xFFB8C7D8),
    Color(0xFF35C58A), Color(0xFFFFB347), Color(0xFF25364D),
    Color(0xFF10243B), Color(0xFF172D46), Color(0xFF30445D)
)
private val LightMarkPayPalette = MarkPayPalette(
    Color(0xFF152238), Color(0xFFE87500), Color(0xFFF4F7FB), Color(0xFF53657A),
    Color(0xFF16865B), Color(0xFFFFA52F), Color(0xFFFFE8CC),
    Color(0xFFFFFFFF), Color(0xFFEAF0F7), Color(0xFFCCD6E2)
)
private var activeMarkPayPalette = DarkMarkPayPalette
private val Ink get() = activeMarkPayPalette.ink
private val Teal get() = activeMarkPayPalette.accent
private val Canvas get() = activeMarkPayPalette.canvas
private val Muted get() = activeMarkPayPalette.muted
private val Success get() = activeMarkPayPalette.success
private val KoboGreenLight get() = activeMarkPayPalette.accentSoft
private val KoboGreenContainer get() = activeMarkPayPalette.accentContainer
private val CardSurface get() = activeMarkPayPalette.card
private val ElevatedSurface get() = activeMarkPayPalette.elevated
private val OutlineColor get() = activeMarkPayPalette.outline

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
    WalletService("Data subscription", "◉", "Mobile data bundles", "Phone number"),
    WalletService("E-pin", "▤", "Digital recharge pins", "Product or recipient"),
    WalletService("TV", "▣", "TV subscription", "Smartcard / IUC number"),
    WalletService("Electricity", "ϟ", "Buy meter token", "Meter number"),
    WalletService("Transfer", "↗", "Send to a bank", "10-digit account number"),
    WalletService("Withdraw", "⇩", "Withdraw funds", "10-digit account number"),
)

class MainActivity : FragmentActivity() {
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
    var isLightTheme by remember(context) {
        mutableStateOf(context.getSharedPreferences("markpay_preferences", android.content.Context.MODE_PRIVATE)
            .getBoolean("light_theme_enabled", false))
    }
    LaunchedEffect(isLightTheme) {
        context.getSharedPreferences("markpay_preferences", android.content.Context.MODE_PRIVATE)
            .edit().putBoolean("light_theme_enabled", isLightTheme).apply()
    }
    activeMarkPayPalette = if (isLightTheme) LightMarkPayPalette else DarkMarkPayPalette
    var selectedTab by remember { mutableStateOf("Home") }
    var selectedService by remember { mutableStateOf<WalletService?>(null) }
    var balance by remember { mutableStateOf(0.0) }
    var balanceRefreshing by remember { mutableStateOf(false) }
    var balanceError by remember { mutableStateOf<String?>(null) }
    var balanceUpdatedAt by remember { mutableStateOf<String?>(null) }
    val transactions = remember { mutableStateListOf<WalletTransaction>() }
    val serverTransactions = remember { mutableStateListOf<WalletTransaction>() }
    var historyLoading by remember { mutableStateOf(false) }
    var historyLoadingMore by remember { mutableStateOf(false) }
    var historyHasMore by remember { mutableStateOf(false) }
    var historyOffset by remember { mutableStateOf(0) }
    var historyError by remember { mutableStateOf<String?>(null) }
    var historyUpdatedAt by remember { mutableStateOf<String?>(null) }
    var historyRefreshMessage by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    fun mapServerTransactions(records: List<ApiTransaction>): List<WalletTransaction> =
        records.map { record ->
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
        }

    suspend fun refreshServerHistory(token: String) {
        historyLoading = true
        historyError = null
        historyRefreshMessage = null
        try {
            val page = WalletApi.getTransactions(token, limit = 50, offset = 0)
            serverTransactions.clear()
            serverTransactions.addAll(mapServerTransactions(page.transactions))
            historyOffset = page.offset
            historyHasMore = page.hasMore
            historyUpdatedAt = java.text.SimpleDateFormat("hh:mm a", Locale.getDefault()).format(java.util.Date())
            historyRefreshMessage = "Updated · ${serverTransactions.size} transaction${if (serverTransactions.size == 1) "" else "s"} loaded."
        } catch (error: Exception) {
            historyError = error.message ?: "Could not load transaction history."
            historyRefreshMessage = null
        } finally {
            historyLoading = false
        }
    }

    suspend fun loadMoreServerHistory(token: String) {
        if (historyLoading || historyLoadingMore || !historyHasMore) return
        historyLoadingMore = true
        historyError = null
        try {
            val page = WalletApi.getTransactions(token, limit = 50, offset = historyOffset)
            val knownReferences = serverTransactions.mapNotNullTo(mutableSetOf()) { it.reference }
            val additions = mapServerTransactions(page.transactions).filter { it.reference !in knownReferences }
            serverTransactions.addAll(additions)
            historyOffset = page.offset
            historyHasMore = page.hasMore
            historyRefreshMessage = "Loaded ${serverTransactions.size} wallet transactions."
        } catch (error: Exception) {
            historyError = error.message ?: "Could not load more transactions."
        } finally {
            historyLoadingMore = false
        }
    }
    var currentUser by remember { mutableStateOf<String?>(null) }
    var profilePhoto by remember { mutableStateOf<ImageBitmap?>(null) }
    var profilePhotoLoading by remember { mutableStateOf(false) }
    var profilePhotoMessage by remember { mutableStateOf<String?>(null) }
    var profileEmail by remember { mutableStateOf("") }
    var profilePhone by remember { mutableStateOf("") }
    var profileAddress by remember { mutableStateOf("") }
    var accountTier by remember { mutableStateOf(1) }
    var accountStatus by remember { mutableStateOf("active") }
    var accountStatusLoaded by remember { mutableStateOf(false) }
    var accountStatusLoading by remember { mutableStateOf(false) }
    var latestKycStatus by remember { mutableStateOf("not_submitted") }
    var kycInitialType by remember { mutableStateOf("national_id") }
    var authToken by remember { mutableStateOf<String?>(null) }
    var unreadNotificationCount by remember { mutableStateOf(0) }
    var isDemoSession by remember { mutableStateOf(false) }
    var biometricEnabled by remember { mutableStateOf(BiometricSecurityStore.isEnabled(context)) }
    var biometricLocked by remember { mutableStateOf(false) }
    var transactionReceipt by remember { mutableStateOf<TransactionReceipt?>(null) }
    var selectedBillPayment by remember { mutableStateOf<BillPaymentHistoryItem?>(null) }

    BackHandler(enabled = selectedBillPayment != null || transactionReceipt != null || selectedService != null || selectedTab !in setOf("Home", "Wallet", "Services", "Profile")) {
        when {
            selectedBillPayment != null -> selectedBillPayment = null
            transactionReceipt != null -> transactionReceipt = null
            selectedService != null -> selectedService = null
            selectedTab == "Settings" -> selectedTab = "More"
            selectedTab in setOf("Savings", "QuickSavings", "TargetLockSavings") -> selectedTab = "More"
            selectedTab == "More" -> selectedTab = "Profile"
            selectedTab == "Notifications" -> selectedTab = "Home"
            selectedTab == "BillPaymentHistory" -> selectedTab = "Services"
            selectedTab == "KYC" -> selectedTab = "AccountUpgrade"
            selectedTab in setOf("HelpCenter", "EditProfile", "ChangePassword", "TransactionPIN", "DeviceSessions", "Beneficiaries", "AccountUpgrade") -> selectedTab = "Profile"
            else -> selectedTab = "Home"
        }
    }


    var isRestoringSession by remember { mutableStateOf(true) }
    var sessionRestoreMessage by remember { mutableStateOf<String?>(null) }
    var initialRestoreComplete by remember { mutableStateOf(false) }

    val expireSession = rememberUpdatedState(newValue = {
        if (authToken != null) {
            sessionStore.clear()
            authToken = null
            currentUser = null
            profilePhoto = null
            profileEmail = ""; profilePhone = ""; profileAddress = ""
            accountTier = 1; accountStatus = "active"; accountStatusLoaded = false; accountStatusLoading = false; latestKycStatus = "not_submitted"
            isDemoSession = false
            selectedTab = "Home"
            selectedService = null
            transactionReceipt = null
            balance = 0.0
            transactions.clear()
            serverTransactions.clear()
            historyLoading = false
            historyError = null
            historyUpdatedAt = null
            historyRefreshMessage = null
            sessionRestoreMessage = "You were signed out after 5 minutes of inactivity."
        }
    })
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> {
                    sessionStore.markBackgrounded()
                    if (BiometricSecurityStore.isEnabled(context) && authToken != null) biometricLocked = true
                }
                Lifecycle.Event.ON_START -> {
                    if (initialRestoreComplete && sessionStore.resumeFromBackground()) {
                        expireSession.value.invoke()
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        val expiredWhileClosed = sessionStore.resumeFromBackground()
        if (expiredWhileClosed) sessionStore.clear()
        val savedSession = if (expiredWhileClosed) null else sessionStore.load()
        if (savedSession != null) {
            if (BiometricSecurityStore.isEnabled(context)) biometricLocked = true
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
        initialRestoreComplete = true
    }

    LaunchedEffect(authToken, isDemoSession, selectedTab) {
        val token = authToken
        if (token == null || isDemoSession) {
            unreadNotificationCount = 0
        } else if (selectedTab == "Home") {
            while (true) {
                runCatching { WalletApi.getNotifications(token).second }
                    .onSuccess { unreadNotificationCount = it }
                delay(30_000)
            }
        } else {
            runCatching { WalletApi.getNotifications(token).second }
                .onSuccess { unreadNotificationCount = it }
        }
    }

    LaunchedEffect(authToken, isDemoSession) {
        val token = authToken
        if (token == null || isDemoSession) {
            profilePhoto = null
            profilePhotoMessage = null
        } else {
            profilePhotoLoading = true
            try {
                val bytes = WalletApi.getProfilePhoto(token)
                profilePhoto = bytes?.let { BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() }
            } catch (error: Exception) {
                profilePhotoMessage = error.message ?: "Could not load your profile photo."
            } finally {
                profilePhotoLoading = false
            }
        }
    }

    LaunchedEffect(authToken, selectedTab, isDemoSession) {
        val token = authToken
        if (token != null && !isDemoSession && selectedTab in setOf("Home", "Profile", "AccountUpgrade", "KYC")) {
            accountStatusLoading = true
            try {
                val profile = WalletApi.getCustomerProfile(token)
                currentUser = profile.fullName
                profileEmail = profile.email
                profilePhone = profile.phone
                profileAddress = profile.address
                accountTier = profile.accountTier
                accountStatus = profile.accountStatus
                latestKycStatus = profile.latestKycStatus
                accountStatusLoaded = true
            } catch (error: Exception) {
                sessionRestoreMessage = error.message ?: "Your profile could not be refreshed."
            } finally {
                accountStatusLoading = false
            }
        } else if (isDemoSession) {
            accountTier = 1
            accountStatus = "demo"
            latestKycStatus = "not_submitted"
            accountStatusLoaded = true
            accountStatusLoading = false
        }
    }

    MaterialTheme(
        colorScheme = if (isLightTheme) lightColorScheme(
            primary = Teal, onPrimary = Color.White, secondary = KoboGreenLight,
            onSecondary = Ink, background = Canvas, onBackground = Ink,
            surface = CardSurface, onSurface = Ink, surfaceVariant = ElevatedSurface,
            onSurfaceVariant = Muted, outline = OutlineColor
        ) else darkColorScheme(
            primary = Teal, onPrimary = Color.White, primaryContainer = KoboGreenContainer,
            onPrimaryContainer = Ink, secondary = KoboGreenLight, onSecondary = Color(0xFF071426),
            background = Canvas, onBackground = Ink, surface = CardSurface, onSurface = Ink,
            surfaceVariant = ElevatedSurface, onSurfaceVariant = Muted, outline = OutlineColor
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
                showBiometricLogin = sessionStore.load() != null && BiometricSecurityStore.canAuthenticate(context),
                onBiometricLogin = {
                    val savedSession = sessionStore.load()
                    val activity = context as? FragmentActivity
                    if (savedSession == null) {
                        sessionRestoreMessage = "Sign in with your password once to enable fingerprint quick login."
                    } else if (activity == null || !BiometricSecurityStore.canAuthenticate(context)) {
                        sessionRestoreMessage = "Biometric authentication is not available on this device."
                    } else {
                        authenticateForMarkPay(activity) { success ->
                            if (success) scope.launch {
                                try {
                                    val serverBalance = WalletApi.getWalletBalance(savedSession.token)
                                    refreshServerHistory(savedSession.token)
                                    authToken = savedSession.token
                                    currentUser = savedSession.fullName
                                    isDemoSession = false
                                    balance = serverBalance
                                    sessionRestoreMessage = null
                                } catch (failure: Exception) {
                                    sessionRestoreMessage = failure.message ?: "Fingerprint sign-in could not restore your session. Use your password."
                                }
                            }
                        }
                    }
                },
                onExploreDemo = {
                    sessionStore.clear()
                    authToken = null
                    serverTransactions.clear()
                    transactions.clear()
                    historyError = null
                    isDemoSession = true
                    currentUser = "Demo customer"
                    profileEmail = ""; profilePhone = ""; profileAddress = ""
                    accountTier = 1; accountStatus = "demo"; accountStatusLoaded = true; accountStatusLoading = false; latestKycStatus = "not_submitted"
                    balance = 125000.0
                }
            )
        } else if (biometricLocked) {
            BiometricLockScreen(
                onUnlock = {
                    val activity = context as? FragmentActivity
                    if (activity != null && BiometricSecurityStore.canAuthenticate(context)) {
                        authenticateForMarkPay(activity) { success -> if (success) biometricLocked = false }
                    }
                },
                onUsePassword = {
                    authToken?.let { token -> scope.launch { runCatching { WalletApi.revokeCurrentDeviceSession(token) } } }
                    sessionStore.clear()
                    authToken = null
                    currentUser = null
                    profilePhoto = null
                    profileEmail = ""; profilePhone = ""; profileAddress = ""
                    accountTier = 1; accountStatus = "active"; accountStatusLoaded = false; accountStatusLoading = false; latestKycStatus = "not_submitted"
                    isDemoSession = false; balance = 0.0
                    serverTransactions.clear(); transactions.clear()
                    biometricLocked = false
                    biometricEnabled = false
                    BiometricSecurityStore.setEnabled(context, false)
                    selectedTab = "Home"
                    sessionRestoreMessage = "Sign in with your account password to continue."
                }
            )
        } else {
        Scaffold(
            containerColor = Canvas,
            topBar = {
                if (selectedTab == "Home" && selectedService == null && transactionReceipt == null) {
                    HomeHeader(currentUser ?: "Customer", profilePhoto, unreadNotificationCount,
                        { selectedTab = "Notifications" }, { selectedTab = "Settings" })
                }
            },
            bottomBar = {
                if (selectedService == null && transactionReceipt == null && selectedTab !in setOf("Notifications", "KYC", "Beneficiaries", "EditProfile", "ChangePassword", "TransactionPIN", "AccountUpgrade", "DeviceSessions", "Settings", "Savings", "HelpCenter", "BillPaymentHistory")) NavigationBar(containerColor = CardSurface) {
                    listOf("Home", "Wallet", "Services", "Profile", "More").forEach { item ->
                        NavigationBarItem(
                            selected = selectedTab == item,
                            onClick = { selectedTab = item },
                            icon = {
                                Icon(
                                    imageVector = when (item) {
                                        "Home" -> Icons.Filled.Home
                                        "Wallet" -> Icons.Filled.AccountBalanceWallet
                                        "Services" -> Icons.Filled.GridView
                                        "Profile" -> Icons.Filled.Person
                                        else -> Icons.Filled.MoreVert
                                    },
                                    contentDescription = item
                                )
                            },
                            label = { Text(item) }
                        )
                    }
                }
            }
        ) { padding ->
            when {
                selectedBillPayment != null -> BillPaymentReceiptScreen(
                    token = authToken!!,
                    item = selectedBillPayment!!,
                    onBack = { selectedBillPayment = null }
                )
                transactionReceipt != null -> TransactionReceiptScreen(
                    receipt = transactionReceipt!!,
                    onBack = { transactionReceipt = null }
                )
                selectedService != null -> {
                    val service = selectedService!!
                    if (service.name == "Add money" && !isDemoSession && authToken != null) {
                        PaystackDepositScreen(
                            token = authToken!!,
                            onBack = { selectedService = null },
                            onVerified = { WalletApi.getWalletBalance(authToken!!) },
                            onDepositComplete = { amount, newBalance, reference ->
                                selectedService = null
                                balance = newBalance
                                transactionReceipt = TransactionReceipt(
                                    "Deposit", amount, reference,
                                    java.text.SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(java.util.Date()),
                                    "Paystack test", "Successful", "Test-mode deposit verified by the wallet server."
                                )
                                scope.launch { refreshServerHistory(authToken!!) }
                            }
                        )
                    } else if (service.name in setOf("Airtime", "Data subscription", "TV", "Electricity", "E-pin")) {
                        BillPaymentsScreen(
                            token = if (isDemoSession) null else authToken,
                            initialService = service.name,
                            onBack = { selectedService = null },
                            onHistory = { selectedService = null; selectedTab = "BillPaymentHistory" }
                        )
                    } else {
                        ServiceFormScreen(
                            service = service,
                            balance = balance,
                            token = authToken,
                            isDemoSession = isDemoSession,
                            onBack = { selectedService = null },
                            onComplete = { amount, target, isCredit ->
                                if (isDemoSession) { if (isCredit) balance += amount else balance -= amount }
                                val transactionDate = java.text.SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(java.util.Date())
                                val withdrawalReference = if (service.name == "Withdraw") "DEMO-WD-${System.currentTimeMillis()}" else null
                                transactions.add(
                                    0,
                                    WalletTransaction(
                                        title = service.name,
                                        detail = if (target.isBlank()) "Wallet funding" else target,
                                        amount = amount,
                                        isCredit = isCredit,
                                        status = "Demo · Not processed",
                                        reference = withdrawalReference,
                                        dateTime = transactionDate
                                    )
                                )
                                selectedService = null
                                if (service.name == "Withdraw" && withdrawalReference != null) {
                                    transactionReceipt = TransactionReceipt(
                                        "Withdrawal", amount, withdrawalReference, transactionDate,
                                        "Bank withdrawal · Demo", "Demo · Not processed",
                                        "This is a demonstration receipt only. No withdrawal request was sent to a bank and no funds were transferred."
                                    )
                                }
                            }
                        )
                    }
                }
                else -> when (selectedTab) {
                    "BillPaymentHistory" -> BillPaymentHistoryScreen(
                        token = authToken!!,
                        onBack = { selectedTab = "Services" },
                        onOpenDetails = { selectedBillPayment = it }
                    )
                    "DeviceSessions" -> DeviceSessionsScreen(token = authToken!!, onBack = { selectedTab = "Profile" })
                    "HelpCenter" -> HelpCenterScreen(onBack = { selectedTab = "Profile" })
                    "Notifications" -> NotificationsScreen(token = authToken, onBack = { selectedTab = "Home" }, onUnreadCountChanged = { unreadNotificationCount = it })
                    "More" -> MoreScreen(
                        onBack = { selectedTab = "Home" },
                        onHelp = { selectedTab = "HelpCenter" },
                        onNotifications = { selectedTab = "Notifications" },
                        onBeneficiaries = { if (!isDemoSession) selectedTab = "Beneficiaries" },
                        onSavings = { selectedTab = "Savings" },
                        onAdminChat = { selectedTab = "AdminChat" }
                    )
                    "AdminChat" -> AdminChatComingSoonScreen(onBack = { selectedTab = "More" })
                    "Savings" -> SavingsScreen(
                        onBack = { selectedTab = "Home" },
                        onQuickSavings = { selectedTab = "QuickSavings" },
                        onTargetLockSavings = { selectedTab = "TargetLockSavings" }
                    )
                    "QuickSavings" -> SavingsProductScreen(
                        title = "Quick Savings",
                        subtitle = "Flexible savings for goals you may need sooner.",
                        description = "Quick Savings is designed for flexible contributions and access under clearly published plan rules. Before activation, MARKPAY will show eligible contribution methods, withdrawal conditions, fees and any approved returns.",
                        icon = Icons.Filled.AccountBalance,
                        onBack = { selectedTab = "Savings" }
                    )
                    "TargetLockSavings" -> SavingsProductScreen(
                        title = "Target Lock Savings",
                        subtitle = "A dedicated plan for a defined savings target.",
                        description = "Choose a target amount and intended timeframe. Funds will be subject to the approved lock period, maturity date and early-withdrawal conditions. These terms will be shown separately from Quick Savings before activation.",
                        icon = Icons.Filled.VerifiedUser,
                        onBack = { selectedTab = "Savings" }
                    )
                    "Settings" -> AppSettingsScreen(
                        isLightTheme = isLightTheme,
                        onThemeChanged = { isLightTheme = it },
                        onBack = { selectedTab = "More" }
                    )
                    "AccountUpgrade" -> AccountUpgradeScreen(
                        accountTier = accountTier, accountStatus = accountStatus, accountStatusLoaded = accountStatusLoaded, latestKycStatus = latestKycStatus,
                        onBack = { selectedTab = "Profile" },
                        onOpenIdentity = { kycInitialType = "national_id"; selectedTab = "KYC" },
                        onOpenAddress = { kycInitialType = "proof_of_address"; selectedTab = "KYC" }
                    )
                    "TransactionPIN" -> TransactionPinScreen(
                        token = authToken!!, onBack = { selectedTab = "Profile" }
                    )
                    "EditProfile" -> EditProfileScreen(
                        token = authToken!!, fullName = currentUser ?: "", address = profileAddress,
                        onBack = { selectedTab = "Profile" },
                        onSaved = { profile -> currentUser = profile.fullName; profileEmail = profile.email; profilePhone = profile.phone; profileAddress = profile.address; selectedTab = "Profile" }
                    )
                    "ChangePassword" -> ChangePasswordScreen(
                        token = authToken!!, onBack = { selectedTab = "Profile" },
                        onPasswordChanged = {
                            sessionStore.clear(); authToken = null; currentUser = null; profilePhoto = null
                            profileEmail = ""; profilePhone = ""; profileAddress = ""
                            accountTier = 1; accountStatus = "active"; accountStatusLoaded = false; accountStatusLoading = false; latestKycStatus = "not_submitted"
                            isDemoSession = false; balance = 0.0
                            serverTransactions.clear(); transactions.clear(); selectedTab = "Home"
                            sessionRestoreMessage = "Your password was changed successfully. Sign in again with your new password."
                        }
                    )
                    "KYC" -> KycScreen(token = authToken!!, accountTier = accountTier, initialDocumentType = kycInitialType, onBack = { selectedTab = "AccountUpgrade" })
                    "Beneficiaries" -> SavedBeneficiariesScreen(token = authToken!!, onBack = { selectedTab = "Profile" })
                    "Home" -> HomeScreen(
                        padding = padding,
                        balance = balance,
                        customerName = currentUser ?: "Customer",
                        accountTier = accountTier, accountStatus = accountStatus, accountStatusLoaded = accountStatusLoaded, accountStatusLoading = accountStatusLoading,
                        profilePhoto = profilePhoto,
                        transactions = (serverTransactions + transactions).sortedByDescending { it.dateTime ?: "" },
                        isDemoSession = isDemoSession,
                        isBalanceRefreshing = balanceRefreshing,
                        balanceError = balanceError,
                        balanceUpdatedAt = balanceUpdatedAt,
                        unreadNotificationCount = unreadNotificationCount,
                        onRefreshBalance = {
                            if (!isDemoSession) authToken?.let { token ->
                                scope.launch {
                                    balanceRefreshing = true
                                    balanceError = null
                                    try {
                                        balance = WalletApi.getWalletBalance(token)
                                        val profile = WalletApi.getCustomerProfile(token)
                                        accountTier = profile.accountTier
                                        accountStatus = profile.accountStatus
                                        latestKycStatus = profile.latestKycStatus
                                        accountStatusLoaded = true
                                        balanceUpdatedAt = java.text.SimpleDateFormat("hh:mm a", Locale.getDefault()).format(java.util.Date())
                                    } catch (error: Exception) {
                                        balanceError = error.message ?: "Could not refresh your wallet balance."
                                    } finally { balanceRefreshing = false }
                                }
                            }
                        },
                        onServiceSelected = { selectedService = it },
                        onViewAllTransactions = { selectedTab = "Wallet" },
                        onNotificationsClick = { selectedTab = "Notifications" },
                        onOpenQuickSavings = { selectedTab = "QuickSavings" },
                        onOpenTargetLockSavings = { selectedTab = "TargetLockSavings" }
                    )
                    "Wallet" -> ActivityScreen(
                        padding = padding,
                        transactions = serverTransactions + transactions,
                        isDemoSession = isDemoSession,
                        isLoading = historyLoading,
                        isLoadingMore = historyLoadingMore,
                        hasMore = historyHasMore,
                        error = historyError,
                        updatedAt = historyUpdatedAt,
                        refreshMessage = historyRefreshMessage,
                        onRefresh = { authToken?.let { token -> scope.launch { refreshServerHistory(token) } } },
                        onLoadMore = { authToken?.let { token -> scope.launch { loadMoreServerHistory(token) } } },
                        onReceiptClick = { transaction ->
                            transaction.reference?.let { reference ->
                                val isDemo = transaction.status.startsWith("Demo")
                                val displayStatus = transaction.status.substringBefore(" · ")
                                val note = when {
                                    isDemo -> "Demonstration record only. No bank, biller or payment provider was contacted and no real funds were moved."
                                    displayStatus == "Successful" -> "The wallet server reports this Paystack test deposit as successful. This is not a live-money receipt."
                                    displayStatus == "Pending" -> "This transaction is still pending. Do not treat the funds as available until the wallet server confirms success."
                                    displayStatus == "Failed" -> "The wallet server reports that this transaction failed. No successful deposit is recorded."
                                    else -> "Transaction status is shown as returned by the wallet server. Contact support if you need help."
                                }
                                transactionReceipt = TransactionReceipt(
                                    if (transaction.title == "Withdraw") "Withdrawal" else transaction.title,
                                    transaction.amount, reference, transaction.dateTime ?: "Date unavailable",
                                    if (isDemo) "Demo simulation" else "Paystack test", transaction.status, note
                                )
                            }
                        }
                    )
                    "Services" -> PaymentServicesScreen(padding) { selectedService = it }
                    else -> ProfileScreen(
                        padding = padding,
                        customerName = currentUser ?: "Customer",
                        email = profileEmail, phone = profilePhone, address = profileAddress,
                        accountTier = accountTier, accountStatus = accountStatus, accountStatusLoaded = accountStatusLoaded,
                        onEditProfile = { selectedTab = "EditProfile" },
                        onOpenHelpCenter = { selectedTab = "HelpCenter" },
                        onChangePassword = { selectedTab = "ChangePassword" },
                        biometricEnabled = biometricEnabled,
                        onToggleBiometric = {
                            val activity = context as? FragmentActivity
                            if (activity != null && BiometricSecurityStore.canAuthenticate(context)) {
                                authenticateForMarkPay(activity) { success ->
                                    if (success) {
                                        val enabled = !biometricEnabled
                                        BiometricSecurityStore.setEnabled(context, enabled)
                                        biometricEnabled = enabled
                                    }
                                }
                            }
                        },
                        onManageTransactionPin = { selectedTab = "TransactionPIN" },
                        onOpenSessions = { if (!isDemoSession) selectedTab = "DeviceSessions" },
                        onOpenAccountUpgrade = { selectedTab = "AccountUpgrade" },
                        profilePhoto = profilePhoto,
                        photoLoading = profilePhotoLoading,
                        photoMessage = profilePhotoMessage,
                        onPhotoSelected = { bytes, mimeType ->
                            authToken?.let { token ->
                                scope.launch {
                                    profilePhotoLoading = true
                                    profilePhotoMessage = null
                                    try {
                                        WalletApi.uploadProfilePhoto(token, bytes, mimeType)
                                        profilePhoto = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
                                        profilePhotoMessage = "Your profile photo has been updated."
                                    } catch (error: Exception) {
                                        profilePhotoMessage = error.message ?: "Profile photo could not be uploaded."
                                    } finally {
                                        profilePhotoLoading = false
                                    }
                                }
                            }
                        },
                        onRemovePhoto = {
                            authToken?.let { token ->
                                scope.launch {
                                    profilePhotoLoading = true
                                    profilePhotoMessage = null
                                    try {
                                        WalletApi.deleteProfilePhoto(token)
                                        profilePhoto = null
                                        profilePhotoMessage = "Your profile photo has been removed."
                                    } catch (error: Exception) {
                                        profilePhotoMessage = error.message ?: "Profile photo could not be removed."
                                    } finally {
                                        profilePhotoLoading = false
                                    }
                                }
                            }
                        },
                        kycEnabled = !isDemoSession,
                        onOpenBeneficiaries = { if (!isDemoSession) selectedTab = "Beneficiaries" },
                        onOpenMore = { selectedTab = "More" },
                        onOpenSettings = { selectedTab = "Settings" },
                        onLogout = {
                            // Keep the encrypted, short-lived session only when this device can
                            // authenticate biometrically. The login screen can then offer a
                            // biometric alternative after sign-out; the session remains protected
                            // by Android Keystore encryption and BiometricPrompt.
                            val canUseBiometricSignIn = !isDemoSession && sessionStore.load() != null &&
                                BiometricSecurityStore.canAuthenticate(context)
                            if (canUseBiometricSignIn) {
                                BiometricSecurityStore.setEnabled(context, true)
                                biometricEnabled = true
                            } else {
                                authToken?.takeUnless { isDemoSession }?.let { token ->
                                    scope.launch { runCatching { WalletApi.revokeCurrentDeviceSession(token) } }
                                }
                                sessionStore.clear()
                                BiometricSecurityStore.setEnabled(context, false)
                                biometricEnabled = false
                            }
                            authToken = null
                            currentUser = null
                            profilePhoto = null
                            profileEmail = ""; profilePhone = ""; profileAddress = ""
                            accountTier = 1; accountStatus = "active"; accountStatusLoaded = false; accountStatusLoading = false; latestKycStatus = "not_submitted"
                            isDemoSession = false
                            balance = 0.0
                            serverTransactions.clear()
                            transactions.clear()
                            historyError = null
                            biometricLocked = false
                            selectedTab = "Home"
                        }
                    )
                }
            }
        }
        }
    }
}


@Composable
private fun AccountUpgradeScreen(
    accountTier: Int,
    accountStatus: String,
    accountStatusLoaded: Boolean,
    latestKycStatus: String,
    onBack: () -> Unit,
    onOpenIdentity: () -> Unit,
    onOpenAddress: () -> Unit
) {
    val reviewPending = latestKycStatus == "pending"
    Column(Modifier.fillMaxSize().background(Canvas).verticalScroll(rememberScrollState()).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(13.dp)) {
        TextButton(onClick = onBack) { Text("‹  Back to profile", color = Teal) }
        Text("Wallet account upgrade", color = Ink, fontSize = 25.sp, fontWeight = FontWeight.Bold)
        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = ElevatedSurface),
            shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("CURRENT ACCOUNT", color = Muted, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Text(if (accountStatusLoaded) "Tier $accountTier" else "Account status unavailable", color = Color(0xFFFFC94A), fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text(if (accountStatusLoaded) accountStatus.replaceFirstChar { it.uppercase() } else "Please refresh your profile", color = if (accountStatusLoaded && accountStatus == "active") Success else Muted, fontSize = 13.sp)
                if (reviewPending) Text("Your latest verification document is under review.", color = Color(0xFFFFD18A), fontSize = 13.sp)
                else if (latestKycStatus == "rejected") Text("Your latest verification submission was not approved. Review the administrator's feedback and submit again.", color = Color(0xFFFFB4B4), fontSize = 13.sp)
            }
        }
        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = ElevatedSurface),
            shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("Tier 1 · Basic", color = Ink, fontWeight = FontWeight.Bold)
                Text("Available after account registration.", color = Muted, fontSize = 13.sp)
                Text(if (!accountStatusLoaded) "Checking status…" else if (accountTier >= 1) "Completed" else "Not active", color = if (accountStatusLoaded) Success else Muted, fontSize = 13.sp)
            }
        }
        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = ElevatedSurface),
            shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text("Tier 2 · Identity verified", color = Ink, fontWeight = FontWeight.Bold)
                Text("Requires an identity document approved by MarkPay's authorized review team.", color = Muted, fontSize = 13.sp)
                if (!accountStatusLoaded) {
                    Text("Checking account status…", color = Muted, fontSize = 13.sp)
                } else if (accountTier >= 2) {
                    Text("Completed", color = Success, fontSize = 13.sp)
                } else {
                    Button(onClick = onOpenIdentity, enabled = !reviewPending, modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Teal)) {
                        Text(if (reviewPending) "Verification pending" else "Verify identity", color = Color.White)
                    }
                }
            }
        }
        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = ElevatedSurface),
            shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text("Tier 3 · Enhanced verification", color = Ink, fontWeight = FontWeight.Bold)
                Text("Requires approved identity verification and an approved proof-of-address document.", color = Muted, fontSize = 13.sp)
                when {
                    !accountStatusLoaded -> Text("Checking account status…", color = Muted, fontSize = 13.sp)
                    accountTier >= 3 -> Text("Completed", color = Success, fontSize = 13.sp)
                    accountTier < 2 -> Text("Complete Tier 2 first.", color = Muted, fontSize = 13.sp)
                    reviewPending -> Text("Your latest verification is under review.", color = Color(0xFFFFD18A), fontSize = 13.sp)
                    else -> Button(onClick = onOpenAddress, enabled = accountStatusLoaded, modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Teal)) {
                        Text("Verify address", color = Color.White)
                    }
                }
            }
        }
        Text("Your tier changes only after the required documents have been reviewed and approved. No account limits are displayed until MarkPay's approved tier rules are configured.",
            color = Muted, fontSize = 13.sp)
    }
}

@Composable
private fun TransactionPinScreen(token: String, onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    var status by remember { mutableStateOf<TransactionPinStatus?>(null) }
    var loading by remember { mutableStateOf(true) }
    var saving by remember { mutableStateOf(false) }
    var currentPassword by remember { mutableStateOf("") }
    var currentPin by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var resetWithPassword by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var message by remember { mutableStateOf<String?>(null) }

    suspend fun refreshStatus() {
        loading = true
        error = null
        try {
            status = WalletApi.getTransactionPinStatus(token)
        } catch (failure: Exception) {
            error = failure.message ?: "Transaction PIN status could not be loaded."
        } finally { loading = false }
    }
    LaunchedEffect(token) { refreshStatus() }
    LaunchedEffect(status?.isLocked, status?.pinDigits) {
        if (status?.isLocked == true || status?.pinDigits == 6) resetWithPassword = true
    }

    Column(Modifier.fillMaxSize().background(Canvas).verticalScroll(rememberScrollState()).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(13.dp)) {
        TextButton(onClick = onBack) { Text("‹  Back to profile", color = Teal) }
        Text("Transaction PIN", color = Ink, fontSize = 25.sp, fontWeight = FontWeight.Bold)
        if (status == null) {
            Text(if (loading) "Loading security status…" else error ?: "Transaction PIN status is unavailable.",
                color = if (loading) Muted else Color(0xFFFFB4B4), fontSize = 13.sp)
            if (!loading) TextButton(onClick = { scope.launch { refreshStatus() } }) {
                Text("Try again", color = Teal)
            }
        } else {
            val isSet = status!!.isSet
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = ElevatedSurface),
                shape = RoundedCornerShape(15.dp)) {
                Row(Modifier.fillMaxWidth().padding(15.dp), horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically) {
                    Text("PIN status", color = Ink, fontWeight = FontWeight.SemiBold)
                    Text(if (isSet) "SET" else "NOT SET", color = if (isSet) Success else Color(0xFFFFD18A),
                        fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
            if (status?.pinDigits == 6) {
                Text("Your previous PIN has six digits. Reset it once with your account password to switch securely to a four-digit PIN.",
                    color = Color(0xFFFFD18A), fontSize = 13.sp)
            }
            if (status?.isLocked == true) {
                Text("PIN verification is temporarily locked after repeated incorrect attempts. Reset it using your account password.",
                    color = Color(0xFFFFD18A), fontSize = 13.sp)
            }
            if (!isSet || resetWithPassword) {
                OutlinedTextField(value = currentPassword, onValueChange = { currentPassword = it; error = null },
                    modifier = Modifier.fillMaxWidth(), label = { Text("Account password") }, singleLine = true,
                    visualTransformation = PasswordVisualTransformation())
            } else {
                OutlinedTextField(value = currentPin, onValueChange = { currentPin = it.filter(Char::isDigit).take(4); error = null },
                    modifier = Modifier.fillMaxWidth(), label = { Text("Current transaction PIN") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    visualTransformation = PasswordVisualTransformation())
            }
            OutlinedTextField(value = newPin, onValueChange = { newPin = it.filter(Char::isDigit).take(4); error = null },
                modifier = Modifier.fillMaxWidth(), label = { Text(if (isSet) "New transaction PIN" else "Create four-digit PIN") },
                singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                visualTransformation = PasswordVisualTransformation())
            OutlinedTextField(value = confirmPin, onValueChange = { confirmPin = it.filter(Char::isDigit).take(4); error = null },
                modifier = Modifier.fillMaxWidth(), label = { Text("Confirm new PIN") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                visualTransformation = PasswordVisualTransformation())
            if (isSet && status!!.pinDigits != 6 && !status!!.isLocked) {
                TextButton(onClick = { resetWithPassword = !resetWithPassword; error = null; currentPassword = ""; currentPin = "" }) {
                    Text(if (resetWithPassword) "Use current PIN" else "Forgot PIN? Reset with account password", color = Teal)
                }
            }
            error?.let { Text(it, color = Color(0xFFFFB4B4), fontSize = 13.sp) }
            message?.let { Text(it, color = Success, fontSize = 13.sp) }
            Button(onClick = {
                when {
                    !isSet && currentPassword.isBlank() -> error = "Enter your account password."
                    isSet && resetWithPassword && currentPassword.isBlank() -> error = "Enter your account password."
                    isSet && !resetWithPassword && !WalletValidation.isValidTransactionPin(currentPin) -> error = "Enter your current four-digit PIN."
                    !WalletValidation.isValidTransactionPin(newPin) -> error = "Your new PIN must contain four digits."
                    newPin != confirmPin -> error = "The new PINs do not match."
                    currentPin == newPin && !resetWithPassword -> error = "Choose a different PIN."
                    else -> {
                        saving = true; error = null; message = null
                        scope.launch {
                            try {
                                when {
                                    !isSet -> WalletApi.createTransactionPin(token, currentPassword, newPin)
                                    resetWithPassword -> WalletApi.resetTransactionPin(token, currentPassword, newPin)
                                    else -> WalletApi.changeTransactionPin(token, currentPin, newPin)
                                }
                                currentPassword = ""; currentPin = ""; newPin = ""; confirmPin = ""; resetWithPassword = false
                                message = "Transaction PIN updated successfully."
                                refreshStatus()
                            } catch (failure: Exception) {
                                error = failure.message ?: "Transaction PIN could not be updated."
                            } finally { saving = false }
                        }
                    }
                }
            }, enabled = !saving && !loading, modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = Teal)) {
                Text(if (saving) "Updating…" else if (isSet) "Update transaction PIN" else "Create transaction PIN", color = Color.White)
            }
        }
    }
}

@Composable
private fun EditProfileScreen(token: String, fullName: String, address: String, onBack: () -> Unit, onSaved: (CustomerProfile) -> Unit) {
    val scope = rememberCoroutineScope()
    var name by remember(fullName) { mutableStateOf(fullName) }
    var addressText by remember(address) { mutableStateOf(address) }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxSize().background(Canvas).verticalScroll(rememberScrollState()).padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        TextButton(onClick = onBack) { Text("‹  Back to profile", color = Teal) }
        Text("Edit profile", color = Ink, fontSize = 25.sp, fontWeight = FontWeight.Bold)
        Text("Update your personal details. Login email and phone number are protected and cannot be changed without a separate verification process.", color = Muted, fontSize = 13.sp)
        OutlinedTextField(value = name, onValueChange = { name = it.take(100); error = null }, modifier = Modifier.fillMaxWidth(), label = { Text("Full name") }, singleLine = true)
        OutlinedTextField(value = addressText, onValueChange = { addressText = it.take(300); error = null }, modifier = Modifier.fillMaxWidth(), label = { Text("Home address") }, minLines = 2)
        error?.let { Text(it, color = Color(0xFFFFB4B4), fontSize = 13.sp) }
        message?.let { Text(it, color = Success, fontSize = 13.sp) }
        Button(onClick = {
            if (name.trim().length < 2) { error = "Enter your full name."; return@Button }
            saving = true; error = null; message = null
            scope.launch {
                try { val profile = WalletApi.updateCustomerProfile(token, name, addressText); message = "Profile updated successfully."; onSaved(profile) }
                catch (failure: Exception) { error = failure.message ?: "Your profile could not be updated." }
                finally { saving = false }
            }
        }, enabled = !saving, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Teal)) {
            Text(if (saving) "Saving…" else "Save changes", color = Color.White)
        }
    }
}

@Composable
private fun ChangePasswordScreen(token: String, onBack: () -> Unit, onPasswordChanged: () -> Unit) {
    val scope = rememberCoroutineScope()
    var currentPassword by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var showCurrent by remember { mutableStateOf(false) }
    var showNew by remember { mutableStateOf(false) }
    var showConfirm by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().background(Canvas).verticalScroll(rememberScrollState()).padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        TextButton(onClick = onBack) { Text("‹  Back to profile", color = Teal) }
        Text("Change password", color = Ink, fontSize = 25.sp, fontWeight = FontWeight.Bold)
        Text("Use 10 to 72 characters with letters and numbers. Changing your password signs out all active sessions, including this device.", color = Muted, fontSize = 13.sp)
        OutlinedTextField(value = currentPassword, onValueChange = { currentPassword = it; error = null }, modifier = Modifier.fillMaxWidth(), label = { Text("Current password") }, singleLine = true, visualTransformation = if (showCurrent) androidx.compose.ui.text.input.VisualTransformation.None else PasswordVisualTransformation(), trailingIcon = { TextButton(onClick = { showCurrent = !showCurrent }) { Text(if (showCurrent) "Hide" else "Show") } })
        OutlinedTextField(value = newPassword, onValueChange = { newPassword = it; error = null }, modifier = Modifier.fillMaxWidth(), label = { Text("New password") }, singleLine = true, visualTransformation = if (showNew) androidx.compose.ui.text.input.VisualTransformation.None else PasswordVisualTransformation(), trailingIcon = { TextButton(onClick = { showNew = !showNew }) { Text(if (showNew) "Hide" else "Show") } })
        OutlinedTextField(value = confirmPassword, onValueChange = { confirmPassword = it; error = null }, modifier = Modifier.fillMaxWidth(), label = { Text("Confirm new password") }, singleLine = true, visualTransformation = if (showConfirm) androidx.compose.ui.text.input.VisualTransformation.None else PasswordVisualTransformation(), trailingIcon = { TextButton(onClick = { showConfirm = !showConfirm }) { Text(if (showConfirm) "Hide" else "Show") } })
        error?.let { Text(it, color = Color(0xFFFFB4B4), fontSize = 13.sp) }
        Button(onClick = {
            when {
                currentPassword.isBlank() -> error = "Enter your current password."
                !WalletValidation.isValidCustomerPassword(newPassword) -> error = "Use 10 to 72 characters with letters and numbers (maximum 72 UTF-8 bytes)."
                newPassword != confirmPassword -> error = "The new passwords do not match."
                newPassword == currentPassword -> error = "Choose a password different from your current password."
                else -> { saving = true; error = null; scope.launch {
                    try { WalletApi.changePassword(token, currentPassword, newPassword); onPasswordChanged() }
                    catch (failure: Exception) { error = failure.message ?: "Your password could not be changed." }
                    finally { saving = false }
                } }
            }
        }, enabled = !saving, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Teal)) {
            Text(if (saving) "Updating password…" else "Update password", color = Color.White)
        }
    }
}

@Composable
private fun TransactionReceiptScreen(
    receipt: TransactionReceipt,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val isSuccess = receipt.status == "Successful"
    Column(
        modifier = Modifier.fillMaxSize().background(Color(0xFFF5F6F8)).verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("‹  Back", color = Color(0xFF252B33)) }
            Text("Transaction Details", color = Color(0xFF252B33), fontSize = 17.sp, fontWeight = FontWeight.Bold)
        }
        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)) {
            Column(Modifier.fillMaxWidth().padding(22.dp), verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally) {
                Text("₦${formatMoney(receipt.amount)}", color = Color(0xFF252B33), fontSize = 30.sp, fontWeight = FontWeight.Bold)
                Surface(color = Color(0xFFE6F8F3), shape = RoundedCornerShape(7.dp)) {
                    Text(if (isSuccess) "Successful" else receipt.status, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        color = Color(0xFF18B995), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Order Amount", color = Color(0xFF8A9098), fontSize = 13.sp)
                    Text("₦${formatMoney(receipt.amount)}", color = Color(0xFF252B33), fontSize = 13.sp, fontWeight = FontWeight.Medium)
                }
            }
        }
        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White),
            shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(0.dp)) {
                ReceiptTableRow("Date/Time", receipt.dateTime, Color(0xFF4D535B))
                ReceiptTableRow("Transaction Type", receipt.transactionType, Color(0xFF4D535B))
                ReceiptTableRow("Paid with", receipt.method, Color(0xFF4D535B))
                ReceiptTableRow("Status", receipt.status, if (isSuccess) Color(0xFF18B995) else Color(0xFFCA8A28))
                ReceiptTableRow("Transaction No.", receipt.reference, Color(0xFF4D535B))
            }
        }
        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("More support", color = Color(0xFF252B33), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text(receipt.note, color = Color(0xFF777E87), fontSize = 12.sp)
            }
        }
        Button(
            onClick = {
                val receiptUri = createReceiptImage(context, receipt)
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "image/png"
                    putExtra(Intent.EXTRA_STREAM, receiptUri)
                    clipData = android.content.ClipData.newUri(context.contentResolver, "MarkPay receipt", receiptUri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(intent, "Share MarkPay receipt"))
            },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF20C69A))
        ) { Text("Send Receipt", color = Color.White) }
        Text("Keep this receipt for your records.", color = Color(0xFF858B93), fontSize = 12.sp)
    }
}

private fun createReceiptImage(context: android.content.Context, receipt: TransactionReceipt): Uri {
    val width = 1080; val height = 1900
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = NativeCanvas(bitmap)
    val navy = android.graphics.Color.rgb(255, 255, 255)
    val card = android.graphics.Color.rgb(255, 255, 255)
    val orange = android.graphics.Color.rgb(32, 198, 154)
    val white = android.graphics.Color.rgb(37, 43, 51)
    val muted = android.graphics.Color.rgb(130, 137, 146)
    val green = android.graphics.Color.rgb(24, 185, 149)
    val amber = android.graphics.Color.rgb(202, 138, 40)
    canvas.drawColor(android.graphics.Color.rgb(245, 246, 248))
    val backgroundPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = card }
    canvas.drawRoundRect(RectF(48f, 48f, 1032f, 1432f), 42f, 42f, backgroundPaint)
    backgroundPaint.color = orange
    canvas.drawRoundRect(RectF(48f, 48f, 1032f, 330f), 42f, 42f, backgroundPaint)
    backgroundPaint.color = navy
    canvas.drawRect(48f, 260f, 1032f, 330f, backgroundPaint)
    fun drawText(value: String, x: Float, y: Float, size: Float, color: Int, bold: Boolean = false) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color; textSize = size; typeface = Typeface.create("sans-serif", if (bold) Typeface.BOLD else Typeface.NORMAL) }
        canvas.drawText(value, x, y, p)
    }
    fun drawWrapped(value: String, x: Float, startY: Float, maxWidth: Float, size: Float, color: Int): Float {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = size; this.color = color }
        var y = startY; var line = ""
        value.split(Regex("\\s+")).forEach { word ->
            val candidate = if (line.isEmpty()) word else "$line $word"
            if (p.measureText(candidate) > maxWidth && line.isNotEmpty()) { canvas.drawText(line, x, y, p); y += size + 12f; line = word } else line = candidate
        }
        if (line.isNotEmpty()) { canvas.drawText(line, x, y, p); y += size + 12f }
        return y
    }
    drawText("MARKPAY", 100f, 165f, 58f, navy, true)
    drawText("Transaction Details", 100f, 390f, 28f, white, true)
    drawText(receipt.transactionType.uppercase(Locale.ROOT), 100f, 455f, 40f, white, true)
    drawText("₦${formatMoney(receipt.amount)}", 100f, 565f, 76f, white, true)
    val statusColor = if (receipt.status.equals("Successful", true)) green else amber
    drawText("STATUS  ·  ${receipt.status.uppercase(Locale.ROOT)}", 100f, 635f, 26f, statusColor, true)
    val divider = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.rgb(225, 228, 232); strokeWidth = 2f }
    canvas.drawLine(100f, 700f, 980f, 700f, divider)
    val rows = listOf(
        "STATUS" to receipt.status,
        "TRANSACTION TYPE" to receipt.transactionType,
        "PAYMENT METHOD" to receipt.method,
        "DATE & TIME" to receipt.dateTime,
        "REFERENCE" to receipt.reference
    )
    var y = 750f
    rows.forEachIndexed { index, (label, value) ->
        val rowTop = y - 30f
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = muted; textSize = 22f; typeface = Typeface.create("sans-serif", Typeface.BOLD)
        }
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (label == "STATUS") statusColor else white
            textSize = 25f; typeface = Typeface.create("sans-serif", Typeface.NORMAL)
        }
        canvas.drawRoundRect(RectF(88f, rowTop, 992f, rowTop + 106f), 12f, 12f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = if (index % 2 == 0) card else navy })
        canvas.drawText(label, 112f, y + 8f, labelPaint)
        val valueLines = value.split(Regex("(?<=.{34})"))
        var valueY = y + 8f
        valueLines.take(2).forEach { line -> canvas.drawText(line, 520f, valueY, valuePaint); valueY += 31f }
        y += 112f
    }
    canvas.drawLine(100f, y - 8f, 980f, y - 8f, divider)
    y += 35f
    drawText("MORE SUPPORT", 100f, y, 21f, muted, true)
    val noteEnd = drawWrapped(receipt.note, 100f, y + 48f, 880f, 24f, white)
    drawText("Thank you for using MARKPAY", 100f, noteEnd + 90f, 25f, orange, true)
    drawText("Keep this receipt for your records.", 100f, noteEnd + 130f, 19f, muted)
    val directory = File(context.cacheDir, "receipts").apply { mkdirs() }
    val file = File(directory, "markpay-receipt-${System.currentTimeMillis()}.png")
    FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    bitmap.recycle()
    return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
}

@Composable
private fun NotificationsScreen(
    token: String?,
    onBack: () -> Unit,
    onUnreadCountChanged: (Int) -> Unit
) {
    var notifications by remember { mutableStateOf<List<CustomerNotification>>(emptyList()) }
    var unreadCount by remember { mutableStateOf(0) }
    var expandedNotificationIds by remember { mutableStateOf(setOf<String>()) }
    var loading by remember { mutableStateOf(true) }
    var updating by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    fun refresh() {
        val currentToken = token ?: return
        scope.launch {
            loading = true
            error = null
            try {
                val result = WalletApi.getNotifications(currentToken)
                notifications = result.first
                unreadCount = result.second
                onUnreadCountChanged(unreadCount)
            } catch (failure: Exception) {
                error = failure.message ?: "Notifications could not be loaded."
            } finally { loading = false }
        }
    }
    LaunchedEffect(token) { if (token == null) loading = false else refresh() }

    Column(Modifier.fillMaxSize().background(Canvas).padding(horizontal = 18.dp, vertical = 16.dp)
        .verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onBack) { Text("‹  Back", color = Teal) }
                Text("Notifications", color = Ink, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            }
            TextButton(onClick = { refresh() }, enabled = !loading && token != null) {
                Text("Refresh", color = Teal)
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(if (unreadCount == 1) "1 unread notification" else "$unreadCount unread notifications",
                color = Muted, fontSize = 13.sp)
            if (unreadCount > 0 && token != null) {
                TextButton(enabled = !updating, onClick = {
                    scope.launch {
                        updating = true
                        try {
                            WalletApi.markAllNotificationsRead(token)
                            notifications = notifications.map { it.copy(readAt = it.readAt ?: "read") }
                            unreadCount = 0
                            onUnreadCountChanged(0)
                        } catch (failure: Exception) {
                            error = failure.message ?: "Could not update notifications."
                        } finally { updating = false }
                    }
                }) { Text(if (updating) "Updating…" else "Mark all as read", color = Teal, fontSize = 13.sp) }
            }
        }
        if (error != null) Text(error!!, color = Color(0xFFFFB4B4), fontSize = 13.sp)
        if (loading && notifications.isEmpty()) {
            Text("Loading notifications…", color = Muted, fontSize = 13.sp)
        } else if (notifications.isEmpty()) {
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = ElevatedSurface),
                shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Icon(Icons.Filled.Notifications, contentDescription = null, tint = Teal, modifier = Modifier.size(34.dp))
                    Text(
                        if (error != null) "Notifications couldn't be loaded" else "You're all caught up",
                        color = Ink, fontSize = 17.sp, fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        if (error != null) "Check your connection and try again. Your notifications have not been deleted."
                        else "Verified wallet and account updates will appear here.",
                        color = Muted, fontSize = 13.sp, textAlign = TextAlign.Center
                    )
                    if (error != null) {
                        OutlinedButton(onClick = { refresh() }, enabled = !loading && token != null) {
                            Text(if (loading) "Retrying…" else "Try again", color = Ink)
                        }
                    }
                }
            }
        } else notifications.forEach { item ->
            Card(onClick = {
                expandedNotificationIds = if (item.id in expandedNotificationIds) expandedNotificationIds - item.id else expandedNotificationIds + item.id
                if (item.readAt == null && token != null) {
                    scope.launch {
                        runCatching { WalletApi.markNotificationRead(token, item.id) }
                            .onSuccess {
                                notifications = notifications.map { n -> if (n.id == item.id) n.copy(readAt = "read") else n }
                                unreadCount = (unreadCount - 1).coerceAtLeast(0)
                                onUnreadCountChanged(unreadCount)
                            }
                            .onFailure { failure ->
                                error = failure.message ?: "Could not update notification."
                            }
                    }
                }
            }, modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(
                containerColor = if (item.readAt == null) Color(0xFF18334D) else ElevatedSurface
            ), shape = RoundedCornerShape(14.dp)) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(item.title, color = Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f))
                        if (item.readAt == null) {
                            Text("NEW", color = Color(0xFFFFB45E), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Text(item.message, color = Muted, fontSize = 13.sp,
                        maxLines = if (item.id in expandedNotificationIds) Int.MAX_VALUE else 1)
                    Text(if (item.id in expandedNotificationIds) "Tap to collapse" else "Tap to expand",
                        color = Teal, fontSize = 11.sp)
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(item.createdAt.replace('T', ' ').take(16), color = Muted, fontSize = 13.sp)
                        if (token != null) {
                            TextButton(enabled = !updating, onClick = {
                                scope.launch {
                                    updating = true
                                    try {
                                        WalletApi.deleteNotification(token, item.id)
                                        notifications = notifications.filterNot { it.id == item.id }
                                        if (item.readAt == null) unreadCount = (unreadCount - 1).coerceAtLeast(0)
                                        onUnreadCountChanged(unreadCount)
                                    } catch (failure: Exception) {
                                        error = failure.message ?: "Notification could not be deleted."
                                    } finally { updating = false }
                                }
                            }) { Text("Delete", color = Color(0xFFFF8A80), fontSize = 12.sp) }
                        }
                        if (item.readAt == null && token != null) {
                            TextButton(enabled = !updating, onClick = {
                                scope.launch {
                                    updating = true
                                    try {
                                        WalletApi.markNotificationRead(token, item.id)
                                        notifications = notifications.map { if (it.id == item.id) it.copy(readAt = "read") else it }
                                        unreadCount = (unreadCount - 1).coerceAtLeast(0)
                                        onUnreadCountChanged(unreadCount)
                                    } catch (failure: Exception) {
                                        error = failure.message ?: "Could not update notification."
                                    } finally { updating = false }
                                }
                            }) { Text("Mark as read", color = Teal, fontSize = 13.sp) }
                        }
                    }
                }
            }
        }
    }
}
@Composable
private fun ReceiptTableRow(label: String, value: String, valueColor: Color = Ink) {
    Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.Top) {
        Text(label, Modifier.weight(0.38f), color = Muted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        Text(value, Modifier.weight(0.62f), color = valueColor, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
    Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFF263B52)))
}

@Composable
private fun ReceiptDetailRow(
    label: String,
    value: String,
    valueColor: Color = Ink
) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(label.uppercase(), color = Muted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        Text(value, color = valueColor, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}
@Composable
private fun AuthScreen(
    onRegister: suspend (String, String, String, String) -> Unit,
    onLogin: suspend (String, String) -> Unit,
    initialMessage: String?,
    isRestoringSession: Boolean,
    showBiometricLogin: Boolean,
    onBiometricLogin: () -> Unit,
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
        MpInitialsLogo(76.dp)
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
            Text(message, color = Color(0xFFB54747), fontSize = 13.sp)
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
        if (!isRegister && showBiometricLogin) {
            OutlinedButton(
                onClick = onBiometricLogin,
                enabled = !isLoading && !isRestoringSession,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Login with fingerprint", color = Ink)
            }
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
            "SECURE SIGN-IN · Some wallet services remain in test/demo mode.",
            color = Muted, fontSize = 13.sp
        )
    }
}

// Home-level actions stay in the app bar; customer support lives under More.
@Composable
private fun HomeHeader(
    customerName: String,
    profilePhoto: ImageBitmap?,
    unreadNotificationCount: Int,
    onNotificationsClick: () -> Unit,
    onSettingsClick: () -> Unit
) {
    Row(Modifier.fillMaxWidth().background(Canvas).padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Surface(Modifier.size(42.dp), shape = RoundedCornerShape(21.dp), color = KoboGreenContainer) {
                Box(contentAlignment = Alignment.Center) {
                    if (profilePhoto != null) Image(bitmap = profilePhoto, contentDescription = "Profile photo",
                        modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                    else Text(customerName.trim().take(1).uppercase(), color = Color(0xFFFFC94A), fontSize = 17.sp, fontWeight = FontWeight.Bold)
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("MARKPAY", color = Ink, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Text("Welcome, " + customerName.substringBefore(' '), color = Muted, fontSize = 13.sp)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onNotificationsClick) {
                Box {
                    Icon(Icons.Filled.Notifications, contentDescription = "Notifications", tint = Ink, modifier = Modifier.size(24.dp))
                    if (unreadNotificationCount > 0) {
                        Text(
                            if (unreadNotificationCount > 99) "99+" else unreadNotificationCount.toString(),
                            modifier = Modifier.align(Alignment.TopEnd).padding(start = 2.dp, bottom = 2.dp),
                            color = Color(0xFFE84B4B),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
            IconButton(onClick = onSettingsClick) {
                Icon(Icons.Filled.Settings, contentDescription = "App settings", tint = Ink, modifier = Modifier.size(23.dp))
            }
        }
    }
}

@Composable
private fun HomeScreen(
    padding: PaddingValues,
    balance: Double,
    customerName: String,
    accountTier: Int,
    accountStatus: String,
    accountStatusLoaded: Boolean,
    accountStatusLoading: Boolean,
    profilePhoto: ImageBitmap?,
    transactions: List<WalletTransaction>,
    isDemoSession: Boolean,
    isBalanceRefreshing: Boolean,
    balanceError: String?,
    balanceUpdatedAt: String?,
    unreadNotificationCount: Int,
    onRefreshBalance: () -> Unit,
    onServiceSelected: (WalletService) -> Unit,
    onViewAllTransactions: () -> Unit,
    onNotificationsClick: () -> Unit,
    onOpenQuickSavings: () -> Unit,
    onOpenTargetLockSavings: () -> Unit
) {
    var balanceVisible by remember { mutableStateOf(true) }
    val recent = transactions.take(2)
    Column(
        modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Card(
            Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF062543))
        ) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(if (isDemoSession) "AVAILABLE BALANCE · DEMO" else "AVAILABLE BALANCE",
                        color = Muted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    IconButton(onClick = { balanceVisible = !balanceVisible }, modifier = Modifier.size(34.dp)) {
                        Icon(
                            imageVector = if (balanceVisible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                            contentDescription = if (balanceVisible) "Hide wallet balance" else "Show wallet balance",
                            tint = Ink,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(if (balanceVisible) "₦${formatMoney(balance)}" else "₦ ••••••",
                            color = Ink, fontSize = 27.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        Text(
                            when {
                                isDemoSession -> "DEMO ACCOUNT"
                                accountStatusLoaded -> "TIER $accountTier · " + accountStatus.uppercase(Locale.ROOT) + " ACCOUNT"
                                accountStatusLoading -> "CHECKING ACCOUNT STATUS…"
                                else -> "ACCOUNT STATUS UNAVAILABLE"
                            },
                            color = Color(0xFFFFC94A), fontSize = 11.sp, fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        when {
                            isDemoSession -> "Demo balance"
                            isBalanceRefreshing -> "Refreshing…"
                            balanceUpdatedAt != null -> "Updated $balanceUpdatedAt"
                            else -> "Wallet balance"
                        },
                        color = Muted, fontSize = 10.sp, textAlign = TextAlign.End
                    )
                }
                if (!balanceError.isNullOrBlank()) {
                    Text(balanceError, color = Color(0xFFFFB4B4), fontSize = 11.sp)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Button(
                        onClick = { onServiceSelected(WalletService("Add money", "＋", "Paystack test checkout")) },
                        modifier = Modifier.weight(1f).height(40.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF073C5B))
                    ) { Text("＋  Add Money", color = Ink, fontSize = 12.sp) }
                    OutlinedButton(
                        onClick = onViewAllTransactions,
                        modifier = Modifier.weight(1f).height(40.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Ink)
                    ) { Text("◷  History", fontSize = 12.sp) }
                    if (!isDemoSession) {
                        IconButton(onClick = onRefreshBalance, enabled = !isBalanceRefreshing,
                            modifier = Modifier.size(40.dp)) {
                            Text(if (isBalanceRefreshing) "…" else "↻", color = Ink, fontSize = 19.sp)
                        }
                    }
                }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Savings plans", color = Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                TextButton(onClick = { onOpenQuickSavings() }) { Text("Explore", color = Color(0xFFFFC94A), fontSize = 12.sp) }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Card(onClick = onOpenQuickSavings, modifier = Modifier.weight(1f), shape = RoundedCornerShape(15.dp), colors = CardDefaults.cardColors(containerColor = ElevatedSurface)) {
                    Column(Modifier.padding(13.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Icon(Icons.Filled.AccountBalance, contentDescription = "Quick Savings", tint = Color(0xFFFFC94A), modifier = Modifier.size(22.dp))
                        Text("Quick Savings", color = Ink, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Text("Flexible contributions and access · Coming soon", color = Teal, fontSize = 11.sp)
                    }
                }
                Card(onClick = onOpenTargetLockSavings, modifier = Modifier.weight(1f), shape = RoundedCornerShape(15.dp), colors = CardDefaults.cardColors(containerColor = ElevatedSurface)) {
                    Column(Modifier.padding(13.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Icon(Icons.Filled.VerifiedUser, contentDescription = "Target Lock Savings", tint = Color(0xFFFFC94A), modifier = Modifier.size(22.dp))
                        Text("Target Lock", color = Ink, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Text("Goal amount and lock period · Coming soon", color = Teal, fontSize = 11.sp)
                    }
                }
            }
            Text("Savings deposits are not open yet. Approved partner and plan terms will be shown before launch.", color = Muted, fontSize = 11.sp)
        }
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Services", color = Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            walletServices.chunked(4).forEach { rowServices ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    rowServices.forEach { service ->
                        Card(
                            onClick = { onServiceSelected(service) },
                            modifier = Modifier.weight(1f).height(108.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = ElevatedSurface)
                        ) {
                            Column(
                                Modifier.fillMaxSize().padding(8.dp),
                                verticalArrangement = Arrangement.SpaceEvenly,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = when (service.name) {
                                        "Airtime" -> Icons.Filled.PhoneAndroid
                                        "Data subscription" -> Icons.Filled.Wifi
                                        "E-pin" -> Icons.Filled.ConfirmationNumber
                                        "TV" -> Icons.Filled.Tv
                                        "Electricity" -> Icons.Filled.Bolt
                                        "Transfer" -> Icons.Filled.SwapHoriz
                                        "Withdraw" -> Icons.Filled.AccountBalance
                                        else -> Icons.Filled.VerifiedUser
                                    },
                                    contentDescription = service.name,
                                    tint = Color(0xFFFFC94A),
                                    modifier = Modifier.size(26.dp)
                                )
                                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(service.name, color = Ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                    Text(service.description, color = Muted, fontSize = 9.sp, maxLines = 1)
                                }
                            }
                        }
                    }
                    repeat(4 - rowServices.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Recent transactions", color = Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                TextButton(onClick = onViewAllTransactions) { Text("View All", color = Color(0xFFFFC94A), fontSize = 13.sp) }
            }
            if (recent.isEmpty()) {
                Card(colors = CardDefaults.cardColors(containerColor = ElevatedSurface), shape = RoundedCornerShape(16.dp)) {
                    Text("Your latest wallet activity will appear here.", Modifier.padding(16.dp), color = Muted, fontSize = 13.sp)
                }
            } else {
                Card(colors = CardDefaults.cardColors(containerColor = ElevatedSurface), shape = RoundedCornerShape(16.dp)) {
                    Column(Modifier.padding(horizontal = 14.dp)) {
                        recent.forEachIndexed { index, tx ->
                            Row(
                                Modifier.fillMaxWidth().padding(vertical = 13.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(if (tx.isCredit) "↓" else "↑", color = Color(0xFFFFC94A), fontSize = 19.sp)
                                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(tx.title, color = Ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                        Text(tx.dateTime ?: tx.status, color = Muted, fontSize = 13.sp)
                                    }
                                }
                                Text((if (tx.isCredit) "+" else "−") + "₦" + formatMoney(tx.amount),
                                    color = if (tx.isCredit) Success else Ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            }
                            if (index < recent.lastIndex) androidx.compose.material3.HorizontalDivider(color = OutlineColor)
                        }
                    }
                }
            }
        }
        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = ElevatedSurface), shape = RoundedCornerShape(16.dp)) {
            Text(
                if (isDemoSession) "Demo mode is active. No bank, biller or payment provider is contacted."
                else "Paystack deposits use test checkout. Transfers, withdrawals and bill services are demo simulations.",
                modifier = Modifier.padding(14.dp), color = Muted, fontSize = 13.sp
            )
        }
    }
}

@Composable
private fun PaymentServicesScreen(
    padding: PaddingValues,
    onServiceSelected: (WalletService) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Services", color = Ink, fontSize = 27.sp, fontWeight = FontWeight.ExtraBold)
        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color(0xFF062543)),
            shape = RoundedCornerShape(18.dp)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("WALLET SERVICES", color = Color(0xFFFFC94A), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Text("Choose a service to continue", color = Ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                Text("Some services are currently demonstrations and do not move real money.", color = Color(0xFFB8C7D7), fontSize = 13.sp)
            }
        }
        walletServices.chunked(4).forEach { rowServices ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                rowServices.forEach { service -> ServiceTile(service, Modifier.weight(1f)) { onServiceSelected(service) } }
                repeat(4 - rowServices.size) { Spacer(Modifier.weight(1f)) }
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
        modifier = modifier.height(100.dp),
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
                    Icon(
                        imageVector = when (service.name) {
                            "Airtime" -> Icons.Filled.PhoneAndroid
                            "Data" -> Icons.Filled.Wifi
                            "E-pin" -> Icons.Filled.ConfirmationNumber
                            "TV" -> Icons.Filled.Tv
                            "Electricity" -> Icons.Filled.Bolt
                            "Transfer" -> Icons.Filled.SwapHoriz
                            "Withdraw" -> Icons.Filled.AccountBalance
                            else -> Icons.Filled.VerifiedUser
                        },
                        contentDescription = service.name,
                        tint = Teal,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(service.name, color = Ink, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text(service.description, color = Muted, fontWeight = FontWeight.Medium, fontSize = 13.sp)
            }
        }
    }
}

@Composable
private fun ServiceFormScreen(
    service: WalletService,
    balance: Double,
    token: String?,
    isDemoSession: Boolean,
    onBack: () -> Unit,
    onComplete: (amount: Double, target: String, isCredit: Boolean) -> Unit
) {
    var target by remember(service.name) { mutableStateOf("") }
    var bank by remember(service.name) { mutableStateOf("") }
    var bankQuery by remember(service.name) { mutableStateOf("") }
    var amountText by remember(service.name) { mutableStateOf("") }
    var message by remember(service.name) { mutableStateOf("") }
    val isAddMoney = service.name == "Add money"
    val needsBank = service.name == "Transfer" || service.name == "Withdraw"
    val isCredit = isAddMoney
    val isBankActionDisabled = needsBank && !isDemoSession
    val banks = remember(service.name, token) { mutableStateListOf<BankOption>() }
    var selectedBank by remember(service.name, token) { mutableStateOf<BankOption?>(null) }
    var banksLoading by remember(service.name, token) { mutableStateOf(false) }
    var bankLoadError by remember(service.name, token) { mutableStateOf<String?>(null) }
    var accountName by remember(service.name, token) { mutableStateOf<String?>(null) }
    var verifiedForAccount by remember(service.name, token) { mutableStateOf<String?>(null) }
    var resolvingAccount by remember(service.name, token) { mutableStateOf(false) }
    var resolutionError by remember(service.name, token) { mutableStateOf<String?>(null) }
    var transactionPin by remember(service.name) { mutableStateOf("") }
    var saveBeneficiary by remember(service.name) { mutableStateOf(false) }
    var processing by remember(service.name) { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(service.name, token, isDemoSession) {
        if (needsBank && !isDemoSession && !token.isNullOrBlank()) {
            banksLoading = true
            bankLoadError = null
            try {
                banks.clear()
                banks.addAll(WalletApi.getBanks(token))
                if (banks.isEmpty()) bankLoadError = "No banks are currently available. Please try again later."
            } catch (error: Exception) {
                bankLoadError = error.message ?: "The bank list could not be loaded."
            } finally {
                banksLoading = false
            }
        }
    }

    LaunchedEffect(target, selectedBank, token, isDemoSession, needsBank) {
        accountName = null
        verifiedForAccount = null
        resolutionError = null
        transactionPin = ""
        saveBeneficiary = false
        if (!needsBank || isDemoSession || token.isNullOrBlank() || selectedBank == null || target.length != 10) {
            resolvingAccount = false
            return@LaunchedEffect
        }
        delay(500)
        resolvingAccount = true
        try {
            val resolved = WalletApi.resolveBankAccount(token, target, selectedBank!!.code)
            accountName = resolved.accountName
            verifiedForAccount = target
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            resolutionError = error.message ?: "The account name could not be verified."
        } finally {
            resolvingAccount = false
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().background(Canvas).verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        TextButton(onClick = onBack) { Text("‹  Back to MarkPay", color = Teal) }
        Text(service.name, color = Ink, fontSize = 26.sp, fontWeight = FontWeight.Bold)
        if (!isAddMoney) {
            OutlinedTextField(
                value = target,
                onValueChange = {
                    target = if (needsBank) it.filter(Char::isDigit).take(10) else it
                    message = ""
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(service.targetLabel) },
                singleLine = true,
                keyboardOptions = if (needsBank) KeyboardOptions(keyboardType = KeyboardType.Number) else KeyboardOptions.Default
            )
        }
        if (needsBank) {
            if (isDemoSession) {
                OutlinedTextField(
                    value = bank,
                    onValueChange = { bank = it; message = "" },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Bank name (demo only)") },
                    singleLine = true
                )
                Text("Demo mode does not contact the bank or verify account names.", color = Muted, fontSize = 13.sp)
            } else {
                OutlinedTextField(
                    value = bankQuery,
                    onValueChange = { bankQuery = it; message = "" },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Search and select bank") },
                    singleLine = true
                )
                if (selectedBank != null) {
                    Card(
                        onClick = {
                            selectedBank = null
                            bankQuery = ""
                            bank = ""
                            accountName = null
                            verifiedForAccount = null
                            resolutionError = null
                        },
                        colors = CardDefaults.cardColors(containerColor = KoboGreenContainer),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("Selected bank", color = Muted, fontSize = 13.sp)
                            Text(selectedBank!!.name, color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            Text("Tap here to choose a different bank", color = Teal, fontSize = 13.sp)
                        }
                    }
                }
                if (banksLoading) Text("Loading Nigerian banks…", color = Muted, fontSize = 13.sp)
                if (bankLoadError != null) Text(bankLoadError!!, color = Color(0xFFFFB4B4), fontSize = 13.sp)
                if (selectedBank == null && banks.isNotEmpty()) {
                    val searchText = bankQuery.trim()
                    val matches = if (searchText.isBlank()) emptyList() else banks
                        .filter { it.name.contains(searchText, ignoreCase = true) }
                        .sortedBy { it.name.lowercase(Locale.ROOT) }
                        .take(7)
                    if (searchText.isNotBlank()) Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        matches.forEach { option ->
                            Card(
                                onClick = {
                                    selectedBank = option
                                    bank = option.name
                                    bankQuery = option.name
                                    message = ""
                                },
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = ElevatedSurface)
                            ) {
                                Text(option.name, modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp), color = Ink, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                            }
                        }
                        if (matches.isEmpty()) Text("No matching bank found.", color = Muted, fontSize = 13.sp)
                    }
                }
                when {
                    resolvingAccount -> Text("Checking account name securely…", color = Teal, fontSize = 13.sp)
                    accountName != null && verifiedForAccount == target -> Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF123B35))
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = Success, modifier = Modifier.size(18.dp))
                                Text("Account name confirmed", color = Success, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            }
                            Text(accountName!!, color = Ink, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                            Text("MARKPAY account-name check · test environment", color = Muted, fontSize = 13.sp)
                        }
                    }
                    resolutionError != null -> Text(resolutionError!!, color = Color(0xFFFFB4B4), fontSize = 13.sp)
                    target.length == 10 && selectedBank != null -> Text("Waiting to verify account name…", color = Muted, fontSize = 13.sp)
                    else -> Text("Enter the 10-digit account number to check its registered name.", color = Muted, fontSize = 13.sp)
                }
            }
        }
        if (needsBank && !isDemoSession && !isBankActionDisabled && accountName != null && verifiedForAccount == target) {
            OutlinedTextField(
                value = transactionPin,
                onValueChange = { transactionPin = it.filter(Char::isDigit).take(4); message = "" },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Four-digit transaction PIN") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                visualTransformation = PasswordVisualTransformation()
            )
            if (service.name == "Withdraw") {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Checkbox(checked = saveBeneficiary, onCheckedChange = { saveBeneficiary = it })
                    Text("Save beneficiary account for future transactions", color = Ink, fontSize = 13.sp)
                }
            }
        }
        OutlinedTextField(
            value = amountText,
            onValueChange = { amountText = it.filter { char -> char.isDigit() || char == '.' }; message = "" },
            modifier = Modifier.fillMaxWidth(), label = { Text("Amount (₦)") }, singleLine = true
        )
        if (message.isNotBlank()) {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF482B35))) {
                Text(message, modifier = Modifier.padding(12.dp), color = Color(0xFFFFC5C5), fontSize = 13.sp)
            }
        }
        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = ElevatedSurface)) {
            Text(
                when {
                    needsBank && isDemoSession -> "DEMO ONLY · No bank request or account-name verification is performed in demo mode."
                    needsBank -> "ACCOUNT CHECK ONLY · The account name can be checked in the test environment. Real transfers and withdrawals are disabled until MARKPAY has an approved custody and settlement partner."
                    else -> "DEMO ONLY · No real payment or bank request is sent."
                },
                modifier = Modifier.padding(14.dp), color = Muted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold
            )
        }
        Button(
            onClick = {
                val amount = WalletValidation.parseAmount(amountText)
                val bankIsSelected = if (isDemoSession) bank.isNotBlank() else selectedBank != null
                val accountIsVerified = isDemoSession || (accountName != null && verifiedForAccount == target)
                when {
                    amount == null -> message = "Enter an amount greater than zero."
                    !isAddMoney && target.isBlank() -> message = "Enter the required recipient details."
                    needsBank && !bankIsSelected -> message = "Select a bank to continue."
                    needsBank && !WalletValidation.isValidAccountNumber(target) -> message = "Account number must contain exactly 10 digits."
                    needsBank && !accountIsVerified -> message = "Wait for the account name to be verified before continuing."
                    needsBank && !isDemoSession && !WalletValidation.isValidTransactionPin(transactionPin) -> message = "Enter your four-digit transaction PIN."
                    (service.name == "Airtime" || service.name == "Data subscription") && !WalletValidation.isValidPhoneNumber(target) -> message = "Enter a valid 11-digit Nigerian phone number."
                    !isCredit && amount > balance -> message = "Insufficient wallet balance."
                    else -> {
                        processing = true
                        message = ""
                        scope.launch {
                            try {
                                if (needsBank && !isDemoSession) {
                                    val sessionToken = token ?: throw IllegalStateException("Sign in again to continue.")
                                    WalletApi.verifyTransactionPin(sessionToken, transactionPin)
                                    if (service.name == "Withdraw" && saveBeneficiary) {
                                        try {
                                            WalletApi.saveBeneficiary(sessionToken, target, selectedBank!!)
                                        } catch (failure: WalletApiException) {
                                            if (failure.statusCode != 409) throw failure
                                        }
                                    }
                                }
                                val safeTarget = if (needsBank) "••••" + target.takeLast(4) + " · " + (if (isDemoSession) bank else selectedBank!!.name) else target
                                onComplete(amount, safeTarget, isCredit)
                            } catch (failure: Exception) {
                                message = failure.message ?: "The request could not be completed."
                            } finally {
                                processing = false
                            }
                        }
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = !resolvingAccount && !processing && !isBankActionDisabled &&
                (isDemoSession || !needsBank || (accountName != null && verifiedForAccount == target)),
            colors = ButtonDefaults.buttonColors(containerColor = Teal, disabledContainerColor = Color(0xFF34485C))
        ) {
            Text(
                if (processing) "Please wait…"
                else if (isAddMoney) "Add demo funds"
                else if (isBankActionDisabled) "Not available yet"
                else "Continue",
                color = Color.White
            )
        }
        if (isBankActionDisabled) {
            Text(
                if (service.name == "Withdraw") "Your account details can be checked, but no withdrawal request will be submitted and no funds will move."
                else "Transfers are not enabled yet. No transfer request will be submitted and no funds will move.",
                color = Muted, fontSize = 12.sp
            )
        }
        OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text("Cancel", color = Ink) }
    }
}

@Composable
private fun ActivityScreen(
    padding: PaddingValues, transactions: List<WalletTransaction>, isDemoSession: Boolean,
    isLoading: Boolean, isLoadingMore: Boolean, hasMore: Boolean, error: String?, updatedAt: String?, refreshMessage: String?,
    onRefresh: () -> Unit, onLoadMore: () -> Unit, onReceiptClick: (WalletTransaction) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("All") }
    val visible = transactions.filter { tx ->
        val q = searchQuery.trim().lowercase()
        val queryMatch = q.isBlank() || listOf(tx.title, tx.detail, tx.reference.orEmpty(), tx.status, tx.dateTime.orEmpty()).any { it.lowercase().contains(q) }
        val filterMatch = when (selectedFilter) {
            "Money in" -> tx.isCredit
            "Money out" -> !tx.isCredit
            "Successful" -> tx.status.startsWith("Successful")
            "Pending" -> tx.status.startsWith("Pending")
            "Failed" -> tx.status.startsWith("Failed")
            else -> true
        }
        queryMatch && filterMatch
    }
    val moneyIn = transactions.filter { it.isCredit && it.status.startsWith("Successful") }.sumOf { it.amount }
    val moneyOut = transactions.filter { !it.isCredit && it.status.startsWith("Successful") }.sumOf { it.amount }
    Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("Transaction history", color = Ink, fontSize = 25.sp, fontWeight = FontWeight.ExtraBold)
                Text(if (isDemoSession) "Demo activity on this device" else "Your wallet activity", color = Muted, fontSize = 13.sp)
            }
            if (!isDemoSession) TextButton(onClick = onRefresh, enabled = !isLoading) {
                Text(if (isLoading) "Loading…" else "↻ Refresh", color = Teal)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf("Money in" to moneyIn, "Money out" to moneyOut).forEach { item ->
                Card(Modifier.weight(1f), colors = CardDefaults.cardColors(containerColor = ElevatedSurface),
                    shape = RoundedCornerShape(15.dp)) {
                    Column(Modifier.padding(13.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(item.first, color = Muted, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Text("₦${formatMoney(item.second)}", color = Ink, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        OutlinedTextField(
            value = searchQuery, onValueChange = { searchQuery = it },
            modifier = Modifier.fillMaxWidth(), singleLine = true,
            label = { Text("Search transactions") },
            placeholder = { Text("Name, reference, status or date") }
        )
        listOf(listOf("All", "Money in", "Money out"), listOf("Successful", "Pending", "Failed")).forEach { filters ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                filters.forEach { filter ->
                    val active = selectedFilter == filter
                    if (active) Button(
                        onClick = { selectedFilter = filter },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = Teal),
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)
                    ) { Text(filter, color = Color.White, fontSize = 13.sp, maxLines = 1) }
                    else OutlinedButton(
                        onClick = { selectedFilter = filter },
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)
                    ) { Text(filter, color = Muted, fontSize = 13.sp, maxLines = 1) }
                }
            }
        }
        if (isLoading) Text("Checking your wallet history…", color = Teal, fontSize = 13.sp)
        else if (refreshMessage != null) Text("$refreshMessage${updatedAt?.let { " Last checked at $it." } ?: ""}", color = Success, fontSize = 13.sp)
        else if (updatedAt != null) Text("Last checked at $updatedAt", color = Muted, fontSize = 13.sp)
        if (visible.isEmpty()) {
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = ElevatedSurface),
                shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text(if (transactions.isEmpty()) "No transactions yet" else "No matching transactions", color = Ink, fontWeight = FontWeight.SemiBold)
                    Text(if (transactions.isEmpty()) { if (isDemoSession) "Demo activity will appear here and is not processed." else "Verified Paystack deposits and their current statuses will appear here." } else "Try another search term or filter.", color = Muted, fontSize = 13.sp)
                }
            }
        } else {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(0.dp)) {
                Row(Modifier.fillMaxWidth().background(CardSurface).padding(horizontal = 9.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Text("DATE", Modifier.weight(0.22f), color = Muted, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Text("TRANSACTION", Modifier.weight(0.34f), color = Muted, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Text("AMOUNT", Modifier.weight(0.23f), color = Muted, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Text("STATUS", Modifier.weight(0.21f), color = Muted, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
                visible.forEach { tx ->
                    Card(onClick = { onReceiptClick(tx) }, enabled = tx.reference != null, modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = ElevatedSurface), shape = RoundedCornerShape(0.dp)) {
                        Row(Modifier.fillMaxWidth().padding(horizontal = 9.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Text(tx.dateTime?.substringBefore(",") ?: "—", Modifier.weight(0.22f),
                                color = Muted, fontSize = 13.sp, maxLines = 2)
                            Column(Modifier.weight(0.34f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(tx.title, color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, maxLines = 2)
                                Text(tx.detail, color = Muted, fontSize = 8.sp, maxLines = 2)
                            }
                            Text((if (tx.isCredit) "+" else "−") + "₦" + formatMoney(tx.amount),
                                Modifier.weight(0.23f), color = if (tx.isCredit) Success else Ink,
                                fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 2)
                            Text(tx.status, Modifier.weight(0.21f),
                                color = if (tx.status.startsWith("Successful")) Success else if (tx.status.startsWith("Failed")) Color(0xFFFFB4B4) else Muted,
                                fontSize = 8.sp, maxLines = 3)
                        }
                    }
                    Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFF263B52)))
                }
            }
        }
        if (!isDemoSession && hasMore) {
            OutlinedButton(onClick = onLoadMore, enabled = !isLoading && !isLoadingMore,
                modifier = Modifier.fillMaxWidth()) {
                Text(if (isLoadingMore) "Loading more transactions…" else if (error != null) "Retry loading more" else "Load more transactions", color = Ink)
            }
        } else if (!isDemoSession && transactions.isNotEmpty()) {
            Text("You've reached the end of the available transaction history.", color = Muted, fontSize = 12.sp)
        }
        if (error != null && !isLoading) {
            Text(error, color = Color(0xFFFFB4B4), fontSize = 12.sp)
            if (transactions.isEmpty()) TextButton(onClick = onRefresh) { Text("Try again", color = Teal) }
        }
    }
}

@Composable
private fun ProfileScreen(
    padding: PaddingValues,
    customerName: String,
    email: String,
    phone: String,
    address: String,
    accountTier: Int,
    accountStatus: String,
    accountStatusLoaded: Boolean,
    onEditProfile: () -> Unit,
    onOpenHelpCenter: () -> Unit,
    onChangePassword: () -> Unit,
    biometricEnabled: Boolean,
    onToggleBiometric: () -> Unit,
    onManageTransactionPin: () -> Unit,
    onOpenSessions: () -> Unit,
    onOpenAccountUpgrade: () -> Unit,
    kycEnabled: Boolean,
    profilePhoto: ImageBitmap?,
    photoLoading: Boolean,
    photoMessage: String?,
    onPhotoSelected: (ByteArray, String) -> Unit,
    onRemovePhoto: () -> Unit,
    onOpenBeneficiaries: () -> Unit,
    onOpenMore: () -> Unit,
    onOpenSettings: () -> Unit,
    onLogout: () -> Unit
) {
    val context = LocalContext.current
    var pickerError by remember { mutableStateOf<String?>(null) }
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            try {
                val bytes = context.contentResolver.openInputStream(uri)?.use { input ->
                    val output = ByteArrayOutputStream()
                    val buffer = ByteArray(8192)
                    var total = 0
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        total += count
                        if (total > 2 * 1024 * 1024) break
                        output.write(buffer, 0, count)
                    }
                    if (total > 2 * 1024 * 1024) null else output.toByteArray()
                }
                val mime = when {
                    bytes == null || bytes.size < 12 -> null
                    bytes[0] == 0xff.toByte() && bytes[1] == 0xd8.toByte() && bytes[2] == 0xff.toByte() -> "image/jpeg"
                    bytes.copyOfRange(0, 8).contentEquals(byteArrayOf(0x89.toByte(),0x50,0x4e,0x47,0x0d,0x0a,0x1a,0x0a)) -> "image/png"
                    String(bytes, 0, 4, Charsets.US_ASCII) == "RIFF" && String(bytes, 8, 4, Charsets.US_ASCII) == "WEBP" -> "image/webp"
                    else -> null
                }
                if (bytes == null || mime == null) {
                    pickerError = "Choose a valid JPEG, PNG or WebP photo up to 2 MB."
                } else {
                    pickerError = null
                    onPhotoSelected(bytes, mime)
                }
            } catch (_: Exception) {
                pickerError = "The selected photo could not be opened."
            }
        }
    }
    Column(
        modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MpInitialsLogo(42.dp)
            Text("Profile", color = Ink, fontSize = 25.sp, fontWeight = FontWeight.Bold)
        }
        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF062543))) {
            Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Surface(Modifier.size(58.dp), shape = RoundedCornerShape(29.dp), color = KoboGreenContainer) {
                    androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                        if (profilePhoto != null) {
                            Image(bitmap = profilePhoto, contentDescription = "Profile photo",
                                modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                        } else {
                            Text(customerName.trim().take(1).uppercase(), color = Color(0xFFFFC94A),
                                fontSize = 23.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(customerName, color = Ink, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Text(email, color = Muted, fontSize = 13.sp)
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { photoPicker.launch("image/*") }, modifier = Modifier.weight(1f), enabled = !photoLoading && kycEnabled) {
                Text(if (photoLoading) "Updating…" else if (profilePhoto == null) "Add photo" else "Change photo")
            }
            if (profilePhoto != null) {
                OutlinedButton(onClick = onRemovePhoto, enabled = !photoLoading && kycEnabled, modifier = Modifier.weight(1f)) {
                    Text("Remove photo")
                }
            }
        }
        (photoMessage ?: pickerError)?.let { message ->
            Text(message, color = if (message.contains("updated") || message.contains("removed")) Success else Color(0xFFFFB4B4), fontSize = 13.sp)
        }
        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = ElevatedSurface),
            shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Wallet account", color = Ink, fontWeight = FontWeight.SemiBold)
                    Text(if (accountStatus == "demo") "Demo account" else if (accountStatusLoaded) "Tier $accountTier" else "Status unavailable", color = Color(0xFFFFC94A), fontWeight = FontWeight.Bold)
                }
                Text(if (accountStatusLoaded) accountStatus.replaceFirstChar { it.uppercase() } else "Account status could not be confirmed", color = if (accountStatusLoaded && accountStatus == "active") Success else Muted, fontSize = 13.sp)
                Button(onClick = onOpenAccountUpgrade, enabled = kycEnabled && accountStatusLoaded, modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Teal)) {
                    Text("Upgrade account", color = Color.White)
                }
            }
        }
        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = ElevatedSurface),
            shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
                Text("Personal information", color = Ink, fontWeight = FontWeight.SemiBold)
                ReceiptDetailRow("Full name", customerName)
                ReceiptDetailRow("Email", email.ifBlank { "Not available" })
                ReceiptDetailRow("Phone", phone.ifBlank { "Not available" })
                ReceiptDetailRow("Address", address.ifBlank { "Not added" })
                if (kycEnabled) OutlinedButton(onClick = onEditProfile, modifier = Modifier.fillMaxWidth()) { Text("Edit profile") }
            }
        }
        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = ElevatedSurface),
            shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Saved beneficiaries", color = Ink, fontWeight = FontWeight.SemiBold)
                OutlinedButton(onClick = onOpenBeneficiaries, enabled = kycEnabled, modifier = Modifier.fillMaxWidth()) {
                    Text("Manage saved accounts")
                }
            }
        }
        ProfileNavigationRow("More", "Explore support, account tools and additional options", onOpenMore)
        ProfileNavigationRow("Settings", "Customize your MARKPAY app preferences", onOpenSettings)
        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = ElevatedSurface),
            shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Help & support", color = Ink, fontWeight = FontWeight.SemiBold)
                Text("Find answers to common questions or contact support.", color = Muted, fontSize = 13.sp)
                OutlinedButton(onClick = onOpenHelpCenter, modifier = Modifier.fillMaxWidth()) { Text("Open Help Center") }
                Text("Security", color = Ink, fontWeight = FontWeight.SemiBold)
                if (kycEnabled) {
                    OutlinedButton(onClick = onManageTransactionPin, modifier = Modifier.fillMaxWidth()) {
                        Text("Transaction PIN")
                    }
                    OutlinedButton(onClick = onOpenSessions, modifier = Modifier.fillMaxWidth()) {
                        Text("Manage signed-in devices")
                    }
                    OutlinedButton(onClick = onChangePassword, modifier = Modifier.fillMaxWidth()) {
                        Text("Change password")
                    }
                    OutlinedButton(onClick = onToggleBiometric, modifier = Modifier.fillMaxWidth()) {
                        Text(if (biometricEnabled) "Turn off biometric app lock" else "Enable biometric app lock")
                    }
                    Text(if (biometricEnabled) "Your wallet locks when you leave the app. Fingerprint, face or device screen lock is required to reopen it." else "Protect your wallet with fingerprint, face or your device screen lock.", color = Muted, fontSize = 13.sp)
                }
            }
        }
        Button(onClick = onLogout, modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF25364D))) {
            Text("Sign out", color = Ink)
        }
    }
}

@Composable
fun MpInitialsLogo(size: androidx.compose.ui.unit.Dp) {
    Surface(Modifier.size(size), shape = RoundedCornerShape(size / 3), color = Teal) {
        Box(contentAlignment = Alignment.Center) {
            Text("MP", color = Color.White, fontSize = (size.value * 0.34f).sp, fontWeight = FontWeight.ExtraBold)
        }
    }
}

@Composable
private fun ProfileNavigationRow(title: String, subtitle: String, onClick: () -> Unit) {
    val icon = when (title) {
        "More" -> Icons.Filled.MoreVert
        "Settings" -> Icons.Filled.Settings
        "What's new" -> Icons.Filled.Bolt
        "FAQs & Support", "Help Center" -> Icons.Filled.VerifiedUser
        "24/7 Admin chat" -> Icons.Filled.AccountBalanceWallet
        "Notifications" -> Icons.Filled.Notifications
        "Saved beneficiaries" -> Icons.Filled.AccountBalance
        "Savings plans" -> Icons.Filled.AccountBalanceWallet
        "Transaction PIN" -> Icons.Filled.VerifiedUser
        "Manage signed-in devices" -> Icons.Filled.PhoneAndroid
        "Change password" -> Icons.Filled.VerifiedUser
        "Edit profile" -> Icons.Filled.Person
        else -> Icons.Filled.GridView
    }
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = ElevatedSurface),
        shape = RoundedCornerShape(14.dp)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 15.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Surface(Modifier.size(38.dp), shape = RoundedCornerShape(12.dp), color = KoboGreenContainer) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = title, tint = Teal, modifier = Modifier.size(21.dp))
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, color = Ink, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Text(subtitle, color = Muted, fontSize = 13.sp)
            }
            Text("›", color = Teal, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun MoreScreen(
    onBack: () -> Unit, onHelp: () -> Unit, onNotifications: () -> Unit,
    onBeneficiaries: () -> Unit, onSavings: () -> Unit, onAdminChat: () -> Unit
) {
    Column(Modifier.fillMaxSize().background(Canvas).verticalScroll(rememberScrollState())
        .padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        TextButton(onClick = onBack) { Text("‹  Back to Home", color = Teal) }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MpInitialsLogo(40.dp)
            Text("More", color = Ink, fontSize = 25.sp, fontWeight = FontWeight.Bold)
        }
        ProfileNavigationRow("What's new", "Explore MARKPAY features and updates", onSavings)
        ProfileNavigationRow("FAQs & Support", "Help articles, app contact, configured email and phone", onHelp)
        ProfileNavigationRow("24/7 Admin chat", "Secure customer chat · Coming soon", onAdminChat)
        ProfileNavigationRow("Notifications", "View and manage account alerts", onNotifications)
        ProfileNavigationRow("Saved beneficiaries", "Manage saved bank accounts", onBeneficiaries)
        ProfileNavigationRow("Savings plans", "Quick Savings and Target Lock Savings", onSavings)
        Text("MARKPAY · Secure digital wallet", color = Muted, fontSize = 13.sp,
            modifier = Modifier.padding(top = 10.dp))
    }
}

@Composable
private fun AdminChatComingSoonScreen(onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().background(Canvas).padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        TextButton(onClick = onBack) { Text("‹  Back to More", color = Teal) }
        Text("24/7 Admin chat", color = Ink, fontSize = 23.sp, fontWeight = FontWeight.Bold)
        Text("Secure in-app messaging with MARKPAY support is being prepared. Until it is available, use the Help Center's configured support email or phone.",
            color = Muted, fontSize = 14.sp)
        Text("Coming soon", color = Teal, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun SavingsScreen(onBack: () -> Unit, onQuickSavings: () -> Unit, onTargetLockSavings: () -> Unit) {
    Column(
        Modifier.fillMaxSize().background(Canvas).verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        TextButton(onClick = onBack) { Text("‹  Back to More", color = Teal) }
        Text("Savings", color = Ink, fontSize = 25.sp, fontWeight = FontWeight.Bold)
        Text("Choose a savings style that matches your goal. MARKPAY is preparing these plans for launch.",
            color = Muted, fontSize = 13.sp)
        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = ElevatedSurface),
            shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text("QUICK SAVINGS", color = Teal, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Text("Flexible savings", color = Ink, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                Text("For money you may need sooner. The plan is being designed for flexible contributions and withdrawals under its final terms.",
                    color = Muted, fontSize = 13.sp)
                Text("Interest and access terms will be displayed before activation.", color = Ink,
                    fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Text("Coming soon", color = Teal, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                OutlinedButton(onClick = onQuickSavings, modifier = Modifier.fillMaxWidth()) {
                    Text("View Quick Savings details")
                }
            }
        }
        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = ElevatedSurface),
            shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text("TARGET LOCK SAVINGS", color = Teal, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Text("Save towards a target", color = Ink, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                Text("Set a savings goal and timeframe. Funds will be subject to the lock period and withdrawal conditions disclosed before you join.",
                    color = Muted, fontSize = 13.sp)
                Text("Plan-specific returns and maturity terms are not published yet.", color = Ink,
                    fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Text("Coming soon", color = Teal, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                OutlinedButton(onClick = onTargetLockSavings, modifier = Modifier.fillMaxWidth()) {
                    Text("View Target Lock details")
                }
            }
        }
        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color(0xFF352A1C)),
            shape = RoundedCornerShape(14.dp)) {
            Text("Savings deposits are not open. MARKPAY will publish the approved financial partner, funding arrangement, interest or return terms, fees and withdrawal conditions before accepting funds.",
                Modifier.padding(14.dp), color = Color(0xFFFFD9A6), fontSize = 12.sp)
        }
    }
}

@Composable
private fun SavingsProductScreen(
    title: String,
    subtitle: String,
    description: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onBack: () -> Unit
) {
    Column(Modifier.fillMaxSize().background(Canvas).verticalScroll(rememberScrollState())
        .padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        TextButton(onClick = onBack) { Text("‹  Back to Savings", color = Teal) }
        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = ElevatedSurface),
            shape = RoundedCornerShape(18.dp)) {
            Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(Modifier.size(52.dp), shape = RoundedCornerShape(16.dp), color = KoboGreenContainer) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(icon, contentDescription = title, tint = Teal, modifier = Modifier.size(29.dp))
                    }
                }
                Text(title, color = Ink, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                Text(subtitle, color = Teal, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Text(description, color = Muted, fontSize = 14.sp)
                Text("Coming soon", color = Teal, fontWeight = FontWeight.Bold)
            }
        }
        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color(0xFF352A1C)),
            shape = RoundedCornerShape(14.dp)) {
            Text("Deposits are not open. No money will be taken and no returns are accruing. The approved provider, rates or returns, fees, lock period and withdrawal rules will be shown before activation.",
                Modifier.padding(14.dp), color = Color(0xFFFFD9A6), fontSize = 12.sp)
        }
    }
}

@Composable
private fun AppSettingsScreen(
    isLightTheme: Boolean, onThemeChanged: (Boolean) -> Unit, onBack: () -> Unit
) {
    Column(Modifier.fillMaxSize().background(Canvas).verticalScroll(rememberScrollState())
        .padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        TextButton(onClick = onBack) { Text("‹  Back to More", color = Teal) }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MpInitialsLogo(40.dp)
            Text("Settings", color = Ink, fontSize = 25.sp, fontWeight = FontWeight.Bold)
        }
        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = ElevatedSurface),
            shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Appearance", color = Ink, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Text("Choose the display brightness for MARKPAY. Your preference is saved on this device.",
                    color = Muted, fontSize = 13.sp)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(if (isLightTheme) "Light theme" else "Dark theme", color = Ink, fontWeight = FontWeight.Bold)
                        Text(if (isLightTheme) "Bright background" else "Dark navy background",
                            color = Muted, fontSize = 13.sp)
                    }
                    OutlinedButton(onClick = { onThemeChanged(!isLightTheme) }) {
                        Text(if (isLightTheme) "Switch to dark" else "Switch to light")
                    }
                }
            }
        }
    }
}

@Composable
private fun SavedBeneficiariesScreen(token: String, onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    var banks by remember { mutableStateOf<List<BankOption>>(emptyList()) }
    var saved by remember { mutableStateOf<List<SavedBeneficiary>>(emptyList()) }
    var bankQuery by remember { mutableStateOf("") }
    var selectedBank by remember { mutableStateOf<BankOption?>(null) }
    var accountNumber by remember { mutableStateOf("") }
    var verifiedName by remember { mutableStateOf<String?>(null) }
    var consent by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(true) }
    var verifying by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    suspend fun refresh() {
        loading = true
        try {
            banks = WalletApi.getBanks(token)
            saved = WalletApi.getSavedBeneficiaries(token)
            error = null
        } catch (failure: Exception) {
            error = failure.message ?: "Saved beneficiaries could not be loaded."
        } finally { loading = false }
    }
    LaunchedEffect(token) { refresh() }

    val matchingBanks = if (bankQuery.isBlank()) emptyList() else banks
        .filter { it.name.contains(bankQuery.trim(), ignoreCase = true) }
        .sortedBy { it.name.lowercase(Locale.ROOT) }.take(7)

    Column(
        Modifier.fillMaxSize().background(Canvas).verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        TextButton(onClick = onBack) { Text("‹  Back to profile", color = Teal) }
        Text("Saved beneficiaries", color = Ink, fontSize = 25.sp, fontWeight = FontWeight.Bold)
        Text("Save a bank account for easier selection later. Saving does not send money or authorize a payout.",
            color = Muted, fontSize = 13.sp)
        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = ElevatedSurface),
            shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("ADD A VERIFIED BANK ACCOUNT", color = Ink, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                OutlinedTextField(
                    value = bankQuery,
                    onValueChange = { value ->
                        bankQuery = value
                        selectedBank = null
                        verifiedName = null
                        consent = false
                        message = null
                    },
                    modifier = Modifier.fillMaxWidth(), label = { Text("Search bank") }, singleLine = true
                )
                matchingBanks.forEach { bank ->
                    TextButton(onClick = {
                        selectedBank = bank
                        bankQuery = bank.name
                        verifiedName = null
                        consent = false
                        message = null
                    }, modifier = Modifier.fillMaxWidth()) {
                        Text(bank.name, color = Ink, modifier = Modifier.fillMaxWidth())
                    }
                }
                if (selectedBank != null) {
                    Text("Selected bank: ${selectedBank!!.name}", color = Success, fontSize = 13.sp)
                }
                OutlinedTextField(
                    value = accountNumber,
                    onValueChange = { value ->
                        accountNumber = value.filter(Char::isDigit).take(10)
                        verifiedName = null
                        consent = false
                        message = null
                    },
                    modifier = Modifier.fillMaxWidth(), label = { Text("10-digit account number") },
                    singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                Button(
                    onClick = {
                        val bank = selectedBank
                        if (bank != null && accountNumber.length == 10) scope.launch {
                            verifying = true
                            error = null
                            verifiedName = null
                            try {
                                verifiedName = WalletApi.resolveBankAccount(token, accountNumber, bank.code).accountName
                            } catch (failure: Exception) {
                                error = failure.message ?: "Account verification failed."
                            } finally { verifying = false }
                        }
                    },
                    enabled = !verifying && selectedBank != null && accountNumber.length == 10,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Teal)
                ) { Text(if (verifying) "Verifying with Monnify…" else "Verify account", color = Color.White) }
                if (verifiedName != null) {
                    Text("Verified account name", color = Muted, fontSize = 13.sp)
                    Text(verifiedName!!, color = Success, fontWeight = FontWeight.Bold)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = consent, onCheckedChange = { consent = it })
                        Text("I choose to save this verified beneficiary to my account.", color = Ink, fontSize = 13.sp)
                    }
                    Text("The account will not be saved unless you select this option and tap Save beneficiary.",
                        color = Muted, fontSize = 13.sp)
                    Button(
                        onClick = {
                            val bank = selectedBank
                            if (bank != null && consent) scope.launch {
                                saving = true
                                error = null
                                message = null
                                try {
                                    WalletApi.saveBeneficiary(token, accountNumber, bank)
                                    message = "Verified beneficiary saved successfully."
                                    accountNumber = ""
                                    bankQuery = ""
                                    selectedBank = null
                                    verifiedName = null
                                    consent = false
                                    saved = WalletApi.getSavedBeneficiaries(token)
                                } catch (failure: Exception) {
                                    error = failure.message ?: "Beneficiary could not be saved."
                                } finally { saving = false }
                            }
                        },
                        enabled = consent && !saving,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Teal)
                    ) { Text(if (saving) "Saving securely…" else "Save beneficiary", color = Color.White) }
                }
            }
        }
        message?.let { Text(it, color = Success, fontSize = 13.sp) }
        error?.let { Text(it, color = Color(0xFFFFB4B4), fontSize = 13.sp) }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("YOUR SAVED ACCOUNTS", color = Muted, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            TextButton(onClick = { scope.launch { refresh() } }, enabled = !loading) {
                Text(if (loading) "Loading…" else "Refresh", color = Teal)
            }
        }
        if (loading && saved.isEmpty()) {
            Text("Loading saved beneficiaries…", color = Muted, fontSize = 13.sp)
        } else if (saved.isEmpty()) {
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = ElevatedSurface),
                shape = RoundedCornerShape(14.dp)) {
                Text("You have not saved any beneficiaries yet.", modifier = Modifier.padding(15.dp), color = Muted, fontSize = 13.sp)
            }
        } else saved.forEach { beneficiary ->
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = ElevatedSurface),
                shape = RoundedCornerShape(14.dp)) {
                Column(Modifier.fillMaxWidth().padding(15.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(beneficiary.accountName, color = Ink, fontWeight = FontWeight.Bold)
                    Text(beneficiary.bankName, color = Muted, fontSize = 13.sp)
                    Text(beneficiary.maskedAccountNumber, color = Muted, fontSize = 13.sp)
                    TextButton(onClick = {
                        scope.launch {
                            try {
                                WalletApi.deleteSavedBeneficiary(token, beneficiary.id)
                                saved = saved.filterNot { it.id == beneficiary.id }
                                message = "Saved beneficiary deleted."
                                error = null
                            } catch (failure: Exception) {
                                error = failure.message ?: "Beneficiary could not be deleted."
                            }
                        }
                    }) { Text("Delete beneficiary", color = Color(0xFFFFB4B4)) }
                }
            }
        }
        Text("Account numbers are encrypted on the server. Only the last four digits are returned for display. A saved beneficiary is not a payment instruction.",
            color = Muted, fontSize = 13.sp)
    }
}

@Composable
private fun KycScreen(token: String, accountTier: Int, initialDocumentType: String, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val documentTypes = listOf(
        "national_id" to "National ID",
        "passport" to "International passport",
        "drivers_license" to "Driver's licence",
        "voters_card" to "Voter's card",
        "proof_of_address" to "Proof of address"
    )
    var selectedType by remember(initialDocumentType) { mutableStateOf(initialDocumentType) }
    var typeMenuExpanded by remember { mutableStateOf(false) }
    var selectedDocument by remember { mutableStateOf<ByteArray?>(null) }
    var selectedMime by remember { mutableStateOf<String?>(null) }
    var submissions by remember { mutableStateOf<List<KycSubmission>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var uploading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var successMessage by remember { mutableStateOf<String?>(null) }

    suspend fun refreshStatus() {
        loading = true
        errorMessage = null
        try {
            submissions = WalletApi.getKycSubmissions(token)
        } catch (error: Exception) {
            errorMessage = error.message ?: "Your account verification status could not be loaded."
        } finally {
            loading = false
        }
    }

    LaunchedEffect(token) { refreshStatus() }

    val documentPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try {
                val mime = context.contentResolver.getType(uri)?.lowercase(Locale.ROOT)
                if (mime == null || mime !in setOf("application/pdf", "image/jpeg", "image/png", "image/webp")) {
                    errorMessage = "Choose a PDF, JPEG, PNG or WebP verification document."
                    selectedDocument = null
                    selectedMime = null
                } else {
                    val bytes = context.contentResolver.openInputStream(uri)?.use { input ->
                        val output = ByteArrayOutputStream()
                        val buffer = ByteArray(8192)
                        var total = 0
                        while (true) {
                            val count = input.read(buffer)
                            if (count < 0) break
                            total += count
                            if (total > 5 * 1024 * 1024) break
                            output.write(buffer, 0, count)
                        }
                        if (total > 5 * 1024 * 1024) null else output.toByteArray()
                    }
                    if (bytes == null || bytes.isEmpty()) {
                        errorMessage = "The selected document is empty, unavailable or larger than 5 MB."
                        selectedDocument = null
                        selectedMime = null
                    } else {
                        selectedDocument = bytes
                        selectedMime = mime
                        errorMessage = null
                        successMessage = null
                    }
                }
            } catch (_: Exception) {
                errorMessage = "The selected document could not be opened. Please choose it again."
                selectedDocument = null
                selectedMime = null
            }
        }
    }

    val hasPending = submissions.any { it.status == "pending" }
    val tierEligibleTypes = when {
        accountTier >= 3 -> emptyList()
        accountTier == 2 -> documentTypes.filter { it.first == "proof_of_address" }
        else -> documentTypes.filter { it.first != "proof_of_address" }
    }
    val availableTypes = tierEligibleTypes.filterNot { (type, _) ->
        submissions.any { it.status == "approved" && it.documentType == type }
    }
    LaunchedEffect(submissions, initialDocumentType, accountTier) {
        if (availableTypes.none { it.first == selectedType }) {
            selectedType = availableTypes.firstOrNull()?.first ?: initialDocumentType
        }
    }
    val selectedTypeLabel = documentTypes.first { it.first == selectedType }.second

    Column(
        Modifier.fillMaxSize().background(Canvas).verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        TextButton(onClick = onBack) { Text("‹  Back to account upgrade", color = Teal) }
        Text("Account verification", color = Ink, fontSize = 25.sp, fontWeight = FontWeight.Bold)
        Text("Submit the requested document for secure review.",
            color = Muted, fontSize = 13.sp)
        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = ElevatedSurface),
            shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text("Your documents are encrypted before secure storage.", color = Ink, fontWeight = FontWeight.SemiBold)
                Text("Accepted formats: PDF, JPEG, PNG and WebP. Maximum size: 5 MB. Submit your own document. Approval is manual.",
                    color = Muted, fontSize = 13.sp)
            }
        }
        Text("DOCUMENT TYPE", color = Muted, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        OutlinedButton(onClick = { typeMenuExpanded = true }, enabled = !uploading && !hasPending && availableTypes.isNotEmpty(),
            modifier = Modifier.fillMaxWidth()) {
            Text(selectedTypeLabel, color = Ink)
        }
        DropdownMenu(expanded = typeMenuExpanded, onDismissRequest = { typeMenuExpanded = false }) {
            availableTypes.forEach { (value, label) ->
                DropdownMenuItem(text = { Text(label) }, onClick = {
                    selectedType = value
                    typeMenuExpanded = false
                })
            }
        }
        if (!hasPending && availableTypes.any { it.first == selectedType }) {
            OutlinedButton(onClick = {
                documentPicker.launch(arrayOf("application/pdf", "image/jpeg", "image/png", "image/webp"))
            }, enabled = !uploading, modifier = Modifier.fillMaxWidth()) {
                Text(if (selectedDocument == null) "Choose verification document" else "Choose a different document", color = Ink)
            }
            if (selectedDocument != null) {
                Text("Document selected · ${selectedMime ?: "Unknown format"} · ${selectedDocument!!.size / 1024} KB",
                    color = Success, fontSize = 13.sp)
                Button(onClick = {
                    val bytes = selectedDocument
                    val mime = selectedMime
                    if (bytes != null && mime != null) {
                        scope.launch {
                            uploading = true
                            errorMessage = null
                            successMessage = null
                            try {
                                WalletApi.uploadKycDocument(token, selectedType, mime, bytes)
                                selectedDocument = null
                                selectedMime = null
                                successMessage = "Your document was received securely and is awaiting manual review."
                                refreshStatus()
                            } catch (error: Exception) {
                                errorMessage = error.message ?: "Your document could not be submitted."
                            } finally {
                                uploading = false
                            }
                        }
                    }
                }, enabled = !uploading, modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Teal)) {
                    Text(if (uploading) "Submitting securely…" else "Submit for review", color = Color.White)
                }
            }
        }
        if (hasPending) {
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color(0xFF3B3424)),
                shape = RoundedCornerShape(14.dp)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text("Under review", color = Color(0xFFFFD18A), fontWeight = FontWeight.Bold)
                    Text("Your document is awaiting review. You cannot submit another document while this review is pending.",
                        color = Muted, fontSize = 13.sp)
                }
            }
        } else if (availableTypes.isEmpty()) {
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color(0xFF123B35)),
                shape = RoundedCornerShape(14.dp)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text("Verification completed", color = Success, fontWeight = FontWeight.Bold)
                    Text("All required documents for the available account tiers have been approved.",
                        color = Muted, fontSize = 13.sp)
                }
            }
        }
        successMessage?.let { Text(it, color = Success, fontSize = 13.sp) }
        errorMessage?.let { Text(it, color = Color(0xFFFFB4B4), fontSize = 13.sp) }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("SUBMISSION HISTORY", color = Muted, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            TextButton(onClick = { scope.launch { refreshStatus() } }, enabled = !loading && !uploading) {
                Text(if (loading) "Loading…" else "Refresh", color = Teal)
            }
        }
        if (loading && submissions.isEmpty()) {
            Text("Loading your verification status…", color = Muted, fontSize = 13.sp)
        } else if (submissions.isEmpty()) {
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = ElevatedSurface),
                shape = RoundedCornerShape(14.dp)) {
                Text("No verification documents submitted yet.", modifier = Modifier.padding(15.dp), color = Muted, fontSize = 13.sp)
            }
        } else submissions.forEach { submission ->
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = ElevatedSurface),
                shape = RoundedCornerShape(14.dp)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(documentTypes.firstOrNull { it.first == submission.documentType }?.second ?: "Verification document",
                        color = Ink, fontWeight = FontWeight.SemiBold)
                    Text("Status: ${submission.status.replaceFirstChar { it.uppercase() }}",
                        color = when (submission.status) {
                            "approved" -> Success
                            "rejected" -> Color(0xFFFFB4B4)
                            else -> Color(0xFFFFD18A)
                        }, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text("Submitted: ${submission.submittedAt.replace('T', ' ').take(16)}",
                        color = Muted, fontSize = 13.sp)
                    if (submission.reviewedAt != null) Text("Reviewed: ${submission.reviewedAt.replace('T', ' ').take(16)}",
                        color = Muted, fontSize = 13.sp)
                    if (submission.reviewNote != null) {
                        Text(if (submission.status == "rejected") "Administrator feedback" else "Review note",
                            color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        Text(submission.reviewNote, color = Muted, fontSize = 13.sp)
                    }
                }
            }
        }
        Text("Your account tier changes only after an authorized administrator approves your documents.",
            color = Muted, fontSize = 13.sp)
    }
}

private fun formatMoney(amount: Double): String =
    String.format(Locale.US, "%,.2f", amount)

@Composable
private fun BillPaymentHistoryScreen(token: String, onBack: () -> Unit, onOpenDetails: (BillPaymentHistoryItem) -> Unit) {
    val pageSize = 30
    var items by remember(token) { mutableStateOf<List<BillPaymentHistoryItem>>(emptyList()) }
    var loading by remember(token) { mutableStateOf(true) }
    var loadingMore by remember(token) { mutableStateOf(false) }
    var hasMore by remember(token) { mutableStateOf(true) }
    var nextOffset by remember(token) { mutableStateOf(0) }
    var error by remember(token) { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    suspend fun refresh() {
        loading = true
        error = null
        try {
            val page = WalletApi.getBillPaymentHistory(token, limit = pageSize, offset = 0)
            items = page
            nextOffset = page.size
            hasMore = page.size == pageSize
        } catch (failure: Exception) {
            error = failure.message ?: "Bill-payment history could not be loaded."
        } finally {
            loading = false
        }
    }

    suspend fun loadMore() {
        if (loading || loadingMore || !hasMore) return
        loadingMore = true
        error = null
        try {
            val page = WalletApi.getBillPaymentHistory(token, limit = pageSize, offset = nextOffset)
            val existingIds = items.mapTo(mutableSetOf()) { it.id }
            items = items + page.filterNot { it.id in existingIds }
            nextOffset += page.size
            hasMore = page.size == pageSize
        } catch (failure: Exception) {
            error = failure.message ?: "More bill-payment history could not be loaded."
        } finally {
            loadingMore = false
        }
    }

    LaunchedEffect(token) { refresh() }

    Column(
        Modifier.fillMaxSize().background(Canvas).verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        TextButton(onClick = onBack) { Text("‹  Back to services", color = Teal) }
        Text("Bill-payment history", color = Ink, fontSize = 25.sp, fontWeight = FontWeight.Bold)
        Text("Your recent bill-payment activity and processing status.", color = Muted, fontSize = 13.sp)
        OutlinedButton(onClick = { scope.launch { refresh() } }, enabled = !loading && !loadingMore, modifier = Modifier.fillMaxWidth()) {
            Text(if (loading) "Refreshing…" else "Refresh history", color = Ink)
        }
        if (loading && items.isEmpty()) {
            Text("Loading your bill-payment history…", color = Muted, fontSize = 13.sp)
        } else if (items.isEmpty() && error != null) {
            Text(error!!, color = Color(0xFFFFB4B4), fontSize = 13.sp)
            TextButton(onClick = { scope.launch { refresh() } }) { Text("Try again", color = Teal) }
        } else if (items.isEmpty()) {
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = ElevatedSurface),
                shape = RoundedCornerShape(14.dp)) {
                Text("No bill-payment transactions found.", Modifier.padding(16.dp), color = Muted, fontSize = 13.sp)
            }
        } else {
            items.forEach { item ->
                Card(Modifier.fillMaxWidth().clickable { onOpenDetails(item) }, colors = CardDefaults.cardColors(containerColor = ElevatedSurface),
                    shape = RoundedCornerShape(14.dp)) {
                    Column(Modifier.fillMaxWidth().padding(15.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(item.productCode.ifBlank { "Bill payment" }, color = Ink, fontWeight = FontWeight.Bold)
                            Text(item.status.replace('_', ' ').replaceFirstChar { it.uppercase() },
                                color = when (item.status.lowercase()) {
                                    "succeeded", "successful" -> Success
                                    "failed", "reversed" -> Color(0xFFFF8B8B)
                                    else -> Color(0xFFFFC078)
                                }, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                        BillHistoryRow("Amount", "₦" + formatMoney(item.amountKobo / 100.0))
                        BillHistoryRow("Created", item.createdAt.replace('T', ' ').take(16))
                        BillHistoryRow("Last updated", item.updatedAt.replace('T', ' ').take(16))
                        item.completedAt?.let { BillHistoryRow("Completed", it.replace('T', ' ').take(16)) }
                        Text("Reference: " + item.id, color = Muted, fontSize = 11.sp)
                    }
                }
            }
            if (error != null) Text(error!!, color = Color(0xFFFFB4B4), fontSize = 12.sp)
            if (hasMore) {
                OutlinedButton(onClick = { scope.launch { loadMore() } }, enabled = !loadingMore && !loading,
                    modifier = Modifier.fillMaxWidth()) {
                    Text(if (loadingMore) "Loading more…" else if (error != null) "Retry loading more" else "Load more transactions", color = Ink)
                }
            } else {
                Text("You've reached the end of your transaction history.", color = Muted, fontSize = 12.sp)
            }
        }
        Text("This history is read-only. It does not initiate another purchase or debit your wallet.",
            color = Muted, fontSize = 12.sp)
    }
}

@Composable
private fun BillPaymentReceiptScreen(token: String, item: BillPaymentHistoryItem, onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    var statusEvents by remember(token, item.id) { mutableStateOf<List<BillPaymentStatusEvent>>(emptyList()) }
    var eventsLoading by remember(token, item.id) { mutableStateOf(true) }
    var eventsError by remember(token, item.id) { mutableStateOf<String?>(null) }

    suspend fun refreshStatusEvents() {
        eventsLoading = true
        eventsError = null
        try {
            statusEvents = WalletApi.getBillPaymentStatusEvents(token, item.id)
        } catch (failure: Exception) {
            eventsError = failure.message ?: "Transaction status history could not be loaded."
        } finally {
            eventsLoading = false
        }
    }

    LaunchedEffect(token, item.id) { refreshStatusEvents() }
    val successful = item.status.equals("succeeded", true) || item.status.equals("successful", true)
    val failed = item.status.equals("failed", true) || item.status.equals("reversed", true)
    val statusLabel = item.status.replace('_', ' ').replaceFirstChar { it.uppercase() }
    Column(
        Modifier.fillMaxSize().background(Color(0xFFF5F6F8)).verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        TextButton(onClick = onBack) { Text("‹  Back to bill-payment history", color = Color(0xFF252B33)) }
        Text("Transaction receipt", color = Color(0xFF252B33), fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)) {
            Column(Modifier.fillMaxWidth().padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("MARKPAY", color = Color(0xFF10243B), fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                Text("₦${formatMoney(item.amountKobo / 100.0)}", color = Color(0xFF252B33), fontSize = 30.sp, fontWeight = FontWeight.Bold)
                Surface(color = when { successful -> Color(0xFFE6F8F3); failed -> Color(0xFFFFEEEE); else -> Color(0xFFFFF4E5) },
                    shape = RoundedCornerShape(8.dp)) {
                    Text(statusLabel, Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        color = when { successful -> Color(0xFF16865B); failed -> Color(0xFFB42318); else -> Color(0xFFB7791F) },
                        fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
                Text("Bill-payment transaction", color = Color(0xFF777E87), fontSize = 12.sp)
            }
        }
        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White),
            shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                ReceiptTableRow("Service product", item.productCode.ifBlank { "Bill payment" }, Color(0xFF4D535B))
                ReceiptTableRow("Amount", "₦${formatMoney(item.amountKobo / 100.0)}", Color(0xFF4D535B))
                ReceiptTableRow("Currency", item.currency, Color(0xFF4D535B))
                ReceiptTableRow("Status", statusLabel, when { successful -> Color(0xFF16865B); failed -> Color(0xFFB42318); else -> Color(0xFFB7791F) })
                ReceiptTableRow("Date created", item.createdAt.replace('T', ' ').take(16), Color(0xFF4D535B))
                ReceiptTableRow("Last updated", item.updatedAt.replace('T', ' ').take(16), Color(0xFF4D535B))
                item.completedAt?.let { ReceiptTableRow("Completed", it.replace('T', ' ').take(16), Color(0xFF4D535B)) }
                ReceiptTableRow("Transaction reference", item.id, Color(0xFF4D535B))
            }
        }
        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White),
            shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("STATUS TIMELINE", color = Color(0xFF777E87), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                when {
                    eventsLoading && statusEvents.isEmpty() -> Text("Loading status history…", color = Color(0xFF777E87), fontSize = 12.sp)
                    eventsError != null && statusEvents.isEmpty() -> {
                        Text(eventsError!!, color = Color(0xFFB42318), fontSize = 12.sp)
                        TextButton(onClick = { scope.launch { refreshStatusEvents() } }, enabled = !eventsLoading) {
                            Text("Retry", color = Color(0xFF126B59))
                        }
                    }
                    statusEvents.isEmpty() -> Text("No status events are available yet.", color = Color(0xFF777E87), fontSize = 12.sp)
                    else -> statusEvents.forEach { event ->
                        val label = when (event.eventType) {
                            "intent_created" -> "Transaction prepared"
                            "provider_requery" -> "Status checked"
                            "scheduled_provider_requery" -> "Automatic status check"
                            else -> "Status updated"
                        }
                        ReceiptTableRow(label, event.toStatus.replace('_', ' ').replaceFirstChar { it.uppercase() },
                            when (event.toStatus) {
                                "succeeded" -> Color(0xFF16865B)
                                "failed", "reversed" -> Color(0xFFB42318)
                                else -> Color(0xFFB7791F)
                            })
                        ReceiptTableRow("Date", event.createdAt.replace('T', ' ').take(16), Color(0xFF777E87))
                    }
                }
                if (eventsError != null && statusEvents.isNotEmpty()) {
                    Text(eventsError!!, color = Color(0xFFB42318), fontSize = 12.sp)
                }
            }
        }
        Text("This is a transaction record, not proof of a completed bill purchase when the status is pending. The receipt is read-only and does not debit your wallet or submit another purchase.",
            color = Color(0xFF777E87), fontSize = 12.sp)
    }
}

@Composable
private fun BillHistoryRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = Muted, fontSize = 12.sp)
        Text(value, color = Ink, fontSize = 12.sp, fontWeight = FontWeight.Medium)
    }
}
