package dev.sebastiano.bravissima

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.sebastiano.bravissima.ui.BravissimaRoot
import dev.sebastiano.bravissima.ui.theme.BravissimaTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: BravissimaViewModel = viewModel()
            BravissimaTheme {
                BravissimaRoot(vm)
            }
        }
    }
}
