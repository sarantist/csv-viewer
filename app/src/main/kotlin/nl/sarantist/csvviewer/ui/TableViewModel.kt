package nl.sarantist.csvviewer.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import nl.sarantist.csvviewer.data.CsvRepository

@HiltViewModel
class TableViewModel @Inject constructor(private val repository: CsvRepository) : ViewModel() {

    private val _uiState = MutableStateFlow<TableUiState>(TableUiState.Loading)
    val uiState: StateFlow<TableUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun retry() {
        load()
    }

    fun openCell(cell: CellPosition) {
        updateTable { it.copy(openCell = cell) }
    }

    fun closeCell() {
        updateTable { it.copy(openCell = null) }
    }

    private fun updateTable(change: (TableUiState.Success) -> TableUiState.Success) {
        _uiState.update { state -> if (state is TableUiState.Success) change(state) else state }
    }

    private fun load() {
        _uiState.value = TableUiState.Loading
        viewModelScope.launch {
            _uiState.value = try {
                TableUiState.Success(repository.loadTable())
            } catch (_: IOException) {
                TableUiState.Error
            }
        }
    }
}
