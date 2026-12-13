package com.example.model

enum class AviationProtocol(val label: String, val shortLabel: String) {
    ICAO("ICAO Doc 4444 (UTAM / International)", "ICAO"),
    FAA("FAA JO 7110.65 (US Standard)", "FAA")
}

data class Aircraft(
    val id: String,
    val callsign: String,
    val aircraftType: String,
    var x: Float, // Normalized 0f to 100f on UTAM radar scope (50,50 = UTAM ARP)
    var y: Float,
    var altitude: Int, // Flight Level e.g. 120 for FL120, or 40 for 4000ft
    var speed: Int, // knots e.g. 250
    var heading: Int, // degrees 0-359
    var assignedHeading: Int,
    var assignedAltitude: Int,
    var assignedSpeed: Int,
    val origin: String,
    val destination: String,
    val procedure: String, // e.g. "TELMI 17D" or "BASVO 35A"
    val squawk: String,
    val isEmergency: Boolean = false,
    val emergencyType: String? = null,
    val isConflict: Boolean = false
)

data class UtamWaypoint(
    val code: String,
    val x: Float, // 0..100 relative to UTAM radar scope (40 NM radius)
    val y: Float,
    val role: String, // "SID", "STAR", "SID/STAR", "LOM/NDB"
    val coordinates: String = ""
)

enum class UtamChartType {
    RADAR, APPROACH, ARRIVAL, DEPARTURE
}

data class UtamChartProcedure(
    val id: String,
    val name: String,
    val type: UtamChartType,
    val runway: String,
    val waypoints: List<String>, // Sequence of fix codes from/to UTAM
    val altitudeConstraint: String,
    val description: String
)

data class UtamNavaid(
    val ident: String,
    val name: String,
    val frequency: String,
    val x: Float,
    val y: Float,
    val coordinates: String
)

data class ProtocolCheckRule(
    val id: String,
    val label: String,
    val regexPattern: String,
    val requiredFor: Set<AviationProtocol> = setOf(AviationProtocol.ICAO, AviationProtocol.FAA),
    val hint: String
)

data class PhraseologyDrill(
    val id: Int,
    val phase: String,
    val station: String, // e.g., "Mary Tower 122.200", "Mary Radar 124.000"
    val scenarioContext: String,
    val pilotMessage: String,
    val expectedIcaoExample: String,
    val expectedFaaExample: String,
    val quickTokens: List<String>,
    val rules: List<ProtocolCheckRule>,
    val forbiddenWords: List<Pair<String, String>>, // pattern -> warning explanation
    val protocolDifferenceNote: String,
    val category: String = "GENERAL"
)

data class RuleEvaluation(
    val label: String,
    val passed: Boolean,
    val hint: String
)

data class PhraseologyValidationResult(
    val scorePercent: Int,
    val isCompliant: Boolean,
    val ruleEvaluations: List<RuleEvaluation>,
    val criticalWarnings: List<String>,
    val protocolNote: String,
    val referenceTransmission: String
)

data class RadioDrill(
    val id: Int,
    val phase: String,
    val frequency: String,
    val pilotMessage: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String
)

data class MetarData(
    val station: String,
    val raw: String,
    val time: String,
    val wind: String,
    val visibility: String,
    val weather: String,
    val clouds: String,
    val tempDew: String,
    val qnh: String,
    val tafSummary: String,
    val decodedDescription: String
)

enum class FlightCategory(val label: String) {
    VFR("VFR"),
    MVFR("MVFR"),
    IFR("IFR"),
    LIFR("LIFR")
}

data class WeatherMapStation(
    val icao: String,
    val name: String,
    val lat: Double,
    val lon: Double,
    val flightCategory: FlightCategory,
    val windDirDeg: Int,
    val windSpeedKt: Int,
    val visibilityText: String,
    val ceilingText: String,
    val tempDewText: String,
    val qnhText: String,
    val rawMetar: String,
    val isLiveFromApi: Boolean = false
)

data class QuizQuestion(
    val id: Int,
    val category: String,
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String
)

enum class StripStatus(val label: String) {
    PENDING("PLANLANDY"),
    CLEARED("RUGSAT BERILDI"),
    AIRBORNE("UÇUŞDA"),
    HANDOFF("GEÇIRILDI")
}

data class FlightStrip(
    val id: String,
    val callsign: String,
    val aircraftType: String,
    val squawk: String,
    val route: String,
    val runway: String,
    val requestedFl: String,
    val remark: String,
    val status: StripStatus
)

data class UtamFrequency(
    val unit: String,
    val callsign: String,
    val frequency: String,
    val notes: String
)

data class UtamRunwayInfo(
    val designator: String,
    val dimensions: String,
    val surface: String,
    val trueHeading: String,
    val ilsFrequency: String
)

data class EmergencyActionRule(
    val id: String,
    val label: String,
    val regexPattern: String,
    val hint: String
)

data class EmergencySimScenario(
    val id: String,
    val title: String,
    val severity: String, // "MAYDAY" or "PAN-PAN"
    val callsign: String,
    val aircraftType: String,
    val position: String,
    val situationSummary: String,
    val pilotTransmission: String,
    val quickStrategyTokens: List<String>,
    val requiredActions: List<EmergencyActionRule>,
    val prohibitedActions: List<Pair<String, String>>,
    val modelResolution: String
)

data class EmergencyEvaluationResult(
    val scorePercent: Int,
    val passed: Boolean,
    val pointsEarned: Int,
    val checkResults: List<RuleEvaluation>,
    val safetyWarnings: List<String>,
    val modelSolution: String
)

data class AiEmergencyTurn(
    val id: String,
    val speaker: String, // "PILOT" or "CONTROLLER"
    val transmission: String,
    val coachingFeedback: String? = null,
    val turnScore: Int? = null,
    val idealExample: String? = null
)

data class AiEmergencySimState(
    val isActive: Boolean = false,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val scenarioTitle: String = "",
    val severity: String = "MAYDAY",
    val callsign: String = "",
    val aircraftType: String = "",
    val squawk: String = "7700",
    val altitudeText: String = "",
    val fuelAndPob: String = "",
    val flightPhase: String = "STANDBY",
    val latestScore: Int = 0,
    val isResolved: Boolean = false,
    val controllerRole: String = "Mary Radar (124.000 MHz)",
    val transcript: List<AiEmergencyTurn> = emptyList(),
    val suggestedQuickPhrases: List<String> = emptyList(),
    val idealNextTransmission: String = ""
)
