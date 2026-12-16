package nl.sarantist.csvviewer.parser

import kotlin.test.assertEquals
import org.junit.Test

private const val ROW_COUNT = 100_000

class CsvParserPerformanceTest {

    @Test(timeout = 5_000)
    fun `parses 100k rows within the timeout`() {
        val csv = buildString {
            append("\"First name\",\"Sur name\",\"Issue count\",\"Date of birth\"\r\n")
            repeat(ROW_COUNT) { index ->
                append("\"Theo $index\",\"Jansen, \"\"Jr.\"\"\",$index,\"1978-01-02T00:00:00\"\r\n")
            }
        }

        val table = parseCsv(csv.byteInputStream())

        assertEquals(ROW_COUNT, table.rows.size)
        assertEquals(
            listOf("Theo 99999", "Jansen, \"Jr.\"", "99999", "1978-01-02T00:00:00"),
            table.rows.last()
        )
        assertEquals(emptyList(), table.skippedRowLines)
    }
}
