package com.example.data

import androidx.compose.ui.graphics.Color

enum class QuickRefTab {
    ICAO_TABLES, LIGHT_GUN, ABBREVIATIONS, PHONETIC_PRACTICE
}

data class PhoneticEntry(
    val letter: String,
    val word: String,
    val pronunciation: String
)

data class SquawkCodeEntry(
    val code: String,
    val meaningTm: String,
    val meaningRu: String,
    val meaningEn: String,
    val isEmergency: Boolean = false
)

data class SeparationRuleEntry(
    val categoryPair: String,
    val radarNm: String,
    val departureTime: String,
    val notes: String
)

data class LightGunSignal(
    val id: String,
    val signalNameTm: String,
    val signalNameRu: String,
    val signalNameEn: String,
    val primaryColor: Color,
    val secondaryColor: Color? = null,
    val isFlashing: Boolean,
    val inFlightTm: String,
    val inFlightRu: String,
    val inFlightEn: String,
    val onGroundTm: String,
    val onGroundRu: String,
    val onGroundEn: String
)

data class AviationAbbreviation(
    val code: String,
    val fullTerm: String,
    val category: String, // "ATC", "NAV", "MET", "OPS"
    val descTm: String,
    val descRu: String,
    val descEn: String
)

object QuickReferenceRepository {

    val phoneticAlphabet: List<PhoneticEntry> = listOf(
        PhoneticEntry("A", "Alfa", "AL-fah"),
        PhoneticEntry("B", "Bravo", "BRAH-voh"),
        PhoneticEntry("C", "Charlie", "CHAR-lee"),
        PhoneticEntry("D", "Delta", "DELL-tah"),
        PhoneticEntry("E", "Echo", "ECK-oh"),
        PhoneticEntry("F", "Foxtrot", "FOKS-trot"),
        PhoneticEntry("G", "Golf", "GOLF"),
        PhoneticEntry("H", "Hotel", "hoh-TELL"),
        PhoneticEntry("I", "India", "IN-dee-ah"),
        PhoneticEntry("J", "Juliett", "JEW-lee-ETT"),
        PhoneticEntry("K", "Kilo", "KEY-loh"),
        PhoneticEntry("L", "Lima", "LEE-mah"),
        PhoneticEntry("M", "Mike", "MIKE"),
        PhoneticEntry("N", "November", "no-VEM-ber"),
        PhoneticEntry("O", "Oscar", "OSS-cah"),
        PhoneticEntry("P", "Papa", "pah-PAH"),
        PhoneticEntry("Q", "Quebec", "keh-BECK"),
        PhoneticEntry("R", "Romeo", "ROW-me-oh"),
        PhoneticEntry("S", "Sierra", "see-AIR-rah"),
        PhoneticEntry("T", "Tango", "TANG-go"),
        PhoneticEntry("U", "Uniform", "YOU-nee-form"),
        PhoneticEntry("V", "Victor", "VIK-tah"),
        PhoneticEntry("W", "Whiskey", "WISS-key"),
        PhoneticEntry("X", "X-ray", "ECKS-ray"),
        PhoneticEntry("Y", "Yankee", "YANG-key"),
        PhoneticEntry("Z", "Zulu", "ZOO-loo")
    )

    val icaoNumerals: List<Pair<String, String>> = listOf(
        "0" to "ZE-RO",
        "1" to "WUN",
        "2" to "TOO",
        "3" to "TREE",
        "4" to "FOW-er",
        "5" to "FIFE",
        "6" to "SIX",
        "7" to "SEV-en",
        "8" to "AIT",
        "9" to "NIN-er",
        "." to "DAY-SEE-MAL",
        "100 / 1000" to "HUN-dred / TOU-sand"
    )

