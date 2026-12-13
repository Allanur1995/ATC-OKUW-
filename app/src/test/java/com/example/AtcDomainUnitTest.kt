package com.example

import com.example.data.UtamTrainingRepository
import com.example.domain.EmergencyEvaluator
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

    @Test
    fun emergencyEvaluatorPassesCompliantEngineFireResolution() {
        val scenario = UtamTrainingRepository.emergencyScenarios.first { it.id == "em_eng_fire" }
        val strategy = "Roger Mayday, squawk 7700, turn left heading 170, cleared ILS runway 17R, ARFF fire services alerted."
        val eval = EmergencyEvaluator.evaluate(scenario, strategy)
        assertTrue(eval.passed)
        assertEquals(100, eval.scorePercent)
        assertEquals(25, eval.pointsEarned)
        assertTrue(eval.safetyWarnings.isEmpty())
    }

    @Test
    fun emergencyEvaluatorPenalizesStandbyOnMayday() {
        val scenario = UtamTrainingRepository.emergencyScenarios.first { it.id == "em_low_fuel" }
        val strategy = "Standby Turkish 324, hold at TELMI."
        val eval = EmergencyEvaluator.evaluate(scenario, strategy)
        assertFalse(eval.passed)
        assertEquals(0, eval.pointsEarned)
        assertTrue(eval.safetyWarnings.isNotEmpty())
    }

    @Test
    fun emergencyEvaluatorFlagsHijackWordOnOpenRadio() {
        val scenario = UtamTrainingRepository.emergencyScenarios.first { it.id == "em_hijack_7500" }
        val strategy = "Kargo 408 confirm hijack squawk 7500, notify supervisor and clear traffic."
        val eval = EmergencyEvaluator.evaluate(scenario, strategy)
        assertFalse(eval.passed)
        assertTrue(eval.safetyWarnings.any { it.contains("SECURITY VIOLATION", ignoreCase = true) })
    }

    @Test
    fun utamAipWaypointsNavaidsAndChartsArePopulated() {
        assertEquals(13, UtamTrainingRepository.utamWaypoints.size)
        assertTrue(UtamTrainingRepository.utamWaypoints.any { it.code == "SUVOG" })
        assertTrue(UtamTrainingRepository.utamWaypoints.any { it.code == "TELMI" })
        assertTrue(UtamTrainingRepository.utamNavaids.any { it.ident == "MR" && it.frequency.contains("439") })
        assertTrue(UtamTrainingRepository.utamCharts.any { it.type == com.example.model.UtamChartType.APPROACH })
        assertTrue(UtamTrainingRepository.utamCharts.any { it.type == com.example.model.UtamChartType.ARRIVAL })
        assertTrue(UtamTrainingRepository.utamCharts.any { it.type == com.example.model.UtamChartType.DEPARTURE })
        assertTrue(UtamTrainingRepository.utamCharts.any { it.type == com.example.model.UtamChartType.RADAR })
    }

    @Test
    fun localizationSupportsTurkmenRussianAndEnglish() {
        val tm = com.example.i18n.stringsFor(com.example.i18n.AppLanguage.TM)
        val ru = com.example.i18n.stringsFor(com.example.i18n.AppLanguage.RU)
        val en = com.example.i18n.stringsFor(com.example.i18n.AppLanguage.EN)
        assertNotEquals(tm.progressTitle, ru.progressTitle)
        assertNotEquals(ru.progressTitle, en.progressTitle)
        assertEquals("PROGRESS DASHBOARD", en.progressTitle)
    }

    @Test
    fun quickReferenceContainsIcaoTablesLightGunAndAbbreviations() {
        assertEquals(26, com.example.data.QuickReferenceRepository.phoneticAlphabet.size)
        assertTrue(com.example.data.QuickReferenceRepository.squawkCodes.any { it.code == "7600" })
        assertTrue(com.example.data.QuickReferenceRepository.lightGunSignals.any { it.id == "steady_green" })
        assertTrue(com.example.data.QuickReferenceRepository.abbreviations.any { it.code == "CAVOK" })
    }

    @Test
    fun towerSimulatorHandlesRunwayOccupancyAndLightGunNordo() {
        val init = com.example.domain.TowerSimulatorEngine.initialState()
        // Occupy runway with vehicle
        val withVeh = init.copy(vehicleOnRunway = true)
        assertTrue(com.example.domain.TowerSimulatorEngine.isRunwayOccupied(withVeh))

        // Clearing takeoff while runway occupied causes safety infraction
        val unsafeTakeoff = com.example.domain.TowerSimulatorEngine.applyAction(
            withVeh,
            "t3",
            com.example.model.TowerActionType.CLEAR_TAKEOFF
        )
        assertTrue(unsafeTakeoff.newState.safetyInfractions > 0)

        // Flashing Red Light Gun on NORDO final arrival triggers Go-Around & conflict bonus
        val nordoGoAround = com.example.domain.TowerSimulatorEngine.applyLightGun(
            withVeh,
            "t4",
            "flashing_red"
        )
        val nordoAc = nordoGoAround.newState.aircraft.first { it.id == "t4" }
        assertEquals(com.example.model.TowerFlightPhase.GO_AROUND, nordoAc.phase)
        assertTrue(nordoGoAround.leaderboardPointsToAward > 0)
    }

    @Test
    fun voiceParserGuidesAshgabatFl110InboundToIlsRunway() {
        val list = UtamTrainingRepository.initialAircraft()
        val parsed = com.example.domain.AtcVoiceCommandParser.parseRadarCommand(
            rawCommand = "Turkmenistan four zero two, descend 4000 feet, speed 180 knots, cleared ILS runway 35 left",
            aircraftList = list,
            selectedId = "1"
        )
        assertNotNull(parsed)
        assertEquals("TUA402", parsed!!.matchedCallsign)
        assertEquals(40, parsed.newAltitudeFl)
        assertEquals(180, parsed.newSpeedKt)
        assertEquals("35L", parsed.clearedIlsRunway)
        assertTrue(parsed.understoodAnything)
    }

    @Test
    fun voiceParserRecognizesTowerClearanceAndLightGun() {
        val twrState = com.example.domain.TowerSimulatorEngine.initialState()
        val taxiCmd = com.example.domain.AtcVoiceCommandParser.parseTowerCommand(
            rawCommand = "Turkmenistan 315, cleared to taxi",
            aircraftList = twrState.aircraft,
            selectedId = "t1"
        )
        assertNotNull(taxiCmd)
        assertEquals("TUA315", taxiCmd!!.callsign)
        assertEquals(com.example.model.TowerActionType.APPROVE_TAXI, taxiCmd.action)

        val lightCmd = com.example.domain.AtcVoiceCommandParser.parseTowerCommand(
            rawCommand = "AZQ760 flashing red",
            aircraftList = twrState.aircraft,
            selectedId = "t1"
        )
        assertNotNull(lightCmd)
        assertEquals("flashing_red", lightCmd!!.lightGunSignalId)
    }

    @Test
    fun dailyEngagementAndFlightCategoryParsingWork() {
        val decoded = com.example.data.TrainingPreferencesRepository.decodeDailyMap("2026-12-01:3,2026-12-02:5")
        assertEquals(3, decoded["2026-12-01"])
        assertEquals(5, decoded["2026-12-02"])

        assertEquals(
            com.example.model.FlightCategory.VFR,
            com.example.data.LiveMetarRepository.inferCategoryFromRaw("UTAM 021200Z 34006MPS CAVOK 22/04 Q1018")
        )
        assertEquals(
            com.example.model.FlightCategory.IFR,
            com.example.data.LiveMetarRepository.inferCategoryFromRaw("LTFM 021200Z 04014KT 3500 SHRA BKN009 11/09 Q1011")
        )
    }

    @Test
    fun icaoPhoneticHelperSpellsAndEvaluatesCallsigns() {
        val spelled = com.example.data.IcaoPhoneticHelper.spellOut("TUA315")
        assertEquals(listOf("Tango", "Uniform", "Alfa", "Tree", "Wun", "Fife"), spelled)

        val exactEval = com.example.data.IcaoPhoneticHelper.evaluateSpelling(
            "TUA315",
            "Tango Uniform Alfa Tree Wun Fife"
        )
        assertTrue(exactEval.allCorrect)
        assertEquals(100, exactEval.scorePercent)

        val variantEval = com.example.data.IcaoPhoneticHelper.evaluateSpelling(
            "UTAM9",
            "Uniform Tango Alpha Mike Nine"
        )
        assertTrue(variantEval.allCorrect)
        assertEquals(100, variantEval.scorePercent)

        val partialEval = com.example.data.IcaoPhoneticHelper.evaluateSpelling(
            "UTAM",
            "Uniform Tango Bravo Mike"
        )
        assertFalse(partialEval.allCorrect)
        assertEquals(75, partialEval.scorePercent)
    }

    @Test
    fun metarParserAndRetrofitMoshiDecodeTafAndMixedJsonTypes() {
        val tafSummary = MetarParser.decodeTafSummary(
            "TAF UTAM 021100Z 0212/0312 34007MPS 9999 SCT040 TEMPO 0218/0222 6000 HZ"
        )
        assertTrue(tafSummary.contains("02/12Z–03/12Z"))
        assertTrue(tafSummary.contains("TEMPO (0218/0222)"))

        val json = """{"icaoId":"UTAM","rawOb":"UTAM 021200Z VRB05MPS 9999 CAVOK 22/04 Q1018","wdir":"VRB","wspd":5,"temp":22.4,"dewp":4,"altim":1018.0,"visib":"10+","fltCat":"VFR"}"""
        val adapter = com.example.data.AviationWeatherApi.moshi.adapter(com.example.data.MetarApiDto::class.java)
        val dto = adapter.fromJson(json)
        assertNotNull(dto)
        assertEquals("UTAM", dto!!.icaoId)
        assertEquals("VRB", dto.wdir)
        assertEquals("5", dto.wspd)
        assertEquals("10+", dto.visib)
    }

    @Test
    fun roomDatabasePhraseologyStatsAndStreaksCalculateCorrectly() {
        val now = System.currentTimeMillis()
        val records = listOf(
            com.example.data.PhraseologyDrillRecordEntity(
                id = 1L,
                drillId = "d1",
                station = "UTAM",
                phase = "Delivery",
                scorePercent = 100,
                isCompliant = true,
                protocol = "ICAO",
                timestamp = now
            ),
            com.example.data.PhraseologyDrillRecordEntity(
                id = 2L,
                drillId = "d2",
                station = "UTAM",
                phase = "Tower",
                scorePercent = 90,
                isCompliant = true,
                protocol = "ICAO",
                timestamp = now - 3600_000L
            ),
            com.example.data.PhraseologyDrillRecordEntity(
                id = 3L,
                drillId = "d3",
                station = "UTAA",
                phase = "Approach",
                scorePercent = 60,
                isCompliant = false,
                protocol = "ICAO",
                timestamp = now - 7200_000L
            )
        )

        val stats = com.example.data.AtcRoomDatabase.calculateStats(records)
        assertEquals(3, stats.totalAttempts)
        assertEquals(2, stats.compliantCount)
        assertEquals(83, stats.averageScorePercent)
        assertEquals(66, stats.complianceRatePercent)
        assertEquals(2, stats.compliantStreak)
        assertEquals(1, stats.dayStreak)
        assertEquals(3, stats.recentRecords.size)

        val emptyStats = com.example.data.AtcRoomDatabase.calculateStats(emptyList())
        assertEquals(0, emptyStats.totalAttempts)
        assertEquals(0, emptyStats.compliantStreak)
    }

    @Test
    fun utamRealWorldArrivalSequenceDrillsValidateIcaoPhraseology() {
        val utamDrills = UtamTrainingRepository.phraseologyDrills.filter { it.category == "UTAM_ARRIVAL" }
        assertEquals(7, utamDrills.size)

        // 1. Radar contact + SADAP 35A + 2700ft + TL 050 + QNH + Expect ILS 35L
        val r1 = PhraseologyValidator.validate(
            utamDrills[0],
            "TUA127, Mary Radar, good morning, radar contact, descend altitude 2700 feet via SADAP 35A, runway in use 35L, transition level 050, QNH 1016 Mbar, expect ILS approach for runway 35L.",
            AviationProtocol.ICAO
        )
        assertTrue(r1.isCompliant)
        assertEquals(100, r1.scorePercent)

        // 2. Wrong MSA (2100ft on 35L) triggers warning
        val r1WrongAlt = PhraseologyValidator.validate(
            utamDrills[0],
            "TUA127 Mary Radar radar contact descend 2100 feet via SADAP 35A TL 050 QNH 1016 expect ILS 35L",
            AviationProtocol.ICAO
        )
        assertFalse(r1WrongAlt.isCompliant)
        assertTrue(r1WrongAlt.criticalWarnings.any { it.contains("2700 feet") })

        // 3. 20 km handoff with comma frequency "122,2"
        val r4 = PhraseologyValidator.validate(
            utamDrills[3],
            "TUA127, continue approach and contact Mary Tower 122,2",
            AviationProtocol.ICAO
        )
        assertTrue(r4.isCompliant)

        // 4. Tower crossing parallel RWY 35R to Stand 4
        val r7 = PhraseologyValidator.validate(
            utamDrills[6],
            "TUA127, cross runway 35R via taxiway A, taxi to the apron, follow marshaller instructions, stand number 4.",
            AviationProtocol.ICAO
        )
        assertTrue(r7.isCompliant)
    }

    @Test
    fun towerSimulatorSupportsR1R2TaxiwaysAndCross35RToStand() {
        val init = com.example.domain.TowerSimulatorEngine.initialState()
        val u211 = init.aircraft.first { it.callsign == "UZB211" }
        assertEquals("R1", u211.assignedTaxiway)
        assertEquals(5, u211.assignedStand)

        // Simulate landed UZB211 holding short of RWY 35R on TWY R1
        val holdShort35R = u211.copy(phase = com.example.model.TowerFlightPhase.HOLD_SHORT_35R, progress = 0f)
        val simState = init.copy(aircraft = init.aircraft.map { if (it.id == u211.id) holdShort35R else it })

        // Issue CROSS_35R_R2 via Stand 8
        val crossed = com.example.domain.TowerSimulatorEngine.applyAction(
            state = simState,
            aircraftId = u211.id,
            action = com.example.model.TowerActionType.CROSS_35R_R2,
            requestedStand = 8
        )
        val updated = crossed.newState.aircraft.first { it.id == u211.id }
        assertEquals(com.example.model.TowerFlightPhase.VACATED_TAXI_IN, updated.phase)
        assertEquals("R2", updated.assignedTaxiway)
        assertEquals(8, updated.assignedStand)
        assertTrue(updated.holdingCleared)

        // Voice parser recognizes R1 & R2 cross 35R
        val voiceR1 = com.example.domain.AtcVoiceCommandParser.parseTowerCommand(
            rawCommand = "UZB211 cross runway 35R via R1 taxi to stand 5",
            aircraftList = simState.aircraft,
            selectedId = u211.id
        )
        assertNotNull(voiceR1)
        assertEquals(com.example.model.TowerActionType.CROSS_35R_R1, voiceR1!!.action)
        assertTrue(voiceR1.summary.contains("Stand 5"))
    }
}
