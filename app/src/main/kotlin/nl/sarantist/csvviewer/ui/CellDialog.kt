package nl.sarantist.csvviewer.ui

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import nl.sarantist.csvviewer.R
import nl.sarantist.csvviewer.model.Column

@Composable
fun CellDialog(column: Column, row: Int, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    val formatter = rememberCellFormatter()
    val description = formatter.contentDescription(column, row)
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.close))
            }
        },
        modifier = modifier,
        title = { Text(column.name) },
        text = {
            Text(
                text = formatter.text(column, row).orEmpty(),
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .semantics { if (description != null) contentDescription = description }
            )
        }
    )
}
