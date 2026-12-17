package nl.sarantist.csvviewer.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.LocalDateTime
import nl.sarantist.csvviewer.R
import nl.sarantist.csvviewer.model.DateColumn
import nl.sarantist.csvviewer.model.IntegerColumn
import nl.sarantist.csvviewer.model.TextColumn
import nl.sarantist.csvviewer.model.TypedTable
import nl.sarantist.csvviewer.ui.theme.CsvViewerTheme

private val MESSAGE_PADDING = 24.dp
private val MESSAGE_SPACING = 16.dp
private val WARNING_HORIZONTAL_PADDING = 16.dp
private val WARNING_VERTICAL_PADDING = 12.dp
private const val MAX_LISTED_LINES = 10

@Composable
fun TableRoute(viewModel: TableViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    TableScreen(
        uiState = uiState,
        onRetry = viewModel::retry,
        onCellClick = viewModel::openCell,
        onCellDialogDismiss = viewModel::closeCell
    )
}

@Composable
fun TableScreen(
    uiState: TableUiState,
    onRetry: () -> Unit,
    onCellClick: (CellPosition) -> Unit,
    onCellDialogDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier,
        topBar = { TopAppBar(title = { Text(stringResource(R.string.app_name)) }) }
    ) { innerPadding ->
        when (uiState) {
            TableUiState.Loading -> LoadingIndicator(Modifier.padding(innerPadding))

            TableUiState.Error -> LoadError(onRetry, Modifier.padding(innerPadding))

            is TableUiState.Success -> {
                TableContent(uiState.table, innerPadding, onCellClick)
                uiState.openCell?.let { cell ->
                    CellDialog(uiState.table.columns[cell.column], cell.row, onCellDialogDismiss)
                }
            }
        }
    }
}

/** Lets the rows scroll behind the navigation bar, but not past its top. */
@Composable
private fun TableContent(
    table: TypedTable,
    innerPadding: PaddingValues,
    onCellClick: (CellPosition) -> Unit
) {
    val layoutDirection = LocalLayoutDirection.current
    val bottomPadding = PaddingValues(bottom = innerPadding.calculateBottomPadding())
    Column(
        Modifier.padding(
            start = innerPadding.calculateStartPadding(layoutDirection),
            top = innerPadding.calculateTopPadding(),
            end = innerPadding.calculateEndPadding(layoutDirection)
        )
    ) {
        if (table.skippedRowLines.isNotEmpty()) {
            SkippedRowsWarning(table.skippedRowLines)
        }
        if (table.rowCount == 0) {
            CenteredMessage(stringResource(R.string.no_rows), Modifier.padding(bottomPadding))
        } else {
            DataTable(table, contentPadding = bottomPadding, onCellClick = onCellClick)
        }
    }
}

@Composable
private fun LoadingIndicator(modifier: Modifier = Modifier) {
    val description = stringResource(R.string.loading)
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(Modifier.semantics { contentDescription = description })
    }
}

@Composable
private fun LoadError(onRetry: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(MESSAGE_PADDING),
        verticalArrangement = Arrangement.spacedBy(MESSAGE_SPACING, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(stringResource(R.string.load_error), textAlign = TextAlign.Center)
        Button(onClick = onRetry) {
            Text(stringResource(R.string.retry))
        }
    }
}

@Composable
private fun CenteredMessage(text: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(MESSAGE_PADDING),
        contentAlignment = Alignment.Center
    ) {
        Text(text, textAlign = TextAlign.Center)
    }
}

@Composable
private fun SkippedRowsWarning(lines: List<Int>) {
    Surface(color = MaterialTheme.colorScheme.errorContainer) {
        Text(
            text = pluralStringResource(
                R.plurals.skipped_rows,
                lines.size,
                lines.size,
                lines.joinToString(limit = MAX_LISTED_LINES, truncated = "…")
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = WARNING_HORIZONTAL_PADDING,
                    vertical = WARNING_VERTICAL_PADDING
                ),
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

@Preview
@Composable
private fun TableScreenPreview() {
    val table = TypedTable(
        columns = listOf(
            TextColumn("First name", listOf("Theo", "Fiona", "Petra")),
            TextColumn("Sur name", listOf("Jansen", "de Vries", "Boersma")),
            IntegerColumn("Issue count", listOf(1, 2, 0)),
            DateColumn(
                "Date of birth",
                listOf(
                    LocalDateTime.parse("1978-01-02T00:00"),
                    LocalDateTime.parse("1950-11-12T00:00"),
                    LocalDateTime.parse("2001-04-20T00:00")
                )
            )
        ),
        skippedRowLines = emptyList()
    )
    CsvViewerTheme {
        TableScreen(
            uiState = TableUiState.Success(table),
            onRetry = {},
            onCellClick = {},
            onCellDialogDismiss = {}
        )
    }
}
