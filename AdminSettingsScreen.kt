package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.model.ExchangeRateEntity
import com.example.data.model.MonitoredContactEntity
import com.example.data.model.UserEntity
import com.example.ui.components.DeveloperSignatureBadge
import com.example.ui.theme.CoralExpense
import com.example.ui.theme.GoldAccent

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminSettingsScreen(
    currentUser: UserEntity,
    allUsers: List<UserEntity>,
    exchangeRates: List<ExchangeRateEntity>,
    contacts: List<MonitoredContactEntity>,
    onAddUser: (String, String, Boolean, Boolean, Boolean, Boolean, Boolean, Boolean, Boolean, Boolean, Boolean) -> Unit,
    onUpdateUser: (UserEntity) -> Unit,
    onChangeUserPassword: (Long, String) -> Unit,
    onDeleteUser: (UserEntity) -> Unit,
    onUpdateRate: (String, Double) -> Unit,
    onAddContact: (String, String, String) -> Unit,
    onUpdateContact: (MonitoredContactEntity) -> Unit,
    onDeleteContact: (MonitoredContactEntity) -> Unit,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedSection by remember { mutableStateOf("USERS") } // USERS, RATES, CONTACTS, PERMISSIONS

    var showAddUserDialog by remember { mutableStateOf(false) }
    var userToEditPermissions by remember { mutableStateOf<UserEntity?>(null) }
    var userToChangePass by remember { mutableStateOf<UserEntity?>(null) }
    var showAddContactDialog by remember { mutableStateOf(false) }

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
                            text = "لوحة التحكم والإعدادات ⚙️",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "المستخدم: ${currentUser.username} (${if (currentUser.isAdmin) "مسؤول النظام" else "كاشير"})",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    OutlinedButton(
                        onClick = onLogout,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CoralExpense),
                        modifier = Modifier.testTag("logout_button")
                    ) {
                        Icon(Icons.Default.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("تسجيل خروج", fontSize = 12.sp)
                    }
                }
            }

            // Section Selector Chips
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = selectedSection == "USERS",
                        onClick = { selectedSection = "USERS" },
                        label = { Text("المستخدمين", fontWeight = FontWeight.Bold, fontSize = 11.sp) },
                        leadingIcon = { Icon(Icons.Default.People, null, modifier = Modifier.size(14.dp)) },
                        modifier = Modifier.weight(1.1f)
                    )
                    FilterChip(
                        selected = selectedSection == "RATES",
                        onClick = { selectedSection = "RATES" },
                        label = { Text("أسعار الصرف", fontWeight = FontWeight.Bold, fontSize = 11.sp) },
                        leadingIcon = { Icon(Icons.Default.CurrencyExchange, null, modifier = Modifier.size(14.dp)) },
                        modifier = Modifier.weight(1.2f)
                    )
                    FilterChip(
                        selected = selectedSection == "CONTACTS",
                        onClick = { selectedSection = "CONTACTS" },
                        label = { Text("جهات المراقبة", fontWeight = FontWeight.Bold, fontSize = 11.sp) },
                        leadingIcon = { Icon(Icons.Default.ContactPhone, null, modifier = Modifier.size(14.dp)) },
                        modifier = Modifier.weight(1.2f)
                    )
                }
            }

            // SECTION 1: USERS & PERMISSIONS
            if (selectedSection == "USERS") {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "إدارة المستخدمين وصلاحيات الصناديق",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.primary
                        )

                        if (currentUser.isAdmin || currentUser.canManageUsers) {
                            Button(
                                onClick = { showAddUserDialog = true },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                            ) {
                                Icon(Icons.Default.PersonAdd, null, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("إضافة مستخدم", fontSize = 11.sp)
                            }
                        }
                    }
                }

                items(allUsers, key = { "user_${it.id}" }) { user ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Surface(
                                        color = if (user.isAdmin) GoldAccent.copy(alpha = 0.2f) else MaterialTheme.colorScheme.primaryContainer,
                                        shape = CircleShape,
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = if (user.isAdmin) Icons.Default.AdminPanelSettings else Icons.Default.Person,
                                                contentDescription = null,
                                                tint = if (user.isAdmin) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(text = user.username, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                        Text(
                                            text = if (user.isAdmin) "مسؤول كامل الصلاحيات" else "كاشير / مستخدم صندوق",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.outline
                                        )
                                    }
                                }

                                if (currentUser.isAdmin || currentUser.canManageUsers) {
                                    Row {
                                        IconButton(onClick = { userToChangePass = user }) {
                                            Icon(Icons.Default.Key, contentDescription = "تغيير كلمة المرور", tint = GoldAccent)
                                        }
                                        IconButton(onClick = { userToEditPermissions = user }) {
                                            Icon(Icons.Default.Security, contentDescription = "تعديل الصلاحيات", tint = MaterialTheme.colorScheme.primary)
                                        }
                                        if (user.username != "الإدارة") {
                                            IconButton(onClick = { onDeleteUser(user) }) {
                                                Icon(Icons.Default.DeleteOutline, contentDescription = "حذف", tint = CoralExpense)
                                            }
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            // Badges of enabled permissions
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (user.canPost) PermissionBadge("ترحيل")
                                if (user.canEdit) PermissionBadge("تعديل")
                                if (user.canDelete) PermissionBadge("حذف")
                                if (user.canTransferDeposit) PermissionBadge("نقل صناديق")
                                if (user.canViewAllBoxes) PermissionBadge("كافة الصناديق")
                            }
                        }
                    }
                }
            }

            // SECTION 2: EXCHANGE RATES
            if (selectedSection == "RATES") {
                item {
                    Text(
                        text = "أسعار الصرف المعتمدة (العملة الأساسية: ريال يمني ر.ي)",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                items(exchangeRates, key = { it.currencyCode }) { rate ->
                    ExchangeRateEditCard(
                        rate = rate,
                        canEdit = currentUser.isAdmin || currentUser.canManageExchangeRates,
                        onSaveRate = { newRate -> onUpdateRate(rate.currencyCode, newRate) }
                    )
                }
            }

            // SECTION 3: MONITORED CONTACTS & BANKS
            if (selectedSection == "CONTACTS") {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "جهات الاتصال والبنوك المراقبة للرسائل النصية",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.primary
                        )

                        if (currentUser.isAdmin || currentUser.canManageContacts) {
                            Button(
                                onClick = { showAddContactDialog = true },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                            ) {
                                Icon(Icons.Default.Add, null, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("إضافة جهة/بنك", fontSize = 11.sp)
                            }
                        }
                    }
                }

                items(contacts, key = { "contact_${it.id}" }) { contact ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.AccountBalance,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(text = contact.name, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    Text(
                                        text = "المعرف/الرقم: ${contact.phoneNumberOrSender}",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.outline
                                    )
                                }
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Switch(
                                    checked = contact.isEnabled,
                                    onCheckedChange = { onUpdateContact(contact.copy(isEnabled = it)) },
                                    enabled = currentUser.isAdmin || currentUser.canManageContacts
                                )
                                if (currentUser.isAdmin || currentUser.canManageContacts) {
                                    IconButton(onClick = { onDeleteContact(contact) }) {
                                        Icon(Icons.Default.DeleteOutline, contentDescription = "حذف", tint = CoralExpense)
                                    }
                                }
                            }
                        }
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

    // Dialog: Add User
    if (showAddUserDialog) {
        AddUserDialog(
            onDismiss = { showAddUserDialog = false },
            onConfirm = { u, p, adm, mu, mc, me, cd, cp, ce, ctd, cva ->
                onAddUser(u, p, adm, mu, mc, me, cd, cp, ce, ctd, cva)
                showAddUserDialog = false
            }
        )
    }

    // Dialog: Edit User Permissions
    userToEditPermissions?.let { user ->
        EditUserPermissionsDialog(
            user = user,
            onDismiss = { userToEditPermissions = null },
            onSave = { updated ->
                onUpdateUser(updated)
                userToEditPermissions = null
            }
        )
    }

    // Dialog: Change Password
    userToChangePass?.let { user ->
        ChangePasswordDialog(
            user = user,
            onDismiss = { userToChangePass = null },
            onConfirm = { newPass ->
                onChangeUserPassword(user.id, newPass)
                userToChangePass = null
            }
        )
    }

    // Dialog: Add Contact
    if (showAddContactDialog) {
        AddMonitoredContactDialog(
            onDismiss = { showAddContactDialog = false },
            onConfirm = { name, number, notes ->
                onAddContact(name, number, notes)
                showAddContactDialog = false
            }
        )
    }
}

