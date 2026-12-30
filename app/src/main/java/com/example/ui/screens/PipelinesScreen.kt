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
import androidx.compose.material.icons.filled.Route
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.FieldConstants
import com.example.data.local.entity.PipelineEntity
import com.example.data.local.entity.ProjectEntity
import com.example.ui.components.BardashtYarTopBar
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.DropdownSelectorField
import com.example.ui.components.GpsCaptureCard
import com.example.ui.components.NoActiveProjectBanner
import com.example.ui.components.PhotoAttachmentPicker
import com.example.ui.components.ShamsiDateField
import com.example.ui.components.StatusChip
import com.example.ui.theme.GasDangerRed
import com.example.ui.theme.GasGreenPrimary
import com.example.ui.theme.GasNavySecondary
import com.example.util.ShamsiDateUtils

@Composable
fun PipelinesScreen(
    activeProject: ProjectEntity?,
    pipelines: List<PipelineEntity>,
    onSavePipeline: (PipelineEntity, () -> Unit) -> Unit,
    onDeletePipeline: (PipelineEntity) -> Unit,
    onGoToProjects: () -> Unit,
    onBack: () -> Unit
) {
    var editingItem by remember { mutableStateOf<PipelineEntity?>(null) }
    var deletingItem by remember { mutableStateOf<PipelineEntity?>(null) }

    fun newTemplate(last: PipelineEntity? = null): PipelineEntity {
        val prevCum = pipelines.maxOfOrNull { it.cumulativeMeterage } ?: 0.0
        val nextSegNum = (pipelines.size + 1).toString()
        return PipelineEntity(
            projectId = activeProject?.id ?: 0L,
            lineId = last?.lineId ?: "L-01",
            segmentNumber = nextSegNum,
            pipeType = last?.pipeType ?: FieldConstants.pipeTypes.first(),
            diameter = last?.diameter ?: "63 mm",
            thickness = last?.thickness ?: "5.8 mm",
            networkPressure = last?.networkPressure ?: FieldConstants.networkPressures.first(),
            material = last?.material ?: "PE100",
            standard = last?.standard ?: FieldConstants.pipeStandards.first(),
            batchNumber = last?.batchNumber ?: "",
            executedLength = 0.0,
            cumulativeMeterage = prevCum,
            burialDepth = last?.burialDepth ?: 1.1,
            trenchWidth = last?.trenchWidth ?: 0.6,
            executionDateShamsi = ShamsiDateUtils.todayShamsiIso(),
            streetName = last?.streetName ?: "",
            alleyName = last?.alleyName ?: "",
            routeFromA = last?.routeToB ?: "",
            routeToB = "",
            contractorName = activeProject?.contractorCompany ?: "",
            executionStatus = FieldConstants.pipelineExecutionStatuses[1]
        )
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            BardashtYarTopBar(
                title = "ثبت خطوط لوله",
                activeProject = activeProject,
                onBack = onBack
            )
        },
        floatingActionButton = {
            if (activeProject != null) {
                ExtendedFloatingActionButton(
                    onClick = { editingItem = newTemplate(pipelines.firstOrNull()) },
                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
                    text = { Text("ثبت قطعه لوله") },
                    containerColor = GasGreenPrimary,
                    contentColor = Color.White,
                    modifier = Modifier.testTag("add_pipeline_fab")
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
            } else if (pipelines.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Default.Route, contentDescription = null, tint = GasGreenPrimary, modifier = Modifier.height(64.dp))
                    Spacer(Modifier.height(12.dp))
                    Text("هنوز قطعه لوله‌ای ثبت نشده است", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "می‌توانید چندین قطعه لوله متوالی در یک مسیر با متراژ تجمعی و مختصات GPS ثبت کنید.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 90.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(pipelines, key = { it.id }) { item ->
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
                                        StatusChip("خط ${item.lineId} | قطعه ${item.segmentNumber}", GasNavySecondary)
                                        StatusChip(item.executionStatus, GasGreenPrimary)
                                    }
                                    Row {
                                        IconButton(onClick = { editingItem = item }) {
                                            Icon(Icons.Default.Edit, contentDescription = "ویرایش خط لوله")
                                        }
                                        IconButton(onClick = { deletingItem = item }) {
                                            Icon(Icons.Default.Delete, contentDescription = "حذف خط لوله", tint = GasDangerRed)
                                        }
                                    }
                                }
                                Text(
                                    text = "${item.pipeType} (${item.material}) - قطر ${item.diameter} - طول: ${ShamsiDateUtils.formatNumber(item.executedLength)} متر",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "متراژ تجمعی: ${ShamsiDateUtils.formatNumber(item.cumulativeMeterage)} م | عمق دفن: ${ShamsiDateUtils.formatNumber(item.burialDepth)} م | فشار: ${item.networkPressure}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text(
                                    text = "مسیر: ${item.streetName} ${item.alleyName} (${item.routeFromA} تا ${item.routeToB})",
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
        PipelineFormDialog(
            initial = initial,
            onDismiss = { editingItem = null },
            onSave = { saved, addAnother ->
                onSavePipeline(saved) {
                    editingItem = if (addAnother) {
                        newTemplate(saved).copy(cumulativeMeterage = saved.cumulativeMeterage + saved.executedLength)
                    } else {
                        null
                    }
                }
            }
        )
    }

    deletingItem?.let { target ->
        ConfirmDeleteDialog(
            title = "حذف قطعه خط لوله",
            message = "آیا از حذف قطعه ${target.segmentNumber} از خط ${target.lineId} اطمینان دارید؟",
            onConfirm = {
                onDeletePipeline(target)
                deletingItem = null
            },
            onDismiss = { deletingItem = null }
        )
    }
}

@Composable
private fun PipelineFormDialog(
    initial: PipelineEntity,
    onDismiss: () -> Unit,
    onSave: (PipelineEntity, Boolean) -> Unit
) {
    var lineId by remember(initial) { mutableStateOf(initial.lineId) }
    var segmentNumber by remember(initial) { mutableStateOf(initial.segmentNumber) }
    var pipeType by remember(initial) { mutableStateOf(initial.pipeType) }
    var diameter by remember(initial) { mutableStateOf(initial.diameter) }
    var thickness by remember(initial) { mutableStateOf(initial.thickness) }
    var networkPressure by remember(initial) { mutableStateOf(initial.networkPressure) }
    var material by remember(initial) { mutableStateOf(initial.material) }
    var standard by remember(initial) { mutableStateOf(initial.standard) }
    var batchNumber by remember(initial) { mutableStateOf(initial.batchNumber) }
    var executedLength by remember(initial) { mutableStateOf(if (initial.executedLength > 0) initial.executedLength.toString() else "") }
    var cumulativeMeterage by remember(initial) { mutableStateOf(initial.cumulativeMeterage.toString()) }
    var burialDepth by remember(initial) { mutableStateOf(initial.burialDepth.toString()) }
    var trenchWidth by remember(initial) { mutableStateOf(initial.trenchWidth.toString()) }
    var executionDate by remember(initial) { mutableStateOf(initial.executionDateShamsi) }
    var streetName by remember(initial) { mutableStateOf(initial.streetName) }
    var alleyName by remember(initial) { mutableStateOf(initial.alleyName) }
    var routeFromA by remember(initial) { mutableStateOf(initial.routeFromA) }
    var routeToB by remember(initial) { mutableStateOf(initial.routeToB) }
    var startLat by remember(initial) { mutableStateOf(initial.startLat) }
    var startLon by remember(initial) { mutableStateOf(initial.startLon) }
    var startUtmE by remember(initial) { mutableStateOf(initial.startUtmEasting) }
    var startUtmN by remember(initial) { mutableStateOf(initial.startUtmNorthing) }
    var startUtmZone by remember(initial) { mutableStateOf(initial.startUtmZone) }
    var endLat by remember(initial) { mutableStateOf(initial.endLat) }
    var endLon by remember(initial) { mutableStateOf(initial.endLon) }
    var endUtmE by remember(initial) { mutableStateOf(initial.endUtmEasting) }
    var endUtmN by remember(initial) { mutableStateOf(initial.endUtmNorthing) }
    var endUtmZone by remember(initial) { mutableStateOf(initial.endUtmZone) }
    var contractorName by remember(initial) { mutableStateOf(initial.contractorName) }
    var executionStatus by remember(initial) { mutableStateOf(initial.executionStatus) }
    var photoUri by remember(initial) { mutableStateOf(initial.photoUri) }
    var description by remember(initial) { mutableStateOf(initial.description) }
    var errorMsg by remember(initial) { mutableStateOf<String?>(null) }

    fun buildAndValidate(): PipelineEntity? {
        val len = ShamsiDateUtils.toEnglishDigits(executedLength).toDoubleOrNull()
        val cum = ShamsiDateUtils.toEnglishDigits(cumulativeMeterage).toDoubleOrNull() ?: 0.0
        val depth = ShamsiDateUtils.toEnglishDigits(burialDepth).toDoubleOrNull() ?: 0.0
        val width = ShamsiDateUtils.toEnglishDigits(trenchWidth).toDoubleOrNull() ?: 0.0
        if (lineId.isBlank() || segmentNumber.isBlank()) {
            errorMsg = "شناسه خط و شماره قطعه الزامی است."
            return null
        }
        if (len == null || len <= 0.0) {
            errorMsg = "طول اجراشده باید یک عدد مثبت باشد."
            return null
        }
        if (cum < 0.0 || depth < 0.0 || width < 0.0) {
            errorMsg = "متراژ، عمق دفن یا عرض ترانشه نمی‌تواند منفی باشد."
            return null
        }
        errorMsg = null
        return initial.copy(
            lineId = lineId.trim(),
            segmentNumber = segmentNumber.trim(),
            pipeType = pipeType,
            diameter = diameter,
            thickness = thickness.trim(),
            networkPressure = networkPressure,
            material = material,
            standard = standard,
            batchNumber = batchNumber.trim(),
            executedLength = len,
            cumulativeMeterage = cum,
            burialDepth = depth,
            trenchWidth = width,
            executionDateShamsi = executionDate.trim(),
            streetName = streetName.trim(),
            alleyName = alleyName.trim(),
            routeFromA = routeFromA.trim(),
            routeToB = routeToB.trim(),
            startLat = startLat,
            startLon = startLon,
            startUtmEasting = startUtmE,
            startUtmNorthing = startUtmN,
            startUtmZone = startUtmZone,
            endLat = endLat,
            endLon = endLon,
            endUtmEasting = endUtmE,
            endUtmNorthing = endUtmN,
            endUtmZone = endUtmZone,
            contractorName = contractorName.trim(),
            executionStatus = executionStatus,
            photoUri = photoUri,
            description = description.trim()
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id == 0L) "ثبت قطعه خط لوله" else "ویرایش قطعه لوله") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = lineId, onValueChange = { lineId = it }, label = { Text("شناسه خط *") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = segmentNumber, onValueChange = { segmentNumber = it }, label = { Text("شماره قطعه *") }, modifier = Modifier.weight(1f))
                }
                DropdownSelectorField("نوع لوله", pipeType, FieldConstants.pipeTypes, { pipeType = it })
                DropdownSelectorField("قطر لوله", diameter, FieldConstants.pipeDiameters, { diameter = it })
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = thickness, onValueChange = { thickness = it }, label = { Text("ضخامت") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = batchNumber, onValueChange = { batchNumber = it }, label = { Text("شماره تولید/بچ") }, modifier = Modifier.weight(1f))
                }
                DropdownSelectorField("فشار شبکه", networkPressure, FieldConstants.networkPressures, { networkPressure = it })
                DropdownSelectorField("جنس لوله", material, FieldConstants.pipeMaterials, { material = it })
                DropdownSelectorField("استاندارد لوله", standard, FieldConstants.pipeStandards, { standard = it })
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = executedLength,
                        onValueChange = { executedLength = it },
                        label = { Text("طول اجراشده (متر) *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = cumulativeMeterage,
                        onValueChange = { cumulativeMeterage = it },
                        label = { Text("متراژ تجمعی") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = burialDepth,
                        onValueChange = { burialDepth = it },
                        label = { Text("عمق دفن (متر)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = trenchWidth,
                        onValueChange = { trenchWidth = it },
                        label = { Text("عرض ترانشه (متر)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                }
                ShamsiDateField("تاریخ اجرا (شمسی)", executionDate, { executionDate = it })
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = streetName, onValueChange = { streetName = it }, label = { Text("نام خیابان") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = alleyName, onValueChange = { alleyName = it }, label = { Text("نام کوچه") }, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = routeFromA, onValueChange = { routeFromA = it }, label = { Text("مسیر از نقطه A") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = routeToB, onValueChange = { routeToB = it }, label = { Text("تا نقطه B") }, modifier = Modifier.weight(1f))
                }
                GpsCaptureCard(
                    title = "مختصات GPS ابتدای قطعه",
                    lat = startLat, lon = startLon, utmEasting = startUtmE, utmNorthing = startUtmN, utmZone = startUtmZone,
                    onCoordinatesChanged = { la, lo, e, n, z ->
                        startLat = la; startLon = lo; startUtmE = e; startUtmN = n; startUtmZone = z
                    }
                )
                GpsCaptureCard(
                    title = "مختصات GPS انتهای قطعه",
                    lat = endLat, lon = endLon, utmEasting = endUtmE, utmNorthing = endUtmN, utmZone = endUtmZone,
                    onCoordinatesChanged = { la, lo, e, n, z ->
                        endLat = la; endLon = lo; endUtmE = e; endUtmN = n; endUtmZone = z
                    }
                )
                OutlinedTextField(value = contractorName, onValueChange = { contractorName = it }, label = { Text("نام پیمانکار") }, modifier = Modifier.fillMaxWidth())
                DropdownSelectorField("وضعیت اجرا", executionStatus, FieldConstants.pipelineExecutionStatuses, { executionStatus = it })
                PhotoAttachmentPicker(photoUri = photoUri, onPhotoSelected = { photoUri = it }, label = "عکس مسیر / ترانشه")
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("توضیحات") }, minLines = 2, modifier = Modifier.fillMaxWidth())

                if (errorMsg != null) {
                    Text(errorMsg!!, color = GasDangerRed, style = MaterialTheme.typography.bodySmall)
                }
                if (initial.id == 0L) {
                    OutlinedButton(
                        onClick = { buildAndValidate()?.let { onSave(it, true) } },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("ذخیره و ثبت قطعه بعدی مسیر")
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { buildAndValidate()?.let { onSave(it, false) } }) {
                Text("ذخیره")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("انصراف") }
        }
    )
}
