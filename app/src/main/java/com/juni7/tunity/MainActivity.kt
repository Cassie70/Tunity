package com.juni7.tunity

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.juni7.tunity.ui.screens.TunerScreen
import com.juni7.tunity.ui.theme.TunityTheme
import com.juni7.tunity.ui.screens.TunerViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TunityTheme {
                val tunerViewModel: TunerViewModel = viewModel()
                TunerScreen(
                    viewModel = tunerViewModel,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}
