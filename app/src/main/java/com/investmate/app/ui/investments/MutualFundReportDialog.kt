package com.investmate.app.ui.investments

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.investmate.app.data.local.entity.InvestmentEntity
import com.investmate.app.data.remote.MutualFundReportService
import com.investmate.app.domain.mf.MfNavPoint
import com.investmate.app.domain.mf.MfProgressiveReport
import com.investmate.app.domain.mf.MfSchemeSearchItem
import com.investmate.app.domain.mf.MutualFundReportAnalyzer
import com.investmate.app.domain.reminders.ReminderScheduleCalculator
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun MutualFundReportDialog(
    investment: InvestmentEntity,
    onLinkSchemeCode: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val service = remember { MutualFundReportService() }

    var activeSchemeCode by remember(investment.investmentId) { mutableStateOf(investment.amfiSchemeCode) }
    var report by remember { mutableStateOf<MfProgressiveReport?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    var showSchemePicker by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf(investment.name) }
    var searchResults by remember { mutableStateOf<List<MfSchemeSearchItem>>(emptyList()) }
    var isSearching by remember { mutableStateOf(false) }

    var chartMonths by remember { mutableIntStateOf(12) }

    suspend fun loadScheme(code: String, forceRefresh: Boolean = false) {
        isLoading = true
        errorMsg = null
        val res = service.fetchProgressiveReport(code, context.filesDir, forceRefresh)
        res.onSuccess { r ->
            report = r
            activeSchemeCode = r.schemeCode
            if (investment.amfiSchemeCode != r.schemeCode) {
                onLinkSchemeCode(r.schemeCode)
            }
        }.onFailure { err ->
            errorMsg = err.message ?: "Unable to fetch MF report."
        }
        isLoading = false
    }

    LaunchedEffect(investment.investmentId) {
        if (activeSchemeCode.isNotBlank()) {
            loadScheme(activeSchemeCode, forceRefresh = false)
        } else {
            isLoading = true
            errorMsg = null
            val matches = service.searchSchemes(investment.name).getOrNull().orEmpty()
            searchResults = matches
            val preferred = matches.firstOrNull {
                it.schemeName.contains("Direct", ignoreCase = true) && it.schemeName.contains("Growth", ignoreCase = true)
            } ?: matches.firstOrNull()

            if (preferred != null) {
                loadScheme(preferred.schemeCode, forceRefresh = false)
            } else {
                isLoading = false
                showSchemePicker = true
                errorMsg = "No automatic AMFI match found for '${investment.name}'. Search your exact scheme below."
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.9f),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header Bar
                Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = "Mutual Fund Progressive Report",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.tertiary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = investment.name,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row {
                            IconButton(
                                enabled = !isLoading && activeSchemeCode.isNotBlank(),
                                onClick = { scope.launch { loadScheme(activeSchemeCode, forceRefresh = true) } }
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = "Refresh NAV", tint = MaterialTheme.colorScheme.secondary)
                            }
                            IconButton(onClick = onDismiss) {
                                Icon(Icons.Default.Close, contentDescription = "Close")
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Scheme Switcher / Search Toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (activeSchemeCode.isNotBlank()) "AMFI Code: #$activeSchemeCode (Free AMFI/MFapi)" else "Link AMFI Scheme",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f)
                        )
                        TextButton(
                            onClick = { showSchemePicker = !showSchemePicker },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                        ) {
                            Text(if (showSchemePicker) "Hide Search" else "Change Scheme", fontSize = 11.sp)
                        }
                    }

                    if (showSchemePicker) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    label = { Text("Search AMFI Mutual Fund Name") },
                                    trailingIcon = {
                                        IconButton(
                                            onClick = {
                                                scope.launch {
                                                    isSearching = true
                                                    searchResults = service.searchSchemes(searchQuery).getOrDefault(emptyList())
                                                    isSearching = false
                                                }
                                            }
                                        ) {
                                            Icon(Icons.Default.Search, contentDescription = "Search")
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true
                                )
                                if (isSearching) {
                                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                                }
                                searchResults.take(6).forEach { item ->
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                showSchemePicker = false
                                                scope.launch { loadScheme(item.schemeCode, forceRefresh = true) }
                                            },
                                        color = MaterialTheme.colorScheme.background,
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp)) {
                                            Text(item.schemeName, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                            Text("Code: ${item.schemeCode}", fontSize = 10.sp, color = MaterialTheme.colorScheme.secondary)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (isLoading) {
                        Box(
                            modifier = Modifier.fillMaxWidth().height(180.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                CircularProgressIndicator(color = MaterialTheme.colorScheme.secondary)
                                Text("Loading historical NAV curve...", fontSize = 12.sp)
                            }
                        }
                    } else if (errorMsg != null && report == null) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = errorMsg!!,
                                color = MaterialTheme.colorScheme.error,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }

                    report?.let { r ->
                        // 1. Live NAV & 52-Week Summary Card
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(r.schemeName, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text(
                                    text = "${r.fundHouse} • ${r.schemeCategory}",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.tertiary
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Bottom
                                ) {
                                    Column {
                                        Text(
                                            text = "NAV ₹${String.format(Locale.US, "%.2f", r.latestNav)}",
                                            fontSize = 22.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                        Text(
                                            text = "As of ${r.latestDateLabel}${if (r.fromOfflineCache) " (Offline Cache)" else " (Live)"}",
                                            fontSize = 10.sp,
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                                        )
                                    }
                                    r.dayChangePct?.let { chg ->
                                        Text(
                                            text = "1D: ${String.format(Locale.US, "%+.2f", chg)}%",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (chg >= 0.0) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                                HorizontalDivider()
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("52W Low: ₹${String.format(Locale.US, "%.2f", r.low52Week)}", fontSize = 11.sp)
                                    Text("52W High: ₹${String.format(Locale.US, "%.2f", r.high52Week)}", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }

                        // 2. Progressive NAV Line Chart Card
                        val chartPoints = remember(r.chronologicalHistory, chartMonths) {
                            MutualFundReportAnalyzer.sliceChartPoints(r.chronologicalHistory, chartMonths)
                        }
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("NAV Progression Curve", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.tertiary)
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        items(listOf(6 to "6M", 12 to "1Y", 36 to "3Y", 60 to "5Y")) { (m, lbl) ->
                                            FilterChip(
                                                selected = chartMonths == m,
                                                onClick = { chartMonths = m },
                                                label = { Text(lbl, fontSize = 10.sp) }
                                            )
                                        }
                                    }
                                }

                                MfNavLineChart(
                                    points = chartPoints,
                                    lineColor = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.fillMaxWidth().height(150.dp)
                                )

                                if (chartPoints.size >= 2) {
                                    val startPt = chartPoints.first()
                                    val endPt = chartPoints.last()
                                    val spanPct = if (startPt.nav > 0.0) ((endPt.nav - startPt.nav) / startPt.nav) * 100.0 else 0.0
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("${startPt.dateLabel} (₹${String.format(Locale.US, "%.1f", startPt.nav)})", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
                                        Text(
                                            text = "${String.format(Locale.US, "%+.1f", spanPct)}%",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (spanPct >= 0.0) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error
                                        )
                                        Text("${endPt.dateLabel} (₹${String.format(Locale.US, "%.1f", endPt.nav)})", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
                                    }
                                }
                            }
                        }

                        // 3. Trailing Returns Grid
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Historical Trailing Returns", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.tertiary)
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    ReturnMetricTile("1M", r.returns.oneMonthPct, Modifier.weight(1f))
                                    ReturnMetricTile("3M", r.returns.threeMonthPct, Modifier.weight(1f))
                                    ReturnMetricTile("6M", r.returns.sixMonthPct, Modifier.weight(1f))
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    ReturnMetricTile("1Y", r.returns.oneYearPct, Modifier.weight(1f))
                                    ReturnMetricTile("3Y CAGR", r.returns.threeYearCagr, Modifier.weight(1f))
                                    ReturnMetricTile("5Y CAGR", r.returns.fiveYearCagr, Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    // 4. Personal Holding & SIP Growth Projection (Always works even offline)
                    val projectionRate = report?.returns?.threeYearCagr
                        ?: report?.returns?.oneYearPct
                        ?: investment.interestRate.takeIf { it > 0.0 }
                        ?: 12.0
                    val clampedRate = projectionRate.coerceIn(4.0, 22.0)
                    val proj1Y = MutualFundReportAnalyzer.projectHoldingValue(investment.currentValue, investment.monthlySipAmount, investment.sipFrequency, clampedRate, 1)
                    val proj3Y = MutualFundReportAnalyzer.projectHoldingValue(investment.currentValue, investment.monthlySipAmount, investment.sipFrequency, clampedRate, 3)
                    val proj5Y = MutualFundReportAnalyzer.projectHoldingValue(investment.currentValue, investment.monthlySipAmount, investment.sipFrequency, clampedRate, 5)

                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Your Holding Progression (at ${String.format(Locale.US, "%.1f", clampedRate)}% est. CAGR)",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                            val sipDesc = if (investment.monthlySipAmount > 0.0) {
                                "Includes ${ReminderScheduleCalculator.frequencyDisplayLabel(investment.sipFrequency)} SIP of ₹${String.format(Locale.US, "%,.0f", investment.monthlySipAmount)}"
                            } else {
                                "Lumpsum projection (add a SIP amount in Edit to include recurring SIPs)"
                            }
                            Text(sipDesc, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f))
                            HorizontalDivider()
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                ProjectionTile("1 Year", proj1Y, Modifier.weight(1f))
                                ProjectionTile("3 Years", proj3Y, Modifier.weight(1f))
                                ProjectionTile("5 Years", proj5Y, Modifier.weight(1f))
                            }
                            Text(
                                text = "Past mutual fund performance does not guarantee future returns. Data sourced via public AMFI/MFapi feed.",
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MfNavLineChart(
    points: List<MfNavPoint>,
    lineColor: Color,
    modifier: Modifier = Modifier
) {
    if (points.size < 2) {
        Box(modifier = modifier.background(Color(0xFF0F172A), RoundedCornerShape(10.dp)), contentAlignment = Alignment.Center) {
            Text("Insufficient history for chart", fontSize = 11.sp)
        }
        return
    }
    val minNav = points.minOf { it.nav }
    val maxNav = points.maxOf { it.nav }
    val range = (maxNav - minNav).takeIf { it > 0.0001 } ?: 1.0

    Canvas(
        modifier = modifier
            .background(Color(0xFF0F172A), RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 14.dp)
    ) {
        val w = size.width
        val h = size.height
        val linePath = Path()
        val fillPath = Path()

        points.forEachIndexed { idx, pt ->
            val x = (idx.toFloat() / (points.lastIndex).coerceAtLeast(1)) * w
            val normY = ((pt.nav - minNav) / range).toFloat()
            val y = h - (normY * h)
            if (idx == 0) {
                linePath.moveTo(x, y)
                fillPath.moveTo(x, h)
                fillPath.lineTo(x, y)
            } else {
                linePath.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
        }
        fillPath.lineTo(w, h)
        fillPath.close()

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(lineColor.copy(alpha = 0.35f), Color.Transparent)
            )
        )
        drawPath(
            path = linePath,
            color = lineColor,
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
        )
        val lastNormY = ((points.last().nav - minNav) / range).toFloat()
        drawCircle(
            color = lineColor,
            radius = 4.dp.toPx(),
            center = Offset(w, h - (lastNormY * h))
        )
    }
}

@Composable
private fun ReturnMetricTile(label: String, valuePct: Double?, modifier: Modifier = Modifier) {
    Column(modifier = modifier.padding(4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f))
        Text(
            text = valuePct?.let { "${String.format(Locale.US, "%+.1f", it)}%" } ?: "N/A",
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = when {
                valuePct == null -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                valuePct >= 0.0 -> MaterialTheme.colorScheme.secondary
                else -> MaterialTheme.colorScheme.error
            }
        )
    }
}

@Composable
private fun ProjectionTile(label: String, value: Double, modifier: Modifier = Modifier) {
    Column(modifier = modifier.padding(4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f))
        Text(
            text = "₹${String.format(Locale.US, "%,.0f", value)}",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.secondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}