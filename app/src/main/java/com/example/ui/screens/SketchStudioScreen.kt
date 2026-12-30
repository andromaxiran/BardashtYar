package com.example.ui.screens

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AddLink
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.FieldConstants
import com.example.data.local.entity.FittingEntity
import com.example.data.local.entity.PipelineEntity
import com.example.data.local.entity.ProjectEntity
import com.example.data.local.entity.RiserEntity
import com.example.data.local.entity.SketchDocumentEntity
import com.example.data.local.entity.WeldEntity
import com.example.reports.PdfPageSize
import com.example.reports.ReportExportHelper
import com.example.sketch.SketchElement
import com.example.sketch.SketchElementType
import com.example.sketch.SketchPoint
import com.example.sketch.SketchSerializer
import com.example.sketch.SketchTool
import com.example.ui.components.BardashtYarTopBar
import com.example.ui.components.DropdownSelectorField
import com.example.ui.theme.GasAmberAccent
import com.example.ui.theme.GasDangerRed
import com.example.ui.theme.GasGreenPrimary
import com.example.ui.theme.GasNavySecondary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot

@Composable
fun SketchStudioScreen(
    sketchId: Long,
    activeProject: ProjectEntity?,
    pipelines: List<PipelineEntity>,
    welds: List<WeldEntity>,
    fittings: List<FittingEntity>,
    risers: List<RiserEntity>,
    autoSaveEnabled: Boolean,
    loadSketch: suspend (Long) -> SketchDocumentEntity?,
    onSaveSketch: suspend (SketchDocumentEntity, Boolean) -> Long,
    onExportPdf: suspend (SketchDocumentEntity, PdfPageSize) -> Result<File>,
    onEmitMessage: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val vazirTypeface = remember {
        ResourcesCompat.getFont(context, R.font.vazirmatn) ?: Typeface.DEFAULT
    }

    var loadedDoc by remember { mutableStateOf<SketchDocumentEntity?>(null) }
    var elements by remember { mutableStateOf<List<SketchElement>>(emptyList()) }
    var undoStack by remember { mutableStateOf<List<List<SketchElement>>>(emptyList()) }
    var redoStack by remember { mutableStateOf<List<List<SketchElement>>>(emptyList()) }

    var activeTool by remember { mutableStateOf(SketchTool.PIPE_LINE) }
    var panMode by remember { mutableStateOf(false) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }

    var selectedId by remember { mutableStateOf<String?>(null) }
    var dragStartWorld by remember { mutableStateOf<Offset?>(null) }
    var dragCurrentWorld by remember { mutableStateOf<Offset?>(null) }
    var polylinePoints by remember { mutableStateOf<List<SketchPoint>>(emptyList()) }

    var showDbLinkDialog by remember { mutableStateOf(false) }
    var showMetaDialog by remember { mutableStateOf(false) }
    var editingElement by remember { mutableStateOf<SketchElement?>(null) }
    var pendingNewPointElement by remember { mutableStateOf<SketchElement?>(null) }

    LaunchedEffect(sketchId) {
        val doc = loadSketch(sketchId)
        if (doc != null) {
            loadedDoc = doc
            elements = SketchSerializer.decode(doc.elementsJson)
        }
    }

    // Auto-save whenever elements change
    LaunchedEffect(elements, loadedDoc?.scaleText, loadedDoc?.northAngleDeg, loadedDoc?.technicalNotes) {
        val doc = loadedDoc ?: return@LaunchedEffect
        if (autoSaveEnabled) {
            delay(800L)
            val updated = doc.copy(elementsJson = SketchSerializer.encode(elements))
            onSaveSketch(updated, true)
        }
    }

    fun pushElements(next: List<SketchElement>) {
        undoStack = (undoStack + listOf(elements)).takeLast(30)
        redoStack = emptyList()
        elements = next
    }

    fun undo() {
        if (undoStack.isNotEmpty()) {
            redoStack = redoStack + listOf(elements)
            elements = undoStack.last()
            undoStack = undoStack.dropLast(1)
        }
    }

    fun redo() {
        if (redoStack.isNotEmpty()) {
            undoStack = undoStack + listOf(elements)
            elements = redoStack.last()
            redoStack = redoStack.dropLast(1)
        }
    }

    fun screenToWorld(pt: Offset): Offset =
        Offset((pt.x - panOffset.x) / zoom, (pt.y - panOffset.y) / zoom)

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            BardashtYarTopBar(
                title = loadedDoc?.title ?: "کروکی دیجیتال",
                activeProject = activeProject,
                onBack = onBack,
                actions = {
                    IconButton(onClick = { undo() }, enabled = undoStack.isNotEmpty()) {
                        Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "بازگشت مرحله")
                    }
                    IconButton(onClick = { redo() }, enabled = redoStack.isNotEmpty()) {
                        Icon(Icons.AutoMirrored.Filled.Redo, contentDescription = "تکرار مرحله")
                    }
                    IconButton(onClick = {
                        val doc = loadedDoc ?: return@IconButton
                        scope.launch {
                            val updated = doc.copy(elementsJson = SketchSerializer.encode(elements))
                            onSaveSketch(updated, false)
                            onEmitMessage("کروکی با موفقیت ذخیره شد.")
                        }
                    }) {
                        Icon(Icons.Default.Save, contentDescription = "ذخیره کروکی")
                    }
                    IconButton(onClick = {
                        val doc = loadedDoc ?: return@IconButton
                        scope.launch {
                            val updated = doc.copy(elementsJson = SketchSerializer.encode(elements))
                            onSaveSketch(updated, true)
                            onExportPdf(updated, PdfPageSize.A4)
                                .onSuccess { file ->
                                    ReportExportHelper.shareFile(context, file, "application/pdf", "خروجی PDF کروکی")
                                }
                                .onFailure { onEmitMessage("خطا در تولید PDF کروکی") }
                        }
                    }) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = "خروجی PDF")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Top Studio Action Strip (Scale, North, Pan/Zoom, DB Link, Metadata)
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { panMode = !panMode }) {
                            Icon(
                                Icons.Default.PanTool,
                                contentDescription = "جابه‌جایی صفحه",
                                tint = if (panMode) GasGreenPrimary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                        IconButton(onClick = { zoom = (zoom * 1.2f).coerceAtMost(3.5f) }) {
                            Icon(Icons.Default.ZoomIn, contentDescription = "بزرگنمایی")
                        }
                        IconButton(onClick = { zoom = (zoom / 1.2f).coerceAtLeast(0.45f) }) {
                            Icon(Icons.Default.ZoomOut, contentDescription = "کوچک‌نمایی")
                        }
                        IconButton(onClick = {
                            val doc = loadedDoc ?: return@IconButton
                            loadedDoc = doc.copy(northAngleDeg = (doc.northAngleDeg + 45f) % 360f)
                        }) {
                            Icon(Icons.Default.Explore, contentDescription = "چرخش شمال جغرافیایی")
                        }
                        IconButton(onClick = { showMetaDialog = true }) {
                            Icon(Icons.Default.Info, contentDescription = "مشخصات و مقیاس کروکی")
                        }
                    }

                    OutlinedButton(onClick = { showDbLinkDialog = true }) {
                        Icon(Icons.Default.AddLink, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("از دیتابیس", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            // Tool Selector Bar
            LazyRow(
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            ) {
                items(SketchTool.entries) { tool ->
                    FilterChip(
                        selected = !panMode && activeTool == tool,
                        onClick = {
                            panMode = false
                            activeTool = tool
                            if (tool != SketchTool.POLYLINE) polylinePoints = emptyList()
                        },
                        label = { Text(tool.persianTitle, style = MaterialTheme.typography.labelMedium) }
                    )
                }
            }

            // Active Polyline Finish Strip or Selected Element Strip
            if (polylinePoints.isNotEmpty()) {
                Surface(color = GasGreenPrimary.copy(alpha = 0.14f), modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("مسیر شکسته: ${polylinePoints.size} نقطه ثبت شد (برای افزودن نقطه روی صفحه لمس کنید)", style = MaterialTheme.typography.bodySmall)
                        Row {
                            TextButton(onClick = { polylinePoints = emptyList() }) { Text("لغو") }
                            Button(onClick = {
                                if (polylinePoints.size >= 2) {
                                    pushElements(
                                        elements + SketchElement(
                                            type = SketchElementType.POLYLINE,
                                            x1 = polylinePoints.first().x,
                                            y1 = polylinePoints.first().y,
                                            points = polylinePoints,
                                            label = "مسیر خط",
                                            colorHex = "#0F2A44",
                                            strokeWidth = 6f
                                        )
                                    )
                                }
                                polylinePoints = emptyList()
                            }) {
                                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("ثبت مسیر")
                            }
                        }
                    }
                }
            }

            val selectedEl = elements.firstOrNull { it.id == selectedId }
            if (selectedEl != null) {
                Surface(color = GasNavySecondary.copy(alpha = 0.1f), modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "انتخاب‌شده: ${selectedEl.label.ifBlank { selectedEl.type.name }}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Row {
                            TextButton(onClick = { editingElement = selectedEl }) { Text("ویرایش برچسب/ابعاد") }
                            IconButton(onClick = {
                                pushElements(elements.filterNot { it.id == selectedEl.id })
                                selectedId = null
                            }) {
                                Icon(Icons.Default.Delete, contentDescription = "حذف عنصر", tint = GasDangerRed)
                            }
                        }
                    }
                }
            }

            // White Engineering Drawing Canvas
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(8.dp)
                    .border(1.5.dp, GasNavySecondary, RoundedCornerShape(10.dp))
                    .background(Color.White, RoundedCornerShape(10.dp))
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(panMode, activeTool, zoom, panOffset, elements, selectedId) {
                            detectTapGestures(
                                onTap = { tapPos ->
                                    val w = screenToWorld(tapPos)
                                    if (panMode) return@detectTapGestures
                                    when (activeTool) {
                                        SketchTool.SELECT -> {
                                            selectedId = findNearestElement(elements, w)?.id
                                        }
                                        SketchTool.POLYLINE -> {
                                            polylinePoints = polylinePoints + SketchPoint(w.x, w.y)
                                        }
                                        SketchTool.RISER -> {
                                            pendingNewPointElement = SketchElement(
                                                type = SketchElementType.RISER_SYMBOL,
                                                x1 = w.x, y1 = w.y, label = "R-${elements.count { it.type == SketchElementType.RISER_SYMBOL } + 1}",
                                                colorHex = "#147A4B"
                                            )
                                        }
                                        SketchTool.TEE -> {
                                            pushElements(elements + SketchElement(type = SketchElementType.TEE_SYMBOL, x1 = w.x, y1 = w.y, label = "سه‌راهی"))
                                        }
                                        SketchTool.VALVE -> {
                                            pendingNewPointElement = SketchElement(
                                                type = SketchElementType.VALVE_SYMBOL,
                                                x1 = w.x, y1 = w.y, label = "شیر", colorHex = "#C62828"
                                            )
                                        }
                                        SketchTool.WELD -> {
                                            pendingNewPointElement = SketchElement(
                                                type = SketchElementType.WELD_SYMBOL,
                                                x1 = w.x, y1 = w.y, label = "W-${elements.count { it.type == SketchElementType.WELD_SYMBOL } + 1}",
                                                colorHex = "#D97706"
                                            )
                                        }
                                        SketchTool.FITTING -> {
                                            pendingNewPointElement = SketchElement(
                                                type = SketchElementType.FITTING_SYMBOL,
                                                x1 = w.x, y1 = w.y, label = "اتصال"
                                            )
                                        }
                                        SketchTool.LANDMARK -> {
                                            pendingNewPointElement = SketchElement(
                                                type = SketchElementType.LANDMARK_SYMBOL,
                                                x1 = w.x, y1 = w.y, label = "تیر برق / جدول"
                                            )
                                        }
                                        SketchTool.TEXT -> {
                                            pendingNewPointElement = SketchElement(
                                                type = SketchElementType.TEXT_LABEL,
                                                x1 = w.x, y1 = w.y, label = "خیابان / توضیح"
                                            )
                                        }
                                        else -> {}
                                    }
                                }
                            )
                        }
                        .pointerInput(panMode, activeTool, zoom, panOffset, elements, selectedId) {
                            detectDragGestures(
                                onDragStart = { start ->
                                    if (panMode) {
                                        dragStartWorld = start
                                    } else {
                                        val w = screenToWorld(start)
                                        if (activeTool == SketchTool.SELECT) {
                                            val hit = findNearestElement(elements, w)
                                            selectedId = hit?.id
                                            dragStartWorld = w
                                        } else if (activeTool in setOf(SketchTool.PIPE_LINE, SketchTool.ORTHO_LINE, SketchTool.DIMENSION, SketchTool.ANGLE)) {
                                            dragStartWorld = w
                                            dragCurrentWorld = w
                                        }
                                    }
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    if (panMode) {
                                        panOffset += dragAmount
                                    } else if (activeTool == SketchTool.SELECT && selectedId != null) {
                                        val dx = dragAmount.x / zoom
                                        val dy = dragAmount.y / zoom
                                        elements = elements.map { el ->
                                            if (el.id == selectedId) moveElement(el, dx, dy) else el
                                        }
                                    } else if (dragStartWorld != null) {
                                        val raw = screenToWorld(change.position)
                                        dragCurrentWorld = if (activeTool == SketchTool.ORTHO_LINE) {
                                            snapOrtho(dragStartWorld!!, raw)
                                        } else raw
                                    }
                                },
                                onDragEnd = {
                                    val s = dragStartWorld
                                    val e = dragCurrentWorld
                                    if (!panMode && s != null && e != null && hypot(e.x - s.x, e.y - s.y) > 14f) {
                                        val newEl = when (activeTool) {
                                            SketchTool.PIPE_LINE, SketchTool.ORTHO_LINE -> {
                                                val approxMeters = hypot(e.x - s.x, e.y - s.y) / 25f
                                                SketchElement(
                                                    type = SketchElementType.PIPE_LINE,
                                                    x1 = s.x, y1 = s.y, x2 = e.x, y2 = e.y,
                                                    label = "${"%.1f".format(java.util.Locale.US, approxMeters)} م",
                                                    subLabel = "63 mm",
                                                    colorHex = "#0F2A44",
                                                    strokeWidth = 6f
                                                )
                                            }
                                            SketchTool.DIMENSION -> {
                                                val approxMeters = hypot(e.x - s.x, e.y - s.y) / 25f
                                                SketchElement(
                                                    type = SketchElementType.DIMENSION_LINE,
                                                    x1 = s.x, y1 = s.y, x2 = e.x, y2 = e.y,
                                                    distanceText = "فاصله: ${"%.1f".format(java.util.Locale.US, approxMeters)} م",
                                                    colorHex = "#D97706",
                                                    strokeWidth = 3f
                                                )
                                            }
                                            SketchTool.ANGLE -> {
                                                val deg = ((atan2((e.y - s.y).toDouble(), (e.x - s.x).toDouble()) * 180.0 / Math.PI) + 360.0) % 360.0
                                                SketchElement(
                                                    type = SketchElementType.ANGLE_ARC,
                                                    x1 = s.x, y1 = s.y, x2 = e.x, y2 = e.y,
                                                    label = "${deg.toInt()}°",
                                                    colorHex = "#147A4B",
                                                    strokeWidth = 4f
                                                )
                                            }
                                            else -> null
                                        }
                                        if (newEl != null) {
                                            pushElements(elements + newEl)
                                            if (newEl.type == SketchElementType.DIMENSION_LINE || newEl.type == SketchElementType.PIPE_LINE) {
                                                editingElement = newEl
                                            }
                                        }
                                    }
                                    dragStartWorld = null
                                    dragCurrentWorld = null
                                }
                            )
                        }
                ) {
                    // White paper grid
                    drawEngineeringGrid(size)

                    // Draw stored elements
                    elements.forEach { el ->
                        drawSketchElement(el, zoom, panOffset, el.id == selectedId, vazirTypeface)
                    }

                    // Active Polyline preview
                    if (polylinePoints.isNotEmpty()) {
                        val path = Path()
                        polylinePoints.forEachIndexed { idx, pt ->
                            val sx = pt.x * zoom + panOffset.x
                            val sy = pt.y * zoom + panOffset.y
                            if (idx == 0) path.moveTo(sx, sy) else path.lineTo(sx, sy)
                            drawCircle(GasGreenPrimary, radius = 6f, center = Offset(sx, sy))
                        }
                        drawPath(path, color = GasGreenPrimary, style = Stroke(width = 4f))
                    }

                    // Active drag preview
                    val ds = dragStartWorld
                    val dc = dragCurrentWorld
                    if (ds != null && dc != null) {
                        drawLine(
                            color = GasGreenPrimary,
                            start = Offset(ds.x * zoom + panOffset.x, ds.y * zoom + panOffset.y),
                            end = Offset(dc.x * zoom + panOffset.x, dc.y * zoom + panOffset.y),
                            strokeWidth = 4f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
                        )
                    }

                    // North arrow & Scale legend overlay on sheet
                    drawNorthOverlay(loadedDoc?.northAngleDeg ?: 0f)
                }

                // Bottom-left Sheet info pill
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = GasNavySecondary.copy(alpha = 0.88f),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(10.dp)
                ) {
                    Text(
                        text = "مقیاس: ${loadedDoc?.scaleText ?: "1:200"} | خیابان: ${loadedDoc?.streetName?.ifBlank { "—" } ?: "—"}",
                        color = Color.White,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }
    }

    // Dialog for new point element label/distance
    pendingNewPointElement?.let { el ->
        ElementEditDialog(
            element = el,
            title = "مشخصات المان روی کروکی",
            onDismiss = { pendingNewPointElement = null },
            onSave = { updated ->
                pushElements(elements + updated)
                pendingNewPointElement = null
            }
        )
    }

    // Dialog for editing existing element
    editingElement?.let { el ->
        ElementEditDialog(
            element = el,
            title = "ویرایش برچسب و اندازه",
            onDismiss = { editingElement = null },
            onSave = { updated ->
                pushElements(elements.map { if (it.id == updated.id) updated else it })
                editingElement = null
            }
        )
    }

    // Link from Project Database Dialog
    if (showDbLinkDialog) {
        DatabaseLinkPickerDialog(
            pipelines = pipelines,
            welds = welds,
            fittings = fittings,
            risers = risers,
            onDismiss = { showDbLinkDialog = false },
            onPickElement = { linkedEl ->
                val centerWorld = Offset(260f + elements.size * 24f, 220f + (elements.size % 4) * 32f)
                pushElements(elements + linkedEl.copy(x1 = centerWorld.x, y1 = centerWorld.y, x2 = centerWorld.x + 120f, y2 = centerWorld.y))
                showDbLinkDialog = false
                onEmitMessage("المان از دیتابیس به کروکی اضافه شد.")
            }
        )
    }

    // Sketch Metadata Dialog
    if (showMetaDialog && loadedDoc != null) {
        val doc = loadedDoc!!
        var title by remember { mutableStateOf(doc.title) }
        var scale by remember { mutableStateOf(doc.scaleText) }
        var street by remember { mutableStateOf(doc.streetName) }
        var alley by remember { mutableStateOf(doc.alleyName) }
        var notes by remember { mutableStateOf(doc.technicalNotes) }
        AlertDialog(
            onDismissRequest = { showMetaDialog = false },
            title = { Text("اطلاعات و مقیاس کروکی") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("عنوان کروکی") }, modifier = Modifier.fillMaxWidth())
                    DropdownSelectorField("مقیاس نقشه", scale, FieldConstants.sketchScales, { scale = it })
                    OutlinedTextField(value = street, onValueChange = { street = it }, label = { Text("نام خیابان") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = alley, onValueChange = { alley = it }, label = { Text("نام کوچه") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("توضیحات فنی") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    val updated = doc.copy(
                        title = title.trim(),
                        scaleText = scale,
                        streetName = street.trim(),
                        alleyName = alley.trim(),
                        technicalNotes = notes.trim()
                    )
                    loadedDoc = updated
                    showMetaDialog = false
                }) { Text("اعمال") }
            },
            dismissButton = { TextButton(onClick = { showMetaDialog = false }) { Text("انصراف") } }
        )
    }
}

