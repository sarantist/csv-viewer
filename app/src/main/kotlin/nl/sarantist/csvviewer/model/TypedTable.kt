package nl.sarantist.csvviewer.model

import java.time.LocalDateTime
import java.time.LocalTime

/**
 * @property skippedRowLines for each row that couldn't be read, the line in the file on which it
 * starts.
 */
data class TypedTable(val columns: List<Column>, val skippedRowLines: List<Int>) {
    val rowCount: Int get() = columns.firstOrNull()?.values?.size ?: 0
}

/** A column whose [values] hold one entry per row; null means the cell is empty. */
sealed interface Column {
    val name: String
    val values: List<Any?>
}

data class TextColumn(override val name: String, override val values: List<String?>) : Column

data class IntegerColumn(override val name: String, override val values: List<Long?>) : Column

data class DateColumn(override val name: String, override val values: List<LocalDateTime?>) :
    Column {
    val isDateOnly: Boolean = values.all { it == null || it.toLocalTime() == LocalTime.MIDNIGHT }
}
