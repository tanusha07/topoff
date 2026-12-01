package com.tanusha.topoff.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.tanusha.topoff.model.FillUp
import java.time.LocalDate

/** The database table. One row = one fill-up. Dates are stored as "days since 1970" (a plain number). */
@Entity(tableName = "fill_ups")
data class FillUpEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val epochDay: Long,
    val station: String,
    val gallons: Double,
    val pricePerGallon: Double,
    val odometerMiles: Int,
    val isFullTank: Boolean = true
)

fun FillUpEntity.toModel() = FillUp(
    id = id,
    date = LocalDate.ofEpochDay(epochDay),
    station = station,
    gallons = gallons,
    pricePerGallon = pricePerGallon,
    odometerMiles = odometerMiles,
    isFullTank = isFullTank
)

fun FillUp.toEntity() = FillUpEntity(
    id = id,
    epochDay = date.toEpochDay(),
    station = station,
    gallons = gallons,
    pricePerGallon = pricePerGallon,
    odometerMiles = odometerMiles,
    isFullTank = isFullTank
)
