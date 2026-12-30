package com.example.ui.screens

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Engineering
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.ProjectEntity
import com.example.data.local.entity.WeldEntity
import com.example.data.local.entity.WelderEntity
import com.example.ui.components.BardashtYarTopBar
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.NoActiveProjectBanner
import com.example.ui.components.ShamsiDateField
import com.example.ui.components.StatusChip
import com.example.ui.theme.GasDangerRed
import com.example.ui.theme.GasGreenPrimary
import com.example.ui.theme.GasNavySecondary
import com.example.util.ShamsiDateUtils

@Composable
fun WeldersScreen(
    activeProject: ProjectEntity?,
    welders: List<WelderEntity>,
    welds: List<WeldEntity>,
    onSaveWelder: (WelderEntity, () -> Unit) -> Unit,
    onDeleteWelder: (WelderEntity) -> Unit,
    onGoToProjects: () -> Unit,
    onBack: () -> Unit
) {
    var editingItem by remember { mutableStateOf<WelderEntity?>(null) }
    var deletingItem by remember { mutableStateOf<WelderEntity?>(null) }
    var historyWelder by remember { mutableStateOf<WelderEntity?>(null) }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            BardashtYarTopBar(
                title = "مدیریت جوشکاران و سوابق",
                activeProject = activeProject,
                onBack = onBack
            )
        },
        floatingActionButton = {
            if (activeProject != null) {
                ExtendedFloatingActionButton(
                    onClick = {
                        editingItem = WelderEntity(
                            projectId = activeProject.id,
                            fullName = "",
                            welderCode = "WLD-${welders.size + 1}",
                            certificateNumber = "",
                            specialty = "پلی‌اتیلن و فولادی",
                            allowedMethods = "الکتروفیوژن، بات‌فیوژن",
                            allowedDiameters = "25 تا 250 mm",
                            certExpiryShamsi = "",
                            contractorCompany = activeProject.contractorCompany,
                            phoneNumber = ""
                        )
                    },
                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
                    text = { Text("ثبت جوشکار") },
                    containerColor = GasGreenPrimary,
                    contentColor = Color.White
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (activeProject == null) {
                NoActiveProjectBanner(onGoToProjects)
            } else if (welders.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Default.Engineering, contentDescription = null, tint = GasNavySecondary, modifier = Modifier.height(64.dp))
                    Spacer(Modifier.height(12.dp))
                    Text("هنوز جوشکاری ثبت نشده است", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "با ثبت جوشکاران، آمار جوش‌های ثبت‌شده، تأییدشده و مردود هر جوشکار به‌صورت خودکار محاسبه می‌شود.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 90.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(welders, key = { it.id }) { wr ->
                        val wrWelds = welds.filter { it.welderCode == wr.welderCode || it.welderId == wr.id }
                        val approved = wrWelds.count { it.status == "تأییدشده" }
                        val rejected = wrWelds.count { it.status == "مردود" }

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { historyWelder = wr },
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        StatusChip(wr.welderCode, GasNavySecondary)
                                        StatusChip("جوش: ${ShamsiDateUtils.toPersianDigits(wrWelds.size.toString())}", GasGreenPrimary)
                                    }
                                    Row {
                                        IconButton(onClick = { editingItem = wr }) {
                                            Icon(Icons.Default.Edit, contentDescription = "ویرایش جوشکار")
                                        }
                                        IconButton(onClick = { deletingItem = wr }) {
                                            Icon(Icons.Default.Delete, contentDescription = "حذف جوشکار", tint = GasDangerRed)
                                        }
                                    }
                                }
                                Text(wr.fullName, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "گواهینامه: ${wr.certificateNumber.ifBlank { "—" }} (اعتبار: ${wr.certExpiryShamsi.ifBlank { "—" }}) | تخصص: ${wr.specialty}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text(
                                    text = "تأییدشده: ${ShamsiDateUtils.toPersianDigits(approved.toString())}  |  مردود: ${ShamsiDateUtils.toPersianDigits(rejected.toString())}  (برای مشاهده سابقه لمس کنید)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (rejected > 0) GasDangerRed else GasGreenPrimary
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    editingItem?.let { initial ->
        WelderFormDialog(
            initial = initial,
            onDismiss = { editingItem = null },
            onSave = { saved -> onSaveWelder(saved) { editingItem = null } }
        )
    }

    deletingItem?.let { target ->
        ConfirmDeleteDialog(
            title = "حذف جوشکار",
            message = "آیا از حذف جوشکار «${target.fullName}» اطمینان دارید؟",
            onConfirm = {
                onDeleteWelder(target)
                deletingItem = null
            },
            onDismiss = { deletingItem = null }
        )
    }

    historyWelder?.let { wr ->
        val wrWelds = welds.filter { it.welderCode == wr.welderCode || it.welderId == wr.id }
        AlertDialog(
            onDismissRequest = { historyWelder = null },
            title = { Text("سابقه جوشکاری: ${wr.fullName}") },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("کد: ${wr.welderCode} | گواهینامه: ${wr.certificateNumber} | پیمانکار: ${wr.contractorCompany}", style = MaterialTheme.typography.bodySmall)
                    HorizontalDivider()
                    if (wrWelds.isEmpty()) {
                        Text("هنوز جوشی به نام این جوشکار ثبت نشده است.", style = MaterialTheme.typography.bodyMedium)
                    } else {
                        wrWelds.forEach { w ->
                            Text(
                                "• جوش ${w.weldNumber} (${w.diameter}) — ${w.weldDateShamsi} — وضعیت: ${w.status} (${w.testResult})",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { historyWelder = null }) { Text("بستن") }
            }
        )
    }
}

@Composable
private fun WelderFormDialog(
    initial: WelderEntity,
    onDismiss: () -> Unit,
    onSave: (WelderEntity) -> Unit
) {
    var fullName by remember { mutableStateOf(initial.fullName) }
    var welderCode by remember { mutableStateOf(initial.welderCode) }
    var certificateNumber by remember { mutableStateOf(initial.certificateNumber) }
    var specialty by remember { mutableStateOf(initial.specialty) }
    var allowedMethods by remember { mutableStateOf(initial.allowedMethods) }
    var allowedDiameters by remember { mutableStateOf(initial.allowedDiameters) }
    var certExpiry by remember { mutableStateOf(initial.certExpiryShamsi) }
    var contractorCompany by remember { mutableStateOf(initial.contractorCompany) }
    var phoneNumber by remember { mutableStateOf(initial.phoneNumber) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id == 0L) "ثبت جوشکار جدید" else "ویرایش مشخصات جوشکار") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("نام و نام خانوادگی *") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = welderCode, onValueChange = { welderCode = it }, label = { Text("کد جوشکار *") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = certificateNumber, onValueChange = { certificateNumber = it }, label = { Text("شماره گواهینامه") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = specialty, onValueChange = { specialty = it }, label = { Text("نوع تخصص") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = allowedMethods, onValueChange = { allowedMethods = it }, label = { Text("روش جوشکاری مجاز") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = allowedDiameters, onValueChange = { allowedDiameters = it }, label = { Text("قطرهای مجاز") }, modifier = Modifier.fillMaxWidth())
                ShamsiDateField("تاریخ اعتبار گواهینامه", certExpiry, { certExpiry = it })
                OutlinedTextField(value = contractorCompany, onValueChange = { contractorCompany = it }, label = { Text("شرکت پیمانکار") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = phoneNumber,
                    onValueChange = { phoneNumber = it },
                    label = { Text("شماره تماس") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth()
                )
                if (errorMsg != null) Text(errorMsg!!, color = GasDangerRed, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            Button(onClick = {
                if (fullName.isBlank() || welderCode.isBlank()) {
                    errorMsg = "نام و کد جوشکار الزامی است."
                    return@Button
                }
                onSave(
                    initial.copy(
                        fullName = fullName.trim(),
                        welderCode = welderCode.trim(),
                        certificateNumber = certificateNumber.trim(),
                        specialty = specialty.trim(),
                        allowedMethods = allowedMethods.trim(),
                        allowedDiameters = allowedDiameters.trim(),
                        certExpiryShamsi = certExpiry.trim(),
                        contractorCompany = contractorCompany.trim(),
                        phoneNumber = phoneNumber.trim()
                    )
                )
            }) { Text("ذخیره") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("انصراف") }
        }
    )
}