    val squawkCodes: List<SquawkCodeEntry> = listOf(
        SquawkCodeEntry(
            code = "7700",
            meaningTm = "Umumy awariýa / MAYDAY ýa-da PAN-PAN",
            meaningRu = "Общая аварийная ситуация (MAYDAY / PAN-PAN)",
            meaningEn = "General Emergency (MAYDAY / PAN-PAN)",
            isEmergency = true
        ),
        SquawkCodeEntry(
            code = "7600",
            meaningTm = "Radioparagatnaşyk ýitgisi (NORDO / Comms Fail)",
            meaningRu = "Потеря двусторонней радиосвязи (NORDO)",
            meaningEn = "Radio Communication Failure (NORDO)",
            isEmergency = true
        ),
        SquawkCodeEntry(
            code = "7500",
            meaningTm = "Bikanun gatyşma / Gäminiň alnyp gaçylmagy",
            meaningRu = "Незаконное вмешательство / Угон ВС",
            meaningEn = "Unlawful Interference / Hijacking",
            isEmergency = true
        ),
        SquawkCodeEntry(
            code = "2000",
            meaningTm = "SSR kody berilmedik IFR uçuş (ICAO standarty)",
            meaningRu = "Полет по ППП без назначенного кода (ICAO)",
            meaningEn = "IFR flight prior to assigned SSR code (ICAO)"
        ),
        SquawkCodeEntry(
            code = "7000",
            meaningTm = "VFR uçuş üçin umumy kod (ICAO)",
            meaningRu = "Стандартный код для полетов по ПВП (ICAO)",
            meaningEn = "Standard VFR conspicuity code (ICAO)"
        ),
        SquawkCodeEntry(
            code = "1200",
            meaningTm = "VFR uçuş kody (FAA ABŞ standarty)",
            meaningRu = "Стандартный код ПВП (FAA США)",
            meaningEn = "Standard VFR code (FAA US)"
        )
    )

    val wakeTurbulenceRules: List<SeparationRuleEntry> = listOf(
        SeparationRuleEntry("Super (A388) → Heavy", "6 NM", "2 min", "Approach / Departure"),
        SeparationRuleEntry("Super (A388) → Medium", "7 NM", "3 min", "Intermediate / Intersection +1 min"),
        SeparationRuleEntry("Super (A388) → Light", "8 NM", "3 min", "4 min from intersection"),
        SeparationRuleEntry("Heavy → Heavy", "4 NM", "—", "Standard radar minima applies if 5 NM"),
        SeparationRuleEntry("Heavy → Medium", "5 NM", "2 min", "Approach & departure wake rule"),
        SeparationRuleEntry("Heavy → Light", "6 NM", "2 min", "3 min from intersection"),
        SeparationRuleEntry("Medium → Light", "5 NM", "2 min", "3 min from intersection")
    )

    val cruisingLevels: List<Triple<String, String, String>> = listOf(
        Triple("000° – 179° (East / Gündogar)", "Odd FL (Täk): FL050, FL070, FL090 ... FL290", "RVSM: FL310, FL330, FL350, FL370, FL390, FL410"),
        Triple("180° – 359° (West / Günbatar)", "Even FL (Jübüt): FL060, FL080, FL100 ... FL280", "RVSM: FL300, FL320, FL340, FL360, FL380, FL400"),
        Triple("UTAM Transition", "TA: 6,000 ft QNH", "TL: FL050 (or by ATC depending on QNH)")
    )

