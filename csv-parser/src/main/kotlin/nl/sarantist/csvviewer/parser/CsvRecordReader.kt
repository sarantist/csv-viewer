package nl.sarantist.csvviewer.parser

import java.io.Reader

private const val COMMA = ','.code
private const val QUOTE = '"'.code
private const val CR = '\r'.code
private const val LF = '\n'.code
private const val BYTE_ORDER_MARK = '\uFEFF'.code

internal class CsvRecordReader(reader: Reader) {
    private val source = CharSource(reader)
    private val field = StringBuilder()
    private var line = 1
    private var laterLinesOfRecord: StringBuilder? = null

    init {
        if (source.peek() == BYTE_ORDER_MARK) source.read()
    }

    fun next(): CsvRecord? {
        laterLinesOfRecord = null
        skipBlankLines()
        return if (source.peek() == END_OF_INPUT) null else readRecord()
    }

    private fun readRecord(): CsvRecord {
        val firstLine = line
        val values = mutableListOf<String>()
        var wellFormed = true
        do {
            if (!readField()) wellFormed = false
            values.add(field.toString())
        } while (readComma())
        if (isLineBreak(source.peek())) readLineBreak()
        if (wellFormed) return CsvRecord.WellFormed(firstLine, values)
        rereadLaterLines(firstLine)
        return CsvRecord.Malformed(firstLine)
    }

    private fun rereadLaterLines(firstLine: Int) {
        val laterLines = laterLinesOfRecord ?: return
        source.pushBack(laterLines)
        line = firstLine + 1
    }

    private fun skipBlankLines() {
        while (isLineBreak(source.peek())) readLineBreak()
    }

    private fun readField(): Boolean {
        field.setLength(0)
        if (source.peek() != QUOTE) {
            readUnquotedText()
            return true
        }
        read()
        return readQuotedText()
    }

    private fun readUnquotedText() {
        while (!isFieldEnd(source.peek())) field.append(read().toChar())
    }

    private fun readQuotedText(): Boolean {
        while (true) {
            when (source.peek()) {
                END_OF_INPUT -> return false

                QUOTE -> {
                    read()
                    if (source.peek() != QUOTE) return readAfterClosingQuote()
                    field.append(read().toChar())
                }

                CR, LF -> {
                    field.append(readLineBreak())
                    if (laterLinesOfRecord == null) laterLinesOfRecord = StringBuilder()
                }

                else -> field.append(read().toChar())
            }
        }
    }

    private fun readAfterClosingQuote(): Boolean {
        if (isFieldEnd(source.peek())) return true
        readUnquotedText()
        return false
    }

    private fun readComma(): Boolean {
        if (source.peek() != COMMA) return false
        read()
        return true
    }

    private fun readLineBreak(): String {
        line++
        val first = read()
        return when {
            first == LF -> "\n"

            source.peek() == LF -> {
                read()
                "\r\n"
            }

            else -> "\r"
        }
    }

    private fun read(): Int = source.read().also { laterLinesOfRecord?.append(it.toChar()) }
}

private fun isLineBreak(char: Int) = char == CR || char == LF

private fun isFieldEnd(char: Int) = char == COMMA || isLineBreak(char) || char == END_OF_INPUT
