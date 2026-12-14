package com.courseadvisor.data.model

import com.courseadvisor.data.local.entity.SemesterPlanCourseEntity
import com.courseadvisor.data.local.entity.SemesterPlanEntity

data class StoredAcademicPlan(
    val plan: SemesterPlanEntity,
    val courses: List<SemesterPlanCourseEntity>
)
