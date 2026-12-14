package com.courseadvisor.presentation

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.border
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.EventNote
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.ui.draw.clip
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Folder
import kotlinx.coroutines.launch
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.courseadvisor.CourseAdvisorApp
import com.courseadvisor.core.model.UserRole
import com.courseadvisor.presentation.screens.AdminScreen
import com.courseadvisor.presentation.screens.CorReviewScreen
import com.courseadvisor.presentation.screens.CorScannerModal
import com.courseadvisor.presentation.screens.CourseDetailsScreen
import com.courseadvisor.presentation.screens.CurriculumBrowserScreen
import com.courseadvisor.presentation.screens.DashboardScreen
import com.courseadvisor.presentation.screens.PrerequisiteVisualizerScreen
import com.courseadvisor.presentation.screens.ProgressScreen
import com.courseadvisor.presentation.screens.AdminLoginScreen
import com.courseadvisor.presentation.screens.LoginScreen
import com.courseadvisor.presentation.screens.RoadmapScreen
import com.courseadvisor.presentation.screens.SettingsScreen
import com.courseadvisor.presentation.screens.SmartSemesterPlannerScreen
import com.courseadvisor.presentation.screens.WhatIfSimulatorScreen
import com.courseadvisor.presentation.screens.AcademicRoadblocksScreen
import com.courseadvisor.presentation.screens.CourseOfferingCalendarScreen
import com.courseadvisor.presentation.screens.StudyPlannerScreen
import com.courseadvisor.presentation.screens.SubjectComparisonScreen
import com.courseadvisor.presentation.screens.AcademicNotificationCenterScreen
import com.courseadvisor.presentation.screens.AcademicPlanVersionsScreen
import com.courseadvisor.presentation.theme.CharcoalBackground
import com.courseadvisor.presentation.theme.CharcoalCardBorder
import com.courseadvisor.presentation.theme.CharcoalSurface
import com.courseadvisor.presentation.theme.CharcoalSurfaceContainer
import com.courseadvisor.presentation.theme.CourseAdvisorTheme
import com.courseadvisor.presentation.theme.OceanAquaTile
import com.courseadvisor.presentation.theme.OceanBlueMid
import com.courseadvisor.presentation.theme.OceanNavyDark
import com.courseadvisor.presentation.theme.OceanNavyDeep
import com.courseadvisor.presentation.theme.OceanSkyLight
import com.courseadvisor.presentation.theme.PurplePrimary
import com.courseadvisor.presentation.theme.StatusDanger
import com.courseadvisor.presentation.theme.StatusDangerBg
import com.courseadvisor.presentation.theme.StatusDangerBorder
import com.courseadvisor.presentation.theme.StatusPassed
import com.courseadvisor.presentation.theme.StatusPassedBg
import com.courseadvisor.presentation.theme.TealAccent
import com.courseadvisor.presentation.viewmodel.MainViewModel

enum class NavItem(val title: String, val icon: ImageVector) {
    DASHBOARD("Home", Icons.Default.Dashboard),
    CURRICULUM("Courses", Icons.AutoMirrored.Filled.MenuBook),
    VISUALIZER("Visualizer", Icons.Default.Hub),
    ROADMAP("Roadmap", Icons.Default.Timeline),
    PROGRESS("Progress", Icons.Default.CheckCircle),
    WHAT_IF("What-If", Icons.Default.Lightbulb),
    ROADBLOCKS("Roadblocks", Icons.Default.ReportProblem),
    OFFERINGS("Offerings", Icons.Default.CalendarMonth),
    SETTINGS("Settings", Icons.Default.AccountCircle),
    STUDY_PLANNER("Study Plan", Icons.Default.EventNote)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as CourseAdvisorApp
        val repository = app.repository

