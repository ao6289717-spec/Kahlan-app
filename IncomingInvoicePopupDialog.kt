package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.CoralExpense
import com.example.ui.theme.GoldAccent
import com.example.util.IncomingMessageQueueItem
import com.example.util.SmsParser

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun IncomingInvoicePopupDialog(
    activeMessage: IncomingMessageQueueItem,
    queueSize: Int,
    secondsRemaining: Int,
    isTimerPaused: Boolean,
    onPauseTimer: () -> Unit,
    onResumeTimer: () -> Unit,
    onAutoArchive: () -> Unit,
    onSaveWithData: (List<String>, Boolean, Double, String) -> Unit,
    onDismiss: () -> Unit
) {
    var invoiceInput by remember { mutableStateOf("") }
    val invoiceChips = remember { mutableStateListOf<String>() }

    var hasExpenseVoucher by remember { mutableStateOf(false) }
    var expenseAmountInput by remember { mutableStateOf("") }
    var notesInput by remember { mutableStateOf("") }

    val scrollState = rememberScrollState()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false
        )
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 500.dp)
                .wrapContentHeight()
                .padding(12.dp)
                .testTag("incoming_invoice_dialog"),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 10.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(scrollState)
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Header with Queue badge & Timer
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = CircleShape,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.ReceiptLong,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "إشعار إيداع جديد ⚡",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            if (queueSize > 1) {
                                Text(
                                    text = "في الانتظار: $queueSize رسائل",
                                    fontSize = 11.sp,
                                    color = GoldAccent,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    // 10s Timer Pill Indicator
                    Surface(
                        color = if (isTimerPaused) MaterialTheme.colorScheme.surfaceVariant else if (secondsRemaining <= 3) CoralExpense.copy(alpha = 0.15f) else MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = if (isTimerPaused) Icons.Default.PauseCircle else Icons.Default.Timer,
                                contentDescription = null,
                                tint = if (isTimerPaused) MaterialTheme.colorScheme.outline else if (secondsRemaining <= 3) CoralExpense else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isTimerPaused) "المؤقت متوقف" else "$secondsRemaining ثانية",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isTimerPaused) MaterialTheme.colorScheme.outline else if (secondsRemaining <= 3) CoralExpense else MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                // Countdown Progress Bar
                if (!isTimerPaused) {
                    Spacer(modifier = Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { secondsRemaining / 10f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = if (secondsRemaining <= 3) CoralExpense else MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                } else {
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "⏸️ تم إيقاف المؤقت مؤقتاً للكتابة والتحرير",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(vertical = 4.dp),
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Amount & Exchange Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = activeMessage.parsedResult.sourceName,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = SmsParser.formatTimeOnly(activeMessage.receivedTime),
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.outline
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Column {
                                Text(
                                    text = "المبلغ الوارد:",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.outline
                                )
                                Text(
                                    text = "${SmsParser.formatNumber(activeMessage.originalAmount)} ${activeMessage.parsedResult.currencySymbolArabic}",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }

                            // Converted YER
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "المعادل بالريال اليمني:",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "${SmsParser.formatNumber(activeMessage.convertedAmountYer)} ر.ي",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        if (activeMessage.exchangeNote.isNotBlank()) {
                            Text(
                                text = activeMessage.exchangeNote,
                                fontSize = 11.sp,
                                color = GoldAccent,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }

                        if (activeMessage.parsedResult.referenceNumber.isNotBlank()) {
                            Text(
                                text = "المرجع: ${activeMessage.parsedResult.referenceNumber}",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.outline,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Invoice Tags / Chips Section
                Text(
                    text = "أرقام الفواتير (شرائح Tags):",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Start
                )

                Spacer(modifier = Modifier.height(6.dp))

                // Tag input row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = invoiceInput,
                        onValueChange = {
                            invoiceInput = it
                            onPauseTimer() // Intelligent pause on typing!
                        },
                        placeholder = { Text("أدخل رقم الفاتورة واضغط إضافة") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = {
                            if (invoiceInput.isNotBlank()) {
                                invoiceChips.add(invoiceInput.trim())
                                invoiceInput = ""
                            }
                        }),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("invoice_input_field")
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    FilledTonalButton(
                        onClick = {
                            if (invoiceInput.isNotBlank()) {
                                invoiceChips.add(invoiceInput.trim())
                                invoiceInput = ""
                                onPauseTimer()
                            }
                        },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Add, contentDescription = "إضافة شريحة")
                    }
                }

                // Render Added Chips
                if (invoiceChips.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        invoiceChips.forEachIndexed { index, chip ->
                            InputChip(
                                selected = true,
                                onClick = {},
                                label = { Text(chip, fontWeight = FontWeight.Bold) },
                                trailingIcon = {
                                    IconButton(
                                        onClick = { invoiceChips.removeAt(index) },
                                        modifier = Modifier.size(16.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "حذف الفاتورة",
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Expense Voucher (سند صرف ما يرجع للزبون)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (hasExpenseVoucher) CoralExpense.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                    ),
                    border = if (hasExpenseVoucher) androidx.compose.foundation.BorderStroke(1.dp, CoralExpense.copy(alpha = 0.5f)) else null
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.PriceCheck,
                                    contentDescription = null,
                                    tint = if (hasExpenseVoucher) CoralExpense else MaterialTheme.colorScheme.outline,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = "إرفاق سند صرف (مرتجع للزبون)",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "ما يُرجع للزبون من الإيداع ويُقيد بالسالب في التقارير",
                                        fontSize = 10.sp,
                                        color = MaterialTheme.colorScheme.outline
                                    )
                                }
                            }
                            Switch(
                                checked = hasExpenseVoucher,
                                onCheckedChange = {
                                    hasExpenseVoucher = it
                                    onPauseTimer()
                                }
                            )
                        }

                        AnimatedVisibility(visible = hasExpenseVoucher) {
                            Column(modifier = Modifier.padding(top = 10.dp)) {
                                OutlinedTextField(
                                    value = expenseAmountInput,
                                    onValueChange = {
                                        expenseAmountInput = it
                                        onPauseTimer()
                                    },
                                    label = { Text("المبلغ المرتجع للزبون (ر.ي)") },
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Number,
                                        imeAction = ImeAction.Next
                                    ),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Notes input
                OutlinedTextField(
                    value = notesInput,
                    onValueChange = {
                        notesInput = it
                        onPauseTimer()
                    },
                    label = { Text("ملاحظات إضافية (اختياري)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(20.dp))

                // Actions Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Auto Archive Button (Skip)
                    OutlinedButton(
                        onClick = onAutoArchive,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Archive, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("أرشفة بدون بيانات", fontSize = 12.sp)
                    }

                    // Save with Data Button
                    Button(
                        onClick = {
                            if (invoiceInput.isNotBlank()) {
                                invoiceChips.add(invoiceInput.trim())
                            }
                            val expAmt = expenseAmountInput.toDoubleOrNull() ?: 0.0
                            onSaveWithData(invoiceChips.toList(), hasExpenseVoucher, expAmt, notesInput)
                        },
                        modifier = Modifier
                            .weight(1.3f)
                            .testTag("save_deposit_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        )
                    ) {
                        Icon(imageVector = Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("حفظ وربط الإيداع", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
