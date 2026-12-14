package com.courseadvisor.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.courseadvisor.data.local.entity.SharedPlanRecordEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SharedPlanDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdatePlan(plan: SharedPlanRecordEntity)

    @Query("SELECT * FROM shared_plans ORDER BY createdAt DESC")
    fun getAllSharedPlansFlow(): Flow<List<SharedPlanRecordEntity>>

    @Query("SELECT * FROM shared_plans ORDER BY createdAt DESC")
    suspend fun getAllSharedPlans(): List<SharedPlanRecordEntity>

    @Query("SELECT * FROM shared_plans WHERE planId = :planId LIMIT 1")
    suspend fun getPlanById(planId: String): SharedPlanRecordEntity?

    @Query("DELETE FROM shared_plans WHERE planId = :planId")
    suspend fun deletePlan(planId: String)
}
