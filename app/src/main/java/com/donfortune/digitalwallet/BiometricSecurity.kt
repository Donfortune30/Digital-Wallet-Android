package com.donfortune.digitalwallet

import android.os.Build
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity

object BiometricSecurityStore {
    private const val PREFS = "markpay_biometric_security"
    private const val ENABLED = "app_lock_enabled"

    fun isEnabled(context: android.content.Context): Boolean =
        context.getSharedPreferences(PREFS, android.content.Context.MODE_PRIVATE)
            .getBoolean(ENABLED, false)

    fun setEnabled(context: android.content.Context, enabled: Boolean) {
        check(context.getSharedPreferences(PREFS, android.content.Context.MODE_PRIVATE)
            .edit().putBoolean(ENABLED, enabled).commit()) { "Could not save biometric security setting." }
    }

    fun canAuthenticate(context: android.content.Context): Boolean {
        val manager = BiometricManager.from(context)
        val authenticators = if (Build.VERSION.SDK_INT >= 30) {
            BiometricManager.Authenticators.BIOMETRIC_WEAK or BiometricManager.Authenticators.DEVICE_CREDENTIAL
        } else {
            BiometricManager.Authenticators.BIOMETRIC_WEAK
        }
        return manager.canAuthenticate(authenticators) == BiometricManager.BIOMETRIC_SUCCESS
    }
}

fun authenticateForMarkPay(activity: FragmentActivity, onResult: (Boolean) -> Unit) {
    val executor = activity.mainExecutor
    val prompt = BiometricPrompt(activity, executor, object : BiometricPrompt.AuthenticationCallback() {
        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
            onResult(true)
        }

        override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
            onResult(false)
        }

        override fun onAuthenticationFailed() {
            // Keep the prompt open; a non-matching biometric is not a terminal result.
        }
    })
    val promptBuilder = BiometricPrompt.PromptInfo.Builder()
        .setTitle("Unlock MARKPAY")
        .setSubtitle("Verify your identity to access your wallet")
    if (Build.VERSION.SDK_INT >= 30) {
        promptBuilder.setAllowedAuthenticators(
            BiometricManager.Authenticators.BIOMETRIC_WEAK or
                BiometricManager.Authenticators.DEVICE_CREDENTIAL
        )
    } else {
        promptBuilder.setDeviceCredentialAllowed(true)
    }
    val promptInfo = promptBuilder.build()
    prompt.authenticate(promptInfo)
}

@Composable
fun BiometricLockScreen(onUnlock: () -> Unit, onUsePassword: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().background(Color(0xFF071426)).padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("MARKPAY", color = Color(0xFFFF8A00), fontSize = 28.sp)
        Spacer(Modifier.height(18.dp))
        Text("Your wallet is locked", color = Color(0xFFF4F6FA), fontSize = 22.sp)
        Spacer(Modifier.height(8.dp))
        Text("Use your fingerprint, face, or device screen lock to continue.", color = Color(0xFFB8C7D8), fontSize = 14.sp)
        Spacer(Modifier.height(26.dp))
        Button(onClick = onUnlock, modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF8A00))) {
            Text("Unlock MARKPAY", color = Color(0xFF071426))
        }
        Spacer(Modifier.height(10.dp))
        OutlinedButton(onClick = onUsePassword, modifier = Modifier.fillMaxWidth()) {
            Text("Sign out and use password", color = Color(0xFFF4F6FA))
        }
    }
}
