@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.investmate.app.ui.transactions

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.investmate.app.data.local.entity.TransactionEntity
import com.investmate.app.domain.format.IndianCurrencyFormatter
import com.investmate.app.domain.ledger.CashflowPeriodAnalyzer
import com.investmate.app.domain.ledger.CashflowPeriodMode
import com.investmate.app.domain.ledger.LedgerFilter
import com.investmate.app.domain.ledger.TransactionLedgerAnalyzer
import com.investmate.app.ui.ads.InvestMateNewsNativeAdCard
import com.investmate.app.ui.dashboard.DashboardViewModel
import com.investmate.app.ui.subscription.MonetizationViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun TransactionsScreen(
    dashboardViewModel: DashboardViewModel,
    transactionsViewModel: TransactionsViewModel,
    monetizationViewModel: MonetizationViewModel,
    isHindi: Boolean,
    isRootTab: Boolean = false,
    onBackClick: (() -> Unit)? = null
) {
    val activeWorkspace by dashboardViewModel.activeWorkspace.collectAsState()
    val allTransactions by transactionsViewModel.transactions.collectAsState()
    val adConfig by monetizationViewModel.adConfig.collectAsState()
    val adConsent by monetizationViewModel.adConsent.collectAsState()

    val wsId = activeWorkspace?.workspaceId ?: "ws_personal"
    val wsName = activeWorkspace?.name ?: "Personal Workspace"

    LaunchedEffect(wsId) {
        transactionsViewModel.observeWorkspace(wsId)
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(transactionsViewModel) {
        transactionsViewModel.feedback.collect { event ->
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

    val nowCal = remember { Calendar.getInstance() }
    var periodMode by remember { mutableStateOf(CashflowPeriodMode.MONTH) }
    var selectedYear by remember { mutableIntStateOf(nowCal.get(Calendar.YEAR)) }
    var selectedMonth by remember { mutableIntStateOf(nowCal.get(Calendar.MONTH) + 1) }
    var selectedFilter by remember { mutableStateOf(LedgerFilter.ALL) }
    var summaryExpanded by remember { mutableStateOf(true) }

    var showDialog by remember { mutableStateOf(false) }
    var editingTxn by remember { mutableStateOf<TransactionEntity?>(null) }
    var titleInput by remember { mutableStateOf("") }
    var typeInput by remember { mutableStateOf("EXPENSE") }
    var categoryInput by remember { mutableStateOf("GENERAL") }
    var amountInput by remember { mutableStateOf("") }
    var formError by remember { mutableStateOf<String?>(null) }

    var deletingTxn by remember { mutableStateOf<TransactionEntity?>(null) }

    val comparison = remember(allTransactions, periodMode, selectedYear, selectedMonth) {
        CashflowPeriodAnalyzer.analyze(
            transactions = allTransactions,
            mode = periodMode,
            year = selectedYear,
            monthOneBased = selectedMonth
        )
    }

    val sectionCounts = remember(comparison.filteredTransactions) {
        mapOf(
            LedgerFilter.ALL to comparison.filteredTransactions.size,
            LedgerFilter.INCOME to comparison.filteredTransactions.count { it.type.equals("INCOME", ignoreCase = true) },
            LedgerFilter.EXPENSE to comparison.filteredTransactions.count { it.type.equals("EXPENSE", ignoreCase = true) },
            LedgerFilter.EMI_PAYMENT to comparison.filteredTransactions.count { it.type.equals("EMI_PAYMENT", ignoreCase = true) },
            LedgerFilter.INVESTMENT to comparison.filteredTransactions.count { it.type.equals("INVESTMENT", ignoreCase = true) },
            LedgerFilter.GOAL_SAVINGS to comparison.filteredTransactions.count { it.type.equals("GOAL_SAVINGS", ignoreCase = true) }
        )
    }

    val filtered = remember(comparison.filteredTransactions, selectedFilter) {
        TransactionLedgerAnalyzer.filterTransactions(comparison.filteredTransactions, selectedFilter, "")
    }
    val selectedSectionTotal = remember(filtered) { filtered.sumOf { it.amount } }
    val dateFormatter = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.US) }

    val quickCategories = listOf("SALARY", "BUSINESS", "GROCERIES", "BILLS", "HOME_LOAN", "MUTUAL_FUND", "GOAL", "TRAVEL", "GENERAL")

    fun shiftPeriod(delta: Int) {
        if (periodMode == CashflowPeriodMode.MONTH) {
            val cal = Calendar.getInstance().apply {
                clear()
                set(Calendar.YEAR, selectedYear)
                set(Calendar.MONTH, selectedMonth - 1)
                set(Calendar.DAY_OF_MONTH, 1)
                add(Calendar.MONTH, delta)
            }
            selectedYear = cal.get(Calendar.YEAR)
            selectedMonth = cal.get(Calendar.MONTH) + 1
        } else if (periodMode == CashflowPeriodMode.YEAR) {
            selectedYear += delta
        }
    }

    fun openAddDialog() {
        editingTxn = null
        titleInput = ""
        typeInput = when (selectedFilter) {
            LedgerFilter.INCOME -> "INCOME"
            LedgerFilter.EMI_PAYMENT -> "EMI_PAYMENT"
            LedgerFilter.INVESTMENT -> "INVESTMENT"
            LedgerFilter.GOAL_SAVINGS -> "GOAL_SAVINGS"
            else -> "EXPENSE"
        }
        categoryInput = when (typeInput) {
            "INCOME" -> "SALARY"
            "EMI_PAYMENT" -> "HOME_LOAN"
            "INVESTMENT" -> "MUTUAL_FUND"
            "GOAL_SAVINGS" -> "GOAL"
            else -> "GENERAL"
        }
        amountInput = ""
        formError = null
        showDialog = true
    }

    fun openEditDialog(txn: TransactionEntity) {
        editingTxn = txn
        titleInput = txn.title
        typeInput = txn.type.uppercase()
        categoryInput = txn.category
        amountInput = String.format(Locale.US, "%.2f", txn.amount)
        formError = null
        showDialog = true
    }

    val investmentAccent = Color(0xFF38BDF8)
    val goalAccent = Color(0xFFA78BFA)

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            if (!isRootTab) {
                TopAppBar(
                    windowInsets = WindowInsets(0, 0, 0, 0),
                    title = {
                        Text(
                            text = if (isHindi) "लेन-देन इतिहास" else "Transactions History",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    navigationIcon = {
                        onBackClick?.let { back ->
                            IconButton(onClick = back) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                            }
                        }
                    }
                )
            }
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { openAddDialog() },
                containerColor = MaterialTheme.colorScheme.primary,
                icon = { Icon(Icons.Default.Add, contentDescription = "Add Transaction", modifier = Modifier.size(18.dp)) },
                text = { Text(if (isHindi) "जोड़ें" else "Add", fontSize = 13.sp) },
                modifier = Modifier.height(44.dp)
            )
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(paddingValues),
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = if (isRootTab) 14.dp else 6.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (isRootTab) {
                item(key = "history_root_title") {
                    Text(
                        text = if (isHindi) "लेन-देन इतिहास" else "Transactions History",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                    )
                }
            }

            // 1. Compact Collapsible Cashflow Summary Card
            item(key = "cashflow_summary") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { summaryExpanded = !summaryExpanded },
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = if (isHindi) "कैशफ्लो (${comparison.periodLabel})" else "Cashflow (${comparison.periodLabel})",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.tertiary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (!summaryExpanded) {
                                    Text(
                                        text = IndianCurrencyFormatter.formatSigned(comparison.currentNet),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (comparison.currentNet >= 0.0) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                            Icon(
                                imageVector = if (summaryExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                contentDescription = if (summaryExpanded) "Collapse Summary" else "Expand Summary",
                                tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        if (summaryExpanded) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(
                                    CashflowPeriodMode.MONTH to (if (isHindi) "माह" else "Month"),
                                    CashflowPeriodMode.YEAR to (if (isHindi) "वर्ष" else "Year"),
                                    CashflowPeriodMode.ALL to (if (isHindi) "सभी" else "All")
                                ).forEach { (mode, label) ->
                                    val selected = periodMode == mode
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(28.dp)
                                            .clickable { periodMode = mode },
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (selected) MaterialTheme.colorScheme.secondary.copy(alpha = 0.22f)
                                        else MaterialTheme.colorScheme.background
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = label,
                                                fontSize = 11.sp,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.78f),
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }
                            }

                            if (periodMode != CashflowPeriodMode.ALL) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedButton(
                                        onClick = { shiftPeriod(-1) },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                        modifier = Modifier.height(26.dp)
                                    ) {
                                        Text("‹ Prev", fontSize = 11.sp)
                                    }
                                    Text(
                                        text = comparison.periodLabel,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    OutlinedButton(
                                        onClick = { shiftPeriod(1) },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                        modifier = Modifier.height(26.dp)
                                    ) {
                                        Text("Next ›", fontSize = 11.sp)
                                    }
                                }
                            }

                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Column {
                                    Text(if (isHindi) "आय" else "Income", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
                                    Text(IndianCurrencyFormatter.format(comparison.currentIncome), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary, fontSize = 12.sp)
                                }
                                Column {
                                    Text(if (isHindi) "खर्च" else "Expense", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
                                    Text(IndianCurrencyFormatter.format(comparison.currentExpense), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                                }
                                Column {
                                    Text("EMI Paid", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
                                    Text(IndianCurrencyFormatter.format(comparison.currentEmi), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.tertiary, fontSize = 12.sp)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(if (isHindi) "शुद्ध" else "Net (${comparison.currentCount})", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
                                    Text(
                                        text = IndianCurrencyFormatter.formatSigned(comparison.currentNet),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (comparison.currentNet >= 0.0) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error
                                    )
                                }
                            }

                            if (comparison.currentInvested > 0.0 || comparison.currentGoalSavings > 0.0) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(
                                        text = "Invested: ${IndianCurrencyFormatter.format(comparison.currentInvested)}",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = investmentAccent
                                    )
                                    Text(
                                        text = "Goal Savings: ${IndianCurrencyFormatter.format(comparison.currentGoalSavings)}",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = goalAccent
                                    )
                                }
                            }

                            if (periodMode != CashflowPeriodMode.ALL) {
                                val vsText = if (comparison.previousCount == 0) {
                                    "vs ${comparison.previousPeriodLabel}: No prior entries"
                                } else {
                                    val pctStr = comparison.netDeltaPercent?.let {
                                        " (${String.format(Locale.US, "%+.1f", it)}%)"
                                    } ?: ""
                                    "vs ${comparison.previousPeriodLabel}: Net ${IndianCurrencyFormatter.formatSigned(comparison.netDeltaAmount)}$pctStr"
                                }
                                Surface(
                                    color = MaterialTheme.colorScheme.background,
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = vsText,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        color = if (comparison.previousCount == 0) {
                                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                                        } else if (comparison.netDeltaAmount >= 0.0) {
                                            MaterialTheme.colorScheme.secondary
                                        } else {
                                            MaterialTheme.colorScheme.error
                                        },
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 2. Separated Section Tabs with Live Entry Counts
            item(key = "section_chips") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(LedgerFilter.entries) { filter ->
                        val count = sectionCounts[filter] ?: 0
                        val label = if (isHindi) filter.labelHi else filter.labelEn
                        FilterChip(
                            selected = selectedFilter == filter,
                            onClick = { selectedFilter = filter },
                            label = {
                                Text(
                                    text = "$label ($count)",
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        )
                    }
                }
            }

            // 3. Active Section Summary Strip (when filtering a specific section)
            if (selectedFilter != LedgerFilter.ALL) {
                item(key = "section_summary_strip") {
                    val accent = when (selectedFilter) {
                        LedgerFilter.INCOME -> MaterialTheme.colorScheme.secondary
                        LedgerFilter.EXPENSE -> MaterialTheme.colorScheme.error
                        LedgerFilter.EMI_PAYMENT -> MaterialTheme.colorScheme.tertiary
                        LedgerFilter.INVESTMENT -> investmentAccent
                        LedgerFilter.GOAL_SAVINGS -> goalAccent
                        LedgerFilter.ALL -> MaterialTheme.colorScheme.primary
                    }
                    Surface(
                        color = accent.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${if (isHindi) selectedFilter.labelHi else selectedFilter.labelEn} • ${filtered.size} entries",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = accent
                            )
                            Text(
                                text = "Total: ${IndianCurrencyFormatter.format(selectedSectionTotal)}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = accent
                            )
                        }
                    }
                }
            }

            // 4. Ledger Entries + Relocated Inline Native Ad
            if (filtered.isEmpty()) {
                item(key = "empty_state") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 44.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isHindi) "${comparison.periodLabel} में इस श्रेणी का कोई लेन-देन नहीं है।" else "No ${selectedFilter.labelEn} entries in ${comparison.periodLabel} ($wsName). Tap + Add or switch section.",
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.65f),
                            fontSize = 13.sp
                        )
                    }
                }
            } else {
                itemsIndexed(filtered, key = { _, txn -> txn.transactionId }) { index, txn ->
                    val typeUpper = txn.type.uppercase(Locale.US)
                    val emiNote = TransactionLedgerAnalyzer.extractEmiSplitNote(txn.title)
                    val sectionAccent = when (typeUpper) {
                        "INCOME" -> MaterialTheme.colorScheme.secondary
                        "EMI_PAYMENT" -> MaterialTheme.colorScheme.tertiary
                        "INVESTMENT" -> investmentAccent
                        "GOAL_SAVINGS" -> goalAccent
                        else -> MaterialTheme.colorScheme.error
                    }
                    val amountPrefix = when (typeUpper) {
                        "INCOME" -> "+"
                        "INVESTMENT", "GOAL_SAVINGS" -> ""
                        else -> "-"
                    }
                    val badgeLabel = TransactionLedgerAnalyzer.sectionDisplayName(typeUpper, isHindi)

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                                ) {
                                    Surface(
                                        color = sectionAccent.copy(alpha = 0.16f),
                                        shape = RoundedCornerShape(5.dp)
                                    ) {
                                        Text(
                                            text = badgeLabel,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = sectionAccent,
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                    Text(
                                        text = txn.title,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = "$amountPrefix${IndianCurrencyFormatter.format(txn.amount)}",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = sectionAccent,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }

                            if (emiNote != null) {
                                Surface(
                                    color = Color(0xFF1E293B),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = emiNote,
                                        fontSize = 10.sp,
                                        color = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${txn.category.replace('_', ' ')} • ${dateFormatter.format(Date(txn.timestamp))}",
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                    IconButton(onClick = { openEditDialog(txn) }, modifier = Modifier.size(28.dp)) {
                                        Icon(Icons.Default.Edit, contentDescription = "Edit Transaction", tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(16.dp))
                                    }
                                    IconButton(onClick = { deletingTxn = txn }, modifier = Modifier.size(28.dp)) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete Transaction", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }

                    val freq = adConfig.newsAdFrequency.coerceAtLeast(4)
                    if ((index + 1) % freq == 0 || (filtered.size < freq && index == filtered.lastIndex)) {
                        Spacer(Modifier.height(6.dp))
                        InvestMateNewsNativeAdCard(
                            isAdFreeVerified = false,
                            adConfig = adConfig,
                            consentState = adConsent
                        )
                    }
                }
            }
        }
    }

    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text(if (editingTxn == null) "Add Transaction" else "Edit Transaction") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = titleInput,
                        onValueChange = { titleInput = it; formError = null },
                        label = { Text("Description / Title") },
                        singleLine = true
                    )
                    Text("Section / Type:", style = MaterialTheme.typography.labelSmall)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(TransactionLedgerAnalyzer.validTypes) { t ->
                            FilterChip(
                                selected = typeInput == t,
                                onClick = { typeInput = t },
                                label = { Text(TransactionLedgerAnalyzer.sectionDisplayName(t, isHindi), fontSize = 10.sp) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = categoryInput,
                        onValueChange = { categoryInput = it; formError = null },
                        label = { Text("Category") },
                        singleLine = true
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(quickCategories) { cat ->
                            FilterChip(
                                selected = categoryInput.equals(cat, ignoreCase = true),
                                onClick = { categoryInput = cat },
                                label = { Text(cat, fontSize = 10.sp) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = amountInput,
                        onValueChange = { amountInput = it; formError = null },
                        label = { Text("Amount (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                    formError?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 11.sp) }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = amountInput.toDoubleOrNull()
                        val err = TransactionLedgerAnalyzer.validateTransaction(titleInput, amt, typeInput, categoryInput)
                        if (err != null) {
                            formError = err
                        } else {
                            transactionsViewModel.saveTransaction(
                                existing = editingTxn,
                                workspaceId = wsId,
                                title = titleInput,
                                type = typeInput,
                                category = categoryInput,
                                amount = amt!!
                            )
                            showDialog = false
                        }
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showDialog = false }) { Text("Cancel") }
            }
        )
    }

    deletingTxn?.let { txn ->
        AlertDialog(
            onDismissRequest = { deletingTxn = null },
            title = { Text("Delete Transaction?") },
            text = { Text("Remove '${txn.title}' (${IndianCurrencyFormatter.format(txn.amount)}) from your history? You can tap Undo immediately.") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        transactionsViewModel.deleteTransaction(txn)
                        deletingTxn = null
                    }
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { deletingTxn = null }) { Text("Cancel") }
            }
        )
    }
}