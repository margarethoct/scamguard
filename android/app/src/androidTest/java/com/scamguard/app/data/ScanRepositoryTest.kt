package com.scamguard.app.data

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.scamguard.app.domain.LocalAnalysis
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class ScanRepositoryTest {
    @Test fun storesOnlySummariesAndPersistsUpdatesAcrossReopen() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val prefs = PreferenceRepository(context)
        val original = prefs.values.first().history
        val name = "history-test-${UUID.randomUUID()}.db"
        fun open() = Room.databaseBuilder(context, ScanDatabase::class.java, name).build()
        suspend fun <T> withDatabase(block: suspend (ScanDatabase) -> T): T {
            val database = open()
            return try { block(database) } finally { database.close() }
        }
        try {
            val id = withDatabase { db ->
                val repository = ScanRepository(db.scans(), prefs)
                repository.setEnabled(true)
                repository.save(LocalAnalysis.url("http://example.org/?token=test-fixture")!!)
                val password = checkNotNull(repository.save(LocalAnalysis.password("password123")))
                repository.updateBreach(password, BreachResult.Found(42))
                repository.updateBreach(password, BreachResult.Found(42))
                val summary = checkNotNull(repository.get(password))
                assertEquals("PASSWORD", summary.type)
                assertEquals("", summary.indicators)
                assertEquals("FOUND", summary.breachStatus)
                assertEquals(42L, summary.breachCount)
                assertEquals(2, repository.records.first().size)
                assertTrue(!summary.toString().contains("password123"))
                repository.setEnabled(false)
                assertNull(repository.save(LocalAnalysis.password("unsaved password fixture")))
                repository.updateBreach(password, BreachResult.Unavailable)
                assertEquals("FOUND", repository.get(password)?.breachStatus)
                repository.save(LocalAnalysis.message("Send your OTP immediately."))
                val record = repository.records.first().single { it.type == "URL" }
                assertEquals("URL", record.type)
                assertEquals("HTTP", record.indicators)
                repository.star(record.id, true)
                record.id
            }
            withDatabase { db ->
                val repository = ScanRepository(db.scans(), prefs)
                assertTrue(repository.get(id)!!.starred)
                val password = repository.records.first().single { it.type == "PASSWORD" }
                assertEquals(42L, password.breachCount)
                repository.delete(password.id)
                repository.delete(id)
                assertNull(repository.get(id))
                repository.setEnabled(true)
                repository.save(LocalAnalysis.message("Please send your OTP."))
                assertEquals(1, repository.records.first().size)
                repository.clear()
                assertTrue(repository.records.first().isEmpty())
            }
        } finally {
            prefs.history(original)
            context.deleteDatabase(name)
        }
        Unit
    }
}
