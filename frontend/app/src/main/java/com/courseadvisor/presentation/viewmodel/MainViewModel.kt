package com.courseadvisor.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.courseadvisor.core.catalog.CatalogFix
import com.courseadvisor.core.catalog.CatalogValidator
import com.courseadvisor.core.catalog.ValidationReport
import com.courseadvisor.core.fuzzy.FuzzyEvaluationResult
import com.courseadvisor.core.fuzzy.MamdaniFuzzyEngine
import com.courseadvisor.core.graph.PrerequisiteGraphEngine
import com.courseadvisor.core.graph.PrerequisiteResolution
import com.courseadvisor.core.model.CatalogPackage
import com.courseadvisor.core.model.Course
import com.courseadvisor.core.model.CourseOffering
import com.courseadvisor.core.model.OfferingStatus
import com.courseadvisor.core.model.CourseStatus
import com.courseadvisor.core.model.CurriculumData
import com.courseadvisor.core.model.PlanStatus
import com.courseadvisor.core.model.SemesterTerm
import com.courseadvisor.core.model.SharedPlan
import com.courseadvisor.core.model.SharedPlanMapper
import com.courseadvisor.core.model.UserRole
import com.courseadvisor.core.planner.AcademicRoadmap
import com.courseadvisor.core.planner.AcademicRoadmapPlanner
import com.courseadvisor.core.planner.MoveCheck
import com.courseadvisor.core.planner.PlanEditor
import com.courseadvisor.core.planner.PlanStressAnalyzer
import com.courseadvisor.core.planner.PlanType
import com.courseadvisor.core.planner.PlannedCourse
import com.courseadvisor.core.planner.PlannedSemester
import com.courseadvisor.core.planner.PlannerConfig
import com.courseadvisor.core.planner.SmartPlanAlternative
import com.courseadvisor.core.planner.SmartSemesterPlannerEngine
import com.courseadvisor.core.planner.SmartSemesterPlannerResult
import com.courseadvisor.core.planner.WhatIfAnalysis
import com.courseadvisor.core.planner.WhatIfScenario
import com.courseadvisor.core.planner.WhatIfSimulator
import com.courseadvisor.core.planner.ScenarioType
import com.courseadvisor.core.planner.AcademicRoadblockReport
import com.courseadvisor.core.planner.AcademicRoadblockDetector
import com.courseadvisor.core.planner.StressReport
import com.courseadvisor.core.security.EnvelopeKind
import com.courseadvisor.core.security.SecureEnvelope
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import com.courseadvisor.data.local.entity.StudentCourseStatusEntity
import com.courseadvisor.data.local.entity.StudentEntity
import com.courseadvisor.data.model.CorExtractedSubject
import com.courseadvisor.data.model.CorScanResult
import com.courseadvisor.data.model.CorStudentInfo
import com.courseadvisor.data.repository.CourseAdvisorRepository
import com.courseadvisor.data.security.LogoTapTracker
import com.courseadvisor.presentation.util.CorOcrEngine
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import java.util.UUID

data class LoginUiState(
    val identifier: String = "",
    val password: String = "",
    val isPasswordVisible: Boolean = false,
    val rememberMe: Boolean = false,
    val isSubmitting: Boolean = false,
    val identifierError: String? = null,
    val passwordError: String? = null,
    val generalError: String? = null,
    val successMessage: String? = null,

    // Forgot Password modal state
    val showForgotPasswordDialog: Boolean = false,
    val forgotIdentifier: String = "",
    val forgotNewPassword: String = "",
    val forgotNewPasswordVisible: Boolean = false,
    val forgotError: String? = null,
    val forgotSuccess: String? = null,
    val isForgotSubmitting: Boolean = false,

    // Registration modal state
    val showRegisterDialog: Boolean = false,
    val regStudentId: String = "",
    val regEmail: String = "",
    val regName: String = "",
    val regDegreeProgram: String = "BS Fisheries",
    val regPassword: String = "",
    val regConfirmPassword: String = "",
    val regPasswordVisible: Boolean = false,
    val regError: String? = null,
    val isRegisterSubmitting: Boolean = false,

    // Hidden Admin Login Screen state (triggered only via 5 consecutive logo clicks)
    val showAdminLoginScreen: Boolean = false,
    val adminIdentifier: String = "",
    val adminPassword: String = "",
    val isAdminPasswordVisible: Boolean = false,
    val isAdminSubmitting: Boolean = false,
    val adminIdentifierError: String? = null,
    val adminPasswordError: String? = null,
    val adminGeneralError: String? = null
)

data class CorUiState(
    val isScanning: Boolean = false,
    val isProcessingOcr: Boolean = false,
    val showScannerModal: Boolean = false,
    val showReviewScreen: Boolean = false,
    val previewBitmap: Bitmap? = null,
    val scanResult: CorScanResult? = null,
    val ocrStatusMessage: String? = null,
    val errorMessage: String? = null,
    val updateStudentProfileWithCor: Boolean = true,
    val isSaving: Boolean = false
)

data class MainUiState(
    val isLoading: Boolean = true,
    val isAuthenticated: Boolean = false,
    val loggedInStudentId: String? = null,
    val loginState: LoginUiState = LoginUiState(),
    val corState: CorUiState = CorUiState(),
    val currentRole: UserRole = UserRole.STUDENT,
    val student: StudentEntity? = null,
    val courses: List<Course> = emptyList(),
    val courseStatusMap: Map<String, CourseStatus> = emptyMap(),
    val difficultyMap: Map<String, Double> = emptyMap(),
    val studentConfidence: Double = 7.0,
    val selectedTargetCourseCode: String? = null,
    val currentRoadmap: AcademicRoadmap? = null,
    val isRoadmapManuallyAdjusted: Boolean = false,
    val selectedCourseDetails: Course? = null,
    val coursePrerequisiteResolution: PrerequisiteResolution? = null,
    val globalFuzzyResult: FuzzyEvaluationResult? = null,
    val transcriptRecords: List<StudentCourseStatusEntity> = emptyList(),
    val academicNotifications: List<com.courseadvisor.data.local.entity.AcademicNotificationEntity> = emptyList(),
    val savedAcademicPlans: List<com.courseadvisor.data.model.StoredAcademicPlan> = emptyList(),
    val loadedPlanVersionId: Long? = null,
    val enrolledCorSchedule: List<CorExtractedSubject> = emptyList(),

    // Admin state
    val isAdminAuthenticated: Boolean = false,
    val adminSessionToken: String? = null,
    val catalogValidationReport: ValidationReport? = null,
    val courseBeingEdited: Course? = null,

    // Saved plan snapshots
    val sharedPlans: List<SharedPlan> = emptyList(),

    // Security & notifications
    val isDatabaseEncrypted: Boolean = true,
    val infoMessage: String? = null,
    val errorMessage: String? = null,

    // Accessibility Mode (Large text & enhanced touch targets for senior citizens and accessibility)
    val isSeniorFriendlyMode: Boolean = false,

    // Smart Semester Planner state (Primary application feature)
    val smartPlannerResult: SmartSemesterPlannerResult? = null,
    val selectedPlanType: PlanType = PlanType.BALANCED,
    val targetGraduationYear: Int = 2028,
    val preferredWorkload: PlanType = PlanType.BALANCED,
    val isSmartPlannerGenerating: Boolean = false,
    val isSavingSmartPlan: Boolean = false,
    val showSmartPlannerModal: Boolean = false,
    val whatIfAnalysis: WhatIfAnalysis? = null,
    val savedWhatIfScenarios: List<WhatIfScenario> = emptyList(),
    val isSimulatingWhatIf: Boolean = false,
    val academicRoadblocks: AcademicRoadblockReport = AcademicRoadblockReport(emptyList()),
    val availableStudyHours: Double? = null,
    val includePersonalCommitments: Boolean = false,
    val commitmentHours: Double = 0.0,
    val keepRecommendedWorkloadOverride: Boolean = false,
    val foundationConfidence: Map<String, Double> = emptyMap(),
    val courseOfferings: List<CourseOffering> = emptyList(),
    val courseOfferingHistory: List<CourseOffering> = emptyList(),
    val confirmedOfferingsOnly: Boolean = false
)

