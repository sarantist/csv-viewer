package nl.sarantist.csvviewer.parser

import java.io.Reader

internal const val END_OF_INPUT = -1

private const val BUFFER_SIZE = 8192

internal class CharSource(private val reader: Reader) {
    private val buffer = CharArray(BUFFER_SIZE)
    private var position = 0
    private var limit = 0
    private var pushedBack: CharSequence = ""
    private var pushedBackPosition = 0

    fun peek(): Int = when {
        pushedBackPosition < pushedBack.length -> pushedBack[pushedBackPosition].code
        position < limit || fillBuffer() -> buffer[position].code
        else -> END_OF_INPUT
    }

    fun read(): Int {
        val char = peek()
        when {
            pushedBackPosition < pushedBack.length -> pushedBackPosition++
            char != END_OF_INPUT -> position++
        }
        return char
    }

    fun pushBack(text: CharSequence) {
        pushedBack = StringBuilder(text).append(pushedBack, pushedBackPosition, pushedBack.length)
        pushedBackPosition = 0
    }

    private fun fillBuffer(): Boolean {
        val count = reader.read(buffer)
        if (count == END_OF_INPUT) return false
        position = 0
        limit = count
        return true
    }
}
