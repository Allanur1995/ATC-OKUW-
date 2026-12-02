package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.AiStreamState
import com.example.ui.theme.*

@Composable
fun EmergencyScreen(
    aiState: AiStreamState,
    onGenerateScenario: (String) -> Unit,
    onBack: () -> Unit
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
            .background(AtcBackground)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .verticalScroll(rememberScrollState())
    ) {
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
                    contentDescription = "Back",
                    tint = RadarCyan
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Column {
                Text(
                    text = "AI AWARIÝA TÄLIMI (UTAM)",
                    style = MaterialTheme.typography.titleLarge,
                    color = RadarRed
                )
                Text(
                    text = "Gemini AI • Mary International Airport",
                    style = MaterialTheme.typography.bodyMedium,
                    color = RadarTextGray
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = "KRIZIS ÝAGDAÝYNY SAÝLAŇ:",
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
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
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
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Selected",
                            tint = RadarRed,
                            modifier = Modifier.size(18.dp)
                        )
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
                    Text(
                        text = "UTAM Dispetçer Hereket Meýilnamasy",
                        color = RadarRed,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }

                when (aiState) {
                    is AiStreamState.Idle -> {
                        Text(
                            text = "Ýokardaky krizis temalarynyň birini saýlap, düwmä basyň. Gemini AI UTAM howa menzili üçin real wagt awariýa tälim ssenariýasyny düzer.",
                            color = RadarTextGray,
                            fontSize = 13.sp,
                            lineHeight = 19.sp,
                            modifier = Modifier.testTag("ai_scenario_text")
                        )
                    }
                    is AiStreamState.Loading -> {
                        Text(
                            text = "Firebase AI Logic (Gemini) bilen birikdirilýär...",
                            color = RadarAmber,
                            fontSize = 13.sp,
                            modifier = Modifier.testTag("ai_scenario_text")
                        )
                    }
                    is AiStreamState.Streaming -> {
                        Text(
                            text = aiState.text,
                            color = RadarTextWhite,
                            fontSize = 13.sp,
                            lineHeight = 20.sp,
                            modifier = Modifier.testTag("ai_scenario_text")
                        )
                    }
                    is AiStreamState.Success -> {
                        Text(
                            text = aiState.text,
                            color = RadarTextWhite,
                            fontSize = 13.sp,
                            lineHeight = 20.sp,
                            modifier = Modifier.testTag("ai_scenario_text")
                        )
                    }
                    is AiStreamState.Error -> {
                        Text(
                            text = "⚠ ${aiState.message}",
                            color = RadarRed,
                            fontSize = 13.sp,
                            lineHeight = 19.sp,
                            modifier = Modifier.testTag("ai_scenario_text")
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}
