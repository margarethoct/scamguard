package com.scamguard.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.scamguard.app.data.ScanRecord
import com.scamguard.app.data.ScanRepository
import com.scamguard.app.domain.Assessment
import com.scamguard.app.domain.LocalAnalysis
import com.scamguard.app.domain.MessageAnalysis
import com.scamguard.app.domain.MessageClassifier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.scamguard.app.domain.Risk
import com.scamguard.app.domain.ScanType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.async
import com.scamguard.app.data.ExternalResult
import com.scamguard.app.data.BreachResult

data class HistoryFilter(
    val search: String = "",
    val type: ScanType? = null,
    val risk: Risk? = null,
    val newest: Boolean = true
) {
    fun apply(records: List<ScanRecord>): List<ScanRecord> {
        val filtered = records.filter { record ->
            (type == null || type.name == record.type) &&
                (risk == null || record.type != ScanType.PASSWORD.name && risk.name == record.risk) &&
                (search.isBlank() || listOf(record.type, record.historyLevel(), record.historyIndex().toString())
                    .plus(record.signals().map { it.explanation }).any { it.contains(search.trim(), ignoreCase = true) })
        }
        return if (newest) filtered else filtered.asReversed()
    }
}

class ScanModel(app: Application) : AndroidViewModel(app) {
    private val repository = ScanRepository.from(app)
    val errors = Channel<Unit>(Channel.BUFFERED)
    val records = repository.records.map<List<ScanRecord>, List<ScanRecord>?> { it }
        .catch { errors.trySend(Unit) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    val filter = MutableStateFlow(HistoryFilter())
    val filtered = combine(records, filter) { items, query -> items?.let(query::apply) }

    private val classifier by lazy {
        try { app.assets.open(MessageClassifier.ASSET).use(MessageClassifier::load) }
        catch (_: Exception) { null }
    }
    private val messageAnalysis = MessageAnalysis { classifier }

    suspend fun analyze(type: ScanType, input: String): Assessment? = when (type) {
        ScanType.URL -> LocalAnalysis.url(input)
        ScanType.MESSAGE -> withContext(Dispatchers.Default) { messageAnalysis.analyze(input) }
        ScanType.PASSWORD -> LocalAnalysis.password(input)
        ScanType.DOMAIN -> Assessment(type, emptyList())
    }

    fun save(result: Assessment) = viewModelScope.async {
        try { repository.save(result) }
        catch (cancelled: CancellationException) { throw cancelled }
        catch (_: Exception) { errors.trySend(Unit); null }
    }

    suspend fun saveExternal(id: Long, result: ExternalResult) {
        try { repository.updateExternal(id, result) }
        catch (cancelled: CancellationException) { throw cancelled }
        catch (_: Exception) { errors.trySend(Unit) }
    }
    suspend fun saveBreach(id: Long, result: BreachResult) {
        try { repository.updateBreach(id, result) }
        catch (cancelled: CancellationException) { throw cancelled }
        catch (_: Exception) { errors.trySend(Unit) }
    }

    fun clear() = execute { repository.clear() }
    suspend fun delete(id: Long) = repository.delete(id)
    fun star(id: Long, value: Boolean) = execute { repository.star(id, value) }
    suspend fun get(id: Long) = repository.get(id)

    private fun execute(operation: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                operation()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                errors.trySend(Unit)
            }
        }
    }
}
