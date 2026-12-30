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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FolderOpen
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.FieldConstants
import com.example.data.local.entity.ProjectEntity
import com.example.ui.components.BardashtYarTopBar
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.DropdownSelectorField
import com.example.ui.components.ShamsiDateField
import com.example.ui.components.StatusChip
import com.example.ui.theme.GasDangerRed
import com.example.ui.theme.GasGreenPrimary
import com.example.ui.theme.GasNavySecondary
import com.example.util.ShamsiDateUtils

@Composable
fun ProjectsScreen(
    projects: List<ProjectEntity>,
    activeProject: ProjectEntity?,
    defaultSurveyorName: String,
    defaultCompany: String,
    onSelectProject: (Long) -> Unit,
    onSaveProject: (ProjectEntity) -> Unit,
    onDeleteProject: (ProjectEntity) -> Unit,
    onBack: () -> Unit
) {
    var editingProject by remember { mutableStateOf<ProjectEntity?>(null) }
    var deletingProject by remember { mutableStateOf<ProjectEntity?>(null) }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            BardashtYarTopBar(
                title = "مدیریت پروژه‌ها",
                activeProject = activeProject,
                onBack = onBack
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    editingProject = ProjectEntity(
                        name = "",
                        contractNumber = "",
                        agreementNumber = "",
                        contractorCompany = defaultCompany,
                        employer = "شرکت گاز استان",
                        gasRegion = "",
                        supervisorName = "",
                        siteManagerName = "",
                        surveyorName = defaultSurveyorName,
                        startDateShamsi = ShamsiDateUtils.todayShamsiIso(),
                        endDateShamsi = "",
                        geographicArea = "",
                        projectType = FieldConstants.projectTypes.first()
                    )
                },
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("پروژه جدید") },
                containerColor = GasGreenPrimary,
                contentColor = Color.White,
                modifier = Modifier.testTag("add_project_fab")
            )
        }
    ) { innerPadding ->
        if (projects.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Default.FolderOpen, contentDescription = null, tint = GasGreenPrimary, modifier = Modifier.height(64.dp))
                Spacer(Modifier.height(12.dp))
                Text("هیچ پروژه‌ای ثبت نشده است", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                Text(
                    "برای شروع برداشت میدانی، اولین پروژه شبکه گاز را با دکمه «پروژه جدید» ایجاد کنید.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 90.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(projects, key = { it.id }) { proj ->
                    val isActive = proj.id == activeProject?.id
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectProject(proj.id) },
                        colors = CardDefaults.cardColors(
                            containerColor = if (isActive) GasNavySecondary.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surface
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    StatusChip(proj.projectType, GasNavySecondary)
                                    if (isActive) StatusChip("پروژه فعال", GasGreenPrimary)
                                }
                                Row {
                                    IconButton(onClick = { editingProject = proj }) {
                                        Icon(Icons.Default.Edit, contentDescription = "ویرایش پروژه")
                                    }
                                    IconButton(onClick = { deletingProject = proj }) {
                                        Icon(Icons.Default.Delete, contentDescription = "حذف پروژه", tint = GasDangerRed)
                                    }
                                }
                            }
                            Text(proj.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "شماره قرارداد: ${proj.contractNumber} | پیمان: ${proj.agreementNumber.ifBlank { "—" }}",
                                style = MaterialTheme.typography.bodySmall
                            )
                            Text(
                                "کارفرما: ${proj.employer} | پیمانکار: ${proj.contractorCompany}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                "ناظر: ${proj.supervisorName.ifBlank { "—" }} | برداشتکار: ${proj.surveyorName} | تاریخ: ${proj.startDateShamsi}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (!isActive) {
                                OutlinedButton(
                                    onClick = { onSelectProject(proj.id) },
                                    modifier = Modifier.align(Alignment.End)
                                ) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text("انتخاب به‌عنوان پروژه فعال")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingProject?.let { initial ->
        ProjectFormDialog(
            initial = initial,
            onDismiss = { editingProject = null },
            onSave = { saved ->
                onSaveProject(saved)
                editingProject = null
            }
        )
    }

    deletingProject?.let { target ->
        ConfirmDeleteDialog(
            title = "حذف پروژه",
            message = "آیا از حذف پروژه «${target.name}» و تمام داده‌های آن اطمینان دارید؟ این عمل قابل بازگشت نیست.",
            onConfirm = {
                onDeleteProject(target)
                deletingProject = null
            },
            onDismiss = { deletingProject = null }
        )
    }
}

@Composable
private fun ProjectFormDialog(
    initial: ProjectEntity,
    onDismiss: () -> Unit,
    onSave: (ProjectEntity) -> Unit
) {
    var name by remember { mutableStateOf(initial.name) }
    var contractNumber by remember { mutableStateOf(initial.contractNumber) }
    var agreementNumber by remember { mutableStateOf(initial.agreementNumber) }
    var contractorCompany by remember { mutableStateOf(initial.contractorCompany) }
    var employer by remember { mutableStateOf(initial.employer) }
    var gasRegion by remember { mutableStateOf(initial.gasRegion) }
    var supervisorName by remember { mutableStateOf(initial.supervisorName) }
    var siteManagerName by remember { mutableStateOf(initial.siteManagerName) }
    var surveyorName by remember { mutableStateOf(initial.surveyorName) }
    var startDate by remember { mutableStateOf(initial.startDateShamsi) }
    var endDate by remember { mutableStateOf(initial.endDateShamsi) }
    var geographicArea by remember { mutableStateOf(initial.geographicArea) }
    var projectType by remember { mutableStateOf(initial.projectType) }
    var description by remember { mutableStateOf(initial.description) }
    var isActive by remember { mutableStateOf(initial.isActive) }
    var formError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id == 0L) "ایجاد پروژه جدید" else "ویرایش پروژه") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("نام پروژه *") },
                    modifier = Modifier.fillMaxWidth().testTag("project_name_input")
                )
                OutlinedTextField(
                    value = contractNumber,
                    onValueChange = { contractNumber = it },
                    label = { Text("شماره قرارداد *") },
                    modifier = Modifier.fillMaxWidth().testTag("project_contract_input")
                )
                OutlinedTextField(value = agreementNumber, onValueChange = { agreementNumber = it }, label = { Text("شماره پیمان") }, modifier = Modifier.fillMaxWidth())
                DropdownSelectorField("نوع پروژه", projectType, FieldConstants.projectTypes, { projectType = it })
                OutlinedTextField(value = employer, onValueChange = { employer = it }, label = { Text("کارفرما") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = contractorCompany, onValueChange = { contractorCompany = it }, label = { Text("شرکت پیمانکار") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = gasRegion, onValueChange = { gasRegion = it }, label = { Text("منطقه شرکت گاز") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = supervisorName, onValueChange = { supervisorName = it }, label = { Text("نام ناظر") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = siteManagerName, onValueChange = { siteManagerName = it }, label = { Text("نام سرپرست کارگاه") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = surveyorName, onValueChange = { surveyorName = it }, label = { Text("نام برداشتکار") }, modifier = Modifier.fillMaxWidth())
                ShamsiDateField("تاریخ شروع (شمسی)", startDate, { startDate = it })
                ShamsiDateField("تاریخ پایان (شمسی)", endDate, { endDate = it })
                OutlinedTextField(value = geographicArea, onValueChange = { geographicArea = it }, label = { Text("محدوده جغرافیایی") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("توضیحات") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("پروژه در حال اجرا (فعال)", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = isActive, onCheckedChange = { isActive = it })
                }
                if (formError != null) {
                    Text(formError!!, color = GasDangerRed, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isBlank() || contractNumber.isBlank()) {
                        formError = "نام پروژه و شماره قرارداد الزامی است."
                        return@Button
                    }
                    onSave(
                        initial.copy(
                            name = name.trim(),
                            contractNumber = contractNumber.trim(),
                            agreementNumber = agreementNumber.trim(),
                            contractorCompany = contractorCompany.trim(),
                            employer = employer.trim(),
                            gasRegion = gasRegion.trim(),
                            supervisorName = supervisorName.trim(),
                            siteManagerName = siteManagerName.trim(),
                            surveyorName = surveyorName.trim(),
                            startDateShamsi = startDate.trim(),
                            endDateShamsi = endDate.trim(),
                            geographicArea = geographicArea.trim(),
                            projectType = projectType,
                            description = description.trim(),
                            isActive = isActive
                        )
                    )
                },
                modifier = Modifier.testTag("save_project_button")
            ) {
                Text("ذخیره پروژه")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("انصراف") }
        }
    )
}
