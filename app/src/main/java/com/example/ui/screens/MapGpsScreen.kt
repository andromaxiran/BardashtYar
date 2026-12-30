package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.FieldConstants
import com.example.data.local.entity.FittingEntity
import com.example.data.local.entity.PipelineEntity
import com.example.data.local.entity.ProjectEntity
import com.example.data.local.entity.RiserEntity
import com.example.data.local.entity.WeldEntity
import com.example.ui.components.BardashtYarTopBar
import com.example.ui.components.DropdownSelectorField
import com.example.ui.components.NoActiveProjectBanner
import com.example.ui.components.SectionCard
import com.example.ui.components.StatusChip
import com.example.ui.theme.GasAmberAccent
import com.example.ui.theme.GasDangerRed
import com.example.ui.theme.GasGreenPrimary
import com.example.ui.theme.GasNavySecondary
import com.example.util.CapturedGpsReading
import com.example.util.GpsFetchResult
import com.example.util.RealLocationHelper
import kotlinx.coroutines.launch
import kotlin.math.max

private data class GisMapPoint(
    val type: String,
    val label: String,
    val lat: Double,
    val lon: Double,
    val easting: Double,
    val northing: Double,
    val zone: String,
    val color: Color
)

@Composable
fun MapGpsScreen(
    activeProject: ProjectEntity?,
    pipelines: List<PipelineEntity>,
    welds: List<WeldEntity>,
    fittings: List<FittingEntity>,
    risers: List<RiserEntity>,
    onGoToProjects: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedPointType by remember { mutableStateOf(FieldConstants.gpsPointTypes.first()) }
    var currentReading by remember { mutableStateOf<CapturedGpsReading?>(null) }
    var gpsLoading by remember { mutableStateOf(false) }
    var gpsError by remember { mutableStateOf<String?>(null) }

    var zoom by remember { mutableFloatStateOf(1f) }
    var pan by remember { mutableStateOf(Offset.Zero) }

    val points = remember(pipelines, welds, fittings, risers) {
        buildList {
            pipelines.forEach { l ->
                if (l.startLat != null && l.startLon != null) {
                    add(GisMapPoint("ابتدای خط", "${l.lineId}-${l.segmentNumber}", l.startLat, l.startLon, l.startUtmEasting ?: 0.0, l.startUtmNorthing ?: 0.0, l.startUtmZone, GasNavySecondary))
                }
                if (l.endLat != null && l.endLon != null) {
                    add(GisMapPoint("انتهای خط", "${l.lineId}-${l.segmentNumber}", l.endLat, l.endLon, l.endUtmEasting ?: 0.0, l.endUtmNorthing ?: 0.0, l.endUtmZone, GasNavySecondary))
                }
            }
            welds.forEach { w ->
                if (w.lat != null && w.lon != null) {
                    add(GisMapPoint("محل جوش", w.weldNumber, w.lat, w.lon, w.utmEasting ?: 0.0, w.utmNorthing ?: 0.0, w.utmZone, GasAmberAccent))
                }
            }
            fittings.forEach { f ->
                if (f.lat != null && f.lon != null) {
                    val isValve = f.fittingType.contains("شیر")
                    add(GisMapPoint(if (isValve) "محل شیر" else "محل اتصال", f.fittingNumber, f.lat, f.lon, f.utmEasting ?: 0.0, f.utmNorthing ?: 0.0, f.utmZone, if (isValve) GasDangerRed else Color(0xFF0E7490)))
                }
            }
            risers.forEach { r ->
                if (r.lat != null && r.lon != null) {
                    add(GisMapPoint("محل علمک", r.riserNumber, r.lat, r.lon, r.utmEasting ?: 0.0, r.utmNorthing ?: 0.0, r.utmZone, GasGreenPrimary))
                }
            }
        }
    }

    fun fetchRealGps() {
        gpsLoading = true
        gpsError = null
        scope.launch {
            when (val res = RealLocationHelper.fetchCurrentLocation(context)) {
                is GpsFetchResult.Success -> currentReading = res.reading
                is GpsFetchResult.Failure -> gpsError = res.message
            }
            gpsLoading = false
        }
    }

    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        if (perms[Manifest.permission.ACCESS_FINE_LOCATION] == true || perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true) {
            fetchRealGps()
        } else {
            gpsError = "دسترسی به موقعیت مکانی داده نشد."
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            BardashtYarTopBar(
                title = "نقشه GIS آفلاین و GPS / UTM",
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
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Live GPS Receiver Card
                item {
                    SectionCard {
                        Text("گیرنده آفلاین GPS و تبدیل UTM", style = MaterialTheme.typography.titleMedium)
                        DropdownSelectorField("نوع نقطه برداشت", selectedPointType, FieldConstants.gpsPointTypes, { selectedPointType = it })
                        Button(
                            onClick = {
                                val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                                val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                                if (fine || coarse) fetchRealGps()
                                else permLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                            },
                            enabled = !gpsLoading,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (gpsLoading) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                                Spacer(Modifier.width(8.dp))
                                Text("در حال دریافت سیگنال ماهواره‌ای...")
                            } else {
                                Icon(Icons.Default.MyLocation, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("دریافت مختصات واقعی GPS (آفلاین)")
                            }
                        }

                        currentReading?.let { r ->
                            Surface(
                                color = GasGreenPrimary.copy(alpha = 0.12f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("منبع: ${r.provider} | دقت: ${r.accuracyMeters.toInt()} متر", style = MaterialTheme.typography.labelSmall)
                                    Text("Lat: ${"%.6f".format(java.util.Locale.US, r.latitude)} | Lon: ${"%.6f".format(java.util.Locale.US, r.longitude)}", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                                    Text("UTM Zone ${r.utm.zoneLabel()} | E: ${"%.2f".format(java.util.Locale.US, r.utm.easting)} | N: ${"%.2f".format(java.util.Locale.US, r.utm.northing)}", color = GasGreenPrimary, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                        if (gpsError != null) {
                            Text(gpsError!!, color = GasDangerRed, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                // Offline GIS Map Canvas
                item {
                    SectionCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("نمایش نقاط ثبت‌شده روی شبکه مختصات", style = MaterialTheme.typography.titleMedium)
                            StatusChip("${points.size} نقطه", GasNavySecondary)
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(280.dp)
                                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                                .background(Color(0xFFF8FAFC), RoundedCornerShape(12.dp))
                        ) {
                            if (points.isEmpty()) {
                                Text(
                                    text = "هنوز نقطه دارای مختصات GPS در این پروژه ثبت نشده است.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.align(Alignment.Center).padding(20.dp)
                                )
                            } else {
                                Canvas(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .pointerInput(Unit) {
                                            detectTransformGestures { _, panChange, zoomChange, _ ->
                                                zoom = (zoom * zoomChange).coerceIn(0.6f, 5f)
                                                pan += panChange
                                            }
                                        }
                                ) {
                                    // Grid
                                    val step = 40f
                                    var x = 0f
                                    while (x <= size.width) {
                                        drawLine(Color(0xFFE2E8F0), Offset(x, 0f), Offset(x, size.height), 1f)
                                        x += step
                                    }
                                    var y = 0f
                                    while (y <= size.height) {
                                        drawLine(Color(0xFFE2E8F0), Offset(0f, y), Offset(size.width, y), 1f)
                                        y += step
                                    }

                                    val minLon = points.minOf { it.lon }
                                    val maxLon = points.maxOf { it.lon }
                                    val minLat = points.minOf { it.lat }
                                    val maxLat = points.maxOf { it.lat }
                                    val spanLon = max(0.0005, maxLon - minLon)
                                    val spanLat = max(0.0005, maxLat - minLat)
                                    val pad = 42f

                                    fun mapPt(lat: Double, lon: Double): Offset {
                                        val nx = ((lon - minLon) / spanLon).toFloat()
                                        val ny = (1.0 - (lat - minLat) / spanLat).toFloat()
                                        val bx = pad + nx * (size.width - pad * 2)
                                        val by = pad + ny * (size.height - pad * 2)
                                        return Offset(bx * zoom + pan.x, by * zoom + pan.y)
                                    }

                                    // Draw pipelines connecting start -> end
                                    pipelines.forEach { l ->
                                        if (l.startLat != null && l.startLon != null && l.endLat != null && l.endLon != null) {
                                            drawLine(
                                                color = GasNavySecondary,
                                                start = mapPt(l.startLat, l.startLon),
                                                end = mapPt(l.endLat, l.endLon),
                                                strokeWidth = 6f,
                                                cap = StrokeCap.Round
                                            )
                                        }
                                    }

                                    points.forEach { pt ->
                                        val c = mapPt(pt.lat, pt.lon)
                                        drawCircle(pt.color, radius = 9f, center = c)
                                        drawCircle(Color.White, radius = 3.5f, center = c)
                                    }
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            StatusChip("خط لوله", GasNavySecondary)
                            StatusChip("علمک", GasGreenPrimary)
                            StatusChip("جوش", GasAmberAccent)
                            StatusChip("شیر/اتصال", GasDangerRed)
                        }
                    }
                }

                // Point Coordinates Table
                items(points) { pt ->
                    Card(modifier = Modifier.fillMaxWidth(), elevation = CardDefaults.cardElevation(1.dp)) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("${pt.type}: ${pt.label}", style = MaterialTheme.typography.titleSmall)
                                StatusChip("Zone ${pt.zone}", pt.color)
                            }
                            Text(
                                "Lat: ${"%.6f".format(java.util.Locale.US, pt.lat)} | Lon: ${"%.6f".format(java.util.Locale.US, pt.lon)}",
                                style = MaterialTheme.typography.bodySmall
                            )
                            Text(
                                "UTM E: ${"%.2f".format(java.util.Locale.US, pt.easting)} | N: ${"%.2f".format(java.util.Locale.US, pt.northing)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = GasGreenPrimary
                            )
                        }
                    }
                }
            }
        }
    }
}
