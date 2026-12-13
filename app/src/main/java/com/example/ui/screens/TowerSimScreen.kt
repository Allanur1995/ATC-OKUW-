package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.i18n.LocalAppStrings
import com.example.model.TowerActionType
import com.example.model.TowerAircraft
import com.example.model.TowerFlightPhase
import com.example.model.TowerSimState
import com.example.ui.theme.*
import com.example.voice.AtcVoiceController
import kotlin.math.hypot

private tailrec fun Context.findHostActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findHostActivity()
    else -> null
}

@Composable
fun TowerSimScreen(
    state: TowerSimState,
    pointsMessage: String?,
    onToggleRunning: () -> Unit,
    onReset: () -> Unit,
    onSelectAircraft: (String?) -> Unit,
    onIssueAction: (String, TowerActionType) -> Unit,
    onSendLightGun: (String, String) -> Unit,
    onToggleRunwayVehicle: () -> Unit,
    onSpawnTraffic: () -> Unit,
    onVoiceCommand: (String) -> String,
    onBack: () -> Unit
) {
    val s = LocalAppStrings.current
    val context = LocalContext.current
    val view = LocalView.current
    val voiceController = remember { AtcVoiceController(context) }
    val isSpeaking by voiceController.isSpeaking.collectAsState()
    val isListening by voiceController.isListening.collectAsState()
    val voiceError by voiceController.voiceError.collectAsState()
    var showQuickRef by remember { mutableStateOf(false) }
    var showLogsDrawer by remember { mutableStateOf(false) }
    var isHudExpanded by remember { mutableStateOf(true) }
    var towerVoiceInput by remember { mutableStateOf("") }
    var towerVoiceStatus by remember { mutableStateOf<String?>(null) }

    // Pinch-to-zoom & pan for full-screen UTAM Aerodrome chart
    var zoomScale by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }

    // True Immersive Full-Screen Mode
    DisposableEffect(Unit) {
        val window = context.findHostActivity()?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        controller?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller?.hide(WindowInsetsCompat.Type.systemBars())
        onDispose {
            controller?.show(WindowInsetsCompat.Type.systemBars())
            voiceController.release()
        }
    }

    val startTowerVoice: () -> Unit = {
        voiceController.startListening(
            onPartialResult = { partial -> towerVoiceInput = partial },
            onFinalResult = { spoken ->
                towerVoiceInput = spoken
                val rb = onVoiceCommand(spoken)
                towerVoiceStatus = rb
                voiceController.speak(rb)
            }
        )
    }

    val towerMicLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startTowerVoice()
    }

    val selectedAircraft = state.aircraft.firstOrNull { it.id == state.selectedAircraftId }
    val textMeasurer = rememberTextMeasurer()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF07111B))
    ) {
        // FULL-SCREEN UTAM AERODROME CHART (Exact user diagram: RWY 35L/35R, TWYs A/R1/R2, East Apron Stands 1-9)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .testTag("tower_aerodrome_canvas")
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        val nextZoom = (zoomScale * zoom).coerceIn(1f, 3f)
                        zoomScale = nextZoom
                        panOffset = if (nextZoom <= 1.02f) {
                            Offset.Zero
                        } else {
                            Offset(
                                x = (panOffset.x + pan.x).coerceIn(-size.width * 0.45f, size.width * 0.45f),
                                y = (panOffset.y + pan.y).coerceIn(-size.height * 0.45f, size.height * 0.45f)
                            )
                        }
                    }
                }
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer(
                        scaleX = zoomScale,
                        scaleY = zoomScale,
                        translationX = panOffset.x,
                        translationY = panOffset.y
                    )
                    .pointerInput(state.aircraft) {
                        detectTapGestures { offset ->
                            val w = size.width.toFloat()
                            val h = size.height.toFloat()
                            val hit = state.aircraft.minByOrNull { ac ->
                                val pt = aircraftCanvasOffset(ac, w, h)
                                hypot((pt.x - offset.x).toDouble(), (pt.y - offset.y).toDouble())
                            }
                            if (hit != null) {
                                val pt = aircraftCanvasOffset(hit, w, h)
                                val dist = hypot((pt.x - offset.x).toDouble(), (pt.y - offset.y).toDouble())
                                if (dist < 64.0) {
                                    onSelectAircraft(hit.id)
                                }
                            }
                        }
                    }
            ) {
                drawUtamAerodromeChart(
                    state = state,
                    selectedId = state.selectedAircraftId,
                    textMeasurer = textMeasurer
                )
            }
        }

        // FLOATING TOP HUD BAR
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                color = AtcBackground.copy(alpha = 0.88f),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, RadarCyan.copy(alpha = 0.35f))
            ) {
                Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            IconButton(
                                onClick = onBack,
                                modifier = Modifier.size(38.dp).testTag("back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = s.backDesc,
                                    tint = RadarCyan
                                )
                            }
                            Column {
                                Text(
                                    text = s.towerTitle,
                                    color = RadarCyan,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    maxLines = 1
                                )
                                Text(
                                    text = "${state.windText} • ${state.qnhText} • RWY ${state.activeRunway}",
                                    color = RadarTextGray,
                                    fontSize = 10.sp,
                                    maxLines = 1
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (zoomScale > 1.05f) {
                                IconButton(
                                    onClick = { zoomScale = 1f; panOffset = Offset.Zero },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(Icons.Default.ZoomOutMap, contentDescription = "Reset Zoom", tint = RadarAmber, modifier = Modifier.size(17.dp))
                                }
                            }
                            IconButton(
                                onClick = { showLogsDrawer = !showLogsDrawer },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(Icons.Default.Forum, contentDescription = "R/T Log", tint = if (showLogsDrawer) RadarAmber else RadarCyan, modifier = Modifier.size(17.dp))
                            }
                            IconButton(
                                onClick = { showQuickRef = true },
                                modifier = Modifier.size(34.dp).testTag("tower_quick_ref_btn")
                            ) {
                                Icon(Icons.Default.MenuBook, contentDescription = s.quickRefBtnShort, tint = RadarAmber, modifier = Modifier.size(17.dp))
                            }
                            Button(
                                onClick = onToggleRunning,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (state.isRunning) RadarAmber else RadarGreen,
                                    contentColor = Color.Black
                                ),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.height(34.dp).testTag("tower_start_pause_btn")
                            ) {
                                Icon(
                                    imageVector = if (state.isRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = if (state.isRunning) s.pauseSim else s.startSim,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = if (state.isRunning) s.pauseSim else s.startSim,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.5.sp
                                )
                            }
                        }
                    }

                    // Compact Status & Tools Chips
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TowerStatChip(label = s.towerClearedCount, value = "${state.clearancesCompleted}", color = RadarGreen)
                        TowerStatChip(label = s.towerViolations, value = "${state.safetyInfractions}", color = if (state.safetyInfractions > 0) RadarRed else RadarTextGray)
                        TowerStatChip(label = "TWR", value = "${state.towerScore}", color = RadarCyan)

                        FilterChip(
                            selected = state.vehicleOnRunway,
                            onClick = onToggleRunwayVehicle,
                            label = { Text(s.towerRunwayVehToggle, fontSize = 10.sp, fontWeight = FontWeight.Bold) },
                            leadingIcon = {
                                Icon(Icons.Default.DirectionsCar, contentDescription = null, modifier = Modifier.size(13.dp))
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RadarRed.copy(alpha = 0.25f),
                                selectedLabelColor = RadarRed,
                                selectedLeadingIconColor = RadarRed
                            ),
                            modifier = Modifier.height(28.dp).testTag("tower_vehicle_toggle")
                        )

                        OutlinedButton(
                            onClick = onSpawnTraffic,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.height(28.dp).testTag("tower_spawn_btn")
                        ) {
                            Text(s.towerSpawnTraffic, fontSize = 10.sp, color = RadarCyan, fontWeight = FontWeight.Bold)
                        }

                        IconButton(
                            onClick = onReset,
                            modifier = Modifier.size(28.dp).testTag("tower_reset_btn")
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = "Reset", tint = RadarTextGray, modifier = Modifier.size(16.dp))
                        }

                        OutlinedButton(
                            onClick = { isHudExpanded = !isHudExpanded },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.height(28.dp)
                        ) {
                            Text(if (isHudExpanded) "Panel Ýyg" else "Panel Aç", fontSize = 10.sp, color = RadarAmber)
                        }
                    }
                }
            }

            if (pointsMessage != null) {
                Surface(
                    color = RadarGreen.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = pointsMessage,
                        color = Color.Black,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            if (state.runwayConflictWarning != null) {
                Surface(
                    color = RadarRed.copy(alpha = 0.88f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Default.Warning, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                        Text(
                            text = state.runwayConflictWarning,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.5.sp
                        )
                    }
                }
            }

            // Collapsible R/T Log Overlay
            AnimatedVisibility(visible = showLogsDrawer) {
                Surface(
                    color = AtcBackground.copy(alpha = 0.92f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, RadarCyan.copy(alpha = 0.4f))
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(s.towerRadioLogTitle, color = RadarCyan, fontWeight = FontWeight.Bold, fontSize = 10.5.sp)
                            Text(
                                text = "Ýap",
                                color = RadarAmber,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.clickable { showLogsDrawer = false }
                            )
                        }
                        state.logs.take(5).forEach { entry ->
                            val logColor = when {
                                entry.isAlert -> RadarRed
                                entry.speaker == "TWR" -> RadarCyan
                                entry.speaker == "SYS" -> RadarAmber
                                else -> RadarGreen
                            }
                            Text(
                                text = "[${entry.speaker}] ${entry.message}",
                                color = if (entry.isAlert) RadarRed else logColor,
                                fontSize = 10.5.sp,
                                lineHeight = 13.sp
                            )
                        }
                    }
                }
            }
        }

        // FLOATING BOTTOM CONTROL DECK (Compact & Collapsible so Aerodrome stays full screen)
        AnimatedVisibility(
            visible = isHudExpanded,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            Surface(
                color = AtcBackground.copy(alpha = 0.90f),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, RadarCyan.copy(alpha = 0.35f))
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    // Traffic Strip Selector Row
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        state.aircraft.forEach { ac ->
                            val isSelected = ac.id == state.selectedAircraftId
                            val stripColor = when {
                                ac.isNordo -> RadarAmber
                                ac.phase == TowerFlightPhase.GO_AROUND -> RadarRed
                                ac.isDeparture -> RadarCyan
                                else -> RadarGreen
                            }
                            Surface(
                                modifier = Modifier
                                    .clickable { onSelectAircraft(ac.id) }
                                    .testTag("tower_strip_${ac.callsign}"),
                                color = if (isSelected) stripColor.copy(alpha = 0.24f) else AtcSurface,
                                shape = RoundedCornerShape(9.dp),
                                border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, stripColor.copy(alpha = if (isSelected) 1f else 0.35f))
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(ac.callsign, color = RadarTextWhite, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                        if (ac.isNordo) Text("7600", color = RadarRed, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                    }
                                    Text(phaseShortLabel(ac), color = stripColor, fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }

                    // Selected Aircraft Info + Clearance Buttons
                    if (selectedAircraft != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${selectedAircraft.callsign} (${selectedAircraft.aircraftType}) • Stand ${selectedAircraft.assignedStand} • TWY ${selectedAircraft.assignedTaxiway}",
                                    color = if (selectedAircraft.isNordo) RadarAmber else RadarCyan,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.5.sp,
                                    maxLines = 1
                                )
                                Text(
                                    text = selectedAircraft.lastReadback,
                                    color = RadarTextWhite,
                                    fontSize = 10.5.sp,
                                    maxLines = 1
                                )
                            }
                            IconButton(
                                onClick = {
                                    if (isSpeaking) voiceController.stopSpeaking()
                                    else voiceController.speak(selectedAircraft.lastReadback)
                                },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                    contentDescription = s.listenPilot,
                                    tint = RadarCyan,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            when (selectedAircraft.phase) {
                                TowerFlightPhase.AT_APRON -> {
                                    TowerActionButton("Taxi via ${selectedAircraft.assignedTaxiway} (Cross 35R)", RadarCyan) {
                                        onIssueAction(selectedAircraft.id, TowerActionType.APPROVE_TAXI)
                                    }
                                }
                                TowerFlightPhase.TAXI_OUT -> {
                                    TowerActionButton("Hold Short 35L", RadarAmber) {
                                        onIssueAction(selectedAircraft.id, TowerActionType.HOLD_SHORT)
                                    }
                                }
                                TowerFlightPhase.HOLD_SHORT_35L -> {
                                    TowerActionButton("Line Up & Wait 35L", RadarAmber) {
                                        onIssueAction(selectedAircraft.id, TowerActionType.LINE_UP_WAIT)
                                    }
                                    TowerActionButton("Cleared Takeoff 35L", RadarGreen) {
                                        onIssueAction(selectedAircraft.id, TowerActionType.CLEAR_TAKEOFF)
                                    }
                                }
                                TowerFlightPhase.LINE_UP -> {
                                    TowerActionButton("Cleared Takeoff 35L", RadarGreen) {
                                        onIssueAction(selectedAircraft.id, TowerActionType.CLEAR_TAKEOFF)
                                    }
                                    TowerActionButton("Hold Position", RadarRed) {
                                        onIssueAction(selectedAircraft.id, TowerActionType.HOLD_SHORT)
                                    }
                                }
                                TowerFlightPhase.AIRBORNE_DEPARTED -> {
                                    TowerActionButton("Contact Radar 124.0", RadarCyan) {
                                        onIssueAction(selectedAircraft.id, TowerActionType.HANDOFF_RADAR)
                                    }
                                }
                                TowerFlightPhase.FINAL_APPROACH -> {
                                    TowerActionButton("Cleared to Land 35L", RadarGreen) {
                                        onIssueAction(selectedAircraft.id, TowerActionType.CLEAR_LAND)
                                    }
                                    TowerActionButton("GO AROUND!", RadarRed) {
                                        onIssueAction(selectedAircraft.id, TowerActionType.GO_AROUND)
                                    }
                                }
                                TowerFlightPhase.HOLD_SHORT_35R,
                                TowerFlightPhase.VACATED_TAXI_IN -> {
                                    TowerActionButton("Cross 35R via R1 → Stand ${selectedAircraft.assignedStand}", RadarCyan) {
                                        onIssueAction(selectedAircraft.id, TowerActionType.CROSS_35R_R1)
                                    }
                                    TowerActionButton("Cross 35R via R2 → Stand ${selectedAircraft.assignedStand}", RadarCyan) {
                                        onIssueAction(selectedAircraft.id, TowerActionType.CROSS_35R_R2)
                                    }
                                    TowerActionButton("Cross 35R via A → Stand ${selectedAircraft.assignedStand}", RadarGreen) {
                                        onIssueAction(selectedAircraft.id, TowerActionType.CROSS_35R_A)
                                    }
                                }
                                else -> {
                                    Text("Active maneuver in progress...", color = RadarTextGray, fontSize = 10.5.sp)
                                }
                            }
                        }

                        // Compact Light Gun Bar (for NORDO 7600)
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Light Gun:", color = RadarAmber, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                            LightGunChip("Steady Green", Color(0xFF00E676)) { onSendLightGun(selectedAircraft.id, "steady_green") }
                            LightGunChip("Flash Green", Color(0xFF00E676)) { onSendLightGun(selectedAircraft.id, "flashing_green") }
                            LightGunChip("Steady Red", Color(0xFFFF5252)) { onSendLightGun(selectedAircraft.id, "steady_red") }
                            LightGunChip("Flash Red", Color(0xFFFF5252)) { onSendLightGun(selectedAircraft.id, "flashing_red") }
                        }
                    }

                    // Voice PTT + Text Clearance Bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = {
                                if (isListening) voiceController.stopListening()
                                else {
                                    val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                                    if (granted) startTowerVoice() else towerMicLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            },
                            modifier = Modifier
                                .size(38.dp)
                                .background(
                                    color = (if (isListening) RadarRed else RadarGreen).copy(alpha = 0.22f),
                                    shape = RoundedCornerShape(9.dp)
                                )
                                .testTag("tower_voice_ptt_btn")
                        ) {
                            Icon(
                                imageVector = if (isListening) Icons.Default.Stop else Icons.Default.Mic,
                                contentDescription = "Tower Voice Command",
                                tint = if (isListening) RadarRed else RadarGreen,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        OutlinedTextField(
                            value = towerVoiceInput,
                            onValueChange = { towerVoiceInput = it },
                            placeholder = { Text(s.towerVoiceHint, fontSize = 10.sp, color = RadarTextGray, maxLines = 1) },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.labelSmall.copy(color = RadarTextWhite),
                            modifier = Modifier.weight(1f).testTag("tower_voice_input")
                        )
                        IconButton(
                            onClick = {
                                if (towerVoiceInput.isNotBlank()) {
                                    val rb = onVoiceCommand(towerVoiceInput)
                                    towerVoiceStatus = rb
                                    voiceController.speak(rb)
                                }
                            },
                            modifier = Modifier
                                .size(38.dp)
                                .background(RadarCyan.copy(alpha = 0.2f), RoundedCornerShape(9.dp))
                                .testTag("tower_voice_send_btn")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send Tower Command", tint = RadarCyan, modifier = Modifier.size(16.dp))
                        }
                    }

                    if (!towerVoiceStatus.isNullOrBlank() || !voiceError.isNullOrBlank()) {
                        Text(
                            text = voiceError ?: towerVoiceStatus.orEmpty(),
                            color = if (voiceError != null) RadarRed else RadarCyan,
                            fontSize = 10.sp,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }

    if (showQuickRef) {
        QuickReferenceBottomSheet(onDismiss = { showQuickRef = false })
    }
}

@Composable
private fun TowerActionButton(label: String, color: Color, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(containerColor = color.copy(alpha = 0.22f), contentColor = color),
        border = BorderStroke(1.dp, color),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
        shape = RoundedCornerShape(9.dp),
        modifier = Modifier.height(34.dp)
    ) {
        Text(label, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun LightGunChip(label: String, color: Color, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .clickable(onClick = onClick)
            .testTag("lightgun_${label.lowercase().replace(' ', '_')}"),
        color = color.copy(alpha = 0.14f),
        shape = RoundedCornerShape(7.dp),
        border = BorderStroke(1.dp, color.copy(alpha = 0.65f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(color))
            Text(label, color = color, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun TowerStatChip(label: String, value: String, color: Color) {
    Surface(
        color = AtcSurface,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, color.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(label, color = RadarTextGray, fontSize = 9.5.sp)
            Text(value, color = color, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
    }
}

private fun phaseShortLabel(ac: TowerAircraft): String = when (ac.phase) {
    TowerFlightPhase.AT_APRON -> "STAND ${ac.assignedStand}"
    TowerFlightPhase.TAXI_OUT -> "TAXI ${ac.assignedTaxiway}"
    TowerFlightPhase.HOLD_SHORT_35L -> "HP 35L (${ac.assignedTaxiway})"
    TowerFlightPhase.LINE_UP -> "LINE UP 35L"
    TowerFlightPhase.TAKEOFF_ROLL -> "T/O ROLL 35L"
    TowerFlightPhase.AIRBORNE_DEPARTED -> "AIRBORNE"
    TowerFlightPhase.FINAL_APPROACH -> "FINAL 35L"
    TowerFlightPhase.LANDING_ROLL -> "LANDING 35L"
    TowerFlightPhase.HOLD_SHORT_35R -> "HOLD 35R (${ac.assignedTaxiway})"
    TowerFlightPhase.VACATED_TAXI_IN -> "CROSS 35R→S${ac.assignedStand}"
    TowerFlightPhase.PARKED -> "PARKED S${ac.assignedStand}"
    TowerFlightPhase.GO_AROUND -> "GO AROUND"
}

/**
 * Exact UTAM Aerodrome Geometry matching user's AIP Diagram:
 * - RWY 35L/17R on West (x = 0.15w)
 * - RWY 35R/17L in Center (x = 0.36w)
 * - Active Taxiways: R2 (y = 0.27h), R1 (y = 0.42h), A (y = 0.87h)
 * - East Apron Taxilane (x = 0.62w) + Stands 1..9 (Stands 10-11 & NE link omitted as closed)
 */
private fun standCanvasPosition(stand: Int, w: Float, h: Float): Offset = when (stand) {
    1 -> Offset(w * 0.77f, h * 0.82f)
    2 -> Offset(w * 0.77f, h * 0.74f)
    3 -> Offset(w * 0.77f, h * 0.66f)
    4 -> Offset(w * 0.80f, h * 0.41f)
    5 -> Offset(w * 0.72f, h * 0.41f)
    6 -> Offset(w * 0.80f, h * 0.34f)
    7 -> Offset(w * 0.72f, h * 0.34f)
    8 -> Offset(w * 0.80f, h * 0.26f)
    else -> Offset(w * 0.71f, h * 0.25f) // Stand 9 (NW octagonal widebody pad)
}

private fun twyY(twy: String, h: Float): Float = when (twy) {
    "R2" -> h * 0.27f
    "R1" -> h * 0.41f
    else -> h * 0.86f // "A"
}

private fun aircraftCanvasOffset(ac: TowerAircraft, w: Float, h: Float): Offset {
    val rwy35LX = w * 0.15f
    val rwy35RX = w * 0.36f
    val taxilaneX = w * 0.61f
    val rwy35LTopY = h * 0.11f
    val rwy35LBotY = h * 0.83f
    val hold35LX = rwy35LX + w * 0.065f
    val hold35RX = rwy35RX - w * 0.06f
    val connectorY = twyY(ac.assignedTaxiway, h)
    val standPt = standCanvasPosition(ac.assignedStand, w, h)

    return when (ac.phase) {
        TowerFlightPhase.AT_APRON -> standPt
        TowerFlightPhase.TAXI_OUT -> {
            // Moves from Stand -> taxilane -> across 35R along assigned TWY -> hold short 35L
            val x = standPt.x - (standPt.x - hold35LX) * ac.progress
            val y = standPt.y + (connectorY - standPt.y) * ac.progress.coerceAtMost(0.5f) * 2f
            Offset(x, y)
        }
        TowerFlightPhase.HOLD_SHORT_35L -> Offset(hold35LX, connectorY)
        TowerFlightPhase.LINE_UP -> Offset(rwy35LX, rwy35LBotY - h * 0.04f)
        TowerFlightPhase.TAKEOFF_ROLL -> {
            val startY = rwy35LBotY - h * 0.04f
            Offset(rwy35LX, startY - (startY - rwy35LTopY) * ac.progress)
        }
        TowerFlightPhase.AIRBORNE_DEPARTED -> {
            Offset(rwy35LX - w * 0.03f * ac.progress, rwy35LTopY - h * 0.09f * ac.progress)
        }
        TowerFlightPhase.FINAL_APPROACH -> {
            val startY = h * 0.97f
            Offset(rwy35LX, startY - (startY - rwy35LBotY) * ac.progress)
        }
        TowerFlightPhase.LANDING_ROLL -> {
            Offset(rwy35LX, rwy35LBotY - (rwy35LBotY - connectorY) * ac.progress)
        }
        TowerFlightPhase.HOLD_SHORT_35R -> Offset(hold35RX, connectorY)
        TowerFlightPhase.VACATED_TAXI_IN -> {
            val x = hold35RX + (standPt.x - hold35RX) * ac.progress
            val y = if (ac.progress < 0.55f) connectorY else {
                val t = (ac.progress - 0.55f) / 0.45f
                connectorY + (standPt.y - connectorY) * t
            }
            Offset(x, y)
        }
        TowerFlightPhase.PARKED -> standPt
        TowerFlightPhase.GO_AROUND -> {
            Offset(rwy35LX - w * 0.08f * ac.progress, rwy35LBotY - h * 0.50f * ac.progress)
        }
    }
}

private fun DrawScope.drawUtamAerodromeChart(
    state: TowerSimState,
    selectedId: String?,
    textMeasurer: TextMeasurer
) {
    val w = size.width
    val h = size.height

    val asphalt = Color(0xFF273444)
    val taxiwayColor = Color(0xFF34465A)
    val apronColor = Color(0xFF2C3B4D)
    val islandGreen = Color(0xFF0A1923)
    val twyYellow = Color(0xFFF6C445)
    val edgeWhite = Color(0xFFCFDFEE)

    // Key Coordinates matching IMG_20261213_231406_fe3bf224.jpg
    val rwy35LX = w * 0.15f
    val rwy35LW = w * 0.078f
    val rwy35LTop = h * 0.11f
    val rwy35LBot = h * 0.85f

    val rwy35RX = w * 0.36f
    val rwy35RW = w * 0.058f
    val rwy35RTop = h * 0.13f
    val rwy35RBot = h * 0.83f

    val taxilaneX = w * 0.61f
    val twyWidth = w * 0.036f
    val r2Y = h * 0.27f
    val r1Y = h * 0.41f
    val twyAY = h * 0.86f

    // North +5° Magnetic Variation indicator (top-left)
    drawLine(RadarCyan, Offset(w * 0.04f, h * 0.20f), Offset(w * 0.04f, h * 0.12f), strokeWidth = 1.6.dp.toPx())
    drawLine(RadarCyan, Offset(w * 0.04f, h * 0.12f), Offset(w * 0.032f, h * 0.138f), strokeWidth = 1.6.dp.toPx())
    drawLine(RadarCyan, Offset(w * 0.04f, h * 0.12f), Offset(w * 0.048f, h * 0.138f), strokeWidth = 1.6.dp.toPx())
    drawText(textMeasurer = textMeasurer, text = "N +5°", topLeft = Offset(w * 0.025f, h * 0.095f), style = TextStyle(color = RadarCyan, fontSize = 8.5.sp, fontWeight = FontWeight.Bold))

    // 1. East Aprons (North Main Apron for Stands 4-9, Mid-East 1A/2A, South Apron for Stands 1-3 & 1H-3H)
    // Main North Apron
    drawRoundRect(
        color = apronColor,
        topLeft = Offset(w * 0.61f, h * 0.19f),
        size = Size(w * 0.26f, h * 0.28f),
        cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
    )
    // Mid-East connecting apron & 1A/2A bay
    drawRect(
        color = apronColor,
        topLeft = Offset(w * 0.60f, h * 0.46f),
        size = Size(w * 0.09f, h * 0.17f)
    )
    // South Apron (Stands 1-3 + Helipads 1H-3H)
    drawRoundRect(
        color = apronColor,
        topLeft = Offset(w * 0.50f, h * 0.63f),
        size = Size(w * 0.35f, h * 0.25f),
        cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
    )

    // Parallel East Apron Taxilane
    drawRect(
        color = taxiwayColor,
        topLeft = Offset(taxilaneX - twyWidth * 0.5f, h * 0.21f),
        size = Size(twyWidth, h * 0.67f)
    )
    drawLine(twyYellow, Offset(taxilaneX, h * 0.22f), Offset(taxilaneX, twyAY), strokeWidth = 1.5.dp.toPx())

    // 2. Three Active Taxiway Connectors (R2, R1, A) from 35L <-> 35R <-> East Apron
    listOf("R2" to r2Y, "R1" to r1Y).forEach { (code, y) ->
        drawRect(
            color = taxiwayColor,
            topLeft = Offset(rwy35LX, y - twyWidth * 0.48f),
            size = Size(taxilaneX - rwy35LX + 4f, twyWidth * 0.96f)
        )
        drawLine(twyYellow, Offset(rwy35LX + rwy35LW * 0.5f, y), Offset(taxilaneX, y), strokeWidth = 1.6.dp.toPx())
        // Label between 35L & 35R and between 35R & Apron (matching user's handwritten labels)
        drawText(textMeasurer = textMeasurer, text = code, topLeft = Offset((rwy35LX + rwy35RX) * 0.5f - 8.dp.toPx(), y - 16.dp.toPx()), style = TextStyle(color = twyYellow, fontSize = 9.5.sp, fontWeight = FontWeight.Bold))
        drawText(textMeasurer = textMeasurer, text = code, topLeft = Offset((rwy35RX + taxilaneX) * 0.5f - 8.dp.toPx(), y - 16.dp.toPx()), style = TextStyle(color = twyYellow, fontSize = 9.5.sp, fontWeight = FontWeight.Bold))
    }

    // Oval grass island outline between R1 & R2 (authentic to chart)
    drawRoundRect(
        color = islandGreen,
        topLeft = Offset(rwy35RX + rwy35RW * 0.7f, r2Y + twyWidth * 0.6f),
        size = Size(taxilaneX - rwy35RX - rwy35RW * 1.1f, (r1Y - r2Y) - twyWidth * 1.2f),
        cornerRadius = CornerRadius(22.dp.toPx(), 22.dp.toPx())
    )

    // South Taxiway A (flared turn from 35L south end -> across 35R -> South Apron)
    val twyAPath = Path().apply {
        moveTo(rwy35LX, rwy35LBot)
        quadraticTo(rwy35LX + w * 0.06f, twyAY + h * 0.02f, taxilaneX + w * 0.05f, twyAY)
    }
    drawPath(twyAPath, color = taxiwayColor, style = Stroke(width = twyWidth * 1.05f))
    drawPath(twyAPath, color = twyYellow, style = Stroke(width = 1.6.dp.toPx()))
    drawText(textMeasurer = textMeasurer, text = "A", topLeft = Offset((rwy35LX + rwy35RX) * 0.5f, twyAY - 15.dp.toPx()), style = TextStyle(color = twyYellow, fontSize = 9.5.sp, fontWeight = FontWeight.Bold))
    drawText(textMeasurer = textMeasurer, text = "A", topLeft = Offset((rwy35RX + taxilaneX) * 0.5f - 12.dp.toPx(), twyAY - 15.dp.toPx()), style = TextStyle(color = twyYellow, fontSize = 9.5.sp, fontWeight = FontWeight.Bold))

    // Note: Crossed-out NE branch & Stands 10-11 are intentionally excluded per user diagram!

    // 3. Secondary Parallel Runway 35R / 17L (Center)
    drawRect(
        color = asphalt,
        topLeft = Offset(rwy35RX - rwy35RW * 0.5f, rwy35RTop),
        size = Size(rwy35RW, rwy35RBot - rwy35RTop)
    )
    drawRect(
        color = edgeWhite.copy(alpha = 0.65f),
        topLeft = Offset(rwy35RX - rwy35RW * 0.5f, rwy35RTop),
        size = Size(rwy35RW, rwy35RBot - rwy35RTop),
        style = Stroke(1.dp.toPx())
    )
    drawLine(
        color = Color.White.copy(alpha = 0.7f),
        start = Offset(rwy35RX, rwy35RTop + 14.dp.toPx()),
        end = Offset(rwy35RX, rwy35RBot - 14.dp.toPx()),
        strokeWidth = 1.3.dp.toPx(),
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
    )
    // Piano keys on 35R
    for (i in -1..1) {
        val kx = rwy35RX + i * (rwy35RW * 0.22f) - 1.dp.toPx()
        drawRect(Color.White, Offset(kx, rwy35RBot - 10.dp.toPx()), Size(2.dp.toPx(), 7.dp.toPx()))
    }
    drawText(textMeasurer = textMeasurer, text = "35R", topLeft = Offset(rwy35RX - 12.dp.toPx(), rwy35RBot - 24.dp.toPx()), style = TextStyle(color = RadarAmber, fontSize = 8.5.sp, fontWeight = FontWeight.Bold))
    drawText(textMeasurer = textMeasurer, text = "17L", topLeft = Offset(rwy35RX - 11.dp.toPx(), rwy35RTop + 4.dp.toPx()), style = TextStyle(color = RadarTextGray, fontSize = 8.sp, fontWeight = FontWeight.Bold))

    // 4. Primary Runway 35L / 17R (West, 3800m)
    val mainRwyColor = if (state.runwayConflictWarning != null || state.vehicleOnRunway) Color(0xFF49222C) else asphalt
    drawRect(
        color = mainRwyColor,
        topLeft = Offset(rwy35LX - rwy35LW * 0.5f, rwy35LTop),
        size = Size(rwy35LW, rwy35LBot - rwy35LTop)
    )
    drawRect(
        color = edgeWhite,
        topLeft = Offset(rwy35LX - rwy35LW * 0.5f, rwy35LTop),
        size = Size(rwy35LW, rwy35LBot - rwy35LTop),
        style = Stroke(1.3.dp.toPx())
    )
    drawLine(
        color = Color.White.copy(alpha = 0.85f),
        start = Offset(rwy35LX, rwy35LTop + 18.dp.toPx()),
        end = Offset(rwy35LX, rwy35LBot - 18.dp.toPx()),
        strokeWidth = 1.7.dp.toPx(),
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 9f), 0f)
    )
    for (i in -2..2) {
        val kx = rwy35LX + i * (rwy35LW * 0.16f) - 1.2.dp.toPx()
        drawRect(Color.White, Offset(kx, rwy35LBot - 12.dp.toPx()), Size(2.4.dp.toPx(), 9.dp.toPx()))
        drawRect(Color.White, Offset(kx, rwy35LTop + 3.dp.toPx()), Size(2.4.dp.toPx(), 9.dp.toPx()))
    }
    drawText(textMeasurer = textMeasurer, text = "35L", topLeft = Offset(rwy35LX - 12.dp.toPx(), rwy35LBot - 28.dp.toPx()), style = TextStyle(color = RadarGreen, fontSize = 9.5.sp, fontWeight = FontWeight.Bold))
    drawText(textMeasurer = textMeasurer, text = "17R", topLeft = Offset(rwy35LX - 12.dp.toPx(), rwy35LTop + 13.dp.toPx()), style = TextStyle(color = RadarTextGray, fontSize = 8.5.sp, fontWeight = FontWeight.Bold))

    // Hold-Short Yellow Bars on R1, R2, A east of 35L and west of 35R
    listOf(r2Y, r1Y, twyAY).forEach { hy ->
        drawLine(twyYellow, Offset(rwy35LX + rwy35LW * 0.85f, hy - twyWidth * 0.45f), Offset(rwy35LX + rwy35LW * 0.85f, hy + twyWidth * 0.45f), strokeWidth = 2.dp.toPx())
        drawLine(RadarRed, Offset(rwy35RX - rwy35RW * 0.85f, hy - twyWidth * 0.45f), Offset(rwy35RX - rwy35RW * 0.85f, hy + twyWidth * 0.45f), strokeWidth = 2.dp.toPx())
    }

    // 5. ILS 35L Extended Centerline & MR LOM
    drawLine(
        color = RadarGreen.copy(alpha = 0.45f),
        start = Offset(rwy35LX, rwy35LBot),
        end = Offset(rwy35LX, h * 0.98f),
        strokeWidth = 1.4.dp.toPx(),
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
    )
    drawCircle(color = RadarAmber, radius = 3.5.dp.toPx(), center = Offset(rwy35LX + 10.dp.toPx(), h * 0.92f))
    drawText(textMeasurer = textMeasurer, text = "MR 439", topLeft = Offset(rwy35LX + 16.dp.toPx(), h * 0.90f), style = TextStyle(color = RadarAmber, fontSize = 8.sp, fontWeight = FontWeight.Bold))

    // 6. Active Stands 1..9 + Helipads 1H-3H + 1A/2A
    (1..9).forEach { st ->
        val pt = standCanvasPosition(st, w, h)
        val padSize = if (st == 9) 18.dp.toPx() else 14.dp.toPx()
        drawRoundRect(
            color = Color(0xFF1A2532),
            topLeft = Offset(pt.x - padSize * 0.5f, pt.y - padSize * 0.5f),
            size = Size(padSize, padSize),
            cornerRadius = CornerRadius(if (st == 9) 6.dp.toPx() else 3.dp.toPx(), if (st == 9) 6.dp.toPx() else 3.dp.toPx())
        )
        drawRoundRect(
            color = twyYellow.copy(alpha = 0.65f),
            topLeft = Offset(pt.x - padSize * 0.5f, pt.y - padSize * 0.5f),
            size = Size(padSize, padSize),
            cornerRadius = CornerRadius(if (st == 9) 6.dp.toPx() else 3.dp.toPx(), if (st == 9) 6.dp.toPx() else 3.dp.toPx()),
            style = Stroke(1.dp.toPx())
        )
        drawText(textMeasurer = textMeasurer, text = "$st", topLeft = Offset(pt.x - 3.5.dp.toPx(), pt.y - 5.5.dp.toPx()), style = TextStyle(color = twyYellow, fontSize = 8.5.sp, fontWeight = FontWeight.Bold))
    }

    // Helipads 1H, 2H, 3H & 1A, 2A
    listOf("1H" to h * 0.80f, "2H" to h * 0.74f, "3H" to h * 0.68f).forEach { (lbl, y) ->
        drawText(textMeasurer = textMeasurer, text = lbl, topLeft = Offset(w * 0.525f, y), style = TextStyle(color = RadarTextGray, fontSize = 7.5.sp, fontWeight = FontWeight.SemiBold))
    }
    listOf("1A" to h * 0.57f, "2A" to h * 0.51f).forEach { (lbl, y) ->
        drawText(textMeasurer = textMeasurer, text = lbl, topLeft = Offset(w * 0.63f, y), style = TextStyle(color = RadarTextGray, fontSize = 7.5.sp, fontWeight = FontWeight.SemiBold))
    }

    // Terminal & Tower Buildings along East edge
    drawRect(color = Color(0xFF394B5E), topLeft = Offset(w * 0.89f, h * 0.25f), size = Size(w * 0.065f, h * 0.58f))
    drawCircle(color = RadarCyan, radius = 5.dp.toPx(), center = Offset(w * 0.915f, h * 0.54f))
    drawText(textMeasurer = textMeasurer, text = "TWR", topLeft = Offset(w * 0.892f, h * 0.56f), style = TextStyle(color = RadarCyan, fontSize = 8.sp, fontWeight = FontWeight.Bold))

    // 7. Runway Vehicle (if active)
    if (state.vehicleOnRunway) {
        val vehPos = Offset(rwy35LX, h * 0.48f)
        drawRect(color = RadarRed, topLeft = Offset(vehPos.x - 5.dp.toPx(), vehPos.y - 5.dp.toPx()), size = Size(10.dp.toPx(), 10.dp.toPx()))
        drawText(textMeasurer = textMeasurer, text = "CAR-01", topLeft = Offset(vehPos.x + 8.dp.toPx(), vehPos.y - 6.dp.toPx()), style = TextStyle(color = RadarRed, fontSize = 8.5.sp, fontWeight = FontWeight.Bold))
    }

    // 8. Aircraft Blips
    state.aircraft.forEach { ac ->
        val pt = aircraftCanvasOffset(ac, w, h)
        val isSelected = ac.id == selectedId
        val color = when {
            ac.isNordo -> RadarAmber
            ac.phase == TowerFlightPhase.GO_AROUND -> RadarRed
            ac.isDeparture -> RadarCyan
            else -> RadarGreen
        }
        if (isSelected) {
            drawCircle(color = color.copy(alpha = 0.25f), radius = 14.dp.toPx(), center = pt)
            drawCircle(color = color, radius = 14.dp.toPx(), center = pt, style = Stroke(1.2.dp.toPx()))
        }
        drawCircle(color = color, radius = 5.dp.toPx(), center = pt)
        drawText(
            textMeasurer = textMeasurer,
            text = if (ac.isNordo) "${ac.callsign} [7600]" else ac.callsign,
            topLeft = Offset(pt.x + 7.dp.toPx(), pt.y - 7.dp.toPx()),
            style = TextStyle(color = color, fontSize = 9.sp, fontWeight = FontWeight.Bold)
        )
    }
}
