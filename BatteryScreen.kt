package com.shiwang.batteryhealth.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.BatteryStd
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shiwang.batteryhealth.data.BatterySnapshot
import kotlin.math.abs
import kotlin.math.roundToInt

data class StatRow(val label: String, val value: String)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BatteryScreen(snapshot: BatterySnapshot?) {
    Scaffold(
        topBar = {
            TopAppBar(title = { Text("BatteryPulse") })
        }
    ) { padding ->
        if (snapshot == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
        ) {
            HeroHealthCard(snapshot)
            Spacer(Modifier.height(16.dp))
            PowerSection(snapshot)
            Spacer(Modifier.height(16.dp))
            StatsList(snapshot)
        }
    }
}

@Composable
private fun HeroHealthCard(snapshot: BatterySnapshot) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "${snapshot.levelPercent}%",
                fontSize = 48.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = if (snapshot.isCharging) snapshot.chargePlugType else "Not charging",
                style = MaterialTheme.typography.bodyMedium
            )
            Spacer(Modifier.height(12.dp))
            snapshot.healthPercent?.let { health ->
                Text(
                    text = "Battery health: $health%",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold
                )
            } ?: Text(
                text = "Battery health: unavailable on this device",
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

/**
 * Shows voltage, current, and derived wattage (P = V x I). Automatically flips
 * between a "Charging power" look (blue wattage tile) and a "Discharging power"
 * look (red wattage tile) based on snapshot.isCharging - same data source that
 * drives the rest of the screen, so it can never disagree with the status row.
 */
@Composable
private fun PowerSection(snapshot: BatterySnapshot) {
    val voltageVolts = snapshot.voltageMilliVolts / 1000.0
    val currentAmps = snapshot.presentCurrentMicroAmps?.let { abs(it) / 1_000_000.0 }
    val wattage = currentAmps?.let { voltageVolts * it }

    val isCharging = snapshot.isCharging
    val sectionLabel = if (isCharging) "Charging power" else "Discharging power"
    val wattageTint = if (isCharging) Color(0xFF1D9E75) else Color(0xFFE24B4A)
    val wattageBg = if (isCharging) Color(0xFFE1F5EE) else Color(0xFFFCEBEB)
    val wattageIcon: ImageVector = if (isCharging) Icons.Filled.Bolt else Icons.Filled.BatteryStd

    Column {
        Text(
            text = sectionLabel,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            PowerTile(
                modifier = Modifier.weight(1f),
                icon = Icons.Filled.BatteryStd,
                value = "${roundTo(voltageVolts, 2)} V",
                label = "Voltage"
            )
            PowerTile(
                modifier = Modifier.weight(1f),
                icon = Icons.Filled.Speed,
                value = currentAmps?.let { "${roundTo(it, 2)} A" } ?: "N/A",
                label = "Current"
            )
            PowerTile(
                modifier = Modifier.weight(1f),
                icon = wattageIcon,
                value = wattage?.let { "${roundTo(it, 2)} W" } ?: "N/A",
                label = "Wattage",
                background = wattageBg,
                contentColor = wattageTint
            )
        }
    }
}

@Composable
private fun PowerTile(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    value: String,
    label: String,
    background: Color = MaterialTheme.colorScheme.surfaceVariant,
    contentColor: Color = MaterialTheme.colorScheme.onSurfaceVariant
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = background)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(18.dp))
            Spacer(Modifier.height(6.dp))
            Text(value, fontWeight = FontWeight.Medium, fontSize = 16.sp, color = contentColor)
            Text(label, fontSize = 11.sp, color = contentColor.copy(alpha = 0.8f))
        }
    }
}

private fun roundTo(value: Double, decimals: Int): Double {
    val factor = Math.pow(10.0, decimals.toDouble())
    return (value * factor).roundToInt() / factor
}

@Composable
private fun StatsList(snapshot: BatterySnapshot) {
    val rows = buildList {
        add(StatRow("Current level", "${snapshot.remainingChargeMicroAh?.let { it / 1000 } ?: "N/A"} mAh"))
        add(StatRow("Design capacity", snapshot.designCapacityMilliAh?.let { "$it mAh" } ?: "N/A"))
        add(StatRow("Estimated full capacity", snapshot.estimatedFullCapacityMilliAh?.let { "$it mAh" } ?: "N/A"))
        add(StatRow("Temperature", "${snapshot.temperatureCelsius} °C"))
        add(StatRow("Technology", snapshot.technology))
        add(StatRow("Charging status", if (snapshot.isCharging) "Charging" else "Discharging"))
        add(StatRow("Charging type", snapshot.chargePlugType))
        add(StatRow("Average current", snapshot.averageCurrentMicroAmps?.let { "${it / 1000} mA" } ?: "N/A"))
        add(StatRow("Battery present", if (snapshot.isPresent) "Yes" else "No"))
    }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(1.dp)) {
        items(rows) { row ->
            ListItem(
                headlineContent = { Text(row.label) },
                trailingContent = { Text(row.value, fontWeight = FontWeight.Medium) }
            )
            Divider()
        }
    }
}
