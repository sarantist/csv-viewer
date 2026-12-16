package nl.sarantist.csvviewer.ui

import java.time.LocalDateTime
import java.util.Locale
import kotlin.test.assertEquals
import kotlin.test.assertNull
import nl.sarantist.csvviewer.model.DateColumn
import nl.sarantist.csvviewer.model.IntegerColumn
import nl.sarantist.csvviewer.model.TextColumn
import org.junit.Test

private val BIRTH_DATES = DateColumn(
    "Date of birth",
    listOf(LocalDateTime.of(1978, 1, 2, 0, 0), null)
)
private val TIMESTAMPS = DateColumn(
    "Created",
    listOf(LocalDateTime.of(1978, 1, 2, 14, 30), LocalDateTime.of(1950, 11, 12, 0, 0))
)

class CellFormatterTest {

    private val formatter = CellFormatter(Locale.UK)

    @Test
    fun `shows text and integers exactly as they are`() {
        assertEquals(" de Vries", formatter.text(TextColumn("Sur name", listOf(" de Vries")), 0))
        assertEquals("-7", formatter.text(IntegerColumn("Issue count", listOf(-7)), 0))
        assertEquals("3000000000", formatter.text(IntegerColumn("Id", listOf(3_000_000_000)), 0))
    }

    @Test
    fun `shows a date-only column without a time`() {
        assertEquals("2 Jan 1978", formatter.text(BIRTH_DATES, 0))
    }

    @Test
    fun `shows the time in every row of a column that has times`() {
        assertEquals("2 Jan 1978, 14:30:00", formatter.text(TIMESTAMPS, 0))
        assertEquals("12 Nov 1950, 00:00:00", formatter.text(TIMESTAMPS, 1))
    }

    @Test
    fun `formats dates for the given locale`() {
        assertEquals("Jan 2, 1978", CellFormatter(Locale.US).text(BIRTH_DATES, 0))
    }

    @Test
    fun `gives empty cells no text`() {
        assertNull(formatter.text(TextColumn("Sur name", listOf(null)), 0))
        assertNull(formatter.text(IntegerColumn("Issue count", listOf(null)), 0))
        assertNull(formatter.text(BIRTH_DATES, 1))
    }

    @Test
    fun `spells out dates for screen readers`() {
        assertEquals("2 January 1978", formatter.contentDescription(BIRTH_DATES, 0))
        assertEquals("2 January 1978, 14:30:00", formatter.contentDescription(TIMESTAMPS, 0))
    }

    @Test
    fun `lets screen readers read other cells as shown`() {
        assertNull(formatter.contentDescription(TextColumn("Sur name", listOf("Jansen")), 0))
        assertNull(formatter.contentDescription(IntegerColumn("Issue count", listOf(5)), 0))
        assertNull(formatter.contentDescription(BIRTH_DATES, 1))
    }
}
