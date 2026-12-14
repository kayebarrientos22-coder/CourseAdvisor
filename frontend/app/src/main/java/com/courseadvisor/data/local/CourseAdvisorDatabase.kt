package com.courseadvisor.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.courseadvisor.data.local.dao.CourseDao
import com.courseadvisor.data.local.dao.StudentDao
import com.courseadvisor.data.local.entity.CourseDifficultyEntity
import com.courseadvisor.data.local.entity.CourseEntity
import com.courseadvisor.data.local.entity.CoursePrerequisiteEntity
import com.courseadvisor.data.local.entity.SemesterPlanCourseEntity
import com.courseadvisor.data.local.entity.SemesterPlanEntity
import com.courseadvisor.data.local.entity.StudentCourseStatusEntity
import com.courseadvisor.data.local.entity.StudentEntity
import com.courseadvisor.data.local.entity.CourseOfferingEntity

@Database(
    entities = [
        CourseEntity::class,
        CoursePrerequisiteEntity::class,
        StudentEntity::class,
        StudentCourseStatusEntity::class,
        CourseDifficultyEntity::class,
        SemesterPlanEntity::class,
        SemesterPlanCourseEntity::class,
        com.courseadvisor.data.local.entity.SharedPlanRecordEntity::class,
        com.courseadvisor.data.local.entity.CorRecordEntity::class,
        CourseOfferingEntity::class,
        com.courseadvisor.data.local.entity.AcademicNotificationEntity::class
    ],
    version = 8,
    exportSchema = false
)
abstract class CourseAdvisorDatabase : RoomDatabase() {
    abstract fun courseDao(): CourseDao
    abstract fun studentDao(): StudentDao
    abstract fun sharedPlanDao(): com.courseadvisor.data.local.dao.SharedPlanDao
    abstract fun courseOfferingDao(): com.courseadvisor.data.local.dao.CourseOfferingDao
    abstract fun academicNotificationDao(): com.courseadvisor.data.local.dao.AcademicNotificationDao

