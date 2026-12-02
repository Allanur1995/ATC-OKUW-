package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppStrings
import com.example.model.FlightCategory
import com.example.model.MetarData
import com.example.model.WeatherMapStation
import com.example.ui.theme.*
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

@Composable
fun MetarScreen(
    metarList: List<MetarData>,
    weatherStations: List<WeatherMapStation>,
    isRefreshingWeather: Boolean,
    weatherSourceStatus: String,
    decodedCustomMetar: MetarData?,
    onRefreshLiveWeather: () -> Unit,
    onDecodeMetar: (String) -> Unit,
    onBack: () -> Unit
) {
    val s = LocalAppStrings.current
    var activeTab by remember { mutableIntStateOf(0) } // 0 = Interactive Weather Map, 1 = Decoder & Reports
    var rawInput by remember { mutableStateOf("UTAM 021200Z 17008G14MPS 6000 -RA SCT025 BKN040 16/11 Q1016") }

    // Fetch live METARs once on screen entry if not yet refreshed
    LaunchedEffect(Unit) {
        onRefreshLiveWeather()
    }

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
                        text = s.metarTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = RadarCyan
                    )
                    Text(
                        text = s.metarSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = RadarTextGray,
                        maxLines = 1
                    )
                }
            }
            IconButton(
                onClick = onRefreshLiveWeather,
                enabled = !isRefreshingWeather,
                modifier = Modifier.testTag("refresh_live_metar_btn")
            ) {
                if (isRefreshingWeather) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = RadarCyan)
                } else {
                    Icon(Icons.Default.Refresh, contentDescription = "Refresh Live METAR", tint = RadarGreen)
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Tab Switcher: Interactive Weather Map vs METAR/TAF Decoder
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MetarTabPill(
                label = when (s.language) {
                    AppLanguage.TM -> "Howa Kartasy (Live)"
                    AppLanguage.RU -> "Карта погоды (Live)"
                    AppLanguage.EN -> "Weather Map (Live)"
                },
                selected = activeTab == 0,
                modifier = Modifier.weight(1f).testTag("metar_tab_map"),
                onClick = { activeTab = 0 }
            )
            MetarTabPill(
                label = when (s.language) {
                    AppLanguage.TM -> "METAR / TAF Dekoder"
                    AppLanguage.RU -> "Декодер METAR / TAF"
                    AppLanguage.EN -> "METAR / TAF Decoder"
                },
                selected = activeTab == 1,
                modifier = Modifier.weight(1f).testTag("metar_tab_decoder"),
                onClick = { activeTab = 1 }
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (activeTab == 0) {
            InteractiveWeatherMapTab(
                stations = weatherStations,
                sourceStatus = weatherSourceStatus,
                isRefreshing = isRefreshingWeather,
                onRefresh = onRefreshLiveWeather
            )
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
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
                                    text = s.liveMetarTitle,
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
                                Text(s.decodeMetarBtn, color = Color.Black, fontWeight = FontWeight.Bold)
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
                        text = s.stationReportsTitle,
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
}

@Composable
private fun MetarTabPill(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .height(44.dp)
            .clickable(onClick = onClick),
        color = if (selected) RadarCyan.copy(alpha = 0.2f) else AtcSurface,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, if (selected) RadarCyan else RadarCyan.copy(alpha = 0.25f))
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
            Text(
                text = label,
                color = if (selected) RadarCyan else RadarTextGray,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                fontSize = 11.5.sp,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun InteractiveWeatherMapTab(
    stations: List<WeatherMapStation>,
    sourceStatus: String,
    isRefreshing: Boolean,
    onRefresh: () -> Unit
) {
    var selectedIcao by remember { mutableStateOf("UTAM") }
    var zoom by remember { mutableFloatStateOf(1.15f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var showWindVectors by remember { mutableStateOf(true) }
    var showAirways by remember { mutableStateOf(true) }
    var showVisOverlay by remember { mutableStateOf(true) }

    val selectedStation = stations.firstOrNull { it.icao == selectedIcao } ?: stations.firstOrNull()
    val textMeasurer = rememberTextMeasurer()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Status + Overlay Controls
        Surface(
            color = AtcSurface,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, RadarCyan.copy(alpha = 0.3f))
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (stations.any { it.isLiveFromApi }) RadarGreen else RadarAmber)
                    )
                    Text(
                        text = sourceStatus,
                        color = RadarTextWhite,
                        fontSize = 10.5.sp,
                        maxLines = 1
                    )
                }
                TextButton(
                    onClick = onRefresh,
                    enabled = !isRefreshing,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(if (isRefreshing) "..." else "LIVE SYNC", color = RadarCyan, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Layer Filter Chips + Zoom
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterChip(
                selected = showWindVectors,
                onClick = { showWindVectors = !showWindVectors },
                label = { Text("Wind Vectors", fontSize = 11.sp) }
            )
            FilterChip(
                selected = showVisOverlay,
                onClick = { showVisOverlay = !showVisOverlay },
                label = { Text("Weather Halos", fontSize = 11.sp) }
            )
            FilterChip(
                selected = showAirways,
                onClick = { showAirways = !showAirways },
                label = { Text("Airways", fontSize = 11.sp) }
            )
        }

        // Interactive Map Canvas
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(300.dp)
                .clipToBounds()
                .testTag("weather_map_canvas"),
            color = Color(0xFF05111B),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, RadarCyan.copy(alpha = 0.4f))
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                panOffset = Offset(
                                    x = (panOffset.x + dragAmount.x).coerceIn(-220f, 220f),
                                    y = (panOffset.y + dragAmount.y).coerceIn(-160f, 160f)
                                )
                            }
                        }
                        .pointerInput(stations, zoom, panOffset) {
                            detectTapGestures { tap ->
                                val w = size.width.toFloat()
                                val h = size.height.toFloat()
                                val hit = stations.minByOrNull { st ->
                                    val pt = projectLatLon(st.lat, st.lon, w, h, zoom, panOffset)
                                    hypot((pt.x - tap.x).toDouble(), (pt.y - tap.y).toDouble())
                                }
                                if (hit != null) {
                                    val pt = projectLatLon(hit.lat, hit.lon, w, h, zoom, panOffset)
                                    if (hypot((pt.x - tap.x).toDouble(), (pt.y - tap.y).toDouble()) < 54.0) {
                                        selectedIcao = hit.icao
                                    }
                                }
                            }
                        }
                ) {
                    drawWeatherMapOverlay(
                        stations = stations,
                        selectedIcao = selectedIcao,
                        zoom = zoom,
                        pan = panOffset,
                        showWindVectors = showWindVectors,
                        showAirways = showAirways,
                        showVisOverlay = showVisOverlay,
                        textMeasurer = textMeasurer
                    )
                }

                // Zoom Controls Overlay (Bottom Right)
                Column(
                    modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    SmallMapCtrlBtn("+") { zoom = (zoom + 0.35f).coerceAtMost(2.6f) }
                    SmallMapCtrlBtn("-") { zoom = (zoom - 0.35f).coerceAtLeast(0.85f) }
                    SmallMapCtrlBtn("⌖") {
                        zoom = 1.15f
                        panOffset = Offset.Zero
                    }
                }

                // Flight Category Legend (Top Left)
                Surface(
                    color = AtcBackground.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.align(Alignment.TopStart).padding(8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CatDot("VFR", RadarGreen)
                        CatDot("MVFR", RadarCyan)
                        CatDot("IFR", RadarRed)
                        CatDot("LIFR", RadarPurple)
                    }
                }
            }
        }

        // Quick Airport Selector Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            stations.forEach { st ->
                val catColor = categoryColor(st.flightCategory)
                val selected = st.icao == selectedIcao
                Surface(
                    modifier = Modifier.clickable { selectedIcao = st.icao },
                    color = if (selected) catColor.copy(alpha = 0.22f) else AtcSurface,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, if (selected) catColor else catColor.copy(alpha = 0.3f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(catColor))
                        Text(st.icao, color = RadarTextWhite, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Selected Airport Overlay Inspector Card
        if (selectedStation != null) {
            val catColor = categoryColor(selectedStation.flightCategory)
            Card(
                modifier = Modifier.fillMaxWidth().testTag("selected_weather_card"),
                colors = CardDefaults.cardColors(containerColor = AtcSurface),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, catColor.copy(alpha = 0.55f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "${selectedStation.icao} • ${selectedStation.name}",
                                color = RadarTextWhite,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                            Text(
                                text = "${selectedStation.lat}°, ${selectedStation.lon}° • ${if (selectedStation.isLiveFromApi) "LIVE METAR" else "CACHED"}",
                                color = RadarTextGray,
                                fontSize = 10.5.sp
                            )
                        }
                        Surface(
                            color = catColor.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, catColor)
                        ) {
                            Text(
                                text = selectedStation.flightCategory.label,
                                color = catColor,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        WeatherMiniTile("WIND", "${selectedStation.windDirDeg}° / ${selectedStation.windSpeedKt} kt", RadarCyan, Modifier.weight(1f))
                        WeatherMiniTile("VIS", selectedStation.visibilityText, RadarGreen, Modifier.weight(1f))
                        WeatherMiniTile("CEIL", selectedStation.ceilingText, RadarAmber, Modifier.weight(1f))
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        WeatherMiniTile("TEMP/DEW", selectedStation.tempDewText, RadarTextWhite, Modifier.weight(1f))
                        WeatherMiniTile("PRESSURE", selectedStation.qnhText, RadarCyan, Modifier.weight(1f))
                    }

                    Surface(
                        color = RadarDarkBg,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = selectedStation.rawMetar,
                            color = RadarCyan,
                            fontSize = 11.5.sp,
                            modifier = Modifier.fillMaxWidth().padding(9.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SmallMapCtrlBtn(text: String, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.size(32.dp).clickable(onClick = onClick),
        color = AtcSurface.copy(alpha = 0.9f),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, RadarCyan.copy(alpha = 0.5f))
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(text, color = RadarCyan, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        }
    }
}

@Composable
private fun CatDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(color))
        Text(label, color = color, fontSize = 9.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun WeatherMiniTile(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Surface(modifier = modifier, color = RadarDarkBg, shape = RoundedCornerShape(8.dp)) {
        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
            Text(label, color = RadarTextGray, fontSize = 9.sp)
            Text(value, color = color, fontWeight = FontWeight.Bold, fontSize = 11.5.sp, maxLines = 1)
        }
    }
}

private fun categoryColor(cat: FlightCategory): Color = when (cat) {
    FlightCategory.VFR -> RadarGreen
    FlightCategory.MVFR -> RadarCyan
    FlightCategory.IFR -> RadarRed
    FlightCategory.LIFR -> RadarPurple
}

private fun projectLatLon(
    lat: Double,
    lon: Double,
    w: Float,
    h: Float,
    zoom: Float,
    pan: Offset
): Offset {
    // Center around Central Asia / Turkmenistan (lat 38.0, lon 59.0)
    val baseLon = 58.0
    val baseLat = 37.5
    val scaleX = (w / 44f) * zoom
    val scaleY = (h / 24f) * zoom
    val x = (w / 2f) + ((lon - baseLon) * scaleX).toFloat() + pan.x
    val y = (h / 2f) - ((lat - baseLat) * scaleY).toFloat() + pan.y
    return Offset(x, y)
}

private fun DrawScope.drawWeatherMapOverlay(
    stations: List<WeatherMapStation>,
    selectedIcao: String,
    zoom: Float,
    pan: Offset,
    showWindVectors: Boolean,
    showAirways: Boolean,
    showVisOverlay: Boolean,
    textMeasurer: TextMeasurer
) {
    val w = size.width
    val h = size.height

    // 1. Lat/Lon Grid Graticules
    val gridColor = RadarCyan.copy(alpha = 0.08f)
    for (lonStep in 30..80 step 10) {
        val p1 = projectLatLon(22.0, lonStep.toDouble(), w, h, zoom, pan)
        val p2 = projectLatLon(46.0, lonStep.toDouble(), w, h, zoom, pan)
        drawLine(gridColor, p1, p2, strokeWidth = 1.dp.toPx())
    }
    for (latStep in 25..45 step 5) {
        val p1 = projectLatLon(latStep.toDouble(), 25.0, w, h, zoom, pan)
        val p2 = projectLatLon(latStep.toDouble(), 80.0, w, h, zoom, pan)
        drawLine(gridColor, p1, p2, strokeWidth = 1.dp.toPx())
    }

    val stationMap = stations.associateBy { it.icao }

    // 2. Airways & Turkmenistan Corridor Overlay
    if (showAirways) {
        val routes = listOf(
            "LTFM" to "UBBB",
            "UBBB" to "UTAK",
            "UTAK" to "UTAA",
            "UTAA" to "UTAM",
            "UTAM" to "UTAV",
            "UTAA" to "UTAT",
            "UTAM" to "UTTT",
            "UTTT" to "UAAA",
            "UTAA" to "OMDB"
        )
        val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
        routes.forEach { (from, to) ->
            val s1 = stationMap[from]
            val s2 = stationMap[to]
            if (s1 != null && s2 != null) {
                drawLine(
                    color = RadarCyan.copy(alpha = 0.28f),
                    start = projectLatLon(s1.lat, s1.lon, w, h, zoom, pan),
                    end = projectLatLon(s2.lat, s2.lon, w, h, zoom, pan),
                    strokeWidth = 1.2.dp.toPx(),
                    pathEffect = dash
                )
            }
        }
    }

    // 3. Weather Stations + Halos + Wind Vectors
    stations.forEach { st ->
        val pt = projectLatLon(st.lat, st.lon, w, h, zoom, pan)
        val catColor = categoryColor(st.flightCategory)
        val isSelected = st.icao == selectedIcao

        // Weather Halo overlay (larger translucent weather cell for IFR/LIFR/MVFR)
        if (showVisOverlay) {
            val haloRadius = when (st.flightCategory) {
                FlightCategory.LIFR -> 28.dp.toPx()
                FlightCategory.IFR -> 24.dp.toPx()
                FlightCategory.MVFR -> 19.dp.toPx()
                FlightCategory.VFR -> 13.dp.toPx()
            }
            drawCircle(
                color = catColor.copy(alpha = 0.14f),
                radius = haloRadius,
                center = pt
            )
            drawCircle(
                color = catColor.copy(alpha = 0.35f),
                radius = haloRadius,
                center = pt,
                style = Stroke(width = 1.dp.toPx())
            )
        }

        // Wind Vector Arrow pointing WITH wind direction (from windDirDeg -> +180°)
        if (showWindVectors && st.windSpeedKt > 0) {
            val len = (10f + st.windSpeedKt.coerceAtMost(35) * 0.7f).dp.toPx()
            val rad = Math.toRadians((st.windDirDeg - 90).toDouble())
            val tailPt = Offset(
                pt.x + (cos(rad) * len).toFloat(),
                pt.y + (sin(rad) * len).toFloat()
            )
            drawLine(
                color = RadarAmber.copy(alpha = 0.85f),
                start = pt,
                end = tailPt,
                strokeWidth = 1.8.dp.toPx()
            )
            drawCircle(color = RadarAmber, radius = 2.dp.toPx(), center = tailPt)
        }

        // Selected Ring
        if (isSelected) {
            drawCircle(
                color = Color.White,
                radius = 9.5.dp.toPx(),
                center = pt,
                style = Stroke(width = 1.8.dp.toPx())
            )
        }

        // Airport Dot
        drawCircle(
            color = catColor,
            radius = if (st.icao == "UTAM") 6.5.dp.toPx() else 5.dp.toPx(),
            center = pt
        )

        // ICAO + Temp/Wind Label
        drawText(
            textMeasurer = textMeasurer,
            text = st.icao,
            topLeft = Offset(pt.x + 8.dp.toPx(), pt.y - 10.dp.toPx()),
            style = TextStyle(
                color = if (isSelected) Color.White else catColor,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold
            )
        )
        drawText(
            textMeasurer = textMeasurer,
            text = st.qnhText,
            topLeft = Offset(pt.x + 8.dp.toPx(), pt.y + 1.dp.toPx()),
            style = TextStyle(color = RadarTextGray, fontSize = 8.sp)
        )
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
