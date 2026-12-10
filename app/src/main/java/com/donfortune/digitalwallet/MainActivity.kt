package com.donfortune.digitalwallet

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
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Ink = Color(0xFF173B57)
private val Teal = Color(0xFF16A6A1)
private val Canvas = Color(0xFFF4F7FA)
private val Muted = Color(0xFF718096)

private data class WalletService(val name: String, val symbol: String, val description: String)

private val walletServices = listOf(
    WalletService("Airtime", "📱", "VTU purchase"),
    WalletService("Data", "🌐", "Data bundles"),
    WalletService("E-pin", "🎟️", "Digital recharge pins"),
    WalletService("TV", "📺", "TV subscription"),
    WalletService("Electricity", "💡", "Buy meter token"),
    WalletService("Transfer", "↗", "Send to a bank"),
    WalletService("Withdraw", "🏦", "Withdraw funds"),
    WalletService("Verify account", "✓", "Check account name")
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { WalletApp() }
    }
}

@Composable
private fun WalletApp() {
    var selectedTab by remember { mutableStateOf("Home") }
    var selectedService by remember { mutableStateOf<WalletService?>(null) }

    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Ink,
            secondary = Teal,
            background = Canvas,
            surface = Color.White
        )
    ) {
        Scaffold(
            containerColor = Canvas,
            bottomBar = {
                NavigationBar(containerColor = Color.White) {
                    listOf("Home" to "⌂", "Activity" to "↻", "Profile" to "○").forEach { item ->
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
            when (selectedTab) {
                "Home" -> HomeScreen(padding, onServiceSelected = { selectedService = it })
                "Activity" -> ActivityScreen(padding)
                else -> ProfileScreen(padding)
            }
        }

        selectedService?.let { service ->
            AlertDialog(
                onDismissRequest = { selectedService = null },
                title = { Text(service.name) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(service.description)
                        Text(
                            "This is a preview screen. Provider connections and real transactions will be added through a secure backend.",
                            color = Muted
                        )
                        Text("Demo only — no money will move and no provider request is sent.", fontWeight = FontWeight.SemiBold)
                    }
                },
                confirmButton = {
                    TextButton(onClick = { selectedService = null }) { Text("Close") }
                }
            )
        }
    }
}

@Composable
private fun HomeScreen(
    padding: PaddingValues,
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
            Text("Good day", color = Muted, fontSize = 14.sp)
            Text("Your wallet", color = Ink, fontSize = 26.sp, fontWeight = FontWeight.Bold)
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Ink)
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("AVAILABLE BALANCE  •  DEMO", color = Color(0xFFD4E4EE), fontSize = 12.sp)
                Text("₦125,000.00", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { onServiceSelected(WalletService("Add money", "＋", "Wallet funding")) },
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
            Text("Pay bills & services", color = Ink, fontSize = 19.sp, fontWeight = FontWeight.Bold)
            walletServices.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    pair.forEach { service ->
                        ServiceTile(
                            service = service,
                            modifier = Modifier.weight(1f),
                            onClick = { onServiceSelected(service) }
                        )
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Your money, in one place", color = Ink, fontWeight = FontWeight.Bold)
                Text(
                    "Wallet funding, payments and transfers will be connected after the secure transaction foundation is ready.",
                    color = Muted,
                    fontSize = 13.sp
                )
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
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                modifier = Modifier.size(34.dp),
                shape = RoundedCornerShape(11.dp),
                color = Color(0xFFE8F5F4)
            ) {
                androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                    Text(service.symbol, fontSize = 17.sp)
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
private fun ActivityScreen(padding: PaddingValues) {
    Column(
        modifier = Modifier.fillMaxSize().padding(padding).padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Activity", color = Ink, fontSize = 26.sp, fontWeight = FontWeight.Bold)
        Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("No transactions yet", color = Ink, fontWeight = FontWeight.SemiBold)
                Text("Your deposits, bill payments and transfers will appear here.", color = Muted)
            }
        }
    }
}

@Composable
private fun ProfileScreen(padding: PaddingValues) {
    Column(
        modifier = Modifier.fillMaxSize().padding(padding).padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Profile", color = Ink, fontSize = 26.sp, fontWeight = FontWeight.Bold)
        Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Welcome", color = Ink, fontWeight = FontWeight.SemiBold)
                Text("Account registration, identity checks and security settings will be added in a later milestone.", color = Muted)
            }
        }
    }
}
