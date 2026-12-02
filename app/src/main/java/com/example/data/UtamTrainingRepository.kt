package com.example.data

import com.example.model.*

object UtamTrainingRepository {

    const val AIRPORT_ICAO = "UTAM"
    const val AIRPORT_IATA = "MYP"
    const val AIRPORT_NAME = "Mary Halkara Howa Menzili"
    const val AIRPORT_ELEVATION_FT = 728
    const val AIRPORT_ELEVATION_M = 222
    const val TRANSITION_ALT_FT = 6000

    val utamRunways = listOf(
        UtamRunwayInfo(
            designator = "17R / 35L",
            dimensions = "3,800 m × 45 m (12,467 × 148 ft)",
            surface = "Demir-beton (Reinforced Concrete)",
            trueHeading = "170° / 350°",
            ilsFrequency = "RWY 35L: 111.500 MHz"
        ),
        UtamRunwayInfo(
            designator = "17L / 35R",
            dimensions = "2,800 m × 45 m (9,186 × 148 ft)",
            surface = "Demir-beton (Reinforced Concrete)",
            trueHeading = "170° / 350°",
            ilsFrequency = "RWY 35R: 109.700 MHz"
        )
    )

    val utamFrequencies = listOf(
        UtamFrequency("Tower (TWR)", "Mary Tower", "122.200 MHz", "Aerodrome & Ground Control"),
        UtamFrequency("Approach / Radar (APP)", "Mary Radar", "124.000 MHz", "Terminal Radar & Vectoring"),
        UtamFrequency("ATIS / METEO", "Mary Meteo", "128.300 MHz", "Automated Weather Broadcast"),
        UtamFrequency("FIS / Area", "Mary Info", "132.850 MHz", "Flight Information Service"),
        UtamFrequency("ILS 35L / 35R", "IML / IMR", "111.500 / 109.700 MHz", "Instrument Landing System")
    )

    val utamNavaids = listOf(
        UtamNavaid(
            ident = "MR",
            name = "Mary LOM / NDB",
            frequency = "439.0 kHz",
            x = 50.3f,
            y = 53.8f,
            coordinates = "37°34.3'N 061°54.0'E"
        ),
        UtamNavaid(
            ident = "IML",
            name = "ILS RWY 35L",
            frequency = "111.500 MHz",
            x = 50.0f,
            y = 50.5f,
            coordinates = "CRS 350° • GP 3.0°"
        ),
        UtamNavaid(
            ident = "IMR",
            name = "ILS RWY 35R",
            frequency = "109.700 MHz",
            x = 51.0f,
            y = 50.5f,
            coordinates = "CRS 350° • RWY 2800m"
        )
    )

    // Authentic UTAM AIP waypoints plotted geographically within a 40 NM TMA scope (UTAM ARP = 50f, 50f)
    val utamWaypoints = listOf(
        UtamWaypoint("SUVOG", 35.4f, 12.2f, "SID NNW", "38°07'30\"N 061°38'54\"E"),
        UtamWaypoint("GINET", 13.9f, 31.9f, "SID WNW", "37°51'48\"N 061°17'12\"E"),
        UtamWaypoint("MIVNA", 11.1f, 38.8f, "SID W", "37°46'19\"N 061°14'31\"E"),
        UtamWaypoint("SADAP", 9.9f, 45.0f, "SID WSW", "37°41'14\"N 061°13'14\"E"),
        UtamWaypoint("TELMI", 33.2f, 47.9f, "SID/UTAA", "37°38'58\"N 061°36'52\"E"),
        UtamWaypoint("BASVO", 18.0f, 74.6f, "SID SW", "37°17'33\"N 061°21'28\"E"),
        UtamWaypoint("ARKEK", 66.8f, 49.0f, "SID/STAR E", "37°38'09\"N 062°10'43\"E"),
        UtamWaypoint("LUNEB", 77.4f, 20.2f, "SID/STAR NE", "38°01'08\"N 062°21'28\"E"),
        UtamWaypoint("XIGRO", 87.9f, 35.8f, "STAR ENE", "37°48'40\"N 062°32'00\"E"),
        UtamWaypoint("NELIN", 90.2f, 47.5f, "SID/STAR E", "37°39'16\"N 062°34'28\"E"),
        UtamWaypoint("PEMER", 88.9f, 60.8f, "SID/STAR ESE", "37°28'45\"N 062°33'03\"E"),
        UtamWaypoint("EKDIN", 82.2f, 74.1f, "SID/STAR SE", "37°17'59\"N 062°26'26\"E"),
        UtamWaypoint("PESOK", 68.6f, 85.9f, "SID/STAR SSE", "37°08'34\"N 062°12'33\"E")
    )

