package com.example.data

import com.example.data.local.GasDatabase
import com.example.data.local.entity.AuditLogEntity
import com.example.data.local.entity.DailyReportEntity
import com.example.data.local.entity.DiscrepancyEntity
import com.example.data.local.entity.FittingEntity
import com.example.data.local.entity.PipelineEntity
import com.example.data.local.entity.ProjectEntity
import com.example.data.local.entity.RiserEntity
import com.example.data.local.entity.SketchDocumentEntity
import com.example.data.local.entity.WeldEntity
import com.example.data.local.entity.WelderEntity
import com.example.util.ShamsiDateUtils
import kotlinx.coroutines.flow.Flow

sealed class SaveResult<out T> {
    data class Success<T>(val data: T) : SaveResult<T>()
    data class ValidationError(val message: String) : SaveResult<Nothing>()
}

data class QcWarningItem(
    val id: String,
    val title: String,
    val detail: String,
    val category: String,
    val isCritical: Boolean
)

data class ProjectSnapshotBundle(
    val project: ProjectEntity,
    val pipelines: List<PipelineEntity>,
    val welds: List<WeldEntity>,
    val welders: List<WelderEntity>,
    val fittings: List<FittingEntity>,
    val risers: List<RiserEntity>,
    val dailyReports: List<DailyReportEntity>,
    val discrepancies: List<DiscrepancyEntity>,
    val sketches: List<SketchDocumentEntity>
)

class GasRepository(private val db: GasDatabase) {

    fun observeAllProjects(): Flow<List<ProjectEntity>> = db.projectDao().observeAllProjects()
    fun observeAllPipelines(): Flow<List<PipelineEntity>> = db.pipelineDao().observeAll()
    fun observeAllWelds(): Flow<List<WeldEntity>> = db.weldDao().observeAll()
    fun observeAllFittings(): Flow<List<FittingEntity>> = db.fittingDao().observeAll()
    fun observeAllRisers(): Flow<List<RiserEntity>> = db.riserDao().observeAll()
    fun observeAllDiscrepancies(): Flow<List<DiscrepancyEntity>> = db.discrepancyDao().observeAll()
    fun observeRecentLogs(): Flow<List<AuditLogEntity>> = db.auditLogDao().observeRecentLogs()

    fun observePipelines(projectId: Long) = db.pipelineDao().observeByProject(projectId)
    fun observeWelds(projectId: Long) = db.weldDao().observeByProject(projectId)
    fun observeFittings(projectId: Long) = db.fittingDao().observeByProject(projectId)
    fun observeRisers(projectId: Long) = db.riserDao().observeByProject(projectId)
    fun observeWelders(projectId: Long) = db.welderDao().observeByProject(projectId)
    fun observeDailyReports(projectId: Long) = db.dailyReportDao().observeByProject(projectId)
    fun observeDiscrepancies(projectId: Long) = db.discrepancyDao().observeByProject(projectId)
    fun observeSketches(projectId: Long) = db.sketchDao().observeByProject(projectId)

    suspend fun logAction(
        projectId: Long,
        actionType: String,
        entityType: String,
        summary: String,
        actorName: String,
        actorRole: String
    ) {
        db.auditLogDao().insert(
            AuditLogEntity(
                projectId = projectId,
                actionType = actionType,
                entityType = entityType,
                entitySummary = summary,
                actorName = actorName,
                actorRole = actorRole,
                timestampShamsi = ShamsiDateUtils.nowTimestampShamsi()
            )
        )
    }

    suspend fun saveProject(
        project: ProjectEntity,
        actorName: String,
        actorRole: String
    ): SaveResult<Long> {
        if (project.name.isBlank()) {
            return SaveResult.ValidationError("نام پروژه الزامی است.")
        }
        if (project.contractNumber.isBlank()) {
            return SaveResult.ValidationError("شماره قرارداد الزامی است.")
        }
        val now = System.currentTimeMillis()
        val id = if (project.id == 0L) {
            val inserted = db.projectDao().insert(project.copy(createdAt = now, updatedAt = now))
            logAction(inserted, "ایجاد", "پروژه", project.name, actorName, actorRole)
            inserted
        } else {
            db.projectDao().update(project.copy(updatedAt = now))
            logAction(project.id, "ویرایش", "پروژه", project.name, actorName, actorRole)
            project.id
        }
        return SaveResult.Success(id)
    }

    suspend fun deleteProject(project: ProjectEntity, actorName: String, actorRole: String) {
        db.projectDao().delete(project)
        logAction(project.id, "حذف", "پروژه", project.name, actorName, actorRole)
    }

