package com.courseadvisor.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.courseadvisor.core.model.SharedPlan
import kotlinx.serialization.json.Json

@Entity(tableName = "shared_plans")
data class SharedPlanRecordEntity(
    @PrimaryKey
    val planId: String,
    val studentName: String,
    val degreeProgram: String,
    val curriculumVersion: String,
    val createdAt: Long,
    val status: String,
    val totalCredits: Int,
    val totalTerms: Int,
    val planJson: String
) {
    fun toDomain(json: Json = Json { ignoreUnknownKeys = true }): SharedPlan =
        json.decodeFromString(SharedPlan.serializer(), planJson)

    companion object {
        fun fromDomain(plan: SharedPlan, json: Json = Json { ignoreUnknownKeys = true }): SharedPlanRecordEntity =
            SharedPlanRecordEntity(
                planId = plan.planId,
                studentName = plan.studentName,
                degreeProgram = plan.degreeProgram,
                curriculumVersion = plan.curriculumVersion,
                createdAt = plan.createdAt,
                status = plan.status.name,
                totalCredits = plan.totalCredits,
                totalTerms = plan.terms.size,
                planJson = json.encodeToString(SharedPlan.serializer(), plan)
            )
    }
}
