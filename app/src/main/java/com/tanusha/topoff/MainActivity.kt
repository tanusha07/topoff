package com.tanusha.topoff

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.tanusha.topoff.data.SampleData
import com.tanusha.topoff.ui.home.HomeScreen
import com.tanusha.topoff.ui.theme.TopoffTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TopoffTheme {
                HomeScreen(fillUps = SampleData.fillUps)
            }
        }
    }
}