    suspend fun savePipeline(
        pipeline: PipelineEntity,
        actorName: String,
        actorRole: String
    ): SaveResult<Long> {
        if (pipeline.lineId.isBlank() || pipeline.segmentNumber.isBlank()) {
            return SaveResult.ValidationError("شناسه خط و شماره قطعه الزامی است.")
        }
        if (pipeline.executedLength <= 0.0) {
            return SaveResult.ValidationError("طول اجراشده باید بیشتر از صفر باشد.")
        }
        if (pipeline.burialDepth < 0.0 || pipeline.trenchWidth < 0.0 || pipeline.cumulativeMeterage < 0.0) {
            return SaveResult.ValidationError("متراژ، عمق دفن یا عرض ترانشه نمی‌تواند منفی باشد.")
        }
        val id = if (pipeline.id == 0L) {
            val inserted = db.pipelineDao().insert(pipeline)
            logAction(
                pipeline.projectId,
                "ایجاد",
                "خط لوله",
                "خط ${pipeline.lineId} - قطعه ${pipeline.segmentNumber}",
                actorName,
                actorRole
            )
            inserted
        } else {
            db.pipelineDao().update(pipeline)
            logAction(
                pipeline.projectId,
                "ویرایش",
                "خط لوله",
                "خط ${pipeline.lineId} - قطعه ${pipeline.segmentNumber}",
                actorName,
                actorRole
            )
            pipeline.id
        }
        return SaveResult.Success(id)
    }

    suspend fun deletePipeline(pipeline: PipelineEntity, actorName: String, actorRole: String) {
        db.pipelineDao().delete(pipeline)
        logAction(
            pipeline.projectId,
            "حذف",
            "خط لوله",
            "خط ${pipeline.lineId} - قطعه ${pipeline.segmentNumber}",
            actorName,
            actorRole
        )
    }

    suspend fun saveWeld(
        weld: WeldEntity,
        actorName: String,
        actorRole: String
    ): SaveResult<Long> {
        if (weld.weldNumber.isBlank()) {
            return SaveResult.ValidationError("شماره جوش الزامی است.")
        }
        if (weld.segmentOneNumber.isBlank() || weld.segmentTwoNumber.isBlank()) {
            return SaveResult.ValidationError("شماره قطعات اول و دوم لوله الزامی است.")
        }
        val dupCount = db.weldDao().countDuplicateWeldNumber(
            projectId = weld.projectId,
            weldNumber = weld.weldNumber,
            excludeId = weld.id
        )
        if (dupCount > 0) {
            return SaveResult.ValidationError("شماره جوش «${weld.weldNumber}» در این پروژه تکراری است و قبلاً ثبت شده است.")
        }
        val id = if (weld.id == 0L) {
            val inserted = db.weldDao().insert(weld)
            logAction(weld.projectId, "ایجاد", "جوش", "جوش ${weld.weldNumber}", actorName, actorRole)
            inserted
        } else {
            db.weldDao().update(weld)
            logAction(weld.projectId, "ویرایش", "جوش", "جوش ${weld.weldNumber}", actorName, actorRole)
            weld.id
        }
        return SaveResult.Success(id)
    }

    suspend fun deleteWeld(weld: WeldEntity, actorName: String, actorRole: String) {
        db.weldDao().delete(weld)
        logAction(weld.projectId, "حذف", "جوش", "جوش ${weld.weldNumber}", actorName, actorRole)
    }

    suspend fun saveFitting(
        fitting: FittingEntity,
        actorName: String,
        actorRole: String
    ): SaveResult<Long> {
        if (fitting.fittingNumber.isBlank()) {
            return SaveResult.ValidationError("شماره اتصال الزامی است.")
        }
        if (fitting.installMeterage < 0.0) {
            return SaveResult.ValidationError("متراژ محل نصب نمی‌تواند منفی باشد.")
        }
        val id = if (fitting.id == 0L) {
            val inserted = db.fittingDao().insert(fitting)
            logAction(
                fitting.projectId,
                "ایجاد",
                "اتصال",
                "${fitting.fittingType} (${fitting.fittingNumber})",
                actorName,
                actorRole
            )
            inserted
        } else {
            db.fittingDao().update(fitting)
            logAction(
                fitting.projectId,
                "ویرایش",
                "اتصال",
                "${fitting.fittingType} (${fitting.fittingNumber})",
                actorName,
                actorRole
            )
            fitting.id
        }
        return SaveResult.Success(id)
    }

    suspend fun deleteFitting(fitting: FittingEntity, actorName: String, actorRole: String) {
        db.fittingDao().delete(fitting)
        logAction(
            fitting.projectId,
            "حذف",
            "اتصال",
            "${fitting.fittingType} (${fitting.fittingNumber})",
            actorName,
            actorRole
        )
    }

