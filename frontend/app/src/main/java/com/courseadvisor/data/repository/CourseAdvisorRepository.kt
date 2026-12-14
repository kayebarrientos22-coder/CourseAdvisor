package com.courseadvisor.data.repository

import android.content.Context
import com.courseadvisor.core.graph.PrerequisiteGraphEngine
import com.courseadvisor.core.model.Course
import com.courseadvisor.core.model.CourseStatus
import com.courseadvisor.core.model.CurriculumData
import com.courseadvisor.core.model.CourseOffering
import com.courseadvisor.core.model.OfferingStatus
import com.courseadvisor.data.local.CourseAdvisorDatabase
import com.courseadvisor.data.local.entity.CourseDifficultyEntity
import com.courseadvisor.data.local.entity.CourseEntity
import com.courseadvisor.data.local.entity.CoursePrerequisiteEntity
import com.courseadvisor.data.local.entity.StudentCourseStatusEntity
import com.courseadvisor.data.local.entity.StudentEntity
import com.courseadvisor.data.local.entity.CourseOfferingEntity
import com.courseadvisor.data.security.PasswordHasher
import com.courseadvisor.data.security.RoleAccessGuard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.builtins.ListSerializer
import com.courseadvisor.core.planner.WhatIfScenario
import java.util.UUID