    val utamCharts = listOf(
        // RADAR / TMA
        UtamChartProcedure(
            id = "radar_tma",
            name = "MARY TMA RADAR VECTORING",
            type = UtamChartType.RADAR,
            runway = "17R/35L & 17L/35R",
            waypoints = listOf("TELMI", "ARKEK", "LUNEB", "BASVO"),
            altitudeConstraint = "TA 6,000 ft / TL FL050 • MVA 2,500 ft",
            description = "Mary Radar (124.000 MHz): 40 NM TMA surveillance, 5 NM horizontal / 1,000 ft vertical separation."
        ),
        // APPROACH
        UtamChartProcedure(
            id = "app_ils35l",
            name = "ILS / DME RWY 35L (IML 111.50)",
            type = UtamChartType.APPROACH,
            runway = "35L (3,800m)",
            waypoints = listOf("MR"),
            altitudeConstraint = "FAF 8.0 NM at 2,700 ft • DA(H) 928(200) ft • Missed: Climb 4,000 ft",
            description = "Final Approach Course 350° (3.0° GP). Outer Marker LOM 'MR' 439.0 kHz at 3.0 NM South. HIALS Cat I."
        ),
        UtamChartProcedure(
            id = "app_ils35r",
            name = "ILS / NDB RWY 35R (IMR 109.70)",
            type = UtamChartType.APPROACH,
            runway = "35R (2,800m)",
            waypoints = listOf("MR"),
            altitudeConstraint = "IAF 4,000 ft QNH • FAF 2,700 ft • Missed: Climb 4,000 ft to MR",
            description = "Parallel Runway 35R ILS 109.700 MHz, Course 350°, non-precision NDB fallback via MR 439.0 kHz."
        ),
        // ARRIVALS (STAR)
        UtamChartProcedure(
            id = "star_luneb35a",
            name = "LUNEB 35A / 17A (STAR NE)",
            type = UtamChartType.ARRIVAL,
            runway = "35L / 17R",
            waypoints = listOf("LUNEB", "ARKEK", "MR"),
            altitudeConstraint = "Cross LUNEB FL140+ → ARKEK FL080 → MR 4,000 ft",
            description = "Northeast arrival corridor via LUNEB & ARKEK for ILS RWY 35L base/final."
        ),
        UtamChartProcedure(
            id = "star_xigro35a",
            name = "XIGRO 35A / NELIN 35A (STAR E)",
            type = UtamChartType.ARRIVAL,
            runway = "35L",
            waypoints = listOf("NELIN", "ARKEK", "MR"),
            altitudeConstraint = "Cross NELIN FL120 → ARKEK 6,000 ft → 4,000 ft QNH",
            description = "Eastern arrival route feeding downwind/base leg to Mary LOM 'MR'."
        ),
        UtamChartProcedure(
            id = "star_ekdin35a",
            name = "EKDIN 35A / PESOK 35A (STAR SE/SSE)",
            type = UtamChartType.ARRIVAL,
            runway = "35L / 35R",
            waypoints = listOf("EKDIN", "PESOK", "MR"),
            altitudeConstraint = "Cross EKDIN FL120 → PESOK FL070 → Straight-in RWY 35L",
            description = "Southeastern arrival connecting straight into 35L localizer course 350°."
        ),
        // DEPARTURES (SID)
        UtamChartProcedure(
            id = "sid_telmi35d",
            name = "TELMI 35D / 17D (SID West to UTAA)",
            type = UtamChartType.DEPARTURE,
            runway = "35L / 17R",
            waypoints = listOf("TELMI", "MIVNA"),
            altitudeConstraint = "Climb RWY HDG 350° to 1,500 ft, turn left direct TELMI FL120+",
            description = "Standard departure toward Ashgabat (UTAA) via TELMI and MIVNA."
        ),
        UtamChartProcedure(
            id = "sid_suvog35d",
            name = "SUVOG 35D / GINET 35D (SID NW/N)",
            type = UtamChartType.DEPARTURE,
            runway = "35L",
            waypoints = listOf("SUVOG", "GINET"),
            altitudeConstraint = "Climb 350° to FL060, proceed direct SUVOG FL160+",
            description = "Northbound departure corridor via SUVOG / GINET."
        ),
        UtamChartProcedure(
            id = "sid_basvo35d",
            name = "BASVO 35D / SADAP 35D (SID SW)",
            type = UtamChartType.DEPARTURE,
            runway = "35L / 17R",
            waypoints = listOf("SADAP", "BASVO"),
            altitudeConstraint = "Climb 350° to 2,500 ft, turn left via SADAP → BASVO",
            description = "Southwestern departure via TELMI/SADAP sector to BASVO."
        ),
        UtamChartProcedure(
            id = "sid_arkek35d",
            name = "ARKEK 35D / LUNEB 35D (SID E/NE)",
            type = UtamChartType.DEPARTURE,
            runway = "35L",
            waypoints = listOf("ARKEK", "LUNEB"),
            altitudeConstraint = "Climb 350° to 2,000 ft, turn right direct ARKEK → LUNEB (UTAV)",
            description = "Northeastern departure toward Turkmenabat (UTAV) and Tashkent."
        )
    )

    fun initialAircraft(): List<Aircraft> = listOf(
        Aircraft(
            id = "1",
            callsign = "TUA315",
            aircraftType = "B738",
            x = 43f,
            y = 44f,
            altitude = 120,
            speed = 260,
            heading = 285,
            assignedHeading = 285,
            assignedAltitude = 120,
            assignedSpeed = 260,
            origin = "UTAM",
            destination = "UTAA",
            procedure = "TELMI 35D",
            squawk = "4211"
        ),
        Aircraft(
            id = "2",
            callsign = "THY324",
            aircraftType = "A321",
            x = 73f,
            y = 33f,
            altitude = 180,
            speed = 310,
            heading = 215,
            assignedHeading = 215,
            assignedAltitude = 180,
            assignedSpeed = 310,
            origin = "LTFM",
            destination = "UTAM",
            procedure = "LUNEB 35A",
            squawk = "3144"
        ),
        Aircraft(
            id = "3",
            callsign = "UZB211",
            aircraftType = "A320",
            x = 57f,
            y = 71f,
            altitude = 60,
            speed = 210,
            heading = 345,
            assignedHeading = 345,
            assignedAltitude = 60,
            assignedSpeed = 210,
            origin = "UTTT",
            destination = "UTAM",
            procedure = "ILS RWY 35L",
            squawk = "5520"
        ),
        Aircraft(
            id = "4",
            callsign = "AZQ812",
            aircraftType = "E190",
            x = 24f,
            y = 66f,
            altitude = 140,
            speed = 240,
            heading = 65,
            assignedHeading = 65,
            assignedAltitude = 140,
            assignedSpeed = 240,
            origin = "UBBB",
            destination = "UTAM",
            procedure = "BASVO 35A",
            squawk = "7700",
            isEmergency = true,
            emergencyType = "Hydraulic Low Press"
        ),
        ashgabatInboundAircraft()
    )

    fun ashgabatInboundAircraft(): Aircraft = Aircraft(
        id = "5",
        callsign = "TUA402",
        aircraftType = "B738",
        x = 18f,
        y = 48f,
        altitude = 110, // FL110 inbound from Ashgabat (UTAA)
        speed = 280,
        heading = 95,
        assignedHeading = 95,
        assignedAltitude = 110,
        assignedSpeed = 280,
        origin = "UTAA",
        destination = "UTAM",
        procedure = "TELMI → ILS 35L",
        squawk = "4122"
    )

