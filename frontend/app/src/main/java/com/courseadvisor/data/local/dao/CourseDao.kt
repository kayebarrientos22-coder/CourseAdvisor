package com.courseadvisor.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.courseadvisor.data.local.entity.CourseDifficultyEntity
import com.courseadvisor.data.local.entity.CourseEntity
import com.courseadvisor.data.local.entity.CourseOfferingEntity
import com.courseadvisor.data.local.entity.CoursePrerequisiteEntity
import com.courseadvisor.data.local.entity.SemesterPlanCourseEntity
import com.courseadvisor.data.local.entity.SemesterPlanEntity
import com.courseadvisor.data.local.entity.StudentCourseStatusEntity
import com.courseadvisor.data.local.entity.StudentEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CourseDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCourses(courses: List<CourseEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPrerequisites(prerequisites: List<CoursePrerequisiteEntity>)

    @Query("SELECT * FROM courses ORDER BY curriculumYearLevel ASC, curriculumSemester ASC, code ASC")
    fun getAllCoursesFlow(): Flow<List<CourseEntity>>

    @Query("SELECT * FROM courses ORDER BY curriculumYearLevel ASC, curriculumSemester ASC, code ASC")
    suspend fun getAllCourses(): List<CourseEntity>

    @Query("SELECT * FROM courses WHERE code = :code LIMIT 1")
    suspend fun getCourseByCode(code: String): CourseEntity?

    @Query("SELECT prerequisiteCourseCode FROM course_prerequisites WHERE courseId = :courseId")
    suspend fun getPrerequisitesForCourse(courseId: String): List<String>

    @Query("SELECT * FROM course_prerequisites")
    suspend fun getAllPrerequisites(): List<CoursePrerequisiteEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCourse(course: CourseEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPrerequisite(prerequisite: CoursePrerequisiteEntity)

    @Query("DELETE FROM courses WHERE code = :code")
    suspend fun deleteCourseByCode(code: String)

    @Query("DELETE FROM course_prerequisites WHERE courseId = :courseId")
    suspend fun deletePrerequisitesForCourse(courseId: String)

    @Query("DELETE FROM course_prerequisites WHERE courseId = :courseId AND prerequisiteCourseCode = :prerequisiteCode")
    suspend fun deletePrerequisite(courseId: String, prerequisiteCode: String)

    @Query("DELETE FROM courses")
    suspend fun clearAllCourses()

    @Query("DELETE FROM course_prerequisites")
    suspend fun clearAllPrerequisites()

    @Query("SELECT COUNT(*) FROM courses")
    suspend fun getCourseCount(): Int
}

@Dao
interface CourseOfferingDao {
    @Query("SELECT * FROM course_offerings WHERE isCurrent = 1 ORDER BY academicYear DESC, semester ASC, courseCode ASC")
    suspend fun getCurrentOfferings(): List<CourseOfferingEntity>

    @Query("SELECT * FROM course_offerings ORDER BY lastUpdated DESC")
    suspend fun getOfferingHistory(): List<CourseOfferingEntity>

    @Query("UPDATE course_offerings SET isCurrent = 0, slotKey = NULL WHERE courseId = :courseId AND academicYear = :academicYear AND semester = :semester AND isCurrent = 1")
    suspend fun archiveCurrent(courseId: String, academicYear: String, semester: String)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertOffering(offering: CourseOfferingEntity)

    @Transaction
    suspend fun saveOfferingRevision(offering: CourseOfferingEntity) {
        archiveCurrent(offering.courseId, offering.academicYear, offering.semester)
        insertOffering(offering)
    }
}

@Dao
interface StudentDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateStudent(student: StudentEntity)

    @Query("SELECT * FROM students WHERE studentId = :studentId LIMIT 1")
    fun getStudentFlow(studentId: String = "student_default"): Flow<StudentEntity?>

    @Query("SELECT * FROM students WHERE studentId = :studentId LIMIT 1")
    suspend fun getStudent(studentId: String = "student_default"): StudentEntity?

    @Query("SELECT * FROM students WHERE LOWER(studentId) = LOWER(:identifier) OR LOWER(email) = LOWER(:identifier) LIMIT 1")
    suspend fun findByIdOrEmail(identifier: String): StudentEntity?

    @Query("SELECT * FROM students WHERE role = 'STUDENT' ORDER BY studentId ASC")
    suspend fun getAllStudents(): List<StudentEntity>

    @Query("UPDATE students SET passwordHash = :passwordHash, passwordSalt = :passwordSalt WHERE studentId = :studentId")
    suspend fun updatePassword(studentId: String, passwordHash: String, passwordSalt: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateCourseStatus(status: StudentCourseStatusEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateCourseStatuses(statuses: List<StudentCourseStatusEntity>)

    @Query("SELECT * FROM student_course_statuses WHERE studentId = :studentId")
    fun getCourseStatusesFlow(studentId: String = "student_default"): Flow<List<StudentCourseStatusEntity>>

    @Query("SELECT * FROM student_course_statuses WHERE studentId = :studentId")
    suspend fun getCourseStatuses(studentId: String = "student_default"): List<StudentCourseStatusEntity>

    @Query("DELETE FROM student_course_statuses WHERE studentId = :studentId")
    suspend fun clearCourseStatuses(studentId: String = "student_default")

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun setCourseDifficulty(difficulty: CourseDifficultyEntity)

    @Query("SELECT * FROM course_difficulties")
    fun getCourseDifficultiesFlow(): Flow<List<CourseDifficultyEntity>>

    @Query("SELECT * FROM course_difficulties")
    suspend fun getCourseDifficulties(): List<CourseDifficultyEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlan(plan: SemesterPlanEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlanCourses(courses: List<SemesterPlanCourseEntity>)

    @Query("DELETE FROM semester_plans WHERE studentId = :studentId")
    suspend fun deletePlansForStudent(studentId: String = "student_default")

    @Query("SELECT * FROM semester_plans WHERE studentId = :studentId ORDER BY creationDate DESC LIMIT 1")
    suspend fun getLatestPlan(studentId: String = "student_default"): SemesterPlanEntity?

    @Query("SELECT * FROM semester_plans WHERE studentId = :studentId ORDER BY isActive DESC, lastModified DESC")
    suspend fun getAcademicPlans(studentId: String): List<SemesterPlanEntity>

    @Query("SELECT * FROM semester_plans WHERE planId = :planId AND studentId = :studentId LIMIT 1")
    suspend fun getAcademicPlan(planId: Long, studentId: String): SemesterPlanEntity?

    @Query("UPDATE semester_plans SET isActive = 0, planStatus = 'ALTERNATIVE' WHERE studentId = :studentId")
    suspend fun clearActiveAcademicPlan(studentId: String)

    @Query("UPDATE semester_plans SET planName = :name, description = :description, planStatus = :status, lastModified = :modifiedAt WHERE planId = :planId AND studentId = :studentId")
    suspend fun updateAcademicPlanMetadata(planId: Long, studentId: String, name: String, description: String, status: String, modifiedAt: Long)

    @Query("UPDATE semester_plans SET isActive = :active, planStatus = :status, lastModified = :modifiedAt WHERE planId = :planId AND studentId = :studentId")
    suspend fun setAcademicPlanActive(planId: Long, studentId: String, active: Boolean, status: String, modifiedAt: Long)

    @Query("UPDATE semester_plans SET isActive = CASE WHEN planId = :planId THEN 1 ELSE 0 END, planStatus = CASE WHEN planId = :planId THEN 'ACTIVE' WHEN planStatus = 'ARCHIVED' THEN 'ARCHIVED' ELSE 'ALTERNATIVE' END, lastModified = CASE WHEN planId = :planId THEN :modifiedAt ELSE lastModified END WHERE studentId = :studentId")
    suspend fun activateAcademicPlan(planId: Long, studentId: String, modifiedAt: Long): Int

    @Query("DELETE FROM semester_plans WHERE planId = :planId AND studentId = :studentId")
    suspend fun deleteAcademicPlan(planId: Long, studentId: String)

    @Query("SELECT * FROM semester_plan_courses WHERE planId = :planId ORDER BY semesterNumber ASC")
    suspend fun getPlanCourses(planId: Long): List<SemesterPlanCourseEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCorRecord(record: com.courseadvisor.data.local.entity.CorRecordEntity): Long

    @Query("SELECT * FROM cor_records WHERE studentId = :studentId ORDER BY scannedAt DESC")
    suspend fun getCorRecords(studentId: String = "student_default"): List<com.courseadvisor.data.local.entity.CorRecordEntity>
}
