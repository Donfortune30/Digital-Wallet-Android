package com.donfortune.digitalwallet

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@Composable
fun DeviceSessionsScreen(token: String, onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    var sessions by remember { mutableStateOf<List<DeviceSession>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var working by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    var confirmSessionId by remember { mutableStateOf<String?>(null) }
    var confirmAll by remember { mutableStateOf(false) }

    fun refresh() {
        scope.launch {
            loading = true
            error = null
            try { sessions = WalletApi.getDeviceSessions(token) }
            catch (e: Exception) { error = e.message ?: "Could not load signed-in devices." }
            finally { loading = false }
        }
    }
    LaunchedEffect(token) { refresh() }

    Column(
        Modifier.fillMaxSize().background(Color(0xFF071426)).verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Device & session management", color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Bold)
        Text("Review devices signed in to your MARKPAY account. You can sign out devices you no longer use.",
            color = Color(0xFFB8C6D8), fontSize = 13.sp)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onBack, modifier = Modifier.weight(1f)) { Text("Back") }
            OutlinedButton(onClick = { refresh() }, enabled = !loading && !working, modifier = Modifier.weight(1f)) { Text("Refresh") }
        }
        message?.let { Text(it, color = Color(0xFF8FE0B0), fontSize = 13.sp) }
        error?.let { Text(it, color = Color(0xFFFFB4B4), fontSize = 13.sp) }
        if (loading) Text("Loading signed-in devices…", color = Color(0xFFB8C6D8))
        if (!loading && error == null && sessions.isEmpty()) {
            Text("No active device sessions were found.", color = Color(0xFFB8C6D8))
        }
        sessions.forEach { session ->
            Card(
                Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF10243B))
            ) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(session.deviceName, color = Color.White, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        if (session.isCurrent) Text("This device", color = Color(0xFFFFA33A), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                    Text("Last active: ${formatSessionDate(session.lastActiveAt)}", color = Color(0xFFB8C6D8), fontSize = 12.sp)
                    Text("Signed in: ${formatSessionDate(session.createdAt)}", color = Color(0xFFB8C6D8), fontSize = 12.sp)
                    Text("Session expires: ${formatSessionDate(session.expiresAt)}", color = Color(0xFF879CB3), fontSize = 11.sp)
                    if (!session.isCurrent) {
                        if (confirmSessionId == session.id) {
                            Text("Sign out this device? It will need the account password to sign in again.", color = Color(0xFFFFC98A), fontSize = 12.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = {
                                    scope.launch {
                                        working = true; error = null; message = null
                                        try {
                                            WalletApi.revokeDeviceSession(token, session.id)
                                            confirmSessionId = null
                                            message = "Device signed out successfully."
                                            sessions = WalletApi.getDeviceSessions(token)
                                        } catch (e: Exception) { error = e.message ?: "Could not sign out this device." }
                                        finally { working = false }
                                    }
                                }, enabled = !working, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF8A00))) { Text("Confirm sign out") }
                                OutlinedButton(onClick = { confirmSessionId = null }, enabled = !working) { Text("Cancel") }
                            }
                        } else {
                            OutlinedButton(onClick = { confirmSessionId = session.id; confirmAll = false }, enabled = !working) {
                                Text("Sign out device")
                            }
                        }
                    }
                }
            }
        }
        if (sessions.count { !it.isCurrent } > 0) {
            Spacer(Modifier.height(2.dp))
            if (confirmAll) {
                Text("This will sign out every other device and keep this device active.", color = Color(0xFFFFC98A), fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = {
                        scope.launch {
                            working = true; error = null; message = null
                            try {
                                val count = WalletApi.revokeOtherDeviceSessions(token)
                                message = "$count other device session(s) signed out."
                                confirmAll = false
                                sessions = WalletApi.getDeviceSessions(token)
                            } catch (e: Exception) { error = e.message ?: "Could not sign out other devices." }
                            finally { working = false }
                        }
                    }, enabled = !working, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF8A00))) { Text("Confirm sign out all") }
                    OutlinedButton(onClick = { confirmAll = false }, enabled = !working) { Text("Cancel") }
                }
            } else {
                Button(onClick = { confirmAll = true; confirmSessionId = null }, enabled = !working,
                    modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF8A00))) {
                    Text("Sign out all other devices", color = Color(0xFF071426), fontWeight = FontWeight.Bold)
                }
            }
        }
        Text("For security, session tokens and IP addresses are never shown. Your current device stays signed in when you sign out other devices.",
            color = Color(0xFF879CB3), fontSize = 11.sp)
    }
}

private fun formatSessionDate(value: String): String {
    return try {
        val parser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val date: Date = parser.parse(value.take(19)) ?: return "Unavailable"
        SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(date)
    } catch (_: Exception) { "Unavailable" }
}
