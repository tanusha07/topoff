package com.tanusha.topoff

import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tanusha.topoff.data.smartcar.FillUpNotifier
import com.tanusha.topoff.ui.add.AddFillUpScreen
import com.tanusha.topoff.ui.car.CarDashboardScreen
import com.tanusha.topoff.ui.home.HomeScreen
import com.tanusha.topoff.ui.home.HomeViewModel
import com.tanusha.topoff.ui.home.CarState
import com.tanusha.topoff.ui.settings.SettingsScreen
import com.tanusha.topoff.ui.theme.TopoffTheme

class MainActivity : ComponentActivity() {

    private val viewModel: HomeViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        FillUpNotifier.createChannel(this)
        handleIncoming(intent)
        // Android Automotive OS (a car's built-in screen) reports this feature; phones don't.
        val isCar = packageManager.hasSystemFeature(PackageManager.FEATURE_AUTOMOTIVE)
        setContent {
            TopoffTheme { if (isCar) CarApp(viewModel) else TopOffApp(viewModel) }
        }
    }

    /** The browser comes back here with sc…://exchange?code=… after the user connects a car. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncoming(intent)
    }

    /** Two ways in from outside: Smartcar's redirect link, or a tapped "Fill-up detected" notification. */
    private fun handleIncoming(intent: Intent?) {
        intent ?: return
        val data = intent.data
        if (data != null && data.host == "exchange") {
            intent.data = null   // handle the link once; a rotation re-delivers the same intent
            viewModel.handleRedirect(data)
        }
        val fillUpId = intent.getLongExtra(FillUpNotifier.EXTRA_FILL_UP_ID, -1L)
        if (fillUpId > 0) {
            viewModel.requestPrice(fillUpId)
            intent.removeExtra(FillUpNotifier.EXTRA_FILL_UP_ID)   // don't reopen the dialog on rotation
        }
    }
}

private enum class Screen { Home, Add, Settings }

/** In the car there's only one screen: the dashboard. No typing form, no settings. */
@Composable
private fun CarApp(viewModel: HomeViewModel) {
    val fillUps by viewModel.fillUps.collectAsStateWithLifecycle()
    val car by viewModel.car.collectAsStateWithLifecycle()
    val priceRequest by viewModel.priceRequest.collectAsStateWithLifecycle()
    val askNotifications by viewModel.askNotifications.collectAsStateWithLifecycle()
    CarDashboardScreen(
        fillUps = fillUps,
        carState = car,
        onConnectCar = { viewModel.connectCar() },
        onSyncCar = { viewModel.syncNow() },
        onSetPrice = { f, p -> viewModel.setPrice(f, p) },
        onLoadSample = { viewModel.loadSampleData() },
        priceRequestId = priceRequest,
        onPriceRequestHandled = { viewModel.priceRequestHandled() },
        askNotifications = askNotifications,
        onNotificationsAsked = { viewModel.notificationsAsked() }
    )
}

@Composable
private fun TopOffApp(viewModel: HomeViewModel) {
    val fillUps by viewModel.fillUps.collectAsStateWithLifecycle()
    val car by viewModel.car.collectAsStateWithLifecycle()
    val priceRequest by viewModel.priceRequest.collectAsStateWithLifecycle()
    val askNotifications by viewModel.askNotifications.collectAsStateWithLifecycle()
    val tankGallons by viewModel.tankGallons.collectAsStateWithLifecycle()
    val autoSync by viewModel.autoSync.collectAsStateWithLifecycle()
    var screen by rememberSaveable { mutableStateOf(Screen.Home) }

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
            onDisconnectCar = { viewModel.disconnectCar() },
            priceRequestId = priceRequest,
            onPriceRequestHandled = { viewModel.priceRequestHandled() },
            askNotifications = askNotifications,
            onNotificationsAsked = { viewModel.notificationsAsked() },
            onSettingsClick = { screen = Screen.Settings }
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
        Screen.Settings -> {
            BackHandler { screen = Screen.Home }
            SettingsScreen(
                tankGallons = tankGallons,
                autoSync = autoSync,
                carConnected = car is CarState.Connected || car is CarState.Error,
                onTankGallonsChange = { viewModel.setTankGallons(it) },
                onAutoSyncChange = { viewModel.setAutoSync(it) },
                onDisconnect = { viewModel.disconnectCar(); screen = Screen.Home },
                onBack = { screen = Screen.Home }
            )
        }
    }
}
