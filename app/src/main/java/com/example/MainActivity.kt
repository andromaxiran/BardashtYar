package com.example

import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.MainViewModel
import com.example.ui.navigation.AppRoutes
import com.example.ui.screens.BardashtYarLogoMark
import com.example.ui.screens.DailyReportsScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DiscrepanciesScreen
import com.example.ui.screens.FittingsScreen
import com.example.ui.screens.MapGpsScreen
import com.example.ui.screens.PipelinesScreen
import com.example.ui.screens.ProjectsScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.RisersScreen
import com.example.ui.screens.SearchFilterScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SketchListScreen
import com.example.ui.screens.SketchStudioScreen
import com.example.ui.screens.WeldersScreen
import com.example.ui.screens.WeldsScreen
import com.example.ui.theme.GasBardashtYarTheme
import com.example.ui.theme.GasGreenPrimary
import com.example.ui.theme.GasNavySecondary

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            GasBardashtYarTheme {
                GasBardashtYarRoot()
            }
        }
    }
}

@Composable
private fun GasBardashtYarRoot(vm: MainViewModel = viewModel()) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val settings by vm.settings.collectAsStateWithLifecycle()
    val isUnlocked by vm.isUnlocked.collectAsStateWithLifecycle()
    val ownerPrivacyUnlocked by vm.ownerPrivacyUnlocked.collectAsStateWithLifecycle()
    val metrics by vm.dashboardMetrics.collectAsStateWithLifecycle()
    val projects by vm.allProjects.collectAsStateWithLifecycle()
    val activeProject by vm.activeProject.collectAsStateWithLifecycle()

    val pipelines by vm.projectPipelines.collectAsStateWithLifecycle()
    val welds by vm.projectWelds.collectAsStateWithLifecycle()
    val fittings by vm.projectFittings.collectAsStateWithLifecycle()
    val risers by vm.projectRisers.collectAsStateWithLifecycle()
    val welders by vm.projectWelders.collectAsStateWithLifecycle()
    val dailyReports by vm.projectDailyReports.collectAsStateWithLifecycle()
    val discrepancies by vm.projectDiscrepancies.collectAsStateWithLifecycle()
    val sketches by vm.projectSketches.collectAsStateWithLifecycle()
    val qcWarnings by vm.qcWarnings.collectAsStateWithLifecycle()
    val auditLogs by vm.recentAuditLogs.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        vm.toastMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    if (!isUnlocked && settings.appLockEnabled) {
        AppLockGateScreen(
            biometricEnabled = settings.biometricEnabled,
            onVerifyPin = { pin -> vm.verifyPinAndUnlock(pin) },
            onBiometricSuccess = { vm.unlockWithBiometric() }
        )
        return
    }

    val canViewPrivateOwners = !settings.ownerPrivacyMode || settings.userRole.canViewPrivateOwners || ownerPrivacyUnlocked
    val hasAnyProjectData = pipelines.isNotEmpty() || welds.isNotEmpty() || fittings.isNotEmpty() ||
        risers.isNotEmpty() || welders.isNotEmpty() || dailyReports.isNotEmpty() ||
        discrepancies.isNotEmpty() || sketches.isNotEmpty()

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { _ ->
        NavHost(
            navController = navController,
            startDestination = AppRoutes.DASHBOARD,
            modifier = Modifier.fillMaxSize()
        ) {
            composable(AppRoutes.DASHBOARD) {
                DashboardScreen(
                    settings = settings,
                    metrics = metrics,
                    activeProject = activeProject,
                    recentProjects = projects,
                    qcWarnings = qcWarnings,
                    onSelectProject = { vm.selectActiveProject(it) },
                    onNavigate = { route -> navController.navigate(route) }
                )
            }

            composable(AppRoutes.PROJECTS) {
                ProjectsScreen(
                    projects = projects,
                    activeProject = activeProject,
                    defaultSurveyorName = settings.surveyorName,
                    defaultCompany = settings.companyName,
                    onSelectProject = { vm.selectActiveProject(it) },
                    onSaveProject = { vm.saveProject(it) },
                    onDeleteProject = { vm.deleteProject(it) },
                    onBack = { navController.popBackStack() }
                )
            }

            composable(AppRoutes.PIPELINES) {
                PipelinesScreen(
                    activeProject = activeProject,
                    pipelines = pipelines,
                    onSavePipeline = { item, onDone -> vm.savePipeline(item, onDone) },
                    onDeletePipeline = { vm.deletePipeline(it) },
                    onGoToProjects = { navController.navigate(AppRoutes.PROJECTS) },
                    onBack = { navController.popBackStack() }
                )
            }

            composable(AppRoutes.WELDS) {
                WeldsScreen(
                    activeProject = activeProject,
                    welds = welds,
                    welders = welders,
                    onSaveWeld = { item, onDone -> vm.saveWeld(item, onDone) },
                    onDeleteWeld = { vm.deleteWeld(it) },
                    onGoToProjects = { navController.navigate(AppRoutes.PROJECTS) },
                    onBack = { navController.popBackStack() }
                )
            }

            composable(AppRoutes.FITTINGS) {
                FittingsScreen(
                    activeProject = activeProject,
                    fittings = fittings,
                    onSaveFitting = { item, onDone -> vm.saveFitting(item, onDone) },
                    onDeleteFitting = { vm.deleteFitting(it) },
                    onGoToProjects = { navController.navigate(AppRoutes.PROJECTS) },
                    onBack = { navController.popBackStack() }
                )
            }

            composable(AppRoutes.RISERS) {
                RisersScreen(
                    activeProject = activeProject,
                    risers = risers,
                    canViewPrivateOwners = canViewPrivateOwners,
                    appLockEnabled = settings.appLockEnabled,
                    onVerifyPin = { vm.verifyPinAndUnlock(it) },
                    onSetOwnerUnlocked = { vm.setOwnerPrivacyTempUnlocked(it) },
                    onSaveRiser = { item, onDone -> vm.saveRiser(item, onDone) },
                    onDeleteRiser = { vm.deleteRiser(it) },
                    onGoToProjects = { navController.navigate(AppRoutes.PROJECTS) },
                    onBack = { navController.popBackStack() }
                )
            }

            composable(AppRoutes.WELDERS) {
                WeldersScreen(
                    activeProject = activeProject,
                    welders = welders,
                    welds = welds,
                    onSaveWelder = { item, onDone -> vm.saveWelder(item, onDone) },
                    onDeleteWelder = { vm.deleteWelder(it) },
                    onGoToProjects = { navController.navigate(AppRoutes.PROJECTS) },
                    onBack = { navController.popBackStack() }
                )
            }

            composable(AppRoutes.SKETCH_LIST) {
                SketchListScreen(
                    activeProject = activeProject,
                    sketches = sketches,
                    onCreateSketch = { vm.saveSketchDocument(it, false) },
                    onOpenSketch = { id -> navController.navigate("${AppRoutes.SKETCH_STUDIO}/$id") },
                    onDeleteSketch = { vm.deleteSketch(it) },
                    onExportSketchPdf = { sk, size -> vm.generateSingleSketchPdf(sk, size) },
                    onEmitMessage = { vm.emitMessage(it) },
                    onGoToProjects = { navController.navigate(AppRoutes.PROJECTS) },
                    onBack = { navController.popBackStack() }
                )
            }

            composable(
                route = "${AppRoutes.SKETCH_STUDIO}/{sketchId}",
                arguments = listOf(navArgument("sketchId") { type = NavType.LongType })
            ) { entry ->
                val sketchId = entry.arguments?.getLong("sketchId") ?: 0L
                SketchStudioScreen(
                    sketchId = sketchId,
                    activeProject = activeProject,
                    pipelines = pipelines,
                    welds = welds,
                    fittings = fittings,
                    risers = risers,
                    autoSaveEnabled = settings.autoSaveSketch,
                    loadSketch = { vm.loadSketchById(it) },
                    onSaveSketch = { doc, silent -> vm.saveSketchDocument(doc, silent) },
                    onExportPdf = { doc, size -> vm.generateSingleSketchPdf(doc, size) },
                    onEmitMessage = { vm.emitMessage(it) },
                    onBack = { navController.popBackStack() }
                )
            }

            composable(AppRoutes.DAILY_REPORTS) {
                DailyReportsScreen(
                    activeProject = activeProject,
                    reports = dailyReports,
                    onSaveReport = { item, onDone -> vm.saveDailyReport(item, onDone) },
                    onDeleteReport = { vm.deleteDailyReport(it) },
                    onGoToProjects = { navController.navigate(AppRoutes.PROJECTS) },
                    onBack = { navController.popBackStack() }
                )
            }

            composable(AppRoutes.DISCREPANCIES) {
                DiscrepanciesScreen(
                    activeProject = activeProject,
                    discrepancies = discrepancies,
                    qcWarnings = qcWarnings,
                    onSaveDiscrepancy = { item, onDone -> vm.saveDiscrepancy(item, onDone) },
                    onDeleteDiscrepancy = { vm.deleteDiscrepancy(it) },
                    onGoToProjects = { navController.navigate(AppRoutes.PROJECTS) },
                    onBack = { navController.popBackStack() }
                )
            }

            composable(AppRoutes.REPORTS) {
                ReportsScreen(
                    projects = projects,
                    activeProject = activeProject,
                    hasAnyProjectData = hasAnyProjectData,
                    onSelectProject = { vm.selectActiveProject(it) },
                    onGeneratePdf = { vm.generatePdf(it) },
                    onGenerateExcel = { vm.generateExcel(it) },
                    onGenerateCsv = { vm.generateCsv(it) },
                    onEmitMessage = { vm.emitMessage(it) },
                    onGoToProjects = { navController.navigate(AppRoutes.PROJECTS) },
                    onBack = { navController.popBackStack() }
                )
            }

            composable(AppRoutes.MAP_GPS) {
                MapGpsScreen(
                    activeProject = activeProject,
                    pipelines = pipelines,
                    welds = welds,
                    fittings = fittings,
                    risers = risers,
                    onGoToProjects = { navController.navigate(AppRoutes.PROJECTS) },
                    onBack = { navController.popBackStack() }
                )
            }

            composable(AppRoutes.SEARCH_FILTER) {
                SearchFilterScreen(
                    activeProject = activeProject,
                    pipelines = pipelines,
                    welds = welds,
                    fittings = fittings,
                    risers = risers,
                    canViewPrivateOwners = canViewPrivateOwners,
                    onGoToProjects = { navController.navigate(AppRoutes.PROJECTS) },
                    onBack = { navController.popBackStack() }
                )
            }

            composable(AppRoutes.SETTINGS) {
                SettingsScreen(
                    settings = settings,
                    activeProject = activeProject,
                    auditLogs = auditLogs,
                    onUpdateProfile = { name, comp, role -> vm.updateProfile(name, comp, role) },
                    onSetPinLock = { enabled, pin -> vm.setPinLock(enabled, pin) },
                    onSetBiometric = { vm.setBiometricEnabled(it) },
                    onSetOwnerPrivacy = { vm.setOwnerPrivacyMode(it) },
                    onSetPersianDigitsExcel = { vm.setPersianDigitsInExcel(it) },
                    onSetAutoSaveSketch = { vm.setAutoSaveSketch(it) },
                    onExportBackup = { uri, pwd -> vm.exportBackupToUri(uri, pwd) },
                    onRestoreBackup = { uri, pwd -> vm.restoreBackupFromUri(uri, pwd) },
                    onBack = { navController.popBackStack() }
                )
            }
        }
    }
}

