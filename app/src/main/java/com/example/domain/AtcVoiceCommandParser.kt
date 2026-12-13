package com.example.domain

import com.example.data.UtamTrainingRepository
import com.example.model.Aircraft
import com.example.model.TowerActionType
import com.example.model.TowerAircraft

data class ParsedRadarVoiceCommand(
    val matchedCallsign: String,
    val aircraftId: String,
    val newHeading: Int?,
    val newAltitudeFl: Int?,
    val newSpeedKt: Int?,
    val directFixCode: String?,
    val directTargetX: Float?,
    val directTargetY: Float?,
    val clearedIlsRunway: String?,
    val pilotReadback: String,
    val understoodAnything: Boolean
)

data class ParsedTowerVoiceCommand(
    val aircraftId: String,
    val callsign: String,
    val action: TowerActionType? = null,
    val lightGunSignalId: String? = null,
    val summary: String,
    val understoodAnything: Boolean
)

object AtcVoiceCommandParser {

    private val numberWords = mapOf(
        "zero" to "0", "oh" to "0",
        "one" to "1", "wun" to "1",
        "two" to "2", "too" to "2",
        "three" to "3", "tree" to "3",
        "four" to "4", "fower" to "4",
        "five" to "5", "fife" to "5",
        "six" to "6",
        "seven" to "7",
        "eight" to "8", "ait" to "8",
        "nine" to "9", "niner" to "9"
    )

    private val airlinePrefixes = mapOf(
        "turkmenistan" to "TUA",
        "turkmen" to "TUA",
        "turkish" to "THY",
        "uzbekistan" to "UZB",
        "uzbek" to "UZB",
        "azerbaijan" to "AZQ",
        "kazakh" to "KZR",
        "astana" to "KZR"
    )

    fun normalizeSpokenDigits(raw: String): String {
        var text = raw.lowercase()
        numberWords.forEach { (word, digit) ->
            text = text.replace(Regex("""\b$word\b"""), digit)
        }
        // Collapse isolated spoken digits like "3 1 5" -> "315"
        text = text.replace(Regex("""(?<=\d)\s+(?=\d)"""), "")
        return text
    }

    private fun <T> matchCallsignId(
        normalized: String,
        items: List<T>,
        selectedId: String?,
        idOf: (T) -> String,
        csOf: (T) -> String
    ): T? {
        // 1. Direct callsign match e.g. TUA402
        items.firstOrNull { normalized.contains(csOf(it).lowercase()) }?.let { return it }

        // 2. Spoken airline + digits e.g. "turkmenistan 402"
        airlinePrefixes.forEach { (word, prefix) ->
            if (normalized.contains(word)) {
                val matchByPrefix = items.firstOrNull { cs ->
                    val code = csOf(cs)
                    code.startsWith(prefix, ignoreCase = true) &&
                        normalized.contains(code.filter { it.isDigit() })
                }
                if (matchByPrefix != null) return matchByPrefix
            }
        }

        // 3. Flight digits anywhere e.g. "402"
        items.firstOrNull {
            val digits = csOf(it).filter { c -> c.isDigit() }
            digits.length >= 2 && normalized.contains(digits)
        }?.let { return it }

        // 4. Fallback to selected aircraft
        return items.firstOrNull { idOf(it) == selectedId } ?: items.firstOrNull()
    }

