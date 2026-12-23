package com.example.efootballbooster

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.BatteryManager
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import java.net.InetSocketAddress
import java.net.Socket

class FloatingHudService : Service() {

    private var windowManager: WindowManager? = null
    private var hudView: View? = null
    private var hudText: TextView? = null
    private val serviceScope = CoroutineScope(Dispatchers.Main + SupervisorJob())

    companion object {
        const val ACTION_STOP = "com.example.efootballbooster.HUD_STOP"
        private const val HUD_CHANNEL_ID = "efootball_hud_channel"
        private const val HUD_NOTIF_ID = 2002
        val isRunning = MutableStateFlow(false)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        startAsForeground()
        if (hudView == null) {
            showHud()
        }
        return START_STICKY
    }

    private fun startAsForeground() {
        try {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel = NotificationChannel(
                    HUD_CHANNEL_ID,
                    "Game HUD Overlay",
                    NotificationManager.IMPORTANCE_LOW
                )
                nm.createNotificationChannel(channel)
            }
            val notif = NotificationCompat.Builder(this, HUD_CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_menu_compass)
                .setContentTitle("eFootball Booster HUD Active")
                .setContentText("Monitoring live Ping & Battery Temp")
                .setOngoing(true)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .build()

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(HUD_NOTIF_ID, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
            } else {
                startForeground(HUD_NOTIF_ID, notif)
            }
        } catch (_: Exception) {}
    }

    private fun showHud() {
        try {
            windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager

            val layoutType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE
            }

            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                layoutType,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.START
                x = 40
                y = 140
            }

            // ዘመናዊ 2026 Glass-Neon Pill ዲዛይን
            val bg = GradientDrawable().apply {
                setColor(Color.parseColor("#E60A1624"))
                cornerRadius = 50f
                setStroke(2, Color.parseColor("#00E5FF"))
            }

            val container = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = bg
                setPadding(26, 12, 22, 12)
            }

            val tv = TextView(this).apply {
                text = "● -- ms  |  --°C"
                setTextColor(Color.WHITE)
                textSize = 12f
                typeface = Typeface.DEFAULT_BOLD
            }
            hudText = tv

            val closeBtn = TextView(this).apply {
                text = "   ✕"
                setTextColor(Color.parseColor("#FF5252"))
                textSize = 13f
                typeface = Typeface.DEFAULT_BOLD
                setOnClickListener { stopSelf() }
            }

            container.addView(tv)
            container.addView(closeBtn)

            var initialX = 0
            var initialY = 0
            var initialTouchX = 0f
            var initialTouchY = 0f

            container.setOnTouchListener { _, event ->
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        initialX = params.x
                        initialY = params.y
                        initialTouchX = event.rawX
                        initialTouchY = event.rawY
                        true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        params.x = initialX + (event.rawX - initialTouchX).toInt()
                        params.y = initialY + (event.rawY - initialTouchY).toInt()
                        try {
                            windowManager?.updateViewLayout(container, params)
                        } catch (_: Exception) {}
                        true
                    }
                    else -> false
                }
            }

            hudView = container
            windowManager?.addView(hudView, params)
            isRunning.value = true

            serviceScope.launch {
                while (isActive) {
                    val ping = withContext(Dispatchers.IO) { measureQuickPing() }
                    val temp = readBatteryTemp()
                    val pingStr = if (ping >= 0) "${ping}ms" else "Offline"
                    val tempStr = temp?.let { "%.1f°C".format(it) } ?: "--°C"

                    hudText?.text = "● $pingStr  |  $tempStr"
                    hudText?.setTextColor(
                        when {
                            ping < 0 || (temp ?: 0f) > 41f -> Color.parseColor("#FF5252")
                            ping <= 90 -> Color.parseColor("#00E676")
                            else -> Color.parseColor("#FFD740")
                        }
                    )
                    delay(3000)
                }
            }
        } catch (_: Exception) {
            isRunning.value = false
            stopSelf()
        }
    }

    private fun measureQuickPing(): Long {
        return try {
            val start = System.currentTimeMillis()
            Socket().use { socket ->
                socket.connect(InetSocketAddress("1.1.1.1", 53), 1500)
            }
            System.currentTimeMillis() - start
        } catch (_: Exception) {
            -1L
        }
    }

    private fun readBatteryTemp(): Float? {
        return try {
            val intent = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val temp = intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1) ?: -1
            if (temp > 0) temp / 10f else null
        } catch (_: Exception) {
            null
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        try {
            if (hudView != null) {
                windowManager?.removeView(hudView)
            }
        } catch (_: Exception) {}
        hudView = null
        isRunning.value = false
        super.onDestroy()
    }
}
