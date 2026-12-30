package com.example.reports

import com.example.data.FieldConstants
import com.example.data.ProjectSnapshotBundle
import com.example.util.SecurityCryptoUtils
import com.example.util.ShamsiDateUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.math.max

class ExcelXlsxGenerator {

    private sealed class CellVal {
        data class Text(val v: String, val style: Int = 1) : CellVal()
        data class Num(val v: Double, val style: Int = 2) : CellVal()
        data class Formula(val expr: String, val cached: Double = 0.0, val style: Int = 3) : CellVal()
    }

    private data class SheetData(
        val name: String,
        val headers: List<String>,
        val rows: List<List<CellVal>>,
        val autoFilter: Boolean = true
    )

    suspend fun generateProjectWorkbook(
        rawBundle: ProjectSnapshotBundle,
        filter: ReportFilter,
        outputFile: File
    ): File = withContext(Dispatchers.IO) {
        val bundle = ReportDataFilter.apply(rawBundle, filter)
        val p = bundle.project
        val useFa = filter.usePersianDigits

        fun txt(s: String, style: Int = 1): CellVal =
            CellVal.Text(if (useFa) ShamsiDateUtils.toPersianDigits(s) else s, style)

        fun rawTxt(s: String, style: Int = 1): CellVal = CellVal.Text(s, style)
        fun num(d: Double): CellVal = CellVal.Num(d, 2)

        // Sheet 1: اطلاعات پروژه
        val sheet1 = SheetData(
            name = "اطلاعات پروژه",
            headers = listOf("عنوان مشخصه", "مقدار ثبت‌شده"),
            rows = listOf(
                listOf(rawTxt("نام پروژه"), rawTxt(p.name)),
                listOf(rawTxt("شماره قرارداد"), txt(p.contractNumber)),
                listOf(rawTxt("شماره پیمان"), txt(p.agreementNumber)),
                listOf(rawTxt("شرکت پیمانکار"), rawTxt(p.contractorCompany)),
                listOf(rawTxt("کارفرما"), rawTxt(p.employer)),
                listOf(rawTxt("منطقه شرکت گاز"), txt(p.gasRegion)),
                listOf(rawTxt("نام ناظر"), rawTxt(p.supervisorName)),
                listOf(rawTxt("نام سرپرست کارگاه"), rawTxt(p.siteManagerName)),
                listOf(rawTxt("نام برداشتکار"), rawTxt(p.surveyorName)),
                listOf(rawTxt("تاریخ شروع (شمسی)"), txt(p.startDateShamsi)),
                listOf(rawTxt("تاریخ پایان (شمسی)"), txt(p.endDateShamsi)),
                listOf(rawTxt("محدوده جغرافیایی"), rawTxt(p.geographicArea)),
                listOf(rawTxt("نوع پروژه"), rawTxt(p.projectType)),
                listOf(rawTxt("توضیحات"), rawTxt(p.description))
            ),
            autoFilter = false
        )

        // Sheet 2: خطوط لوله (plus total formula row)
        val pipeRows = bundle.pipelines.map { l ->
            listOf(
                txt(l.lineId),
                txt(l.segmentNumber),
                rawTxt(l.pipeType),
                txt(l.diameter),
                txt(l.thickness),
                txt(l.networkPressure),
                rawTxt(l.material),
                rawTxt(l.standard),
                txt(l.batchNumber),
                num(l.executedLength),
                num(l.cumulativeMeterage),
                num(l.burialDepth),
                num(l.trenchWidth),
                txt(l.executionDateShamsi),
                rawTxt(l.streetName),
                rawTxt(l.alleyName),
                rawTxt("${l.routeFromA} تا ${l.routeToB}"),
                rawTxt(l.executionStatus),
                rawTxt(l.description)
            )
        }.toMutableList()
        if (pipeRows.isNotEmpty()) {
            val lastRow = pipeRows.size + 1
            pipeRows.add(
                listOf(
                    rawTxt("جمع کل متراژ", 4), rawTxt("", 4), rawTxt("", 4), rawTxt("", 4),
                    rawTxt("", 4), rawTxt("", 4), rawTxt("", 4), rawTxt("", 4), rawTxt("", 4),
                    CellVal.Formula("SUM(J2:J$lastRow)", bundle.pipelines.sumOf { it.executedLength }, 3),
                    rawTxt("", 4), rawTxt("", 4), rawTxt("", 4), rawTxt("", 4), rawTxt("", 4),
                    rawTxt("", 4), rawTxt("", 4), rawTxt("", 4), rawTxt("", 4)
                )
            )
        }
        val sheet2 = SheetData(
            name = "خطوط لوله",
            headers = listOf(
                "شناسه خط", "شماره قطعه", "نوع لوله", "قطر", "ضخامت", "فشار شبکه",
                "جنس", "استاندارد", "شماره بچ", "طول اجراشده (متر)", "متراژ تجمعی",
                "عمق دفن", "عرض ترانشه", "تاریخ اجرا", "خیابان", "کوچه", "مسیر A تا B",
                "وضعیت اجرا", "توضیحات"
            ),
            rows = pipeRows
        )

        // Sheet 3: جوش‌ها
        val sheet3 = SheetData(
            name = "جوش‌ها",
            headers = listOf(
                "شماره جوش", "قطعه اول", "قطعه دوم", "نوع جوش", "نوع اتصال", "قطر",
                "نام جوشکار", "کد جوشکار", "تاریخ شمسی", "ساعت", "دستگاه جوش",
                "شماره دستگاه", "روش جوشکاری", "وضعیت جوش", "نتیجه تست", "شماره گزارش QC", "توضیحات"
            ),
            rows = bundle.welds.map { w ->
                listOf(
                    txt(w.weldNumber), txt(w.segmentOneNumber), txt(w.segmentTwoNumber),
                    rawTxt(w.weldType), rawTxt(w.jointType), txt(w.diameter),
                    rawTxt(w.welderName), txt(w.welderCode), txt(w.weldDateShamsi),
                    txt(w.weldTime), rawTxt(w.weldingMachine), txt(w.machineNumber),
                    rawTxt(w.weldingMethod), rawTxt(w.status), rawTxt(w.testResult),
                    txt(w.qcReportNumber), rawTxt(w.description)
                )
            }
        )

        // Sheet 4: جوشکاران
        val sheet4 = SheetData(
            name = "جوشکاران",
            headers = listOf(
                "نام و نام خانوادگی", "کد جوشکار", "شماره گواهینامه", "نوع تخصص",
                "روش‌های مجاز", "قطرهای مجاز", "اعتبار گواهینامه", "شرکت پیمانکار",
                "شماره تماس", "تعداد جوش ثبت‌شده", "تعداد تأییدشده", "تعداد مردود"
            ),
            rows = bundle.welders.map { wr ->
                val wrWelds = bundle.welds.filter { it.welderCode == wr.welderCode || it.welderName == wr.fullName }
                listOf(
                    rawTxt(wr.fullName), txt(wr.welderCode), txt(wr.certificateNumber),
                    rawTxt(wr.specialty), rawTxt(wr.allowedMethods), txt(wr.allowedDiameters),
                    txt(wr.certExpiryShamsi), rawTxt(wr.contractorCompany), txt(wr.phoneNumber),
                    num(wrWelds.size.toDouble()),
                    num(wrWelds.count { it.status == "تأییدشده" }.toDouble()),
                    num(wrWelds.count { it.status == "مردود" }.toDouble())
                )
            }
        )

        // Sheet 5: اتصالات
        val sheet5 = SheetData(
            name = "اتصالات",
            headers = listOf(
                "شماره اتصال", "نوع اتصال", "قطر", "جنس", "محل نصب",
                "جوش‌های مرتبط", "شماره خط لوله", "متراژ محل نصب", "توضیحات"
            ),
            rows = bundle.fittings.map { f ->
                listOf(
                    txt(f.fittingNumber), rawTxt(f.fittingType), txt(f.diameter),
                    rawTxt(f.material), rawTxt(f.installLocation), txt(f.relatedWeldNumbers),
                    txt(f.lineNumber), num(f.installMeterage), rawTxt(f.description)
                )
            }
        )

        // Sheet 6: علمک‌ها
        val sheet6 = SheetData(
            name = "علمک‌ها",
            headers = listOf(
                "شماره علمک", "شماره اشتراک", "شماره پرونده", "خیابان", "کوچه", "پلاک",
                "نوع ملک", "قطر علمک", "جنس لوله", "طول اجراشده", "محل اتصال به خط",
                "جوش اتصال", "نوع اتصال", "فاصله از جدول/دیوار", "تاریخ اجرا",
                "پیمانکار", "مجری", "وضعیت علمک", "توضیحات"
            ),
            rows = bundle.risers.map { r ->
                listOf(
                    txt(r.riserNumber), txt(r.subscriptionNumber), txt(r.fileNumber),
                    rawTxt(r.streetName), rawTxt(r.alleyName), txt(r.buildingPlaque),
                    rawTxt(r.propertyType), txt(r.riserDiameter), rawTxt(r.pipeMaterial),
                    num(r.executedLength), rawTxt(r.mainLineConnectionPoint),
                    txt(r.connectionWeldNumber), rawTxt(r.connectionType),
                    txt(r.distanceFromCurbOrWall), txt(r.executionDateShamsi),
                    rawTxt(r.contractorName), rawTxt(r.executorName), rawTxt(r.status),
                    rawTxt(r.description)
                )
            }
        )

        // Sheet 7: مالکین علمک
        val sheet7 = SheetData(
            name = "مالکین علمک",
            headers = listOf(
                "شماره علمک", "شماره اشتراک", "نام مالک", "نام خانوادگی",
                "شماره تماس", "آدرس کامل", "پلاک", "نوع ملک", "وضعیت علمک"
            ),
            rows = bundle.risers.map { r ->
                val fn = if (filter.includePrivateOwners) r.ownerFirstName else SecurityCryptoUtils.maskSensitiveText(r.ownerFirstName)
                val ln = if (filter.includePrivateOwners) r.ownerLastName else SecurityCryptoUtils.maskSensitiveText(r.ownerLastName)
                val ph = if (filter.includePrivateOwners) r.phoneNumber else SecurityCryptoUtils.maskSensitiveText(r.phoneNumber)
                listOf(
                    txt(r.riserNumber), txt(r.subscriptionNumber), rawTxt(fn), rawTxt(ln),
                    txt(ph), rawTxt(r.fullAddress), txt(r.buildingPlaque),
                    rawTxt(r.propertyType), rawTxt(r.status)
                )
            }
        )

        // Sheet 8: شیرآلات
        val valves = bundle.fittings.filter { it.fittingType.contains("شیر") || it.fittingType.contains("فلنج") }
        val sheet8 = SheetData(
            name = "شیرآلات",
            headers = listOf("شماره شیر/تجهیز", "نوع", "قطر", "جنس", "شماره خط", "متراژ نصب", "محل نصب", "توضیحات"),
            rows = valves.map { v ->
                listOf(
                    txt(v.fittingNumber), rawTxt(v.fittingType), txt(v.diameter),
                    rawTxt(v.material), txt(v.lineNumber), num(v.installMeterage),
                    rawTxt(v.installLocation), rawTxt(v.description)
                )
            }
        )

        // Sheet 9: گزارش روزانه
        val sheet9 = SheetData(
            name = "گزارش روزانه",
            headers = listOf(
                "تاریخ شمسی", "محدوده اجرا", "متراژ روزانه", "تعداد جوش", "تعداد اتصال",
                "تعداد علمک", "علمک گازدار", "تعداد حفاری", "پیشرفت (٪)",
                "برداشتکار", "سرپرست", "وضعیت کار", "مشکلات اجرایی", "توضیحات"
            ),
            rows = bundle.dailyReports.map { d ->
                listOf(
                    txt(d.dateShamsi), rawTxt(d.executionArea), num(d.dailyPipeMeterage),
                    num(d.weldCount.toDouble()), num(d.fittingCount.toDouble()),
                    num(d.riserCount.toDouble()), num(d.liveGasRiserCount.toDouble()),
                    num(d.excavationCount.toDouble()), num(d.progressPercent),
                    rawTxt(d.surveyorName), rawTxt(d.supervisorName), rawTxt(d.workStatus),
                    rawTxt(d.executionIssues), rawTxt(d.description)
                )
            }
        )

        // Sheet 10: مغایرت‌ها
        val sheet10 = SheetData(
            name = "مغایرت‌ها",
            headers = listOf(
                "عنوان مغایرت", "دسته‌بندی", "کد مرجع", "مشخصه مصوب",
                "اجرای واقعی", "خیابان / محل", "شدت", "وضعیت", "تاریخ شمسی", "توضیحات"
            ),
            rows = bundle.discrepancies.map { d ->
                listOf(
                    rawTxt(d.title), rawTxt(d.category), txt(d.referenceCode),
                    rawTxt(d.approvedSpec), rawTxt(d.actualExecutedSpec),
                    rawTxt(d.streetOrLocation), rawTxt(d.severity), rawTxt(d.status),
                    txt(d.dateShamsi), rawTxt(d.description)
                )
            }
        )

        // Sheet 11: مختصات GPS و UTM
        val gpsRows = mutableListOf<List<CellVal>>()
        bundle.pipelines.forEach { l ->
            if (l.startLat != null && l.startLon != null) {
                gpsRows.add(listOf(
                    rawTxt("ابتدای خط"), txt("${l.lineId}-${l.segmentNumber}"), rawTxt(l.streetName),
                    num(l.startLat), num(l.startLon),
                    num(l.startUtmEasting ?: 0.0), num(l.startUtmNorthing ?: 0.0), rawTxt(l.startUtmZone)
                ))
            }
            if (l.endLat != null && l.endLon != null) {
                gpsRows.add(listOf(
                    rawTxt("انتهای خط"), txt("${l.lineId}-${l.segmentNumber}"), rawTxt(l.streetName),
                    num(l.endLat), num(l.endLon),
                    num(l.endUtmEasting ?: 0.0), num(l.endUtmNorthing ?: 0.0), rawTxt(l.endUtmZone)
                ))
            }
        }
        bundle.welds.forEach { w ->
            if (w.lat != null && w.lon != null) {
                gpsRows.add(listOf(
                    rawTxt("محل جوش"), txt(w.weldNumber), rawTxt(w.welderName),
                    num(w.lat), num(w.lon),
                    num(w.utmEasting ?: 0.0), num(w.utmNorthing ?: 0.0), rawTxt(w.utmZone)
                ))
            }
        }
        bundle.fittings.forEach { f ->
            if (f.lat != null && f.lon != null) {
                gpsRows.add(listOf(
                    rawTxt(if (f.fittingType.contains("شیر")) "محل شیر" else "محل اتصال"),
                    txt(f.fittingNumber), rawTxt(f.installLocation),
                    num(f.lat), num(f.lon),
                    num(f.utmEasting ?: 0.0), num(f.utmNorthing ?: 0.0), rawTxt(f.utmZone)
                ))
            }
        }
        bundle.risers.forEach { r ->
            if (r.lat != null && r.lon != null) {
                gpsRows.add(listOf(
                    rawTxt("محل علمک"), txt(r.riserNumber), rawTxt(r.streetName),
                    num(r.lat), num(r.lon),
                    num(r.utmEasting ?: 0.0), num(r.utmNorthing ?: 0.0), rawTxt(r.utmZone)
                ))
            }
        }
        val sheet11 = SheetData(
            name = "مختصات GPS و UTM",
            headers = listOf("نوع نقطه", "شناسه/شماره", "شرح / موقعیت", "Latitude", "Longitude", "UTM Easting", "UTM Northing", "Zone"),
            rows = gpsRows
        )

        // Sheet 12: خلاصه آماری پروژه (with live Excel formulas!)
        val pipeCount = bundle.pipelines.size
        val weldCount = bundle.welds.size
        val riserCount = bundle.risers.size
        val pipeFormula = if (pipeCount > 0) "SUM('خطوط لوله'!J2:J${pipeCount + 1})" else "0"
        val weldCountFormula = if (weldCount > 0) "COUNTA('جوش‌ها'!A2:A${weldCount + 1})" else "0"
        val riserCountFormula = if (riserCount > 0) "COUNTA('علمک‌ها'!A2:A${riserCount + 1})" else "0"
        val gasRiserFormula = if (riserCount > 0) "COUNTIF('علمک‌ها'!R2:R${riserCount + 1},\"گازدار\")" else "0"
        val latestProgress = bundle.dailyReports.maxOfOrNull { it.progressPercent }
            ?: if (riserCount > 0) (bundle.risers.count { it.status == "گازدار" }.toDouble() / riserCount * 100.0) else 0.0
        val progressFormula = if (bundle.dailyReports.isNotEmpty()) {
            "MAX('گزارش روزانه'!I2:I${bundle.dailyReports.size + 1})"
        } else if (riserCount > 0) {
            "ROUND((B5/B4)*100,1)"
        } else {
            "0"
        }

        val sheet12 = SheetData(
            name = "خلاصه آماری پروژه",
            headers = listOf("شاخص عملکرد پروژه", "مقدار محاسبه‌شده", "واحد"),
            rows = listOf(
                listOf(rawTxt("مجموع متراژ لوله‌گذاری اجراشده"), CellVal.Formula(pipeFormula, bundle.pipelines.sumOf { it.executedLength }), rawTxt("متر")),
                listOf(rawTxt("تعداد کل جوش‌های ثبت‌شده"), CellVal.Formula(weldCountFormula, weldCount.toDouble()), rawTxt("عدد")),
                listOf(rawTxt("تعداد کل علمک‌های ثبت‌شده"), CellVal.Formula(riserCountFormula, riserCount.toDouble()), rawTxt("عدد")),
                listOf(rawTxt("تعداد علمک‌های گازدار"), CellVal.Formula(gasRiserFormula, bundle.risers.count { it.status == "گازدار" }.toDouble()), rawTxt("عدد")),
                listOf(rawTxt("درصد پیشرفت پروژه"), CellVal.Formula(progressFormula, latestProgress), rawTxt("درصد")),
                listOf(rawTxt("تعداد اتصالات ثبت‌شده"), num(bundle.fittings.size.toDouble()), rawTxt("عدد")),
                listOf(rawTxt("تعداد جوشکاران فعال"), num(bundle.welders.size.toDouble()), rawTxt("نفر")),
                listOf(rawTxt("تعداد علمک‌های ناقص / نیازمند اصلاح"), num(bundle.risers.count { it.status in FieldConstants.incompleteRiserStatuses }.toDouble()), rawTxt("عدد")),
                listOf(rawTxt("تعداد مغایرت‌های ثبت‌شده"), num(bundle.discrepancies.size.toDouble()), rawTxt("مورد")),
                listOf(rawTxt("تعداد کروکی‌های دیجیتال"), num(bundle.sketches.size.toDouble()), rawTxt("برگ"))
            ),
            autoFilter = false
        )

        val sheets = listOf(sheet1, sheet2, sheet3, sheet4, sheet5, sheet6, sheet7, sheet8, sheet9, sheet10, sheet11, sheet12)

        outputFile.parentFile?.mkdirs()
        ZipOutputStream(FileOutputStream(outputFile)).use { zip ->
            writeZipEntry(zip, "[Content_Types].xml", buildContentTypesXml(sheets.size))
            writeZipEntry(zip, "_rels/.rels", buildRootRelsXml())
            writeZipEntry(zip, "xl/workbook.xml", buildWorkbookXml(sheets))
            writeZipEntry(zip, "xl/_rels/workbook.xml.rels", buildWorkbookRelsXml(sheets.size))
            writeZipEntry(zip, "xl/styles.xml", buildStylesXml())
            sheets.forEachIndexed { index, sheet ->
                writeZipEntry(zip, "xl/worksheets/sheet${index + 1}.xml", buildWorksheetXml(sheet))
            }
        }
        outputFile
    }

