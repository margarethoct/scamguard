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
    val starred: Boolean = false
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
    @Query("DELETE FROM scans WHERE id = :id")
    suspend fun delete(id: Long)
    @Query("DELETE FROM scans")
    suspend fun clear()
}

@Database(entities = [ScanRecord::class], version = 1, exportSchema = true)
abstract class ScanDatabase : RoomDatabase() {
    abstract fun scans(): ScanDao
}

class ScanRepository(private val dao: ScanDao, private val preferences: PreferenceRepository) {
    private val writes = Mutex()
    val records = dao.observe()
    suspend fun save(result: Assessment) = writes.withLock {
        if (!preferences.values.first().history || result.type == ScanType.PASSWORD) return@withLock
        dao.insert(ScanRecord(createdAt = System.currentTimeMillis(), type = result.type.name,
            risk = result.risk.name, score = result.score, indicators = result.signals.joinToString(",") { it.name }))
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
                Room.databaseBuilder(app, ScanDatabase::class.java, "scan-history.db").build().scans(),
                PreferenceRepository(app)
            ).also { instance = it }
        }
    }
}
