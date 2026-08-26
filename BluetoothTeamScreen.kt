package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.bluetooth.BluetoothTeamState
import com.example.data.model.BluetoothTeamDevice
import com.example.ui.components.DeveloperSignatureBadge
import com.example.ui.theme.CoralExpense
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.GoldAccent

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BluetoothTeamScreen(
    bluetoothState: BluetoothTeamState,
    onToggleActive: (Boolean) -> Unit,
    onSetRole: (String) -> Unit,
    onSetDeviceName: (String) -> Unit,
    onSetPin: (String) -> Unit,
    onStartScan: () -> Unit,
    onConnectDevice: (BluetoothTeamDevice) -> Unit,
    onDisconnect: () -> Unit,
    onTriggerSync: () -> Unit,
    modifier: Modifier = Modifier
) {
    var networkMode by remember { mutableStateOf("BLUETOOTH") } // BLUETOOTH, LOCAL_WIFI, CLOUD
    var showPinDialog by remember { mutableStateOf(false) }
    var tempPin by remember(bluetoothState.securityPin) { mutableStateOf(bluetoothState.securityPin) }
    var deviceNameToEdit by remember(bluetoothState.deviceName) { mutableStateOf(bluetoothState.deviceName) }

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

                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "إدارة الشبكة والاتصالات 🌐",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "ربط أجهزة فريق العمل والمزامنة المباشرة للبيانات",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Connection Status Live Dot
                    Surface(
                        color = if (bluetoothState.isConnected) EmeraldMint.copy(alpha = 0.2f) else CoralExpense.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(if (bluetoothState.isConnected) EmeraldMint else CoralExpense)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (bluetoothState.isConnected) "متصل بنجاح 🟢" else "غير متصل 🔴",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (bluetoothState.isConnected) MaterialTheme.colorScheme.primary else CoralExpense
                            )
                        }
                    }
                }
            }

            // Step 1: Network Mode Selector
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "الخطوة 1: اختيار نمط الشبكة وقناة الاتصال",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.primary
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = networkMode == "BLUETOOTH",
                                onClick = { networkMode = "BLUETOOTH" },
                                label = { Text("بلوتوث (Team)", fontWeight = FontWeight.Bold) },
                                leadingIcon = { Icon(Icons.Default.Bluetooth, null, modifier = Modifier.size(16.dp)) },
                                modifier = Modifier.weight(1.2f)
                            )
                            FilterChip(
                                selected = networkMode == "LOCAL_WIFI",
                                onClick = { networkMode = "LOCAL_WIFI" },
                                label = { Text("واي فاي محلي") },
                                leadingIcon = { Icon(Icons.Default.Wifi, null, modifier = Modifier.size(16.dp)) },
                                modifier = Modifier.weight(1f)
                            )
                            FilterChip(
                                selected = networkMode == "CLOUD",
                                onClick = { networkMode = "CLOUD" },
                                label = { Text("سحابي") },
                                leadingIcon = { Icon(Icons.Default.CloudQueue, null, modifier = Modifier.size(16.dp)) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Step 2: Bluetooth Team Switch
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (bluetoothState.isTeamActive) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f) else MaterialTheme.colorScheme.surface
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.BluetoothConnected,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "الخطوة 2: تفعيل اتصال البلوتوث (Bluetooth Team)",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "إنشاء قناة اتصال مباشرة لنقل الإشعارات بدون إنترنت",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.outline
                                    )
                                }
                            }

                            Switch(
                                checked = bluetoothState.isTeamActive,
                                onCheckedChange = onToggleActive,
                                modifier = Modifier.testTag("bluetooth_team_switch")
                            )
                        }

                        if (bluetoothState.statusMessage.isNotBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Surface(
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "الحالة: ${bluetoothState.statusMessage}",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(8.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Step 3 & 4: Role, Device Name, and Security PIN
            if (bluetoothState.isTeamActive) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "الخطوة 3: تحديد نوع الجهاز وتسميته",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.primary
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            // Role Selection: Host vs Client
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterChip(
                                    selected = bluetoothState.role == "HOST",
                                    onClick = { onSetRole("HOST") },
                                    label = { Text("جهاز رئيسي / Host", fontWeight = FontWeight.Bold) },
                                    leadingIcon = { Icon(Icons.Default.Dns, null, modifier = Modifier.size(16.dp)) },
                                    modifier = Modifier.weight(1f)
                                )

                                FilterChip(
                                    selected = bluetoothState.role == "CLIENT",
                                    onClick = { onSetRole("CLIENT") },
                                    label = { Text("جهاز فرعي / Client", fontWeight = FontWeight.Bold) },
                                    leadingIcon = { Icon(Icons.Default.Smartphone, null, modifier = Modifier.size(16.dp)) },
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            // Device Name Input
                            OutlinedTextField(
                                value = deviceNameToEdit,
                                onValueChange = {
                                    deviceNameToEdit = it
                                    onSetDeviceName(it)
                                },
                                label = { Text("اسم هذا الجهاز للآخرين") },
                                leadingIcon = { Icon(Icons.Default.Badge, null) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Spacer(modifier = Modifier.height(14.dp))

                            HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)

                            Spacer(modifier = Modifier.height(10.dp))

                            // Step 4: Security PIN
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "الخطوة 4: رمز الاقتران الأمني (PIN)",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "رمز الأمان المشترك: ${bluetoothState.securityPin}",
                                        fontSize = 11.sp,
                                        color = GoldAccent,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                TextButton(onClick = { showPinDialog = true }) {
                                    Icon(Icons.Default.Pin, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("تغيير PIN")
                                }
                            }
                        }
                    }
                }

                // Step 5: Scanning & Available Devices
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "الخطوة 5: البحث والاتصال بالفريق",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "مسح الأجواء للبحث عن أجهزة التطبيق بنفس الـ PIN",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.outline
                                    )
                                }

                                Button(
                                    onClick = onStartScan,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                                ) {
                                    if (bluetoothState.isScanning) {
                                        CircularProgressIndicator(
                                            color = Color.White,
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp
                                        )
                                    } else {
                                        Icon(Icons.Default.Search, null, modifier = Modifier.size(16.dp))
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (bluetoothState.isScanning) "جاري البحث..." else "بحث عن الأجهزة")
                                }
                            }

                            if (bluetoothState.availableDevices.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = "الأجهزة المتاحة للربط:",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.outline
                                )
                                Spacer(modifier = Modifier.height(6.dp))

                                bluetoothState.availableDevices.forEach { dev ->
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(12.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    imageVector = if (dev.role == "HOST") Icons.Default.Dns else Icons.Default.Smartphone,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                                Spacer(modifier = Modifier.width(10.dp))
                                                Column {
                                                    Text(text = dev.deviceName, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                                    Text(
                                                        text = "الدور: ${if (dev.role == "HOST") "رئيسي (Host)" else "فرعي (Client)"} | إشارة RSSI: ${dev.rssi} dBm",
                                                        fontSize = 10.sp,
                                                        color = MaterialTheme.colorScheme.outline
                                                    )
                                                }
                                            }

                                            Button(
                                                onClick = { onConnectDevice(dev) },
                                                shape = RoundedCornerShape(8.dp),
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                                            ) {
                                                Text("اتصال 🔗", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Step 6: Connected Team & Instant Sync
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "الخطوة 6: الأجهزة المتصلة وفريق العمل",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.primary
                                )

                                if (bluetoothState.isConnected) {
                                    TextButton(onClick = onDisconnect) {
                                        Text("قطع الاتصال", color = CoralExpense, fontSize = 11.sp)
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            if (bluetoothState.teamDevices.isEmpty()) {
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "لا أجهزة متصلة بعد - قم بالبحث والاتصال بجهاز الإدارة أو الكاشير الفرعي أعلاه.",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.outline,
                                        modifier = Modifier.padding(12.dp),
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                    )
                                }
                            } else {
                                bluetoothState.teamDevices.forEach { dev ->
                                    Surface(
                                        color = EmeraldMint.copy(alpha = 0.1f),
                                        shape = RoundedCornerShape(12.dp),
                                        border = androidx.compose.foundation.BorderStroke(1.dp, EmeraldMint.copy(alpha = 0.5f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(12.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    imageVector = Icons.Default.CheckCircle,
                                                    contentDescription = null,
                                                    tint = EmeraldMint,
                                                    modifier = Modifier.size(24.dp)
                                                )
                                                Spacer(modifier = Modifier.width(10.dp))
                                                Column {
                                                    Text(text = dev.deviceName, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                                    Text(
                                                        text = "متصل بنجاح 🟢 | قناة GATT/RFCOMM نشطة | RSSI: ${dev.rssi} dBm",
                                                        fontSize = 10.sp,
                                                        color = MaterialTheme.colorScheme.primary
                                                    )
                                                }
                                            }

                                            FilledTonalButton(
                                                onClick = onTriggerSync,
                                                shape = RoundedCornerShape(8.dp),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                            ) {
                                                Icon(Icons.Default.Sync, null, modifier = Modifier.size(14.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("مزامنة فورية", fontSize = 11.sp)
                                            }
                                        }
                                    }
                                }
                            }

                            // Sync Audit Log
                            if (bluetoothState.syncLog.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = "سجل أحداث وحزم البلوتوث المباشرة:",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.outline
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(8.dp)) {
                                        bluetoothState.syncLog.take(6).forEach { logItem ->
                                            Text(
                                                text = logItem,
                                                fontSize = 10.sp,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.padding(vertical = 2.dp)
                                            )
                                        }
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

    // Change PIN Dialog
    if (showPinDialog) {
        AlertDialog(
            onDismissRequest = { showPinDialog = false },
            title = { Text("تغيير رمز الاقتران الأمني (PIN)") },
            text = {
                Column {
                    Text("يجب أن يتطابق نفس الرمز في جميع أجهزة الفريق للاتصال بنجاح:")
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = tempPin,
                        onValueChange = { tempPin = it },
                        label = { Text("رمز PIN (مثلاً: 1234)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (tempPin.isNotBlank()) {
                        onSetPin(tempPin.trim())
                    }
                    showPinDialog = false
                }) {
                    Text("حفظ الرمز")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPinDialog = false }) {
                    Text("إلغاء")
                }
            }
        )
    }
}
