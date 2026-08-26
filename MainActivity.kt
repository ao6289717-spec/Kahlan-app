package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.MainViewModel
import com.example.ui.components.IncomingInvoicePopupDialog
import com.example.ui.screens.*
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            MyApplicationTheme {
                // Ensure RTL layout for Arabic
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    MainAppContent(viewModel = viewModel)
                }
            }
        }
    }
}

@Composable
fun MainAppContent(viewModel: MainViewModel) {
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val allUsers by viewModel.allUsers.collectAsStateWithLifecycle()
    val allTransactions by viewModel.allTransactions.collectAsStateWithLifecycle()
    val unassignedTransactions by viewModel.unassignedTransactions.collectAsStateWithLifecycle()
    val exchangeRates by viewModel.exchangeRates.collectAsStateWithLifecycle()
    val monitoredContacts by viewModel.monitoredContacts.collectAsStateWithLifecycle()
    val bluetoothState by viewModel.bluetoothState.collectAsStateWithLifecycle()

    val activePopupMessage by viewModel.activePopupMessage.collectAsStateWithLifecycle()
    val messageQueue by viewModel.messageQueue.collectAsStateWithLifecycle()
    val popupSeconds by viewModel.popupSecondsRemaining.collectAsStateWithLifecycle()
    val isTimerPaused by viewModel.isTimerPaused.collectAsStateWithLifecycle()

    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var selectedTab by remember { mutableStateOf(0) }

    // Runtime permissions launcher for SMS, Contacts, Notifications, and Bluetooth
    val permissionsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val allGranted = results.values.all { it }
        if (allGranted) {
            viewModel.showSnackbar("تم تفعيل جميع الصلاحيات بنجاح ✅")
        }
    }

    LaunchedEffect(currentUser) {
        if (currentUser != null) {
            val perms = mutableListOf(
                Manifest.permission.RECEIVE_SMS,
                Manifest.permission.READ_SMS,
                Manifest.permission.READ_CONTACTS,
                Manifest.permission.ACCESS_FINE_LOCATION
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                perms.add(Manifest.permission.POST_NOTIFICATIONS)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                perms.add(Manifest.permission.BLUETOOTH_SCAN)
                perms.add(Manifest.permission.BLUETOOTH_CONNECT)
                perms.add(Manifest.permission.BLUETOOTH_ADVERTISE)
            }
            permissionsLauncher.launch(perms.toTypedArray())
        }
    }

    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    // Gated Login Check: No data shown prior to login!
    if (currentUser == null) {
        LoginScreen(
            users = allUsers,
            onLoginClick = { user, pass ->
                viewModel.login(user, pass)
            }
        )
    } else {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 8.dp
                ) {
                    NavigationBarItem(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        icon = { Icon(Icons.Default.AccountBalanceWallet, contentDescription = "الإيداعات") },
                        label = { Text("الإيداعات") }
                    )

                    NavigationBarItem(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        icon = {
                            BadgedBox(badge = {
                                if (unassignedTransactions.isNotEmpty()) {
                                    Badge(containerColor = MaterialTheme.colorScheme.error) {
                                        Text(unassignedTransactions.size.toString())
                                    }
                                }
                            }) {
                                Icon(Icons.Default.HourglassEmpty, contentDescription = "المؤرشف")
                            }
                        },
                        label = { Text("المؤرشف") }
                    )

                    NavigationBarItem(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        icon = { Icon(Icons.Default.BluetoothConnected, contentDescription = "البلوتوث") },
                        label = { Text("البلوتوث") }
                    )

                    NavigationBarItem(
                        selected = selectedTab == 3,
                        onClick = { selectedTab = 3 },
                        icon = { Icon(Icons.Default.Assessment, contentDescription = "التقارير") },
                        label = { Text("التقارير") }
                    )

                    NavigationBarItem(
                        selected = selectedTab == 4,
                        onClick = { selectedTab = 4 },
                        icon = { Icon(Icons.Default.Settings, contentDescription = "الإعدادات") },
                        label = { Text("الإعدادات") }
                    )
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                when (selectedTab) {
                    0 -> DepositsHomeScreen(
                        currentUser = currentUser!!,
                        allUsers = allUsers,
                        transactions = allTransactions,
                        exchangeRates = exchangeRates,
                        monitoredContacts = monitoredContacts,
                        onTogglePosting = { id, posted -> viewModel.togglePosting(id, posted) },
                        onTransferDeposit = { id, target -> viewModel.transferDepositToUser(id, target) },
                        onDeleteTransaction = { tx -> viewModel.deleteTransaction(tx) },
                        onManualAdd = { type, amt, curr, src, inv, expAmt, nts ->
                            viewModel.addManualTransaction(type, amt, curr, src, inv, expAmt, nts)
                        },
                        onCharityClick = { amt, nts -> viewModel.addCharity(amt, nts) },
                        onSimulateSms = { bank, amt, curr -> viewModel.simulateIncomingSms(bank, amt, curr) }
                    )

                    1 -> UnassignedArchiveScreen(
                        currentUser = currentUser!!,
                        unassignedTransactions = unassignedTransactions,
                        onClaimTransaction = { id, invoices ->
                            viewModel.claimArchivedTransaction(id, invoices)
                        }
                    )

                    2 -> BluetoothTeamScreen(
                        bluetoothState = bluetoothState,
                        onToggleActive = { viewModel.bluetoothManager.setTeamActive(it) },
                        onSetRole = { viewModel.bluetoothManager.setRole(it) },
                        onSetDeviceName = { viewModel.bluetoothManager.setDeviceName(it) },
                        onSetPin = { viewModel.bluetoothManager.setSecurityPin(it) },
                        onStartScan = { viewModel.bluetoothManager.startScan() },
                        onConnectDevice = { dev -> viewModel.bluetoothManager.connectToDevice(dev) },
                        onDisconnect = { viewModel.bluetoothManager.disconnect() },
                        onTriggerSync = {
                            viewModel.bluetoothManager.triggerTeamSyncPayload {
                                viewModel.showSnackbar("تمت مزامنة العمليات المالية عبر البلوتوث بنجاح 🟢")
                            }
                        }
                    )

                    3 -> FinancialReportsScreen(
                        currentUser = currentUser!!,
                        allUsers = allUsers,
                        contacts = monitoredContacts,
                        transactions = allTransactions,
                        onFilterChanged = { viewModel.updateReportFilter(it) }
                    )

                    4 -> AdminSettingsScreen(
                        currentUser = currentUser!!,
                        allUsers = allUsers,
                        exchangeRates = exchangeRates,
                        contacts = monitoredContacts,
                        onAddUser = { u, p, adm, mu, mc, me, cd, cp, ce, ctd, cva ->
                            viewModel.createUser(u, p, adm, mu, mc, me, cd, cp, ce, ctd, cva)
                        },
                        onUpdateUser = { viewModel.updateUser(it) },
                        onChangeUserPassword = { id, pass -> viewModel.changeUserPassword(id, pass) },
                        onDeleteUser = { viewModel.deleteUser(it) },
                        onUpdateRate = { code, rate -> viewModel.updateExchangeRate(code, rate) },
                        onAddContact = { n, num, nts -> viewModel.addMonitoredContact(n, num, nts) },
                        onUpdateContact = { viewModel.updateMonitoredContact(it) },
                        onDeleteContact = { viewModel.deleteMonitoredContact(it) },
                        onLogout = { viewModel.logout() }
                    )
                }
            }
        }
    }

    // Active Automatic SMS Incoming Invoice Popup Dialog
    activePopupMessage?.let { activeMsg ->
        IncomingInvoicePopupDialog(
            activeMessage = activeMsg,
            queueSize = messageQueue.size,
            secondsRemaining = popupSeconds,
            isTimerPaused = isTimerPaused,
            onPauseTimer = { viewModel.pauseCountdownTimer() },
            onResumeTimer = { viewModel.resumeCountdownTimer() },
            onAutoArchive = { viewModel.autoArchiveCurrentMessage() },
            onSaveWithData = { tags, hasExpense, expAmt, nts ->
                viewModel.saveActiveMessageWithData(tags, hasExpense, expAmt, nts)
            },
            onDismiss = { viewModel.autoArchiveCurrentMessage() }
        )
    }
}
