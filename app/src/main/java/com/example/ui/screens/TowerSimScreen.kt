package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.i18n.LocalAppStrings
import com.example.model.TowerActionType
import com.example.model.TowerAircraft
import com.example.model.TowerFlightPhase
import com.example.model.TowerSimState
import com.example.ui.theme.*
import com.example.voice.AtcVoiceController
import kotlin.math.hypot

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
    val voiceController = remember { AtcVoiceController(context) }
    val isSpeaking by voiceController.isSpeaking.collectAsState()
    val isListening by voiceController.isListening.collectAsState()
    val voiceError by voiceController.voiceError.collectAsState()
    var showQuickRef by remember { mutableStateOf(false) }
    var towerVoiceInput by remember { mutableStateOf("") }
    var towerVoiceStatus by remember { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        onDispose { voiceController.release() }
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AtcBackground)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("back_button")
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
                        style = MaterialTheme.typography.titleLarge,
                        color = RadarCyan,
                        maxLines = 1
                    )
                    Text(
                        text = "${state.windText} • ${state.qnhText} • RWY ${state.activeRunway}",
                        style = MaterialTheme.typography.labelSmall,
                        color = RadarTextGray,
                        maxLines = 1
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(
                    onClick = { showQuickRef = true },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("tower_quick_ref_btn"),
                    border = BorderStroke(1.dp, RadarAmber.copy(alpha = 0.6f))
                ) {
                    Icon(Icons.Default.MenuBook, contentDescription = s.quickRefBtnShort, tint = RadarAmber, modifier = Modifier.size(16.dp))
                }
                Button(
                    onClick = onToggleRunning,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (state.isRunning) RadarAmber else RadarGreen,
                        contentColor = Color.Black
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("tower_start_pause_btn")
                ) {
                    Icon(
                        imageVector = if (state.isRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (state.isRunning) s.pauseSim else s.startSim,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (state.isRunning) s.pauseSim else s.startSim,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // KPI / Quick Toolbar Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TowerStatChip(label = s.towerClearedCount, value = "${state.clearancesCompleted}", color = RadarGreen)
            TowerStatChip(label = s.towerViolations, value = "${state.safetyInfractions}", color = if (state.safetyInfractions > 0) RadarRed else RadarTextGray)
            TowerStatChip(label = "TWR", value = "${state.towerScore}", color = RadarCyan)

            FilterChip(
                selected = state.vehicleOnRunway,
                onClick = onToggleRunwayVehicle,
                label = { Text(s.towerRunwayVehToggle, fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                leadingIcon = {
                    Icon(
                        Icons.Default.DirectionsCar,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = RadarRed.copy(alpha = 0.25f),
                    selectedLabelColor = RadarRed,
                    selectedLeadingIconColor = RadarRed
                ),
                modifier = Modifier.testTag("tower_vehicle_toggle")
            )

            OutlinedButton(
                onClick = onSpawnTraffic,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier.testTag("tower_spawn_btn")
            ) {
                Text(s.towerSpawnTraffic, fontSize = 11.sp, color = RadarCyan, fontWeight = FontWeight.Bold)
            }

            IconButton(
                onClick = onReset,
                modifier = Modifier.size(36.dp).testTag("tower_reset_btn")
            ) {
                Icon(Icons.Default.Refresh, contentDescription = "Reset", tint = RadarTextGray, modifier = Modifier.size(18.dp))
            }
        }

        if (pointsMessage != null) {
            Spacer(modifier = Modifier.height(6.dp))
            Surface(
                color = RadarGreen.copy(alpha = 0.16f),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, RadarGreen.copy(alpha = 0.4f))
            ) {
                Text(
                    text = pointsMessage,
                    color = RadarGreen,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }

        if (state.runwayConflictWarning != null) {
            Spacer(modifier = Modifier.height(6.dp))
            Surface(
                color = RadarRed.copy(alpha = 0.22f),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, RadarRed)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.Warning, contentDescription = null, tint = RadarRed, modifier = Modifier.size(16.dp))
                    Text(
                        text = state.runwayConflictWarning,
                        color = RadarRed,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 1. UTAM Aerodrome Visual Canvas (Apron, TWYs A/B/C, RWY 17R/35L & 17L/35R, Final Approach)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(275.dp)
                    .testTag("tower_aerodrome_canvas"),
                color = Color(0xFF061019),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, RadarCyan.copy(alpha = 0.35f))
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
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
                                        if (dist < 48.0) {
                                            onSelectAircraft(hit.id)
                                        }
                                    }
                                }
                            }
                    ) {
                        drawUtamAerodrome(
                            state = state,
                            selectedId = state.selectedAircraftId,
                            textMeasurer = textMeasurer
                        )
                    }

                    // Legend overlay top-right
                    Surface(
                        color = AtcBackground.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.align(Alignment.TopEnd).padding(8.dp)
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)) {
                            Text("UTAM RWY 35L (3800m)", color = RadarCyan, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            Text("RWY 35R (2800m)", color = RadarTextGray, fontSize = 9.sp)
                            Text("TWR 122.200 • LOM MR", color = RadarAmber, fontSize = 9.sp)
                        }
                    }
                }
            }

            // 2. Traffic Strip Selector Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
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
                        color = if (isSelected) stripColor.copy(alpha = 0.22f) else AtcSurface,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(if (isSelected) 1.6.dp else 1.dp, stripColor.copy(alpha = if (isSelected) 1f else 0.35f))
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                Text(ac.callsign, color = RadarTextWhite, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                if (ac.isNordo) {
                                    Text("7600", color = RadarRed, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            Text(phaseShortLabel(ac.phase), color = stripColor, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            // 2.5 Tower Voice Command Bar (Push-to-Talk & Typed Clearance)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        if (isListening) {
                            voiceController.stopListening()
                        } else {
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) startTowerVoice()
                            else towerMicLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                    modifier = Modifier
                        .size(42.dp)
                        .background(
                            color = (if (isListening) RadarRed else RadarGreen).copy(alpha = 0.2f),
                            shape = RoundedCornerShape(10.dp)
                        )
                        .testTag("tower_voice_ptt_btn")
                ) {
                    Icon(
                        imageVector = if (isListening) Icons.Default.Stop else Icons.Default.Mic,
                        contentDescription = "Tower Voice Command",
                        tint = if (isListening) RadarRed else RadarGreen
                    )
                }
                OutlinedTextField(
                    value = towerVoiceInput,
                    onValueChange = { towerVoiceInput = it },
                    placeholder = {
                        Text(
                            text = s.towerVoiceHint,
                            fontSize = 10.5.sp,
                            color = RadarTextGray,
                            maxLines = 1
                        )
                    },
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
                        .size(42.dp)
                        .background(RadarCyan.copy(alpha = 0.18f), RoundedCornerShape(10.dp))
                        .testTag("tower_voice_send_btn")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send Tower Command", tint = RadarCyan, modifier = Modifier.size(18.dp))
                }
            }

            if (!towerVoiceStatus.isNullOrBlank() || !voiceError.isNullOrBlank()) {
                Surface(
                    color = (if (voiceError != null) RadarRed else RadarCyan).copy(alpha = 0.14f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = voiceError ?: towerVoiceStatus.orEmpty(),
                        color = if (voiceError != null) RadarRed else RadarCyan,
                        fontSize = 10.5.sp,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            // 3. Selected Aircraft Tower Clearance & Light Gun Deck
            if (selectedAircraft != null) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = AtcSurface),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, if (selectedAircraft.isNordo) RadarAmber else RadarCyan.copy(alpha = 0.4f))
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${selectedAircraft.callsign} (${selectedAircraft.aircraftType}) • SQ ${selectedAircraft.squawk}",
                                    color = if (selectedAircraft.isNordo) RadarAmber else RadarCyan,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                                Text(
                                    text = "${selectedAircraft.standOrRoute} • ${phaseShortLabel(selectedAircraft.phase)}",
                                    color = RadarTextGray,
                                    fontSize = 11.sp
                                )
                            }
                            IconButton(
                                onClick = {
                                    if (isSpeaking) voiceController.stopSpeaking()
                                    else voiceController.speak(selectedAircraft.lastReadback)
                                },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                    contentDescription = s.listenPilot,
                                    tint = RadarCyan
                                )
                            }
                        }

                        Surface(color = RadarDarkBg, shape = RoundedCornerShape(8.dp)) {
                            Text(
                                text = selectedAircraft.lastReadback,
                                color = RadarTextWhite,
                                fontSize = 11.5.sp,
                                modifier = Modifier.fillMaxWidth().padding(9.dp)
                            )
                        }

                        // Radio Clearances Row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            when (selectedAircraft.phase) {
                                TowerFlightPhase.AT_APRON -> {
                                    TowerActionButton("Taxi HP 35L", RadarCyan) {
                                        onIssueAction(selectedAircraft.id, TowerActionType.APPROVE_TAXI)
                                    }
                                }
                                TowerFlightPhase.TAXI_OUT -> {
                                    TowerActionButton("Hold Short 35L", RadarAmber) {
                                        onIssueAction(selectedAircraft.id, TowerActionType.HOLD_SHORT)
                                    }
                                }
                                TowerFlightPhase.HOLD_SHORT_35L -> {
                                    TowerActionButton("Line Up & Wait", RadarAmber) {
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
                                TowerFlightPhase.VACATED_TAXI_IN -> {
                                    TowerActionButton("Taxi to Apron Stand 4", RadarCyan) {
                                        onIssueAction(selectedAircraft.id, TowerActionType.TAXI_TO_APRON)
                                    }
                                }
                                else -> {
                                    Text(
                                        text = "Active maneuver in progress...",
                                        color = RadarTextGray,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }

                        // Tower Light Gun Bar (Especially for NORDO 7600!)
                        HorizontalDivider(color = RadarCyan.copy(alpha = 0.14f))
                        Text(
                            text = s.towerLightGunLabel,
                            color = RadarAmber,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            LightGunChip("Steady Green", Color(0xFF00E676)) {
                                onSendLightGun(selectedAircraft.id, "steady_green")
                            }
                            LightGunChip("Flash Green", Color(0xFF00E676)) {
                                onSendLightGun(selectedAircraft.id, "flashing_green")
                            }
                            LightGunChip("Steady Red", Color(0xFFFF5252)) {
                                onSendLightGun(selectedAircraft.id, "steady_red")
                            }
                            LightGunChip("Flash Red", Color(0xFFFF5252)) {
                                onSendLightGun(selectedAircraft.id, "flashing_red")
                            }
                        }
                    }
                }
            }

            // 4. Live Tower R/T Log
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = AtcSurface),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, RadarCyan.copy(alpha = 0.25f))
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = s.towerRadioLogTitle,
                        color = RadarCyan,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                    state.logs.take(6).forEach { entry ->
                        val logColor = when {
                            entry.isAlert -> RadarRed
                            entry.speaker == "TWR" -> RadarCyan
                            entry.speaker == "SYS" -> RadarAmber
                            else -> RadarGreen
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "[${entry.speaker}]",
                                color = logColor,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            )
                            Text(
                                text = entry.message,
                                color = if (entry.isAlert) RadarRed else RadarTextWhite,
                                fontSize = 11.sp,
                                lineHeight = 14.sp,
                                modifier = Modifier.weight(1f)
                            )
                        }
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
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
        shape = RoundedCornerShape(10.dp)
    ) {
        Text(label, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun LightGunChip(label: String, color: Color, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .clickable(onClick = onClick)
            .testTag("lightgun_${label.lowercase().replace(' ', '_')}"),
        color = color.copy(alpha = 0.14f),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, color.copy(alpha = 0.65f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
            Text(label, color = color, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun TowerStatChip(label: String, value: String, color: Color) {
    Surface(
        color = AtcSurface,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, color.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(label, color = RadarTextGray, fontSize = 10.sp)
            Text(value, color = color, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
    }
}

private fun phaseShortLabel(phase: TowerFlightPhase): String = when (phase) {
    TowerFlightPhase.AT_APRON -> "AT APRON"
    TowerFlightPhase.TAXI_OUT -> "TAXI TWY A"
    TowerFlightPhase.HOLD_SHORT_35L -> "HOLD SHORT 35L"
    TowerFlightPhase.LINE_UP -> "LINE UP 35L"
    TowerFlightPhase.TAKEOFF_ROLL -> "TAKEOFF ROLL"
    TowerFlightPhase.AIRBORNE_DEPARTED -> "AIRBORNE"
    TowerFlightPhase.FINAL_APPROACH -> "FINAL 35L"
    TowerFlightPhase.LANDING_ROLL -> "LANDING ROLL"
    TowerFlightPhase.VACATED_TAXI_IN -> "VACATED TWY C"
    TowerFlightPhase.PARKED -> "PARKED"
    TowerFlightPhase.GO_AROUND -> "GO AROUND"
}

private fun aircraftCanvasOffset(ac: TowerAircraft, w: Float, h: Float): Offset {
    val rwy35LX = w * 0.50f
    val apronX = w * 0.16f
    val rwyTopY = h * 0.16f
    val rwyBottomY = h * 0.68f
    val holdShortX = rwy35LX - w * 0.085f

    return when (ac.phase) {
        TowerFlightPhase.AT_APRON -> Offset(apronX, h * 0.56f)
        TowerFlightPhase.TAXI_OUT -> {
            val x = apronX + (holdShortX - apronX) * ac.progress
            Offset(x, h * 0.62f)
        }
        TowerFlightPhase.HOLD_SHORT_35L -> Offset(holdShortX, h * 0.62f)
        TowerFlightPhase.LINE_UP -> Offset(rwy35LX, h * 0.62f)
        TowerFlightPhase.TAKEOFF_ROLL -> {
            val y = (h * 0.62f) - ((h * 0.62f - rwyTopY) * ac.progress)
            Offset(rwy35LX, y)
        }
        TowerFlightPhase.AIRBORNE_DEPARTED -> {
            val y = rwyTopY - (h * 0.14f * ac.progress)
            Offset(rwy35LX - w * 0.04f * ac.progress, y)
        }
        TowerFlightPhase.FINAL_APPROACH -> {
            val startY = h * 0.96f
            val y = startY - (startY - rwyBottomY) * ac.progress
            Offset(rwy35LX, y)
        }
        TowerFlightPhase.LANDING_ROLL -> {
            val y = rwyBottomY - (rwyBottomY - h * 0.30f) * ac.progress
            Offset(rwy35LX, y)
        }
        TowerFlightPhase.VACATED_TAXI_IN -> {
            val x = rwy35LX - (rwy35LX - apronX) * ac.progress
            Offset(x, h * 0.30f)
        }
        TowerFlightPhase.PARKED -> Offset(apronX, h * 0.30f)
        TowerFlightPhase.GO_AROUND -> {
            val y = rwyBottomY - (h * 0.55f * ac.progress)
            val x = rwy35LX - (w * 0.18f * ac.progress)
            Offset(x, y)
        }
    }
}

private fun DrawScope.drawUtamAerodrome(
    state: TowerSimState,
    selectedId: String?,
    textMeasurer: TextMeasurer
) {
    val w = size.width
    val h = size.height
    val rwy35LX = w * 0.50f
    val rwy35RX = w * 0.72f
    val rwyTopY = h * 0.16f
    val rwyBottomY = h * 0.68f
    val apronX = w * 0.16f

    // 1. Apron Pad (West side)
    drawRect(
        color = Color(0xFF1A2A3B),
        topLeft = Offset(apronX - 28.dp.toPx(), h * 0.24f),
        size = Size(56.dp.toPx(), h * 0.42f)
    )
    drawText(
        textMeasurer = textMeasurer,
        text = "APRON",
        topLeft = Offset(apronX - 18.dp.toPx(), h * 0.43f),
        style = TextStyle(color = RadarTextGray, fontSize = 9.sp, fontWeight = FontWeight.Bold)
    )

    // 2. Taxiways A (South Departure) and C (North Arrival Exit) and B (Mid)
    val twyColor = Color(0xFF28425B)
    drawLine(twyColor, Offset(apronX, h * 0.62f), Offset(rwy35LX, h * 0.62f), strokeWidth = 10.dp.toPx())
    drawLine(twyColor, Offset(apronX, h * 0.30f), Offset(rwy35LX, h * 0.30f), strokeWidth = 10.dp.toPx())
    drawLine(twyColor, Offset(apronX, h * 0.46f), Offset(rwy35LX, h * 0.46f), strokeWidth = 8.dp.toPx())

    // Hold short yellow line at TWY A
    drawLine(
        color = RadarAmber,
        start = Offset(rwy35LX - w * 0.08f, h * 0.59f),
        end = Offset(rwy35LX - w * 0.08f, h * 0.65f),
        strokeWidth = 2.dp.toPx()
    )
    drawText(
        textMeasurer = textMeasurer,
        text = "TWY A",
        topLeft = Offset(w * 0.26f, h * 0.64f),
        style = TextStyle(color = RadarAmber, fontSize = 8.sp)
    )
    drawText(
        textMeasurer = textMeasurer,
        text = "TWY C",
        topLeft = Offset(w * 0.26f, h * 0.24f),
        style = TextStyle(color = RadarCyan, fontSize = 8.sp)
    )

    // 3. Parallel Runway 17L/35R (2,800m - East)
    drawRect(
        color = Color(0xFF222B35),
        topLeft = Offset(rwy35RX - 8.dp.toPx(), h * 0.22f),
        size = Size(16.dp.toPx(), h * 0.42f)
    )
    drawText(
        textMeasurer = textMeasurer,
        text = "35R",
        topLeft = Offset(rwy35RX - 9.dp.toPx(), h * 0.65f),
        style = TextStyle(color = RadarTextGray, fontSize = 8.sp, fontWeight = FontWeight.Bold)
    )

    // 4. Primary Runway 17R/35L (3,800m - Center)
    val rwyColor = if (state.runwayConflictWarning != null || state.vehicleOnRunway) {
        Color(0xFF42222A)
    } else {
        Color(0xFF2B3745)
    }
    drawRect(
        color = rwyColor,
        topLeft = Offset(rwy35LX - 12.dp.toPx(), rwyTopY),
        size = Size(24.dp.toPx(), rwyBottomY - rwyTopY)
    )
    // Centerline dashed markings
    drawLine(
        color = Color.White.copy(alpha = 0.65f),
        start = Offset(rwy35LX, rwyTopY + 8.dp.toPx()),
        end = Offset(rwy35LX, rwyBottomY - 8.dp.toPx()),
        strokeWidth = 1.6.dp.toPx(),
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
    )
    drawText(
        textMeasurer = textMeasurer,
        text = "35L",
        topLeft = Offset(rwy35LX - 10.dp.toPx(), rwyBottomY + 2.dp.toPx()),
        style = TextStyle(color = RadarGreen, fontSize = 10.sp, fontWeight = FontWeight.Bold)
    )
    drawText(
        textMeasurer = textMeasurer,
        text = "17R",
        topLeft = Offset(rwy35LX - 10.dp.toPx(), rwyTopY - 14.dp.toPx()),
        style = TextStyle(color = RadarTextGray, fontSize = 9.sp, fontWeight = FontWeight.Bold)
    )

    // 5. ILS RWY 35L Extended Approach Centerline & MR LOM
    drawLine(
        color = RadarGreen.copy(alpha = 0.45f),
        start = Offset(rwy35LX, rwyBottomY),
        end = Offset(rwy35LX, h * 0.98f),
        strokeWidth = 1.5.dp.toPx(),
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
    )
    drawCircle(
        color = RadarAmber,
        radius = 4.dp.toPx(),
        center = Offset(rwy35LX + 10.dp.toPx(), h * 0.85f)
    )
    drawText(
        textMeasurer = textMeasurer,
        text = "MR 439",
        topLeft = Offset(rwy35LX + 16.dp.toPx(), h * 0.82f),
        style = TextStyle(color = RadarAmber, fontSize = 8.sp, fontWeight = FontWeight.Bold)
    )

    // 6. Control Tower Icon
    drawCircle(
        color = RadarCyan,
        radius = 6.dp.toPx(),
        center = Offset(w * 0.34f, h * 0.46f)
    )
    drawText(
        textMeasurer = textMeasurer,
        text = "TWR",
        topLeft = Offset(w * 0.34f - 10.dp.toPx(), h * 0.49f),
        style = TextStyle(color = RadarCyan, fontSize = 8.sp, fontWeight = FontWeight.Bold)
    )

    // 7. Runway Vehicle (if on runway)
    if (state.vehicleOnRunway) {
        val vehPos = Offset(rwy35LX, h * 0.44f)
        drawRect(
            color = RadarRed,
            topLeft = Offset(vehPos.x - 6.dp.toPx(), vehPos.y - 6.dp.toPx()),
            size = Size(12.dp.toPx(), 12.dp.toPx())
        )
        drawText(
            textMeasurer = textMeasurer,
            text = "CAR-01",
            topLeft = Offset(vehPos.x + 12.dp.toPx(), vehPos.y - 6.dp.toPx()),
            style = TextStyle(color = RadarRed, fontSize = 9.sp, fontWeight = FontWeight.Bold)
        )
    }

    // 8. Aircraft Symbols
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
            drawCircle(
                color = color.copy(alpha = 0.25f),
                radius = 15.dp.toPx(),
                center = pt
            )
        }
        drawCircle(
            color = color,
            radius = 5.5.dp.toPx(),
            center = pt
        )
        drawText(
            textMeasurer = textMeasurer,
            text = if (ac.isNordo) "${ac.callsign} [7600]" else ac.callsign,
            topLeft = Offset(pt.x + 9.dp.toPx(), pt.y - 8.dp.toPx()),
            style = TextStyle(color = color, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
        )
    }
}