    val phraseologyDrills = listOf(
        PhraseologyDrill(
            id = 1,
            phase = "IFR Departure Clearance (UTAM)",
            station = "Mary Tower 122.200 MHz",
            scenarioContext = "Turkmenistan 315 (B738) at Stand 4 requests IFR clearance to Ashgabat (UTAA). Active runway 35L, SID TELMI 35D, initial climb FL120, Squawk 4211.",
            pilotMessage = "\"Mary Tower, Turkmenistan 315, Stand 4, Information Bravo, ready to copy IFR clearance to Ashgabat.\"",
            expectedIcaoExample = "Turkmenistan 315, cleared to Ashgabat via TELMI 35D departure, runway 35L, climb to flight level 120, squawk 4211.",
            expectedFaaExample = "Turkmenistan 315, cleared to Ashgabat airport via TELMI 35D departure, runway 35L, climb and maintain flight level 120, squawk 4211.",
            quickTokens = listOf(
                "TURKMENISTAN 315", "CLEARED TO ASHGABAT", "VIA TELMI 35D",
                "RUNWAY 35L", "CLIMB FL120", "MAINTAIN FL120", "SQUAWK 4211"
            ),
            rules = listOf(
                ProtocolCheckRule("callsign", "Aircraft Callsign (TUA315 / Turkmenistan 315)", "(TUA\\s*315|TURKMENISTAN\\s*315)", hint = "Always start with the aircraft callsign."),
                ProtocolCheckRule("clearance", "Clearance Limit (Ashgabat / UTAA)", "(CLEARED\\s+TO\\s+(ASHGABAT|UTAA))", hint = "Use 'CLEARED TO <Destination>'."),
                ProtocolCheckRule("sid", "UTAM SID Route (TELMI 35D)", "TELMI\\s*35D", hint = "Specify the UTAM departure procedure 'TELMI 35D'."),
                ProtocolCheckRule("altitude", "Initial Climb Level (FL120)", "(FL\\s*120|FLIGHT LEVEL\\s*120)", hint = "Include 'CLIMB FL120' or 'FLIGHT LEVEL 120'."),
                ProtocolCheckRule("squawk", "Assigned Transponder Code (4211)", "SQUAWK\\s+4211", hint = "Include 'SQUAWK 4211'.")
            ),
            forbiddenWords = listOf(
                "\\bTAKE\\s*OFF\\b" to "CRITICAL: Never say 'TAKE OFF' inside a departure clearance (causes runway incursions).",
                "\\bOVER\\b" to "Avoid unnecessary CB jargon like 'OVER' in standard IFR clearances."
            ),
            protocolDifferenceNote = "ICAO Doc 4444 uses 'CLIMB TO FL120' (or 'CLIMB FL120'), while FAA 7110.65 prefers 'CLIMB AND MAINTAIN FL120' and explicitly names the airport."
        ),
        PhraseologyDrill(
            id = 2,
            phase = "Line Up & Wait (Runway 35L)",
            station = "Mary Tower 122.200 MHz",
            scenarioContext = "Preceding traffic is still vacating Runway 35L. Instruct Turkmenistan 315 holding at Alpha to line up and wait on Runway 35L.",
            pilotMessage = "\"Mary Tower, Turkmenistan 315, holding point Alpha, runway 35L, ready for departure.\"",
            expectedIcaoExample = "Turkmenistan 315, behind landing traffic, line up runway 35L and wait.",
            expectedFaaExample = "Turkmenistan 315, runway 35L, line up and wait.",
            quickTokens = listOf(
                "TURKMENISTAN 315", "RUNWAY 35L", "LINE UP AND WAIT", "HOLD", "TRAFFIC VACATING"
            ),
            rules = listOf(
                ProtocolCheckRule("callsign", "Aircraft Callsign", "(TUA\\s*315|TURKMENISTAN\\s*315)", hint = "Include Turkmenistan 315 / TUA315."),
                ProtocolCheckRule("runway", "Runway Designator (35L)", "(RWY|RUNWAY)\\s*35L", hint = "Always state Runway 35L explicitly."),
                ProtocolCheckRule("lineup", "Standard Instruction ('LINE UP AND WAIT')", "LINE\\s+UP.*WAIT", hint = "Both ICAO & FAA require 'LINE UP AND WAIT' (never 'POSITION AND HOLD').")
            ),
            forbiddenWords = listOf(
                "\\bTAKE\\s*OFF\\b" to "CRITICAL RUNWAY INCURSION HAZARD: Do NOT utter the words 'TAKE OFF' when holding or lining up!",
                "\\bPOSITION AND HOLD\\b" to "DEPRECATED PHRASEOLOGY: 'Position and hold' was replaced by 'LINE UP AND WAIT' in both FAA & ICAO."
            ),
            protocolDifferenceNote = "Both ICAO Doc 4444 and FAA JO 7110.65 harmonized on 'LINE UP AND WAIT'. Conditional clearances ('Behind landing traffic...') are allowed in ICAO but restricted in FAA."
        ),
        PhraseologyDrill(
            id = 3,
            phase = "Takeoff Clearance (UTAM RWY 17R)",
            station = "Mary Tower 122.200 MHz",
            scenarioContext = "Runway 17R is clear. Surface wind is 170 degrees at 7 m/s (14 knots). Clear Turkish 324 for takeoff from Runway 17R.",
            pilotMessage = "\"Mary Tower, Turkish 324, lined up runway 17R, ready.\"",
            expectedIcaoExample = "Turkish 324, wind 170 degrees 7 meters per second, runway 17R, cleared for takeoff.",
            expectedFaaExample = "Turkish 324, wind 170 at 14, runway 17R, cleared for takeoff.",
            quickTokens = listOf(
                "TURKISH 324", "WIND 170", "7 MPS", "14 KNOTS", "RUNWAY 17R", "CLEARED FOR TAKEOFF"
            ),
            rules = listOf(
                ProtocolCheckRule("callsign", "Aircraft Callsign (THY324 / Turkish 324)", "(THY\\s*324|TURKISH\\s*324)", hint = "Start with Turkish 324."),
                ProtocolCheckRule("wind", "Surface Wind Info (170)", "(WIND|170)", hint = "Provide surface wind direction/speed before takeoff."),
                ProtocolCheckRule("runway", "Runway Designator (17R)", "(RWY|RUNWAY)\\s*17R", hint = "Runway 17R must be stated with takeoff clearance."),
                ProtocolCheckRule("takeoff", "Exact Phrase 'CLEARED FOR TAKEOFF'", "CLEARED\\s+FOR\\s+TAKE\\s*OFF", hint = "Use exact phrase 'CLEARED FOR TAKEOFF'.")
            ),
            forbiddenWords = listOf(
                "\\bCLEARED\\s+FOR\\s+DEPARTURE\\b" to "Non-standard: Use 'CLEARED FOR TAKEOFF', never 'Cleared for departure'."
            ),
            protocolDifferenceNote = "UTAM (ICAO/CIS) reports wind in meters per second (MPS) or knots (KT), whereas FAA reports knots only. Never say 'Cleared for departure'."
        ),
        PhraseologyDrill(
            id = 4,
            phase = "Radar Vector & ILS RWY 35L Approach",
            station = "Mary Radar 124.000 MHz",
            scenarioContext = "Uzbekistan 211 is inbound UTAM at FL080. Vector aircraft right heading 320, descend to 4000 feet on QNH 1016 (FAA: Altimeter 3000), cleared ILS Runway 35L.",
            pilotMessage = "\"Mary Radar, Uzbekistan 211, maintaining flight level 080, inbound BASVO.\"",
            expectedIcaoExample = "Uzbekistan 211, turn right heading 320, descend to 4000 feet QNH 1016, cleared ILS approach runway 35L.",
            expectedFaaExample = "Uzbekistan 211, turn right heading 320, descend and maintain 4000, altimeter 3000, cleared ILS runway 35L approach.",
            quickTokens = listOf(
                "UZBEKISTAN 211", "TURN RIGHT HEADING 320", "DESCEND 4000 FEET",
                "QNH 1016", "ALTIMETER 3000", "CLEARED ILS", "RUNWAY 35L"
            ),
            rules = listOf(
                ProtocolCheckRule("callsign", "Aircraft Callsign (UZB211 / Uzbekistan 211)", "(UZB\\s*211|UZBEKISTAN\\s*211)", hint = "Address Uzbekistan 211."),
                ProtocolCheckRule("heading", "Vector Heading (320)", "(RIGHT.*320|HEADING\\s*320|HDG\\s*320)", hint = "Specify turn direction and 3-digit heading 320."),
                ProtocolCheckRule("alt", "Descent Altitude (4000 ft)", "(DESCEND.*4000|MAINTAIN\\s*4000)", hint = "Clear descent to 4000 feet."),
                ProtocolCheckRule("qnh_icao", "QNH Setting in hPa (QNH 1016)", "QNH\\s*1016", requiredFor = setOf(AviationProtocol.ICAO), hint = "ICAO requires QNH in hPa when descending below Transition Level."),
                ProtocolCheckRule("alt_faa", "FAA Altimeter in inHg (3000)", "ALTIMETER\\s*30\\.?00", requiredFor = setOf(AviationProtocol.FAA), hint = "FAA requires 'ALTIMETER 3000' below FL180."),
                ProtocolCheckRule("ils", "ILS Runway 35L Clearance", "CLEARED\\s+ILS.*35L", hint = "Issue 'CLEARED ILS [APPROACH] RUNWAY 35L'.")
            ),
            forbiddenWords = listOf(
                "\\bFL\\s*0?40\\b" to "ALTITUDE ERROR: Below Transition Level at UTAM (TA 6000ft), clear in FEET with QNH, not Flight Level!"
            ),
            protocolDifferenceNote = "UTAM Transition Altitude is 6,000 ft (QNH in hPa). FAA Transition Altitude is always 18,000 ft with Altimeter in inches of mercury (inHg)."
        ),
        PhraseologyDrill(
            id = 5,
            phase = "Go-Around / Missed Approach",
            station = "Mary Tower 122.200 MHz",
            scenarioContext = "A vehicle failed to vacate Runway 35L while Azal 812 is on 1.5 NM final. Instruct Azal 812 to go around, climb to 4000 feet, and contact Mary Radar 124.000.",
            pilotMessage = "\"Mary Tower, Azal 812, short final runway 35L.\"",
            expectedIcaoExample = "Azal 812, go around, I say again, go around, climb to 4000 feet, contact Mary Radar 124.0.",
            expectedFaaExample = "Azal 812, go around, climb and maintain 4000, contact Mary Approach 124.0.",
            quickTokens = listOf(
                "AZAL 812", "GO AROUND", "I SAY AGAIN GO AROUND", "CLIMB 4000 FEET", "CONTACT MARY RADAR 124.0"
            ),
            rules = listOf(
                ProtocolCheckRule("callsign", "Aircraft Callsign (AZQ812 / Azal 812)", "(AZQ\\s*812|AZAL\\s*812)", hint = "Address Azal 812 immediately."),
                ProtocolCheckRule("goaround", "Urgent 'GO AROUND' Instruction", "GO\\s+AROUND", hint = "Must explicitly state 'GO AROUND'."),
                ProtocolCheckRule("climb", "Climb Altitude (4000 ft)", "(CLIMB|MAINTAIN).*4000", hint = "Provide safe missed-approach altitude (4000 ft)."),
                ProtocolCheckRule("handoff", "Radar Frequency (124.0)", "124\\.?0", hint = "Hand off to Mary Radar on 124.000 MHz.")
            ),
            forbiddenWords = listOf(
                "\\bABORT\\s+LANDING\\b" to "Non-standard: Use 'GO AROUND', not 'Abort landing'."
            ),
            protocolDifferenceNote = "In urgent go-around situations, ICAO recommends repeating 'GO AROUND, I SAY AGAIN, GO AROUND' for immediate pilot recognition."
        ),
        PhraseologyDrill(
            id = 6,
            phase = "Mayday Emergency Acknowledgment",
            station = "Mary Radar 124.000 MHz",
            scenarioContext = "Siberia 504 declares MAYDAY due to cabin depressurization at FL280. Acknowledge Mayday, confirm Squawk 7700, clear descent to FL100 direct UTAM.",
            pilotMessage = "\"MAYDAY MAYDAY MAYDAY, Mary Radar, Siberia 504, rapid decompression passing FL280, request emergency descent!\"",
            expectedIcaoExample = "Siberia 504, Mary Radar, roger Mayday, squawk 7700, cleared direct UTAM, descend to flight level 100.",
            expectedFaaExample = "Siberia 504, Mary Approach, roger Mayday, squawk 7700, cleared direct Mary airport, descend and maintain flight level 100.",
            quickTokens = listOf(
                "SIBERIA 504", "ROGER MAYDAY", "SQUAWK 7700", "DIRECT UTAM", "DESCEND FL100"
            ),
            rules = listOf(
                ProtocolCheckRule("callsign", "Aircraft Callsign (S7R504 / Siberia 504)", "(S7R\\s*504|SIBERIA\\s*504)", hint = "Confirm aircraft callsign."),
                ProtocolCheckRule("ack", "Emergency Acknowledgment (Roger Mayday)", "(ROGER\\s+MAYDAY|MAYDAY\\s+ACKNOWLEDGED)", hint = "Acknowledge emergency with 'ROGER MAYDAY'."),
                ProtocolCheckRule("squawk", "Emergency Squawk 7700", "SQUAWK\\s*7700", hint = "Confirm or assign Squawk 7700."),
                ProtocolCheckRule("descent", "Immediate Descent Clearance (FL100)", "DESCEND.*(FL\\s*100|FLIGHT LEVEL\\s*100|10000)", hint = "Clear immediate descent to FL100 / 10,000ft.")
            ),
            forbiddenWords = listOf(
                "\\bSTANDBY\\b" to "CRITICAL: Never tell a MAYDAY aircraft to 'STANDBY'!"
            ),
            protocolDifferenceNote = "During MAYDAY, minimize non-essential transmissions, impose radio silence if necessary ('STOP TRANSMITTING, MAYDAY'), and prioritize straight-in approach."
        )
    )

