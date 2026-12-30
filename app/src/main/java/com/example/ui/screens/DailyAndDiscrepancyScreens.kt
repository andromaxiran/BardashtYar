package com.example.ui.screens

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
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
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
import com.example.data.FieldConstants
import com.example.data.QcWarningItem
import com.example.data.local.entity.DailyReportEntity
import com.example.data.local.entity.DiscrepancyEntity
import com.example.data.local.entity.ProjectEntity
import com.example.ui.components.BardashtYarTopBar
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.DropdownSelectorField
import com.example.ui.components.NoActiveProjectBanner
import com.example.ui.components.PhotoAttachmentPicker
import com.example.ui.components.ShamsiDateField
import com.example.ui.components.StatusChip
import com.example.ui.theme.GasAmberAccent
import com.example.ui.theme.GasDangerRed
import com.example.ui.theme.GasGreenPrimary
import com.example.ui.theme.GasNavySecondary
import com.example.util.ShamsiDateUtils

@Composable
fun DailyReportsScreen(
    activeProject: ProjectEntity?,
    reports: List<DailyReportEntity>,
    onSaveReport: (DailyReportEntity, () -> Unit) -> Unit,
    onDeleteReport: (DailyReportEntity) -> Unit,
    onGoToProjects: () -> Unit,
    onBack: () -> Unit
) {
    var editingItem by remember { mutableStateOf<DailyReportEntity?>(null) }
    var deletingItem by remember { mutableStateOf<DailyReportEntity?>(null) }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            BardashtYarTopBar(
                title = "ثبت روزانه برداشت",
                activeProject = activeProject,
                onBack = onBack
            )
        },
        floatingActionButton = {
            if (activeProject != null) {
                ExtendedFloatingActionButton(
                    onClick = {
                        editingItem = DailyReportEntity(
                            projectId = activeProject.id,
                            dateShamsi = ShamsiDateUtils.todayShamsiIso(),
                            executionArea = activeProject.geographicArea,
                            dailyPipeMeterage = 0.0,
                            weldCount = 0,
                            fittingCount = 0,
                            riserCount = 0,
                            liveGasRiserCount = 0,
                            excavationCount = 0,
                            progressPercent = 0.0,
                            surveyorName = activeProject.surveyorName,
                            supervisorName = activeProject.supervisorName,
                            workStatus = "در حال اجرا",
                            executionIssues = "",
                            description = ""
                        )
                    },
                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
                    text = { Text("گزارش روزانه") },
                    containerColor = GasGreenPrimary,
                    contentColor = Color.White
                )
            }
        }
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            if (activeProject == null) {
                NoActiveProjectBanner(onGoToProjects)
            } else if (reports.isEmpty()) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Default.Today, contentDescription = null, tint = GasGreenPrimary, modifier = Modifier.height(64.dp))
                    Spacer(Modifier.height(12.dp))
                    Text("هنوز گزارش روزانه‌ای ثبت نشده است", style = MaterialTheme.typography.titleMedium)
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 90.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(reports, key = { it.id }) { item ->
                        Card(modifier = Modifier.fillMaxWidth(), elevation = CardDefaults.cardElevation(2.dp)) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        StatusChip(item.dateShamsi, GasNavySecondary)
                                        StatusChip("پیشرفت ${ShamsiDateUtils.formatNumber(item.progressPercent)}٪", GasGreenPrimary)
                                    }
                                    Row {
                                        IconButton(onClick = { editingItem = item }) {
                                            Icon(Icons.Default.Edit, contentDescription = "ویرایش گزارش")
                                        }
                                        IconButton(onClick = { deletingItem = item }) {
                                            Icon(Icons.Default.Delete, contentDescription = "حذف گزارش", tint = GasDangerRed)
                                        }
                                    }
                                }
                                Text("محدوده: ${item.executionArea} | وضعیت: ${item.workStatus}", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "متراژ: ${ShamsiDateUtils.formatNumber(item.dailyPipeMeterage)} م | جوش: ${item.weldCount} | علمک: ${item.riserCount} (گازدار: ${item.liveGasRiserCount})",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                if (item.executionIssues.isNotBlank()) {
                                    Text("مشکلات اجرایی: ${item.executionIssues}", style = MaterialTheme.typography.bodySmall, color = GasAmberAccent)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingItem?.let { initial ->
        DailyReportFormDialog(
            initial = initial,
            onDismiss = { editingItem = null },
            onSave = { saved -> onSaveReport(saved) { editingItem = null } }
        )
    }

    deletingItem?.let { target ->
        ConfirmDeleteDialog(
            title = "حذف گزارش روزانه",
            message = "آیا از حذف گزارش تاریخ «${target.dateShamsi}» اطمینان دارید؟",
            onConfirm = { onDeleteReport(target); deletingItem = null },
            onDismiss = { deletingItem = null }
        )
    }
}

@Composable
private fun DailyReportFormDialog(
    initial: DailyReportEntity,
    onDismiss: () -> Unit,
    onSave: (DailyReportEntity) -> Unit
) {
    var dateShamsi by remember { mutableStateOf(initial.dateShamsi) }
    var executionArea by remember { mutableStateOf(initial.executionArea) }
    var dailyMeterage by remember { mutableStateOf(initial.dailyPipeMeterage.toString()) }
    var weldCount by remember { mutableStateOf(initial.weldCount.toString()) }
    var fittingCount by remember { mutableStateOf(initial.fittingCount.toString()) }
    var riserCount by remember { mutableStateOf(initial.riserCount.toString()) }
    var liveGasCount by remember { mutableStateOf(initial.liveGasRiserCount.toString()) }
    var excavationCount by remember { mutableStateOf(initial.excavationCount.toString()) }
    var progressPercent by remember { mutableStateOf(initial.progressPercent.toString()) }
    var surveyorName by remember { mutableStateOf(initial.surveyorName) }
    var supervisorName by remember { mutableStateOf(initial.supervisorName) }
    var workStatus by remember { mutableStateOf(initial.workStatus) }
    var issues by remember { mutableStateOf(initial.executionIssues) }
    var description by remember { mutableStateOf(initial.description) }
    var photoUri by remember { mutableStateOf(initial.photoUrisJoined) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id == 0L) "ثبت گزارش روزانه برداشت" else "ویرایش گزارش روزانه") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ShamsiDateField("تاریخ شمسی *", dateShamsi, { dateShamsi = it })
                OutlinedTextField(value = executionArea, onValueChange = { executionArea = it }, label = { Text("محدوده اجرا *") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = dailyMeterage, onValueChange = { dailyMeterage = it }, label = { Text("متراژ روزانه (م)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                    OutlinedTextField(value = progressPercent, onValueChange = { progressPercent = it }, label = { Text("درصد پیشرفت") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = weldCount, onValueChange = { weldCount = it }, label = { Text("تعداد جوش") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    OutlinedTextField(value = fittingCount, onValueChange = { fittingCount = it }, label = { Text("تعداد اتصال") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = riserCount, onValueChange = { riserCount = it }, label = { Text("تعداد علمک") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    OutlinedTextField(value = liveGasCount, onValueChange = { liveGasCount = it }, label = { Text("علمک گازدار") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = excavationCount, onValueChange = { excavationCount = it }, label = { Text("تعداد حفاری‌ها") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                DropdownSelectorField("وضعیت کار", workStatus, listOf("در حال اجرا", "تکمیل‌شده", "متوقف (معارض/مجوز)", "نیازمند اصلاح"), { workStatus = it })
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = surveyorName, onValueChange = { surveyorName = it }, label = { Text("برداشتکار") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = supervisorName, onValueChange = { supervisorName = it }, label = { Text("سرپرست") }, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = issues, onValueChange = { issues = it }, label = { Text("مشکلات اجرایی / معارضین") }, modifier = Modifier.fillMaxWidth())
                PhotoAttachmentPicker(photoUri = photoUri, onPhotoSelected = { photoUri = it }, label = "عکس پیشرفت روزانه")
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("توضیحات") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                if (errorMsg != null) Text(errorMsg!!, color = GasDangerRed, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            Button(onClick = {
                val met = ShamsiDateUtils.toEnglishDigits(dailyMeterage).toDoubleOrNull() ?: 0.0
                val prog = ShamsiDateUtils.toEnglishDigits(progressPercent).toDoubleOrNull() ?: 0.0
                if (dateShamsi.isBlank() || executionArea.isBlank()) {
                    errorMsg = "تاریخ و محدوده اجرا الزامی است."
                    return@Button
                }
                if (met < 0.0 || prog !in 0.0..100.0) {
                    errorMsg = "متراژ نمی‌تواند منفی باشد و پیشرفت باید بین ۰ تا ۱۰۰ باشد."
                    return@Button
                }
                onSave(
                    initial.copy(
                        dateShamsi = dateShamsi.trim(),
                        executionArea = executionArea.trim(),
                        dailyPipeMeterage = met,
                        weldCount = ShamsiDateUtils.toEnglishDigits(weldCount).toIntOrNull() ?: 0,
                        fittingCount = ShamsiDateUtils.toEnglishDigits(fittingCount).toIntOrNull() ?: 0,
                        riserCount = ShamsiDateUtils.toEnglishDigits(riserCount).toIntOrNull() ?: 0,
                        liveGasRiserCount = ShamsiDateUtils.toEnglishDigits(liveGasCount).toIntOrNull() ?: 0,
                        excavationCount = ShamsiDateUtils.toEnglishDigits(excavationCount).toIntOrNull() ?: 0,
                        progressPercent = prog,
                        surveyorName = surveyorName.trim(),
                        supervisorName = supervisorName.trim(),
                        workStatus = workStatus,
                        executionIssues = issues.trim(),
                        description = description.trim(),
                        photoUrisJoined = photoUri
                    )
                )
            }) { Text("ثبت گزارش") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } }
    )
}

@Composable
fun DiscrepanciesScreen(
    activeProject: ProjectEntity?,
    discrepancies: List<DiscrepancyEntity>,
    qcWarnings: List<QcWarningItem>,
    onSaveDiscrepancy: (DiscrepancyEntity, () -> Unit) -> Unit,
    onDeleteDiscrepancy: (DiscrepancyEntity) -> Unit,
    onGoToProjects: () -> Unit,
    onBack: () -> Unit
) {
    var editingItem by remember { mutableStateOf<DiscrepancyEntity?>(null) }
    var deletingItem by remember { mutableStateOf<DiscrepancyEntity?>(null) }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            BardashtYarTopBar(
                title = "مغایرت‌ها و کنترل کیفیت",
                activeProject = activeProject,
                onBack = onBack
            )
        },
        floatingActionButton = {
            if (activeProject != null) {
                ExtendedFloatingActionButton(
                    onClick = {
                        editingItem = DiscrepancyEntity(
                            projectId = activeProject.id,
                            title = "",
                            category = FieldConstants.discrepancyCategories.first(),
                            referenceCode = "",
                            approvedSpec = "",
                            actualExecutedSpec = "",
                            streetOrLocation = "",
                            severity = FieldConstants.discrepancySeverities[1],
                            status = FieldConstants.discrepancyStatuses.first(),
                            description = "",
                            dateShamsi = ShamsiDateUtils.todayShamsiIso()
                        )
                    },
                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
                    text = { Text("ثبت مغایرت") },
                    containerColor = GasDangerRed,
                    contentColor = Color.White
                )
            }
        }
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            if (activeProject == null) {
                NoActiveProjectBanner(onGoToProjects)
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 90.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (qcWarnings.isNotEmpty()) {
                        item {
                            Text("هشدارهای هوشمند کنترل کیفیت", style = MaterialTheme.typography.titleMedium, color = GasDangerRed)
                        }
                        items(qcWarnings, key = { it.id }) { warn ->
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = if (warn.isCritical) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)
                                    else MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f)
                                )
                            ) {
                                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.WarningAmber, contentDescription = null, tint = if (warn.isCritical) GasDangerRed else GasAmberAccent)
                                    Spacer(Modifier.height(0.dp).padding(horizontal = 6.dp))
                                    Column {
                                        Text("${warn.title} (${warn.category})", style = MaterialTheme.typography.titleSmall)
                                        Text(warn.detail, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Text("مغایرت‌های بین نقشه مصوب و اجرای واقعی", style = MaterialTheme.typography.titleMedium)
                    }

                    if (discrepancies.isEmpty()) {
                        item {
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.ReportProblem, contentDescription = null, tint = GasGreenPrimary)
                                    Text("  مغایرت دستی ثبت نشده است.", style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    } else {
                        items(discrepancies, key = { it.id }) { d ->
                            Card(modifier = Modifier.fillMaxWidth(), elevation = CardDefaults.cardElevation(2.dp)) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            StatusChip(d.category, GasNavySecondary)
                                            StatusChip(d.status, if (d.status == "برطرف شده") GasGreenPrimary else GasDangerRed)
                                        }
                                        Row {
                                            IconButton(onClick = { editingItem = d }) {
                                                Icon(Icons.Default.Edit, contentDescription = "ویرایش مغایرت")
                                            }
                                            IconButton(onClick = { deletingItem = d }) {
                                                Icon(Icons.Default.Delete, contentDescription = "حذف مغایرت", tint = GasDangerRed)
                                            }
                                        }
                                    }
                                    Text(d.title, style = MaterialTheme.typography.titleSmall)
                                    Text("طرح مصوب: ${d.approvedSpec}  ←  اجرای واقعی: ${d.actualExecutedSpec}", style = MaterialTheme.typography.bodySmall)
                                    Text("محل: ${d.streetOrLocation} | شدت: ${d.severity} | تاریخ: ${d.dateShamsi}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingItem?.let { initial ->
        DiscrepancyFormDialog(
            initial = initial,
            onDismiss = { editingItem = null },
            onSave = { saved -> onSaveDiscrepancy(saved) { editingItem = null } }
        )
    }

    deletingItem?.let { target ->
        ConfirmDeleteDialog(
            title = "حذف مغایرت",
            message = "آیا از حذف مغایرت «${target.title}» اطمینان دارید؟",
            onConfirm = { onDeleteDiscrepancy(target); deletingItem = null },
            onDismiss = { deletingItem = null }
        )
    }
}

@Composable
private fun DiscrepancyFormDialog(
    initial: DiscrepancyEntity,
    onDismiss: () -> Unit,
    onSave: (DiscrepancyEntity) -> Unit
) {
    var title by remember { mutableStateOf(initial.title) }
    var category by remember { mutableStateOf(initial.category) }
    var referenceCode by remember { mutableStateOf(initial.referenceCode) }
    var approvedSpec by remember { mutableStateOf(initial.approvedSpec) }
    var actualSpec by remember { mutableStateOf(initial.actualExecutedSpec) }
    var location by remember { mutableStateOf(initial.streetOrLocation) }
    var severity by remember { mutableStateOf(initial.severity) }
    var status by remember { mutableStateOf(initial.status) }
    var dateShamsi by remember { mutableStateOf(initial.dateShamsi) }
    var description by remember { mutableStateOf(initial.description) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("ثبت مغایرت نقشه مصوب و اجرا") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("عنوان مغایرت *") }, modifier = Modifier.fillMaxWidth())
                DropdownSelectorField("دسته‌بندی", category, FieldConstants.discrepancyCategories, { category = it })
                OutlinedTextField(value = referenceCode, onValueChange = { referenceCode = it }, label = { Text("کد/شماره خط یا علمک") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = approvedSpec, onValueChange = { approvedSpec = it }, label = { Text("مشخصات در نقشه مصوب") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = actualSpec, onValueChange = { actualSpec = it }, label = { Text("اجرای واقعی در کارگاه") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = location, onValueChange = { location = it }, label = { Text("خیابان / محل") }, modifier = Modifier.fillMaxWidth())
                DropdownSelectorField("شدت مغایرت", severity, FieldConstants.discrepancySeverities, { severity = it })
                DropdownSelectorField("وضعیت پیگیری", status, FieldConstants.discrepancyStatuses, { status = it })
                ShamsiDateField("تاریخ ثبت", dateShamsi, { dateShamsi = it })
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("توضیحات فنی") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                if (errorMsg != null) Text(errorMsg!!, color = GasDangerRed, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            Button(onClick = {
                if (title.isBlank()) {
                    errorMsg = "عنوان مغایرت الزامی است."
                    return@Button
                }
                onSave(
                    initial.copy(
                        title = title.trim(),
                        category = category,
                        referenceCode = referenceCode.trim(),
                        approvedSpec = approvedSpec.trim(),
                        actualExecutedSpec = actualSpec.trim(),
                        streetOrLocation = location.trim(),
                        severity = severity,
                        status = status,
                        description = description.trim(),
                        dateShamsi = dateShamsi.trim()
                    )
                )
            }) { Text("ثبت") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } }
    )
}