    fun parseRadarCommand(
        rawCommand: String,
        aircraftList: List<Aircraft>,
        selectedId: String?
    ): ParsedRadarVoiceCommand? {
        val norm = normalizeSpokenDigits(rawCommand)
        val target = matchCallsignId(norm, aircraftList, selectedId, { it.id }, { it.callsign })
            ?: return null

        var newHeading: Int? = null
        var newAltFl: Int? = null
        var newSpeed: Int? = null
        var directFixCode: String? = null
        var directX: Float? = null
        var directY: Float? = null
        var ilsRunway: String? = null

        // 1. Heading match
        val hdgRegex = Regex("""(?:heading|hdg|course|turn\s+(?:left|right)\s+(?:to\s+)?(?:heading)?)\s*(\d{1,3})""")
        hdgRegex.find(norm)?.let {
            newHeading = (it.groupValues[1].toIntOrNull() ?: target.assignedHeading) % 360
        }

        // 2. Altitude / Flight Level match
        val flRegex = Regex("""(?:flight\s*level|fl|eselon|эшелон)\s*(\d{2,3})""")
        val ftRegex = Regex("""(?:descend|climb|maintain|altitude|alt)?\s*(\d{4,5})\s*(?:feet|ft|футов)?""")
        val flMatch = flRegex.find(norm)
        if (flMatch != null) {
            newAltFl = (flMatch.groupValues[1].toIntOrNull() ?: target.assignedAltitude).coerceIn(20, 410)
        } else {
            ftRegex.find(norm)?.let { m ->
                val feet = m.groupValues[1].toIntOrNull()
                if (feet != null && feet in 1500..41000) {
                    newAltFl = (feet / 100).coerceIn(20, 410)
                }
            }
        }

        // 3. Speed match (require speed/reduce/increase prefix OR knots/kt suffix so callsign digits aren't captured)
        val spdRegex = Regex("""(?:(?:speed|spd|reduce(?:\s+speed)?|increase(?:\s+speed)?)\s+(\d{3})|(\d{3})\s*(?:knots|kt|kts))""")
        spdRegex.find(norm)?.let { m ->
            val rawNum = m.groupValues[1].ifBlank { m.groupValues[2] }
            val spd = rawNum.toIntOrNull()
            if (spd != null && spd in 140..480) {
                newSpeed = spd
            }
        }

        // 4. Direct-to Waypoint / NDB MR
        if (Regex("""\bmr\b""").containsMatchIn(norm) ||
            norm.contains("mike romeo") ||
            norm.contains("outer marker") ||
            Regex("""\blom\b""").containsMatchIn(norm)
        ) {
            val mr = UtamTrainingRepository.utamNavaids.firstOrNull { it.ident == "MR" }
            if (mr != null) {
                directFixCode = "MR"
                directX = mr.x
                directY = mr.y
            }
        } else {
            val matchedWp = UtamTrainingRepository.utamWaypoints.firstOrNull {
                norm.contains(it.code.lowercase())
            }
            if (matchedWp != null) {
                directFixCode = matchedWp.code
                directX = matchedWp.x
                directY = matchedWp.y
            }
        }

        // 5. Cleared ILS / Approach to Runway 35L / 35R
        if (norm.contains("ils") || norm.contains("approach") || norm.contains("localizer") ||
            norm.contains("polosa") || norm.contains("посадка") || norm.contains("заход") ||
            norm.contains("final") || norm.contains("35l") || norm.contains("35 left") || norm.contains("35r")
        ) {
            ilsRunway = if (norm.contains("35r") || norm.contains("35 right")) "35R" else "35L"
            // Intercept RWY 35L/R final approach via LOM MR / Runway threshold
            val rwyX = if (ilsRunway == "35R") 51.0f else 50.0f
            val interceptY = 60.0f
            if (target.y < 54f) {
                // Aircraft north/west of threshold: guide toward 6 NM South final gate (x=50, y=60) first or direct MR
                directFixCode = directFixCode ?: "ILS $ilsRunway"
                directX = rwyX
                directY = interceptY
            } else {
                // Already south of threshold: align straight onto 350° final course
                newHeading = newHeading ?: 350
            }
            newAltFl = newAltFl ?: 30 // 3,000 ft approach capture
            newSpeed = newSpeed ?: 175
        }

        val understood = newHeading != null || newAltFl != null || newSpeed != null || directFixCode != null || ilsRunway != null
        val parts = mutableListOf<String>()
        newHeading?.let { parts.add("heading ${it.toString().padStart(3, '0')}") }
        newAltFl?.let { parts.add(if (it < 50) "descend ${it * 100} feet QNH" else "FL${it.toString().padStart(3, '0')}") }
        newSpeed?.let { parts.add("speed $it knots") }
        directFixCode?.let { if (ilsRunway == null) parts.add("direct $it") }
        ilsRunway?.let { parts.add("cleared ILS runway $it") }

        val readback = if (understood) {
            "${parts.joinToString(", ")}, ${target.callsign}."
        } else {
            "Say again clearance, ${target.callsign}."
        }

        return ParsedRadarVoiceCommand(
            matchedCallsign = target.callsign,
            aircraftId = target.id,
            newHeading = newHeading,
            newAltitudeFl = newAltFl,
            newSpeedKt = newSpeed,
            directFixCode = directFixCode,
            directTargetX = directX,
            directTargetY = directY,
            clearedIlsRunway = ilsRunway,
            pilotReadback = readback,
            understoodAnything = understood
        )
    }