class MainViewModel(
    private val repository: CourseAdvisorRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private var graphEngine: PrerequisiteGraphEngine? = null
    private val fuzzyEngine = MamdaniFuzzyEngine()
    private var planner: AcademicRoadmapPlanner? = null
    private var planEditor: PlanEditor? = null
    private var smartPlannerEngine: SmartSemesterPlannerEngine? = null
    private val json = Json { ignoreUnknownKeys = true }
    private val foundationAreas = listOf("Math & Statistics", "Biological Sciences", "Fisheries & Technical Subjects")
    private val logoTapTracker = LogoTapTracker(timeoutMs = 2_000L, requiredClicks = 5)
    private var logoTapResetJob: Job? = null

    init {
        val isRemembered = repository.isRememberMeEnabled()
        val savedStudentId = repository.getSavedSessionStudentId()
        val savedIdentifier = repository.getSavedIdentifier()
        val hasActiveSession = isRemembered && !savedStudentId.isNullOrBlank()

        _uiState.update { current ->
            current.copy(
                isAuthenticated = hasActiveSession,
                loggedInStudentId = if (hasActiveSession) savedStudentId else null,
                loginState = current.loginState.copy(
                    identifier = if (savedIdentifier.isNotBlank()) savedIdentifier else if (hasActiveSession) (savedStudentId ?: "") else "",
                    rememberMe = isRemembered
                )
            )
        }

        loadData()
        observeSharedPlans()
    }

    // =========================================================================
    // AUTHENTICATION & LOGIN WORKFLOW
    // =========================================================================

    fun onLoginIdentifierChange(value: String) {
        _uiState.update { current ->
            current.copy(
                loginState = current.loginState.copy(
                    identifier = value,
                    identifierError = null,
                    generalError = null
                )
            )
        }
    }

    fun onLoginPasswordChange(value: String) {
        _uiState.update { current ->
            current.copy(
                loginState = current.loginState.copy(
                    password = value,
                    passwordError = null,
                    generalError = null
                )
            )
        }
    }

    fun togglePasswordVisibility() {
        _uiState.update { current ->
            current.copy(
                loginState = current.loginState.copy(
                    isPasswordVisible = !current.loginState.isPasswordVisible
                )
            )
        }
    }

    fun setRememberMe(enabled: Boolean) {
        _uiState.update { current ->
            current.copy(
                loginState = current.loginState.copy(rememberMe = enabled)
            )
        }
    }

    fun fillDemoCredentials() {
        _uiState.update { current ->
            current.copy(
                loginState = current.loginState.copy(
                    identifier = "scholar@msunaawan.edu.ph",
                    password = CourseAdvisorRepository.DEFAULT_STUDENT_PASSWORD,
                    identifierError = null,
                    passwordError = null,
                    generalError = null
                )
            )
        }
    }

    fun login(onSuccess: () -> Unit = {}) {
        val currentState = _uiState.value
        val loginState = currentState.loginState

        // Prevent multiple concurrent login submissions
        if (loginState.isSubmitting) return

        var hasError = false
        var idError: String? = null
        var passError: String? = null

        val identifier = loginState.identifier.trim()
        val password = loginState.password.trim()

        if (identifier.isBlank()) {
            idError = "Please enter your registered Student ID or Email."
            hasError = true
        }
        if (password.isBlank()) {
            passError = "Please enter your password."
            hasError = true
        }

        if (hasError) {
            _uiState.update { current ->
                current.copy(
                    loginState = current.loginState.copy(
                        identifierError = idError,
                        passwordError = passError,
                        generalError = null
                    )
                )
            }
            return
        }

        _uiState.update { current ->
            current.copy(
                loginState = current.loginState.copy(
                    isSubmitting = true,
                    identifierError = null,
                    passwordError = null,
                    generalError = null
                )
            )
        }

        viewModelScope.launch {
            val result = repository.authenticate(identifier, password)
            result.fold(
                onSuccess = { authenticatedStudent ->
                    repository.saveSession(
                        studentId = authenticatedStudent.studentId,
                        identifier = identifier,
                        rememberMe = loginState.rememberMe
                    )
                    _uiState.update { current ->
                        current.copy(
                            isAuthenticated = true,
                            loggedInStudentId = authenticatedStudent.studentId,
                            student = authenticatedStudent,
                            studentConfidence = authenticatedStudent.confidenceLevel,
                            infoMessage = "Welcome back, ${authenticatedStudent.studentName}!",
                            loginState = current.loginState.copy(
                                isSubmitting = false,
                                password = if (loginState.rememberMe) loginState.password else "",
                                generalError = null,
                                successMessage = "Login successful"
                            )
                        )
                    }
                    loadData()
                    onSuccess()
                },
                onFailure = { error ->
                    _uiState.update { current ->
                        current.copy(
                            loginState = current.loginState.copy(
                                isSubmitting = false,
                                generalError = error.message ?: "Authentication failed. Please verify your credentials."
                            )
                        )
                    }
                }
            )
        }
    }

    fun logout() {
        repository.clearSession()
        repository.clearAdminSession()
        logoTapResetJob?.cancel()
        logoTapTracker.reset()
        _uiState.update { current ->
            val savedIdentifier = repository.getSavedIdentifier()
            val isRemembered = repository.isRememberMeEnabled()
            current.copy(
                isAuthenticated = false,
                isAdminAuthenticated = false,
                adminSessionToken = null,
                currentRole = UserRole.STUDENT,
                loggedInStudentId = null,
                infoMessage = "You have been signed out.",
                loginState = current.loginState.copy(
                    identifier = if (isRemembered && savedIdentifier.isNotBlank()) savedIdentifier else "",
                    password = "",
                    isSubmitting = false,
                    generalError = null,
                    identifierError = null,
                    passwordError = null,
                    showAdminLoginScreen = false,
                    adminIdentifier = "",
                    adminPassword = "",
                    isAdminSubmitting = false,
                    adminIdentifierError = null,
                    adminPasswordError = null,
                    adminGeneralError = null
                )
            )
        }
    }

    // --- Forgot Password Modal ---

    fun openForgotPasswordDialog() {
        _uiState.update { current ->
            current.copy(
                loginState = current.loginState.copy(
                    showForgotPasswordDialog = true,
                    forgotIdentifier = current.loginState.identifier,
                    forgotNewPassword = "",
                    forgotError = null,
                    forgotSuccess = null,
                    isForgotSubmitting = false
                )
            )
        }
    }

    fun closeForgotPasswordDialog() {
        _uiState.update { current ->
            current.copy(
                loginState = current.loginState.copy(showForgotPasswordDialog = false)
            )
        }
    }

    fun onForgotIdentifierChange(value: String) {
        _uiState.update { current ->
            current.copy(
                loginState = current.loginState.copy(
                    forgotIdentifier = value,
                    forgotError = null
                )
            )
        }
    }

    fun onForgotNewPasswordChange(value: String) {
        _uiState.update { current ->
            current.copy(
                loginState = current.loginState.copy(
                    forgotNewPassword = value,
                    forgotError = null
                )
            )
        }
    }

    fun toggleForgotNewPasswordVisibility() {
        _uiState.update { current ->
            current.copy(
                loginState = current.loginState.copy(
                    forgotNewPasswordVisible = !current.loginState.forgotNewPasswordVisible
                )
            )
        }
    }

    fun submitForgotPassword() {
        val forgotState = _uiState.value.loginState
        if (forgotState.isForgotSubmitting) return

        val identifier = forgotState.forgotIdentifier.trim()
        val newPassword = forgotState.forgotNewPassword.trim()

        if (identifier.isBlank()) {
            _uiState.update { it.copy(loginState = it.loginState.copy(forgotError = "Please enter your Student ID or institutional email.")) }
            return
        }
        if (newPassword.length < 6) {
            _uiState.update { it.copy(loginState = it.loginState.copy(forgotError = "New password must be at least 6 characters.")) }
            return
        }

        _uiState.update { it.copy(loginState = it.loginState.copy(isForgotSubmitting = true, forgotError = null)) }

        viewModelScope.launch {
            val result = repository.resetPassword(identifier, newPassword)
            result.fold(
                onSuccess = {
                    _uiState.update { current ->
                        current.copy(
                            infoMessage = "Password reset successfully. Please sign in with your new password.",
                            loginState = current.loginState.copy(
                                isForgotSubmitting = false,
                                showForgotPasswordDialog = false,
                                identifier = identifier,
                                password = "",
                                generalError = null
                            )
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update { current ->
                        current.copy(
                            loginState = current.loginState.copy(
                                isForgotSubmitting = false,
                                forgotError = error.message ?: "Failed to reset password."
                            )
                        )
                    }
                }
            )
        }
    }

    // --- Student Registration Modal ---

    fun openRegisterDialog() {
        _uiState.update { current ->
            current.copy(
                loginState = current.loginState.copy(
                    showRegisterDialog = true,
                    regStudentId = "",
                    regEmail = "",
                    regName = "",
                    regDegreeProgram = "BS Fisheries (MSU Naawan)",
                    regPassword = "",
                    regConfirmPassword = "",
                    regError = null,
                    isRegisterSubmitting = false
                )
            )
        }
    }

    fun closeRegisterDialog() {
        _uiState.update { current ->
            current.copy(
                loginState = current.loginState.copy(showRegisterDialog = false)
            )
        }
    }

    fun onRegStudentIdChange(value: String) {
        _uiState.update { it.copy(loginState = it.loginState.copy(regStudentId = value, regError = null)) }
    }

    fun onRegEmailChange(value: String) {
        _uiState.update { it.copy(loginState = it.loginState.copy(regEmail = value, regError = null)) }
    }

    fun onRegNameChange(value: String) {
        _uiState.update { it.copy(loginState = it.loginState.copy(regName = value, regError = null)) }
    }

    fun onRegDegreeProgramChange(value: String) {
        _uiState.update { it.copy(loginState = it.loginState.copy(regDegreeProgram = value, regError = null)) }
    }

    fun onRegPasswordChange(value: String) {
        _uiState.update { it.copy(loginState = it.loginState.copy(regPassword = value, regError = null)) }
    }

    fun onRegConfirmPasswordChange(value: String) {
        _uiState.update { it.copy(loginState = it.loginState.copy(regConfirmPassword = value, regError = null)) }
    }

    fun toggleRegPasswordVisibility() {
        _uiState.update { it.copy(loginState = it.loginState.copy(regPasswordVisible = !it.loginState.regPasswordVisible)) }
    }

    fun submitRegistration(onSuccess: () -> Unit = {}) {
        val regState = _uiState.value.loginState
        if (regState.isRegisterSubmitting) return

        val id = regState.regStudentId.trim()
        val email = regState.regEmail.trim()
        val name = regState.regName.trim()
        val prog = regState.regDegreeProgram.trim()
        val pass = regState.regPassword.trim()
        val confirmPass = regState.regConfirmPassword.trim()

        if (id.isBlank()) {
            _uiState.update { it.copy(loginState = it.loginState.copy(regError = "Student ID is required.")) }
            return
        }
        if (name.isBlank()) {
            _uiState.update { it.copy(loginState = it.loginState.copy(regError = "Full student name is required.")) }
            return
        }
        if (email.isBlank() || !email.contains("@")) {
            _uiState.update { it.copy(loginState = it.loginState.copy(regError = "A valid institutional or personal email address is required.")) }
            return
        }
        if (pass.length < 6) {
            _uiState.update { it.copy(loginState = it.loginState.copy(regError = "Password must be at least 6 characters.")) }
            return
        }
        if (pass != confirmPass) {
            _uiState.update { it.copy(loginState = it.loginState.copy(regError = "Passwords do not match.")) }
            return
        }

        _uiState.update { it.copy(loginState = it.loginState.copy(isRegisterSubmitting = true, regError = null)) }

        viewModelScope.launch {
            val result = repository.registerStudent(
                studentId = id,
                email = email,
                password = pass,
                studentName = name,
                degreeProgram = prog
            )
            result.fold(
                onSuccess = { newStudent ->
                    repository.saveSession(
                        studentId = newStudent.studentId,
                        identifier = email,
                        rememberMe = regState.rememberMe
                    )
                    _uiState.update { current ->
                        current.copy(
                            isAuthenticated = true,
                            loggedInStudentId = newStudent.studentId,
                            student = newStudent,
                            studentConfidence = newStudent.confidenceLevel,
                            infoMessage = "Account created! Welcome to CourseAdvisor, ${newStudent.studentName}.",
                            loginState = current.loginState.copy(
                                isRegisterSubmitting = false,
                                showRegisterDialog = false,
                                identifier = email,
                                password = ""
                            )
                        )
                    }
                    loadData()
                    onSuccess()
                },
                onFailure = { error ->
                    _uiState.update { current ->
                        current.copy(
                            loginState = current.loginState.copy(
                                isRegisterSubmitting = false,
                                regError = error.message ?: "Failed to create account."
                            )
                        )
                    }
                }
            )
        }
    }

    // =========================================================================
    // CERTIFICATE OF REGISTRATION (COR) SCANNER & OCR WORKFLOW
    // =========================================================================

    fun openCorScanner() {
        _uiState.update { current ->
            current.copy(
                corState = current.corState.copy(
                    showScannerModal = true,
                    showReviewScreen = false,
                    errorMessage = null,
                    ocrStatusMessage = null
                )
            )
        }
    }

    fun closeCorScanner() {
        _uiState.update { current ->
            current.copy(
                corState = current.corState.copy(
                    showScannerModal = false,
                    isProcessingOcr = false,
                    isScanning = false
                )
            )
        }
    }

    fun closeCorReview() {
        _uiState.update { current ->
            current.copy(
                corState = current.corState.copy(
                    showReviewScreen = false,
                    showScannerModal = false,
                    scanResult = null,
                    previewBitmap = null
                )
            )
        }
    }

    fun processCorUri(context: Context, uri: Uri) {
        val courses = _uiState.value.courses
        _uiState.update { current ->
            current.copy(
                corState = current.corState.copy(
                    isProcessingOcr = true,
                    ocrStatusMessage = "Analyzing Certificate of Registration with on-device OCR...",
                    errorMessage = null
                )
            )
        }

        viewModelScope.launch {
            val (result, bitmap) = CorOcrEngine.processUri(context, uri, courses)
            if (result.isSuccess) {
                _uiState.update { current ->
                    current.copy(
                        corState = current.corState.copy(
                            isProcessingOcr = false,
                            showScannerModal = false,
                            showReviewScreen = true,
                            scanResult = result,
                            previewBitmap = bitmap,
                            ocrStatusMessage = null,
                            errorMessage = null
                        )
                    )
                }
            } else {
                _uiState.update { current ->
                    current.copy(
                        corState = current.corState.copy(
                            isProcessingOcr = false,
                            previewBitmap = bitmap,
                            errorMessage = result.errorMessage ?: "Failed to extract data from document.",
                            ocrStatusMessage = null
                        )
                    )
                }
            }
        }
    }

    fun processCorBitmap(bitmap: Bitmap) {
        val courses = _uiState.value.courses
        _uiState.update { current ->
            current.copy(
                corState = current.corState.copy(
                    isProcessingOcr = true,
                    ocrStatusMessage = "Reading text blocks and subject rows...",
                    errorMessage = null
                )
            )
        }

        viewModelScope.launch {
            val result = CorOcrEngine.processBitmap(bitmap, courses)
            if (result.isSuccess) {
                _uiState.update { current ->
                    current.copy(
                        corState = current.corState.copy(
                            isProcessingOcr = false,
                            showScannerModal = false,
                            showReviewScreen = true,
                            scanResult = result,
                            previewBitmap = bitmap,
                            ocrStatusMessage = null,
                            errorMessage = null
                        )
                    )
                }
            } else {
                _uiState.update { current ->
                    current.copy(
                        corState = current.corState.copy(
                            isProcessingOcr = false,
                            previewBitmap = bitmap,
                            errorMessage = result.errorMessage ?: "Failed to extract data from document.",
                            ocrStatusMessage = null
                        )
                    )
                }
            }
        }
    }

    fun loadSampleCor() {
        val courses = _uiState.value.courses
        val sampleResult = CorOcrEngine.loadSampleCor(courses)
        _uiState.update { current ->
            current.copy(
                corState = current.corState.copy(
                    showScannerModal = false,
                    showReviewScreen = true,
                    scanResult = sampleResult,
                    previewBitmap = null,
                    isProcessingOcr = false,
                    errorMessage = null
                ),
                infoMessage = "Loaded official MSU Naawan reference COR (Cristy Mae Alcover, BS Fisheries)."
            )
        }
    }

    fun updateScannedStudentInfo(info: CorStudentInfo) {
        _uiState.update { current ->
            val prevResult = current.corState.scanResult ?: return@update current
            current.copy(
                corState = current.corState.copy(
                    scanResult = prevResult.copy(studentInfo = info)
                )
            )
        }
    }

    fun updateScannedSubject(index: Int, updated: CorExtractedSubject) {
        _uiState.update { current ->
            val prevResult = current.corState.scanResult ?: return@update current
            val currentList = prevResult.subjects.toMutableList()
            if (index in currentList.indices) {
                // Cross reference with curriculum if course code changed
                val matched = current.courses.firstOrNull { it.code.equals(updated.code.replace(" ", ""), ignoreCase = true) }
                val finalized = updated.copy(
                    isMatchedInCurriculum = matched != null,
                    matchedCourseTitle = matched?.title
                )
                currentList[index] = finalized
                current.copy(
                    corState = current.corState.copy(
                        scanResult = prevResult.copy(subjects = currentList)
                    )
                )
            } else {
                current
            }
        }
    }

    fun removeScannedSubject(index: Int) {
        _uiState.update { current ->
            val prevResult = current.corState.scanResult ?: return@update current
            val currentList = prevResult.subjects.toMutableList()
            if (index in currentList.indices) {
                currentList.removeAt(index)
                current.copy(
                    corState = current.corState.copy(
                        scanResult = prevResult.copy(subjects = currentList)
                    )
                )
            } else {
                current
            }
        }
    }

    fun addScannedSubject(subject: CorExtractedSubject) {
        _uiState.update { current ->
            val prevResult = current.corState.scanResult ?: CorScanResult(isSuccess = true)
            val matched = current.courses.firstOrNull { it.code.equals(subject.code.replace(" ", ""), ignoreCase = true) }
            val finalized = subject.copy(
                isMatchedInCurriculum = matched != null,
                matchedCourseTitle = matched?.title
            )
            val updatedList = prevResult.subjects + finalized
            current.copy(
                corState = current.corState.copy(
                    scanResult = prevResult.copy(subjects = updatedList)
                )
            )
        }
    }

    fun setUpdateStudentProfileWithCor(enabled: Boolean) {
        _uiState.update { current ->
            current.copy(
                corState = current.corState.copy(updateStudentProfileWithCor = enabled)
            )
        }
    }

    fun confirmAndSaveCor(onSuccess: () -> Unit = {}) {
        val currentCor = _uiState.value.corState.scanResult ?: return
        val studentId = _uiState.value.loggedInStudentId ?: _uiState.value.student?.studentId ?: "student_default"

        _uiState.update { it.copy(corState = it.corState.copy(isSaving = true, errorMessage = null)) }

        viewModelScope.launch {
            val result = repository.saveEnrolledCorSubjects(
                studentId = studentId,
                corResult = currentCor,
                updateProfile = _uiState.value.corState.updateStudentProfileWithCor
            )
            result.fold(
                onSuccess = { count ->
                    _uiState.update { current ->
                        current.copy(
                            infoMessage = "Successfully enrolled $count subjects from Certificate of Registration!",
                            corState = current.corState.copy(
                                isSaving = false,
                                showReviewScreen = false,
                                showScannerModal = false,
                                scanResult = null,
                                previewBitmap = null
                            )
                        )
                    }
                    loadData()
                    onSuccess()
                },
                onFailure = { error ->
                    _uiState.update { current ->
                        current.copy(
                            corState = current.corState.copy(
                                isSaving = false,
                                errorMessage = error.message ?: "Failed to save enrolled subjects."
                            )
                        )
                    }
                }
            )
        }
    }

    fun toggleSeniorFriendlyMode() {
        _uiState.update { current ->
            val next = !current.isSeniorFriendlyMode
            val msg = if (next) "Senior / Comfort Mode enabled (Larger text & buttons)" else "Standard display mode enabled"
            current.copy(isSeniorFriendlyMode = next, infoMessage = msg)
        }
    }

    fun setSeniorFriendlyMode(enabled: Boolean) {
        _uiState.update { current ->
            val msg = if (enabled) "Senior / Comfort Mode enabled" else "Standard display mode enabled"
            current.copy(isSeniorFriendlyMode = enabled, infoMessage = msg)
        }
    }

    fun switchRole(role: UserRole) {
        if (role == UserRole.ADMIN && !isAuthorizedAdminSession()) {
            return
        }
        _uiState.update { it.copy(currentRole = role, infoMessage = "Switched to ${role.displayName} view") }
        if (role == UserRole.ADMIN) {
            validateCurriculum()
        }
    }

    fun clearMessages() {
        _uiState.update { it.copy(infoMessage = null, errorMessage = null) }
    }

    private fun addAcademicAlert(category: String, title: String, message: String, relatedCourse: String? = null, source: String = "AUTOMATIC", dedupeKey: String, recipientStudentId: String? = null) {
        viewModelScope.launch {
            val snapshot = _uiState.value
            val studentId = recipientStudentId ?: snapshot.loggedInStudentId ?: snapshot.student?.studentId ?: "student_default"
            repository.addAcademicNotification(
                com.courseadvisor.data.local.entity.AcademicNotificationEntity(
                    notificationId = UUID.randomUUID().toString(), studentId = studentId, category = category,
                    title = title, message = message, relatedCourseCode = relatedCourse,
                    source = source, dedupeKey = "$studentId:$dedupeKey"
                )
            )
            val activeStudentId = snapshot.loggedInStudentId ?: snapshot.student?.studentId ?: "student_default"
            if (studentId == activeStudentId) {
                val notifications = repository.getAcademicNotifications(studentId)
                _uiState.update { it.copy(academicNotifications = notifications) }
            }
        }
    }

    private fun checkProposedWorkload(roadmap: AcademicRoadmap, termIndex: Int) {
        val snapshot = _uiState.value
        val term = roadmap.semesters.firstOrNull { it.semesterIndex == termIndex } ?: return
        val preferencePlan = snapshot.smartPlannerResult?.getPlan(snapshot.preferredWorkload)
        val preferredLimit = preferencePlan?.roadmap?.semesters?.firstOrNull()?.fuzzyStress?.recommendedCreditHours ?: 18
        val hardLimit = 24
        if (term.totalCredits > preferredLimit || term.totalCredits > hardLimit) {
            val ceiling = minOf(preferredLimit, hardLimit)
            addAcademicAlert(
                category = "WORKLOAD_WARNING",
                title = "Review your proposed workload",
                message = "Term ${term.semesterIndex} contains ${term.totalCredits} units, above your current recommended limit of $ceiling units. Review the proposed schedule and adjust it if needed.",
                dedupeKey = "workload:${term.semesterIndex}:${term.totalCredits}:$ceiling"
            )
        }
    }

    private fun emitNewlyEligiblePrerequisiteSubjects(courseCode: String, wasPassed: Boolean, isPassed: Boolean, grade: String?, term: String?) {
        if (wasPassed || !isPassed) return
        val snapshot = _uiState.value
        val failed = snapshot.transcriptRecords.filter { record ->
            val value = record.grade?.trim()?.lowercase().orEmpty()
            value == "5" || value == "5.0" || value == "5.00" || value == "f" || value.contains("fail")
        }.map { it.courseId }.toSet()
        val newlyEligible = snapshot.courses.filter { candidate ->
            courseCode in candidate.prerequisites &&
                snapshot.courseStatusMap[candidate.code] != CourseStatus.COMPLETED &&
                snapshot.courseStatusMap[candidate.code] != CourseStatus.IN_PROGRESS &&
                candidate.prerequisites.all { snapshot.courseStatusMap[it] == CourseStatus.COMPLETED && it !in failed }
        }
        if (newlyEligible.isNotEmpty()) {
            addAcademicAlert(
                category = "PREREQUISITE_UPDATE",
                title = "Subjects may now be unlocked",
                message = "${courseCode} was recorded as completed. You may now be eligible for ${newlyEligible.joinToString { "${it.code} (${it.title})" }}. Check the current prerequisite and offering information before enrolling.",
                relatedCourse = courseCode,
                dedupeKey = "prerequisite:$courseCode:${term.orEmpty()}:${grade.orEmpty()}"
            )
        }
    }

    fun markAcademicNotificationRead(notificationId: String) {
        viewModelScope.launch {
            val studentId = _uiState.value.loggedInStudentId ?: _uiState.value.student?.studentId ?: "student_default"
            repository.markAcademicNotificationRead(studentId, notificationId)
            _uiState.update { it.copy(academicNotifications = repository.getAcademicNotifications(studentId)) }
        }
    }

    fun markAllAcademicNotificationsRead() {
        viewModelScope.launch {
            val studentId = _uiState.value.loggedInStudentId ?: _uiState.value.student?.studentId ?: "student_default"
            repository.markAllAcademicNotificationsRead(studentId)
            _uiState.update { it.copy(academicNotifications = repository.getAcademicNotifications(studentId)) }
        }
    }

    fun deleteAcademicNotification(notificationId: String) {
        viewModelScope.launch {
            val studentId = _uiState.value.loggedInStudentId ?: _uiState.value.student?.studentId ?: "student_default"
            repository.deleteAcademicNotification(studentId, notificationId)
            _uiState.update { it.copy(academicNotifications = repository.getAcademicNotifications(studentId)) }
        }
    }

    fun publishOfficialAcademicNotice(category: String, title: String, message: String) {
        if (!isAuthorizedAdminSession() || _uiState.value.currentRole != UserRole.ADMIN) return
        viewModelScope.launch {
            repository.publishOfficialAcademicAnnouncement(category, title, message, "${System.currentTimeMillis()}:${title.lowercase()}")
            val studentId = _uiState.value.loggedInStudentId ?: _uiState.value.student?.studentId ?: "student_default"
            _uiState.update { it.copy(academicNotifications = repository.getAcademicNotifications(studentId), infoMessage = "Official notice published to student profiles on this device.") }
        }
    }

    fun loadData() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                repository.initializeCurriculumIfNeeded()
                val courses = repository.getAllCoursesWithPrerequisites()
                val statuses = repository.getCourseStatuses()
                val difficulties = repository.getCourseDifficulties()
                val transcript = repository.getTranscriptRecords()
                val courseOfferings = repository.getCurrentCourseOfferings()
                val offeringHistory = repository.getCourseOfferingHistory()
                val isEncrypted = repository.isDatabaseEncrypted()

                val engine = PrerequisiteGraphEngine(courses)
                graphEngine = engine
                planner = AcademicRoadmapPlanner(engine, fuzzyEngine)
                planEditor = PlanEditor(engine, fuzzyEngine)
                smartPlannerEngine = SmartSemesterPlannerEngine(engine, fuzzyEngine)

                repository.getStudentFlow().collect { student ->
                    val confidence = student?.confidenceLevel ?: 7.0
                    val studentId = student?.studentId ?: _uiState.value.loggedInStudentId ?: "student_default"
                    val corSchedule = repository.getScannedCorRecords(studentId).firstOrNull()?.let { record ->
                        runCatching { json.decodeFromString(CorScanResult.serializer(), record.rawJson).subjects }.getOrDefault(emptyList())
                    }.orEmpty()
                    val notifications = repository.getAcademicNotifications(studentId)
                    val academicPlans = repository.getAcademicPlanVersions(studentId)
                    _uiState.update { current ->
                        current.copy(
                            isLoading = false,
                            student = student,
                            courses = courses,
                            courseStatusMap = statuses,
                            difficultyMap = difficulties,
                            studentConfidence = confidence,
                            transcriptRecords = transcript,
                            academicNotifications = notifications,
                            savedAcademicPlans = academicPlans,
                            enrolledCorSchedule = corSchedule,
                            courseOfferings = courseOfferings,
                            courseOfferingHistory = offeringHistory,
                            isDatabaseEncrypted = isEncrypted,
                            savedWhatIfScenarios = repository.getWhatIfScenarios(studentId)
                        )
                    }
                    evaluateCurrentRoadmap()
                    validateCurriculum()
                    academicPlans.firstOrNull { it.plan.isActive }?.let { loadAcademicPlanVersion(it.plan.planId) }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, errorMessage = e.localizedMessage) }
            }
        }
    }

    private fun observeSharedPlans() {
        viewModelScope.launch {
            repository.getSharedPlansFlow().collect { plans ->
                _uiState.update { it.copy(sharedPlans = plans) }
            }
        }
    }

    // =========================================================================
    // STUDENT: Goal, Confidence, Transcript, Reorder, Finalize & Share
    // =========================================================================

    fun setStudentConfidence(confidence: Double) {
        val clamped = confidence.coerceIn(1.0, 10.0)
        _uiState.update { it.copy(studentConfidence = clamped) }
        viewModelScope.launch {
            val student = _uiState.value.student
            if (student != null) {
                repository.updateStudent(student.copy(confidenceLevel = clamped))
            }
            evaluateCurrentRoadmap()
        }
    }

    fun setAvailableStudyHours(hours: Double?) {
        _uiState.update { it.copy(availableStudyHours = hours?.coerceIn(0.0, 80.0)) }
        evaluateCurrentRoadmap()
    }

    fun setCommitmentHours(hours: Double) {
        _uiState.update { it.copy(includePersonalCommitments = true, commitmentHours = hours.coerceIn(0.0, 80.0)) }
        evaluateCurrentRoadmap()
    }

    fun setIncludePersonalCommitments(enabled: Boolean) {
        _uiState.update { it.copy(includePersonalCommitments = enabled) }
        evaluateCurrentRoadmap()
    }

    fun setKeepRecommendedWorkloadOverride(enabled: Boolean) {
        _uiState.update { it.copy(keepRecommendedWorkloadOverride = enabled) }
    }

    fun setConfirmedOfferingsOnly(enabled: Boolean) {
        _uiState.update { it.copy(confirmedOfferingsOnly = enabled, isRoadmapManuallyAdjusted = false) }
        evaluateCurrentRoadmap()
    }

    fun setFoundationConfidence(area: String, value: Double) {
        _uiState.update { current -> current.copy(foundationConfidence = current.foundationConfidence + (area to value.coerceIn(1.0, 10.0))) }
        evaluateCurrentRoadmap()
    }

    private fun effectiveConfidence(state: MainUiState): Double =
        foundationAreas.map { state.foundationConfidence[it] ?: state.studentConfidence }.average()

    private fun activeAcademicYear(): String {
        val calendar = java.util.Calendar.getInstance()
        val year = calendar.get(java.util.Calendar.YEAR)
        val start = if (calendar.get(java.util.Calendar.MONTH) >= java.util.Calendar.JULY) year else year - 1
        return "$start-${start + 1}"
    }

    fun updateCourseStatus(courseCode: String, newStatus: CourseStatus) {
        viewModelScope.launch {
            val previousStatus = _uiState.value.courseStatusMap[courseCode]
            val previousGrade = _uiState.value.transcriptRecords.firstOrNull { it.courseId == courseCode }?.grade
            val previousGradeFailed = previousGrade?.trim()?.lowercase()?.let { it == "5" || it == "5.0" || it == "5.00" || it == "f" || it.contains("fail") } == true
            repository.updateCourseStatus(courseCode, newStatus)
            val updated = _uiState.value.courseStatusMap.toMutableMap()
            updated[courseCode] = newStatus
            val transcript = repository.getTranscriptRecords()
            _uiState.update {
                it.copy(
                    courseStatusMap = updated,
                    transcriptRecords = transcript,
                    isRoadmapManuallyAdjusted = false
                )
            }

            if (_uiState.value.selectedCourseDetails?.code == courseCode) {
                selectCourseForDetails(_uiState.value.selectedCourseDetails!!)
            }

            evaluateCurrentRoadmap()
            emitNewlyEligiblePrerequisiteSubjects(
                courseCode,
                wasPassed = previousStatus == CourseStatus.COMPLETED && !previousGradeFailed,
                isPassed = newStatus == CourseStatus.COMPLETED && !previousGradeFailed,
                grade = previousGrade,
                term = null
            )
        }
    }

    fun updateCourseTranscript(
        courseCode: String,
        status: CourseStatus,
        grade: String?,
        term: String?
    ) {
        viewModelScope.launch {
            val previous = _uiState.value
            val oldStatus = previous.courseStatusMap[courseCode]
            val oldGrade = previous.transcriptRecords.firstOrNull { it.courseId == courseCode }?.grade
            fun failed(value: String?): Boolean {
                val normalized = value?.trim()?.lowercase().orEmpty()
                return normalized == "5" || normalized == "5.0" || normalized == "5.00" || normalized == "f" || normalized.contains("fail")
            }
            repository.updateCourseTranscript(courseCode, status, grade, term)
            val updated = _uiState.value.courseStatusMap.toMutableMap()
            updated[courseCode] = status
            val transcript = repository.getTranscriptRecords()
            _uiState.update {
                it.copy(
                    courseStatusMap = updated,
                    transcriptRecords = transcript,
                    isRoadmapManuallyAdjusted = false,
                    infoMessage = "Updated record for $courseCode"
                )
            }
            evaluateCurrentRoadmap()
            emitNewlyEligiblePrerequisiteSubjects(
                courseCode,
                wasPassed = oldStatus == CourseStatus.COMPLETED && !failed(oldGrade),
                isPassed = status == CourseStatus.COMPLETED && !failed(grade),
                grade = grade,
                term = term
            )
        }
    }

    fun setCourseDifficulty(courseCode: String, difficulty: Double) {
        val clamped = difficulty.coerceIn(1.0, 10.0)
        viewModelScope.launch {
            repository.setCourseDifficulty(courseCode, clamped)
            val updated = _uiState.value.difficultyMap.toMutableMap()
            updated[courseCode] = clamped
            _uiState.update { it.copy(difficultyMap = updated) }
            evaluateCurrentRoadmap()
        }
    }

    fun selectTargetCourse(courseCode: String?) {
        _uiState.update {
            it.copy(
                selectedTargetCourseCode = courseCode,
                isRoadmapManuallyAdjusted = false
            )
        }
        evaluateCurrentRoadmap()
    }

    fun selectCourseForDetails(course: Course) {
        val engine = graphEngine ?: return
        val resolution = engine.resolvePrerequisites(course.code, _uiState.value.courseStatusMap)
        _uiState.update {
            it.copy(
                selectedCourseDetails = course,
                coursePrerequisiteResolution = resolution
            )
        }
    }

    fun clearSelectedCourseDetails() {
        _uiState.update {
            it.copy(
                selectedCourseDetails = null,
                coursePrerequisiteResolution = null
            )
        }
    }

    fun resetAllProgress() {
        viewModelScope.launch {
            repository.resetAllCourseStatuses()
            val transcript = repository.getTranscriptRecords()
            _uiState.update {
                it.copy(
                    courseStatusMap = emptyMap(),
                    transcriptRecords = transcript,
                    selectedTargetCourseCode = null,
                    isRoadmapManuallyAdjusted = false,
                    infoMessage = "Reset all course progress"
                )
            }
            evaluateCurrentRoadmap()
        }
    }

    fun markAllYearCourses(yearLevel: Int, status: CourseStatus) {
        viewModelScope.launch {
            val before = _uiState.value
            val targetCourses = _uiState.value.courses.filter {
                when (it.curriculumTerm) {
                    SemesterTerm.YEAR1_SEM1, SemesterTerm.YEAR1_SEM2 -> yearLevel == 1
                    SemesterTerm.YEAR2_SEM1, SemesterTerm.YEAR2_SEM2 -> yearLevel == 2
                    SemesterTerm.YEAR3_SEM1, SemesterTerm.YEAR3_SEM2, SemesterTerm.YEAR3_SUMMER -> yearLevel == 3
                    SemesterTerm.YEAR4_SEM1, SemesterTerm.YEAR4_SEM2 -> yearLevel == 4
                }
            }
            val map = _uiState.value.courseStatusMap.toMutableMap()
            targetCourses.forEach { map[it.code] = status }
            repository.setCourseStatusesBatch(map)
            val transcript = repository.getTranscriptRecords()
            _uiState.update {
                it.copy(
                    courseStatusMap = map,
                    transcriptRecords = transcript,
                    isRoadmapManuallyAdjusted = false
                )
            }
            evaluateCurrentRoadmap()
            targetCourses.forEach { course ->
                val oldGrade = before.transcriptRecords.firstOrNull { it.courseId == course.code }?.grade
                val normalized = oldGrade?.trim()?.lowercase().orEmpty()
                val failed = normalized == "5" || normalized == "5.0" || normalized == "5.00" || normalized == "f" || normalized.contains("fail")
                emitNewlyEligiblePrerequisiteSubjects(
                    course.code,
                    wasPassed = before.courseStatusMap[course.code] == CourseStatus.COMPLETED && !failed,
                    isPassed = status == CourseStatus.COMPLETED && !failed,
                    grade = oldGrade,
                    term = "batch-year-$yearLevel"
                )
            }
        }
    }

    fun generateRoadmap() {
        _uiState.update { it.copy(isRoadmapManuallyAdjusted = false) }
        evaluateCurrentRoadmap()
    }

    fun getValidPlacements(courseCode: String): List<MoveCheck> {
        val roadmap = _uiState.value.currentRoadmap ?: return emptyList()
        val editor = planEditor ?: return emptyList()
        return editor.validPlacements(roadmap, courseCode, planningCourseStatuses(_uiState.value))
    }

    private fun planningCourseStatuses(state: MainUiState): Map<String, CourseStatus> {
        val failed = state.transcriptRecords.filter { record ->
            val grade = record.grade?.trim()?.lowercase().orEmpty()
            grade == "5" || grade == "5.0" || grade == "5.00" || grade == "f" || grade.contains("fail")
        }.map { it.courseId }.toSet()
        return state.courseStatusMap.mapValues { (code, status) ->
            if (status == CourseStatus.COMPLETED && code in failed) CourseStatus.NOT_TAKEN else status
        }
    }

    fun moveCourseInRoadmap(courseCode: String, targetTermIndex: Int): Boolean {
        val roadmap = _uiState.value.currentRoadmap ?: return false
        val editor = planEditor ?: return false
        val result = editor.moveCourse(
            roadmap = roadmap,
            courseCode = courseCode,
            toSemesterIndex = targetTermIndex,
            studentStatusMap = planningCourseStatuses(_uiState.value),
            studentConfidence = effectiveConfidence(_uiState.value),
            availableStudyHours = _uiState.value.availableStudyHours,
            commitmentHours = if (_uiState.value.includePersonalCommitments) _uiState.value.commitmentHours else 0.0
        )
        if (result.check.allowed) {
            _uiState.update {
                it.copy(
                    currentRoadmap = result.roadmap,
                    isRoadmapManuallyAdjusted = true,
                    infoMessage = "Moved $courseCode to Term $targetTermIndex"
                )
            }
            checkProposedWorkload(result.roadmap, targetTermIndex)
            return true
        } else {
            val err = result.check.violations.joinToString(", ")
            _uiState.update { it.copy(errorMessage = "Cannot move $courseCode: $err") }
            return false
        }
    }

    fun refreshAcademicPlanVersions() {
        viewModelScope.launch {
            val studentId = _uiState.value.loggedInStudentId ?: _uiState.value.student?.studentId ?: "student_default"
            _uiState.update { it.copy(savedAcademicPlans = repository.getAcademicPlanVersions(studentId)) }
        }
    }

    fun saveCurrentPlanVersion(name: String, description: String, makeActive: Boolean = false) {
        val state = _uiState.value
        val roadmap = state.currentRoadmap ?: state.smartPlannerResult?.getPlan(state.selectedPlanType)?.roadmap
        if (roadmap == null) {
            _uiState.update { it.copy(errorMessage = "Generate or open an academic plan before saving a version.") }
            return
        }
        val studentId = state.loggedInStudentId ?: state.student?.studentId ?: "student_default"
        val matchesGenerated = state.smartPlannerResult?.getPlan(state.selectedPlanType)?.roadmap == roadmap
        val projection = if (matchesGenerated) state.smartPlannerResult!!.getPlan(state.selectedPlanType).estimatedGraduationDate
        else "Tentative · ${roadmap.totalTerms} planned semesters; regenerate after reviewing this alternative."
        viewModelScope.launch {
            val id = repository.saveAcademicPlanVersion(
                studentId = studentId,
                planName = name.trim(),
                description = description.trim(),
                roadmap = roadmap,
                planType = state.selectedPlanType.name,
                estimatedGraduationDate = projection,
                targetCourseId = state.selectedTargetCourseCode,
                setActive = makeActive
            )
            _uiState.update {
                it.copy(
                    savedAcademicPlans = repository.getAcademicPlanVersions(studentId),
                    loadedPlanVersionId = id,
                    isRoadmapManuallyAdjusted = true,
                    infoMessage = "Saved '${name.trim()}' as a separate plan version. Previous versions are unchanged."
                )
            }
        }
    }

    fun duplicateAcademicPlanVersion(planId: Long, name: String, description: String, makeActive: Boolean = false) {
        val state = _uiState.value
        val studentId = state.loggedInStudentId ?: state.student?.studentId ?: "student_default"
        viewModelScope.launch {
            val duplicatedId = repository.duplicateAcademicPlan(studentId, planId, name.trim(), description.trim())
            if (duplicatedId == null) {
                _uiState.update { it.copy(errorMessage = "The selected plan is unavailable for this student.") }
                return@launch
            }
            if (makeActive) repository.setActiveAcademicPlan(studentId, duplicatedId)
            _uiState.update {
                it.copy(
                    savedAcademicPlans = repository.getAcademicPlanVersions(studentId),
                    infoMessage = "Created an independent copy of the selected plan."
                )
            }
            if (makeActive) loadAcademicPlanVersion(duplicatedId)
        }
    }

    fun renameAcademicPlanVersion(planId: Long, name: String, description: String) {
        val studentId = _uiState.value.loggedInStudentId ?: _uiState.value.student?.studentId ?: "student_default"
        viewModelScope.launch {
            if (!repository.renameAcademicPlan(studentId, planId, name.trim(), description.trim())) return@launch
            _uiState.update { it.copy(savedAcademicPlans = repository.getAcademicPlanVersions(studentId), infoMessage = "Plan details updated.") }
        }
    }

    fun archiveAcademicPlanVersion(planId: Long) {
        val studentId = _uiState.value.loggedInStudentId ?: _uiState.value.student?.studentId ?: "student_default"
        viewModelScope.launch {
            if (repository.archiveAcademicPlanVersion(studentId, planId)) {
                _uiState.update { it.copy(savedAcademicPlans = repository.getAcademicPlanVersions(studentId), infoMessage = "Plan archived.") }
            }
        }
    }

    fun deleteAcademicPlanVersion(planId: Long) {
        val studentId = _uiState.value.loggedInStudentId ?: _uiState.value.student?.studentId ?: "student_default"
        viewModelScope.launch {
            repository.deleteAcademicPlanVersion(studentId, planId)
            val versions = repository.getAcademicPlanVersions(studentId)
            val deletedLoaded = _uiState.value.loadedPlanVersionId == planId
            _uiState.update { it.copy(savedAcademicPlans = versions, loadedPlanVersionId = if (deletedLoaded) null else it.loadedPlanVersionId, infoMessage = "Plan version deleted.") }
            if (deletedLoaded) versions.firstOrNull { it.plan.isActive }?.let { loadAcademicPlanVersion(it.plan.planId) }
        }
    }

    fun activateAcademicPlanVersion(planId: Long) {
        val studentId = _uiState.value.loggedInStudentId ?: _uiState.value.student?.studentId ?: "student_default"
        viewModelScope.launch {
            if (!repository.setActiveAcademicPlan(studentId, planId)) return@launch
            _uiState.update { it.copy(savedAcademicPlans = repository.getAcademicPlanVersions(studentId)) }
            loadAcademicPlanVersion(planId)
        }
    }

    fun loadAcademicPlanVersion(planId: Long): Boolean {
        val state = _uiState.value
        val stored = state.savedAcademicPlans.firstOrNull { it.plan.planId == planId } ?: return false
        val missingFromCatalog = stored.courses.map { it.courseId }.distinct().filter { code -> state.courses.none { it.code == code } }
        if (missingFromCatalog.isNotEmpty()) {
            _uiState.update { it.copy(errorMessage = "This plan includes subjects no longer in the current catalog: ${missingFromCatalog.joinToString()}. Review it in Plan Versions before editing.") }
            return false
        }
        val detailsByTerm = stored.courses.groupBy { it.semesterNumber }.toSortedMap()
        val termIndexByCourse = stored.courses.associate { it.courseId to it.semesterNumber }
        val failedCodes = state.transcriptRecords.filter { record ->
            val grade = record.grade?.trim()?.lowercase().orEmpty()
            grade == "5" || grade == "5.0" || grade == "5.00" || grade == "f" || grade.contains("fail")
        }.map { it.courseId }.toSet()
        val missingPrerequisites = mutableListOf<String>()
        val semesters = detailsByTerm.map { (termNumber, details) ->
            val plannedCourses = details.distinctBy { it.courseId }.map { detail ->
                val catalogCourse = state.courses.first { it.code == detail.courseId }
                val course = catalogCourse.copy(
                    title = detail.courseTitleSnapshot.ifBlank { catalogCourse.title },
                    totalUnits = detail.unitsSnapshot.takeIf { it > 0 } ?: catalogCourse.totalUnits
                )
                catalogCourse.prerequisites.forEach { prerequisite ->
                    if ((state.courseStatusMap[prerequisite] != CourseStatus.COMPLETED || prerequisite in failedCodes) && (termIndexByCourse[prerequisite] ?: Int.MAX_VALUE) >= termNumber) {
                        missingPrerequisites += "$prerequisite before ${course.code}"
                    }
                }
                PlannedCourse(
                    course = course,
                    recommendationReason = detail.recommendationReason,
                    estimatedDifficulty = detail.estimatedDifficulty,
                    offeringStatus = detail.offeringStatus?.let { runCatching { OfferingStatus.valueOf(it) }.getOrNull() },
                    offeringConfirmed = detail.offeringConfirmed,
                    offeringNote = if (detail.offeringConfirmed) "Confirmed when this version was saved." else "Offering may require confirmation.",
                    offeringAcademicYear = detail.offeringAcademicYear,
                    offeringSemester = detail.offeringSemester
                )
            }
            val units = plannedCourses.sumOf { it.course.totalUnits }
            val stress = fuzzyEngine.evaluateDetailed(
                effectiveConfidence(state), plannedCourses.map { it.estimatedDifficulty }.average().takeIf { !it.isNaN() } ?: 5.0, units,
                difficultSubjects = plannedCourses.count { it.estimatedDifficulty >= 7.0 },
                moderateSubjects = plannedCourses.count { it.estimatedDifficulty in 4.0..6.99 },
                easySubjects = plannedCourses.count { it.estimatedDifficulty < 4.0 },
                availableStudyHours = state.availableStudyHours,
                commitmentHours = if (state.includePersonalCommitments) state.commitmentHours else 0.0
            )
            PlannedSemester(termNumber, details.firstOrNull()?.termTitle?.ifBlank { "Saved Term $termNumber" } ?: "Saved Term $termNumber", plannedCourses, units, stress, "Restored from saved plan version.")
        }
        val roadmap = AcademicRoadmap(
            targetCourseCode = stored.plan.targetCourseId,
            semesters = semesters,
            totalRemainingCredits = semesters.sumOf { it.totalCredits },
            totalTerms = semesters.size,
            isGoalSatisfiable = stored.plan.roadmapSatisfiable && missingPrerequisites.isEmpty(),
            statusSummary = if (missingPrerequisites.isEmpty()) "Loaded saved plan version ${stored.plan.planName}." else "Saved plan has prerequisite conflicts requiring review.",
            unmetPrerequisites = missingPrerequisites.distinct()
        )
        _uiState.update {
            it.copy(currentRoadmap = roadmap, isRoadmapManuallyAdjusted = true, loadedPlanVersionId = planId, selectedPlanType = runCatching { PlanType.valueOf(stored.plan.planType) }.getOrDefault(it.selectedPlanType), infoMessage = "Loaded '${stored.plan.planName}' for review. Saving edits creates a new version.")
        }
        return true
    }

    /** Add a curriculum subject to the student's editable proposed roadmap after prerequisite checks. */
    fun addCourseToProposedSchedule(courseCode: String): Boolean {
        val state = _uiState.value
        val course = state.courses.firstOrNull { it.code == courseCode } ?: return false
        val failedCodes = state.transcriptRecords.filter { record ->
            val grade = record.grade?.trim()?.lowercase().orEmpty()
            grade == "5" || grade == "5.0" || grade == "5.00" || grade == "f" || grade.contains("fail")
        }.map { it.courseId }.toSet()
        if ((state.courseStatusMap[courseCode] == CourseStatus.COMPLETED && courseCode !in failedCodes) || state.courseStatusMap[courseCode] == CourseStatus.IN_PROGRESS) {
            _uiState.update { it.copy(errorMessage = "$courseCode is already completed or in progress and cannot be added again.") }
            return false
        }
        val missing = course.prerequisites.filter { state.courseStatusMap[it] != CourseStatus.COMPLETED || it in failedCodes }
        if (missing.isNotEmpty()) {
            _uiState.update { it.copy(errorMessage = "Cannot add $courseCode yet. Complete prerequisites first: ${missing.joinToString()}.") }
            return false
        }
        val roadmap = state.currentRoadmap ?: state.smartPlannerResult?.getPlan(state.selectedPlanType)?.roadmap
        if (roadmap == null) {
            _uiState.update { it.copy(errorMessage = "Generate a semester plan before adding subjects to the proposed schedule.") }
            return false
        }
        if (roadmap.semesters.any { term -> term.courses.any { it.course.code == courseCode } }) {
            _uiState.update { it.copy(currentRoadmap = roadmap, infoMessage = "$courseCode is already included in your proposed schedule.") }
            return true
        }

        val destinationIndex = (1..roadmap.semesters.size + 1).firstOrNull { termIndex ->
            course.prerequisites.all { prereq ->
                state.courseStatusMap[prereq] == CourseStatus.COMPLETED ||
                    roadmap.semesters.any { sem -> sem.semesterIndex < termIndex && sem.courses.any { it.course.code == prereq } }
            }
        } ?: run {
            _uiState.update { it.copy(errorMessage = "Prerequisites for $courseCode are not satisfied or scheduled before it.") }
            return false
        }
        val existingTerm = roadmap.semesters.firstOrNull { it.semesterIndex == destinationIndex }
        val contextCourse = existingTerm?.courses?.firstOrNull { it.offeringAcademicYear != null && it.offeringSemester != null }
        val offering = contextCourse?.let { planned ->
            state.courseOfferings.firstOrNull { record -> record.courseCode == courseCode && record.academicYear == planned.offeringAcademicYear && record.semester.equals(planned.offeringSemester, true) }
        }
        val diff = state.difficultyMap[courseCode] ?: course.defaultDifficulty
        val planned = PlannedCourse(
            course = course,
            recommendationReason = "Added by student from Subject Comparison; prerequisites checked.",
            estimatedDifficulty = diff,
            offeringStatus = offering?.status ?: OfferingStatus.UNCONFIRMED,
            offeringConfirmed = offering?.status == OfferingStatus.SCHEDULED,
            offeringNote = offering?.remarks ?: "No confirmed offering was found for this planned term.",
            offeringAcademicYear = contextCourse?.offeringAcademicYear,
            offeringSemester = contextCourse?.offeringSemester
        )
        val termBuckets = roadmap.semesters.map { it.courses.toMutableList() }.toMutableList()
        if (destinationIndex > termBuckets.size) termBuckets.add(mutableListOf())
        termBuckets[destinationIndex - 1].add(planned)
        val rebuilt = termBuckets.mapIndexed { index, plannedCourses ->
            val units = plannedCourses.sumOf { it.course.totalUnits }
            val stress = fuzzyEngine.evaluateDetailed(
                effectiveConfidence(state), plannedCourses.map { it.estimatedDifficulty }.average().takeIf { !it.isNaN() } ?: 5.0, units,
                difficultSubjects = plannedCourses.count { it.estimatedDifficulty >= 7.0 },
                moderateSubjects = plannedCourses.count { it.estimatedDifficulty in 4.0..6.99 },
                easySubjects = plannedCourses.count { it.estimatedDifficulty < 4.0 },
                availableStudyHours = state.availableStudyHours,
                commitmentHours = if (state.includePersonalCommitments) state.commitmentHours else 0.0
            )
            PlannedSemester(index + 1, "Recommended Term ${index + 1}", plannedCourses, units, stress, "Proposed schedule including ${plannedCourses.size} subjects and $units units.")
        }
        val updated = roadmap.copy(
            semesters = rebuilt,
            totalTerms = rebuilt.size,
            totalRemainingCredits = rebuilt.sumOf { it.totalCredits },
            statusSummary = "Proposed schedule updated with $courseCode. Verify offering details before enrollment."
        )
        _uiState.update { it.copy(currentRoadmap = updated, isRoadmapManuallyAdjusted = true, infoMessage = "$courseCode added to Term $destinationIndex of your proposed schedule. Offering: ${offering?.status?.displayName ?: "unconfirmed"}.") }
        checkProposedWorkload(updated, destinationIndex)
        return true
    }

    /**
     * Finalize and seal the current plan into an encrypted envelope string.
     */
    fun finalizeAndExportPlan(passphrase: String): Result<String> {
        val roadmap = _uiState.value.currentRoadmap
            ?: return Result.failure(IllegalStateException("No current roadmap to share."))
        if (passphrase.length < SecureEnvelope.MIN_PASSPHRASE_LENGTH) {
            return Result.failure(IllegalArgumentException("Passphrase must be at least ${SecureEnvelope.MIN_PASSPHRASE_LENGTH} characters."))
        }
        val student = _uiState.value.student
        val plan = SharedPlanMapper.fromRoadmap(
            planId = "plan_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}",
            roadmap = roadmap,
            studentName = student?.studentName ?: "Fisheries Scholar",
            degreeProgram = student?.degreeProgram ?: "BS Fisheries",
            curriculumVersion = student?.curriculumVersion ?: "AY 2025-2026",
            confidence = _uiState.value.studentConfidence,
            completedCourseCodes = _uiState.value.courseStatusMap.filterValues { it == CourseStatus.COMPLETED }.keys.toList(),
            manuallyAdjusted = _uiState.value.isRoadmapManuallyAdjusted,
            now = System.currentTimeMillis()
        )

        return try {
            val plain = json.encodeToString(SharedPlan.serializer(), plan)
            val sealed = SecureEnvelope.seal(plain, passphrase.toCharArray(), EnvelopeKind.PLAN)
            viewModelScope.launch {
                repository.saveSharedPlan(plan)
            }
            _uiState.update { it.copy(infoMessage = "Plan finalized & encrypted successfully!") }
            Result.success(sealed)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // =========================================================================
    // ACCESS CONTROL: Hidden 5-Click Logo Trigger & Role-Based Admin Authentication
    // =========================================================================

    fun isAuthorizedAdminSession(): Boolean {
        val current = _uiState.value
        return current.isAdminAuthenticated && repository.verifyAdminSession(current.adminSessionToken)
    }

    /**
     * Invoked silently when the user clicks the system logo.
     * Triggers the Admin Login page only after 5 consecutive clicks where no gap exceeds 2 seconds.
     * Shows zero visual feedback, messages, or counters during clicks 1..4.
     */
    fun onLogoClicked() {
        logoTapResetJob?.cancel()
        val triggered = logoTapTracker.recordTap(System.currentTimeMillis())
        if (triggered) {
            openAdminLoginScreen()
        } else {
            logoTapResetJob = viewModelScope.launch {
                delay(logoTapTracker.timeoutMs)
                logoTapTracker.reset()
            }
        }
    }

    fun openAdminLoginScreen() {
        logoTapResetJob?.cancel()
        logoTapTracker.reset()
        _uiState.update { current ->
            current.copy(
                loginState = current.loginState.copy(
                    showAdminLoginScreen = true,
                    adminIdentifier = "",
                    adminPassword = "",
                    isAdminPasswordVisible = false,
                    isAdminSubmitting = false,
                    adminIdentifierError = null,
                    adminPasswordError = null,
                    adminGeneralError = null
                )
            )
        }
    }

    fun closeAdminLoginScreen() {
        logoTapResetJob?.cancel()
        logoTapTracker.reset()
        _uiState.update { current ->
            current.copy(
                loginState = current.loginState.copy(
                    showAdminLoginScreen = false,
                    adminIdentifier = "",
                    adminPassword = "",
                    isAdminPasswordVisible = false,
                    isAdminSubmitting = false,
                    adminIdentifierError = null,
                    adminPasswordError = null,
                    adminGeneralError = null
                )
            )
        }
    }

    fun onAdminLoginIdentifierChange(value: String) {
        _uiState.update { current ->
            current.copy(
                loginState = current.loginState.copy(
                    adminIdentifier = value,
                    adminIdentifierError = null,
                    adminGeneralError = null
                )
            )
        }
    }

    fun onAdminLoginPasswordChange(value: String) {
        _uiState.update { current ->
            current.copy(
                loginState = current.loginState.copy(
                    adminPassword = value,
                    adminPasswordError = null,
                    adminGeneralError = null
                )
            )
        }
    }

    fun toggleAdminPasswordVisibility() {
        _uiState.update { current ->
            current.copy(
                loginState = current.loginState.copy(
                    isAdminPasswordVisible = !current.loginState.isAdminPasswordVisible
                )
            )
        }
    }

    fun loginAdmin(onSuccess: () -> Unit = {}) {
        val currentState = _uiState.value
        val loginState = currentState.loginState
        if (loginState.isAdminSubmitting) return

        val identifier = loginState.adminIdentifier.trim()
        val password = loginState.adminPassword.trim()

        var hasError = false
        var idError: String? = null
        var passError: String? = null

        if (identifier.isBlank()) {
            idError = "Administrator username or email is required."
            hasError = true
        }
        if (password.isBlank()) {
            passError = "Password is required."
            hasError = true
        }

        if (hasError) {
            _uiState.update { current ->
                current.copy(
                    loginState = current.loginState.copy(
                        adminIdentifierError = idError,
                        adminPasswordError = passError,
                        adminGeneralError = null
                    )
                )
            }
            return
        }

        _uiState.update { current ->
            current.copy(
                loginState = current.loginState.copy(
                    isAdminSubmitting = true,
                    adminIdentifierError = null,
                    adminPasswordError = null,
                    adminGeneralError = null
                )
            )
        }

        viewModelScope.launch {
            val result = repository.authenticateAdmin(identifier, password)
            result.fold(
                onSuccess = { (adminAccount, sessionToken) ->
                    _uiState.update { current ->
                        current.copy(
                            isAuthenticated = true,
                            isAdminAuthenticated = true,
                            adminSessionToken = sessionToken,
                            currentRole = UserRole.ADMIN,
                            infoMessage = "Welcome, ${adminAccount.studentName}!",
                            loginState = current.loginState.copy(
                                showAdminLoginScreen = false,
                                isAdminSubmitting = false,
                                adminIdentifier = "",
                                adminPassword = "",
                                isAdminPasswordVisible = false,
                                adminIdentifierError = null,
                                adminPasswordError = null,
                                adminGeneralError = null
                            )
                        )
                    }
                    validateCurriculum()
                    onSuccess()
                },
                onFailure = { error ->
                    _uiState.update { current ->
                        current.copy(
                            loginState = current.loginState.copy(
                                isAdminSubmitting = false,
                                adminGeneralError = error.message ?: "Admin authentication failed."
                            )
                        )
                    }
                }
            )
        }
    }

    fun exitAdminMode() {
        repository.clearAdminSession()
        _uiState.update { current ->
            val hasStudentSession = !current.loggedInStudentId.isNullOrBlank()
            current.copy(
                isAuthenticated = hasStudentSession,
                isAdminAuthenticated = false,
                adminSessionToken = null,
                currentRole = UserRole.STUDENT,
                infoMessage = if (hasStudentSession) "Exited Admin Portal." else "Signed out of Admin Portal."
            )
        }
    }

    // =========================================================================
    // ADMIN: Prepare Curriculum, Validate Cycles, Fix Cycle Errors, Publish Data
    // =========================================================================

    fun validateCurriculum() {
        val courses = _uiState.value.courses
        val curriculum = CurriculumData(
            degreeProgram = _uiState.value.student?.degreeProgram ?: "BS Fisheries",
            institution = "Mindanao State University at Naawan",
            effectiveAY = _uiState.value.student?.curriculumVersion ?: "AY 2025-2026",
            totalUnits = courses.sumOf { it.totalUnits },
            courses = courses
        )
        val report = CatalogValidator.validate(curriculum)
        _uiState.update { it.copy(catalogValidationReport = report) }
    }

    fun applyCatalogFix(fix: CatalogFix) {
        if (!isAuthorizedAdminSession() || _uiState.value.currentRole != UserRole.ADMIN) return
        viewModelScope.launch {
            val cur = repository.getCurriculumData()
            val fixed = CatalogValidator.applyFix(cur, fix)
            repository.replaceCurriculum(fixed)
            refreshCurriculumAndEngines()
            _uiState.update { it.copy(infoMessage = "Fix applied: ${fix.label}") }
        }
    }

    fun startEditingCourse(course: Course?) {
        if (course != null && (!isAuthorizedAdminSession() || _uiState.value.currentRole != UserRole.ADMIN)) return
        _uiState.update { it.copy(courseBeingEdited = course) }
    }

    fun saveEditedCourse(course: Course) {
        if (!isAuthorizedAdminSession() || _uiState.value.currentRole != UserRole.ADMIN) return
        viewModelScope.launch {
            val before = _uiState.value
            val oldCourse = before.courses.firstOrNull { it.code == course.code }
            val plannedCodes = (before.currentRoadmap ?: before.smartPlannerResult?.getPlan(before.selectedPlanType)?.roadmap)
                ?.semesters.orEmpty().flatMap { it.courses }.map { it.course.code }.toSet()
            val affectsPlan = course.code in plannedCodes || plannedCodes.any { code -> before.courses.firstOrNull { it.code == code }?.prerequisites?.contains(course.code) == true }
            repository.saveCourse(course)
            if (oldCourse != null && oldCourse != course && affectsPlan) {
                val changed = buildList {
                    if (oldCourse.totalUnits != course.totalUnits) add("unit value")
                    if (oldCourse.prerequisites != course.prerequisites) add("prerequisites")
                    if (oldCourse.title != course.title) add("subject title")
                    if (oldCourse.curriculumTerm != course.curriculumTerm) add("curriculum term")
                }.ifEmpty { listOf("curriculum record") }
                _uiState.update { it.copy(isRoadmapManuallyAdjusted = true) }
                addAcademicAlert("CURRICULUM_UPDATE", "Curriculum change may affect your plan", "The official curriculum record for $course was updated (${changed.joinToString()}). Your proposed schedule was preserved for review; recalculate only after checking the changes.", course.code, source = "OFFICIAL", dedupeKey = "curriculum:${course.code}:${course.totalUnits}:${course.prerequisites.joinToString()}:${course.curriculumTerm.name}")
                addAcademicAlert("ACADEMIC_PLAN_UPDATE", "Review your proposed plan", "A curriculum update affects ${course.code}. Check impacted terms and requirements before regenerating.", course.code, source = "AUTOMATIC", dedupeKey = "curriculum-plan:${course.code}:${course.prerequisites.joinToString()}:${course.totalUnits}")
            }
            refreshCurriculumAndEngines()
            _uiState.update { it.copy(courseBeingEdited = null, infoMessage = "Saved course ${course.code}") }
        }
    }

    fun deleteCourse(courseCode: String) {
        if (!isAuthorizedAdminSession() || _uiState.value.currentRole != UserRole.ADMIN) return
        viewModelScope.launch {
            val before = _uiState.value
            val plannedCodes = (before.currentRoadmap ?: before.smartPlannerResult?.getPlan(before.selectedPlanType)?.roadmap)
                ?.semesters.orEmpty().flatMap { it.courses }.map { it.course.code }.toSet()
            val affectsPlan = courseCode in plannedCodes || plannedCodes.any { code -> before.courses.firstOrNull { it.code == code }?.prerequisites?.contains(courseCode) == true }
            repository.deleteCourse(courseCode)
            if (affectsPlan) {
                _uiState.update { it.copy(isRoadmapManuallyAdjusted = true) }
                addAcademicAlert("CURRICULUM_UPDATE", "Curriculum subject removed", "The official curriculum record for $courseCode was removed. Your proposed schedule was preserved for review; check dependent prerequisites and recalculate after verifying the update.", courseCode, source = "OFFICIAL", dedupeKey = "curriculum-removed:$courseCode:${System.currentTimeMillis()}")
                addAcademicAlert("ACADEMIC_PLAN_UPDATE", "Review your academic plan", "$courseCode was removed from the local curriculum records and may affect planned subjects. Review the roadmap before applying changes.", courseCode, dedupeKey = "curriculum-plan-removed:$courseCode:${System.currentTimeMillis()}")
            }
            refreshCurriculumAndEngines()
            _uiState.update { it.copy(infoMessage = "Deleted course $courseCode") }
        }
    }

    fun publishCatalog(passphrase: String, publisherName: String): Result<String> {
        if (!isAuthorizedAdminSession() || _uiState.value.currentRole != UserRole.ADMIN) {
            return Result.failure(SecurityException("Only authenticated administrators can publish catalogs."))
        }
        if (passphrase.length < SecureEnvelope.MIN_PASSPHRASE_LENGTH) {
            return Result.failure(IllegalArgumentException("Passphrase must be at least ${SecureEnvelope.MIN_PASSPHRASE_LENGTH} characters."))
        }
        val report = _uiState.value.catalogValidationReport
        if (report != null && !report.isPublishable) {
            return Result.failure(IllegalStateException("Cannot publish catalog: unresolved cycle errors exist."))
        }

        return try {
            val courses = _uiState.value.courses
            val cur = CurriculumData(
                degreeProgram = _uiState.value.student?.degreeProgram ?: "BS Fisheries",
                institution = "Mindanao State University at Naawan",
                effectiveAY = _uiState.value.student?.curriculumVersion ?: "AY 2025-2026",
                totalUnits = courses.sumOf { it.totalUnits },
                courses = courses
            )
            val pkg = CatalogPackage(
                catalogVersion = 1,
                publishedAt = System.currentTimeMillis(),
                publishedBy = publisherName.ifBlank { "Curriculum Administrator" },
                curriculum = cur
            )
            val plain = json.encodeToString(CatalogPackage.serializer(), pkg)
            val sealed = SecureEnvelope.seal(plain, passphrase.toCharArray(), EnvelopeKind.CATALOG)
            _uiState.update { it.copy(infoMessage = "Curriculum published & sealed successfully!") }
            Result.success(sealed)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun importCatalogPackage(envelopeText: String, passphrase: String): Result<Unit> {
        return try {
            val plain = SecureEnvelope.open(envelopeText, passphrase.toCharArray(), EnvelopeKind.CATALOG)
            val pkg = json.decodeFromString(CatalogPackage.serializer(), plain)
            val report = CatalogValidator.validate(pkg.curriculum)
            if (!report.isPublishable) {
                return Result.failure(IllegalStateException("Imported catalog has unresolved cycle errors."))
            }
            viewModelScope.launch {
                val before = _uiState.value
                val beforeByCode = before.courses.associateBy { it.code }
                val afterByCode = pkg.curriculum.courses.associateBy { it.code }
                val changedCodes = (beforeByCode.keys + afterByCode.keys).filter { beforeByCode[it] != afterByCode[it] }.toSet()
                val plannedCodes = (before.currentRoadmap ?: before.smartPlannerResult?.getPlan(before.selectedPlanType)?.roadmap)
                    ?.semesters.orEmpty().flatMap { it.courses }.map { it.course.code }.toSet()
                val affected = changedCodes.filter { code ->
                    code in plannedCodes || plannedCodes.any { plannedCode -> beforeByCode[plannedCode]?.prerequisites?.contains(code) == true || afterByCode[plannedCode]?.prerequisites?.contains(code) == true }
                }
                repository.replaceCurriculum(pkg.curriculum)
                if (affected.isNotEmpty()) {
                    _uiState.update { it.copy(isRoadmapManuallyAdjusted = true) }
                    val changes = affected.joinToString()
                    addAcademicAlert("CURRICULUM_UPDATE", "Official curriculum update affects your plan", "Imported curriculum changes affect planned subjects or their prerequisite paths: $changes. Your proposed schedule was preserved; review the changes before recalculating.", source = "OFFICIAL", dedupeKey = "curriculum-import:${pkg.curriculum.effectiveAY}:${affected.sorted().joinToString()}")
                    addAcademicAlert("ACADEMIC_PLAN_UPDATE", "Recheck graduation planning", "The imported curriculum differs for ${affected.size} subject(s) that touch your proposed plan. Review impacted terms before generating a replacement schedule.", source = "AUTOMATIC", dedupeKey = "curriculum-import-plan:${pkg.curriculum.effectiveAY}:${affected.sorted().joinToString()}")
                }
                refreshCurriculumAndEngines()
                _uiState.update { it.copy(infoMessage = "Curriculum imported successfully (${pkg.curriculum.courses.size} courses).") }
            }
            Result.success(Unit)
        } catch (e: Exception) {
            _uiState.update { it.copy(errorMessage = "Failed to import catalog: ${e.localizedMessage}") }
            Result.failure(e)
        }
    }

    private suspend fun refreshCurriculumAndEngines() {
        val courses = repository.getAllCoursesWithPrerequisites()
        val statuses = repository.getCourseStatuses()
        val difficulties = repository.getCourseDifficulties()
        val offerings = repository.getCurrentCourseOfferings()
        val offeringHistory = repository.getCourseOfferingHistory()

        val engine = PrerequisiteGraphEngine(courses)
        graphEngine = engine
        planner = AcademicRoadmapPlanner(engine, fuzzyEngine)
        planEditor = PlanEditor(engine, fuzzyEngine)
        smartPlannerEngine = SmartSemesterPlannerEngine(engine, fuzzyEngine)

        _uiState.update {
            it.copy(
                courses = courses,
                courseStatusMap = statuses,
                difficultyMap = difficulties,
                courseOfferings = offerings,
                courseOfferingHistory = offeringHistory
            )
        }
        evaluateCurrentRoadmap()
        validateCurriculum()
    }

    fun saveCourseOffering(courseCode: String, academicYear: String, semester: String, status: OfferingStatus, remarks: String) {
        val state = _uiState.value
        if (!isAuthorizedAdminSession() || state.currentRole != UserRole.ADMIN) {
            _uiState.update { it.copy(errorMessage = "Only academic administrators can update official course offerings.") }
            return
        }
        val prior = state.courseOfferings.filter { it.courseCode == courseCode && it.academicYear == academicYear }.maxByOrNull { it.lastUpdated }
        val isPlanned = (state.currentRoadmap ?: state.smartPlannerResult?.getPlan(state.selectedPlanType)?.roadmap)
            ?.semesters?.any { term -> term.courses.any { it.course.code == courseCode } } == true
        val offeringChanged = prior == null || prior.status != status || prior.semester != semester || prior.academicYear != academicYear
        viewModelScope.launch {
            repository.saveCourseOffering(
                courseCode, academicYear, semester, status, remarks,
                updatedBy = "${state.student?.studentId ?: "Admin"} (administrator)"
            ).fold(
                onSuccess = {
                    val current = repository.getCurrentCourseOfferings()
                    val history = repository.getCourseOfferingHistory()
                    val affectedStudents = if (isPlanned) (repository.getStudentsWithSavedPlansContaining(courseCode) + listOfNotNull(state.student?.studentId)).distinct() else emptyList()
                    _uiState.update { it.copy(courseOfferings = current, courseOfferingHistory = history, isRoadmapManuallyAdjusted = it.isRoadmapManuallyAdjusted || (isPlanned && offeringChanged), infoMessage = "Offering record saved. Review the notification center and your proposed plan before applying changes.") }
                    if (isPlanned) {
                        val moved = prior != null && (prior.semester != semester || prior.academicYear != academicYear)
                        val changed = offeringChanged
                        if (changed) {
                            val category = when {
                                status == OfferingStatus.UNAVAILABLE -> "SUBJECT_UNAVAILABILITY"
                                moved -> "SUBJECT_OFFERING_CHANGE"
                                else -> "ACADEMIC_PLAN_UPDATE"
                            }
                            val description = when (category) {
                                "SUBJECT_UNAVAILABILITY" -> "$courseCode is now recorded as unavailable for $academicYear $semester. Your proposed plan may be affected; review alternative schedules."
                                "SUBJECT_OFFERING_CHANGE" -> "$courseCode's offering period changed from ${prior?.academicYear} ${prior?.semester} to $academicYear $semester. Review the affected term in your proposed plan."
                                else -> "$courseCode now has an updated official offering record for $academicYear $semester (${status.displayName}). Review whether your proposed plan needs recalculation."
                            }
                            affectedStudents.forEach { recipient ->
                                addAcademicAlert(category, "Planned subject offering updated", description, courseCode, source = "OFFICIAL", dedupeKey = "offering:$courseCode:${academicYear}:$semester:${status.name}:${prior?.semester.orEmpty()}", recipientStudentId = recipient)
                                addAcademicAlert("ACADEMIC_PLAN_UPDATE", "Review your academic plan", "Verified offering information for planned subject $courseCode changed. Your proposed schedule was preserved; review the affected term before recalculating.", courseCode, source = "AUTOMATIC", dedupeKey = "plan-offering:$courseCode:${academicYear}:$semester:${status.name}", recipientStudentId = recipient)
                            }
                        }
                    }
                    evaluateCurrentRoadmap()
                },
                onFailure = { error -> _uiState.update { it.copy(errorMessage = error.message ?: "Could not save offering record.") } }
            )
        }
    }

    private fun evaluateCurrentRoadmap() {
        val currentPlanner = planner ?: return
        val state = _uiState.value

        // If student manually reordered courses, preserve their adjusted roadmap unless regenerated
        if (state.isRoadmapManuallyAdjusted && state.currentRoadmap != null) {
            val updatedRoadmap = state.currentRoadmap.copy(semesters = state.currentRoadmap.semesters.map { term ->
                val revisedCourses = term.courses.map { planned ->
                    val difficulty = state.difficultyMap[planned.course.code] ?: planned.estimatedDifficulty
                    planned.copy(estimatedDifficulty = difficulty)
                }
                val credits = revisedCourses.sumOf { it.course.totalUnits }
                val avgDifficulty = revisedCourses.map { it.estimatedDifficulty }.average().takeIf { !it.isNaN() } ?: 5.0
                val fuzzy = fuzzyEngine.evaluateDetailed(
                    effectiveConfidence(state), avgDifficulty, credits,
                    difficultSubjects = revisedCourses.count { it.estimatedDifficulty >= 7.0 },
                    moderateSubjects = revisedCourses.count { it.estimatedDifficulty in 4.0..6.99 },
                    easySubjects = revisedCourses.count { it.estimatedDifficulty < 4.0 },
                    availableStudyHours = state.availableStudyHours,
                    commitmentHours = if (state.includePersonalCommitments) state.commitmentHours else 0.0
                )
                term.copy(courses = revisedCourses, totalCredits = credits, fuzzyStress = fuzzy)
            })
            val refreshedSmart = smartPlannerEngine?.generateAllPlans(
                studentStatusMap = state.courseStatusMap,
                studentConfidence = effectiveConfidence(state),
                customDifficultyMap = state.difficultyMap,
                studentName = state.student?.studentName ?: "Student",
                degreeProgram = state.student?.degreeProgram ?: "BS Fisheries",
                currentAcademicYear = activeAcademicYear(),
                currentSemester = state.student?.currentSemester ?: "1st semester",
                targetGraduationYear = state.targetGraduationYear,
                targetCourseCode = state.selectedTargetCourseCode,
                courseOfferings = state.courseOfferings,
                confirmedOfferingsOnly = state.confirmedOfferingsOnly,
                availableStudyHours = state.availableStudyHours,
                commitmentHours = if (state.includePersonalCommitments) state.commitmentHours else 0.0
            )
            val detector = graphEngine?.let { AcademicRoadblockDetector(it) }
            _uiState.update {
                it.copy(
                    currentRoadmap = updatedRoadmap,
                    smartPlannerResult = refreshedSmart,
                    globalFuzzyResult = updatedRoadmap.semesters.firstOrNull()?.fuzzyStress,
                    academicRoadblocks = detector?.analyze(state.courseStatusMap, refreshedSmart, state.targetGraduationYear, state.courseOfferings) ?: it.academicRoadblocks
                )
            }
            return
        }

        val config = PlannerConfig(
            studentConfidence = effectiveConfidence(state),
            customDifficultyMap = state.difficultyMap
        )

        val fallbackRoadmap = currentPlanner.generateRoadmap(
            targetCourseCode = state.selectedTargetCourseCode,
            studentStatusMap = state.courseStatusMap,
            config = config
        )

        val sPlanner = smartPlannerEngine
        val smartResult = sPlanner?.generateAllPlans(
            studentStatusMap = state.courseStatusMap,
            studentConfidence = state.studentConfidence,
            customDifficultyMap = state.difficultyMap,
            studentName = state.student?.studentName ?: "Fisheries Scholar",
            degreeProgram = state.student?.degreeProgram ?: "BS Fisheries",
            currentAcademicYear = activeAcademicYear(),
            currentSemester = state.student?.currentSemester ?: "1st semester",
            targetGraduationYear = state.targetGraduationYear,
            targetCourseCode = state.selectedTargetCourseCode,
            courseOfferings = state.courseOfferings,
            confirmedOfferingsOnly = state.confirmedOfferingsOnly,
            availableStudyHours = state.availableStudyHours,
            commitmentHours = if (state.includePersonalCommitments) state.commitmentHours else 0.0
        )

        val activePlanRoadmap = smartResult?.getPlan(state.selectedPlanType)?.roadmap ?: fallbackRoadmap

        val avgCurriculumDiff = state.courses.map {
            state.difficultyMap[it.code] ?: it.defaultDifficulty
        }.average().takeIf { !it.isNaN() } ?: 5.0

        val assessmentRoadmap = if (state.isRoadmapManuallyAdjusted) state.currentRoadmap else smartResult?.getPlan(state.selectedPlanType)?.roadmap
        val initialCourses = assessmentRoadmap?.semesters?.firstOrNull()?.courses.orEmpty()
        val globalDifficulty = initialCourses.map { state.difficultyMap[it.course.code] ?: it.course.defaultDifficulty }.average().takeIf { !it.isNaN() } ?: avgCurriculumDiff
        val globalFuzzy = fuzzyEngine.evaluateDetailed(
            confidence = effectiveConfidence(state),
            difficulty = globalDifficulty,
            plannedCredits = initialCourses.sumOf { it.course.totalUnits },
            difficultSubjects = initialCourses.count { (state.difficultyMap[it.course.code] ?: it.course.defaultDifficulty) >= 7.0 },
            moderateSubjects = initialCourses.count { (state.difficultyMap[it.course.code] ?: it.course.defaultDifficulty) in 4.0..6.99 },
            easySubjects = initialCourses.count { (state.difficultyMap[it.course.code] ?: it.course.defaultDifficulty) < 4.0 },
            availableStudyHours = state.availableStudyHours,
            commitmentHours = if (state.includePersonalCommitments) state.commitmentHours else 0.0
        )

        _uiState.update {
            it.copy(
                currentRoadmap = activePlanRoadmap,
                smartPlannerResult = smartResult,
                globalFuzzyResult = globalFuzzy,
                academicRoadblocks = graphEngine?.let { graph -> AcademicRoadblockDetector(graph).analyze(state.courseStatusMap, smartResult, state.targetGraduationYear, state.courseOfferings) }
                    ?: AcademicRoadblockReport(emptyList())
            )
        }
    }

    // =========================================================================
    // SMART SEMESTER PLANNER ACTIONS
    // =========================================================================

    fun selectSmartPlanType(type: PlanType) {
        val result = _uiState.value.smartPlannerResult ?: return
        val chosenPlan = result.getPlan(type)
        _uiState.update {
            it.copy(
                selectedPlanType = type,
                currentRoadmap = chosenPlan.roadmap,
                isRoadmapManuallyAdjusted = false,
                infoMessage = "Switched to ${chosenPlan.title}"
            )
        }
        chosenPlan.roadmap.semesters.forEach { checkProposedWorkload(chosenPlan.roadmap, it.semesterIndex) }
    }

    fun applyAndSaveSelectedPlan() {
        val state = _uiState.value
        val result = state.smartPlannerResult ?: return
        val chosenPlan = result.getPlan(state.selectedPlanType)
        val studentId = state.student?.studentId ?: "student_default"

        viewModelScope.launch {
            _uiState.update { it.copy(isSavingSmartPlan = true) }
            val saveResult = repository.saveActiveSemesterPlan(studentId, chosenPlan, state.selectedTargetCourseCode)
            if (saveResult.isSuccess) {
                val savedVersions = repository.getAcademicPlanVersions(studentId)
                _uiState.update {
                    it.copy(
                        isSavingSmartPlan = false,
                        showSmartPlannerModal = false,
                        savedAcademicPlans = savedVersions,
                        loadedPlanVersionId = saveResult.getOrNull(),
                        infoMessage = "Saved ${chosenPlan.title} as your active semester schedule!"
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        isSavingSmartPlan = false,
                        errorMessage = "Failed to save plan: ${saveResult.exceptionOrNull()?.message}"
                    )
                }
            }
        }
    }

    fun setTargetGraduationYear(year: Int) {
        _uiState.update { it.copy(targetGraduationYear = year) }
        evaluateCurrentRoadmap()
    }

    fun setPreferredWorkload(workload: PlanType) {
        _uiState.update {
            it.copy(
                preferredWorkload = workload,
                selectedPlanType = workload
            )
        }
        evaluateCurrentRoadmap()
    }

    fun openSmartPlanner() {
        _uiState.update { it.copy(showSmartPlannerModal = true) }
    }

    fun closeSmartPlanner() {
        _uiState.update { it.copy(showSmartPlannerModal = false) }
    }

    fun regenerateSmartPlans() {
        _uiState.update {
            it.copy(
                isRoadmapManuallyAdjusted = false,
                isSmartPlannerGenerating = true
            )
        }
        evaluateCurrentRoadmap()
        _uiState.update {
            it.copy(
                isSmartPlannerGenerating = false,
                infoMessage = "Schedules and workload evaluations updated!"
            )
        }
    }

    fun simulateWhatIf(type: ScenarioType, courseCode: String? = null, targetYear: Int? = null, summerCodes: List<String> = emptyList(), offeringTerm: String? = null, selectedTerm: String? = null) {
        val state = _uiState.value
        val graph = graphEngine ?: return
        _uiState.update { it.copy(isSimulatingWhatIf = true) }
        viewModelScope.launch {
            val scenario = WhatIfScenario(
                id = UUID.randomUUID().toString(), name = "${type.label}${courseCode?.let { " — $it" } ?: ""}", type = type,
                courseCode = courseCode, targetYear = targetYear, summerCourseCodes = summerCodes, offeringTerm = offeringTerm, selectedTerm = selectedTerm
            )
            val analysis = WhatIfSimulator(graph).simulate(scenario, state.courseStatusMap, effectiveConfidence(state), state.difficultyMap, state.targetGraduationYear, state.availableStudyHours, if (state.includePersonalCommitments) state.commitmentHours else 0.0, state.courseOfferings, activeAcademicYear(), state.student?.currentSemester ?: "1st semester", state.confirmedOfferingsOnly)
            _uiState.update { it.copy(isSimulatingWhatIf = false, whatIfAnalysis = analysis) }
        }
    }

    fun saveWhatIfScenario() {
        val state = _uiState.value
        val analysis = state.whatIfAnalysis ?: return
        val scenario = analysis.scenario.copy(
            originalGraduation = analysis.original.balancedPlan.estimatedGraduationDate,
            simulatedGraduation = analysis.simulated.balancedPlan.estimatedGraduationDate,
            originalSemesters = analysis.original.balancedPlan.totalSemesters,
            simulatedSemesters = analysis.simulated.balancedPlan.totalSemesters,
            originalStress = analysis.original.balancedPlan.averageStressScore.toInt(),
            simulatedStress = analysis.simulated.balancedPlan.averageStressScore.toInt()
        )
        val studentId = state.loggedInStudentId ?: return
        repository.saveWhatIfScenario(studentId, scenario)
        _uiState.update { it.copy(savedWhatIfScenarios = repository.getWhatIfScenarios(studentId), infoMessage = "Scenario saved privately on this device.") }
    }

    fun openWhatIfScenario(scenario: WhatIfScenario) {
        simulateWhatIf(scenario.type, scenario.courseCode, scenario.targetYear, scenario.summerCourseCodes, scenario.offeringTerm)
    }

    fun deleteWhatIfScenario(id: String) {
        val studentId = _uiState.value.loggedInStudentId ?: return
        repository.deleteWhatIfScenario(studentId, id)
        _uiState.update { it.copy(savedWhatIfScenarios = repository.getWhatIfScenarios(studentId)) }
    }

    fun renameWhatIfScenario(id: String, name: String) {
        val studentId = _uiState.value.loggedInStudentId ?: return
        if (name.isBlank()) return
        repository.renameWhatIfScenario(studentId, id, name.trim())
        _uiState.update { it.copy(savedWhatIfScenarios = repository.getWhatIfScenarios(studentId)) }
    }

    fun saveWhatIfAsProposedPlan(id: String) {
        val studentId = _uiState.value.loggedInStudentId ?: return
        val scenario = repository.getWhatIfScenarios(studentId).firstOrNull { it.id == id } ?: return
        repository.saveWhatIfScenario(studentId, scenario.copy(isProposedPlan = true))
        _uiState.update { it.copy(savedWhatIfScenarios = repository.getWhatIfScenarios(studentId), infoMessage = "Saved as a proposed plan. Official records are unchanged.") }
    }

    fun resetWhatIfSimulation() { _uiState.update { it.copy(whatIfAnalysis = null) } }
}
