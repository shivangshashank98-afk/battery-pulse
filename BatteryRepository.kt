package com.shiwang.batteryhealth.data

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

/**
 * Snapshot of everything we can read about the battery at a point in time.
 */
data class BatterySnapshot(
    val levelPercent: Int,
    val isCharging: Boolean,
    val chargePlugType: String,      // "AC", "USB", "Wireless", "Dock", "Not charging"
    val technology: String,          // e.g. "Li-ion"
    val temperatureCelsius: Float,
    val voltageMilliVolts: Int,
    val presentCurrentMicroAmps: Long?,   // instantaneous current draw, null if unsupported
    val averageCurrentMicroAmps: Long?,   // rolling average current, null if unsupported
    val remainingChargeMicroAh: Long?,    // charge counter, null if unsupported
    val isPresent: Boolean,
    val designCapacityMilliAh: Int?,      // pulled from PowerProfile, null if lookup fails
    val estimatedFullCapacityMilliAh: Int?, // derived from charge counter + level
    val healthPercent: Int?               // estimatedFullCapacity / designCapacity * 100
)

class BatteryRepository(private val context: Context) {

    /**
     * Emits a new BatterySnapshot every time the system broadcasts a battery change
     * (roughly every time level/voltage/temp changes, or charging state flips).
     */
    fun observeBattery(): Flow<BatterySnapshot> = callbackFlow {
        val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context, intent: Intent) {
                trySend(buildSnapshot(intent))
            }
        }

        // Registering with a null receiver first returns the last sticky broadcast
        // immediately, so the UI has data before the first real update arrives.
        context.registerReceiver(receiver, filter)?.let { sticky ->
            trySend(buildSnapshot(sticky))
        }

        awaitClose { context.unregisterReceiver(receiver) }
    }

    private fun buildSnapshot(intent: Intent): BatterySnapshot {
        val batteryManager = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager

        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
        val levelPercent = if (level >= 0 && scale > 0) (level * 100 / scale) else
            batteryManager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)

        val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL

        val pluggedType = when (intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, -1)) {
            BatteryManager.BATTERY_PLUGGED_AC -> "AC charger"
            BatteryManager.BATTERY_PLUGGED_USB -> "USB"
            BatteryManager.BATTERY_PLUGGED_WIRELESS -> "Wireless"
            else -> if (isCharging) "Charging" else "Not charging"
        }

        val technology = intent.getStringExtra(BatteryManager.EXTRA_TECHNOLOGY) ?: "Unknown"
        val temperature = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) / 10f
        val voltage = intent.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0)
        val isPresent = intent.getBooleanExtra(BatteryManager.EXTRA_PRESENT, true)

        // These BatteryManager properties are not supported on every device/OEM.
        // A value of Integer.MIN_VALUE or a huge negative number signals "not supported".
        val currentNow = safeLongProperty(batteryManager, BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)
        val currentAvg = safeLongProperty(batteryManager, BatteryManager.BATTERY_PROPERTY_CURRENT_AVERAGE)
        val chargeCounter = safeLongProperty(batteryManager, BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER)

        val designCapacity = PowerProfileReader.getDesignCapacityMilliAh(context)

        // Estimate the battery's current real full capacity from the charge counter
        // (which reports remaining charge in microamp-hours) and the current level %.
        // estimatedFullCapacity = remainingCharge / (level / 100)
        val estimatedFullCapacity: Int? = if (chargeCounter != null && levelPercent > 0) {
            val remainingMilliAh = chargeCounter / 1000.0
            (remainingMilliAh / (levelPercent / 100.0)).toInt()
        } else null

        val health: Int? = if (designCapacity != null && designCapacity > 0 && estimatedFullCapacity != null) {
            ((estimatedFullCapacity.toDouble() / designCapacity.toDouble()) * 100).toInt().coerceIn(0, 100)
        } else null

        return BatterySnapshot(
            levelPercent = levelPercent,
            isCharging = isCharging,
            chargePlugType = pluggedType,
            technology = technology,
            temperatureCelsius = temperature,
            voltageMilliVolts = voltage,
            presentCurrentMicroAmps = currentNow,
            averageCurrentMicroAmps = currentAvg,
            remainingChargeMicroAh = chargeCounter,
            isPresent = isPresent,
            designCapacityMilliAh = designCapacity,
            estimatedFullCapacityMilliAh = estimatedFullCapacity,
            healthPercent = health
        )
    }

    private fun safeLongProperty(bm: BatteryManager, property: Int): Long? {
        return try {
            val value = bm.getLongProperty(property)
            // Unsupported properties often return Long.MIN_VALUE or 0 with no real meaning.
            if (value == Long.MIN_VALUE) null else value
        } catch (e: Exception) {
            null
        }
    }
}
