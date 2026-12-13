package com.example.domain

import com.example.model.*

object PhraseologyValidator {

    fun validate(
        drill: PhraseologyDrill,
        rawInput: String,
        protocol: AviationProtocol
    ): PhraseologyValidationResult {
        val normalized = rawInput
            .uppercase()
            .replace(Regex("[,.;:!?\"']"), " ")
            .replace(Regex("\\bDECIMAL\\b"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()

        if (normalized.isBlank()) {
            return PhraseologyValidationResult(
                scorePercent = 0,
                isCompliant = false,
                ruleEvaluations = drill.rules
                    .filter { protocol in it.requiredFor }
                    .map { RuleEvaluation(it.label, false, it.hint) },
                criticalWarnings = listOf("Radio habaryny ýazyň (Transmission cannot be empty)."),
                protocolNote = drill.protocolDifferenceNote,
                referenceTransmission = if (protocol == AviationProtocol.ICAO) {
                    drill.expectedIcaoExample
                } else {
                    drill.expectedFaaExample
                }
            )
        }

        val activeRules = drill.rules.filter { protocol in it.requiredFor }
        val evaluations = activeRules.map { rule ->
            val regex = Regex(rule.regexPattern, RegexOption.IGNORE_CASE)
            RuleEvaluation(
                label = rule.label,
                passed = regex.containsMatchIn(normalized),
                hint = rule.hint
            )
        }

        val warnings = mutableListOf<String>()

        // Drill-specific forbidden / dangerous phraseology
        drill.forbiddenWords.forEach { (pattern, warning) ->
            if (Regex(pattern, RegexOption.IGNORE_CASE).containsMatchIn(normalized)) {
                warnings.add(warning)
            }
        }

        // Global ICAO/FAA safety checks
        if (Regex("\\bOVER AND OUT\\b").containsMatchIn(normalized)) {
            warnings.add("ICAO/FAA Protocol Violation: Never combine 'OVER' and 'OUT' in the same transmission.")
        }
        if (Regex("\\bREPEAT\\b").containsMatchIn(normalized) &&
            !Regex("\\bSAY AGAIN\\b").containsMatchIn(normalized)
        ) {
            warnings.add("Standard Phraseology: Use 'SAY AGAIN' instead of 'REPEAT' (reserved for artillery/military).")
        }
        // Check invalid octal squawk codes (digits 8 or 9)
        val squawkMatch = Regex("\\bSQUAWK\\s+(\\d{4})\\b").find(normalized)
        if (squawkMatch != null) {
            val code = squawkMatch.groupValues[1]
            if (code.any { it == '8' || it == '9' }) {
                warnings.add("Invalid Transponder Code '$code': Squawk codes only use octal digits 0–7.")
            }
        }

        // Check FAA vs ICAO altimeter mismatch warning
        if (protocol == AviationProtocol.ICAO && Regex("\\bALTIMETER\\s+\\d{4}\\b").containsMatchIn(normalized)) {
            warnings.add("Protocol Mismatch (ICAO): UTAM uses metric/hPa QNH (e.g., 'QNH 1018'), whereas 'ALTIMETER' in inches Hg is FAA.")
        }
        if (protocol == AviationProtocol.FAA && Regex("\\bQNH\\b").containsMatchIn(normalized)) {
            warnings.add("Protocol Mismatch (FAA): FAA 7110.65 uses 'ALTIMETER' (e.g., 'ALTIMETER 3006') instead of 'QNH'.")
        }

        val passedCount = evaluations.count { it.passed }
        val totalCount = evaluations.size.coerceAtLeast(1)
        val rawScore = (passedCount * 100) / totalCount
        val penalty = (warnings.size * 20).coerceAtMost(rawScore)
        val finalScore = (rawScore - penalty).coerceIn(0, 100)

        return PhraseologyValidationResult(
            scorePercent = finalScore,
            isCompliant = passedCount == totalCount && warnings.isEmpty(),
            ruleEvaluations = evaluations,
            criticalWarnings = warnings,
            protocolNote = drill.protocolDifferenceNote,
            referenceTransmission = if (protocol == AviationProtocol.ICAO) {
                drill.expectedIcaoExample
            } else {
                drill.expectedFaaExample
            }
        )
    }
}
