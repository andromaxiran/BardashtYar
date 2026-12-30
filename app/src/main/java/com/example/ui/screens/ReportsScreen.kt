package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Preview
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.FieldConstants
import com.example.data.local.entity.ProjectEntity
import com.example.reports.PdfPageSize
import com.example.reports.ReportExportHelper
import com.example.reports.ReportFilter
import com.example.reports.ReportType
import com.example.ui.components.BardashtYarTopBar
import com.example.ui.components.DropdownSelectorField
import com.example.ui.components.NoActiveProjectBanner
import com.example.ui.components.SectionCard
import com.example.ui.components.ShamsiDateField
import com.example.ui.theme.GasGreenPrimary
import com.example.ui.theme.GasNavySecondary
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun ReportsScreen(
    projects: List<ProjectEntity>,
    activeProject: ProjectEntity?,
    hasAnyProjectData: Boolean,
    onSelectProject: (Long) -> Unit,
    onGeneratePdf: suspend (ReportFilter) -> Result<File>,
    onGenerateExcel: suspend (ReportFilter) -> Result<File>,
    onGenerateCsv: suspend (ReportFilter) -> Result<File>,
    onEmitMessage: (String) -> Unit,
    onGoToProjects: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var reportType by remember { mutableStateOf(ReportType.FULL_PROJECT) }
    var pageSize by remember { mutableStateOf(PdfPageSize.A4) }
    var startDate by remember { mutableStateOf("") }
    var endDate by remember { mutableStateOf("") }
    var executionArea by remember { mutableStateOf("") }
    var pipeType by remember { mutableStateOf("") }
    var diameter by remember { mutableStateOf("") }
    var riserStatus by remember { mutableStateOf("") }
    var welderName by remember { mutableStateOf("") }
    var fittingType by remember { mutableStateOf("") }
    var showFilters by remember { mutableStateOf(false) }

    var isGenerating by remember { mutableStateOf(false) }
    var lastGeneratedFile by remember { mutableStateOf<File?>(null) }
    var lastMimeType by remember { mutableStateOf("application/pdf") }
    var previewBitmaps by remember { mutableStateOf<List<Bitmap>>(emptyList()) }
    var showPreviewDialog by remember { mutableStateOf(false) }

    val saveDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("*/*")
    ) { uri ->
        val file = lastGeneratedFile
        if (uri != null && file != null) {
            val ok = ReportExportHelper.copyFileToUri(context, file, uri)
            onEmitMessage(if (ok) "فایل گزارش در حافظه گوشی ذخیره شد." else "خطا در ذخیره فایل.")
        }
    }

    fun currentFilter(forceFull: Boolean = false): ReportFilter = ReportFilter(
        projectId = activeProject?.id ?: 0L,
        reportType = if (forceFull) ReportType.FULL_PROJECT else reportType,
        startDateShamsi = startDate,
        endDateShamsi = endDate,
        executionArea = executionArea,
        pipeType = pipeType,
        diameter = diameter,
        riserStatus = riserStatus,
        welderName = welderName,
        fittingType = fittingType,
        pageSize = pageSize
    )

    fun runGeneratePdf(forceFull: Boolean = false) {
        if (!hasAnyProjectData) {
            onEmitMessage("هنوز اطلاعاتی در این پروژه ثبت نشده است. ابتدا داده‌های میدانی را ثبت کنید.")
            return
        }
        isGenerating = true
        scope.launch {
            onGeneratePdf(currentFilter(forceFull))
                .onSuccess { file ->
                    lastGeneratedFile = file
                    lastMimeType = "application/pdf"
                    onEmitMessage("فایل PDF آماده شد: ${file.name}")
                }
                .onFailure { err ->
                    onEmitMessage("خطا در تولید PDF: ${err.localizedMessage}")
                }
            isGenerating = false
        }
    }

    fun runGenerateExcel() {
        if (!hasAnyProjectData) {
            onEmitMessage("هنوز اطلاعاتی در این پروژه ثبت نشده است. ابتدا داده‌های میدانی را ثبت کنید.")
            return
        }
        isGenerating = true
        scope.launch {
            onGenerateExcel(currentFilter(false))
                .onSuccess { file ->
                    lastGeneratedFile = file
                    lastMimeType = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                    onEmitMessage("فایل اکسل واقعی (۱۲ شیت XLSX) آماده شد: ${file.name}")
                }
                .onFailure { err ->
                    onEmitMessage("خطا در تولید Excel: ${err.localizedMessage}")
                }
            isGenerating = false
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            BardashtYarTopBar(
                title = "ماژول حرفه‌ای گزارش‌گیری",
                activeProject = activeProject,
                onBack = onBack
            )
        }
    ) { innerPadding ->
        if (activeProject == null) {
            Column(modifier = Modifier.padding(innerPadding)) {
                NoActiveProjectBanner(onGoToProjects)
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 1-Click Full Project Report Card
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = GasNavySecondary),
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "گزارش کامل پروژه با یک کلیک",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "شامل سربرگ رسمی، جداول خطوط لوله، جوش‌ها، جوشکاران، اتصالات، علمک‌ها، مغایرت‌ها و صفحات مجزای کروکی As-Built",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { runGeneratePdf(forceFull = true) },
                                    enabled = !isGenerating,
                                    colors = ButtonDefaults.buttonColors(containerColor = GasGreenPrimary),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("PDF کامل")
                                }
                                OutlinedButton(
                                    onClick = { runGenerateExcel() },
                                    enabled = !isGenerating,
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.TableChart, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Excel ۱۲ شیت")
                                }
                            }
                        }
                    }
                }

                // Report Config & Filters
                item {
                    SectionCard {
                        Text("تنظیمات و نوع گزارش", style = MaterialTheme.typography.titleMedium)

                        if (projects.size > 1) {
                            DropdownSelectorField(
                                label = "پروژه",
                                selectedValue = activeProject.name,
                                options = projects.map { it.name },
                                onSelected = { name ->
                                    projects.firstOrNull { it.name == name }?.let { onSelectProject(it.id) }
                                }
                            )
                        }

                        DropdownSelectorField(
                            label = "نوع گزارش",
                            selectedValue = reportType.persianTitle,
                            options = ReportType.entries.map { it.persianTitle },
                            onSelected = { label ->
                                reportType = ReportType.entries.first { it.persianTitle == label }
                            }
                        )

                        DropdownSelectorField(
                            label = "اندازه صفحه چاپ PDF",
                            selectedValue = pageSize.label,
                            options = PdfPageSize.entries.map { it.label },
                            onSelected = { lbl ->
                                pageSize = PdfPageSize.entries.first { it.label == lbl }
                            }
                        )

                        OutlinedButton(
                            onClick = { showFilters = !showFilters },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.FilterList, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(if (showFilters) "بستن فیلترهای انتخابی" else "انتخاب فیلترهای گزارش (تاریخ، قطر، علمک، جوشکار...)")
                        }

                        if (showFilters) {
                            ShamsiDateField("از تاریخ شمسی", startDate, { startDate = it })
                            ShamsiDateField("تا تاریخ شمسی", endDate, { endDate = it })
                            OutlinedTextField(value = executionArea, onValueChange = { executionArea = it }, label = { Text("محدوده اجرایی / خیابان") }, modifier = Modifier.fillMaxWidth())
                            DropdownSelectorField("نوع لوله", pipeType.ifBlank { "همه" }, listOf("همه") + FieldConstants.pipeTypes, { pipeType = if (it == "همه") "" else it })
                            DropdownSelectorField("قطر لوله", diameter.ifBlank { "همه" }, listOf("همه") + FieldConstants.pipeDiameters, { diameter = if (it == "همه") "" else it })
                            DropdownSelectorField("وضعیت علمک", riserStatus.ifBlank { "همه" }, listOf("همه") + FieldConstants.riserStatuses, { riserStatus = if (it == "همه") "" else it })
                            OutlinedTextField(value = welderName, onValueChange = { welderName = it }, label = { Text("نام جوشکار") }, modifier = Modifier.fillMaxWidth())
                            DropdownSelectorField("نوع اتصال", fittingType.ifBlank { "همه" }, listOf("همه") + FieldConstants.fittingTypes, { fittingType = if (it == "همه") "" else it })
                        }
                    }
                }

                // Two Large Primary Export Buttons
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { runGeneratePdf(false) },
                            enabled = !isGenerating,
                            colors = ButtonDefaults.buttonColors(containerColor = GasNavySecondary),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(58.dp)
                                .testTag("generate_pdf_btn")
                        ) {
                            if (isGenerating) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                                Spacer(Modifier.width(8.dp))
                            } else {
                                Icon(Icons.Default.PictureAsPdf, contentDescription = null)
                                Spacer(Modifier.width(10.dp))
                            }
                            Text("دریافت گزارش PDF", style = MaterialTheme.typography.titleMedium)
                        }

                        Button(
                            onClick = { runGenerateExcel() },
                            enabled = !isGenerating,
                            colors = ButtonDefaults.buttonColors(containerColor = GasGreenPrimary),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(58.dp)
                                .testTag("generate_excel_btn")
                        ) {
                            Icon(Icons.Default.TableChart, contentDescription = null)
                            Spacer(Modifier.width(10.dp))
                            Text("دریافت گزارش Excel", style = MaterialTheme.typography.titleMedium)
                        }

                        OutlinedButton(
                            onClick = {
                                if (!hasAnyProjectData) {
                                    onEmitMessage("هنوز اطلاعاتی ثبت نشده است.")
                                    return@OutlinedButton
                                }
                                isGenerating = true
                                scope.launch {
                                    onGenerateCsv(currentFilter(false))
                                        .onSuccess { file ->
                                            lastGeneratedFile = file
                                            lastMimeType = "text/csv"
                                            onEmitMessage("فایل CSV آماده شد: ${file.name}")
                                        }
                                        .onFailure { onEmitMessage("خطا در تولید CSV") }
                                    isGenerating = false
                                }
                            },
                            enabled = !isGenerating,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("خروجی CSV (متنی سازگار با اکسل)")
                        }
                    }
                }

                // Generated File Action Panel (Preview, Save, Share, Print)
                lastGeneratedFile?.let { file ->
                    item {
                        SectionCard {
                            Text("فایل آماده شده: ${file.name}", style = MaterialTheme.typography.titleSmall, color = GasGreenPrimary)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (file.extension.equals("pdf", ignoreCase = true)) {
                                    OutlinedButton(
                                        onClick = {
                                            scope.launch {
                                                previewBitmaps = ReportExportHelper.renderPdfPreviewPages(file)
                                                showPreviewDialog = true
                                            }
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Default.Preview, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("پیش‌نمایش")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            ReportExportHelper.printPdfFile(context, file, "چاپ گزارش برداشت‌یار")
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("چاپ")
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { saveDocumentLauncher.launch(file.name) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("ذخیره در گوشی")
                                }
                                Button(
                                    onClick = {
                                        ReportExportHelper.shareFile(context, file, lastMimeType, "اشتراک‌گذاری / ارسال گزارش")
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = GasNavySecondary),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("اشتراک‌گذاری / ارسال")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPreviewDialog) {
        AlertDialog(
            onDismissRequest = { showPreviewDialog = false },
            title = { Text("پیش‌نمایش صفحات PDF") },
            text = {
                if (previewBitmaps.isEmpty()) {
                    Text("امکان نمایش صفحات وجود ندارد.")
                } else {
                    LazyColumn(
                        modifier = Modifier.height(440.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(previewBitmaps) { bmp ->
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "صفحه گزارش",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(bmp.width.toFloat() / bmp.height.toFloat())
                                    .background(Color.White)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { showPreviewDialog = false }) { Text("بستن") }
            }
        )
    }
}
