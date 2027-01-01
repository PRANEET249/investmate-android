package com.investmate.app.ui.calculators

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import com.investmate.app.domain.calculator.CalculatorEngine
import com.investmate.app.domain.calculator.NpsCalculatorEngine
import com.investmate.app.domain.format.IndianCurrencyFormatter

@Composable
fun CalculatorsScreen() {
    val calcTypes = listOf("SIP", "Lumpsum", "Loan EMI", "Fixed Deposit (FD)", "PPF (7.1%)", "NPS (Pension)")
    var selectedIndex by remember { mutableIntStateOf(0) }

    var amountInput by remember { mutableStateOf("10000") }
    var rateInput by remember { mutableStateOf("12.0") }
    var yearsInput by remember { mutableStateOf("10") }

    var npsCurrentAgeInput by remember { mutableStateOf("30") }
    var npsRetireAgeInput by remember { mutableStateOf("60") }
    var npsAnnuityPctInput by remember { mutableStateOf("40") }
    var npsAnnuityRateInput by remember { mutableStateOf("6.0") }

    val amount = amountInput.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val rate = rateInput.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val years = (yearsInput.toIntOrNull() ?: 1).coerceIn(1, 50)

    val standardResult = remember(selectedIndex, amount, rate, years) {
        when (selectedIndex) {
            0 -> CalculatorEngine.calculateSip(amount, rate, years)
            1 -> CalculatorEngine.calculateLumpsum(amount, rate, years)
            2 -> CalculatorEngine.calculateEmi(amount.coerceAtLeast(1.0), rate, years)
            3 -> CalculatorEngine.calculateFdQuarterly(amount, rate, years)
            else -> CalculatorEngine.calculatePpf(amount, 7.1, years.coerceAtLeast(15))
        }
    }

    val npsCurrentAge = (npsCurrentAgeInput.toIntOrNull() ?: 30).coerceIn(18, 65)
    val npsRetireAge = (npsRetireAgeInput.toIntOrNull() ?: 60).coerceIn(npsCurrentAge + 1, 75)
    val npsAnnuityPct = (npsAnnuityPctInput.toIntOrNull() ?: 40).coerceIn(40, 100)
    val npsAnnuityRate = (npsAnnuityRateInput.toDoubleOrNull() ?: 6.0).coerceIn(1.0, 15.0)

    val npsResult = remember(amount, npsCurrentAge, npsRetireAge, rate, npsAnnuityPct, npsAnnuityRate) {
        NpsCalculatorEngine.calculate(
            monthlyContribution = amount,
            currentAge = npsCurrentAge,
            retirementAge = npsRetireAge,
            expectedReturnPercent = rate,
            annuityPercent = npsAnnuityPct,
            annuityRatePercent = npsAnnuityRate
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "Financial Calculators Suite",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.tertiary
        )

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            itemsIndexed(calcTypes) { idx, label ->
                FilterChip(
                    selected = selectedIndex == idx,
                    onClick = {
                        selectedIndex = idx
                        when (idx) {
                            0 -> { amountInput = "10000"; rateInput = "12.0"; yearsInput = "10" }
                            1 -> { amountInput = "100000"; rateInput = "12.0"; yearsInput = "10" }
                            2 -> { amountInput = "1000000"; rateInput = "9.0"; yearsInput = "10" }
                            3 -> { amountInput = "200000"; rateInput = "7.25"; yearsInput = "5" }
                            4 -> { amountInput = "150000"; rateInput = "7.1"; yearsInput = "15" }
                            5 -> { amountInput = "5000"; rateInput = "10.0"; npsCurrentAgeInput = "30"; npsRetireAgeInput = "60"; npsAnnuityPctInput = "40"; npsAnnuityRateInput = "6.0" }
                        }
                    },
                    label = { Text(label, maxLines = 1, softWrap = false) }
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
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = amountInput,
                    onValueChange = { amountInput = it },
                    label = {
                        Text(
                            when (selectedIndex) {
                                0 -> "Monthly SIP Investment (₹)"
                                2 -> "Loan Principal Amount (₹)"
                                4 -> "Yearly PPF Deposit (Max ₹1,50,000)"
                                5 -> "Monthly NPS Contribution (₹)"
                                else -> "One-Time Principal Amount (₹)"
                            }
                        )
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = if (selectedIndex == 4) "7.1" else rateInput,
                    onValueChange = { if (selectedIndex != 4) rateInput = it },
                    enabled = selectedIndex != 4,
                    label = {
                        Text(
                            if (selectedIndex == 5) "Expected NPS Return (% p.a.)"
                            else "Interest / Expected Return Rate (% p.a.)"
                        )
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                if (selectedIndex == 5) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = npsCurrentAgeInput,
                            onValueChange = { if (it.length <= 2) npsCurrentAgeInput = it },
                            label = { Text("Current Age", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = npsRetireAgeInput,
                            onValueChange = { if (it.length <= 2) npsRetireAgeInput = it },
                            label = { Text("Retire Age", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = npsAnnuityPctInput,
                            onValueChange = { if (it.length <= 3) npsAnnuityPctInput = it },
                            label = { Text("Annuity % (40+)", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = npsAnnuityRateInput,
                            onValueChange = { npsAnnuityRateInput = it },
                            label = { Text("Annuity Rate %", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                    }
                } else {
                    OutlinedTextField(
                        value = yearsInput,
                        onValueChange = { yearsInput = it },
                        label = { Text("Duration (Years)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }
            }
        }

        // Results Summary Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (selectedIndex == 5) {
                    Text(
                        text = "NPS Retirement & Pension (${npsResult.yearsToRetirement} yrs)",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                    Text(
                        text = "Est. Pension: ${IndianCurrencyFormatter.format(npsResult.estimatedMonthlyPension)}/mo",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    CalcResultRow(
                        label = "Total Contribution",
                        value = IndianCurrencyFormatter.format(npsResult.totalInvested)
                    )
                    CalcResultRow(
                        label = "Estimated Wealth Gain",
                        value = IndianCurrencyFormatter.format(npsResult.estimatedReturns),
                        valueColor = MaterialTheme.colorScheme.secondary
                    )
                    HorizontalDivider()
                    CalcResultRow(
                        label = "Total NPS Corpus",
                        value = IndianCurrencyFormatter.format(npsResult.totalCorpus),
                        valueColor = MaterialTheme.colorScheme.primary,
                        isHighlight = true
                    )
                    CalcResultRow(
                        label = "Tax-Free Lump Sum (${npsResult.lumpSumPercent}%)",
                        value = IndianCurrencyFormatter.format(npsResult.taxFreeLumpSum),
                        isSubtle = true
                    )
                    CalcResultRow(
                        label = "Annuity Corpus (${npsResult.annuityPercent}%)",
                        value = IndianCurrencyFormatter.format(npsResult.annuityCorpus),
                        isSubtle = true
                    )
                    Text(
                        text = "Based on PFRDA NPS guidelines (minimum 40% annuity reinvestment at maturity). Educational estimate only.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                    )
                } else {
                    Text(
                        text = if (selectedIndex == 2) "Loan Repayment Breakdown" else "Projected Maturity Summary",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.tertiary
                    )

                    if (selectedIndex == 2) {
                        Text(
                            text = "Monthly EMI: ${IndianCurrencyFormatter.format(standardResult.monthlyPaymentOrEmi)}",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }

                    CalcResultRow(
                        label = if (selectedIndex == 2) "Principal Loan" else "Invested Principal",
                        value = IndianCurrencyFormatter.format(standardResult.investedAmount)
                    )
                    CalcResultRow(
                        label = if (selectedIndex == 2) "Total Interest Payable" else "Estimated Returns",
                        value = IndianCurrencyFormatter.format(standardResult.estimatedReturns),
                        valueColor = MaterialTheme.colorScheme.secondary
                    )
                    HorizontalDivider()
                    CalcResultRow(
                        label = if (selectedIndex == 2) "Total Amount Payable" else "Total Maturity Value",
                        value = IndianCurrencyFormatter.format(standardResult.totalValue),
                        valueColor = MaterialTheme.colorScheme.primary,
                        isHighlight = true
                    )

                    if (standardResult.schemeSourceNote.isNotBlank()) {
                        Text(
                            text = standardResult.schemeSourceNote,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CalcResultRow(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    isHighlight: Boolean = false,
    isSubtle: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = if (isSubtle) 12.sp else 14.sp,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (isSubtle) 0.8f else 0.95f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(end = 10.dp)
        )
        Text(
            text = value,
            fontSize = when {
                isHighlight -> 18.sp
                isSubtle -> 13.sp
                else -> 14.sp
            },
            fontWeight = FontWeight.Bold,
            color = valueColor,
            maxLines = 1,
            softWrap = false
        )
    }
}