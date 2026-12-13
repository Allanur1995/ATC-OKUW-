package com.example.ai

import android.util.Log
import com.example.model.AiEmergencySimState
import com.example.model.AiEmergencyTurn
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "GeminiAtcHelper"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

sealed interface AiStreamState {
    data object Idle : AiStreamState
    data object Loading : AiStreamState
    data class Streaming(val text: String) : AiStreamState
    data class Success(val text: String) : AiStreamState
    data class Error(val message: String) : AiStreamState
}

object GeminiAtcHelper {

    private fun createModel(
        modelName: String,
        level: ThinkingLevel,
        systemPrompt: String
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        },
        systemInstruction = content { text(systemPrompt) }
    )

    private val emergencySystemInstruction = """
        You are an ICAO Senior Air Traffic Control Instructor specializing in UTAM (Mary International Airport, Turkmenistan - Elevation 728ft, Runways 17R/35L 3800m & 17L/35R 2800m, TWR 122.200 MHz, RDR 124.000 MHz, ATIS 128.300 MHz, ILS 35L 111.500 MHz, ILS 35R 109.700 MHz, Fixes: ARKEK, BASVO, TELMI, LUNEB, NELIN, SADAP).
        Provide structured, realistic, practical emergency training scenarios and dispatcher action plans in clear English and Turkmen aviation terminology.
    """.trimIndent()

    private val phraseologySystemInstruction = """
        You are a strict ICAO Doc 4444 and FAA JO 7110.65 Aviation Phraseology Examiner at Mary International Airport (UTAM).
        Evaluate the trainee dispatcher/controller radio transmission concisely:
        1. Protocol Compliance (PASS / NEEDS CORRECTION)
        2. ICAO Doc 4444 vs FAA 7110.65 notes (e.g., QNH hPa vs Altimeter inHg, altitude/FL format, runway readback, prohibited terms)
        3. Exact Corrected Standard Transmission.
        Include concise Turkmen summary at the end.
    """.trimIndent()

    private val primaryEmergencyModel by lazy {
        createModel("gemini-4-hydrogen", ThinkingLevel.LOW, emergencySystemInstruction)
    }

    private val fallbackEmergencyModel by lazy {
        createModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, emergencySystemInstruction)
    }

    private val primaryPhraseologyModel by lazy {
        createModel("gemini-4-hydrogen", ThinkingLevel.LOW, phraseologySystemInstruction)
    }

    private val fallbackPhraseologyModel by lazy {
        createModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, phraseologySystemInstruction)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    fun streamEmergencyScenario(topic: String): Flow<AiStreamState> = flow {
        emit(AiStreamState.Loading)
        val prompt = """
            Create a realistic Air Traffic Control & Flight Dispatcher emergency training scenario at Mary International Airport (UTAM).
            Emergency Topic: $topic
            Include:
            1. Aircraft Callsign, Type & Route (to/from UTAM)
            2. Initial Pilot Mayday / Pan-Pan Transmission (using Mary Tower 122.200 or Mary Radar 124.000)
            3. Step-by-step ATC & Dispatcher Action Checklist (Squawk, Separation, Runway 17R/35L selection, Crash/Fire/Rescue coordination)
            4. Concise Turkmen summary (Türkmençe gysgaça düşündiriş).
        """.trimIndent()

        try {
            val fullText = runWithFallback(primaryEmergencyModel, fallbackEmergencyModel) { model ->
                val accumulated = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        accumulated.append(delta)
                        emit(AiStreamState.Streaming(accumulated.toString()))
                    }
                }
                accumulated.toString()
            }
            if (fullText.isNotBlank()) {
                emit(AiStreamState.Success(fullText))
            } else {
                emit(AiStreamState.Error("Model boş jogap gaýtardy. Gaýtadan synanyşyň."))
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Emergency AI generation timed out", e)
            emit(AiStreamState.Error("Wagty gutardy (Timeout). Gaýtadan synanyşyň."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Emergency AI generation failed", e)
            emit(AiStreamState.Error(e.localizedMessage ?: "AI hyzmatyna birigip bolmady."))
        }
    }

    fun streamPhraseologyEvaluation(
        scenarioTitle: String,
        pilotCall: String,
        traineeResponse: String,
        protocol: String
    ): Flow<AiStreamState> = flow {
        emit(AiStreamState.Loading)
        val prompt = """
            Airport: UTAM (Mary International Airport)
            Protocol Standard: $protocol
            Scenario: $scenarioTitle
            Pilot Transmission: "$pilotCall"
            Trainee Dispatcher Transmission: "$traineeResponse"

            Validate every ICAO/FAA phraseology detail (callsign order, runway/ILS designation, altitude/flight level, QNH/Altimeter, squawk, forbidden words).
        """.trimIndent()

        try {
            val fullText = runWithFallback(primaryPhraseologyModel, fallbackPhraseologyModel) { model ->
                val accumulated = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        accumulated.append(delta)
                        emit(AiStreamState.Streaming(accumulated.toString()))
                    }
                }
                accumulated.toString()
            }
            if (fullText.isNotBlank()) {
                emit(AiStreamState.Success(fullText))
            } else {
                emit(AiStreamState.Error("Model boş jogap gaýtardy."))
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Phraseology AI check timed out", e)
            emit(AiStreamState.Error("AI barlagyň wagty gutardy (Timeout)."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Phraseology AI check failed", e)
            emit(AiStreamState.Error(e.localizedMessage ?: "AI barlagynda ýalňyşlyk ýüze çykdy."))
        }
    }

    fun streamEmergencyStrategyEvaluation(
        scenarioTitle: String,
        pilotTransmission: String,
        userStrategy: String
    ): Flow<AiStreamState> = flow {
        emit(AiStreamState.Loading)
        val prompt = """
            Airport: UTAM (Mary International Airport - Runways 17R/35L 3800m, 17L/35R 2800m, TWR 122.200, RDR 124.000)
            Emergency Scenario: $scenarioTitle
            Pilot Call: "$pilotTransmission"
            Dispatcher/Controller Resolution Strategy: "$userStrategy"

            Evaluate the user's strategy against ICAO Doc 4444 & FAA 7110.65 emergency handling protocols:
            1. Rating (EXCELLENT / ADEQUATE / UNSAFE)
            2. Did they acknowledge emergency, manage squawk (7700/7500), ensure separation/descent, gather POB/fuel, and alert ARFF/Runway?
            3. Specific improvements + short Turkmen summary (Türkmençe gysgaça baha).
        """.trimIndent()

        try {
            val fullText = runWithFallback(primaryPhraseologyModel, fallbackPhraseologyModel) { model ->
                val accumulated = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        accumulated.append(delta)
                        emit(AiStreamState.Streaming(accumulated.toString()))
                    }
                }
                accumulated.toString()
            }
            if (fullText.isNotBlank()) {
                emit(AiStreamState.Success(fullText))
            } else {
                emit(AiStreamState.Error("Model boş jogap gaýtardy."))
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Emergency evaluation timed out", e)
            emit(AiStreamState.Error("AI barlagyň wagty gutardy (Timeout)."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Emergency evaluation failed", e)
            emit(AiStreamState.Error(e.localizedMessage ?: "AI barlagynda näsazlyk."))
        }
    }
}

sealed interface AiInteractiveStepResult {
    data object Loading : AiInteractiveStepResult
    data class Success(
        val scenarioTitle: String,
        val severity: String,
        val callsign: String,
        val aircraftType: String,
        val squawk: String,
        val altitudeText: String,
        val fuelAndPob: String,
        val flightPhase: String,
        val pilotTransmission: String,
        val coachingFeedback: String,
        val turnScore: Int,
        val isResolved: Boolean,
        val suggestedQuickPhrases: List<String>,
        val idealNextTransmission: String
    ) : AiInteractiveStepResult
    data class Error(val message: String) : AiInteractiveStepResult
}

object GeminiInteractiveEmergencyEngine {

    private const val TAG_INTERACTIVE = "GeminiEmergencySim"

    private val interactiveSchema = Schema.obj(
        properties = mapOf(
            "scenarioTitle" to Schema.string(description = "Short descriptive title of the UTAM inflight emergency"),
            "severity" to Schema.enumeration(listOf("MAYDAY", "PAN-PAN"), description = "Emergency urgency level"),
            "callsign" to Schema.string(description = "Aircraft radio callsign e.g. Turkmenistan 127 (TUA127)"),
            "aircraftType" to Schema.string(description = "ICAO aircraft type e.g. B738 or A321"),
            "squawk" to Schema.string(description = "4-digit transponder squawk code e.g. 7700 or 7500"),
            "altitudeText" to Schema.string(description = "Current altitude/FL and heading/distance from UTAM"),
            "fuelAndPob" to Schema.string(description = "Souls on board and fuel endurance e.g. 142 POB / 45 min"),
            "flightPhase" to Schema.string(description = "Current emergency phase e.g. MAYDAY DECLARED, VECTORS 35L, FINAL 35L, SAFE LANDING"),
            "pilotTransmission" to Schema.string(description = "Realistic next radio transmission spoken by the pilot in standard ICAO phraseology"),
            "coachingFeedback" to Schema.string(description = "Concise evaluation of the controller/dispatcher's last transmission (or initial briefing on turn 1) with Turkmen explanation"),
            "turnScore" to Schema.integer(description = "Score 0 to 100 evaluating the controller/dispatcher ICAO phraseology compliance (0 on initial turn)"),
            "isResolved" to Schema.boolean(description = "True only once the emergency aircraft has safely landed / stopped / diverted cleanly"),
            "suggestedQuickPhrases" to Schema.array(
                items = Schema.string(),
                description = "3 to 5 concise standard ICAO phraseology chips the controller can tap or adapt next"
            ),
            "idealNextTransmission" to Schema.string(description = "One model standard ICAO controller response for the current situation")
        )
    )

    private val interactiveSystemPrompt = """
        You are an interactive AI Flight Crew + Senior ICAO Doc 4444 ATC Examiner running a live emergency simulator at Mary International Airport (UTAM, Turkmenistan).
        UTAM Airfield Facts:
        - Elevation: 728 ft (222 m), Transition Level: FL050, QNH in Mbar/hPa.
        - Mary Radar (124.000 MHz): 60 km zone up to FL150; MSA 2,700 ft on RWY 35L (CRS 354°, 3800m, ILS 111.50) via SADAP 35A, MSA 2,100 ft on RWY 17R (CRS 174°, 3800m) via SADAP 17A; parallel RWY 17L/35R (2800m); Taxiways A, R1, R2; Apron Stands 1-9.
        - Mary Tower: 122.200 MHz.
        Behavior:
        - Play BOTH the distressed pilot (realistic readbacks, questioning unsafe/ambiguous clearances, reporting aircraft state evolution) AND the ICAO examiner (coachingFeedback in English + concise Turkmen summary).
        - Penalize unsafe instructions (e.g., STANDBY on MAYDAY, sending hydraulic/heavy emergency to short 2800m 35R instead of 3800m 35L/17R, descending below MSA 2700ft/2100ft, missing ROGER MAYDAY/PAN-PAN, mentioning hijack aloud on 7500).
        - Progress the flight logically across 2-4 turns from initial Mayday -> acknowledgement/vectors/descent -> ILS/NDB & ARFF coordination -> final landing clearance -> safe landing & vacate (isResolved = true).
    """.trimIndent()

    private fun interactiveConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = interactiveSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryInteractiveModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = interactiveConfig(ThinkingLevel.LOW),
            systemInstruction = content { text(interactiveSystemPrompt) }
        )
    }

    private val fallbackInteractiveModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = interactiveConfig(ThinkingLevel.MINIMAL),
            systemInstruction = content { text(interactiveSystemPrompt) }
        )
    }

    private fun isTransient(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || Regex("\\b(?:400|401|403)\\b").containsMatchIn(msg)) return false
            return Regex("\\b(?:429|503|504)\\b").containsMatchIn(msg) ||
                listOf("unavailable", "overloaded", "high demand", "quota", "rate limit", "deadline exceeded").any { it in msg }
        }
        return false
    }

    private suspend fun executeInteractiveJson(prompt: String): String {
        try {
            return withTimeout(25_000L) {
                val sb = StringBuilder()
                primaryInteractiveModel.generateContentStream(prompt).collect { chunk ->
                    sb.append(chunk.text.orEmpty())
                }
                sb.toString()
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG_INTERACTIVE, "Primary interactive model timed out; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransient(e)) throw e
            Log.w(TAG_INTERACTIVE, "Primary interactive model transient error; falling back", e)
        }
        return withTimeout(35_000L) {
            val sb = StringBuilder()
            fallbackInteractiveModel.generateContentStream(prompt).collect { chunk ->
                sb.append(chunk.text.orEmpty())
            }
            sb.toString()
        }
    }

    private fun parseStep(jsonStr: String): AiInteractiveStepResult.Success {
        val obj = JSONObject(jsonStr)
        val phrasesJson = obj.optJSONArray("suggestedQuickPhrases")
        val phrases = buildList {
            if (phrasesJson != null) {
                for (i in 0 until phrasesJson.length()) {
                    val item = phrasesJson.optString(i).trim()
                    if (item.isNotEmpty()) add(item)
                }
            }
        }
        return AiInteractiveStepResult.Success(
            scenarioTitle = obj.optString("scenarioTitle", "UTAM Inflight Emergency"),
            severity = obj.optString("severity", "MAYDAY"),
            callsign = obj.optString("callsign", "TUA127"),
            aircraftType = obj.optString("aircraftType", "B738"),
            squawk = obj.optString("squawk", "7700"),
            altitudeText = obj.optString("altitudeText", "FL110 • 55 km NW UTAM"),
            fuelAndPob = obj.optString("fuelAndPob", "134 POB / 45 min"),
            flightPhase = obj.optString("flightPhase", "MAYDAY DECLARED"),
            pilotTransmission = obj.optString("pilotTransmission", ""),
            coachingFeedback = obj.optString("coachingFeedback", ""),
            turnScore = obj.optInt("turnScore", 0).coerceIn(0, 100),
            isResolved = obj.optBoolean("isResolved", false),
            suggestedQuickPhrases = phrases,
            idealNextTransmission = obj.optString("idealNextTransmission", "")
        )
    }

    fun startScenario(topic: String, controllerRole: String): Flow<AiInteractiveStepResult> = flow {
        emit(AiInteractiveStepResult.Loading)
        val prompt = """
            Initialize a brand-new interactive inflight emergency simulation at UTAM.
            Controller Role: $controllerRole
            Requested Topic: $topic
            Generate the opening situation, realistic aircraft telemetry, and the pilot's first MAYDAY or PAN-PAN radio call. Set turnScore to 0 and isResolved to false. Give a short Turkmen+English tactical briefing in coachingFeedback.
        """.trimIndent()
        try {
            val rawJson = executeInteractiveJson(prompt)
            if (rawJson.isBlank()) {
                emit(AiInteractiveStepResult.Error("AI model boş jogap gaýtardy."))
            } else {
                emit(parseStep(rawJson))
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG_INTERACTIVE, "Interactive start timed out", e)
            emit(AiInteractiveStepResult.Error("Wagty gutardy (Timeout). Gaýtadan synanyşyň."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG_INTERACTIVE, "Interactive start failed", e)
            emit(AiInteractiveStepResult.Error(e.localizedMessage ?: "AI simulýatory açyp bolmady."))
        }
    }

    fun submitControllerTransmission(
        state: AiEmergencySimState,
        controllerTransmission: String
    ): Flow<AiInteractiveStepResult> = flow {
        emit(AiInteractiveStepResult.Loading)
        val historySummary = state.transcript.takeLast(8).joinToString("\n") { turn ->
            "[${turn.speaker}]: ${turn.transmission}"
        }
        val prompt = """
            Continue the interactive UTAM emergency simulation.
            Controller Role: ${state.controllerRole}
            Current Scenario: ${state.scenarioTitle} (${state.severity})
            Aircraft: ${state.callsign} (${state.aircraftType}) | Squawk: ${state.squawk}
            Previous Telemetry: ${state.altitudeText} | ${state.fuelAndPob} | Phase: ${state.flightPhase}

            Radio Transcript So Far:
            $historySummary

            Latest Controller/Dispatcher Transmission:
            "$controllerTransmission"

            Evaluate the controller's ICAO phraseology and safety actions (turnScore 0..100, concise English+Turkmen feedback), update aircraft position/phase/squawk realistically, and output the pilot's next radio call. Set isResolved=true if the aircraft is now safely cleared/landed/vacated or emergency resolved.
        """.trimIndent()
        try {
            val rawJson = executeInteractiveJson(prompt)
            if (rawJson.isBlank()) {
                emit(AiInteractiveStepResult.Error("AI model boş jogap gaýtardy."))
            } else {
                emit(parseStep(rawJson))
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG_INTERACTIVE, "Interactive turn timed out", e)
            emit(AiInteractiveStepResult.Error("Wagty gutardy (Timeout). Gaýtadan synanyşyň."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG_INTERACTIVE, "Interactive turn failed", e)
            emit(AiInteractiveStepResult.Error(e.localizedMessage ?: "AI jogabyny alyp bolmady."))
        }
    }
}

