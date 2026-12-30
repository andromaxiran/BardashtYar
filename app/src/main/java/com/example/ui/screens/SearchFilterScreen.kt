package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.FieldConstants
import com.example.data.local.entity.FittingEntity
import com.example.data.local.entity.PipelineEntity
import com.example.data.local.entity.ProjectEntity
import com.example.data.local.entity.RiserEntity
import com.example.data.local.entity.WeldEntity
import com.example.ui.components.BardashtYarTopBar
import com.example.ui.components.DropdownSelectorField
import com.example.ui.components.NoActiveProjectBanner
import com.example.ui.components.StatusChip
import com.example.ui.theme.GasAmberAccent
import com.example.ui.theme.GasGreenPrimary
import com.example.ui.theme.GasNavySecondary
import com.example.util.SecurityCryptoUtils

private data class SearchResultRow(
    val category: String,
    val title: String,
    val subtitle: String,
    val status: String
)

@Composable
fun SearchFilterScreen(
    activeProject: ProjectEntity?,
    pipelines: List<PipelineEntity>,
    welds: List<WeldEntity>,
    fittings: List<FittingEntity>,
    risers: List<RiserEntity>,
    canViewPrivateOwners: Boolean,
    onGoToProjects: () -> Unit,
    onBack: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    var diameterFilter by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf("") }
    var fittingFilter by remember { mutableStateOf("") }
    var dateFilter by remember { mutableStateOf("") }

    val results = remember(query, diameterFilter, statusFilter, fittingFilter, dateFilter, pipelines, welds, fittings, risers, canViewPrivateOwners) {
        val q = query.trim()
        val out = mutableListOf<SearchResultRow>()

        pipelines.filter { p ->
            (q.isBlank() || p.lineId.contains(q, true) || p.streetName.contains(q, true) || p.alleyName.contains(q, true) || p.segmentNumber.contains(q, true)) &&
                (diameterFilter.isBlank() || p.diameter == diameterFilter) &&
                (statusFilter.isBlank() || p.executionStatus == statusFilter) &&
                (dateFilter.isBlank() || p.executionDateShamsi.contains(dateFilter, true))
        }.forEach { p ->
            out.add(SearchResultRow("خط لوله", "خط ${p.lineId} قطعه ${p.segmentNumber} (${p.diameter})", "${p.streetName} ${p.alleyName} - طول ${p.executedLength}م", p.executionStatus))
        }

        welds.filter { w ->
            (q.isBlank() || w.weldNumber.contains(q, true) || w.welderName.contains(q, true) || w.welderCode.contains(q, true)) &&
                (diameterFilter.isBlank() || w.diameter == diameterFilter) &&
                (statusFilter.isBlank() || w.status == statusFilter) &&
                (dateFilter.isBlank() || w.weldDateShamsi.contains(dateFilter, true))
        }.forEach { w ->
            out.add(SearchResultRow("جوش", "جوش ${w.weldNumber} (${w.diameter})", "جوشکار: ${w.welderName} | تاریخ: ${w.weldDateShamsi}", w.status))
        }

        fittings.filter { f ->
            (q.isBlank() || f.fittingNumber.contains(q, true) || f.fittingType.contains(q, true) || f.installLocation.contains(q, true)) &&
                (diameterFilter.isBlank() || f.diameter == diameterFilter) &&
                (fittingFilter.isBlank() || f.fittingType == fittingFilter)
        }.forEach { f ->
            out.add(SearchResultRow("اتصال", "${f.fittingType} ${f.fittingNumber} (${f.diameter})", "محل: ${f.installLocation}", "خط ${f.lineNumber}"))
        }

        risers.filter { r ->
            val ownerFull = "${r.ownerFirstName} ${r.ownerLastName}"
            (q.isBlank() || r.riserNumber.contains(q, true) || r.subscriptionNumber.contains(q, true) || r.streetName.contains(q, true) || r.alleyName.contains(q, true) || (canViewPrivateOwners && ownerFull.contains(q, true))) &&
                (diameterFilter.isBlank() || r.riserDiameter == diameterFilter) &&
                (statusFilter.isBlank() || r.status == statusFilter) &&
                (dateFilter.isBlank() || r.executionDateShamsi.contains(dateFilter, true))
        }.forEach { r ->
            val ownerDisp = if (canViewPrivateOwners) "${r.ownerFirstName} ${r.ownerLastName}".trim()
            else SecurityCryptoUtils.maskSensitiveText("${r.ownerFirstName} ${r.ownerLastName}".trim())
            out.add(SearchResultRow("علمک", "علمک ${r.riserNumber} (اشتراک ${r.subscriptionNumber.ifBlank { "—" }})", "مالک: $ownerDisp | ${r.streetName} ${r.alleyName}", r.status))
        }
        out
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            BardashtYarTopBar(
                title = "جستجو و فیلتر پیشرفته",
                activeProject = activeProject,
                onBack = onBack
            )
        }
    ) { innerPadding ->
        if (activeProject == null) {
            Column(modifier = Modifier.padding(innerPadding)) { NoActiveProjectBanner(onGoToProjects) }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it },
                            label = { Text("جستجو (شماره جوش، علمک، اشتراک، مالک، جوشکار، خیابان، کوچه)") },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            DropdownSelectorField(
                                "قطر لوله",
                                diameterFilter.ifBlank { "همه" },
                                listOf("همه") + FieldConstants.pipeDiameters,
                                { diameterFilter = if (it == "همه") "" else it },
                                modifier = Modifier.weight(1f)
                            )
                            DropdownSelectorField(
                                "نوع اتصال",
                                fittingFilter.ifBlank { "همه" },
                                listOf("همه") + FieldConstants.fittingTypes,
                                { fittingFilter = if (it == "همه") "" else it },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            DropdownSelectorField(
                                "وضعیت",
                                statusFilter.ifBlank { "همه" },
                                listOf("همه") + (FieldConstants.riserStatuses + FieldConstants.weldStatuses + FieldConstants.pipelineExecutionStatuses).distinct(),
                                { statusFilter = if (it == "همه") "" else it },
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = dateFilter,
                                onValueChange = { dateFilter = it },
                                label = { Text("تاریخ شمسی (مثلاً 1405/10)") },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (query.isNotBlank() || diameterFilter.isNotBlank() || statusFilter.isNotBlank() || fittingFilter.isNotBlank() || dateFilter.isNotBlank()) {
                            OutlinedButton(
                                onClick = {
                                    query = ""; diameterFilter = ""; statusFilter = ""; fittingFilter = ""; dateFilter = ""
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("پاک کردن فیلترها") }
                        }
                        Text("تعداد نتایج: ${results.size}", style = MaterialTheme.typography.labelLarge, color = GasGreenPrimary)
                    }
                }

                items(results) { row ->
                    val badgeColor = when (row.category) {
                        "علمک" -> GasGreenPrimary
                        "جوش" -> GasAmberAccent
                        else -> GasNavySecondary
                    }
                    Card(modifier = Modifier.fillMaxWidth(), elevation = CardDefaults.cardElevation(1.5.dp)) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                StatusChip(row.category, badgeColor)
                                StatusChip(row.status, GasNavySecondary)
                            }
                            Text(row.title, style = MaterialTheme.typography.titleSmall)
                            Text(row.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}
