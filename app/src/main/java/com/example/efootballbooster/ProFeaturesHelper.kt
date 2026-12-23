package com.example.efootballbooster

import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.widget.Toast
import android.net.ConnectivityManager
import android.net.NetworkCapabilities


private const val PREFS_NAME = "efootball_booster_prefs"
private const val KEY_AMHARIC = "is_amharic"
private const val KEY_MODE = "selected_mode"
private const val KEY_AUTO_BOOST = "auto_boost_launch"

// 1. ምርጫዎችን ማስታወሻ (SharedPreferences)
fun saveAppPrefs(context: Context, isAmharic: Boolean, mode: String, autoBoost: Boolean) {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    prefs.edit()
        .putBoolean(KEY_AMHARIC, isAmharic)
        .putString(KEY_MODE, mode)
        .putBoolean(KEY_AUTO_BOOST, autoBoost)
        .apply()
}

fun loadIsAmharic(context: Context): Boolean {
    return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        .getBoolean(KEY_AMHARIC, false)
}

fun loadSelectedMode(context: Context): String {
    return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        .getString(KEY_MODE, "Pro Match") ?: "Pro Match"
}

fun loadAutoBoost(context: Context): Boolean {
    return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        .getBoolean(KEY_AUTO_BOOST, false)
}

// 2. ስማርት Graphics Advisor (እንደ ስልኩ RAM መጠን)
fun getSmartGraphicsAdvice(totalRamGb: Float, isAmharic: Boolean): Pair<String, String> {
    val ramRounded = totalRamGb.toInt().coerceAtLeast(2)
    return when {
        totalRamGb <= 3.5f -> {
            if (isAmharic) {
                "🎮 የግራፊክስ ምክር (${ramRounded}GB RAM)" to "የሚመከር: Graphics = Lowest / Low • Frame Rate = 30 FPS (Lag እንዳይኖር)"
            } else {
                "🎮 Graphics Advisor (${ramRounded}GB RAM)" to "Recommended: Graphics = Lowest / Low • Frame Rate = 30 FPS"
            }
        }
        totalRamGb <= 5.5f -> {
            if (isAmharic) {
                "🎮 የግራፊክስ ምክር (${ramRounded}GB RAM)" to "የሚመከር: Graphics = Low / Standard • Frame Rate = 60 FPS"
            } else {
                "🎮 Graphics Advisor (${ramRounded}GB RAM)" to "Recommended: Graphics = Low / Standard • Frame Rate = 60 FPS"
            }
        }
        else -> {
            if (isAmharic) {
                "🎮 የግራፊክስ ምክር (${ramRounded}GB RAM)" to "የሚመከር: Graphics = Standard / High • Frame Rate = 60 FPS"
            } else {
                "🎮 Graphics Advisor (${ramRounded}GB RAM)" to "Recommended: Graphics = Standard / High • Frame Rate = 60 FPS"
            }
        }
    }
}

// 3. 4G / LTE Only ቅንብር መክፈቻ
fun open4gNetworkSettings(context: Context) {
    val intents = listOf(
        Intent(Intent.ACTION_MAIN).setClassName("com.android.phone", "com.android.phone.settings.RadioInfo"),
        Intent(Intent.ACTION_MAIN).setClassName("com.android.settings", "com.android.settings.RadioInfo"),
        Intent(Settings.ACTION_NETWORK_OPERATOR_SETTINGS),
        Intent(Settings.ACTION_WIRELESS_SETTINGS)
    )
    for (intent in intents) {
        try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            return
        } catch (_: Exception) {}
    }
    Toast.makeText(context, "Open Settings > SIM & Network > Preferred Network > 4G", Toast.LENGTH_LONG).show()
}
// 4. Wi-Fi ሁኔታ እና ቅንብር መክፈቻ
fun getWifiStatusText(context: Context, isAmharic: Boolean): String {
    return try {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val caps = cm.getNetworkCapabilities(cm.activeNetwork)
        val isWifi = caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        if (isWifi) {
            if (isAmharic) "ተገናኝቷል (Wi-Fi)" else "Connected (Wi-Fi)"
        } else {
            if (isAmharic) "አልተገናኘም" else "Not Connected"
        }
    } catch (_: Exception) {
        if (isAmharic) "አልተገናኘም" else "Not Connected"
    }
}

fun openWifiSettings(context: Context) {
    try {
        val intent = Intent(Settings.ACTION_WIFI_SETTINGS)
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    } catch (_: Exception) {
        Toast.makeText(context, "Open Settings > Wi-Fi", Toast.LENGTH_SHORT).show()
    }
}
