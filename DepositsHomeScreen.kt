package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ExchangeRateEntity
import com.example.data.model.MonitoredContactEntity
import com.example.data.model.TransactionEntity
import com.example.data.model.UserEntity
import com.example.ui.components.*
import com.example.ui.theme.CoralExpense
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.PurpleCharity
import com.example.util.SmsParser

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DepositsHomeScreen(
    currentUser: UserEntity,
    allUsers: List<UserEntity>,
    transactions: List<TransactionEntity>,
    exchangeRates: List<ExchangeRateEntity>,
    monitoredContacts: List<MonitoredContactEntity>,
    onTogglePosting: (Long, Boolean) -> Unit,
    onTransferDeposit: (Long, UserEntity) -> Unit,
    onDeleteTransaction: (TransactionEntity) -> Unit,
    onManualAdd: (String, Double, String, String, String, Double, String) -> Unit,
    onCharityClick: (Double, String) -> Unit,
    onSimulateSms: (String, Double, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showMyBoxOnly by remember { mutableStateOf(!currentUser.canViewAllBoxes && !currentUser.isAdmin) }
    var selectedTypeFilter by remember { mutableStateOf("ALL") } // ALL, DEPOSIT, EXPENSE, CHARITY, POSTED
    var searchQuery by remember { mutableStateOf("") }

    var showManualAddDialog by remember { mutableStateOf(false) }
    var showCharityDialog by remember { mutableStateOf(false) }
    var transactionToTransfer by remember { mutableStateOf<TransactionEntity?>(null) }
    var showSimulateMenu by remember { mutableStateOf(false) }

    // Filter transactions
    val filteredList = remember(transactions, showMyBoxOnly, selectedTypeFilter, searchQuery, currentUser) {
        transactions.filter { tx ->
            val userMatch = if (showMyBoxOnly) tx.createdByUserId == currentUser.id else true
            val typeMatch = when (selectedTypeFilter) {
                "DEPOSIT" -> tx.type == "DEPOSIT"
                "EXPENSE" -> tx.type == "EXPENSE_VOUCHER" || tx.expenseVoucherAmountYer > 0
                "CHARITY" -> tx.type == "CHARITY"
                "POSTED" -> tx.isPosted
                else -> true
            }
            val searchMatch = if (searchQuery.isBlank()) true else {
                tx.sourceName.contains(searchQuery, ignoreCase = true) ||
                        tx.invoiceNumbers.contains(searchQuery, ignoreCase = true) ||
                        tx.createdByUsername.contains(searchQuery, ignoreCase = true) ||
                        tx.notes.contains(searchQuery, ignoreCase = true)
            }
            userMatch && typeMatch && searchMatch
        }
    }

    // Calculations
    val totalDeposits = remember(filteredList) {
        filteredList.filter { it.type == "DEPOSIT" }.sumOf { it.amountYer }
    }
    val totalExpenses = remember(filteredList) {
        filteredList.filter { it.type == "EXPENSE_VOUCHER" }.sumOf { Math.abs(it.amountYer) } +
                filteredList.filter { it.type == "DEPOSIT" }.sumOf { it.expenseVoucherAmountYer }
    }
    val totalCharity = remember(filteredList) {
        filteredList.filter { it.type == "CHARITY" }.sumOf { Math.abs(it.amountYer) }
    }
    val netBalance = totalDeposits - totalExpenses - totalCharity

    Scaffold(
        modifier = modifier.fillMaxSize(),
        floatingActionButton = {
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Quick Test Simulation FAB
                SmallFloatingActionButton(
                    onClick = { showSimulateMenu = true },
                    containerColor = GoldAccent,
                    contentColor = Color.Black
                ) {
                    Icon(imageVector = Icons.Default.Sms, contentDescription = "تجربة إشعار SMS")
                }

                // Blessed Charity FAB
                ExtendedFloatingActionButton(
                    onClick = { showCharityDialog = true },
                    containerColor = PurpleCharity,
                    contentColor = Color.White,
                    icon = { Icon(Icons.Default.VolunteerActivism, contentDescription = null) },
                    text = { Text("الصدقة المباركة", fontWeight = FontWeight.Bold) }
                )

                // Add Manual Transaction FAB
                FloatingActionButton(
                    onClick = { showManualAddDialog = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("add_manual_tx_fab")
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = "إضافة يدوية")
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Spacer(modifier = Modifier.height(6.dp))

                // Welcome Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "لوحة الإيداعات والعمليات",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "المستخدم الحالي: ${currentUser.username} (${if (currentUser.isAdmin) "إدارة" else "كاشير"})",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Box Selector Switch if has permission
                    if (currentUser.isAdmin || currentUser.canViewAllBoxes) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                            ) {
                                FilterChip(
                                    selected = showMyBoxOnly,
                                    onClick = { showMyBoxOnly = true },
                                    label = { Text("صندوقي", fontSize = 11.sp) },
                                    leadingIcon = { Icon(Icons.Default.Person, null, modifier = Modifier.size(14.dp)) }
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                FilterChip(
                                    selected = !showMyBoxOnly,
                                    onClick = { showMyBoxOnly = false },
                                    label = { Text("كافة الصناديق", fontSize = 11.sp) },
                                    leadingIcon = { Icon(Icons.Default.Group, null, modifier = Modifier.size(14.dp)) }
                                )
                            }
                        }
                    }
                }
            }

            // Financial KPI Cards Banner
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                    )
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "صافي رصيد الصندوق (ر.ي)",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Surface(
                                color = MaterialTheme.colorScheme.primary,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "العملة الرئيسية",
                                    fontSize = 10.sp,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Text(
                            text = "${SmsParser.formatNumber(netBalance)} ر.ي",
                            fontSize = 26.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(vertical = 6.dp)
                        )

                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                            thickness = 1.dp,
                            modifier = Modifier.padding(vertical = 6.dp)
                        )

                        // 3 Sub metrics
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(text = "إجمالي الإيداعات", fontSize = 10.sp, color = MaterialTheme.colorScheme.outline)
                                Text(
                                    text = "${SmsParser.formatNumber(totalDeposits)} ر.ي",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }

                            Column {
                                Text(text = "سندات الصرف", fontSize = 10.sp, color = CoralExpense)
                                Text(
                                    text = "-${SmsParser.formatNumber(totalExpenses)} ر.ي",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = CoralExpense
                                )
                            }

                            Column {
                                Text(text = "الصدقات المباركة", fontSize = 10.sp, color = PurpleCharity)
                                Text(
                                    text = "-${SmsParser.formatNumber(totalCharity)} ر.ي",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = PurpleCharity
                                )
                            }
                        }
                    }
                }
            }

            // Quick Filters & Search
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("بحث برقم الفاتورة، البنك، المستخدم...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Default.Clear, contentDescription = "مسح")
                                }
                            }
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    )

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        item {
                            FilterChip(
                                selected = selectedTypeFilter == "ALL",
                                onClick = { selectedTypeFilter = "ALL" },
                                label = { Text("الكل (${filteredList.size})") }
                            )
                        }
                        item {
                            FilterChip(
                                selected = selectedTypeFilter == "DEPOSIT",
                                onClick = { selectedTypeFilter = "DEPOSIT" },
                                label = { Text("إيداعات") }
                            )
                        }
                        item {
                            FilterChip(
                                selected = selectedTypeFilter == "EXPENSE",
                                onClick = { selectedTypeFilter = "EXPENSE" },
                                label = { Text("سندات صرف") }
                            )
                        }
                        item {
                            FilterChip(
                                selected = selectedTypeFilter == "CHARITY",
                                onClick = { selectedTypeFilter = "CHARITY" },
                                label = { Text("الصدقات") }
                            )
                        }
                        item {
                            FilterChip(
                                selected = selectedTypeFilter == "POSTED",
                                onClick = { selectedTypeFilter = "POSTED" },
                                label = { Text("المرحل فقط 🔒") }
                            )
                        }
                    }
                }
            }

            // Empty state
            if (filteredList.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Default.Inbox,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.outline,
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "لا توجد عمليات تطابق البحث",
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.outline
                            )
                            Text(
                                text = "يمكنك إضافة إيداع يدوي أو تجربة إشعار SMS جديد",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.outline
                            )
                        }
                    }
                }
            }

            // Transactions list
            items(filteredList, key = { it.id }) { tx ->
                TransactionCardItem(
                    transaction = tx,
                    currentUser = currentUser,
                    onTogglePosting = { onTogglePosting(tx.id, tx.isPosted) },
                    onTransferClick = { transactionToTransfer = tx },
                    onDeleteClick = { onDeleteTransaction(tx) }
                )
            }

            // Footer Signature Pinned
            item {
                Spacer(modifier = Modifier.height(8.dp))
                DeveloperSignatureBadge()
                Spacer(modifier = Modifier.height(70.dp))
            }
        }
    }

    // Dialogs
    if (showManualAddDialog) {
        ManualTransactionDialog(
            rates = exchangeRates,
            contacts = monitoredContacts,
            onDismiss = { showManualAddDialog = false },
            onConfirm = { type, amt, curr, src, inv, expAmt, nts ->
                onManualAdd(type, amt, curr, src, inv, expAmt, nts)
                showManualAddDialog = false
            }
        )
    }

    if (showCharityDialog) {
        CharityDialog(
            onDismiss = { showCharityDialog = false },
            onConfirmCharity = { amt, nts ->
                onCharityClick(amt, nts)
                showCharityDialog = false
            }
        )
    }

    transactionToTransfer?.let { tx ->
        TransferBoxDialog(
            transaction = tx,
            users = allUsers,
            onDismiss = { transactionToTransfer = null },
            onConfirmTransfer = { targetUser ->
                onTransferDeposit(tx.id, targetUser)
                transactionToTransfer = null
            }
        )
    }

    // Simulation Dropdown Menu
    if (showSimulateMenu) {
        AlertDialog(
            onDismissRequest = { showSimulateMenu = false },
            title = { Text("تجربة استقبال إشعار SMS آلي 📩") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("اختر عملية للتجربة واختبار مؤقت الـ 10 ثوانٍ والمصارفة الآلية:")
                    Button(
                        onClick = {
                            onSimulateSms("بنك الكريمي", 75000.0, "YER")
                            showSimulateMenu = false
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("إيداع بنك الكريمي: 75,000 ر.ي")
                    }
                    Button(
                        onClick = {
                            onSimulateSms("محفظة جوالي", 500.0, "SAR")
                            showSimulateMenu = false
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = GoldAccent)
                    ) {
                        Text("إيداع جوالي: 500 ر.س (مصارفة آلية)", color = Color.Black)
                    }
                    Button(
                        onClick = {
                            onSimulateSms("ون كاش", 150.0, "USD")
                            showSimulateMenu = false
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary)
                    ) {
                        Text("إيداع ون كاش: 150 $ (مصارفة آلية)")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSimulateMenu = false }) {
                    Text("إغلاق")
                }
            }
        )
    }
}

