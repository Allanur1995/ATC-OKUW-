package com.example.model

enum class TowerFlightPhase {
    AT_APRON,
    TAXI_OUT,
    HOLD_SHORT_35L,
    LINE_UP,
    TAKEOFF_ROLL,
    AIRBORNE_DEPARTED,
    FINAL_APPROACH,
    LANDING_ROLL,
    VACATED_TAXI_IN,
    PARKED,
    GO_AROUND
}

enum class TowerActionType {
    APPROVE_TAXI,
    HOLD_SHORT,
    LINE_UP_WAIT,
    CLEAR_TAKEOFF,
    CLEAR_LAND,
    GO_AROUND,
    HANDOFF_RADAR,
    TAXI_TO_APRON
}

data class TowerAircraft(
    val id: String,
    val callsign: String,
    val aircraftType: String,
    val isDeparture: Boolean,
    val phase: TowerFlightPhase,
    val progress: Float, // Normalized 0f..1f along current segment or runway/approach path
    val squawk: String,
    val isNordo: Boolean = false,
    val isEmergency: Boolean = false,
    val standOrRoute: String,
    val holdingCleared: Boolean = false,
    val lastReadback: String = ""
)

data class TowerTransmissionLog(
    val id: String,
    val speaker: String, // "TWR", callsign, or "SYS"
    val message: String,
    val isAlert: Boolean = false
)

data class TowerSimState(
    val isRunning: Boolean = false,
    val activeRunway: String = "35L",
    val windText: String = "340° / 11 KT",
    val qnhText: String = "QNH 1018",
    val vehicleOnRunway: Boolean = false,
    val runwayConflictWarning: String? = null,
    val clearancesCompleted: Int = 0,
    val safetyInfractions: Int = 0,
    val towerScore: Int = 0,
    val aircraft: List<TowerAircraft> = emptyList(),
    val selectedAircraftId: String? = null,
    val logs: List<TowerTransmissionLog> = emptyList()
)
