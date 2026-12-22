package com.example.efootballbooster

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import android.widget.Toast
import androidx.compose.runtime.mutableStateOf

const val EFOOTBALL = "jp.konami.pesam"

// A "sinkhole" firewall: blocked apps send traffic into the VPN and it goes nowhere.
// eFootball and our app skip the VPN, so they use the normal internet.
class BoostVpnService : VpnService() {

    private var tunnel: ParcelFileDescriptor? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopBoost()
            return START_NOT_STICKY
        }
        showNotification()
        if (tunnel == null) {
            tunnel = try {
                Builder()
                    .setSession("eFootball Booster")
                    // Capture all IPv4 and IPv6 traffic
                    .addAddress("10.0.0.2", 32)
                    .addRoute("0.0.0.0", 0)
                    .addAddress("fd00::2", 128)
                    .addRoute("::", 0)
                    // These apps are NOT blocked
                    .addDisallowedApplication(EFOOTBALL)
                    .addDisallowedApplication(packageName)
                    // If eFootball login fails, remove the // below:
                    // .addDisallowedApplication("com.google.android.gms")
                    .establish()
            } catch (e: Exception) {
                null
            }
        }
        if (tunnel == null) {
            Toast.makeText(this, "Firewall could not start", Toast.LENGTH_LONG).show()
            stopBoost()
        } else {
            isRunning.value = true
            // We never read from the tunnel, so blocked packets are simply dropped
        }
        return START_NOT_STICKY
    }

    private fun showNotification() {
        if (Build.VERSION.SDK_INT < 26) return
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel("boost", "Boost", NotificationManager.IMPORTANCE_LOW)
        )
        val stop = PendingIntent.getService(
            this, 0,
            Intent(this, BoostVpnService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE
        )
        startForeground(
            1,
            Notification.Builder(this, "boost")
                .setSmallIcon(android.R.drawable.ic_lock_lock)
                .setContentTitle("Boost on: other apps are offline")
                .addAction(Notification.Action.Builder(null, "Stop", stop).build())
                .build()
        )
    }

    private fun stopBoost() {
        tunnel?.close()
        tunnel = null
        isRunning.value = false
        restoreDnd(this)
        stopSelf()
    }

    // Called if the user disconnects the VPN from Android settings
    override fun onRevoke() = stopBoost()

    override fun onDestroy() {
        tunnel?.close()
        isRunning.value = false
        super.onDestroy()
    }

    companion object {
        const val ACTION_STOP = "stop"
        val isRunning = mutableStateOf(false)

        // Blocks calls and notifications, but game sound still plays
        fun enableDnd(context: Context) {
            val manager = context.getSystemService(NotificationManager::class.java)
            if (!manager.isNotificationPolicyAccessGranted) return
            val prefs = context.getSharedPreferences("boost", Context.MODE_PRIVATE)
            if (!prefs.contains("dnd")) {
                prefs.edit().putInt("dnd", manager.currentInterruptionFilter).apply()
            }
            manager.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALARMS)
        }

        // Puts DND back the way it was before boosting
        fun restoreDnd(context: Context) {
            val manager = context.getSystemService(NotificationManager::class.java)
            val prefs = context.getSharedPreferences("boost", Context.MODE_PRIVATE)
            if (prefs.contains("dnd") && manager.isNotificationPolicyAccessGranted) {
                manager.setInterruptionFilter(
                    prefs.getInt("dnd", NotificationManager.INTERRUPTION_FILTER_ALL)
                )
                prefs.edit().remove("dnd").apply()
            }
        }
    }
}