    private fun writeZipEntry(zip: ZipOutputStream, path: String, content: String) {
        zip.putNextEntry(ZipEntry(path))
        zip.write(content.toByteArray(Charsets.UTF_8))
        zip.closeEntry()
    }

    private fun buildContentTypesXml(sheetCount: Int): String {
        val sb = StringBuilder()
        sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        sb.append("""<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">""")
        sb.append("""<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>""")
        sb.append("""<Default Extension="xml" ContentType="application/xml"/>""")
        sb.append("""<Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>""")
        sb.append("""<Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>""")
        for (i in 1..sheetCount) {
            sb.append("""<Override PartName="/xl/worksheets/sheet$i.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>""")
        }
        sb.append("</Types>")
        return sb.toString()
    }

    private fun buildRootRelsXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>"""

    private fun buildWorkbookXml(sheets: List<SheetData>): String {
        val sb = StringBuilder()
        sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        sb.append("""<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">""")
        sb.append("<sheets>")
        sheets.forEachIndexed { idx, s ->
            val safeName = escapeXml(s.name.take(31))
            sb.append("""<sheet name="$safeName" sheetId="${idx + 1}" r:id="rId${idx + 1}"/>""")
        }
        sb.append("</sheets></workbook>")
        return sb.toString()
    }

    private fun buildWorkbookRelsXml(sheetCount: Int): String {
        val sb = StringBuilder()
        sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        sb.append("""<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""")
        for (i in 1..sheetCount) {
            sb.append("""<Relationship Id="rId$i" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet$i.xml"/>""")
        }
        sb.append("""<Relationship Id="rId${sheetCount + 1}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>""")
        sb.append("</Relationships>")
        return sb.toString()
    }

    // Styles:
    // 0 = Header (Navy #0F2A44 fill, white bold)
    // 1 = Normal Text (bordered, RTL-friendly right align)
    // 2 = Number (bordered, center)
    // 3 = Formula Highlight (Light green fill, bold)
    // 4 = Total Row Label (Light gray fill, bold)
    private fun buildStylesXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <fonts count="3">
    <font><sz val="11"/><color rgb="FF102030"/><name val="Tahoma"/></font>
    <font><b/><sz val="11"/><color rgb="FFFFFFFF"/><name val="Tahoma"/></font>
    <font><b/><sz val="11"/><color rgb="FF0F2A44"/><name val="Tahoma"/></font>
  </fonts>
  <fills count="5">
    <fill><patternFill patternType="none"/></fill>
    <fill><patternFill patternType="gray125"/></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FF0F2A44"/></patternFill></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FFD6F4E5"/></patternFill></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FFEAF0F6"/></patternFill></fill>
  </fills>
  <borders count="2">
    <border/>
    <border>
      <left style="thin"><color rgb="FFBDC7D4"/></left>
      <right style="thin"><color rgb="FFBDC7D4"/></right>
      <top style="thin"><color rgb="FFBDC7D4"/></top>
      <bottom style="thin"><color rgb="FFBDC7D4"/></bottom>
    </border>
  </borders>
  <cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>
  <cellXfs count="5">
    <xf numFmtId="0" fontId="1" fillId="2" borderId="1" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center" wrapText="1"/></xf>
    <xf numFmtId="0" fontId="0" fillId="0" borderId="1" applyBorder="1" applyAlignment="1"><alignment horizontal="right" vertical="center" readingOrder="2"/></xf>
    <xf numFmtId="0" fontId="0" fillId="0" borderId="1" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center"/></xf>
    <xf numFmtId="0" fontId="2" fillId="3" borderId="1" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center"/></xf>
    <xf numFmtId="0" fontId="2" fillId="4" borderId="1" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="right" vertical="center"/></xf>
  </cellXfs>
