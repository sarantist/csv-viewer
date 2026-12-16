package nl.sarantist.csvviewer.ui

import android.content.res.Configuration
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertAll
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTouchHeightIsEqualTo
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import java.time.LocalDateTime
import java.util.Locale
import kotlin.test.assertEquals
import nl.sarantist.csvviewer.model.DateColumn
import nl.sarantist.csvviewer.model.IntegerColumn
import nl.sarantist.csvviewer.model.TextColumn
import nl.sarantist.csvviewer.model.TypedTable
import org.junit.Rule
import org.junit.Test

private val TABLE = TypedTable(
    columns = listOf(
        TextColumn("First name", listOf("Theo", null)),
        IntegerColumn("Issue count", listOf(5, 7)),
        DateColumn("Date of birth", listOf(LocalDateTime.of(1978, 1, 2, 0, 0), null))
    ),
    skippedRowLines = emptyList()
)

class TableScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun showsAProgressIndicatorWhileLoading() {
        setScreen(TableUiState.Loading)

        composeRule.onNodeWithContentDescription("Loading the file").assertIsDisplayed()
    }

    @Test
    fun offersARetryAfterAnError() {
        var retries = 0
        setScreen(TableUiState.Error, onRetry = { retries++ })

        composeRule.onNodeWithText("Couldn't load the file.").assertIsDisplayed()
        composeRule.onNodeWithText("Retry").assertTouchHeightIsEqualTo(48.dp).performClick()
        assertEquals(1, retries)
    }

    @Test
    fun showsColumnNamesAsHeadingsAboveTheirValues() {
        setScreen(TableUiState.Success(TABLE))

        composeRule.onNodeWithText("First name").assertIsDisplayed().assert(isHeading())
        composeRule.onNodeWithText("Issue count").assert(isHeading())
        composeRule.onNodeWithText("Theo").assertIsDisplayed()
        composeRule.onNodeWithText("7").assertIsDisplayed()
    }

    @Test
    fun showsDatesInTheLocaleFormatAndSpellsThemOutForScreenReaders() {
        setScreen(TableUiState.Success(TABLE))

        composeRule.onNodeWithText("2 Jan 1978")
            .assertIsDisplayed()
            .assertContentDescriptionEquals("2 January 1978")
    }

    @Test
    fun showsEmptyCellsAsADashThatScreenReadersCallEmpty() {
        setScreen(TableUiState.Success(TABLE))

        composeRule.onAllNodesWithContentDescription("Empty")
            .assertCountEquals(2)
            .assertAll(hasText("—"))
    }

    @Test
    fun warnsWhichLinesCouldNotBeRead() {
        setScreen(TableUiState.Success(TABLE.copy(skippedRowLines = listOf(14, 37))))

        composeRule.onNodeWithText("2 rows couldn't be read (lines 14, 37)").assertIsDisplayed()
        composeRule.onNodeWithText("Theo").assertIsDisplayed()
    }

    @Test
    fun listsAtMostTenSkippedLines() {
        setScreen(TableUiState.Success(TABLE.copy(skippedRowLines = (2..13).toList())))

        composeRule
            .onNodeWithText("12 rows couldn't be read (lines 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, …)")
            .assertIsDisplayed()
    }

    @Test
    fun saysSoWhenThereAreNoRowsToShow() {
        val noRows = TypedTable(listOf(TextColumn("First name", emptyList())), listOf(2))
        setScreen(TableUiState.Success(noRows))

        composeRule.onNodeWithText("No rows to show.").assertIsDisplayed()
        composeRule.onNodeWithText("1 row couldn't be read (line 2)").assertIsDisplayed()
    }

    @Test
    fun saysSoWhenTheFileIsEmpty() {
        setScreen(TableUiState.Success(TypedTable(emptyList(), emptyList())))

        composeRule.onNodeWithText("No rows to show.").assertIsDisplayed()
    }

    private fun setScreen(uiState: TableUiState, onRetry: () -> Unit = {}) {
        composeRule.setContent {
            val britishEnglish = Configuration(LocalConfiguration.current).apply {
                setLocale(Locale.UK)
            }
            CompositionLocalProvider(LocalConfiguration provides britishEnglish) {
                TableScreen(uiState = uiState, onRetry = onRetry)
            }
        }
    }
}
