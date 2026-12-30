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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocalFireDepartment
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
import androidx.compose.ui.unit.dp
import com.example.data.FieldConstants
import com.example.data.local.entity.ProjectEntity
import com.example.data.local.entity.WeldEntity
import com.example.data.local.entity.WelderEntity
import com.example.ui.components.BardashtYarTopBar
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.DropdownSelectorField
import com.example.ui.components.GpsCaptureCard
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
fun WeldsScreen(
    activeProject: ProjectEntity?,
    welds: List<WeldEntity>,
    welders: List<WelderEntity>,
    onSaveWeld: (WeldEntity, () -> Unit) -> Unit,
    onDeleteWeld: (WeldEntity) -> Unit,
    onGoToProjects: () -> Unit,
    onBack: () -> Unit
) {
    var editingItem by remember { mutableStateOf<WeldEntity?>(null) }
    var deletingItem by remember { mutableStateOf<WeldEntity?>(null) }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            BardashtYarTopBar(
                title = "ثبت و کنترل جوش‌ها",
                activeProject = activeProject,
                onBack = onBack
            )
        },
        floatingActionButton = {
            if (activeProject != null) {
                ExtendedFloatingActionButton(
                    onClick = {
                        editingItem = WeldEntity(
                            projectId = activeProject.id,
                            weldNumber = "W-${welds.size + 1}",
                            segmentOneNumber = "",
                            segmentTwoNumber = "",
                            weldType = FieldConstants.weldTypes.first(),
                            jointType = FieldConstants.jointTypes.first(),
                            diameter = "63 mm",
                            welderId = welders.firstOrNull()?.id,
                            welderName = welders.firstOrNull()?.fullName ?: "",
                            welderCode = welders.firstOrNull()?.welderCode ?: "",
                            weldDateShamsi = ShamsiDateUtils.todayShamsiIso(),
                            weldTime = ShamsiDateUtils.nowTimeFormatted(),
                            weldingMachine = "",
                            machineNumber = "",
                            weldingMethod = FieldConstants.weldingMethods.first(),
                            status = FieldConstants.weldStatuses.first(),
                            testResult = FieldConstants.testResults.first(),
                            qcReportNumber = ""
                        )
                    },
                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
                    text = { Text("ثبت جوش") },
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
            } else if (welds.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Default.LocalFireDepartment, contentDescription = null, tint = GasAmberAccent, modifier = Modifier.height(64.dp))
                    Spacer(Modifier.height(12.dp))
                    Text("هنوز جوشی ثبت نشده است", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "شماره جوش در هر پروژه یکتا کنترل می‌شود تا از ثبت تکراری جلوگیری شود.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 90.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(welds, key = { it.id }) { item ->
                        val statusColor = when (item.status) {
                            "تأییدشده" -> GasGreenPrimary
                            "مردود", "نیازمند اصلاح" -> GasDangerRed
                            "در انتظار بازرسی" -> GasAmberAccent
                            else -> GasNavySecondary
                        }
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        StatusChip("جوش ${item.weldNumber}", GasNavySecondary)
                                        StatusChip(item.status, statusColor)
                                    }
                                    Row {
                                        IconButton(onClick = { editingItem = item }) {
                                            Icon(Icons.Default.Edit, contentDescription = "ویرایش جوش")
                                        }
                                        IconButton(onClick = { deletingItem = item }) {
                                            Icon(Icons.Default.Delete, contentDescription = "حذف جوش", tint = GasDangerRed)
                                        }
                                    }
                                }
                                Text(
                                    text = "قطعه ${item.segmentOneNumber} به ${item.segmentTwoNumber} | ${item.weldType} (${item.diameter})",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "جوشکار: ${item.welderName.ifBlank { "ثبت‌نشده" }} (${item.welderCode.ifBlank { "—" }}) | تست: ${item.testResult}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text(
                                    text = "تاریخ: ${item.weldDateShamsi} ساعت ${item.weldTime} | گزارش QC: ${item.qcReportNumber.ifBlank { "—" }}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    editingItem?.let { initial ->
        WeldFormDialog(
            initial = initial,
            welders = welders,
            onDismiss = { editingItem = null },
            onSave = { saved ->
                onSaveWeld(saved) { editingItem = null }
            }
        )
    }

    deletingItem?.let { target ->
        ConfirmDeleteDialog(
            title = "حذف جوش",
            message = "آیا از حذف جوش شماره «${target.weldNumber}» اطمینان دارید؟",
            onConfirm = {
                onDeleteWeld(target)
                deletingItem = null
            },
            onDismiss = { deletingItem = null }
        )
    }
}