@Composable
private fun ElementEditDialog(
    element: SketchElement,
    title: String,
    onDismiss: () -> Unit,
    onSave: (SketchElement) -> Unit
) {
    var label by remember { mutableStateOf(element.label) }
    var subLabel by remember { mutableStateOf(element.subLabel) }
    var distanceText by remember { mutableStateOf(element.distanceText) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = label, onValueChange = { label = it }, label = { Text("عنوان / شماره / طول") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = subLabel, onValueChange = { subLabel = it }, label = { Text("قطر لوله / متراژ تجمعی / زاویه") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = distanceText, onValueChange = { distanceText = it }, label = { Text("فاصله از جدول / دیوار / ساختمان") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(element.copy(label = label.trim(), subLabel = subLabel.trim(), distanceText = distanceText.trim()))
            }) { Text("تأیید") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } }
    )
}

@Composable
private fun DatabaseLinkPickerDialog(
    pipelines: List<PipelineEntity>,
    welds: List<WeldEntity>,
    fittings: List<FittingEntity>,
    risers: List<RiserEntity>,
    onDismiss: () -> Unit,
    onPickElement: (SketchElement) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("افزودن اطلاعات واقعی از دیتابیس به کروکی") },
        text = {
            LazyColumn(modifier = Modifier.height(340.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (risers.isNotEmpty()) {
                    item { Text("علمک‌ها", style = MaterialTheme.typography.titleSmall, color = GasGreenPrimary) }
                    items(risers, key = { "r_${it.id}" }) { r ->
                        Text(
                            text = "• علمک ${r.riserNumber} | ${r.streetName} | فاصله: ${r.distanceFromCurbOrWall}",
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onPickElement(
                                        SketchElement(
                                            type = SketchElementType.RISER_SYMBOL,
                                            label = r.riserNumber,
                                            subLabel = r.riserDiameter,
                                            distanceText = r.distanceFromCurbOrWall,
                                            linkedEntityType = "RISER",
                                            linkedEntityId = r.id,
                                            colorHex = "#147A4B"
                                        )
                                    )
                                }
                                .padding(vertical = 6.dp)
                        )
                    }
                    item { HorizontalDivider() }
                }
                if (pipelines.isNotEmpty()) {
                    item { Text("قطعات خط لوله", style = MaterialTheme.typography.titleSmall, color = GasNavySecondary) }
                    items(pipelines, key = { "p_${it.id}" }) { p ->
                        Text(
                            text = "• خط ${p.lineId} قطعه ${p.segmentNumber} (${p.executedLength}م | ${p.diameter})",
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onPickElement(
                                        SketchElement(
                                            type = SketchElementType.PIPE_LINE,
                                            label = "${p.lineId}-${p.segmentNumber}: ${p.executedLength}م",
                                            subLabel = "${p.diameter} | تجمعی ${p.cumulativeMeterage}م",
                                            linkedEntityType = "PIPELINE",
                                            linkedEntityId = p.id,
                                            colorHex = "#0F2A44",
                                            strokeWidth = 6f
                                        )
                                    )
                                }
                                .padding(vertical = 6.dp)
                        )
                    }
                    item { HorizontalDivider() }
                }
                if (welds.isNotEmpty()) {
                    item { Text("جوش‌ها", style = MaterialTheme.typography.titleSmall, color = GasAmberAccent) }
                    items(welds, key = { "w_${it.id}" }) { w ->
                        Text(
                            text = "• جوش ${w.weldNumber} (${w.diameter}) - ${w.status}",
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onPickElement(
                                        SketchElement(
                                            type = SketchElementType.WELD_SYMBOL,
                                            label = w.weldNumber,
                                            subLabel = w.diameter,
                                            linkedEntityType = "WELD",
                                            linkedEntityId = w.id,
                                            colorHex = "#D97706"
                                        )
                                    )
                                }
                                .padding(vertical = 6.dp)
                        )
                    }
                    item { HorizontalDivider() }
                }
                if (fittings.isNotEmpty()) {
                    item { Text("اتصالات و شیرآلات", style = MaterialTheme.typography.titleSmall) }
                    items(fittings, key = { "f_${it.id}" }) { f ->
                        val type = when {
                            f.fittingType.contains("شیر") -> SketchElementType.VALVE_SYMBOL
                            f.fittingType.contains("سه‌راهی") -> SketchElementType.TEE_SYMBOL
                            else -> SketchElementType.FITTING_SYMBOL
                        }
                        Text(
                            text = "• ${f.fittingType} ${f.fittingNumber} (${f.diameter})",
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onPickElement(
                                        SketchElement(
                                            type = type,
                                            label = "${f.fittingType} ${f.fittingNumber}",
                                            subLabel = f.diameter,
                                            linkedEntityType = "FITTING",
                                            linkedEntityId = f.id
                                        )
                                    )
                                }
                                .padding(vertical = 6.dp)
                        )
                    }
                }
                if (pipelines.isEmpty() && welds.isEmpty() && fittings.isEmpty() && risers.isEmpty()) {
                    item {
                        Text("هنوز خط لوله، جوش یا علمکی در پروژه ثبت نشده است.", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("بستن") } }
    )
}

