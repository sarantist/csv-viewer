package nl.sarantist.csvviewer.data

import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import nl.sarantist.csvviewer.di.CsvUrl
import nl.sarantist.csvviewer.di.IoDispatcher
import nl.sarantist.csvviewer.model.TypedTable
import nl.sarantist.csvviewer.parser.parseCsv
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.coroutines.executeAsync

class NetworkCsvRepository @Inject constructor(
    private val client: OkHttpClient,
    @CsvUrl private val csvUrl: HttpUrl,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher
) : CsvRepository {

    override suspend fun loadTable(): TypedTable = withContext(ioDispatcher) {
        client.newCall(Request(csvUrl)).executeAsync().use { response ->
            if (!response.isSuccessful) throw IOException("Unexpected HTTP status ${response.code}")
            parseCsv(response.body.byteStream()).inferTypes()
        }
    }
}