    val quickRadioDrills = listOf(
        RadioDrill(
            id = 1,
            phase = "UTAM Delivery / Tower",
            frequency = "122.200 MHz",
            pilotMessage = "Pilot: 'Mary Tower, Turkmenistan 315, Stand 2, request startup and pushback to Ashgabat.'",
            options = listOf(
                "Turkmenistan 315, Mary Tower, startup and pushback approved facing North, QNH 1018.",
                "Turkmenistan 315, go ahead and start engines whenever.",
                "Turkmenistan 315, cleared for takeoff runway 35L."
            ),
            correctIndex = 0,
            explanation = "Startup/pushback clearance must specify pushback facing direction and current QNH at UTAM."
        ),
        RadioDrill(
            id = 2,
            phase = "UTAM Approach Vector",
            frequency = "124.000 MHz",
            pilotMessage = "Pilot: 'Mary Radar, Turkish 324, passing FL160 descending FL090, Information Charlie.'",
            options = listOf(
                "Turkish 324, Mary Radar, radar contact, descend to 4000 feet QNH 1018, expect ILS runway 35L.",
                "Turkish 324, maintain FL160 and orbit.",
                "Turkish 324, QNH 1018, cleared to land."
            ),
            correctIndex = 0,
            explanation = "Below Transition Level at UTAM, clear altitude in feet with QNH and advise expected instrument approach."
        ),
        RadioDrill(
            id = 3,
            phase = "UTAM ILS Clearance",
            frequency = "124.000 MHz",
            pilotMessage = "Pilot: 'Mary Radar, Uzbekistan 211, heading 320, 4000 feet.'",
            options = listOf(
                "Uzbekistan 211, 10 miles from touchdown, turn right heading 350, cleared ILS approach runway 35L, report established.",
                "Uzbekistan 211, fly straight to the airport.",
                "Uzbekistan 211, squawk 7500."
            ),
            correctIndex = 0,
            explanation = "Final approach vectoring includes distance to touchdown, intercept heading, ILS clearance, and 'report established'."
        ),
        RadioDrill(
            id = 4,
            phase = "UTAM Landing Clearance",
            frequency = "122.200 MHz",
            pilotMessage = "Pilot: 'Mary Tower, Uzbekistan 211, established ILS runway 35L, 6 miles.'",
            options = listOf(
                "Uzbekistan 211, Mary Tower, wind 340 degrees 5 meters per second, runway 35L, cleared to land.",
                "Uzbekistan 211, land if runway looks clear.",
                "Uzbekistan 211, climb to FL100."
            ),
            correctIndex = 0,
            explanation = "Landing clearance requires surface wind, runway designator (35L), and 'CLEARED TO LAND'."
        ),
        RadioDrill(
            id = 5,
            phase = "UTAM Flight Info Service",
            frequency = "132.850 MHz",
            pilotMessage = "Pilot: 'Mary Info, Turkmenistan Helicopter 04, 15 NM East of Mary at 1500 feet QNH 1018, inbound UTAM.'",
            options = listOf(
                "Turkmenistan Helicopter 04, Mary Info, roger, no reported traffic, QNH 1018, runway in use 35L, report 5 miles.",
                "Turkmenistan Helicopter 04, cleared for ILS runway 35L.",
                "Turkmenistan Helicopter 04, squawk 7700."
            ),
            correctIndex = 0,
            explanation = "FIS provides traffic information, active runway, QNH, and reporting point without issuing IFR vectors."
        )
    )

