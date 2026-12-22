package com.example.efootballbooster

import android.Manifest
import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Build
import android.telephony.SubscriptionManager
import android.telephony.TelephonyManager
import androidx.core.content.ContextCompat

// One "snapshot" of everything the dashboard shows
data class DeviceInfo(
    val model: String,
    val availableGb: Float,
    val totalGb: Float,
    val tempC: Float?,      // null = phone did not report it
    val carrier: String,
    val network: String
)

fun readDeviceInfo(context: Context): DeviceInfo {
    // RAM
    val memory = ActivityManager.MemoryInfo()
    context.getSystemService(ActivityManager::class.java).getMemoryInfo(memory)
    val gb = 1024f * 1024f * 1024f

    // Battery temperature arrives in tenths of a degree (385 = 38.5°C)
    val battery = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    val tenths = battery?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1) ?: -1

    return DeviceInfo(
        model = "${Build.MANUFACTURER.replaceFirstChar { it.uppercase() }} ${Build.MODEL}",
        availableGb = memory.availMem / gb,
        totalGb = memory.totalMem / gb,
        tempC = if (tenths >= 0) tenths / 10f else null,
        carrier = readCarrier(context),
        network = readNetwork(context)
    )
}

// On dual-SIM phones, use the SIM that is selected for mobile data
private fun dataSimManager(context: Context): TelephonyManager {
    val manager = context.getSystemService(TelephonyManager::class.java)
    val id = SubscriptionManager.getDefaultDataSubscriptionId()
    return if (id != SubscriptionManager.INVALID_SUBSCRIPTION_ID)
        manager.createForSubscriptionId(id) else manager
}

private fun readCarrier(context: Context): String {
    val sim = dataSimManager(context)
    // 636 = Ethiopia, 01 = Ethio Telecom, 02 = Safaricom
    return when (sim.simOperator) {
        "63601" -> "Ethio Telecom"
        "63602" -> "Safaricom Ethiopia"
        else -> sim.simOperatorName.ifBlank { "No SIM detected" }
    }
}

private fun readNetwork(context: Context): String {
    val connectivity = context.getSystemService(ConnectivityManager::class.java)
    val caps = connectivity.getNetworkCapabilities(connectivity.activeNetwork)
        ?: return "Offline"

    if (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) return "Wi-Fi"
    if (!caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)) return "Other"

    val allowed = ContextCompat.checkSelfPermission(
        context, Manifest.permission.READ_PHONE_STATE
    ) == PackageManager.PERMISSION_GRANTED
    if (!allowed) return "Mobile data (permission needed)"

    return try {
        when (dataSimManager(context).dataNetworkType) {
            TelephonyManager.NETWORK_TYPE_NR -> "5G"
            TelephonyManager.NETWORK_TYPE_LTE -> "4G"
            TelephonyManager.NETWORK_TYPE_UMTS,
            TelephonyManager.NETWORK_TYPE_HSPA,
            TelephonyManager.NETWORK_TYPE_HSPAP,
            TelephonyManager.NETWORK_TYPE_HSDPA,
            TelephonyManager.NETWORK_TYPE_HSUPA -> "3G"
            TelephonyManager.NETWORK_TYPE_EDGE,
            TelephonyManager.NETWORK_TYPE_GPRS -> "2G"
            else -> "Mobile data"
        }
    } catch (e: SecurityException) {
        "Mobile data"
    }
}
