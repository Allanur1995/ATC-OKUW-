package com.example.domain

import com.example.model.*

object EmergencyEvaluator {

    fun evaluate(
        scenario: EmergencySimScenario,
        rawStrategy: String
    ): EmergencyEvaluationResult {
        val normalized = rawStrategy
            .uppercase()
            .replace(Regex("[,.;:!?\"']"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()

        if (normalized.isBlank()) {
            return EmergencyEvaluationResult(
                scorePercent = 0,
                passed = false,
                pointsEarned = 0,
                checkResults = scenario.requiredActions.map {
                    RuleEvaluation(it.label, false, it.hint)
                },
                safetyWarnings = listOf("Dispetçer hereket meýilnamasyny ýazyň ýa-da sesli aýdyň."),
                modelSolution = scenario.modelResolution
            )
        }

        val checks = scenario.requiredActions.map { rule ->
            val matched = Regex(rule.regexPattern, RegexOption.IGNORE_CASE).containsMatchIn(normalized)
            RuleEvaluation(rule.label, matched, rule.hint)
        }

        val warnings = mutableListOf<String>()
        scenario.prohibitedActions.forEach { (pattern, warning) ->
            if (Regex(pattern, RegexOption.IGNORE_CASE).containsMatchIn(normalized)) {
                warnings.add(warning)
            }
        }
        if (Regex("\\bSTANDBY\\b").containsMatchIn(normalized) && scenario.severity == "MAYDAY") {
            warnings.add("CRITICAL: Never instruct a MAYDAY aircraft to 'STANDBY' during an active emergency!")
        }

        val passedCount = checks.count { it.passed }
        val total = checks.size.coerceAtLeast(1)
        val baseScore = (passedCount * 100) / total
        val penalty = (warnings.size * 25).coerceAtMost(baseScore)
        val finalScore = (baseScore - penalty).coerceIn(0, 100)
        val passed = finalScore >= 75 && warnings.isEmpty()

        return EmergencyEvaluationResult(
            scorePercent = finalScore,
            passed = passed,
            pointsEarned = if (passed) 25 else if (finalScore >= 50) 10 else 0,
            checkResults = checks,
            safetyWarnings = warnings,
            modelSolution = scenario.modelResolution
        )
    }
}
