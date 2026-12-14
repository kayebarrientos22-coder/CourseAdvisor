package com.courseadvisor.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.courseadvisor.core.model.Course
import com.courseadvisor.core.model.SemesterTerm

@Entity(
    tableName = "courses",
    indices = [Index(value = ["code"], unique = true)]
)
data class CourseEntity(
    @PrimaryKey
    val courseId: String,
    val code: String,
    val title: String,
    val lectureUnits: Int,
    val laboratoryUnits: Int,
    val totalUnits: Int,
    val curriculumYearLevel: Int,
    val curriculumSemester: String,
    val courseDescription: String = "",
    val defaultDifficulty: Double = 5.0,
    val isMandatoryElective: Boolean = false,
    val electiveNotes: String? = null
) {
    fun toDomain(prerequisites: List<String> = emptyList()): Course {
        return Course(
            id = courseId,
            code = code,
            title = title,
            lectureUnits = lectureUnits,
            labUnits = laboratoryUnits,
            totalUnits = totalUnits,
            curriculumTerm = SemesterTerm.fromCode(curriculumSemester),
            prerequisites = prerequisites,
            description = courseDescription,
            defaultDifficulty = defaultDifficulty,
            isMandatoryElective = isMandatoryElective,
            electiveNotes = electiveNotes
        )
    }

    companion object {
        fun fromDomain(course: Course): CourseEntity {
            val (year, _) = when (course.curriculumTerm) {
                SemesterTerm.YEAR1_SEM1, SemesterTerm.YEAR1_SEM2 -> 1 to 1
                SemesterTerm.YEAR2_SEM1, SemesterTerm.YEAR2_SEM2 -> 2 to 1
                SemesterTerm.YEAR3_SEM1, SemesterTerm.YEAR3_SEM2, SemesterTerm.YEAR3_SUMMER -> 3 to 1
                SemesterTerm.YEAR4_SEM1, SemesterTerm.YEAR4_SEM2 -> 4 to 1
            }
            return CourseEntity(
                courseId = course.id,
                code = course.code,
                title = course.title,
                lectureUnits = course.lectureUnits,
                laboratoryUnits = course.labUnits,
                totalUnits = course.totalUnits,
                curriculumYearLevel = year,
                curriculumSemester = course.curriculumTerm.name,
                courseDescription = course.description,
                defaultDifficulty = course.defaultDifficulty,
                isMandatoryElective = course.isMandatoryElective,
                electiveNotes = course.electiveNotes
            )
        }
    }
}
