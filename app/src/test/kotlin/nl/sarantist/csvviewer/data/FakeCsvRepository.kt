package nl.sarantist.csvviewer.data

import java.io.IOException
import kotlinx.coroutines.channels.Channel
import nl.sarantist.csvviewer.model.TypedTable

/** Each [loadTable] call waits until the test answers it with [succeed] or [fail]. */
class FakeCsvRepository : CsvRepository {

    private val results = Channel<Result<TypedTable>>(Channel.UNLIMITED)

    fun succeed(table: TypedTable) {
        results.trySend(Result.success(table))
    }

    fun fail() {
        results.trySend(Result.failure(IOException("Fake download failure")))
    }

    override suspend fun loadTable(): TypedTable = results.receive().getOrThrow()
}
