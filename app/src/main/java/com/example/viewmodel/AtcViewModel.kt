package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiStreamState
import com.example.ai.GeminiAtcHelper
import com.example.data.UtamTrainingRepository
import com.example.domain.MetarParser
import com.example.domain.PhraseologyValidator
import com.example.model.*
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

class AtcViewModel : ViewModel() {

    // Radar simulation state
    private val _aircraftList = MutableStateFlow<List<Aircraft>>(UtamTrainingRepository.initialAircraft())
    val aircraftList: StateFlow<List<Aircraft>> = _aircraftList.asStateFlow()

    private val _selectedAircraftId = MutableStateFlow<String?>("1")
    val selectedAircraftId: StateFlow<String?> = _selectedAircraftId.asStateFlow()

    private val _isSimulationRunning = MutableStateFlow(false)
    val isSimulationRunning: StateFlow<Boolean> = _isSimulationRunning.asStateFlow()

    private var simulationJob: Job? = null

    // Phraseology Validator Drills state
    val phraseologyDrills: List<PhraseologyDrill> = UtamTrainingRepository.phraseologyDrills
    val quickRadioDrills: List<RadioDrill> = UtamTrainingRepository.quickRadioDrills

    private val _selectedProtocol = MutableStateFlow(AviationProtocol.ICAO)
    val selectedProtocol: StateFlow<AviationProtocol> = _selectedProtocol.asStateFlow()

    private val _phraseologyValidationResult = MutableStateFlow<PhraseologyValidationResult?>(null)
    val phraseologyValidationResult: StateFlow<PhraseologyValidationResult?> = _phraseologyValidationResult.asStateFlow()

    private val _phraseologyAiState = MutableStateFlow<AiStreamState>(AiStreamState.Idle)
    val phraseologyAiState: StateFlow<AiStreamState> = _phraseologyAiState.asStateFlow()

    // METAR & Live Parser
    val metarList: List<MetarData> = UtamTrainingRepository.metarList
    private val _decodedCustomMetar = MutableStateFlow<MetarData?>(null)
    val decodedCustomMetar: StateFlow<MetarData?> = _decodedCustomMetar.asStateFlow()

    // Quiz state
    val quizQuestions: List<QuizQuestion> = UtamTrainingRepository.quizQuestions
    private val _quizScore = MutableStateFlow(0)
    val quizScore: StateFlow<Int> = _quizScore.asStateFlow()

    // AI Emergency state
    private val _emergencyAiState = MutableStateFlow<AiStreamState>(AiStreamState.Idle)
    val emergencyAiState: StateFlow<AiStreamState> = _emergencyAiState.asStateFlow()

    // Electronic Flight Progress Strips
    private val _flightStrips = MutableStateFlow<List<FlightStrip>>(UtamTrainingRepository.initialFlightStrips())
    val flightStrips: StateFlow<List<FlightStrip>> = _flightStrips.asStateFlow()

    private var emergencyJob: Job? = null
    private var phraseologyAiJob: Job? = null

    fun toggleSimulation() {
        if (_isSimulationRunning.value) {
            stopSimulation()
        } else {
            startSimulation()
        }
    }

    private fun startSimulation() {
        _isSimulationRunning.value = true
        simulationJob?.cancel()
        simulationJob = viewModelScope.launch {
            while (_isSimulationRunning.value) {
                delay(900L)
                updateAircraftPositions()
            }
        }
    }

    private fun stopSimulation() {
        _isSimulationRunning.value = false
        simulationJob?.cancel()
    }

    fun resetRadarTraffic() {
        stopSimulation()
        _aircraftList.value = UtamTrainingRepository.initialAircraft()
        _selectedAircraftId.value = "1"
    }

    private fun updateAircraftPositions() {
        val updated = _aircraftList.value.map { ac ->
            var head = ac.heading
            if (ac.heading != ac.assignedHeading) {
                val diff = (ac.assignedHeading - ac.heading + 540) % 360 - 180
                val turnStep = if (abs(diff) <= 5) abs(diff) else 5
                head = (ac.heading + (if (diff > 0) turnStep else -turnStep) + 360) % 360
            }

            var alt = ac.altitude
            if (ac.altitude != ac.assignedAltitude) {
                val diffAlt = ac.assignedAltitude - ac.altitude
                val stepAlt = if (abs(diffAlt) <= 5) abs(diffAlt) else 5
                alt += if (diffAlt > 0) stepAlt else -stepAlt
            }

            var spd = ac.speed
            if (ac.speed != ac.assignedSpeed) {
                val diffSpd = ac.assignedSpeed - ac.speed
                val stepSpd = if (abs(diffSpd) <= 10) abs(diffSpd) else 10
                spd += if (diffSpd > 0) stepSpd else -stepSpd
            }

            val rad = Math.toRadians((head - 90).toDouble())
            val step = (spd / 320f)
            var nx = ac.x + (cos(rad) * step).toFloat()
            var ny = ac.y + (sin(rad) * step).toFloat()

            if (nx < 3f) nx = 97f
            if (nx > 97f) nx = 3f
            if (ny < 3f) ny = 97f
            if (ny > 97f) ny = 3f

            ac.copy(x = nx, y = ny, heading = head, altitude = alt, speed = spd)
        }

        // Check UTAM radar separation (< 11 scope units horizontally AND < 10 FL (1000 ft) vertically)
        val checkedConflicts = updated.mapIndexed { index, ac1 ->
            var conflict = false
            for (j in updated.indices) {
                if (index != j) {
                    val ac2 = updated[j]
                    val dist = sqrt((ac1.x - ac2.x) * (ac1.x - ac2.x) + (ac1.y - ac2.y) * (ac1.y - ac2.y))
                    val altDiff = abs(ac1.altitude - ac2.altitude)
                    if (dist < 11f && altDiff < 10) {
                        conflict = true
                        break
                    }
                }
            }
            ac1.copy(isConflict = conflict)
        }

        _aircraftList.value = checkedConflicts
    }

