package com.example.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.model.ExchangeRateEntity
import com.example.data.model.MonitoredContactEntity

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManualTransactionDialog(
    rates: List<ExchangeRateEntity>,
    contacts: List<MonitoredContactEntity>,
    onDismiss: () -> Unit,
    onConfirm: (type: String, amount: Double, currency: String, source: String, invoices: String, expenseAmt: Double, notes: String) -> Unit
) {
    var type by remember { mutableStateOf("DEPOSIT") } // DEPOSIT or EXPENSE_VOUCHER
    var amountInput by remember { mutableStateOf("") }
    var selectedCurrency by remember { mutableStateOf("YER") }
    var selectedSource by remember { mutableStateOf(contacts.firstOrNull()?.name ?: "إيداع يدوي") }
    var customSourceInput by remember { mutableStateOf("") }
    var invoiceNumbers by remember { mutableStateOf("") }
    var hasExpenseVoucher by remember { mutableStateOf(false) }
    var expenseAmountInput by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    var isCurrencyDropdownExpanded by remember { mutableStateOf(false) }
    var isSourceDropdownExpanded by remember { mutableStateOf(false) }

    val scrollState = rememberScrollState()

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(scrollState)
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "إضافة قيد مالي يدوي",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Type selector: إيداع أو سند صرف
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = type == "DEPOSIT",
                        onClick = { type = "DEPOSIT" },
                        label = { Text("إيداع مالي (موجب)", fontWeight = FontWeight.Bold) },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = type == "EXPENSE_VOUCHER",
                        onClick = { type = "EXPENSE_VOUCHER" },
                        label = { Text("سند صرف (سالب)", fontWeight = FontWeight.Bold) },
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Amount & Currency Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = amountInput,
                        onValueChange = { amountInput = it },
                        label = { Text("المبلغ") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1.4f)
                    )

                    ExposedDropdownMenuBox(
                        expanded = isCurrencyDropdownExpanded,
                        onExpandedChange = { isCurrencyDropdownExpanded = !isCurrencyDropdownExpanded },
                        modifier = Modifier.weight(1f)
                    ) {
                        OutlinedTextField(
                            value = when (selectedCurrency) {
                                "SAR" -> "ر.س"
                                "USD" -> "$"
                                else -> "ر.ي"
                            },
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("العملة") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = isCurrencyDropdownExpanded) },
                            colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
                            modifier = Modifier.menuAnchor()
                        )
                        ExposedDropdownMenu(
                            expanded = isCurrencyDropdownExpanded,
                            onDismissRequest = { isCurrencyDropdownExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("ريال يمني (ر.ي)") },
                                onClick = {
                                    selectedCurrency = "YER"
                                    isCurrencyDropdownExpanded = false
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("ريال سعودي (ر.س)") },
                                onClick = {
                                    selectedCurrency = "SAR"
                                    isCurrencyDropdownExpanded = false
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("دولار أمريكي ($)") },
                                onClick = {
                                    selectedCurrency = "USD"
                                    isCurrencyDropdownExpanded = false
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Source selector
                ExposedDropdownMenuBox(
                    expanded = isSourceDropdownExpanded,
                    onExpandedChange = { isSourceDropdownExpanded = !isSourceDropdownExpanded },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = selectedSource,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("الجهة / البنك / المحفظة") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = isSourceDropdownExpanded) },
                        colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
                        modifier = Modifier.menuAnchor().fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = isSourceDropdownExpanded,
                        onDismissRequest = { isSourceDropdownExpanded = false }
                    ) {
                        contacts.forEach { c ->
                            DropdownMenuItem(
                                text = { Text(c.name) },
                                onClick = {
                                    selectedSource = c.name
                                    isSourceDropdownExpanded = false
                                }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("جهة أخرى...") },
                            onClick = {
                                selectedSource = "أخرى"
                                isSourceDropdownExpanded = false
                            }
                        )
                    }
                }

                if (selectedSource == "أخرى") {
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = customSourceInput,
                        onValueChange = { customSourceInput = it },
                        label = { Text("اسم الجهة المخصصة") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Invoice Numbers
                OutlinedTextField(
                    value = invoiceNumbers,
                    onValueChange = { invoiceNumbers = it },
                    label = { Text("أرقام الفواتير (مثال: INV-101, INV-102)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (type == "DEPOSIT") {
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "إرفاق سند صرف (مرتجع للزبون)",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Switch(checked = hasExpenseVoucher, onCheckedChange = { hasExpenseVoucher = it })
                    }

                    if (hasExpenseVoucher) {
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = expenseAmountInput,
                            onValueChange = { expenseAmountInput = it },
                            label = { Text("مبلغ سند الصرف (ر.ي)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("ملاحظات") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(20.dp))

                // Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp)) {
                        Text("إلغاء")
                    }
                    Button(
                        onClick = {
                            val amt = amountInput.toDoubleOrNull() ?: 0.0
                            val expAmt = if (hasExpenseVoucher) expenseAmountInput.toDoubleOrNull() ?: 0.0 else 0.0
                            val finalSource = if (selectedSource == "أخرى") customSourceInput.ifBlank { "إدخال يدوي" } else selectedSource
                            if (amt > 0) {
                                onConfirm(type, amt, selectedCurrency, finalSource, invoiceNumbers, expAmt, notes)
                            }
                        },
                        modifier = Modifier.weight(1.2f),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Text("حفظ القيد", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