    val metarList = listOf(
        MetarData(
            station = "UTAM (Mary International)",
            raw = "UTAM 021200Z 34005MPS 9999 SCT045 21/05 Q1018 NOSIG",
            time = "02-nji gün, 12:00 UTC",
            wind = "340° ugurdan 5 m/s (10 kt)",
            visibility = "10 km ýa-da köp (9999)",
            weather = "Howa hadysasy ýok",
            clouds = "Dagynyk bulut (SCT) 4,500 ft",
            tempDew = "Temp 21°C / Çyglylyk 05°C",
            qnh = "QNH 1018 hPa",
            tafSummary = "TAF UTAM: 0212/0312 35006MPS CAVOK TX24/0211Z TN09/0302Z",
            decodedDescription = "UTAM üçin amatly VMC şertleri. Işjeň zolak: RWY 35L / 35R."
        ),
        MetarData(
            station = "UTAA (Ashgabat International)",
            raw = "UTAA 021200Z 13006MPS CAVOK 22/04 Q1017 NOSIG",
            time = "02-nji gün, 12:00 UTC",
            wind = "130° ugurdan 6 m/s (12 kt)",
            visibility = "CAVOK (≥10 km, açyk)",
            weather = "Aýratyn hadysa ýok",
            clouds = "5000ft aşakda bulut ýok",
            tempDew = "Temp 22°C / Çyglylyk 04°C",
            qnh = "QNH 1017 hPa",
            tafSummary = "TAF UTAA: 0212/0312 14005MPS CAVOK",
            decodedDescription = "Aşgabat (UTAA) esasy ätiýaçlyk menzili açyk we amatly."
        ),
        MetarData(
            station = "UTAV (Turkmenabat)",
            raw = "UTAV 021130Z 01009G15MPS 3500 BLDU NSC 25/02 Q1014 TEMPO 1500 SA",
            time = "02-nji gün, 11:30 UTC",
            wind = "010° ugurdan 9 m/s (gust 15 m/s)",
            visibility = "3,500 metr (Tozan sebäpli pes)",
            weather = "Tozan tupany (BLDU), çäge (SA)",
            clouds = "Düýpli bulut ýok (NSC)",
            tempDew = "Temp 25°C / Çyglylyk 02°C",
            qnh = "QNH 1014 hPa",
            tafSummary = "TEMPO 1500m visibility in sand (SA)",
            decodedDescription = "Duýduryş: Türkmenabatda güýçli ýel we tozanly çäge sebäpli görüş pes!"
        ),
        MetarData(
            station = "UTAT (Turkmenbashi)",
            raw = "UTAT 021200Z 29008MPS 8000 BKN022 16/11 Q1015 NOSIG",
            time = "02-nji gün, 12:00 UTC",
            wind = "290° ugurdan 8 m/s",
            visibility = "8,000 metr",
            weather = "Deňiz dumanlygy ýok",
            clouds = "Gür bulut (BKN) 2,200 ft",
            tempDew = "Temp 16°C / Çyglylyk 11°C",
            qnh = "QNH 1015 hPa",
            tafSummary = "TAF UTAT: 0212/0312 30007MPS 9999 SCT025",
            decodedDescription = "Hazar kenarynda bulutlylyk 2200 ft, IFR/ILS üçin amatly."
        )
    )

