package com.courseadvisor.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.courseadvisor.core.model.CourseOffering
import com.courseadvisor.core.model.OfferingStatus

@Entity(
    tableName = "course_offerings",
    indices = [Index(value = ["courseId", "academicYear", "semester"]), Index(value = ["isCurrent"]), Index(value = ["slotKey"], unique = true)]
)
data class CourseOfferingEntity(
    @PrimaryKey val offeringId: String,
    val courseId: String,
    val courseCode: String,
    val curriculumId: String,
    val academicYear: String,
    val semester: String,
    val status: String,
    val remarks: String,
    val dataSource: String,
    val lastUpdated: Long,
    val updatedBy: String,
    val isCurrent: Boolean,
    val slotKey: String? = if (isCurrent) "$courseId|$academicYear|$semester" else null
) {
    fun toDomain() = CourseOffering(
        offeringId, courseId, courseCode, curriculumId, academicYear, semester,
        runCatching { OfferingStatus.valueOf(status) }.getOrDefault(OfferingStatus.UNCONFIRMED),
        remarks, dataSource, lastUpdated, updatedBy, isCurrent
    )

    companion object {
        fun fromDomain(offering: CourseOffering) = CourseOfferingEntity(
            offering.offeringId, offering.courseId, offering.courseCode, offering.curriculumId,
            offering.academicYear, offering.semester, offering.status.name, offering.remarks,
            offering.dataSource, offering.lastUpdated, offering.updatedBy, offering.isCurrent,
            if (offering.isCurrent) "${offering.courseId}|${offering.academicYear}|${offering.semester}" else null
        )
    }
}
