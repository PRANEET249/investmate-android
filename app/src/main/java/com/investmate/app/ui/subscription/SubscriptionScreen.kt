@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.investmate.app.ui.subscription

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun SubscriptionScreen(
    viewModel: MonetizationViewModel,
    onBackClick: () -> Unit,
    showAdminControls: Boolean = false,
    onOpenAdAdmin: () -> Unit
) {
    val adConfig by viewModel.adConfig.collectAsState()

    val unlockedFeatures = listOf(
        "Unlimited Workspaces (Personal, Family, Business & Retirement)",
        "Offline A4 PDF & CSV Financial Statement Exports",
        "Pro Portfolio Risk, Diversification Score & Concentration Alerts",
        "Reducing-Balance Loan & EMI Principal/Interest Tracker",
        "Per-Loan EMI & Multi-Frequency SIP Countdown Reminders",
        "Transactions Ledger with Month/Year Cashflow Comparison & Undo",
        "Free Mutual Fund Progressive Reports (AMFI) & NPS Calculator",
        "Local JSON Vault Backup & Restore + 4-Digit PIN / Biometric Lock",
        "Bilingual English & Hindi Experience Across All Screens"
    )

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                windowInsets = WindowInsets(0, 0, 0, 0),
                title = { Text("All Features Free Forever") },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (showAdminControls) {
                        IconButton(onClick = onOpenAdAdmin) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = "Ad Admin Controls",
                                tint = MaterialTheme.colorScheme.tertiary
                            )
                        }
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(paddingValues)
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Star, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                        Text(
                            text = "100% Free Forever (₹0 / Lifetime)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                    Text(
                        text = "Every Plus, Family, and Pro tool in InvestMate is completely unlocked for all users with zero subscription fees. InvestMate stays free through non-intrusive Google Ads while keeping your financial records private on your device.",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                    )
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Included For Every User",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.secondary,
                        fontWeight = FontWeight.Bold
                    )
                    unlockedFeatures.forEach { feature ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(text = feature, fontSize = 13.sp)
                        }
                    }
                }
            }

            if (showAdminControls) {
                OutlinedButton(
                    onClick = onOpenAdAdmin,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Open AdMob Admin Config (Ads Enabled: ${adConfig.adsEnabled})")
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}