    val quizQuestions = listOf(
        QuizQuestion(
            1,
            "UTAM Aerodrome",
            "Mary Halkara Howa Menziliniň (UTAM) esasy uzyn uçuş-gonuş zolagy (17R/35L) näçe metr?",
            listOf("2,800 m × 45 m", "3,800 m × 45 m", "3,200 m × 60 m", "4,200 m × 45 m"),
            1,
            "UTAM 17R/35L zolagy 3,800 m × 45 m demir-beton örtükli, 17L/35R bolsa 2,800 m × 45 m."
        ),
        QuizQuestion(
            2,
            "UTAM Frequencies",
            "Mary Radar (APP/Radar) haýsy VHF ýygylykda işleýär?",
            listOf("122.200 MHz", "124.000 MHz", "128.300 MHz", "132.850 MHz"),
            1,
            "UTAM üçin: Mary Tower 122.200 MHz, Mary Radar 124.000 MHz, Mary Meteo/ATIS 128.300 MHz, Mary Info 132.850 MHz."
        ),
        QuizQuestion(
            3,
            "UTAM Navigation",
            "UTAM RWY 35L ILS ýygylygy näçe?",
            listOf("109.700 MHz", "111.500 MHz", "116.100 MHz", "121.500 MHz"),
            1,
            "RWY 35L ILS ýygylygy 111.500 MHz, RWY 35R ILS bolsa 109.700 MHz."
        ),
        QuizQuestion(
            4,
            "ICAO Separation",
            "RVSM giňişliginde (FL290–FL410) iň az wertikal aralyk näçe?",
            listOf("500 ft", "1,000 ft", "2,000 ft", "4,000 ft"),
            1,
            "RVSM düzgünine görä FL290-dan FL410 çenli aralykda iň az wertikal seperasiýa 1,000 fut."
        ),
        QuizQuestion(
            5,
            "Phraseology",
            "Uçar uçuş-gonuş zolagyna çykyp garaşmaly bolanda haýsy standart söz ulanylýar?",
            listOf("Position and hold", "Taxi into position and wait", "Line up and wait", "Cleared for departure"),
            2,
            "ICAO Doc 4444 we FAA JO 7110.65 boýunça diňe 'LINE UP AND WAIT' ulanylýar. 'TAKE OFF' sözi diňe uçuş rugsadynda aýdylýar."
        ),
        QuizQuestion(
            6,
            "Emergency Squawk",
            "Radio aragatnaşyk kesilende (Radio Failure) uçar haýsy transponder koduny goýmaly?",
            listOf("7500", "7600", "7700", "2000"),
            1,
            "7500 — bikanun goşulyşma (hijack), 7600 — radio aragatnaşyk ýitgisi, 7700 — umumy howp/awariýa."
        ),
        QuizQuestion(
            7,
            "Meteorology",
            "METAR hasabatynda 'BLDU' nämäni aňladýar?",
            listOf("Light drizzle", "Blowing dust (Tozan tupany)", "Broken clouds", "Blue runway condition"),
            1,
            "BLDU — Blowing Dust (ýeliň tozan götermegi), Türkmenistanyň çölli zolaklarynda möhüm meteorologik hadysa."
        ),
        QuizQuestion(
            8,
            "ICAO vs FAA",
            "Pes belentliklerde basyş sazlamasy ICAO we FAA protokolarynda nähili tapawutlanýar?",
            listOf(
                "ICAO QNH (hPa), FAA Altimeter (inHg) ulanýar",
                "Iki protokol hem diňe QFE ulanýar",
                "ICAO inHg, FAA hPa ulanýar",
                "Tapawut ýok"
            ),
            0,
            "ICAO (şol sanda UTAM) QNH-ny hektopaskalda (hPa) berýär, FAA bolsa 'ALTIMETER' diýip dýuým simap sütüninde (inHg) berýär."
        )
    )

    fun initialFlightStrips(): List<FlightStrip> = listOf(
        FlightStrip("s1", "TUA315", "B738/M", "4211", "UTAM TELMI35D UTAA", "35L", "FL320", "DEP EOBT 12:15Z", StripStatus.AIRBORNE),
        FlightStrip("s2", "THY324", "A321/M", "3144", "LTFM BASVO35A UTAM", "35L", "FL350", "ARR ETA 12:32Z", StripStatus.CLEARED),
        FlightStrip("s3", "UZB211", "A320/M", "5520", "UTTT ILS35L UTAM", "35L", "040", "FINAL 6 NM", StripStatus.CLEARED),
        FlightStrip("s4", "TUA702", "B738/M", "4410", "UTAM ARKEK35D UUDD", "35L", "FL360", "STAND 3 REQ START", StripStatus.PENDING)
    )