@Composable
private fun AppLockGateScreen(
    biometricEnabled: Boolean,
    onVerifyPin: (String) -> Boolean,
    onBiometricSuccess: () -> Unit
) {
    val context = LocalContext.current
    var pin by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val deviceCredLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            onBiometricSuccess()
        } else {
            errorMsg = "احراز هویت دستگاه انجام نشد."
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(GasNavySecondary)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            BardashtYarLogoMark(modifier = Modifier.size(72.dp))
            Icon(Icons.Default.Lock, contentDescription = null, tint = Color(0xFF34D399), modifier = Modifier.size(32.dp))
            Text("برداشت‌یار قفل است", style = MaterialTheme.typography.headlineSmall, color = Color.White)
            Text(
                "برای دسترسی به اطلاعات پروژه‌های شبکه گاز، کد PIN را وارد کنید.",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.8f)
            )
            OutlinedTextField(
                value = pin,
                onValueChange = { pin = it; errorMsg = null },
                label = { Text("کد PIN امنیتی", color = Color.White.copy(alpha = 0.8f)) },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = GasGreenPrimary,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.5f)
                ),
                modifier = Modifier.fillMaxWidth()
            )
            if (errorMsg != null) {
                Text(errorMsg!!, color = Color(0xFFFFB4AB), style = MaterialTheme.typography.bodySmall)
            }
            Button(
                onClick = {
                    if (!onVerifyPin(pin)) errorMsg = "کد PIN اشتباه است."
                },
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                Text("ورود به سامانه")
            }
            if (biometricEnabled) {
                OutlinedButton(
                    onClick = {
                        val km = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
                        @Suppress("DEPRECATION")
                        val intent = km?.createConfirmDeviceCredentialIntent(
                            "ورود به برداشت‌یار",
                            "لطفاً با اثر انگشت یا قفل دستگاه تأیید نمایید"
                        )
                        if (intent != null) {
                            deviceCredLauncher.launch(intent)
                        } else {
                            errorMsg = "قفل اثر انگشت / رمز دستگاه روی این گوشی تنظیم نشده است."
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Fingerprint, contentDescription = null, tint = Color.White)
                    Spacer(Modifier.size(8.dp))
                    Text("بازگشایی با اثر انگشت / قفل گوشی", color = Color.White)
                }
            }
        }
    }
}
