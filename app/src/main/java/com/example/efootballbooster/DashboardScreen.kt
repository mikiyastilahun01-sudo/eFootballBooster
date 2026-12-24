package com.example.efootballbooster

import android.Manifest
import android.app.Activity
import android.app.ActivityManager
import android.app.NotificationManager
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
import androidx.compose.ui.graphics.vector.ImageVector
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
    var livePingMs by remember { mutableStateOf<Long?>(null) }
    var packetLossPct by remember { mutableStateOf(0) }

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

    val hotThreshold = if (selectedMode == "Cool Mode") 38f else 40f
    val hot = (info.tempC ?: 0f) >= hotThreshold
    val lowStorage = storageInfo.first < 3.0f
    val healthy = !hot && !lowStorage && info.network != "Offline"
    val cleanPhoneName = cleanDeviceModel(info.model)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF040911), Color(0xFF081423), Color(0xFF050B14))
                )
            )
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        Brush.linearGradient(
                                            listOf(Color(0xFF00B4D8), Color(0xFF00E676))
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = ModernIcons.Bolt,
                                    contentDescription = null,
                                    tint = Color(0xFF04101C),
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = stripLeadingSymbol(strings.appTitle),
                                    fontWeight = FontWeight.Black,
                                    color = Color.White,
                                    fontSize = 16.sp
                                )
                                Text(
                                    text = "v$APP_VERSION • $selectedMode",
                                    color = Color(0xFF7D95AE),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    },
                    actions = {
                        GlowingDot(if (healthy) NeonGreen else AlertRed)
                        Box {
                            IconButton(onClick = { menuExpanded = true }) {
                                Icon(
                                    imageVector = ModernIcons.MoreVert,
                                    contentDescription = "Menu",
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            DropdownMenu(
                                expanded = menuExpanded,
                                onDismissRequest = { menuExpanded = false },
                                modifier = Modifier
                                    .background(Color(0xFF0C1A2A))
                                    .border(1.dp, Color(0xFF1F3852), RoundedCornerShape(8.dp))
                            ) {
                                DropdownMenuItem(
                                    leadingIcon = {
                                        Icon(ModernIcons.Globe, null, tint = Color(0xFF00E676), modifier = Modifier.size(18.dp))
                                    },
                                    text = {
                                        Text(
                                            stripLeadingSymbol(strings.langMenu),
                                            color = Color(0xFF00E676),
                                            fontWeight = FontWeight.Bold
                                        )
                                    },
                                    onClick = {
                                        menuExpanded = false
                                        isAmharic = !isAmharic
                                        saveAppPrefs(context, isAmharic, selectedMode, autoBoostOnLaunch)
                                    }
                                )
                                DropdownMenuItem(
                                    leadingIcon = {
                                        Icon(ModernIcons.Refresh, null, tint = Color(0xFFFFD740), modifier = Modifier.size(18.dp))
                                    },
                                    text = {
                                        Text(
                                            if (isAmharic) "አዲስ ቨርዥን ፈትሽ" else "Check Updates",
                                            color = Color(0xFFFFD740)
                                        )
                                    },
                                    onClick = {
                                        menuExpanded = false
                                        openTelegram(context)
                                    }
                                )
                                DropdownMenuItem(
                                    leadingIcon = {
                                        Icon(ModernIcons.Send, null, tint = Color(0xFF00E5FF), modifier = Modifier.size(18.dp))
                                    },
                                    text = { Text("Telegram ($TELEGRAM_USERNAME)", color = Color.White) },
                                    onClick = {
                                        menuExpanded = false
                                        openTelegram(context)
                                    }
                                )
                                DropdownMenuItem(
                                    leadingIcon = {
                                        Icon(ModernIcons.Lightbulb, null, tint = Color(0xFFD0DCE8), modifier = Modifier.size(18.dp))
                                    },
                                    text = { Text(stripLeadingSymbol(strings.tipsMenu), color = Color.White) },
                                    onClick = {
                                        menuExpanded = false
                                        showTipsDialog = true
                                    }
                                )
                                DropdownMenuItem(
                                    leadingIcon = {
                                        Icon(ModernIcons.Share, null, tint = Color(0xFFD0DCE8), modifier = Modifier.size(18.dp))
                                    },
                                    text = { Text(stripLeadingSymbol(strings.shareMenu), color = Color.White) },
                                    onClick = {
                                        menuExpanded = false
                                        shareApp(context)
                                    }
                                )
                                DropdownMenuItem(
                                    leadingIcon = {
                                        Icon(ModernIcons.Info, null, tint = Color(0xFF00E5FF), modifier = Modifier.size(18.dp))
                                    },
                                    text = {
                                        Text(
                                            stripLeadingSymbol(strings.aboutMenu),
                                            color = Color(0xFF00E5FF),
                                            fontWeight = FontWeight.Bold
                                        )
                                    },
                                    onClick = {
                                        menuExpanded = false
                                        showAboutDialog = true
                                    }
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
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
                                val extras = mutableListOf<String>()

                                boostStepText = if (isAmharic) "ጀርባ ላይ ያሉ አፖችን በማጽዳት ላይ..." else "Cleaning background apps..."
                                withContext(Dispatchers.IO) { cleanBackgroundApps(context) }
                                for (p in 15..55 step 10) {
                                    boostProgress = p
                                    delay(140)
                                }

                                boostStepText = if (isAmharic) "$selectedMode በማዘጋጀት ላይ..." else "Applying $selectedMode profile..."
                                when (selectedMode) {
                                    "Pro Match" -> {
                                        if (isDndPolicyGranted(context)) {
                                            setDndMode(context, true)
                                            extras.add("DND ON")
                                        }
                                        val canOverlay = Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(context)
                                        if (canOverlay && !FloatingHudService.isRunning.value) {
                                            try {
                                                ContextCompat.startForegroundService(
                                                    context,
                                                    Intent(context, FloatingHudService::class.java)
                                                )
                                                extras.add("HUD ON")
                                            } catch (_: Exception) {}
                                        }
                                    }
                                    "Cool Mode" -> {
                                        if ((info.tempC ?: 0f) >= 38f && FloatingHudService.isRunning.value) {
                                            try {
                                                context.stopService(Intent(context, FloatingHudService::class.java))
                                                extras.add("HUD Paused")
                                            } catch (_: Exception) {}
                                        }
                                        extras.add("38°C Guard")
                                    }
                                }
                                for (p in 60..85 step 8) {
                                    boostProgress = p
                                    delay(140)
                                }

                                boostStepText = if (isAmharic) "ኔትወርኩንና ሙቀቱን በመፈተሽ ላይ..." else "Checking network & thermals..."
                                boostProgress = 95
                                delay(260)

                                val updated = readDeviceInfo(context)
                                info = updated
                                val freedMb = ((updated.availableGb - ramBefore) * 1024).toInt()
                                val freedText = if (freedMb > 5) "+$freedMb MB Freed" else "RAM Tuned"

                                showGameModeNotification(context, selectedMode, updated.availableGb, updated.tempC)

                                boostProgress = 100
                                val suffix = if (extras.isNotEmpty()) " • ${extras.joinToString(" • ")}" else ""
                                boostResultText = "$selectedMode • $freedText$suffix"
                                boostDone = true
                            }
                        }
                    },
                    onLaunch = {
                        if (autoBoostOnLaunch) {
                            scope.launch {
                                Toast.makeText(
                                    context,
                                    if (isAmharic) "Auto-Boosting..." else "Auto-Boosting ($selectedMode)...",
                                    Toast.LENGTH_SHORT
                                ).show()
                                withContext(Dispatchers.IO) { cleanBackgroundApps(context) }
                                if (selectedMode == "Pro Match" && isDndPolicyGranted(context)) {
                                    setDndMode(context, true)
                                }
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
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                MatchReadinessCard(
                    livePingMs = livePingMs,
                    packetLossPct = packetLossPct,
                    isOffline = info.network == "Offline" || (livePingMs == null && packetLossPct == 100),
                    tempC = info.tempC,
                    availableRamGb = info.availableGb,
                    freeStorageGb = storageInfo.first,
                    selectedMode = selectedMode,
                    isAmharic = isAmharic
                )

                GameModeSelector(
                    selectedMode = selectedMode,
                    isAmharic = isAmharic,
                    onSelect = { mode ->
                        selectedMode = mode
                        saveAppPrefs(context, isAmharic, selectedMode, autoBoostOnLaunch)
                    }
                )
                NeonCard(
                    title = stripLeadingSymbol(strings.deviceHealth),
                    icon = ModernIcons.Cpu,
                    accent = Color(0xFF00E5FF)
                ) {
                    InfoRow(strings.phone, cleanPhoneName)
                    InfoRow(strings.ramFree, "%.1f / %.1f GB".format(info.availableGb, info.totalGb))
                    LinearProgressIndicator(
                        progress = { (1f - info.availableGb / info.totalGb.coerceAtLeast(1f)).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = Color(0xFF00E5FF),
                        trackColor = Color(0xFF17283A)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(ModernIcons.Storage, null, tint = Color(0xFF7D95AE), modifier = Modifier.size(15.dp))
                            Text(
                                if (isAmharic) "ነጻ ቦታ (Storage)" else "Free Storage",
                                color = TextSecondary,
                                fontSize = 13.sp
                            )
                        }
                        Text(
                            "%.1f / %.0f GB".format(storageInfo.first, storageInfo.second),
                            color = if (lowStorage) AlertRed else NeonGreen,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    LinearProgressIndicator(
                        progress = { (1f - storageInfo.first / storageInfo.second.coerceAtLeast(1f)).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = if (lowStorage) AlertRed else Color(0xFF00E676),
                        trackColor = Color(0xFF17283A)
                    )

                    if (lowStorage) {
                        OutlinedButton(
                            onClick = { openStorageSettings(context) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, AlertRed.copy(alpha = 0.7f))
                        ) {
                            Icon(ModernIcons.Clean, null, tint = AlertRed, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                if (isAmharic) "ቦታ ሞልቷል! Storage አጽዳ" else "Low Storage! Clean Now",
                                color = AlertRed,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                ModernIcons.Temp,
                                null,
                                tint = if (hot) AlertRed else NeonGreen,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(strings.batteryTemp, color = TextSecondary, fontSize = 13.sp)
                        }
                        Text(
                            info.tempC?.let { "%.1f °C".format(it) } ?: "Unknown",
                            color = if (hot) AlertRed else NeonGreen,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (hot) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(AlertRed.copy(alpha = 0.12f))
                                .border(1.dp, AlertRed.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                                .padding(horizontal = 10.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = if (selectedMode == "Cool Mode") {
                                    if (isAmharic) "Cool Mode ማስጠንቀቂያ (38°C+): ብሩህነት ቀንስ፣ ቻርጅ እያደረግክ አትጫወት!"
                                    else "Cool Mode Alert (38°C+): Lower brightness & unplug charger!"
                                } else {
                                    stripLeadingSymbol(strings.hotWarning)
                                },
                                color = AlertRed,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                NeonCard(
                    title = stripLeadingSymbol(strings.simNetwork),
                    icon = ModernIcons.Signal,
                    accent = Color(0xFF00E676)
                ) {
                    val local = info.carrier.startsWith("Ethio") || info.carrier.startsWith("Safaricom")
                    val wifiText = getWifiStatusText(context, isAmharic)
                    val wifiOn = wifiText.contains("Wi-Fi")

                    InfoRow(strings.carrier, info.carrier, if (local) NeonBlue else TextPrimary)
                    InfoRow(
                        strings.connection,
                        info.network,
                        if (info.network == "Offline") AlertRed else NeonGreen
                    )
                    InfoRow("Wi-Fi", wifiText, if (wifiOn) NeonGreen else TextSecondary)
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
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, Color(0xFF00E5FF).copy(alpha = 0.55f)),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = Color(0xFF00E5FF).copy(alpha = 0.08f)
                            )
                        ) {
                            Icon(ModernIcons.Signal, null, tint = Color(0xFF00E5FF), modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("4G / LTE", color = Color(0xFF00E5FF), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                        OutlinedButton(
                            onClick = { openWifiSettings(context) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, Color(0xFF00E676).copy(alpha = 0.55f)),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = Color(0xFF00E676).copy(alpha = 0.08f)
                            )
                        ) {
                            Icon(ModernIcons.Wifi, null, tint = Color(0xFF00E676), modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Wi-Fi", color = Color(0xFF00E676), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }
                MultiPingCard(
                    strings = strings,
                    onPingUpdated = { avgPing, loss ->
                        livePingMs = avgPing
                        packetLossPct = loss
                    }
                )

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
        AboutDialog(
            isAmharic = isAmharic,
            onDismiss = { showAboutDialog = false },
            onTelegramClick = { openTelegram(context) }
        )
    }
    if (showTipsDialog) {
        LagFixTipsDialog(
            isAmharic = isAmharic,
            onDismiss = { showTipsDialog = false }
        )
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

    NeonCard(
        title = stripLeadingSymbol(strings.quickToggles),
        icon = ModernIcons.Target,
        accent = Color(0xFF00E5FF)
    ) {
        ToggleRow(
            icon = ModernIcons.Shield,
            accent = Color(0xFF00E5FF),
            title = stripLeadingSymbol(strings.vpnTitle),
            desc = strings.vpnDesc,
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
            }
        )

        ToggleRow(
            icon = ModernIcons.Moon,
            accent = Color(0xFFFFD740),
            title = stripLeadingSymbol(strings.dndTitle),
            desc = strings.dndDesc,
            checked = dndEnabled,
            onCheckedChange = { checked ->
                dndEnabled = setDndMode(context, checked)
            }
        )

        ToggleRow(
            icon = ModernIcons.Bolt,
            accent = Color(0xFF00E676),
            title = stripLeadingSymbol(strings.autoBoostTitle),
            desc = strings.autoBoostDesc,
            checked = autoBoostOnLaunch,
            onCheckedChange = onAutoBoostChange
        )

        ToggleRow(
            icon = ModernIcons.Target,
            accent = Color(0xFF00E5FF),
            title = if (isAmharic) "ጌም ውስጥ ፒንግ/ሙቀት (HUD)" else "Floating Game HUD",
            desc = if (isAmharic) "ስትጫወት ከላይ Ping እና ሙቀት ያሳያል" else "Persistent live Ping & Temp overlay",
            checked = hudEnabled,
            onCheckedChange = { checked ->
                if (checked) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(context)) {
                        try {
                            val intent = Intent(
                                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                Uri.parse("package:${context.packageName}")
                            )
                            context.startActivity(intent)
                        } catch (_: Exception) {}
                        Toast.makeText(
                            context,
                            if (isAmharic) "'Display over other apps' ፍቀድና መልሰህ አብራ" else "Allow 'Display over other apps' then turn ON again",
                            Toast.LENGTH_LONG
                        ).show()
                    } else {
                        try {
                            ContextCompat.startForegroundService(
                                context,
                                Intent(context, FloatingHudService::class.java)
                            )
                        } catch (_: Exception) {
                            Toast.makeText(context, "Could not start HUD", Toast.LENGTH_SHORT).show()
                        }
                    }
                } else {
                    try {
                        context.stopService(Intent(context, FloatingHudService::class.java))
                    } catch (_: Exception) {}
                }
            }
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(13.dp))
                .background(Color(0xFF102236))
                .border(1.dp, Color(0xFF00E5FF).copy(alpha = 0.28f), RoundedCornerShape(13.dp))
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            IconBadge(icon = ModernIcons.Gamepad, accent = Color(0xFF00E5FF), size = 32.dp)
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    stripLeadingSymbol(gfxTitle),
                    color = Color(0xFF00E5FF),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(gfxDesc, color = Color(0xFFD0DCE8), fontSize = 12.sp)
            }
        }
    }
}
@Composable
private fun ToggleRow(
    icon: ImageVector,
    accent: Color,
    title: String,
    desc: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF0E1D2E).copy(alpha = 0.72f))
            .border(
                1.dp,
                if (checked) accent.copy(alpha = 0.35f) else Color(0xFF1A2F46),
                RoundedCornerShape(12.dp)
            )
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconBadge(icon = icon, accent = if (checked) accent else Color(0xFF6B849E), size = 32.dp)
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text(desc, color = Color(0xFF839AB2), fontSize = 11.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color(0xFF04101C),
                checkedTrackColor = accent,
                uncheckedThumbColor = Color(0xFF8FA4B8),
                uncheckedTrackColor = Color(0xFF16273A)
            )
        )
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
            .background(Color(0xFF050C16).copy(alpha = 0.96f))
            .border(BorderStroke(1.dp, Color(0xFF15293E)), RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .height(52.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Brush.horizontalGradient(listOf(Color(0xFF00B4D8), Color(0xFF00E5FF))))
                .clickable(enabled = !isBoosting) { onBoost() },
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Icon(ModernIcons.Bolt, null, tint = Color(0xFF04101C), modifier = Modifier.size(18.dp))
                Text(
                    text = stripLeadingSymbol(if (isBoosting) strings.boosting else strings.boost),
                    color = Color(0xFF04101C),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Black
                )
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .height(52.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Brush.horizontalGradient(listOf(Color(0xFF00C853), Color(0xFF00E676))))
                .clickable { onLaunch() },
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Icon(ModernIcons.Play, null, tint = Color(0xFF04101C), modifier = Modifier.size(18.dp))
                Text(
                    stripLeadingSymbol(strings.launch),
                    color = Color(0xFF04101C),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Black
                )
            }
        }
    }
}

@Composable
private fun AboutDialog(
    isAmharic: Boolean,
    onDismiss: () -> Unit,
    onTelegramClick: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF0B1624),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                IconBadge(icon = ModernIcons.Bolt, accent = Color(0xFF00E5FF), size = 34.dp)
                Column {
                    Text(
                        "eFootball Booster ET",
                        fontWeight = FontWeight.Black,
                        fontSize = 17.sp,
                        color = Color.White
                    )
                    Text(
                        "Version $APP_VERSION",
                        color = Color(0xFF00E5FF),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF102236))
                        .border(1.dp, Color(0xFF00E5FF).copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text("Developer", color = Color(0xFF7D95AE), fontSize = 11.sp)
                    Text("MICAH TILAHUN", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Text("ሚኪያስ ጥላሁን", color = Color(0xFFD0DCE8), fontSize = 14.sp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF00E5FF).copy(alpha = 0.14f))
                            .clickable { onTelegramClick() }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(ModernIcons.Send, null, tint = Color(0xFF00E5FF), modifier = Modifier.size(15.dp))
                            Text("Telegram", color = Color.White, fontSize = 13.sp)
                        }
                        Text(
                            TELEGRAM_USERNAME,
                            color = Color(0xFF00E5FF),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            textDecoration = TextDecoration.Underline
                        )
                    }
                }

                // Privacy Guarantee Box
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF00E676).copy(alpha = 0.08f))
                        .border(1.dp, Color(0xFF00E676).copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(ModernIcons.ShieldCheck, null, tint = Color(0xFF00E676), modifier = Modifier.size(18.dp))
                    Text(
                        text = if (isAmharic) {
                            "ግላዊነት: ይህ አፕ ምንም የግል መረጃ አይሰበስብም። VPN የሚሰራው በስልክህ ላይ ብቻ ሌሎች አፖችን ከጀርባ ለመዝጋት ሲሆን Phone State ደግሞ 2G/3G/4G/5G ለማሳየት ብቻ ነው።"
                        } else {
                            "Privacy: This app collects no personal data. The local VPN only runs on-device to block background apps while gaming, and Phone State only reads network type (2G/3G/4G/5G)."
                        },
                        color = Color(0xFFD0E8DC),
                        fontSize = 11.sp,
                        lineHeight = 15.sp
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("CLOSE", color = Color(0xFF00E5FF), fontWeight = FontWeight.Bold)
            }
        }
    )
}
@Composable
private fun LagFixTipsDialog(isAmharic: Boolean, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF0B1624),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(ModernIcons.Lightbulb, null, tint = Color(0xFFFFD740), modifier = Modifier.size(20.dp))
                Text(
                    if (isAmharic) "ላግ መቀነሻ ምክሮች" else "eFootball Lag Fix Tips",
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    color = Color.White
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    if (isAmharic) "• ቻርጅ እያደረግክ አትጫወት (ሙቀት ላግ ይፈጥራል)።"
                    else "• Don't play while charging (heat causes lag).",
                    color = Color(0xFFD0DCE8), fontSize = 13.sp
                )
                Text(
                    if (isAmharic) "• መጀመሪያ Test Ping ለክተህ ከ80 ms በታች መሆኑን አረጋግጥ።"
                    else "• Test Ping first and pick the most stable connection.",
                    color = Color(0xFFD0DCE8), fontSize = 13.sp
                )
                Text(
                    if (isAmharic) "• 3G እንዳይወርድ 4G / LTE Only ተጠቀም።"
                    else "• Use 4G / LTE Only to prevent sudden 3G drops.",
                    color = Color(0xFFD0DCE8), fontSize = 13.sp
                )
                Text(
                    if (isAmharic) "• ከእያንዳንዱ ኦንላይን ጨዋታ በፊት BOOST ንካ።"
                    else "• Tap BOOST before every online match.",
                    color = Color(0xFFD0DCE8), fontSize = 13.sp
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("GOT IT", color = Color(0xFF00E5FF), fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
private fun GameModeSelector(
    selectedMode: String,
    isAmharic: Boolean,
    onSelect: (String) -> Unit
) {
    val modes = listOf(
        Triple("Balanced", ModernIcons.Gauge, Color(0xFF00E5FF)),
        Triple("Pro Match", ModernIcons.Flame, Color(0xFF00E676)),
        Triple("Cool Mode", ModernIcons.Snowflake, Color(0xFF4FC3F7))
    )
    val modeDesc = when (selectedMode) {
        "Pro Match" -> if (isAmharic) "ከፍተኛ ጽዳት • Auto DND እና HUD (ፈቃድ ካላቸው)" else "Max cleanup • Auto DND & HUD (if granted)"
        "Cool Mode" -> if (isAmharic) "ጥብቅ 38°C የሙቀት ማስጠንቀቂያ እና ባትሪ ቆጣቢ" else "Strict 38°C thermal guard & battery saver"
        else -> if (isAmharic) "መደበኛ የRAM ጽዳት እና የተመጣጠነ አፈጻጸም" else "Balanced RAM tuning & normal alerts"
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            modes.forEach { (mode, icon, accent) ->
                val isSelected = mode == selectedMode
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isSelected) accent.copy(alpha = 0.16f) else Color(0xFF0B1624).copy(alpha = 0.85f))
                        .border(1.dp, if (isSelected) accent else Color(0xFF1A3046), RoundedCornerShape(14.dp))
                        .clickable { onSelect(mode) }
                        .padding(vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (isSelected) accent else Color(0xFF6B849E),
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        mode,
                        color = if (isSelected) accent else Color(0xFF9EB3C8),
                        fontSize = 11.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }
        Text(
            text = modeDesc,
            color = Color(0xFF7D95AE),
            fontSize = 11.sp,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun NeonCard(
    title: String,
    icon: ImageVector,
    accent: Color,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(
            1.dp,
            Brush.linearGradient(
                listOf(accent.copy(alpha = 0.42f), Color(0xFF1A314A).copy(alpha = 0.55f))
            )
        ),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0B1624).copy(alpha = 0.92f))
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                IconBadge(icon = icon, accent = accent, size = 32.dp)
                Text(title, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }
            content()
        }
    }
}