    val emergencyScenarios: List<EmergencySimScenario> = listOf(
        EmergencySimScenario(
            id = "em_eng_fire",
            title = "Engine #1 Fire After Takeoff (RWY 35L)",
            severity = "MAYDAY",
            callsign = "Turkmenistan 315 (TUA315)",
            aircraftType = "Boeing 737-800",
            position = "4 NM North of UTAM climbing 3,500 ft",
            situationSummary = "Engine #1 fire warning triggered right after departure RWY 35L. Aircraft needs immediate turnback for landing on 3,800m Runway 17R/35L.",
            pilotTransmission = "\"MAYDAY MAYDAY MAYDAY, Mary Tower, Turkmenistan 315, engine one fire after takeoff, 3,500 feet, requesting immediate return to UTAM!\"",
            quickStrategyTokens = listOf(
                "ROGER MAYDAY",
                "SQUAWK 7700",
                "TURN LEFT HEADING 170",
                "CLEARED ILS RUNWAY 17R",
                "ARFF / FIRE SERVICES ALERTED",
                "REQUEST POB AND FUEL"
            ),
            requiredActions = listOf(
                EmergencyActionRule(
                    id = "ack",
                    label = "Acknowledge Mayday immediately (ROGER MAYDAY)",
                    regexPattern = "(ROGER\\s+MAYDAY|MAYDAY\\s+ACK|ACKNOWLEDGE)",
                    hint = "Acknowledge emergency immediately with 'ROGER MAYDAY'."
                ),
                EmergencyActionRule(
                    id = "squawk",
                    label = "Confirm / assign Squawk 7700",
                    regexPattern = "7700",
                    hint = "Verify or instruct transponder Squawk 7700."
                ),
                EmergencyActionRule(
                    id = "return_rwy",
                    label = "Clear immediate turnback & priority Runway 17R / 35L",
                    regexPattern = "(17R|35L|HEADING|VECTOR|ILS|LAND|RETURN)",
                    hint = "Provide immediate turnback vector/clearance for UTAM Runway 17R or 35L."
                ),
                EmergencyActionRule(
                    id = "arff",
                    label = "Alert Airport Fire & Rescue (ARFF / Crash Crew)",
                    regexPattern = "(ARFF|FIRE|CRASH|RESCUE|EMERGENCY\\s+SERVICES|POZHAR)",
                    hint = "Notify UTAM Crash/Fire/Rescue (ARFF) and request POB/fuel remaining."
                )
            ),
            prohibitedActions = listOf(
                "\\bORBIT\\b|\\bHOLD\\s+AT\\b" to "UNSAFE: Never place an active engine-fire MAYDAY aircraft into a holding pattern!"
            ),
            modelResolution = "Turkmenistan 315, Mary Tower, roger Mayday, squawk 7700, turn left heading 170, cleared ILS approach runway 17R, wind 350 degrees 5 MPS, ARFF emergency services alerted. Report POB and fuel remaining."
        ),
        EmergencySimScenario(
            id = "em_low_fuel",
            title = "Minimum / Emergency Low Fuel Diversion (UTAA → UTAM)",
            severity = "MAYDAY",
            callsign = "Turkish 324 (THY324)",
            aircraftType = "Airbus A321",
            position = "28 NM NW of UTAM via TELMI at FL140",
            situationSummary = "Diverted from Ashgabat due to weather. Fuel endurance dropped below 25 minutes; crew declares MAYDAY FUEL.",
            pilotTransmission = "\"MAYDAY MAYDAY MAYDAY FUEL, Mary Radar, Turkish 324, 28 miles northwest, FL140, 22 minutes fuel remaining, request straight-in UTAM!\"",
            quickStrategyTokens = listOf(
                "ROGER MAYDAY",
                "SQUAWK 7700",
                "DIRECT UTAM",
                "DESCEND 4000 FEET QNH 1018",
                "PRIORITY STRAIGHT-IN ILS RWY 35L",
                "CLEAR TRAFFIC"
            ),
            requiredActions = listOf(
                EmergencyActionRule(
                    id = "ack",
                    label = "Acknowledge Mayday Fuel priority",
                    regexPattern = "(ROGER\\s+MAYDAY|MAYDAY|PRIORITY)",
                    hint = "Acknowledge 'ROGER MAYDAY' and grant absolute landing priority."
                ),
                EmergencyActionRule(
                    id = "direct",
                    label = "Direct routing & descent clearance (4000 ft / QNH / Direct UTAM)",
                    regexPattern = "(DIRECT|DESCEND|4000|QNH|ILS|35L|17R)",
                    hint = "Issue direct-to-final routing and continuous descent clearance."
                ),
                EmergencyActionRule(
                    id = "squawk",
                    label = "Confirm Squawk 7700",
                    regexPattern = "7700",
                    hint = "Ensure Squawk 7700 is set for radar priority tracking."
                ),
                EmergencyActionRule(
                    id = "traffic_arff",
                    label = "Clear conflicting traffic & alert ARFF standby",
                    regexPattern = "(TRAFFIC|CLEAR\\s+RUNWAY|ARFF|FIRE|RESCUE|ENDURANCE|POB)",
                    hint = "Hold/vector other traffic out of the path and place ARFF on standby."
                )
            ),
            prohibitedActions = listOf(
                "\\bHOLD\\b|\\bDELAY\\b|\\bEXPECT\\s+DELAY" to "CRITICAL FUEL HAZARD: Never delay or hold a MAYDAY FUEL aircraft!"
            ),
            modelResolution = "Turkish 324, Mary Radar, roger Mayday, squawk 7700, cleared direct UTAM, descend to 4000 feet QNH 1018, cleared straight-in ILS approach runway 35L, number one, traffic cleared, ARFF on standby."
        ),
        EmergencySimScenario(
            id = "em_depressurization",
            title = "Rapid Cabin Depressurization over ARKEK",
            severity = "MAYDAY",
            callsign = "Siberia 504 (S7R504)",
            aircraftType = "Boeing 737-800",
            position = "35 NM North of UTAM near ARKEK at FL340",
            situationSummary = "Cabin altitude warning and rapid decompression in cruise. Pilot needs immediate emergency descent to 10,000 ft / FL100.",
            pilotTransmission = "\"MAYDAY MAYDAY MAYDAY, Mary Radar, Siberia 504, rapid cabin decompression passing FL320, initiating emergency descent!\"",
            quickStrategyTokens = listOf(
                "ROGER MAYDAY",
                "SQUAWK 7700",
                "DESCEND FL100",
                "DIRECT UTAM",
                "TRAFFIC ALERT ISSUED",
                "QNH 1018"
            ),
            requiredActions = listOf(
                EmergencyActionRule(
                    id = "ack",
                    label = "Acknowledge Mayday & minimize R/T",
                    regexPattern = "(ROGER\\s+MAYDAY|MAYDAY|STOP\\s+TRANSMITTING)",
                    hint = "Acknowledge 'ROGER MAYDAY' and keep instructions concise."
                ),
                EmergencyActionRule(
                    id = "descent",
                    label = "Clear immediate descent to FL100 / 10,000 ft",
                    regexPattern = "(FL\\s*100|FLIGHT\\s+LEVEL\\s*100|10000|10,000)",
                    hint = "Clear aircraft immediately to FL100 (10,000 ft) breathable altitude."
                ),
                EmergencyActionRule(
                    id = "sep",
                    label = "Vector conflicting traffic clear & confirm Squawk 7700",
                    regexPattern = "(7700|TRAFFIC|CLEAR|SEPARATION|VECTOR)",
                    hint = "Confirm Squawk 7700 and clear all lower-level traffic out of descent corridor."
                )
            ),
            prohibitedActions = listOf(
                "\\bMAINTAIN\\s+FL3[0-9]{2}\\b" to "HYPOXIA HAZARD: Never instruct a depressurized aircraft to maintain high flight levels!"
            ),
            modelResolution = "Siberia 504, Mary Radar, roger Mayday, squawk 7700, descend immediately to flight level 100, cleared direct UTAM, all conflicting traffic vectored clear, QNH 1018."
        ),
        EmergencySimScenario(
            id = "em_hydraulic",
            title = "Dual Hydraulic System Failure Inbound BASVO",
            severity = "PAN-PAN",
            callsign = "Azal 812 (AZQ812)",
            aircraftType = "Embraer E190",
            position = "22 NM NE of UTAM at FL120",
            situationSummary = "Loss of Hydraulic Systems 1 & 2; higher landing speed and limited nosewheel steering expected. Needs longest runway (RWY 35L, 3800m).",
            pilotTransmission = "\"PAN-PAN PAN-PAN PAN-PAN, Mary Radar, Azal 812, dual hydraulic failure, flaps limited, request longest runway at UTAM!\"",
            quickStrategyTokens = listOf(
                "ROGER PAN-PAN",
                "SQUAWK 7700",
                "LONGEST RUNWAY 35L (3800M)",
                "LONG FINAL VECTOR",
                "ARFF STANDBY",
                "REQUEST POB & FUEL"
            ),
            requiredActions = listOf(
                EmergencyActionRule(
                    id = "ack",
                    label = "Acknowledge PAN-PAN urgency",
                    regexPattern = "(ROGER\\s+PAN|PAN\\s*PAN|ACKNOWLEDGE)",
                    hint = "Acknowledge 'ROGER PAN-PAN'."
                ),
                EmergencyActionRule(
                    id = "rwy35l",
                    label = "Assign longest UTAM Runway 35L / 17R (3,800m)",
                    regexPattern = "(35L|17R|3800)",
                    hint = "Assign UTAM's 3,800m runway (35L or 17R), not the shorter 2,800m 17L/35R."
                ),
                EmergencyActionRule(
                    id = "vector",
                    label = "Provide wide/long final vector & QNH",
                    regexPattern = "(FINAL|HEADING|VECTOR|ILS|4000|QNH)",
                    hint = "Give gentle turns and a long straight-in final (10-12 NM) for checklist completion."
                ),
                EmergencyActionRule(
                    id = "arff",
                    label = "Alert ARFF & prepare towing after landing",
                    regexPattern = "(ARFF|FIRE|RESCUE|TOW|POB|FUEL|7700)",
                    hint = "Place ARFF on standby and coordinate runway towing after stop."
                )
            ),
            prohibitedActions = listOf(
                "\\b35R\\b|\\b17L\\b" to "RUNWAY LENGTH WARNING: For high-speed hydraulic failure landing at UTAM, use 3,800m RWY 35L/17R instead of 2,800m 35R/17L!"
            ),
            modelResolution = "Azal 812, Mary Radar, roger Pan-Pan, squawk 7700, runway 35L (3800 meters) available, vectoring for 12-mile ILS final, descend 4000 feet QNH 1018, ARFF on standby and tug ready. Advise POB and fuel."
        ),
        EmergencySimScenario(
            id = "em_gear_unsafe",
            title = "Nose Landing Gear Unsafe Indication (ILS 35L)",
            severity = "PAN-PAN",
            callsign = "Uzbekistan 211 (UZB211)",
            aircraftType = "Airbus A320",
            position = "8 NM Final ILS RWY 35L",
            situationSummary = "No green light for nose landing gear. Pilot requests low pass for visual Tower inspection before emergency landing.",
            pilotTransmission = "\"PAN-PAN PAN-PAN, Mary Tower, Uzbekistan 211, nose gear unsafe indication on 8 mile final 35L, request low pass for visual check.\"",
            quickStrategyTokens = listOf(
                "ROGER PAN-PAN",
                "LOW APPROACH APPROVED RWY 35L",
                "NOT BELOW 500 FT",
                "TOWER VISUAL INSPECTION",
                "ARFF POSITIONED",
                "GO AROUND / CLIMB 4000"
            ),
            requiredActions = listOf(
                EmergencyActionRule(
                    id = "ack",
                    label = "Acknowledge PAN-PAN",
                    regexPattern = "(ROGER\\s+PAN|PAN\\s*PAN)",
                    hint = "Acknowledge 'ROGER PAN-PAN'."
                ),
                EmergencyActionRule(
                    id = "lowpass",
                    label = "Approve low approach / flypast RWY 35L & visual check",
                    regexPattern = "(LOW\\s+APPROACH|LOW\\s+PASS|INSPECT|VISUAL|CHECK|35L)",
                    hint = "Clear low approach along RWY 35L for Tower visual gear inspection."
                ),
                EmergencyActionRule(
                    id = "alt_arff",
                    label = "Set safe altitude/go-around & alert ARFF",
                    regexPattern = "(ARFF|FIRE|RESCUE|4000|GO\\s+AROUND|HEADING|7700)",
                    hint = "Specify missed approach climb (4000 ft) and deploy ARFF along RWY 35L."
                )
            ),
            prohibitedActions = listOf(
                "\\bCLEARED\\s+TO\\s+LAND\\b" to "CAUTION: Pilot specifically requested a low pass for visual gear check — issue 'CLEARED LOW APPROACH', not 'CLEARED TO LAND'!"
            ),
            modelResolution = "Uzbekistan 211, Mary Tower, roger Pan-Pan, cleared low approach runway 35L for visual gear inspection, after pass climb to 4000 feet, wind 350 degrees 5 MPS, ARFF positioned."
        ),
        EmergencySimScenario(
            id = "em_hijack_7500",
            title = "Unlawful Interference Alert (Squawk 7500)",
            severity = "MAYDAY",
            callsign = "Kargo 408 (KGC408)",
            aircraftType = "Boeing 767-300F",
            position = "40 NM SE near LUNEB at FL260",
            situationSummary = "Radar target suddenly squawks 7500 without voice declaration. Standard ICAO covert security handling required.",
            pilotTransmission = "\"Mary Radar, Kargo 408, maintaining FL260 inbound LUNEB.\" (Radar Tag: SQUAWK 7500 FLASHING)",
            quickStrategyTokens = listOf(
                "VERIFY SQUAWK / ACKNOWLEDGE DISCREETLY",
                "NO PROVOCATIVE RADIO CALLS",
                "NOTIFY SUPERVISOR & SECURITY",
                "CLEAR AIRSPACE & SEPARATE TRAFFIC",
                "PREPARE ISOLATED PARKING BAY UTAM"
            ),
            requiredActions = listOf(
                EmergencyActionRule(
                    id = "discreet",
                    label = "Acknowledge discreetly without mentioning 'hijack' on voice R/T",
                    regexPattern = "(DISCREET|CONFIRM\\s+SQUAWK|NORMAL|NO\\s+MENTION|SILENT)",
                    hint = "Verify 7500 discreetly ('Confirm squawk 7500') — NEVER broadcast the word 'hijack' on radio."
                ),
                EmergencyActionRule(
                    id = "authorities",
                    label = "Notify ATC Supervisor, Security & Rescue authorities",
                    regexPattern = "(SUPERVISOR|SECURITY|AUTHORIT|POLICE|ARFF|EMERGENCY)",
                    hint = "Alert ATC supervisor, aviation security, and emergency services immediately."
                ),
                EmergencyActionRule(
                    id = "sep_parking",
                    label = "Clear surrounding traffic & prepare isolated parking at UTAM",
                    regexPattern = "(TRAFFIC|CLEAR|SEPARAT|ISOLAT|PARKING|35L|PRIORITY)",
                    hint = "Clear traffic around flight path and prepare isolated parking bay away from terminal."
                )
            ),
            prohibitedActions = listOf(
                "\\bHIJACK\\b|\\bTERROR|\\bBOMB\\b" to "SECURITY VIOLATION: NEVER mention 'HIJACK' or security threats aloud on open VHF radio frequency!"
            ),
            modelResolution = "Kargo 408, Mary Radar, roger, confirm squawk 7500, cleared direct UTAM, traffic cleared along your route. Internally notify ATC Supervisor, Aviation Security, ARFF, and assign isolated parking bay after RWY 35L landing."
        )
    )
}