    val lightGunSignals: List<LightGunSignal> = listOf(
        LightGunSignal(
            id = "steady_green",
            signalNameTm = "Üznüksiz Ýaşyl (Steady Green)",
            signalNameRu = "Постоянный зелёный",
            signalNameEn = "Steady Green",
            primaryColor = Color(0xFF00E676),
            isFlashing = false,
            inFlightTm = "Gonmaga rugsat berildi",
            inFlightRu = "Посадка разрешена",
            inFlightEn = "Cleared to land",
            onGroundTm = "Uçuşa rugsat berildi (Takeoff)",
            onGroundRu = "Взлёт разрешён",
            onGroundEn = "Cleared for takeoff"
        ),
        LightGunSignal(
            id = "flashing_green",
            signalNameTm = "Ýylpyldaýan Ýaşyl (Flashing Green)",
            signalNameRu = "Мигающий зелёный",
            signalNameEn = "Flashing Green",
            primaryColor = Color(0xFF00E676),
            isFlashing = true,
            inFlightTm = "Gonmak üçin dolanyp geliň (Rugsat garaşylýar)",
            inFlightRu = "Возвращайтесь для посадки",
            inFlightEn = "Return for landing (clearance to follow)",
            onGroundTm = "Rulýoža (Taxi) rugsat berildi",
            onGroundRu = "Руление разрешено",
            onGroundEn = "Cleared to taxi"
        ),
        LightGunSignal(
            id = "steady_red",
            signalNameTm = "Üznüksiz Gyzyl (Steady Red)",
            signalNameRu = "Постоянный красный",
            signalNameEn = "Steady Red",
            primaryColor = Color(0xFFFF5252),
            isFlashing = false,
            inFlightTm = "Başga gämilere ýol beriň, aýlanmaga dowam ediň",
            inFlightRu = "Уступите дорогу, продолжайте круг",
            inFlightEn = "Give way to other aircraft & continue circling",
            onGroundTm = "Dur! (Stop)",
            onGroundRu = "Стоп!",
            onGroundEn = "Stop"
        ),
        LightGunSignal(
            id = "flashing_red",
            signalNameTm = "Ýylpyldaýan Gyzyl (Flashing Red)",
            signalNameRu = "Мигающий красный",
            signalNameEn = "Flashing Red",
            primaryColor = Color(0xFFFF5252),
            isFlashing = true,
            inFlightTm = "Aerodrom howply — gonmaň!",
            inFlightRu = "Аэродром опасен — посадка запрещена!",
            inFlightEn = "Airport unsafe — do not land!",
            onGroundTm = "Işjeň zolagy (RWY) boşadyň!",
            onGroundRu = "Освободите ВПП (рулёжную дорожку)!",
            onGroundEn = "Taxi clear of landing area / runway in use"
        ),
        LightGunSignal(
            id = "flashing_white",
            signalNameTm = "Ýylpyldaýan Ak (Flashing White)",
            signalNameRu = "Мигающий белый",
            signalNameEn = "Flashing White",
            primaryColor = Color(0xFFF0F4F8),
            isFlashing = true,
            inFlightTm = "Bu aerodroma gonup, perrona geçiň (FAA)",
            inFlightRu = "Выполните посадку и следуйте на стоянку (FAA)",
            inFlightEn = "Land at this airport & proceed to apron (FAA)",
            onGroundTm = "Başlangyç duralga gaýdyp baryň",
            onGroundRu = "Вернитесь к месту стоянки на аэродроме",
            onGroundEn = "Return to starting point on airport"
        ),
        LightGunSignal(
            id = "alternating_red_green",
            signalNameTm = "Gezekli Gyzyl we Ýaşyl",
            signalNameRu = "Поочерёдно красный и зелёный",
            signalNameEn = "Alternating Red & Green",
            primaryColor = Color(0xFFFF5252),
            secondaryColor = Color(0xFF00E676),
            isFlashing = true,
            inFlightTm = "Ägä boluň! (Aýratyn üns / howp duýduryşy)",
            inFlightRu = "Предельная осторожность!",
            inFlightEn = "Exercise extreme caution!",
            onGroundTm = "Ägä boluň! (Aýratyn üns / howp duýduryşy)",
            onGroundRu = "Предельная осторожность!",
            onGroundEn = "Exercise extreme caution!"
        )
    )