        setContent {
            val viewModel: MainViewModel = viewModel {
                MainViewModel(repository)
            }
            val uiState by viewModel.uiState.collectAsState()

            CourseAdvisorTheme(seniorMode = uiState.isSeniorFriendlyMode) {
                if (uiState.loginState.showAdminLoginScreen) {
                    AdminLoginScreen(
                        state = uiState,
                        viewModel = viewModel
                    )
                } else if (!uiState.isAuthenticated) {
                    LoginScreen(
                        state = uiState,
                        viewModel = viewModel
                    )
                } else {
                    MainContent(
                        state = uiState,
                        viewModel = viewModel
                    )
                }
            }
        }
    }
}

@Composable
fun MainContent(
    state: com.courseadvisor.presentation.viewmodel.MainUiState,
    viewModel: MainViewModel
) {
    val context = LocalContext.current
    var selectedStudentTab by remember { mutableIntStateOf(0) }
    val snackbarHostState = remember { SnackbarHostState() }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val logoInteractionSource = remember { MutableInteractionSource() }

    // Close the drawer with the system back button instead of leaving the app
    BackHandler(enabled = drawerState.isOpen) {
        scope.launch { drawerState.close() }
    }

    LaunchedEffect(state.infoMessage) {
        state.infoMessage?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            viewModel.clearMessages()
        }
    }

    LaunchedEffect(state.errorMessage) {
        state.errorMessage?.let {
            Toast.makeText(context, it, Toast.LENGTH_LONG).show()
            viewModel.clearMessages()
        }
    }

    if (state.isLoading) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(CharcoalBackground),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = PurplePrimary)
        }
        return
    }

    if (state.corState.showReviewScreen) {
        CorReviewScreen(
            state = state,
            viewModel = viewModel
        )
        return
    }

    val isStudentView = state.currentRole == UserRole.STUDENT && state.selectedCourseDetails == null
    val unreadNotifications = state.academicNotifications.count { !it.isRead }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = isStudentView,
        drawerContent = {
            StudentDrawerContent(
                state = state,
                selectedIndex = selectedStudentTab,
                unreadNotifications = unreadNotifications,
                onSelect = { index ->
                    selectedStudentTab = index
                    scope.launch { drawerState.close() }
                },
                onCloseDrawer = {
                    scope.launch { drawerState.close() }
                },
                onSignOut = {
                    scope.launch { drawerState.close() }
                    viewModel.logout()
                }
            )
        }
    ) {
    Scaffold(
        containerColor = CharcoalBackground,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(OceanSkyLight, OceanBlueMid, OceanNavyDark)
                        )
                    )
                    .statusBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isStudentView) {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(
                                imageVector = Icons.Default.Menu,
                                contentDescription = "Open menu",
                                tint = Color.White
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable(
                                interactionSource = logoInteractionSource,
                                indication = null
                            ) {
                                if (state.currentRole != UserRole.ADMIN) {
                                    viewModel.onLogoClicked()
                                }
                            }
                    ) {
                        Text(
                            text = "CourseAdvisor",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (state.currentRole == UserRole.ADMIN) "Admin Portal • Curriculum & Catalog" else "Academic Pathway Planner",
                            fontSize = if (state.isSeniorFriendlyMode) 13.sp else 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White.copy(alpha = 0.85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White.copy(alpha = 0.18f),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                            modifier = Modifier.clickable { selectedStudentTab = 11 }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Icon(
                                    Icons.Default.Notifications,
                                    contentDescription = "Academic notifications",
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                                if (state.academicNotifications.count { !it.isRead } > 0) {
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        "${state.academicNotifications.count { !it.isRead }}",
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        }

                        if (state.currentRole == UserRole.ADMIN) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = StatusDangerBg,
                                border = androidx.compose.foundation.BorderStroke(1.dp, StatusDangerBorder.copy(alpha = 0.6f)),
                                modifier = Modifier.clickable { viewModel.exitAdminMode() }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                                        contentDescription = "Exit Admin",
                                        tint = StatusDanger,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Exit Admin",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = StatusDanger
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            when (state.currentRole) {
                UserRole.ADMIN -> {
                    if (!state.isAdminAuthenticated || !viewModel.isAuthorizedAdminSession()) {
                        LaunchedEffect(Unit) {
                            viewModel.exitAdminMode()
                        }
                    } else if (selectedStudentTab == 11) AcademicNotificationCenterScreen(
                        state = state,
                        onBack = { selectedStudentTab = 0 },
                        onMarkRead = { viewModel.markAcademicNotificationRead(it) },
                        onMarkAllRead = { viewModel.markAllAcademicNotificationsRead() },
                        onDelete = { viewModel.deleteAcademicNotification(it) },
                        onOpenRelated = { selectedStudentTab = notificationDestination(it.category) },
                        onPublishOfficial = { category, title, message -> viewModel.publishOfficialAcademicNotice(category, title, message) }
                    ) else AdminScreen(state = state, viewModel = viewModel)
                }
                UserRole.STUDENT -> {
                    if (selectedStudentTab == 12) {
                        AcademicPlanVersionsScreen(
                            state = state,
                            viewModel = viewModel,
                            onBack = { selectedStudentTab = 3 },
                            onOpenRoadmap = { selectedStudentTab = 3 }
                        )
                    } else if (selectedStudentTab == 11) {
                        AcademicNotificationCenterScreen(
                            state = state,
                            onBack = { selectedStudentTab = 0 },
                            onMarkRead = { viewModel.markAcademicNotificationRead(it) },
                            onMarkAllRead = { viewModel.markAllAcademicNotificationsRead() },
                            onDelete = { viewModel.deleteAcademicNotification(it) },
                            onOpenRelated = { selectedStudentTab = notificationDestination(it.category) },
                            onPublishOfficial = { _, _, _ -> }
                        )
                    } else if (state.selectedCourseDetails != null) {
                        val selectedCourse = state.selectedCourseDetails
                        CourseDetailsScreen(
                            course = selectedCourse,
                            resolution = state.coursePrerequisiteResolution,
                            currentStatus = state.courseStatusMap[selectedCourse.code] ?: com.courseadvisor.core.model.CourseStatus.NOT_TAKEN,
                            userDifficulty = state.difficultyMap[selectedCourse.code],
                            onStatusChange = { viewModel.updateCourseStatus(selectedCourse.code, it) },
                            onDifficultyChange = { viewModel.setCourseDifficulty(selectedCourse.code, it) },
                            onSetAsTarget = {
                                viewModel.selectTargetCourse(it)
                                selectedStudentTab = 3 // Switch to Roadmap tab
                                viewModel.clearSelectedCourseDetails()
                            },
                            onNavigateBack = { viewModel.clearSelectedCourseDetails() },
                            onInspectCourse = { targetCode ->
                                val target = state.courses.firstOrNull { it.code == targetCode }
                                if (target != null) {
                                    viewModel.selectCourseForDetails(target)
                                }
                            }
                        )
                    } else {
                        when (selectedStudentTab) {
                            0 -> DashboardScreen(
                                state = state,
                                onConfidenceChange = { viewModel.setStudentConfidence(it) },
                                onStatusChange = { code, s -> viewModel.updateCourseStatus(code, s) },
                                onCourseClick = { viewModel.selectCourseForDetails(it) },
                                onGenerateRoadmapClick = { selectedStudentTab = 3 },
                                onScanCorClick = { viewModel.openCorScanner() },
                                onOpenSmartPlanner = { viewModel.openSmartPlanner() },
                                onSelectPlanType = { viewModel.selectSmartPlanType(it) }
                            )
                            1 -> CurriculumBrowserScreen(
                                state = state,
                                onStatusChange = { code, s -> viewModel.updateCourseStatus(code, s) },
                                onCourseClick = { viewModel.selectCourseForDetails(it) },
                                onOpenSubjectComparison = { selectedStudentTab = 10 },
                                onImportCatalog = { payload, passphrase ->
                                    viewModel.importCatalogPackage(payload, passphrase)
                                }
                            )
                            2 -> PrerequisiteVisualizerScreen(
                                state = state,
                                onCourseSelect = { viewModel.selectCourseForDetails(it) }
                            )
                            3 -> RoadmapScreen(
                                state = state,
                                onCourseClick = { viewModel.selectCourseForDetails(it) },
                                onRegenerateClick = { viewModel.generateRoadmap() },
                                onClearTargetClick = { viewModel.selectTargetCourse(null) },
                                onMoveCourse = { code, term -> viewModel.moveCourseInRoadmap(code, term) },
                                getValidPlacements = { code -> viewModel.getValidPlacements(code) },
                                onFinalizeAndShare = { pass -> viewModel.finalizeAndExportPlan(pass) },
                                onSelectPlanType = { viewModel.selectSmartPlanType(it) },
                                onOpenAcademicPlans = { selectedStudentTab = 12 }
                            )
                            4 -> ProgressScreen(
                                state = state,
                                onMarkAllYearPassed = { year ->
                                    viewModel.markAllYearCourses(year, com.courseadvisor.core.model.CourseStatus.COMPLETED)
                                },
                                onResetAllProgress = { viewModel.resetAllProgress() },
                                onUpdateTranscript = { code, status, grade, term ->
                                    viewModel.updateCourseTranscript(code, status, grade, term)
                                }
                            )
                            5 -> WhatIfSimulatorScreen(state = state, viewModel = viewModel)
                            6 -> AcademicRoadblocksScreen(
                                state = state,
                                onRecalculate = { viewModel.regenerateSmartPlans() },
                                onOpenPlanner = { viewModel.openSmartPlanner() }
                            )
                            7 -> CourseOfferingCalendarScreen(state)
                            8 -> SettingsScreen(
                                state = state,
                                onToggleSeniorMode = { viewModel.toggleSeniorFriendlyMode() },
                                onSignOut = { viewModel.logout() }
                            )
                            9 -> StudyPlannerScreen(state = state)
                            10 -> SubjectComparisonScreen(state = state, onBack = { selectedStudentTab = 1 }, onAddToProposedSchedule = { viewModel.addCourseToProposedSchedule(it) })
                        }
                    }
                }
            }
        }
    }
    } // end ModalNavigationDrawer

    if (state.corState.showScannerModal) {
        CorScannerModal(
            state = state,
            viewModel = viewModel,
            onDismiss = { viewModel.closeCorScanner() }
        )
    }

    if (state.showSmartPlannerModal) {
        SmartSemesterPlannerScreen(
            state = state,
            viewModel = viewModel,
            onDismiss = { viewModel.closeSmartPlanner() }
        )
    }
}

private fun notificationDestination(category: String): Int = when (category) {
    "PREREQUISITE_UPDATE", "CURRICULUM_UPDATE" -> 1
    "SUBJECT_OFFERING_CHANGE", "SUBJECT_UNAVAILABILITY" -> 7
    "WORKLOAD_WARNING", "ACADEMIC_PLAN_UPDATE" -> 3
    else -> 1
}

/**
 * Ocean-blue gradient side navigation drawer inspired by the Hydrate mockup:
 * Top title + circular '<' close button, centered avatar + student name,
 * white icons & labels with '>' chevrons, and a bottom Version row.
 */
@Composable
private fun StudentDrawerContent(
    state: com.courseadvisor.presentation.viewmodel.MainUiState,
    selectedIndex: Int,
    unreadNotifications: Int,
    onSelect: (Int) -> Unit,
    onCloseDrawer: () -> Unit,
    onSignOut: () -> Unit
) {
    val isSenior = state.isSeniorFriendlyMode
    val layoutMetrics = com.courseadvisor.presentation.util.rememberResponsiveLayoutMetrics()
    val studentName = state.student?.studentName ?: "Student"
    val program = state.student?.degreeProgram ?: "BS Fisheries"
    val curriculum = state.student?.curriculumVersion ?: "AY 2025-2026"
    val initials = studentName.split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercase() }
        .ifEmpty { "S" }

    ModalDrawerSheet(
        drawerContainerColor = Color.Transparent,
        drawerShape = RoundedCornerShape(topEnd = 28.dp, bottomEnd = 28.dp),
        modifier = Modifier.width((layoutMetrics.widthDp * 0.80f).dp.coerceIn(250.dp, 310.dp))
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(OceanSkyLight, OceanBlueMid, OceanNavyDark, OceanNavyDeep)
                    )
                )
                .verticalScroll(rememberScrollState())
                .padding(vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Brand Title + Circular '<' Close Button on the right
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "CourseAdvisor",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (isSenior) 22.sp else 20.sp,
                    modifier = Modifier.align(Alignment.Center)
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                        .clickable { onCloseDrawer() }
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "Close menu",
                        tint = OceanNavyDark,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Centered Profile Avatar & Name (matching the reference design)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(OceanNavyDeep.copy(alpha = 0.55f))
                    .border(2.5.dp, Color.White.copy(alpha = 0.85f), CircleShape)
            ) {
                Text(
                    text = initials,
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 24.sp
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = studentName,
                fontWeight = FontWeight.Bold,
                fontSize = if (isSenior) 19.sp else 17.sp,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 20.dp)
            )
            Text(
                text = program,
                fontSize = if (isSenior) 13.5.sp else 12.sp,
                color = Color.White.copy(alpha = 0.8f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 2.dp)
            )

            Spacer(modifier = Modifier.height(18.dp))

            NavItem.entries.forEachIndexed { index, item ->
                if (item == NavItem.SETTINGS) return@forEachIndexed
                DrawerRow(
                    icon = item.icon,
                    label = item.title,
                    selected = selectedIndex == index,
                    isSenior = isSenior,
                    showChevron = index != 0,
                    onClick = { onSelect(index) }
                )
            }
            DrawerRow(
                icon = Icons.Default.Notifications,
                label = "Notifications",
                selected = selectedIndex == 11,
                isSenior = isSenior,
                badgeCount = unreadNotifications,
                showChevron = true,
                onClick = { onSelect(11) }
            )
            DrawerRow(
                icon = Icons.Default.Folder,
                label = "Academic Plans",
                selected = selectedIndex == 12,
                isSenior = isSenior,
                showChevron = true,
                onClick = { onSelect(12) }
            )

            HorizontalDivider(
                color = Color.White.copy(alpha = 0.2f),
                modifier = Modifier.padding(horizontal = 22.dp, vertical = 10.dp)
            )

            DrawerRow(
                icon = NavItem.SETTINGS.icon,
                label = NavItem.SETTINGS.title,
                selected = selectedIndex == NavItem.SETTINGS.ordinal,
                isSenior = isSenior,
                showChevron = true,
                onClick = { onSelect(NavItem.SETTINGS.ordinal) }
            )
            DrawerRow(
                icon = Icons.AutoMirrored.Filled.ExitToApp,
                label = "Sign Out",
                selected = false,
                isSenior = isSenior,
                showChevron = true,
                onClick = onSignOut
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Version Row at the bottom matching the mockup ("Version   2.0.1")
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 10.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Layers,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(18.dp))
                Text(
                    text = "Version",
                    fontSize = if (isSenior) 16.sp else 14.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White.copy(alpha = 0.9f),
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = curriculum,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White.copy(alpha = 0.75f)
                )
            }
        }
    }
}

@Composable
private fun DrawerRow(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    isSenior: Boolean,
    badgeCount: Int = 0,
    showChevron: Boolean = true,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 2.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (selected) Color.White.copy(alpha = 0.2f)
                else Color.Transparent
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = if (isSenior) 13.dp else 11.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(if (isSenior) 23.dp else 20.dp)
        )
        Spacer(modifier = Modifier.width(18.dp))
        Text(
            text = label,
            fontSize = if (isSenior) 16.5.sp else 15.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = Color.White,
            modifier = Modifier.weight(1f)
        )
        if (badgeCount > 0) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.White)
                    .padding(horizontal = 7.dp, vertical = 2.dp)
            ) {
                Text(
                    text = if (badgeCount > 99) "99+" else badgeCount.toString(),
                    color = OceanNavyDark,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
        }
        if (showChevron) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.8f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