@Composable
private fun WeldFormDialog(
    initial: WeldEntity,
    welders: List<WelderEntity>,
    onDismiss: () -> Unit,
    onSave: (WeldEntity) -> Unit
) {
    var weldNumber by remember { mutableStateOf(initial.weldNumber) }
    var seg1 by remember { mutableStateOf(initial.segmentOneNumber) }
    var seg2 by remember { mutableStateOf(initial.segmentTwoNumber) }
    var weldType by remember { mutableStateOf(initial.weldType) }
    var jointType by remember { mutableStateOf(initial.jointType) }
    var diameter by remember { mutableStateOf(initial.diameter) }
    var welderId by remember { mutableStateOf(initial.welderId) }
    var welderName by remember { mutableStateOf(initial.welderName) }
    var welderCode by remember { mutableStateOf(initial.welderCode) }
    var weldDate by remember { mutableStateOf(initial.weldDateShamsi) }
    var weldTime by remember { mutableStateOf(initial.weldTime) }
    var weldingMachine by remember { mutableStateOf(initial.weldingMachine) }
    var machineNumber by remember { mutableStateOf(initial.machineNumber) }
    var weldingMethod by remember { mutableStateOf(initial.weldingMethod) }
    var status by remember { mutableStateOf(initial.status) }
    var testResult by remember { mutableStateOf(initial.testResult) }
    var qcReportNumber by remember { mutableStateOf(initial.qcReportNumber) }
    var lat by remember { mutableStateOf(initial.lat) }
    var lon by remember { mutableStateOf(initial.lon) }
    var utmE by remember { mutableStateOf(initial.utmEasting) }
    var utmN by remember { mutableStateOf(initial.utmNorthing) }
    var utmZone by remember { mutableStateOf(initial.utmZone) }
    var photoUri by remember { mutableStateOf(initial.photoUri) }
    var description by remember { mutableStateOf(initial.description) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id == 0L) "ثبت جوش جدید" else "ویرایش مشخصات جوش") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = weldNumber, onValueChange = { weldNumber = it }, label = { Text("شماره جوش (یکتا) *") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = seg1, onValueChange = { seg1 = it }, label = { Text("قطعه لوله اول *") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = seg2, onValueChange = { seg2 = it }, label = { Text("قطعه لوله دوم *") }, modifier = Modifier.weight(1f))
                }
                DropdownSelectorField("نوع جوش", weldType, FieldConstants.weldTypes, { weldType = it })
                DropdownSelectorField("نوع اتصال", jointType, FieldConstants.jointTypes, { jointType = it })
                DropdownSelectorField("قطر لوله", diameter, FieldConstants.pipeDiameters, { diameter = it })

                if (welders.isNotEmpty()) {
                    val welderOptions = welders.map { "${it.fullName} (${it.welderCode})" }
                    val selectedOption = welders.firstOrNull { it.id == welderId }?.let { "${it.fullName} (${it.welderCode})" }
                        ?: welderName
                    DropdownSelectorField("انتخاب جوشکار ثبت‌شده", selectedOption, welderOptions, { sel ->
                        val found = welders.firstOrNull { "${it.fullName} (${it.welderCode})" == sel }
                        if (found != null) {
                            welderId = found.id
                            welderName = found.fullName
                            welderCode = found.welderCode
                        }
                    })
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = welderName, onValueChange = { welderName = it }, label = { Text("نام جوشکار") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = welderCode, onValueChange = { welderCode = it }, label = { Text("کد جوشکار") }, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ShamsiDateField("تاریخ جوشکاری", weldDate, { weldDate = it }, modifier = Modifier.weight(1.4f))
                    OutlinedTextField(value = weldTime, onValueChange = { weldTime = it }, label = { Text("ساعت") }, modifier = Modifier.weight(0.9f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = weldingMachine, onValueChange = { weldingMachine = it }, label = { Text("دستگاه جوش") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = machineNumber, onValueChange = { machineNumber = it }, label = { Text("شماره دستگاه") }, modifier = Modifier.weight(1f))
                }
                DropdownSelectorField("روش جوشکاری", weldingMethod, FieldConstants.weldingMethods, { weldingMethod = it })
                DropdownSelectorField("وضعیت جوش", status, FieldConstants.weldStatuses, { status = it })
                DropdownSelectorField("نتیجه تست", testResult, FieldConstants.testResults, { testResult = it })
                OutlinedTextField(value = qcReportNumber, onValueChange = { qcReportNumber = it }, label = { Text("شماره گزارش کنترل کیفیت") }, modifier = Modifier.fillMaxWidth())

                GpsCaptureCard(
                    title = "مختصات GPS محل جوش",
                    lat = lat, lon = lon, utmEasting = utmE, utmNorthing = utmN, utmZone = utmZone,
                    onCoordinatesChanged = { la, lo, e, n, z ->
                        lat = la; lon = lo; utmE = e; utmN = n; utmZone = z
                    }
                )
                PhotoAttachmentPicker(photoUri = photoUri, onPhotoSelected = { photoUri = it }, label = "عکس محل جوش")
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("توضیحات") }, minLines = 2, modifier = Modifier.fillMaxWidth())

                if (errorMsg != null) {
                    Text(errorMsg!!, color = GasDangerRed, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (weldNumber.isBlank() || seg1.isBlank() || seg2.isBlank()) {
                    errorMsg = "شماره جوش و شماره دو قطعه لوله الزامی است."
                    return@Button
                }
                onSave(
                    initial.copy(
                        weldNumber = weldNumber.trim(),
                        segmentOneNumber = seg1.trim(),
                        segmentTwoNumber = seg2.trim(),
                        weldType = weldType,
                        jointType = jointType,
                        diameter = diameter,
                        welderId = welderId,
                        welderName = welderName.trim(),
                        welderCode = welderCode.trim(),
                        weldDateShamsi = weldDate.trim(),
                        weldTime = weldTime.trim(),
                        weldingMachine = weldingMachine.trim(),
                        machineNumber = machineNumber.trim(),
                        weldingMethod = weldingMethod,
                        status = status,
                        testResult = testResult,
                        qcReportNumber = qcReportNumber.trim(),
                        lat = lat,
                        lon = lon,
                        utmEasting = utmE,
                        utmNorthing = utmN,
                        utmZone = utmZone,
                        photoUri = photoUri,
                        description = description.trim()
                    )
                )
            }) {
                Text("ثبت جوش")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("انصراف") }
        }
    )
}
