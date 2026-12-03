package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.PhraseologyRoomStats
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppStrings
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DashboardScreen(
    activeTrafficCount: Int,
    emergencyCount: Int,
    userDisplayName: String,
    userRankTitle: String,
    totalRatingScore: Long,
    roomPhraseologyStats: PhraseologyRoomStats = PhraseologyRoomStats(),
    currentLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
    onNavigate: (String) -> Unit
) {
    val s = LocalAppStrings.current
    val modules = listOf(
        ModuleItem(s.modTowerTitle, s.modTowerSub, Icons.Default.CellTower, RadarCyan, "tower"),
        ModuleItem(s.modRadarTitle, s.modRadarSub, Icons.Default.Radar, RadarGreen, "radar"),
        ModuleItem(s.modRadioTitle, s.modRadioSub, Icons.Default.RecordVoiceOver, RadarCyan, "radio"),
        ModuleItem(s.modEmergencyTitle, s.modEmergencySub, Icons.Default.Warning, RadarRed, "emergency"),
        ModuleItem(s.modQuickRefTitle, s.modQuickRefSub, Icons.Default.MenuBook, RadarAmber, "quickref"),
        ModuleItem(s.modMetarTitle, s.modMetarSub, Icons.Default.WbSunny, RadarAmber, "metar"),
        ModuleItem(s.modToolsTitle, s.modToolsSub, Icons.Default.Calculate, RadarPurple, "tools"),
        ModuleItem(s.modQuizTitle, s.modQuizSub, Icons.Default.Quiz, RadarCyan, "quiz"),
        ModuleItem(s.modProgressTitle, s.modProgressSub, Icons.Default.BarChart, RadarGreen, "progress"),
        ModuleItem(s.modLeaderboardTitle, s.modLeaderboardSub, Icons.Default.Leaderboard, RadarAmber, "leaderboard")
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF071320), AtcBackground)
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        // Header + Language Switcher + Rating Badge
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = s.appTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    color = RadarCyan,
                    modifier = Modifier.testTag("app_title"),
                    maxLines = 1
                )
                Text(
                    text = "$userDisplayName • $userRankTitle",
                    style = MaterialTheme.typography.bodyMedium,
                    color = RadarTextGray,
                    maxLines = 1
                )
            }
            Surface(
                color = AtcSurface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, RadarGreen.copy(alpha = 0.45f)),
                modifier = Modifier.clickable { onNavigate("leaderboard") }.testTag("header_rating_badge")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.EmojiEvents,
                        contentDescription = "Leaderboard",
                        tint = RadarAmber,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "$totalRatingScore",
                        style = MaterialTheme.typography.labelMedium,
                        color = RadarGreen
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Compact Trilingual Language Switcher (TM / RU / EN)
        LanguageSwitcherRow(
            currentLanguage = currentLanguage,
            onSelectLanguage = onSelectLanguage
        )

        Spacer(modifier = Modifier.height(10.dp))

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // UTAM Live Briefing Banner spanning full width
            item(span = { GridItemSpan(2) }) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = AtcSurface),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, RadarCyan.copy(alpha = 0.3f))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = s.airportSubtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = RadarAmber
                                )
                                Text(
                                    text = "TWR 122.200 • RDR 124.000 • ATIS 128.300",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = RadarTextWhite
                                )
                            }
                            Surface(
                                color = RadarCyan.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "ELEV 728 FT",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = RadarCyan,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        HorizontalDivider(color = RadarCyan.copy(alpha = 0.15f))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceAround
                        ) {
                            StatItem(label = s.statTraffic, value = "$activeTrafficCount", color = RadarGreen)
                            StatItem(label = s.statEmergency, value = "$emergencyCount", color = RadarRed)
                            StatItem(label = s.statRating, value = "$totalRatingScore", color = RadarCyan)
                        }
                    }
                }
            }

            // Room Database Phraseology Progress & Streaks Card
            item(span = { GridItemSpan(2) }) {
                RoomPhraseologyStatsCard(
                    stats = roomPhraseologyStats,
                    onPracticeClick = { onNavigate("radio") }
                )
            }

            item(span = { GridItemSpan(2) }) {
                Text(
                    text = s.modulesHeader,
                    style = MaterialTheme.typography.labelSmall,
                    color = RadarTextGray,
                    letterSpacing = 1.sp,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }

            items(modules) { mod ->
                ModuleCard(item = mod, onClick = { onNavigate(mod.route) })
            }
        }
    }
}

@Composable
fun LanguageSwitcherRow(
    currentLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        AppLanguage.entries.forEach { lang ->
            val selected = lang == currentLanguage
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(34.dp)
                    .clickable { onSelectLanguage(lang) }
                    .testTag("lang_${lang.code.lowercase()}"),
                color = if (selected) RadarCyan.copy(alpha = 0.2f) else AtcSurface,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, if (selected) RadarCyan else RadarCyan.copy(alpha = 0.2f))
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "${lang.code} • ${lang.label}",
                        color = if (selected) RadarCyan else RadarTextGray,
                        fontSize = 11.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun StatItem(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium,
            color = color
        )
        Text(text = label, color = RadarTextGray, fontSize = 11.sp)
    }
}

data class ModuleItem(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val color: Color,
    val route: String
)