    val abbreviations: List<AviationAbbreviation> = listOf(
        AviationAbbreviation("QNH", "Altimeter Sub-scale Setting to Obtain Elevation", "ATC", "Deňiz derejesine görä basyş (gPa)", "Давление, приведённое к уровню моря", "Sea-level pressure altimeter setting"),
        AviationAbbreviation("QFE", "Atmospheric Pressure at Aerodrome Elevation", "ATC", "Aerodrom derejesindäki basyş", "Давление на уровне порога ВПП/аэродрома", "Field elevation pressure setting"),
        AviationAbbreviation("SID", "Standard Instrument Departure", "NAV", "Standart instrumental uçuş çykýan ugry", "Стандартный маршрут вылета по приборам", "Standard published instrument departure route"),
        AviationAbbreviation("STAR", "Standard Terminal Arrival Route", "NAV", "Standart instrumental gelýän ugry", "Стандартный маршрут прибытия", "Standard published instrument arrival route"),
        AviationAbbreviation("ILS", "Instrument Landing System", "NAV", "Takyk gonuş ulgamy (UTAM 35L: 111.50)", "Система посадки по приборам", "Precision approach guidance (LOC + GS)"),
        AviationAbbreviation("LOM", "Locator Outer Marker", "NAV", "Daşky radiomarkýor (UTAM MR 439 kHz)", "Дальний приводной радиомаяк (ДПРМ)", "Outer marker combined with NDB locator"),
        AviationAbbreviation("FAF", "Final Approach Fix", "NAV", "Ahyrky ýakynlaşma nokady (8.0 NM)", "Конечная точка захода на посадку", "Point where final approach segment begins"),
        AviationAbbreviation("DA / DH", "Decision Altitude / Decision Height", "NAV", "Gönmek ýa-da ikinji aýlawa gitmek çözgüdi", "Высота принятия решения (ВПР)", "Altitude/height at which missed approach starts if no visual ref"),
        AviationAbbreviation("TA / TL", "Transition Altitude / Transition Level", "ATC", "Geçiş beýikligi (6000 ft) / Geçiş eşelony (FL050)", "Высота перехода / Эшелон перехода", "Altitude/FL where reference switches QNH <-> 1013.2 hPa"),
        AviationAbbreviation("STCA", "Short Term Conflict Alert", "ATC", "Gysga möhletli çaknyşma duýduryşy", "Предупреждение о краткосрочном конфликте", "ATC radar safety net alerting imminent loss of separation"),
        AviationAbbreviation("TCAS", "Traffic Collision Avoidance System", "OPS", "Bortdaky çaknyşmadan goraýjy ulgam", "Система предупреждения столкновений", "Airborne collision avoidance (TA/RA)"),
        AviationAbbreviation("CAVOK", "Ceiling And Visibility OK", "MET", "Görüş >=10km, 5000ft aşakda bulut ýok", "Видимость >=10км, нет облаков ниже 1500м", "Vis >=10km, no clouds below 5000ft/MSA, no CB/sig wx"),
        AviationAbbreviation("RVR", "Runway Visual Range", "MET", "Zolakdaky görüş uzaklygy (m)", "Дальность видимости на ВПП", "Distance over which pilot sees runway markings/lights"),
        AviationAbbreviation("ATIS", "Automatic Terminal Information Service", "ATC", "Awtomatik howa we zolak maglumaty (128.30)", "Автоматическая служба информации (АТИС)", "Continuous broadcast of non-control aerodrome info"),
        AviationAbbreviation("METAR", "Meteorological Aerodrome Report", "MET", "Aerodromyň aktuallyk howa hasabaty", "Регулярная авиационная сводка погоды", "Routine aviation weather report"),
        AviationAbbreviation("TAF", "Terminal Aerodrome Forecast", "MET", "Aerodromyň howa çaklamasy (9-30 sagat)", "Прогноз погоды по аэродрому", "Aerodrome weather forecast"),
        AviationAbbreviation("SIGMET", "Significant Meteorological Information", "MET", "Uçuşa howply howa hadysalary duýduryşy", "Предупреждение об опасных явлениях погоды", "Advisory of severe en-route weather (CB, SEV TURB/ICE)"),
        AviationAbbreviation("NOTAM", "Notice to Airmen / Air Missions", "OPS", "Uçuş howpsuzlygy boýunça gyssagly habar", "Извещение лётному составу", "Notice of establishment/change in aeronautical facility or hazard"),
        AviationAbbreviation("NORDO", "No Radio", "OPS", "Radioparagatnaşygy bolmadyk gämi (7600)", "ВС без радиосвязи", "Aircraft experiencing radio communication failure"),
        AviationAbbreviation("MAYDAY", "Distress Signal (Immediate Danger)", "OPS", "Tiz howp — gyssagly kömek we ilkinji nobat", "Сигнал бедствия (немедленная угроза)", "Grave & imminent danger requiring immediate assistance"),
        AviationAbbreviation("PAN-PAN", "Urgency Signal", "OPS", "Gyssagly ýagdaý (derrew howp ýok)", "Сигнал срочности", "Urgent safety condition without immediate distress"),
        AviationAbbreviation("SOB", "Souls On Board", "OPS", "Bortdaky ýolagçylaryň we ekipažyň sany", "Количество людей на борту", "Total passengers and crew on board"),
        AviationAbbreviation("PAPI", "Precision Approach Path Indicator", "NAV", "Gonuş burçuny görkezýän yşyklar (2 ak / 2 gyzyl)", "Система визуальной индикации глиссады", "Visual glidepath indicator lights alongside runway"),
        AviationAbbreviation("FOD", "Foreign Object Debris", "OPS", "Zolakdaky ýat jisimler (daş, demir)", "Посторонние предметы на ВПП", "Debris on runway/taxiway hazardous to aircraft"),
        AviationAbbreviation("RTO", "Rejected Takeoff", "OPS", "Uçuşy togtatmak (Abort takeoff)", "Прерванный взлёт", "Decision to abort takeoff before V1 speed"),
        AviationAbbreviation("VMC / IMC", "Visual / Instrument Meteorological Conditions", "MET", "Wizual / Instrumental uçuş şertleri", "ПМУ / СМУ метеоусловия", "Weather minimums for VFR vs IFR flight"),
        AviationAbbreviation("HIALS", "High Intensity Approach Lighting System", "NAV", "Ýokary kuwwatly ýakynlaşma yşyklary", "Огни высокой интенсивности (ОВИ)", "Precision approach lighting bars before threshold"),
        AviationAbbreviation("ETA / ETD", "Estimated Time of Arrival / Departure", "OPS", "Çaklanylýan gonuş / uçuş wagty", "Расчётное время прибытия / вылета", "Estimated arrival or departure time (UTC)"),
        AviationAbbreviation("MVA", "Minimum Vectoring Altitude", "ATC", "Radarda iň pes howpsuz beýiklik (2,500 ft)", "Минимальная высота векторения", "Lowest altitude ATC may assign during radar vectors"),
        AviationAbbreviation("SQUAWK", "SSR Transponder Mode A Code", "ATC", "Otweçik kody (mysal: 4211, 7700)", "Код ответчика ВОРЛ", "4-digit octal transponder code assigned by ATC")
    )

