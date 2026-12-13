package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiInteractiveStepResult
import com.example.ai.AiStreamState
import com.example.ai.GeminiAtcHelper
import com.example.ai.GeminiInteractiveEmergencyEngine
import com.example.data.AtcRoomDatabase
import com.example.data.LeaderboardEntry
import com.example.data.LeaderboardRepository
import com.example.data.LiveMetarRepository
import com.example.data.PhraseologyDrillRecordEntity
import com.example.data.PhraseologyRoomStats
import com.example.data.TrainingLog
import com.example.data.TrainingPreferencesRepository
import com.example.data.UtamTrainingRepository
import com.example.domain.AtcVoiceCommandParser
import com.example.domain.EmergencyEvaluator
import com.example.domain.MetarParser
import com.example.domain.PhraseologyValidator
import com.example.domain.TowerSimulatorEngine
import com.example.i18n.AppLanguage
import com.example.model.*
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

class AtcViewModel(
    private val leaderboardRepository: LeaderboardRepository,
    private val prefsRepository: TrainingPreferencesRepository,
    private val roomDatabase: AtcRoomDatabase? = null,
    val currentUserId: String,
    initialDisplayName: String,
    customNameOverride: Boolean = false
) : ViewModel() {

    val language: StateFlow<AppLanguage> = prefsRepository.selectedLanguage
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AppLanguage.TM)

    val trainingSeconds: StateFlow<Long> = prefsRepository.observeTrainingSeconds(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), 0L)

    val emergencyScores: StateFlow<List<Int>> = prefsRepository.observeEmergencyScores(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val dailyActivity: StateFlow<Map<String, Int>> = prefsRepository.observeDailyActivity(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyMap())

    val roomPhraseologyStats: StateFlow<PhraseologyRoomStats> = roomDatabase?.phraseologyDrillDao()
        ?.getRecordsForUser(currentUserId)
        ?.map { AtcRoomDatabase.calculateStats(it) }
        ?.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), PhraseologyRoomStats())
        ?: MutableStateFlow(PhraseologyRoomStats()).asStateFlow()

    private val _displayName = MutableStateFlow(initialDisplayName.ifBlank { "UTAM Dispetçer" })
    val displayName: StateFlow<String> = _displayName.asStateFlow()

    val leaderboardState: StateFlow<UiState<List<LeaderboardEntry>>> =
        leaderboardRepository.observeLeaderboard()
            .map<List<LeaderboardEntry>, UiState<List<LeaderboardEntry>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(UiState.Error(firestoreError?.localizedMessage ?: error.localizedMessage ?: "Reýtingi ýükläp bolmady."))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val trainingLogsState: StateFlow<UiState<List<TrainingLog>>> =
        leaderboardRepository.observeTrainingLogs(currentUserId)
            .map<List<TrainingLog>, UiState<List<TrainingLog>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(UiState.Error(firestoreError?.localizedMessage ?: error.localizedMessage ?: "Tälim taryhyny ýükläp bolmady."))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val myLeaderboardEntry: StateFlow<LeaderboardEntry?> = leaderboardState
        .map { state ->
            (state as? UiState.Success)?.data?.firstOrNull { it.userId == currentUserId }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    private val _lastPointsMessage = MutableStateFlow<String?>(null)
    val lastPointsMessage: StateFlow<String?> = _lastPointsMessage.asStateFlow()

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

    // METAR & Live Weather Map
    private val _metarList = MutableStateFlow<List<MetarData>>(UtamTrainingRepository.metarList)
    val metarList: StateFlow<List<MetarData>> = _metarList.asStateFlow()

    private val _weatherStations = MutableStateFlow<List<WeatherMapStation>>(LiveMetarRepository.initialStations())
    val weatherStations: StateFlow<List<WeatherMapStation>> = _weatherStations.asStateFlow()

    private val _isWeatherRefreshing = MutableStateFlow(false)
    val isWeatherRefreshing: StateFlow<Boolean> = _isWeatherRefreshing.asStateFlow()

    private val _weatherStatusText = MutableStateFlow("UTAM & Regional Cache Ready")
    val weatherStatusText: StateFlow<String> = _weatherStatusText.asStateFlow()

    private val _decodedCustomMetar = MutableStateFlow<MetarData?>(null)
    val decodedCustomMetar: StateFlow<MetarData?> = _decodedCustomMetar.asStateFlow()

    private val _lastRadarVoiceFeedback = MutableStateFlow<String?>(null)
    val lastRadarVoiceFeedback: StateFlow<String?> = _lastRadarVoiceFeedback.asStateFlow()
    private val capturedRunwayIds = mutableSetOf<String>()

    // Quiz state
    val quizQuestions: List<QuizQuestion> = UtamTrainingRepository.quizQuestions
    private val _quizScore = MutableStateFlow(0)
    val quizScore: StateFlow<Int> = _quizScore.asStateFlow()

    // Interactive Randomized Emergency Simulator + AI Examiner state
    val emergencyScenarios: List<EmergencySimScenario> = UtamTrainingRepository.emergencyScenarios
    private val _currentEmergencyScenario = MutableStateFlow(
        UtamTrainingRepository.emergencyScenarios.random()
    )
    val currentEmergencyScenario: StateFlow<EmergencySimScenario> = _currentEmergencyScenario.asStateFlow()

    private val _emergencyEvalResult = MutableStateFlow<EmergencyEvaluationResult?>(null)
    val emergencyEvalResult: StateFlow<EmergencyEvaluationResult?> = _emergencyEvalResult.asStateFlow()

    private val _emergencyStrategyAiState = MutableStateFlow<AiStreamState>(AiStreamState.Idle)
    val emergencyStrategyAiState: StateFlow<AiStreamState> = _emergencyStrategyAiState.asStateFlow()

    // Free-topic AI Emergency Generator state
    private val _emergencyAiState = MutableStateFlow<AiStreamState>(AiStreamState.Idle)
    val emergencyAiState: StateFlow<AiStreamState> = _emergencyAiState.asStateFlow()

    // Interactive Multi-Turn AI Emergency Simulator state
    private val _aiEmergencySimState = MutableStateFlow(AiEmergencySimState())
    val aiEmergencySimState: StateFlow<AiEmergencySimState> = _aiEmergencySimState.asStateFlow()

    // Electronic Flight Progress Strips
    private val _flightStrips = MutableStateFlow<List<FlightStrip>>(UtamTrainingRepository.initialFlightStrips())
    val flightStrips: StateFlow<List<FlightStrip>> = _flightStrips.asStateFlow()

    // UTAM Tower Simulator state
    private val _towerSimState = MutableStateFlow(TowerSimulatorEngine.initialState())
    val towerSimState: StateFlow<TowerSimState> = _towerSimState.asStateFlow()

    private var emergencyJob: Job? = null
    private var emergencyStrategyJob: Job? = null
    private var aiEmergencySimJob: Job? = null
    private var phraseologyAiJob: Job? = null
    private var towerJob: Job? = null
    private var aiSimAwardedCurrentSession = false

    private val scoredQuizIds = mutableSetOf<Int>()
    private val scoredPhraseologyIds = mutableSetOf<Int>()
    private val scoredEmergencyIds = mutableSetOf<String>()

    init {
        viewModelScope.launch {
            leaderboardRepository.ensureUserProfile(
                userId = currentUserId,
                defaultDisplayName = _displayName.value,
                forceUpdateName = customNameOverride
            )
        }
        // Track active training time while the user session is active
        viewModelScope.launch {
            while (isActive) {
                delay(15_000L)
                prefsRepository.addTrainingSeconds(currentUserId, 15L)
            }
        }
    }

    fun setLanguage(lang: AppLanguage) {
        viewModelScope.launch {
            prefsRepository.setLanguage(lang)
        }
    }

    fun clearPointsMessage() {
        _lastPointsMessage.value = null
    }

    fun updateDisplayName(newName: String, onDone: (Boolean, String?) -> Unit = { _, _ -> }) {
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) {
            onDone(false, "At boş bolup bilmez.")
            return
        }
        viewModelScope.launch {
            val res = leaderboardRepository.updateDisplayName(currentUserId, trimmed)
            if (res.isSuccess) {
                _displayName.value = trimmed
                onDone(true, null)
            } else {
                onDone(false, res.exceptionOrNull()?.localizedMessage ?: "Adyny üýtgedip bolmady.")
            }
        }
    }

    private fun currentBestDisplayName(): String {
        return myLeaderboardEntry.value?.displayName?.takeIf { it.isNotBlank() } ?: _displayName.value
    }

    fun toggleSimulation() {
        if (_isSimulationRunning.value) stopSimulation() else startSimulation()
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

        // Check if any ILS-cleared inbound aircraft successfully reached UTAM Runway 35L/R threshold
        checkedConflicts.forEach { ac ->
            val nearThreshold = ac.x in 46.5f..53.5f && ac.y in 47.5f..56.5f && ac.altitude <= 45
            if (nearThreshold && ac.procedure.contains("ILS", ignoreCase = true) && ac.destination == "UTAM") {
                if (capturedRunwayIds.add(ac.id)) {
                    _lastRadarVoiceFeedback.value = "✓ ${ac.callsign} RWY 35L threshold captured! Contact Mary Tower 122.200 (+25 pts)"
                    awardPoints(
                        module = "RADAR",
                        title = "ILS Arrival ${ac.callsign}",
                        points = 25,
                        passed = true,
                        protocol = "RADAR VOICE"
                    )
                }
            }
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

    fun directToPoint(targetX: Float, targetY: Float, procedureLabel: String? = null, targetAltitude: Int? = null) {
        val selectedId = _selectedAircraftId.value ?: return
        _aircraftList.value = _aircraftList.value.map { ac ->
            if (ac.id == selectedId) {
                val dx = (targetX - ac.x).toDouble()
                val dy = -(targetY - ac.y).toDouble() // North is -Y
                val bearing = ((Math.toDegrees(atan2(dx, dy)).roundToInt() % 360) + 360) % 360
                ac.copy(
                    assignedHeading = bearing,
                    assignedAltitude = (targetAltitude ?: ac.assignedAltitude).coerceIn(20, 410),
                    procedure = procedureLabel ?: ac.procedure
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

    // Phraseology Validator actions (+15 points on first pass per drill cycle)
    fun setProtocol(protocol: AviationProtocol) {
        _selectedProtocol.value = protocol
        _phraseologyValidationResult.value = null
        _phraseologyAiState.value = AiStreamState.Idle
    }

    fun validatePhraseology(drill: PhraseologyDrill, userInput: String) {
        val result = PhraseologyValidator.validate(drill, userInput, _selectedProtocol.value)
        _phraseologyValidationResult.value = result
        if (result.isCompliant) {
            if (scoredPhraseologyIds.size >= phraseologyDrills.size) {
                scoredPhraseologyIds.clear()
            }
            if (scoredPhraseologyIds.add(drill.id)) {
                awardPoints(
                    module = "PHRASEOLOGY",
                    title = drill.phase,
                    points = 15,
                    passed = true,
                    protocol = _selectedProtocol.value.shortLabel
                )
            }
        }

        if (roomDatabase != null) {
            viewModelScope.launch {
                roomDatabase.phraseologyDrillDao().insertRecord(
                    PhraseologyDrillRecordEntity(
                        userId = currentUserId,
                        drillId = drill.id.toString(),
                        station = drill.station,
                        phase = drill.phase,
                        scorePercent = result.scorePercent,
                        isCompliant = result.isCompliant,
                        protocol = _selectedProtocol.value.shortLabel
                    )
                )
            }
        }
    }

    fun clearPhraseologyValidation() {
        _phraseologyValidationResult.value = null
        _phraseologyAiState.value = AiStreamState.Idle
        _lastPointsMessage.value = null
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

    // Randomized Emergency Simulation actions (+25 / +10 points)
    fun nextRandomEmergency() {
        val currentId = _currentEmergencyScenario.value.id
        val next = emergencyScenarios.filter { it.id != currentId }.randomOrNull()
            ?: emergencyScenarios.first()
        _currentEmergencyScenario.value = next
        _emergencyEvalResult.value = null
        _emergencyStrategyAiState.value = AiStreamState.Idle
        _lastPointsMessage.value = null
    }

    fun evaluateEmergencyStrategy(userStrategy: String) {
        val scenario = _currentEmergencyScenario.value
        val result = EmergencyEvaluator.evaluate(scenario, userStrategy)
        _emergencyEvalResult.value = result

        // Persist exact emergency percentage score locally for the Progress Bar Chart
        if (userStrategy.isNotBlank()) {
            viewModelScope.launch {
                prefsRepository.recordEmergencyScore(currentUserId, result.scorePercent)
            }
        }

        if (result.pointsEarned > 0) {
            if (scoredEmergencyIds.size >= emergencyScenarios.size) {
                scoredEmergencyIds.clear()
            }
            if (scoredEmergencyIds.add(scenario.id)) {
                awardPoints(
                    module = "EMERGENCY",
                    title = scenario.title,
                    points = result.pointsEarned,
                    passed = result.passed,
                    protocol = scenario.severity
                )
            }
        }
    }

    fun requestAiEmergencyEvaluation(userStrategy: String) {
        if (userStrategy.isBlank()) return
        val scenario = _currentEmergencyScenario.value
        emergencyStrategyJob?.cancel()
        emergencyStrategyJob = viewModelScope.launch {
            GeminiAtcHelper.streamEmergencyStrategyEvaluation(
                scenarioTitle = "${scenario.title} (${scenario.severity} - ${scenario.callsign})",
                pilotTransmission = scenario.pilotTransmission,
                userStrategy = userStrategy
            ).collect { state ->
                _emergencyStrategyAiState.value = state
            }
        }
    }

    fun clearEmergencyResult() {
        _emergencyEvalResult.value = null
        _emergencyStrategyAiState.value = AiStreamState.Idle
        _lastPointsMessage.value = null
    }

    // Custom METAR decoder
    fun decodeCustomMetar(rawMetar: String) {
        _decodedCustomMetar.value = MetarParser.parse(rawMetar)
    }

    // Free-topic AI Emergency generator
    fun generateAiEmergency(topic: String) {
        emergencyJob?.cancel()
        emergencyJob = viewModelScope.launch {
            GeminiAtcHelper.streamEmergencyScenario(topic).collect { state ->
                _emergencyAiState.value = state
            }
        }
    }

    // Interactive Multi-Turn AI Emergency Simulator
    fun startAiEmergencySimulator(topic: String, controllerRole: String) {
        aiEmergencySimJob?.cancel()
        aiSimAwardedCurrentSession = false
        _aiEmergencySimState.value = AiEmergencySimState(
            isActive = true,
            isLoading = true,
            scenarioTitle = topic,
            controllerRole = controllerRole
        )
        aiEmergencySimJob = viewModelScope.launch {
            GeminiInteractiveEmergencyEngine.startScenario(topic, controllerRole).collect { res ->
                when (res) {
                    is AiInteractiveStepResult.Loading -> {
                        _aiEmergencySimState.value = _aiEmergencySimState.value.copy(
                            isLoading = true,
                            errorMessage = null
                        )
                    }
                    is AiInteractiveStepResult.Error -> {
                        _aiEmergencySimState.value = _aiEmergencySimState.value.copy(
                            isLoading = false,
                            errorMessage = res.message
                        )
                    }
                    is AiInteractiveStepResult.Success -> {
                        val openingTurn = AiEmergencyTurn(
                            id = "turn_${System.nanoTime()}",
                            speaker = "PILOT",
                            transmission = res.pilotTransmission,
                            coachingFeedback = res.coachingFeedback,
                            turnScore = null,
                            idealExample = res.idealNextTransmission
                        )
                        _aiEmergencySimState.value = AiEmergencySimState(
                            isActive = true,
                            isLoading = false,
                            errorMessage = null,
                            scenarioTitle = res.scenarioTitle,
                            severity = res.severity,
                            callsign = res.callsign,
                            aircraftType = res.aircraftType,
                            squawk = res.squawk,
                            altitudeText = res.altitudeText,
                            fuelAndPob = res.fuelAndPob,
                            flightPhase = res.flightPhase,
                            latestScore = 0,
                            isResolved = res.isResolved,
                            controllerRole = controllerRole,
                            transcript = listOf(openingTurn),
                            suggestedQuickPhrases = res.suggestedQuickPhrases,
                            idealNextTransmission = res.idealNextTransmission
                        )
                    }
                }
            }
        }
    }

    fun submitAiEmergencyTransmission(controllerText: String) {
        val trimmed = controllerText.trim()
        val current = _aiEmergencySimState.value
        if (trimmed.isEmpty() || !current.isActive || current.isLoading) return

        aiEmergencySimJob?.cancel()
        val controllerTurn = AiEmergencyTurn(
            id = "ctrl_${System.nanoTime()}",
            speaker = "CONTROLLER",
            transmission = trimmed
        )
        val stateWithController = current.copy(
            isLoading = true,
            errorMessage = null,
            transcript = current.transcript + controllerTurn
        )
        _aiEmergencySimState.value = stateWithController

        aiEmergencySimJob = viewModelScope.launch {
            GeminiInteractiveEmergencyEngine.submitControllerTransmission(
                state = stateWithController,
                controllerTransmission = trimmed
            ).collect { res ->
                when (res) {
                    is AiInteractiveStepResult.Loading -> {
                        _aiEmergencySimState.value = _aiEmergencySimState.value.copy(
                            isLoading = true,
                            errorMessage = null
                        )
                    }
                    is AiInteractiveStepResult.Error -> {
                        _aiEmergencySimState.value = _aiEmergencySimState.value.copy(
                            isLoading = false,
                            errorMessage = res.message
                        )
                    }
                    is AiInteractiveStepResult.Success -> {
                        val pilotTurn = AiEmergencyTurn(
                            id = "pilot_${System.nanoTime()}",
                            speaker = "PILOT",
                            transmission = res.pilotTransmission,
                            coachingFeedback = res.coachingFeedback,
                            turnScore = res.turnScore,
                            idealExample = res.idealNextTransmission
                        )
                        val updatedTranscript = stateWithController.transcript + pilotTurn
                        _aiEmergencySimState.value = stateWithController.copy(
                            isLoading = false,
                            errorMessage = null,
                            scenarioTitle = res.scenarioTitle,
                            severity = res.severity,
                            callsign = res.callsign,
                            aircraftType = res.aircraftType,
                            squawk = res.squawk,
                            altitudeText = res.altitudeText,
                            fuelAndPob = res.fuelAndPob,
                            flightPhase = res.flightPhase,
                            latestScore = res.turnScore,
                            isResolved = res.isResolved,
                            transcript = updatedTranscript,
                            suggestedQuickPhrases = res.suggestedQuickPhrases,
                            idealNextTransmission = res.idealNextTransmission
                        )
                        if (res.isResolved && !aiSimAwardedCurrentSession) {
                            aiSimAwardedCurrentSession = true
                            prefsRepository.recordEmergencyScore(currentUserId, res.turnScore)
                            awardPoints(
                                module = "EMERGENCY",
                                title = "AI Live: ${res.scenarioTitle}",
                                points = 25,
                                passed = res.turnScore >= 70,
                                protocol = "${res.severity} AI"
                            )
                        }
                    }
                }
            }
        }
    }

    fun resetAiEmergencySimulator() {
        aiEmergencySimJob?.cancel()
        aiSimAwardedCurrentSession = false
        _aiEmergencySimState.value = AiEmergencySimState()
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

    fun recordQuizAnswer(question: QuizQuestion, isCorrect: Boolean) {
        if (!isCorrect) return
        _quizScore.value += 10
        if (scoredQuizIds.size >= quizQuestions.size) {
            scoredQuizIds.clear()
        }
        if (scoredQuizIds.add(question.id)) {
            awardPoints(
                module = "QUIZ",
                title = question.category,
                points = 10,
                passed = true,
                protocol = "UTAM/ICAO"
            )
        }
    }

    private fun awardPoints(
        module: String,
        title: String,
        points: Int,
        passed: Boolean,
        protocol: String
    ) {
        viewModelScope.launch {
            val res = leaderboardRepository.recordTrainingResult(
                userId = currentUserId,
                displayName = currentBestDisplayName(),
                module = module,
                title = title,
                scoreAwarded = points,
                passed = passed,
                protocol = protocol
            )
            prefsRepository.recordDailyEngagement(currentUserId)
            if (res.isSuccess) {
                _lastPointsMessage.value = "+$points ${language.value.code}: OK"
            } else {
                _lastPointsMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Error"
            }
        }
    }

    // UTAM Tower Simulator Controls
    fun toggleTowerSimulation() {
        val nextRunning = !_towerSimState.value.isRunning
        _towerSimState.value = _towerSimState.value.copy(isRunning = nextRunning)
        towerJob?.cancel()
        if (nextRunning) {
            towerJob = viewModelScope.launch {
                while (isActive && _towerSimState.value.isRunning) {
                    delay(1200L)
                    val outcome = TowerSimulatorEngine.tick(_towerSimState.value)
                    _towerSimState.value = outcome.newState
                    if (outcome.leaderboardPointsToAward > 0) {
                        awardPoints(
                            module = "TOWER",
                            title = outcome.eventTitle.ifBlank { "UTAM Tower Clearance" },
                            points = outcome.leaderboardPointsToAward,
                            passed = true,
                            protocol = "ICAO TWR"
                        )
                    }
                }
            }
        }
    }

    fun resetTowerSimulation() {
        towerJob?.cancel()
        _towerSimState.value = TowerSimulatorEngine.initialState()
    }

    fun selectTowerAircraft(aircraftId: String?) {
        _towerSimState.value = _towerSimState.value.copy(selectedAircraftId = aircraftId)
    }

    fun issueTowerAction(aircraftId: String, action: TowerActionType) {
        val outcome = TowerSimulatorEngine.applyAction(_towerSimState.value, aircraftId, action)
        _towerSimState.value = outcome.newState
        if (outcome.leaderboardPointsToAward > 0) {
            awardPoints(
                module = "TOWER",
                title = outcome.eventTitle.ifBlank { "UTAM Tower Safety" },
                points = outcome.leaderboardPointsToAward,
                passed = true,
                protocol = "ICAO TWR"
            )
        }
    }

    fun sendTowerLightGun(aircraftId: String, signalId: String) {
        val outcome = TowerSimulatorEngine.applyLightGun(_towerSimState.value, aircraftId, signalId)
        _towerSimState.value = outcome.newState
        if (outcome.leaderboardPointsToAward > 0) {
            awardPoints(
                module = "TOWER",
                title = outcome.eventTitle.ifBlank { "Light Gun NORDO" },
                points = outcome.leaderboardPointsToAward,
                passed = true,
                protocol = "LIGHT GUN"
            )
        }
    }

    fun toggleTowerRunwayVehicle() {
        val cur = _towerSimState.value
        val nextVeh = !cur.vehicleOnRunway
        val log = TowerTransmissionLog(
            id = "veh_${System.nanoTime()}",
            speaker = "SYS",
            message = if (nextVeh) {
                "CAR-01 (Runway Inspection) entered RWY 35L! Hold departing/arriving traffic!"
            } else {
                "CAR-01 vacated RWY 35L. Runway clear for operations."
            },
            isAlert = nextVeh
        )
        _towerSimState.value = cur.copy(
            vehicleOnRunway = nextVeh,
            runwayConflictWarning = if (!nextVeh) null else cur.runwayConflictWarning,
            logs = (listOf(log) + cur.logs).take(20)
        )
    }

    fun spawnTowerTraffic() {
        _towerSimState.value = TowerSimulatorEngine.spawnTraffic(_towerSimState.value)
    }

    fun executeTowerVoiceCommand(rawSpoken: String): String {
        val cur = _towerSimState.value
        val parsed = AtcVoiceCommandParser.parseTowerCommand(rawSpoken, cur.aircraft, cur.selectedAircraftId)
            ?: return "No aircraft in Tower sector."
        if (!parsed.understoodAnything) {
            return "Tower didn't recognize command for ${parsed.callsign}. Try: Taxi / Line up / Cleared takeoff / Cleared to land / Go around."
        }
        selectTowerAircraft(parsed.aircraftId)
        parsed.lightGunSignalId?.let { sig ->
            sendTowerLightGun(parsed.aircraftId, sig)
            return parsed.summary
        }
        parsed.action?.let { act ->
            issueTowerAction(parsed.aircraftId, act)
            viewModelScope.launch { prefsRepository.recordDailyEngagement(currentUserId) }
            return _towerSimState.value.aircraft.firstOrNull { it.id == parsed.aircraftId }?.lastReadback ?: parsed.summary
        }
        return parsed.summary
    }

    // Radar Voice Command & UTAA FL110 Inbound Scenario
    fun executeRadarVoiceCommand(rawSpoken: String): String {
        val parsed = AtcVoiceCommandParser.parseRadarCommand(
            rawCommand = rawSpoken,
            aircraftList = _aircraftList.value,
            selectedId = _selectedAircraftId.value
        ) ?: return "No traffic in radar sector."

        if (!parsed.understoodAnything) {
            _lastRadarVoiceFeedback.value = parsed.pilotReadback
            return parsed.pilotReadback
        }

        _selectedAircraftId.value = parsed.aircraftId
        _aircraftList.value = _aircraftList.value.map { ac ->
            if (ac.id != parsed.aircraftId) ac else {
                var computedHeading = parsed.newHeading ?: ac.assignedHeading
                if (parsed.directTargetX != null && parsed.directTargetY != null) {
                    val dx = (parsed.directTargetX - ac.x).toDouble()
                    val dy = -(parsed.directTargetY - ac.y).toDouble()
                    computedHeading = ((Math.toDegrees(atan2(dx, dy)).roundToInt() % 360) + 360) % 360
                }
                val nextProc = when {
                    parsed.clearedIlsRunway != null -> "ILS RWY ${parsed.clearedIlsRunway}"
                    parsed.directFixCode != null -> "DCT ${parsed.directFixCode}"
                    else -> ac.procedure
                }
                ac.copy(
                    assignedHeading = (computedHeading + 360) % 360,
                    assignedAltitude = (parsed.newAltitudeFl ?: ac.assignedAltitude).coerceIn(20, 410),
                    assignedSpeed = (parsed.newSpeedKt ?: ac.assignedSpeed).coerceIn(140, 500),
                    procedure = nextProc
                )
            }
        }
        if (!_isSimulationRunning.value) {
            startSimulation()
        }
        viewModelScope.launch { prefsRepository.recordDailyEngagement(currentUserId) }
        _lastRadarVoiceFeedback.value = "${parsed.matchedCallsign}: ${parsed.pilotReadback}"
        return parsed.pilotReadback
    }

    fun activateAshgabatInboundScenario() {
        capturedRunwayIds.remove("5")
        val inbound = UtamTrainingRepository.ashgabatInboundAircraft()
        val others = _aircraftList.value.filterNot { it.id == "5" }
        _aircraftList.value = others + inbound
        _selectedAircraftId.value = "5"
        if (!_isSimulationRunning.value) startSimulation()
        _lastRadarVoiceFeedback.value = "TUA402 inbound from Ashgabat (UTAA) at FL110 via TELMI — issue Voice Vector/Descend/ILS RWY 35L!"
    }

    // Live METAR Weather Map Sync
    fun refreshLiveWeather() {
        if (_isWeatherRefreshing.value) return
        viewModelScope.launch {
            _isWeatherRefreshing.value = true
            val res = LiveMetarRepository.fetchLiveRegionalWeather()
            _weatherStations.value = res.stations
            _metarList.value = res.stationMetars
            _weatherStatusText.value = res.statusDetail
            _isWeatherRefreshing.value = false
        }
    }
}
