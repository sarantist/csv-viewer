package nl.sarantist.csvviewer.parser

import java.io.InputStream

/**
 * Reads UTF-8 CSV as described in RFC 4180, also accepting LF or CR line endings and a byte
 * order mark. The first row is the header. Rows with broken quoting or a different number of
 * values than the header are skipped and reported in [CsvTable.skippedRowLines].
 *
 * Reads [input] as a stream and does not close it.
 *
 * @throws CsvFormatException if the header row can't be read.
 */
public fun parseCsv(input: InputStream): CsvTable {
    val records = CsvRecordReader(input.reader(Charsets.UTF_8))
    val header = when (val first = records.next()) {
        null -> return CsvTable(emptyList(), emptyList(), emptyList())
        is CsvRecord.Malformed -> throw CsvFormatException("Malformed header on line ${first.line}")
        is CsvRecord.WellFormed -> first.values
    }
    val rows = mutableListOf<List<String>>()
    val skippedRowLines = mutableListOf<Int>()
    generateSequence(records::next).forEach { record ->
        if (record is CsvRecord.WellFormed && record.values.size == header.size) {
            rows.add(record.values)
        } else {
            skippedRowLines.add(record.line)
        }
    }
    return CsvTable(header, rows, skippedRowLines)
}
