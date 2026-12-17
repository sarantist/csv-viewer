package nl.sarantist.csvviewer.ui

import nl.sarantist.csvviewer.model.TypedTable

sealed interface TableUiState {
    data object Loading : TableUiState

    data object Error : TableUiState

    data class Success(val table: TypedTable, val openCell: CellPosition? = null) : TableUiState
}

data class CellPosition(val row: Int, val column: Int)
