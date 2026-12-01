package com.livetracker.app

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase

@Entity(tableName = "sessions")
data class SessionHistory(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val startTimeMillis: Long,
    val endTimeMillis: Long,
    val type: String, // DATA or WIFI
    val bytesUsed: Long,
    val peakDownloadSpeed: Long
)

@Dao
interface SessionDao {
    @Insert
    fun insert(session: SessionHistory)

    @Query("SELECT * FROM sessions ORDER BY startTimeMillis DESC")
    fun getAll(): List<SessionHistory>

    @Query("SELECT * FROM sessions WHERE startTimeMillis >= :fromMillis ORDER BY startTimeMillis DESC")
    fun getSince(fromMillis: Long): List<SessionHistory>

    @Query("DELETE FROM sessions")
    fun clearAll()
}

@Database(entities = [SessionHistory::class], version = 1, exportSchema = false)
abstract class HistoryDatabase : RoomDatabase() {
    abstract fun dao(): SessionDao

    companion object {
        @Volatile private var INSTANCE: HistoryDatabase? = null
        fun get(context: Context): HistoryDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    HistoryDatabase::class.java, "live_tracker_history.db"
                ).allowMainThreadQueries().fallbackToDestructiveMigration().build().also { INSTANCE = it }
            }
    }
}
