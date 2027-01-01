package com.investmate.app.ui.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.investmate.app.BuildConfig
import com.investmate.app.R
import com.investmate.app.data.local.entity.UserEntity
import com.investmate.app.domain.ads.AdPlacement
import com.investmate.app.domain.crud.CrudValidator
import com.investmate.app.domain.format.IndianCurrencyFormatter
import com.investmate.app.ui.ads.InvestMateBannerAdSlot
import com.investmate.app.ui.crud.CrudViewModel
import com.investmate.app.ui.subscription.MonetizationViewModel

@Composable
fun DashboardScreen(
    user: UserEntity,
    viewModel: DashboardViewModel,
    monetizationViewModel: MonetizationViewModel,
    crudViewModel: CrudViewModel,
    isHindi: Boolean,
    onToggleLanguage: () -> Unit,
    onOpenSubscriptions: () -> Unit,
    onOpenAnalytics: () -> Unit,
    onOpenIntegrations: () -> Unit,
    onOpenTransactions: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val workspaces by viewModel.workspaces.collectAsState()
    val activeWorkspace by viewModel.activeWorkspace.collectAsState()
    val goals by viewModel.goals.collectAsState()
    val investments by viewModel.investments.collectAsState()
    val liabilities by viewModel.liabilities.collectAsState()
    val syncMetadata by viewModel.syncMetadata.collectAsState()
    val pendingSyncCount by viewModel.pendingSyncCount.collectAsState()
    val isSyncing by viewModel.isSyncing.collectAsState()

    val adConfig by monetizationViewModel.adConfig.collectAsState()
    val adConsent by monetizationViewModel.adConsent.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(crudViewModel) {
        crudViewModel.feedback.collect { event ->
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(
                message = event.message,
                actionLabel = event.actionLabel,
                duration = SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) {
                event.onUndo?.invoke()
            }
        }
    }

    var showWorkspaceMenu by remember { mutableStateOf(false) }
    var showCreateWorkspaceDialog by remember { mutableStateOf(false) }
    var newWorkspaceName by remember { mutableStateOf("") }
    var newWorkspaceType by remember { mutableStateOf("FAMILY") }
    var createWorkspaceError by remember { mutableStateOf<String?>(null) }

    var showEditWorkspaceDialog by remember { mutableStateOf(false) }
    var editWorkspaceName by remember { mutableStateOf("") }
    var editWorkspaceType by remember { mutableStateOf("PERSONAL") }
    var editWorkspaceError by remember { mutableStateOf<String?>(null) }

    var showDeleteWorkspaceDialog by remember { mutableStateOf(false) }

    val workspaceTypes = listOf("PERSONAL", "FAMILY", "BUSINESS", "RETIREMENT")

    val totalAssets = investments.sumOf { it.currentValue }
    val totalLiabilities = liabilities.sumOf { it.outstandingAmount }
    val netWorth = totalAssets - totalLiabilities

    val totalGoalTarget = goals.sumOf { it.targetAmount }.coerceAtLeast(1.0)
    val totalGoalCurrent = goals.sumOf { it.currentAmount }
    val overallGoalProgress = (totalGoalCurrent / totalGoalTarget).toFloat().coerceIn(0f, 1f)
    val overallGoalPercent = (overallGoalProgress * 100).toInt()

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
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
            // Top Greeting + Compact Action Badges
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isHindi) "नमस्ते, ${user.displayName}" else "Namaste, ${user.displayName}",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.tertiary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF1E293B))
                                .border(1.dp, Color(0xFF334155), RoundedCornerShape(8.dp))
                                .clickable { onToggleLanguage() }
                                .padding(horizontal = 8.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = if (isHindi) "हिंदी" else "EN",
                                color = MaterialTheme.colorScheme.secondary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF1E293B))
                                .border(1.dp, MaterialTheme.colorScheme.tertiary, RoundedCornerShape(8.dp))
                                .clickable { onOpenSubscriptions() }
                                .padding(horizontal = 8.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = if (isHindi) "★ फ्री" else "★ PRO FREE",
                                color = MaterialTheme.colorScheme.tertiary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = "Settings & Data Vault",
                                tint = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                // Full-width Workspace Selector Pill (prevents Personal W... truncation)
                Box {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .clickable { showWorkspaceMenu = true }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = activeWorkspace?.name ?: stringResource(R.string.default_workspace),
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.secondary,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowDown,
                            contentDescription = "Switch Workspace",
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = showWorkspaceMenu,
                        onDismissRequest = { showWorkspaceMenu = false }
                    ) {
                        workspaces.forEach { ws ->
                            DropdownMenuItem(
                                text = { Text("${ws.name} (${ws.type})") },
                                onClick = {
                                    viewModel.selectWorkspace(user.userId, ws)
                                    showWorkspaceMenu = false
                                }
                            )
                        }
                        HorizontalDivider()
                        DropdownMenuItem(
                            text = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (isHindi) "नया कार्यस्थान बनाएं" else "Create Private Workspace")
                                }
                            },
                            onClick = {
                                showWorkspaceMenu = false
                                newWorkspaceName = ""
                                createWorkspaceError = null
                                showCreateWorkspaceDialog = true
                            }
                        )
                        activeWorkspace?.let { currentWs ->
                            DropdownMenuItem(
                                text = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(if (isHindi) "कार्यस्थान संपादित करें" else "Edit Current Workspace")
                                    }
                                },
                                onClick = {
                                    showWorkspaceMenu = false
                                    editWorkspaceName = currentWs.name
                                    editWorkspaceType = currentWs.type
                                    editWorkspaceError = null
                                    showEditWorkspaceDialog = true
                                }
                            )
                            DropdownMenuItem(
                                enabled = CrudValidator.canDeleteWorkspace(workspaces.size),
                                text = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            Icons.Default.Delete,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                            tint = if (CrudValidator.canDeleteWorkspace(workspaces.size)) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = if (isHindi) "कार्यस्थान हटाएं" else "Delete Current Workspace",
                                            color = if (CrudValidator.canDeleteWorkspace(workspaces.size)) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                                        )
                                    }
                                },
                                onClick = {
                                    showWorkspaceMenu = false
                                    showDeleteWorkspaceDialog = true
                                }
                            )
                        }
                    }
                }
            }

            if (BuildConfig.DEBUG) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = if (isHindi) "क्लाउड सिंक और बैकअप (RBAC: OWNER)" else "Cloud Sync & Backup (RBAC: OWNER)",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                            val versionNumber = syncMetadata?.serverVersion ?: 1L
                            val statusText = syncMetadata?.lastSyncStatus ?: "READY"
                            Text(
                                text = if (isHindi) "लंबित बदलाव: $pendingSyncCount • सर्वर v$versionNumber ($statusText)"
                                else "Pending queue: $pendingSyncCount • Server v$versionNumber ($statusText)",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                            )
                        }
                        OutlinedButton(
                            onClick = { viewModel.triggerCloudSync() },
                            enabled = !isSyncing,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = "Sync Now", modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (isSyncing) "..." else if (isHindi) "सिंक करें" else "Sync Now", fontSize = 11.sp)
                        }
                    }
                }
            }

            // Net Worth Hero Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = if (isHindi) "नेट वर्थ (कुल संपत्ति)" else stringResource(R.string.net_worth_heading),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                        )
                        Text(
                            text = IndianCurrencyFormatter.format(netWorth),
                            style = MaterialTheme.typography.headlineMedium.copy(fontSize = 26.sp, fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isHindi) "संपत्ति: ${IndianCurrencyFormatter.format(totalAssets)} | ऋण: ${IndianCurrencyFormatter.format(totalLiabilities)}"
                            else "Assets: ${IndianCurrencyFormatter.format(totalAssets)} | Loans: ${IndianCurrencyFormatter.format(totalLiabilities)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    Box(modifier = Modifier.size(62.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(
                            progress = { overallGoalProgress },
                            color = MaterialTheme.colorScheme.primary,
                            strokeWidth = 6.dp,
                            modifier = Modifier.fillMaxSize()
                        )
                        Text("$overallGoalPercent%", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenAnalytics() },
                colors = CardDefaults.cardColors(containerColor = Color(0xFF172554)),
                shape = RoundedCornerShape(14.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = if (isHindi) "पोर्टफोलियो एनालिटिक्स और रिपोर्ट" else "Portfolio Analytics & PDF/CSV Reports",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = Color.White
                        )
                        Text(
                            text = if (isHindi) "संपत्ति आवंटन चार्ट, नेट वर्थ ट्रेंड और स्टेटमेंट एक्सपोर्ट" else "Asset allocation charts, Net Worth history & statement export",
                            fontSize = 11.sp,
                            color = Color(0xFFBFDBFE)
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Open Analytics",
                        tint = Color.White
                    )
                }
            }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenIntegrations() },
                colors = CardDefaults.cardColors(containerColor = Color(0xFF064E3B)),
                shape = RoundedCornerShape(14.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = if (isHindi) "स्टेटमेंट इंपोर्ट और AMFI NAV सिंक" else "Statement Imports & AMFI NAV Sync",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = Color.White
                        )
                        Text(
                            text = if (isHindi) "CSV इंपोर्ट और लाइव म्यूचुअल फंड NAV सिंक" else "Import broker/bank CSVs & live AMFI Mutual Fund NAV lookup",
                            fontSize = 11.sp,
                            color = Color(0xFFA7F3D0)
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Open Integrations",
                        tint = Color.White
                    )
                }
            }

            Text(
                text = if (isHindi) "योजना लक्ष्य (${goals.size})" else "${stringResource(R.string.plan_goals)} (${goals.size})",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )

            if (goals.isEmpty()) {
                Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Text(
                        text = if (isHindi) "इस कार्यस्थान में कोई लक्ष्य नहीं है। 'लक्ष्य' टैब से जोड़ें।" else "No goals in this workspace yet. Add one from the Goals tab.",
                        modifier = Modifier.padding(16.dp),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    items(goals) { goal ->
                        val ratio = (goal.currentAmount / goal.targetAmount.coerceAtLeast(1.0)).toFloat().coerceIn(0f, 1f)
                        val pct = (ratio * 100).toInt()
                        Card(
                            modifier = Modifier.width(196.dp).heightIn(min = 112.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = if (isHindi && goal.titleHindi.isNotBlank()) goal.titleHindi else goal.title,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Column {
                                    Text(
                                        text = "${IndianCurrencyFormatter.format(goal.currentAmount)} ($pct%)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    LinearProgressIndicator(
                                        progress = { ratio },
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp).height(5.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Text(
                text = if (isHindi) "निवेश ट्रैकिंग (${investments.size})" else "${stringResource(R.string.track_investments)} (${investments.size})",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )

            if (investments.isEmpty()) {
                Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Text(
                        text = if (isHindi) "निवेश टैब से अपना पहला निवेश जोड़ें।" else "Add your first investment from the Invest tab.",
                        modifier = Modifier.padding(16.dp),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    items(investments) { inv ->
                        InvestmentSnippetCard(
                            name = inv.name,
                            valStr = IndianCurrencyFormatter.format(inv.currentValue),
                            category = inv.category,
                            modifier = Modifier.width(176.dp)
                        )
                    }
                }
            }

            InvestMateBannerAdSlot(
                placement = AdPlacement.DASHBOARD_BANNER,
                isAdFreeVerified = false,
                adConfig = adConfig,
                consentState = adConsent,
                onUpgradeClick = onOpenSubscriptions
            )
        }
    }

    if (showCreateWorkspaceDialog) {
        AlertDialog(
            onDismissRequest = { showCreateWorkspaceDialog = false },
            title = { Text(if (isHindi) "नया निजी कार्यस्थान" else "New Private Workspace") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = newWorkspaceName,
                        onValueChange = { newWorkspaceName = it; createWorkspaceError = null },
                        label = { Text("Workspace Name (e.g., Family Finance)") },
                        isError = createWorkspaceError != null,
                        singleLine = true
                    )
                    createWorkspaceError?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 11.sp) }
                    Text("Workspace Type:", style = MaterialTheme.typography.labelSmall)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(workspaceTypes) { type ->
                            FilterChip(
                                selected = newWorkspaceType == type,
                                onClick = { newWorkspaceType = type },
                                label = { Text(type, fontSize = 11.sp) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val err = CrudValidator.validateWorkspaceName(newWorkspaceName)
                        if (err != null) {
                            createWorkspaceError = err
                        } else {
                            viewModel.createNewWorkspace(user.userId, newWorkspaceName.trim(), newWorkspaceType)
                            newWorkspaceName = ""
                            showCreateWorkspaceDialog = false
                        }
                    }
                ) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateWorkspaceDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showEditWorkspaceDialog && activeWorkspace != null) {
        val currentWs = activeWorkspace!!
        AlertDialog(
            onDismissRequest = { showEditWorkspaceDialog = false },
            title = { Text(if (isHindi) "कार्यस्थान संपादित करें" else "Edit Workspace") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = editWorkspaceName,
                        onValueChange = { editWorkspaceName = it; editWorkspaceError = null },
                        label = { Text("Workspace Name") },
                        isError = editWorkspaceError != null,
                        singleLine = true
                    )
                    editWorkspaceError?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 11.sp) }
                    Text("Workspace Type:", style = MaterialTheme.typography.labelSmall)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(workspaceTypes) { type ->
                            FilterChip(
                                selected = editWorkspaceType == type,
                                onClick = { editWorkspaceType = type },
                                label = { Text(type, fontSize = 11.sp) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val err = CrudValidator.validateWorkspaceName(editWorkspaceName)
                        if (err != null) {
                            editWorkspaceError = err
                        } else {
                            crudViewModel.updateWorkspace(currentWs, editWorkspaceName, editWorkspaceType) { updated ->
                                viewModel.selectWorkspace(user.userId, updated)
                            }
                            showEditWorkspaceDialog = false
                        }
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showEditWorkspaceDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showDeleteWorkspaceDialog && activeWorkspace != null) {
        val wsToDelete = activeWorkspace!!
        AlertDialog(
            onDismissRequest = { showDeleteWorkspaceDialog = false },
            title = { Text("Delete '${wsToDelete.name}'?") },
            text = {
                Text(
                    "This permanently deletes this workspace along with its ${goals.size} goals, ${investments.size} investments, ${liabilities.size} loans, transactions, and net worth snapshots. This cannot be undone."
                )
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        val fallback = workspaces.firstOrNull { it.workspaceId != wsToDelete.workspaceId }
                        if (fallback != null) {
                            viewModel.selectWorkspace(user.userId, fallback)
                            crudViewModel.deleteWorkspaceCascade(wsToDelete)
                        }
                        showDeleteWorkspaceDialog = false
                    }
                ) { Text("Delete Permanently") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteWorkspaceDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun InvestmentSnippetCard(name: String, valStr: String, category: String = "", modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.heightIn(min = 112.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = name,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (category.isNotBlank()) {
                Text(
                    text = category.replace('_', ' '),
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.tertiary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = valStr,
                fontSize = 15.sp,
                color = MaterialTheme.colorScheme.secondary,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}