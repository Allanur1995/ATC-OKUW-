package com.example.domain

import com.example.model.*

data class TowerActionOutcome(
    val newState: TowerSimState,
    val leaderboardPointsToAward: Int = 0,
    val eventTitle: String = ""
)

object TowerSimulatorEngine {

    private val sampleCallsigns = listOf(
        Triple("TUA408", "B738", "TELMI 35D"),
        Triple("KZR912", "A21N", "SADAP 35A"),
        Triple("UZB219", "A320", "ILS RWY 35L"),
        Triple("THY328", "B739", "ARKEK 35D"),
        Triple("AZQ816", "E190", "BASVO 35A"),
        Triple("TUA104", "B77W", "SUVOG 35D")
    )

    fun initialState(): TowerSimState = TowerSimState(
        isRunning = false,
        activeRunway = "35L",
        windText = "350° / 10 KT",
        qnhText = "QNH 1018",
        vehicleOnRunway = false,
        runwayConflictWarning = null,
        clearancesCompleted = 0,
        safetyInfractions = 0,
        towerScore = 0,
        selectedAircraftId = "t1",
        aircraft = listOf(
            TowerAircraft(
                id = "t1",
                callsign = "TUA315",
                aircraftType = "B738",
                isDeparture = true,
                phase = TowerFlightPhase.AT_APRON,
                progress = 0.0f,
                squawk = "4211",
                standOrRoute = "Stand 2 • TELMI 35D",
                assignedTaxiway = "A",
                assignedStand = 2,
                lastReadback = "Mary Tower, TUA315 Stand 2, request push and taxi RWY 35L."
            ),
            TowerAircraft(
                id = "t2",
                callsign = "UZB211",
                aircraftType = "A320",
                isDeparture = false,
                phase = TowerFlightPhase.FINAL_APPROACH,
                progress = 0.25f,
                squawk = "5520",
                standOrRoute = "ILS RWY 35L (6.5 NM)",
                assignedTaxiway = "R1",
                assignedStand = 5,
                lastReadback = "Mary Tower, UZB211 good morning, final RWY 35L."
            ),
            TowerAircraft(
                id = "t3",
                callsign = "THY324",
                aircraftType = "A321",
                isDeparture = true,
                phase = TowerFlightPhase.HOLD_SHORT_35L,
                progress = 0.0f,
                squawk = "3144",
                standOrRoute = "HP TWY A • ARKEK 35D",
                assignedTaxiway = "A",
                assignedStand = 9,
                lastReadback = "Holding short RWY 35L via TWY A, THY324."
            ),
            TowerAircraft(
                id = "t4",
                callsign = "AZQ760",
                aircraftType = "E190",
                isDeparture = false,
                phase = TowerFlightPhase.FINAL_APPROACH,
                progress = 0.05f,
                squawk = "7600",
                isNordo = true,
                standOrRoute = "NORDO 7600 • 9 NM Final",
                assignedTaxiway = "R2",
                assignedStand = 7,
                lastReadback = "SQ 7600 (NO RADIO) — Use Light Gun!"
            )
        ),
        logs = listOf(
            TowerTransmissionLog(
                id = "init_1",
                speaker = "SYS",
                message = "Mary Tower (122.200 MHz) active. RWY 35L (3800m) & 35R (2800m). TWYs A, R1, R2 | East Stands 1–9."
            ),
            TowerTransmissionLog(
                id = "init_2",
                speaker = "UZB211",
                message = "Mary Tower, UZB211, good morning, final RWY 35L, 6.5 miles."
            ),
            TowerTransmissionLog(
                id = "init_3",
                speaker = "SYS",
                message = "AZQ760 squawking 7600 (NORDO) on 9 NM final — use Tower Light Gun signals!",
                isAlert = true
            )
        )
    )

    fun isRunwayOccupied(state: TowerSimState, excludeAircraftId: String? = null): Boolean {
        if (state.vehicleOnRunway) return true
        return state.aircraft.any { ac ->
            ac.id != excludeAircraftId && (
                ac.phase == TowerFlightPhase.LINE_UP ||
                    ac.phase == TowerFlightPhase.TAKEOFF_ROLL ||
                    ac.phase == TowerFlightPhase.LANDING_ROLL
                )
        }
    }

