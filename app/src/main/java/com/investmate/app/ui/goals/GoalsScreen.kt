package com.investmate.app.ui.goals

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.investmate.app.data.local.entity.GoalEntity
import com.investmate.app.domain.crud.CrudValidator
import com.investmate.app.domain.format.IndianCurrencyFormatter
import com.investmate.app.ui.crud.CrudViewModel
import com.investmate.app.ui.dashboard.DashboardViewModel
import java.util.Locale

@Composable
fun GoalsScreen(
    viewModel: DashboardViewModel,
    crudViewModel: CrudViewModel
) {
    val activeWorkspace by viewModel.activeWorkspace.collectAsState()
    val goals by viewModel.goals.collectAsState()
    val isHindi by viewModel.isHindi.collectAsState()

    val wsId = activeWorkspace?.workspaceId ?: "ws_personal"
    val categories = listOf("RETIREMENT", "EDUCATION", "HOME", "EMERGENCY", "TRAVEL", "WEALTH")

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

    var showGoalDialog by remember { mutableStateOf(false) }
    var editingGoal by remember { mutableStateOf<GoalEntity?>(null) }
    var titleInput by remember { mutableStateOf("") }
    var titleHindiInput by remember { mutableStateOf("") }
    var categoryInput by remember { mutableStateOf("WEALTH") }
    var targetInput by remember { mutableStateOf("") }
    var currentInput by remember { mutableStateOf("") }
    var formError by remember { mutableStateOf<String?>(null) }

    var topUpGoal by remember { mutableStateOf<GoalEntity?>(null) }
    var topUpAmountInput by remember { mutableStateOf("") }
    var topUpError by remember { mutableStateOf<String?>(null) }

    var deletingGoal by remember { mutableStateOf<GoalEntity?>(null) }

    fun openAddDialog() {
        editingGoal = null
        titleInput = ""
        titleHindiInput = ""
        categoryInput = "WEALTH"
        targetInput = ""
        currentInput = "0"
        formError = null
        showGoalDialog = true
    }

    fun openEditDialog(goal: GoalEntity) {
        editingGoal = goal
        titleInput = goal.title
        titleHindiInput = goal.titleHindi
        categoryInput = goal.category
        targetInput = String.format(Locale.US, "%.0f", goal.targetAmount)
        currentInput = String.format(Locale.US, "%.0f", goal.currentAmount)
        formError = null
        showGoalDialog = true
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { openAddDialog() },
                containerColor = MaterialTheme.colorScheme.primary,
                icon = { Icon(Icons.Default.Add, contentDescription = "Add Goal") },
                text = { Text(if (isHindi) "नया लक्ष्य" else "Add Goal") }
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
                text = if (isHindi) "वित्तीय लक्ष्य (${goals.size})" else "Life & Financial Goals (${goals.size})",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.tertiary
            )

            if (goals.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = if (isHindi) "कोई लक्ष्य नहीं है। नया लक्ष्य जोड़ें।" else "No goals yet. Tap + Add Goal to create one.",
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.65f)
                    )
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 84.dp)
                ) {
                    items(goals, key = { it.goalId }) { goal ->
                        val ratio = (goal.currentAmount / goal.targetAmount.coerceAtLeast(1.0)).toFloat().coerceIn(0f, 1f)
                        val pct = (ratio * 100).toInt()
                        val remaining = (goal.targetAmount - goal.currentAmount).coerceAtLeast(0.0)

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 6.dp)) {
                                        Text(
                                            text = if (isHindi && goal.titleHindi.isNotBlank()) goal.titleHindi else goal.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${goal.category} • $pct% achieved",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.tertiary
                                        )
                                    }
                                    Row {
                                        IconButton(onClick = { openEditDialog(goal) }) {
                                            Icon(Icons.Default.Edit, contentDescription = "Edit Goal", tint = MaterialTheme.colorScheme.secondary)
                                        }
                                        IconButton(onClick = { deletingGoal = goal }) {
                                            Icon(Icons.Default.Delete, contentDescription = "Delete Goal", tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }

                                LinearProgressIndicator(
                                    progress = { ratio },
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(7.dp)
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = "Saved: ${IndianCurrencyFormatter.format(goal.currentAmount)}",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.secondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "Target: ${IndianCurrencyFormatter.format(goal.targetAmount)} • Left: ${IndianCurrencyFormatter.format(remaining)}",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            topUpGoal = goal
                                            topUpAmountInput = ""
                                            topUpError = null
                                        },
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Text("+ Savings", fontSize = 11.sp, maxLines = 1, softWrap = false)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showGoalDialog) {
        AlertDialog(
            onDismissRequest = { showGoalDialog = false },
            title = { Text(if (editingGoal == null) "Add Financial Goal" else "Edit Financial Goal") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = titleInput,
                        onValueChange = { titleInput = it; formError = null },
                        label = { Text("Goal Name (English)") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = titleHindiInput,
                        onValueChange = { titleHindiInput = it },
                        label = { Text("Hindi Name (Optional)") },
                        singleLine = true
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(categories) { cat ->
                            FilterChip(
                                selected = categoryInput == cat,
                                onClick = { categoryInput = cat },
                                label = { Text(cat, fontSize = 11.sp) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = targetInput,
                        onValueChange = { targetInput = it; formError = null },
                        label = { Text("Target Amount (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = currentInput,
                        onValueChange = { currentInput = it; formError = null },
                        label = { Text("Current Saved Amount (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                    formError?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 11.sp) }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val target = targetInput.toDoubleOrNull()
                        val current = currentInput.toDoubleOrNull()
                        val err = CrudValidator.validateGoal(titleInput, target, current)
                        if (err != null) {
                            formError = err
                        } else {
                            crudViewModel.saveGoal(
                                existing = editingGoal,
                                workspaceId = wsId,
                                title = titleInput,
                                titleHindi = titleHindiInput,
                                category = categoryInput,
                                targetAmount = target!!,
                                currentAmount = current!!
                            )
                            showGoalDialog = false
                        }
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showGoalDialog = false }) { Text("Cancel") }
            }
        )
    }

    topUpGoal?.let { goal ->
        AlertDialog(
            onDismissRequest = { topUpGoal = null },
            title = { Text("Add Savings to ${goal.title}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Current Saved: ${IndianCurrencyFormatter.format(goal.currentAmount)}",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    OutlinedTextField(
                        value = topUpAmountInput,
                        onValueChange = { topUpAmountInput = it; topUpError = null },
                        label = { Text("Contribution Amount (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                    topUpError?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 11.sp) }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = topUpAmountInput.toDoubleOrNull()
                        if (amt == null || amt <= 0.0) {
                            topUpError = "Enter an amount greater than 0."
                        } else {
                            crudViewModel.topUpGoal(goal, amt)
                            topUpGoal = null
                        }
                    }
                ) { Text("Add") }
            },
            dismissButton = {
                TextButton(onClick = { topUpGoal = null }) { Text("Cancel") }
            }
        )
    }

    deletingGoal?.let { goal ->
        AlertDialog(
            onDismissRequest = { deletingGoal = null },
            title = { Text("Delete '${goal.title}'?") },
            text = { Text("You can tap Undo right after deletion if this was accidental.") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        crudViewModel.deleteGoal(goal)
                        deletingGoal = null
                    }
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { deletingGoal = null }) { Text("Cancel") }
            }
        )
    }
}