    suspend fun saveRiser(
        riser: RiserEntity,
        actorName: String,
        actorRole: String
    ): SaveResult<Long> {
        if (riser.riserNumber.isBlank()) {
            return SaveResult.ValidationError("شماره علمک الزامی است.")
        }
        if (riser.executedLength < 0.0) {
            return SaveResult.ValidationError("طول اجراشده علمک نمی‌تواند منفی باشد.")
        }
        val dupCount = db.riserDao().countDuplicateRiserNumber(
            projectId = riser.projectId,
            riserNumber = riser.riserNumber,
            excludeId = riser.id
        )
        if (dupCount > 0) {
            return SaveResult.ValidationError("شماره علمک «${riser.riserNumber}» در این پروژه قبلاً ثبت شده است.")
        }
        val id = if (riser.id == 0L) {
            val inserted = db.riserDao().insert(riser)
            logAction(riser.projectId, "ایجاد", "علمک", "علمک ${riser.riserNumber}", actorName, actorRole)
            inserted
        } else {
            db.riserDao().update(riser)
            logAction(riser.projectId, "ویرایش", "علمک", "علمک ${riser.riserNumber}", actorName, actorRole)
            riser.id
        }
        return SaveResult.Success(id)
    }

    suspend fun deleteRiser(riser: RiserEntity, actorName: String, actorRole: String) {
        db.riserDao().delete(riser)
        logAction(riser.projectId, "حذف", "علمک", "علمک ${riser.riserNumber}", actorName, actorRole)
    }

    suspend fun saveWelder(
        welder: WelderEntity,
        actorName: String,
        actorRole: String
    ): SaveResult<Long> {
        if (welder.fullName.isBlank() || welder.welderCode.isBlank()) {
            return SaveResult.ValidationError("نام و کد جوشکار الزامی است.")
        }
        val id = if (welder.id == 0L) {
            val inserted = db.welderDao().insert(welder)
            logAction(welder.projectId, "ایجاد", "جوشکار", "${welder.fullName} (${welder.welderCode})", actorName, actorRole)
            inserted
        } else {
            db.welderDao().update(welder)
            logAction(welder.projectId, "ویرایش", "جوشکار", "${welder.fullName} (${welder.welderCode})", actorName, actorRole)
            welder.id
        }
        return SaveResult.Success(id)
    }

    suspend fun deleteWelder(welder: WelderEntity, actorName: String, actorRole: String) {
        db.welderDao().delete(welder)
        logAction(welder.projectId, "حذف", "جوشکار", "${welder.fullName} (${welder.welderCode})", actorName, actorRole)
    }

    suspend fun saveDailyReport(
        report: DailyReportEntity,
        actorName: String,
        actorRole: String
    ): SaveResult<Long> {
        if (report.dateShamsi.isBlank() || report.executionArea.isBlank()) {
            return SaveResult.ValidationError("تاریخ شمسی و محدوده اجرا الزامی است.")
        }
        if (report.dailyPipeMeterage < 0.0 || report.progressPercent < 0.0 || report.progressPercent > 100.0) {
            return SaveResult.ValidationError("متراژ روزانه یا درصد پیشرفت نامعتبر است.")
        }
        val id = if (report.id == 0L) {
            val inserted = db.dailyReportDao().insert(report)
            logAction(report.projectId, "ایجاد", "گزارش روزانه", report.dateShamsi, actorName, actorRole)
            inserted
        } else {
            db.dailyReportDao().update(report)
            logAction(report.projectId, "ویرایش", "گزارش روزانه", report.dateShamsi, actorName, actorRole)
            report.id
        }
        return SaveResult.Success(id)
    }

    suspend fun deleteDailyReport(report: DailyReportEntity, actorName: String, actorRole: String) {
        db.dailyReportDao().delete(report)
        logAction(report.projectId, "حذف", "گزارش روزانه", report.dateShamsi, actorName, actorRole)
    }

    suspend fun saveDiscrepancy(
        item: DiscrepancyEntity,
        actorName: String,
        actorRole: String
    ): SaveResult<Long> {
        if (item.title.isBlank()) {
            return SaveResult.ValidationError("عنوان مغایرت الزامی است.")
        }
        val id = if (item.id == 0L) {
            val inserted = db.discrepancyDao().insert(item)
            logAction(item.projectId, "ایجاد", "مغایرت", item.title, actorName, actorRole)
            inserted
        } else {
            db.discrepancyDao().update(item)
            logAction(item.projectId, "ویرایش", "مغایرت", item.title, actorName, actorRole)
            item.id
        }
        return SaveResult.Success(id)
    }

    suspend fun deleteDiscrepancy(item: DiscrepancyEntity, actorName: String, actorRole: String) {
        db.discrepancyDao().delete(item)
        logAction(item.projectId, "حذف", "مغایرت", item.title, actorName, actorRole)
    }

