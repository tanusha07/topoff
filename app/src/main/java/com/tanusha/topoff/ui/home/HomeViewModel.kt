package com.tanusha.topoff.ui.home

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.tanusha.topoff.data.FillUpRepository
import com.tanusha.topoff.data.db.TopOffDatabase
import com.tanusha.topoff.data.smartcar.FillUpDetector
import com.tanusha.topoff.data.smartcar.SmartcarClient
import com.tanusha.topoff.data.smartcar.TokenStore
import com.tanusha.topoff.data.smartcar.VehicleStatus
import com.tanusha.topoff.model.FillUp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.UUID

/** Everything the home screen can show about the connected car. */
sealed class CarState {
    object NotConfigured : CarState()          // no Smartcar keys in local.properties
    object NotConnected : CarState()
    object Connecting : CarState()
    data class Connected(val status: VehicleStatus?, val syncing: Boolean, val message: String?) : CarState()
    data class Error(val message: String) : CarState()
}

class HomeViewModel(app: Application) : AndroidViewModel(app) {

    private val repository = FillUpRepository(TopOffDatabase.get(app).fillUpDao())
    private val tokens = TokenStore(app)
    private val smartcar = SmartcarClient(tokens)
    private val detector = FillUpDetector(app, tokens)
    private var pendingState: String? = null

    val fillUps: StateFlow<List<FillUp>> = repository.fillUps
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _car = MutableStateFlow<CarState>(
        when {
            !SmartcarClient.isConfigured -> CarState.NotConfigured
            tokens.isConnected -> CarState.Connected(null, false, null)
            else -> CarState.NotConnected
        }
    )
    val car: StateFlow<CarState> = _car.asStateFlow()

    init { if (tokens.isConnected) syncNow() }

    // ---- manual entry ----

    fun addFillUp(station: String, gallons: Double, pricePerGallon: Double, odometerMiles: Int, date: LocalDate = LocalDate.now()) {
        viewModelScope.launch {
            repository.add(FillUp(0, date, station.trim(), gallons, pricePerGallon, odometerMiles))
        }
    }

    fun setPrice(fillUp: FillUp, pricePerGallon: Double) =
        viewModelScope.launch { repository.update(fillUp.copy(pricePerGallon = pricePerGallon)) }

    fun delete(fillUp: FillUp) = viewModelScope.launch { repository.delete(fillUp) }
    fun loadSampleData() = viewModelScope.launch { repository.loadSampleData() }

    // ---- car connection ----

    /** Opens Smartcar's login page in the browser. The browser sends the user back via the sc…://exchange link. */
    fun connectCar() {
        val state = UUID.randomUUID().toString().also { pendingState = it }
        _car.value = CarState.Connecting
        val intent = Intent(Intent.ACTION_VIEW, SmartcarClient.connectUrl(state)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        getApplication<Application>().startActivity(intent)
    }

    /** Called by MainActivity when the sc…://exchange link comes back. */
    fun handleRedirect(uri: Uri) {
        val code = uri.getQueryParameter("code")
        val error = uri.getQueryParameter("error")
        if (code == null) {
            _car.value = CarState.Error(uri.getQueryParameter("error_description") ?: error ?: "Connection cancelled")
            return
        }
        viewModelScope.launch {
            try {
                smartcar.exchangeCode(code)
                tokens.vehicleId = null
                tokens.lastFuelPercent = -1f
                _car.value = CarState.Connected(null, true, null)
                syncNow()
            } catch (e: Exception) {
                _car.value = CarState.Error(e.message ?: "Could not connect")
            }
        }
    }

    /** Reads the car and, if the tank jumped, records a fill-up automatically. */
    fun syncNow() {
        val current = _car.value
        val previous = (current as? CarState.Connected)?.status
        _car.value = CarState.Connected(previous, syncing = true, message = null)
        viewModelScope.launch {
            try {
                val status = smartcar.fetchStatus()
                val message = when (val r = detector.check(status)) {
                    is FillUpDetector.Result.Detected -> {
                        repository.add(r.fillUp)
                        "Fill-up detected: ~${r.fillUp.gallons} gal. Tap it to set the price."
                    }
                    FillUpDetector.Result.FirstReading -> "Connected. Baseline saved; next fill-up will be detected."
                    FillUpDetector.Result.NoChange -> null
                }
                _car.value = CarState.Connected(status, syncing = false, message = message)
            } catch (e: Exception) {
                _car.value = CarState.Error(e.message ?: "Sync failed")
            }
        }
    }

    fun disconnectCar() {
        tokens.clear()
        _car.value = CarState.NotConnected
    }

    fun setTankGallons(gallons: Float) { tokens.tankGallons = gallons }
    val tankGallons: Float get() = tokens.tankGallons
}