    fun parseTowerCommand(
        rawCommand: String,
        aircraftList: List<TowerAircraft>,
        selectedId: String?
    ): ParsedTowerVoiceCommand? {
        val norm = normalizeSpokenDigits(rawCommand)
        val target = matchCallsignId(norm, aircraftList, selectedId, { it.id }, { it.callsign })
            ?: return null

        // Light Gun signals via voice
        val lightGun = when {
            norm.contains("flashing green") || norm.contains("flash green") -> "flashing_green"
            norm.contains("steady green") || norm.contains("green light") -> "steady_green"
            norm.contains("flashing red") || norm.contains("flash red") -> "flashing_red"
            norm.contains("steady red") || norm.contains("red light") -> "steady_red"
            else -> null
        }
        if (lightGun != null) {
            return ParsedTowerVoiceCommand(
                aircraftId = target.id,
                callsign = target.callsign,
                lightGunSignalId = lightGun,
                summary = "Light Gun ($lightGun) → ${target.callsign}",
                understoodAnything = true
            )
        }

        val standMatch = Regex("""stand\s*(?:number\s*)?([1-9])""").find(norm)
        val parsedStand = standMatch?.groupValues?.getOrNull(1)?.toIntOrNull()

        val action = when {
            norm.contains("go around") || norm.contains("missed approach") || norm.contains("уход") -> TowerActionType.GO_AROUND
            norm.contains("clear") && norm.contains("land") || norm.contains("посадку") -> TowerActionType.CLEAR_LAND
            norm.contains("takeoff") || norm.contains("take off") || norm.contains("взлет") || norm.contains("взлёт") -> TowerActionType.CLEAR_TAKEOFF
            norm.contains("line up") || norm.contains("wait") || norm.contains("исполнительный") -> TowerActionType.LINE_UP_WAIT
            norm.contains("hold short") || norm.contains("hold position") || norm.contains("stop") || norm.contains("стой") -> TowerActionType.HOLD_SHORT
            (norm.contains("cross") || norm.contains("35r") || norm.contains("apron") || norm.contains("stand") || norm.contains("vacate") || norm.contains("стоянк")) && norm.contains("r1") -> TowerActionType.CROSS_35R_R1
            (norm.contains("cross") || norm.contains("35r") || norm.contains("apron") || norm.contains("stand") || norm.contains("vacate") || norm.contains("стоянк")) && norm.contains("r2") -> TowerActionType.CROSS_35R_R2
            (norm.contains("cross") || norm.contains("35r") || norm.contains("apron") || norm.contains("stand") || norm.contains("vacate") || norm.contains("стоянк")) && Regex("""\b(?:taxiway\s*)?a\b|\balfa\b|\balpha\b""").containsMatchIn(norm) -> TowerActionType.CROSS_35R_A
            norm.contains("cross") || norm.contains("35r") || norm.contains("apron") || norm.contains("stand") || norm.contains("gate") || norm.contains("стоянк") -> TowerActionType.TAXI_TO_APRON
            norm.contains("taxi") || norm.contains("руление") -> TowerActionType.APPROVE_TAXI
            norm.contains("radar") || norm.contains("124") || norm.contains("круг") -> TowerActionType.HANDOFF_RADAR
            else -> null
        }

        val standNote = if (parsedStand != null) " (Stand $parsedStand)" else ""
        return ParsedTowerVoiceCommand(
            aircraftId = target.id,
            callsign = target.callsign,
            action = action,
            summary = if (action != null) "${target.callsign}: ${action.name}$standNote" else "Unrecognized Tower command",
            understoodAnything = action != null
        )
    }
}