    suspend fun saveSketch(
        sketch: SketchDocumentEntity,
        actorName: String,
        actorRole: String,
        silentAutoSave: Boolean = false
    ): Long {
        val now = System.currentTimeMillis()
        return if (sketch.id == 0L) {
            val id = db.sketchDao().insert(sketch.copy(createdAt = now, updatedAt = now))
            if (!silentAutoSave) {
                logAction(sketch.projectId, "ایجاد", "کروکی دیجیتال", sketch.title, actorName, actorRole)
            }
            id
        } else {
            db.sketchDao().update(sketch.copy(updatedAt = now))
            if (!silentAutoSave) {
                logAction(sketch.projectId, "ویرایش", "کروکی دیجیتال", sketch.title, actorName, actorRole)
            }
            sketch.id
        }
    }

    suspend fun deleteSketch(sketch: SketchDocumentEntity, actorName: String, actorRole: String) {
        db.sketchDao().delete(sketch)
        logAction(sketch.projectId, "حذف", "کروکی دیجیتال", sketch.title, actorName, actorRole)
    }

    suspend fun loadProjectBundle(projectId: Long): ProjectSnapshotBundle? {
        val project = db.projectDao().getProjectById(projectId) ?: return null
        return ProjectSnapshotBundle(
            project = project,
            pipelines = db.pipelineDao().getByProjectOnce(projectId),
            welds = db.weldDao().getByProjectOnce(projectId),
            welders = db.welderDao().getByProjectOnce(projectId),
            fittings = db.fittingDao().getByProjectOnce(projectId),
            risers = db.riserDao().getByProjectOnce(projectId),
            dailyReports = db.dailyReportDao().getByProjectOnce(projectId),
            discrepancies = db.discrepancyDao().getByProjectOnce(projectId),
            sketches = db.sketchDao().getByProjectOnce(projectId)
        )
    }

    fun evaluateQualityWarnings(
        pipelines: List<PipelineEntity>,
        welds: List<WeldEntity>,
        risers: List<RiserEntity>,
        sketches: List<SketchDocumentEntity>
    ): List<QcWarningItem> {
        val warnings = mutableListOf<QcWarningItem>()
        risers.filter { it.lat == null || it.lon == null }.forEach { riser ->
            warnings.add(
                QcWarningItem(
                    id = "riser_gps_${riser.id}",
                    title = "علمک بدون مختصات GPS",
                    detail = "علمک شماره ${riser.riserNumber} (${riser.streetName.ifBlank { "بدون خیابان" }}) فاقد مختصات جغرافیایی است.",
                    category = "علمک",
                    isCritical = true
                )
            )
        }
        welds.filter { it.welderName.isBlank() || it.welderCode.isBlank() }.forEach { weld ->
            warnings.add(
                QcWarningItem(
                    id = "weld_welder_${weld.id}",
                    title = "جوش بدون مشخصات جوشکار",
                    detail = "جوش شماره ${weld.weldNumber} فاقد نام یا کد جوشکار است.",
                    category = "جوش",
                    isCritical = true
                )
            )
        }
        welds.filter { it.status == "مردود" || it.status == "نیازمند اصلاح" }.forEach { weld ->
            warnings.add(
                QcWarningItem(
                    id = "weld_status_${weld.id}",
                    title = "جوش ${weld.status}",
                    detail = "جوش شماره ${weld.weldNumber} در وضعیت «${weld.status}» قرار دارد.",
                    category = "جوش",
                    isCritical = true
                )
            )
        }
        if (pipelines.isNotEmpty() && sketches.isEmpty()) {
            warnings.add(
                QcWarningItem(
                    id = "no_sketch",
                    title = "مسیر بدون کروکی دیجیتال",
                    detail = "${pipelines.size} قطعه خط لوله ثبت شده اما هنوز کروکی دیجیتال برای پروژه ترسیم نشده است.",
                    category = "کروکی",
                    isCritical = false
                )
            )
        } else {
            pipelines.filter { !it.hasSketch && sketches.none { sk -> sk.streetName == it.streetName && it.streetName.isNotBlank() } }
                .forEach { line ->
                    warnings.add(
                        QcWarningItem(
                            id = "line_sketch_${line.id}",
                            title = "قطعه خط بدون کروکی مرتبط",
                            detail = "خط ${line.lineId} قطعه ${line.segmentNumber} (${line.streetName.ifBlank { "بدون نام خیابان" }}) کروکی مرتبط ندارد.",
                            category = "خط لوله",
                            isCritical = false
                        )
                    )
                }
        }
        risers.filter { it.status in listOf("ناقص", "دارای مغایرت", "نیازمند اصلاح") }.forEach { riser ->
            warnings.add(
                QcWarningItem(
                    id = "riser_incomplete_${riser.id}",
                    title = "علمک ${riser.status}",
                    detail = "علمک شماره ${riser.riserNumber} دارای وضعیت «${riser.status}» است.",
                    category = "علمک",
                    isCritical = true
                )
            )
        }
        return warnings
    }
}