@Composable
fun TransactionCardItem(
    transaction: TransactionEntity,
    currentUser: UserEntity,
    onTogglePosting: () -> Unit,
    onTransferClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    val isCharity = transaction.type == "CHARITY"
    val isExpense = transaction.type == "EXPENSE_VOUCHER"

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (transaction.isPosted) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f) else MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = if (transaction.isPosted) androidx.compose.foundation.BorderStroke(1.dp, GoldAccent.copy(alpha = 0.5f)) else null
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Row 1: Source & Status badges
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = if (isCharity) PurpleCharity.copy(alpha = 0.15f) else if (isExpense) CoralExpense.copy(alpha = 0.15f) else MaterialTheme.colorScheme.primaryContainer,
                        shape = CircleShape,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isCharity) Icons.Default.VolunteerActivism else if (isExpense) Icons.Default.PriceCheck else Icons.Default.AccountBalanceWallet,
                                contentDescription = null,
                                tint = if (isCharity) PurpleCharity else if (isExpense) CoralExpense else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = transaction.sourceName,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = SmsParser.formatDateTime(transaction.timestamp),
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }
                }

                // Posted & Box Badges
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (transaction.isPosted) {
                        Surface(
                            color = GoldAccent.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Icon(Icons.Default.Lock, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(12.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(text = "مرحل", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = transaction.createdByUsername,
                            fontSize = 10.sp,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Row 2: Amounts & Currencies
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column {
                    if (transaction.originalCurrency != "YER") {
                        Text(
                            text = "المبلغ الأصلي: ${SmsParser.formatNumber(transaction.originalAmount)} ${transaction.originalCurrency}",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }
                    if (transaction.invoiceNumbers.isNotBlank()) {
                        Text(
                            text = "الفاتورة: ${transaction.invoiceNumbers}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    } else {
                        Text(
                            text = "بدون بيانات فاتورة",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }

                // Amount in YER
                val amtColor = if (isCharity) PurpleCharity else if (isExpense) CoralExpense else MaterialTheme.colorScheme.primary
                Text(
                    text = "${if (transaction.amountYer > 0) "+" else ""}${SmsParser.formatNumber(transaction.amountYer)} ر.ي",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = amtColor
                )
            }

            // Linked Expense voucher tag if present in deposit
            if (transaction.expenseVoucherAmountYer > 0) {
                Spacer(modifier = Modifier.height(4.dp))
                Surface(
                    color = CoralExpense.copy(alpha = 0.1f),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = "سند صرف مرتجع: -${SmsParser.formatNumber(transaction.expenseVoucherAmountYer)} ر.ي",
                        fontSize = 10.sp,
                        color = CoralExpense,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            // Notes / exchange note
            if (transaction.notes.isNotBlank()) {
                Text(
                    text = transaction.notes,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.outline,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            // Action Buttons Row (Post, Transfer, Delete)
            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant, thickness = 0.8.dp)
            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Post / Unpost button
                if (currentUser.canPost || currentUser.isAdmin) {
                    TextButton(
                        onClick = onTogglePosting,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Icon(
                            imageVector = if (transaction.isPosted) Icons.Default.LockOpen else Icons.Default.Lock,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp),
                            tint = if (transaction.isPosted) GoldAccent else MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (transaction.isPosted) "إلغاء الترحيل" else "ترحيل وقفل",
                            fontSize = 11.sp,
                            color = if (transaction.isPosted) GoldAccent else MaterialTheme.colorScheme.primary
                        )
                    }
                }

                // Transfer Box (Admin only)
                if (currentUser.canTransferDeposit || currentUser.isAdmin) {
                    TextButton(
                        onClick = onTransferClick,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.SwapHoriz,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp),
                            tint = MaterialTheme.colorScheme.tertiary
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("تحويل الصندوق", fontSize = 11.sp, color = MaterialTheme.colorScheme.tertiary)
                    }
                }

                // Delete (If permitted)
                if ((currentUser.canDelete || currentUser.isAdmin) && (!transaction.isPosted || currentUser.isAdmin)) {
                    IconButton(
                        onClick = onDeleteClick,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "حذف",
                            tint = CoralExpense,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}
