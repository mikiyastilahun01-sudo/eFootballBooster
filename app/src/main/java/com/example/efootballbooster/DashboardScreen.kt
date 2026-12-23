package com.example.efootballbooster

import android.Manifest
import android.app.Activity
import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.net.VpnService
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.example.efootballbooster.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val EFOOTBALL_PACKAGE = "jp.konami.pesam"
private const val TELEGRAM_USERNAME = "@micah_t"
private const val TELEGRAM_URL = "https://t.me/micah_t"
private const val APP_VERSION = "1.1.0"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(onAllowPermission: () -> Unit) {
    var showSplash by remember { mutableStateOf(true) }
    if (showSplash) {
        SplashScreen(onFinished = { showSplash = false })
        return
    }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var info by remember { mutableStateOf(readDeviceInfo(context)) }
    var storageInfo by remember { mutableStateOf(getStorageInfoGb()) }

    var selectedMode by remember { mutableStateOf(loadSelectedMode(context)) }
    var isAmharic by remember { mutableStateOf(loadIsAmharic(context)) }
    var autoBoostOnLaunch by remember { mutableStateOf(loadAutoBoost(context)) }
    val strings = if (isAmharic) AmharicStrings else EnglishStrings

    var menuExpanded by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var showTipsDialog by remember { mutableStateOf(false) }

    var showBoostOverlay by remember { mutableStateOf(false) }
    var boostProgress by remember { mutableStateOf(0) }
    var boostStepText by remember { mutableStateOf("") }
    var boostDone by remember { mutableStateOf(false) }
    var boostResultText by remember { mutableStateOf("") }

    // Android 13+ Notification Permission Launcher
    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ -> }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    LaunchedEffect(Unit) {
        while (true) {
            info = readDeviceInfo(context)
            storageInfo = getStorageInfoGb()
            delay(2000)
        }
    }

    val hot = (info.tempC ?: 0f) > 40f
    val lowStorage = storageInfo.first < 3.0f
    val healthy = !hot && !lowStorage && info.network != "Offline"
    val cleanPhoneName = cleanDeviceModel(info.model)

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = DeepSpaceBlack,
            topBar = {
                TopAppBar(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("⚡ ", fontSize = 20.sp)
                            Text(
                                strings.appTitle,
                                fontWeight = FontWeight.Black,
                                color = Color.White,
                                fontSize = 18.sp
                            )
                        }
                    },
                    actions = {
                        GlowingDot(if (healthy) NeonGreen else AlertRed)
                        Box {
                            IconButton(onClick = { menuExpanded = true }) {
                                Text("⋮", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                            }
                            DropdownMenu(
                                expanded = menuExpanded,
                                onDismissRequest = { menuExpanded = false },
                                modifier = Modifier.background(Color(0xFF0D1B2A))
                            ) {
                                DropdownMenuItem(
                                    text = { Text(strings.langMenu, color = Color(0xFF00E676), fontWeight = FontWeight.Bold) },
                                    onClick = {
                                        menuExpanded = false
                                        isAmharic = !isAmharic
                                        saveAppPrefs(context, isAmharic, selectedMode, autoBoostOnLaunch)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(if (isAmharic) "🔄 አዲስ ቨርዥን ፈትሽ" else "🔄 Check Updates", color = Color(0xFFFFD740)) },
                                    onClick = {
                                        menuExpanded = false
                                        openTelegram(context)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("📢 Telegram ($TELEGRAM_USERNAME)", color = Color.White) },
                                    onClick = {
                                        menuExpanded = false
                                        openTelegram(context)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(strings.tipsMenu, color = Color.White) },
                                    onClick = {
                                        menuExpanded = false
                                        showTipsDialog = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(strings.shareMenu, color = Color.White) },
                                    onClick = {
                                        menuExpanded = false
                                        shareApp(context)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(strings.aboutMenu, color = Color(0xFF00D2FF), fontWeight = FontWeight.Bold) },
                                    onClick = {
                                        menuExpanded = false
                                        showAboutDialog = true
                                    }
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = DeepSpaceBlack)
                )
            },
            bottomBar = {
                BoostAndLaunchBar(
                    strings = strings,
                    isBoosting = showBoostOverlay && !boostDone,
                    onBoost = {
                        if (!showBoostOverlay) {
                            scope.launch {
                                showBoostOverlay = true
                                boostDone = false
                                boostProgress = 10
                                val ramBefore = info.availableGb

                                boostStepText = "Cleaning background apps..."
                                withContext(Dispatchers.IO) { cleanBackgroundApps(context) }
                                for (p in 15..55 step 10) {
                                    boostProgress = p
                                    delay(160)
                                }

                                boostStepText = "Optimizing $selectedMode..."
                                for (p in 60..85 step 8) {
                                    boostProgress = p
                                    delay(160)
                                }

                                boostStepText = "Stabilizing network..."
                                boostProgress = 95
                                delay(300)

                                val updated = readDeviceInfo(context)
                                info = updated
                                val freedMb = ((updated.availableGb - ramBefore) * 1024).toInt()
                                val freedText = if (freedMb > 5) "+$freedMb MB RAM Freed" else "RAM Optimized"

                                showGameModeNotification(context, selectedMode, updated.availableGb, updated.tempC)

                                boostProgress = 100
                                boostResultText = "$selectedMode • $freedText"
                                boostDone = true
                            }
                        }
                    },
                    onLaunch = {
                        if (autoBoostOnLaunch) {
                            scope.launch {
                                Toast.makeText(context, "⚡ Auto-Boosting...", Toast.LENGTH_SHORT).show()
                                withContext(Dispatchers.IO) { cleanBackgroundApps(context) }
                                val updated = readDeviceInfo(context)
                                info = updated
                                showGameModeNotification(context, selectedMode, updated.availableGb, updated.tempC)
                                launchGameOnly(context)
                            }
                        } else {
                            launchGameOnly(context)
                        }
                    }
                )
            }
        ) { padding ->
            Column(
                Modifier
                    .padding(padding)
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                GameModeSelector(
                    selectedMode = selectedMode,
                    onSelect = { mode ->
                        selectedMode = mode
                        saveAppPrefs(context, isAmharic, selectedMode, autoBoostOnLaunch)
                    }
                )

                NeonCard(title = strings.deviceHealth) {
                    InfoRow(strings.phone, cleanPhoneName)
                    InfoRow(strings.ramFree, "%.1f / %.1f GB".format(info.availableGb, info.totalGb))
                    LinearProgressIndicator(
                        progress = { (1f - info.availableGb / info.totalGb).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                        color = Color(0xFF00D2FF),
                        trackColor = Color(0xFF1B2B3E)
                    )
                    InfoRow(
                        if (isAmharic) "ነጻ ቦታ (Storage)" else "Free Storage",
                        "%.1f / %.0f GB".format(storageInfo.first, storageInfo.second),
                        if (lowStorage) AlertRed else NeonGreen
                    )
                    if (lowStorage) {
                        OutlinedButton(
                            onClick = { openStorageSettings(context) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, AlertRed.copy(alpha = 0.7f))
                        ) {
                            Text(
                                if (isAmharic) "🧹 ቦታ ሞልቷል! Storage አጽዳ" else "🧹 Low Storage! Clean Now",
                                color = AlertRed,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                    }
                    InfoRow(
                        strings.batteryTemp,
                        info.tempC?.let { "%.1f °C".format(it) } ?: "Unknown",
                        if (hot) AlertRed else NeonGreen
                    )
                    if (hot) Text(strings.hotWarning, color = AlertRed, fontSize = 12.sp)
                }
                NeonCard(title = strings.simNetwork) {
                    val local = info.carrier.startsWith("Ethio") || info.carrier.startsWith("Safaricom")
                    val wifiText = getWifiStatusText(context, isAmharic)
                    val wifiOn = wifiText.contains("Wi-Fi")

                    InfoRow(strings.carrier, info.carrier, if (local) NeonBlue else TextPrimary)
                    InfoRow(
                        strings.connection,
                        info.network,
                        if (info.network == "Offline") AlertRed else NeonGreen
                    )
                    InfoRow(
                        "Wi-Fi",
                        wifiText,
                        if (wifiOn) NeonGreen else TextSecondary
                    )
                    if (info.network.contains("permission")) {
                        OutlinedButton(onClick = onAllowPermission) { Text("Allow phone access") }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { open4gNetworkSettings(context) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, Color(0xFF00D2FF).copy(alpha = 0.6f))
                        ) {
                            Text("📡 4G / LTE", color = Color(0xFF00D2FF), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                        OutlinedButton(
                            onClick = { openWifiSettings(context) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, Color(0xFF00E676).copy(alpha = 0.6f))
                        ) {
                            Text("📶 Wi-Fi", color = Color(0xFF00E676), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }

                MultiPingCard(strings = strings)

                QuickTogglesCard(
                    strings = strings,
                    totalRamGb = info.totalGb,
                    isAmharic = isAmharic,
                    autoBoostOnLaunch = autoBoostOnLaunch,
                    onAutoBoostChange = { checked ->
                        autoBoostOnLaunch = checked
                        saveAppPrefs(context, isAmharic, selectedMode, autoBoostOnLaunch)
                    }
                )

                Spacer(modifier = Modifier.height(6.dp))
            }
        }

        if (showBoostOverlay) {
            BoostOverlay(
                progress = boostProgress,
                stepText = boostStepText,
                isDone = boostDone,
                resultText = boostResultText,
                onDismiss = { showBoostOverlay = false }
            )
        }
    }

    if (showAboutDialog) {
        AboutDialog(onDismiss = { showAboutDialog = false }, onTelegramClick = { openTelegram(context) })
    }
    if (showTipsDialog) {
        LagFixTipsDialog(onDismiss = { showTipsDialog = false })
    }
}
@Composable
private fun QuickTogglesCard(
    strings: AppStrings,
    totalRamGb: Float,
    isAmharic: Boolean,
    autoBoostOnLaunch: Boolean,
    onAutoBoostChange: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val vpnBlockEnabled by BoostVpnService.isRunning.collectAsState()
    val hudEnabled by FloatingHudService.isRunning.collectAsState()
    var dndEnabled by remember { mutableStateOf(isDndCurrentlyOn(context)) }
    val (gfxTitle, gfxDesc) = getSmartGraphicsAdvice(totalRamGb, isAmharic)

    val vpnLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            startVpnBlocker(context)
        } else {
            Toast.makeText(context, "VPN permission denied", Toast.LENGTH_SHORT).show()
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                dndEnabled = isDndCurrentlyOn(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    NeonCard(title = strings.quickToggles) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(strings.vpnTitle, color = Color.White, fontSize = 14.sp)
                Text(strings.vpnDesc, color = Color.Gray, fontSize = 11.sp)
            }
            Switch(
                checked = vpnBlockEnabled,
                onCheckedChange = { checked ->
                    if (checked) {
                        val prepareIntent = VpnService.prepare(context)
                        if (prepareIntent != null) {
                            vpnLauncher.launch(prepareIntent)
                        } else {
                            startVpnBlocker(context)
                        }
                    } else {
                        stopVpnBlocker(context)
                    }
                },
                colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = Color(0xFF00D2FF))
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(strings.dndTitle, color = Color.White, fontSize = 14.sp)
                Text(strings.dndDesc, color = Color.Gray, fontSize = 11.sp)
            }
            Switch(
                checked = dndEnabled,
                onCheckedChange = { checked ->
                    dndEnabled = setDndMode(context, checked)
                },
                colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = Color(0xFF00D2FF))
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(strings.autoBoostTitle, color = Color.White, fontSize = 14.sp)
                Text(strings.autoBoostDesc, color = Color.Gray, fontSize = 11.sp)
            }
            Switch(
                checked = autoBoostOnLaunch,
                onCheckedChange = onAutoBoostChange,
                colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = Color(0xFF00E676))
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    if (isAmharic) "🎯 ጌም ውስጥ ፒንግ/ሙቀት (HUD)" else "🎯 Floating Game HUD",
                    color = Color.White,
                    fontSize = 14.sp
                )
                Text(
                    if (isAmharic) "ስትጫወት ከላይ Ping እና ሙቀት ያሳያል" else "Live Ping & Temp overlay in game",
                    color = Color.Gray,
                    fontSize = 11.sp
                )
            }
            Switch(
                checked = hudEnabled,
                onCheckedChange = { checked ->
                    if (checked) {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(context)) {
                            val intent = Intent(
                                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                Uri.parse("package:${context.packageName}")
                            )
                            context.startActivity(intent)
                            Toast.makeText(
                                context,
                                "Allow 'Display over other apps' then turn ON again",
                                Toast.LENGTH_LONG
                            ).show()
                        } else {
                            context.startService(Intent(context, FloatingHudService::class.java))
                        }
                    } else {
                        val stopIntent = Intent(context, FloatingHudService::class.java).apply {
                            action = FloatingHudService.ACTION_STOP
                        }
                        context.startService(stopIntent)
                    }
                },
                colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = Color(0xFF00D2FF))
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF13263A), RoundedCornerShape(10.dp))
                .padding(12.dp)
        ) {
            Text(gfxTitle, color = Color(0xFF00D2FF), fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(4.dp))
            Text(gfxDesc, color = Color(0xFFD0DCE8), fontSize = 12.sp)
        }
    }
}
@Composable
private fun BoostAndLaunchBar(
    strings: AppStrings,
    isBoosting: Boolean,
    onBoost: () -> Unit,
    onLaunch: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(DeepSpaceBlack)
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .height(54.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Brush.horizontalGradient(listOf(Color(0xFF00B4D8), Color(0xFF00E5FF))))
                .clickable(enabled = !isBoosting) { onBoost() },
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (isBoosting) strings.boosting else strings.boost,
                color = Color.Black,
                fontSize = 15.sp,
                fontWeight = FontWeight.Black
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .height(54.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Brush.horizontalGradient(listOf(Color(0xFF00C853), Color(0xFF00E676))))
                .clickable { onLaunch() },
            contentAlignment = Alignment.Center
        ) {
            Text(strings.launch, color = Color.Black, fontSize = 15.sp, fontWeight = FontWeight.Black)
        }
    }
}

