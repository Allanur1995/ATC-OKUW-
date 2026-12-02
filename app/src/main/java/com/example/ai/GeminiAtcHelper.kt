package com.example.ai

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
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
