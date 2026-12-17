package nl.sarantist.csvviewer.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import nl.sarantist.csvviewer.model.Column
import nl.sarantist.csvviewer.model.DateColumn
import nl.sarantist.csvviewer.model.IntegerColumn
import nl.sarantist.csvviewer.model.TextColumn

class CellFormatter(locale: Locale) {

    private val date = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale)
    private val dateTime =
        DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM).withLocale(locale)
    private val spokenDate = DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(locale)
    private val spokenDateTime = DateTimeFormatter
        .ofLocalizedDateTime(FormatStyle.LONG, FormatStyle.MEDIUM)
        .withLocale(locale)

    fun text(column: Column, row: Int): String? = when (column) {
        is TextColumn -> column.values[row]

        is IntegerColumn -> column.values[row]?.toString()

        is DateColumn -> column.values[row]?.let { value ->
            (if (column.isDateOnly) date else dateTime).format(value)
        }
    }

    /** What a screen reader says instead of [text], or null if it can read [text] as it is. */
    fun contentDescription(column: Column, row: Int): String? = when (column) {
        is DateColumn -> column.values[row]?.let { value ->
            (if (column.isDateOnly) spokenDate else spokenDateTime).format(value)
        }

        else -> null
    }
}

@Composable
fun rememberCellFormatter(): CellFormatter {
    val locale = LocalConfiguration.current.locales[0]
    return remember(locale) { CellFormatter(locale) }
}
