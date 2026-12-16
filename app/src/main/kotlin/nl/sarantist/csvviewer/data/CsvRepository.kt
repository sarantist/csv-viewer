package nl.sarantist.csvviewer.data

import nl.sarantist.csvviewer.model.TypedTable

interface CsvRepository {
    /** Downloads and types the whole file, or throws an [java.io.IOException]. */
    suspend fun loadTable(): TypedTable
}