    companion object {
        @Volatile
        private var INSTANCE: CourseAdvisorDatabase? = null

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS course_offerings (offeringId TEXT NOT NULL, courseId TEXT NOT NULL, courseCode TEXT NOT NULL, curriculumId TEXT NOT NULL, academicYear TEXT NOT NULL, semester TEXT NOT NULL, status TEXT NOT NULL, remarks TEXT NOT NULL, dataSource TEXT NOT NULL, lastUpdated INTEGER NOT NULL, updatedBy TEXT NOT NULL, isCurrent INTEGER NOT NULL, slotKey TEXT, PRIMARY KEY(offeringId))")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_course_offerings_courseId_academicYear_semester ON course_offerings(courseId, academicYear, semester)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_course_offerings_isCurrent ON course_offerings(isCurrent)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_course_offerings_slotKey ON course_offerings(slotKey)")
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS academic_notifications (notificationId TEXT NOT NULL PRIMARY KEY, studentId TEXT NOT NULL, category TEXT NOT NULL, title TEXT NOT NULL, message TEXT NOT NULL, relatedCourseCode TEXT, isRead INTEGER NOT NULL, createdAt INTEGER NOT NULL, source TEXT NOT NULL, dedupeKey TEXT NOT NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_academic_notifications_studentId_createdAt ON academic_notifications(studentId, createdAt)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_academic_notifications_dedupeKey ON academic_notifications(dedupeKey)")
            }
        }

        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE semester_plans ADD COLUMN planName TEXT NOT NULL DEFAULT 'Original Plan'")
                db.execSQL("ALTER TABLE semester_plans ADD COLUMN description TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE semester_plans ADD COLUMN isActive INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE semester_plans ADD COLUMN lastModified INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE semester_plans ADD COLUMN planType TEXT NOT NULL DEFAULT 'BALANCED'")
                db.execSQL("ALTER TABLE semester_plans ADD COLUMN estimatedGraduationDate TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE semester_plans ADD COLUMN roadmapSatisfiable INTEGER NOT NULL DEFAULT 1")
                db.execSQL("UPDATE semester_plans SET planType = planStatus, planStatus = 'ALTERNATIVE', lastModified = creationDate")
                db.execSQL("UPDATE semester_plans SET isActive = 1, planStatus = 'ACTIVE', planName = 'Original Plan' WHERE planId = (SELECT p2.planId FROM semester_plans p2 WHERE p2.studentId = semester_plans.studentId ORDER BY p2.creationDate DESC, p2.planId DESC LIMIT 1)")
                db.execSQL("ALTER TABLE semester_plan_courses ADD COLUMN termTitle TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE semester_plan_courses ADD COLUMN courseTitleSnapshot TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE semester_plan_courses ADD COLUMN unitsSnapshot INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE semester_plan_courses ADD COLUMN estimatedDifficulty REAL NOT NULL DEFAULT 5.0")
                db.execSQL("ALTER TABLE semester_plan_courses ADD COLUMN offeringStatus TEXT")
                db.execSQL("ALTER TABLE semester_plan_courses ADD COLUMN offeringConfirmed INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE semester_plan_courses ADD COLUMN offeringAcademicYear TEXT")
                db.execSQL("ALTER TABLE semester_plan_courses ADD COLUMN offeringSemester TEXT")
                db.execSQL("ALTER TABLE semester_plan_courses ADD COLUMN termStressScore INTEGER NOT NULL DEFAULT 0")
                db.execSQL("UPDATE semester_plan_courses SET courseTitleSnapshot = COALESCE((SELECT title FROM courses WHERE courses.code = semester_plan_courses.courseId), courseId), unitsSnapshot = COALESCE((SELECT totalUnits FROM courses WHERE courses.code = semester_plan_courses.courseId), 0), estimatedDifficulty = COALESCE((SELECT defaultDifficulty FROM courses WHERE courses.code = semester_plan_courses.courseId), 5.0), termTitle = 'Saved Term ' || semesterNumber")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_semester_plan_courses_planId_courseId ON semester_plan_courses(planId, courseId)")
            }
        }

        private val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE students ADD COLUMN role TEXT NOT NULL DEFAULT 'STUDENT'")
                db.execSQL(
                    "INSERT OR REPLACE INTO students (studentId, email, passwordHash, passwordSalt, studentName, degreeProgram, curriculumVersion, currentYearLevel, currentSemester, confidenceLevel, role) " +
                        "VALUES ('admin', 'admin@msunaawan.edu.ph', '3idZtdz5XOT3rgyMuvq6pnElBtG/KtsXAJkCNFYkVNw=', 'c2VjdXJlYWRtaW5zYWx0MQ==', 'Curriculum Administrator', 'BS Fisheries (MSU Naawan)', 'AY 2025-2026', 1, '1st Semester', 7.0, 'ADMIN')"
                )
            }
        }

        fun getInstance(context: Context): CourseAdvisorDatabase {
            return INSTANCE ?: synchronized(this) {
                val appContext = context.applicationContext
                net.sqlcipher.database.SQLiteDatabase.loadLibs(appContext)
                val dbKey = com.courseadvisor.data.security.DatabaseKeyManager.getOrCreatePassphrase(appContext)
                com.courseadvisor.data.security.DatabaseKeyManager.prepareDatabaseFile(
                    appContext,
                    "course_advisor.db",
                    dbKey.newlyCreated
                )
                val factory = net.sqlcipher.database.SupportFactory(dbKey.passphrase)

                val instance = Room.databaseBuilder(
                    appContext,
                    CourseAdvisorDatabase::class.java,
                    "course_advisor.db"
                )
                    .openHelperFactory(factory)
                    .addMigrations(MIGRATION_4_5)
                    .addMigrations(MIGRATION_5_6)
                    .addMigrations(MIGRATION_6_7)
                    .addMigrations(MIGRATION_7_8)
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