private fun snapOrtho(start: Offset, end: Offset): Offset {
    val dx = abs(end.x - start.x)
    val dy = abs(end.y - start.y)
    return if (dx >= dy) Offset(end.x, start.y) else Offset(start.x, end.y)
}

private fun moveElement(el: SketchElement, dx: Float, dy: Float): SketchElement {
    return el.copy(
        x1 = el.x1 + dx,
        y1 = el.y1 + dy,
        x2 = el.x2 + dx,
        y2 = el.y2 + dy,
        points = el.points.map { SketchPoint(it.x + dx, it.y + dy) }
    )
}

private fun findNearestElement(elements: List<SketchElement>, p: Offset): SketchElement? {
    return elements.lastOrNull { el ->
        when (el.type) {
            SketchElementType.PIPE_LINE, SketchElementType.DIMENSION_LINE, SketchElementType.ANGLE_ARC -> {
                val mx = (el.x1 + el.x2) / 2f
                val my = (el.y1 + el.y2) / 2f
                hypot(p.x - el.x1, p.y - el.y1) < 38f ||
                    hypot(p.x - el.x2, p.y - el.y2) < 38f ||
                    hypot(p.x - mx, p.y - my) < 42f
            }
            SketchElementType.POLYLINE -> {
                el.points.any { pt -> hypot(p.x - pt.x, p.y - pt.y) < 38f }
            }
            else -> hypot(p.x - el.x1, p.y - el.y1) < 38f
        }
    }
}

