package com.example.ui.screens

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.MonitoredContactEntity
import com.example.data.model.TransactionEntity
import com.example.data.model.UserEntity
import com.example.ui.components.DeveloperSignatureBadge
import com.example.ui.theme.CoralExpense
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.PurpleCharity
import com.example.util.PdfReportGenerator
import com.example.util.ReportFilterCriteria
import com.example.util.SmsParser

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FinancialReportsScreen(
    currentUser: UserEntity,
    allUsers: List<UserEntity>,
    contacts: List<MonitoredContactEntity>,
    transactions: List<TransactionEntity>,
    onFilterChanged: (ReportFilterCriteria) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    var selectedDaysRange by remember { mutableStateOf(7) } // 1 day, 7 days, 30 days, 365 days
    var selectedUserId by remember { mutableStateOf<Long?>(if (currentUser.isAdmin) null else currentUser.id) }
    var selectedUsername by remember { mutableStateOf(if (currentUser.isAdmin) "كافة الصناديق والمستخدمين" else currentUser.username) }

    var includeDeposits by remember { mutableStateOf(true) }
    var includeCharity by remember { mutableStateOf(true) }
    var includeExpenseVouchers by remember { mutableStateOf(true) }
    var includePostedOnly by remember { mutableStateOf(false) }
    var includeWithoutData by remember { mutableStateOf(true) }

    var selectedSources by remember { mutableStateOf(emptyList<String>()) } // empty = all

    var isUserDropdownExpanded by remember { mutableStateOf(false) }
    var isGeneratingPdf by remember { mutableStateOf(false) }

    // Build criteria
    val criteria = remember(
        selectedDaysRange, selectedUserId, selectedUsername,
        includeDeposits, includeCharity, includeExpenseVouchers,
        includePostedOnly, includeWithoutData, selectedSources
    ) {
        val toTime = System.currentTimeMillis() + (24 * 3600 * 1000L)
        val fromTime = toTime - (selectedDaysRange.toLong() * 24 * 3600 * 1000L)
        ReportFilterCriteria(
            fromTimestamp = fromTime,
            toTimestamp = toTime,
            selectedUserId = selectedUserId,
            selectedUsername = selectedUsername,
            selectedSources = selectedSources,
            includeDeposits = includeDeposits,
            includeCharity = includeCharity,
            includeExpenseVouchers = includeExpenseVouchers,
            includePostedOnly = includePostedOnly,
            includeArchivedWithoutData = includeWithoutData
        )
    }

    val summary = remember(transactions, criteria) {
        PdfReportGenerator.calculateSummary(transactions, criteria)
    }

    Scaffold(modifier = modifier.fillMaxSize()) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "التقارير المالية وتصدير PDF 📊",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "تصفية متقدمة وتوليد مستندات محاسبية رسمية",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Button(
                        onClick = {
                            isGeneratingPdf = true
                            val file = PdfReportGenerator.generatePdfReport(context, criteria, summary)
                            isGeneratingPdf = false
                            if (file != null) {
                                PdfReportGenerator.shareOrOpenPdf(context, file)
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier.testTag("export_pdf_button")
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("تصدير PDF", fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Filter Control Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "أولاً: تحديد الفترة الزمنية للتقرير",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.primary
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(
                                selected = selectedDaysRange == 1,
                                onClick = { selectedDaysRange = 1 },
                                label = { Text("اليوم", fontSize = 11.sp) },
                                modifier = Modifier.weight(1f)
                            )
                            FilterChip(
                                selected = selectedDaysRange == 7,
                                onClick = { selectedDaysRange = 7 },
                                label = { Text("آخر 7 أيام", fontSize = 11.sp) },
                                modifier = Modifier.weight(1.2f)
                            )
                            FilterChip(
                                selected = selectedDaysRange == 30,
                                onClick = { selectedDaysRange = 30 },
                                label = { Text("آخر شهر", fontSize = 11.sp) },
                                modifier = Modifier.weight(1.2f)
                            )
                            FilterChip(
                                selected = selectedDaysRange == 365,
                                onClick = { selectedDaysRange = 365 },
                                label = { Text("سنة كاملة", fontSize = 11.sp) },
                                modifier = Modifier.weight(1.2f)
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Text(
                            text = "ثانياً: تحديد الصندوق / المستخدم",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.primary
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        if (currentUser.isAdmin || currentUser.canViewAllBoxes) {
                            ExposedDropdownMenuBox(
                                expanded = isUserDropdownExpanded,
                                onExpandedChange = { isUserDropdownExpanded = !isUserDropdownExpanded },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedTextField(
                                    value = selectedUsername,
                                    onValueChange = {},
                                    readOnly = true,
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = isUserDropdownExpanded) },
                                    colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
                                    modifier = Modifier.menuAnchor().fillMaxWidth()
                                )
                                ExposedDropdownMenu(
                                    expanded = isUserDropdownExpanded,
                                    onDismissRequest = { isUserDropdownExpanded = false }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("كافة الصناديق والمستخدمين (شامل)") },
                                        onClick = {
                                            selectedUserId = null
                                            selectedUsername = "كافة الصناديق والمستخدمين"
                                            isUserDropdownExpanded = false
                                        }
                                    )
                                    allUsers.forEach { u ->
                                        DropdownMenuItem(
                                            text = { Text("صندوق: ${u.username}") },
                                            onClick = {
                                                selectedUserId = u.id
                                                selectedUsername = u.username
                                                isUserDropdownExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        } else {
                            Text(
                                text = "محدد على صندوقك الخاص: ${currentUser.username}",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.outline
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Text(
                            text = "ثالثاً: نوع العمليات المشمولة بالتقرير",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.primary
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(
                                selected = includeDeposits,
                                onClick = { includeDeposits = !includeDeposits },
                                label = { Text("الإيداعات", fontSize = 11.sp) }
                            )
                            FilterChip(
                                selected = includeExpenseVouchers,
                                onClick = { includeExpenseVouchers = !includeExpenseVouchers },
                                label = { Text("سندات الصرف", fontSize = 11.sp) }
                            )
                            FilterChip(
                                selected = includeCharity,
                                onClick = { includeCharity = !includeCharity },
                                label = { Text("الصدقات", fontSize = 11.sp) }
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(
                                selected = includePostedOnly,
                                onClick = { includePostedOnly = !includePostedOnly },
                                label = { Text("المرحل فقط 🔒", fontSize = 11.sp) }
                            )
                            FilterChip(
                                selected = includeWithoutData,
                                onClick = { includeWithoutData = !includeWithoutData },
                                label = { Text("المؤرشف بدون بيانات", fontSize = 11.sp) }
                            )
                        }
                    }
                }
            }

            // Summary Results Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                    )
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "الملخص المالي للفترة المحددة",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = MaterialTheme.colorScheme.primary
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("إجمالي الإيداعات", fontSize = 11.sp, color = MaterialTheme.colorScheme.outline)
                                Text(
                                    text = "${SmsParser.formatNumber(summary.totalDepositsYer)} ر.ي",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }

                            Column {
                                Text("سندات الصرف", fontSize = 11.sp, color = CoralExpense)
                                Text(
                                    text = "-${SmsParser.formatNumber(summary.totalExpenseVouchersYer)} ر.ي",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = CoralExpense
                                )
                            }

                            Column {
                                Text("الصدقات", fontSize = 11.sp, color = PurpleCharity)
                                Text(
                                    text = "-${SmsParser.formatNumber(summary.totalCharityYer)} ر.ي",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = PurpleCharity
                                )
                            }
                        }

                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                            thickness = 1.dp,
                            modifier = Modifier.padding(vertical = 10.dp)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "صافي الصندوق بالريال اليمني:",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "${SmsParser.formatNumber(summary.netBalanceYer)} ر.ي",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            // Breakdown by Monitored Contact / Bank
            if (summary.sourceBreakdown.isNotEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "إجمالي الإيداعات لكل جهة اتصال / بنك على حدة:",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.primary
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            summary.sourceBreakdown.forEach { (source, amt) ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(text = "• $source", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        text = "${SmsParser.formatNumber(amt)} ر.ي",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Filtered Transactions Preview List (take 10)
            item {
                Text(
                    text = "سجل العمليات المشمولة (${summary.filteredTransactions.size} عملية):",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            items(summary.filteredTransactions.take(10), key = { "report_${it.id}" }) { tx ->
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(12.dp),
                    tonalElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(text = tx.sourceName, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            Text(
                                text = "${SmsParser.formatDateTime(tx.timestamp)} | ${tx.createdByUsername}",
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.outline
                            )
                        }

                        Text(
                            text = "${if (tx.amountYer > 0) "+" else ""}${SmsParser.formatNumber(tx.amountYer)} ر.ي",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp,
                            color = if (tx.type == "CHARITY") PurpleCharity else if (tx.type == "EXPENSE_VOUCHER") CoralExpense else MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(8.dp))
                DeveloperSignatureBadge()
                Spacer(modifier = Modifier.height(70.dp))
            }
        }
    }
}
