package nl.sarantist.csvviewer

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ActivityScenario
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import javax.inject.Inject
import kotlin.test.assertEquals
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test

private const val CSV = "\"First name\",\"Issue count\"\r\n\"Theo\",5\r\n\"Fiona\",7\r\n"
private const val TIMEOUT_MILLIS = 5_000L

@HiltAndroidTest
class TableEndToEndTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createEmptyComposeRule()

    @Inject
    lateinit var server: MockWebServer

    @Before
    fun startServer() {
        hiltRule.inject()
        server.start()
    }

    @After
    fun stopServer() {
        server.close()
    }

    @Test
    fun downloadsTheFileAndShowsItAsATable() {
        server.enqueue(MockResponse(body = CSV))

        ActivityScenario.launch(MainActivity::class.java).use {
            waitUntilShown("Theo")
            composeRule.onNodeWithText("First name").assertIsDisplayed()
            composeRule.onNodeWithText("Fiona").assertIsDisplayed()
        }
    }

    @Test
    fun showsTheTableAfterRetryingAFailedDownload() {
        server.enqueue(MockResponse(code = 500))
        server.enqueue(MockResponse(body = CSV))

        ActivityScenario.launch(MainActivity::class.java).use {
            waitUntilShown("Retry")
            composeRule.onNodeWithText("Retry").performClick()
            waitUntilShown("Theo")
        }
    }

    @Test
    fun keepsTheTableAfterAConfigurationChangeWithoutDownloadingAgain() {
        server.enqueue(MockResponse(body = CSV))

        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            waitUntilShown("Theo")
            scenario.recreate()
            composeRule.onNodeWithText("First name").assertIsDisplayed()
            composeRule.onNodeWithText("Theo").assertIsDisplayed()
            assertEquals(1, server.requestCount)
        }
    }

    private fun waitUntilShown(text: String) {
        composeRule.waitUntil(TIMEOUT_MILLIS) {
            composeRule.onAllNodes(hasText(text)).fetchSemanticsNodes().isNotEmpty()
        }
    }
}
