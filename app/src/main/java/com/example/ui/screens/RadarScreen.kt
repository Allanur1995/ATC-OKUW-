package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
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
import com.example.data.UtamTrainingRepository
import com.example.i18n.LocalAppStrings
import com.example.model.Aircraft
import com.example.model.UtamChartType
import com.example.ui.theme.*
import com.example.voice.AtcVoiceController
import kotlin.math.cos
import kotlin.math.sin

private tailrec fun Context.findRadarHostActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findRadarHostActivity()
    else -> null
}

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
    val view = LocalView.current
    val voiceController = remember { AtcVoiceController(context) }
    val isListening by voiceController.isListening.collectAsState()
    val voiceErr by voiceController.voiceError.collectAsState()
    var voiceCmdInput by remember { mutableStateOf("") }

    // True Immersive Full-Screen Mode
    DisposableEffect(Unit) {
        val window = context.findRadarHostActivity()?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        controller?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller?.hide(WindowInsetsCompat.Type.systemBars())
        onDispose {
            controller?.show(WindowInsetsCompat.Type.systemBars())
            voiceController.release()
        }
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
    var isHudExpanded by remember { mutableStateOf(true) }
    var zoomScale by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }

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

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(RadarDarkBg)
    ) {
        // FULL-SCREEN UTAM RADAR SCOPE (40 NM TMA Radius)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        val nextZoom = (zoomScale * zoom).coerceIn(1f, 3f)
                        zoomScale = nextZoom
                        panOffset = if (nextZoom <= 1.02f) Offset.Zero else {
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
                    .testTag("utam_radar_canvas")
            ) {
                val width = size.width
                val height = size.height
                val center = Offset(width / 2f, height / 2f)
                val radius = minOf(width, height) * 0.46f

                fun toScope(nx: Float, ny: Float): Offset = Offset(
                    center.x + (nx - 50f) * (radius / 50f),
                    center.y + (ny - 50f) * (radius / 50f)
                )

                listOf(1f, 0.75f, 0.5f, 0.25f).forEach { frac ->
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

                drawLine(color = RadarGreen.copy(alpha = 0.12f), start = Offset(center.x, center.y - radius), end = Offset(center.x, center.y + radius), strokeWidth = 1f)
                drawLine(color = RadarGreen.copy(alpha = 0.12f), start = Offset(center.x - radius, center.y), end = Offset(center.x + radius, center.y), strokeWidth = 1f)

                val dashEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)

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

                if (showApproachLayer) {
                    val tailRad = Math.toRadians((170f - 90f).toDouble())
                    val locLen = radius * (14f / 40f)
                    val locEnd = Offset(
                        center.x + (cos(tailRad) * locLen).toFloat(),
                        center.y + (sin(tailRad) * locLen).toFloat()
                    )
                    drawLine(
                        color = RadarGreen.copy(alpha = 0.75f),
                        start = center,
                        end = locEnd,
                        strokeWidth = 1.8.dp.toPx()
                    )
                    val featherLeft = Path().apply {
                        moveTo(center.x, center.y)
                        lineTo(locEnd.x - 9.dp.toPx(), locEnd.y + 3.dp.toPx())
                        lineTo(locEnd.x + 9.dp.toPx(), locEnd.y - 2.dp.toPx())
                        close()
                    }
                    drawPath(featherLeft, color = RadarGreen.copy(alpha = 0.14f))

                    val missRad = Math.toRadians((350f - 90f).toDouble())
                    val missLen = radius * (10f / 40f)
                    drawLine(
                        color = RadarRed.copy(alpha = 0.5f),
                        start = center,
                        end = Offset(center.x + (cos(missRad) * missLen).toFloat(), center.y + (sin(missRad) * missLen).toFloat()),
                        strokeWidth = 1.2.dp.toPx(),
                        pathEffect = dashEffect
                    )

                    if (mrNavaid != null) {
                        val mrPt = toScope(mrNavaid.x, mrNavaid.y)
                        drawCircle(color = RadarGreen, radius = 3.5.dp.toPx(), center = mrPt, style = Stroke(1.5.dp.toPx()))
                        val mrLbl = textMeasurer.measure("MR 439", TextStyle(color = RadarGreen, fontSize = 8.sp, fontWeight = FontWeight.Bold))
                        drawText(mrLbl, topLeft = Offset(mrPt.x + 5.dp.toPx(), mrPt.y + 2.dp.toPx()))
                    }
                }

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

            if (show2dRunwayOverlay) {
                Utam2dRunwayVisualizerOverlay(
                    stopBarsActive = stopBarsActive,
                    onToggleStopBars = { stopBarsActive = !stopBarsActive },
                    onClose = { show2dRunwayOverlay = false }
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
                                Text(s.radarTitle, color = RadarCyan, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1)
                                Text(s.radarSubtitle, color = RadarTextGray, fontSize = 10.sp, maxLines = 1)
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (zoomScale > 1.05f) {
                                IconButton(onClick = { zoomScale = 1f; panOffset = Offset.Zero }, modifier = Modifier.size(34.dp)) {
                                    Icon(Icons.Default.ZoomOutMap, contentDescription = "Reset Zoom", tint = RadarAmber, modifier = Modifier.size(17.dp))
                                }
                            }
                            IconButton(
                                onClick = onResetTraffic,
                                modifier = Modifier.size(34.dp).testTag("reset_radar_btn")
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = "Reset Traffic", tint = RadarTextGray, modifier = Modifier.size(18.dp))
                            }
                            Button(
                                onClick = onToggleSimulation,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isSimulationRunning) RadarRed.copy(alpha = 0.25f) else RadarGreen.copy(alpha = 0.25f)
                                ),
                                border = BorderStroke(1.dp, if (isSimulationRunning) RadarRed else RadarGreen),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                modifier = Modifier.height(34.dp).testTag("toggle_sim_btn")
                            ) {
                                Icon(
                                    imageVector = if (isSimulationRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = "Toggle Simulation",
                                    tint = if (isSimulationRunning) RadarRed else RadarGreen,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = if (isSimulationRunning) s.pauseSim else s.startSim,
                                    color = if (isSimulationRunning) RadarRed else RadarGreen,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.5.sp
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadarLayerChip("SID", showSidLayer, RadarCyan) { showSidLayer = !showSidLayer }
                        RadarLayerChip("STAR", showStarLayer, RadarAmber) { showStarLayer = !showStarLayer }
                        RadarLayerChip("APP", showApproachLayer, RadarGreen) { showApproachLayer = !showApproachLayer }
                        Surface(
                            modifier = Modifier
                                .height(28.dp)
                                .clickable { show2dRunwayOverlay = !show2dRunwayOverlay }
                                .testTag("open_2d_rwy_overlay_btn"),
                            color = (if (show2dRunwayOverlay) RadarAmber else AtcSurface).copy(alpha = if (show2dRunwayOverlay) 0.25f else 1f),
                            shape = RoundedCornerShape(7.dp),
                            border = BorderStroke(1.dp, RadarAmber.copy(alpha = 0.65f))
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                                Text(s.radar2dRwyLabel, color = RadarAmber, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        OutlinedButton(
                            onClick = onActivateAshgabatScenario,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                            border = BorderStroke(1.dp, RadarGreen),
                            modifier = Modifier.height(28.dp).testTag("utaa_fl110_preset_btn")
                        ) {
                            Text("UTAA FL110", color = RadarGreen, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = { showChartsSheet = true },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                            border = BorderStroke(1.dp, RadarPurple),
                            modifier = Modifier.height(28.dp).testTag("open_utam_charts_btn")
                        ) {
                            Text(s.chartsBtn, color = RadarPurple, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = { isHudExpanded = !isHudExpanded },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                            modifier = Modifier.height(28.dp)
                        ) {
                            Text(if (isHudExpanded) "Panel Ýyg" else "Panel Aç", color = RadarAmber, fontSize = 9.5.sp)
                        }
                    }
                }
            }

            if (conflictCount > 0) {
                Surface(
                    color = RadarRed.copy(alpha = 0.88f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Default.Warning, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                        Text(
                            text = "${s.stcaWarningPrefix} $conflictCount (<5 NM & <1000 ft)",
                            color = Color.White,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // FLOATING BOTTOM CONTROL DECK (Collapsible)
        AnimatedVisibility(
            visible = isHudExpanded && !show2dRunwayOverlay,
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
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(aircraftList) { ac ->
                            val isSelected = ac.id == selectedId
                            val cardColor = if (isSelected) AtcPrimary.copy(alpha = 0.24f) else AtcSurface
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
                                shape = RoundedCornerShape(9.dp),
                                border = BorderStroke(1.dp, borderColor)
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Text(ac.callsign, color = RadarTextWhite, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                        if (ac.isEmergency) {
                                            Surface(color = RadarRed, shape = RoundedCornerShape(4.dp)) {
                                                Text("7700", color = Color.White, fontSize = 8.5.sp, modifier = Modifier.padding(horizontal = 3.dp))
                                            }
                                        }
                                    }
                                    Text("FL${ac.altitude} • ${ac.heading}° • ${ac.procedure}", color = RadarTextGray, fontSize = 9.5.sp)
                                }
                            }
                        }
                    }

                    // Voice Radar Command Bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = {
                                if (isListening) voiceController.stopListening()
                                else {
                                    val hasPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                                    if (hasPerm) startVoiceCapture() else micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            },
                            modifier = Modifier
                                .size(38.dp)
                                .background(
                                    color = (if (isListening) RadarRed else RadarGreen).copy(alpha = 0.22f),
                                    shape = RoundedCornerShape(9.dp)
                                )
                                .testTag("radar_voice_ptt_btn")
                        ) {
                            Icon(
                                imageVector = if (isListening) Icons.Default.Stop else Icons.Default.Mic,
                                contentDescription = "Radar Voice Command",
                                tint = if (isListening) RadarRed else RadarGreen,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        OutlinedTextField(
                            value = voiceCmdInput,
                            onValueChange = { voiceCmdInput = it },
                            placeholder = { Text(s.radarVoiceHint, fontSize = 10.sp, color = RadarTextGray, maxLines = 1) },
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
                                .size(38.dp)
                                .background(RadarCyan.copy(alpha = 0.2f), RoundedCornerShape(9.dp))
                                .testTag("radar_voice_send_btn")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send Radar Command", tint = RadarCyan, modifier = Modifier.size(16.dp))
                        }
                    }

                    if (!voiceFeedback.isNullOrBlank() || !voiceErr.isNullOrBlank()) {
                        Text(
                            text = voiceErr ?: voiceFeedback.orEmpty(),
                            color = if (voiceErr != null) RadarRed else RadarGreen,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }

                    if (selectedAircraft != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${selectedAircraft.callsign} • HDG ${selectedAircraft.assignedHeading}° • FL${selectedAircraft.assignedAltitude} • ${selectedAircraft.assignedSpeed} kt",
                                color = RadarGreen,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.5.sp,
                                modifier = Modifier.weight(1f),
                                maxLines = 1
                            )
                            Text(
                                text = if (selectedAircraft.isEmergency) "CLR 7700" else "SQ 7700",
                                color = RadarAmber,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.clickable { onToggleEmergency(selectedAircraft.id) }
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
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
                            VectorBtn("CLB +20", Modifier.weight(1f)) {
                                onUpdateCommand(selectedAircraft.assignedHeading, selectedAircraft.assignedAltitude + 20, selectedAircraft.assignedSpeed)
                            }
                            VectorBtn("SPD -20", Modifier.weight(1f)) {
                                onUpdateCommand(selectedAircraft.assignedHeading, selectedAircraft.assignedAltitude, selectedAircraft.assignedSpeed - 20)
                            }
                            VectorBtn("SPD +20", Modifier.weight(1f)) {
                                onUpdateCommand(selectedAircraft.assignedHeading, selectedAircraft.assignedAltitude, selectedAircraft.assignedSpeed + 20)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(s.directToLabel, color = RadarTextGray, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                            DirectFixChip("ILS 35L", RadarGreen) { onDirectToPoint(50.3f, 62f, "ILS RWY 35L", 27) }
                            if (mrNavaid != null) {
                                DirectFixChip("MR (439)", RadarGreen) { onDirectToPoint(mrNavaid.x, mrNavaid.y, "NDB MR 35L", 27) }
                            }
                            listOf("SADAP", "TELMI", "ARKEK", "LUNEB", "BASVO", "EKDIN").forEach { code ->
                                waypointMap[code]?.let { wp ->
                                    DirectFixChip(code, RadarCyan) { onDirectToPoint(wp.x, wp.y, "DCT $code", null) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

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
                    Text(s.chartSheetTitle, color = RadarCyan, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    TextButton(onClick = { showChartsSheet = false }) {
                        Text(s.closeBtn, color = RadarAmber, fontWeight = FontWeight.Bold)
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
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
                                Text(tabLabel, color = if (isSel) RadarPurple else RadarTextGray, fontSize = 10.sp, fontWeight = FontWeight.Bold)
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
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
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
                                modifier = Modifier.fillMaxWidth().background(RadarDarkBg, RoundedCornerShape(8.dp)).padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("${nav.ident} (${nav.name})", color = RadarGreen, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                Text("${nav.frequency} • ${nav.coordinates}", color = RadarTextGray, fontSize = 11.sp)
                            }
                        }
                        items(waypoints) { wp ->
                            Row(
                                modifier = Modifier.fillMaxWidth().background(RadarDarkBg, RoundedCornerShape(8.dp)).padding(10.dp),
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
        modifier = Modifier.height(28.dp).clickable(onClick = onClick),
        color = if (active) color.copy(alpha = 0.2f) else AtcSurface,
        shape = RoundedCornerShape(7.dp),
        border = BorderStroke(1.dp, if (active) color else RadarCyan.copy(alpha = 0.2f))
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
            Text(label, color = if (active) color else RadarTextGray, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun DirectFixChip(label: String, color: Color, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.height(28.dp).clickable(onClick = onClick),
        color = RadarDarkBg,
        shape = RoundedCornerShape(7.dp),
        border = BorderStroke(1.dp, color.copy(alpha = 0.5f))
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
            Text(text = label, color = color, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun VectorBtn(label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = modifier.height(34.dp),
        contentPadding = PaddingValues(horizontal = 2.dp),
        colors = ButtonDefaults.buttonColors(containerColor = RadarDarkBg),
        border = BorderStroke(1.dp, RadarCyan.copy(alpha = 0.3f)),
        shape = RoundedCornerShape(7.dp)
    ) {
        Text(text = label, color = RadarTextWhite, fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 1)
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
            .padding(top = 104.dp, start = 10.dp, end = 10.dp, bottom = 10.dp)
            .testTag("utam_2d_runway_overlay")
    ) {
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
                        text = "UTAM 2D AERODROME & RWY OVERLAY",
                        color = RadarAmber,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    Text(
                        text = "RWY 35L/35R • TWYs A, R1, R2 • East Stands 1–9",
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

        Spacer(modifier = Modifier.height(6.dp))

        // Exact UTAM Diagram Overlay: West RWY 35L/17R -> Center RWY 35R/17L -> TWYs A/R1/R2 -> East Stands 1-9
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF0E1722))
                .border(1.dp, RadarAmber.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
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

            val mainRwyX = w * 0.16f
            val mainRwyW = w * 0.082f
            val secRwyX = w * 0.37f
            val secRwyW = w * 0.058f
            val taxilaneX = w * 0.61f
            val twyW = w * 0.036f
            val r2Y = h * 0.25f
            val r1Y = h * 0.42f
            val twyAY = h * 0.87f

            // East Aprons (North 4-9, Mid 1A-2A, South 1-3 + 1H-3H)
            drawRoundRect(apronAsphalt, Offset(w * 0.61f, h * 0.14f), Size(w * 0.27f, h * 0.31f), CornerRadius(8.dp.toPx(), 8.dp.toPx()))
            drawRect(apronAsphalt, Offset(w * 0.60f, h * 0.45f), Size(w * 0.09f, h * 0.17f))
            drawRoundRect(apronAsphalt, Offset(w * 0.50f, h * 0.62f), Size(w * 0.36f, h * 0.27f), CornerRadius(8.dp.toPx(), 8.dp.toPx()))

            // Parallel East Taxilane
            drawRect(taxiwayAsphalt, Offset(taxilaneX - twyW / 2f, h * 0.17f), Size(twyW, h * 0.72f))
            drawLine(twyYellow, Offset(taxilaneX, h * 0.18f), Offset(taxilaneX, twyAY), strokeWidth = 1.5.dp.toPx())

            // Active Taxiways R2, R1, A
            val twyDash = PathEffect.dashPathEffect(floatArrayOf(6f, 5f), 0f)
            listOf("R2" to r2Y, "R1" to r1Y, "A" to twyAY).forEach { (code, yPos) ->
                drawRect(taxiwayAsphalt, Offset(mainRwyX, yPos - twyW * 0.45f), Size(taxilaneX - mainRwyX, twyW * 0.9f))
                drawLine(twyYellow, Offset(mainRwyX + mainRwyW / 2f, yPos), Offset(taxilaneX, yPos), strokeWidth = 1.6.dp.toPx())

                val hold35LX = mainRwyX + mainRwyW * 0.9f
                val hold35RX = secRwyX - secRwyW * 0.9f
                val topY = yPos - twyW * 0.42f
                val botY = yPos + twyW * 0.42f
                drawLine(twyYellow, Offset(hold35LX, topY), Offset(hold35LX, botY), strokeWidth = 1.8.dp.toPx())
                drawLine(twyYellow, Offset(hold35LX - 3.dp.toPx(), topY), Offset(hold35LX - 3.dp.toPx(), botY), strokeWidth = 1.5.dp.toPx(), pathEffect = twyDash)
                drawLine(twyYellow, Offset(hold35RX, topY), Offset(hold35RX, botY), strokeWidth = 1.8.dp.toPx())

                val stopCol = if (stopBarsActive) holdRed else RadarGreen
                drawCircle(stopCol, 2.2.dp.toPx(), Offset(hold35LX + 4.dp.toPx(), yPos))
                drawCircle(stopCol, 2.2.dp.toPx(), Offset(hold35RX - 4.dp.toPx(), yPos))

                val badge = textMeasurer.measure("TWY $code", TextStyle(color = twyYellow, fontSize = 8.5.sp, fontWeight = FontWeight.Bold))
                drawText(badge, topLeft = Offset((secRwyX + taxilaneX) * 0.5f - 14.dp.toPx(), yPos - twyW * 0.45f - 12.dp.toPx()))
            }

            // RWY 35L/17R (West)
            drawRect(asphalt, Offset(mainRwyX - mainRwyW / 2f, h * 0.08f), Size(mainRwyW, h * 0.82f))
            drawRect(rwyEdge, Offset(mainRwyX - mainRwyW / 2f, h * 0.08f), Size(mainRwyW, h * 0.82f), style = Stroke(1.3.dp.toPx()))
            drawLine(Color.White.copy(alpha = 0.85f), Offset(mainRwyX, h * 0.14f), Offset(mainRwyX, h * 0.84f), strokeWidth = 1.7.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 9f), 0f))
            drawText(textMeasurer.measure("17R", TextStyle(color = Color.White, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)), topLeft = Offset(mainRwyX - 11.dp.toPx(), h * 0.10f))
            drawText(textMeasurer.measure("35L", TextStyle(color = RadarGreen, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)), topLeft = Offset(mainRwyX - 11.dp.toPx(), h * 0.82f))

            // RWY 35R/17L (Center)
            drawRect(asphalt, Offset(secRwyX - secRwyW / 2f, h * 0.11f), Size(secRwyW, h * 0.77f))
            drawRect(rwyEdge.copy(alpha = 0.7f), Offset(secRwyX - secRwyW / 2f, h * 0.11f), Size(secRwyW, h * 0.77f), style = Stroke(1.dp.toPx()))
            drawLine(Color.White.copy(alpha = 0.65f), Offset(secRwyX, h * 0.16f), Offset(secRwyX, h * 0.83f), strokeWidth = 1.2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f))
            drawText(textMeasurer.measure("17L", TextStyle(color = Color.White.copy(alpha = 0.85f), fontSize = 8.5.sp, fontWeight = FontWeight.Bold)), topLeft = Offset(secRwyX - 9.dp.toPx(), h * 0.12f))
            drawText(textMeasurer.measure("35R", TextStyle(color = RadarAmber, fontSize = 8.5.sp, fontWeight = FontWeight.Bold)), topLeft = Offset(secRwyX - 10.dp.toPx(), h * 0.80f))

            // Stands 1..9 Labels on East Apron
            val standLabels = listOf(
                "1" to Offset(w * 0.77f, h * 0.82f),
                "2" to Offset(w * 0.77f, h * 0.74f),
                "3" to Offset(w * 0.77f, h * 0.66f),
                "4" to Offset(w * 0.80f, h * 0.39f),
                "5" to Offset(w * 0.71f, h * 0.39f),
                "6" to Offset(w * 0.80f, h * 0.31f),
                "7" to Offset(w * 0.71f, h * 0.31f),
                "8" to Offset(w * 0.80f, h * 0.21f),
                "9" to Offset(w * 0.71f, h * 0.21f)
            )
            standLabels.forEach { (num, pt) ->
                drawText(textMeasurer.measure("S$num", TextStyle(color = twyYellow, fontSize = 8.sp, fontWeight = FontWeight.Bold)), topLeft = pt)
            }

            // Tower Marker along far East edge
            drawCircle(RadarCyan, 4.dp.toPx(), Offset(w * 0.92f, h * 0.54f))
            drawText(textMeasurer.measure("TWR", TextStyle(color = RadarCyan, fontSize = 8.sp, fontWeight = FontWeight.Bold)), topLeft = Offset(w * 0.89f, h * 0.57f))
        }

        Spacer(modifier = Modifier.height(4.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(modifier = Modifier.size(10.dp, 3.dp).background(Color(0xFFF6C445)))
                Text("Hold-Short 35L/35R", color = RadarTextGray, fontSize = 9.sp)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(modifier = Modifier.size(7.dp).background(if (stopBarsActive) RadarRed else RadarGreen, RoundedCornerShape(4.dp)))
                Text(if (stopBarsActive) "Stop Bar Active" else "Cross 35R Cleared", color = RadarTextGray, fontSize = 9.sp)
            }
            Text("ILS 35L: 111.50", color = RadarGreen, fontSize = 9.sp, fontWeight = FontWeight.Bold)
        }
    }
}
