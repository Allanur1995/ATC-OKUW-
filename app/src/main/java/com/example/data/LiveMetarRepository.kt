package com.example.data

import com.example.domain.MetarParser
import com.example.model.FlightCategory
import com.example.model.MetarData
import com.example.model.WeatherMapStation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext

data class LiveWeatherFetchResult(
    val stations: List<WeatherMapStation>,
    val stationMetars: List<MetarData>,
    val isLiveSource: Boolean,
    val statusDetail: String
)

object LiveMetarRepository {

    private data class AirportSeed(
        val icao: String,
        val name: String,
        val lat: Double,
        val lon: Double,
        val fallbackRaw: String,
        val fallbackTaf: String
    )

    private val airportSeeds = listOf(
        AirportSeed(
            icao = "UTAM",
            name = "Mary International",
            lat = 37.6217,
            lon = 61.8964,
            fallbackRaw = "UTAM 021200Z 34006MPS 9999 FEW040 22/04 Q1018 NOSIG",
            fallbackTaf = "TAF UTAM 021100Z 0212/0312 34007MPS 9999 SCT040 TEMPO 0218/0222 6000 HZ"
        ),
        AirportSeed(
            icao = "UTAA",
            name = "Ashgabat Intl",
            lat = 37.9868,
            lon = 58.3610,
            fallbackRaw = "UTAA 021200Z 31008MPS 8000 SCT035 20/06 Q1016 NOSIG",
            fallbackTaf = "TAF UTAA 021100Z 0212/0312 32009MPS 9999 SCT035"
        ),
        AirportSeed(
            icao = "UTAV",
            name = "Turkmenabat",
            lat = 39.0833,
            lon = 63.6133,
            fallbackRaw = "UTAV 021200Z 02005MPS CAVOK 23/03 Q1019 NOSIG",
            fallbackTaf = "TAF UTAV 021100Z 0212/0312 03006MPS CAVOK"
        ),
        AirportSeed(
            icao = "UTAT",
            name = "Dashoguz",
            lat = 41.7647,
            lon = 59.8322,
            fallbackRaw = "UTAT 021200Z 04007G12MPS 4000 HZ SCT030 18/02 Q1020",
            fallbackTaf = "TAF UTAT 021100Z 0212/0312 04008MPS 6000 HZ"
        ),
        AirportSeed(
            icao = "UTAK",
            name = "Turkmenbashi",
            lat = 40.0633,
            lon = 53.0072,
            fallbackRaw = "UTAK 021200Z 29011G16MPS 7000 BKN022 17/11 Q1014",
            fallbackTaf = "TAF UTAK 021100Z 0212/0312 29012G17MPS 7000 BKN025"
        ),
        AirportSeed(
            icao = "UTTT",
            name = "Tashkent Intl",
            lat = 41.2579,
            lon = 69.2812,
            fallbackRaw = "UTTT 021200Z 25005MPS 9999 SCT045 19/05 Q1017",
            fallbackTaf = "TAF UTTT 021100Z 0212/0312 26006MPS 9999 SCT050"
        ),
        AirportSeed(
            icao = "UBBB",
            name = "Baku Heydar Aliyev",
            lat = 40.4675,
            lon = 50.0467,
            fallbackRaw = "UBBB 021200Z 35014G20KT 4500 -RA BKN012 OVC020 14/11 Q1012",
            fallbackTaf = "TAF UBBB 021100Z 0212/0312 35015G22KT 4000 -RA BKN010"
        ),
        AirportSeed(
            icao = "UAAA",
            name = "Almaty Intl",
            lat = 43.3521,
            lon = 77.0405,
            fallbackRaw = "UAAA 021200Z 08004MPS 1800 BR BKN007 06/05 Q1022",
            fallbackTaf = "TAF UAAA 021100Z 0212/0312 09005MPS 2000 BR OVC008"
        ),
        AirportSeed(
            icao = "OMDB",
            name = "Dubai Intl",
            lat = 25.2532,
            lon = 55.3657,
            fallbackRaw = "OMDB 021200Z 31012KT CAVOK 29/13 Q1013 NOSIG",
            fallbackTaf = "TAF OMDB 021100Z 0212/0318 30012KT CAVOK"
        ),
        AirportSeed(
            icao = "LTFM",
            name = "Istanbul Airport",
            lat = 41.2753,
            lon = 28.7519,
            fallbackRaw = "LTFM 021200Z 04014KT 3500 SHRA BKN009 11/09 Q1011",
            fallbackTaf = "TAF LTFM 021100Z 0212/0318 04015KT 5000 SHRA BKN012"
        )
    )

