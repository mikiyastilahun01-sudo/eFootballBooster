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
import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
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
private const val EXTRA_PREFS_NAME = "efootball_booster_extra_prefs"
private const val KEY_THERMAL_LIMIT = "thermal_alert_limit"

private val DashBgTop = Color(0xFF030B1D)
private val DashBgMid = Color(0xFF061635)
private val DashBgBot = Color(0xFF030A1A)
private val DashCardBg = Color(0xFF07152C)
private val DashInnerBg = Color(0xFF0A1D3D)
private val DashCyan = Color(0xFF00E5FF)
private val DashBlue = Color(0xFF0088FF)
private val DashLime = Color(0xFF4CFF2E)
private val DashGreen = Color(0xFF00E676)
private val DashYellow = Color(0xFFFFEA00)
private val DashMuted = Color(0xFF8AA4C8)
private val DashRed = Color(0xFFFF5252)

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

    var selectedTab by remember { mutableStateOf(0) }
    var selectedMode by remember { mutableStateOf(loadSelectedMode(context)) }
    var isAmharic by remember { mutableStateOf(loadIsAmharic(context)) }
    var autoBoostOnLaunch by remember { mutableStateOf(loadAutoBoost(context)) }
    var thermalAlertTemp by remember { mutableStateOf(loadThermalLimit(context)) }
    val strings = if (isAmharic) AmharicStrings else EnglishStrings

    var menuExpanded by remember { mutableStateOf(false) }
    var showResetDialog by remember { mutableStateOf(false) }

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

    val hotThreshold = if (selectedMode == "Cool Mode") minOf(thermalAlertTemp, 38f) else thermalAlertTemp
    val hot = (info.tempC ?: 0f) >= hotThreshold
    val lowStorage = storageInfo.first < 3.0f
    val isOffline = info.network == "Offline" || (livePingMs == null && packetLossPct == 100)
    val healthy = !hot && !lowStorage && !isOffline
    val cleanPhoneName = cleanDeviceModel(info.model)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(DashBgTop, DashBgMid, DashBgBot)))
    ) {
        DashNeonBackground()

        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                EsportsHeroHeader(
                    isAmharic = isAmharic,
                    strings = strings,
                    menuExpanded = menuExpanded,
                    onMenuExpandChange = { menuExpanded = it },
                    onToggleLanguage = {
                        isAmharic = !isAmharic
                        saveAppPrefs(context, isAmharic, selectedMode, autoBoostOnLaunch)
                    },
                    onOpenUpdates = { openTelegram(context) },
                    onOpenTelegram = { openTelegram(context) },
                    onOpenTips = { selectedTab = 1 },
                    onShare = { shareApp(context) },
                    onOpenAbout = { selectedTab = 2 }
                )
            },
            bottomBar = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0x00030A1A), Color(0xF0040D1E), Color(0xFF030916))
                            )
                        )
                        .navigationBarsPadding()
                ) {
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
                                            if ((info.tempC ?: 0f) >= hotThreshold && FloatingHudService.isRunning.value) {
                                                try {
                                                    context.stopService(Intent(context, FloatingHudService::class.java))
                                                    extras.add("HUD Paused")
                                                } catch (_: Exception) {}
                                            }
                                            extras.add("${hotThreshold.toInt()}°C Guard")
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

                    EsportsBottomNavBar(
                        selectedTab = selectedTab,
                        isAmharic = isAmharic,
                        onSelectTab = { selectedTab = it }
                    )
                }
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .padding(padding)
                    .padding(horizontal = 14.dp, vertical = 6.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                when (selectedTab) {
                    0 -> {
                        EsportsModeSelector(
                            selectedMode = selectedMode,
                            isAmharic = isAmharic,
                            onSelect = { mode ->
                                selectedMode = mode
                                saveAppPrefs(context, isAmharic, selectedMode, autoBoostOnLaunch)
                            }
                        )

                        MatchReadinessCard(
                            livePingMs = livePingMs,
                            packetLossPct = packetLossPct,
                            isOffline = isOffline,
                            tempC = info.tempC,
                            availableRamGb = info.availableGb,
                            freeStorageGb = storageInfo.first,
                            selectedMode = selectedMode,
                            isAmharic = isAmharic
                        )

                        DeviceHealthEsportsCard(
                            phoneName = cleanPhoneName,
                            availableRamGb = info.availableGb,
                            totalRamGb = info.totalGb,
                            freeStorageGb = storageInfo.first,
                            totalStorageGb = storageInfo.second,
                            tempC = info.tempC,
                            hot = hot,
                            hotThreshold = hotThreshold,
                            lowStorage = lowStorage,
                            healthy = healthy,
                            selectedMode = selectedMode,
                            isAmharic = isAmharic,
                            hotWarningText = stripLeadingSymbol(strings.hotWarning),
                            onCleanStorage = { openStorageSettings(context) }
                        )

                        SimNetworkEsportsCard(
                            carrier = info.carrier,
                            connection = info.network,
                            wifiStatus = getWifiStatusText(context, isAmharic),
                            isAmharic = isAmharic,
                            onAllowPermission = onAllowPermission,
                            onOpen4g = { open4gNetworkSettings(context) },
                            onOpenWifi = { openWifiSettings(context) }
                        )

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
                    }

                    1 -> {
                        SettingsTabContent(
                            isAmharic = isAmharic,
                            thermalAlertTemp = thermalAlertTemp,
                            selectedMode = selectedMode,
                            onSelectLanguage = { amharic ->
                                isAmharic = amharic
                                saveAppPrefs(context, isAmharic, selectedMode, autoBoostOnLaunch)
                            },
                            onSelectThermalLimit = { limit ->
                                thermalAlertTemp = limit
                                saveThermalLimit(context, limit)
                            },
                            onRequestReset = { showResetDialog = true }
                        )
                    }

                    else -> {
                        AboutTabContent(
                            isAmharic = isAmharic,
                            onTelegramClick = { openTelegram(context) },
                            onShareClick = { shareApp(context) }
                        )
                    }
                }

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

    if (showResetDialog) {
        ResetConfirmDialog(
            isAmharic = isAmharic,
            onDismiss = { showResetDialog = false },
            onConfirm = {
                selectedMode = "Balanced"
                autoBoostOnLaunch = false
                isAmharic = false
                thermalAlertTemp = 40f
                saveAppPrefs(context, false, "Balanced", false)
                saveThermalLimit(context, 40f)
                showResetDialog = false
                Toast.makeText(
                    context,
                    "Settings reset to default",
                    Toast.LENGTH_SHORT
                ).show()
            }
        )
    }
}
@Composable
private fun EsportsHeroHeader(
    isAmharic: Boolean,
    strings: AppStrings,
    menuExpanded: Boolean,
    onMenuExpandChange: (Boolean) -> Unit,
    onToggleLanguage: () -> Unit,
    onOpenUpdates: () -> Unit,
    onOpenTelegram: () -> Unit,
    onOpenTips: () -> Unit,
    onShare: () -> Unit,
    onOpenAbout: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        CrownedELogo()

        Column(modifier = Modifier.weight(1f)) {
            val glow = Shadow(
                color = DashBlue.copy(alpha = 0.6f),
                offset = Offset(0f, 2f),
                blurRadius = 12f
            )
            Text(
                text = "EFOOTBALL",
                style = TextStyle(
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Black,
                    fontStyle = FontStyle.Italic,
                    letterSpacing = 0.2.sp,
                    shadow = glow
                ),
                maxLines = 1
            )
            Text(
                text = buildAnnotatedString {
                    withStyle(
                        SpanStyle(
                            color = DashYellow,
                            fontWeight = FontWeight.Black,
                            fontStyle = FontStyle.Italic
                        )
                    ) { append("BOOSTER ") }
                    withStyle(
                        SpanStyle(
                            color = Color.White,
                            fontWeight = FontWeight.Black,
                            fontStyle = FontStyle.Italic
                        )
                    ) { append("ET") }
                },
                style = TextStyle(
                    fontSize = 20.sp,
                    letterSpacing = 0.2.sp,
                    shadow = glow
                ),
                modifier = Modifier.offset(y = (-4).dp),
                maxLines = 1
            )
            Text(
                text = if (isAmharic) "ፈጣን ጨዋታ • ዝቅተኛ ፒንግ • ብልጫ" else "Play Smarter • Ping Lower • Win More",
                color = DashCyan,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.offset(y = (-3).dp)
            )
        }

        Column(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(Color(0xFF155E22), Color(0xFF0A2B14))
                    )
                )
                .border(1.4.dp, DashLime, CircleShape),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = ModernIcons.Crown,
                contentDescription = null,
                tint = DashLime,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = "PRO",
                color = DashLime,
                fontSize = 9.sp,
                fontWeight = FontWeight.Black,
                lineHeight = 9.sp
            )
        }

        Box {
            IconButton(
                onClick = { onMenuExpandChange(true) },
                modifier = Modifier.size(34.dp)
            ) {
                Icon(
                    imageVector = ModernIcons.MoreVert,
                    contentDescription = "Menu",
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { onMenuExpandChange(false) },
                modifier = Modifier
                    .background(Color(0xFF0A1B36))
                    .border(1.dp, DashCyan.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
            ) {
                DropdownMenuItem(
                    leadingIcon = { Icon(ModernIcons.Globe, null, tint = DashLime, modifier = Modifier.size(18.dp)) },
                    text = { Text(stripLeadingSymbol(strings.langMenu), color = DashLime, fontWeight = FontWeight.Bold) },
                    onClick = {
                        onMenuExpandChange(false)
                        onToggleLanguage()
                    }
                )
                DropdownMenuItem(
                    leadingIcon = { Icon(ModernIcons.Refresh, null, tint = DashYellow, modifier = Modifier.size(18.dp)) },
                    text = { Text(if (isAmharic) "አዲስ ቨርዥን ፈትሽ" else "Check Updates", color = DashYellow) },
                    onClick = {
                        onMenuExpandChange(false)
                        onOpenUpdates()
                    }
                )
                DropdownMenuItem(
                    leadingIcon = { Icon(ModernIcons.Send, null, tint = DashCyan, modifier = Modifier.size(18.dp)) },
                    text = { Text("Telegram ($TELEGRAM_USERNAME)", color = Color.White) },
                    onClick = {
                        onMenuExpandChange(false)
                        onOpenTelegram()
                    }
                )
                DropdownMenuItem(
                    leadingIcon = { Icon(ModernIcons.Lightbulb, null, tint = Color(0xFFD0DCE8), modifier = Modifier.size(18.dp)) },
                    text = { Text(stripLeadingSymbol(strings.tipsMenu), color = Color.White) },
                    onClick = {
                        onMenuExpandChange(false)
                        onOpenTips()
                    }
                )
                DropdownMenuItem(
                    leadingIcon = { Icon(ModernIcons.Share, null, tint = Color(0xFFD0DCE8), modifier = Modifier.size(18.dp)) },
                    text = { Text(stripLeadingSymbol(strings.shareMenu), color = Color.White) },
                    onClick = {
                        onMenuExpandChange(false)
                        onShare()
                    }
                )
                DropdownMenuItem(
                    leadingIcon = { Icon(ModernIcons.Info, null, tint = DashCyan, modifier = Modifier.size(18.dp)) },
                    text = { Text(stripLeadingSymbol(strings.aboutMenu), color = DashCyan, fontWeight = FontWeight.Bold) },
                    onClick = {
                        onMenuExpandChange(false)
                        onOpenAbout()
                    }
                )
            }
        }
    }
}