    fun tick(state: TowerSimState): TowerActionOutcome {
        var newInfractions = state.safetyInfractions
        var newCompleted = state.clearancesCompleted
        var newScore = state.towerScore
        var pointsToAward = 0
        var eventTitle = ""
        val newLogs = state.logs.toMutableList()
        var conflictMsg: String? = null

        val updatedAircraft = state.aircraft.mapNotNull { ac ->
            when (ac.phase) {
                TowerFlightPhase.TAXI_OUT -> {
                    val np = ac.progress + 0.16f
                    if (np >= 1.0f) {
                        newLogs.add(
                            0,
                            TowerTransmissionLog(
                                id = "log_${System.nanoTime()}",
                                speaker = ac.callsign,
                                message = "${ac.callsign} crossed 35R, holding short RWY 35L via TWY ${ac.assignedTaxiway}, ready."
                            )
                        )
                        ac.copy(phase = TowerFlightPhase.HOLD_SHORT_35L, progress = 0f, holdingCleared = false)
                    } else {
                        ac.copy(progress = np)
                    }
                }

                TowerFlightPhase.TAKEOFF_ROLL -> {
                    val np = ac.progress + 0.24f
                    if (np >= 1.0f) {
                        newCompleted += 1
                        newScore += 20
                        pointsToAward += 15
                        eventTitle = "Departure ${ac.callsign} RWY 35L"
                        newLogs.add(
                            0,
                            TowerTransmissionLog(
                                id = "log_${System.nanoTime()}",
                                speaker = ac.callsign,
                                message = "${ac.callsign} airborne RWY 35L, contacting Mary Radar 124.000."
                            )
                        )
                        ac.copy(phase = TowerFlightPhase.AIRBORNE_DEPARTED, progress = 0.1f)
                    } else {
                        ac.copy(progress = np)
                    }
                }

                TowerFlightPhase.AIRBORNE_DEPARTED -> {
                    val np = ac.progress + 0.20f
                    if (np >= 1.0f) null else ac.copy(progress = np)
                }

                TowerFlightPhase.FINAL_APPROACH -> {
                    val np = ac.progress + 0.08f
                    if (np >= 0.90f) {
                        val rwyBusy = isRunwayOccupied(state, excludeAircraftId = ac.id)
                        if (ac.holdingCleared && !rwyBusy) {
                            newCompleted += 1
                            newScore += 20
                            pointsToAward += 15
                            eventTitle = "Safe Landing ${ac.callsign} RWY 35L"
                            newLogs.add(
                                0,
                                TowerTransmissionLog(
                                    id = "log_${System.nanoTime()}",
                                    speaker = ac.callsign,
                                    message = "${ac.callsign} on the ground RWY 35L, vacating via TWY ${ac.assignedTaxiway}."
                                )
                            )
                            ac.copy(phase = TowerFlightPhase.LANDING_ROLL, progress = 0f, holdingCleared = false)
                        } else if (rwyBusy) {
                            newInfractions += 1
                            newScore = (newScore - 15).coerceAtLeast(0)
                            conflictMsg = "RUNWAY INCURSION! ${ac.callsign} executing forced Go-Around (RWY 35L occupied)."
                            newLogs.add(
                                0,
                                TowerTransmissionLog(
                                    id = "log_${System.nanoTime()}",
                                    speaker = "SYS",
                                    message = conflictMsg,
                                    isAlert = true
                                )
                            )
                            ac.copy(phase = TowerFlightPhase.GO_AROUND, progress = 0f, holdingCleared = false)
                        } else {
                            newLogs.add(
                                0,
                                TowerTransmissionLog(
                                    id = "log_${System.nanoTime()}",
                                    speaker = ac.callsign,
                                    message = if (ac.isNordo) {
                                        "${ac.callsign} (NORDO) at minimums without Steady Green Light Gun — Going Around!"
                                    } else {
                                        "${ac.callsign} going around, no landing clearance received!"
                                    },
                                    isAlert = true
                                )
                            )
                            ac.copy(phase = TowerFlightPhase.GO_AROUND, progress = 0f, holdingCleared = false)
                        }
                    } else {
                        if (np >= 0.65f && !ac.holdingCleared && ac.progress < 0.65f) {
                            newLogs.add(
                                0,
                                TowerTransmissionLog(
                                    id = "log_${System.nanoTime()}",
                                    speaker = ac.callsign,
                                    message = if (ac.isNordo) {
                                        "${ac.callsign} (NORDO) 2 NM final — FLASH STEADY GREEN or FLASHING RED!"
                                    } else {
                                        "Mary Tower, ${ac.callsign} 2 NM final RWY 35L, request landing clearance."
                                    },
                                    isAlert = true
                                )
                            )
                        }
                        ac.copy(progress = np)
                    }
                }

                TowerFlightPhase.LANDING_ROLL -> {
                    val np = ac.progress + 0.25f
                    if (np >= 1.0f) {
                        newLogs.add(
                            0,
                            TowerTransmissionLog(
                                id = "log_${System.nanoTime()}",
                                speaker = ac.callsign,
                                message = "${ac.callsign} vacated RWY 35L via TWY ${ac.assignedTaxiway}, holding short RWY 35R — request cross RWY 35R to Stand ${ac.assignedStand}."
                            )
                        )
                        ac.copy(
                            phase = TowerFlightPhase.HOLD_SHORT_35R,
                            progress = 0f,
                            holdingCleared = false,
                            lastReadback = "Holding short 35R on TWY ${ac.assignedTaxiway}"
                        )
                    } else {
                        ac.copy(progress = np)
                    }
                }

                TowerFlightPhase.VACATED_TAXI_IN -> {
                    if (ac.holdingCleared) {
                        val np = ac.progress + 0.22f
                        if (np >= 1.0f) {
                            newCompleted += 1
                            newScore += 10
                            pointsToAward += 10
                            eventTitle = "Crossed 35R & Parked ${ac.callsign} Stand ${ac.assignedStand}"
                            newLogs.add(
                                0,
                                TowerTransmissionLog(
                                    id = "log_${System.nanoTime()}",
                                    speaker = ac.callsign,
                                    message = "${ac.callsign} parked at Stand ${ac.assignedStand} (Marshaller)."
                                )
                            )
                            null
                        } else {
                            ac.copy(progress = np)
                        }
                    } else ac
                }

                TowerFlightPhase.GO_AROUND -> {
                    val np = ac.progress + 0.20f
                    if (np >= 1.0f) null else ac.copy(progress = np)
                }

                else -> ac
            }
        }

        val onRunwayCount = updatedAircraft.count {
            it.phase == TowerFlightPhase.LINE_UP ||
                it.phase == TowerFlightPhase.TAKEOFF_ROLL ||
                it.phase == TowerFlightPhase.LANDING_ROLL
        } + (if (state.vehicleOnRunway) 1 else 0)

        if (conflictMsg == null && onRunwayCount > 1) {
            conflictMsg = "ALERT: Multiple units on RWY 35L simultaneously!"
        }

        val nextSelected = if (updatedAircraft.any { it.id == state.selectedAircraftId }) {
            state.selectedAircraftId
        } else {
            updatedAircraft.firstOrNull()?.id
        }

        return TowerActionOutcome(
            newState = state.copy(
                aircraft = updatedAircraft,
                selectedAircraftId = nextSelected,
                runwayConflictWarning = conflictMsg,
                clearancesCompleted = newCompleted,
                safetyInfractions = newInfractions,
                towerScore = newScore,
                logs = newLogs.take(24)
            ),
            leaderboardPointsToAward = pointsToAward,
            eventTitle = eventTitle
        )
    }