    suspend fun fetchLiveRegionalWeather(): LiveWeatherFetchResult = withContext(Dispatchers.IO) {
        val ids = airportSeeds.joinToString(",") { it.icao }
        val liveMap = mutableMapOf<String, WeatherMapStation>()
        val liveTafMap = mutableMapOf<String, String>()
        var apiSucceeded = false
        var statusNote = "Offline / cached METAR & TAF"

        try {
            val (metarDtos, tafDtos) = coroutineScope {
                val metarDeferred = async { AviationWeatherApi.service.getMetars(ids) }
                val tafDeferred = async { runCatching { AviationWeatherApi.service.getTafs(ids) }.getOrDefault(emptyList()) }
                metarDeferred.await() to tafDeferred.await()
            }

            tafDtos.forEach { taf ->
                val icao = taf.icaoId?.uppercase().orEmpty()
                val rawTaf = taf.rawTAF.orEmpty()
                if (icao.isNotBlank() && rawTaf.isNotBlank()) {
                    liveTafMap[icao] = rawTaf
                }
            }

            metarDtos.forEach { dto ->
                val icao = dto.icaoId?.uppercase().orEmpty()
                val seed = airportSeeds.firstOrNull { it.icao == icao } ?: return@forEach
                val rawOb = dto.rawOb?.takeIf { it.isNotBlank() } ?: seed.fallbackRaw
                val wdir = dto.wdir?.toDoubleOrNull()?.toInt() ?: extractWindDir(rawOb)
                val wspd = dto.wspd?.toDoubleOrNull()?.toInt() ?: extractWindSpd(rawOb)
                val temp = dto.temp?.toDoubleOrNull()?.toInt()?.toString() ?: "--"
                val dewp = dto.dewp?.toDoubleOrNull()?.toInt()?.toString() ?: "--"
                val altim = dto.altim?.toDoubleOrNull()?.let { "Q${it.toInt()}" } ?: extractQnh(rawOb)
                val visib = dto.visib?.takeIf { it.isNotBlank() } ?: extractVis(rawOb)
                val fltCat = when (dto.fltCat?.uppercase()) {
                    "LIFR" -> FlightCategory.LIFR
                    "IFR" -> FlightCategory.IFR
                    "MVFR" -> FlightCategory.MVFR
                    "VFR" -> FlightCategory.VFR
                    else -> inferCategoryFromRaw(rawOb)
                }
                liveMap[icao] = WeatherMapStation(
                    icao = icao,
                    name = seed.name,
                    lat = seed.lat,
                    lon = seed.lon,
                    flightCategory = fltCat,
                    windDirDeg = wdir,
                    windSpeedKt = wspd,
                    visibilityText = visib,
                    ceilingText = extractCeiling(rawOb),
                    tempDewText = "$temp°/$dewp°C",
                    qnhText = altim,
                    rawMetar = rawOb,
                    isLiveFromApi = true
                )
            }

            if (liveMap.isNotEmpty()) {
                apiSucceeded = true
                statusNote = "Live Retrofit NOAA (${liveMap.size} METAR, ${liveTafMap.size} TAF)"
            }
        } catch (e: Exception) {
            statusNote = "Offline cache (${e.localizedMessage?.take(36) ?: "No network"})"
        }

        val combinedStations = airportSeeds.map { seed ->
            liveMap[seed.icao] ?: buildFallbackStation(seed)
        }

        val metarList = combinedStations.map { st ->
            val seed = airportSeeds.first { it.icao == st.icao }
            val rawTaf = liveTafMap[st.icao] ?: seed.fallbackTaf
            MetarParser.parse(st.rawMetar, rawTaf).copy(
                station = "${st.icao} (${seed.name})"
            )
        }

        LiveWeatherFetchResult(
            stations = combinedStations,
            stationMetars = metarList,
            isLiveSource = apiSucceeded,
            statusDetail = statusNote
        )
    }

    fun initialStations(): List<WeatherMapStation> = airportSeeds.map { buildFallbackStation(it) }

    private fun buildFallbackStation(seed: AirportSeed): WeatherMapStation {
        val parsed = MetarParser.parse(seed.fallbackRaw, seed.fallbackTaf)
        return WeatherMapStation(
            icao = seed.icao,
            name = seed.name,
            lat = seed.lat,
            lon = seed.lon,
            flightCategory = inferCategoryFromRaw(seed.fallbackRaw),
            windDirDeg = extractWindDir(seed.fallbackRaw),
            windSpeedKt = extractWindSpd(seed.fallbackRaw),
            visibilityText = parsed.visibility,
            ceilingText = extractCeiling(seed.fallbackRaw),
            tempDewText = parsed.tempDew,
            qnhText = extractQnh(seed.fallbackRaw),
            rawMetar = seed.fallbackRaw,
            isLiveFromApi = false
        )
    }

    private fun extractWindDir(raw: String): Int {
        val m = Regex("""(\d{3})\d{2}(?:G\d{2})?(?:KT|MPS)""").find(raw)
        return m?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 340
    }

    private fun extractWindSpd(raw: String): Int {
        val m = Regex("""\d{3}(\d{2})(?:G\d{2})?(KT|MPS)""").find(raw) ?: return 10
        val spd = m.groupValues[1].toIntOrNull() ?: 10
        return if (m.groupValues[2] == "MPS") (spd * 1.94f).toInt() else spd
    }

    private fun extractQnh(raw: String): String {
        val m = Regex("""Q(\d{4})""").find(raw)
        return m?.value ?: "Q1018"
    }

    private fun extractVis(raw: String): String {
        if (raw.contains("CAVOK")) return "10+ km (CAVOK)"
        val m = Regex("""\b(\d{4})\b""").find(raw)
        return m?.value?.let { if (it == "9999") "10+ km" else "${it} m" } ?: "10+ km"
    }

    private fun extractCeiling(raw: String): String {
        if (raw.contains("CAVOK")) return "CAVOK"
        val m = Regex("""(BKN|OVC)(\d{3})""").find(raw)
        return if (m != null) "${m.groupValues[1]} ${m.groupValues[2].toInt() * 100}ft" else "SCT/FEW"
    }

    fun inferCategoryFromRaw(raw: String): FlightCategory {
        if (raw.contains("CAVOK")) return FlightCategory.VFR
        val visMeters = Regex("""\b(\d{4})\b""").find(raw)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 9999
        val ceilingHundreds = Regex("""(?:BKN|OVC)(\d{3})""").find(raw)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 50
        return when {
            visMeters < 1600 || ceilingHundreds < 5 -> FlightCategory.LIFR
            visMeters < 5000 || ceilingHundreds < 10 -> FlightCategory.IFR
            visMeters < 8000 || ceilingHundreds <= 30 -> FlightCategory.MVFR
            else -> FlightCategory.VFR
        }
    }
}
