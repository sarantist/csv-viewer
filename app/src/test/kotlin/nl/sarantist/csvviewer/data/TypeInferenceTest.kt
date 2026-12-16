package nl.sarantist.csvviewer.data

import java.time.LocalDateTime
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import nl.sarantist.csvviewer.model.Column
import nl.sarantist.csvviewer.model.DateColumn
import nl.sarantist.csvviewer.model.IntegerColumn
import nl.sarantist.csvviewer.model.TextColumn
import nl.sarantist.csvviewer.model.TypedTable
import nl.sarantist.csvviewer.parser.CsvTable
import org.junit.Test

class TypeInferenceTest {

    @Test
    fun `infers the column types of the sample file's format`() {
        val table = CsvTable(
            header = listOf("First name", "Issue count", "Date of birth"),
            rows = listOf(
                listOf("Theo", "5", "1978-01-02T00:00:00"),
                listOf("Fiona", "7", "1950-11-12T00:00:00")
            ),
            skippedRowLines = listOf(4)
        ).inferTypes()

        assertEquals(
            TypedTable(
                columns = listOf(
                    TextColumn("First name", listOf("Theo", "Fiona")),
                    IntegerColumn("Issue count", listOf(5, 7)),
                    DateColumn(
                        "Date of birth",
                        listOf(
                            LocalDateTime.of(1978, 1, 2, 0, 0),
                            LocalDateTime.of(1950, 11, 12, 0, 0)
                        )
                    )
                ),
                skippedRowLines = listOf(4)
            ),
            table
        )
        assertEquals(2, table.rowCount)
    }

    @Test
    fun `infers an integer for whole numbers in the Long range`() {
        val column = inferColumn(
            "0",
            "-12",
            "3000000000",
            "9223372036854775807",
            "-9223372036854775808"
        )

        assertEquals(
            IntegerColumn(COLUMN, listOf(0, -12, 3_000_000_000, Long.MAX_VALUE, Long.MIN_VALUE)),
            column
        )
    }

    @Test
    fun `keeps numbers with a leading zero or plus sign as text`() {
        listOf("007", "+5", "-0", "-05").forEach { value ->
            assertEquals(TextColumn(COLUMN, listOf("1", value)), inferColumn("1", value))
        }
    }

    @Test
    fun `keeps numbers with spaces around them as text`() {
        listOf(" 7", "7 ").forEach { value ->
            assertEquals(TextColumn(COLUMN, listOf("1", value)), inferColumn("1", value))
        }
    }

    @Test
    fun `keeps numbers outside the Long range and decimals as text`() {
        listOf("9223372036854775808", "-9223372036854775809", "1.5", "1e3").forEach { value ->
            assertEquals(TextColumn(COLUMN, listOf("1", value)), inferColumn("1", value))
        }
    }

    @Test
    fun `infers text when any value doesn't fit, even in the last row`() {
        val column = inferColumn("1", "2", "3", "n/a")

        assertEquals(TextColumn(COLUMN, listOf("1", "2", "3", "n/a")), column)
    }

    @Test
    fun `turns blank cells into nulls that don't count towards the type`() {
        val column = inferColumn("5", "", "  ", "7")

        assertEquals(IntegerColumn(COLUMN, listOf(5, null, null, 7)), column)
    }

    @Test
    fun `infers text for a column with only blank cells`() {
        assertEquals(TextColumn(COLUMN, listOf(null, null)), inferColumn("", " "))
    }

    @Test
    fun `reads dates without a time as midnight`() {
        val column = inferColumn("2024-02-29", "1978-01-02T00:00")

        assertEquals(
            DateColumn(
                COLUMN,
                listOf(LocalDateTime.of(2024, 2, 29, 0, 0), LocalDateTime.of(1978, 1, 2, 0, 0))
            ),
            column
        )
    }

    @Test
    fun `reads times written after a space as well as after a T`() {
        val column = inferColumn("2024-01-02 14:30", "2024-01-02 14:30:15", "2024-01-02T14:30")

        assertEquals(
            DateColumn(
                COLUMN,
                listOf(
                    LocalDateTime.of(2024, 1, 2, 14, 30),
                    LocalDateTime.of(2024, 1, 2, 14, 30, 15),
                    LocalDateTime.of(2024, 1, 2, 14, 30)
                )
            ),
            column
        )
    }

    @Test
    fun `marks a date column as date-only when every time is midnight`() {
        val column =
            inferColumn("2024-01-02", "", "1978-01-02T00:00:00", "1950-11-12 00:00") as DateColumn

        assertTrue(column.isDateOnly)
    }

    @Test
    fun `marks a date column as date and time when any time is not midnight`() {
        val column = inferColumn("2024-01-02", "2024-01-02T14:30:15.5") as DateColumn

        assertEquals(LocalDateTime.of(2024, 1, 2, 14, 30, 15, 500_000_000), column.values[1])
        assertFalse(column.isDateOnly)
    }

    @Test
    fun `keeps impossible dates, other formats and dates with a time zone as text`() {
        listOf(
            "2023-02-29",
            "2023-02-29 10:00",
            "2024-01-02T24:00",
            "02-01-2024",
            "2024-01-02  10:00",
            "2024-01-02T10:00:00Z",
            "2024-01-02T10:00:00+01:00",
            "2024-01-02 10:00:00+01:00"
        ).forEach { value ->
            assertEquals(
                TextColumn(COLUMN, listOf("2024-01-02", value)),
                inferColumn("2024-01-02", value)
            )
        }
    }

    @Test
    fun `infers text columns without rows for a file with only a header`() {
        val table = CsvTable(listOf("a", "b"), emptyList(), emptyList()).inferTypes()

        assertEquals(
            TypedTable(
                listOf(TextColumn("a", emptyList()), TextColumn("b", emptyList())),
                emptyList()
            ),
            table
        )
        assertEquals(0, table.rowCount)
    }

    @Test
    fun `returns no columns for an empty file`() {
        val table = CsvTable(emptyList(), emptyList(), emptyList()).inferTypes()

        assertEquals(TypedTable(emptyList(), emptyList()), table)
        assertEquals(0, table.rowCount)
    }

    private fun inferColumn(vararg values: String): Column {
        val table = CsvTable(listOf(COLUMN), values.map { listOf(it) }, emptyList())
        return table.inferTypes().columns.single()
    }

    private companion object {
        const val COLUMN = "column"
    }
}
