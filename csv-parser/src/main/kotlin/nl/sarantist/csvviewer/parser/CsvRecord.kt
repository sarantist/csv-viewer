package nl.sarantist.csvviewer.parser

internal sealed interface CsvRecord {
    val line: Int

    data class WellFormed(override val line: Int, val values: List<String>) : CsvRecord

    data class Malformed(override val line: Int) : CsvRecord
}
