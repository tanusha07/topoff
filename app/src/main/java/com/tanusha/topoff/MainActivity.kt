package com.tanusha.topoff

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tanusha.topoff.ui.add.AddFillUpScreen
import com.tanusha.topoff.ui.home.HomeScreen
import com.tanusha.topoff.ui.home.HomeViewModel
import com.tanusha.topoff.ui.theme.TopoffTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TopoffTheme { TopOffApp() }
        }
    }
}

private enum class Screen { Home, Add }

@Composable
private fun TopOffApp(viewModel: HomeViewModel = viewModel()) {
    val fillUps by viewModel.fillUps.collectAsStateWithLifecycle()
    var screen by remember { mutableStateOf(Screen.Home) }

    when (screen) {
        Screen.Home -> HomeScreen(
            fillUps = fillUps,
            onAddClick = { screen = Screen.Add },
            onLoadSample = { viewModel.loadSampleData() },
            onDelete = { viewModel.delete(it) }
        )
        Screen.Add -> {
            BackHandler { screen = Screen.Home }
            AddFillUpScreen(
                lastOdometer = fillUps.maxOfOrNull { it.odometerMiles },
                onSave = { station, gallons, price, odometer ->
                    viewModel.addFillUp(station, gallons, price, odometer)
                    screen = Screen.Home
                },
                onBack = { screen = Screen.Home }
            )
        }
    }
}
