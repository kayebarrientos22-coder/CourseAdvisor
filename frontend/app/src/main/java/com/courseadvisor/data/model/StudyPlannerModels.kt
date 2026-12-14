package com.courseadvisor.data.model

import kotlinx.serialization.Serializable

@Serializable
data class PersonalStudySession(
    val id: String,
    val subjectCode: String,
    val title: String,
    val dayOfWeek: Int,
    val startMinute: Int,
    val durationMinutes: Int,
    val completed: Boolean = false,
    val isPersonal: Boolean = false
)

@Serializable
data class PersonalStudyGoal(
    val id: String,
    val subjectCode: String,
    val title: String,
    val targetDate: String = "",
    val durationMinutes: Int = 60,
    val completed: Boolean = false
)

@Serializable
data class PersonalAcademicActivity(
    val id: String,
    val title: String,
    val subjectCode: String = "",
    val description: String = "",
    val dueDateTime: String,
    val type: String = "Assignment",
    val reminderMinutes: Int = 1440,
    val completed: Boolean = false
)

@Serializable
data class PersonalStudyPlan(
    val sessions: List<PersonalStudySession> = emptyList(),
    val goals: List<PersonalStudyGoal> = emptyList(),
    val activities: List<PersonalAcademicActivity> = emptyList(),
    val availableHours: Int = 10,
    val preferredDays: List<Int> = listOf(1, 2, 3, 4, 5),
    val sessionMinutes: Int = 60,
    val sourcePlan: String = ""
)