private fun DrawScope.drawEngineeringGrid(canvasSize: Size) {
    val step = 40f
    var x = 0f
    while (x <= canvasSize.width) {
        drawLine(Color(0xFFE9EFF5), Offset(x, 0f), Offset(x, canvasSize.height), strokeWidth = 1f)
        x += step
    }
    var y = 0f
    while (y <= canvasSize.height) {
        drawLine(Color(0xFFE9EFF5), Offset(0f, y), Offset(canvasSize.width, y), strokeWidth = 1f)
        y += step
    }
}

private fun DrawScope.drawNorthOverlay(angleDeg: Float) {
    val cx = 44f
    val cy = 44f
    rotate(degrees = angleDeg, pivot = Offset(cx, cy)) {
        drawCircle(Color(0xFF0F2A44), radius = 22f, center = Offset(cx, cy), style = Stroke(2f))
        val arrow = Path().apply {
            moveTo(cx, cy - 17f)
            lineTo(cx - 7f, cy + 9f)
            lineTo(cx, cy + 4f)
            lineTo(cx + 7f, cy + 9f)
            close()
        }
        drawPath(arrow, color = Color(0xFF147A4B))
    }
}

private fun DrawScope.drawSketchElement(
    el: SketchElement,
    zoom: Float,
    pan: Offset,
    selected: Boolean,
    typeface: Typeface
) {
    fun sx(x: Float) = x * zoom + pan.x
    fun sy(y: Float) = y * zoom + pan.y
    val baseColor = runCatching { Color(android.graphics.Color.parseColor(el.colorHex)) }.getOrDefault(GasNavySecondary)
    val drawColor = if (selected) Color(0xFF0284C7) else baseColor

    val x1 = sx(el.x1)
    val y1 = sy(el.y1)
    val x2 = sx(el.x2)
    val y2 = sy(el.y2)

    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.rgb(15, 42, 68)
        textSize = 26f
        this.typeface = Typeface.create(typeface, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
    }

    when (el.type) {
        SketchElementType.PIPE_LINE -> {
            drawLine(drawColor, Offset(x1, y1), Offset(x2, y2), strokeWidth = el.strokeWidth * zoom.coerceAtLeast(0.8f), cap = StrokeCap.Round)
            val txt = listOf(el.label, el.subLabel).filter { it.isNotBlank() }.joinToString(" | ")
            if (txt.isNotBlank()) {
                drawContext.canvas.nativeCanvas.drawText(txt, (x1 + x2) / 2f, (y1 + y2) / 2f - 12f, textPaint)
            }
        }
        SketchElementType.POLYLINE -> {
            if (el.points.size >= 2) {
                val p = Path()
                p.moveTo(sx(el.points[0].x), sy(el.points[0].y))
                for (i in 1 until el.points.size) {
                    p.lineTo(sx(el.points[i].x), sy(el.points[i].y))
                }
                drawPath(p, color = drawColor, style = Stroke(width = el.strokeWidth, cap = StrokeCap.Round))
            }
        }
        SketchElementType.ANGLE_ARC -> {
            drawLine(drawColor, Offset(x1, y1), Offset(x2, y2), strokeWidth = 4f)
            drawCircle(GasGreenPrimary, radius = 18f, center = Offset(x1, y1), style = Stroke(2.5f))
            drawContext.canvas.nativeCanvas.drawText(el.label, x1 + 26f, y1 - 12f, textPaint)
        }
        SketchElementType.RISER_SYMBOL -> {
            drawRect(GasGreenPrimary, topLeft = Offset(x1 - 12f, y1 - 12f), size = Size(24f, 24f))
            val lbl = listOf("علمک ${el.label}", el.distanceText).filter { it.isNotBlank() }.joinToString(" - ")
            drawContext.canvas.nativeCanvas.drawText(lbl, x1, y1 + 34f, textPaint)
        }
        SketchElementType.TEE_SYMBOL -> {
            drawLine(drawColor, Offset(x1 - 16f, y1), Offset(x1 + 16f, y1), strokeWidth = 5f)
            drawLine(drawColor, Offset(x1, y1), Offset(x1, y1 + 16f), strokeWidth = 5f)
            drawContext.canvas.nativeCanvas.drawText(el.label, x1, y1 + 36f, textPaint)
        }
        SketchElementType.VALVE_SYMBOL -> {
            drawLine(GasDangerRed, Offset(x1 - 12f, y1 - 12f), Offset(x1 + 12f, y1 + 12f), strokeWidth = 4f)
            drawLine(GasDangerRed, Offset(x1 + 12f, y1 - 12f), Offset(x1 - 12f, y1 + 12f), strokeWidth = 4f)
            drawCircle(GasDangerRed, radius = 15f, center = Offset(x1, y1), style = Stroke(3f))
            drawContext.canvas.nativeCanvas.drawText(el.label, x1, y1 + 34f, textPaint)
        }
        SketchElementType.WELD_SYMBOL -> {
            drawCircle(GasAmberAccent, radius = 9f, center = Offset(x1, y1))
            drawContext.canvas.nativeCanvas.drawText("جوش ${el.label}", x1, y1 - 16f, textPaint)
        }
        SketchElementType.FITTING_SYMBOL -> {
            drawCircle(drawColor, radius = 11f, center = Offset(x1, y1), style = Stroke(3.5f))
            drawContext.canvas.nativeCanvas.drawText(el.label, x1, y1 + 32f, textPaint)
        }
        SketchElementType.LANDMARK_SYMBOL -> {
            val tri = Path().apply {
                moveTo(x1, y1 - 14f); lineTo(x1 - 12f, y1 + 10f); lineTo(x1 + 12f, y1 + 10f); close()
            }
            drawPath(tri, color = GasNavySecondary, style = Stroke(3.5f))
            drawContext.canvas.nativeCanvas.drawText(el.label, x1, y1 + 34f, textPaint)
        }
        SketchElementType.DIMENSION_LINE -> {
            drawLine(
                GasAmberAccent,
                Offset(x1, y1),
                Offset(x2, y2),
                strokeWidth = 3f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 6f))
            )
            val txt = el.distanceText.ifBlank { el.label }
            drawContext.canvas.nativeCanvas.drawText(txt, (x1 + x2) / 2f, (y1 + y2) / 2f - 10f, textPaint)
        }
        SketchElementType.TEXT_LABEL -> {
            drawContext.canvas.nativeCanvas.drawText(el.label, x1, y1, textPaint)
        }
    }

    if (selected) {
        drawCircle(Color(0xFF0284C7), radius = 22f, center = Offset(x1, y1), style = Stroke(2f))
    }
}
