package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "active_run")
data class ActiveRunEntity(
    @PrimaryKey val slotId: Int = 1,
    val stateJson: String,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "meta_progress")
data class MetaProgressEntity(
    @PrimaryKey val id: Int = 1,
    val mallStamps: Int = 2,
    val maxUnlockedAscension: Int = 0,
    val bestEndlessZone: Int = 1,
    val unlockedVipPerksCsv: String = "",
    val discoveredRelicsCsv: String = "prism_splitter,slap_bracelet,turbo_joystick"
)

@Entity(tableName = "run_history")
data class RunHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val victory: Boolean,
    val zoneReached: Int,
    val ascensionLevel: Int,
    val finalScore: Long,
    val ticketsCollected: Int,
    val relicCount: Int,
    val summaryNote: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "debug_tuning")
data class DebugTuningEntity(
    @PrimaryKey val id: Int = 1,
    val tuningJson: String,
    val updatedAt: Long = System.currentTimeMillis()
)

@Dao
interface TokenSpireDao {
    @Query("SELECT * FROM active_run WHERE slotId = 1")
    fun observeActiveRun(): Flow<ActiveRunEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveActiveRun(entity: ActiveRunEntity)

    @Query("DELETE FROM active_run WHERE slotId = 1")
    suspend fun clearActiveRun()

    @Query("SELECT * FROM meta_progress WHERE id = 1")
    fun observeMetaProgress(): Flow<MetaProgressEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveMetaProgress(entity: MetaProgressEntity)

    @Query("SELECT * FROM run_history ORDER BY finalScore DESC, timestamp DESC LIMIT 25")
    fun observeTopRuns(): Flow<List<RunHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRunHistory(entity: RunHistoryEntity)

    @Query("SELECT * FROM debug_tuning WHERE id = 1")
    fun observeDebugTuning(): Flow<DebugTuningEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveDebugTuning(entity: DebugTuningEntity)
}

@Database(
    entities = [
        ActiveRunEntity::class,
        MetaProgressEntity::class,
        RunHistoryEntity::class,
        DebugTuningEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class TokenSpireDatabase : RoomDatabase() {
    abstract fun dao(): TokenSpireDao

    companion object {
        @Volatile private var INSTANCE: TokenSpireDatabase? = null

        fun getInstance(context: Context): TokenSpireDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    TokenSpireDatabase::class.java,
                    "token_spire_n64.db"
                ).fallbackToDestructiveMigration(true).build().also { INSTANCE = it }
            }
        }
    }
}
