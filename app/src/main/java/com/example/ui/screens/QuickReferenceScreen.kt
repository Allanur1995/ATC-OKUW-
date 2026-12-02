package com.example.ui.screens

import androidx.compose.animation.animateColor
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.IcaoPhoneticHelper
import com.example.data.PhoneticEvaluationResult
import com.example.data.QuickRefTab
import com.example.data.QuickReferenceRepository
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppStrings
import com.example.ui.theme.*
import com.example.voice.AtcVoiceController

@Composable
fun QuickReferenceScreen(onBack: () -> Unit) {
    val s = LocalAppStrings.current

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
                        text = s.quickRefTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = RadarCyan
                    )
                    Text(
                        text = s.quickRefSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = RadarTextGray,
                        maxLines = 1
                    )
                }
            }
            Surface(
                color = RadarGreen.copy(alpha = 0.16f),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, RadarGreen.copy(alpha = 0.45f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.OfflinePin,
                        contentDescription = s.quickRefOfflineBadge,
                        tint = RadarGreen,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "OFFLINE",
                        color = RadarGreen,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        QuickReferenceContent(modifier = Modifier.fillMaxSize())
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickReferenceBottomSheet(onDismiss: () -> Unit) {
    val s = LocalAppStrings.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = AtcBackground,
        contentColor = RadarTextWhite,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.86f)
                .padding(horizontal = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.MenuBook,
                        contentDescription = s.quickRefTitle,
                        tint = RadarCyan
                    )
                    Column {
                        Text(
                            text = s.quickRefTitle,
                            color = RadarCyan,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        Text(
                            text = s.quickRefOfflineBadge,
                            color = RadarGreen,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text(s.closeBtn, color = RadarAmber, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            QuickReferenceContent(modifier = Modifier.fillMaxSize())
        }
    }
}

@Composable
fun QuickReferenceContent(modifier: Modifier = Modifier) {
    val s = LocalAppStrings.current
    var activeTab by remember { mutableStateOf(QuickRefTab.ICAO_TABLES) }
    var abbrQuery by remember { mutableStateOf("") }
    var abbrCategory by remember { mutableStateOf("ALL") }

    Column(modifier = modifier) {
        // 4 Tab Pills (horizontally scrollable so labels stay clean on compact screens)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            QuickRefTabButton(
                label = s.quickRefTabPhonetic,
                selected = activeTab == QuickRefTab.PHONETIC_PRACTICE,
                color = RadarPurple,
                modifier = Modifier.widthIn(min = 104.dp).testTag("qref_tab_phonetic"),
                onClick = { activeTab = QuickRefTab.PHONETIC_PRACTICE }
            )
            QuickRefTabButton(
                label = s.quickRefTabIcao,
                selected = activeTab == QuickRefTab.ICAO_TABLES,
                color = RadarCyan,
                modifier = Modifier.widthIn(min = 100.dp).testTag("qref_tab_icao"),
                onClick = { activeTab = QuickRefTab.ICAO_TABLES }
            )
            QuickRefTabButton(
                label = s.quickRefTabLightGun,
                selected = activeTab == QuickRefTab.LIGHT_GUN,
                color = RadarGreen,
                modifier = Modifier.widthIn(min = 96.dp).testTag("qref_tab_lightgun"),
                onClick = { activeTab = QuickRefTab.LIGHT_GUN }
            )
            QuickRefTabButton(
                label = s.quickRefTabAbbr,
                selected = activeTab == QuickRefTab.ABBREVIATIONS,
                color = RadarAmber,
                modifier = Modifier.widthIn(min = 104.dp).testTag("qref_tab_abbr"),
                onClick = { activeTab = QuickRefTab.ABBREVIATIONS }
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        when (activeTab) {
            QuickRefTab.PHONETIC_PRACTICE -> PhoneticPracticeSection(s.language)
            QuickRefTab.ICAO_TABLES -> IcaoStandardTablesSection(s.language)
            QuickRefTab.LIGHT_GUN -> LightGunSignalsSection(s.language)
            QuickRefTab.ABBREVIATIONS -> AbbreviationsSection(
                language = s.language,
                query = abbrQuery,
                onQueryChange = { abbrQuery = it },
                selectedCategory = abbrCategory,
                onSelectCategory = { abbrCategory = it }
            )
        }
    }
}

@Composable
private fun QuickRefTabButton(
    label: String,
    selected: Boolean,
    color: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .height(44.dp)
            .clickable(onClick = onClick),
        color = if (selected) color.copy(alpha = 0.2f) else AtcSurface,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, if (selected) color else color.copy(alpha = 0.25f))
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
            Text(
                text = label,
                color = if (selected) color else RadarTextGray,
                fontSize = 11.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun IcaoStandardTablesSection(language: AppLanguage) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 16.dp)
    ) {
        // 1. Emergency & Special SSR Squawk Codes
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = AtcSurface),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, RadarRed.copy(alpha = 0.4f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = when (language) {
                            AppLanguage.TM -> "SSR TRANSPONDER KODLARY (SQUAWK)"
                            AppLanguage.RU -> "СПЕЦИАЛЬНЫЕ КОДЫ ОТВЕТЧИКА (SQUAWK)"
                            AppLanguage.EN -> "SPECIAL SSR TRANSPONDER CODES (SQUAWK)"
                        },
                        color = RadarRed,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                    QuickReferenceRepository.squawkCodes.forEach { sq ->
                        val desc = when (language) {
                            AppLanguage.TM -> sq.meaningTm
                            AppLanguage.RU -> sq.meaningRu
                            AppLanguage.EN -> sq.meaningEn
                        }
                        Surface(
                            color = RadarDarkBg,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(
                                1.dp,
                                (if (sq.isEmergency) RadarRed else RadarCyan).copy(alpha = 0.25f)
                            )
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    color = (if (sq.isEmergency) RadarRed else RadarCyan).copy(alpha = 0.18f),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = sq.code,
                                        color = if (sq.isEmergency) RadarRed else RadarCyan,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                                Text(
                                    text = desc,
                                    color = RadarTextWhite,
                                    fontSize = 12.sp,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. Wake Turbulence Separation Minima (ICAO Doc 4444)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = AtcSurface),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, RadarAmber.copy(alpha = 0.4f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = when (language) {
                            AppLanguage.TM -> "TURBULENTLIK INTERWALLARY (WAKE TURBULENCE)"
                            AppLanguage.RU -> "МИНИМУМЫ ЭШЕЛОНИРОВАНИЯ ПО СПУТНОМУ СЛЕДУ"
                            AppLanguage.EN -> "ICAO WAKE TURBULENCE SEPARATION MINIMA"
                        },
                        color = RadarAmber,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                    QuickReferenceRepository.wakeTurbulenceRules.forEach { rule ->
                        Surface(color = RadarDarkBg, shape = RoundedCornerShape(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(rule.categoryPair, color = RadarTextWhite, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    Text(rule.notes, color = RadarTextGray, fontSize = 10.sp)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    BadgeChip(text = rule.radarNm, color = RadarCyan)
                                    BadgeChip(text = rule.departureTime, color = RadarAmber)
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. RVSM Semicircular Cruising Levels & UTAM TA/TL
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = AtcSurface),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, RadarGreen.copy(alpha = 0.4f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = when (language) {
                            AppLanguage.TM -> "RVSM EŞELON TABLISASY & UTAM TA/TL"
                            AppLanguage.RU -> "ПОЛУКРУГОВАЯ СИСТЕМА ЭШЕЛОНИРОВАНИЯ (RVSM)"
                            AppLanguage.EN -> "SEMICIRCULAR CRUISING LEVELS (RVSM & UTAM)"
                        },
                        color = RadarGreen,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                    QuickReferenceRepository.cruisingLevels.forEach { (track, std, rvsm) ->
                        Surface(color = RadarDarkBg, shape = RoundedCornerShape(8.dp)) {
                            Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(track, color = RadarGreen, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                Text(std, color = RadarTextWhite, fontSize = 11.sp)
                                Text(rvsm, color = RadarCyan, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        }

        // 4. ICAO Phonetic Alphabet & Numerals
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = AtcSurface),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, RadarCyan.copy(alpha = 0.4f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = when (language) {
                            AppLanguage.TM -> "ICAO FONETIKI ELIPBIÝI WE SANLAR"
                            AppLanguage.RU -> "ФОНЕТИЧЕСКИЙ АЛФАВИТ ICAO И ЦИФРЫ"
                            AppLanguage.EN -> "ICAO PHONETIC ALPHABET & NUMERALS"
                        },
                        color = RadarCyan,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                    // Compact 2-column grid for alphabet
                    val pairs = QuickReferenceRepository.phoneticAlphabet.chunked(2)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        pairs.forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowItems.forEach { entry ->
                                    Surface(
                                        modifier = Modifier.weight(1f),
                                        color = RadarDarkBg,
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = entry.letter,
                                                color = RadarCyan,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.sp
                                            )
                                            Column {
                                                Text(entry.word, color = RadarTextWhite, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                                                Text(entry.pronunciation, color = RadarTextGray, fontSize = 10.sp)
                                            }
                                        }
                                    }
                                }
                                if (rowItems.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = RadarCyan.copy(alpha = 0.15f))

                    // Numerals
                    val numPairs = QuickReferenceRepository.icaoNumerals.chunked(3)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        numPairs.forEach { rowNums ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                rowNums.forEach { (digit, pron) ->
                                    Surface(
                                        modifier = Modifier.weight(1f),
                                        color = RadarDarkBg,
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(6.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Text(digit, color = RadarAmber, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                            Text(pron, color = RadarTextWhite, fontSize = 10.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LightGunSignalsSection(language: AppLanguage) {
    val s = LocalAppStrings.current
    val infiniteTransition = rememberInfiniteTransition(label = "light_gun_pulse")

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 16.dp)
    ) {
        item {
            Surface(
                color = RadarCyan.copy(alpha = 0.12f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, RadarCyan.copy(alpha = 0.35f))
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Default.FlashlightOn, contentDescription = null, tint = RadarCyan)
                    Text(
                        text = when (language) {
                            AppLanguage.TM -> "ICAO Annex 2 & FAA: Radioparagatnaşyk kesilende (NORDO 7600) Tower dispetçeriniň yşyk duýduryşlary."
                            AppLanguage.RU -> "ICAO Приложение 2 / FAA: Световые сигналы с вышки при потере радиосвязи (NORDO 7600)."
                            AppLanguage.EN -> "ICAO Annex 2 & FAA: Tower visual light gun signals for NORDO (7600) or non-radio traffic."
                        },
                        color = RadarTextWhite,
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    )
                }
            }
        }

        items(QuickReferenceRepository.lightGunSignals, key = { it.id }) { sig ->
            val animatedSignalColor by infiniteTransition.animateColor(
                initialValue = sig.primaryColor,
                targetValue = when {
                    sig.secondaryColor != null -> sig.secondaryColor
                    sig.isFlashing -> sig.primaryColor.copy(alpha = 0.12f)
                    else -> sig.primaryColor
                },
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = if (sig.isFlashing) 550 else 1500),
                    repeatMode = RepeatMode.Reverse
                ),
                label = sig.id
            )

            val title = when (language) {
                AppLanguage.TM -> sig.signalNameTm
                AppLanguage.RU -> sig.signalNameRu
                AppLanguage.EN -> sig.signalNameEn
            }
            val inFlight = when (language) {
                AppLanguage.TM -> sig.inFlightTm
                AppLanguage.RU -> sig.inFlightRu
                AppLanguage.EN -> sig.inFlightEn
            }
            val onGround = when (language) {
                AppLanguage.TM -> sig.onGroundTm
                AppLanguage.RU -> sig.onGroundRu
                AppLanguage.EN -> sig.onGroundEn
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = AtcSurface),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, sig.primaryColor.copy(alpha = 0.45f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(animatedSignalColor)
                        )
                        Text(
                            text = title,
                            color = sig.primaryColor,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            modifier = Modifier.weight(1f),
                            color = RadarDarkBg,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(s.quickRefInFlight, color = RadarCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(inFlight, color = RadarTextWhite, fontSize = 12.sp, lineHeight = 16.sp)
                            }
                        }
                        Surface(
                            modifier = Modifier.weight(1f),
                            color = RadarDarkBg,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(s.quickRefOnGround, color = RadarAmber, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(onGround, color = RadarTextWhite, fontSize = 12.sp, lineHeight = 16.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AbbreviationsSection(
    language: AppLanguage,
    query: String,
    onQueryChange: (String) -> Unit,
    selectedCategory: String,
    onSelectCategory: (String) -> Unit
) {
    val s = LocalAppStrings.current
    val categories = listOf("ALL", "ATC", "NAV", "MET", "OPS")

    val filtered = remember(query, selectedCategory) {
        QuickReferenceRepository.abbreviations.filter { item ->
            val catOk = selectedCategory == "ALL" || item.category == selectedCategory
            val q = query.trim().lowercase()
            val qOk = q.isEmpty() ||
                item.code.lowercase().contains(q) ||
                item.fullTerm.lowercase().contains(q) ||
                item.descTm.lowercase().contains(q) ||
                item.descRu.lowercase().contains(q) ||
                item.descEn.lowercase().contains(q)
            catOk && qOk
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = { Text(s.quickRefSearchHint, fontSize = 12.sp, color = RadarTextGray) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = RadarCyan) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(Icons.Default.Clear, contentDescription = "Clear", tint = RadarTextGray)
                    }
                }
            },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("abbr_search_input"),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = RadarTextWhite,
                unfocusedTextColor = RadarTextWhite,
                focusedBorderColor = RadarCyan,
                unfocusedBorderColor = RadarCyan.copy(alpha = 0.35f)
            )
        )

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            categories.forEach { cat ->
                FilterChip(
                    selected = selectedCategory == cat,
                    onClick = { onSelectCategory(cat) },
                    label = { Text(cat, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 16.dp)
        ) {
            items(filtered, key = { it.code }) { abbr ->
                val catColor = when (abbr.category) {
                    "ATC" -> RadarCyan
                    "NAV" -> RadarGreen
                    "MET" -> RadarAmber
                    else -> RadarPurple
                }
                val localizedDesc = when (language) {
                    AppLanguage.TM -> abbr.descTm
                    AppLanguage.RU -> abbr.descRu
                    AppLanguage.EN -> abbr.descEn
                }
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = AtcSurface),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, catColor.copy(alpha = 0.3f))
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            color = catColor.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Column(
                                modifier = Modifier.width(68.dp).padding(vertical = 6.dp, horizontal = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(abbr.code, color = catColor, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                Text(abbr.category, color = RadarTextGray, fontSize = 9.sp)
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(abbr.fullTerm, color = RadarTextWhite, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(localizedDesc, color = RadarTextGray, fontSize = 11.5.sp, lineHeight = 15.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BadgeChip(text: String, color: Color) {
    Surface(
        color = color.copy(alpha = 0.16f),
        shape = RoundedCornerShape(6.dp)
    ) {
        Text(
            text = text,
            color = color,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PhoneticPracticeSection(language: AppLanguage) {
    val context = LocalContext.current
    val voiceController = remember { AtcVoiceController(context) }
    val isSpeaking by voiceController.isSpeaking.collectAsState()

    DisposableEffect(Unit) {
        onDispose { voiceController.release() }
    }

    val targets = QuickReferenceRepository.phoneticPracticeTargets
    var targetIdx by remember { mutableIntStateOf(0) }
    var customCallsign by remember { mutableStateOf("") }
    val activeTarget = if (customCallsign.isNotBlank()) {
        IcaoPhoneticHelper.cleanIdentifier(customCallsign).ifBlank { targets[targetIdx].first }
    } else {
        targets[targetIdx].first
    }
    val activeSubtitle = if (customCallsign.isNotBlank()) {
        when (language) {
            AppLanguage.TM -> "Ýörite çagyryş belgisi"
            AppLanguage.RU -> "Пользовательский позывной"
            AppLanguage.EN -> "Custom callsign / identifier"
        }
    } else {
        targets[targetIdx].second
    }

    var userInput by remember { mutableStateOf("") }
    var evalResult by remember { mutableStateOf<PhoneticEvaluationResult?>(null) }
    var streak by remember { mutableIntStateOf(0) }
    val wordChoices = remember(activeTarget) {
        IcaoPhoneticHelper.distractionWordsFor(activeTarget, totalCount = 10)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Target Callsign Card
        Card(
            modifier = Modifier.fillMaxWidth().testTag("phonetic_target_card"),
            colors = CardDefaults.cardColors(containerColor = AtcSurface),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, RadarPurple.copy(alpha = 0.5f))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when (language) {
                                AppLanguage.TM -> "ICAO FONETIKI OKAÝYŞ MAŞKY"
                                AppLanguage.RU -> "ПРАКТИКА ФОНЕТИЧЕСКОГО АЛФАВИТА"
                                AppLanguage.EN -> "ICAO CALLSIGN SPELLING PRACTICE"
                            },
                            color = RadarPurple,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(activeSubtitle, color = RadarTextGray, fontSize = 11.sp)
                    }
                    Surface(
                        color = RadarGreen.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "Streak: $streak",
                            color = RadarGreen,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                // Individual Character Boxes
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    activeTarget.forEach { ch ->
                        Surface(
                            color = RadarDarkBg,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, RadarCyan.copy(alpha = 0.45f))
                        ) {
                            Box(
                                modifier = Modifier.size(40.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = ch.toString(),
                                    color = RadarCyan,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp
                                )
                            }
                        }
                    }
                }

                // Controls: Listen ICAO, Next Target
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            if (isSpeaking) voiceController.stopSpeaking()
                            else voiceController.speak(IcaoPhoneticHelper.spellOut(activeTarget).joinToString(" "))
                        },
                        modifier = Modifier.weight(1f).testTag("phonetic_listen_btn"),
                        border = BorderStroke(1.dp, RadarCyan)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = "Listen ICAO Spelling",
                            tint = RadarCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = when (language) {
                                AppLanguage.TM -> "Diňle (ICAO)"
                                AppLanguage.RU -> "Слушать (ICAO)"
                                AppLanguage.EN -> "Listen ICAO"
                            },
                            color = RadarCyan,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            customCallsign = ""
                            userInput = ""
                            evalResult = null
                            targetIdx = (targetIdx + 1) % targets.size
                        },
                        modifier = Modifier.weight(1f).testTag("phonetic_next_btn"),
                        border = BorderStroke(1.dp, RadarAmber)
                    ) {
                        Icon(Icons.Default.SkipNext, contentDescription = null, tint = RadarAmber, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = when (language) {
                                AppLanguage.TM -> "Indiki Bort"
                                AppLanguage.RU -> "Следующий"
                                AppLanguage.EN -> "Next Callsign"
                            },
                            color = RadarAmber,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Tap-to-Build ICAO Word Tiles
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = AtcSurface),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, RadarCyan.copy(alpha = 0.3f))
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = when (language) {
                        AppLanguage.TM -> "Fonetiki sözleri tertip boýunça basyň ýa-da ýazyň:"
                        AppLanguage.RU -> "Нажимайте слова ICAO по порядку или введите вручную:"
                        AppLanguage.EN -> "Tap ICAO phonetic words in order or type below:"
                    },
                    color = RadarTextGray,
                    fontSize = 11.sp
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    wordChoices.forEach { word ->
                        Surface(
                            modifier = Modifier
                                .clickable {
                                    userInput = if (userInput.isBlank()) word else "$userInput $word"
                                    evalResult = null
                                }
                                .testTag("phonetic_chip_$word"),
                            color = RadarCyan.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, RadarCyan.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = word,
                                color = RadarTextWhite,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = userInput,
                    onValueChange = {
                        userInput = it
                        evalResult = null
                    },
                    placeholder = { Text("Tango Uniform Alfa ...", fontSize = 11.5.sp, color = RadarTextGray) },
                    trailingIcon = {
                        if (userInput.isNotEmpty()) {
                            IconButton(onClick = {
                                val words = userInput.trim().split(Regex("""\s+"""))
                                userInput = if (words.size <= 1) "" else words.dropLast(1).joinToString(" ")
                                evalResult = null
                            }) {
                                Icon(Icons.AutoMirrored.Filled.Backspace, contentDescription = "Backspace", tint = RadarAmber)
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth().testTag("phonetic_answer_input"),
                    textStyle = MaterialTheme.typography.labelMedium.copy(color = RadarTextWhite)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            val res = IcaoPhoneticHelper.evaluateSpelling(activeTarget, userInput)
                            evalResult = res
                            if (res.allCorrect) streak += 1 else streak = 0
                        },
                        modifier = Modifier.weight(1f).height(44.dp).testTag("phonetic_check_btn"),
                        colors = ButtonDefaults.buttonColors(containerColor = RadarGreen),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = when (language) {
                                AppLanguage.TM -> "BARLA"
                                AppLanguage.RU -> "ПРОВЕРИТЬ"
                                AppLanguage.EN -> "CHECK SPELLING"
                            },
                            color = Color.Black,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            userInput = ""
                            evalResult = null
                        },
                        modifier = Modifier.height(44.dp)
                    ) {
                        Icon(Icons.Default.DeleteSweep, contentDescription = "Clear", tint = RadarTextGray)
                    }
                }
            }
        }

        // Evaluation Breakdown
        evalResult?.let { res ->
            val cardColor = if (res.allCorrect) RadarGreen else RadarAmber
            Card(
                modifier = Modifier.fillMaxWidth().testTag("phonetic_eval_card"),
                colors = CardDefaults.cardColors(containerColor = AtcSurface),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, cardColor.copy(alpha = 0.6f))
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (res.allCorrect) "✓ 100% ICAO STANDARD" else "${res.scorePercent}% Match",
                            color = cardColor,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                    res.charResults.forEach { item ->
                        Surface(
                            color = RadarDarkBg,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, (if (item.isMatch) RadarGreen else RadarRed).copy(alpha = 0.35f))
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "${item.char}",
                                        color = RadarCyan,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                    Text(
                                        text = item.userWord,
                                        color = if (item.isMatch) RadarGreen else RadarRed,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 12.sp
                                    )
                                }
                                Text(
                                    text = if (item.isMatch) "✓ ${item.expectedWord}" else "→ ${item.expectedWord}",
                                    color = if (item.isMatch) RadarGreen else RadarAmber,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }

        // Custom Callsign Practice Input
        OutlinedTextField(
            value = customCallsign,
            onValueChange = {
                customCallsign = it.take(10)
                userInput = ""
                evalResult = null
            },
            label = {
                Text(
                    text = when (language) {
                        AppLanguage.TM -> "Öz çagyryş belgiňi ýaz (mysal: EZA780)"
                        AppLanguage.RU -> "Свой позывной / код (напр. EZA780)"
                        AppLanguage.EN -> "Practice custom callsign (e.g. EZA780)"
                    },
                    fontSize = 11.sp
                )
            },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("phonetic_custom_callsign_input")
        )
    }
}
