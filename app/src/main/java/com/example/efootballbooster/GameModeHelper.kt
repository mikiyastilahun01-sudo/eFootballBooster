package com.example.efootballbooster

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.core.app.NotificationCompat

private const val GAME_CHANNEL_ID = "efootball_game_mode"
private const val GAME_NOTIF_ID = 1001

fun showGameModeNotification(
    context: Context,
    mode: String,
    freeRamGb: Float,
    tempC: Float?
) {
    try {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                GAME_CHANNEL_ID,
                "eFootball Game Mode",
                NotificationManager.IMPORTANCE_LOW
            )
            manager.createNotificationChannel(channel)
        }
        val tempText = tempC?.let { "%.1f°C".format(it) } ?: "--"
        val ramText = "%.1f GB".format(freeRamGb)
        val notification = NotificationCompat.Builder(context, GAME_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_compass)
            .setContentTitle("⚡ eFootball Booster ET • $mode")
            .setContentText("RAM Free: $ramText  \vert{}  Temp:$tempText  |  Boosted")
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
        manager.notify(GAME_NOTIF_ID, notification)
    } catch (_: Exception) {}
}

fun startVpnBlocker(context: Context) {
    try {
        context.startService(Intent(context, BoostVpnService::class.java))
        Toast.makeText(context, "🛡️ Background Data Block ON", Toast.LENGTH_SHORT).show()
    } catch (_: Exception) {
        Toast.makeText(context, "Could not start VPN", Toast.LENGTH_SHORT).show()
    }
}

fun stopVpnBlocker(context: Context) {
    try {
        val stopIntent = Intent(context, BoostVpnService::class.java).apply {
            action = BoostVpnService.ACTION_STOP
        }
        context.startService(stopIntent)
        Toast.makeText(context, "Background Data Block OFF", Toast.LENGTH_SHORT).show()
    } catch (_: Exception) {
        try {
            context.stopService(Intent(context, BoostVpnService::class.java))
        } catch (_: Exception) {}
    }
}

fun isDndCurrentlyOn(context: Context): Boolean {
    return try {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL
    } catch (_: Exception) {
        false
    }
}

fun setDndMode(context: Context, enable: Boolean): Boolean {
    return try {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (!nm.isNotificationPolicyAccessGranted) {
            val intent = Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
            context.startActivity(intent)
            Toast.makeText(context, "Allow DND access for eFootball Booster", Toast.LENGTH_LONG).show()
            false
        } else {
            nm.setInterruptionFilter(
                if (enable) NotificationManager.INTERRUPTION_FILTER_PRIORITY
                else NotificationManager.INTERRUPTION_FILTER_ALL
            )
            enable
        }
    } catch (_: Exception) {
        false
    }
}
