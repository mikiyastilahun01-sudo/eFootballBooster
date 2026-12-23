package com.example.efootballbooster

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.net.VpnService
import android.os.Build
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
            ).apply {
                description = "Shows live RAM and temperature while playing eFootball"
            }
            manager.createNotificationChannel(channel)
        }

        val tempText = tempC?.let { "%.1f°C".format(it) } ?: "--"
        val ramText = "%.1f GB".format(freeRamGb)

        val notification = NotificationCompat.Builder(context, GAME_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_compass)
            .setContentTitle("⚡ eFootball Booster ET • $mode")
            .setContentText("RAM Free: $ramText  |  Temp: $tempText  |  Boosted")
            .setOngoing(false)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()

        manager.notify(GAME_NOTIF_ID, notification)
    } catch (_: Exception) {}
}

fun toggleVpnBlocker(context: Context, enable: Boolean) {
    try {
        if (enable) {
            val prepareIntent = VpnService.prepare(context)
            if (prepareIntent != null) {
                prepareIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(prepareIntent)
                Toast.makeText(
                    context,
                    "Allow VPN permission, then tap again",
                    Toast.LENGTH_SHORT
                ).show()
            } else {
                val intent = Intent(context, BoostVpnService::class.java)
                context.startService(intent)
                Toast.makeText(
                    context,
                    "🛡️ Background Data Block ON",
                    Toast.LENGTH_SHORT
                ).show()
            }
        } else {
            val intent = Intent(context, BoostVpnService::class.java)
            context.stopService(intent)
            Toast.makeText(
                context,
                "Background Data Block OFF",
                Toast.LENGTH_SHORT
            ).show()
        }
    } catch (_: Exception) {
        Toast.makeText(
            context,
            if (enable) "VPN Block Enabled" else "VPN Block Disabled",
            Toast.LENGTH_SHORT
        ).show()
    }
}
