package com.example.efootballbooster

import android.content.Intent
import android.net.VpnService
import android.os.ParcelFileDescriptor

class BoostVpnService : VpnService() {
    private var vpnInterface: ParcelFileDescriptor? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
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

            // eFootball እና ይህ አፕ ሳይዘጉ ቀጥታ ኢንተርኔት እንዲጠቀሙ
            try {
                builder.addDisallowedApplication("jp.konami.pesam")
            } catch (_: Exception) {}

            try {
                builder.addDisallowedApplication(packageName)
            } catch (_: Exception) {}

            vpnInterface = builder.establish()
        } catch (_: Exception) {}
    }

    override fun onDestroy() {
        try {
            vpnInterface?.close()
        } catch (_: Exception) {}
        vpnInterface = null
        super.onDestroy()
    }
}
