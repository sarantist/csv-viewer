package nl.sarantist.csvviewer

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import dagger.hilt.android.AndroidEntryPoint
import nl.sarantist.csvviewer.ui.TableRoute
import nl.sarantist.csvviewer.ui.theme.CsvViewerTheme

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!BuildConfig.DEBUG) preventScreenCapture()
        enableEdgeToEdge()
        setContent {
            CsvViewerTheme {
                TableRoute()
            }
        }
    }

    private fun preventScreenCapture() {
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
    }
}
