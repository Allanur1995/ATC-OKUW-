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
import com.example.ui.theme.*

@Composable
fun DashboardScreen(
    activeTrafficCount: Int,
    emergencyCount: Int,
    quizScore: Int,
    onNavigate: (String) -> Unit
) {
    val modules = listOf(
        ModuleItem(
            "Radio Frazeologiýa",
            "ICAO/FAA protokol barlagy",
            Icons.Default.RecordVoiceOver,
            RadarCyan,
            "radio"
        ),
        ModuleItem(
            "UTAM Radar",
            "17R/35L sektor we vectoring",
            Icons.Default.Radar,
            RadarGreen,
            "radar"
        ),
        ModuleItem(
            "METAR / TAF Dekoder",
            "Howa we UTAM syn",
            Icons.Default.WbSunny,
            RadarAmber,
            "metar"
        ),
        ModuleItem(
            "Dispetçer Gurallary",
            "Stripler, TOD, Ýel & ICAO",
            Icons.Default.Calculate,
            RadarPurple,
            "tools"
        ),
        ModuleItem(
            "AI Krizis Ssenariýa",
            "Gemini awariýa tälimi",
            Icons.Default.Warning,
            RadarRed,
            "emergency"
        ),
        ModuleItem(
            "ICAO / UTAM Synag",
            "Düzgün we hukuk testleri",
            Icons.Default.Quiz,
            RadarCyan,
            "quiz"
        )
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
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "ATC PRO OKUW",
                    style = MaterialTheme.typography.headlineMedium,
                    color = RadarCyan,
                    modifier = Modifier.testTag("app_title")
                )
                Text(
                    text = "Mary Halkara Howa Menzili • UTAM",
                    style = MaterialTheme.typography.bodyMedium,
                    color = RadarTextGray
                )
            }
            Surface(
                color = AtcSurface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, RadarGreen.copy(alpha = 0.45f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Flight,
                        contentDescription = "UTAM Active",
                        tint = RadarGreen,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "UTAM / MYP",
                        style = MaterialTheme.typography.labelMedium,
                        color = RadarTextWhite
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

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
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "UTAM AERODROME BRIEF",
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
                            StatItem(label = "Sektor Trafik", value = "$activeTrafficCount", color = RadarGreen)
                            StatItem(label = "Awariýa", value = "$emergencyCount", color = RadarRed)
                            StatItem(label = "Synag Baly", value = "$quizScore", color = RadarCyan)
                        }
                    }
                }
            }

            item(span = { GridItemSpan(2) }) {
                Text(
                    text = "DISPETÇER TÜRGENLEŞIK MODULLARY",
                    style = MaterialTheme.typography.labelSmall,
                    color = RadarTextGray,
                    letterSpacing = 1.sp,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            items(modules) { mod ->
                ModuleCard(item = mod, onClick = { onNavigate(mod.route) })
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
            .height(142.dp)
            .clickable(onClick = onClick)
            .testTag("module_${item.route}"),
        colors = CardDefaults.cardColors(containerColor = AtcSurface),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, item.color.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(item.color.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = item.title,
                        tint = item.color,
                        modifier = Modifier.size(24.dp)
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
                    fontSize = 14.sp,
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
