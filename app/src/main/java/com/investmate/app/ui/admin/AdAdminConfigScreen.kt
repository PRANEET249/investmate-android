@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.investmate.app.ui.admin

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.investmate.app.ui.subscription.MonetizationViewModel

@Composable
fun AdAdminConfigScreen(
    viewModel: MonetizationViewModel,
    onBackClick: () -> Unit
) {
    val config by viewModel.adConfig.collectAsState()

    var adsEnabled by remember(config) { mutableStateOf(config.adsEnabled) }
    var testMode by remember(config) { mutableStateOf(config.testMode) }
    var dashboardBanner by remember(config) { mutableStateOf(config.dashboardBannerEnabled) }
    var newsNative by remember(config) { mutableStateOf(config.newsNativeEnabled) }
    var frequencyText by remember(config) { mutableStateOf(config.newsAdFrequency.toString()) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Admin Advertising Controls") },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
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
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Provider & Placement Configuration", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.tertiary)
                    Text("Provider: ${config.provider} • Eligible Plan: FREE only", fontSize = 12.sp, color = MaterialTheme.colorScheme.secondary)

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Master Advertising Switch")
                        Switch(checked = adsEnabled, onCheckedChange = { adsEnabled = it })
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Official Google Test Ads Mode")
                        Switch(checked = testMode, onCheckedChange = { testMode = it })
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Dashboard Non-Critical Banner")
                        Switch(checked = dashboardBanner, onCheckedChange = { dashboardBanner = it })
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("News Feed Native Ads (Labeled)")
                        Switch(checked = newsNative, onCheckedChange = { newsNative = it })
                    }

                    OutlinedTextField(
                        value = frequencyText,
                        onValueChange = { frequencyText = it },
                        label = { Text("News Native Ad Frequency (every N articles, min 2)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    Button(
                        onClick = {
                            viewModel.updateAdminAdConfig(
                                config.copy(
                                    adsEnabled = adsEnabled,
                                    testMode = testMode,
                                    dashboardBannerEnabled = dashboardBanner,
                                    newsNativeEnabled = newsNative,
                                    newsAdFrequency = (frequencyText.toIntOrNull() ?: 3).coerceIn(2, 10)
                                )
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Save Advertising Configuration")
                    }
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Advertising Analytics & Revenue Reporting", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.tertiary)
                    Text(
                        text = "Official AdMob Reporting API not yet connected (Development Test Mode). Estimated and finalized earnings are never fabricated or inferred from local clicks.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f)
                    )
                    HorizontalDivider()
                    Text("Impressions / Requests / Fill Rate: Pending Live AdMob API Link", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Text("Estimated Earnings (INR): — (Awaiting AdMob Mediation Report)", fontSize = 12.sp, color = MaterialTheme.colorScheme.secondary)
                    Text("Finalized Earnings (INR): — (Monthly AdMob Settlement)", fontSize = 12.sp, color = MaterialTheme.colorScheme.secondary)
                }
            }
        }
    }
}