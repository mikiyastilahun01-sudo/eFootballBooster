package com.example.efootballbooster

import android.content.Context
import android.content.Intent
import android.net.VpnService
import android.os.ParcelFileDescriptor
import kotlinx.coroutines.flow.MutableStateFlow

const val EFOOTBALL = "jp.konami.pesam"

fun enableDnd(context: Context, enable: Boolean = true): Boolean {
    return setDndMode(context, enable)
}

class BoostVpnService : VpnService() {
    private var vpnInterface: ParcelFileDescriptor? = null

    companion object {
        const val ACTION_STOP = "com.example.efootballbooster.ACTION_STOP"
        const val EFOOTBALL = "jp.konami.pesam"
        val isRunning = MutableStateFlow(false)

        fun enableDnd(context: Context, enable: Boolean = true): Boolean {
            return setDndMode(context, enable)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopVpn()
            stopSelf()
            return START_NOT_STICKY
        }
        startVpn()
        return START_STICKY
    }

    private fun startVpn() {
        try {
            vpnInterface?.close()
            val builder = Builder()
                .setSession("eFootball Booster ET")
                .addAddress("10.0.0.2", 32)
                .addRoute("0.0.0.0", 0)
                .addDnsServer("1.1.1.1")

            try {
                builder.addDisallowedApplication(EFOOTBALL)
            } catch (_: Exception) {}

            try {
                builder.addDisallowedApplication(packageName)
            } catch (_: Exception) {}

            vpnInterface = builder.establish()
            isRunning.value = vpnInterface != null
        } catch (_: Exception) {
            isRunning.value = false
        }
    }

    private fun stopVpn() {
        try {
            vpnInterface?.close()
        } catch (_: Exception) {}
        vpnInterface = null
        isRunning.value = false
    }

    override fun onDestroy() {
        stopVpn()
        super.onDestroy()
    }
}