    val phoneticPracticeTargets: List<Pair<String, String>> = listOf(
        "UTAM" to "Mary International Airport ICAO",
        "TUA315" to "Turkmenistan 315 (Departure UTAA)",
        "TUA402" to "Turkmenistan 402 (UTAA FL110 Inbound)",
        "THY324" to "Turkish 324 (LUNEB 35A Arrival)",
        "UZB211" to "Uzbekistan 211 (ILS RWY 35L)",
        "AZQ812" to "Azerbaijan 812 (Squawk 7700)",
        "TELMI" to "UTAM Western SID Waypoint",
        "ARKEK" to "UTAM Eastern STAR Waypoint",
        "MR439" to "Mary LOM Outer Marker 439 kHz",
        "RWY35L" to "Primary Concrete Runway 3,800m"
    )
}

data class PhoneticCharResult(
    val char: Char,
    val expectedWord: String,
    val userWord: String,
    val isMatch: Boolean
)

data class PhoneticEvaluationResult(
    val target: String,
    val charResults: List<PhoneticCharResult>,
    val scorePercent: Int,
    val allCorrect: Boolean
)

object IcaoPhoneticHelper {
    private val charToWord: Map<Char, String> = mapOf(
        'A' to "Alfa", 'B' to "Bravo", 'C' to "Charlie", 'D' to "Delta",
        'E' to "Echo", 'F' to "Foxtrot", 'G' to "Golf", 'H' to "Hotel",
        'I' to "India", 'J' to "Juliett", 'K' to "Kilo", 'L' to "Lima",
        'M' to "Mike", 'N' to "November", 'O' to "Oscar", 'P' to "Papa",
        'Q' to "Quebec", 'R' to "Romeo", 'S' to "Sierra", 'T' to "Tango",
        'U' to "Uniform", 'V' to "Victor", 'W' to "Whiskey", 'X' to "X-ray",
        'Y' to "Yankee", 'Z' to "Zulu",
        '0' to "Zero", '1' to "Wun", '2' to "Too", '3' to "Tree",
        '4' to "Fower", '5' to "Fife", '6' to "Six", '7' to "Seven",
        '8' to "Ait", '9' to "Niner"
    )

