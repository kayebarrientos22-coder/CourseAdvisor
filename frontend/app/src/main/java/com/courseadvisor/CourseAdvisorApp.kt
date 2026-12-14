package com.courseadvisor

import android.app.Application
import com.courseadvisor.data.local.CourseAdvisorDatabase
import com.courseadvisor.data.repository.CourseAdvisorRepository

class CourseAdvisorApp : Application() {
    val database by lazy { CourseAdvisorDatabase.getInstance(this) }
    val repository by lazy { CourseAdvisorRepository(database, this) }

    override fun onCreate() {
        super.onCreate()
    }
}
