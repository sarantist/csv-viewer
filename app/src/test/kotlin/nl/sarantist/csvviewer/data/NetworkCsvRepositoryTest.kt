package nl.sarantist.csvviewer.data

import java.io.IOException
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.SocketEffect
import nl.sarantist.csvviewer.model.IntegerColumn
import nl.sarantist.csvviewer.model.TextColumn
import nl.sarantist.csvviewer.model.TypedTable
import nl.sarantist.csvviewer.parser.CsvFormatException
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Before
import org.junit.Test

private const val CSV = "\"First name\",\"Issue count\"\r\n\"Theo\",5\r\n\"Fiona\",7\r\n"

class NetworkCsvRepositoryTest {

    private val server = MockWebServer()

    @Before
    fun startServer() {
        server.start()
    }

    @After
    fun stopServer() {
        server.close()
    }

    @Test
    fun `downloads the file from the configured URL and types its columns`() = runTest {
        server.enqueue(MockResponse(body = CSV))

        val table = repository().loadTable()

        assertEquals(
            TypedTable(
                columns = listOf(
                    TextColumn("First name", listOf("Theo", "Fiona")),
                    IntegerColumn("Issue count", listOf(5, 7))
                ),
                skippedRowLines = emptyList()
            ),
            table
        )
        assertEquals("/issues.csv", server.takeRequest().url.encodedPath)
    }

    @Test
    fun `returns an empty table when the file is empty`() = runTest {
        server.enqueue(MockResponse(body = ""))

        assertEquals(TypedTable(emptyList(), emptyList()), repository().loadTable())
    }

    @Test
    fun `throws when the server responds with an error status`() = runTest {
        server.enqueue(MockResponse(code = 404))

        assertFailsWith<IOException> { repository().loadTable() }
    }

    @Test
    fun `throws instead of returning part of the file when the connection drops`() = runTest {
        server.enqueue(
            MockResponse.Builder()
                .body(CSV)
                .onResponseBody(SocketEffect.ShutdownConnection)
                .build()
        )

        assertFailsWith<IOException> { repository().loadTable() }
    }

    @Test
    fun `throws when the file's header can't be read`() = runTest {
        server.enqueue(MockResponse(body = "a,\"b\"c\r\n1,2\r\n"))

        assertFailsWith<CsvFormatException> { repository().loadTable() }
    }

    private fun repository() = NetworkCsvRepository(
        client = OkHttpClient(),
        csvUrl = server.url("/issues.csv"),
        ioDispatcher = Dispatchers.IO
    )
}
