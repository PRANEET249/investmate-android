package com.investmate.app.ui.security

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.investmate.app.core.security.AppLockManager
import com.investmate.app.core.security.BiometricPromptHelper
import com.investmate.app.domain.security.AppLockPolicy

@Composable
fun AppLockScreen(
    appLockManager: AppLockManager,
    isHindi: Boolean
) {
    val context = LocalContext.current
    val isBiometricEnabled by appLockManager.isBiometricEnabled.collectAsState()
    val biometricReady = remember(context, isBiometricEnabled) {
        isBiometricEnabled && BiometricPromptHelper.isBiometricAvailable(context)
    }

    var pinInput by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    fun launchBiometric() {
        if (!biometricReady) return
        BiometricPromptHelper.authenticate(
            context = context,
            title = if (isHindi) "InvestMate अनलॉक करें" else "Unlock InvestMate",
            subtitle = if (isHindi) "अपने वॉल्ट तक पहुंचने के लिए बायोमेट्रिक पुष्टि करें" else "Verify fingerprint or face to open your vault",
            negativeButtonLabel = if (isHindi) "PIN उपयोग करें" else "Use PIN",
            onSuccess = { appLockManager.unlockViaBiometric() },
            onError = { msg -> errorMessage = msg }
        )
    }

    LaunchedEffect(biometricReady) {
        if (biometricReady) {
            launchBiometric()
        }
    }

    fun appendDigit(digit: String) {
        if (pinInput.length >= AppLockPolicy.PIN_LENGTH) return
        errorMessage = null
        val next = pinInput + digit
        pinInput = next
        if (next.length == AppLockPolicy.PIN_LENGTH) {
            val ok = appLockManager.verifyAndUnlock(next)
            if (!ok) {
                errorMessage = if (isHindi) "गलत PIN। कृपया पुनः प्रयास करें।" else "Incorrect PIN. Please try again."
                pinInput = ""
            }
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Spacer(Modifier.height(16.dp))

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = "Vault Locked",
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(32.dp)
                    )
                }
                Text(
                    text = if (isHindi) "InvestMate वॉल्ट लॉक है" else "InvestMate Vault Locked",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = if (isHindi) "अपना 4-अंकों का PIN दर्ज करें" else "Enter your 4-digit PIN to continue",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f)
                )

                // 4 PIN Dots
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.padding(top = 12.dp)
                ) {
                    repeat(AppLockPolicy.PIN_LENGTH) { idx ->
                        val filled = idx < pinInput.length
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(
                                    if (filled) MaterialTheme.colorScheme.secondary
                                    else MaterialTheme.colorScheme.surface
                                )
                                .border(2.dp, MaterialTheme.colorScheme.secondary, CircleShape)
                        )
                    }
                }

                errorMessage?.let {
                    Text(
                        text = it,
                        color = MaterialTheme.colorScheme.error,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }

            // Numeric Keypad
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                val rows = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9")
                )
                rows.forEach { rowDigits ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        rowDigits.forEach { digit ->
                            PinKeyButton(label = digit, onClick = { appendDigit(digit) })
                        }
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PinKeyButton(
                        label = if (biometricReady) "BIO" else "CLR",
                        isAccent = biometricReady,
                        onClick = {
                            if (biometricReady) launchBiometric() else {
                                pinInput = ""
                                errorMessage = null
                            }
                        }
                    )
                    PinKeyButton(label = "0", onClick = { appendDigit("0") })
                    PinKeyButton(
                        label = "⌫",
                        onClick = {
                            if (pinInput.isNotEmpty()) {
                                pinInput = pinInput.dropLast(1)
                            }
                        }
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun PinKeyButton(
    label: String,
    isAccent: Boolean = false,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(72.dp)
            .clip(RoundedCornerShape(36.dp))
            .background(
                if (isAccent) MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                else MaterialTheme.colorScheme.surface
            )
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = if (label.length > 1) 14.sp else 22.sp,
            fontWeight = FontWeight.Bold,
            color = if (isAccent) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface
        )
    }
}