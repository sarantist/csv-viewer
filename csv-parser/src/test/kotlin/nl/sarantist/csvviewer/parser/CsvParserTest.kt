package nl.sarantist.csvviewer.parser

import java.io.FilterInputStream
import java.io.InputStream
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import org.junit.Test

class CsvParserTest {

    @Test
    fun `reads the header and rows of the sample file's format`() {
        val table = parse(
            "\"First name\",\"Sur name\",\"Issue count\",\"Date of birth\"\r\n" +
                "\"Theo\",\"Jansen\",5,\"1978-01-02T00:00:00\"\r\n" +
                "\"Fiona\",\"de Vries\",7,\"1950-11-12T00:00:00\"\r\n"
        )

        assertEquals(
            CsvTable(
                header = listOf("First name", "Sur name", "Issue count", "Date of birth"),
                rows = listOf(
                    listOf("Theo", "Jansen", "5", "1978-01-02T00:00:00"),
                    listOf("Fiona", "de Vries", "7", "1950-11-12T00:00:00")
                ),
                skippedRowLines = emptyList()
            ),
            table
        )
    }

    @Test
    fun `accepts CRLF, LF and CR line endings`() {
        val table = parse("a,b\r\n1,2\n3,4\r5,6\r\n")

        assertEquals(listOf(listOf("1", "2"), listOf("3", "4"), listOf("5", "6")), table.rows)
    }

    @Test
    fun `reads the last row without a final line break`() {
        val table = parse("a,b\r\n1,2")

        assertEquals(listOf(listOf("1", "2")), table.rows)
    }

    @Test
    fun `unescapes quoted fields with commas, quotes and line breaks`() {
        val table = parse(
            "a,b,c,d\r\n" +
                "\"x,y\",\"say \"\"hi\"\"\",\"one\r\ntwo\",\"three\nfour\"\r\n"
        )

        assertEquals(listOf(listOf("x,y", "say \"hi\"", "one\r\ntwo", "three\nfour")), table.rows)
    }

    @Test
    fun `keeps empty fields`() {
        val table = parse("a,b,c\r\n,\"\",\r\n")

        assertEquals(listOf(listOf("", "", "")), table.rows)
    }

    @Test
    fun `keeps spaces and quotes inside unquoted fields as they are`() {
        val table = parse("a,b\r\n x ,5\"\r\n")

        assertEquals(listOf(listOf(" x ", "5\"")), table.rows)
    }

    @Test
    fun `skips a byte order mark and decodes UTF-8`() {
        val table = parse("\uFEFFname\r\nJosé 😀\r\n")

        assertEquals(CsvTable(listOf("name"), listOf(listOf("José 😀")), emptyList()), table)
    }

    @Test
    fun `ignores blank lines`() {
        val table = parse("\r\na,b\r\n\r\n1,2\n\n")

        assertEquals(CsvTable(listOf("a", "b"), listOf(listOf("1", "2")), emptyList()), table)
    }

    @Test
    fun `skips rows with a different number of values and reports their lines`() {
        val table = parse("a,b\r\n1,2\r\n3\r\n4,5,6\r\n7,8\r\n")

        assertEquals(listOf(listOf("1", "2"), listOf("7", "8")), table.rows)
        assertEquals(listOf(3, 4), table.skippedRowLines)
    }

    @Test
    fun `counts file lines for skipped rows after multi-line values and blank lines`() {
        val table = parse("a,b\r\n\"x\r\ny\",1\r\nbad\r\n\r\nbad\r\n")

        assertEquals(listOf(listOf("x\r\ny", "1")), table.rows)
        assertEquals(listOf(4, 6), table.skippedRowLines)
    }

    @Test
    fun `skips a row with text after a closing quote`() {
        val table = parse("a,b\r\n\"x\"y,1\r\n2,3\r\n")

        assertEquals(listOf(listOf("2", "3")), table.rows)
        assertEquals(listOf(2), table.skippedRowLines)
    }

    @Test
    fun `skips only the first line of a row whose quote is never closed`() {
        val table = parse("a,b\r\n1,\"oops\r\n3,4\r\n5,6\r\n")

        assertEquals(listOf(listOf("3", "4"), listOf("5", "6")), table.rows)
        assertEquals(listOf(2), table.skippedRowLines)
    }

    @Test
    fun `skips only the lines with stray quotes when they pair up across rows`() {
        val table = parse("id,name\r\n5,\"Smith\r\n6,Jones\r\n7,\"Doe\r\n8,Bakker\r\n")

        assertEquals(listOf(listOf("6", "Jones"), listOf("8", "Bakker")), table.rows)
        assertEquals(listOf(2, 4), table.skippedRowLines)
    }

    @Test
    fun `returns an empty table for empty input`() {
        assertEquals(CsvTable(emptyList(), emptyList(), emptyList()), parse(""))
    }

    @Test
    fun `returns no rows for a file with only a header`() {
        assertEquals(CsvTable(listOf("a", "b"), emptyList(), emptyList()), parse("a,b\r\n"))
    }

    @Test
    fun `throws when the header can't be read`() {
        assertFailsWith<CsvFormatException> { parse("a,\"b\"c\r\n1,2\r\n") }
    }

    @Test
    fun `reads input that arrives one byte at a time`() {
        val csv = "\uFEFFname,note\r\n\"José\",\"😀 \"\"quoted\"\"\r\nnext line\"\r\n"

        val table = parseCsv(OneByteAtATimeInputStream(csv.byteInputStream()))

        assertEquals(
            CsvTable(
                header = listOf("name", "note"),
                rows = listOf(listOf("José", "😀 \"quoted\"\r\nnext line")),
                skippedRowLines = emptyList()
            ),
            table
        )
    }

    private fun parse(csv: String): CsvTable = parseCsv(csv.byteInputStream())

    private class OneByteAtATimeInputStream(input: InputStream) : FilterInputStream(input) {
        override fun read(b: ByteArray, off: Int, len: Int): Int = super.read(b, off, minOf(len, 1))

        override fun available(): Int = 0
    }
}