@Composable
private fun IconBadge(icon: ImageVector, accent: Color, size: androidx.compose.ui.unit.Dp) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(10.dp))
            .background(accent.copy(alpha = 0.14f))
            .border(1.dp, accent.copy(alpha = 0.3f), RoundedCornerShape(10.dp)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(size * 0.55f)
        )
    }
}

@Composable
private fun InfoRow(label: String, value: String, color: Color = TextPrimary) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(label, color = TextSecondary, fontSize = 13.sp)
        Text(value, Modifier.weight(1f), color = color, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.End)
    }
}

@Composable
private fun GlowingDot(color: Color) {
    Box(
        Modifier.padding(end = 2.dp).size(26.dp)
            .background(Brush.radialGradient(listOf(color.copy(alpha = 0.6f), Color.Transparent))),
        contentAlignment = Alignment.Center
    ) {
        Box(Modifier.size(9.dp).background(color, CircleShape))
    }
}

private fun stripLeadingSymbol(text: String): String {
    return text.trimStart { ch ->
        !ch.isLetterOrDigit() && ch !in '\u1200'..'\u137F' && ch != '(' && ch != '['
    }
}

private fun isDndPolicyGranted(context: Context): Boolean {
    return try {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.isNotificationPolicyAccessGranted
    } catch (_: Exception) {
        false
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
