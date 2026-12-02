package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.data.UtamTrainingRepository
import com.example.i18n.LocalAppStrings
import com.example.model.Aircraft
import com.example.model.UtamChartType
import com.example.ui.theme.*
import com.example.voice.AtcVoiceController
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RadarScreen(
    aircraftList: List<Aircraft>,
    selectedId: String?,
    isSimulationRunning: Boolean,
    voiceFeedback: String?,
    onSelectAircraft: (String?) -> Unit,
    onToggleSimulation: () -> Unit,
    onResetTraffic: () -> Unit,
    onUpdateCommand: (Int, Int, Int) -> Unit,
    onDirectToPoint: (Float, Float, String?, Int?) -> Unit,
    onToggleEmergency: (String) -> Unit,
    onVoiceCommand: (String) -> String,
    onActivateAshgabatScenario: () -> Unit,
    onBack: () -> Unit
) {
    val s = LocalAppStrings.current
    val context = LocalContext.current
    val voiceController = remember { AtcVoiceController(context) }
    val isListening by voiceController.isListening.collectAsState()
    val voiceErr by voiceController.voiceError.collectAsState()
    var voiceCmdInput by remember { mutableStateOf("") }

    DisposableEffect(Unit) {
        onDispose { voiceController.release() }
    }

    val startVoiceCapture: () -> Unit = {
        voiceController.startListening(
            onPartialResult = { partial -> voiceCmdInput = partial },
            onFinalResult = { spoken ->
                voiceCmdInput = spoken
                val readback = onVoiceCommand(spoken)
                voiceController.speak(readback)
            }
        )
    }

    val micPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startVoiceCapture()
    }

    val selectedAircraft = aircraftList.find { it.id == selectedId }
    val conflictCount = aircraftList.count { it.isConflict }
    val waypoints = UtamTrainingRepository.utamWaypoints
    val navaids = UtamTrainingRepository.utamNavaids
    val charts = UtamTrainingRepository.utamCharts
    val textMeasurer = rememberTextMeasurer()

    var showSidLayer by remember { mutableStateOf(true) }
    var showStarLayer by remember { mutableStateOf(true) }
    var showApproachLayer by remember { mutableStateOf(true) }
    var show2dRunwayOverlay by remember { mutableStateOf(false) }
    var stopBarsActive by remember { mutableStateOf(true) }
    var showChartsSheet by remember { mutableStateOf(false) }
    var selectedChartTab by remember { mutableStateOf(UtamChartType.APPROACH) }

    val waypointMap = remember(waypoints) { waypoints.associateBy { it.code } }
    val mrNavaid = remember(navaids) { navaids.firstOrNull { it.ident == "MR" } }

    val infiniteTransition = rememberInfiniteTransition(label = "radarSweep")
    val sweepAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sweepAngle"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AtcBackground)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 14.dp, vertical = 8.dp)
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
                        text = s.radarTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = RadarCyan,
                        maxLines = 1
                    )
                    Text(
                        text = s.radarSubtitle,
                        color = RadarTextGray,
                        fontSize = 11.sp,
                        maxLines = 1
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onResetTraffic,
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("reset_radar_btn")
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = "Reset Traffic", tint = RadarTextGray)
                }
                Button(
                    onClick = onToggleSimulation,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isSimulationRunning) RadarRed.copy(alpha = 0.2f) else RadarGreen.copy(alpha = 0.2f)
                    ),
                    border = BorderStroke(1.dp, if (isSimulationRunning) RadarRed else RadarGreen),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                    modifier = Modifier.height(40.dp).testTag("toggle_sim_btn")
                ) {
                    Icon(
                        imageVector = if (isSimulationRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = "Toggle Simulation",
                        tint = if (isSimulationRunning) RadarRed else RadarGreen,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (isSimulationRunning) s.pauseSim else s.startSim,
                        color = if (isSimulationRunning) RadarRed else RadarGreen,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                }
            }
        }

        // Chart Layer Toggles + AIP Charts Plate Button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RadarLayerChip("SID (DEP)", showSidLayer, RadarCyan) { showSidLayer = !showSidLayer }
            RadarLayerChip("STAR (ARR)", showStarLayer, RadarAmber) { showStarLayer = !showStarLayer }
            RadarLayerChip("APP (ILS/MR)", showApproachLayer, RadarGreen) { showApproachLayer = !showApproachLayer }
            RadarLayerChip(s.radar2dRwyLabel, show2dRunwayOverlay, RadarAmber) {
                show2dRunwayOverlay = !show2dRunwayOverlay
            }
            OutlinedButton(
                onClick = onActivateAshgabatScenario,
                contentPadding = PaddingValues(horizontal = 9.dp, vertical = 2.dp),
                border = BorderStroke(1.dp, RadarGreen),
                modifier = Modifier.height(32.dp).testTag("utaa_fl110_preset_btn")
            ) {
                Text("UTAA FL110 → 35L", color = RadarGreen, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
            }
            OutlinedButton(
                onClick = { showChartsSheet = true },
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                border = BorderStroke(1.dp, RadarPurple),
                modifier = Modifier.height(32.dp).testTag("open_utam_charts_btn")
            ) {
                Icon(Icons.Default.Map, contentDescription = null, tint = RadarPurple, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(s.chartsBtn, color = RadarPurple, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }

        if (conflictCount > 0) {
            Spacer(modifier = Modifier.height(6.dp))
            Surface(
                color = RadarRed.copy(alpha = 0.2f),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, RadarRed),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Default.Warning, contentDescription = null, tint = RadarRed, modifier = Modifier.size(15.dp))
                    Text(
                        text = "${s.stcaWarningPrefix} $conflictCount (<5 NM & <1000 ft)",
                        color = RadarTextWhite,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // UTAM Radar Scope Canvas (40 NM TMA Radius)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(16.dp))
                .background(RadarDarkBg, RoundedCornerShape(16.dp))
                .border(1.dp, RadarCyan.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
        ) {
            Canvas(modifier = Modifier.fillMaxSize().testTag("utam_radar_canvas")) {
                val width = size.width
                val height = size.height
                val center = Offset(width / 2f, height / 2f)
                val radius = minOf(width, height) * 0.45f

                fun toScope(nx: Float, ny: Float): Offset = Offset(
                    center.x + (nx - 50f) * (radius / 50f),
                    center.y + (ny - 50f) * (radius / 50f)
                )

                // Range rings (10, 20, 30, 40 NM)
                listOf(1f, 0.75f, 0.5f, 0.25f).forEachIndexed { idx, frac ->
                    drawCircle(
                        color = RadarGreen.copy(alpha = 0.14f),
                        radius = radius * frac,
                        center = center,
                        style = Stroke(1.dp.toPx())
                    )
                    val nm = (40 * frac).toInt()
                    val ringLbl = textMeasurer.measure("${nm}NM", TextStyle(color = RadarGreen.copy(alpha = 0.45f), fontSize = 8.sp))
                    drawText(ringLbl, topLeft = Offset(center.x + 3.dp.toPx(), center.y - radius * frac + 2.dp.toPx()))
                }

                // Crosshairs
                drawLine(color = RadarGreen.copy(alpha = 0.12f), start = Offset(center.x, center.y - radius), end = Offset(center.x, center.y + radius), strokeWidth = 1f)
                drawLine(color = RadarGreen.copy(alpha = 0.12f), start = Offset(center.x - radius, center.y), end = Offset(center.x + radius, center.y), strokeWidth = 1f)

                val dashEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)

                // 1. SID Layer (Departures - Cyan Dashed)
                if (showSidLayer) {
                    charts.filter { it.type == UtamChartType.DEPARTURE }.forEach { proc ->
                        var prev = center
                        proc.waypoints.forEach { code ->
                            val wp = waypointMap[code]
                            if (wp != null) {
                                val nextPt = toScope(wp.x, wp.y)
                                drawLine(
                                    color = RadarCyan.copy(alpha = 0.35f),
                                    start = prev,
                                    end = nextPt,
                                    strokeWidth = 1.3.dp.toPx(),
                                    pathEffect = dashEffect
                                )
                                prev = nextPt
                            }
                        }
                    }
                }

                // 2. STAR Layer (Arrivals - Amber Dashed)
                if (showStarLayer) {
                    val mrPt = mrNavaid?.let { toScope(it.x, it.y) } ?: center
                    charts.filter { it.type == UtamChartType.ARRIVAL }.forEach { proc ->
                        var prev: Offset? = null
                        proc.waypoints.forEach { code ->
                            val pt = if (code == "MR") mrPt else waypointMap[code]?.let { toScope(it.x, it.y) }
                            if (pt != null) {
                                prev?.let { prevOffset ->
                                    drawLine(
                                        color = RadarAmber.copy(alpha = 0.42f),
                                        start = prevOffset,
                                        end = pt,
                                        strokeWidth = 1.5.dp.toPx(),
                                        pathEffect = dashEffect
                                    )
                                }
                                prev = pt
                            }
                        }
                    }
                }

                // 3. Approach Layer (ILS RWY 35L Feather, FAF 8NM, MR LOM 439 kHz, Missed Approach)
                if (showApproachLayer) {
                    // Course 350° (approach from SSE = 170° tail extending 14 NM south)
                    val tailRad = Math.toRadians((170f - 90f).toDouble())
                    val locLen = radius * (14f / 40f)
                    val locEnd = Offset(
                        center.x + (cos(tailRad) * locLen).toFloat(),
                        center.y + (sin(tailRad) * locLen).toFloat()
                    )
                    // ILS localizer centerline
                    drawLine(
                        color = RadarGreen.copy(alpha = 0.75f),
                        start = center,
                        end = locEnd,
                        strokeWidth = 1.8.dp.toPx()
                    )
                    // Localizer cone feather
                    val featherLeft = Path().apply {
                        moveTo(center.x, center.y)
                        lineTo(locEnd.x - 9.dp.toPx(), locEnd.y + 3.dp.toPx())
                        lineTo(locEnd.x + 9.dp.toPx(), locEnd.y - 2.dp.toPx())
                        close()
                    }
                    drawPath(featherLeft, color = RadarGreen.copy(alpha = 0.14f))

                    // Missed Approach dashed leg (heading 350° north 10 NM)
                    val missRad = Math.toRadians((350f - 90f).toDouble())
                    val missLen = radius * (10f / 40f)
                    drawLine(
                        color = RadarRed.copy(alpha = 0.5f),
                        start = center,
                        end = Offset(center.x + (cos(missRad) * missLen).toFloat(), center.y + (sin(missRad) * missLen).toFloat()),
                        strokeWidth = 1.2.dp.toPx(),
                        pathEffect = dashEffect
                    )

                    // MR LOM / NDB (439.0 kHz) Triangle & Label
                    if (mrNavaid != null) {
                        val mrPt = toScope(mrNavaid.x, mrNavaid.y)
                        drawCircle(color = RadarGreen, radius = 3.5.dp.toPx(), center = mrPt, style = Stroke(1.5.dp.toPx()))
                        val mrLbl = textMeasurer.measure("MR 439", TextStyle(color = RadarGreen, fontSize = 8.sp, fontWeight = FontWeight.Bold))
                        drawText(mrLbl, topLeft = Offset(mrPt.x + 5.dp.toPx(), mrPt.y + 2.dp.toPx()))
                    }
                }

                // Sweeping radar beam when running
                if (isSimulationRunning) {
                    val beamRad = Math.toRadians((sweepAngle - 90f).toDouble())
                    drawLine(
                        color = RadarGreen.copy(alpha = 0.32f),
                        start = center,
                        end = Offset(
                            center.x + (cos(beamRad) * radius).toFloat(),
                            center.y + (sin(beamRad) * radius).toFloat()
                        ),
                        strokeWidth = 2.dp.toPx()
                    )
                }

                // UTAM Parallel Runways 17R/35L & 17L/35R at center (170°/350°)
                val rwyRad = Math.toRadians((170f - 90f).toDouble())
                val dx = (cos(rwyRad) * 14.dp.toPx()).toFloat()
                val dy = (sin(rwyRad) * 14.dp.toPx()).toFloat()
                drawLine(
                    color = RadarCyan,
                    start = Offset(center.x - dx - 3.dp.toPx(), center.y - dy),
                    end = Offset(center.x + dx - 3.dp.toPx(), center.y + dy),
                    strokeWidth = 2.5.dp.toPx()
                )
                drawLine(
                    color = RadarCyan.copy(alpha = 0.65f),
                    start = Offset(center.x - dx + 3.dp.toPx(), center.y - dy),
                    end = Offset(center.x + dx + 3.dp.toPx(), center.y + dy),
                    strokeWidth = 2.dp.toPx()
                )

                val utamLabel = textMeasurer.measure(
                    "UTAM",
                    style = TextStyle(color = RadarCyan.copy(alpha = 0.85f), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                )
                drawText(utamLabel, topLeft = Offset(center.x + 7.dp.toPx(), center.y - 10.dp.toPx()))

                // UTAM 13 Terminal Waypoints
                waypoints.forEach { wp ->
                    val pt = toScope(wp.x, wp.y)
                    val wpColor = if ("STAR" in wp.role && showStarLayer) RadarAmber else RadarCyan
                    drawCircle(color = wpColor.copy(alpha = 0.78f), radius = 2.8.dp.toPx(), center = pt)
                    val wpLabel = textMeasurer.measure(
                        wp.code,
                        style = TextStyle(color = wpColor.copy(alpha = 0.82f), fontSize = 8.sp, fontWeight = FontWeight.SemiBold)
                    )
                    val lx = (pt.x + 4.dp.toPx()).coerceAtMost(width - wpLabel.size.width - 2f)
                    val ly = (pt.y - 5.dp.toPx()).coerceIn(2f, height - wpLabel.size.height - 2f)
                    drawText(wpLabel, topLeft = Offset(lx, ly))
                }

                // Aircraft Blips + Heading Leader + Data Blocks
                aircraftList.forEach { ac ->
                    val acPt = toScope(ac.x, ac.y)
                    val blipColor = when {
                        ac.isConflict -> RadarRed
                        ac.isEmergency -> RadarAmber
                        ac.id == selectedId -> RadarCyan
                        else -> RadarGreen
                    }

                    val headRad = Math.toRadians((ac.heading - 90).toDouble())
                    val leaderLen = 18.dp.toPx()
                    drawLine(
                        color = blipColor,
                        start = acPt,
                        end = Offset(acPt.x + (cos(headRad) * leaderLen).toFloat(), acPt.y + (sin(headRad) * leaderLen).toFloat()),
                        strokeWidth = 1.5.dp.toPx()
                    )

                    drawCircle(color = blipColor, radius = 4.5.dp.toPx(), center = acPt)
                    if (ac.isConflict || ac.isEmergency || ac.id == selectedId) {
                        drawCircle(color = blipColor.copy(alpha = 0.45f), radius = 10.dp.toPx(), center = acPt, style = Stroke(1.5.dp.toPx()))
                    }

                    val blockText = "${ac.callsign} ${ac.procedure}\nFL${ac.altitude} ${ac.speed}kt"
                    val measured = textMeasurer.measure(
                        blockText,
                        style = TextStyle(color = blipColor, fontSize = 8.5.sp, fontWeight = FontWeight.Bold)
                    )
                    val tx = (acPt.x + 8.dp.toPx()).coerceAtMost(width - measured.size.width - 4f)
                    val ty = (acPt.y - 12.dp.toPx()).coerceIn(4f, height - measured.size.height - 4f)
                    drawText(measured, topLeft = Offset(tx, ty))
                }
            }

            if (!show2dRunwayOverlay) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                        .clickable { show2dRunwayOverlay = true }
                        .testTag("open_2d_rwy_overlay_btn"),
                    color = AtcSurface.copy(alpha = 0.88f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, RadarAmber.copy(alpha = 0.65f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AddRoad,
                            contentDescription = s.radar2dRwyLabel,
                            tint = RadarAmber,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = s.radar2dRwyLabel,
                            color = RadarAmber,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            } else {
                Utam2dRunwayVisualizerOverlay(
                    stopBarsActive = stopBarsActive,
                    onToggleStopBars = { stopBarsActive = !stopBarsActive },
                    onClose = { show2dRunwayOverlay = false }
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Aircraft selector strip
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(aircraftList) { ac ->
                val isSelected = ac.id == selectedId
                val cardColor = if (isSelected) AtcPrimary.copy(alpha = 0.2f) else AtcSurface
                val borderColor = when {
                    ac.isConflict -> RadarRed
                    ac.isEmergency -> RadarAmber
                    isSelected -> RadarCyan
                    else -> RadarCyan.copy(alpha = 0.25f)
                }

                Surface(
                    modifier = Modifier
                        .clickable { onSelectAircraft(ac.id) }
                        .testTag("aircraft_${ac.callsign}"),
                    color = cardColor,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, borderColor)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(text = ac.callsign, color = RadarTextWhite, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            Text(text = ac.aircraftType, color = RadarTextGray, fontSize = 10.sp)
                            if (ac.isEmergency) {
                                Surface(color = RadarRed, shape = RoundedCornerShape(4.dp)) {
                                    Text(text = "7700", color = Color.White, fontSize = 9.sp, modifier = Modifier.padding(horizontal = 4.dp))
                                }
                            }
                        }
                        Text(text = "FL${ac.altitude} • ${ac.heading}° • ${ac.procedure}", color = RadarTextGray, fontSize = 10.sp)
                    }
                }
            }
        }

        // Voice Radar Vectoring & ILS Command Bar
        Spacer(modifier = Modifier.height(6.dp))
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
                        val hasPerm = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.RECORD_AUDIO
                        ) == PackageManager.PERMISSION_GRANTED
                        if (hasPerm) startVoiceCapture()
                        else micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                },
                modifier = Modifier
                    .size(42.dp)
                    .background(
                        color = (if (isListening) RadarRed else RadarGreen).copy(alpha = 0.2f),
                        shape = RoundedCornerShape(10.dp)
                    )
                    .testTag("radar_voice_ptt_btn")
            ) {
                Icon(
                    imageVector = if (isListening) Icons.Default.Stop else Icons.Default.Mic,
                    contentDescription = "Radar Voice Command",
                    tint = if (isListening) RadarRed else RadarGreen
                )
            }
            OutlinedTextField(
                value = voiceCmdInput,
                onValueChange = { voiceCmdInput = it },
                placeholder = {
                    Text(
                        text = s.radarVoiceHint,
                        fontSize = 10.5.sp,
                        color = RadarTextGray,
                        maxLines = 1
                    )
                },
                singleLine = true,
                textStyle = MaterialTheme.typography.labelSmall.copy(color = RadarTextWhite),
                modifier = Modifier.weight(1f).testTag("radar_voice_input")
            )
            IconButton(
                onClick = {
                    if (voiceCmdInput.isNotBlank()) {
                        val rb = onVoiceCommand(voiceCmdInput)
                        voiceController.speak(rb)
                    }
                },
                modifier = Modifier
                    .size(42.dp)
                    .background(RadarCyan.copy(alpha = 0.18f), RoundedCornerShape(10.dp))
                    .testTag("radar_voice_send_btn")
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send Radar Command", tint = RadarCyan, modifier = Modifier.size(18.dp))
            }
        }

        if (!voiceFeedback.isNullOrBlank() || !voiceErr.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Surface(
                color = (if (voiceErr != null) RadarRed else RadarGreen).copy(alpha = 0.14f),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, (if (voiceErr != null) RadarRed else RadarGreen).copy(alpha = 0.4f))
            ) {
                Text(
                    text = voiceErr ?: voiceFeedback.orEmpty(),
                    color = if (voiceErr != null) RadarRed else RadarGreen,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        // Vectoring Control Panel + Direct-To UTAM Fix / ILS Intercept
        if (selectedAircraft != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = AtcSurface),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, RadarCyan.copy(alpha = 0.45f))
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "${selectedAircraft.callsign} (${selectedAircraft.origin}→${selectedAircraft.destination}) • ${selectedAircraft.procedure}",
                                color = RadarCyan,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                            Text(
                                text = "${s.assignedLabel} HDG ${selectedAircraft.assignedHeading}° | FL${selectedAircraft.assignedAltitude} | ${selectedAircraft.assignedSpeed} kt",
                                style = MaterialTheme.typography.labelSmall,
                                color = RadarGreen
                            )
                        }
                        TextButton(
                            onClick = { onToggleEmergency(selectedAircraft.id) },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = if (selectedAircraft.isEmergency) "CLR 7700" else "7700",
                                color = RadarAmber,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        VectorBtn("HDG -20°", Modifier.weight(1f)) {
                            onUpdateCommand(selectedAircraft.assignedHeading - 20, selectedAircraft.assignedAltitude, selectedAircraft.assignedSpeed)
                        }
                        VectorBtn("HDG +20°", Modifier.weight(1f)) {
                            onUpdateCommand(selectedAircraft.assignedHeading + 20, selectedAircraft.assignedAltitude, selectedAircraft.assignedSpeed)
                        }
                        VectorBtn("DESC -20", Modifier.weight(1f)) {
                            onUpdateCommand(selectedAircraft.assignedHeading, selectedAircraft.assignedAltitude - 20, selectedAircraft.assignedSpeed)
                        }
                        VectorBtn("CLIMB +20", Modifier.weight(1f)) {
                            onUpdateCommand(selectedAircraft.assignedHeading, selectedAircraft.assignedAltitude + 20, selectedAircraft.assignedSpeed)
                        }
                        VectorBtn("SPD -20", Modifier.weight(1f)) {
                            onUpdateCommand(selectedAircraft.assignedHeading, selectedAircraft.assignedAltitude, selectedAircraft.assignedSpeed - 20)
                        }
                        VectorBtn("SPD +20", Modifier.weight(1f)) {
                            onUpdateCommand(selectedAircraft.assignedHeading, selectedAircraft.assignedAltitude, selectedAircraft.assignedSpeed + 20)
                        }
                    }

                    // Direct-To UTAM Fix / ILS 35L shortcuts
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(s.directToLabel, color = RadarTextGray, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        DirectFixChip("ILS 35L", RadarGreen) {
                            onDirectToPoint(50.3f, 62f, "ILS RWY 35L", 40)
                        }
                        if (mrNavaid != null) {
                            DirectFixChip("MR (439)", RadarGreen) {
                                onDirectToPoint(mrNavaid.x, mrNavaid.y, "NDB MR 35L", 40)
                            }
                        }
                        listOf("TELMI", "ARKEK", "LUNEB", "BASVO", "EKDIN").forEach { code ->
                            waypointMap[code]?.let { wp ->
                                DirectFixChip(code, RadarCyan) {
                                    onDirectToPoint(wp.x, wp.y, "DCT $code", null)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // UTAM Terminal Charts Bottom Sheet (RADAR / APPROACH / ARRIVALS / DEPARTURES)
    if (showChartsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showChartsSheet = false },
            containerColor = AtcSurface,
            contentColor = RadarTextWhite
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = s.chartSheetTitle,
                        color = RadarCyan,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    TextButton(onClick = { showChartsSheet = false }) {
                        Text(s.closeBtn, color = RadarAmber, fontWeight = FontWeight.Bold)
                    }
                }

                // Chart Category Tabs
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    UtamChartType.entries.forEach { chartType ->
                        val isSel = selectedChartTab == chartType
                        val tabLabel = when (chartType) {
                            UtamChartType.RADAR -> "RADAR"
                            UtamChartType.APPROACH -> "APP (ILS)"
                            UtamChartType.ARRIVAL -> "STAR (ARR)"
                            UtamChartType.DEPARTURE -> "SID (DEP)"
                        }
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(36.dp)
                                .clickable { selectedChartTab = chartType }
                                .testTag("chart_tab_${chartType.name.lowercase()}"),
                            color = if (isSel) RadarPurple.copy(alpha = 0.24f) else RadarDarkBg,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, if (isSel) RadarPurple else RadarCyan.copy(alpha = 0.2f))
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = tabLabel,
                                    color = if (isSel) RadarPurple else RadarTextGray,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(charts.filter { it.type == selectedChartTab }) { proc ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = RadarDarkBg),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, RadarCyan.copy(alpha = 0.3f))
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(proc.name, color = RadarCyan, fontWeight = FontWeight.Bold, fontSize = 13.sp, modifier = Modifier.weight(1f))
                                    Text("RWY ${proc.runway}", color = RadarGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                                Text(proc.altitudeConstraint, color = RadarAmber, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                Text(proc.description, color = RadarTextGray, fontSize = 11.sp, lineHeight = 16.sp)
                                if (proc.waypoints.isNotEmpty()) {
                                    Text(
                                        text = "Fixes: ${proc.waypoints.joinToString(" → ")}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = RadarTextWhite
                                    )
                                }
                            }
                        }
                    }

                    if (selectedChartTab == UtamChartType.RADAR) {
                        item {
                            Text("UTAM NAVAIDS & AIP FIXES", color = RadarAmber, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        items(navaids) { nav ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(RadarDarkBg, RoundedCornerShape(8.dp))
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("${nav.ident} (${nav.name})", color = RadarGreen, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                Text("${nav.frequency} • ${nav.coordinates}", color = RadarTextGray, fontSize = 11.sp)
                            }
                        }
                        items(waypoints) { wp ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(RadarDarkBg, RoundedCornerShape(8.dp))
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("${wp.code} (${wp.role})", color = RadarCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                Text(wp.coordinates, color = RadarTextGray, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RadarLayerChip(label: String, active: Boolean, color: Color, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.height(32.dp).clickable(onClick = onClick),
        color = if (active) color.copy(alpha = 0.2f) else AtcSurface,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, if (active) color else RadarCyan.copy(alpha = 0.2f))
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 9.dp)) {
            Text(
                text = label,
                color = if (active) color else RadarTextGray,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun DirectFixChip(label: String, color: Color, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.height(30.dp).clickable(onClick = onClick),
        color = RadarDarkBg,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, color.copy(alpha = 0.5f))
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
            Text(text = label, color = color, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun VectorBtn(label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = modifier.height(38.dp),
        contentPadding = PaddingValues(horizontal = 2.dp),
        colors = ButtonDefaults.buttonColors(containerColor = RadarDarkBg),
        border = BorderStroke(1.dp, RadarCyan.copy(alpha = 0.3f)),
        shape = RoundedCornerShape(8.dp)
    ) {
        Text(text = label, color = RadarTextWhite, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
private fun Utam2dRunwayVisualizerOverlay(
    stopBarsActive: Boolean,
    onToggleStopBars: () -> Unit,
    onClose: () -> Unit
) {
    val textMeasurer = rememberTextMeasurer()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A111A))
            .padding(8.dp)
            .testTag("utam_2d_runway_overlay")
    ) {
        // Overlay Top Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.AddRoad, contentDescription = null, tint = RadarAmber, modifier = Modifier.size(15.dp))
                Column {
                    Text(
                        text = "UTAM 2D GROUND & RWY OVERLAY",
                        color = RadarAmber,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    Text(
                        text = "RWY 17R/35L (3800m) • TWY A-F • HP A1-D1",
                        color = RadarTextGray,
                        fontSize = 9.sp,
                        maxLines = 1
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    modifier = Modifier
                        .clickable(onClick = onToggleStopBars)
                        .testTag("toggle_stop_bars_btn"),
                    color = (if (stopBarsActive) RadarRed else RadarGreen).copy(alpha = 0.18f),
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, if (stopBarsActive) RadarRed else RadarGreen)
                ) {
                    Text(
                        text = if (stopBarsActive) "STOP BARS: ON" else "STOP BARS: CLR",
                        color = if (stopBarsActive) RadarRed else RadarGreen,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                    )
                }
                Surface(
                    modifier = Modifier
                        .clickable(onClick = onClose)
                        .testTag("close_2d_rwy_overlay_btn"),
                    color = RadarCyan.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, RadarCyan.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close 2D Runway Overlay", tint = RadarCyan, modifier = Modifier.size(12.dp))
                        Text("40NM", color = RadarCyan, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        // 2D Aerodrome Ground Canvas: Runways 17R/35L & 17L/35R, Apron, TWY A-F, ICAO Hold-Short Markings
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF0E1722))
                .border(1.dp, RadarAmber.copy(alpha = 0.3f), RoundedCornerShape(10.dp))
                .testTag("utam_2d_runway_canvas")
        ) {
            val w = size.width
            val h = size.height

            val asphalt = Color(0xFF26303D)
            val taxiwayAsphalt = Color(0xFF334152)
            val apronAsphalt = Color(0xFF2A3544)
            val rwyEdge = Color(0xFFE5EDF5)
            val twyYellow = Color(0xFFF6C445)
            val holdRed = Color(0xFFEA4335)

            // Coordinates (West Apron -> TWY E -> Connectors A/B/C/D -> Main RWY 17R/35L -> TWY F -> Sec RWY 17L/35R)
            val apronLeft = w * 0.04f
            val apronRight = w * 0.19f
            val apronTop = h * 0.24f
            val apronBottom = h * 0.76f

            val twyEX = w * 0.29f
            val mainRwyX = w * 0.56f
            val mainRwyW = w * 0.115f
            val rwyTop = h * 0.08f
            val rwyBottom = h * 0.92f

            val secRwyX = w * 0.84f
            val secRwyW = w * 0.07f
            val secRwyTop = h * 0.16f
            val secRwyBottom = h * 0.84f

            val twyYs = listOf(
                "A" to h * 0.16f,
                "B" to h * 0.37f,
                "C" to h * 0.61f,
                "D" to h * 0.84f
            )

            // 1. West Apron & Terminal Building
            drawRoundRect(
                color = apronAsphalt,
                topLeft = Offset(apronLeft, apronTop),
                size = Size(apronRight - apronLeft, apronBottom - apronTop),
                cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
            )
            drawRoundRect(
                color = twyYellow.copy(alpha = 0.5f),
                topLeft = Offset(apronLeft, apronTop),
                size = Size(apronRight - apronLeft, apronBottom - apronTop),
                cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
                style = Stroke(1.2.dp.toPx())
            )
            val apronLbl = textMeasurer.measure("APRON\nS1-S6", TextStyle(color = RadarTextWhite, fontSize = 8.sp, fontWeight = FontWeight.Bold))
            drawText(apronLbl, topLeft = Offset(apronLeft + 6.dp.toPx(), h * 0.44f))

            // Tower Marker
            drawCircle(color = RadarCyan, radius = 4.dp.toPx(), center = Offset(w * 0.11f, h * 0.14f))
            val twrLbl = textMeasurer.measure("TWR", TextStyle(color = RadarCyan, fontSize = 8.sp, fontWeight = FontWeight.Bold))
            drawText(twrLbl, topLeft = Offset(w * 0.11f - 9.dp.toPx(), h * 0.14f - 14.dp.toPx()))

            // 2. Parallel Taxiway E
            val twyW = w * 0.052f
            drawRect(
                color = taxiwayAsphalt,
                topLeft = Offset(twyEX - twyW / 2f, h * 0.14f),
                size = Size(twyW, h * 0.72f)
            )
            drawLine(
                color = twyYellow,
                start = Offset(twyEX, h * 0.15f),
                end = Offset(twyEX, h * 0.85f),
                strokeWidth = 1.6.dp.toPx()
            )
            // Apron leads to TWY E
            listOf(h * 0.37f, h * 0.61f).forEach { leadY ->
                drawRect(
                    color = taxiwayAsphalt,
                    topLeft = Offset(apronRight - 2f, leadY - twyW * 0.42f),
                    size = Size(twyEX - apronRight + 2f, twyW * 0.84f)
                )
                drawLine(
                    color = twyYellow,
                    start = Offset(apronRight, leadY),
                    end = Offset(twyEX, leadY),
                    strokeWidth = 1.5.dp.toPx()
                )
            }

            // 3. Connector Taxiways A, B, C, D + Hold-Short Markings
            val rwyLeftEdge = mainRwyX - mainRwyW / 2f
            val holdLineX = mainRwyX - mainRwyW / 2f - w * 0.075f
            val twyDash = PathEffect.dashPathEffect(floatArrayOf(6f, 5f), 0f)

            twyYs.forEach { (twyCode, yPos) ->
                val neckH = twyW * 0.86f
                drawRect(
                    color = taxiwayAsphalt,
                    topLeft = Offset(twyEX, yPos - neckH / 2f),
                    size = Size(rwyLeftEdge - twyEX + 3f, neckH)
                )
                // Taxiway yellow centerline
                drawLine(
                    color = twyYellow,
                    start = Offset(twyEX, yPos),
                    end = Offset(rwyLeftEdge, yPos),
                    strokeWidth = 1.6.dp.toPx()
                )

                // Authentic ICAO Pattern-A Hold-Short Marking:
                // Two SOLID yellow lines on taxiway side (left of holdLineX) + Two DASHED yellow lines on runway side (right of holdLineX)
                val topY = yPos - neckH / 2f + 1.5.dp.toPx()
                val botY = yPos + neckH / 2f - 1.5.dp.toPx()
                val gap = 2.6.dp.toPx()

                // 2 Solid lines (holding side)
                drawLine(color = twyYellow, start = Offset(holdLineX - gap * 1.5f, topY), end = Offset(holdLineX - gap * 1.5f, botY), strokeWidth = 1.6.dp.toPx())
                drawLine(color = twyYellow, start = Offset(holdLineX - gap * 0.5f, topY), end = Offset(holdLineX - gap * 0.5f, botY), strokeWidth = 1.6.dp.toPx())
                // 2 Dashed lines (runway side)
                drawLine(color = twyYellow, start = Offset(holdLineX + gap * 0.6f, topY), end = Offset(holdLineX + gap * 0.6f, botY), strokeWidth = 1.6.dp.toPx(), pathEffect = twyDash)
                drawLine(color = twyYellow, start = Offset(holdLineX + gap * 1.6f, topY), end = Offset(holdLineX + gap * 1.6f, botY), strokeWidth = 1.6.dp.toPx(), pathEffect = twyDash)

                // Stop bar lights along hold-short line
                val stopColor = if (stopBarsActive) holdRed else RadarGreen
                listOf(topY + 2.dp.toPx(), yPos, botY - 2.dp.toPx()).forEach { dotY ->
                    drawCircle(color = stopColor, radius = 2.dp.toPx(), center = Offset(holdLineX - gap * 2.4f, dotY))
                }

                // Taxiway badge (e.g., TWY A)
                val twyBadge = textMeasurer.measure("TWY $twyCode", TextStyle(color = twyYellow, fontSize = 8.5.sp, fontWeight = FontWeight.Bold))
                drawText(twyBadge, topLeft = Offset(twyEX + 6.dp.toPx(), yPos - neckH / 2f - 13.dp.toPx()))

                // Holding Point Sign Box (e.g., HP A1)
                val hpLbl = textMeasurer.measure("HP ${twyCode}1", TextStyle(color = Color.White, fontSize = 7.5.sp, fontWeight = FontWeight.Bold))
                val signW = hpLbl.size.width + 6.dp.toPx()
                val signH = hpLbl.size.height + 2.dp.toPx()
                drawRoundRect(
                    color = holdRed,
                    topLeft = Offset(holdLineX - signW / 2f, yPos + neckH / 2f + 2.dp.toPx()),
                    size = Size(signW, signH),
                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                )
                drawText(hpLbl, topLeft = Offset(holdLineX - hpLbl.size.width / 2f, yPos + neckH / 2f + 3.dp.toPx()))
            }

            // Label TWY E
            val twyELbl = textMeasurer.measure("TWY E", TextStyle(color = twyYellow, fontSize = 9.sp, fontWeight = FontWeight.Bold))
            drawText(twyELbl, topLeft = Offset(twyEX - twyELbl.size.width / 2f, h * 0.47f))

            // 4. Crossover TWY F between Main RWY 17R/35L and Sec RWY 17L/35R + Hold-Short HP F1
            val rwyRightEdge = mainRwyX + mainRwyW / 2f
            val secLeftEdge = secRwyX - secRwyW / 2f
            val twyFY = h * 0.50f
            val twyFH = twyW * 0.8f
            drawRect(
                color = taxiwayAsphalt,
                topLeft = Offset(rwyRightEdge - 2f, twyFY - twyFH / 2f),
                size = Size(secLeftEdge - rwyRightEdge + 4f, twyFH)
            )
            drawLine(
                color = twyYellow,
                start = Offset(rwyRightEdge, twyFY),
                end = Offset(secLeftEdge, twyFY),
                strokeWidth = 1.6.dp.toPx()
            )
            val holdFX = rwyRightEdge + (secLeftEdge - rwyRightEdge) * 0.25f
            drawLine(color = twyYellow, start = Offset(holdFX, twyFY - twyFH / 2f + 2f), end = Offset(holdFX, twyFY + twyFH / 2f - 2f), strokeWidth = 1.5.dp.toPx(), pathEffect = twyDash)
            drawLine(color = twyYellow, start = Offset(holdFX + 3.dp.toPx(), twyFY - twyFH / 2f + 2f), end = Offset(holdFX + 3.dp.toPx(), twyFY + twyFH / 2f - 2f), strokeWidth = 1.5.dp.toPx())
            val twyFLbl = textMeasurer.measure("TWY F", TextStyle(color = twyYellow, fontSize = 8.5.sp, fontWeight = FontWeight.Bold))
            drawText(twyFLbl, topLeft = Offset((rwyRightEdge + secLeftEdge) / 2f - twyFLbl.size.width / 2f, twyFY - twyFH / 2f - 13.dp.toPx()))

            // 5. Main Runway 17R / 35L
            drawRect(
                color = asphalt,
                topLeft = Offset(mainRwyX - mainRwyW / 2f, rwyTop),
                size = Size(mainRwyW, rwyBottom - rwyTop)
            )
            drawRect(
                color = rwyEdge,
                topLeft = Offset(mainRwyX - mainRwyW / 2f, rwyTop),
                size = Size(mainRwyW, rwyBottom - rwyTop),
                style = Stroke(1.4.dp.toPx())
            )
            // Centerline dashes
            drawLine(
                color = Color.White.copy(alpha = 0.85f),
                start = Offset(mainRwyX, rwyTop + 26.dp.toPx()),
                end = Offset(mainRwyX, rwyBottom - 26.dp.toPx()),
                strokeWidth = 1.8.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
            )
            // Threshold piano keys (top 17R and bottom 35L)
            for (i in -2..2) {
                val barX = mainRwyX + i * (mainRwyW * 0.16f) - 1.5.dp.toPx()
                drawRect(color = Color.White, topLeft = Offset(barX, rwyTop + 4.dp.toPx()), size = Size(3.dp.toPx(), 10.dp.toPx()))
                drawRect(color = Color.White, topLeft = Offset(barX, rwyBottom - 14.dp.toPx()), size = Size(3.dp.toPx(), 10.dp.toPx()))
            }
            val lbl17R = textMeasurer.measure("17R", TextStyle(color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold))
            val lbl35L = textMeasurer.measure("35L", TextStyle(color = RadarGreen, fontSize = 10.sp, fontWeight = FontWeight.Bold))
            drawText(lbl17R, topLeft = Offset(mainRwyX - lbl17R.size.width / 2f, rwyTop + 16.dp.toPx()))
            drawText(lbl35L, topLeft = Offset(mainRwyX - lbl35L.size.width / 2f, rwyBottom - 30.dp.toPx()))

            // 6. Secondary Runway 17L / 35R
            drawRect(
                color = asphalt,
                topLeft = Offset(secRwyX - secRwyW / 2f, secRwyTop),
                size = Size(secRwyW, secRwyBottom - secRwyTop)
            )
            drawRect(
                color = rwyEdge.copy(alpha = 0.7f),
                topLeft = Offset(secRwyX - secRwyW / 2f, secRwyTop),
                size = Size(secRwyW, secRwyBottom - secRwyTop),
                style = Stroke(1.dp.toPx())
            )
            drawLine(
                color = Color.White.copy(alpha = 0.65f),
                start = Offset(secRwyX, secRwyTop + 20.dp.toPx()),
                end = Offset(secRwyX, secRwyBottom - 20.dp.toPx()),
                strokeWidth = 1.2.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
            )
            val lbl17L = textMeasurer.measure("17L", TextStyle(color = Color.White.copy(alpha = 0.85f), fontSize = 8.5.sp, fontWeight = FontWeight.Bold))
            val lbl35R = textMeasurer.measure("35R", TextStyle(color = Color.White.copy(alpha = 0.85f), fontSize = 8.5.sp, fontWeight = FontWeight.Bold))
            drawText(lbl17L, topLeft = Offset(secRwyX - lbl17L.size.width / 2f, secRwyTop + 6.dp.toPx()))
            drawText(lbl35R, topLeft = Offset(secRwyX - lbl35R.size.width / 2f, secRwyBottom - 18.dp.toPx()))

            // 7. Ground Drill Aircraft Indicators at Holding Point D1 (RWY 35L departure) & TWY B
            val tuaPt = Offset(holdLineX - 18.dp.toPx(), h * 0.84f)
            drawCircle(color = RadarCyan, radius = 5.dp.toPx(), center = tuaPt)
            val tuaTag = textMeasurer.measure("TUA315", TextStyle(color = RadarCyan, fontSize = 8.sp, fontWeight = FontWeight.Bold))
            drawText(tuaTag, topLeft = Offset(tuaPt.x - 18.dp.toPx(), tuaPt.y - 16.dp.toPx()))

            val uzbPt = Offset(twyEX, h * 0.37f)
            drawCircle(color = RadarAmber, radius = 4.5.dp.toPx(), center = uzbPt)
            val uzbTag = textMeasurer.measure("UZB211", TextStyle(color = RadarAmber, fontSize = 8.sp, fontWeight = FontWeight.Bold))
            drawText(uzbTag, topLeft = Offset(uzbPt.x - 42.dp.toPx(), uzbPt.y - 14.dp.toPx()))
        }

        Spacer(modifier = Modifier.height(4.dp))

        // Compact Legend Strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(modifier = Modifier.size(10.dp, 3.dp).background(Color(0xFFF6C445)))
                Text("Hold-Short (Solid/Dashed)", color = RadarTextGray, fontSize = 9.sp)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(modifier = Modifier.size(7.dp).background(if (stopBarsActive) RadarRed else RadarGreen, RoundedCornerShape(4.dp)))
                Text(if (stopBarsActive) "Stop Bar Active" else "Cross Cleared", color = RadarTextGray, fontSize = 9.sp)
            }
            Text("ILS 35L: 111.50", color = RadarGreen, fontSize = 9.sp, fontWeight = FontWeight.Bold)
        }
    }
}

