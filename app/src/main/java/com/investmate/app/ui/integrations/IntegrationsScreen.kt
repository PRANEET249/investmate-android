@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.investmate.app.ui.integrations
import com.investmate.app.BuildConfig

import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.investmate.app.domain.integrations.AmfiNavRecord
import com.investmate.app.domain.integrations.StatementImportParser
import com.investmate.app.ui.dashboard.DashboardViewModel
import java.util.Locale

@Composable
fun IntegrationsScreen(
    dashboardViewModel: DashboardViewModel,
    integrationsViewModel: IntegrationsViewModel,
    onBackClick: () -> Unit
) {
    val context = LocalContext.current
    val activeWorkspace by dashboardViewModel.activeWorkspace.collectAsState()
    val isHindi by dashboardViewModel.isHindi.collectAsState()

    val importJobs by integrationsViewModel.importJobs.collectAsState()
    val consents by integrationsViewModel.consents.collectAsState()
    val preview by integrationsViewModel.previewResult.collectAsState()
    val previewFileName by integrationsViewModel.previewFileName.collectAsState()
    val amfiResults by integrationsViewModel.amfiResults.collectAsState()
    val amfiSource by integrationsViewModel.amfiSourceLabel.collectAsState()
    val isSearchingAmfi by integrationsViewModel.isSearchingAmfi.collectAsState()
    val statusMsg by integrationsViewModel.statusMessage.collectAsState()

    val wsId = activeWorkspace?.workspaceId ?: "ws_personal_rohan_123"
    var selectedTab by remember { mutableIntStateOf(0) }
    var amfiQuery by remember { mutableStateOf("Parag Parikh") }
    var selectedAmfiRecord by remember { mutableStateOf<AmfiNavRecord?>(null) }
    var unitsInput by remember { mutableStateOf("100") }
    var investedInput by remember { mutableStateOf("7500") }

    LaunchedEffect(wsId) {
        integrationsViewModel.loadWorkspace(wsId)
    }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            var displayName = "statement.csv"
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (nameIdx >= 0 && cursor.moveToFirst()) {
                    displayName = cursor.getString(nameIdx) ?: displayName
                }
            }
            val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
            integrationsViewModel.previewRawStatement(displayName, text)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (isHindi) "स्टेटमेंट इंपोर्ट और इंटीग्रेशन" else "Statement Imports & Integrations") },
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
            if (statusMsg.isNotBlank()) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                        Text(statusMsg, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }

            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.secondary
            ) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("CSV Import", fontSize = 12.sp) })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("AMFI NAV", fontSize = 12.sp) })
                if (BuildConfig.DEBUG) { Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("AA Hub", fontSize = 12.sp) }) }
            }

            when (selectedTab) {
                0 -> {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Import Broker, Mutual Fund or Bank CSV", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.tertiary)
                            Text(
                                text = "Select any .csv statement from your phone storage (Zerodha, Groww, CAMS, Bank CSV, or InvestMate export). Duplicates are automatically skipped.",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f)
                            )

                            Button(
                                onClick = { filePickerLauncher.launch(arrayOf("text/*", "text/csv", "application/vnd.ms-excel")) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Choose CSV File from Device")
                            }

                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        integrationsViewModel.previewRawStatement(
                                            "sample_holdings.csv",
                                            StatementImportParser.SAMPLE_HOLDINGS_CSV
                                        )
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Sample Holdings", fontSize = 11.sp)
                                }
                                OutlinedButton(
                                    onClick = {
                                        integrationsViewModel.previewRawStatement(
                                            "sample_bank_txns.csv",
                                            StatementImportParser.SAMPLE_BANK_TXN_CSV
                                        )
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Sample Bank CSV", fontSize = 11.sp)
                                }
                            }
                        }
                    }

                    preview?.let { parsed ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Import Preview: $previewFileName", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.secondary)
                                Text(
                                    text = "Holdings found: ${parsed.holdings.size} • Transactions found: ${parsed.transactions.size} • Skipped/Invalid rows: ${parsed.rejectedRows}",
                                    fontSize = 12.sp
                                )

                                parsed.holdings.take(5).forEach { h ->
                                    Text(
                                        text = "• ${h.name} [${h.category}] — ₹${String.format(Locale.US, "%,.0f", h.currentValue)}",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
                                    )
                                }
                                parsed.transactions.take(5).forEach { t ->
                                    Text(
                                        text = "• ${t.title} [${t.type}] — ₹${String.format(Locale.US, "%,.0f", t.amount)}",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
                                    )
                                }

                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Button(
                                        onClick = { integrationsViewModel.commitPreview(wsId) },
                                        enabled = parsed.holdings.isNotEmpty() || parsed.transactions.isNotEmpty(),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Commit Import")
                                    }
                                    OutlinedButton(
                                        onClick = { integrationsViewModel.clearPreview() },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Cancel")
                                    }
                                }
                            }
                        }
                    }

                    if (importJobs.isNotEmpty()) {
                        Text("Recent Import History (${importJobs.size})", style = MaterialTheme.typography.titleMedium)
                        importJobs.take(6).forEach { job ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(job.fileName, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    Text(
                                        text = "${job.sourceType} • Imported: ${job.importedCount} • Skipped Dupes: ${job.skippedDuplicates} (${job.status})",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                            }
                        }
                    }
                }

                1 -> {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Official AMFI India Daily Mutual Fund NAV", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.tertiary)
                            Text(
                                text = "Searches AMFI NAVAll.txt (supports post-Aug 2026 8-column Plan/Option format) to add Mutual Funds at the latest official NAV.",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f)
                            )

                            OutlinedTextField(
                                value = amfiQuery,
                                onValueChange = { amfiQuery = it },
                                label = { Text("Search Scheme Name, Code or ISIN") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )

                            Button(
                                onClick = { integrationsViewModel.searchAmfi(amfiQuery) },
                                enabled = !isSearchingAmfi,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (isSearchingAmfi) "Fetching AMFI NAVAll.txt..." else "Search Official AMFI NAV")
                            }

                            if (amfiSource.isNotBlank()) {
                                Text("Source: $amfiSource", fontSize = 11.sp, color = MaterialTheme.colorScheme.secondary)
                            }
                        }
                    }

                    amfiResults.forEach { rec ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(rec.schemeName, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    val meta = listOf(rec.plan, rec.option).filter { it.isNotBlank() }.joinToString(" • ")
                                    Text(
                                        text = "#${rec.schemeCode}${if (meta.isNotBlank()) " • $meta" else ""} • ${rec.navDate}",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.tertiary
                                    )
                                    Text(
                                        text = "NAV: ₹${String.format(Locale.US, "%.4f", rec.nav)}",
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                                OutlinedButton(
                                    onClick = {
                                        selectedAmfiRecord = rec
                                        unitsInput = "100"
                                        investedInput = String.format(Locale.US, "%.0f", rec.nav * 90.0)
                                    }
                                ) {
                                    Text("+ Add", fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }

                else -> {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Account Aggregator (AA) Consent Hub", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.tertiary)
                            Text(
                                text = "Aligned with RBI NBFC-AA Directions (2025) and ReBIT Interoperability API v1.1.0. InvestMate never requests bank passwords or performs unauthorized screen scraping.",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                            )
                            Text(
                                text = "Status: Consent Architecture Ready (Live FIP bank/demat sync activates when linked to a regulated RBI/SEBI FIU/TSP partner).",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.secondary
                            )

                            Button(
                                onClick = {
                                    integrationsViewModel.createConsentDraft(
                                        workspaceId = wsId,
                                        providerName = "ReBIT AA Interoperability Gateway",
                                        fiTypes = "DEPOSIT,MUTUAL_FUNDS,EQUITIES,GSEC"
                                    )
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Create Consent Artifact Draft (90 Days)")
                            }
                        }
                    }

                    consents.forEach { consent ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(consent.providerName, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    Text("Scope: ${consent.fiTypes}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f))
                                    Text("ID: ${consent.consentId} • Status: ${consent.status}", fontSize = 11.sp, color = MaterialTheme.colorScheme.tertiary)
                                }
                                if (consent.status != "REVOKED") {
                                    OutlinedButton(onClick = { integrationsViewModel.revokeConsent(consent.consentId) }) {
                                        Text("Revoke", fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    selectedAmfiRecord?.let { rec ->
        AlertDialog(
            onDismissRequest = { selectedAmfiRecord = null },
            title = { Text("Add Fund at Official AMFI NAV") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(rec.schemeName, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text("Latest NAV: ₹${String.format(Locale.US, "%.4f", rec.nav)} (${rec.navDate})", fontSize = 12.sp, color = MaterialTheme.colorScheme.secondary)
                    OutlinedTextField(
                        value = unitsInput,
                        onValueChange = { unitsInput = it },
                        label = { Text("Total Units Held") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = investedInput,
                        onValueChange = { investedInput = it },
                        label = { Text("Total Invested Cost (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val units = unitsInput.toDoubleOrNull() ?: 0.0
                        val invested = investedInput.toDoubleOrNull() ?: (units * rec.nav)
                        if (units > 0.0) {
                            integrationsViewModel.addAmfiHolding(wsId, rec, units, invested)
                            selectedAmfiRecord = null
                        }
                    }
                ) {
                    Text("Add to Portfolio")
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedAmfiRecord = null }) { Text("Cancel") }
            }
        )
    }
}