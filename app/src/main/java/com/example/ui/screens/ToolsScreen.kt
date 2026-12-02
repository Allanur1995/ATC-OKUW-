package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.UtamTrainingRepository
import com.example.i18n.LocalAppStrings
import com.example.model.FlightStrip
import com.example.model.StripStatus
import com.example.ui.theme.*
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun ToolsScreen(
    flightStrips: List<FlightStrip>,
    onCycleStripStatus: (String) -> Unit,
    onAddFlightStrip: (String, String, String, String, String) -> Unit,
    onBack: () -> Unit
) {
    val s = LocalAppStrings.current
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf(s.toolsTabStrips, s.toolsTabCalc, s.toolsTabUtam, s.toolsTabIcao)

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
            verticalAlignment = Alignment.CenterVertically
        ) {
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
                    text = s.toolsTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = RadarPurple
                )
                Text(
                    text = s.toolsSubtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = RadarTextGray
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Scrollable tab selector
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            tabs.forEachIndexed { idx, title ->
                val isSelected = selectedTab == idx
                Surface(
                    modifier = Modifier
                        .height(42.dp)
                        .clickable { selectedTab = idx }
                        .testTag("tools_tab_$idx"),
                    color = if (isSelected) RadarPurple.copy(alpha = 0.22f) else AtcSurface,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, if (isSelected) RadarPurple else RadarCyan.copy(alpha = 0.2f))
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
                        Text(
                            text = title,
                            color = if (isSelected) RadarPurple else RadarTextGray,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        when (selectedTab) {
            0 -> FlightStripsTab(flightStrips, onCycleStripStatus, onAddFlightStrip)
            1 -> CalculatorsTab()
            2 -> UtamBriefingTab()
            3 -> IcaoReferenceTab()
        }
    }
}

@Composable
private fun FlightStripsTab(
    strips: List<FlightStrip>,
    onCycleStatus: (String) -> Unit,
    onAddStrip: (String, String, String, String, String) -> Unit
) {
    var showAddForm by remember { mutableStateOf(false) }
    var callsign by remember { mutableStateOf("") }
    var acType by remember { mutableStateOf("B738/M") }
    var route by remember { mutableStateOf("UTAM TELMI35D UTAA") }
    var rwy by remember { mutableStateOf("35L") }
    var fl by remember { mutableStateOf("FL320") }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "ELEKTRON UÇUŞ ZOLAKLARY (Tap strip to update)",
                color = RadarTextGray,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
            TextButton(onClick = { showAddForm = !showAddForm }) {
                Icon(
                    imageVector = if (showAddForm) Icons.Default.Close else Icons.Default.Add,
                    contentDescription = null,
                    tint = RadarCyan,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(if (showAddForm) "Ýap" else "Täze Strip", color = RadarCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }

        if (showAddForm) {
            Card(
                modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                colors = CardDefaults.cardColors(containerColor = RadarCardElevated),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, RadarCyan.copy(alpha = 0.4f))
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = callsign,
                            onValueChange = { callsign = it },
                            label = { Text("Callsign (e.g. TUA405)", fontSize = 11.sp) },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = acType,
                            onValueChange = { acType = it },
                            label = { Text("Type", fontSize = 11.sp) },
                            modifier = Modifier.weight(0.7f),
                            singleLine = true
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = route,
                            onValueChange = { route = it },
                            label = { Text("Route / SID", fontSize = 11.sp) },
                            modifier = Modifier.weight(1.2f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = fl,
                            onValueChange = { fl = it },
                            label = { Text("RFL", fontSize = 11.sp) },
                            modifier = Modifier.weight(0.6f),
                            singleLine = true
                        )
                    }
                    Button(
                        onClick = {
                            onAddStrip(callsign, acType, route, rwy, fl)
                            callsign = ""
                            showAddForm = false
                        },
                        modifier = Modifier.fillMaxWidth().height(44.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = RadarGreen)
                    ) {
                        Text("STRIP GOŞ", color = Color.Black, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(strips, key = { it.id }) { strip ->
                val statusColor = when (strip.status) {
                    StripStatus.PENDING -> RadarAmber
                    StripStatus.CLEARED -> RadarCyan
                    StripStatus.AIRBORNE -> RadarGreen
                    StripStatus.HANDOFF -> RadarTextGray
                }
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onCycleStatus(strip.id) }
                        .testTag("strip_${strip.callsign}"),
                    colors = CardDefaults.cardColors(containerColor = AtcSurface),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, statusColor.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(strip.callsign, style = MaterialTheme.typography.labelMedium, color = RadarTextWhite, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                Text(strip.aircraftType, color = RadarTextGray, fontSize = 11.sp)
                                Text("SQ:${strip.squawk}", style = MaterialTheme.typography.labelSmall, color = RadarAmber)
                            }
                            Text(strip.route, style = MaterialTheme.typography.labelSmall, color = RadarCyan)
                            Text("RWY ${strip.runway} • ${strip.requestedFl} • ${strip.remark}", color = RadarTextGray, fontSize = 11.sp)
                        }
                        Surface(
                            color = statusColor.copy(alpha = 0.18f),
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.dp, statusColor)
                        ) {
                            Text(
                                text = strip.status.label,
                                color = statusColor,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalculatorsTab() {
    var currentFlInput by remember { mutableStateOf("320") }
    var targetAltInput by remember { mutableStateOf("4000") }
    var groundSpeedInput by remember { mutableStateOf("420") }

    var windDirInput by remember { mutableStateOf("320") }
    var windSpeedKtInput by remember { mutableStateOf("18") }
    var qnhInput by remember { mutableStateOf("1018") }

    // TOD math (3:1 rule)
    val currentAltFt = (currentFlInput.toIntOrNull() ?: 320) * 100
    val targetAltFt = targetAltInput.toIntOrNull() ?: 4000
    val gsKt = groundSpeedInput.toIntOrNull() ?: 420
    val altToLose = (currentAltFt - targetAltFt).coerceAtLeast(0)
    val todNm = (altToLose / 1000.0) * 3.0
    val descentFpm = gsKt * 5

    // UTAM Wind math (Runways 170° vs 350°)
    val windDir = (windDirInput.toIntOrNull() ?: 320).coerceIn(0, 360)
    val windSpd = (windSpeedKtInput.toIntOrNull() ?: 0).coerceAtLeast(0)
    val angleTo350 = Math.toRadians((windDir - 350).toDouble())
    val headwind35 = (windSpd * cos(angleTo350)).roundToInt()
    val crosswind35 = abs(windSpd * sin(angleTo350)).roundToInt()
    val recommendedRwy = if (headwind35 >= 0) "RWY 35L / 35R (ILS 111.50)" else "RWY 17R / 17L"

    // Pressure Altitude at UTAM (Elev 728ft)
    val qnh = qnhInput.toIntOrNull() ?: 1013
    val pressureAlt = UtamTrainingRepository.AIRPORT_ELEVATION_FT + ((1013 - qnh) * 27)
    val qfeApprox = qnh - (UtamTrainingRepository.AIRPORT_ELEVATION_FT / 27)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. UTAM Crosswind & Active Runway Calculator
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = AtcSurface),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, RadarCyan.copy(alpha = 0.35f))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "UTAM ÝEL & IŞJEŇ ZOLAK (170° / 350°)",
                    color = RadarCyan,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = windDirInput,
                        onValueChange = { windDirInput = it },
                        label = { Text("Ýel ugry (°)", fontSize = 11.sp) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = windSpeedKtInput,
                        onValueChange = { windSpeedKtInput = it },
                        label = { Text("Tizlik (kt)", fontSize = 11.sp) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }
                Surface(color = RadarDarkBg, shape = RoundedCornerShape(10.dp)) {
                    Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Maslahat berilýän zolak: $recommendedRwy", color = RadarGreen, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text(
                            text = "RWY 35 garşy ýel (Headwind): $headwind35 kt | Gapdal ýel (Crosswind): $crosswind35 kt",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (crosswind35 > 20) RadarRed else RadarTextWhite
                        )
                    }
                }
            }
        }

        // 2. Top of Descent (TOD) Calculator
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = AtcSurface),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, RadarGreen.copy(alpha = 0.35f))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "TOP OF DESCENT (3:1 DÜZGÜNI)",
                    color = RadarGreen,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = currentFlInput,
                        onValueChange = { currentFlInput = it },
                        label = { Text("Häzirki FL", fontSize = 11.sp) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = targetAltInput,
                        onValueChange = { targetAltInput = it },
                        label = { Text("Maksat (ft)", fontSize = 11.sp) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = groundSpeedInput,
                        onValueChange = { groundSpeedInput = it },
                        label = { Text("GS (kt)", fontSize = 11.sp) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }
                Surface(color = RadarDarkBg, shape = RoundedCornerShape(10.dp)) {
                    Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Peseliş başlangyjy (TOD): ${"%.1f".format(todNm)} NM", color = RadarCyan, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text("Gerekli dik tizlik (V/S): ~$descentFpm ft/min", style = MaterialTheme.typography.labelSmall, color = RadarTextWhite)
                    }
                }
            }
        }

        // 3. UTAM QNH / QFE / Pressure Altitude
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = AtcSurface),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, RadarAmber.copy(alpha = 0.35f))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "UTAM QNH / QFE / BASYŞ BEÝIKLIGI (ELEV 728 FT)",
                    color = RadarAmber,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
                OutlinedTextField(
                    value = qnhInput,
                    onValueChange = { qnhInput = it },
                    label = { Text("QNH (hPa)", fontSize = 11.sp) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Surface(color = RadarDarkBg, shape = RoundedCornerShape(10.dp)) {
                    Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("UTAM Pressure Altitude: $pressureAlt ft", color = RadarAmber, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text("Takmyny QFE: ~$qfeApprox hPa | Transition Alt: ${UtamTrainingRepository.TRANSITION_ALT_FT} ft", style = MaterialTheme.typography.labelSmall, color = RadarTextWhite)
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun UtamBriefingTab() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = AtcSurface),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, RadarCyan.copy(alpha = 0.35f))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("MARY HALKARA HOWA MENZILI (UTAM / MYP)", color = RadarCyan, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text("ARP Koordinatlary: 37°37'18\"N, 061°53'47\"E", color = RadarTextWhite, fontSize = 12.sp)
                Text("Deňiz derejesinden beýikligi: 728 ft (222 m) | TA: 6,000 ft", color = RadarTextGray, fontSize = 12.sp)
            }
        }

        Text("UÇUŞ-GONUŞ ZOLAKLARY (RUNWAYS)", style = MaterialTheme.typography.labelSmall, color = RadarTextGray)
        UtamTrainingRepository.utamRunways.forEach { rwy ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = AtcSurface),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, RadarGreen.copy(alpha = 0.3f))
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("RWY ${rwy.designator}", color = RadarGreen, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text(rwy.trueHeading, style = MaterialTheme.typography.labelSmall, color = RadarCyan)
                    }
                    Text(rwy.dimensions, color = RadarTextWhite, fontSize = 12.sp)
                    Text("${rwy.surface} • ${rwy.ilsFrequency}", color = RadarTextGray, fontSize = 11.sp)
                }
            }
        }

        Text("ARAGATNAŞYK ÝYGYLYKLARY (FREQUENCIES)", style = MaterialTheme.typography.labelSmall, color = RadarTextGray)
        UtamTrainingRepository.utamFrequencies.forEach { freq ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = AtcSurface),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, RadarAmber.copy(alpha = 0.25f))
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("${freq.unit} (${freq.callsign})", color = RadarTextWhite, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text(freq.notes, color = RadarTextGray, fontSize = 11.sp)
                    }
                    Text(freq.frequency, style = MaterialTheme.typography.labelMedium, color = RadarAmber, fontWeight = FontWeight.Bold)
                }
            }
        }

        Text("UTAM SID / STAR GEÇIŞ NOKATLARY", style = MaterialTheme.typography.labelSmall, color = RadarTextGray)
        Surface(color = AtcSurface, shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, RadarCyan.copy(alpha = 0.25f))) {
            Text(
                text = "ARKEK • BASVO • EKDIN • GINET • LUNEB • MIVNA • NELIN • PEMER • PESOK • SADAP • SUVOG • TELMI (17D/35D & 17A/35A)",
                style = MaterialTheme.typography.labelMedium,
                color = RadarCyan,
                modifier = Modifier.padding(12.dp),
                lineHeight = 18.sp
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun IcaoReferenceTab() {
    val phonetic = listOf(
        "A – Alfa", "B – Bravo", "C – Charlie", "D – Delta", "E – Echo", "F – Foxtrot",
        "G – Golf", "H – Hotel", "I – India", "J – Juliett", "K – Kilo", "L – Lima",
        "M – Mike", "N – November", "O – Oscar", "P – Papa", "Q – Quebec", "R – Romeo",
        "S – Sierra", "T – Tango", "U – Uniform", "V – Victor", "W – Whiskey", "X – X-ray",
        "Y – Yankee", "Z – Zulu"
    )
    val squawks = listOf(
        "7500" to "Bikanun goşulyşma / Hijacking",
        "7600" to "Radio aragatnaşyk kesilmegi (NORDO)",
        "7700" to "Umumy awariýa / MAYDAY",
        "2000" to "IFR uçuşynda kod berilmedik ýagdaý",
        "7000" to "VFR uçuşy (ICAO standart)"
    )
    val lightSignals = listOf(
        "Durnukly Ýaşyl (Steady Green)" to "Uçmaga / Gonmaga rugsat berildi",
        "Ýalpyldaýan Ýaşyl (Flashing Green)" to "Taksi üçin rugsat / Aerodroma gaýt",
        "Durnukly Gyzyl (Steady Red)" to "Dur (Stop) / Beýleki uçara ýol ber",
        "Ýalpyldaýan Gyzyl (Flashing Red)" to "Zolagy boşat / Menzil howply, gonma!",
        "Ýalpyldaýan Ak (Flashing White)" to "Başlangyç duralga gaýt"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("TRANSPONDER (SQUAWK) KODLARY", style = MaterialTheme.typography.labelSmall, color = RadarRed)
        squawks.forEach { (code, desc) ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(AtcSurface, RoundedCornerShape(10.dp))
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(code, style = MaterialTheme.typography.labelMedium, color = RadarRed, fontWeight = FontWeight.Bold)
                Text(desc, color = RadarTextWhite, fontSize = 12.sp)
            }
        }

        Text("ATC ÝAGTYLYK DUÝDURYŞLARY (LIGHT GUN)", style = MaterialTheme.typography.labelSmall, color = RadarAmber)
        lightSignals.forEach { (sig, meaning) ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(AtcSurface, RoundedCornerShape(10.dp))
                    .padding(12.dp)
            ) {
                Text(sig, color = RadarAmber, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text(meaning, color = RadarTextWhite, fontSize = 12.sp)
            }
        }

        Text("ICAO FONETIK ELIPBIÝI (ALPHABET)", style = MaterialTheme.typography.labelSmall, color = RadarCyan)
        Surface(
            color = AtcSurface,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, RadarCyan.copy(alpha = 0.25f))
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                phonetic.chunked(2).forEach { pair ->
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Text(pair[0], style = MaterialTheme.typography.labelMedium, color = RadarTextWhite, modifier = Modifier.weight(1f))
                        if (pair.size > 1) {
                            Text(pair[1], style = MaterialTheme.typography.labelMedium, color = RadarTextWhite, modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
    }
}