    fun applyAction(
        state: TowerSimState,
        aircraftId: String,
        action: TowerActionType,
        requestedStand: Int? = null
    ): TowerActionOutcome {
        val target = state.aircraft.firstOrNull { it.id == aircraftId }
            ?: return TowerActionOutcome(state)

        val newLogs = state.logs.toMutableList()
        var scoreDelta = 0
        var infractionsDelta = 0
        var pointsAward = 0
        var eventTitle = ""
        var conflictWarn: String? = null

        if (target.isNordo) {
            newLogs.add(
                0,
                TowerTransmissionLog(
                    id = "log_${System.nanoTime()}",
                    speaker = "SYS",
                    message = "${target.callsign} is NORDO (Squawk 7600)! Radio ineffective — use Tower Light Gun!",
                    isAlert = true
                )
            )
            return TowerActionOutcome(state.copy(logs = newLogs.take(24)))
        }

        val rwyOccupied = isRunwayOccupied(state, excludeAircraftId = target.id)
        val updatedList = state.aircraft.map { ac ->
            if (ac.id != aircraftId) ac else {
                val chosenStand = (requestedStand ?: ac.assignedStand).coerceIn(1, 9)
                when (action) {
                    TowerActionType.APPROVE_TAXI -> {
                        if (ac.phase == TowerFlightPhase.AT_APRON) {
                            val twy = if (ac.assignedStand <= 3) "A" else "R1"
                            newLogs.add(0, TowerTransmissionLog("log_${System.nanoTime()}", "TWR", "${ac.callsign}, taxi via apron, cross RWY 35R via TWY $twy, hold short RWY 35L, ${state.qnhText}."))
                            newLogs.add(0, TowerTransmissionLog("log_${System.nanoTime()}_rb", ac.callsign, "Cross RWY 35R via $twy, hold short 35L, ${ac.callsign}."))
                            ac.copy(
                                phase = TowerFlightPhase.TAXI_OUT,
                                assignedTaxiway = twy,
                                progress = 0.05f,
                                lastReadback = "Taxi via $twy (Cross 35R -> HP 35L)"
                            )
                        } else ac
                    }

                    TowerActionType.LINE_UP_WAIT -> {
                        if (ac.phase == TowerFlightPhase.HOLD_SHORT_35L) {
                            if (rwyOccupied) {
                                infractionsDelta += 1
                                scoreDelta -= 10
                                conflictWarn = "CONFLICT: Cleared ${ac.callsign} Line Up while RWY 35L occupied!"
                                newLogs.add(0, TowerTransmissionLog("log_${System.nanoTime()}", "SYS", conflictWarn, isAlert = true))
                                ac
                            } else {
                                newLogs.add(0, TowerTransmissionLog("log_${System.nanoTime()}", "TWR", "${ac.callsign}, line up and wait RWY 35L."))
                                newLogs.add(0, TowerTransmissionLog("log_${System.nanoTime()}_rb", ac.callsign, "Line up and wait RWY 35L, ${ac.callsign}."))
                                ac.copy(phase = TowerFlightPhase.LINE_UP, progress = 0f, lastReadback = "Lined up RWY 35L, waiting")
                            }
                        } else ac
                    }

                    TowerActionType.CLEAR_TAKEOFF -> {
                        if (ac.phase == TowerFlightPhase.HOLD_SHORT_35L || ac.phase == TowerFlightPhase.LINE_UP) {
                            if (rwyOccupied) {
                                infractionsDelta += 1
                                scoreDelta -= 15
                                conflictWarn = "UNSAFE CLEARANCE: RWY 35L is occupied! Hold ${ac.callsign} short!"
                                newLogs.add(0, TowerTransmissionLog("log_${System.nanoTime()}", "SYS", conflictWarn, isAlert = true))
                                ac
                            } else {
                                newLogs.add(0, TowerTransmissionLog("log_${System.nanoTime()}", "TWR", "${ac.callsign}, wind ${state.windText}, RWY 35L cleared for takeoff."))
                                newLogs.add(0, TowerTransmissionLog("log_${System.nanoTime()}_rb", ac.callsign, "Cleared for takeoff RWY 35L, ${ac.callsign}."))
                                ac.copy(phase = TowerFlightPhase.TAKEOFF_ROLL, progress = 0.05f, lastReadback = "Rolling RWY 35L")
                            }
                        } else ac
                    }

                    TowerActionType.CLEAR_LAND -> {
                        if (ac.phase == TowerFlightPhase.FINAL_APPROACH) {
                            if (rwyOccupied) {
                                conflictWarn = "CAUTION: Landing clearance given while RWY 35L still occupied! Clear runway or Go-Around!"
                                newLogs.add(0, TowerTransmissionLog("log_${System.nanoTime()}", "SYS", conflictWarn, isAlert = true))
                            }
                            newLogs.add(0, TowerTransmissionLog("log_${System.nanoTime()}", "TWR", "${ac.callsign}, Mary Tower, surface wind ${state.windText}, cleared to land RWY 35L."))
                            newLogs.add(0, TowerTransmissionLog("log_${System.nanoTime()}_rb", ac.callsign, "Cleared to land RWY 35L, ${ac.callsign}."))
                            ac.copy(holdingCleared = true, lastReadback = "Cleared to land RWY 35L")
                        } else ac
                    }

                    TowerActionType.GO_AROUND -> {
                        if (ac.phase == TowerFlightPhase.FINAL_APPROACH) {
                            if (rwyOccupied) {
                                scoreDelta += 15
                                pointsAward += 10
                                eventTitle = "Conflict Avoided: Go-Around ${ac.callsign}"
                            }
                            newLogs.add(0, TowerTransmissionLog("log_${System.nanoTime()}", "TWR", "${ac.callsign}, go around! Climb straight ahead 2700 ft, contact Radar 124.000."))
                            newLogs.add(0, TowerTransmissionLog("log_${System.nanoTime()}_rb", ac.callsign, "Going around, climbing 2700 ft, ${ac.callsign}."))
                            ac.copy(phase = TowerFlightPhase.GO_AROUND, progress = 0.05f, holdingCleared = false, lastReadback = "Going around")
                        } else ac
                    }

                    TowerActionType.HOLD_SHORT -> {
                        if (ac.phase == TowerFlightPhase.TAXI_OUT || ac.phase == TowerFlightPhase.LINE_UP) {
                            newLogs.add(0, TowerTransmissionLog("log_${System.nanoTime()}", "TWR", "${ac.callsign}, hold position! Cancel takeoff / hold short RWY 35L."))
                            newLogs.add(0, TowerTransmissionLog("log_${System.nanoTime()}_rb", ac.callsign, "Holding position, ${ac.callsign}."))
                            ac.copy(phase = TowerFlightPhase.HOLD_SHORT_35L, progress = 0f, holdingCleared = false, lastReadback = "Holding short RWY 35L")
                        } else ac
                    }

                    TowerActionType.TAXI_TO_APRON,
                    TowerActionType.CROSS_35R_R1,
                    TowerActionType.CROSS_35R_R2,
                    TowerActionType.CROSS_35R_A -> {
                        if (ac.phase == TowerFlightPhase.HOLD_SHORT_35R || ac.phase == TowerFlightPhase.VACATED_TAXI_IN) {
                            val chosenTwy = when (action) {
                                TowerActionType.CROSS_35R_R1 -> "R1"
                                TowerActionType.CROSS_35R_R2 -> "R2"
                                TowerActionType.CROSS_35R_A -> "A"
                                else -> ac.assignedTaxiway
                            }
                            newLogs.add(0, TowerTransmissionLog("log_${System.nanoTime()}", "TWR", "${ac.callsign}, cross RWY 35R via TWY $chosenTwy, taxi to apron follow marshaller instructions Stand $chosenStand."))
                            newLogs.add(0, TowerTransmissionLog("log_${System.nanoTime()}_rb", ac.callsign, "Cross 35R via $chosenTwy, Stand $chosenStand, ${ac.callsign}."))
                            ac.copy(
                                phase = TowerFlightPhase.VACATED_TAXI_IN,
                                assignedTaxiway = chosenTwy,
                                assignedStand = chosenStand,
                                holdingCleared = true,
                                progress = 0.08f,
                                lastReadback = "Cross 35R via $chosenTwy -> Stand $chosenStand"
                            )
                        } else ac
                    }

                    TowerActionType.HANDOFF_RADAR -> {
                        if (ac.phase == TowerFlightPhase.AIRBORNE_DEPARTED) {
                            newLogs.add(0, TowerTransmissionLog("log_${System.nanoTime()}", "TWR", "${ac.callsign}, contact Mary Radar 124.000, good day."))
                            ac.copy(progress = 1.0f, lastReadback = "Mary Radar 124.000, ${ac.callsign}")
                        } else ac
                    }
                }
            }
        }

        return TowerActionOutcome(
            newState = state.copy(
                aircraft = updatedList,
                towerScore = (state.towerScore + scoreDelta).coerceAtLeast(0),
                safetyInfractions = state.safetyInfractions + infractionsDelta,
                runwayConflictWarning = conflictWarn ?: state.runwayConflictWarning,
                logs = newLogs.take(24)
            ),
            leaderboardPointsToAward = pointsAward,
            eventTitle = eventTitle
        )
    }

