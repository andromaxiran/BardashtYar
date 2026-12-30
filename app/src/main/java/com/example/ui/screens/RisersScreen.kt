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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.PrecisionManufacturing
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.FieldConstants
import com.example.data.local.entity.ProjectEntity
import com.example.data.local.entity.RiserEntity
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
import com.example.util.SecurityCryptoUtils
import com.example.util.ShamsiDateUtils

@Composable
fun RisersScreen(
    activeProject: ProjectEntity?,
    risers: List<RiserEntity>,
    canViewPrivateOwners: Boolean,
    appLockEnabled: Boolean,
    onVerifyPin: (String) -> Boolean,
    onSetOwnerUnlocked: (Boolean) -> Unit,
    onSaveRiser: (RiserEntity, () -> Unit) -> Unit,
    onDeleteRiser: (RiserEntity) -> Unit,
    onGoToProjects: () -> Unit,
    onBack: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var editingItem by remember { mutableStateOf<RiserEntity?>(null) }
    var deletingItem by remember { mutableStateOf<RiserEntity?>(null) }
    var showUnlockDialog by remember { mutableStateOf(false) }

    val filtered = remember(risers, searchQuery, canViewPrivateOwners) {
        if (searchQuery.isBlank()) risers
        else {
            val q = searchQuery.trim()
            risers.filter { r ->
                r.riserNumber.contains(q, true) ||
                    r.subscriptionNumber.contains(q, true) ||
                    r.streetName.contains(q, true) ||
                    r.alleyName.contains(q, true) ||
                    r.fullAddress.contains(q, true) ||
                    (canViewPrivateOwners && ("${r.ownerFirstName} ${r.ownerLastName}".contains(q, true)))
            }
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            BardashtYarTopBar(
                title = "ثبت علمک‌ها و مالکین",
                activeProject = activeProject,
                onBack = onBack,
                actions = {
                    IconButton(onClick = {
                        if (canViewPrivateOwners) onSetOwnerUnlocked(false)
                        else if (appLockEnabled) showUnlockDialog = true
                        else onSetOwnerUnlocked(true)
                    }) {
                        Icon(
                            imageVector = if (canViewPrivateOwners) Icons.Default.LockOpen else Icons.Default.Lock,
                            contentDescription = "دسترسی اطلاعات مالکین"
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            if (activeProject != null) {
                ExtendedFloatingActionButton(
                    onClick = {
                        editingItem = RiserEntity(
                            projectId = activeProject.id,
                            riserNumber = "R-${risers.size + 1}",
                            subscriptionNumber = "",
                            fileNumber = "",
                            ownerFirstName = "",
                            ownerLastName = "",
                            fullAddress = "",
                            streetName = "",
                            alleyName = "",
                            buildingPlaque = "",
                            phoneNumber = "",
                            propertyType = FieldConstants.propertyTypes.first(),
                            riserDiameter = FieldConstants.riserDiameters.first(),
                            pipeMaterial = "فولادی / پلی‌اتیلن",
                            executedLength = 4.0,
                            mainLineConnectionPoint = "",
                            connectionWeldNumber = "",
                            connectionType = "انشعاب‌گیر الکتروفیوژن",
                            distanceFromCurbOrWall = "",
                            executionDateShamsi = ShamsiDateUtils.todayShamsiIso(),
                            contractorName = activeProject.contractorCompany,
                            executorName = activeProject.surveyorName,
                            status = FieldConstants.riserStatuses[1]
                        )
                    },
                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
                    text = { Text("ثبت علمک") },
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
            } else {
                // Search & Privacy banner
                Column(modifier = Modifier.padding(16.dp, 12.dp, 16.dp, 6.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        label = { Text("جستجو بر اساس شماره علمک، اشتراک، مالک یا آدرس") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (!canViewPrivateOwners) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "اطلاعات خصوصی مالکین (نام، تلفن، پرونده) محافظت‌شده است.",
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = {
                                    if (appLockEnabled) showUnlockDialog = true else onSetOwnerUnlocked(true)
                                }) {
                                    Text("نمایش با مجوز")
                                }
                            }
                        }
                    }
                }

                if (filtered.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Default.PrecisionManufacturing, contentDescription = null, tint = GasGreenPrimary, modifier = Modifier.height(64.dp))
                        Spacer(Modifier.height(12.dp))
                        Text("علمکی یافت نشد", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "شماره علمک در هر پروژه یکتا بررسی می‌شود و امکان ثبت اطلاعات مالکین و وضعیت ۱۲گانه وجود دارد.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 90.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(filtered, key = { it.id }) { item ->
                            val statusColor = when (item.status) {
                                "گازدار", "نصب کنتور", "تست‌شده" -> GasGreenPrimary
                                in FieldConstants.incompleteRiserStatuses -> GasDangerRed
                                else -> GasNavySecondary
                            }
                            val ownerText = if (canViewPrivateOwners) {
                                "${item.ownerFirstName} ${item.ownerLastName}".trim().ifBlank { "ثبت‌نشده" }
                            } else {
                                SecurityCryptoUtils.maskSensitiveText("${item.ownerFirstName} ${item.ownerLastName}".trim())
                            }
                            val phoneText = if (canViewPrivateOwners) item.phoneNumber.ifBlank { "—" }
                            else SecurityCryptoUtils.maskSensitiveText(item.phoneNumber)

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
                                            StatusChip("علمک ${item.riserNumber}", GasNavySecondary)
                                            StatusChip(item.status, statusColor)
                                        }
                                        Row {
                                            IconButton(onClick = { editingItem = item }) {
                                                Icon(Icons.Default.Edit, contentDescription = "ویرایش علمک")
                                            }
                                            IconButton(onClick = { deletingItem = item }) {
                                                Icon(Icons.Default.Delete, contentDescription = "حذف علمک", tint = GasDangerRed)
                                            }
                                        }
                                    }
                                    Text(
                                        text = "مالک: $ownerText | اشتراک: ${item.subscriptionNumber.ifBlank { "—" }} | تماس: $phoneText",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = "آدرس: ${item.streetName} ${item.alleyName} پلاک ${item.buildingPlaque} (${item.propertyType})",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    Text(
                                        text = "قطر: ${item.riserDiameter} | طول: ${ShamsiDateUtils.formatNumber(item.executedLength)} م | فاصله از جدول/دیوار: ${item.distanceFromCurbOrWall.ifBlank { "—" }}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (item.lat == null || item.lon == null) {
                                        Text(
                                            text = "هشدار: مختصات GPS این علمک هنوز ثبت نشده است.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = GasAmberAccent
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingItem?.let { initial ->
        RiserFormDialog(
            initial = initial,
            onDismiss = { editingItem = null },
            onSave = { saved -> onSaveRiser(saved) { editingItem = null } }
        )
    }

    deletingItem?.let { target ->
        ConfirmDeleteDialog(
            title = "حذف علمک",
            message = "آیا از حذف علمک شماره «${target.riserNumber}» اطمینان دارید؟",
            onConfirm = {
                onDeleteRiser(target)
                deletingItem = null
            },
            onDismiss = { deletingItem = null }
        )
    }

    if (showUnlockDialog) {
        var pinInput by remember { mutableStateOf("") }
        var err by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showUnlockDialog = false },
            title = { Text("تأیید مجوز دسترسی به اطلاعات مالکین") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("برای مشاهده نام و شماره تماس مالکین، رمز عبور PIN را وارد کنید.")
                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = { pinInput = it },
                        label = { Text("کد PIN") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (err != null) Text(err!!, color = GasDangerRed, style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (onVerifyPin(pinInput)) {
                        onSetOwnerUnlocked(true)
                        showUnlockDialog = false
                    } else {
                        err = "رمز PIN اشتباه است."
                    }
                }) { Text("تأیید") }
            },
            dismissButton = {
                TextButton(onClick = { showUnlockDialog = false }) { Text("انصراف") }
            }
        )
    }
}

@Composable
private fun RiserFormDialog(
    initial: RiserEntity,
    onDismiss: () -> Unit,
    onSave: (RiserEntity) -> Unit
) {
    var riserNumber by remember { mutableStateOf(initial.riserNumber) }
    var subscriptionNumber by remember { mutableStateOf(initial.subscriptionNumber) }
    var fileNumber by remember { mutableStateOf(initial.fileNumber) }
    var ownerFirstName by remember { mutableStateOf(initial.ownerFirstName) }
    var ownerLastName by remember { mutableStateOf(initial.ownerLastName) }
    var fullAddress by remember { mutableStateOf(initial.fullAddress) }
    var streetName by remember { mutableStateOf(initial.streetName) }
    var alleyName by remember { mutableStateOf(initial.alleyName) }
    var buildingPlaque by remember { mutableStateOf(initial.buildingPlaque) }
    var phoneNumber by remember { mutableStateOf(initial.phoneNumber) }
    var propertyType by remember { mutableStateOf(initial.propertyType) }
    var riserDiameter by remember { mutableStateOf(initial.riserDiameter) }
    var pipeMaterial by remember { mutableStateOf(initial.pipeMaterial) }
    var executedLength by remember { mutableStateOf(initial.executedLength.toString()) }
    var mainLineConnectionPoint by remember { mutableStateOf(initial.mainLineConnectionPoint) }
    var connectionWeldNumber by remember { mutableStateOf(initial.connectionWeldNumber) }
    var connectionType by remember { mutableStateOf(initial.connectionType) }
    var distanceFromCurbOrWall by remember { mutableStateOf(initial.distanceFromCurbOrWall) }
    var lat by remember { mutableStateOf(initial.lat) }
    var lon by remember { mutableStateOf(initial.lon) }
    var utmE by remember { mutableStateOf(initial.utmEasting) }
    var utmN by remember { mutableStateOf(initial.utmNorthing) }
    var utmZone by remember { mutableStateOf(initial.utmZone) }
    var executionDate by remember { mutableStateOf(initial.executionDateShamsi) }
    var contractorName by remember { mutableStateOf(initial.contractorName) }
    var executorName by remember { mutableStateOf(initial.executorName) }
    var status by remember { mutableStateOf(initial.status) }
    var photoUri by remember { mutableStateOf(initial.photoUri) }
    var description by remember { mutableStateOf(initial.description) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id == 0L) "ثبت علمک جدید" else "ویرایش مشخصات علمک") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = riserNumber, onValueChange = { riserNumber = it }, label = { Text("شماره علمک (یکتا) *") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = subscriptionNumber, onValueChange = { subscriptionNumber = it }, label = { Text("شماره اشتراک") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = fileNumber, onValueChange = { fileNumber = it }, label = { Text("شماره پرونده") }, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = ownerFirstName, onValueChange = { ownerFirstName = it }, label = { Text("نام مالک") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = ownerLastName, onValueChange = { ownerLastName = it }, label = { Text("نام خانوادگی") }, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(
                    value = phoneNumber,
                    onValueChange = { phoneNumber = it },
                    label = { Text("شماره تماس مالک") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = streetName, onValueChange = { streetName = it }, label = { Text("خیابان") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = alleyName, onValueChange = { alleyName = it }, label = { Text("کوچه") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = buildingPlaque, onValueChange = { buildingPlaque = it }, label = { Text("پلاک") }, modifier = Modifier.weight(0.7f))
                }
                OutlinedTextField(value = fullAddress, onValueChange = { fullAddress = it }, label = { Text("آدرس کامل") }, modifier = Modifier.fillMaxWidth())
                DropdownSelectorField("نوع ملک", propertyType, FieldConstants.propertyTypes, { propertyType = it })
                DropdownSelectorField("وضعیت علمک", status, FieldConstants.riserStatuses, { status = it })
                DropdownSelectorField("قطر لوله علمک", riserDiameter, FieldConstants.riserDiameters, { riserDiameter = it })
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = pipeMaterial, onValueChange = { pipeMaterial = it }, label = { Text("جنس لوله") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(
                        value = executedLength,
                        onValueChange = { executedLength = it },
                        label = { Text("طول اجراشده (متر)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(value = mainLineConnectionPoint, onValueChange = { mainLineConnectionPoint = it }, label = { Text("محل اتصال به خط اصلی") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = connectionWeldNumber, onValueChange = { connectionWeldNumber = it }, label = { Text("شماره جوش اتصال") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = connectionType, onValueChange = { connectionType = it }, label = { Text("نوع اتصال") }, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = distanceFromCurbOrWall, onValueChange = { distanceFromCurbOrWall = it }, label = { Text("فاصله از جدول یا دیوار (مثال: 1.5م از جدول)") }, modifier = Modifier.fillMaxWidth())
                ShamsiDateField("تاریخ اجرا", executionDate, { executionDate = it })
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = contractorName, onValueChange = { contractorName = it }, label = { Text("نام پیمانکار") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = executorName, onValueChange = { executorName = it }, label = { Text("نام مجری") }, modifier = Modifier.weight(1f))
                }
                GpsCaptureCard(
                    title = "مختصات GPS محل علمک",
                    lat = lat, lon = lon, utmEasting = utmE, utmNorthing = utmN, utmZone = utmZone,
                    onCoordinatesChanged = { la, lo, e, n, z ->
                        lat = la; lon = lo; utmE = e; utmN = n; utmZone = z
                    }
                )
                PhotoAttachmentPicker(photoUri = photoUri, onPhotoSelected = { photoUri = it }, label = "عکس محل علمک")
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("توضیحات") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                if (errorMsg != null) {
                    Text(errorMsg!!, color = GasDangerRed, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val len = ShamsiDateUtils.toEnglishDigits(executedLength).toDoubleOrNull() ?: 0.0
                if (riserNumber.isBlank()) {
                    errorMsg = "شماره علمک الزامی است."
                    return@Button
                }
                if (len < 0.0) {
                    errorMsg = "طول اجراشده نمی‌تواند منفی باشد."
                    return@Button
                }
                onSave(
                    initial.copy(
                        riserNumber = riserNumber.trim(),
                        subscriptionNumber = subscriptionNumber.trim(),
                        fileNumber = fileNumber.trim(),
                        ownerFirstName = ownerFirstName.trim(),
                        ownerLastName = ownerLastName.trim(),
                        fullAddress = fullAddress.trim(),
                        streetName = streetName.trim(),
                        alleyName = alleyName.trim(),
                        buildingPlaque = buildingPlaque.trim(),
                        phoneNumber = phoneNumber.trim(),
                        propertyType = propertyType,
                        riserDiameter = riserDiameter,
                        pipeMaterial = pipeMaterial.trim(),
                        executedLength = len,
                        mainLineConnectionPoint = mainLineConnectionPoint.trim(),
                        connectionWeldNumber = connectionWeldNumber.trim(),
                        connectionType = connectionType.trim(),
                        distanceFromCurbOrWall = distanceFromCurbOrWall.trim(),
                        lat = lat,
                        lon = lon,
                        utmEasting = utmE,
                        utmNorthing = utmN,
                        utmZone = utmZone,
                        executionDateShamsi = executionDate.trim(),
                        contractorName = contractorName.trim(),
                        executorName = executorName.trim(),
                        status = status,
                        photoUri = photoUri,
                        description = description.trim()
                    )
                )
            }) { Text("ثبت علمک") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("انصراف") }
        }
    )
}
