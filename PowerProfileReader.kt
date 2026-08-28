package com.shiwang.batteryhealth.data

import android.content.Context
import android.util.Log

/**
 * Android does not expose a public API for a device's factory-rated ("design")
 * battery capacity. Every battery-health app on the Play Store (including the
 * one this project is inspired by) reads it the same way: via reflection on
 * the internal PowerProfile class that OEMs ship inside the framework jar.
 *
 * This is not a private/blocked API call, not obfuscated, and does not require
 * any special permission — it simply isn't part of the public SDK surface, so
 * we reach it with reflection. It can fail silently on some OEM skins; when it
 * does, health % simply won't be shown, which the UI already handles.
 */
object PowerProfileReader {

    private const val POWER_PROFILE_CLASS = "com.android.internal.os.PowerProfile"
    private const val TAG = "PowerProfileReader"

    fun getDesignCapacityMilliAh(context: Context): Int? {
        return try {
            val powerProfileClass = Class.forName(POWER_PROFILE_CLASS)
            val constructor = powerProfileClass.getConstructor(Context::class.java)
            val powerProfile = constructor.newInstance(context)

            val method = powerProfileClass.getMethod("getBatteryCapacity")
            val capacity = method.invoke(powerProfile) as Double

            if (capacity > 0) capacity.toInt() else null
        } catch (e: Exception) {
            Log.w(TAG, "Could not read design capacity via PowerProfile reflection", e)
            null
        }
    }
}
