package nl.sarantist.csvviewer.data

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.chrono.IsoChronology
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeFormatterBuilder
import java.time.format.DateTimeParseException
import java.time.format.ResolverStyle
import nl.sarantist.csvviewer.model.Column
import nl.sarantist.csvviewer.model.DateColumn
import nl.sarantist.csvviewer.model.IntegerColumn
import nl.sarantist.csvviewer.model.TextColumn
import nl.sarantist.csvviewer.model.TypedTable
import nl.sarantist.csvviewer.parser.CsvTable

private val ISO_DATE_SPACE_TIME: DateTimeFormatter = DateTimeFormatterBuilder()
    .append(DateTimeFormatter.ISO_LOCAL_DATE)
    .appendLiteral(' ')
    .append(DateTimeFormatter.ISO_LOCAL_TIME)
    .toFormatter()
    .withResolverStyle(ResolverStyle.STRICT)
    .withChronology(IsoChronology.INSTANCE)

fun CsvTable.inferTypes(): TypedTable = TypedTable(
    columns = header.mapIndexed { index, name ->
        inferColumn(name, rows.map { row -> row[index].ifBlank { null } })
    },
    skippedRowLines = skippedRowLines
)

private fun inferColumn(name: String, values: List<String?>): Column {
    if (values.all { it == null }) return TextColumn(name, values)
    return values.parseAllOrNull(::parsePlainInteger)?.let { IntegerColumn(name, it) }
        ?: values.parseAllOrNull(::parseDateTime)?.let { DateColumn(name, it) }
        ?: TextColumn(name, values)
}

private fun <T : Any> List<String?>.parseAllOrNull(parse: (String) -> T?): List<T?>? =
    map { value -> if (value == null) null else parse(value) ?: return null }

private fun parsePlainInteger(value: String): Long? =
    value.toLongOrNull()?.takeIf { it.toString() == value }

private fun parseDateTime(value: String): LocalDateTime? =
    parseOrNull { LocalDateTime.parse(value, DateTimeFormatter.ISO_LOCAL_DATE_TIME) }
        ?: parseOrNull { LocalDate.parse(value, DateTimeFormatter.ISO_LOCAL_DATE).atStartOfDay() }
        ?: parseOrNull { LocalDateTime.parse(value, ISO_DATE_SPACE_TIME) }

private inline fun <T> parseOrNull(parse: () -> T): T? = try {
    parse()
} catch (_: DateTimeParseException) {
    null
}
