package com.scamguard.app.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import com.scamguard.app.domain.Assessment
import com.scamguard.app.domain.ScanType
import com.scamguard.app.domain.Signal
import com.scamguard.app.domain.HybridRisk
import androidx.room.ColumnInfo
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

@Entity(tableName = "scans", indices = [Index("createdAt"), Index("type", "risk", "createdAt")])
data class ScanRecord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val createdAt: Long,
    val type: String,
    val risk: String,
    val score: Int,
    val indicators: String,
    val starred: Boolean = false,
    @ColumnInfo(defaultValue = "'NOT_PERFORMED'") val reputation: String = "NOT_PERFORMED",
    @ColumnInfo(defaultValue = "'NOT_PERFORMED'") val rdap: String = "NOT_PERFORMED",
    @ColumnInfo(defaultValue = "'LOCAL_ONLY'") val completeness: String = "LOCAL_ONLY",
    @ColumnInfo(defaultValue = "''") val threats: String = "",
    val combined: Int? = null,
    @ColumnInfo(defaultValue = "'NOT_PERFORMED'") val breachStatus: String = "NOT_PERFORMED",
    val breachCount: Long? = null,
    @ColumnInfo(defaultValue = "'LEGACY'") val messageMethod: String = "LEGACY"
) {
    fun signals() = indicators.split(',').mapNotNull { name -> Signal.entries.find { it.name == name } }
}

@Dao
interface ScanDao {
    @Insert suspend fun insert(scan: ScanRecord): Long
    @Query("SELECT * FROM scans ORDER BY createdAt DESC, id DESC")
    fun observe(): kotlinx.coroutines.flow.Flow<List<ScanRecord>>
    @Query("SELECT * FROM scans WHERE id = :id")
    suspend fun get(id: Long): ScanRecord?
    @Query("UPDATE scans SET starred = :starred WHERE id = :id")
    suspend fun star(id: Long, starred: Boolean)
    @Query("UPDATE scans SET risk = :risk, reputation = :reputation, rdap = :rdap, completeness = :completeness, threats = :threats, combined = :combined WHERE id = :id")
    suspend fun updateExternal(id: Long, risk: String, reputation: String, rdap: String,
        completeness: String, threats: String, combined: Int?)
    @Query("UPDATE scans SET breachStatus = :status, breachCount = :count WHERE id = :id AND type = 'PASSWORD'")
    suspend fun updateBreach(id: Long, status: String, count: Long?)
    @Query("DELETE FROM scans WHERE id = :id")
    suspend fun delete(id: Long)
    @Query("DELETE FROM scans")
    suspend fun clear()
}

@Database(entities = [ScanRecord::class], version = 3, exportSchema = true)
abstract class ScanDatabase : RoomDatabase() {
    abstract fun scans(): ScanDao
    companion object {
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE scans ADD COLUMN breachStatus TEXT NOT NULL DEFAULT 'NOT_PERFORMED'")
                db.execSQL("ALTER TABLE scans ADD COLUMN breachCount INTEGER")
                db.execSQL("ALTER TABLE scans ADD COLUMN messageMethod TEXT NOT NULL DEFAULT 'LEGACY'")
            }
        }
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE scans ADD COLUMN reputation TEXT NOT NULL DEFAULT 'NOT_PERFORMED'")
                db.execSQL("ALTER TABLE scans ADD COLUMN rdap TEXT NOT NULL DEFAULT 'NOT_PERFORMED'")
                db.execSQL("ALTER TABLE scans ADD COLUMN completeness TEXT NOT NULL DEFAULT 'LOCAL_ONLY'")
                db.execSQL("ALTER TABLE scans ADD COLUMN threats TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE scans ADD COLUMN combined INTEGER")
            }
        }
    }
}

class ScanRepository(private val dao: ScanDao, private val preferences: PreferenceRepository) {
    private val writes = Mutex()
    val records = dao.observe()
    suspend fun save(result: Assessment): Long? = writes.withLock {
        if (!preferences.values.first().history) return@withLock null
        dao.insert(ScanRecord(createdAt = System.currentTimeMillis(), type = result.type.name,
            risk = result.risk.name, score = result.score, indicators = if (result.type == ScanType.PASSWORD) "" else result.signals.joinToString(",") { it.name },
            messageMethod = result.messageMethod.name))
    }
    suspend fun updateBreach(id: Long, result: BreachResult) = writes.withLock {
        if (!preferences.values.first().history) return@withLock
        val status = when (result) {
            is BreachResult.Found -> "FOUND"
            BreachResult.NotFound -> "NOT_FOUND"
            BreachResult.Unavailable -> "UNAVAILABLE"
        }
        dao.updateBreach(id, status, (result as? BreachResult.Found)?.count)
    }

    suspend fun updateExternal(id: Long, result: ExternalResult) = writes.withLock {
        if (!preferences.values.first().history) return@withLock
        val record = dao.get(id) ?: return@withLock
        val data = (result as? ExternalResult.Checked)?.data
        val failure = (result as? ExternalResult.Failed)?.status ?: "NOT_PERFORMED"
        val domain = record.type == ScanType.DOMAIN.name
        val reputation = if (domain) "NOT_PERFORMED" else data?.reputation?.status ?: failure
        val rdap = data?.rdap?.status ?: failure
        val hybrid = HybridRisk.evaluate(record.score, reputation, rdap)
        dao.updateExternal(id, if (domain) record.risk else hybrid.risk.name, reputation, rdap,
            if (domain && rdap == "AVAILABLE") "COMPLETE" else hybrid.completeness,
            data?.reputation?.threats.orEmpty().joinToString(","), hybrid.combined)
    }

    suspend fun setEnabled(enabled: Boolean) = writes.withLock { preferences.history(enabled) }
    suspend fun get(id: Long) = dao.get(id)
    suspend fun star(id: Long, value: Boolean) = writes.withLock { dao.star(id, value) }
    suspend fun delete(id: Long) = writes.withLock { dao.delete(id) }
    suspend fun clear() = writes.withLock { dao.clear() }

    companion object {
        @Volatile private var instance: ScanRepository? = null

        fun from(context: Context): ScanRepository = instance ?: synchronized(this) {
            val app = context.applicationContext
            instance ?: ScanRepository(
                Room.databaseBuilder(app, ScanDatabase::class.java, "scan-history.db").addMigrations(ScanDatabase.MIGRATION_1_2, ScanDatabase.MIGRATION_2_3).build().scans(),
                PreferenceRepository(app)
            ).also { instance = it }
        }
    }
}
