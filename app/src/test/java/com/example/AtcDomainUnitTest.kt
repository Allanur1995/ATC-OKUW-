package com.example

import com.example.data.UtamTrainingRepository
import com.example.domain.MetarParser
import com.example.domain.PhraseologyValidator
import com.example.model.AviationProtocol
import org.junit.Assert.*
import org.junit.Test

class AtcDomainUnitTest {

    @Test
    fun validatorPassesCompliantIcaoDepartureClearance() {
        val drill = UtamTrainingRepository.phraseologyDrills[0]
        val input = "Turkmenistan 315, cleared to Ashgabat via TELMI 35D departure, climb FL120, squawk 4211."
        val result = PhraseologyValidator.validate(drill, input, AviationProtocol.ICAO)
        assertTrue(result.isCompliant)
        assertEquals(100, result.scorePercent)
        assertTrue(result.criticalWarnings.isEmpty())
    }

    @Test
    fun validatorFlagsTakeoffWordInLineUpDrill() {
        val drill = UtamTrainingRepository.phraseologyDrills[1]
        val input = "Turkmenistan 315, runway 35L, line up and wait for takeoff."
        val result = PhraseologyValidator.validate(drill, input, AviationProtocol.ICAO)
        assertFalse(result.isCompliant)
        assertTrue(result.criticalWarnings.any { it.contains("RUNWAY INCURSION", ignoreCase = true) })
    }

    @Test
    fun validatorDetectsInvalidOctalSquawkCode() {
        val drill = UtamTrainingRepository.phraseologyDrills[0]
        val input = "TUA315 cleared to UTAA via TELMI 35D climb FL120 squawk 4289"
        val result = PhraseologyValidator.validate(drill, input, AviationProtocol.ICAO)
        assertTrue(result.criticalWarnings.any { it.contains("octal", ignoreCase = true) })
    }

    @Test
    fun metarParserDecodesUtamReport() {
        val decoded = MetarParser.parse("UTAM 021200Z 34005MPS 9999 SCT045 21/05 Q1018")
        assertEquals("UTAM", decoded.station)
        assertTrue(decoded.wind.contains("340°"))
        assertTrue(decoded.qnh.contains("1018"))
    }
}
