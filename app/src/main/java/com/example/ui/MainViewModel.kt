package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.GasBardashtYarApp
import com.example.data.BackupRestoreSummary
import com.example.data.FieldConstants
import com.example.data.QcWarningItem
import com.example.data.SaveResult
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
import com.example.data.prefs.UserRole
import com.example.data.prefs.UserSettingsState
import com.example.reports.CsvReportGenerator
import com.example.reports.ExcelXlsxGenerator
import com.example.reports.PdfPageSize
import com.example.reports.PdfReportGenerator
import com.example.reports.ReportDataFilter
import com.example.reports.ReportFilter
import com.example.util.SecurityCryptoUtils
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

data class DashboardMetrics(
    val activeProjectsCount: Int = 0,
    val totalPipelineMeters: Double = 0.0,
    val totalWeldsCount: Int = 0,
    val totalRisersCount: Int = 0,
    val liveGasRisersCount: Int = 0,
    val incompleteCount: Int = 0
)

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as GasBardashtYarApp
    private val repo = app.repository
    private val prefs = app.preferencesManager
    private val backupManager = app.backupRestoreManager
    private val pdfGenerator = PdfReportGenerator(application)
    private val excelGenerator = ExcelXlsxGenerator()
    private val csvGenerator = CsvReportGenerator()

    private val _toastMessage = MutableSharedFlow<String>()
    val toastMessage: SharedFlow<String> = _toastMessage

    private val _isUnlocked = MutableStateFlow(true)
    val isUnlocked: StateFlow<Boolean> = _isUnlocked

    private val _ownerPrivacyUnlocked = MutableStateFlow(false)
    val ownerPrivacyUnlocked: StateFlow<Boolean> = _ownerPrivacyUnlocked

    private var lockInitialized = false

    val settings: StateFlow<UserSettingsState> = prefs.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, UserSettingsState())

    val allProjects: StateFlow<List<ProjectEntity>> = repo.observeAllProjects()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeProject: StateFlow<ProjectEntity?> = combine(allProjects, settings) { list, st ->
        list.firstOrNull { it.id == st.activeProjectId } ?: list.firstOrNull()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val dashboardMetrics: StateFlow<DashboardMetrics> = combine(
        allProjects,
        repo.observeAllPipelines(),
        repo.observeAllWelds(),
        repo.observeAllRisers(),
        repo.observeAllDiscrepancies()
    ) { projects, pipelines, welds, risers, discrepancies ->
        val incompleteRisers = risers.count { it.status in FieldConstants.incompleteRiserStatuses }
        val rejectedWelds = welds.count { it.status == "مردود" || it.status == "نیازمند اصلاح" }
        val openDisc = discrepancies.count { it.status != "برطرف شده" }
        DashboardMetrics(
            activeProjectsCount = projects.count { it.isActive },
            totalPipelineMeters = pipelines.sumOf { it.executedLength },
            totalWeldsCount = welds.size,
            totalRisersCount = risers.size,
            liveGasRisersCount = risers.count { it.status == "گازدار" },
            incompleteCount = incompleteRisers + rejectedWelds + openDisc
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardMetrics())

    private val activeProjectIdFlow = activeProject.flatMapLatest { proj ->
        flowOf(proj?.id ?: 0L)
    }

    val projectPipelines: StateFlow<List<PipelineEntity>> = activeProjectIdFlow.flatMapLatest { pid ->
        if (pid == 0L) flowOf(emptyList()) else repo.observePipelines(pid)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val projectWelds: StateFlow<List<WeldEntity>> = activeProjectIdFlow.flatMapLatest { pid ->
        if (pid == 0L) flowOf(emptyList()) else repo.observeWelds(pid)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val projectFittings: StateFlow<List<FittingEntity>> = activeProjectIdFlow.flatMapLatest { pid ->
        if (pid == 0L) flowOf(emptyList()) else repo.observeFittings(pid)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val projectRisers: StateFlow<List<RiserEntity>> = activeProjectIdFlow.flatMapLatest { pid ->
        if (pid == 0L) flowOf(emptyList()) else repo.observeRisers(pid)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val projectWelders: StateFlow<List<WelderEntity>> = activeProjectIdFlow.flatMapLatest { pid ->
        if (pid == 0L) flowOf(emptyList()) else repo.observeWelders(pid)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val projectDailyReports: StateFlow<List<DailyReportEntity>> = activeProjectIdFlow.flatMapLatest { pid ->
        if (pid == 0L) flowOf(emptyList()) else repo.observeDailyReports(pid)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val projectDiscrepancies: StateFlow<List<DiscrepancyEntity>> = activeProjectIdFlow.flatMapLatest { pid ->
        if (pid == 0L) flowOf(emptyList()) else repo.observeDiscrepancies(pid)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val projectSketches: StateFlow<List<SketchDocumentEntity>> = activeProjectIdFlow.flatMapLatest { pid ->
        if (pid == 0L) flowOf(emptyList()) else repo.observeSketches(pid)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val qcWarnings: StateFlow<List<QcWarningItem>> = combine(
        projectPipelines,
        projectWelds,
        projectRisers,
        projectSketches
    ) { pipes, welds, risers, sketches ->
        repo.evaluateQualityWarnings(pipes, welds, risers, sketches)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentAuditLogs: StateFlow<List<AuditLogEntity>> = repo.observeRecentLogs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            prefs.settingsFlow.collect { st ->
                if (!lockInitialized) {
                    lockInitialized = true
                    _isUnlocked.value = !st.appLockEnabled
                }
            }
        }
    }

    fun emitMessage(msg: String) {
        viewModelScope.launch { _toastMessage.emit(msg) }
    }

    fun verifyPinAndUnlock(pin: String): Boolean {
        val st = settings.value
        if (!st.appLockEnabled || st.pinHash.isBlank()) {
            _isUnlocked.value = true
            return true
        }
        val match = SecurityCryptoUtils.hashPin(pin, st.pinSalt) == st.pinHash
        if (match) _isUnlocked.value = true
        return match
    }

    fun unlockWithBiometric() {
        _isUnlocked.value = true
    }

    fun canViewOwnerPrivateData(): Boolean {
        val st = settings.value
        return !st.ownerPrivacyMode || st.userRole.canViewPrivateOwners || _ownerPrivacyUnlocked.value
    }

    fun setOwnerPrivacyTempUnlocked(unlocked: Boolean) {
        _ownerPrivacyUnlocked.value = unlocked
    }

    fun selectActiveProject(projectId: Long) {
        viewModelScope.launch {
            prefs.setActiveProjectId(projectId)
        }
    }

    fun saveProject(project: ProjectEntity, onSuccess: (Long) -> Unit = {}) {
        val st = settings.value
        viewModelScope.launch {
            when (val res = repo.saveProject(project, st.surveyorName, st.userRole.persianTitle)) {
                is SaveResult.Success -> {
                    prefs.setActiveProjectId(res.data)
                    _toastMessage.emit("پروژه با موفقیت ذخیره شد.")
                    onSuccess(res.data)
                }
                is SaveResult.ValidationError -> _toastMessage.emit(res.message)
            }
        }
    }

    fun deleteProject(project: ProjectEntity) {
        val st = settings.value
        if (!st.userRole.canDeleteRecords) {
            emitMessage("نقش کاربری شما مجوز حذف پروژه را ندارد.")
            return
        }
        viewModelScope.launch {
            repo.deleteProject(project, st.surveyorName, st.userRole.persianTitle)
            _toastMessage.emit("پروژه حذف شد.")
        }
    }

    fun savePipeline(pipeline: PipelineEntity, onSuccess: () -> Unit = {}) {
        val st = settings.value
        viewModelScope.launch {
            when (val res = repo.savePipeline(pipeline, st.surveyorName, st.userRole.persianTitle)) {
                is SaveResult.Success -> {
                    _toastMessage.emit("اطلاعات خط لوله ذخیره شد.")
                    onSuccess()
                }
                is SaveResult.ValidationError -> _toastMessage.emit(res.message)
            }
        }
    }

    fun deletePipeline(item: PipelineEntity) {
        val st = settings.value
        viewModelScope.launch {
            repo.deletePipeline(item, st.surveyorName, st.userRole.persianTitle)
            _toastMessage.emit("قطعه خط لوله حذف شد.")
        }
    }

    fun saveWeld(weld: WeldEntity, onSuccess: () -> Unit = {}) {
        val st = settings.value
        viewModelScope.launch {
            when (val res = repo.saveWeld(weld, st.surveyorName, st.userRole.persianTitle)) {
                is SaveResult.Success -> {
                    _toastMessage.emit("اطلاعات جوش ثبت شد.")
                    onSuccess()
                }
                is SaveResult.ValidationError -> _toastMessage.emit(res.message)
            }
        }
    }

    fun deleteWeld(item: WeldEntity) {
        val st = settings.value
        viewModelScope.launch {
            repo.deleteWeld(item, st.surveyorName, st.userRole.persianTitle)
            _toastMessage.emit("جوش حذف شد.")
        }
    }

    fun saveFitting(fitting: FittingEntity, onSuccess: () -> Unit = {}) {
        val st = settings.value
        viewModelScope.launch {
            when (val res = repo.saveFitting(fitting, st.surveyorName, st.userRole.persianTitle)) {
                is SaveResult.Success -> {
                    _toastMessage.emit("اطلاعات اتصال ثبت شد.")
                    onSuccess()
                }
                is SaveResult.ValidationError -> _toastMessage.emit(res.message)
            }
        }
    }

    fun deleteFitting(item: FittingEntity) {
        val st = settings.value
        viewModelScope.launch {
            repo.deleteFitting(item, st.surveyorName, st.userRole.persianTitle)
            _toastMessage.emit("اتصال حذف شد.")
        }
    }

    fun saveRiser(riser: RiserEntity, onSuccess: () -> Unit = {}) {
        val st = settings.value
        viewModelScope.launch {
            when (val res = repo.saveRiser(riser, st.surveyorName, st.userRole.persianTitle)) {
                is SaveResult.Success -> {
                    _toastMessage.emit("اطلاعات علمک ثبت شد.")
                    onSuccess()
                }
                is SaveResult.ValidationError -> _toastMessage.emit(res.message)
            }
        }
    }

    fun deleteRiser(item: RiserEntity) {
        val st = settings.value
        viewModelScope.launch {
            repo.deleteRiser(item, st.surveyorName, st.userRole.persianTitle)
            _toastMessage.emit("علمک حذف شد.")
        }
    }

    fun saveWelder(welder: WelderEntity, onSuccess: () -> Unit = {}) {
        val st = settings.value
        viewModelScope.launch {
            when (val res = repo.saveWelder(welder, st.surveyorName, st.userRole.persianTitle)) {
                is SaveResult.Success -> {
                    _toastMessage.emit("مشخصات جوشکار ثبت شد.")
                    onSuccess()
                }
                is SaveResult.ValidationError -> _toastMessage.emit(res.message)
            }
        }
    }

    fun deleteWelder(item: WelderEntity) {
        val st = settings.value
        viewModelScope.launch {
            repo.deleteWelder(item, st.surveyorName, st.userRole.persianTitle)
            _toastMessage.emit("جوشکار حذف شد.")
        }
    }

    fun saveDailyReport(report: DailyReportEntity, onSuccess: () -> Unit = {}) {
        val st = settings.value
        viewModelScope.launch {
            when (val res = repo.saveDailyReport(report, st.surveyorName, st.userRole.persianTitle)) {
                is SaveResult.Success -> {
                    _toastMessage.emit("گزارش روزانه ذخیره شد.")
                    onSuccess()
                }
                is SaveResult.ValidationError -> _toastMessage.emit(res.message)
            }
        }
    }

    fun deleteDailyReport(item: DailyReportEntity) {
        val st = settings.value
        viewModelScope.launch {
            repo.deleteDailyReport(item, st.surveyorName, st.userRole.persianTitle)
            _toastMessage.emit("گزارش روزانه حذف شد.")
        }
    }

    fun saveDiscrepancy(item: DiscrepancyEntity, onSuccess: () -> Unit = {}) {
        val st = settings.value
        viewModelScope.launch {
            when (val res = repo.saveDiscrepancy(item, st.surveyorName, st.userRole.persianTitle)) {
                is SaveResult.Success -> {
                    _toastMessage.emit("مغایرت اجرایی ثبت شد.")
                    onSuccess()
                }
                is SaveResult.ValidationError -> _toastMessage.emit(res.message)
            }
        }
    }

    fun deleteDiscrepancy(item: DiscrepancyEntity) {
        val st = settings.value
        viewModelScope.launch {
            repo.deleteDiscrepancy(item, st.surveyorName, st.userRole.persianTitle)
            _toastMessage.emit("مغایرت حذف شد.")
        }
    }

    suspend fun saveSketchDocument(sketch: SketchDocumentEntity, silentAutoSave: Boolean = false): Long {
        val st = settings.value
        return repo.saveSketch(sketch, st.surveyorName, st.userRole.persianTitle, silentAutoSave)
    }

    fun deleteSketch(sketch: SketchDocumentEntity) {
        val st = settings.value
        viewModelScope.launch {
            repo.deleteSketch(sketch, st.surveyorName, st.userRole.persianTitle)
            _toastMessage.emit("کروکی حذف شد.")
        }
    }

    suspend fun loadSketchById(id: Long): SketchDocumentEntity? =
        app.database.sketchDao().getById(id)

    // Reports
    suspend fun generatePdf(filter: ReportFilter): Result<File> = runCatching {
        val pid = if (filter.projectId != 0L) filter.projectId else (activeProject.value?.id ?: 0L)
        val bundle = repo.loadProjectBundle(pid)
            ?: throw IllegalStateException("ابتدا یک پروژه فعال ایجاد یا انتخاب کنید.")
        val fileName = ReportDataFilter.buildSafeFileName(bundle.project.name, filter.reportType.fileTag, "pdf")
        val outFile = File(File(app.filesDir, "reports"), fileName)
        pdfGenerator.generateReportPdf(bundle, filter.copy(includePrivateOwners = canViewOwnerPrivateData()), outFile)
    }

    suspend fun generateSingleSketchPdf(sketch: SketchDocumentEntity, pageSize: PdfPageSize): Result<File> = runCatching {
        val bundle = repo.loadProjectBundle(sketch.projectId)
            ?: throw IllegalStateException("پروژه مرتبط یافت نشد.")
        val fileName = ReportDataFilter.buildSafeFileName(bundle.project.name, "Sketch_${sketch.id}", "pdf")
        val outFile = File(File(app.filesDir, "reports"), fileName)
        pdfGenerator.generateSingleSketchPdf(bundle, sketch, pageSize, outFile)
    }

    suspend fun generateExcel(filter: ReportFilter): Result<File> = runCatching {
        val pid = if (filter.projectId != 0L) filter.projectId else (activeProject.value?.id ?: 0L)
        val bundle = repo.loadProjectBundle(pid)
            ?: throw IllegalStateException("ابتدا یک پروژه فعال ایجاد یا انتخاب کنید.")
        val fileName = ReportDataFilter.buildSafeFileName(bundle.project.name, "Workbook", "xlsx")
        val outFile = File(File(app.filesDir, "reports"), fileName)
        excelGenerator.generateProjectWorkbook(
            bundle,
            filter.copy(
                includePrivateOwners = canViewOwnerPrivateData(),
                usePersianDigits = settings.value.persianDigitsInExcel
            ),
            outFile
        )
    }

    suspend fun generateCsv(filter: ReportFilter): Result<File> = runCatching {
        val pid = if (filter.projectId != 0L) filter.projectId else (activeProject.value?.id ?: 0L)
        val bundle = repo.loadProjectBundle(pid)
            ?: throw IllegalStateException("ابتدا یک پروژه فعال ایجاد یا انتخاب کنید.")
        val fileName = ReportDataFilter.buildSafeFileName(bundle.project.name, filter.reportType.fileTag, "csv")
        val outFile = File(File(app.filesDir, "reports"), fileName)
        csvGenerator.generateCsv(bundle, filter.copy(includePrivateOwners = canViewOwnerPrivateData()), outFile)
    }

    // Settings & Backup
    fun updateProfile(name: String, company: String, role: UserRole) {
        viewModelScope.launch {
            prefs.updateSurveyorProfile(name, company, role)
            emitMessage("پروفایل و نقش کاربری ذخیره شد.")
        }
    }

    fun setPinLock(enabled: Boolean, pin: String?) {
        viewModelScope.launch {
            prefs.setPinLock(enabled, pin)
            emitMessage(if (enabled) "قفل امنیتی برنامه فعال شد." else "قفل برنامه غیرفعال شد.")
        }
    }

    fun setBiometricEnabled(enabled: Boolean) {
        viewModelScope.launch { prefs.setBiometricEnabled(enabled) }
    }

    fun setOwnerPrivacyMode(enabled: Boolean) {
        viewModelScope.launch { prefs.setOwnerPrivacyMode(enabled) }
    }

    fun setPersianDigitsInExcel(enabled: Boolean) {
        viewModelScope.launch { prefs.setPersianDigitsInExcel(enabled) }
    }

    fun setAutoSaveSketch(enabled: Boolean) {
        viewModelScope.launch { prefs.setAutoSaveSketch(enabled) }
    }

    fun exportBackupToUri(uri: Uri, password: String?) {
        viewModelScope.launch {
            runCatching {
                val payload = backupManager.exportFullBackup(password)
                app.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(payload.toByteArray(Charsets.UTF_8))
                } ?: error("خطا در باز کردن مسیر ذخیره‌سازی")
                val st = settings.value
                repo.logAction(0L, "پشتیبان‌گیری", "کل سامانه", if (password.isNullOrBlank()) "پشتیبان JSON" else "پشتیبان رمزگذاری‌شده", st.surveyorName, st.userRole.persianTitle)
            }.onSuccess {
                emitMessage("نسخه پشتیبان با موفقیت ذخیره شد.")
            }.onFailure { err ->
                emitMessage("خطا در تهیه نسخه پشتیبان: ${err.localizedMessage}")
            }
        }
    }

    fun restoreBackupFromUri(uri: Uri, password: String?, onDone: (BackupRestoreSummary) -> Unit = {}) {
        viewModelScope.launch {
            runCatching {
                val content = app.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                    it.readText()
                } ?: error("خطا در خواندن فایل پشتیبان")
                val st = settings.value
                backupManager.restoreFullBackup(content, password, st.surveyorName, st.userRole.persianTitle)
            }.onSuccess { summary ->
                emitMessage("بازیابی کامل شد: ${summary.projectsCount} پروژه، ${summary.pipelinesCount} قطعه لوله، ${summary.risersCount} علمک.")
                onDone(summary)
            }.onFailure { err ->
                emitMessage("خطا در بازیابی: ${err.localizedMessage}")
            }
        }
    }
}
