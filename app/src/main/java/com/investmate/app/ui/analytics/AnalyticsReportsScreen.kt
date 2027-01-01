@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.investmate.app.ui.analytics

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.investmate.app.BuildConfig
import com.investmate.app.core.ads.InterstitialAdManager
import com.investmate.app.data.local.entity.NetWorthSnapshotEntity
import com.investmate.app.data.reports.ReportExportManager
import com.investmate.app.domain.ads.InterstitialAdPolicy
import com.investmate.app.domain.analytics.CategoryAllocation
import com.investmate.app.domain.analytics.PortfolioAnalyticsEngine
import com.investmate.app.ui.crud.CrudViewModel
import com.investmate.app.ui.dashboard.DashboardViewModel
import com.investmate.app.ui.subscription.MonetizationViewModel
import java.util.Locale

@Composable
fun AnalyticsReportsScreen(
    dashboardViewModel: DashboardViewModel,
    analyticsViewModel: AnalyticsViewModel,
    monetizationViewModel: MonetizationViewModel,
    crudViewModel: CrudViewModel,
    interstitialAdManager: InterstitialAdManager,
    onBeforeExternalFlow: () -> Unit = {},
    onBackClick: () -> Unit,
    onOpenSubscriptions: () -> Unit
) {
    val context = LocalContext.current
    val activeWorkspace by dashboardViewModel.activeWorkspace.collectAsState()
    val goals by dashboardViewModel.goals.collectAsState()
    val investments by dashboardViewModel.investments.collectAsState()
    val liabilities by dashboardViewModel.liabilities.collectAsState()
    val isHindi by dashboardViewModel.isHindi.collectAsState()

    val snapshots by analyticsViewModel.snapshots.collectAsState()
    val exportStatus by analyticsViewModel.exportStatus.collectAsState()
    val adConfig by monetizationViewModel.adConfig.collectAsState()
    val adConsent by monetizationViewModel.adConsent.collectAsState()

    val interstitialUnitId = remember(adConfig.testMode) {
        InterstitialAdPolicy.resolveInterstitialUnitId(
            isDebugBuild = BuildConfig.DEBUG,
            testMode = adConfig.testMode
        )
    }

    LaunchedEffect(adConfig.adsEnabled, interstitialUnitId, adConsent.personalizedAdsAllowed) {
        if (adConfig.adsEnabled) {
            interstitialAdManager.preload(
                context = context,
                adUnitId = interstitialUnitId,
                personalizedAdsAllowed = adConsent.personalizedAdsAllowed
            )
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

    var showManageSnapshotsDialog by remember { mutableStateOf(false) }

    val wsId = activeWorkspace?.workspaceId ?: "ws_personal_rohan_123"
    val wsName = activeWorkspace?.name ?: "Personal Workspace"

    val summary = remember(investments, liabilities) {
        PortfolioAnalyticsEngine.computeSummary(investments, liabilities)
    }
    val allocations = remember(investments) {
        PortfolioAnalyticsEngine.computeAllocation(investments)
    }
    val trend = remember(snapshots) {
        PortfolioAnalyticsEngine.computeNetWorthTrend(snapshots)
    }

    LaunchedEffect(wsId) {
        analyticsViewModel.loadWorkspaceSnapshots(wsId, summary.totalCurrentAssets, summary.totalLiabilities)
    }

    val hasSeededSnapshots = snapshots.any { it.snapshotId.startsWith("snap_seed_") }

    val chartPalette = listOf(
        Color(0xFF10B981),
        Color(0xFF38BDF8),
        Color(0xFFF59E0B),
        Color(0xFFA855F7),
        Color(0xFFF43F5E),
        Color(0xFF14B8A6)
    )

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(if (isHindi) "पोर्टफोलियो एनालिटिक्स और रिपोर्ट" else "Portfolio Analytics & Reports") },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            analyticsViewModel.captureCurrentSnapshot(
                                workspaceId = wsId,
                                totalAssets = summary.totalCurrentAssets,
                                totalLiabilities = summary.totalLiabilities
                            )
                        }
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Capture Net Worth Snapshot", tint = MaterialTheme.colorScheme.tertiary)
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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (exportStatus.isNotBlank()) {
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
                        Text(exportStatus, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isHindi) "नेट वर्थ इतिहास ($wsName)" else "Net Worth History ($wsName)",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                            Text(
                                text = "₹${String.format(Locale.US, "%,.0f", summary.netWorth)} (${String.format(Locale.US, "%+.1f", trend.percentChange)}% trend)",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                        Row {
                            TextButton(
                                onClick = { showManageSnapshotsDialog = true },
                                contentPadding = PaddingValues(horizontal = 8.dp)
                            ) {
                                Text("Manage (${snapshots.size})", fontSize = 11.sp)
                            }
                            TextButton(
                                onClick = {
                                    analyticsViewModel.captureCurrentSnapshot(wsId, summary.totalCurrentAssets, summary.totalLiabilities)
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp)
                            ) {
                                Text("+ Capture", fontSize = 11.sp)
                            }
                        }
                    }

                    NetWorthTrendChart(snapshots = snapshots)

                    if (snapshots.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            snapshots.takeLast(6).forEach { snap ->
                                Text(snap.periodLabel, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                            }
                        }
                    }
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = if (isHindi) "संपत्ति आवंटन (Asset Allocation)" else "Asset Allocation Breakdown",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.tertiary
                    )

                    if (allocations.isEmpty()) {
                        Text(
                            text = "Add investments in the Investments tab to view your allocation chart.",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                        )
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            AllocationDonutChart(
                                allocations = allocations,
                                colors = chartPalette,
                                modifier = Modifier.size(136.dp)
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                allocations.forEachIndexed { idx, alloc ->
                                    val dotColor = chartPalette[idx % chartPalette.size]
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(dotColor))
                                            Text(alloc.category, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                        }
                                        Text(
                                            text = "${String.format(Locale.US, "%.1f", alloc.allocationPercent)}%",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.secondary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }

                        HorizontalDivider()

                        allocations.forEach { alloc ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(alloc.category, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f))
                                Text(
                                    text = "₹${String.format(Locale.US, "%,.0f", alloc.currentValue)} (${String.format(Locale.US, "%+.1f", alloc.gainPercent)}%)",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (alloc.absoluteGain >= 0) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }

            // Free Forever: Portfolio Health & Risk Diagnostics
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (isHindi) "पोर्टफोलियो जोखिम और स्वास्थ्य" else "Advanced Portfolio Health & Risk",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.tertiary
                    )

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Weighted Expected Return:", fontSize = 13.sp)
                        Text("${String.format(Locale.US, "%.2f", summary.weightedExpectedReturnPercent)}% p.a.", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Debt-to-Asset Ratio:", fontSize = 13.sp)
                        Text("${String.format(Locale.US, "%.1f", summary.debtToAssetRatioPercent)}%", fontWeight = FontWeight.Bold)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Diversification Score:", fontSize = 13.sp)
                        Text("${summary.diversificationScore} / 100", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }
                    summary.concentrationWarning?.let { warning ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(18.dp))
                            Text(warning, fontSize = 12.sp, color = MaterialTheme.colorScheme.tertiary)
                        }
                    }
                }
            }

            // Free Forever: PDF & CSV Statement Exports (frequency-capped interstitial after PDF generation)
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (isHindi) "पीडीएफ और सीएसवी रिपोर्ट एक्सपोर्ट" else "Financial Statement Exports (PDF / CSV)",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.tertiary
                    )

                    Text(
                        text = "Generate offline-ready workspace statements containing Net Worth, Asset Allocation, Holdings, Loans, and Goal Progress.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                val pdfFile = ReportExportManager.generatePdfFile(
                                    context = context,
                                    workspaceName = wsName,
                                    summary = summary,
                                    allocations = allocations,
                                    investments = investments,
                                    liabilities = liabilities,
                                    goals = goals
                                )
                                analyticsViewModel.setExportStatus("PDF ready: ${pdfFile.name}")
                                interstitialAdManager.showIfEligible(
                                    context = context,
                                    adsEnabled = adConfig.adsEnabled,
                                    adUnitId = interstitialUnitId,
                                    personalizedAdsAllowed = adConsent.personalizedAdsAllowed,
                                    onBeforeShow = onBeforeExternalFlow,
                                    onComplete = {
                                        onBeforeExternalFlow()
                                        ReportExportManager.shareFile(context, pdfFile, "application/pdf", "Share PDF Statement")
                                    }
                                )
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Export PDF", fontSize = 12.sp)
                        }

                        OutlinedButton(
                            onClick = {
                                val csvFile = ReportExportManager.generateCsvFile(
                                    context = context,
                                    workspaceName = wsName,
                                    summary = summary,
                                    investments = investments,
                                    liabilities = liabilities,
                                    goals = goals
                                )
                                analyticsViewModel.setExportStatus("CSV ready: ${csvFile.name}")
                                onBeforeExternalFlow()
                                ReportExportManager.shareFile(context, csvFile, "text/csv", "Share CSV Report")
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Export CSV", fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }

    if (showManageSnapshotsDialog) {
        AlertDialog(
            onDismissRequest = { showManageSnapshotsDialog = false },
            title = { Text("Manage Net Worth Snapshots") },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (snapshots.isEmpty()) {
                        Text("No snapshots saved yet.", fontSize = 12.sp)
                    } else {
                        snapshots.reversed().forEach { snap ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    val tag = if (snap.snapshotId.startsWith("snap_seed_")) " (Sample)" else ""
                                    Text("${snap.periodLabel}$tag", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    Text(
                                        text = "Net Worth: ₹${String.format(Locale.US, "%,.0f", snap.netWorth)}",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                                IconButton(onClick = { crudViewModel.deleteSnapshot(snap) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete Snapshot", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                            HorizontalDivider()
                        }
                    }
                }
            },
            confirmButton = {
                if (hasSeededSnapshots) {
                    TextButton(
                        onClick = { crudViewModel.clearSeededSnapshots(wsId) }
                    ) { Text("Clear Sample History", color = MaterialTheme.colorScheme.error) }
                }
            },
            dismissButton = {
                TextButton(onClick = { showManageSnapshotsDialog = false }) { Text("Done") }
            }
        )
    }
}

@Composable
private fun AllocationDonutChart(
    allocations: List<CategoryAllocation>,
    colors: List<Color>,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val strokePx = 22.dp.toPx()
        val diameter = size.minDimension - strokePx
        val topLeft = Offset(strokePx / 2f, strokePx / 2f)
        val arcSize = Size(diameter, diameter)

        var startAngle = -90f
        allocations.forEachIndexed { idx, alloc ->
            val sweep = ((alloc.allocationPercent / 100.0) * 360.0).toFloat()
            drawArc(
                color = colors[idx % colors.size],
                startAngle = startAngle,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Butt)
            )
            startAngle += sweep
        }
    }
}

@Composable
private fun NetWorthTrendChart(
    snapshots: List<NetWorthSnapshotEntity>,
    modifier: Modifier = Modifier
        .fillMaxWidth()
        .height(140.dp)
) {
    val lineColor = MaterialTheme.colorScheme.secondary
    val gridColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
    val recent = snapshots.takeLast(6)

    Canvas(modifier = modifier) {
        for (i in 0..3) {
            val y = (size.height / 3f) * i
            drawLine(color = gridColor, start = Offset(0f, y), end = Offset(size.width, y), strokeWidth = 1f)
        }

        if (recent.size < 2) return@Canvas

        val minVal = recent.minOf { it.netWorth }
        val maxVal = recent.maxOf { it.netWorth }
        val range = (maxVal - minVal).takeIf { it > 0.0 } ?: 1.0
        val padY = 16f
        val usableHeight = (size.height - (padY * 2f)).coerceAtLeast(1f)
        val stepX = size.width / (recent.size - 1).coerceAtLeast(1)

        val path = Path()
        recent.forEachIndexed { idx, snap ->
            val x = idx * stepX
            val normalized = ((snap.netWorth - minVal) / range).toFloat()
            val y = size.height - padY - (normalized * usableHeight)
            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
            drawCircle(color = lineColor, radius = 5.dp.toPx(), center = Offset(x, y))
        }

        drawPath(
            path = path,
            color = lineColor,
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}