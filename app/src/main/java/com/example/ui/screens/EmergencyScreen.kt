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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
    pointsMessage: String?,
    onNextRandomScenario: () -> Unit,
    onEvaluateStrategy: (String) -> Unit,
    onRequestAiEvaluation: (String) -> Unit,
    onGenerateTopicScenario: (String) -> Unit,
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
    var activeTab by remember { mutableIntStateOf(0) } // 0 = Interactive Sim, 1 = Free AI Generator
    var showQuickRef by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AtcBackground)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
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
                        contentDescription = s.backDesc,
                        tint = RadarCyan
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Column {
                    Text(
                        text = s.emergencyTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = RadarRed
                    )
                    Text(
                        text = s.emergencySubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = RadarTextGray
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

        Spacer(modifier = Modifier.height(12.dp))

        // Tab switcher
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            EmergencyTabButton(
                title = s.emergencyTabInteractive,
                selected = activeTab == 0,
                modifier = Modifier.weight(1f).testTag("tab_interactive_emergency"),
                onClick = { activeTab = 0 }
            )
            EmergencyTabButton(
                title = s.emergencyTabGenerator,
                selected = activeTab == 1,
                modifier = Modifier.weight(1f).testTag("tab_ai_generator"),
                onClick = { activeTab = 1 }
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (activeTab == 0) {
            InteractiveEmergencySimTab(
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
        } else {
            AiEmergencyGeneratorTab(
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
private fun EmergencyTabButton(
    title: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .height(48.dp)
            .clickable(onClick = onClick),
        color = if (selected) RadarRed.copy(alpha = 0.18f) else AtcSurface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, if (selected) RadarRed else RadarCyan.copy(alpha = 0.25f))
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
            Text(
                text = title,
                color = if (selected) RadarRed else RadarTextGray,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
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
        // Scenario Alert Card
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

        // Quick Action Strategy Tokens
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

        // Voice Push-to-Talk Button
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

        // Strategy Input Box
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

        // Evaluation Actions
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

        // Deterministic Checklist Evaluation Card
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

        // AI Strategy Examiner Result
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
