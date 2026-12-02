package com.tanusha.topoff

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tanusha.topoff.ui.add.AddFillUpScreen
import com.tanusha.topoff.ui.home.HomeScreen
import com.tanusha.topoff.ui.home.HomeViewModel
import com.tanusha.topoff.ui.theme.TopoffTheme

class MainActivity : ComponentActivity() {

    private val viewModel: HomeViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleSmartcarRedirect(intent)
        setContent {
            TopoffTheme { TopOffApp(viewModel) }
        }
    }

    /** The browser comes back here with sc…://exchange?code=… after the user connects a car. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleSmartcarRedirect(intent)
    }

    private fun handleSmartcarRedirect(intent: Intent?) {
        val data = intent?.data ?: return
        if (data.host == "exchange") viewModel.handleRedirect(data)
    }
}

private enum class Screen { Home, Add }

@Composable
private fun TopOffApp(viewModel: HomeViewModel) {
    val fillUps by viewModel.fillUps.collectAsStateWithLifecycle()
    val car by viewModel.car.collectAsStateWithLifecycle()
    var screen by remember { mutableStateOf(Screen.Home) }

    when (screen) {
        Screen.Home -> HomeScreen(
            fillUps = fillUps,
            onAddClick = { screen = Screen.Add },
            onLoadSample = { viewModel.loadSampleData() },
            onDelete = { viewModel.delete(it) },
            onSetPrice = { f, p -> viewModel.setPrice(f, p) },
            carState = car,
            onConnectCar = { viewModel.connectCar() },
            onSyncCar = { viewModel.syncNow() },
            onDisconnectCar = { viewModel.disconnectCar() }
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
