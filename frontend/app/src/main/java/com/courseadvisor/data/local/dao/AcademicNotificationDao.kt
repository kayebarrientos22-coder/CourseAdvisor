package com.courseadvisor.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.courseadvisor.data.local.entity.AcademicNotificationEntity

@Dao
interface AcademicNotificationDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(notification: AcademicNotificationEntity): Long

    @Query("SELECT * FROM academic_notifications WHERE studentId = :studentId ORDER BY createdAt DESC")
    suspend fun getForStudent(studentId: String): List<AcademicNotificationEntity>

    @Query("UPDATE academic_notifications SET isRead = 1 WHERE studentId = :studentId AND notificationId = :notificationId")
    suspend fun markRead(studentId: String, notificationId: String)

    @Query("UPDATE academic_notifications SET isRead = 1 WHERE studentId = :studentId")
    suspend fun markAllRead(studentId: String)

    @Query("DELETE FROM academic_notifications WHERE studentId = :studentId AND notificationId = :notificationId")
    suspend fun delete(studentId: String, notificationId: String)
}
