package com.example.efootballbooster

import android.Manifest
import android.content.pm.PackageManager
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import com.example.efootballbooster.ui.theme.EFootballBoosterTheme

class MainActivity : ComponentActivity() {

    // Shows the system permission popup. The dashboard refreshes itself afterwards.
    private val askPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            // If Android no longer shows the popup, send the user to app settings
            if (!granted && userTappedButton &&
                !shouldShowRequestPermissionRationale(Manifest.permission.READ_PHONE_STATE)
            ) {
                startActivity(
                    Intent(
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.fromParts("package", packageName, null)
                    )
                )
            }
        }

    private var userTappedButton = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Light status-bar icons on our dark background
        val dark = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = dark, navigationBarStyle = dark)

        setContent {
            EFootballBoosterTheme {
                DashboardScreen(onAllowPermission = {
                    userTappedButton = true
                    askPermission.launch(Manifest.permission.READ_PHONE_STATE)
                })
            }
        }

        val granted = ContextCompat.checkSelfPermission(
            this, Manifest.permission.READ_PHONE_STATE
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted && savedInstanceState == null) {
            askPermission.launch(Manifest.permission.READ_PHONE_STATE)
        }
    }
}
