package com.example.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.UtamTrainingRepository
import com.example.model.Aircraft
import com.example.ui.theme.*
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun RadarScreen(
    aircraftList: List<Aircraft>,
    selectedId: String?,
    isSimulationRunning: Boolean,
    onSelectAircraft: (String?) -> Unit,
    onToggleSimulation: () -> Unit,
    onResetTraffic: () -> Unit,
    onUpdateCommand: (Int, Int, Int) -> Unit,
    onToggleEmergency: (String) -> Unit,
    onBack: () -> Unit
) {
    val selectedAircraft = aircraftList.find { it.id == selectedId }
    val conflictCount = aircraftList.count { it.isConflict }
    val waypoints = UtamTrainingRepository.utamWaypoints
    val textMeasurer = rememberTextMeasurer()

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
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = RadarCyan
                    )
                }
                Column {
                    Text(
                        text = "UTAM RADAR (124.000)",
                        style = MaterialTheme.typography.titleLarge,
                        color = RadarCyan
                    )
                    Text(
                        text = "Mary TMA • RWY 17R/35L & 17L/35R",
                        color = RadarTextGray,
                        fontSize = 11.sp
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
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
                    modifier = Modifier.height(44.dp).testTag("toggle_sim_btn")
                ) {
                    Icon(
                        imageVector = if (isSimulationRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = "Toggle Simulation",
                        tint = if (isSimulationRunning) RadarRed else RadarGreen,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (isSimulationRunning) "PAUSE" else "START",
                        color = if (isSimulationRunning) RadarRed else RadarGreen,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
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
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.Warning, contentDescription = null, tint = RadarRed, modifier = Modifier.size(16.dp))
                    Text(
                        text = "STCA DUÝDURYŞ: $conflictCount uçar arasynda howply ýakynlaşma! Beýikligi ýa-da ugry üýtgediň.",
                        color = RadarTextWhite,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // UTAM Radar Scope Canvas
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(RadarDarkBg, RoundedCornerShape(16.dp))
                .border(1.dp, RadarCyan.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val width = size.width
                val height = size.height
                val center = Offset(width / 2f, height / 2f)
                val radius = minOf(width, height) * 0.44f

                // Range rings (10, 20, 30 NM)
                drawCircle(color = RadarGreen.copy(alpha = 0.16f), radius = radius, center = center, style = Stroke(1.dp.toPx()))
                drawCircle(color = RadarGreen.copy(alpha = 0.16f), radius = radius * 0.66f, center = center, style = Stroke(1.dp.toPx()))
                drawCircle(color = RadarGreen.copy(alpha = 0.16f), radius = radius * 0.33f, center = center, style = Stroke(1.dp.toPx()))

                // Crosshairs
                drawLine(color = RadarGreen.copy(alpha = 0.14f), start = Offset(center.x, center.y - radius), end = Offset(center.x, center.y + radius), strokeWidth = 1f)
                drawLine(color = RadarGreen.copy(alpha = 0.14f), start = Offset(center.x - radius, center.y), end = Offset(center.x + radius, center.y), strokeWidth = 1f)

                // Sweeping radar beam when running
                if (isSimulationRunning) {
                    val beamRad = Math.toRadians((sweepAngle - 90f).toDouble())
                    drawLine(
                        color = RadarGreen.copy(alpha = 0.35f),
                        start = center,
                        end = Offset(
                            center.x + (cos(beamRad) * radius).toFloat(),
                            center.y + (sin(beamRad) * radius).toFloat()
                        ),
                        strokeWidth = 2.dp.toPx()
                    )
                }

                // Draw UTAM Parallel Runways 17R/35L & 17L/35R at center (oriented 170°/350°)
                val rwyRad = Math.toRadians((170f - 90f).toDouble())
                val dx = (cos(rwyRad) * 16.dp.toPx()).toFloat()
                val dy = (sin(rwyRad) * 16.dp.toPx()).toFloat()
                drawLine(
                    color = RadarCyan.copy(alpha = 0.9f),
                    start = Offset(center.x - dx - 4.dp.toPx(), center.y - dy),
                    end = Offset(center.x + dx - 4.dp.toPx(), center.y + dy),
                    strokeWidth = 2.5.dp.toPx()
                )
                drawLine(
                    color = RadarCyan.copy(alpha = 0.6f),
                    start = Offset(center.x - dx + 4.dp.toPx(), center.y - dy),
                    end = Offset(center.x + dx + 4.dp.toPx(), center.y + dy),
                    strokeWidth = 2.dp.toPx()
                )

                val utamLabel = textMeasurer.measure(
                    "UTAM",
                    style = TextStyle(color = RadarCyan.copy(alpha = 0.7f), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                )
                drawText(utamLabel, topLeft = Offset(center.x + 8.dp.toPx(), center.y + 4.dp.toPx()))

                // Draw UTAM SID/STAR Waypoints
                waypoints.forEach { wp ->
                    val wx = center.x + (wp.x - 50f) * (radius / 50f)
                    val wy = center.y + (wp.y - 50f) * (radius / 50f)
                    drawCircle(color = RadarAmber.copy(alpha = 0.65f), radius = 3.dp.toPx(), center = Offset(wx, wy))
                    val wpLabel = textMeasurer.measure(
                        wp.code,
                        style = TextStyle(color = RadarAmber.copy(alpha = 0.75f), fontSize = 9.sp)
                    )
                    drawText(wpLabel, topLeft = Offset(wx + 5.dp.toPx(), wy - 6.dp.toPx()))
                }

                // Draw Aircraft Blips + Heading Leader + Data Blocks
                aircraftList.forEach { ac ->
                    val ax = center.x + (ac.x - 50f) * (radius / 50f)
                    val ay = center.y + (ac.y - 50f) * (radius / 50f)

                    val blipColor = when {
                        ac.isConflict -> RadarRed
                        ac.isEmergency -> RadarAmber
                        ac.id == selectedId -> RadarCyan
                        else -> RadarGreen
                    }

                    // Heading leader vector
                    val headRad = Math.toRadians((ac.heading - 90).toDouble())
                    val leaderLen = 18.dp.toPx()
                    drawLine(
                        color = blipColor,
                        start = Offset(ax, ay),
                        end = Offset(ax + (cos(headRad) * leaderLen).toFloat(), ay + (sin(headRad) * leaderLen).toFloat()),
                        strokeWidth = 1.5.dp.toPx()
                    )

                    // Blip square/circle
                    drawCircle(color = blipColor, radius = 4.5.dp.toPx(), center = Offset(ax, ay))
                    if (ac.isConflict || ac.isEmergency || ac.id == selectedId) {
                        drawCircle(color = blipColor.copy(alpha = 0.45f), radius = 10.dp.toPx(), center = Offset(ax, ay), style = Stroke(1.5.dp.toPx()))
                    }

                    // Data block
                    val blockText = "${ac.callsign}\nFL${ac.altitude} ${ac.speed}kt"
                    val measured = textMeasurer.measure(
                        blockText,
                        style = TextStyle(color = blipColor, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    )
                    val tx = (ax + 8.dp.toPx()).coerceAtMost(width - measured.size.width - 4f)
                    val ty = (ay - 12.dp.toPx()).coerceIn(4f, height - measured.size.height - 4f)
                    drawText(measured, topLeft = Offset(tx, ty))
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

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
                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(text = ac.callsign, color = RadarTextWhite, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text(text = ac.aircraftType, color = RadarTextGray, fontSize = 10.sp)
                            if (ac.isEmergency) {
                                Surface(color = RadarRed, shape = RoundedCornerShape(4.dp)) {
                                    Text(text = "7700", color = Color.White, fontSize = 9.sp, modifier = Modifier.padding(horizontal = 4.dp))
                                }
                            }
                        }
                        Text(text = "FL${ac.altitude} • HDG ${ac.heading}° • ${ac.procedure}", color = RadarTextGray, fontSize = 10.sp)
                    }
                }
            }
        }

        // Vectoring Control Panel
        if (selectedAircraft != null) {
            Spacer(modifier = Modifier.height(10.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = AtcSurface),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, RadarCyan.copy(alpha = 0.45f))
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "${selectedAircraft.callsign} (${selectedAircraft.origin}→${selectedAircraft.destination})",
                                color = RadarCyan,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                            Text(
                                text = "Assigned: HDG ${selectedAircraft.assignedHeading}° | FL${selectedAircraft.assignedAltitude} | ${selectedAircraft.assignedSpeed} kt",
                                style = MaterialTheme.typography.labelSmall,
                                color = RadarGreen
                            )
                        }
                        TextButton(
                            onClick = { onToggleEmergency(selectedAircraft.id) },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = if (selectedAircraft.isEmergency) "CLEAR 7700" else "SET 7700",
                                color = RadarAmber,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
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
                    }
                }
            }
        }
    }
}

@Composable
private fun VectorBtn(label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = modifier.height(40.dp),
        contentPadding = PaddingValues(horizontal = 4.dp),
        colors = ButtonDefaults.buttonColors(containerColor = RadarDarkBg),
        border = BorderStroke(1.dp, RadarCyan.copy(alpha = 0.3f)),
        shape = RoundedCornerShape(8.dp)
    ) {
        Text(text = label, color = RadarTextWhite, fontSize = 10.sp, fontWeight = FontWeight.Bold)
    }
}
