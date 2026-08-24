package com.manjurul.tasktracker.data

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao interface ProfileDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProfile(profile: ProfileEntity)
    @Query("SELECT * FROM profile LIMIT 1")
    fun getProfile(): Flow<ProfileEntity?>
    @Update
    suspend fun updateProfile(profile: ProfileEntity)
}

@Dao interface TaskDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: TaskEntity)
    @Query("SELECT * FROM tasks WHERE isActive = 1 ORDER BY id")
    fun getAllTasks(): Flow<List<TaskEntity>>
    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun deleteTask(id: String)
    @Update
    suspend fun updateTask(task: TaskEntity)
}

@Dao interface DayLogDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: DayLogEntity)
    @Query("SELECT * FROM day_logs WHERE date = :date LIMIT 1")
    suspend fun getLogByDate(date: String): DayLogEntity?
    @Query("SELECT * FROM day_logs WHERE monthYear = :monthYear ORDER BY date DESC")
    fun getLogsByMonth(monthYear: String): Flow<List<DayLogEntity>>
    @Query("SELECT * FROM day_logs WHERE year = :year ORDER BY date DESC")
    fun getLogsByYear(year: String): Flow<List<DayLogEntity>>
    @Query("SELECT DISTINCT year FROM day_logs ORDER BY year DESC")
    fun getAllYears(): Flow<List<String>>
    @Query("SELECT * FROM day_logs ORDER BY date DESC LIMIT 1000")
    fun getAllLogs(): Flow<List<DayLogEntity>>
    @Query("UPDATE day_logs SET isEdited = 1, editedDate = :editTime WHERE date = :date")
    suspend fun markAsEdited(date: String, editTime: Long)
}

@Database(entities = [ProfileEntity::class, TaskEntity::class, DayLogEntity::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun profileDao(): ProfileDao
    abstract fun taskDao(): TaskDao
    abstract fun dayLogDao(): DayLogDao
    
    companion object {
        @Volatile private var INSTANCE: AppDatabase? = null
        fun getDatabase(context: Context): AppDatabase = INSTANCE ?: synchronized(this) {
            Room.databaseBuilder(context, AppDatabase::class.java, "task_tracker_db")
                .fallbackToDestructiveMigration()
                .build()
                .also { INSTANCE = it }
        }
    }
}