    fun selectAircraft(id: String?) {
        _selectedAircraftId.value = id
    }

    fun updateAircraftCommand(newHeading: Int, newAltitude: Int, newSpeed: Int) {
        val selectedId = _selectedAircraftId.value ?: return
        _aircraftList.value = _aircraftList.value.map { ac ->
            if (ac.id == selectedId) {
                ac.copy(
                    assignedHeading = (newHeading + 360) % 360,
                    assignedAltitude = newAltitude.coerceIn(20, 410),
                    assignedSpeed = newSpeed.coerceIn(140, 500)
                )
            } else ac
        }
    }

    fun toggleAircraftEmergency(id: String) {
        _aircraftList.value = _aircraftList.value.map { ac ->
            if (ac.id == id) {
                val nowEmergency = !ac.isEmergency
                ac.copy(
                    isEmergency = nowEmergency,
                    squawk = if (nowEmergency) "7700" else "4211",
                    emergencyType = if (nowEmergency) "Mayday Priority" else null
                )
            } else ac
        }
    }

    // Phraseology Validator actions
    fun setProtocol(protocol: AviationProtocol) {
        _selectedProtocol.value = protocol
        _phraseologyValidationResult.value = null
        _phraseologyAiState.value = AiStreamState.Idle
    }

    fun validatePhraseology(drill: PhraseologyDrill, userInput: String) {
        val result = PhraseologyValidator.validate(drill, userInput, _selectedProtocol.value)
        _phraseologyValidationResult.value = result
    }

    fun clearPhraseologyValidation() {
        _phraseologyValidationResult.value = null
        _phraseologyAiState.value = AiStreamState.Idle
    }

    fun requestAiPhraseologyCheck(drill: PhraseologyDrill, userInput: String) {
        if (userInput.isBlank()) return
        phraseologyAiJob?.cancel()
        phraseologyAiJob = viewModelScope.launch {
            GeminiAtcHelper.streamPhraseologyEvaluation(
                scenarioTitle = "${drill.phase} (${drill.station})",
                pilotCall = drill.pilotMessage,
                traineeResponse = userInput,
                protocol = _selectedProtocol.value.label
            ).collect { state ->
                _phraseologyAiState.value = state
            }
        }
    }

    // Custom METAR decoder
    fun decodeCustomMetar(rawMetar: String) {
        _decodedCustomMetar.value = MetarParser.parse(rawMetar)
    }

    // AI Emergency generator
    fun generateAiEmergency(topic: String) {
        emergencyJob?.cancel()
        emergencyJob = viewModelScope.launch {
            GeminiAtcHelper.streamEmergencyScenario(topic).collect { state ->
                _emergencyAiState.value = state
            }
        }
    }

    // Electronic Flight Strips
    fun cycleStripStatus(stripId: String) {
        _flightStrips.value = _flightStrips.value.map { strip ->
            if (strip.id == stripId) {
                val values = StripStatus.entries
                val next = values[(strip.status.ordinal + 1) % values.size]
                strip.copy(status = next)
            } else strip
        }
    }

    fun addFlightStrip(callsign: String, aircraftType: String, route: String, runway: String, fl: String) {
        val cleanCallsign = callsign.trim().uppercase().ifEmpty { "TUA909" }
        val newStrip = FlightStrip(
            id = "s_${System.currentTimeMillis()}",
            callsign = cleanCallsign,
            aircraftType = aircraftType.trim().uppercase().ifEmpty { "B738/M" },
            squawk = (1000 + (_flightStrips.value.size * 111) % 6000).toString(),
            route = route.trim().uppercase().ifEmpty { "UTAM TELMI35D UTAA" },
            runway = runway.ifEmpty { "35L" },
            requestedFl = fl.trim().uppercase().ifEmpty { "FL340" },
            remark = "NEW FLIGHT PLAN",
            status = StripStatus.PENDING
        )
        _flightStrips.value = listOf(newStrip) + _flightStrips.value
    }

    fun incrementQuizScore() {
        _quizScore.value += 10
    }

    fun resetQuizScore() {
        _quizScore.value = 0
    }
}
