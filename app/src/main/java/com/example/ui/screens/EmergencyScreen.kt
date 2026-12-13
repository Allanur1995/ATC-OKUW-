package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.ai.AiStreamState
import com.example.i18n.LocalAppStrings
import com.example.model.AiEmergencySimState
import com.example.model.EmergencyEvaluationResult
import com.example.model.EmergencySimScenario
import com.example.ui.theme.*
import com.example.voice.AtcVoiceController

@Composable
fun EmergencyScreen(
    currentScenario: EmergencySimScenario,
    evalResult: EmergencyEvaluationResult?,
    strategyAiState: AiStreamState,
    generatorAiState: AiStreamState,
    aiSimState: AiEmergencySimState,
    pointsMessage: String?,
    onNextRandomScenario: () -> Unit,
    onEvaluateStrategy: (String) -> Unit,
    onRequestAiEvaluation: (String) -> Unit,
    onGenerateTopicScenario: (String) -> Unit,
    onStartAiSim: (String, String) -> Unit,
    onSubmitAiSimTurn: (String) -> Unit,
    onResetAiSim: () -> Unit,
    onClearResult: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val voiceController = remember { AtcVoiceController(context) }
    val isSpeaking by voiceController.isSpeaking.collectAsState()
    val isListening by voiceController.isListening.collectAsState()
    val voiceError by voiceController.voiceError.collectAsState()

    DisposableEffect(Unit) {
        onDispose { voiceController.release() }
    }

    val s = LocalAppStrings.current
    var activeTab by remember { mutableIntStateOf(0) } // 0 = Live AI Crisis Sim, 1 = Standart Barlag, 2 = AI Generator
    var showQuickRef by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AtcBackground)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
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
                Spacer(modifier = Modifier.width(4.dp))
                Column {
                    Text(
                        text = s.emergencyTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = RadarRed,
                        maxLines = 1
                    )
                    Text(
                        text = s.emergencySubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = RadarTextGray,
                        maxLines = 1
                    )
                }
            }
            OutlinedButton(
                onClick = { showQuickRef = true },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                border = BorderStroke(1.dp, RadarAmber.copy(alpha = 0.6f)),
                modifier = Modifier.testTag("emergency_quick_ref_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.MenuBook,
                    contentDescription = s.quickRefBtnShort,
                    tint = RadarAmber,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(s.quickRefBtnShort, color = RadarAmber, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // 3-Mode Tab switcher
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            EmergencyTabButton(
                title = "AI Interaktiw",
                selected = activeTab == 0,
                modifier = Modifier.weight(1.1f).testTag("tab_ai_live_emergency"),
                onClick = { activeTab = 0 }
            )
            EmergencyTabButton(
                title = "Standart Barlag",
                selected = activeTab == 1,
                modifier = Modifier.weight(1f).testTag("tab_interactive_emergency"),
                onClick = { activeTab = 1 }
            )
            EmergencyTabButton(
                title = "AI Generator",
                selected = activeTab == 2,
                modifier = Modifier.weight(0.95f).testTag("tab_ai_generator"),
                onClick = { activeTab = 2 }
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        when (activeTab) {
            0 -> LiveAiInteractiveEmergencyTab(
                state = aiSimState,
                pointsMessage = pointsMessage,
                voiceController = voiceController,
                isSpeaking = isSpeaking,
                isListening = isListening,
                voiceError = voiceError,
                onStartSim = onStartAiSim,
                onSubmitTransmission = onSubmitAiSimTurn,
                onResetSim = onResetAiSim
            )
            1 -> InteractiveEmergencySimTab(
                scenario = currentScenario,
                evalResult = evalResult,
                strategyAiState = strategyAiState,
                pointsMessage = pointsMessage,
                voiceController = voiceController,
                isSpeaking = isSpeaking,
                isListening = isListening,
                voiceError = voiceError,
                onNextRandom = onNextRandomScenario,
                onEvaluate = onEvaluateStrategy,
                onRequestAiEvaluation = onRequestAiEvaluation,
                onClear = onClearResult
            )
            else -> AiEmergencyGeneratorTab(
                aiState = generatorAiState,
                onGenerateScenario = onGenerateTopicScenario
            )
        }
    }

    if (showQuickRef) {
        QuickReferenceBottomSheet(onDismiss = { showQuickRef = false })
    }
}

@Composable
private fun LiveAiInteractiveEmergencyTab(
    state: AiEmergencySimState,
    pointsMessage: String?,
    voiceController: AtcVoiceController,
    isSpeaking: Boolean,
    isListening: Boolean,
    voiceError: String?,
    onStartSim: (String, String) -> Unit,
    onSubmitTransmission: (String) -> Unit,
    onResetSim: () -> Unit
) {
    val context = LocalContext.current
    var selectedRole by remember { mutableStateOf("Mary Radar (124.000 MHz)") }
    var selectedTopic by remember { mutableStateOf("Engine Fire After Takeoff RWY 35L") }
    var controllerInput by remember { mutableStateOf("") }
    var permissionNote by remember { mutableStateOf<String?>(null) }

    val roles = listOf(
        "Mary Radar (124.000 MHz)",
        "Mary Tower (122.200 MHz)",
        "Flight Dispatcher (UTAM OPS)"
    )
    val topics = listOf(
        "Engine Fire After Takeoff RWY 35L",
        "Dual Hydraulic Failure Inbound UTAM",
        "Cabin Depressurization FL340 -> FL100",
        "Minimum Fuel Diversion UTAA -> UTAM",
        "Nose Gear Unsafe Indication ILS 35L",
        "Bird Strike & Smoke in Cockpit",
        "Unlawful Interference (Squawk 7500)"
    )

    val startVoice: () -> Unit = {
        permissionNote = null
        voiceController.startListening(
            onPartialResult = { controllerInput = it },
            onFinalResult = { controllerInput = it }
        )
    }

    val micLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startVoice()
        else permissionNote = "Mikrofon rugsady berilmedi — tekst arkaly ýazyp bilersiňiz."
    }

    // Auto-speak newest pilot radio call once when received
    val latestPilotTurn = state.transcript.lastOrNull { it.speaker == "PILOT" }
    LaunchedEffect(latestPilotTurn?.id) {
        if (latestPilotTurn != null && latestPilotTurn.transmission.isNotBlank()) {
            voiceController.speak(latestPilotTurn.transmission)
        }
    }

    if (!state.isActive) {
        // Setup Lobby
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Card(
                colors = CardDefaults.cardColors(containerColor = AtcSurface),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, RadarRed.copy(alpha = 0.55f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = RadarAmber)
                        Text(
                            text = "Janly AI Pilot ↔ Dispetçer Krizis Simulýatory",
                            color = RadarTextWhite,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                    Text(
                        text = "AI bort ekipažy UTAM zolagynda real wagtda MAYDAY/PAN-PAN berýär. Siz sesli ýa-da tekst arkaly ICAO Doc 4444 frazeologiýasy bilen dolandyryp, +25 reýting balyny gazanyň!",
                        color = RadarTextGray,
                        fontSize = 12.sp,
                        lineHeight = 17.sp
                    )
                }
            }

            Text("POZISIÝAŇYZY SAÝLAŇ:", color = RadarCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                roles.forEach { role ->
                    val sel = selectedRole == role
                    FilterChip(
                        selected = sel,
                        onClick = { selectedRole = role },
                        label = { Text(role, fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = RadarCyan.copy(alpha = 0.22f),
                            selectedLabelColor = RadarCyan
                        ),
                        modifier = Modifier.testTag("ai_role_${role.take(8)}")
                    )
                }
            }

            Text("AWARIÝA SSENARIÝASYNY SAÝLAŇ:", color = RadarAmber, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            topics.forEach { topic ->
                val isSel = selectedTopic == topic
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { selectedTopic = topic }
                        .testTag("ai_live_topic_${topic.take(10)}"),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isSel) RadarRed.copy(alpha = 0.16f) else AtcSurface
                    ),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, if (isSel) RadarRed else RadarCyan.copy(alpha = 0.2f))
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(topic, color = RadarTextWhite, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        if (isSel) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = RadarRed, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            Button(
                onClick = { onStartSim(selectedTopic, selectedRole) },
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("start_live_ai_emergency_btn"),
                colors = ButtonDefaults.buttonColors(containerColor = RadarRed),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Default.Podcasts, contentDescription = null, tint = Color.White)
                Spacer(modifier = Modifier.width(8.dp))
                Text("KRIZIS SIMULÝASIÝANY BAŞLAT", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    } else {
        // Active Multi-Turn Radio Exchange
        val listState = rememberLazyListState()
        LaunchedEffect(state.transcript.size, state.isLoading) {
            if (state.transcript.isNotEmpty()) {
                listState.animateScrollToItem(state.transcript.lastIndex)
            }
        }

        Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            // Live Flight Telemetry Header Strip
            val badgeCol = if (state.severity == "MAYDAY") RadarRed else RadarAmber
            Card(
                colors = CardDefaults.cardColors(containerColor = AtcSurface),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.2.dp, if (state.isResolved) RadarGreen else badgeCol.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth().testTag("ai_live_telemetry_card")
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                            Surface(color = (if (state.isResolved) RadarGreen else badgeCol).copy(alpha = 0.2f), shape = RoundedCornerShape(6.dp)) {
                                Text(
                                    text = if (state.isResolved) "✓ RESOLVED" else state.severity,
                                    color = if (state.isResolved) RadarGreen else badgeCol,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            Text(
                                text = "${state.callsign.ifBlank { "..." }} (${state.aircraftType.ifBlank { "ACFT" }})",
                                color = RadarCyan,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                maxLines = 1
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (state.latestScore > 0) {
                                Surface(color = RadarGreen.copy(alpha = 0.2f), shape = RoundedCornerShape(6.dp)) {
                                    Text(
                                        text = "${state.latestScore}%",
                                        color = if (state.latestScore >= 70) RadarGreen else RadarAmber,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            IconButton(
                                onClick = {
                                    voiceController.stopSpeaking()
                                    onResetSim()
                                },
                                modifier = Modifier.size(28.dp).testTag("reset_live_ai_sim_btn")
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "End Sim", tint = RadarTextGray, modifier = Modifier.size(16.dp))
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("SQ ${state.squawk}", color = RadarAmber, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                        if (state.altitudeText.isNotBlank()) {
                            Text(state.altitudeText, color = RadarTextWhite, fontSize = 10.5.sp)
                        }
                        if (state.fuelAndPob.isNotBlank()) {
                            Text(state.fuelAndPob, color = RadarTextGray, fontSize = 10.5.sp)
                        }
                        Text(state.flightPhase, color = RadarCyan, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            if (!pointsMessage.isNullOrBlank()) {
                Surface(
                    color = RadarGreen.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, RadarGreen.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "★ $pointsMessage",
                        color = RadarGreen,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.5.sp,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            // Radio Transcript List
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .testTag("ai_emergency_transcript"),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(state.transcript, key = { it.id }) { turn ->
                    val isPilot = turn.speaker == "PILOT"
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = if (isPilot) AtcSurface else RadarCyan.copy(alpha = 0.12f)
                        ),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(
                            1.dp,
                            if (isPilot) RadarAmber.copy(alpha = 0.45f) else RadarCyan.copy(alpha = 0.55f)
                        )
                    ) {
                        Column(modifier = Modifier.padding(11.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isPilot) "✈ PILOT (${state.callsign})" else "🎧 ${state.controllerRole}",
                                    color = if (isPilot) RadarAmber else RadarCyan,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (turn.turnScore != null) {
                                        Text(
                                            text = "Baha: ${turn.turnScore}%",
                                            color = if (turn.turnScore >= 70) RadarGreen else RadarRed,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    if (isPilot) {
                                        IconButton(
                                            onClick = {
                                                if (isSpeaking) voiceController.stopSpeaking()
                                                else voiceController.speak(turn.transmission)
                                            },
                                            modifier = Modifier.size(26.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                                contentDescription = "Listen Pilot",
                                                tint = RadarAmber,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            Text(
                                text = "\"${turn.transmission}\"",
                                color = RadarTextWhite,
                                fontSize = 13.sp,
                                lineHeight = 18.sp
                            )
                            if (!turn.coachingFeedback.isNullOrBlank()) {
                                Surface(color = RadarDarkBg, shape = RoundedCornerShape(8.dp)) {
                                    Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            text = "ICAO Ekspert Bellik:",
                                            color = RadarCyan,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = turn.coachingFeedback,
                                            color = RadarTextGray,
                                            fontSize = 11.5.sp,
                                            lineHeight = 16.sp
                                        )
                                        if (!turn.idealExample.isNullOrBlank()) {
                                            Text(
                                                text = "Nusga: ${turn.idealExample}",
                                                color = RadarGreen,
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (state.isLoading) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(color = RadarCyan, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Text("Pilot jogaby we ICAO seljerişi taýýarlanýar...", color = RadarTextGray, fontSize = 12.sp)
                        }
                    }
                }

                if (!state.errorMessage.isNullOrBlank()) {
                    item {
                        Surface(
                            color = RadarRed.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, RadarRed)
                        ) {
                            Text(
                                text = "⚠ ${state.errorMessage}",
                                color = RadarRed,
                                fontSize = 12.sp,
                                modifier = Modifier.fillMaxWidth().padding(10.dp)
                            )
                        }
                    }
                }
            }

            if (state.suggestedQuickPhrases.isNotEmpty() && !state.isResolved) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    state.suggestedQuickPhrases.forEach { phrase ->
                        AssistChip(
                            onClick = {
                                controllerInput = if (controllerInput.isBlank()) phrase else "${controllerInput.trimEnd()}, $phrase"
                            },
                            label = { Text(phrase, fontSize = 10.5.sp, color = RadarCyan) },
                            colors = AssistChipDefaults.assistChipColors(containerColor = RadarCardElevated),
                            border = BorderStroke(1.dp, RadarCyan.copy(alpha = 0.35f))
                        )
                    }
                }
            }

            if (permissionNote != null || voiceError != null) {
                Text(
                    text = permissionNote ?: voiceError.orEmpty(),
                    color = RadarAmber,
                    fontSize = 10.5.sp
                )
            }

            if (state.isResolved) {
                Button(
                    onClick = {
                        voiceController.stopSpeaking()
                        onResetSim()
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = RadarGreen),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color.Black)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Krizis Tamamlandy! Täze Ssenariýa Başlat", color = Color.Black, fontWeight = FontWeight.Bold)
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            if (isListening) voiceController.stopListening()
                            else {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) startVoice() else micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        },
                        modifier = Modifier
                            .size(46.dp)
                            .background(
                                color = (if (isListening) RadarRed else RadarGreen).copy(alpha = 0.2f),
                                shape = RoundedCornerShape(10.dp)
                            )
                            .testTag("ai_live_ptt_btn")
                    ) {
                        Icon(
                            imageVector = if (isListening) Icons.Default.Stop else Icons.Default.Mic,
                            contentDescription = "Voice PTT",
                            tint = if (isListening) RadarRed else RadarGreen
                        )
                    }

                    OutlinedTextField(
                        value = controllerInput,
                        onValueChange = { controllerInput = it },
                        placeholder = {
                            Text("Roger Mayday, squawk 7700, descend 2700ft...", fontSize = 11.sp, color = RadarTextGray)
                        },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.labelMedium.copy(color = RadarTextWhite),
                        modifier = Modifier.weight(1f).testTag("ai_live_input")
                    )

                    IconButton(
                        onClick = {
                            if (controllerInput.isNotBlank() && !state.isLoading) {
                                val msg = controllerInput
                                controllerInput = ""
                                onSubmitTransmission(msg)
                            }
                        },
                        enabled = controllerInput.isNotBlank() && !state.isLoading,
                        modifier = Modifier
                            .size(46.dp)
                            .background(RadarCyan.copy(alpha = 0.2f), RoundedCornerShape(10.dp))
                            .testTag("ai_live_send_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Transmit", tint = RadarCyan)
                    }
                }
            }
        }
    }
}

@Composable
private fun EmergencyTabButton(
    title: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .height(44.dp)
            .clickable(onClick = onClick),
        color = if (selected) RadarRed.copy(alpha = 0.18f) else AtcSurface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, if (selected) RadarRed else RadarCyan.copy(alpha = 0.25f))
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
            Text(
                text = title,
                color = if (selected) RadarRed else RadarTextGray,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun InteractiveEmergencySimTab(
    scenario: EmergencySimScenario,
    evalResult: EmergencyEvaluationResult?,
    strategyAiState: AiStreamState,
    pointsMessage: String?,
    voiceController: AtcVoiceController,
    isSpeaking: Boolean,
    isListening: Boolean,
    voiceError: String?,
    onNextRandom: () -> Unit,
    onEvaluate: (String) -> Unit,
    onRequestAiEvaluation: (String) -> Unit,
    onClear: () -> Unit
) {
    val s = LocalAppStrings.current
    val context = LocalContext.current
    var strategyInput by remember(scenario.id) { mutableStateOf("") }
    var permissionDeniedNote by remember { mutableStateOf<String?>(null) }

    val startVoiceCapture: () -> Unit = {
        permissionDeniedNote = null
        voiceController.startListening(
            onPartialResult = { partial -> strategyInput = partial },
            onFinalResult = { finalText -> strategyInput = finalText }
        )
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startVoiceCapture()
        else permissionDeniedNote = "Mikrofon rugsady berilmedi. Meýilnamany ýazmaça girizip bilersiňiz."
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        val badgeColor = if (scenario.severity == "MAYDAY") RadarRed else RadarAmber
        Card(
            modifier = Modifier.fillMaxWidth().testTag("emergency_scenario_card"),
            colors = CardDefaults.cardColors(containerColor = AtcSurface),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.5.dp, badgeColor.copy(alpha = 0.7f))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = badgeColor.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = "⚠ ${scenario.severity} ALERT",
                            color = badgeColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            voiceController.stopSpeaking()
                            onNextRandom()
                        },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        border = BorderStroke(1.dp, RadarCyan),
                        modifier = Modifier.height(34.dp).testTag("randomize_emergency_btn")
                    ) {
                        Icon(Icons.Default.Shuffle, contentDescription = "Randomize", tint = RadarCyan, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(s.randomizeBtn, color = RadarCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Text(
                    text = scenario.title,
                    color = RadarTextWhite,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${scenario.callsign} • ${scenario.aircraftType} • ${scenario.position}",
                    color = RadarCyan,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = scenario.situationSummary,
                    color = RadarTextGray,
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )

                HorizontalDivider(color = badgeColor.copy(alpha = 0.25f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = s.pilotCallLabel,
                        color = RadarAmber,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedButton(
                        onClick = {
                            if (isSpeaking) voiceController.stopSpeaking()
                            else voiceController.speak(scenario.pilotTransmission)
                        },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        border = BorderStroke(1.dp, RadarAmber),
                        modifier = Modifier.height(32.dp).testTag("emergency_tts_btn")
                    ) {
                        Icon(
                            imageVector = if (isSpeaking) Icons.Default.Stop else Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = "Play Mayday Audio",
                            tint = RadarAmber,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (isSpeaking) s.stopAudio else s.listenPilot, color = RadarAmber, fontSize = 11.sp)
                    }
                }

                Text(
                    text = scenario.pilotTransmission,
                    style = MaterialTheme.typography.labelMedium,
                    color = RadarTextWhite,
                    lineHeight = 18.sp
                )
            }
        }

        Text(
            text = "ÇALT HEREKET ELEMENTLERI (basyp meýilnama goşuň):",
            color = RadarTextGray,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            scenario.quickStrategyTokens.forEach { token ->
                AssistChip(
                    onClick = {
                        strategyInput = if (strategyInput.isBlank()) token else "${strategyInput.trimEnd()}, $token"
                    },
                    label = {
                        Text(token, style = MaterialTheme.typography.labelSmall, color = RadarCyan)
                    },
                    colors = AssistChipDefaults.assistChipColors(containerColor = RadarCardElevated),
                    border = BorderStroke(1.dp, RadarCyan.copy(alpha = 0.3f))
                )
            }
        }

        Button(
            onClick = {
                if (isListening) {
                    voiceController.stopListening()
                } else {
                    val granted = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.RECORD_AUDIO
                    ) == PackageManager.PERMISSION_GRANTED
                    if (granted) startVoiceCapture()
                    else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("emergency_ptt_btn"),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isListening) RadarRed else RadarCardElevated
            ),
            border = BorderStroke(1.dp, if (isListening) RadarRed else RadarCyan),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(
                imageVector = if (isListening) Icons.Default.MicOff else Icons.Default.Mic,
                contentDescription = "Speak Strategy",
                tint = if (isListening) Color.White else RadarCyan,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (isListening) s.pttStop else s.emergencyPttStart,
                color = if (isListening) Color.White else RadarCyan,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            )
        }

        if (permissionDeniedNote != null || voiceError != null) {
            Text(
                text = permissionDeniedNote ?: voiceError ?: "",
                color = RadarAmber,
                fontSize = 11.sp
            )
        }

        OutlinedTextField(
            value = strategyInput,
            onValueChange = { strategyInput = it },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 110.dp)
                .testTag("emergency_strategy_input"),
            label = { Text(s.emergencyStrategyLabel) },
            placeholder = {
                Text(
                    "Roger Mayday, Squawk 7700, turn left heading 170, cleared ILS RWY 17R, ARFF alerted...",
                    fontSize = 12.sp,
                    color = RadarTextGray.copy(alpha = 0.55f)
                )
            },
            textStyle = MaterialTheme.typography.labelMedium.copy(color = RadarTextWhite, fontSize = 13.sp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = RadarRed,
                unfocusedBorderColor = RadarRed.copy(alpha = 0.35f),
                focusedContainerColor = RadarDarkBg,
                unfocusedContainerColor = RadarDarkBg,
                focusedLabelColor = RadarRed,
                unfocusedLabelColor = RadarTextGray
            ),
            trailingIcon = {
                if (strategyInput.isNotEmpty()) {
                    IconButton(onClick = {
                        strategyInput = ""
                        onClear()
                    }) {
                        Icon(Icons.Default.Clear, contentDescription = "Clear", tint = RadarTextGray)
                    }
                }
            }
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = { onEvaluate(strategyInput) },
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("evaluate_emergency_btn"),
                colors = ButtonDefaults.buttonColors(containerColor = RadarGreen),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = Color.Black, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(s.evaluateBtn25, color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }

            OutlinedButton(
                onClick = { onRequestAiEvaluation(strategyInput) },
                enabled = strategyInput.isNotBlank() && strategyAiState !is AiStreamState.Loading,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("ai_evaluate_emergency_btn"),
                border = BorderStroke(1.dp, RadarCyan),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = RadarCyan, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(s.aiEvaluateBtn, color = RadarCyan, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }

        if (!pointsMessage.isNullOrBlank()) {
            Surface(
                color = RadarGreen.copy(alpha = 0.16f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, RadarGreen.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth().testTag("emergency_points_banner")
            ) {
                Text(
                    text = "★ $pointsMessage",
                    color = RadarGreen,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }

        AnimatedVisibility(visible = evalResult != null) {
            evalResult?.let { res ->
                val accent = when {
                    res.passed -> RadarGreen
                    res.scorePercent >= 50 -> RadarAmber
                    else -> RadarRed
                }
                Card(
                    modifier = Modifier.fillMaxWidth().testTag("emergency_eval_card"),
                    colors = CardDefaults.cardColors(containerColor = AtcSurface),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.6f))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (res.passed) "✓ PROTOKOL ÜSTÜNLIKLI (+${res.pointsEarned} bal)"
                                else if (res.pointsEarned > 0) "⚠ ORTA NETIJE (+${res.pointsEarned} bal)"
                                else "✗ DÜZEDIŞ GEREK",
                                color = accent,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                            Surface(color = accent.copy(alpha = 0.2f), shape = RoundedCornerShape(8.dp)) {
                                Text(
                                    text = "${res.scorePercent}%",
                                    color = accent,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        res.safetyWarnings.forEach { warn ->
                            Surface(
                                color = RadarRed.copy(alpha = 0.18f),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, RadarRed.copy(alpha = 0.5f))
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.ReportProblem, contentDescription = null, tint = RadarRed, modifier = Modifier.size(18.dp))
                                    Text(warn, color = RadarTextWhite, fontSize = 12.sp)
                                }
                            }
                        }

                        res.checkResults.forEach { item ->
                            Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(
                                    imageVector = if (item.passed) Icons.Default.CheckCircle else Icons.Default.Cancel,
                                    contentDescription = null,
                                    tint = if (item.passed) RadarGreen else RadarRed,
                                    modifier = Modifier.size(16.dp).padding(top = 2.dp)
                                )
                                Column {
                                    Text(
                                        text = item.label,
                                        color = if (item.passed) RadarTextWhite else RadarRed,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    if (!item.passed) {
                                        Text(item.hint, color = RadarTextGray, fontSize = 11.sp)
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = RadarCyan.copy(alpha = 0.15f))
                        Text("Standart ICAO Çözgüt Nusgasy:", color = RadarCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Surface(color = RadarDarkBg, shape = RoundedCornerShape(8.dp)) {
                            Text(
                                text = "\"${res.modelSolution}\"",
                                style = MaterialTheme.typography.labelMedium,
                                color = RadarGreen,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            }
        }

        if (strategyAiState !is AiStreamState.Idle) {
            Card(
                modifier = Modifier.fillMaxWidth().testTag("emergency_ai_eval_card"),
                colors = CardDefaults.cardColors(containerColor = RadarCardElevated),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, RadarCyan.copy(alpha = 0.45f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = RadarCyan, modifier = Modifier.size(18.dp))
                        Text("Gemini AI Krizis Ekspert Bahasy", color = RadarCyan, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                    when (strategyAiState) {
                        is AiStreamState.Loading -> {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                CircularProgressIndicator(color = RadarCyan, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                Text("Awariýa çözgüdi ICAO protokoly boýunça seljerilýär...", color = RadarTextGray, fontSize = 12.sp)
                            }
                        }
                        is AiStreamState.Streaming -> Text(strategyAiState.text, color = RadarTextWhite, fontSize = 12.sp, lineHeight = 18.sp)
                        is AiStreamState.Success -> Text(strategyAiState.text, color = RadarTextWhite, fontSize = 12.sp, lineHeight = 18.sp)
                        is AiStreamState.Error -> Text("⚠ ${strategyAiState.message}", color = RadarRed, fontSize = 12.sp)
                        AiStreamState.Idle -> {}
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun AiEmergencyGeneratorTab(
    aiState: AiStreamState,
    onGenerateScenario: (String) -> Unit
) {
    var selectedTopic by remember { mutableStateOf("Engine Fire After Takeoff (RWY 35L)") }
    val topics = listOf(
        "Engine Fire After Takeoff (RWY 35L)",
        "Hydraulic System Total Failure Inbound UTAM",
        "Cabin Depressurization & Emergency Descent",
        "Landing Gear Unsafe Indication on ILS 35L",
        "Minimum Fuel & Diversion from UTAA to UTAM",
        "Unlawful Interference (Squawk 7500)"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        Text(
            text = "KRIZIS TEMASYNY SAÝLAŇ:",
            style = MaterialTheme.typography.labelSmall,
            color = RadarTextGray
        )
        Spacer(modifier = Modifier.height(8.dp))

        topics.forEach { topic ->
            val isSelected = selectedTopic == topic
            val cardColor = if (isSelected) RadarRed.copy(alpha = 0.16f) else AtcSurface
            val borderColor = if (isSelected) RadarRed else RadarCyan.copy(alpha = 0.2f)

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .clickable { selectedTopic = topic }
                    .testTag("topic_$topic"),
                colors = CardDefaults.cardColors(containerColor = cardColor),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, borderColor)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = topic,
                        color = RadarTextWhite,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    if (isSelected) {
                        Icon(Icons.Default.CheckCircle, contentDescription = "Selected", tint = RadarRed, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        val isLoading = aiState is AiStreamState.Loading
        Button(
            onClick = { onGenerateScenario(selectedTopic) },
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("generate_ai_button"),
            colors = ButtonDefaults.buttonColors(containerColor = RadarRed),
            shape = RoundedCornerShape(12.dp),
            enabled = !isLoading
        ) {
            if (isLoading) {
                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                Spacer(modifier = Modifier.width(8.dp))
                Text("AI Ssenariýa döredilýär...", color = Color.White, fontWeight = FontWeight.Bold)
            } else {
                Icon(imageVector = Icons.Default.AutoAwesome, contentDescription = "Generate", tint = Color.White)
                Spacer(modifier = Modifier.width(8.dp))
                Text("AI BILEN UTAM SSENARIÝA DÖRET", color = Color.White, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = AtcSurface),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, RadarRed.copy(alpha = 0.45f))
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(imageVector = Icons.Default.Warning, contentDescription = "Warning", tint = RadarRed, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("UTAM Dispetçer Hereket Meýilnamasy", color = RadarRed, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }

                when (aiState) {
                    is AiStreamState.Idle -> Text(
                        "Ýokardaky krizis temalarynyň birini saýlap, düwmä basyň. Gemini AI UTAM üçin real wagt awariýa tälim ssenariýasyny düzer.",
                        color = RadarTextGray, fontSize = 13.sp, lineHeight = 19.sp, modifier = Modifier.testTag("ai_scenario_text")
                    )
                    is AiStreamState.Loading -> Text(
                        "Firebase AI Logic (Gemini) bilen birikdirilýär...",
                        color = RadarAmber, fontSize = 13.sp, modifier = Modifier.testTag("ai_scenario_text")
                    )
                    is AiStreamState.Streaming -> Text(
                        aiState.text, color = RadarTextWhite, fontSize = 13.sp, lineHeight = 20.sp, modifier = Modifier.testTag("ai_scenario_text")
                    )
                    is AiStreamState.Success -> Text(
                        aiState.text, color = RadarTextWhite, fontSize = 13.sp, lineHeight = 20.sp, modifier = Modifier.testTag("ai_scenario_text")
                    )
                    is AiStreamState.Error -> Text(
                        "⚠ ${aiState.message}", color = RadarRed, fontSize = 13.sp, lineHeight = 19.sp, modifier = Modifier.testTag("ai_scenario_text")
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}