@Composable
private fun AboutDialog(onDismiss: () -> Unit, onTelegramClick: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF0D1B2A),
        title = { Text("⚡ eFootball Booster ET", fontWeight = FontWeight.Black, fontSize = 19.sp, color = Color(0xFF00D2FF)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("App Version: $APP_VERSION", color = Color.Gray, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF13263A))
                        .border(1.dp, Color(0xFF00D2FF).copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("Developer", color = Color.Gray, fontSize = 11.sp)
                    Text("MICAH TILAHUN", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Text("ሚኪያስ ጥላሁን", color = Color(0xFFD0DCE8), fontSize = 14.sp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF00D2FF).copy(alpha = 0.15f))
                            .clickable { onTelegramClick() }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Telegram:", color = Color.White, fontSize = 13.sp)
                        Text(
                            TELEGRAM_USERNAME,
                            color = Color(0xFF00D2FF),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            textDecoration = TextDecoration.Underline
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("CLOSE", color = Color(0xFF00D2FF), fontWeight = FontWeight.Bold) }
        }
    )
}

@Composable
private fun LagFixTipsDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF0D1B2A),
        title = { Text("💡 eFootball Lag Fix Tips", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Color(0xFF00D2FF)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("• Don't play while charging (heat causes lag).", color = Color(0xFFD0DCE8), fontSize = 13.sp)
                Text("• Test Ping first: pick the fastest DNS under 80 ms.", color = Color(0xFFD0DCE8), fontSize = 13.sp)
                Text("• Use Force 4G / LTE Only to stop 3G drops.", color = Color(0xFFD0DCE8), fontSize = 13.sp)
                Text("• Tap BOOST before every online match.", color = Color(0xFFD0DCE8), fontSize = 13.sp)
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("GOT IT", color = Color(0xFF00D2FF), fontWeight = FontWeight.Bold) }
        }
    )
}

