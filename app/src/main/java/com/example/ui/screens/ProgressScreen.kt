package com.example.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.LeaderboardEntry
import com.example.data.TrainingLog
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppStrings
import com.example.ui.theme.*
import com.example.viewmodel.UiState
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

private data class ChartBarItem(
    val label: String,
    val valueLabel: String,
    val fraction: Float, // 0f..1f
    val color: Color,
    val detail: String
)

@Composable
fun ProgressScreen(
    userDisplayName: String,
    rankTitle: String,
    trainingSeconds: Long,
    myEntry: LeaderboardEntry?,
    emergencyScores: List<Int>,
    dailyActivity: Map<String, Int>,
    trainingLogsState: UiState<List<TrainingLog>>,
    totalPhraseologyDrills: Int,
    onNavigate: (String) -> Unit,
    onBack: () -> Unit
) {
    val s = LocalAppStrings.current
    val logs = (trainingLogsState as? UiState.Success)?.data ?: emptyList()

    val effectiveSeconds = maxOf(trainingSeconds, logs.size * 180L)
    val trainingHours = effectiveSeconds / 3600f
    val trainingMinutes = (effectiveSeconds / 60L).toInt()

    val completedPhraseology = maxOf(
        myEntry?.phraseologyPassCount?.toInt() ?: 0,
        logs.count { it.module == "PHRASEOLOGY" && it.passed }
    )

    val emergencyLogs = logs.filter { it.module == "EMERGENCY" }
    val avgEmergencyScore: Int = remember(emergencyScores, emergencyLogs) {
        when {
            emergencyScores.isNotEmpty() -> emergencyScores.average().roundToInt()
            emergencyLogs.isNotEmpty() -> emergencyLogs.map {
                when {
                    it.scoreAwarded >= 25 -> 92
                    it.scoreAwarded >= 10 -> 65
                    else -> 35
                }
            }.average().roundToInt()
            else -> 0
        }
    }

    val quizCount = maxOf(
        myEntry?.quizCorrectCount?.toInt() ?: 0,
        logs.count { it.module == "QUIZ" && it.passed }
    )
    val emergencyPassCount = maxOf(
        myEntry?.emergencyPassCount?.toInt() ?: 0,
        logs.count { it.module == "EMERGENCY" && it.passed }
    )

    var chartMode by remember { mutableIntStateOf(0) } // 0 = Core 3 KPIs, 1 = By Module
    var selectedBarIndex by remember { mutableIntStateOf(0) }

    val kpiBars = listOf(
        ChartBarItem(
            label = s.kpiTrainingHours,
            valueLabel = if (trainingHours >= 1f) "${"%.1f".format(trainingHours)} ${s.hoursUnit}" else "$trainingMinutes ${s.minutesUnit}",
            fraction = (trainingHours / 5f).coerceIn(0.06f, 1f).let { if (effectiveSeconds == 0L) 0.04f else it },
            color = RadarCyan,
            detail = "$trainingMinutes ${s.minutesUnit} (${"%.2f".format(trainingHours)} ${s.hoursUnit}) / 5.0 ${s.hoursUnit}"
        ),
        ChartBarItem(
            label = s.kpiPhraseologyDrills,
            valueLabel = "$completedPhraseology ${s.drillsUnit}",
            fraction = (completedPhraseology.toFloat() / totalPhraseologyDrills.coerceAtLeast(1)).coerceIn(0.04f, 1f),
            color = RadarGreen,
            detail = "$completedPhraseology / $totalPhraseologyDrills ${s.drillsUnit}"
        ),
        ChartBarItem(
            label = s.kpiAvgEmergency,
            valueLabel = "$avgEmergencyScore%",
            fraction = (avgEmergencyScore / 100f).coerceIn(0.04f, 1f),
            color = RadarRed,
            detail = "$avgEmergencyScore% (${maxOf(emergencyScores.size, emergencyLogs.size)} sim)"
        )
    )

    val moduleMax = maxOf(quizCount, completedPhraseology, emergencyPassCount, 5).toFloat()
    val moduleBars = listOf(
        ChartBarItem(
            label = "Quiz",
            valueLabel = "${quizCount * 10} ${s.pointsUnit}",
            fraction = (quizCount / moduleMax).coerceIn(0.05f, 1f),
            color = RadarCyan,
            detail = "$quizCount × 10 = ${quizCount * 10} ${s.pointsUnit}"
        ),
        ChartBarItem(
            label = "R/T",
            valueLabel = "${completedPhraseology * 15} ${s.pointsUnit}",
            fraction = (completedPhraseology / moduleMax).coerceIn(0.05f, 1f),
            color = RadarGreen,
            detail = "$completedPhraseology × 15 = ${completedPhraseology * 15} ${s.pointsUnit}"
        ),
        ChartBarItem(
            label = "Emergency",
            valueLabel = "${emergencyPassCount * 25} ${s.pointsUnit}",
            fraction = (emergencyPassCount / moduleMax).coerceIn(0.05f, 1f),
            color = RadarRed,
            detail = "$emergencyPassCount × 25 = ${emergencyPassCount * 25} ${s.pointsUnit}"
        )
    )

    val activeBars = if (chartMode == 0) kpiBars else moduleBars
    val safeSelectedIdx = selectedBarIndex.coerceIn(0, activeBars.lastIndex)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AtcBackground)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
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
                        contentDescription = s.backDesc,
                        tint = RadarCyan
                    )
                }
                Column {
                    Text(
                        text = s.progressTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = RadarCyan
                    )
                    Text(
                        text = "$userDisplayName • $rankTitle",
                        style = MaterialTheme.typography.bodyMedium,
                        color = RadarTextGray
                    )
                }
            }
        }

        // 3 KPI Summary Cards
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            KpiStatCard(
                title = s.kpiTrainingHours,
                value = if (trainingHours >= 1f) "${"%.1f".format(trainingHours)} ${s.hoursUnit}" else "$trainingMinutes ${s.minutesUnit}",
                icon = Icons.Default.Schedule,
                accent = RadarCyan,
                modifier = Modifier.weight(1f).testTag("kpi_hours_card")
            )
            KpiStatCard(
                title = s.kpiPhraseologyDrills,
                value = "$completedPhraseology",
                icon = Icons.Default.RecordVoiceOver,
                accent = RadarGreen,
                modifier = Modifier.weight(1f).testTag("kpi_phraseology_card")
            )
            KpiStatCard(
                title = s.kpiAvgEmergency,
                value = "$avgEmergencyScore%",
                icon = Icons.Default.Warning,
                accent = RadarRed,
                modifier = Modifier.weight(1f).testTag("kpi_emergency_card")
            )
        }

        // Main Bar Chart Card
        Card(
            modifier = Modifier.fillMaxWidth().testTag("progress_barchart_card"),
            colors = CardDefaults.cardColors(containerColor = AtcSurface),
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, RadarCyan.copy(alpha = 0.35f))
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = s.barChartTitle,
                    color = RadarTextWhite,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )

                // Toggle between Core 3 KPIs and Module Breakdown
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ChartModeTab(
                        text = s.barChartTabKpi,
                        selected = chartMode == 0,
                        modifier = Modifier.weight(1f).testTag("chart_mode_kpi"),
                        onClick = {
                            chartMode = 0
                            selectedBarIndex = 0
                        }
                    )
                    ChartModeTab(
                        text = s.barChartTabModules,
                        selected = chartMode == 1,
                        modifier = Modifier.weight(1f).testTag("chart_mode_modules"),
                        onClick = {
                            chartMode = 1
                            selectedBarIndex = 0
                        }
                    )
                }

                // Custom Jetpack Compose Canvas Bar Chart
                AtcProgressBarChart(
                    bars = activeBars,
                    selectedIndex = safeSelectedIdx
                )

                // Interactive Selector Chips below Chart for Inspecting Bar Detail
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    activeBars.forEachIndexed { idx, bar ->
                        val isSel = safeSelectedIdx == idx
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { selectedBarIndex = idx }
                                .testTag("bar_select_$idx"),
                            color = if (isSel) bar.color.copy(alpha = 0.2f) else RadarDarkBg,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, if (isSel) bar.color else RadarCyan.copy(alpha = 0.2f))
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = bar.valueLabel,
                                    color = bar.color,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    maxLines = 1
                                )
                                Text(
                                    text = bar.label,
                                    color = RadarTextGray,
                                    fontSize = 10.sp,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // Selected metric detail pill
                Surface(
                    color = RadarDarkBg,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, activeBars[safeSelectedIdx].color.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "${activeBars[safeSelectedIdx].label}: ${activeBars[safeSelectedIdx].detail}",
                        color = RadarTextWhite,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        }

        // Phraseology Completion Progress Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = AtcSurface),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, RadarGreen.copy(alpha = 0.35f))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = s.phraseologyMasteryTitle,
                        color = RadarTextWhite,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                    Text(
                        text = "$completedPhraseology / $totalPhraseologyDrills",
                        color = RadarGreen,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
                val ratio = (completedPhraseology.toFloat() / totalPhraseologyDrills.coerceAtLeast(1)).coerceIn(0f, 1f)
                LinearProgressIndicator(
                    progress = { ratio },
                    modifier = Modifier.fillMaxWidth().height(10.dp),
                    color = RadarGreen,
                    trackColor = RadarDarkBg
                )
            }
        }

        // Emergency Simulation Score Trend Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = AtcSurface),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, RadarRed.copy(alpha = 0.35f))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = s.emergencyBreakdownTitle,
                    color = RadarTextWhite,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
                if (emergencyScores.isEmpty() && emergencyLogs.isEmpty()) {
                    Text(
                        text = s.noDataHint,
                        color = RadarTextGray,
                        fontSize = 12.sp
                    )
                } else {
                    val scoresToShow = if (emergencyScores.isNotEmpty()) {
                        emergencyScores.takeLast(6)
                    } else {
                        emergencyLogs.take(6).map {
                            if (it.scoreAwarded >= 25) 95 else if (it.scoreAwarded >= 10) 65 else 35
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        scoresToShow.forEachIndexed { idx, pct ->
                            val c = when {
                                pct >= 75 -> RadarGreen
                                pct >= 50 -> RadarAmber
                                else -> RadarRed
                            }
                            Surface(
                                color = c.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, c.copy(alpha = 0.5f)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text("$pct%", color = c, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    Text("#${idx + 1}", color = RadarTextGray, fontSize = 10.sp)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Daily Engagement Calendar View
        val mergedActivity = remember(dailyActivity, logs) {
            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val fromLogs = mutableMapOf<String, Int>()
            logs.forEach { log ->
                val dateObj = log.createdAt?.toDate()
                if (dateObj != null) {
                    val key = fmt.format(dateObj)
                    fromLogs[key] = (fromLogs[key] ?: 0) + 1
                }
            }
            val combined = dailyActivity.toMutableMap()
            fromLogs.forEach { (k, v) ->
                combined[k] = maxOf(combined[k] ?: 0, v)
            }
            combined.toMap()
        }

        DailyEngagementCalendarCard(
            activityMap = mergedActivity,
            language = s.language
        )

        // Quick Launch Buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = { onNavigate("radio") },
                modifier = Modifier.weight(1f).height(48.dp).testTag("progress_open_radio"),
                colors = ButtonDefaults.buttonColors(containerColor = RadarGreen),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(s.practicePhraseologyBtn, color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
            Button(
                onClick = { onNavigate("emergency") },
                modifier = Modifier.weight(1f).height(48.dp).testTag("progress_open_emergency"),
                colors = ButtonDefaults.buttonColors(containerColor = RadarRed),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(s.practiceEmergencyBtn, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun AtcProgressBarChart(
    bars: List<ChartBarItem>,
    selectedIndex: Int
) {
    val textMeasurer = rememberTextMeasurer()
    val animatedFractions = bars.mapIndexed { idx, bar ->
        animateFloatAsState(
            targetValue = bar.fraction.coerceIn(0.03f, 1f),
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessLow
            ),
            label = "barAnim_$idx"
        ).value
    }

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(215.dp)
            .background(RadarDarkBg, RoundedCornerShape(12.dp))
            .padding(top = 16.dp, bottom = 12.dp, start = 12.dp, end = 12.dp)
            .testTag("progress_bar_canvas")
    ) {
        val leftAxisWidth = 34.dp.toPx()
        val bottomLabelHeight = 26.dp.toPx()
        val topPadding = 22.dp.toPx()
        val plotWidth = (size.width - leftAxisWidth).coerceAtLeast(10f)
        val plotHeight = (size.height - bottomLabelHeight - topPadding).coerceAtLeast(10f)

        val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
        val gridLevels = listOf(0f, 0.25f, 0.5f, 0.75f, 1f)
        gridLevels.forEach { lvl ->
            val y = topPadding + plotHeight * (1f - lvl)
            drawLine(
                color = RadarCyan.copy(alpha = if (lvl == 0f) 0.35f else 0.14f),
                start = Offset(leftAxisWidth, y),
                end = Offset(size.width, y),
                strokeWidth = if (lvl == 0f) 1.5.dp.toPx() else 1.dp.toPx(),
                pathEffect = if (lvl == 0f) null else dashEffect
            )
            val tickLabel = textMeasurer.measure(
                "${(lvl * 100).roundToInt()}%",
                style = TextStyle(color = RadarTextGray, fontSize = 9.sp)
            )
            drawText(
                tickLabel,
                topLeft = Offset(2.dp.toPx(), (y - tickLabel.size.height / 2f).coerceAtLeast(0f))
            )
        }

        val count = bars.size.coerceAtLeast(1)
        val slotWidth = plotWidth / count
        val barWidth = (slotWidth * 0.44f).coerceAtMost(54.dp.toPx())

        bars.forEachIndexed { idx, bar ->
            val frac = animatedFractions[idx]
            val barH = plotHeight * frac
            val barLeft = leftAxisWidth + idx * slotWidth + (slotWidth - barWidth) / 2f
            val barTop = topPadding + (plotHeight - barH)
            val isSelected = idx == selectedIndex

            if (isSelected) {
                drawRoundRect(
                    color = bar.color.copy(alpha = 0.14f),
                    topLeft = Offset(barLeft - 5.dp.toPx(), topPadding),
                    size = Size(barWidth + 10.dp.toPx(), plotHeight),
                    cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                )
            }

            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(bar.color, bar.color.copy(alpha = 0.45f)),
                    startY = barTop,
                    endY = topPadding + plotHeight
                ),
                topLeft = Offset(barLeft, barTop),
                size = Size(barWidth, barH),
                cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
            )

            // Value label above bar
            val valueMeasure = textMeasurer.measure(
                bar.valueLabel,
                style = TextStyle(
                    color = if (isSelected) Color.White else bar.color,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            )
            val vx = (barLeft + barWidth / 2f - valueMeasure.size.width / 2f)
                .coerceIn(leftAxisWidth, size.width - valueMeasure.size.width)
            val vy = (barTop - valueMeasure.size.height - 3.dp.toPx()).coerceAtLeast(0f)
            drawText(valueMeasure, topLeft = Offset(vx, vy))

            // X-axis label below baseline
            val shortLabel = if (bar.label.length > 13) bar.label.take(12) + "…" else bar.label
            val axisMeasure = textMeasurer.measure(
                shortLabel,
                style = TextStyle(
                    color = if (isSelected) RadarTextWhite else RadarTextGray,
                    fontSize = 10.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                )
            )
            val ax = (barLeft + barWidth / 2f - axisMeasure.size.width / 2f)
                .coerceIn(leftAxisWidth, size.width - axisMeasure.size.width)
            val ay = topPadding + plotHeight + 6.dp.toPx()
            drawText(axisMeasure, topLeft = Offset(ax, ay))
        }
    }
}

@Composable
private fun KpiStatCard(
    title: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = AtcSurface),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(imageVector = icon, contentDescription = title, tint = accent, modifier = Modifier.size(18.dp))
            Text(text = value, color = RadarTextWhite, fontWeight = FontWeight.Bold, fontSize = 16.sp, maxLines = 1)
            Text(text = title, color = RadarTextGray, fontSize = 10.sp, maxLines = 2, lineHeight = 13.sp)
        }
    }
}

@Composable
private fun ChartModeTab(
    text: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .height(40.dp)
            .clickable(onClick = onClick),
        color = if (selected) RadarCyan.copy(alpha = 0.18f) else RadarDarkBg,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, if (selected) RadarCyan else RadarCyan.copy(alpha = 0.2f))
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
            Text(
                text = text,
                color = if (selected) RadarCyan else RadarTextGray,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun DailyEngagementCalendarCard(
    activityMap: Map<String, Int>,
    language: AppLanguage
) {
    var monthOffset by remember { mutableIntStateOf(0) }
    val fmt = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
    val monthFmt = remember(language) {
        val loc = when (language) {
            AppLanguage.TM -> Locale.US
            AppLanguage.RU -> Locale("ru")
            AppLanguage.EN -> Locale.US
        }
        SimpleDateFormat("MMMM yyyy", loc)
    }
    val todayKey = remember { fmt.format(Date()) }
    var selectedDayKey by remember { mutableStateOf(todayKey) }

    val cal = remember(monthOffset) {
        Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, monthOffset)
        }
    }
    val year = cal.get(Calendar.YEAR)
    val month = cal.get(Calendar.MONTH)
    val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    // Convert Sunday=1..Saturday=7 to Monday=0..Sunday=6
    val firstDayOfWeek = (cal.get(Calendar.DAY_OF_WEEK) + 5) % 7
    val monthTitle = monthFmt.format(cal.time).replaceFirstChar { it.uppercase() }

    val streakDays = remember(activityMap) {
        val checkCal = Calendar.getInstance()
        var streak = 0
        // If today has 0, allow streak to count starting from yesterday if active yesterday
        val todayCnt = activityMap[fmt.format(checkCal.time)] ?: 0
        if (todayCnt == 0) {
            checkCal.add(Calendar.DAY_OF_YEAR, -1)
        }
        while (true) {
            val k = fmt.format(checkCal.time)
            if ((activityMap[k] ?: 0) > 0) {
                streak += 1
                checkCal.add(Calendar.DAY_OF_YEAR, -1)
            } else break
        }
        streak
    }
    val activeDaysCount = activityMap.count { it.value > 0 }
    val selectedDayCount = activityMap[selectedDayKey] ?: 0

    val weekDays = when (language) {
        AppLanguage.TM -> listOf("Du", "Si", "Ça", "Pe", "An", "Şe", "Ýe")
        AppLanguage.RU -> listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")
        AppLanguage.EN -> listOf("Mo", "Tu", "We", "Th", "Fr", "Sa", "Su")
    }

    Card(
        modifier = Modifier.fillMaxWidth().testTag("daily_engagement_calendar"),
        colors = CardDefaults.cardColors(containerColor = AtcSurface),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, RadarGreen.copy(alpha = 0.4f))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = when (language) {
                            AppLanguage.TM -> "GÜNDELIK TÄLIM KALENDARY"
                            AppLanguage.RU -> "КАЛЕНДАРЬ ЕЖЕДНЕВНОЙ ПРАКТИКИ"
                            AppLanguage.EN -> "DAILY ENGAGEMENT CALENDAR"
                        },
                        color = RadarGreen,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                    Text(
                        text = when (language) {
                            AppLanguage.TM -> "Yzygiderli tapgyr: $streakDays gün • Jemi: $activeDaysCount işjeň gün"
                            AppLanguage.RU -> "Серия: $streakDays дн. • Активных дней: $activeDaysCount"
                            AppLanguage.EN -> "Streak: $streakDays days • Active days: $activeDaysCount"
                        },
                        color = RadarAmber,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Month navigation
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { monthOffset -= 1 }, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Default.ChevronLeft, contentDescription = "Prev Month", tint = RadarCyan)
                }
                Text(
                    text = monthTitle,
                    color = RadarTextWhite,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
                IconButton(
                    onClick = { if (monthOffset < 0) monthOffset += 1 },
                    enabled = monthOffset < 0,
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        Icons.Default.ChevronRight,
                        contentDescription = "Next Month",
                        tint = if (monthOffset < 0) RadarCyan else RadarTextGray.copy(alpha = 0.3f)
                    )
                }
            }

            // Weekday Headers
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                weekDays.forEach { d ->
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        Text(d, color = RadarTextGray, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Calendar Grid Rows
            val cells = List(firstDayOfWeek) { null } + (1..daysInMonth).toList()
            val rows = cells.chunked(7)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                rows.forEach { week ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        for (i in 0 until 7) {
                            val dayNum = week.getOrNull(i)
                            if (dayNum == null) {
                                Spacer(modifier = Modifier.weight(1f).height(34.dp))
                            } else {
                                val dayKey = "%04d-%02d-%02d".format(year, month + 1, dayNum)
                                val count = activityMap[dayKey] ?: 0
                                val isToday = dayKey == todayKey
                                val isSelected = dayKey == selectedDayKey
                                val bg = when {
                                    count >= 6 -> RadarGreen.copy(alpha = 0.65f)
                                    count >= 3 -> RadarGreen.copy(alpha = 0.42f)
                                    count >= 1 -> RadarGreen.copy(alpha = 0.22f)
                                    else -> RadarDarkBg
                                }
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(34.dp)
                                        .clickable { selectedDayKey = dayKey },
                                    color = bg,
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(
                                        width = if (isSelected || isToday) 1.5.dp else 0.7.dp,
                                        color = when {
                                            isSelected -> RadarCyan
                                            isToday -> RadarAmber
                                            count > 0 -> RadarGreen.copy(alpha = 0.5f)
                                            else -> RadarCyan.copy(alpha = 0.12f)
                                        }
                                    )
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "$dayNum",
                                            color = if (count >= 3) Color.Black else RadarTextWhite,
                                            fontSize = 11.sp,
                                            fontWeight = if (count > 0 || isToday) FontWeight.Bold else FontWeight.Normal
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Selected Day Summary Strip
            Surface(
                color = RadarDarkBg,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, RadarCyan.copy(alpha = 0.25f))
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(selectedDayKey, color = RadarCyan, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Text(
                        text = when (language) {
                            AppLanguage.TM -> "$selectedDayCount sany maşk / simulýasiýa tamamlandy"
                            AppLanguage.RU -> "Завершено: $selectedDayCount упр. / симуляций"
                            AppLanguage.EN -> "$selectedDayCount drills & scenarios completed"
                        },
                        color = if (selectedDayCount > 0) RadarGreen else RadarTextGray,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}
