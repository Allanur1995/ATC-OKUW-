package com.example.domain

import com.example.model.MetarData

object MetarParser {

    fun parse(rawInput: String, rawTaf: String? = null): MetarData {
        val cleaned = rawInput.trim().uppercase().replace(Regex("\\s+"), " ")
        if (cleaned.isBlank()) {
            return MetarData(
                station = "UNKNOWN",
                raw = "",
                time = "-",
                wind = "-",
                visibility = "-",
                weather = "-",
                clouds = "-",
                tempDew = "-",
                qnh = "-",
                tafSummary = "-",
                decodedDescription = "METAR koduny giriziň."
            )
        }

        val isTafInput = cleaned.startsWith("TAF")
        val tokens = cleaned.split(" ")
        val station = tokens.firstOrNull {
            Regex("^[A-Z]{4}$").matches(it) && it !in setOf("METAR", "SPECI", "TAF", "AMD", "COR", "AUTO")
        } ?: "UTAM"

        val timeToken = tokens.firstOrNull { Regex("^\\d{6}Z$").matches(it) }
        val validWindowToken = tokens.firstOrNull { Regex("^\\d{4}/\\d{4}$").matches(it) }
        val timeDecoded = when {
            isTafInput && validWindowToken != null -> {
                val (from, to) = validWindowToken.split("/")
                "TAF Valid ${from.take(2)} ${from.drop(2)}:00–${to.take(2)} ${to.drop(2)}:00Z"
            }
            timeToken != null -> {
                "${timeToken.substring(0, 2)}-nji gün, ${timeToken.substring(2, 4)}:${timeToken.substring(4, 6)} UTC"
            }
            else -> "Wagty görkezilmedik"
        }

        val windToken = tokens.firstOrNull { Regex("^(\\d{3}|VRB)\\d{2,3}(G\\d{2,3})?(MPS|KT)$").matches(it) }
        val windDecoded = decodeWind(windToken)

        val visToken = tokens.firstOrNull {
            it == "CAVOK" || Regex("^\\d{4}$").matches(it) || Regex("^\\d+SM$").matches(it)
        }
        val visDecoded = when {
            visToken == "CAVOK" -> "CAVOK (Görüş ≥10 km, 5000ft aşakda bulut ýok)"
            visToken == "9999" -> "10 km ýa-da köp (9999)"
            visToken != null && visToken.endsWith("SM") -> "$visToken (Statute Miles)"
            visToken != null -> "${visToken.toIntOrNull() ?: visToken} metr"
            else -> "Kesgitlenmedik"
        }

        val wxTokens = tokens.filter {
            Regex("^([+-]|VC)?(RA|SN|FG|BR|HZ|TS|SH|DZ|FZ|BLDU|DU|SA|GR|GS)+$").matches(it)
        }
        val weatherDecoded = if (wxTokens.isEmpty()) "Aýratyn howa hadysasy ýok" else wxTokens.joinToString(", ") { decodeWeatherToken(it) }

        val cloudTokens = tokens.filter {
            Regex("^(FEW|SCT|BKN|OVC|VV)\\d{3}(CB|TCU)?$").matches(it) || it == "NSC" || it == "SKC" || it == "CLR"
        }
        val cloudsDecoded = when {
            visToken == "CAVOK" -> "5000ft aşakda bulut ýok (CAVOK)"
            cloudTokens.isEmpty() -> "Bulut maglumaty ýok"
            else -> cloudTokens.joinToString(", ") { decodeCloudToken(it) }
        }

        val tempToken = tokens.firstOrNull { Regex("^M?\\d{2}/M?\\d{2}$").matches(it) }
        val tempDecoded = if (tempToken != null) {
            val parts = tempToken.split("/")
            val t = parts[0].replace("M", "-")
            val d = parts[1].replace("M", "-")
            "Temperatura $t°C / Çyglylyk (Dewpoint) $d°C"
        } else "-"

        val qnhToken = tokens.firstOrNull { Regex("^[QA]\\d{4}$").matches(it) }
        val qnhDecoded = when {
            qnhToken == null -> "-"
            qnhToken.startsWith("Q") -> "QNH ${qnhToken.drop(1)} hPa"
            else -> {
                val rawInHg = qnhToken.drop(1)
                "Altimeter ${rawInHg.substring(0, 2)}.${rawInHg.substring(2)} inHg"
            }
        }

        val categoryNote = when {
            visToken == "CAVOK" || (visToken == "9999" && cloudTokens.none { it.startsWith("OVC00") || it.startsWith("BKN00") }) ->
                "VMC / Amatly uçuş şertleri (Good flying conditions)"
            wxTokens.any { it.contains("TS") || it.contains("SN") || it.contains("FG") } ->
                "IMC / Çylşyrymly howa şertleri — ILS/LVP talap edilip bilner"
            else -> "Standart meteorologik şertler"
        }

        val tafSummaryText = when {
            !rawTaf.isNullOrBlank() -> decodeTafSummary(rawTaf)
            isTafInput -> decodeTafSummary(cleaned)
            else -> "Manual / Live Decoded METAR"
        }

        return MetarData(
            station = station,
            raw = cleaned,
            time = timeDecoded,
            wind = windDecoded,
            visibility = visDecoded,
            weather = weatherDecoded,
            clouds = cloudsDecoded,
            tempDew = tempDecoded,
            qnh = qnhDecoded,
            tafSummary = tafSummaryText,
            decodedDescription = categoryNote
        )
    }

