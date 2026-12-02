package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.MetarData
import com.example.ui.theme.*

@Composable
fun MetarScreen(
    metarList: List<MetarData>,
    decodedCustomMetar: MetarData?,
    onDecodeMetar: (String) -> Unit,
    onBack: () -> Unit
) {
    var rawInput by remember { mutableStateOf("UTAM 021200Z 17008G14MPS 6000 -RA SCT025 BKN040 16/11 Q1016") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AtcBackground)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp, vertical = 12.dp)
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
                    text = "METAR / TAF DEKODER",
                    style = MaterialTheme.typography.titleLarge,
                    color = RadarCyan
                )
                Text(
                    text = "UTAM & Türkmenistan Howa Menzilleri",
                    style = MaterialTheme.typography.bodyMedium,
                    color = RadarTextGray
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // Interactive Custom METAR Parser Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = RadarCardElevated),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, RadarCyan.copy(alpha = 0.45f))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.Cloud, contentDescription = null, tint = RadarCyan, modifier = Modifier.size(18.dp))
                            Text(
                                text = "JANLY METAR DEKODER (Islendik METAR ýazyň)",
                                color = RadarCyan,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                        OutlinedTextField(
                            value = rawInput,
                            onValueChange = { rawInput = it },
                            modifier = Modifier.fillMaxWidth().testTag("custom_metar_input"),
                            textStyle = MaterialTheme.typography.labelMedium.copy(color = RadarTextWhite),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = RadarCyan,
                                unfocusedBorderColor = RadarCyan.copy(alpha = 0.3f),
                                focusedContainerColor = RadarDarkBg,
                                unfocusedContainerColor = RadarDarkBg
                            )
                        )
                        Button(
                            onClick = { onDecodeMetar(rawInput) },
                            modifier = Modifier.fillMaxWidth().height(46.dp).testTag("decode_metar_btn"),
                            colors = ButtonDefaults.buttonColors(containerColor = RadarCyan),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Default.Search, contentDescription = null, tint = Color.Black, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("DEKODIRLE (DECODE METAR)", color = Color.Black, fontWeight = FontWeight.Bold)
                        }

                        if (decodedCustomMetar != null) {
                            HorizontalDivider(color = RadarCyan.copy(alpha = 0.2f))
                            MetarCardContent(decodedCustomMetar)
                        }
                    }
                }
            }

            item {
                Text(
                    text = "MENZILLER BOÝUNÇA AKTUAL HASABATLAR",
                    style = MaterialTheme.typography.labelSmall,
                    color = RadarTextGray
                )
            }

            items(metarList) { metar ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("metar_${metar.station.take(4)}"),
                    colors = CardDefaults.cardColors(containerColor = AtcSurface),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, RadarAmber.copy(alpha = 0.35f))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        MetarCardContent(metar)
                    }
                }
            }
        }
    }
}

@Composable
private fun MetarCardContent(metar: MetarData) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = metar.station,
                color = RadarAmber,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
            Text(text = metar.time, color = RadarTextGray, fontSize = 11.sp)
        }

        Surface(
            color = RadarDarkBg,
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, RadarCyan.copy(alpha = 0.2f))
        ) {
            Text(
                text = metar.raw,
                style = MaterialTheme.typography.labelMedium,
                color = RadarCyan,
                modifier = Modifier.fillMaxWidth().padding(10.dp)
            )
        }

        MetarDetailRow(label = "Ýel (Wind)", value = metar.wind)
        MetarDetailRow(label = "Görüş (Vis)", value = metar.visibility)
        MetarDetailRow(label = "Hadysa (Wx)", value = metar.weather)
        MetarDetailRow(label = "Bulut (Cloud)", value = metar.clouds)
        MetarDetailRow(label = "Temp / Dew", value = metar.tempDew)
        MetarDetailRow(label = "Basyş (QNH)", value = metar.qnh)

        if (metar.tafSummary != "-" && metar.tafSummary.isNotBlank()) {
            Text(
                text = metar.tafSummary,
                style = MaterialTheme.typography.labelSmall,
                color = RadarPurple
            )
        }
        Text(
            text = "💡 ${metar.decodedDescription}",
            color = RadarGreen,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
fun MetarDetailRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 1.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, color = RadarTextGray, fontSize = 12.sp)
        Text(text = value, color = RadarTextWhite, fontSize = 12.sp, fontWeight = FontWeight.Medium)
    }
}
