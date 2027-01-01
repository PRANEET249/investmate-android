package com.investmate.app.ui.investments

import android.Manifest
import android.content.Context
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.investmate.app.core.reminders.MonthlyReminderWorker
import com.investmate.app.core.reminders.ReminderNotificationHelper
import com.investmate.app.core.reminders.ReminderPreferences
import com.investmate.app.core.reminders.ReminderScheduler
import com.investmate.app.data.local.entity.InvestmentEntity
import com.investmate.app.data.local.entity.LiabilityEntity
import com.investmate.app.domain.crud.CrudValidator
import com.investmate.app.domain.format.IndianCurrencyFormatter
import com.investmate.app.domain.reminders.DueCountdown
import com.investmate.app.domain.reminders.ReminderScheduleCalculator
import com.investmate.app.ui.crud.CrudViewModel
import com.investmate.app.ui.dashboard.DashboardViewModel
import java.util.Calendar
import java.util.Locale

@Composable
fun InvestmentsScreen(
    viewModel: DashboardViewModel,
    crudViewModel: CrudViewModel
) {
    val context = LocalContext.current
    val activeWorkspace by viewModel.activeWorkspace.collectAsState()
    val investments by viewModel.investments.collectAsState()
    val liabilities by viewModel.liabilities.collectAsState()
    val isHindi by viewModel.isHindi.collectAsState()

    val wsId = activeWorkspace?.workspaceId ?: "ws_personal"
    val investmentCategories = listOf(
        "MUTUAL_FUND",
        "STOCK_ETF",
        "PPF_EPF",
        "FD_RD_BONDS",
        "NPS_GPF",
        "LIC",
        "REAL_ESTATE",
        "GOLD_SILVER",
        "POST_OFFICE",
        "BANK_SAVINGS"
    )
    val loanCategories = listOf("HOME_LOAN", "VEHICLE_LOAN", "EDUCATION_LOAN", "PERSONAL_LOAN", "CREDIT_CARD")
    val quickDueDays = listOf(0, 1, 5, 7, 10, 15, 20, 25)
    val sipFrequencies = listOf(
        "MONTHLY" to "Monthly",
        "QUARTERLY" to "Quarterly",
        "HALF_YEARLY" to "Half-Yearly",
        "ANNUALLY" to "Annually"
    )
    val monthNames = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
    val currentMonthOneBased = remember { Calendar.getInstance().get(Calendar.MONTH) + 1 }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            WorkManager.getInstance(context).enqueue(OneTimeWorkRequestBuilder<MonthlyReminderWorker>().build())
        }
    }

    fun activateReminderSchedule(isEmi: Boolean) {
        val prefs = context.getSharedPreferences("investmate_settings", Context.MODE_PRIVATE)
        val reminderPrefs = ReminderPreferences(prefs)
        if (isEmi) reminderPrefs.setEmiEnabled(true) else reminderPrefs.setSipEnabled(true)
        ReminderScheduler(reminderPrefs).syncSchedule(context)
        if (ReminderNotificationHelper.hasNotificationPermission(context)) {
            WorkManager.getInstance(context).enqueue(OneTimeWorkRequestBuilder<MonthlyReminderWorker>().build())
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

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

    var selectedTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var reportMutualFund by remember { mutableStateOf<InvestmentEntity?>(null) }

    // Investment Dialog State
    var showInvestmentDialog by remember { mutableStateOf(false) }
    var editingInvestment by remember { mutableStateOf<InvestmentEntity?>(null) }
    var invName by remember { mutableStateOf("") }
    var invCategory by remember { mutableStateOf("MUTUAL_FUND") }
    var invInvested by remember { mutableStateOf("") }
    var invCurrent by remember { mutableStateOf("") }
    var invRate by remember { mutableStateOf("12.0") }
    var invSipDayInput by remember { mutableStateOf("") }
    var invSipAmountInput by remember { mutableStateOf("") }
    var invSipFrequency by remember { mutableStateOf("MONTHLY") }
    var invSipStartMonth by remember { mutableIntStateOf(currentMonthOneBased) }
    var invError by remember { mutableStateOf<String?>(null) }
    var deletingInvestment by remember { mutableStateOf<InvestmentEntity?>(null) }

    // Loan Dialog State
    var showLoanDialog by remember { mutableStateOf(false) }
    var editingLoan by remember { mutableStateOf<LiabilityEntity?>(null) }
    var loanName by remember { mutableStateOf("") }
    var loanCategory by remember { mutableStateOf("HOME_LOAN") }
    var loanTotal by remember { mutableStateOf("") }
    var loanOutstanding by remember { mutableStateOf("") }
    var loanEmi by remember { mutableStateOf("") }
    var loanRate by remember { mutableStateOf("8.5") }
    var loanDueDayInput by remember { mutableStateOf("") }
    var loanError by remember { mutableStateOf<String?>(null) }
    var deletingLoan by remember { mutableStateOf<LiabilityEntity?>(null) }

    // Pay EMI Dialog State
    var payingLoan by remember { mutableStateOf<LiabilityEntity?>(null) }
    var emiPayInput by remember { mutableStateOf("") }
    var isPrincipalPrepayment by remember { mutableStateOf(false) }
    var emiPayError by remember { mutableStateOf<String?>(null) }

    val filteredInvestments = investments.filter {
        searchQuery.isBlank() || it.name.contains(searchQuery, ignoreCase = true) || it.category.contains(searchQuery, ignoreCase = true)
    }
    val filteredLoans = liabilities.filter {
        searchQuery.isBlank() || it.name.contains(searchQuery, ignoreCase = true) || it.category.contains(searchQuery, ignoreCase = true)
    }

    fun openAddInvestment() {
        editingInvestment = null
        invName = ""
        invCategory = "MUTUAL_FUND"
        invInvested = ""
        invCurrent = ""
        invRate = "12.0"
        invSipDayInput = ""
        invSipAmountInput = ""
        invSipFrequency = "MONTHLY"
        invSipStartMonth = currentMonthOneBased
        invError = null
        showInvestmentDialog = true
    }

    fun openEditInvestment(inv: InvestmentEntity) {
        editingInvestment = inv
        invName = inv.name
        invCategory = if (inv.category == "FD_RD") "FD_RD_BONDS" else inv.category
        invInvested = String.format(Locale.US, "%.0f", inv.investedAmount)
        invCurrent = String.format(Locale.US, "%.0f", inv.currentValue)
        invRate = String.format(Locale.US, "%.1f", inv.interestRate)
        invSipDayInput = if (inv.sipDueDay in 1..28) inv.sipDueDay.toString() else ""
        invSipAmountInput = if (inv.monthlySipAmount > 0.0) String.format(Locale.US, "%.0f", inv.monthlySipAmount) else ""
        invSipFrequency = inv.sipFrequency.ifBlank { "MONTHLY" }
        invSipStartMonth = inv.sipStartMonth.coerceIn(1, 12)
        invError = null
        showInvestmentDialog = true
    }

    fun openAddLoan() {
        editingLoan = null
        loanName = ""
        loanCategory = "HOME_LOAN"
        loanTotal = ""
        loanOutstanding = ""
        loanEmi = ""
        loanRate = "8.5"
        loanDueDayInput = "5"
        loanError = null
        showLoanDialog = true
    }

    fun openEditLoan(loan: LiabilityEntity) {
        editingLoan = loan
        loanName = loan.name
        loanCategory = loan.category
        loanTotal = String.format(Locale.US, "%.0f", loan.totalLoanAmount)
        loanOutstanding = String.format(Locale.US, "%.0f", loan.outstandingAmount)
        loanEmi = String.format(Locale.US, "%.0f", loan.monthlyEmi)
        loanRate = String.format(Locale.US, "%.1f", loan.interestRate)
        loanDueDayInput = if (loan.emiDueDay in 1..28) loan.emiDueDay.toString() else ""
        loanError = null
        showLoanDialog = true
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { if (selectedTab == 0) openAddInvestment() else openAddLoan() },
                containerColor = MaterialTheme.colorScheme.primary,
                icon = { Icon(Icons.Default.Add, contentDescription = "Add Entry") },
                text = {
                    Text(
                        if (selectedTab == 0) {
                            if (isHindi) "निवेश जोड़ें" else "Add Investment"
                        } else {
                            if (isHindi) "ऋण जोड़ें" else "Add Loan"
                        }
                    )
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(paddingValues)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (isHindi) "निवेश और ऋण पोर्टफोलियो" else "Portfolio & Liabilities",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.tertiary
            )

            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.secondary
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Investments (${investments.size})", fontSize = 12.sp) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Loans & EMI (${liabilities.size})", fontSize = 12.sp) }
                )
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                label = { Text(if (selectedTab == 0) "Search holdings..." else "Search loans...") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            if (selectedTab == 0) {
                if (filteredInvestments.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = "No investments found. Tap + Add Investment to track holdings.",
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.65f)
                        )
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 84.dp)
                    ) {
                        items(filteredInvestments, key = { it.investmentId }) { inv ->
                            val gain = inv.currentValue - inv.investedAmount
                            val gainPct = if (inv.investedAmount > 0.0) (gain / inv.investedAmount) * 100.0 else 0.0
                            val isMutualFund = inv.category.equals("MUTUAL_FUND", ignoreCase = true)
                            val sipCountdown = remember(inv.sipDueDay, inv.sipFrequency, inv.sipStartMonth) {
                                if (inv.sipDueDay in 1..28) {
                                    ReminderScheduleCalculator.calculateNextDueCountdownToday(
                                        configuredDueDay = inv.sipDueDay,
                                        frequency = inv.sipFrequency,
                                        startMonthOneBased = inv.sipStartMonth
                                    )
                                } else null
                            }

                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(
                                        if (isMutualFund) Modifier.clickable { reportMutualFund = inv }
                                        else Modifier
                                    ),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f).padding(end = 6.dp)) {
                                            Text(
                                                text = inv.name,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${inv.category.replace('_', ' ')} • ${String.format(Locale.US, "%.1f", inv.interestRate)}% p.a.",
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.tertiary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Row {
                                            IconButton(onClick = { openEditInvestment(inv) }) {
                                                Icon(Icons.Default.Edit, contentDescription = "Edit Investment", tint = MaterialTheme.colorScheme.secondary)
                                            }
                                            IconButton(onClick = { deletingInvestment = inv }) {
                                                Icon(Icons.Default.Delete, contentDescription = "Remove Investment", tint = MaterialTheme.colorScheme.error)
                                            }
                                        }
                                    }

                                    sipCountdown?.let { cd ->
                                        val freqLabel = ReminderScheduleCalculator.frequencyDisplayLabel(inv.sipFrequency)
                                        val amtStr = if (inv.monthlySipAmount > 0.0) {
                                            " • ${IndianCurrencyFormatter.format(inv.monthlySipAmount)}"
                                        } else ""
                                        DueCountdownBadge(
                                            prefix = "$freqLabel SIP$amtStr",
                                            countdown = cd
                                        )
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Invested: ${IndianCurrencyFormatter.format(inv.investedAmount)}",
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f).padding(end = 6.dp)
                                        )
                                        Text(
                                            text = "Current: ${IndianCurrencyFormatter.format(inv.currentValue)}",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.secondary,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "P&L: ${IndianCurrencyFormatter.formatSigned(gain)} (${String.format(Locale.US, "%+.1f", gainPct)}%)",
                                            fontSize = 11.sp,
                                            color = if (gain >= 0.0) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f).padding(end = 8.dp)
                                        )
                                        if (isMutualFund) {
                                            Surface(
                                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                                shape = RoundedCornerShape(6.dp)
                                            ) {
                                                Text(
                                                    text = "Report ›",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                if (filteredLoans.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = "No loans recorded. Tap + Add Loan to track liabilities and EMIs.",
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.65f)
                        )
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 84.dp)
                    ) {
                        items(filteredLoans, key = { it.liabilityId }) { loan ->
                            val repaidRatio = if (loan.totalLoanAmount > 0.0) {
                                ((loan.totalLoanAmount - loan.outstandingAmount) / loan.totalLoanAmount).toFloat().coerceIn(0f, 1f)
                            } else 0f
                            val nextEmiPreview = CrudValidator.calculateEmiSplit(
                                currentOutstanding = loan.outstandingAmount,
                                annualInterestRate = loan.interestRate,
                                paymentAmount = loan.monthlyEmi
                            )
                            val emiCountdown = remember(loan.emiDueDay, loan.outstandingAmount) {
                                if (loan.emiDueDay in 1..28 && loan.outstandingAmount > 0.0) {
                                    ReminderScheduleCalculator.calculateNextDueCountdownToday(loan.emiDueDay)
                                } else null
                            }

                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f).padding(end = 6.dp)) {
                                            Text(
                                                text = loan.name,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${loan.category.replace('_', ' ')} • ${String.format(Locale.US, "%.1f", loan.interestRate)}% • EMI ${IndianCurrencyFormatter.format(loan.monthlyEmi)}/mo",
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.tertiary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Row {
                                            IconButton(onClick = { openEditLoan(loan) }) {
                                                Icon(Icons.Default.Edit, contentDescription = "Edit Loan", tint = MaterialTheme.colorScheme.secondary)
                                            }
                                            IconButton(onClick = { deletingLoan = loan }) {
                                                Icon(Icons.Default.Delete, contentDescription = "Remove Loan", tint = MaterialTheme.colorScheme.error)
                                            }
                                        }
                                    }

                                    emiCountdown?.let { cd ->
                                        DueCountdownBadge(prefix = "EMI", countdown = cd)
                                    }

                                    LinearProgressIndicator(
                                        progress = { repaidRatio },
                                        color = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.fillMaxWidth().height(6.dp)
                                    )

                                    if (loan.outstandingAmount > 0.0 && loan.monthlyEmi > 0.0) {
                                        Text(
                                            text = "Next EMI split: Principal ${IndianCurrencyFormatter.format(nextEmiPreview.principalPaid)} • Interest ${IndianCurrencyFormatter.format(nextEmiPreview.interestPaid)}",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.secondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f).padding(end = 10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = "Outstanding: ${IndianCurrencyFormatter.format(loan.outstandingAmount)}",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.error,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "Original Loan: ${IndianCurrencyFormatter.format(loan.totalLoanAmount)}",
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        OutlinedButton(
                                            enabled = loan.outstandingAmount > 0.0,
                                            onClick = {
                                                payingLoan = loan
                                                isPrincipalPrepayment = false
                                                val totalClosureDue = loan.outstandingAmount + nextEmiPreview.monthlyInterestDue
                                                val suggestedPayment = if (loan.monthlyEmi > 0.0) {
                                                    minOf(loan.monthlyEmi, totalClosureDue)
                                                } else {
                                                    totalClosureDue
                                                }
                                                emiPayInput = String.format(Locale.US, "%.2f", suggestedPayment)
                                                emiPayError = null
                                            },
                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                                        ) {
                                            Text(
                                                text = if (loan.outstandingAmount <= 0.0) "Paid Off" else "Pay EMI",
                                                fontSize = 11.sp,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    reportMutualFund?.let { mf ->
        MutualFundReportDialog(
            investment = mf,
            onLinkSchemeCode = { code -> crudViewModel.linkMutualFundScheme(mf, code) },
            onDismiss = { reportMutualFund = null }
        )
    }

    if (showInvestmentDialog) {
        val selectedSipDay = invSipDayInput.trim().toIntOrNull() ?: 0
        AlertDialog(
            onDismissRequest = { showInvestmentDialog = false },
            title = { Text(if (editingInvestment == null) "Add Investment" else "Edit Investment") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = invName,
                        onValueChange = { invName = it; invError = null },
                        label = { Text("Investment Name") },
                        singleLine = true
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(investmentCategories) { cat ->
                            FilterChip(
                                selected = invCategory == cat,
                                onClick = { invCategory = cat },
                                label = { Text(cat, fontSize = 10.sp) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = invInvested,
                        onValueChange = { invInvested = it; invError = null },
                        label = { Text("Invested Amount (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = invCurrent,
                        onValueChange = { invCurrent = it; invError = null },
                        label = { Text("Current Value (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = invRate,
                        onValueChange = { invRate = it; invError = null },
                        label = { Text("Expected Return (% p.a.)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )

                    HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))
                    Text(
                        text = "SIP Schedule & Due-Date Countdown (Optional)",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(quickDueDays) { day ->
                            FilterChip(
                                selected = selectedSipDay == day,
                                onClick = {
                                    invSipDayInput = if (day == 0) "" else day.toString()
                                    if (day == 0) invSipAmountInput = ""
                                    invError = null
                                },
                                label = { Text(if (day == 0) "None" else "Day $day", fontSize = 10.sp) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = invSipDayInput,
                        onValueChange = { raw ->
                            if (raw.length <= 2 && raw.all { it.isDigit() }) {
                                invSipDayInput = raw
                                invError = null
                            }
                        },
                        label = { Text("Custom SIP Day (1-28, blank = none)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                    if (invSipDayInput.isNotBlank()) {
                        Text("SIP Frequency:", fontSize = 11.sp, color = MaterialTheme.colorScheme.tertiary)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(sipFrequencies) { (code, label) ->
                                FilterChip(
                                    selected = invSipFrequency == code,
                                    onClick = { invSipFrequency = code },
                                    label = { Text(label, fontSize = 10.sp) }
                                )
                            }
                        }

                        if (invSipFrequency != "MONTHLY") {
                            Text("Due Cycle Month (Start / Next Month):", fontSize = 11.sp, color = MaterialTheme.colorScheme.tertiary)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                itemsIndexed(monthNames) { idx, mName ->
                                    val mNum = idx + 1
                                    FilterChip(
                                        selected = invSipStartMonth == mNum,
                                        onClick = { invSipStartMonth = mNum },
                                        label = { Text(mName, fontSize = 10.sp) }
                                    )
                                }
                            }
                        }

                        val freqLabel = ReminderScheduleCalculator.frequencyDisplayLabel(invSipFrequency)
                        OutlinedTextField(
                            value = invSipAmountInput,
                            onValueChange = { invSipAmountInput = it; invError = null },
                            label = { Text("$freqLabel SIP Amount (₹, optional)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true
                        )
                    }
                    invError?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 11.sp) }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val invested = invInvested.toDoubleOrNull()
                        val current = invCurrent.toDoubleOrNull()
                        val rate = invRate.toDoubleOrNull()
                        val sipDay = if (invSipDayInput.isBlank()) 0 else invSipDayInput.trim().toIntOrNull()
                        val sipAmount = if (invSipAmountInput.isBlank() || sipDay == 0) 0.0 else invSipAmountInput.trim().toDoubleOrNull()

                        val err = CrudValidator.validateInvestment(invName, invested, current, rate)
                            ?: if (sipDay == null || sipDay !in 0..28) "Enter a valid SIP day between 1 and 28 (or leave blank)." else null
                            ?: if (sipAmount == null || sipAmount < 0.0) "Enter a valid SIP amount (0 or higher)." else null

                        if (err != null) {
                            invError = err
                        } else {
                            crudViewModel.saveInvestment(
                                existing = editingInvestment,
                                workspaceId = wsId,
                                name = invName,
                                category = invCategory,
                                investedAmount = invested!!,
                                currentValue = current!!,
                                interestRate = rate!!,
                                sipDueDay = sipDay!!,
                                monthlySipAmount = sipAmount!!,
                                sipFrequency = invSipFrequency,
                                sipStartMonth = invSipStartMonth
                            )
                            if (sipDay in 1..28) {
                                activateReminderSchedule(isEmi = false)
                            }
                            showInvestmentDialog = false
                        }
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showInvestmentDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showLoanDialog) {
        val selectedLoanDay = loanDueDayInput.trim().toIntOrNull() ?: 0
        AlertDialog(
            onDismissRequest = { showLoanDialog = false },
            title = { Text(if (editingLoan == null) "Add Loan / Liability" else "Edit Loan / Liability") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = loanName,
                        onValueChange = { loanName = it; loanError = null },
                        label = { Text("Loan Name") },
                        singleLine = true
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(loanCategories) { cat ->
                            FilterChip(
                                selected = loanCategory == cat,
                                onClick = { loanCategory = cat },
                                label = { Text(cat, fontSize = 10.sp) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = loanTotal,
                        onValueChange = { loanTotal = it; loanError = null },
                        label = { Text("Total Loan Amount (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = loanOutstanding,
                        onValueChange = { loanOutstanding = it; loanError = null },
                        label = { Text("Outstanding Balance (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = loanEmi,
                        onValueChange = { loanEmi = it; loanError = null },
                        label = { Text("Monthly EMI (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = loanRate,
                        onValueChange = { loanRate = it; loanError = null },
                        label = { Text("Interest Rate (% p.a.)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )

                    HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))
                    Text(
                        text = "Monthly EMI Due Date (Countdown & Auto Alert)",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(quickDueDays) { day ->
                            FilterChip(
                                selected = selectedLoanDay == day,
                                onClick = {
                                    loanDueDayInput = if (day == 0) "" else day.toString()
                                    loanError = null
                                },
                                label = { Text(if (day == 0) "None" else "Day $day", fontSize = 10.sp) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = loanDueDayInput,
                        onValueChange = { raw ->
                            if (raw.length <= 2 && raw.all { it.isDigit() }) {
                                loanDueDayInput = raw
                                loanError = null
                            }
                        },
                        label = { Text("Custom EMI Due Day (1-28, blank = none)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                    loanError?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 11.sp) }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val total = loanTotal.toDoubleOrNull()
                        val outstanding = loanOutstanding.toDoubleOrNull()
                        val emi = loanEmi.toDoubleOrNull()
                        val rate = loanRate.toDoubleOrNull()
                        val dueDay = if (loanDueDayInput.isBlank()) 0 else loanDueDayInput.trim().toIntOrNull()

                        val err = CrudValidator.validateLiability(loanName, total, outstanding, emi, rate)
                            ?: if (dueDay == null || dueDay !in 0..28) "Enter a valid EMI due day between 1 and 28 (or leave blank)." else null

                        if (err != null) {
                            loanError = err
                        } else {
                            crudViewModel.saveLiability(
                                existing = editingLoan,
                                workspaceId = wsId,
                                name = loanName,
                                category = loanCategory,
                                totalLoanAmount = total!!,
                                outstandingAmount = outstanding!!,
                                monthlyEmi = emi!!,
                                interestRate = rate!!,
                                emiDueDay = dueDay!!
                            )
                            if (dueDay in 1..28) {
                                activateReminderSchedule(isEmi = true)
                            }
                            showLoanDialog = false
                        }
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showLoanDialog = false }) { Text("Cancel") }
            }
        )
    }

    payingLoan?.let { loan ->
        val enteredAmount = emiPayInput.toDoubleOrNull() ?: 0.0
        val preview = CrudValidator.calculateEmiSplit(
            currentOutstanding = loan.outstandingAmount,
            annualInterestRate = loan.interestRate,
            paymentAmount = enteredAmount,
            isPrincipalPrepayment = isPrincipalPrepayment
        )

        AlertDialog(
            onDismissRequest = { payingLoan = null },
            title = { Text("Record EMI Payment") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "${loan.name} • ${String.format(Locale.US, "%.1f", loan.interestRate)}% p.a.",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                    OutlinedTextField(
                        value = emiPayInput,
                        onValueChange = { emiPayInput = it; emiPayError = null },
                        label = { Text("Payment Amount (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Principal-only Prepayment", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = "Apply 100% toward principal (extra lump sum)",
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                            )
                        }
                        Switch(
                            checked = isPrincipalPrepayment,
                            onCheckedChange = { isPrincipalPrepayment = it }
                        )
                    }

                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.background),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Interest Portion:", fontSize = 11.sp)
                                Text(
                                    text = IndianCurrencyFormatter.format(preview.interestPaid, decimals = 2),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.tertiary
                                )
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Principal Deducted:", fontSize = 11.sp)
                                Text(
                                    text = "-${IndianCurrencyFormatter.format(preview.principalPaid, decimals = 2)}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("New Balance:", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    text = IndianCurrencyFormatter.format(preview.newOutstanding, decimals = 2),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }

                    if (preview.isInterestShortfall && enteredAmount > 0.0) {
                        Text(
                            text = "Note: Monthly interest is ${IndianCurrencyFormatter.format(preview.monthlyInterestDue, decimals = 2)}. Because this payment is lower, ₹0 is deducted from principal.",
                            color = MaterialTheme.colorScheme.error,
                            fontSize = 11.sp
                        )
                    }

                    emiPayError?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 11.sp) }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = emiPayInput.toDoubleOrNull()
                        if (amt == null || amt <= 0.0) {
                            emiPayError = "Enter a payment amount greater than 0."
                        } else {
                            crudViewModel.recordEmiPayment(
                                liability = loan,
                                paymentAmount = amt,
                                isPrincipalPrepayment = isPrincipalPrepayment
                            )
                            payingLoan = null
                        }
                    }
                ) { Text("Record Payment") }
            },
            dismissButton = {
                TextButton(onClick = { payingLoan = null }) { Text("Cancel") }
            }
        )
    }

    deletingInvestment?.let { inv ->
        AlertDialog(
            onDismissRequest = { deletingInvestment = null },
            title = { Text("Remove '${inv.name}'?") },
            text = { Text("This removes the holding from your portfolio. You can tap Undo immediately afterward.") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        crudViewModel.deleteInvestment(inv)
                        deletingInvestment = null
                    }
                ) { Text("Remove") }
            },
            dismissButton = {
                TextButton(onClick = { deletingInvestment = null }) { Text("Cancel") }
            }
        )
    }

    deletingLoan?.let { loan ->
        AlertDialog(
            onDismissRequest = { deletingLoan = null },
            title = { Text("Remove '${loan.name}'?") },
            text = { Text("This removes the loan from your liabilities. You can tap Undo immediately afterward.") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        crudViewModel.deleteLiability(loan)
                        deletingLoan = null
                    }
                ) { Text("Remove") }
            },
            dismissButton = {
                TextButton(onClick = { deletingLoan = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun DueCountdownBadge(
    prefix: String,
    countdown: DueCountdown
) {
    val (bgColor, textColor, label) = when {
        countdown.daysRemaining == 0 -> Triple(
            MaterialTheme.colorScheme.error.copy(alpha = 0.16f),
            MaterialTheme.colorScheme.error,
            "$prefix • Due Today (0d) — ${countdown.nextDueDateLabel}"
        )
        countdown.daysRemaining == 1 -> Triple(
            MaterialTheme.colorScheme.tertiary.copy(alpha = 0.18f),
            MaterialTheme.colorScheme.tertiary,
            "$prefix • Due Tomorrow (1d) — ${countdown.nextDueDateLabel}"
        )
        countdown.daysRemaining <= 3 -> Triple(
            MaterialTheme.colorScheme.tertiary.copy(alpha = 0.14f),
            MaterialTheme.colorScheme.tertiary,
            "$prefix • Due in ${countdown.daysRemaining}d (${countdown.nextDueDateLabel})"
        )
        else -> Triple(
            MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f),
            MaterialTheme.colorScheme.secondary,
            "$prefix • In ${countdown.daysRemaining} days (${countdown.nextDueDateLabel})"
        )
    }

    Surface(
        color = bgColor,
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = textColor,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}