    private val acceptedAliases: Map<Char, Set<String>> = mapOf(
        'A' to setOf("alfa", "alpha"),
        'J' to setOf("juliett", "juliet"),
        'X' to setOf("x-ray", "xray"),
        '1' to setOf("wun", "one"),
        '2' to setOf("too", "two"),
        '3' to setOf("tree", "three"),
        '4' to setOf("fower", "four"),
        '5' to setOf("fife", "five"),
        '8' to setOf("ait", "eight"),
        '9' to setOf("niner", "nine")
    )

    fun cleanIdentifier(raw: String): String =
        raw.uppercase().filter { it in charToWord.keys }

    fun spellOut(raw: String): List<String> =
        cleanIdentifier(raw).mapNotNull { charToWord[it] }

    fun distractionWordsFor(raw: String, totalCount: Int = 10): List<String> {
        val required = spellOut(raw).distinct()
        val pool = charToWord.values.distinct().filterNot { it in required }
        val extras = pool.shuffled().take((totalCount - required.size).coerceAtLeast(3))
        return (required + extras).shuffled()
    }

    fun evaluateSpelling(targetRaw: String, userAnswer: String): PhoneticEvaluationResult {
        val clean = cleanIdentifier(targetRaw)
        val tokens = userAnswer
            .trim()
            .split(Regex("""[\s,;]+"""))
            .filter { it.isNotBlank() }

        val results = clean.mapIndexed { idx, ch ->
            val expected = charToWord[ch] ?: ch.toString()
            val userToken = tokens.getOrNull(idx).orEmpty()
            val normUser = userToken.lowercase()
            val validSet = acceptedAliases[ch] ?: setOf(expected.lowercase())
            val matched = normUser.isNotBlank() && (normUser == expected.lowercase() || normUser in validSet)
            PhoneticCharResult(
                char = ch,
                expectedWord = expected,
                userWord = userToken.ifBlank { "—" },
                isMatch = matched
            )
        }
        val correctCount = results.count { it.isMatch }
        val pct = if (results.isEmpty()) 0 else (correctCount * 100) / results.size
        return PhoneticEvaluationResult(
            target = clean,
            charResults = results,
            scorePercent = pct,
            allCorrect = results.isNotEmpty() && correctCount == results.size && tokens.size == results.size
        )
    }
}