</styleSheet>"""

    private fun buildWorksheetXml(sheet: SheetData): String {
        val sb = StringBuilder()
        sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        sb.append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""")

        // RTL Sheet View + Frozen Top Row
        sb.append("""<sheetViews><sheetView workbookViewId="0" rightToLeft="1">""")
        sb.append("""<pane ySplit="1" topLeftCell="A2" activePane="bottomLeft" state="frozen"/>""")
        sb.append("""</sheetView></sheetViews>""")

        // Auto-fitted Column Widths
        val colCount = max(1, sheet.headers.size)
        sb.append("<cols>")
        for (c in 0 until colCount) {
            val headerLen = sheet.headers.getOrElse(c) { "" }.length
            val maxDataLen = sheet.rows.maxOfOrNull { row ->
                when (val cell = row.getOrNull(c)) {
                    is CellVal.Text -> cell.v.length
                    is CellVal.Num -> 12
                    is CellVal.Formula -> 14
                    null -> 6
                }
            } ?: 8
            val width = (max(headerLen, maxDataLen) + 6).coerceIn(14, 48).toDouble()
            sb.append("""<col min="${c + 1}" max="${c + 1}" width="$width" customWidth="1"/>""")
        }
        sb.append("</cols>")

        sb.append("<sheetData>")
        // Header Row (Row 1)
        sb.append("""<row r="1" ht="26" customHeight="1">""")
        sheet.headers.forEachIndexed { cIdx, h ->
            val ref = "${colLetter(cIdx)}1"
            sb.append("""<c r="$ref" s="0" t="inlineStr"><is><t>${escapeXml(h)}</t></is></c>""")
        }
        sb.append("</row>")

        // Data Rows
        sheet.rows.forEachIndexed { rIdx, row ->
            val rowNum = rIdx + 2
            sb.append("""<row r="$rowNum" ht="21" customHeight="1">""")
            row.forEachIndexed { cIdx, cell ->
                val ref = "${colLetter(cIdx)}$rowNum"
                when (cell) {
                    is CellVal.Text -> {
                        sb.append("""<c r="$ref" s="${cell.style}" t="inlineStr"><is><t>${escapeXml(cell.v)}</t></is></c>""")
                    }
                    is CellVal.Num -> {
                        sb.append("""<c r="$ref" s="${cell.style}"><v>${cell.v}</v></c>""")
                    }
                    is CellVal.Formula -> {
                        sb.append("""<c r="$ref" s="${cell.style}"><f>${escapeXml(cell.expr)}</f><v>${cell.cached}</v></c>""")
                    }
                }
            }
            sb.append("</row>")
        }
        sb.append("</sheetData>")

        if (sheet.autoFilter && sheet.headers.isNotEmpty()) {
            val endCol = colLetter(sheet.headers.size - 1)
            val endRow = max(1, sheet.rows.size + 1)
            sb.append("""<autoFilter ref="A1:$endCol$endRow"/>""")
        }

        sb.append("</worksheet>")
        return sb.toString()
    }

    private fun colLetter(index: Int): String {
        var i = index
        val sb = StringBuilder()
        while (i >= 0) {
            sb.append(('A'.code + (i % 26)).toChar())
            i = (i / 26) - 1
        }
        return sb.reverse().toString()
    }

    private fun escapeXml(input: String): String = input
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")
}
