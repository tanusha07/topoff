package com.tanusha.topoff.ui.add

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import java.util.Locale

/**
 * Manual entry screen. Later the automatic tracking will pre-fill all of this
 * and the user will only confirm the price.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddFillUpScreen(
    lastOdometer: Int?,
    onSave: (station: String, gallons: Double, pricePerGallon: Double, odometer: Int) -> Unit,
    onBack: () -> Unit
) {
    var station by rememberSaveable { mutableStateOf("") }
    var gallons by rememberSaveable { mutableStateOf("") }
    var price by rememberSaveable { mutableStateOf("") }
    var odometer by rememberSaveable { mutableStateOf("") }

    val gallonsValue = FillUpInput.gallons(gallons)
    val priceValue = FillUpInput.price(price)
    val odometerValue = FillUpInput.odometer(odometer)
    val odometerTooLow = odometerValue != null && lastOdometer != null && odometerValue <= lastOdometer
    val canSave = station.isNotBlank() && gallonsValue != null &&
        priceValue != null && odometerValue != null && !odometerTooLow

    val total = if (gallonsValue != null && priceValue != null)
        String.format(Locale.US, "$%.2f", gallonsValue * priceValue) else "—"

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Add fill-up", fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 20.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            OutlinedTextField(
                value = station,
                onValueChange = { station = it },
                label = { Text("Gas station") },
                placeholder = { Text("Costco, Wawa, Shell…") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = gallons,
                onValueChange = { gallons = it },
                label = { Text("Gallons") },
                isError = FillUpInput.gallonsError(gallons) != null,
                supportingText = { FillUpInput.gallonsError(gallons)?.let { Text(it) } },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = price,
                onValueChange = { price = it },
                label = { Text("Price per gallon ($)") },
                isError = FillUpInput.priceError(price) != null,
                supportingText = { FillUpInput.priceError(price)?.let { Text(it) } },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = odometer,
                onValueChange = { odometer = it },
                label = { Text("Odometer (miles)") },
                supportingText = {
                    when {
                        FillUpInput.odometerError(odometer) != null -> Text(FillUpInput.odometerError(odometer)!!)
                        odometerTooLow -> Text("Must be higher than your last fill-up ($lastOdometer)")
                        lastOdometer != null -> Text("Last fill-up: $lastOdometer mi")
                    }
                },
                isError = odometerTooLow || FillUpInput.odometerError(odometer) != null,
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(4.dp))
            Text(
                text = "Total: $total",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.height(4.dp))

            Button(
                onClick = { onSave(station, gallonsValue!!, priceValue!!, odometerValue!!) },
                enabled = canSave,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) { Text("Save fill-up", fontWeight = FontWeight.SemiBold) }
            Spacer(Modifier.height(24.dp))
        }
    }
}
