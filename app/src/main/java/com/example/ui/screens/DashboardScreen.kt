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
import androidx.compose.runtime.Composable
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
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppStrings
import com.example.ui.theme.*

@Composable
fun DashboardScreen(
    activeTrafficCount: Int,
    emergencyCount: Int,
    userDisplayName: String,
    userRankTitle: String,
    totalRatingScore: Long,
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
