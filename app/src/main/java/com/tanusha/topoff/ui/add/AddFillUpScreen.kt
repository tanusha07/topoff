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
import androidx.compose.runtime.remember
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
    var station by remember { mutableStateOf("") }
    var gallons by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("") }
    var odometer by remember { mutableStateOf("") }

    val gallonsValue = gallons.toDoubleOrNull()
    val priceValue = price.toDoubleOrNull()
    val odometerValue = odometer.toIntOrNull()
    val odometerTooLow = odometerValue != null && lastOdometer != null && odometerValue <= lastOdometer
    val canSave = station.isNotBlank() && gallonsValue != null && gallonsValue > 0 &&
        priceValue != null && priceValue > 0 && odometerValue != null && !odometerTooLow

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
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = price,
                onValueChange = { price = it },
                label = { Text("Price per gallon ($)") },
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
                        odometerTooLow -> Text("Must be higher than your last fill-up ($lastOdometer)")
                        lastOdometer != null -> Text("Last fill-up: $lastOdometer mi")
                    }
                },
                isError = odometerTooLow,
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