    fun applyLightGun(state: TowerSimState, aircraftId: String, signalId: String): TowerActionOutcome {
        val target = state.aircraft.firstOrNull { it.id == aircraftId }
            ?: return TowerActionOutcome(state)
        val newLogs = state.logs.toMutableList()
        val rwyOccupied = isRunwayOccupied(state, excludeAircraftId = target.id)
        var scoreDelta = 0
        var pointsAward = 0
        var eventTitle = ""

        val updated = state.aircraft.map { ac ->
            if (ac.id != aircraftId) ac else {
                when (signalId) {
                    "steady_green" -> {
                        if (ac.phase == TowerFlightPhase.FINAL_APPROACH) {
                            newLogs.add(0, TowerTransmissionLog("log_${System.nanoTime()}", "TWR", "LIGHT GUN STEADY GREEN → ${ac.callsign}: Cleared to land RWY 35L."))
                            ac.copy(holdingCleared = true, lastReadback = "Light Gun: Steady Green (Cleared to Land)")
                        } else if (ac.phase == TowerFlightPhase.HOLD_SHORT_35L || ac.phase == TowerFlightPhase.LINE_UP) {
                            if (rwyOccupied) {
                                newLogs.add(0, TowerTransmissionLog("log_${System.nanoTime()}", "SYS", "UNSAFE: Steady Green given while RWY 35L occupied!", isAlert = true))
                                ac
                            } else {
                                newLogs.add(0, TowerTransmissionLog("log_${System.nanoTime()}", "TWR", "LIGHT GUN STEADY GREEN → ${ac.callsign}: Cleared for takeoff RWY 35L."))
                                ac.copy(phase = TowerFlightPhase.TAKEOFF_ROLL, progress = 0.05f, lastReadback = "Light Gun: Cleared for Takeoff")
                            }
                        } else ac
                    }

                    "flashing_green" -> {
                        if (ac.phase == TowerFlightPhase.AT_APRON || ac.phase == TowerFlightPhase.HOLD_SHORT_35R || ac.phase == TowerFlightPhase.VACATED_TAXI_IN) {
                            newLogs.add(0, TowerTransmissionLog("log_${System.nanoTime()}", "TWR", "LIGHT GUN FLASHING GREEN → ${ac.callsign}: Cleared to taxi / cross 35R."))
                            if (ac.phase == TowerFlightPhase.AT_APRON) {
                                ac.copy(phase = TowerFlightPhase.TAXI_OUT, progress = 0.05f, lastReadback = "Light Gun: Taxiing")
                            } else {
                                ac.copy(phase = TowerFlightPhase.VACATED_TAXI_IN, holdingCleared = true, progress = 0.1f, lastReadback = "Light Gun: Taxi to Stand ${ac.assignedStand}")
                            }
                        } else {
                            newLogs.add(0, TowerTransmissionLog("log_${System.nanoTime()}", "TWR", "LIGHT GUN FLASHING GREEN → ${ac.callsign}: Return for landing."))
                            ac
                        }
                    }

                    "steady_red" -> {
                        newLogs.add(0, TowerTransmissionLog("log_${System.nanoTime()}", "TWR", "LIGHT GUN STEADY RED → ${ac.callsign}: Stop / Give way & circle."))
                        when (ac.phase) {
                            TowerFlightPhase.TAXI_OUT, TowerFlightPhase.LINE_UP -> ac.copy(phase = TowerFlightPhase.HOLD_SHORT_35L, progress = 0f, lastReadback = "Light Gun: Stopped")
                            TowerFlightPhase.FINAL_APPROACH -> ac.copy(phase = TowerFlightPhase.GO_AROUND, progress = 0.05f, holdingCleared = false, lastReadback = "Light Gun: Circling")
                            else -> ac
                        }
                    }

                    "flashing_red" -> {
                        newLogs.add(0, TowerTransmissionLog("log_${System.nanoTime()}", "TWR", "LIGHT GUN FLASHING RED → ${ac.callsign}: Airport unsafe / Clear runway!"))
                        if (ac.phase == TowerFlightPhase.FINAL_APPROACH) {
                            if (rwyOccupied) {
                                scoreDelta += 15
                                pointsAward += 15
                                eventTitle = "NORDO Protected: Flashing Red ${ac.callsign}"
                            }
                            ac.copy(phase = TowerFlightPhase.GO_AROUND, progress = 0.05f, holdingCleared = false, lastReadback = "Light Gun: Do Not Land (Go-Around)")
                        } else {
                            ac
                        }
                    }

                    else -> ac
                }
            }
        }

        return TowerActionOutcome(
            newState = state.copy(
                aircraft = updated,
                towerScore = state.towerScore + scoreDelta,
                logs = newLogs.take(24)
            ),
            leaderboardPointsToAward = pointsAward,
            eventTitle = eventTitle
        )
    }