class CourseAdvisorRepository(
    private val database: CourseAdvisorDatabase,
    private val context: Context
) {
    private val courseDao = database.courseDao()
    private val studentDao = database.studentDao()
    private val sharedPlanDao = database.sharedPlanDao()
    private val courseOfferingDao = database.courseOfferingDao()
    private val academicNotificationDao = database.academicNotificationDao()
    private val json = Json { ignoreUnknownKeys = true }

    private val authPrefs = context.getSharedPreferences("courseadvisor_auth_prefs", Context.MODE_PRIVATE)
    private val scenarioPrefs = context.getSharedPreferences("courseadvisor_scenarios", Context.MODE_PRIVATE)

    @Volatile
    private var activeAdminSessionToken: String? = null

    @Volatile
    private var activeAdminUserId: String? = null

    companion object {
        const val PREF_REMEMBER_ME = "remember_me"
        const val PREF_LOGGED_IN_STUDENT_ID = "logged_in_student_id"
        const val PREF_SAVED_IDENTIFIER = "saved_identifier"
        const val DEFAULT_STUDENT_PASSWORD = "Advisor2025!"

        // Pre-computed PBKDF2-HMAC-SHA256 hash and salt for seeded database Admin record (no plaintext password in code)
        private const val SEEDED_ADMIN_ID = "admin"
        private const val SEEDED_ADMIN_EMAIL = "admin@msunaawan.edu.ph"
        private const val SEEDED_ADMIN_SALT_B64 = "c2VjdXJlYWRtaW5zYWx0MQ=="
        private const val SEEDED_ADMIN_HASH_B64 = "3idZtdz5XOT3rgyMuvq6pnElBtG/KtsXAJkCNFYkVNw="
    }

    suspend fun getCurrentCourseOfferings(): List<CourseOffering> = withContext(Dispatchers.IO) {
        val student = studentDao.getStudent()
        val curriculumId = "${student?.degreeProgram.orEmpty()}|${student?.curriculumVersion.orEmpty()}"
        courseOfferingDao.getCurrentOfferings().map { it.toDomain() }.filter { it.curriculumId == curriculumId }
    }

    suspend fun getCourseOfferingHistory(): List<CourseOffering> = withContext(Dispatchers.IO) {
        courseOfferingDao.getOfferingHistory().map { it.toDomain() }
    }

    suspend fun getAcademicNotifications(studentId: String): List<com.courseadvisor.data.local.entity.AcademicNotificationEntity> = withContext(Dispatchers.IO) {
        academicNotificationDao.getForStudent(studentId)
    }

    suspend fun addAcademicNotification(notification: com.courseadvisor.data.local.entity.AcademicNotificationEntity): Boolean = withContext(Dispatchers.IO) {
        val inserted = academicNotificationDao.insert(notification) != -1L
        val activeStudentId = authPrefs.getString(PREF_LOGGED_IN_STUDENT_ID, null)
        if (inserted && activeStudentId == notification.studentId) com.courseadvisor.presentation.util.LocalAcademicReminder.showAcademicUpdate(context, notification.notificationId, notification.title, notification.message)
        inserted
    }

    suspend fun getStudentsWithSavedPlansContaining(courseCode: String): List<String> = withContext(Dispatchers.IO) {
        studentDao.getAllStudents().mapNotNull { student ->
            val plans = studentDao.getAcademicPlans(student.studentId).filter { it.planStatus != "ARCHIVED" }
            if (plans.any { plan -> studentDao.getPlanCourses(plan.planId).any { it.courseId == courseCode } }) student.studentId else null
        }
    }

    suspend fun publishOfficialAcademicAnnouncement(category: String, title: String, message: String, announcementKey: String) = withContext(Dispatchers.IO) {
        val students = studentDao.getAllStudents()
        students.forEach { student ->
            academicNotificationDao.insert(
                com.courseadvisor.data.local.entity.AcademicNotificationEntity(
                    notificationId = UUID.randomUUID().toString(),
                    studentId = student.studentId,
                    category = category,
                    title = title,
                    message = message,
                    source = "OFFICIAL",
                    dedupeKey = "official:${student.studentId}:$announcementKey"
                )
            )
        }
    }

    suspend fun markAcademicNotificationRead(studentId: String, notificationId: String) = withContext(Dispatchers.IO) {
        academicNotificationDao.markRead(studentId, notificationId)
    }

    suspend fun markAllAcademicNotificationsRead(studentId: String) = withContext(Dispatchers.IO) {
        academicNotificationDao.markAllRead(studentId)
    }

    suspend fun deleteAcademicNotification(studentId: String, notificationId: String) = withContext(Dispatchers.IO) {
        academicNotificationDao.delete(studentId, notificationId)
    }

    suspend fun saveCourseOffering(
        courseCode: String,
        academicYear: String,
        semester: String,
        status: OfferingStatus,
        remarks: String,
        updatedBy: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val course = courseDao.getCourseByCode(courseCode) ?: error("Subject $courseCode is not in the active curriculum.")
            val student = studentDao.getStudent()
            val offering = CourseOffering(
                offeringId = UUID.randomUUID().toString(), courseId = course.courseId,
                courseCode = course.code,
                curriculumId = "${student?.degreeProgram.orEmpty()}|${student?.curriculumVersion.orEmpty()}",
                academicYear = academicYear, semester = semester, status = status,
                remarks = remarks.trim(), dataSource = "MANUAL", updatedBy = updatedBy,
                lastUpdated = System.currentTimeMillis(), isCurrent = true
            )
            courseOfferingDao.saveOfferingRevision(CourseOfferingEntity.fromDomain(offering))
        }
    }

    fun getWhatIfScenarios(studentId: String): List<WhatIfScenario> = runCatching {
        json.decodeFromString<List<WhatIfScenario>>(scenarioPrefs.getString(studentId, "[]") ?: "[]")
    }.getOrDefault(emptyList())

    fun saveWhatIfScenario(studentId: String, scenario: WhatIfScenario) {
        val scenarios = getWhatIfScenarios(studentId).filterNot { it.id == scenario.id } + scenario
        scenarioPrefs.edit().putString(studentId, json.encodeToString(ListSerializer(WhatIfScenario.serializer()), scenarios)).apply()
    }

    fun deleteWhatIfScenario(studentId: String, scenarioId: String) {
        val scenarios = getWhatIfScenarios(studentId).filterNot { it.id == scenarioId }
        scenarioPrefs.edit().putString(studentId, json.encodeToString(ListSerializer(WhatIfScenario.serializer()), scenarios)).apply()
    }

    fun renameWhatIfScenario(studentId: String, scenarioId: String, name: String) {
        val scenarios = getWhatIfScenarios(studentId).map { if (it.id == scenarioId) it.copy(name = name) else it }
        scenarioPrefs.edit().putString(studentId, json.encodeToString(ListSerializer(WhatIfScenario.serializer()), scenarios)).apply()
    }

    suspend fun initializeCurriculumIfNeeded() = withContext(Dispatchers.IO) {
        val count = courseDao.getCourseCount()
        if (count == 0) {
            importCurriculumFromJson("curriculum_msu_naawan_bs_fisheries.json")
        }
        // Initialize default student with secure hashed password if absent
        val existingStudent = studentDao.getStudent()
        if (existingStudent == null) {
            val salt = PasswordHasher.generateSalt()
            val hash = PasswordHasher.hashPassword(DEFAULT_STUDENT_PASSWORD, salt)
            studentDao.insertOrUpdateStudent(
                StudentEntity(
                    studentId = "student_default",
                    email = "scholar@msunaawan.edu.ph",
                    passwordHash = hash,
                    passwordSalt = PasswordHasher.saltToBase64(salt),
                    studentName = "Fisheries Scholar",
                    degreeProgram = "BS Fisheries (MSU Naawan)",
                    curriculumVersion = "AY 2025-2026",
                    currentYearLevel = 1,
                    currentSemester = "1st Semester",
                    confidenceLevel = 7.0
                )
            )
        } else if (existingStudent.passwordHash.isBlank()) {
            val salt = PasswordHasher.generateSalt()
            val hash = PasswordHasher.hashPassword(DEFAULT_STUDENT_PASSWORD, salt)
            studentDao.insertOrUpdateStudent(
                existingStudent.copy(
                    email = if (existingStudent.email.isBlank()) "scholar@msunaawan.edu.ph" else existingStudent.email,
                    passwordHash = hash,
                    passwordSalt = PasswordHasher.saltToBase64(salt),
                    role = RoleAccessGuard.ROLE_STUDENT
                )
            )
        }
        // Ensure the database contains the role-verified Administrator account with pre-hashed PBKDF2 credentials
        val existingAdmin = studentDao.findByIdOrEmail(SEEDED_ADMIN_ID) ?: studentDao.findByIdOrEmail(SEEDED_ADMIN_EMAIL)
        if (existingAdmin == null || !RoleAccessGuard.isAdminRole(existingAdmin.role) || existingAdmin.passwordHash.isBlank()) {
            studentDao.insertOrUpdateStudent(
                StudentEntity(
                    studentId = SEEDED_ADMIN_ID,
                    email = SEEDED_ADMIN_EMAIL,
                    passwordHash = SEEDED_ADMIN_HASH_B64,
                    passwordSalt = SEEDED_ADMIN_SALT_B64,
                    studentName = "Curriculum Administrator",
                    degreeProgram = "BS Fisheries (MSU Naawan)",
                    curriculumVersion = "AY 2025-2026",
                    currentYearLevel = 1,
                    currentSemester = "1st Semester",
                    confidenceLevel = 7.0,
                    role = RoleAccessGuard.ROLE_ADMIN
                )
            )
        }
    }

    suspend fun importCurriculumFromJson(fileName: String) = withContext(Dispatchers.IO) {
        val jsonText = context.assets.open(fileName).bufferedReader().use { it.readText() }
        val curriculum = json.decodeFromString<CurriculumData>(jsonText)
        replaceCurriculum(curriculum)
    }

    suspend fun replaceCurriculum(curriculum: CurriculumData) = withContext(Dispatchers.IO) {
        courseDao.clearAllPrerequisites()
        courseDao.clearAllCourses()

        val courseEntities = curriculum.courses.map { CourseEntity.fromDomain(it) }
        val prereqEntities = curriculum.courses.flatMap { course ->
            course.prerequisites.map { pCode ->
                CoursePrerequisiteEntity(
                    courseId = course.id,
                    prerequisiteCourseCode = pCode
                )
            }
        }

        courseDao.insertCourses(courseEntities)
        courseDao.insertPrerequisites(prereqEntities)

        // Also update student's curriculumVersion & degree program if provided
        studentDao.getStudent()?.let { st ->
            studentDao.insertOrUpdateStudent(
                st.copy(
                    degreeProgram = curriculum.degreeProgram,
                    curriculumVersion = curriculum.effectiveAY
                )
            )
        }
    }

    suspend fun getCurriculumData(): CurriculumData = withContext(Dispatchers.IO) {
        val courses = getAllCoursesWithPrerequisites()
        val student = studentDao.getStudent()
        CurriculumData(
            degreeProgram = student?.degreeProgram ?: "Bachelor of Science in Fisheries",
            institution = "Mindanao State University at Naawan",
            effectiveAY = student?.curriculumVersion ?: "AY 2025-2026",
            totalUnits = courses.sumOf { it.totalUnits },
            courses = courses
        )
    }

    suspend fun saveCourse(course: Course) = withContext(Dispatchers.IO) {
        val entity = CourseEntity.fromDomain(course)
        courseDao.insertCourse(entity)
        courseDao.deletePrerequisitesForCourse(course.id)
        val prereqs = course.prerequisites.map { pCode ->
            CoursePrerequisiteEntity(courseId = course.id, prerequisiteCourseCode = pCode)
        }
        if (prereqs.isNotEmpty()) {
            courseDao.insertPrerequisites(prereqs)
        }
    }

    suspend fun deleteCourse(courseCode: String) = withContext(Dispatchers.IO) {
        courseDao.deleteCourseByCode(courseCode)
    }

    suspend fun getAllCoursesWithPrerequisites(): List<Course> = withContext(Dispatchers.IO) {
        val entities = courseDao.getAllCourses()
        val allPrereqs = courseDao.getAllPrerequisites().groupBy { it.courseId }

        entities.map { entity ->
            val prereqCodes = allPrereqs[entity.courseId]?.map { it.prerequisiteCourseCode }.orEmpty()
            entity.toDomain(prereqCodes)
        }
    }

    fun getAllCoursesFlow(): Flow<List<CourseEntity>> = courseDao.getAllCoursesFlow()

    suspend fun getCoursePrerequisites(courseId: String): List<String> = withContext(Dispatchers.IO) {
        courseDao.getPrerequisitesForCourse(courseId)
    }

    fun getStudentFlow(): Flow<StudentEntity?> = studentDao.getStudentFlow()

    suspend fun updateStudent(student: StudentEntity) = withContext(Dispatchers.IO) {
        studentDao.insertOrUpdateStudent(student)
    }

    fun getCourseStatusesFlow(): Flow<Map<String, CourseStatus>> {
        return studentDao.getCourseStatusesFlow().map { list ->
            list.associate { it.courseId to CourseStatus.valueOf(it.status) }
        }
    }

    suspend fun getCourseStatuses(): Map<String, CourseStatus> = withContext(Dispatchers.IO) {
        studentDao.getCourseStatuses().associate {
            it.courseId to (runCatching { CourseStatus.valueOf(it.status) }.getOrDefault(CourseStatus.NOT_TAKEN))
        }
    }

    suspend fun updateCourseStatus(courseId: String, status: CourseStatus) = withContext(Dispatchers.IO) {
        studentDao.insertOrUpdateCourseStatus(
            StudentCourseStatusEntity(
                courseId = courseId,
                status = status.name
            )
        )
    }

    suspend fun updateCourseTranscript(
        courseId: String,
        status: CourseStatus,
        grade: String? = null,
        completionTerm: String? = null
    ) = withContext(Dispatchers.IO) {
        studentDao.insertOrUpdateCourseStatus(
            StudentCourseStatusEntity(
                courseId = courseId,
                status = status.name,
                grade = grade,
                completionTerm = completionTerm
            )
        )
    }

    suspend fun getTranscriptRecords(): List<StudentCourseStatusEntity> = withContext(Dispatchers.IO) {
        studentDao.getCourseStatuses()
    }

    suspend fun setCourseStatusesBatch(statuses: Map<String, CourseStatus>) = withContext(Dispatchers.IO) {
        val entities = statuses.map { (courseId, status) ->
            StudentCourseStatusEntity(courseId = courseId, status = status.name)
        }
        studentDao.insertOrUpdateCourseStatuses(entities)
    }

    suspend fun resetAllCourseStatuses() = withContext(Dispatchers.IO) {
        studentDao.clearCourseStatuses()
    }

    fun getCourseDifficultiesFlow(): Flow<Map<String, Double>> {
        return studentDao.getCourseDifficultiesFlow().map { list ->
            list.associate { it.courseId to it.difficultyRating }
        }
    }

    suspend fun getCourseDifficulties(): Map<String, Double> = withContext(Dispatchers.IO) {
        studentDao.getCourseDifficulties().associate { it.courseId to it.difficultyRating }
    }

    suspend fun setCourseDifficulty(courseId: String, rating: Double) = withContext(Dispatchers.IO) {
        studentDao.setCourseDifficulty(
            CourseDifficultyEntity(courseId = courseId, difficultyRating = rating)
        )
    }

    suspend fun getGraphEngine(): PrerequisiteGraphEngine = withContext(Dispatchers.IO) {
        val courses = getAllCoursesWithPrerequisites()
        PrerequisiteGraphEngine(courses)
    }

    // --- Shared Plans / Advisor Reviews ---
    fun getSharedPlansFlow(): Flow<List<com.courseadvisor.core.model.SharedPlan>> {
        return sharedPlanDao.getAllSharedPlansFlow().map { list ->
            list.mapNotNull {
                runCatching { it.toDomain(json) }.getOrNull()
            }
        }
    }

    suspend fun getAllSharedPlans(): List<com.courseadvisor.core.model.SharedPlan> = withContext(Dispatchers.IO) {
        sharedPlanDao.getAllSharedPlans().mapNotNull {
            runCatching { it.toDomain(json) }.getOrNull()
        }
    }

    suspend fun saveSharedPlan(plan: com.courseadvisor.core.model.SharedPlan) = withContext(Dispatchers.IO) {
        val record = com.courseadvisor.data.local.entity.SharedPlanRecordEntity.fromDomain(plan, json)
        sharedPlanDao.insertOrUpdatePlan(record)
    }

    suspend fun getSharedPlan(planId: String): com.courseadvisor.core.model.SharedPlan? = withContext(Dispatchers.IO) {
        sharedPlanDao.getPlanById(planId)?.let {
            runCatching { it.toDomain(json) }.getOrNull()
        }
    }

    suspend fun deleteSharedPlan(planId: String) = withContext(Dispatchers.IO) {
        sharedPlanDao.deletePlan(planId)
    }

    fun isDatabaseEncrypted(): Boolean =
        com.courseadvisor.data.security.DatabaseKeyManager.isDatabaseEncrypted(context, "course_advisor.db")

    // --- Authentication & User Session Management ---

    suspend fun authenticate(identifier: String, password: String): Result<StudentEntity> = withContext(Dispatchers.IO) {
        val trimmedId = identifier.trim()
        val trimmedPass = password.trim()

        if (trimmedId.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Student ID or Email is required."))
        }
        if (trimmedPass.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Password is required."))
        }

        val student = studentDao.findByIdOrEmail(trimmedId)
            ?: return@withContext Result.failure(NoSuchElementException("No account found for '$trimmedId'. Please check your credentials or create an account."))

        // Do not allow Admin accounts to sign in through the regular student login flow
        if (!RoleAccessGuard.isRegularUserRole(student.role)) {
            return@withContext Result.failure(NoSuchElementException("No account found for '$trimmedId'. Please check your credentials or create an account."))
        }

        // If the student has not yet had their password hashed (legacy seed), fallback check or initialize
        val isValid = if (student.passwordHash.isBlank() || student.passwordSalt.isBlank()) {
            trimmedPass == DEFAULT_STUDENT_PASSWORD
        } else {
            PasswordHasher.verifyPassword(trimmedPass, student.passwordSalt, student.passwordHash)
        }

        if (isValid) {
            Result.success(student)
        } else {
            Result.failure(SecurityException("Invalid password. Please check your credentials and try again."))
        }
    }

    /**
     * Authenticates an administrator account and enforces role-based access control (RBAC).
     * Rejects Regular users, Students, Teachers, and Parents even if their password is valid.
     */
    suspend fun authenticateAdmin(identifier: String, password: String): Result<Pair<StudentEntity, String>> = withContext(Dispatchers.IO) {
        val trimmedId = identifier.trim()
        val trimmedPass = password.trim()

        if (trimmedId.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Administrator username or email is required."))
        }
        if (trimmedPass.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Password is required."))
        }

        val account = studentDao.findByIdOrEmail(trimmedId)
            ?: return@withContext Result.failure(SecurityException("Invalid administrator credentials."))

        val isPasswordValid = PasswordHasher.verifyPassword(trimmedPass, account.passwordSalt, account.passwordHash)
        if (!isPasswordValid) {
            return@withContext Result.failure(SecurityException("Invalid administrator credentials."))
        }

        if (!RoleAccessGuard.isAdminRole(account.role)) {
            return@withContext Result.failure(
                SecurityException("Access denied. Only accounts with the Admin role can access the Admin Portal.")
            )
        }

        val token = PasswordHasher.generateSessionToken()
        activeAdminSessionToken = token
        activeAdminUserId = account.studentId
        Result.success(account to token)
    }

    fun verifyAdminSession(token: String?): Boolean {
        val currentToken = activeAdminSessionToken
        if (token.isNullOrBlank() || currentToken.isNullOrBlank()) return false
        return PasswordHasher.constantTimeEquals(token, currentToken)
    }

    fun clearAdminSession() {
        activeAdminSessionToken = null
        activeAdminUserId = null
    }

    suspend fun registerStudent(
        studentId: String,
        email: String,
        password: String,
        studentName: String,
        degreeProgram: String = "BS Fisheries"
    ): Result<StudentEntity> = withContext(Dispatchers.IO) {
        val cleanId = studentId.trim()
        val cleanEmail = email.trim()
        val cleanPass = password.trim()
        val cleanName = studentName.trim()

        if (cleanId.isBlank()) return@withContext Result.failure(IllegalArgumentException("Student ID is required."))
        if (cleanEmail.isBlank() || !cleanEmail.contains("@")) return@withContext Result.failure(IllegalArgumentException("A valid institutional or personal email is required."))
        if (cleanName.isBlank()) return@withContext Result.failure(IllegalArgumentException("Full name is required."))
        if (cleanPass.length < 6) return@withContext Result.failure(IllegalArgumentException("Password must be at least 6 characters."))
        if (cleanId.equals(SEEDED_ADMIN_ID, ignoreCase = true) || cleanEmail.equals(SEEDED_ADMIN_EMAIL, ignoreCase = true)) {
            return@withContext Result.failure(IllegalStateException("An account with this ID or Email already exists."))
        }

        val existing = studentDao.findByIdOrEmail(cleanId) ?: studentDao.findByIdOrEmail(cleanEmail)
        if (existing != null) {
            return@withContext Result.failure(IllegalStateException("An account with this Student ID or Email already exists."))
        }

        val salt = PasswordHasher.generateSalt()
        val hash = PasswordHasher.hashPassword(cleanPass, salt)
        val newStudent = StudentEntity(
            studentId = cleanId,
            email = cleanEmail,
            passwordHash = hash,
            passwordSalt = PasswordHasher.saltToBase64(salt),
            studentName = cleanName,
            degreeProgram = degreeProgram.ifBlank { "BS Fisheries (MSU Naawan)" },
            curriculumVersion = "AY 2025-2026",
            currentYearLevel = 1,
            currentSemester = "1st Semester",
            confidenceLevel = 7.0,
            role = RoleAccessGuard.ROLE_STUDENT
        )
        studentDao.insertOrUpdateStudent(newStudent)
        Result.success(newStudent)
    }

    suspend fun resetPassword(identifier: String, newPassword: String): Result<Unit> = withContext(Dispatchers.IO) {
        val cleanId = identifier.trim()
        val cleanPass = newPassword.trim()

        if (cleanId.isBlank()) return@withContext Result.failure(IllegalArgumentException("Student ID or Email is required."))
        if (cleanPass.length < 6) return@withContext Result.failure(IllegalArgumentException("New password must be at least 6 characters."))

        val student = studentDao.findByIdOrEmail(cleanId)
            ?: return@withContext Result.failure(NoSuchElementException("No account found for '$cleanId'."))

        if (!RoleAccessGuard.isRegularUserRole(student.role)) {
            return@withContext Result.failure(NoSuchElementException("No account found for '$cleanId'."))
        }

        val salt = PasswordHasher.generateSalt()
        val hash = PasswordHasher.hashPassword(cleanPass, salt)
        studentDao.updatePassword(student.studentId, hash, PasswordHasher.saltToBase64(salt))
        Result.success(Unit)
    }

    fun saveSession(studentId: String, identifier: String, rememberMe: Boolean) {
        authPrefs.edit()
            .putBoolean(PREF_REMEMBER_ME, rememberMe)
            .putString(PREF_LOGGED_IN_STUDENT_ID, studentId)
            .putString(PREF_SAVED_IDENTIFIER, if (rememberMe) identifier else "")
            .apply()
    }

    fun clearSession() {
        val keepSavedId = isRememberMeEnabled()
        val savedId = getSavedIdentifier()
        authPrefs.edit()
            .remove(PREF_LOGGED_IN_STUDENT_ID)
            .putBoolean(PREF_REMEMBER_ME, keepSavedId)
            .putString(PREF_SAVED_IDENTIFIER, if (keepSavedId) savedId else "")
            .apply()
    }

    fun isRememberMeEnabled(): Boolean = authPrefs.getBoolean(PREF_REMEMBER_ME, false)

    fun getSavedSessionStudentId(): String? = authPrefs.getString(PREF_LOGGED_IN_STUDENT_ID, null)

    fun getSavedIdentifier(): String = authPrefs.getString(PREF_SAVED_IDENTIFIER, "") ?: ""

    // --- Certificate of Registration (COR) Integration ---

    suspend fun saveEnrolledCorSubjects(
        studentId: String,
        corResult: com.courseadvisor.data.model.CorScanResult,
        updateProfile: Boolean = true
    ): Result<Int> = withContext(Dispatchers.IO) {
        try {
            val completionTerm = "AY ${corResult.studentInfo.academicYear} ${corResult.studentInfo.semester}".trim()
            val statuses = corResult.subjects.map { subject ->
                StudentCourseStatusEntity(
                    studentId = studentId,
                    courseId = subject.code,
                    status = CourseStatus.IN_PROGRESS.name, // Strictly classified as CURRENTLY ENROLLED, not marked completed!
                    grade = null,
                    completionTerm = completionTerm
                )
            }
            studentDao.insertOrUpdateCourseStatuses(statuses)

            // Update student profile name, degree, and current semester if extracted
            if (updateProfile) {
                studentDao.getStudent(studentId)?.let { current ->
                    studentDao.insertOrUpdateStudent(
                        current.copy(
                            studentName = corResult.studentInfo.studentName.ifBlank { current.studentName },
                            degreeProgram = corResult.studentInfo.degreeProgram.ifBlank { current.degreeProgram },
                            currentSemester = corResult.studentInfo.semester.ifBlank { current.currentSemester }
                        )
                    )
                }
            }

            // Record snapshot to prevent duplicates and enable history audit
            val corRecord = com.courseadvisor.data.local.entity.CorRecordEntity(
                studentId = studentId,
                studentName = corResult.studentInfo.studentName,
                academicYear = corResult.studentInfo.academicYear,
                semester = corResult.studentInfo.semester,
                totalSubjects = corResult.subjects.size,
                totalUnits = corResult.subjects.sumOf { it.units.toDouble() },
                datePrinted = corResult.studentInfo.datePrinted,
                rawJson = json.encodeToString(com.courseadvisor.data.model.CorScanResult.serializer(), corResult)
            )
            studentDao.insertCorRecord(corRecord)

            Result.success(statuses.size)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getScannedCorRecords(studentId: String): List<com.courseadvisor.data.local.entity.CorRecordEntity> = withContext(Dispatchers.IO) {
        studentDao.getCorRecords(studentId)
    }

    suspend fun getAcademicPlanVersions(studentId: String): List<com.courseadvisor.data.model.StoredAcademicPlan> = withContext(Dispatchers.IO) {
        studentDao.getAcademicPlans(studentId).map { plan ->
            com.courseadvisor.data.model.StoredAcademicPlan(plan, studentDao.getPlanCourses(plan.planId))
        }
    }

    suspend fun saveAcademicPlanVersion(
        studentId: String,
        planName: String,
        description: String,
        roadmap: com.courseadvisor.core.planner.AcademicRoadmap,
        planType: String,
        estimatedGraduationDate: String,
        targetCourseId: String? = null,
        setActive: Boolean = false
    ): Long = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val plan = com.courseadvisor.data.local.entity.SemesterPlanEntity(
            studentId = studentId,
            targetCourseId = targetCourseId,
            creationDate = now,
            planStatus = "ALTERNATIVE",
            planName = planName.ifBlank { "Academic plan" },
            description = description,
            isActive = false,
            lastModified = now,
            planType = planType,
            estimatedGraduationDate = estimatedGraduationDate,
            roadmapSatisfiable = roadmap.isGoalSatisfiable
        )
        val planId = studentDao.insertPlan(plan)
        val details = roadmap.semesters.flatMap { term ->
            term.courses.distinctBy { it.course.code }.map { planned ->
                com.courseadvisor.data.local.entity.SemesterPlanCourseEntity(
                    planId = planId,
                    semesterNumber = term.semesterIndex,
                    courseId = planned.course.code,
                    recommendationReason = planned.recommendationReason,
                    termTitle = term.title,
                    courseTitleSnapshot = planned.course.title,
                    unitsSnapshot = planned.course.totalUnits,
                    estimatedDifficulty = planned.estimatedDifficulty,
                    offeringStatus = planned.offeringStatus?.name,
                    offeringConfirmed = planned.offeringConfirmed,
                    offeringAcademicYear = planned.offeringAcademicYear,
                    offeringSemester = planned.offeringSemester,
                    termStressScore = term.fuzzyStress.stressScore.toInt()
                )
            }
        }
        if (details.isNotEmpty()) studentDao.insertPlanCourses(details)
        if (setActive) studentDao.activateAcademicPlan(planId, studentId, System.currentTimeMillis())
        planId
    }

    suspend fun duplicateAcademicPlan(studentId: String, planId: Long, newName: String, description: String): Long? = withContext(Dispatchers.IO) {
        val source = studentDao.getAcademicPlan(planId, studentId) ?: return@withContext null
        val sourceCourses = studentDao.getPlanCourses(planId)
        val now = System.currentTimeMillis()
        val duplicateId = studentDao.insertPlan(source.copy(
            planId = 0,
            planName = newName.ifBlank { "${source.planName} (Copy)" },
            description = description,
            isActive = false,
            planStatus = "ALTERNATIVE",
            creationDate = now,
            lastModified = now
        ))
        val duplicatedCourses = sourceCourses.distinctBy { it.courseId }.map { it.copy(planCourseId = 0, planId = duplicateId) }
        if (duplicatedCourses.isNotEmpty()) studentDao.insertPlanCourses(duplicatedCourses)
        duplicateId
    }

    suspend fun renameAcademicPlan(studentId: String, planId: Long, name: String, description: String): Boolean = withContext(Dispatchers.IO) {
        if (studentDao.getAcademicPlan(planId, studentId) == null) return@withContext false
        val plan = studentDao.getAcademicPlan(planId, studentId)!!
        studentDao.updateAcademicPlanMetadata(planId, studentId, name, description, if (plan.isActive) "ACTIVE" else plan.planStatus, System.currentTimeMillis())
        true
    }

    suspend fun archiveAcademicPlanVersion(studentId: String, planId: Long): Boolean = withContext(Dispatchers.IO) {
        val plan = studentDao.getAcademicPlan(planId, studentId) ?: return@withContext false
        if (plan.isActive) return@withContext false
        studentDao.updateAcademicPlanMetadata(planId, studentId, plan.planName, plan.description, "ARCHIVED", System.currentTimeMillis())
        true
    }

    suspend fun setActiveAcademicPlan(studentId: String, planId: Long): Boolean = withContext(Dispatchers.IO) {
        studentDao.activateAcademicPlan(planId, studentId, System.currentTimeMillis()) > 0
    }

    suspend fun deleteAcademicPlanVersion(studentId: String, planId: Long): Boolean = withContext(Dispatchers.IO) {
        val existing = studentDao.getAcademicPlan(planId, studentId) ?: return@withContext false
        studentDao.deleteAcademicPlan(planId, studentId)
        if (existing.isActive) {
            studentDao.getAcademicPlans(studentId).firstOrNull { it.planStatus != "ARCHIVED" }?.let { studentDao.activateAcademicPlan(it.planId, studentId, System.currentTimeMillis()) }
        }
        true
    }

    suspend fun saveActiveSemesterPlan(
        studentId: String,
        planAlternative: com.courseadvisor.core.planner.SmartPlanAlternative,
        targetCourseId: String? = null
    ): Result<Long> = withContext(Dispatchers.IO) {
        try {
            val date = java.time.LocalDate.now().toString()
            val newPlanId = saveAcademicPlanVersion(
                studentId = studentId,
                planName = "${planAlternative.title} · $date",
                description = "Saved from the Smart Semester Planner${targetCourseId?.let { " for goal $it" }.orEmpty()}.",
                roadmap = planAlternative.roadmap,
                planType = planAlternative.planType.name,
                estimatedGraduationDate = planAlternative.estimatedGraduationDate,
                targetCourseId = targetCourseId,
                setActive = true
            )
            Result.success(newPlanId)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

