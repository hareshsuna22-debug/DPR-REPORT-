package com.example.data

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

// --- Entities ---

@Entity(tableName = "machines")
data class MachineEntity(
    @PrimaryKey val id: String,
    val category: String,
    val type: String,
    val regd: String,
    val agency: String,
    val driverName: String,
    val driverMobile: String
)

@Entity(tableName = "dpr_entries")
data class DprEntryEntity(
    @PrimaryKey val id: String,
    val date: String,
    val machineId: String,
    val shift: String, // "day" or "night"
    val category: String,
    val machineType: String,
    val regd: String,
    val agency: String,
    val driverName: String,
    val driverMobile: String,
    val startKm: Double,
    val closeKm: Double,
    val totalKm: Double,
    val diesel: Double,
    val mileage: Double,
    val trips: Double,
    val workDesc: String,
    val status: String // "Working", "Idle", "Breakdown", "Off", or "" / "Pending"
)

@Entity(tableName = "breakdowns")
data class BreakdownEntity(
    @PrimaryKey val id: String,
    val date: String,
    val machineId: String,
    val machineName: String,
    val issue: String,
    val downtime: Double,
    val status: String, // "Pending", "In Progress", "Resolved"
    val notes: String
)

@Entity(tableName = "app_meta")
data class MetaEntity(
    @PrimaryKey val key: String,
    val value: String
)

// --- DAOs ---

@Dao
interface MachineDao {
    @Query("SELECT * FROM machines")
    fun getAllMachinesFlow(): Flow<List<MachineEntity>>

    @Query("SELECT * FROM machines")
    suspend fun getAllMachines(): List<MachineEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMachine(machine: MachineEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMachines(machines: List<MachineEntity>)

    @Query("DELETE FROM machines WHERE id = :id")
    suspend fun deleteMachineById(id: String)

    @Query("DELETE FROM machines")
    suspend fun clearMachines()
}

@Dao
interface DprEntryDao {
    @Query("SELECT * FROM dpr_entries")
    fun getAllEntriesFlow(): Flow<List<DprEntryEntity>>

    @Query("SELECT * FROM dpr_entries WHERE date = :date")
    fun getEntriesByDateFlow(date: String): Flow<List<DprEntryEntity>>

    @Query("SELECT * FROM dpr_entries WHERE date = :date")
    suspend fun getEntriesByDate(date: String): List<DprEntryEntity>

    @Query("SELECT * FROM dpr_entries")
    suspend fun getAllEntries(): List<DprEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEntry(entry: DprEntryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEntries(entries: List<DprEntryEntity>)

    @Query("DELETE FROM dpr_entries WHERE id = :id")
    suspend fun deleteEntryById(id: String)

    @Query("DELETE FROM dpr_entries")
    suspend fun clearEntries()
}

@Dao
interface BreakdownDao {
    @Query("SELECT * FROM breakdowns")
    fun getAllBreakdownsFlow(): Flow<List<BreakdownEntity>>

    @Query("SELECT * FROM breakdowns")
    suspend fun getAllBreakdowns(): List<BreakdownEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBreakdown(breakdown: BreakdownEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBreakdowns(breakdowns: List<BreakdownEntity>)

    @Query("DELETE FROM breakdowns WHERE id = :id")
    suspend fun deleteBreakdownById(id: String)

    @Query("DELETE FROM breakdowns")
    suspend fun clearBreakdowns()
}

@Dao
interface MetaDao {
    @Query("SELECT * FROM app_meta")
    fun getAllMetaFlow(): Flow<List<MetaEntity>>

    @Query("SELECT value FROM app_meta WHERE `key` = :key")
    suspend fun getValueByKey(key: String): String?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMeta(meta: MetaEntity)

    @Query("DELETE FROM app_meta")
    suspend fun clearMeta()
}

// --- AppDatabase ---

@Database(
    entities = [
        MachineEntity::class,
        DprEntryEntity::class,
        BreakdownEntity::class,
        MetaEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun machineDao(): MachineDao
    abstract fun dprEntryDao(): DprEntryDao
    abstract fun breakdownDao(): BreakdownDao
    abstract fun metaDao(): MetaDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "machinery_dpr_db"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
