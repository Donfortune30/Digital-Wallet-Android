package com.donfortune.digitalwallet

import androidx.activity.compose.BackHandler

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.UUID

private data class BillCategoryUi(val code: String, val title: String, val description: String, val icon: ImageVector)

private fun billCategoryIcon(code: String, name: String): ImageVector {
    val key = (code + " " + name).lowercase()
    return when {
        key.contains("airtime") || key.contains("voice") -> Icons.Filled.PhoneAndroid
        key.contains("data") || key.contains("internet") -> Icons.Filled.Wifi
        key.contains("electric") || key.contains("power") -> Icons.Filled.Bolt
        key.contains("education") || key.contains("epin") || key.contains("e-pin") -> Icons.Filled.School
        else -> Icons.Filled.Tv
    }
}

@Composable
fun BillPaymentsScreen(token: String?, onBack: () -> Unit, onHistory: () -> Unit) {
    var readiness by remember(token) { mutableStateOf<BillPaymentReadiness?>(null) }
    var categories by remember(token) { mutableStateOf<List<BillCategoryUi>>(emptyList()) }
    var billers by remember(token) { mutableStateOf<List<BillPaymentOption>>(emptyList()) }
    var products by remember(token) { mutableStateOf<List<BillPaymentOption>>(emptyList()) }
    var selectedCategory by remember(token) { mutableStateOf<BillCategoryUi?>(null) }
    var selectedBiller by remember(token) { mutableStateOf<BillPaymentOption?>(null) }
    var selectedProduct by remember(token) { mutableStateOf<BillPaymentOption?>(null) }
    var page by remember(token) { mutableIntStateOf(0) }
    var customerId by remember(token) { mutableStateOf("") }
    var validation by remember(token) { mutableStateOf<BillCustomerValidation?>(null) }
    var amountNaira by remember(token) { mutableStateOf("") }
    var preparedIntent by remember(token) { mutableStateOf<BillPaymentIntent?>(null) }
    var idempotencyKey by remember(token) { mutableStateOf<String?>(null) }
    var loading by remember(token) { mutableStateOf(token != null) }
    var actionLoading by remember(token) { mutableStateOf(false) }
    var error by remember(token) { mutableStateOf<String?>(null) }
    var message by remember(token) { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    suspend fun refresh() {
        if (token.isNullOrBlank()) {
            error = "Sign in to load bill-payment services."
            loading = false
            return
        }
        loading = true
        error = null
        message = null
        try {
            readiness = WalletApi.getBillPaymentReadiness(token)
            categories = WalletApi.getBillPaymentCategories(token).map { item ->
                BillCategoryUi(item.code, item.name,
                    item.description.ifBlank { "Browse supported " + item.name.lowercase() + " services." },
                    billCategoryIcon(item.code, item.name))
            }
            if (categories.isEmpty()) message = "The provider catalogue is not available yet. Confirm Bills Payment credentials in the backend."
        } catch (failure: Exception) {
            error = failure.message ?: "Monnify bill-payment services are temporarily unavailable."
        } finally {
            loading = false
        }
    }

    LaunchedEffect(token) { refresh() }
    BackHandler(enabled = page > 0) { page -= 1 }

    fun chooseCategory(category: BillCategoryUi) {
        selectedCategory = category
        page = 1
        selectedBiller = null
        selectedProduct = null
        billers = emptyList()
        products = emptyList()
        customerId = ""
        validation = null
        message = null
        error = null
        scope.launch {
            actionLoading = true
            try {
                billers = WalletApi.getBillers(token.orEmpty(), category.code)
                if (billers.isEmpty()) message = "No billers are currently listed for " + category.title + "."
            } catch (failure: Exception) {
                error = failure.message ?: "The biller list could not be loaded."
            } finally { actionLoading = false }
        }
    }

    fun chooseBiller(biller: BillPaymentOption) {
        selectedBiller = biller
        page = 2
        selectedProduct = null
        products = emptyList()
        customerId = ""
        validation = null
        message = null
        error = null
        scope.launch {
            actionLoading = true
            try {
                products = WalletApi.getBillProducts(token.orEmpty(), biller.code)
                if (products.isEmpty()) message = "No products are currently listed for " + biller.name + "."
            } catch (failure: Exception) {
                error = failure.message ?: "The product list could not be loaded."
            } finally { actionLoading = false }
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            IconButton(onClick = { if (page > 0) page -= 1 else onBack() }) {
                Icon(Icons.Filled.ArrowBack, contentDescription = "Back", tint = MaterialTheme.colorScheme.onBackground)
            }
            Column {
                Text(when (page) { 0 -> "Bill payments"; 1 -> selectedCategory?.title ?: "Choose provider"; 2 -> selectedBiller?.name ?: "Choose product"; 3 -> "Customer details"; else -> "Review transaction" }, color = MaterialTheme.colorScheme.onBackground, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                Text("Step ${page + 1} of 5 · MARKPAY", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
            }
        }

        OutlinedButton(onClick = onHistory, modifier = Modifier.fillMaxWidth()) {
            Text("View bill-payment history", color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.Bold)
        }

        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF10243B))) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text("MARKPAY BILL PAYMENTS", color = Color(0xFFFFB347), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Text(if (readiness?.providerActivationConfirmed == true) "Monnify service catalogue" else "Connecting to bill-payment services",
                    color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text(readiness?.message ?: "Loading available services from the MARKPAY server.",
                    color = Color(0xFFB8C7D8), fontSize = 13.sp)
            }
        }

        if (page == 0) Text("Choose a service", color = MaterialTheme.colorScheme.onBackground, fontSize = 17.sp, fontWeight = FontWeight.Bold)
        if (page == 0) when {
            loading -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = Color(0xFFFFB347))
                Text("Loading provider catalogue…", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
            }
            categories.isEmpty() -> Text("The service catalogue will appear here when provider credentials are configured.",
                color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
            else -> categories.chunked(2).forEach { rowItems ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    rowItems.forEach { category ->
                        val selected = selectedCategory?.code == category.code
                        Card(
                            Modifier.weight(1f).height(142.dp).clickable(enabled = !actionLoading) { chooseCategory(category) },
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = if (selected) Color(0xFF1C3C59) else MaterialTheme.colorScheme.surface)
                        ) {
                            Column(Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(category.icon, contentDescription = null, tint = Color(0xFFFFB347), modifier = Modifier.size(27.dp))
                                Text(category.title, color = MaterialTheme.colorScheme.onSurface, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                Text(category.description, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp, lineHeight = 14.sp, maxLines = 3)
                            }
                        }
                    }
                    if (rowItems.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }

        if (page == 1) selectedCategory?.let { category ->
            Text("Choose " + category.title + " provider", color = MaterialTheme.colorScheme.onBackground, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            if (actionLoading && billers.isEmpty()) Text("Loading billers…", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
            billers.forEach { biller ->
                Card(Modifier.fillMaxWidth().clickable(enabled = !actionLoading) { chooseBiller(biller) },
                    shape = RoundedCornerShape(13.dp),
                    colors = CardDefaults.cardColors(containerColor = if (selectedBiller?.code == biller.code) Color(0xFF1C3C59) else MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(biller.name, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                        if (biller.description.isNotBlank()) Text(biller.description, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                    }
                }
            }
        }

        if (page == 2) selectedBiller?.let { biller ->
            Text("Choose a " + biller.name + " product", color = MaterialTheme.colorScheme.onBackground, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            if (actionLoading && products.isEmpty()) Text("Loading products…", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
            products.forEach { product ->
                Card(Modifier.fillMaxWidth().clickable(enabled = !actionLoading) {
                    selectedProduct = product
                    page = 3
                    validation = null
                    message = null
                    error = null
                }, shape = RoundedCornerShape(13.dp),
                    colors = CardDefaults.cardColors(containerColor = if (selectedProduct?.code == product.code) Color(0xFF1C3C59) else MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(product.name, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                        if (product.description.isNotBlank()) Text(product.description, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                        product.amount?.let { Text("₦" + "%,d".format(it), color = Color(0xFFFFB347), fontWeight = FontWeight.Bold) }
                    }
                }
            }
        }

        if (page == 3) selectedProduct?.let { product ->
            Text("Customer details", color = MaterialTheme.colorScheme.onBackground, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            OutlinedTextField(value = customerId, onValueChange = {
                customerId = it.take(80); validation = null; message = null; error = null
            }, modifier = Modifier.fillMaxWidth(), label = { Text("Meter number, phone or smartcard number") }, singleLine = true)
            Button(onClick = {
                scope.launch {
                    actionLoading = true
                    error = null
                    message = null
                    validation = null
                    try {
                        validation = WalletApi.validateBillCustomer(token.orEmpty(), product.code, customerId)
                        message = validation?.message
                    } catch (failure: Exception) {
                        error = failure.message ?: "Customer validation failed. Check the details and try again."
                    } finally { actionLoading = false }
                }
            }, enabled = !actionLoading && customerId.trim().length >= 3, modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF8A00))) {
                Text(if (actionLoading) "Checking customer…" else "Verify customer details", color = Color.White, fontWeight = FontWeight.Bold)
            }
            validation?.let { result ->
                Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color(0xFF123B35)),
                    shape = RoundedCornerShape(14.dp)) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text("Customer verified", color = Color(0xFF8CE0B7), fontWeight = FontWeight.Bold)
                        if (result.customerName.isNotBlank()) Text(result.customerName, color = Color.White, fontWeight = FontWeight.SemiBold)
                        Text("Customer reference: " + result.customerId, color = Color(0xFFB8C7D8), fontSize = 12.sp)
                        Text(if (result.validationId != null) "Customer validation secured. Continue to review."
                            else "Provider validation did not return a transaction reference. A transaction cannot be prepared yet.",
                            color = Color(0xFFB8C7D8), fontSize = 12.sp)
                    }
                }
                if (result.validationId != null) {
                    Button(onClick = { page = 4 }, modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF8A00))) {
                        Text("Continue to review", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (page == 4) selectedProduct?.let { product ->
            Text("Review your transaction", color = MaterialTheme.colorScheme.onBackground, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(15.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text(selectedCategory?.title.orEmpty(), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                    Text(selectedBiller?.name.orEmpty(), color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                    Text(product.name, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
                    Text("Customer: " + (validation?.customerName?.takeIf { it.isNotBlank() } ?: validation?.customerId ?: customerId),
                        color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                }
            }
            OutlinedTextField(
                value = amountNaira,
                onValueChange = { amountNaira = it.filter { ch -> ch.isDigit() || ch == '.' }.take(12) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Amount (₦)") },
                readOnly = product.amount != null,
                singleLine = true
            )
            Text("Preparing this record does not debit your wallet or purchase the bill. Payment remains unavailable until MARKPAY's partner and settlement checks are complete.",
                color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
            Button(onClick = {
                scope.launch {
                    actionLoading = true
                    error = null
                    message = null
                    try {
                        val verified = validation ?: throw IllegalStateException("Verify the customer before preparing this transaction.")
                        val validationId = verified.validationId ?: throw IllegalStateException("The provider did not issue a transaction reference.")
                        val naira = amountNaira.trim().toBigDecimalOrNull()
                            ?: throw IllegalArgumentException("Enter a valid amount.")
                        val amountKobo = naira.movePointRight(2).setScale(0, RoundingMode.UNNECESSARY).longValueExact()
                        if (amountKobo <= 0L || amountKobo > 5_000_000_000L) {
                            throw IllegalArgumentException("Enter an amount between ₦0.01 and ₦50,000,000.")
                        }
                        val key = idempotencyKey ?: UUID.randomUUID().toString().also { idempotencyKey = it }
                        preparedIntent = WalletApi.prepareBillPaymentIntent(
                            token.orEmpty(), validationId, product.code, amountKobo, key
                        )
                        message = preparedIntent?.message
                    } catch (failure: Exception) {
                        error = failure.message ?: "The transaction could not be prepared."
                    } finally { actionLoading = false }
                }
            }, enabled = !actionLoading && preparedIntent == null && validation?.validationId != null,
                modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF8A00))) {
                Text(if (actionLoading) "Preparing transaction…" else "Prepare transaction", color = Color.White, fontWeight = FontWeight.Bold)
            }
            preparedIntent?.let { prepared ->
                Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF123B35))) {
                    Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Transaction prepared", color = Color(0xFF8CE0B7), fontWeight = FontWeight.Bold)
                        Text("Reference: " + prepared.transactionId, color = Color.White, fontSize = 12.sp)
                        Text("Status: " + prepared.status, color = Color.White, fontWeight = FontWeight.SemiBold)
                        Text(prepared.message, color = Color(0xFFB8C7D8), fontSize = 12.sp)
                    }
                }
            }
        }

        message?.let { Text(it, color = Color(0xFF8CE0B7), fontSize = 13.sp) }
        error?.let { Text(it, color = Color(0xFFFFB4B4), fontSize = 13.sp) }

        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text("Service availability", color = MaterialTheme.colorScheme.onSurface, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Text("Provider: Monnify", color = MaterialTheme.colorScheme.onSurface, fontSize = 13.sp)
                Text(if (readiness?.providerActivationConfirmed == true) "Bills Payment activation confirmed"
                    else "Waiting for provider credentials and catalogue access",
                    color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                Text(if (readiness?.liveVendingEnabled == true) "Live purchases enabled" else "Purchases are currently disabled",
                    color = Color(0xFFFFC078), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(2.dp))
                OutlinedButton(onClick = { scope.launch { refresh() } }, enabled = !loading && !actionLoading && token != null,
                    modifier = Modifier.fillMaxWidth()) { Text("Refresh catalogue") }
            }
        }

        Text("You can browse available billers and verify customer details. No wallet money is deducted and no bill is purchased from this screen.",
            color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
    }
}
