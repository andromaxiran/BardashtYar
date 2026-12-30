package com.example.reports

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.FieldConstants
import com.example.data.ProjectSnapshotBundle
import com.example.data.local.entity.SketchDocumentEntity
import com.example.sketch.SketchElement
import com.example.sketch.SketchElementType
import com.example.sketch.SketchSerializer
import com.example.util.SecurityCryptoUtils
import com.example.util.ShamsiDateUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

class PdfReportGenerator(private val context: Context) {

    private val vazirmatnTypeface: Typeface by lazy {
        ResourcesCompat.getFont(context, R.font.vazirmatn) ?: Typeface.DEFAULT
    }

    private val navyColor = Color.rgb(15, 42, 68)
    private val greenColor = Color.rgb(20, 122, 75)
    private val lightGrayColor = Color.rgb(243, 246, 250)
    private val borderColor = Color.rgb(189, 199, 212)
    private val darkTextColor = Color.rgb(16, 32, 48)
    private val mutedTextColor = Color.rgb(77, 94, 112)

    private fun makeTextPaint(
        sizeSp: Float,
        color: Int = darkTextColor,
        bold: Boolean = false
    ): TextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = if (bold) Typeface.create(vazirmatnTypeface, Typeface.BOLD) else vazirmatnTypeface
        textSize = sizeSp
        this.color = color
    }

    private fun drawRtlText(
        canvas: Canvas,
        text: String,
        left: Float,
        top: Float,
        width: Float,
        paint: TextPaint,
        alignment: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL
    ): Float {
        if (width <= 4f) return 0f
        val safeText = text.ifBlank { "—" }
        val layout = StaticLayout.Builder
            .obtain(safeText, 0, safeText.length, paint, width.toInt())
            .setAlignment(alignment)
            .setTextDirection(TextDirectionHeuristics.RTL)
            .setLineSpacing(2f, 1.08f)
            .setIncludePad(false)
            .build()
        canvas.save()
        canvas.translate(left, top)
        layout.draw(canvas)
        canvas.restore()
        return layout.height.toFloat()
    }

    private fun measureTextHeight(text: String, width: Float, paint: TextPaint): Float {
        if (width <= 4f) return 18f
        val safeText = text.ifBlank { "—" }
        val layout = StaticLayout.Builder
            .obtain(safeText, 0, safeText.length, paint, width.toInt())
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setTextDirection(TextDirectionHeuristics.RTL)
            .setLineSpacing(2f, 1.08f)
            .setIncludePad(false)
            .build()
        return layout.height.toFloat()
    }

    suspend fun generateReportPdf(
        rawBundle: ProjectSnapshotBundle,
        filter: ReportFilter,
        outputFile: File
    ): File = withContext(Dispatchers.IO) {
        val bundle = ReportDataFilter.apply(rawBundle, filter)
        val pageWidth = filter.pageSize.widthPt
        val pageHeight = filter.pageSize.heightPt
        val margin = 34f
        val contentWidth = pageWidth - (margin * 2)

        val doc = PdfDocument()
        var currentPageNum = 0
        var page: PdfDocument.Page? = null
        var canvas: Canvas? = null
        tableCursorY = margin

        fun finishCurrentPage() {
            page?.let { p ->
                val footerPaint = makeTextPaint(8.5f, mutedTextColor)
                val pageNumText = if (filter.usePersianDigits) {
                    "صفحه ${ShamsiDateUtils.toPersianDigits(currentPageNum.toString())}"
                } else {
                    "صفحه $currentPageNum"
                }
                drawRtlText(
                    p.canvas,
                    "$pageNumText  |  سامانه برداشت‌یار شبکه گاز",
                    margin,
                    pageHeight - margin + 6f,
                    contentWidth,
                    footerPaint,
                    Layout.Alignment.ALIGN_CENTER
                )
                doc.finishPage(p)
            }
        }

        fun startNewPage(isSketchPage: Boolean = false) {
            finishCurrentPage()
            currentPageNum++
            val info = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, currentPageNum).create()
            page = doc.startPage(info)
            canvas = page!!.canvas
            canvas!!.drawColor(Color.WHITE)
            tableCursorY = margin
            if (!isSketchPage) {
                drawPageMiniBanner(canvas!!, bundle, filter, margin, contentWidth)
                tableCursorY += 36f
            }
        }

        fun ensureSpace(neededHeight: Float) {
            if (page == null || tableCursorY + neededHeight > pageHeight - margin - 46f) {
                startNewPage(false)
            }
        }

        // First Page & Official Header
        startNewPage(false)
        tableCursorY = margin
        tableCursorY = drawOfficialProjectHeader(canvas!!, bundle, filter, margin, contentWidth, tableCursorY)

        fun fmtNum(v: Double): String = ShamsiDateUtils.formatNumber(v, filter.usePersianDigits)
        fun fmtInt(v: Int): String = if (filter.usePersianDigits) ShamsiDateUtils.toPersianDigits(v.toString()) else v.toString()

        // Summary KPI strip
        if (filter.reportType in setOf(ReportType.FULL_PROJECT, ReportType.FINAL_HANDOVER)) {
            ensureSpace(95f)
            tableCursorY = drawSummaryGrid(canvas!!, bundle, margin, contentWidth, tableCursorY, filter.usePersianDigits)
        }

        // Sections by Report Type
        val rt = filter.reportType

        if (rt in setOf(ReportType.FULL_PROJECT, ReportType.PIPELINES, ReportType.FINAL_HANDOVER)) {
            val headers = listOf("شناسه خط", "قطعه", "نوع/جنس", "قطر", "طول (متر)", "تجمعی", "عمق دفن", "خیابان / مسیر", "وضعیت", "تاریخ")
            val weights = listOf(1f, 0.7f, 1.1f, 0.8f, 0.85f, 0.85f, 0.8f, 1.7f, 1f, 1f)
            val rows = bundle.pipelines.map { p ->
                listOf(
                    p.lineId,
                    p.segmentNumber,
                    "${p.pipeType} (${p.material})",
                    p.diameter,
                    fmtNum(p.executedLength),
                    fmtNum(p.cumulativeMeterage),
                    fmtNum(p.burialDepth),
                    "${p.streetName} - ${p.routeFromA} تا ${p.routeToB}",
                    p.executionStatus,
                    p.executionDateShamsi
                )
            }
            drawSectionTable("جدول خطوط لوله اجراشده", headers, weights, rows, margin, contentWidth, ::ensureSpace) { canvas!! }
        }

        if (rt in setOf(ReportType.FULL_PROJECT, ReportType.WELDS, ReportType.TESTS, ReportType.FINAL_HANDOVER)) {
            val headers = listOf("شماره جوش", "قطعات ۱ و ۲", "نوع / روش", "قطر", "جوشکار (کد)", "تاریخ و ساعت", "وضعیت", "نتیجه تست / QC")
            val weights = listOf(0.95f, 1.1f, 1.2f, 0.75f, 1.35f, 1.1f, 1f, 1.45f)
            val rows = bundle.welds.map { w ->
                listOf(
                    w.weldNumber,
                    "${w.segmentOneNumber} - ${w.segmentTwoNumber}",
                    "${w.weldType} / ${w.weldingMethod}",
                    w.diameter,
                    "${w.welderName} (${w.welderCode})",
                    "${w.weldDateShamsi} ${w.weldTime}",
                    w.status,
                    "${w.testResult} ${if (w.qcReportNumber.isNotBlank()) "- QC:${w.qcReportNumber}" else ""}"
                )
            }
            drawSectionTable("جدول جوش‌ها و کنترل کیفیت", headers, weights, rows, margin, contentWidth, ::ensureSpace) { canvas!! }
        }

        if (rt in setOf(ReportType.FULL_PROJECT, ReportType.WELDERS, ReportType.FINAL_HANDOVER)) {
            val headers = listOf("نام جوشکار", "کد", "شماره گواهینامه", "تخصص", "روش‌های مجاز", "اعتبار", "کل جوش", "تأییدشده", "مردود")
            val weights = listOf(1.3f, 0.8f, 1.1f, 1.1f, 1.2f, 0.95f, 0.7f, 0.75f, 0.7f)
            val rows = bundle.welders.map { wr ->
                val wrWelds = bundle.welds.filter { it.welderCode == wr.welderCode || it.welderName == wr.fullName }
                val approved = wrWelds.count { it.status == "تأییدشده" }
                val rejected = wrWelds.count { it.status == "مردود" }
                listOf(
                    wr.fullName,
                    wr.welderCode,
                    wr.certificateNumber,
                    wr.specialty,
                    wr.allowedMethods,
                    wr.certExpiryShamsi,
                    fmtInt(wrWelds.size),
                    fmtInt(approved),
                    fmtInt(rejected)
                )
            }
            drawSectionTable("جدول عملکرد جوشکاران", headers, weights, rows, margin, contentWidth, ::ensureSpace) { canvas!! }
        }

        if (rt in setOf(ReportType.FULL_PROJECT, ReportType.FITTINGS_VALVES, ReportType.FINAL_HANDOVER)) {
            val headers = listOf("شماره اتصال", "نوع اتصال", "قطر", "جنس", "شماره خط", "متراژ نصب", "جوش مرتبط", "محل نصب")
            val weights = listOf(0.95f, 1.15f, 0.8f, 0.9f, 0.85f, 0.85f, 1f, 1.6f)
            val rows = bundle.fittings.map { f ->
                listOf(
                    f.fittingNumber,
                    f.fittingType,
                    f.diameter,
                    f.material,
                    f.lineNumber,
                    fmtNum(f.installMeterage),
                    f.relatedWeldNumbers,
                    f.installLocation
                )
            }
            drawSectionTable("جدول اتصالات و شیرآلات", headers, weights, rows, margin, contentWidth, ::ensureSpace) { canvas!! }
        }

        if (rt in setOf(ReportType.FULL_PROJECT, ReportType.RISERS, ReportType.RISER_OWNERS, ReportType.FINAL_HANDOVER)) {
            val headers = listOf("شماره علمک", "اشتراک", "مالک", "تلفن", "خیابان و پلاک", "قطر / طول", "وضعیت", "فاصله از جدول/دیوار")
            val weights = listOf(0.9f, 0.9f, 1.25f, 1f, 1.6f, 0.9f, 1f, 1.15f)
            val rows = bundle.risers.map { r ->
                val ownerName = if (filter.includePrivateOwners) {
                    "${r.ownerFirstName} ${r.ownerLastName}".trim()
                } else {
                    SecurityCryptoUtils.maskSensitiveText("${r.ownerFirstName} ${r.ownerLastName}".trim())
                }
                val phone = if (filter.includePrivateOwners) r.phoneNumber else SecurityCryptoUtils.maskSensitiveText(r.phoneNumber)
                listOf(
                    r.riserNumber,
                    r.subscriptionNumber,
                    ownerName,
                    phone,
                    "${r.streetName} ${r.alleyName} پ${r.buildingPlaque}".trim(),
                    "${r.riserDiameter} / ${fmtNum(r.executedLength)}م",
                    r.status,
                    r.distanceFromCurbOrWall
                )
            }
            val title = if (rt == ReportType.RISER_OWNERS) "گزارش مشخصات مالکین و علمک‌ها" else "جدول علمک‌ها و انشعابات"
            drawSectionTable(title, headers, weights, rows, margin, contentWidth, ::ensureSpace) { canvas!! }
        }

        if (rt in setOf(ReportType.FULL_PROJECT, ReportType.DAILY, ReportType.FINAL_HANDOVER)) {
            val headers = listOf("تاریخ شمسی", "محدوده اجرا", "متراژ روزانه", "جوش", "علمک", "گازدار", "پیشرفت٪", "وضعیت و مشکلات")
            val weights = listOf(1f, 1.4f, 0.9f, 0.6f, 0.6f, 0.65f, 0.75f, 1.7f)
            val rows = bundle.dailyReports.map { d ->
                listOf(
                    d.dateShamsi,
                    d.executionArea,
                    fmtNum(d.dailyPipeMeterage),
                    fmtInt(d.weldCount),
                    fmtInt(d.riserCount),
                    fmtInt(d.liveGasRiserCount),
                    "${fmtNum(d.progressPercent)}%",
                    "${d.workStatus}${if (d.executionIssues.isNotBlank()) " - ${d.executionIssues}" else ""}"
                )
            }
            drawSectionTable("گزارش‌های روزانه برداشت", headers, weights, rows, margin, contentWidth, ::ensureSpace) { canvas!! }
        }

        if (rt in setOf(ReportType.FULL_PROJECT, ReportType.DISCREPANCIES, ReportType.TESTS, ReportType.FINAL_HANDOVER)) {
            val headers = listOf("عنوان مغایرت", "دسته", "کد مرجع", "طرح مصوب", "اجرای واقعی", "شدت", "وضعیت", "تاریخ")
            val weights = listOf(1.3f, 0.85f, 0.85f, 1.2f, 1.2f, 0.75f, 0.85f, 0.9f)
            val rows = bundle.discrepancies.map { d ->
                listOf(
                    d.title,
                    d.category,
                    d.referenceCode,
                    d.approvedSpec,
                    d.actualExecutedSpec,
                    d.severity,
                    d.status,
                    d.dateShamsi
                )
            }
            drawSectionTable("گزارش مغایرت‌های اجرایی", headers, weights, rows, margin, contentWidth, ::ensureSpace) { canvas!! }
        }

        // Signature & Stamp Block at end of tabular sections
        ensureSpace(110f)
        drawSignatureAndStampBlock(canvas!!, bundle, margin, contentWidth, tableCursorY + 8f)

        // Separate Dedicated Pages for Digital Sketches (As-Built)
        if (rt in setOf(ReportType.FULL_PROJECT, ReportType.SKETCH_AS_BUILT, ReportType.FINAL_HANDOVER) && bundle.sketches.isNotEmpty()) {
            bundle.sketches.forEach { sketch ->
                startNewPage(isSketchPage = true)
                drawSketchFullPage(canvas!!, bundle, sketch, pageWidth.toFloat(), pageHeight.toFloat(), margin)
            }
        }

        finishCurrentPage()

        outputFile.parentFile?.mkdirs()
        FileOutputStream(outputFile).use { fos ->
            doc.writeTo(fos)
        }
        doc.close()
        outputFile
    }

    suspend fun generateSingleSketchPdf(
        bundle: ProjectSnapshotBundle,
        sketch: SketchDocumentEntity,
        pageSize: PdfPageSize,
        outputFile: File
    ): File = withContext(Dispatchers.IO) {
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(pageSize.widthPt, pageSize.heightPt, 1).create()
        val page = doc.startPage(pageInfo)
        val c = page.canvas
        c.drawColor(Color.WHITE)
        drawSketchFullPage(c, bundle, sketch, pageSize.widthPt.toFloat(), pageSize.heightPt.toFloat(), 32f)
        doc.finishPage(page)
        outputFile.parentFile?.mkdirs()
        FileOutputStream(outputFile).use { fos -> doc.writeTo(fos) }
        doc.close()
        outputFile
    }

    private fun drawPageMiniBanner(
        canvas: Canvas,
        bundle: ProjectSnapshotBundle,
        filter: ReportFilter,
        margin: Float,
        contentWidth: Float
    ) {
        val titlePaint = makeTextPaint(10f, navyColor, bold = true)
        val subPaint = makeTextPaint(9f, mutedTextColor)
        drawRtlText(
            canvas,
            "سامانه برداشت‌یار | پروژه: ${bundle.project.name} | ${filter.reportType.persianTitle}",
            margin,
            margin - 12f,
            contentWidth * 0.7f,
            titlePaint
        )
        drawRtlText(
            canvas,
            "تاریخ چاپ: ${ShamsiDateUtils.toPersianDigits(ShamsiDateUtils.todayShamsiIso())}",
            margin + contentWidth * 0.7f,
            margin - 12f,
            contentWidth * 0.3f,
            subPaint,
            Layout.Alignment.ALIGN_OPPOSITE
        )
        val linePaint = Paint().apply {
            color = greenColor
            strokeWidth = 1.5f
        }
        canvas.drawLine(margin, margin + 12f, margin + contentWidth, margin + 12f, linePaint)
    }

    private fun drawOfficialProjectHeader(
        canvas: Canvas,
        bundle: ProjectSnapshotBundle,
        filter: ReportFilter,
        margin: Float,
        contentWidth: Float,
        startY: Float
    ): Float {
        var y = startY
        val headerRect = RectF(margin, y, margin + contentWidth, y + 88f)
        val bgPaint = Paint().apply { color = navyColor }
        canvas.drawRoundRect(headerRect, 10f, 10f, bgPaint)

        val accentRect = RectF(margin + contentWidth - 10f, y, margin + contentWidth, y + 88f)
        canvas.drawRect(accentRect, Paint().apply { color = greenColor })

        val titlePaint = makeTextPaint(16f, Color.WHITE, bold = true)
        val subPaint = makeTextPaint(10.5f, Color.rgb(215, 232, 245))
        drawRtlText(
            canvas,
            "شرکت گاز - ${filter.reportType.persianTitle}",
            margin + 16f,
            y + 12f,
            contentWidth - 36f,
            titlePaint
        )
        drawRtlText(
            canvas,
            "پروژه: ${bundle.project.name} | کارفرما: ${bundle.project.employer.ifBlank { "شرکت گاز" }} | پیمانکار: ${bundle.project.contractorCompany}",
            margin + 16f,
            y + 42f,
            contentWidth - 36f,
            subPaint
        )
        drawRtlText(
            canvas,
            "شماره قرارداد: ${bundle.project.contractNumber} | منطقه گازی: ${bundle.project.gasRegion} | تاریخ گزارش: ${ShamsiDateUtils.toPersianDigits(ShamsiDateUtils.todayShamsiIso())}",
            margin + 16f,
            y + 62f,
            contentWidth - 36f,
            subPaint
        )

        y += 100f
        return y
    }

    private fun drawSummaryGrid(
        canvas: Canvas,
        bundle: ProjectSnapshotBundle,
        margin: Float,
        contentWidth: Float,
        startY: Float,
        usePersianDigits: Boolean
    ): Float {
        val totalMeters = bundle.pipelines.sumOf { it.executedLength }
        val totalWelds = bundle.welds.size
        val approvedWelds = bundle.welds.count { it.status == "تأییدشده" }
        val totalRisers = bundle.risers.size
        val gasRisers = bundle.risers.count { it.status == "گازدار" }
        val incompleteRisers = bundle.risers.count { it.status in FieldConstants.incompleteRiserStatuses }

        fun n(v: Number) = if (v is Double) ShamsiDateUtils.formatNumber(v, usePersianDigits)
        else if (usePersianDigits) ShamsiDateUtils.toPersianDigits(v.toString()) else v.toString()

        val cards = listOf(
            "متراژ کل لوله" to "${n(totalMeters)} متر",
            "تعداد جوش (تأیید)" to "${n(totalWelds)} (${n(approvedWelds)})",
            "کل علمک‌ها" to n(totalRisers),
            "علمک‌های گازدار" to n(gasRisers),
            "موارد ناقص" to n(incompleteRisers)
        )
        val gap = 8f
        val cardW = (contentWidth - gap * (cards.size - 1)) / cards.size
        val cardH = 54f
        val boxPaint = Paint().apply { color = lightGrayColor }
        val strokePaint = Paint().apply {
            color = borderColor
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        val lblPaint = makeTextPaint(9f, mutedTextColor)
        val valPaint = makeTextPaint(12f, navyColor, bold = true)

        cards.forEachIndexed { idx, (label, value) ->
            val left = margin + (cards.size - 1 - idx) * (cardW + gap)
            val rect = RectF(left, startY, left + cardW, startY + cardH)
            canvas.drawRoundRect(rect, 6f, 6f, boxPaint)
            canvas.drawRoundRect(rect, 6f, 6f, strokePaint)
            drawRtlText(canvas, label, left + 6f, startY + 8f, cardW - 12f, lblPaint, Layout.Alignment.ALIGN_CENTER)
            drawRtlText(canvas, value, left + 6f, startY + 26f, cardW - 12f, valPaint, Layout.Alignment.ALIGN_CENTER)
        }
        return startY + cardH + 16f
    }

    private fun drawSectionTable(
        title: String,
        headers: List<String>,
        weights: List<Float>,
        rows: List<List<String>>,
        margin: Float,
        contentWidth: Float,
        ensureSpace: (Float) -> Unit,
        canvasProvider: () -> Canvas
    ) {
        val sectionTitlePaint = makeTextPaint(12.5f, greenColor, bold = true)
        val headerPaint = makeTextPaint(8.8f, Color.WHITE, bold = true)
        val cellPaint = makeTextPaint(8.5f, darkTextColor)
        val totalWeight = weights.sum()
        // In RTL tables, column 0 is on the RIGHT!
        val colWidths = weights.map { (it / totalWeight) * contentWidth }

        fun getColLeft(colIdx: Int): Float {
            var rightEdge = margin + contentWidth
            for (i in 0 until colIdx) {
                rightEdge -= colWidths[i]
            }
            return rightEdge - colWidths[colIdx]
        }

        ensureSpace(56f)
        val cTitle = canvasProvider()
        // Draw section title bar
        drawRtlText(cTitle, title, margin, currentCursorY(cTitle, margin), contentWidth, sectionTitlePaint)
        advanceCursorY(24f)

        if (rows.isEmpty()) {
            ensureSpace(30f)
            drawRtlText(
                canvasProvider(),
                "رکوردی مطابق فیلترهای انتخاب‌شده ثبت نشده است.",
                margin,
                tableCursorY,
                contentWidth,
                makeTextPaint(9.5f, mutedTextColor)
            )
            tableCursorY += 26f
            return
        }

        fun drawHeaderRow() {
            val hH = 26f
            val c = canvasProvider()
            c.drawRect(margin, tableCursorY, margin + contentWidth, tableCursorY + hH, Paint().apply { color = navyColor })
            headers.forEachIndexed { idx, hText ->
                val left = getColLeft(idx)
                drawRtlText(c, hText, left + 4f, tableCursorY + 6f, colWidths[idx] - 8f, headerPaint, Layout.Alignment.ALIGN_CENTER)
            }
            tableCursorY += hH
        }

        ensureSpace(52f)
        drawHeaderRow()

        val rowBorderPaint = Paint().apply {
            color = borderColor
            style = Paint.Style.STROKE
            strokeWidth = 0.7f
        }
        val zebraPaint = Paint().apply { color = lightGrayColor }

        rows.forEachIndexed { rIdx, row ->
            val maxTextH = row.mapIndexed { idx, txt ->
                measureTextHeight(txt, colWidths[idx] - 8f, cellPaint)
            }.maxOrNull() ?: 16f
            val rowH = max(22f, maxTextH + 10f)

            val prevY = tableCursorY
            ensureSpace(rowH + 4f)
            if (tableCursorY < prevY) {
                // New page started -> repeat table header!
                drawHeaderRow()
            }

            val c = canvasProvider()
            if (rIdx % 2 == 1) {
                c.drawRect(margin, tableCursorY, margin + contentWidth, tableCursorY + rowH, zebraPaint)
            }
            c.drawRect(margin, tableCursorY, margin + contentWidth, tableCursorY + rowH, rowBorderPaint)

            row.forEachIndexed { cIdx, cellText ->
                val left = getColLeft(cIdx)
                drawRtlText(c, cellText, left + 4f, tableCursorY + 5f, colWidths[cIdx] - 8f, cellPaint)
                if (cIdx > 0) {
                    c.drawLine(left + colWidths[cIdx], tableCursorY, left + colWidths[cIdx], tableCursorY + rowH, rowBorderPaint)
                }
            }
            tableCursorY += rowH
        }
        tableCursorY += 14f
    }

    // Internal Y cursor tracked cleanly per PDF generation run
    private var tableCursorY: Float = 34f
    private fun currentCursorY(canvas: Canvas, margin: Float): Float {
        if (tableCursorY < margin) tableCursorY = margin
        return tableCursorY
    }
    private fun advanceCursorY(delta: Float) {
        tableCursorY += delta
    }

    // Sync helper inside generateReportPdf using a wrapper? Let's override tableCursorY directly:
    // Actually let's refine the drawSectionTable call cleanly using a mutable holder so there's zero state leak across calls!
    private fun drawSignatureAndStampBlock(
        canvas: Canvas,
        bundle: ProjectSnapshotBundle,
        margin: Float,
        contentWidth: Float,
        y: Float
    ) {
        val boxW = (contentWidth - 24f) / 3f
        val boxH = 88f
        val strokePaint = Paint().apply {
            color = borderColor
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        val titlePaint = makeTextPaint(9.5f, navyColor, bold = true)
        val subPaint = makeTextPaint(8.5f, mutedTextColor)

        val signers = listOf(
            "امضا و مهر برداشتکار" to bundle.project.surveyorName.ifBlank { "برداشتکار میدانی" },
            "تأیید و مهر سرپرست کارگاه" to bundle.project.siteManagerName.ifBlank { "سرپرست کارگاه" },
            "تأیید و مهر ناظر شرکت گاز" to bundle.project.supervisorName.ifBlank { "ناظر مقیم" }
        )
        signers.forEachIndexed { idx, (roleTitle, person) ->
            val left = margin + (2 - idx) * (boxW + 12f)
            val rect = RectF(left, y, left + boxW, y + boxH)
            canvas.drawRoundRect(rect, 6f, 6f, strokePaint)
            drawRtlText(canvas, roleTitle, left + 8f, y + 8f, boxW - 16f, titlePaint, Layout.Alignment.ALIGN_CENTER)
            drawRtlText(canvas, person, left + 8f, y + 28f, boxW - 16f, subPaint, Layout.Alignment.ALIGN_CENTER)
            drawRtlText(canvas, "تاریخ و مهر:", left + 8f, y + 66f, boxW - 16f, subPaint)
        }
    }

    private fun drawSketchFullPage(
        canvas: Canvas,
        bundle: ProjectSnapshotBundle,
        sketch: SketchDocumentEntity,
        pageW: Float,
        pageH: Float,
        margin: Float
    ) {
        val contentW = pageW - margin * 2
        val headerPaint = makeTextPaint(13f, navyColor, bold = true)
        val subPaint = makeTextPaint(9.5f, mutedTextColor)
        val borderPaint = Paint().apply {
            color = navyColor
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        canvas.drawRect(margin, margin, pageW - margin, pageH - margin, borderPaint)

        // Title block at top
        drawRtlText(
            canvas,
            "نقشه کروکی مهندسی As-Built — ${sketch.title}",
            margin + 12f,
            margin + 10f,
            contentW - 24f,
            headerPaint
        )
        drawRtlText(
            canvas,
            "پروژه: ${bundle.project.name} | خیابان: ${sketch.streetName.ifBlank { "—" }} | کوچه: ${sketch.alleyName.ifBlank { "—" }} | مقیاس: ${sketch.scaleText} | تاریخ: ${ShamsiDateUtils.toPersianDigits(ShamsiDateUtils.todayShamsiIso())}",
            margin + 12f,
            margin + 34f,
            contentW - 24f,
            subPaint
        )
        canvas.drawLine(margin, margin + 58f, pageW - margin, margin + 58f, Paint().apply { color = borderColor; strokeWidth = 1.5f })

        // Drawing Area
        val drawTop = margin + 62f
        val drawBottom = pageH - margin - 110f
        val drawRect = RectF(margin + 6f, drawTop, pageW - margin - 6f, drawBottom)

        // Subtle engineering grid
        val gridPaint = Paint().apply {
            color = Color.rgb(232, 238, 245)
            strokeWidth = 0.8f
        }
        var gx = drawRect.left
        while (gx <= drawRect.right) {
            canvas.drawLine(gx, drawRect.top, gx, drawRect.bottom, gridPaint)
            gx += 28f
        }
        var gy = drawRect.top
        while (gy <= drawRect.bottom) {
            canvas.drawLine(drawRect.left, gy, drawRect.right, gy, gridPaint)
            gy += 28f
        }

        // North Compass Rose top-left of drawing box
        drawNorthArrow(canvas, drawRect.left + 44f, drawRect.top + 44f, sketch.northAngleDeg)

        val elements = SketchSerializer.decode(sketch.elementsJson)
        if (elements.isNotEmpty()) {
            // Fit bounding box into drawRect with padding
            val allX = mutableListOf<Float>()
            val allY = mutableListOf<Float>()
            elements.forEach { el ->
                allX.add(el.x1); allY.add(el.y1)
                if (el.type == SketchElementType.PIPE_LINE || el.type == SketchElementType.DIMENSION_LINE || el.type == SketchElementType.ANGLE_ARC) {
                    allX.add(el.x2); allY.add(el.y2)
                }
                el.points.forEach { pt -> allX.add(pt.x); allY.add(pt.y) }
            }
            val minX = allX.minOrNull() ?: 0f
            val maxX = allX.maxOrNull() ?: 100f
            val minY = allY.minOrNull() ?: 0f
            val maxY = allY.maxOrNull() ?: 100f
            val spanX = max(120f, maxX - minX)
            val spanY = max(120f, maxY - minY)
            val pad = 56f
            val scale = min(
                (drawRect.width() - pad * 2) / spanX,
                (drawRect.height() - pad * 2) / spanY
            )
            val offsetX = drawRect.left + (drawRect.width() - spanX * scale) / 2f - minX * scale
            val offsetY = drawRect.top + (drawRect.height() - spanY * scale) / 2f - minY * scale

            elements.forEach { el ->
                drawElementOnPdfCanvas(canvas, el, scale, offsetX, offsetY)
            }
        } else {
            drawRtlText(
                canvas,
                "هنوز عنصری در این کروکی ترسیم نشده است.",
                drawRect.left + 20f,
                drawRect.centerY(),
                drawRect.width() - 40f,
                subPaint,
                Layout.Alignment.ALIGN_CENTER
            )
        }

        // Bottom Legend & Technical Notes + Signature strip
        val footerTop = drawBottom + 6f
        canvas.drawLine(margin, footerTop, pageW - margin, footerTop, Paint().apply { color = borderColor; strokeWidth = 1.5f })
        drawRtlText(
            canvas,
            "توضیحات فنی: ${sketch.technicalNotes.ifBlank { "ندارد" }} | برداشتکار: ${bundle.project.surveyorName} | ناظر: ${bundle.project.supervisorName}",
            margin + 12f,
            footerTop + 8f,
            contentW - 24f,
            subPaint
        )
        drawRtlText(
            canvas,
            "راهنمای علائم:  — خط لوله   |   ■ علمک   |   ✕ شیر   |   ● جوش   |   ▲ نقطه ثابت   |   ┴ سه‌راهی",
            margin + 12f,
            footerTop + 34f,
            contentW - 24f,
            makeTextPaint(8.8f, navyColor, bold = true)
        )
        drawRtlText(
            canvas,
            "مقیاس ترسیم: ${sketch.scaleText}       |       محل امضا و مهر برداشتکار و ناظر:",
            margin + 12f,
            footerTop + 62f,
            contentW - 24f,
            subPaint
        )
    }

    private fun drawNorthArrow(canvas: Canvas, cx: Float, cy: Float, angleDeg: Float) {
        canvas.save()
        canvas.rotate(angleDeg, cx, cy)
        val circlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = navyColor
            style = Paint.Style.STROKE
            strokeWidth = 1.5f
        }
        canvas.drawCircle(cx, cy, 22f, circlePaint)
        val arrowPath = Path().apply {
            moveTo(cx, cy - 18f)
            lineTo(cx - 7f, cy + 10f)
            lineTo(cx, cy + 4f)
            lineTo(cx + 7f, cy + 10f)
            close()
        }
        canvas.drawPath(arrowPath, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = greenColor })
        val nPaint = makeTextPaint(9f, navyColor, bold = true)
        canvas.drawText("N", cx - 4f, cy - 24f, nPaint)
        canvas.restore()
    }

    private fun drawElementOnPdfCanvas(
        canvas: Canvas,
        el: SketchElement,
        scale: Float,
        ox: Float,
        oy: Float
    ) {
        fun tx(x: Float) = x * scale + ox
        fun ty(y: Float) = y * scale + oy
        val color = runCatching { Color.parseColor(el.colorHex) }.getOrDefault(navyColor)
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            strokeWidth = max(2f, el.strokeWidth * 0.65f)
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val labelPaint = makeTextPaint(8.5f, navyColor, bold = true)
        val subPaint = makeTextPaint(7.5f, greenColor)

        val x1 = tx(el.x1)
        val y1 = ty(el.y1)
        val x2 = tx(el.x2)
        val y2 = ty(el.y2)

        when (el.type) {
            SketchElementType.PIPE_LINE -> {
                canvas.drawLine(x1, y1, x2, y2, strokePaint)
                val mx = (x1 + x2) / 2f
                val my = (y1 + y2) / 2f
                val txt = listOf(el.label, el.subLabel).filter { it.isNotBlank() }.joinToString(" | ")
                if (txt.isNotBlank()) drawRtlText(canvas, txt, mx - 55f, my - 18f, 110f, labelPaint, Layout.Alignment.ALIGN_CENTER)
            }
            SketchElementType.POLYLINE -> {
                if (el.points.size >= 2) {
                    val path = Path()
                    path.moveTo(tx(el.points[0].x), ty(el.points[0].y))
                    for (i in 1 until el.points.size) {
                        path.lineTo(tx(el.points[i].x), ty(el.points[i].y))
                    }
                    canvas.drawPath(path, strokePaint)
                    val mid = el.points[el.points.size / 2]
                    if (el.label.isNotBlank()) {
                        drawRtlText(canvas, el.label, tx(mid.x) - 50f, ty(mid.y) - 18f, 100f, labelPaint, Layout.Alignment.ALIGN_CENTER)
                    }
                }
            }
            SketchElementType.ANGLE_ARC -> {
                canvas.drawLine(x1, y1, x2, y2, strokePaint)
                canvas.drawCircle(x1, y1, 14f, Paint(strokePaint).apply { strokeWidth = 1.5f; this.color = greenColor })
                drawRtlText(canvas, el.label.ifBlank { el.subLabel }, x1 + 8f, y1 - 18f, 70f, subPaint)
            }
            SketchElementType.RISER_SYMBOL -> {
                val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = greenColor }
                canvas.drawRect(x1 - 8f, y1 - 8f, x1 + 8f, y1 + 8f, fill)
                drawRtlText(canvas, "علمک ${el.label} ${el.distanceText}".trim(), x1 - 45f, y1 + 10f, 95f, labelPaint, Layout.Alignment.ALIGN_CENTER)
            }
            SketchElementType.TEE_SYMBOL -> {
                canvas.drawLine(x1 - 10f, y1, x1 + 10f, y1, strokePaint)
                canvas.drawLine(x1, y1, x1, y1 + 11f, strokePaint)
                if (el.label.isNotBlank()) drawRtlText(canvas, el.label, x1 - 40f, y1 + 12f, 80f, labelPaint, Layout.Alignment.ALIGN_CENTER)
            }
            SketchElementType.VALVE_SYMBOL -> {
                val vPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = Color.rgb(198, 40, 40); strokeWidth = 2f; style = Paint.Style.STROKE }
                canvas.drawLine(x1 - 8f, y1 - 8f, x1 + 8f, y1 + 8f, vPaint)
                canvas.drawLine(x1 + 8f, y1 - 8f, x1 - 8f, y1 + 8f, vPaint)
                canvas.drawCircle(x1, y1, 10f, vPaint)
                if (el.label.isNotBlank()) drawRtlText(canvas, el.label, x1 - 40f, y1 + 12f, 80f, labelPaint, Layout.Alignment.ALIGN_CENTER)
            }
            SketchElementType.WELD_SYMBOL -> {
                canvas.drawCircle(x1, y1, 6f, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = Color.rgb(217, 119, 6) })
                drawRtlText(canvas, "جوش ${el.label}", x1 - 35f, y1 - 18f, 75f, labelPaint, Layout.Alignment.ALIGN_CENTER)
            }
            SketchElementType.FITTING_SYMBOL -> {
                canvas.drawCircle(x1, y1, 7f, strokePaint)
                if (el.label.isNotBlank()) drawRtlText(canvas, el.label, x1 - 40f, y1 + 10f, 80f, labelPaint, Layout.Alignment.ALIGN_CENTER)
            }
            SketchElementType.LANDMARK_SYMBOL -> {
                val tri = Path().apply {
                    moveTo(x1, y1 - 9f); lineTo(x1 - 8f, y1 + 7f); lineTo(x1 + 8f, y1 + 7f); close()
                }
                canvas.drawPath(tri, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = navyColor; style = Paint.Style.STROKE; strokeWidth = 2f })
                if (el.label.isNotBlank()) drawRtlText(canvas, el.label, x1 - 45f, y1 + 9f, 90f, subPaint, Layout.Alignment.ALIGN_CENTER)
            }
            SketchElementType.DIMENSION_LINE -> {
                val dashPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    this.color = Color.rgb(217, 119, 6)
                    strokeWidth = 1.6f
                    style = Paint.Style.STROKE
                    pathEffect = DashPathEffect(floatArrayOf(6f, 4f), 0f)
                }
                canvas.drawLine(x1, y1, x2, y2, dashPaint)
                val mx = (x1 + x2) / 2f
                val my = (y1 + y2) / 2f
                val dText = el.distanceText.ifBlank { el.label }
                if (dText.isNotBlank()) drawRtlText(canvas, dText, mx - 50f, my - 16f, 100f, subPaint, Layout.Alignment.ALIGN_CENTER)
            }
            SketchElementType.TEXT_LABEL -> {
                drawRtlText(canvas, el.label, x1 - 60f, y1 - 10f, 130f, labelPaint, Layout.Alignment.ALIGN_CENTER)
            }
        }
    }

    // Override drawSectionTable's Y tracking cleanly by fixing drawSignatureAndStampBlock y:
    // Let's make sure tableCursorY is initialized before generateReportPdf draws tables!
    private fun resetCursor(y: Float) {
        tableCursorY = y
    }

    // Wait: let's inspect lines 129-142 in generateReportPdf where cursorY and tableCursorY interact!
    // In generateReportPdf above, cursorY was local while drawSectionTable used tableCursorY! Let's unify them cleanly!
}