@Composable
private fun CrownedELogo() {
    Box(
        modifier = Modifier
            .size(56.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF0A2E6E), Color(0xFF05132E), Color(0xFF082252))
                )
            )
            .border(
                width = 1.8.dp,
                brush = Brush.linearGradient(listOf(DashCyan, DashBlue, DashCyan)),
                shape = RoundedCornerShape(16.dp)
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = ModernIcons.Crown,
                contentDescription = null,
                tint = DashYellow,
                modifier = Modifier
                    .size(15.dp)
                    .offset(y = 3.dp)
            )
            Text(
                text = "e",
                style = TextStyle(
                    color = DashYellow,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Black,
                    fontStyle = FontStyle.Italic,
                    shadow = Shadow(
                        color = Color(0xFFFFAB00).copy(alpha = 0.65f),
                        offset = Offset(0f, 1f),
                        blurRadius = 10f
                    )
                ),
                modifier = Modifier.offset(y = (-5).dp)
            )
        }
    }
}

@Composable
private fun EsportsModeSelector(
    selectedMode: String,
    isAmharic: Boolean,
    onSelect: (String) -> Unit
) {
    val modes = listOf(
        Triple("Balanced", ModernIcons.Scale, DashCyan),
        Triple("Pro Match", ModernIcons.Bolt, DashLime),
        Triple("Cool Mode", ModernIcons.Snowflake, Color(0xFF56CCF2))
    )

    val (highlightText, restText) = when (selectedMode) {
        "Pro Match" -> if (isAmharic) "ከፍተኛ ጽዳት" to " • Auto DND እና HUD (ፈቃድ ካላቸው)"
        else "Max Cleanup" to " • Auto DND & HUD (if granted)"
        "Cool Mode" -> if (isAmharic) "38°C የሙቀት ጥበቃ" to " • ባትሪ እና ሙቀት ቆጣቢ"
        else "38°C Thermal Guard" to " • Battery & heat saver"
        else -> if (isAmharic) "የተመጣጠነ" to " • መደበኛ RAM ጽዳት እና አፈጻጸም"
        else "Balanced Tune" to " • Smart RAM & everyday stability"
    }

    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            modes.forEach { (mode, icon, accent) ->
                val isSelected = mode == selectedMode
                val isProSelected = isSelected && mode == "Pro Match"
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(15.dp))
                        .background(
                            if (isProSelected) {
                                Brush.verticalGradient(listOf(Color(0xFF0E6822), Color(0xFF073B14)))
                            } else if (isSelected) {
                                Brush.verticalGradient(listOf(accent.copy(alpha = 0.28f), Color(0xFF081B38)))
                            } else {
                                Brush.verticalGradient(listOf(Color(0xFF0C2248), Color(0xFF07152E)))
                            }
                        )
                        .border(
                            width = if (isSelected) 1.8.dp else 1.dp,
                            color = if (isSelected) accent else Color(0xFF204578),
                            shape = RoundedCornerShape(15.dp)
                        )
                        .clickable { onSelect(mode) }
                        .padding(vertical = 11.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (isSelected) Color.White else Color(0xFFB7D2F2),
                        modifier = Modifier.size(21.dp)
                    )
                    Text(
                        text = mode,
                        color = if (isSelected) Color.White else Color(0xFFD0E3FA),
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = ModernIcons.Rocket,
                contentDescription = null,
                tint = DashYellow,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(color = DashYellow, fontWeight = FontWeight.Bold)) {
                        append(highlightText)
                    }
                    withStyle(SpanStyle(color = Color(0xFFD5E5FA), fontWeight = FontWeight.Medium)) {
                        append(restText)
                    }
                },
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
@Composable
private fun DeviceHealthEsportsCard(
    phoneName: String,
    availableRamGb: Float,
    totalRamGb: Float,
    freeStorageGb: Float,
    totalStorageGb: Float,
    tempC: Float?,
    hot: Boolean,
    hotThreshold: Float,
    lowStorage: Boolean,
    healthy: Boolean,
    selectedMode: String,
    isAmharic: Boolean,
    hotWarningText: String,
    onCleanStorage: () -> Unit
) {
    val statusColor = if (healthy) Color(0xFF2FE53E) else DashRed
    val ramFreeFraction = (availableRamGb / totalRamGb.coerceAtLeast(1f)).coerceIn(0.12f, 1f)
    val healthBarProgress = ((ramFreeFraction * 0.5f) + (if (hot) 0.15f else 0.35f) + (if (lowStorage) 0.05f else 0.15f))
        .coerceIn(0.18f, 1f)

    EsportsCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                EsportsIconBox(icon = ModernIcons.Heart, accent = DashCyan)
                Column {
                    Text(
                        text = if (isAmharic) "የስልኩ ጤንነት" else "Device Health",
                        color = Color.White,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = if (healthy) {
                            if (isAmharic) "ስልክህ ለጨዋታ ምርጥ ሁኔታ ላይ ነው!" else "Your device is in great condition!"
                        } else {
                            if (isAmharic) "ትኩረት የሚፈልግ ሁኔታ ተገኝቷል" else "Attention needed for best FPS"
                        },
                        color = DashMuted,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(statusColor.copy(alpha = 0.14f))
                    .border(1.1.dp, statusColor.copy(alpha = 0.65f), CircleShape)
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(15.dp)
                        .clip(CircleShape)
                        .background(statusColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = ModernIcons.Check,
                        contentDescription = null,
                        tint = Color(0xFF031412),
                        modifier = Modifier.size(10.dp)
                    )
                }
                Text(
                    text = if (healthy) {
                        if (isAmharic) "ጤናማ" else "Healthy"
                    } else {
                        if (isAmharic) "ማስጠንቀቂያ" else "Alert"
                    },
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MetricColumnItem(
                modifier = Modifier.weight(1f),
                icon = ModernIcons.Phone,
                iconTint = DashMuted,
                label = if (isAmharic) "ስልክ" else "Phone",
                value = phoneName,
                valueColor = DashCyan
            )
            VerticalHairline()
            MetricColumnItem(
                modifier = Modifier.weight(1f),
                icon = ModernIcons.Cpu,
                iconTint = DashCyan,
                label = if (isAmharic) "ነጻ RAM" else "RAM Free",
                value = "%.1f / %.1f GB".format(availableRamGb, totalRamGb),
                valueColor = Color.White
            )
            VerticalHairline()
            MetricColumnItem(
                modifier = Modifier.weight(1f),
                icon = ModernIcons.Storage,
                iconTint = DashCyan,
                label = if (isAmharic) "ነጻ ቦታ" else "Free Storage",
                value = "%.1f / %.0f GB".format(freeStorageGb, totalStorageGb),
                valueColor = if (lowStorage) DashRed else Color.White
            )
            VerticalHairline()
            MetricColumnItem(
                modifier = Modifier.weight(1f),
                icon = ModernIcons.Temp,
                iconTint = if (hot) DashRed else DashCyan,
                label = if (isAmharic) "ሙቀት" else "Battery Temp",
                value = tempC?.let { "%.1f °C".format(it) } ?: "--",
                valueColor = if (hot) DashRed else DashLime
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(CircleShape)
                .background(Color(0xFF143563))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(healthBarProgress)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(
                        Brush.horizontalGradient(
                            if (healthy) listOf(DashLime, DashGreen, DashCyan, DashBlue)
                            else listOf(DashRed, Color(0xFFFF9100), DashYellow)
                        )
                    )
            )
        }

        if (lowStorage) {
            OutlinedButton(
                onClick = onCleanStorage,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, DashRed.copy(alpha = 0.75f))
            ) {
                Icon(ModernIcons.Clean, null, tint = DashRed, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    if (isAmharic) "ቦታ ሞልቷል! Storage አጽዳ" else "Low Storage! Clean Now",
                    color = DashRed,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
            }
        }

        if (hot) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(DashRed.copy(alpha = 0.14f))
                    .border(1.dp, DashRed.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 7.dp)
            ) {
                Text(
                    text = if (selectedMode == "Cool Mode") {
                        if (isAmharic) "Cool Mode ማስጠንቀቂያ (${hotThreshold.toInt()}°C+): ብሩህነት ቀንስ፣ ቻርጅ እያደረግክ አትጫወት!"
                        else "Cool Mode Alert (${hotThreshold.toInt()}°C+): Lower brightness & unplug charger!"
                    } else {
                        if (isAmharic) "የሙቀት ማስጠንቀቂያ (${hotThreshold.toInt()}°C+): $hotWarningText"
                        else "Thermal Alert (${hotThreshold.toInt()}°C+): $hotWarningText"
                    },
                    color = Color(0xFFFF8A80),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun SimNetworkEsportsCard(
    carrier: String,
    connection: String,
    wifiStatus: String,
    isAmharic: Boolean,
    onAllowPermission: () -> Unit,
    onOpen4g: () -> Unit,
    onOpenWifi: () -> Unit
) {
    val wifiOn = wifiStatus.contains("Wi-Fi", ignoreCase = true)
    val shortBadge = when {
        connection.contains("5G", ignoreCase = true) -> "5G"
        connection.contains("4G", ignoreCase = true) || connection.contains("LTE", ignoreCase = true) -> "4G"
        connection.contains("3G", ignoreCase = true) -> "3G"
        connection.contains("Wi-Fi", ignoreCase = true) -> "WiFi"
        else -> "NET"
    }

    EsportsCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                EsportsIconBox(icon = ModernIcons.Signal, accent = DashCyan)
                Column {
                    Text(
                        text = if (isAmharic) "ሲም እና ኔትወርክ" else "SIM & Network",
                        color = Color.White,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = if (isAmharic) "ግንኙነትህን አስተካክል" else "Manage your connection",
                        color = DashMuted,
                        fontSize = 11.sp
                    )
                }
            }

            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color(0xFF0E4D24).copy(alpha = 0.55f))
                    .border(1.1.dp, DashGreen.copy(alpha = 0.7f), CircleShape)
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = ModernIcons.Signal,
                    contentDescription = null,
                    tint = DashLime,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = carrier.take(15),
                    color = DashLime,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MetricColumnItem(
                modifier = Modifier.weight(1f),
                icon = ModernIcons.Signal,
                iconTint = DashCyan,
                label = if (isAmharic) "ኦፕሬተር" else "Carrier",
                value = carrier,
                valueColor = DashCyan
            )
            VerticalHairline()
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(DashCyan),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = shortBadge,
                        color = Color(0xFF031224),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black
                    )
                }
                Text(
                    text = if (isAmharic) "ግንኙነት" else "Connection",
                    color = DashMuted,
                    fontSize = 10.sp
                )
                Text(
                    text = connection,
                    color = if (connection == "Offline") DashRed else DashCyan,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            VerticalHairline()
            MetricColumnItem(
                modifier = Modifier.weight(1f),
                icon = ModernIcons.Wifi,
                iconTint = if (wifiOn) DashLime else DashCyan,
                label = "Wi-Fi",
                value = wifiStatus,
                valueColor = if (wifiOn) DashLime else Color(0xFFB5C7E0)
            )
        }

        if (connection.contains("permission", ignoreCase = true)) {
            OutlinedButton(
                onClick = onAllowPermission,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, DashCyan)
            ) {
                Text("Allow phone access", color = DashCyan, fontWeight = FontWeight.Bold)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(
                        Brush.horizontalGradient(listOf(Color(0xFF0A244D), Color(0xFF0E346E)))
                    )
                    .border(1.3.dp, DashCyan.copy(alpha = 0.75f), RoundedCornerShape(13.dp))
                    .clickable { onOpen4g() },
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Icon(ModernIcons.Signal, null, tint = DashCyan, modifier = Modifier.size(17.dp))
                    Text("4G / LTE", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(
                        Brush.horizontalGradient(listOf(Color(0xFF0DA62A), Color(0xFF0B6E1D)))
                    )
                    .border(1.4.dp, DashLime.copy(alpha = 0.85f), RoundedCornerShape(13.dp))
                    .clickable { onOpenWifi() },
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Icon(ModernIcons.Wifi, null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Text("Wi-Fi", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

@Composable
private fun MetricColumnItem(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    iconTint: Color,
    label: String,
    value: String,
    valueColor: Color
) {
    Column(
        modifier = modifier.padding(horizontal = 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = label,
            color = DashMuted,
            fontSize = 10.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            color = valueColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun VerticalHairline() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(46.dp)
            .background(Color(0xFF1A3A69))
    )
}
@Composable
private fun SettingsTabContent(
    isAmharic: Boolean,
    thermalAlertTemp: Float,
    selectedMode: String,
    onSelectLanguage: (Boolean) -> Unit,
    onSelectThermalLimit: (Float) -> Unit,
    onRequestReset: () -> Unit
) {
    // 1. Language Selector Card
    EsportsCard {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            EsportsIconBox(icon = ModernIcons.Globe, accent = DashLime, size = 40.dp)
            Column {
                Text(
                    text = if (isAmharic) "ቋንቋ (Language)" else "App Language",
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = if (isAmharic) "የአፑን ቋንቋ ይምረጡ" else "Choose display language",
                    color = DashMuted,
                    fontSize = 11.sp
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SelectableOptionPill(
                modifier = Modifier.weight(1f),
                title = "English",
                subtitle = "Default",
                selected = !isAmharic,
                accent = DashCyan,
                onClick = { onSelectLanguage(false) }
            )
            SelectableOptionPill(
                modifier = Modifier.weight(1f),
                title = "አማርኛ",
                subtitle = "Amharic",
                selected = isAmharic,
                accent = DashLime,
                onClick = { onSelectLanguage(true) }
            )
        }
    }

    // 2. Thermal Alert Threshold Card (38°C / 40°C / 42°C)
    EsportsCard {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            EsportsIconBox(icon = ModernIcons.Temp, accent = DashYellow, size = 40.dp)
            Column {
                Text(
                    text = if (isAmharic) "የሙቀት ማስጠንቀቂያ ገደብ" else "Thermal Alert Limit",
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = if (isAmharic) "ስልኩ ስንት ዲግሪ ሲደርስ ያስጠንቅቅ?" else "Warn when battery reaches this temperature",
                    color = DashMuted,
                    fontSize = 11.sp
                )
            }
        }

        val thermalOptions = listOf(
            Triple(38f, "38°C", if (isAmharic) "ጥብቅ" else "Strict"),
            Triple(40f, "40°C", if (isAmharic) "መደበኛ" else "Normal"),
            Triple(42f, "42°C", if (isAmharic) "ከፍተኛ" else "High")
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            thermalOptions.forEach { (tempValue, label, sub) ->
                val isSelected = thermalAlertTemp == tempValue
                val pillAccent = when (tempValue) {
                    38f -> DashCyan
                    40f -> DashLime
                    else -> DashYellow
                }
                SelectableOptionPill(
                    modifier = Modifier.weight(1f),
                    title = label,
                    subtitle = sub,
                    selected = isSelected,
                    accent = pillAccent,
                    onClick = { onSelectThermalLimit(tempValue) }
                )
            }
        }

        if (selectedMode == "Cool Mode" && thermalAlertTemp > 38f) {
            Text(
                text = if (isAmharic) "ማስታወሻ: Cool Mode ስለበራ አሁን 38°C ገደብ በራሱ ይሰራል።"
                else "Note: Cool Mode is active and enforces a 38°C cap automatically.",
                color = DashCyan,
                fontSize = 11.sp
            )
        }
    }

    // 3. Lag Fix Tips Card
    EsportsCard {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            EsportsIconBox(icon = ModernIcons.Lightbulb, accent = DashYellow, size = 40.dp)
            Column {
                Text(
                    text = if (isAmharic) "የላግ መቀነሻ ምክሮች" else "eFootball Lag Fix Tips",
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = if (isAmharic) "ለስላሳ ጨዋታ 4 ዋና ህጎች" else "4 essentials for smoother online matches",
                    color = DashMuted,
                    fontSize = 11.sp
                )
            }
        }

        val tips = if (isAmharic) {
            listOf(
                "ቻርጅ እያደረግክ አትጫወት — ሙቀት FPS እንዲወርድና ላግ እንዲፈጠር ያደርጋል።",
                "ኦንላይን ከመግባትህ በፊት Test Ping ወይም Live ሞክረህ ኔትወርኩ የተረጋጋ መሆኑን አረጋግጥ።",
                "ጨዋታ መሃል 3G እንዳይወርድ የስልክህን ኔትወርክ 4G / LTE Only ላይ አድርግ።",
                "ከእያንዳንዱ ኦንላይን ጨዋታ በፊት BOOST ንካና ቢያንስ 3GB ነጻ Storage አቆይ።"
            )
        } else {
            listOf(
                "Avoid playing while charging — extra heat causes thermal throttling and frame drops.",
                "Run Test Ping or Live monitor before kickoff to make sure latency is stable.",
                "Lock mobile network to 4G / LTE Only to prevent sudden 3G drops mid-match.",
                "Tap BOOST before every online match and keep at least 3GB of free storage."
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            tips.forEachIndexed { idx, tip ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(DashInnerBg.copy(alpha = 0.85f))
                        .border(1.dp, Color(0xFF1A3762), RoundedCornerShape(12.dp))
                        .padding(horizontal = 10.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(DashCyan.copy(alpha = 0.18f))
                            .border(1.dp, DashCyan.copy(alpha = 0.6f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${idx + 1}",
                            color = DashCyan,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                    Text(
                        text = tip,
                        color = Color(0xFFD5E5FA),
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }

    // 4. Reset to Default Card
    EsportsCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                EsportsIconBox(icon = ModernIcons.Refresh, accent = DashRed, size = 38.dp)
                Column {
                    Text(
                        text = if (isAmharic) "ሴቲንግ ዳግም አስጀምር" else "Reset to Default",
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = if (isAmharic) "ሁሉንም ምርጫዎች ወደ ነበሩበት ይመልሳል" else "Restore default mode, alerts & language",
                        color = DashMuted,
                        fontSize = 11.sp
                    )
                }
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(11.dp))
                    .background(DashRed.copy(alpha = 0.16f))
                    .border(1.2.dp, DashRed.copy(alpha = 0.75f), RoundedCornerShape(11.dp))
                    .clickable { onRequestReset() }
                    .padding(horizontal = 14.dp, vertical = 9.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (isAmharic) "መልስ" else "RESET",
                    color = DashRed,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Black
                )
            }
        }
    }
}

@Composable
private fun SelectableOptionPill(
    modifier: Modifier = Modifier,
    title: String,
    subtitle: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(13.dp))
            .background(
                if (selected) accent.copy(alpha = 0.18f) else DashInnerBg.copy(alpha = 0.85f)
            )
            .border(
                width = if (selected) 1.6.dp else 1.dp,
                color = if (selected) accent else Color(0xFF1A3A69),
                shape = RoundedCornerShape(13.dp)
            )
            .clickable { onClick() }
            .padding(vertical = 10.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (selected) {
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(accent),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = ModernIcons.Check,
                        contentDescription = null,
                        tint = Color(0xFF03121E),
                        modifier = Modifier.size(9.dp)
                    )
                }
            }
            Text(
                text = title,
                color = if (selected) Color.White else Color(0xFFCDE0F8),
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
        Text(
            text = subtitle,
            color = if (selected) accent else DashMuted,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun AboutTabContent(
    isAmharic: Boolean,
    onTelegramClick: () -> Unit,
    onShareClick: () -> Unit
) {
    EsportsCard {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CrownedELogo()
            Column {
                Text(
                    text = "eFootball Booster ET",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Black
                )
                Text(
                    text = "Version $APP_VERSION • Pro Edition",
                    color = DashCyan,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(DashInnerBg)
                .border(1.dp, DashCyan.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text("Developer", color = DashMuted, fontSize = 11.sp)
            Text("MICAH TILAHUN", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Black)
            Text("ሚኪያስ ጥላሁን", color = Color(0xFFD5E5FA), fontSize = 14.sp)

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(DashCyan.copy(alpha = 0.14f))
                    .border(1.dp, DashCyan.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                    .clickable { onTelegramClick() }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(ModernIcons.Send, null, tint = DashCyan, modifier = Modifier.size(16.dp))
                    Text("Telegram Channel / Support", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
                Text(
                    TELEGRAM_USERNAME,
                    color = DashCyan,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textDecoration = TextDecoration.Underline
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(DashGreen.copy(alpha = 0.10f))
                .border(1.dp, DashGreen.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(ModernIcons.ShieldCheck, null, tint = DashLime, modifier = Modifier.size(20.dp))
            Text(
                text = if (isAmharic) {
                    "ግላዊነት: ይህ አፕ ምንም የግል መረጃ አይሰበስብም። VPN የሚሰራው በስልክህ ላይ ብቻ ሌሎች አፖችን ከጀርባ ለመዝጋት ሲሆን Phone State ደግሞ 2G/3G/4G/5G ለማሳየት ብቻ ነው።"
                } else {
                    "Privacy: This app collects no personal data. The local VPN runs strictly on-device to block background apps while gaming, and Phone State only reads network type (2G/3G/4G/5G)."
                },
                color = Color(0xFFD5EFE0),
                fontSize = 12.sp,
                lineHeight = 17.sp
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(DashInnerBg)
                    .border(1.dp, DashYellow.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                    .clickable { onTelegramClick() },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (isAmharic) "አዲስ ቨርዥን" else "Check Updates",
                    color = DashYellow,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(DashInnerBg)
                    .border(1.dp, DashCyan.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                    .clickable { onShareClick() },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (isAmharic) "አፑን አጋራ" else "Share App",
                    color = DashCyan,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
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

    EsportsCard {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            EsportsIconBox(icon = ModernIcons.Target, accent = DashCyan, size = 40.dp)
            Column {
                Text(
                    text = stripLeadingSymbol(strings.quickToggles),
                    color = Color.White,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = if (isAmharic) "የጨዋታ መቆጣጠሪያዎች" else "Pro match toggles & overlays",
                    color = DashMuted,
                    fontSize = 11.sp
                )
            }
        }

        ToggleRow(
            icon = ModernIcons.Shield,
            accent = DashCyan,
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
            accent = DashYellow,
            title = stripLeadingSymbol(strings.dndTitle),
            desc = strings.dndDesc,
            checked = dndEnabled,
            onCheckedChange = { checked ->
                dndEnabled = setDndMode(context, checked)
            }
        )

        ToggleRow(
            icon = ModernIcons.Bolt,
            accent = DashLime,
            title = stripLeadingSymbol(strings.autoBoostTitle),
            desc = strings.autoBoostDesc,
            checked = autoBoostOnLaunch,
            onCheckedChange = onAutoBoostChange
        )

        ToggleRow(
            icon = ModernIcons.Target,
            accent = DashCyan,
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
                .background(DashInnerBg)
                .border(1.dp, DashCyan.copy(alpha = 0.35f), RoundedCornerShape(13.dp))
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            EsportsIconBox(icon = ModernIcons.Gamepad, accent = DashCyan, size = 34.dp)
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    stripLeadingSymbol(gfxTitle),
                    color = DashCyan,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(gfxDesc, color = Color(0xFFD5E5FA), fontSize = 12.sp)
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
            .clip(RoundedCornerShape(13.dp))
            .background(DashInnerBg.copy(alpha = 0.85f))
            .border(
                1.dp,
                if (checked) accent.copy(alpha = 0.45f) else Color(0xFF1A3762),
                RoundedCornerShape(13.dp)
            )
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        EsportsIconBox(icon = icon, accent = if (checked) accent else DashMuted, size = 34.dp)
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Text(desc, color = DashMuted, fontSize = 11.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color(0xFF04101C),
                checkedTrackColor = accent,
                uncheckedThumbColor = Color(0xFF8FA4B8),
                uncheckedTrackColor = Color(0xFF132744)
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
            .padding(horizontal = 14.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .height(50.dp)
                .clip(RoundedCornerShape(15.dp))
                .background(
                    Brush.horizontalGradient(listOf(Color(0xFF1AA7FF), Color(0xFF006BFF), Color(0xFF00B8FF)))
                )
                .border(1.4.dp, DashCyan.copy(alpha = 0.9f), RoundedCornerShape(15.dp))
                .clickable(enabled = !isBoosting) { onBoost() },
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(ModernIcons.Rocket, null, tint = Color.White, modifier = Modifier.size(20.dp))
                Text(
                    text = stripLeadingSymbol(if (isBoosting) strings.boosting else strings.boost).uppercase(),
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.5.sp
                )
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .height(50.dp)
                .clip(RoundedCornerShape(15.dp))
                .background(
                    Brush.horizontalGradient(listOf(Color(0xFF54FF2E), Color(0xFF1CE02A), Color(0xFF06A824)))
                )
                .border(1.4.dp, Color(0xFFA6FF6E), RoundedCornerShape(15.dp))
                .clickable { onLaunch() },
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(ModernIcons.Play, null, tint = Color(0xFF03140A), modifier = Modifier.size(20.dp))
                Text(
                    text = stripLeadingSymbol(strings.launch).uppercase(),
                    color = Color(0xFF03140A),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.5.sp
                )
            }
        }
    }
}

@Composable
private fun EsportsBottomNavBar(
    selectedTab: Int,
    isAmharic: Boolean,
    onSelectTab: (Int) -> Unit
) {
    val items = listOf(
        Pair(if (isAmharic) "ዋና" else "Home", ModernIcons.Home),
        Pair(if (isAmharic) "ማስተካከያ" else "Settings", ModernIcons.Settings),
        Pair(if (isAmharic) "ስለ አፑ" else "About", ModernIcons.Info)
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF030916))
            .border(BorderStroke(1.dp, Color(0xFF10284A)))
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        items.forEachIndexed { index, (label, icon) ->
            val selected = index == selectedTab
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable { onSelectTab(index) }
                    .padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (selected) DashLime else Color(0xFF8AA4C8),
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = label,
                    color = if (selected) DashLime else Color(0xFF8AA4C8),
                    fontSize = 11.sp,
                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium
                )
                Box(
                    modifier = Modifier
                        .width(28.dp)
                        .height(3.dp)
                        .clip(CircleShape)
                        .background(if (selected) DashLime else Color.Transparent)
                )
            }
        }
    }
}
@Composable
private fun ResetConfirmDialog(
    isAmharic: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF081730),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(ModernIcons.Refresh, null, tint = DashRed, modifier = Modifier.size(20.dp))
                Text(
                    text = if (isAmharic) "ወደ ነበረበት ይመለስ?" else "Reset to Default?",
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    color = Color.White
                )
            }
        },
        text = {
            Text(
                text = if (isAmharic) {
                    "የጨዋታ ሞድ (Balanced)፣ የሙቀት ገደብ (40°C)፣ Auto-Boost (OFF) እና ቋንቋ (English) ወደ መጀመሪያው ይመለሳሉ።"
                } else {
                    "Game mode (Balanced), thermal alert (40°C), Auto-Boost (OFF), and language (English) will be restored to defaults."
                },
                color = Color(0xFFD5E5FA),
                fontSize = 13.sp,
                lineHeight = 18.sp
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    if (isAmharic) "ተው" else "CANCEL",
                    color = DashMuted,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    if (isAmharic) "አዎ፣ መልስ" else "RESET",
                    color = DashRed,
                    fontWeight = FontWeight.Black
                )
            }
        }
    )
}

@Composable
private fun EsportsCard(content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(
            1.4.dp,
            Brush.linearGradient(
                listOf(
                    DashCyan.copy(alpha = 0.85f),
                    DashBlue.copy(alpha = 0.55f),
                    Color(0xFF0055FF).copy(alpha = 0.65f)
                )
            )
        ),
        colors = CardDefaults.cardColors(containerColor = DashCardBg.copy(alpha = 0.94f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content
        )
    }
}

@Composable
private fun EsportsIconBox(
    icon: ImageVector,
    accent: Color,
    size: Dp = 44.dp
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(13.dp))
            .background(
                Brush.linearGradient(listOf(Color(0xFF0A2E5C), Color(0xFF071B3B)))
            )
            .border(1.4.dp, accent.copy(alpha = 0.8f), RoundedCornerShape(13.dp)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(size * 0.54f)
        )
    }
}

@Composable
private fun DashNeonBackground() {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        fun drawStreak(start: Offset, end: Offset, color: Color, width: Float) {
            drawLine(
                brush = Brush.linearGradient(
                    listOf(Color.Transparent, color.copy(alpha = 0.25f), color.copy(alpha = 0.12f), Color.Transparent),
                    start = start,
                    end = end
                ),
                start = start,
                end = end,
                strokeWidth = width,
                cap = StrokeCap.Round
            )
        }

        drawStreak(Offset(-w * 0.08f, h * 0.14f), Offset(w * 0.45f, -h * 0.02f), DashCyan, 24.dp.toPx())
        drawStreak(Offset(w * 0.55f, h * 0.22f), Offset(w * 1.08f, h * 0.03f), DashBlue, 28.dp.toPx())
        drawStreak(Offset(w * 0.62f, h * 0.34f), Offset(w * 1.10f, h * 0.18f), DashCyan, 16.dp.toPx())
        drawStreak(Offset(-w * 0.10f, h * 0.85f), Offset(w * 0.42f, h * 0.68f), DashBlue, 22.dp.toPx())

        val circuit = Path().apply {
            moveTo(0f, h * 0.19f)
            lineTo(w * 0.28f, h * 0.19f)
            lineTo(w * 0.36f, h * 0.13f)
            lineTo(w, h * 0.13f)
        }
        drawPath(
            path = circuit,
            color = DashBlue.copy(alpha = 0.18f),
            style = Stroke(width = 1.2.dp.toPx())
        )
    }
}

private fun loadThermalLimit(context: Context): Float {
    return try {
        val prefs = context.getSharedPreferences(EXTRA_PREFS_NAME, Context.MODE_PRIVATE)
        prefs.getFloat(KEY_THERMAL_LIMIT, 40f)
    } catch (_: Exception) {
        40f
    }
}

private fun saveThermalLimit(context: Context, limit: Float) {
    try {
        val prefs = context.getSharedPreferences(EXTRA_PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putFloat(KEY_THERMAL_LIMIT, limit).apply()
    } catch (_: Exception) {}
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
    else if (raw.length > 18) raw.takeLast(16).trim()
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