@Composable
fun ModuleCard(item: ModuleItem, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(138.dp)
            .clickable(onClick = onClick)
            .testTag("module_${item.route}"),
        colors = CardDefaults.cardColors(containerColor = AtcSurface),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, item.color.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(13.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(item.color.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = item.title,
                        tint = item.color,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = "Open",
                    tint = RadarTextGray,
                    modifier = Modifier.size(16.dp)
                )
            }
            Column {
                Text(
                    text = item.title,
                    color = RadarTextWhite,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = item.subtitle,
                    color = RadarTextGray,
                    fontSize = 11.sp,
                    maxLines = 2,
                    lineHeight = 14.sp
                )
            }
        }
    }
}

@Composable
private fun RoomPhraseologyStatsCard(
    stats: PhraseologyRoomStats,
    onPracticeClick: () -> Unit
) {
    val s = LocalAppStrings.current
    val sdf = remember { SimpleDateFormat("HH:mm, dd MMM", Locale.getDefault()) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("room_phraseology_stats_card"),
        colors = CardDefaults.cardColors(containerColor = AtcSurface),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, RadarCyan.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(RadarCyan.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.RecordVoiceOver,
                            contentDescription = null,
                            tint = RadarCyan,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column {
                        Text(
                            text = s.roomStatsTitle,
                            color = RadarCyan,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        Text(
                            text = "SQLite Room • Offline Persistence",
                            color = RadarTextGray,
                            fontSize = 10.sp
                        )
                    }
                }

                Surface(
                    color = RadarGreen.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, RadarGreen.copy(alpha = 0.35f))
                ) {
                    Text(
                        text = "ROOM DB",
                        color = RadarGreen,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                    )
                }
            }

            // 4 Key KPI Tiles (Accuracy, Clean Streak, Day Streak, Total Drills)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Accuracy Tile
                Surface(
                    modifier = Modifier.weight(1f),
                    color = RadarDarkBg,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "${stats.averageScorePercent}%",
                            color = if (stats.averageScorePercent >= 70) RadarGreen else RadarAmber,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = s.roomAccuracyRate,
                            color = RadarTextGray,
                            fontSize = 9.sp,
                            maxLines = 1
                        )
                    }
                }

                // Clean Streak Tile
                Surface(
                    modifier = Modifier.weight(1f),
                    color = RadarDarkBg,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "🔥 ${stats.compliantStreak}",
                            color = RadarAmber,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = s.roomCleanStreak,
                            color = RadarTextGray,
                            fontSize = 9.sp,
                            maxLines = 1
                        )
                    }
                }

                // Day Streak Tile
                Surface(
                    modifier = Modifier.weight(1f),
                    color = RadarDarkBg,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "📅 ${stats.dayStreak}d",
                            color = RadarCyan,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = s.roomDayStreak,
                            color = RadarTextGray,
                            fontSize = 9.sp,
                            maxLines = 1
                        )
                    }
                }

                // Total Drills Tile
                Surface(
                    modifier = Modifier.weight(1f),
                    color = RadarDarkBg,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "${stats.totalAttempts}",
                            color = RadarPurple,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = s.roomTotalDrills,
                            color = RadarTextGray,
                            fontSize = 9.sp,
                            maxLines = 1
                        )
                    }
                }
            }

            // Compliance Progress Bar
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${stats.compliantCount} / ${stats.totalAttempts.coerceAtLeast(1)} Compliant (${stats.complianceRatePercent}%)",
                        color = RadarTextWhite,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = if (stats.totalAttempts == 0) "No local drills yet" else "Room Tracked",
                        color = RadarTextGray,
                        fontSize = 10.sp
                    )
                }
                LinearProgressIndicator(
                    progress = { (stats.complianceRatePercent / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = RadarGreen,
                    trackColor = RadarDarkBg
                )
            }

            // Recent Drill Records Preview (last 3 entries)
            if (stats.recentRecords.isNotEmpty()) {
                HorizontalDivider(color = RadarCyan.copy(alpha = 0.15f))
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = s.roomRecentDrills,
                        color = RadarTextGray,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                    stats.recentRecords.take(3).forEach { rec ->
                        Surface(
                            color = RadarDarkBg,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 5.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Surface(
                                        color = (if (rec.isCompliant) RadarGreen else RadarRed).copy(alpha = 0.16f),
                                        shape = RoundedCornerShape(4.dp)
                                    ) {
                                        Text(
                                            text = if (rec.isCompliant) "✓ PASS" else "✗ RETRY",
                                            color = if (rec.isCompliant) RadarGreen else RadarRed,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                        )
                                    }
                                    Text(
                                        text = "${rec.station} • ${rec.phase.ifBlank { rec.drillId }}",
                                        color = RadarTextWhite,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "${rec.scorePercent}%",
                                        color = if (rec.scorePercent >= 70) RadarGreen else RadarAmber,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = sdf.format(Date(rec.timestamp)),
                                        color = RadarTextGray,
                                        fontSize = 9.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Quick practice action
            OutlinedButton(
                onClick = onPracticeClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(38.dp)
                    .testTag("dashboard_practice_rt_btn"),
                border = BorderStroke(1.dp, RadarCyan.copy(alpha = 0.6f)),
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = null,
                    tint = RadarCyan,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Radio Frazeologiýa Türgenleşigine Geç",
                    color = RadarCyan,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

