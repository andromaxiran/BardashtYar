package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.AssignmentTurnedIn
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.Engineering
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.PrecisionManufacturing
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.QcWarningItem
import com.example.data.local.entity.ProjectEntity
import com.example.data.prefs.UserSettingsState
import com.example.ui.DashboardMetrics
import com.example.ui.components.StatusChip
import com.example.ui.navigation.AppRoutes
import com.example.ui.theme.GasAmberAccent
import com.example.ui.theme.GasDangerRed
import com.example.ui.theme.GasGreenLight
import com.example.ui.theme.GasGreenPrimary
import com.example.ui.theme.GasNavyLight
import com.example.ui.theme.GasNavySecondary
import com.example.util.ShamsiDateUtils

private data class DashboardMenuItem(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val route: String,
    val accentColor: Color,
    val testTag: String
)

@Composable
fun DashboardScreen(
    settings: UserSettingsState,
    metrics: DashboardMetrics,
    activeProject: ProjectEntity?,
    recentProjects: List<ProjectEntity>,
    qcWarnings: List<QcWarningItem>,
    onSelectProject: (Long) -> Unit,
    onNavigate: (String) -> Unit
) {
    val menuItems = listOf(
        DashboardMenuItem("پروژه‌های من", "تعریف و مدیریت قراردادها", Icons.Default.FolderOpen, AppRoutes.PROJECTS, GasNavySecondary, "menu_projects"),
        DashboardMenuItem("ثبت خط لوله", "مشخصات، متراژ و مسیر", Icons.Default.Route, AppRoutes.PIPELINES, GasGreenPrimary, "menu_pipelines"),
        DashboardMenuItem("ثبت جوش", "شماره جوش، تست و QC", Icons.Default.LocalFireDepartment, AppRoutes.WELDS, Color(0xFFD97706), "menu_welds"),
        DashboardMenuItem("ثبت اتصالات", "زانویی، سه‌راهی، شیرآلات", Icons.Default.Build, AppRoutes.FITTINGS, Color(0xFF0E7490), "menu_fittings"),
        DashboardMenuItem("ثبت علمک", "انشعاب، مالک و وضعیت", Icons.Default.PrecisionManufacturing, AppRoutes.RISERS, GasGreenPrimary, "menu_risers"),
        DashboardMenuItem("ثبت جوشکار", "گواهینامه و سابقه جوش", Icons.Default.Engineering, AppRoutes.WELDERS, GasNavyLight, "menu_welders"),
        DashboardMenuItem("کروکی دیجیتال", "ترسیم مهندسی و As-Built", Icons.Default.Draw, AppRoutes.SKETCH_LIST, Color(0xFF15803D), "menu_sketch"),
        DashboardMenuItem("گزارش‌گیری", "خروجی PDF، Excel و چاپ", Icons.Default.Assessment, AppRoutes.REPORTS, GasNavySecondary, "menu_reports"),
        DashboardMenuItem("نقشه و GPS", "مختصات واقعی و UTM", Icons.Default.Map, AppRoutes.MAP_GPS, Color(0xFF0284C7), "menu_map"),
        DashboardMenuItem("ثبت روزانه", "پیشرفت و گزارش کارگاهی", Icons.Default.Today, AppRoutes.DAILY_REPORTS, Color(0xFF0F766E), "menu_daily"),
        DashboardMenuItem("مغایرت و کنترل کیفیت", "هشدارها و انحراف از طرح", Icons.Default.ReportProblem, AppRoutes.DISCREPANCIES, GasDangerRed, "menu_discrepancies"),
        DashboardMenuItem("جستجوی پیشرفته", "فیلتر در کل داده‌های پروژه", Icons.Default.Search, AppRoutes.SEARCH_FILTER, Color(0xFF475569), "menu_search"),
        DashboardMenuItem("تنظیمات و پشتیبان", "امنیت، رمزگذاری و بازیابی", Icons.Default.Settings, AppRoutes.SETTINGS, GasNavySecondary, "menu_settings")
    )

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Hero Header Banner
            item {
                DashboardHeroHeader(
                    settings = settings,
                    activeProject = activeProject,
                    onOpenProjects = { onNavigate(AppRoutes.PROJECTS) },
                    onOpenSearch = { onNavigate(AppRoutes.SEARCH_FILTER) }
                )
            }

            // Live 6 KPI Cards
            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "آمار لحظه‌ای برداشت شبکه",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    val kpis = listOf(
                        Triple("پروژه‌های فعال", ShamsiDateUtils.toPersianDigits(metrics.activeProjectsCount.toString()), GasNavySecondary),
                        Triple("متراژ کل لوله", "${ShamsiDateUtils.formatNumber(metrics.totalPipelineMeters)} م", GasGreenPrimary),
                        Triple("جوش‌های ثبت‌شده", ShamsiDateUtils.toPersianDigits(metrics.totalWeldsCount.toString()), GasAmberAccent),
                        Triple("علمک‌های ثبت‌شده", ShamsiDateUtils.toPersianDigits(metrics.totalRisersCount.toString()), Color(0xFF0E7490)),
                        Triple("علمک‌های گازدار", ShamsiDateUtils.toPersianDigits(metrics.liveGasRisersCount.toString()), Color(0xFF15803D)),
                        Triple("برداشت‌های ناقص", ShamsiDateUtils.toPersianDigits(metrics.incompleteCount.toString()), GasDangerRed)
                    )
                    BoxWithConstraints {
                        val cols = if (maxWidth > 600.dp) 3 else 2
                        val rows = kpis.chunked(cols)
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            rows.forEach { rowItems ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    rowItems.forEach { (label, value, color) ->
                                        KpiStatCard(
                                            label = label,
                                            value = value,
                                            accentColor = color,
                                            modifier = Modifier.weight(1f),
                                            onClick = if (label == "برداشت‌های ناقص") {
                                                { onNavigate(AppRoutes.DISCREPANCIES) }
                                            } else null
                                        )
                                    }
                                    repeat(cols - rowItems.size) {
                                        Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // QC Warnings Strip if any
            if (qcWarnings.isNotEmpty()) {
                item {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onNavigate(AppRoutes.DISCREPANCIES) },
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.WarningAmber,
                                contentDescription = "هشدار کنترل کیفیت",
                                tint = GasDangerRed
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${ShamsiDateUtils.toPersianDigits(qcWarnings.size.toString())} هشدار کنترل کیفیت در پروژه فعال",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = GasDangerRed
                                )
                                Text(
                                    text = qcWarnings.first().detail,
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Recent Projects Strip
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "آخرین پروژه‌های ثبت‌شده",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "مدیریت پروژه‌ها",
                            style = MaterialTheme.typography.labelLarge,
                            color = GasGreenPrimary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onNavigate(AppRoutes.PROJECTS) }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    if (recentProjects.isEmpty()) {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .clickable { onNavigate(AppRoutes.PROJECTS) },
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.FolderOpen, contentDescription = null, tint = GasGreenPrimary)
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = "هنوز پروژه‌ای ایجاد نشده است. برای شروع اینجا ضربه بزنید.",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    } else {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(recentProjects.take(6), key = { it.id }) { proj ->
                                val isActive = proj.id == activeProject?.id
                                Card(
                                    modifier = Modifier
                                        .width(235.dp)
                                        .clickable { onSelectProject(proj.id) },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (isActive) GasNavySecondary else MaterialTheme.colorScheme.surface
                                    ),
                                    elevation = CardDefaults.cardElevation(defaultElevation = if (isActive) 4.dp else 1.dp)
                                ) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            StatusChip(
                                                text = if (isActive) "فعال" else proj.projectType,
                                                color = if (isActive) GasGreenLight else GasNavySecondary
                                            )
                                            if (isActive) {
                                                Icon(
                                                    Icons.Default.AssignmentTurnedIn,
                                                    contentDescription = "پروژه فعال",
                                                    tint = GasGreenLight,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = proj.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = if (isActive) Color.White else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "قرارداد: ${proj.contractNumber} | ${proj.gasRegion.ifBlank { proj.geographicArea }}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (isActive) Color.White.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Main Module Grid (10+ large attractive cards)
            item {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "بخش‌های عملیاتی و مهندسی",
                        style = MaterialTheme.typography.titleMedium
                    )
                    BoxWithConstraints {
                        val cols = when {
                            maxWidth > 840.dp -> 4
                            maxWidth > 560.dp -> 3
                            else -> 2
                        }
                        val rows = menuItems.chunked(cols)
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            rows.forEach { row ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    row.forEach { item ->
                                        DashboardModuleCard(
                                            item = item,
                                            modifier = Modifier.weight(1f),
                                            onClick = { onNavigate(item.route) }
                                        )
                                    }
                                    repeat(cols - row.size) {
                                        Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardHeroHeader(
    settings: UserSettingsState,
    activeProject: ProjectEntity?,
    onOpenProjects: () -> Unit,
    onOpenSearch: () -> Unit
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_hero_banner_1798651317141)
    } else null

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .clip(RoundedCornerShape(22.dp))
    ) {
        AsyncImage(
            model = R.drawable.img_hero_banner_1798651317141,
            contentDescription = "بنر مهندسی شبکه گاز",
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize()
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            GasNavySecondary.copy(alpha = 0.93f),
                            GasNavySecondary.copy(alpha = 0.80f),
                            GasGreenPrimary.copy(alpha = 0.72f)
                        )
                    )
                )
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BardashtYarLogoMark(modifier = Modifier.size(46.dp))
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "برداشت‌یار",
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "از برداشت میدانی تا نقشه نهایی، دقیق و هوشمند",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFA7F3D0)
                        )
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.16f),
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable { onOpenSearch() }
                        .testTag("dashboard_search_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Search, contentDescription = "جستجو", tint = Color.White)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "${settings.surveyorName} (${settings.userRole.persianTitle})",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = ShamsiDateUtils.todayShamsiFullLabel(),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White.copy(alpha = 0.18f),
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onOpenProjects() }
                ) {
                    Text(
                        text = activeProject?.name ?: "انتخاب پروژه",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun BardashtYarLogoMark(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = Color.White.copy(alpha = 0.14f)
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(7.dp)) {
            val w = size.width
            val h = size.height
            // Pipeline L-elbow
            val pipePath = Path().apply {
                moveTo(w * 0.15f, h * 0.78f)
                lineTo(w * 0.15f, h * 0.45f)
                lineTo(w * 0.55f, h * 0.45f)
            }
            drawPath(
                path = pipePath,
                color = Color.White,
                style = Stroke(width = w * 0.11f, cap = StrokeCap.Round)
            )
            // GPS pin accent
            drawCircle(
                color = Color(0xFF34D399),
                radius = w * 0.22f,
                center = Offset(w * 0.72f, h * 0.34f)
            )
            drawCircle(
                color = Color(0xFF0F2A44),
                radius = w * 0.08f,
                center = Offset(w * 0.72f, h * 0.34f)
            )
            // Survey grid line
            drawLine(
                color = Color(0xFF34D399),
                start = Offset(w * 0.45f, h * 0.82f),
                end = Offset(w * 0.88f, h * 0.82f),
                strokeWidth = w * 0.07f,
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
private fun KpiStatCard(
    label: String,
    value: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    Card(
        modifier = modifier.let { m ->
            if (onClick != null) m.clickable { onClick() } else m
        },
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(34.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(accentColor)
            )
            Spacer(Modifier.width(10.dp))
            Column {
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleMedium,
                    color = accentColor,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun DashboardModuleCard(
    item: DashboardMenuItem,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier
            .testTag(item.testTag)
            .clickable { onClick() },
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = item.accentColor.copy(alpha = 0.13f),
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = item.title,
                        tint = item.accentColor,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
