package com.tanusha.topoff.ui.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.tanusha.topoff.data.FillUpRepository
import com.tanusha.topoff.data.db.TopOffDatabase
import com.tanusha.topoff.model.FillUp
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

/**
 * Holds the list of fill-ups for the screens and forwards actions to the repository.
 * It survives screen rotations, so the UI never loses its data.
 */
class HomeViewModel(app: Application) : AndroidViewModel(app) {

    private val repository = FillUpRepository(TopOffDatabase.get(app).fillUpDao())

    val fillUps: StateFlow<List<FillUp>> = repository.fillUps
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun addFillUp(
        station: String,
        gallons: Double,
        pricePerGallon: Double,
        odometerMiles: Int,
        date: LocalDate = LocalDate.now()
    ) {
        viewModelScope.launch {
            repository.add(
                FillUp(
                    id = 0,
                    date = date,
                    station = station.trim(),
                    gallons = gallons,
                    pricePerGallon = pricePerGallon,
                    odometerMiles = odometerMiles
                )
            )
        }
    }

    fun delete(fillUp: FillUp) = viewModelScope.launch { repository.delete(fillUp) }

    fun loadSampleData() = viewModelScope.launch { repository.loadSampleData() }

    fun clearAll() = viewModelScope.launch { repository.clearAll() }
}