@Composable
fun PermissionBadge(text: String) {
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
        shape = RoundedCornerShape(6.dp)
    ) {
        Text(
            text = text,
            fontSize = 9.5.sp,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@Composable
fun ExchangeRateEditCard(
    rate: ExchangeRateEntity,
    canEdit: Boolean,
    onSaveRate: (Double) -> Unit
) {
    var rateInput by remember(rate.rateToYer) { mutableStateOf(rate.rateToYer.toString()) }
    var isEditing by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "${rate.currencyNameArabic} (${rate.currencySymbol})",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
                Text(
                    text = "1 ${rate.currencySymbol} = ${rate.rateToYer} ر.ي",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            if (rate.currencyCode != "YER" && canEdit) {
                if (isEditing) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = rateInput,
                            onValueChange = { rateInput = it },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.width(100.dp)
                        )
                        IconButton(onClick = {
                            val parsed = rateInput.toDoubleOrNull()
                            if (parsed != null && parsed > 0) {
                                onSaveRate(parsed)
                                isEditing = false
                            }
                        }) {
                            Icon(Icons.Default.Check, contentDescription = "حفظ", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                } else {
                    OutlinedButton(
                        onClick = { isEditing = true },
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("تعديل السعر", fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun EditUserPermissionsDialog(
    user: UserEntity,
    onDismiss: () -> Unit,
    onSave: (UserEntity) -> Unit
) {
    var canManageUsers by remember { mutableStateOf(user.canManageUsers) }
    var canManageContacts by remember { mutableStateOf(user.canManageContacts) }
    var canManageExchangeRates by remember { mutableStateOf(user.canManageExchangeRates) }
    var canDelete by remember { mutableStateOf(user.canDelete) }
    var canPost by remember { mutableStateOf(user.canPost) }
    var canEdit by remember { mutableStateOf(user.canEdit) }
    var canTransferDeposit by remember { mutableStateOf(user.canTransferDeposit) }
    var canViewAllBoxes by remember { mutableStateOf(user.canViewAllBoxes) }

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
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "صلاحيات المستخدم: ${user.username}",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                Spacer(modifier = Modifier.height(14.dp))

                PermissionToggleRow("إدارة المستخدمين وحذفهم", canManageUsers) { canManageUsers = it }
                PermissionToggleRow("جهات الاتصال والبنوك المراقبة", canManageContacts) { canManageContacts = it }
                PermissionToggleRow("تعديل أسعار الصرف", canManageExchangeRates) { canManageExchangeRates = it }
                PermissionToggleRow("صلاحية الحذف", canDelete) { canDelete = it }
                PermissionToggleRow("صلاحية الترحيل (Posting)", canPost) { canPost = it }
                PermissionToggleRow("صلاحية التعديل", canEdit) { canEdit = it }
                PermissionToggleRow("تعديل الإيداع من صندوق لآخر", canTransferDeposit) { canTransferDeposit = it }
                PermissionToggleRow("استعراض كافة الصناديق", canViewAllBoxes) { canViewAllBoxes = it }

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                        Text("إلغاء")
                    }
                    Button(
                        onClick = {
                            val updated = user.copy(
                                canManageUsers = canManageUsers,
                                canManageContacts = canManageContacts,
                                canManageExchangeRates = canManageExchangeRates,
                                canDelete = canDelete,
                                canPost = canPost,
                                canEdit = canEdit,
                                canTransferDeposit = canTransferDeposit,
                                canViewAllBoxes = canViewAllBoxes
                            )
                            onSave(updated)
                        },
                        modifier = Modifier.weight(1.2f),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Text("حفظ الصلاحيات", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun PermissionToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.scale(0.8f)
        )
    }
}

fun Modifier.scale(scale: Float): Modifier = this.then(Modifier.size((48 * scale).dp, (28 * scale).dp))

@Composable
fun AddUserDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String, Boolean, Boolean, Boolean, Boolean, Boolean, Boolean, Boolean, Boolean, Boolean) -> Unit
) {
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var isAdmin by remember { mutableStateOf(false) }

    var canManageUsers by remember { mutableStateOf(false) }
    var canManageContacts by remember { mutableStateOf(true) }
    var canManageExchangeRates by remember { mutableStateOf(false) }
    var canDelete by remember { mutableStateOf(false) }
    var canPost by remember { mutableStateOf(true) }
    var canEdit by remember { mutableStateOf(true) }
    var canTransferDeposit by remember { mutableStateOf(false) }
    var canViewAllBoxes by remember { mutableStateOf(false) }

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
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "إضافة مستخدم جديد",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                Spacer(modifier = Modifier.height(14.dp))

                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it },
                    label = { Text("اسم المستخدم (مثلاً: كاشير 2)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("كلمة المرور") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("حساب إدارة رئيسي", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Switch(checked = isAdmin, onCheckedChange = {
                        isAdmin = it
                        if (it) {
                            canManageUsers = true
                            canManageContacts = true
                            canManageExchangeRates = true
                            canDelete = true
                            canPost = true
                            canEdit = true
                            canTransferDeposit = true
                            canViewAllBoxes = true
                        }
                    })
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                        Text("إلغاء")
                    }
                    Button(
                        onClick = {
                            if (username.isNotBlank() && password.isNotBlank()) {
                                onConfirm(
                                    username.trim(),
                                    password.trim(),
                                    isAdmin,
                                    canManageUsers,
                                    canManageContacts,
                                    canManageExchangeRates,
                                    canDelete,
                                    canPost,
                                    canEdit,
                                    canTransferDeposit,
                                    canViewAllBoxes
                                )
                            }
                        },
                        modifier = Modifier.weight(1.2f),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Text("إضافة", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun ChangePasswordDialog(
    user: UserEntity,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var newPassword by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "تغيير كلمة المرور: ${user.username}",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.primary
                )

                Spacer(modifier = Modifier.height(14.dp))

                OutlinedTextField(
                    value = newPassword,
                    onValueChange = { newPassword = it },
                    label = { Text("كلمة المرور الجديدة") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                        Text("إلغاء")
                    }
                    Button(
                        onClick = {
                            if (newPassword.isNotBlank()) {
                                onConfirm(newPassword.trim())
                            }
                        },
                        modifier = Modifier.weight(1.2f),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Text("حفظ", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun AddMonitoredContactDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var numberOrSender by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "إضافة جهة / بنك للمراقبة 🏦",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                Spacer(modifier = Modifier.height(14.dp))

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("اسم البنك أو الجهة (مثلاً: بنك الكريمي)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = numberOrSender,
                    onValueChange = { numberOrSender = it },
                    label = { Text("رقم الهاتف أو المعرف (مثلاً: Kuraimi أو 777123456)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("ملاحظات") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                        Text("إلغاء")
                    }
                    Button(
                        onClick = {
                            if (name.isNotBlank() && numberOrSender.isNotBlank()) {
                                onConfirm(name.trim(), numberOrSender.trim(), notes.trim())
                            }
                        },
                        modifier = Modifier.weight(1.2f),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Text("إضافة وحفظ", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