    fun decodeTafSummary(rawTaf: String): String {
        val cleaned = rawTaf.trim().uppercase().replace(Regex("\\s+"), " ")
        if (cleaned.isBlank()) return "-"
        val tokens = cleaned.split(" ")

        val validToken = tokens.firstOrNull { Regex("^\\d{4}/\\d{4}$").matches(it) }
        val validText = if (validToken != null) {
            val (from, to) = validToken.split("/")
            "Valid ${from.take(2)}/${from.drop(2)}Z–${to.take(2)}/${to.drop(2)}Z"
        } else "TAF"

        val changeGroups = mutableListOf<String>()
        var i = 0
        while (i < tokens.size) {
            val t = tokens[i]
            if (t == "TEMPO" || t == "BECMG" || t.startsWith("PROB") || Regex("^FM\\d{6}$").matches(t)) {
                val period = if (i + 1 < tokens.size && Regex("^\\d{4}/\\d{4}$").matches(tokens[i + 1])) {
                    tokens[i + 1]
                } else ""
                changeGroups.add(if (period.isNotEmpty()) "$t ($period)" else t)
            }
            i++
        }

        val wxList = tokens.filter {
            Regex("^([+-]|VC)?(RA|SN|FG|BR|HZ|TS|SH|DZ|FZ|BLDU|DU|SA|GR|GS)+$").matches(it)
        }.distinct().map { decodeWeatherToken(it) }

        val changesNote = if (changeGroups.isEmpty()) "No significant change" else changeGroups.joinToString(", ")
        val wxNote = if (wxList.isEmpty()) "" else " • Wx: ${wxList.joinToString(", ")}"
        return "TAF [$validText]: $changesNote$wxNote\n$cleaned"
    }

    private fun decodeWind(token: String?): String {
        if (token == null) return "Kesgitlenmedik"
        if (token.startsWith("00000")) return "Ýel ýok (Calm)"
        val unit = if (token.endsWith("MPS")) "m/s" else "kt"
        val core = token.removeSuffix("MPS").removeSuffix("KT")
        val dir = core.substring(0, 3)
        val dirStr = if (dir == "VRB") "Üýtgäp durýan (VRB)" else "$dir°"
        val rest = core.substring(3)
        return if (rest.contains("G")) {
            val parts = rest.split("G")
            "$dirStr ugurdan ${parts[0]} $unit (gust ${parts[1]} $unit)"
        } else {
            "$dirStr ugurdan ${rest.toIntOrNull() ?: rest} $unit"
        }
    }

    private fun decodeWeatherToken(token: String): String {
        val intensity = when {
            token.startsWith("-") -> "Ýeňil "
            token.startsWith("+") -> "Güýçli "
            token.startsWith("VC") -> "Golaýda "
            else -> ""
        }
        val code = token.removePrefix("-").removePrefix("+").removePrefix("VC")
        val meaning = when (code) {
            "RA" -> "Ýagyş (Rain)"
            "SN" -> "Gar (Snow)"
            "FG" -> "Ümür (Fog)"
            "BR" -> "Dumanlyk (Mist)"
            "HZ" -> "Tozanly duman (Haze)"
            "DU" -> "Tozan (Dust)"
            "BLDU" -> "Tozan tupany (Blowing Dust)"
            "SA" -> "Çäge (Sand)"
            "SHRA" -> "Güýçli çabga ýagyş (Showers)"
            "TS" -> "Ýyldyrymly tupan (Thunderstorm)"
            "TSRA" -> "Ýyldyrymly ýagyş"
            else -> code
        }
        return "$intensity$meaning"
    }

    private fun decodeCloudToken(token: String): String {
        if (token == "NSC") return "Düýpli bulut ýok (NSC)"
        if (token == "SKC" || token == "CLR") return "Açyk asman ($token)"
        val cover = when (token.take(3)) {
            "FEW" -> "Az bulut (FEW)"
            "SCT" -> "Dagynyk bulut (SCT)"
            "BKN" -> "Gür bulut (BKN)"
            "OVC" -> "Tutuş bulut (OVC)"
            "VV" -> "Wertikal görüş (VV)"
            else -> token.take(3)
        }
        val altDigits = token.substring(3, 6).toIntOrNull() ?: 0
        val altFt = altDigits * 100
        val cb = if (token.endsWith("CB")) " [Cumulonimbus!]" else if (token.endsWith("TCU")) " [Towering Cu]" else ""
        return "$cover ${altFt} ft$cb"
    }
}
