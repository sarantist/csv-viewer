package nl.sarantist.csvviewer.ui

import nl.sarantist.csvviewer.model.TypedTable

sealed interface TableUiState {
    data object Loading : TableUiState

    data object Error : TableUiState

    data class Success(val table: TypedTable) : TableUiState
}
