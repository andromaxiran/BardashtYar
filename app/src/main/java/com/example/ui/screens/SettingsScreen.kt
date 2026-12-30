package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.AuditLogEntity
import com.example.data.local.entity.ProjectEntity
import com.example.data.prefs.UserRole
import com.example.data.prefs.UserSettingsState
import com.example.ui.components.BardashtYarTopBar
import com.example.ui.components.DropdownSelectorField
import com.example.ui.components.SectionCard
import com.example.ui.theme.GasGreenPrimary
import com.example.ui.theme.GasNavySecondary
import com.example.util.ShamsiDateUtils

@Composable
fun SettingsScreen(
    settings: UserSettingsState,
    activeProject: ProjectEntity?,
    auditLogs: List<AuditLogEntity>,
    onUpdateProfile: (String, String, UserRole) -> Unit,
    onSetPinLock: (Boolean, String?) -> Unit,
    onSetBiometric: (Boolean) -> Unit,
    onSetOwnerPrivacy: (Boolean) -> Unit,
    onSetPersianDigitsExcel: (Boolean) -> Unit,
    onSetAutoSaveSketch: (Boolean) -> Unit,
    onExportBackup: (Uri, String?) -> Unit,
    onRestoreBackup: (Uri, String?) -> Unit,
    onBack: () -> Unit
) {
    var surveyorName by remember(settings.surveyorName) { mutableStateOf(settings.surveyorName) }
    var companyName by remember(settings.companyName) { mutableStateOf(settings.companyName) }
    var selectedRole by remember(settings.userRole) { mutableStateOf(settings.userRole) }

    var showPinDialog by remember { mutableStateOf(false) }
    var showBackupPassDialog by remember { mutableStateOf(false) }
    var showRestorePassDialog by remember { mutableStateOf(false) }
    var pendingBackupPassword by remember { mutableStateOf<String?>(null) }
    var pendingRestoreUri by remember { mutableStateOf<Uri?>(null) }
    var showAuditLogs by remember { mutableStateOf(false) }

    val backupCreateLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            onExportBackup(uri, pendingBackupPassword)
        }
    }

    val backupOpenLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            pendingRestoreUri = uri
            showRestorePassDialog = true
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            BardashtYarTopBar(
                title = "تنظیمات، امنیت و پشتیبان‌گیری",
                activeProject = activeProject,
                onBack = onBack
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Profile & Role
            item {
                SectionCard {
                    Text("پروفایل برداشتکار و نقش کاربری", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        value = surveyorName,
                        onValueChange = { surveyorName = it },
                        label = { Text("نام کاربر / برداشتکار") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = companyName,
                        onValueChange = { companyName = it },
                        label = { Text("شرکت پیمانکار / مهندسی") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    DropdownSelectorField(
                        label = "نقش کاربری (سطح دسترسی)",
                        selectedValue = selectedRole.persianTitle,
                        options = UserRole.entries.map { it.persianTitle },
                        onSelected = { title ->
                            selectedRole = UserRole.entries.first { it.persianTitle == title }
                        }
                    )
                    Button(
                        onClick = { onUpdateProfile(surveyorName, companyName, selectedRole) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("ذخیره مشخصات و نقش کاربری")
                    }
                }
            }

            // Security & Privacy
            item {
                SectionCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Lock, contentDescription = null, tint = GasNavySecondary)
                        Spacer(Modifier.width(8.dp))
                        Text("امنیت و حفاظت از داده‌ها", style = MaterialTheme.typography.titleMedium)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("قفل برنامه با کد PIN", style = MaterialTheme.typography.bodyLarge)
                            Text("درخواست کد امنیتی هنگام ورود به اپلیکیشن", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = settings.appLockEnabled,
                            onCheckedChange = { enabled ->
                                if (enabled) showPinDialog = true else onSetPinLock(false, null)
                            }
                        )
                    }

                    if (settings.appLockEnabled) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("بازگشایی با اثر انگشت / قفل دستگاه", style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = settings.biometricEnabled, onCheckedChange = onSetBiometric)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("حریم خصوصی اطلاعات مالکین", style = MaterialTheme.typography.bodyLarge)
                            Text("نمایش نام و تلفن مالکین علمک فقط با مجوز نقش یا رمز PIN", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = settings.ownerPrivacyMode, onCheckedChange = onSetOwnerPrivacy)
                    }
                }
            }

            // Export & Sketch Settings
            item {
                SectionCard {
                    Text("تنظیمات کروکی و خروجی Excel", style = MaterialTheme.typography.titleMedium)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("استفاده از اعداد فارسی در خروجی Excel", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = settings.persianDigitsInExcel, onCheckedChange = onSetPersianDigitsExcel)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("ذخیره خودکار کروکی دیجیتال حین رسم", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = settings.autoSaveSketch, onCheckedChange = onSetAutoSaveSketch)
                    }
                }
            }

            // Backup & Restore
            item {
                SectionCard {
                    Text("پشتیبان‌گیری و بازیابی آفلاین", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "تمامی پروژه‌ها، خطوط لوله، جوش‌ها، علمک‌ها و کروکی‌ها به‌صورت فایل استاندارد و با قابلیت رمزگذاری AES-256 ذخیره و بازیابی می‌شوند.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = { showBackupPassDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = GasGreenPrimary),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Backup, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("تهیه نسخه پشتیبان (Backup)")
                    }
                    OutlinedButton(
                        onClick = { backupOpenLauncher.launch(arrayOf("*/*")) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Restore, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("بازیابی اطلاعات از فایل پشتیبان (Restore)")
                    }
                }
            }

            // Audit Log Toggle
            item {
                OutlinedButton(
                    onClick = { showAuditLogs = !showAuditLogs },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.History, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (showAuditLogs) "بستن سابقه تغییرات (${auditLogs.size})" else "مشاهده سابقه تغییرات سامانه (${auditLogs.size})")
                }
            }

            if (showAuditLogs) {
                items(auditLogs.take(40), key = { it.id }) { log ->
                    SectionCard {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${log.actionType} ${log.entityType}", style = MaterialTheme.typography.titleSmall, color = GasNavySecondary)
                            Text(log.timestampShamsi, style = MaterialTheme.typography.labelSmall)
                        }
                        Text(log.entitySummary, style = MaterialTheme.typography.bodySmall)
                        Text("توسط: ${log.actorName} (${log.actorRole})", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }

    if (showPinDialog) {
        var pin by remember { mutableStateOf("") }
        var err by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showPinDialog = false },
            title = { Text("تنظیم کد PIN امنیتی") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("یک رمز عددی حداقل ۴ رقمی وارد نمایید.")
                    OutlinedTextField(
                        value = pin,
                        onValueChange = { pin = it },
                        label = { Text("کد PIN") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (err != null) Text(err!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (pin.length < 4) {
                        err = "کد PIN باید حداقل ۴ رقم باشد."
                        return@Button
                    }
                    onSetPinLock(true, pin)
                    showPinDialog = false
                }) { Text("فعال‌سازی قفل") }
            },
            dismissButton = { TextButton(onClick = { showPinDialog = false }) { Text("انصراف") } }
        )
    }

    if (showBackupPassDialog) {
        var pwd by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showBackupPassDialog = false },
            title = { Text("رمزگذاری نسخه پشتیبان (اختیاری)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("در صورت تمایل یک رمز عبور برای رمزگذاری AES-256 فایل پشتیبان وارد کنید، یا برای پشتیبان عادی فیلد را خالی بگذارید.")
                    OutlinedTextField(
                        value = pwd,
                        onValueChange = { pwd = it },
                        label = { Text("رمز عبور پشتیبان (اختیاری)") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    pendingBackupPassword = pwd.ifBlank { null }
                    showBackupPassDialog = false
                    val dateStr = ShamsiDateUtils.todayShamsiIso().replace("/", "-")
                    backupCreateLauncher.launch("BardashtYar_Backup_$dateStr.json")
                }) { Text("ادامه و انتخاب محل ذخیره") }
            },
            dismissButton = { TextButton(onClick = { showBackupPassDialog = false }) { Text("انصراف") } }
        )
    }

    if (showRestorePassDialog && pendingRestoreUri != null) {
        var pwd by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showRestorePassDialog = false },
            title = { Text("بازیابی فایل پشتیبان") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("اگر فایل پشتیبان رمزگذاری شده است، رمز عبور آن را وارد کنید. در غیر این صورت خالی بگذارید.")
                    OutlinedTextField(
                        value = pwd,
                        onValueChange = { pwd = it },
                        label = { Text("رمز عبور (در صورت رمزگذاری)") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val uri = pendingRestoreUri!!
                    showRestorePassDialog = false
                    onRestoreBackup(uri, pwd.ifBlank { null })
                }) { Text("شروع بازیابی") }
            },
            dismissButton = { TextButton(onClick = { showRestorePassDialog = false }) { Text("انصراف") } }
        )
    }
}