@Composable
private fun GameModeSelector(selectedMode: String, onSelect: (String) -> Unit) {
    val modes = listOf("Balanced", "Pro Match", "Cool Mode")
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        modes.forEach { mode ->
            val isSelected = mode == selectedMode
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isSelected) Color(0xFF00D2FF).copy(alpha = 0.2f) else Color(0xFF0D1B2A))
                    .border(1.dp, if (isSelected) Color(0xFF00D2FF) else Color(0xFF1E324A), RoundedCornerShape(12.dp))
                    .clickable { onSelect(mode) }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    mode,
                    color = if (isSelected) Color(0xFF00D2FF) else Color.Gray,
                    fontSize = 12.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                )
            }
        }
    }
}

@Composable
private fun NeonCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, Brush.linearGradient(listOf(Color(0xFF00D2FF).copy(alpha = 0.45f), Color(0xFF132A45)))),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0D1B2A))
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
            content()
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String, color: Color = TextPrimary) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(label, color = TextSecondary, fontSize = 14.sp)
        Text(value, Modifier.weight(1f), color = color, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.End)
    }
}

@Composable
private fun GlowingDot(color: Color) {
    Box(
        Modifier.padding(end = 4.dp).size(28.dp)
            .background(Brush.radialGradient(listOf(color.copy(alpha = 0.7f), Color.Transparent))),
        contentAlignment = Alignment.Center
    ) {
        Box(Modifier.size(10.dp).background(color, CircleShape))
    }
}

