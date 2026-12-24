package app.aced

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import app.aced.ui.AppTheme
import app.aced.ui.ImportScreen
import app.aced.ui.ImportViewModel
import app.aced.ui.createViewModels

class MainActivity : ComponentActivity() {
    private val parts by lazy { (application as AcedApp).parts }
    private val importModel: ImportViewModel by viewModels { createViewModels(parts) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // The app is always dark, also on a phone with a light theme.
        val bars = SystemBarStyle.dark(Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)

        setContent {
            AppTheme {
                ImportScreen(importModel)
            }
        }
    }
}
