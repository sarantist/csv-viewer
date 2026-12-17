package nl.sarantist.csvviewer.ui

import app.cash.turbine.test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest
import nl.sarantist.csvviewer.MainDispatcherRule
import nl.sarantist.csvviewer.data.FakeCsvRepository
import nl.sarantist.csvviewer.model.IntegerColumn
import nl.sarantist.csvviewer.model.TextColumn
import nl.sarantist.csvviewer.model.TypedTable
import org.junit.Rule
import org.junit.Test

private val TABLE = TypedTable(
    columns = listOf(
        TextColumn("First name", listOf("Theo", "Fiona")),
        IntegerColumn("Issue count", listOf(5, 7))
    ),
    skippedRowLines = emptyList()
)

class TableViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeCsvRepository()

    @Test
    fun `shows loading and then the table`() = runTest {
        val viewModel = TableViewModel(repository)

        viewModel.uiState.test {
            assertEquals(TableUiState.Loading, awaitItem())
            repository.succeed(TABLE)
            assertEquals(TableUiState.Success(TABLE), awaitItem())
        }
    }

    @Test
    fun `shows an error when the download fails`() = runTest {
        val viewModel = TableViewModel(repository)

        viewModel.uiState.test {
            assertEquals(TableUiState.Loading, awaitItem())
            repository.fail()
            assertEquals(TableUiState.Error, awaitItem())
        }
    }

    @Test
    fun `retry after an error loads the file again`() = runTest {
        val viewModel = TableViewModel(repository)
        repository.fail()

        viewModel.uiState.test {
            assertEquals(TableUiState.Error, awaitItem())
            viewModel.retry()
            assertEquals(TableUiState.Loading, awaitItem())
            repository.succeed(TABLE)
            assertEquals(TableUiState.Success(TABLE), awaitItem())
        }
    }

    @Test
    fun `opens a cell to show its full value and closes it again`() = runTest {
        val viewModel = TableViewModel(repository)
        repository.succeed(TABLE)
        val cell = CellPosition(row = 1, column = 0)

        viewModel.uiState.test {
            assertEquals(TableUiState.Success(TABLE), awaitItem())
            viewModel.openCell(cell)
            assertEquals(TableUiState.Success(TABLE, openCell = cell), awaitItem())
            viewModel.closeCell()
            assertEquals(TableUiState.Success(TABLE), awaitItem())
        }
    }
}