    fun spawnTraffic(state: TowerSimState): TowerSimState {
        val idx = (state.aircraft.size + state.clearancesCompleted + System.currentTimeMillis().toInt()).let {
            ((it % sampleCallsigns.size) + sampleCallsigns.size) % sampleCallsigns.size
        }
        val (csBase, type, proc) = sampleCallsigns[idx]
        val isDep = proc.endsWith("D")
        val makeNordo = !isDep && (state.aircraft.none { it.isNordo }) && ((state.clearancesCompleted % 2) == 1)
        val newId = "t_${System.currentTimeMillis()}"
        val suffix = ((System.currentTimeMillis() % 89) + 10).toInt()
        val callsign = "${csBase.take(3)}$suffix"
        val stand = ((state.aircraft.size + state.clearancesCompleted) % 9) + 1
        val twy = when {
            stand <= 3 -> "A"
            stand <= 6 -> "R1"
            else -> "R2"
        }

        val newAc = if (isDep) {
            TowerAircraft(
                id = newId,
                callsign = callsign,
                aircraftType = type,
                isDeparture = true,
                phase = TowerFlightPhase.AT_APRON,
                progress = 0f,
                squawk = "4${suffix}1",
                standOrRoute = "Stand $stand • $proc",
                assignedTaxiway = twy,
                assignedStand = stand,
                lastReadback = "Mary Tower, $callsign Stand $stand, request taxi."
            )
        } else {
            TowerAircraft(
                id = newId,
                callsign = callsign,
                aircraftType = type,
                isDeparture = false,
                phase = TowerFlightPhase.FINAL_APPROACH,
                progress = 0.05f,
                squawk = if (makeNordo) "7600" else "5${suffix}0",
                isNordo = makeNordo,
                standOrRoute = if (makeNordo) "NORDO 7600 • 9 NM Final" else "$proc (9 NM Final)",
                assignedTaxiway = twy,
                assignedStand = stand,
                lastReadback = if (makeNordo) "SQ 7600 (NO RADIO) — Use Light Gun!" else "Mary Tower, $callsign final RWY 35L."
            )
        }

        val log = TowerTransmissionLog(
            id = "spawn_${System.nanoTime()}",
            speaker = newAc.callsign,
            message = newAc.lastReadback,
            isAlert = makeNordo
        )

        return state.copy(
            aircraft = state.aircraft + newAc,
            selectedAircraftId = state.selectedAircraftId ?: newAc.id,
            logs = (listOf(log) + state.logs).take(24)
        )
    }
}
