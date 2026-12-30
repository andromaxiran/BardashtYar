package com.example.reports

import com.example.data.ProjectSnapshotBundle
import com.example.util.SecurityCryptoUtils
import com.example.util.ShamsiDateUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class CsvReportGenerator {

    suspend fun generateCsv(
        rawBundle: ProjectSnapshotBundle,
        filter: ReportFilter,
        outputFile: File
    ): File = withContext(Dispatchers.IO) {
        val bundle = ReportDataFilter.apply(rawBundle, filter)
        val sb = StringBuilder()
        // UTF-8 BOM for proper Persian recognition in Excel
        sb.append('\uFEFF')

        fun row(vararg cols: Any?) {
            sb.append(
                cols.joinToString(",") { item ->
                    val s = item?.toString() ?: ""
                    "\"${s.replace("\"", "\"\"")}\""
                }
            )
            sb.append("\r\n")
        }

        row("پروژه", bundle.project.name, "قرارداد", bundle.project.contractNumber, "تاریخ گزارش", ShamsiDateUtils.todayShamsiIso())
        sb.append("\r\n")

        when (filter.reportType) {
            ReportType.PIPELINES -> {
                row("شناسه خط", "قطعه", "نوع لوله", "قطر", "طول اجراشده", "متراژ تجمعی", "عمق دفن", "خیابان", "وضعیت", "تاریخ")
                bundle.pipelines.forEach {
                    row(it.lineId, it.segmentNumber, it.pipeType, it.diameter, it.executedLength, it.cumulativeMeterage, it.burialDepth, it.streetName, it.executionStatus, it.executionDateShamsi)
                }
            }
            ReportType.WELDS, ReportType.TESTS -> {
                row("شماره جوش", "قطعه۱", "قطعه۲", "نوع جوش", "قطر", "جوشکار", "کد جوشکار", "تاریخ", "وضعیت", "نتیجه تست", "شماره QC")
                bundle.welds.forEach {
                    row(it.weldNumber, it.segmentOneNumber, it.segmentTwoNumber, it.weldType, it.diameter, it.welderName, it.welderCode, it.weldDateShamsi, it.status, it.testResult, it.qcReportNumber)
                }
            }
            ReportType.FITTINGS_VALVES -> {
                row("شماره اتصال", "نوع اتصال", "قطر", "جنس", "شماره خط", "متراژ نصب", "محل نصب", "جوش مرتبط")
                bundle.fittings.forEach {
                    row(it.fittingNumber, it.fittingType, it.diameter, it.material, it.lineNumber, it.installMeterage, it.installLocation, it.relatedWeldNumbers)
                }
            }
            ReportType.RISERS, ReportType.RISER_OWNERS -> {
                row("شماره علمک", "اشتراک", "نام مالک", "تلفن", "خیابان", "پلاک", "قطر", "طول", "وضعیت", "فاصله از جدول")
                bundle.risers.forEach {
                    val owner = if (filter.includePrivateOwners) "${it.ownerFirstName} ${it.ownerLastName}" else SecurityCryptoUtils.maskSensitiveText("${it.ownerFirstName} ${it.ownerLastName}")
                    val phone = if (filter.includePrivateOwners) it.phoneNumber else SecurityCryptoUtils.maskSensitiveText(it.phoneNumber)
                    row(it.riserNumber, it.subscriptionNumber, owner, phone, it.streetName, it.buildingPlaque, it.riserDiameter, it.executedLength, it.status, it.distanceFromCurbOrWall)
                }
            }
            else -> {
                row("بخش", "شناسه", "جزئیات", "مقدار/وضعیت", "تاریخ")
                bundle.pipelines.forEach { row("خط لوله", "${it.lineId}-${it.segmentNumber}", it.streetName, "${it.executedLength} متر", it.executionDateShamsi) }
                bundle.welds.forEach { row("جوش", it.weldNumber, it.welderName, it.status, it.weldDateShamsi) }
                bundle.fittings.forEach { row("اتصال", it.fittingNumber, it.fittingType, "${it.installMeterage} متر", "") }
                bundle.risers.forEach { row("علمک", it.riserNumber, it.streetName, it.status, it.executionDateShamsi) }
            }
        }

        outputFile.parentFile?.mkdirs()
        outputFile.writeText(sb.toString(), Charsets.UTF_8)
        outputFile
    }
}
