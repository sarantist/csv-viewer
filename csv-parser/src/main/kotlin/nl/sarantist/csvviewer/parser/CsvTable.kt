package nl.sarantist.csvviewer.parser

/**
 * A parsed CSV file. Every row in [rows] has exactly as many values as [header].
 *
 * @property skippedRowLines for each row that couldn't be read, the 1-based line in the file
 * on which it starts.
 */
public data class CsvTable(
    public val header: List<String>,
    public val rows: List<List<String>>,
    public val skippedRowLines: List<Int>
)