private fun openTelegram(context: Context) {
    try { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(TELEGRAM_URL))) } catch (_: Exception) {
        Toast.makeText(context, "Could not open Telegram", Toast.LENGTH_SHORT).show()
    }
}

private fun shareApp(context: Context) {
    try {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, "Check out eFootball Booster ET v$APP_VERSION! Telegram: $TELEGRAM_URL")
        }
        context.startActivity(Intent.createChooser(intent, "Share eFootball Booster ET"))
    } catch (_: Exception) {}
}

private fun launchGameOnly(context: Context) {
    val intent = context.packageManager.getLaunchIntentForPackage(EFOOTBALL_PACKAGE)
        ?: Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$EFOOTBALL_PACKAGE"))
    try { context.startActivity(intent) } catch (_: Exception) {
        Toast.makeText(context, "Could not open eFootball", Toast.LENGTH_SHORT).show()
    }
}

private fun cleanDeviceModel(raw: String): String {
    val words = raw.trim().split("\\s+".toRegex())
    return if (words.size >= 3 && words[0].equals("TECNO", ignoreCase = true)) "TECNO ${words.last()}"
    else if (raw.length > 22) raw.takeLast(20).trim()
    else raw
}

private fun cleanBackgroundApps(context: Context) {
    try {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        for (app in context.packageManager.getInstalledApplications(0)) {
            if (app.packageName != context.packageName && app.packageName != EFOOTBALL_PACKAGE) {
                try { am?.killBackgroundProcesses(app.packageName) } catch (_: Exception) {}
            }
        }
        System.gc()
    } catch (_: Exception) {}
}
