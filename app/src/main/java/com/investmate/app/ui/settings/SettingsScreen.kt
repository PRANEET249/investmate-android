@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.investmate.app.ui.settings

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.investmate.app.BuildConfig
import com.investmate.app.core.reminders.ReminderNotificationHelper
import com.investmate.app.core.reminders.ReminderPreferences
import com.investmate.app.core.reminders.ReminderScheduler
import com.investmate.app.core.security.AppLockManager
import com.investmate.app.core.security.BiometricPromptHelper
import com.investmate.app.data.backup.WorkspaceBackupFileHelper
import com.investmate.app.data.local.entity.UserEntity
import com.investmate.app.domain.security.AppLockPolicy
import com.investmate.app.ui.dashboard.DashboardViewModel

@Composable
fun SettingsScreen(
    currentUser: UserEntity,
    dashboardViewModel: DashboardViewModel,
    settingsViewModel: SettingsViewModel,
    appLockManager: AppLockManager,
    reminderPreferences: ReminderPreferences,
    reminderScheduler: ReminderScheduler,
    isHindi: Boolean,
    onToggleLanguage: () -> Unit,
    isAdminVisible: Boolean,
    onBackClick: () -> Unit
) {
    val context = LocalContext.current
    val activeWorkspace by dashboardViewModel.activeWorkspace.collectAsState()
    val pendingRestore by settingsViewModel.pendingRestore.collectAsState()
    val isAdminUnlocked by settingsViewModel.isAdminUnlocked.collectAsState()
    val isLockEnabled by appLockManager.isLockEnabled.collectAsState()
    val isBiometricEnabled by appLockManager.isBiometricEnabled.collectAsState()
    val reminderSettings by reminderPreferences.settings.collectAsState()
    val biometricHardwareReady = remember(context) { BiometricPromptHelper.isBiometricAvailable(context) }

    val wsId = activeWorkspace?.workspaceId ?: currentUser.activeWorkspaceId
    val wsName = activeWorkspace?.name ?: "Personal Workspace"

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(settingsViewModel) {
        settingsViewModel.statusMessage.collect { msg ->
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
        }
    }

    var pendingNotificationAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val action = pendingNotificationAction
        pendingNotificationAction = null
        if (granted) {
            action?.invoke()
        } else {
            settingsViewModel.postMessage("Notification permission denied. Enable it in Android Settings to get EMI/SIP reminders.")
        }
    }

    fun runWithNotificationPermission(action: () -> Unit) {
        if (ReminderNotificationHelper.hasNotificationPermission(context)) {
            action()
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pendingNotificationAction = action
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            action()
        }
    }

    var pendingSaveJson by remember { mutableStateOf<String?>(null) }
    val createDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        val json = pendingSaveJson
        pendingSaveJson = null
        if (uri != null && json != null) {
            try {
                WorkspaceBackupFileHelper.writeToUri(context, uri, json)
                settingsViewModel.postMessage("Backup saved cleanly to selected location.")
            } catch (e: Exception) {
                settingsViewModel.postMessage("Save failed: ${e.message}")
            }
        }
    }

    val openDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val raw = WorkspaceBackupFileHelper.readFromUri(context, uri)
                settingsViewModel.stageRestoreFromJson(raw)
            } catch (e: Exception) {
                settingsViewModel.postMessage("Could not open file: ${e.message}")
            }
        }
    }

    var showEditProfileDialog by remember { mutableStateOf(false) }
    var nameInput by remember { mutableStateOf(currentUser.displayName) }
    var emailInput by remember { mutableStateOf(currentUser.email) }
    var profileError by remember { mutableStateOf<String?>(null) }

    var showSetPinDialog by remember { mutableStateOf(false) }
    var isChangingPin by remember { mutableStateOf(false) }
    var currentPinInput by remember { mutableStateOf("") }
    var newPinInput by remember { mutableStateOf("") }
    var confirmPinInput by remember { mutableStateOf("") }
    var pinDialogError by remember { mutableStateOf<String?>(null) }
    var showDisablePinDialog by remember { mutableStateOf(false) }
    var disablePinInput by remember { mutableStateOf("") }
    var disablePinError by remember { mutableStateOf<String?>(null) }

    var showClearDemoDialog by remember { mutableStateOf(false) }
    var showWipeAllDialog by remember { mutableStateOf(false) }
    var wipeConfirmChecked by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var versionTapCount by remember { mutableIntStateOf(0) }

    val advanceOptions = listOf(0 to "On Due Day", 1 to "1 Day Before", 2 to "2 Days Before", 3 to "3 Days Before")
    val hourOptions = listOf(8 to "8 AM", 9 to "9 AM", 10 to "10 AM", 19 to "7 PM")

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                windowInsets = WindowInsets(0, 0, 0, 0),
                title = { Text(if (isHindi) "सेटिंग्स और डेटा सुरक्षा" else "Settings & Data Vault") },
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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Profile Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(14.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Person, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(30.dp))
                        Column {
                            Text(currentUser.displayName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(currentUser.email, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
                            Text("Active Workspace: $wsName", fontSize = 11.sp, color = MaterialTheme.colorScheme.secondary)
                        }
                    }
                    IconButton(
                        onClick = {
                            nameInput = currentUser.displayName
                            emailInput = currentUser.email
                            profileError = null
                            showEditProfileDialog = true
                        }
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit Profile", tint = MaterialTheme.colorScheme.secondary)
                    }
                }
            }

            // 2. Language Preference Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(14.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isHindi) "ऐप भाषा (हिंदी / English)" else "App Language (English / हिंदी)",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                        Text(
                            text = if (isHindi) "सभी स्क्रीन के लिए हिंदी सेव किया गया" else "Saved persistently across all screens and restarts",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                        )
                    }
                    Switch(checked = isHindi, onCheckedChange = { onToggleLanguage() })
                }
            }

            // 3. Offline Per-Item EMI & SIP Reminders Card (WorkManager)
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Notifications, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(20.dp))
                        Text(
                            text = if (isHindi) "मासिक EMI और SIP रिमाइंडर (ऑफ़लाइन)" else "Monthly EMI & SIP Reminders (Offline)",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }

                    Text(
                        text = "Each Loan and Investment uses its own due date (set when adding or editing in the Investments tab).",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Loan EMI Due Alerts", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            Text(
                                text = "Alerts automatically before each loan's EMI date",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                            )
                        }
                        Switch(
                            checked = reminderSettings.emiEnabled,
                            onCheckedChange = { turnOn ->
                                if (turnOn) {
                                    runWithNotificationPermission {
                                        reminderPreferences.setEmiEnabled(true)
                                        reminderScheduler.syncSchedule(context)
                                        settingsViewModel.postMessage("Per-loan EMI reminders enabled.")
                                    }
                                } else {
                                    reminderPreferences.setEmiEnabled(false)
                                    reminderScheduler.syncSchedule(context)
                                    settingsViewModel.postMessage("EMI reminders paused.")
                                }
                            }
                        )
                    }

                    HorizontalDivider()

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("SIP & Recurring Investment Alerts", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            Text(
                                text = "Alerts automatically before each holding's SIP date",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                            )
                        }
                        Switch(
                            checked = reminderSettings.sipEnabled,
                            onCheckedChange = { turnOn ->
                                if (turnOn) {
                                    runWithNotificationPermission {
                                        reminderPreferences.setSipEnabled(true)
                                        reminderScheduler.syncSchedule(context)
                                        settingsViewModel.postMessage("Per-investment SIP reminders enabled.")
                                    }
                                } else {
                                    reminderPreferences.setSipEnabled(false)
                                    reminderScheduler.syncSchedule(context)
                                    settingsViewModel.postMessage("SIP reminders paused.")
                                }
                            }
                        )
                    }

                    if (reminderSettings.anyEnabled) {
                        HorizontalDivider()
                        Text("Notify Before Due Date:", fontSize = 11.sp, color = MaterialTheme.colorScheme.secondary)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(advanceOptions) { (days, label) ->
                                FilterChip(
                                    selected = reminderSettings.advanceDays == days,
                                    onClick = {
                                        reminderPreferences.setAdvanceDays(days)
                                        reminderScheduler.syncSchedule(context)
                                        settingsViewModel.postMessage("Alert timing set to: $label.")
                                    },
                                    label = { Text(label, fontSize = 11.sp) }
                                )
                            }
                        }

                        Text("Preferred Reminder Time:", fontSize = 11.sp, color = MaterialTheme.colorScheme.secondary)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(hourOptions) { (hour, label) ->
                                FilterChip(
                                    selected = reminderSettings.reminderHour == hour,
                                    onClick = {
                                        reminderPreferences.setReminderHour(hour)
                                        reminderScheduler.syncSchedule(context)
                                        settingsViewModel.postMessage("Reminder check time set to $label.")
                                    },
                                    label = { Text(label, fontSize = 11.sp) }
                                )
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            runWithNotificationPermission {
                                reminderScheduler.sendTestNotificationNow(context)
                                settingsViewModel.postMessage("Test reminder queued via WorkManager.")
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Send Test Notification Now", fontSize = 12.sp)
                    }
                }
            }

            // 4. Security & App Lock Card (4-Digit PIN + Native Biometric)
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(20.dp))
                        Text(
                            text = if (isHindi) "ऐप लॉक (PIN और बायोमेट्रिक)" else "Security & App Lock (PIN / Biometric)",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("4-Digit PIN Vault Lock", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            Text(
                                text = "Locks automatically on launch and after 5s in background",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                            )
                        }
                        Switch(
                            checked = isLockEnabled,
                            onCheckedChange = { turnOn ->
                                if (turnOn) {
                                    isChangingPin = false
                                    currentPinInput = ""
                                    newPinInput = ""
                                    confirmPinInput = ""
                                    pinDialogError = null
                                    showSetPinDialog = true
                                } else {
                                    disablePinInput = ""
                                    disablePinError = null
                                    showDisablePinDialog = true
                                }
                            }
                        )
                    }

                    if (isLockEnabled) {
                        HorizontalDivider()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Fingerprint / Face Unlock", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                Text(
                                    text = if (biometricHardwareReady) "Use device biometric sensor alongside your PIN"
                                    else "No biometric sensor enrolled on this device",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                                )
                            }
                            Switch(
                                checked = isBiometricEnabled && biometricHardwareReady,
                                enabled = biometricHardwareReady,
                                onCheckedChange = { enabled ->
                                    appLockManager.setBiometricEnabled(enabled)
                                    settingsViewModel.postMessage(
                                        if (enabled) "Biometric unlock enabled." else "Biometric unlock disabled."
                                    )
                                }
                            )
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(
                                onClick = {
                                    isChangingPin = true
                                    currentPinInput = ""
                                    newPinInput = ""
                                    confirmPinInput = ""
                                    pinDialogError = null
                                    showSetPinDialog = true
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Change PIN", fontSize = 12.sp)
                            }
                            Button(
                                onClick = { appLockManager.lockNow() },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Lock Now", fontSize = 12.sp)
                            }
                        }
                    }
                }
            }

            // 5. JSON Backup & Restore Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(20.dp))
                        Text("Encrypted Vault Backup & Restore (JSON)", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.tertiary)
                    }
                    Text(
                        text = "Encrypted Android Auto Backup protects your vault automatically when device screen lock is set (excluding your App PIN). You can also export a manual JSON backup of '$wsName' anytime.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f)
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                settingsViewModel.prepareBackupJson(wsId, wsName) { json, count ->
                                    try {
                                        appLockManager.suppressNextRelockOnce()
                                        WorkspaceBackupFileHelper.writeCacheBackupAndShare(context, wsName, json)
                                        settingsViewModel.postMessage("Exported $count records to JSON.")
                                    } catch (e: Exception) {
                                        settingsViewModel.postMessage("Share failed: ${e.message}")
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Share JSON", fontSize = 11.sp, maxLines = 1, softWrap = false)
                        }
                        OutlinedButton(
                            onClick = {
                                settingsViewModel.prepareBackupJson(wsId, wsName) { json, _ ->
                                    appLockManager.suppressNextRelockOnce()
                                    pendingSaveJson = json
                                    createDocLauncher.launch(WorkspaceBackupFileHelper.buildSuggestedFileName(wsName))
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Save to Phone", fontSize = 11.sp, maxLines = 1, softWrap = false)
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            appLockManager.suppressNextRelockOnce()
                            openDocLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Restore Backup from JSON File", fontSize = 12.sp)
                    }
                }
            }

            // 6. Data Reset & Play Store Data Deletion Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                        Text("Data Controls & Privacy Deletion", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.tertiary)
                    }
                    OutlinedButton(
                        onClick = { showClearDemoDialog = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Clear Current Workspace Data", fontSize = 12.sp, maxLines = 1, softWrap = false)
                    }
                    Button(
                        onClick = {
                            wipeConfirmChecked = false
                            showWipeAllDialog = true
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Wipe All Local Financial Data", fontSize = 12.sp)
                    }
                }
            }

            // 7. Legal, Financial Disclaimer & About Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Info, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(20.dp))
                        Text("Legal, Disclaimer & About", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.tertiary)
                    }
                    Text(
                        text = "Disclaimer: InvestMate is a personal finance tracking and educational calculator app. It does not execute trades, hold funds, or provide SEBI-registered investment advice.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f)
                    )
                    OutlinedButton(
                        onClick = { showPrivacyDialog = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Privacy Policy & Data Safety Summary", fontSize = 12.sp)
                    }

                    HorizontalDivider()

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                versionTapCount += 1
                                if (versionTapCount >= 5) {
                                    versionTapCount = 0
                                    settingsViewModel.toggleDeveloperAdminMode()
                                }
                            }
                            .padding(vertical = 4.dp)
                    ) {
                        val modeLabel = if (BuildConfig.DEBUG) "DEBUG" else "RELEASE"
                        Text(
                            text = "InvestMate v${BuildConfig.VERSION_NAME} ($modeLabel) • Target API 36",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Admin Controls: ${if (isAdminVisible) "Enabled" else "Hidden (Release Default)"}",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                        )
                        if (isAdminUnlocked && !BuildConfig.DEBUG) {
                            TextButton(
                                onClick = { settingsViewModel.toggleDeveloperAdminMode() },
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                Text("Lock Admin Tools Again", fontSize = 11.sp, color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSetPinDialog) {
        AlertDialog(
            onDismissRequest = { showSetPinDialog = false },
            title = { Text(if (isChangingPin) "Change 4-Digit PIN" else "Set 4-Digit Vault PIN") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (isChangingPin) {
                        OutlinedTextField(
                            value = currentPinInput,
                            onValueChange = { if (it.length <= 4) { currentPinInput = it; pinDialogError = null } },
                            label = { Text("Current PIN") },
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            singleLine = true
                        )
                    }
                    OutlinedTextField(
                        value = newPinInput,
                        onValueChange = { if (it.length <= 4) { newPinInput = it; pinDialogError = null } },
                        label = { Text("New 4-Digit PIN") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = confirmPinInput,
                        onValueChange = { if (it.length <= 4) { confirmPinInput = it; pinDialogError = null } },
                        label = { Text("Confirm 4-Digit PIN") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true
                    )
                    pinDialogError?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 11.sp) }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (isChangingPin && !appLockManager.verifyPin(currentPinInput)) {
                            pinDialogError = "Current PIN is incorrect."
                            return@Button
                        }
                        val err = AppLockPolicy.validatePinSetup(newPinInput, confirmPinInput)
                        if (err != null) {
                            pinDialogError = err
                        } else {
                            if (isChangingPin) {
                                appLockManager.changePin(newPinInput)
                                settingsViewModel.postMessage("Vault PIN updated.")
                            } else {
                                appLockManager.enablePinLock(newPinInput, enableBiometric = biometricHardwareReady)
                                settingsViewModel.postMessage("4-digit PIN vault lock enabled.")
                            }
                            showSetPinDialog = false
                        }
                    }
                ) { Text("Save PIN") }
            },
            dismissButton = {
                TextButton(onClick = { showSetPinDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showDisablePinDialog) {
        AlertDialog(
            onDismissRequest = { showDisablePinDialog = false },
            title = { Text("Disable App Lock?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Enter your current 4-digit PIN to disable Vault Lock.", fontSize = 12.sp)
                    OutlinedTextField(
                        value = disablePinInput,
                        onValueChange = { if (it.length <= 4) { disablePinInput = it; disablePinError = null } },
                        label = { Text("Current 4-Digit PIN") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true
                    )
                    disablePinError?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 11.sp) }
                }
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        if (!appLockManager.verifyPin(disablePinInput)) {
                            disablePinError = "Incorrect PIN."
                        } else {
                            appLockManager.disablePinLock()
                            settingsViewModel.postMessage("App Lock disabled.")
                            showDisablePinDialog = false
                        }
                    }
                ) { Text("Disable") }
            },
            dismissButton = {
                TextButton(onClick = { showDisablePinDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showEditProfileDialog) {
        AlertDialog(
            onDismissRequest = { showEditProfileDialog = false },
            title = { Text("Edit Profile") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it; profileError = null },
                        label = { Text("Display Name") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = emailInput,
                        onValueChange = { emailInput = it; profileError = null },
                        label = { Text("Email Address") },
                        singleLine = true
                    )
                    profileError?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 11.sp) }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        when {
                            nameInput.trim().length < 2 -> profileError = "Name must be at least 2 characters."
                            !emailInput.contains("@") -> profileError = "Enter a valid email address."
                            else -> {
                                settingsViewModel.updateProfile(
                                    userId = currentUser.userId,
                                    displayName = nameInput,
                                    email = emailInput,
                                    activeWorkspaceId = wsId
                                )
                                showEditProfileDialog = false
                            }
                        }
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showEditProfileDialog = false }) { Text("Cancel") }
            }
        )
    }

    pendingRestore?.let { payload ->
        AlertDialog(
            onDismissRequest = { settingsViewModel.dismissPendingRestore() },
            title = { Text("Restore Backup: ${payload.workspaceName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Backup contains ${payload.totalRecords} total records:", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    Text("• Goals: ${payload.goals.size}", fontSize = 12.sp)
                    Text("• Investments: ${payload.investments.size}", fontSize = 12.sp)
                    Text("• Loans / Liabilities: ${payload.liabilities.size}", fontSize = 12.sp)
                    Text("• Transactions: ${payload.transactions.size}", fontSize = 12.sp)
                    Text("• Net Worth Snapshots: ${payload.snapshots.size}", fontSize = 12.sp)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Choose Merge to keep existing records in '$wsName', or Replace to overwrite '$wsName' with this backup.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f)
                    )
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { settingsViewModel.confirmRestore(wsId, replaceExisting = false) }) {
                        Text("Merge")
                    }
                    Button(
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        onClick = { settingsViewModel.confirmRestore(wsId, replaceExisting = true) }
                    ) {
                        Text("Replace")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { settingsViewModel.dismissPendingRestore() }) { Text("Cancel") }
            }
        )
    }

    if (showClearDemoDialog) {
        AlertDialog(
            onDismissRequest = { showClearDemoDialog = false },
            title = { Text("Clear '$wsName' Data?") },
            text = {
                Text("This removes all goals, investments, loans, transactions, and net worth snapshots inside '$wsName' so you can start with a blank slate. Your workspace itself remains ready to use.")
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        settingsViewModel.clearCurrentWorkspaceData(wsId, wsName)
                        showClearDemoDialog = false
                    }
                ) { Text("Clear Workspace") }
            },
            dismissButton = {
                TextButton(onClick = { showClearDemoDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showWipeAllDialog) {
        AlertDialog(
            onDismissRequest = { showWipeAllDialog = false },
            title = { Text("Wipe All Local Financial Data?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("This permanently erases all financial records across EVERY workspace on this phone. Export a JSON backup first if you want to keep a copy.")
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = wipeConfirmChecked, onCheckedChange = { wipeConfirmChecked = it })
                        Text("I understand this cannot be undone.", fontSize = 12.sp)
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = wipeConfirmChecked,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        settingsViewModel.wipeAllLocalData()
                        showWipeAllDialog = false
                    }
                ) { Text("Wipe Everything") }
            },
            dismissButton = {
                TextButton(onClick = { showWipeAllDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text("Privacy & Data Safety") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("1. Offline-First Storage & Encrypted Backup: Your goals, investments, and loans stay locally on your device. Android Auto Backup saves only your SQLite vault using end-to-end device screen-lock encryption (App PIN preferences are never backed up).", fontSize = 12.sp)
                    Text("2. Zero Bank Credential Access: InvestMate never asks for bank passwords, UPI PINs, or SMS scraping permissions.", fontSize = 12.sp)
                    Text("3. Ad Privacy: Financial records are never shared with or sold to ad networks.", fontSize = 12.sp)
                    Text("4. Full Control: You can export your data as JSON/CSV or wipe all local records at any time from Settings.", fontSize = 12.sp)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        try {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://praneet249.github.io/privacy-policy.html")))
                        } catch (_: Exception) {
                            settingsViewModel.postMessage("No browser found to open Privacy Policy URL.")
                        }
                    }
                ) { Text("Open Online Policy") }
            },
            dismissButton = {
                TextButton(onClick = { showPrivacyDialog = false }) { Text("Close") }
            }
        )
    }
}