package com.example.efootballbooster

import android.app.Activity
import android.app.NotificationManager
import android.content.Intent
import android.net.VpnService
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.example.efootballbooster.ui.theme.*
import kotlinx.coroutines.delay

private enum class Step { IDLE, EXPLAIN_VPN, ASK_DND, OPTIMIZING }

// Returns the function that the big button calls
@Composable
fun rememberBoostAction(): () -> Unit {
    val context = LocalContext.current
    var step by rememberSaveable { mutableStateOf(Step.IDLE) }

    // Android's own "allow VPN?" popup
    val vpnLauncher = rememberLauncherForActivityResult(StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) step = Step.ASK_DND
        else Toast.makeText(context, "VPN permission denied", Toast.LENGTH_SHORT).show()
    }

    // Runs when the user comes back from the DND settings screen
    val dndLauncher = rememberLauncherForActivityResult(StartActivityForResult()) {
        BoostVpnService.enableDnd(context)
        step = Step.OPTIMIZING
    }

    when (step) {
        Step.EXPLAIN_VPN -> Ask(
            title = "Block background internet?",
            text = "A local VPN on your phone cuts internet for other apps while you play. " +
                "Your data is not sent to us. Messages will wait until you stop the boost.",
            yes = "Continue",
            no = "Cancel",
            onYes = {
                step = Step.IDLE
                val permission = VpnService.prepare(context)
                if (permission != null) vpnLauncher.launch(permission) else step = Step.ASK_DND
            },
            onNo = { step = Step.IDLE }
        )

        Step.ASK_DND -> Ask(
            title = "Distraction free mode?",
            text = "Do Not Disturb blocks calls and notifications while you play.",
            yes = "Turn on",
            no = "Skip",
            onYes = {
                val manager = context.getSystemService(NotificationManager::class.java)
                if (manager.isNotificationPolicyAccessGranted) {
                    BoostVpnService.enableDnd(context)
                    step = Step.OPTIMIZING
                } else {
                    step = Step.IDLE
                    dndLauncher.launch(
                        Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
                    )
                }
            },
            onNo = { step = Step.OPTIMIZING }
        )

        Step.OPTIMIZING -> {
            Dialog(
                onDismissRequest = {},
                properties = DialogProperties(usePlatformDefaultWidth = false)
            ) {
                Column(
                    Modifier.fillMaxSize().background(DeepSpaceBlack),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator(
                        Modifier.size(140.dp), color = NeonBlue, strokeWidth = 8.dp
                    )
                    Spacer(Modifier.height(32.dp))
                    Text("Optimizing Network…", color = NeonBlue, fontWeight = FontWeight.Black)
                }
            }
            LaunchedEffect(Unit) {
                ContextCompat.startForegroundService(
                    context, Intent(context, BoostVpnService::class.java)
                )
                delay(2500)
                step = Step.IDLE
                context.packageManager.getLaunchIntentForPackage(EFOOTBALL)
                    ?.let { context.startActivity(it) }
            }
        }

        Step.IDLE -> Unit
    }

    return {
        if (context.packageManager.getLaunchIntentForPackage(EFOOTBALL) == null) {
            Toast.makeText(
                context, "Please install eFootball first ⚽", Toast.LENGTH_LONG
            ).show()
        } else {
            step = Step.EXPLAIN_VPN
        }
    }
}

@Composable
private fun Ask(
    title: String, text: String, yes: String, no: String,
    onYes: () -> Unit, onNo: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onNo,
        title = { Text(title) },
        text = { Text(text) },
        confirmButton = { TextButton(onYes) { Text(yes) } },
        dismissButton = { TextButton(onNo) { Text(no) } }
    )
}

// Stop button and DNS shortcut, shown on the dashboard
@Composable
fun BoostControls() {
    val context = LocalContext.current
    if (BoostVpnService.isRunning.value) {
        Button(
            onClick = {
                context.startService(
                    Intent(context, BoostVpnService::class.java)
                        .setAction(BoostVpnService.ACTION_STOP)
                )
            },
            colors = ButtonDefaults.buttonColors(containerColor = AlertRed),
            modifier = Modifier.fillMaxWidth()
        ) { Text("Stop boost") }
    }
    OutlinedButton(
        onClick = {
            Toast.makeText(
                context, "Private DNS → one.one.one.one or dns.google", Toast.LENGTH_LONG
            ).show()
            context.startActivity(Intent(Settings.ACTION_WIRELESS_SETTINGS))
        },
        modifier = Modifier.fillMaxWidth()
    ) { Text("Set gaming DNS (optional)") }
}
