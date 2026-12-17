package nl.sarantist.csvviewer.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import nl.sarantist.csvviewer.R
import nl.sarantist.csvviewer.model.Column
import nl.sarantist.csvviewer.model.IntegerColumn
import nl.sarantist.csvviewer.model.TypedTable

private val CELL_HORIZONTAL_PADDING = 16.dp
private val MIN_ROW_HEIGHT = 48.dp
private val MAX_COLUMN_WIDTH = 280.dp
private const val MAX_HEADER_LINES = 2
private const val ROWS_MEASURED_FOR_WIDTH = 100
private const val EMPTY_CELL_TEXT = "—"

@Composable
fun DataTable(
    table: TypedTable,
    contentPadding: PaddingValues,
    onCellClick: (CellPosition) -> Unit,
    modifier: Modifier = Modifier
) {
    val formatter = rememberCellFormatter()
    val columnWidths = rememberColumnWidths(table.columns, formatter)
    BoxWithConstraints(modifier) {
        val tableWidth = maxOf(columnWidths.fold(0.dp, Dp::plus), maxWidth)
        LazyColumn(
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .width(tableWidth)
                .fillMaxHeight(),
            contentPadding = contentPadding
        ) {
            stickyHeader {
                HeaderRow(table.columns, columnWidths)
                HorizontalDivider()
            }
            items(table.rowCount) { row ->
                DataRow(table.columns, row, columnWidths, formatter, onCellClick)
                HorizontalDivider()
            }
        }
    }
}

@Composable
private fun HeaderRow(columns: List<Column>, columnWidths: List<Dp>) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = MIN_ROW_HEIGHT)
            .background(MaterialTheme.colorScheme.surfaceContainer),
        verticalAlignment = Alignment.CenterVertically
    ) {
        columns.forEachIndexed { index, column ->
            Text(
                text = column.name,
                modifier = Modifier
                    .width(columnWidths[index])
                    .padding(horizontal = CELL_HORIZONTAL_PADDING)
                    .semantics { heading() },
                textAlign = column.textAlign,
                overflow = TextOverflow.Ellipsis,
                maxLines = MAX_HEADER_LINES,
                style = MaterialTheme.typography.titleSmall
            )
        }
    }
}

@Composable
private fun DataRow(
    columns: List<Column>,
    row: Int,
    columnWidths: List<Dp>,
    formatter: CellFormatter,
    onCellClick: (CellPosition) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        columns.forEachIndexed { index, column ->
            DataCell(
                text = formatter.text(column, row),
                contentDescription = formatter.contentDescription(column, row),
                width = columnWidths[index],
                textAlign = column.textAlign,
                onClick = { onCellClick(CellPosition(row, index)) }
            )
        }
    }
}

@Composable
private fun DataCell(
    text: String?,
    contentDescription: String?,
    width: Dp,
    textAlign: TextAlign,
    onClick: () -> Unit
) {
    val description = if (text == null) stringResource(R.string.empty_cell) else contentDescription
    val clickLabel = stringResource(R.string.show_full_value)
    Text(
        text = text ?: EMPTY_CELL_TEXT,
        modifier = Modifier
            .width(width)
            .then(
                if (text == null) {
                    Modifier
                } else {
                    Modifier.clickable(onClickLabel = clickLabel, onClick = onClick)
                }
            )
            .heightIn(min = MIN_ROW_HEIGHT)
            .wrapContentHeight()
            .padding(horizontal = CELL_HORIZONTAL_PADDING)
            .semantics { if (description != null) this.contentDescription = description },
        color = if (text == null) MaterialTheme.colorScheme.outline else Color.Unspecified,
        textAlign = textAlign,
        overflow = TextOverflow.Ellipsis,
        maxLines = 1,
        style = MaterialTheme.typography.bodyMedium
    )
}

@Composable
private fun rememberColumnWidths(columns: List<Column>, formatter: CellFormatter): List<Dp> {
    val textMeasurer = rememberTextMeasurer()
    val headerStyle = MaterialTheme.typography.titleSmall
    val cellStyle = MaterialTheme.typography.bodyMedium
    val density = LocalDensity.current
    return remember(columns, formatter, headerStyle, cellStyle, density) {
        columns.map { column ->
            val headerWidth = textMeasurer.measure(column.name, headerStyle).size.width
            val measuredRows = minOf(column.values.size, ROWS_MEASURED_FOR_WIDTH)
            val cellWidths = List(measuredRows) { row ->
                val text = formatter.text(column, row) ?: EMPTY_CELL_TEXT
                textMeasurer.measure(text, cellStyle).size.width
            }
            val contentWidth = with(density) { (cellWidths + headerWidth).max().toDp() }
            (contentWidth + CELL_HORIZONTAL_PADDING * 2).coerceAtMost(MAX_COLUMN_WIDTH)
        }
    }
}

private val Column.textAlign: TextAlign
    get() = if (this is IntegerColumn) TextAlign.End else TextAlign.Start
