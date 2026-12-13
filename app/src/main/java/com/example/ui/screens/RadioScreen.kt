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
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.ai.AiStreamState
import com.example.i18n.LocalAppStrings
import com.example.model.*
import com.example.ui.theme.*
import com.example.voice.AtcVoiceController

@Composable
fun RadioScreen(
    phraseologyDrills: List<PhraseologyDrill>,
    quickDrills: List<RadioDrill>,
    selectedProtocol: AviationProtocol,
    validationResult: PhraseologyValidationResult?,
    aiState: AiStreamState,
    pointsMessage: String?,
    onSelectProtocol: (AviationProtocol) -> Unit,
    onValidatePhraseology: (PhraseologyDrill, String) -> Unit,
    onRequestAiReview: (PhraseologyDrill, String) -> Unit,
    onClearValidation: () -> Unit,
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
    var activeTab by remember { mutableIntStateOf(0) } // 0 = Voice & Typed Protocol Validator, 1 = Quick R/T Drills
    var showQuickRef by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AtcBackground)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp, vertical = 12.dp)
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
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("back_button")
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
                        text = s.radioTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = RadarCyan
                    )
                    Text(
                        text = s.radioSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = RadarTextGray
                    )
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = { showQuickRef = true },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    border = BorderStroke(1.dp, RadarAmber.copy(alpha = 0.6f)),
                    modifier = Modifier.testTag("radio_quick_ref_btn")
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
                if (isSpeaking || isListening) {
                    Surface(
                        color = (if (isListening) RadarRed else RadarGreen).copy(alpha = 0.2f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, if (isListening) RadarRed else RadarGreen)
                    ) {
                        Text(
                            text = if (isListening) "MIC ON" else "TX AUDIO",
                            color = if (isListening) RadarRed else RadarGreen,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Mode Tabs
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ModeTabButton(
                title = s.radioTabValidator,
                selected = activeTab == 0,
                modifier = Modifier.weight(1f).testTag("tab_validator"),
                onClick = { activeTab = 0 }
            )
            ModeTabButton(
                title = s.radioTabMcq,
                selected = activeTab == 1,
                modifier = Modifier.weight(1f).testTag("tab_mcq"),
                onClick = { activeTab = 1 }
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (activeTab == 0) {
            PhraseologyValidatorSection(
                drills = phraseologyDrills,
                selectedProtocol = selectedProtocol,
                validationResult = validationResult,
                aiState = aiState,
                pointsMessage = pointsMessage,
                voiceController = voiceController,
                isSpeaking = isSpeaking,
                isListening = isListening,
                voiceError = voiceError,
                onSelectProtocol = onSelectProtocol,
                onValidate = onValidatePhraseology,
                onRequestAiReview = onRequestAiReview,
                onClearValidation = onClearValidation
            )
        } else {
            QuickRadioQuizSection(
                drills = quickDrills,
                voiceController = voiceController,
                isSpeaking = isSpeaking
            )
        }
    }

    if (showQuickRef) {
        QuickReferenceBottomSheet(onDismiss = { showQuickRef = false })
    }
}

@Composable
private fun ModeTabButton(
    title: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .height(48.dp)
            .clickable(onClick = onClick),
        color = if (selected) RadarCyan.copy(alpha = 0.18f) else AtcSurface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, if (selected) RadarCyan else RadarCyan.copy(alpha = 0.2f))
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
            Text(
                text = title,
                color = if (selected) RadarCyan else RadarTextGray,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun PhraseologyValidatorSection(
    drills: List<PhraseologyDrill>,
    selectedProtocol: AviationProtocol,
    validationResult: PhraseologyValidationResult?,
    aiState: AiStreamState,
    pointsMessage: String?,
    voiceController: AtcVoiceController,
    isSpeaking: Boolean,
    isListening: Boolean,
    voiceError: String?,
    onSelectProtocol: (AviationProtocol) -> Unit,
    onValidate: (PhraseologyDrill, String) -> Unit,
    onRequestAiReview: (PhraseologyDrill, String) -> Unit,
    onClearValidation: () -> Unit
) {
    val s = LocalAppStrings.current
    val context = LocalContext.current
    var selectedFilter by remember { mutableStateOf("UTAM_ARRIVAL") }
    val filteredDrills = remember(drills, selectedFilter) {
        when (selectedFilter) {
            "UTAM_ARRIVAL" -> drills.filter { it.category == "UTAM_ARRIVAL" }.ifEmpty { drills }
            "RADAR" -> drills.filter { it.station.contains("Radar", ignoreCase = true) }.ifEmpty { drills }
            "TOWER" -> drills.filter { it.station.contains("Tower", ignoreCase = true) }.ifEmpty { drills }
            else -> drills
        }
    }
    var drillIndex by remember(selectedFilter) { mutableIntStateOf(0) }
    var userInput by remember { mutableStateOf("") }
    var permissionDeniedNote by remember { mutableStateOf<String?>(null) }
    val currentDrill = filteredDrills[drillIndex.coerceIn(0, filteredDrills.lastIndex)]

    val startVoiceCapture: () -> Unit = {
        permissionDeniedNote = null
        voiceController.startListening(
            onPartialResult = { partial -> userInput = partial },
            onFinalResult = { finalText -> userInput = finalText }
        )
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startVoiceCapture()
        } else {
            permissionDeniedNote = "Mikrofon rugsady berilmedi. Ýazmaça jogap girizip bilersiňiz."
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Drill Workflow Filter Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val filters = listOf(
                "UTAM_ARRIVAL" to "UTAM Geliş Sikli (TUA127)",
                "ALL" to "Ählisi (${drills.size})",
                "RADAR" to "Mary Radar (124.0)",
                "TOWER" to "Mary Tower (122.2)"
            )
            filters.forEach { (key, label) ->
                val isSel = selectedFilter == key
                FilterChip(
                    selected = isSel,
                    onClick = {
                        selectedFilter = key
                        drillIndex = 0
                        userInput = ""
                        onClearValidation()
                    },
                    label = {
                        Text(
                            text = label,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    modifier = Modifier.testTag("filter_${key.lowercase()}"),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = RadarCyan.copy(alpha = 0.22f),
                        selectedLabelColor = RadarCyan,
                        containerColor = AtcSurface,
                        labelColor = RadarTextGray
                    )
                )
            }
        }

        // Authentic UTAM Airspace & MSA Reference Card when UTAM Arrival Sequence is selected
        AnimatedVisibility(visible = selectedFilter == "UTAM_ARRIVAL") {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = RadarDarkBg,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, RadarAmber.copy(alpha = 0.4f))
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "UTAM MARY RADAR (124.0) & TOWER (122.2) PARAMETRLERI",
                        color = RadarAmber,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "• Zona: 60 km / FL150 çenli • TL: FL050 • QNH (Mbar/hPa)\n" +
                            "• Min. Howpsuz Beýiklik: 354° (RWY 35L) = 2,700 ft (SADAP 35A) | 174° (RWY 17R) = 2,100 ft (SADAP 17A)\n" +
                            "• Aşgabatdan FL110 (70–80 km) → 30 km Approach → 20 km Tower 122.2 → Vacate A/R1/R2 → Cross 35R/17L → Stand 1–9",
                        color = RadarTextGray,
                        fontSize = 11.sp,
                        lineHeight = 15.sp
                    )
                }
            }
        }

        // Protocol Selector (ICAO vs FAA)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AviationProtocol.entries.forEach { protocol ->
                val isSelected = selectedProtocol == protocol
                FilterChip(
                    selected = isSelected,
                    onClick = { onSelectProtocol(protocol) },
                    label = {
                        Text(
                            text = protocol.shortLabel + if (protocol == AviationProtocol.ICAO) " (UTAM)" else " (USA)",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = if (isSelected) Icons.Default.CheckCircle else Icons.Default.Public,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    modifier = Modifier.weight(1f).testTag("protocol_${protocol.name.lowercase()}"),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = RadarGreen.copy(alpha = 0.2f),
                        selectedLabelColor = RadarGreen,
                        selectedLeadingIconColor = RadarGreen,
                        containerColor = AtcSurface,
                        labelColor = RadarTextGray
                    )
                )
            }
        }

        // Scenario selector indicator & Next/Prev
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "DRILL ${drillIndex + 1} / ${filteredDrills.size} • ${currentDrill.station}",
                style = MaterialTheme.typography.labelMedium,
                color = RadarAmber
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(
                    onClick = {
                        voiceController.stopSpeaking()
                        drillIndex = if (drillIndex == 0) filteredDrills.lastIndex else drillIndex - 1
                        userInput = ""
                        onClearValidation()
                    },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    border = BorderStroke(1.dp, RadarCyan.copy(alpha = 0.3f)),
                    modifier = Modifier.height(36.dp).testTag("prev_drill_btn")
                ) {
                    Text(s.prevBtn, fontSize = 11.sp, color = RadarCyan)
                }
                OutlinedButton(
                    onClick = {
                        voiceController.stopSpeaking()
                        drillIndex = (drillIndex + 1) % filteredDrills.size
                        userInput = ""
                        onClearValidation()
                    },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    border = BorderStroke(1.dp, RadarCyan.copy(alpha = 0.3f)),
                    modifier = Modifier.height(36.dp).testTag("next_drill_btn")
                ) {
                    Text(s.nextBtn, fontSize = 11.sp, color = RadarCyan)
                }
            }
        }

        // Scenario Card with TTS Audio Playback
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = AtcSurface),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, RadarCyan.copy(alpha = 0.3f))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = RadarCyan.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = currentDrill.phase,
                            color = RadarCyan,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            if (isSpeaking) voiceController.stopSpeaking()
                            else voiceController.speak(currentDrill.pilotMessage)
                        },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        border = BorderStroke(1.dp, if (isSpeaking) RadarRed else RadarAmber),
                        modifier = Modifier.height(34.dp).testTag("listen_pilot_tts_btn")
                    ) {
                        Icon(
                            imageVector = if (isSpeaking) Icons.Default.Stop else Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = "Listen Pilot Audio",
                            tint = if (isSpeaking) RadarRed else RadarAmber,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isSpeaking) s.stopAudio else s.listenPilot,
                            color = if (isSpeaking) RadarRed else RadarAmber,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Text(
                    text = currentDrill.scenarioContext,
                    color = RadarTextGray,
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )
                HorizontalDivider(color = RadarCyan.copy(alpha = 0.15f))
                Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                        imageVector = Icons.Default.HeadsetMic,
                        contentDescription = "Pilot Transmission",
                        tint = RadarAmber,
                        modifier = Modifier.size(18.dp).padding(top = 2.dp)
                    )
                    Text(
                        text = currentDrill.pilotMessage,
                        style = MaterialTheme.typography.labelMedium,
                        color = RadarTextWhite,
                        lineHeight = 18.sp
                    )
                }
            }
        }

        // Quick-Insert Phraseology Chips
        Text(
            text = "ÇALT GOŞMAÇA SÖZLER (ýa-da mikrofony basyp gepläň):",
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
            currentDrill.quickTokens.forEach { token ->
                AssistChip(
                    onClick = {
                        userInput = if (userInput.isBlank()) token else "${userInput.trimEnd()} $token"
                    },
                    label = {
                        Text(
                            text = token,
                            style = MaterialTheme.typography.labelSmall,
                            color = RadarCyan
                        )
                    },
                    colors = AssistChipDefaults.assistChipColors(containerColor = RadarCardElevated),
                    border = BorderStroke(1.dp, RadarCyan.copy(alpha = 0.3f))
                )
            }
        }

        // Push-to-Talk Voice Control Bar
        Button(
            onClick = {
                if (isListening) {
                    voiceController.stopListening()
                } else {
                    val hasPermission = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.RECORD_AUDIO
                    ) == PackageManager.PERMISSION_GRANTED
                    if (hasPermission) {
                        startVoiceCapture()
                    } else {
                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("ptt_voice_btn"),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isListening) RadarRed else RadarCardElevated
            ),
            border = BorderStroke(1.dp, if (isListening) RadarRed else RadarCyan),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(
                imageVector = if (isListening) Icons.Default.MicOff else Icons.Default.Mic,
                contentDescription = "Push To Talk",
                tint = if (isListening) Color.White else RadarCyan,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (isListening) s.pttStop else s.pttStart,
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

        // ATC Radio Input Box
        OutlinedTextField(
            value = userInput,
            onValueChange = { userInput = it },
            modifier = Modifier
                .fillMaxWidth()
                .minHeight(104.dp)
                .testTag("phraseology_input"),
            label = { Text("R/T (${selectedProtocol.shortLabel})") },
            placeholder = {
                Text(
                    text = if (selectedProtocol == AviationProtocol.ICAO)
                        currentDrill.expectedIcaoExample
                    else
                        currentDrill.expectedFaaExample,
                    fontSize = 12.sp,
                    color = RadarTextGray.copy(alpha = 0.55f)
                )
            },
            textStyle = MaterialTheme.typography.labelMedium.copy(color = RadarTextWhite, fontSize = 13.sp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = RadarCyan,
                unfocusedBorderColor = RadarCyan.copy(alpha = 0.35f),
                focusedContainerColor = RadarDarkBg,
                unfocusedContainerColor = RadarDarkBg,
                focusedLabelColor = RadarCyan,
                unfocusedLabelColor = RadarTextGray
            ),
            trailingIcon = {
                if (userInput.isNotEmpty()) {
                    IconButton(onClick = {
                        userInput = ""
                        onClearValidation()
                    }) {
                        Icon(Icons.Default.Clear, contentDescription = "Clear", tint = RadarTextGray)
                    }
                }
            }
        )

        // Action Buttons: Protocol Validate (+15 pts) + AI Examiner
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = { onValidate(currentDrill, userInput) },
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("validate_phraseology_btn"),
                colors = ButtonDefaults.buttonColors(containerColor = RadarGreen),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = Color.Black, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(s.validateBtn15, color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }

            OutlinedButton(
                onClick = { onRequestAiReview(currentDrill, userInput) },
                enabled = userInput.isNotBlank() && aiState !is AiStreamState.Loading,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("ai_phraseology_btn"),
                border = BorderStroke(1.dp, RadarCyan),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = RadarCyan, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(s.aiExpertBtn, color = RadarCyan, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }

        if (!pointsMessage.isNullOrBlank()) {
            Surface(
                color = RadarGreen.copy(alpha = 0.16f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, RadarGreen.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth().testTag("phraseology_points_banner")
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

        // Deterministic Validation Result Card
        AnimatedVisibility(visible = validationResult != null) {
            validationResult?.let { res ->
                val accentColor = when {
                    res.isCompliant -> RadarGreen
                    res.scorePercent >= 60 -> RadarAmber
                    else -> RadarRed
                }
                Card(
                    modifier = Modifier.fillMaxWidth().testTag("validation_result_card"),
                    colors = CardDefaults.cardColors(containerColor = AtcSurface),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.6f))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (res.isCompliant) "✓ PROTOKOLA LAÝYK (COMPLIANT)" else "⚠ DÜZEDIŞ GEREK",
                                color = accentColor,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                            Surface(
                                color = accentColor.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "${res.scorePercent}%",
                                    color = accentColor,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        res.criticalWarnings.forEach { warn ->
                            Surface(
                                color = RadarRed.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, RadarRed.copy(alpha = 0.5f))
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.ReportProblem, contentDescription = null, tint = RadarRed, modifier = Modifier.size(18.dp))
                                    Text(text = warn, color = RadarTextWhite, fontSize = 12.sp)
                                }
                            }
                        }

                        res.ruleEvaluations.forEach { eval ->
                            Row(
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (eval.passed) Icons.Default.CheckCircle else Icons.Default.Cancel,
                                    contentDescription = null,
                                    tint = if (eval.passed) RadarGreen else RadarRed,
                                    modifier = Modifier.size(16.dp).padding(top = 2.dp)
                                )
                                Column {
                                    Text(
                                        text = eval.label,
                                        color = if (eval.passed) RadarTextWhite else RadarRed,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    if (!eval.passed) {
                                        Text(
                                            text = eval.hint,
                                            color = RadarTextGray,
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = RadarCyan.copy(alpha = 0.15f))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Standart Nusga (${selectedProtocol.shortLabel}):",
                                color = RadarCyan,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                            TextButton(
                                onClick = { voiceController.speak(res.referenceTransmission) },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Speak Standard", tint = RadarGreen, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Nusgany Diňle", color = RadarGreen, fontSize = 11.sp)
                            }
                        }
                        Surface(
                            color = RadarDarkBg,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "\"${res.referenceTransmission}\"",
                                style = MaterialTheme.typography.labelMedium,
                                color = RadarGreen,
                                modifier = Modifier.padding(10.dp)
                            )
                        }

                        Text(
                            text = "ℹ ICAO vs FAA: ${res.protocolNote}",
                            color = RadarTextGray,
                            fontSize = 11.sp,
                            lineHeight = 15.sp
                        )
                    }
                }
            }
        }

        // AI Examiner Streaming Feedback
        if (aiState !is AiStreamState.Idle) {
            Card(
                modifier = Modifier.fillMaxWidth().testTag("ai_phraseology_card"),
                colors = CardDefaults.cardColors(containerColor = RadarCardElevated),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, RadarCyan.copy(alpha = 0.45f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = RadarCyan, modifier = Modifier.size(18.dp))
                        Text(
                            text = "AI ICAO/FAA Ekspert Barlagy",
                            color = RadarCyan,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                    when (aiState) {
                        is AiStreamState.Loading -> {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                CircularProgressIndicator(color = RadarCyan, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                Text("Gemini AI protokol boýunça seljerýär...", color = RadarTextGray, fontSize = 12.sp)
                            }
                        }
                        is AiStreamState.Streaming -> {
                            Text(text = aiState.text, color = RadarTextWhite, fontSize = 12.sp, lineHeight = 18.sp)
                        }
                        is AiStreamState.Success -> {
                            Text(text = aiState.text, color = RadarTextWhite, fontSize = 12.sp, lineHeight = 18.sp)
                        }
                        is AiStreamState.Error -> {
                            Text(text = "⚠ ${aiState.message}", color = RadarRed, fontSize = 12.sp)
                        }
                        AiStreamState.Idle -> {}
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

private fun Modifier.minHeight(dp: Dp) = this.heightIn(min = dp)

@Composable
private fun QuickRadioQuizSection(
    drills: List<RadioDrill>,
    voiceController: AtcVoiceController,
    isSpeaking: Boolean
) {
    var selectedDrillIndex by remember { mutableIntStateOf(0) }
    var userChoice by remember { mutableStateOf<Int?>(null) }
    var showResult by remember { mutableStateOf(false) }

    val currentDrill = drills.getOrNull(selectedDrillIndex) ?: return

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${currentDrill.phase} • ${currentDrill.frequency}",
                color = RadarAmber,
                style = MaterialTheme.typography.labelMedium
            )
            Text(
                text = "Drill ${selectedDrillIndex + 1}/${drills.size}",
                color = RadarGreen,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = AtcSurface),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, RadarCyan.copy(alpha = 0.3f))
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = currentDrill.pilotMessage,
                    color = RadarTextWhite,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    lineHeight = 20.sp
                )
                OutlinedButton(
                    onClick = {
                        if (isSpeaking) voiceController.stopSpeaking()
                        else voiceController.speak(currentDrill.pilotMessage)
                    },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    border = BorderStroke(1.dp, RadarAmber),
                    modifier = Modifier.height(34.dp).testTag("mcq_listen_tts_btn")
                ) {
                    Icon(
                        imageVector = if (isSpeaking) Icons.Default.Stop else Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = "Listen Pilot Call",
                        tint = RadarAmber,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isSpeaking) "Duruz" else "Sesli Diňle",
                        color = RadarAmber,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "DOGRY DISPETÇER JOGABYNY SAÝLAŇ:",
            color = RadarTextGray,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(8.dp))

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            itemsIndexed(currentDrill.options) { index, option ->
                val isSelected = userChoice == index
                val isCorrect = index == currentDrill.correctIndex

                val borderColor = when {
                    showResult && isCorrect -> RadarGreen
                    showResult && isSelected && !isCorrect -> RadarRed
                    isSelected -> RadarCyan
                    else -> RadarCyan.copy(alpha = 0.2f)
                }

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            if (!showResult) {
                                userChoice = index
                                showResult = true
                            }
                        }
                        .testTag("option_$index"),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isSelected) AtcPrimary.copy(alpha = 0.1f) else AtcSurface
                    ),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, borderColor)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${index + 1}.",
                            color = RadarCyan,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.width(24.dp)
                        )
                        Text(
                            text = option,
                            color = RadarTextWhite,
                            fontSize = 13.sp,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        if (showResult) {
            Spacer(modifier = Modifier.height(8.dp))
            val passed = userChoice == currentDrill.correctIndex
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (passed) RadarGreen.copy(alpha = 0.15f) else RadarRed.copy(alpha = 0.15f)
                ),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, if (passed) RadarGreen else RadarRed)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = if (passed) "✓ DOGRY (Correct Phraseology)" else "✗ ÝALŇYŞ (Incorrect Phraseology)",
                        color = if (passed) RadarGreen else RadarRed,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(text = currentDrill.explanation, color = RadarTextWhite, fontSize = 12.sp)
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = {
                    userChoice = null
                    showResult = false
                    selectedDrillIndex = (selectedDrillIndex + 1) % drills.size
                },
                modifier = Modifier.fillMaxWidth().height(48.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AtcPrimary)
            ) {
                Text("INDIKI DRILL (Next Drill)", color = Color.Black, fontWeight = FontWeight.Bold)
            }
        }
    }
}
