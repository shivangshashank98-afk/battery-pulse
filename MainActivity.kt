package com.shiwang.batteryhealth

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.shiwang.batteryhealth.data.BatteryRepository
import com.shiwang.batteryhealth.data.BatterySnapshot
import com.shiwang.batteryhealth.ui.BatteryScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val repository = BatteryRepository(applicationContext)

        setContent {
            var snapshot by remember { mutableStateOf<BatterySnapshot?>(null) }

            LaunchedEffect(Unit) {
                repository.observeBattery().collect { latest ->
                    snapshot = latest
                }
            }

            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    BatteryScreen(snapshot)
                }
            }
        }
    }
}
