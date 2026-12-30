package com.example.reports

import com.example.data.ProjectSnapshotBundle
import com.example.util.ShamsiDateUtils

enum class ReportType(val persianTitle: String, val fileTag: String) {
    FULL_PROJECT("گزارش کامل پروژه", "FullProject"),
    DAILY("گزارش برداشت روزانه", "Daily"),
    PIPELINES("گزارش خطوط لوله و متراژ اجراشده", "Pipelines"),
    WELDS("گزارش شماره جوش‌ها و مشخصات جوشکار", "Welds"),
    WELDERS("گزارش عملکرد جوشکاران", "Welders"),
    FITTINGS_VALVES("گزارش اتصالات و شیرآلات", "Fittings"),
    RISERS("گزارش کامل علمک‌ها و وضعیت آن‌ها", "Risers"),
    RISER_OWNERS("گزارش اطلاعات مالکین علمک", "Owners"),
    DISCREPANCIES("گزارش مغایرت‌های اجرایی", "Discrepancies"),
    TESTS("گزارش تست‌ها و کنترل کیفیت", "Tests"),
    SKETCH_AS_BUILT("گزارش کروکی As-Built", "Sketch"),
    FINAL_HANDOVER("گزارش نهایی تحویل پروژه", "FinalHandover")
}

enum class PdfPageSize(val label: String, val widthPt: Int, val heightPt: Int) {
    A4("A4 (استاندارد)", 794, 1123),
    A3("A3 (عریض مهندسی)", 1123, 1588)
}

data class ReportFilter(
    val projectId: Long = 0L,
    val reportType: ReportType = ReportType.FULL_PROJECT,
    val startDateShamsi: String = "",
    val endDateShamsi: String = "",
    val executionArea: String = "",
    val pipeType: String = "",
    val diameter: String = "",
    val riserStatus: String = "",
    val welderName: String = "",
    val fittingType: String = "",
    val pageSize: PdfPageSize = PdfPageSize.A4,
    val includePrivateOwners: Boolean = true,
    val usePersianDigits: Boolean = true
)

object ReportDataFilter {
    private fun inDateRange(date: String, start: String, end: String): Boolean {
        if (date.isBlank()) return true
        val norm = ShamsiDateUtils.normalizeShamsiForCompare(date)
        val normStart = if (start.isNotBlank()) ShamsiDateUtils.normalizeShamsiForCompare(start) else ""
        val normEnd = if (end.isNotBlank()) ShamsiDateUtils.normalizeShamsiForCompare(end) else ""
        if (normStart.isNotBlank() && norm < normStart) return false
        if (normEnd.isNotBlank() && norm > normEnd) return false
        return true
    }

    fun apply(bundle: ProjectSnapshotBundle, filter: ReportFilter): ProjectSnapshotBundle {
        val pipelines = bundle.pipelines.filter { p ->
            inDateRange(p.executionDateShamsi, filter.startDateShamsi, filter.endDateShamsi) &&
                (filter.executionArea.isBlank() || p.streetName.contains(filter.executionArea, true) || p.alleyName.contains(filter.executionArea, true)) &&
                (filter.pipeType.isBlank() || p.pipeType == filter.pipeType) &&
                (filter.diameter.isBlank() || p.diameter == filter.diameter)
        }
        val welds = bundle.welds.filter { w ->
            inDateRange(w.weldDateShamsi, filter.startDateShamsi, filter.endDateShamsi) &&
                (filter.diameter.isBlank() || w.diameter == filter.diameter) &&
                (filter.welderName.isBlank() || w.welderName.contains(filter.welderName, true))
        }
        val fittings = bundle.fittings.filter { f ->
            (filter.executionArea.isBlank() || f.installLocation.contains(filter.executionArea, true)) &&
                (filter.diameter.isBlank() || f.diameter == filter.diameter) &&
                (filter.fittingType.isBlank() || f.fittingType == filter.fittingType)
        }
        val risers = bundle.risers.filter { r ->
            inDateRange(r.executionDateShamsi, filter.startDateShamsi, filter.endDateShamsi) &&
                (filter.executionArea.isBlank() || r.streetName.contains(filter.executionArea, true) || r.fullAddress.contains(filter.executionArea, true)) &&
                (filter.diameter.isBlank() || r.riserDiameter == filter.diameter) &&
                (filter.riserStatus.isBlank() || r.status == filter.riserStatus)
        }
        val daily = bundle.dailyReports.filter { d ->
            inDateRange(d.dateShamsi, filter.startDateShamsi, filter.endDateShamsi) &&
                (filter.executionArea.isBlank() || d.executionArea.contains(filter.executionArea, true))
        }
        val discrepancies = bundle.discrepancies.filter { d ->
            inDateRange(d.dateShamsi, filter.startDateShamsi, filter.endDateShamsi) &&
                (filter.executionArea.isBlank() || d.streetOrLocation.contains(filter.executionArea, true))
        }
        return bundle.copy(
            pipelines = pipelines,
            welds = welds,
            fittings = fittings,
            risers = risers,
            dailyReports = daily,
            discrepancies = discrepancies
        )
    }

    fun buildSafeFileName(projectName: String, reportTag: String, ext: String): String {
        val cleanName = projectName
            .replace(Regex("[^\\p{L}\\p{N}_-]+"), "_")
            .trim('_')
            .ifBlank { "Project" }
        val dateStr = ShamsiDateUtils.todayShamsiIso().replace("/", "-")
        return "BardashtYar_${cleanName}_${reportTag}_$dateStr.$ext"
    }
}
