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
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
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
import com.example.data.local.entity.FittingEntity
import com.example.data.local.entity.ProjectEntity
import com.example.ui.components.BardashtYarTopBar
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.DropdownSelectorField
import com.example.ui.components.GpsCaptureCard
import com.example.ui.components.NoActiveProjectBanner
import com.example.ui.components.PhotoAttachmentPicker
import com.example.ui.components.StatusChip
import com.example.ui.theme.GasDangerRed
import com.example.ui.theme.GasGreenPrimary
import com.example.ui.theme.GasNavySecondary
import com.example.util.ShamsiDateUtils

@Composable
fun FittingsScreen(
    activeProject: ProjectEntity?,
    fittings: List<FittingEntity>,
    onSaveFitting: (FittingEntity, () -> Unit) -> Unit,
    onDeleteFitting: (FittingEntity) -> Unit,
    onGoToProjects: () -> Unit,
    onBack: () -> Unit
) {
    var editingItem by remember { mutableStateOf<FittingEntity?>(null) }
    var deletingItem by remember { mutableStateOf<FittingEntity?>(null) }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            BardashtYarTopBar(
                title = "ثبت اتصالات و شیرآلات",
                activeProject = activeProject,
                onBack = onBack
            )
        },
        floatingActionButton = {
            if (activeProject != null) {
                ExtendedFloatingActionButton(
                    onClick = {
                        editingItem = FittingEntity(
                            projectId = activeProject.id,
                            fittingNumber = "F-${fittings.size + 1}",
                            fittingType = FieldConstants.fittingTypes.first(),
                            diameter = "63 mm",
                            material = "PE100",
                            installLocation = "",
                            relatedWeldNumbers = "",
                            lineNumber = "L-01",
                            installMeterage = 0.0
                        )
                    },
                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
                    text = { Text("ثبت اتصال") },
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
            } else if (fittings.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Default.Build, contentDescription = null, tint = Color(0xFF0E7490), modifier = Modifier.height(64.dp))
                    Spacer(Modifier.height(12.dp))
                    Text("هنوز اتصالی ثبت نشده است", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "ثبت سه‌راهی، زانویی، تبدیل، بوشن، کپ، شیر، فلنج و اتصالات الکتروفیوژن و بات‌فیوژن.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 90.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(fittings, key = { it.id }) { item ->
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
                                        StatusChip(item.fittingNumber, GasNavySecondary)
                                        StatusChip(item.fittingType, GasGreenPrimary)
                                    }
                                    Row {
                                        IconButton(onClick = { editingItem = item }) {
                                            Icon(Icons.Default.Edit, contentDescription = "ویرایش اتصال")
                                        }
                                        IconButton(onClick = { deletingItem = item }) {
                                            Icon(Icons.Default.Delete, contentDescription = "حذف اتصال", tint = GasDangerRed)
                                        }
                                    }
                                }
                                Text(
                                    text = "قطر: ${item.diameter} | جنس: ${item.material} | خط: ${item.lineNumber}",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "متراژ نصب: ${ShamsiDateUtils.formatNumber(item.installMeterage)} متر | جوش مرتبط: ${item.relatedWeldNumbers.ifBlank { "—" }}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text(
                                    text = "محل نصب: ${item.installLocation.ifBlank { "—" }}",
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
        FittingFormDialog(
            initial = initial,
            onDismiss = { editingItem = null },
            onSave = { saved -> onSaveFitting(saved) { editingItem = null } }
        )
    }

    deletingItem?.let { target ->
        ConfirmDeleteDialog(
            title = "حذف اتصال",
            message = "آیا از حذف اتصال «${target.fittingType} (${target.fittingNumber})» اطمینان دارید؟",
            onConfirm = {
                onDeleteFitting(target)
                deletingItem = null
            },
            onDismiss = { deletingItem = null }
        )
    }
}

@Composable
private fun FittingFormDialog(
    initial: FittingEntity,
    onDismiss: () -> Unit,
    onSave: (FittingEntity) -> Unit
) {
    var fittingNumber by remember { mutableStateOf(initial.fittingNumber) }
    var fittingType by remember { mutableStateOf(initial.fittingType) }
    var diameter by remember { mutableStateOf(initial.diameter) }
    var material by remember { mutableStateOf(initial.material) }
    var installLocation by remember { mutableStateOf(initial.installLocation) }
    var relatedWelds by remember { mutableStateOf(initial.relatedWeldNumbers) }
    var lineNumber by remember { mutableStateOf(initial.lineNumber) }
    var installMeterage by remember { mutableStateOf(initial.installMeterage.toString()) }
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
        title = { Text(if (initial.id == 0L) "ثبت اتصال جدید" else "ویرایش اتصال") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = fittingNumber, onValueChange = { fittingNumber = it }, label = { Text("شماره اتصال *") }, modifier = Modifier.fillMaxWidth())
                DropdownSelectorField("نوع اتصال", fittingType, FieldConstants.fittingTypes, { fittingType = it })
                DropdownSelectorField("قطر", diameter, FieldConstants.pipeDiameters, { diameter = it })
                DropdownSelectorField("جنس", material, FieldConstants.pipeMaterials, { material = it })
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = lineNumber, onValueChange = { lineNumber = it }, label = { Text("شماره خط لوله") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(
                        value = installMeterage,
                        onValueChange = { installMeterage = it },
                        label = { Text("متراژ نصب (متر)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(value = relatedWelds, onValueChange = { relatedWelds = it }, label = { Text("شماره جوش‌های مرتبط") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = installLocation, onValueChange = { installLocation = it }, label = { Text("محل نصب (خیابان / تقاطع)") }, modifier = Modifier.fillMaxWidth())
                GpsCaptureCard(
                    title = "مختصات GPS محل اتصال",
                    lat = lat, lon = lon, utmEasting = utmE, utmNorthing = utmN, utmZone = utmZone,
                    onCoordinatesChanged = { la, lo, e, n, z ->
                        lat = la; lon = lo; utmE = e; utmN = n; utmZone = z
                    }
                )
                PhotoAttachmentPicker(photoUri = photoUri, onPhotoSelected = { photoUri = it }, label = "عکس اتصال / شیر")
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("توضیحات") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                if (errorMsg != null) {
                    Text(errorMsg!!, color = GasDangerRed, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val met = ShamsiDateUtils.toEnglishDigits(installMeterage).toDoubleOrNull() ?: 0.0
                if (fittingNumber.isBlank()) {
                    errorMsg = "شماره اتصال الزامی است."
                    return@Button
                }
                if (met < 0.0) {
                    errorMsg = "متراژ محل نصب نمی‌تواند منفی باشد."
                    return@Button
                }
                onSave(
                    initial.copy(
                        fittingNumber = fittingNumber.trim(),
                        fittingType = fittingType,
                        diameter = diameter,
                        material = material,
                        installLocation = installLocation.trim(),
                        relatedWeldNumbers = relatedWelds.trim(),
                        lineNumber = lineNumber.trim(),
                        installMeterage = met,
                        lat = lat,
                        lon = lon,
                        utmEasting = utmE,
                        utmNorthing = utmN,
                        utmZone = utmZone,
                        photoUri = photoUri,
                        description = description.trim()
                    )
                )
            }) { Text("ذخیره اتصال") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("انصراف") }
        }
    )
}
