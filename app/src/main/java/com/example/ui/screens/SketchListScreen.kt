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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PictureAsPdf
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.FieldConstants
import com.example.data.local.entity.ProjectEntity
import com.example.data.local.entity.SketchDocumentEntity
import com.example.reports.PdfPageSize
import com.example.reports.ReportExportHelper
import com.example.sketch.SketchSerializer
import com.example.ui.components.BardashtYarTopBar
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.DropdownSelectorField
import com.example.ui.components.NoActiveProjectBanner
import com.example.ui.components.StatusChip
import com.example.ui.theme.GasDangerRed
import com.example.ui.theme.GasGreenPrimary
import com.example.ui.theme.GasNavySecondary
import com.example.util.ShamsiDateUtils
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun SketchListScreen(
    activeProject: ProjectEntity?,
    sketches: List<SketchDocumentEntity>,
    onCreateSketch: suspend (SketchDocumentEntity) -> Long,
    onOpenSketch: (Long) -> Unit,
    onDeleteSketch: (SketchDocumentEntity) -> Unit,
    onExportSketchPdf: suspend (SketchDocumentEntity, PdfPageSize) -> Result<File>,
    onEmitMessage: (String) -> Unit,
    onGoToProjects: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showCreateDialog by remember { mutableStateOf(false) }
    var deletingSketch by remember { mutableStateOf<SketchDocumentEntity?>(null) }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            BardashtYarTopBar(
                title = "کروکی‌های دیجیتال هوشمند",
                activeProject = activeProject,
                onBack = onBack
            )
        },
        floatingActionButton = {
            if (activeProject != null) {
                ExtendedFloatingActionButton(
                    onClick = { showCreateDialog = true },
                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
                    text = { Text("کروکی جدید") },
                    containerColor = GasGreenPrimary,
                    contentColor = Color.White,
                    modifier = Modifier.testTag("add_sketch_fab")
                )
            }
        }
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            if (activeProject == null) {
                NoActiveProjectBanner(onGoToProjects)
            } else if (sketches.isEmpty()) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Default.Draw, contentDescription = null, tint = GasGreenPrimary, modifier = Modifier.height(64.dp))
                    Spacer(Modifier.height(12.dp))
                    Text("هنوز کروکی ترسیم نشده است", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "با محیط مهندسی کروکی دیجیتال، مسیر لوله، جوش‌ها، علمک‌ها و فاصله از جدول و دیوار را دقیق رسم و به PDF تبدیل کنید.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 90.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(sketches, key = { it.id }) { sk ->
                        val elemCount = remember(sk.elementsJson) { SketchSerializer.decode(sk.elementsJson).size }
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenSketch(sk.id) },
                            elevation = CardDefaults.cardElevation(2.dp)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        StatusChip("مقیاس ${sk.scaleText}", GasNavySecondary)
                                        StatusChip("${ShamsiDateUtils.toPersianDigits(elemCount.toString())} المان", GasGreenPrimary)
                                    }
                                    Row {
                                        IconButton(onClick = {
                                            scope.launch {
                                                onExportSketchPdf(sk, PdfPageSize.A4)
                                                    .onSuccess { file ->
                                                        ReportExportHelper.shareFile(context, file, "application/pdf", "ارسال PDF کروکی")
                                                    }
                                                    .onFailure { onEmitMessage("خطا در تولید PDF کروکی") }
                                            }
                                        }) {
                                            Icon(Icons.Default.PictureAsPdf, contentDescription = "خروجی PDF", tint = GasNavySecondary)
                                        }
                                        IconButton(onClick = { onOpenSketch(sk.id) }) {
                                            Icon(Icons.Default.Edit, contentDescription = "ویرایش کروکی")
                                        }
                                        IconButton(onClick = { deletingSketch = sk }) {
                                            Icon(Icons.Default.Delete, contentDescription = "حذف کروکی", tint = GasDangerRed)
                                        }
                                    }
                                }
                                Text(sk.title, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "خیابان: ${sk.streetName.ifBlank { "—" }} | کوچه: ${sk.alleyName.ifBlank { "—" }}",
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

    if (showCreateDialog && activeProject != null) {
        var title by remember { mutableStateOf("کروکی مسیر ${sketches.size + 1}") }
        var street by remember { mutableStateOf("") }
        var alley by remember { mutableStateOf("") }
        var scale by remember { mutableStateOf("1:200") }
        var notes by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("ایجاد کروکی دیجیتال جدید") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("عنوان کروکی *") }, modifier = Modifier.fillMaxWidth())
                    DropdownSelectorField("مقیاس نقشه", scale, FieldConstants.sketchScales, { scale = it })
                    OutlinedTextField(value = street, onValueChange = { street = it }, label = { Text("نام خیابان") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = alley, onValueChange = { alley = it }, label = { Text("نام کوچه") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("توضیحات فنی") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    val doc = SketchDocumentEntity(
                        projectId = activeProject.id,
                        title = title.trim().ifBlank { "کروکی بدون عنوان" },
                        scaleText = scale,
                        streetName = street.trim(),
                        alleyName = alley.trim(),
                        technicalNotes = notes.trim()
                    )
                    showCreateDialog = false
                    scope.launch {
                        val id = onCreateSketch(doc)
                        onOpenSketch(id)
                    }
                }) { Text("شروع رسم کروکی") }
            },
            dismissButton = { TextButton(onClick = { showCreateDialog = false }) { Text("انصراف") } }
        )
    }

    deletingSketch?.let { target ->
        ConfirmDeleteDialog(
            title = "حذف کروکی",
            message = "آیا از حذف کروکی «${target.title}» اطمینان دارید؟",
            onConfirm = { onDeleteSketch(target); deletingSketch = null },
            onDismiss = { deletingSketch = null }
        )
    }
}
