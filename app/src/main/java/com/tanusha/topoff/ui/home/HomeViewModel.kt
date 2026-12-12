package com.tanusha.topoff.ui.home

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.tanusha.topoff.data.FillUpRepository
import com.tanusha.topoff.data.SettingsStore
import com.tanusha.topoff.data.db.TopOffDatabase
import com.tanusha.topoff.data.smartcar.SmartcarClient
import com.tanusha.topoff.data.smartcar.SyncScheduler
import com.tanusha.topoff.data.smartcar.SyncUseCase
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
    private val settings = SettingsStore(app)
    private val sync = SyncUseCase(app)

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

    /** Set when the user tapped a "Fill-up detected" notification: open the price dialog for this id. */
    private val _priceRequest = MutableStateFlow<Long?>(null)
    val priceRequest: StateFlow<Long?> = _priceRequest.asStateFlow()

    /** True until we've asked once for the notification permission (Android 13+). */
    private val _askNotifications = MutableStateFlow(!settings.notificationsAsked)
    val askNotifications: StateFlow<Boolean> = _askNotifications.asStateFlow()

    init {
        if (tokens.isConnected) {
            if (settings.autoSync) SyncScheduler.start(app)   // no-op if it's already scheduled
            syncNow()
        }
    }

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

    fun requestPrice(fillUpId: Long) { _priceRequest.value = fillUpId }
    fun priceRequestHandled() { _priceRequest.value = null }

    fun notificationsAsked() {
        settings.notificationsAsked = true
        _askNotifications.value = false
    }

    // ---- car connection ----

    /** Opens Smartcar's login page in the browser. The browser sends the user back via the sc…://exchange link. */
    fun connectCar() {
        val state = UUID.randomUUID().toString().also { tokens.pendingState = it }
        _car.value = CarState.Connecting
        val intent = Intent(Intent.ACTION_VIEW, SmartcarClient.connectUrl(state)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        getApplication<Application>().startActivity(intent)
    }

    /** Called by MainActivity when the sc…://exchange link comes back with ?user_id=… */
    fun handleRedirect(uri: Uri) {
        val userId = uri.getQueryParameter("user_id")
        val error = uri.getQueryParameter("error")
        if (userId == null) {
            _car.value = CarState.Error(uri.getQueryParameter("error_description") ?: error ?: "Connection cancelled")
            return
        }
        // Only accept a redirect that answers a Connect link we opened ourselves.
        val expected = tokens.pendingState
        if (expected == null || uri.getQueryParameter("state") != expected) {
            _car.value = CarState.Error("Connection could not be verified. Please try connecting again.")
            return
        }
        tokens.pendingState = null
        smartcar.completeConnect(userId)
        tokens.lastFuelPercent = -1f
        _car.value = CarState.Connected(null, true, null)
        if (settings.autoSync) SyncScheduler.start(getApplication())
        syncNow()
    }

    /** Reads the car and, if the tank jumped, records a fill-up automatically. */
    fun syncNow() {
        val current = _car.value
        val previous = (current as? CarState.Connected)?.status
        _car.value = CarState.Connected(previous, syncing = true, message = null)
        viewModelScope.launch {
            try {
                val outcome = sync.run()
                val message = when (outcome) {
                    is SyncUseCase.Outcome.FillUpSaved ->
                        "Fill-up detected: ~${outcome.fillUp.gallons} gal at ${outcome.fillUp.station}. Tap it to set the price."
                    is SyncUseCase.Outcome.FirstReading -> "Connected. Baseline saved; next fill-up will be detected."
                    is SyncUseCase.Outcome.NoChange -> null
                    is SyncUseCase.Outcome.NoReading -> "The car didn't report a fuel level this time."
                }
                _car.value = CarState.Connected(outcome.status, syncing = false, message = message)
            } catch (e: Exception) {
                _car.value = CarState.Error(e.message ?: "Sync failed")
            }
        }
    }

    fun disconnectCar() {
        SyncScheduler.stop(getApplication())
        tokens.clear()
        _car.value = CarState.NotConnected
    }

    // ---- settings ----

    private val _tankGallons = MutableStateFlow(settings.tankGallons)
    val tankGallons: StateFlow<Float> = _tankGallons.asStateFlow()

    private val _autoSync = MutableStateFlow(settings.autoSync)
    val autoSync: StateFlow<Boolean> = _autoSync.asStateFlow()

    fun setTankGallons(gallons: Float) {
        settings.tankGallons = gallons
        _tankGallons.value = gallons
    }

    /** Turns the 15-minute background check on or off (it only runs while a car is connected). */
    fun setAutoSync(enabled: Boolean) {
        settings.autoSync = enabled
        _autoSync.value = enabled
        if (enabled && tokens.isConnected) SyncScheduler.start(getApplication())
        else SyncScheduler.stop(getApplication())
    }
}
