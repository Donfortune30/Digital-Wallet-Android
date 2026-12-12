package com.donfortune.digitalwallet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

private data class BillCategoryUi(
    val id: String,
    val title: String,
    val description: String,
    val icon: ImageVector
)

private val markPayBillCategories = listOf(
    BillCategoryUi("airtime", "Airtime", "Top up supported Nigerian mobile networks.", Icons.Filled.PhoneAndroid),
    BillCategoryUi("data", "Data", "Purchase mobile data bundles.", Icons.Filled.Wifi),
    BillCategoryUi("electricity", "Electricity", "Pay electricity bills and buy meter tokens.", Icons.Filled.Bolt),
    BillCategoryUi("tv", "TV subscription", "Renew supported cable and satellite TV plans.", Icons.Filled.Tv)
)

@Composable
fun BillPaymentsScreen(token: String?, onBack: () -> Unit) {
    var readiness by remember(token) { mutableStateOf<BillPaymentReadiness?>(null) }
    var loading by remember(token) { mutableStateOf(token != null) }
    var error by remember(token) { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    suspend fun refresh() {
        val sessionToken = token
        if (sessionToken.isNullOrBlank()) {
            error = "Sign in to check bill-payment availability."
            loading = false
            return
        }
        loading = true
        error = null
        try {
            readiness = WalletApi.getBillPaymentReadiness(sessionToken)
        } catch (failure: Exception) {
            error = failure.message ?: "Bill-payment status is temporarily unavailable."
        } finally {
            loading = false
        }
    }

    LaunchedEffect(token) { refresh() }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            IconButton(onClick = onBack) {
                Icon(Icons.Filled.ArrowBack, contentDescription = "Back", tint = MaterialTheme.colorScheme.onBackground)
            }
            Column {
                Text("Bill payments", color = MaterialTheme.colorScheme.onBackground, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                Text("Airtime, data, electricity and TV", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF10243B))
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("MARKPAY BILL PAYMENTS", color = Color(0xFFFFB347), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Text("Coming soon", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                Text(
                    "We are preparing Monnify bill-payment services. You can view the supported service types below, but purchases are not open yet.",
                    color = Color(0xFFB8C7D8), fontSize = 13.sp
                )
            }
        }

        Text("Choose a service", color = MaterialTheme.colorScheme.onBackground, fontSize = 17.sp, fontWeight = FontWeight.Bold)
        markPayBillCategories.chunked(2).forEach { rowItems ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                rowItems.forEach { category ->
                    Card(
                        modifier = Modifier.weight(1f).height(142.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(category.icon, contentDescription = null, tint = Color(0xFFFFB347), modifier = Modifier.size(27.dp))
                            Text(category.title, color = MaterialTheme.colorScheme.onSurface, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            Text(category.description, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp, lineHeight = 15.sp)
                        }
                    }
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text("Service availability", color = MaterialTheme.colorScheme.onSurface, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                when {
                    loading -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color(0xFFFFB347))
                        Text("Checking provider readiness…", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                    }
                    error != null -> Text(error!!, color = Color(0xFFFFB4B4), fontSize = 12.sp)
                    else -> {
                        Text("Provider: Monnify", color = MaterialTheme.colorScheme.onSurface, fontSize = 12.sp)
                        Text(
                            if (readiness?.providerActivationConfirmed == true) "Provider activation confirmed"
                            else "Waiting for Monnify Bills Payment activation",
                            color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp
                        )
                        Text(
                            "Live purchases: Disabled",
                            color = Color(0xFFFFC078), fontSize = 12.sp, fontWeight = FontWeight.Bold
                        )
                    }
                }
                Spacer(Modifier.height(2.dp))
                OutlinedButton(
                    onClick = { scope.launch { refresh() } },
                    enabled = !loading && token != null,
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Refresh availability") }
            }
        }

        Text(
            "No wallet money is deducted and no biller is contacted from this screen. Live purchases will only be enabled after provider activation, partner approval and end-to-end testing.",
            color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp
        )
    }
}
