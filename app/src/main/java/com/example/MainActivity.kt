package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.ai.configureAppCheck
import com.example.data.LeaderboardRepository
import com.example.data.TrainingPreferencesRepository
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppStrings
import com.example.i18n.stringsFor
import com.example.ui.screens.*
import com.example.ui.theme.AtcBackground
import com.example.ui.theme.MyApplicationTheme
import com.example.viewmodel.AtcViewModel
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch

private fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    trySend(currentUser)
    awaitClose { removeAuthStateListener(listener) }
}

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent before UI or Firebase operations
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            val appContext = LocalContext.current.applicationContext
            val prefsRepository = remember(appContext) { TrainingPreferencesRepository(appContext) }
            val preAuthScope = rememberCoroutineScope()
            val selectedLanguage by prefsRepository.selectedLanguage
                .collectAsStateWithLifecycle(initialValue = AppLanguage.TM)
            val savedTraineeName by prefsRepository.customTraineeName
                .collectAsStateWithLifecycle(initialValue = "")
            val isFirebaseConfigured = remember(appContext) {
                try {
                    FirebaseApp.getApps(appContext).isNotEmpty() || FirebaseApp.initializeApp(appContext) != null
                } catch (_: Exception) {
                    false
                }
            }

            CompositionLocalProvider(LocalAppStrings provides stringsFor(selectedLanguage)) {
                MyApplicationTheme {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = AtcBackground
                    ) {
                        val currentUser by remember(isFirebaseConfigured) {
                            if (isFirebaseConfigured) Firebase.auth.authStateFlow() else flowOf(null)
                        }.collectAsStateWithLifecycle(
                            initialValue = if (isFirebaseConfigured) Firebase.auth.currentUser else null
                        )

                        var allowOfflineSession by rememberSaveable { mutableStateOf(false) }

                        if ((isFirebaseConfigured && currentUser == null) ||
                            (!isFirebaseConfigured && !allowOfflineSession)
                        ) {
                            AuthScreen(
                                currentLanguage = selectedLanguage,
                                onSelectLanguage = { lang ->
                                    preAuthScope.launch { prefsRepository.setLanguage(lang) }
                                },
                                initialTraineeName = savedTraineeName,
                                onSaveTraineeName = { entered ->
                                    preAuthScope.launch { prefsRepository.setCustomTraineeName(entered) }
                                },
                                isFirebaseConfigured = isFirebaseConfigured,
                                onContinueOffline = if (!isFirebaseConfigured) {
                                    { allowOfflineSession = true }
                                } else {
                                    null
                                },
                                onAuthSuccess = {}
                            )
                        } else {
                            val localSlug = savedTraineeName.trim().lowercase()
                                .replace(Regex("[^a-z0-9]+"), "_")
                                .trim('_')
                            val activeUid = currentUser?.uid ?: if (localSlug.isNotEmpty()) "local_$localSlug" else "local-utam-trainee"
                            val hasCustomName = savedTraineeName.isNotBlank()
                            val activeName = if (hasCustomName) savedTraineeName else (currentUser?.displayName ?: "UTAM Dispetçer")
                            key(activeUid) {
                                val context = LocalContext.current
                                val scope = rememberCoroutineScope()
                                val credentialManager = remember { CredentialManager.create(context) }

                                val viewModel: AtcViewModel = viewModel(
                                    key = activeUid,
                                    factory = viewModelFactory {
                                        initializer {
                                            val app = checkNotNull(
                                                this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY]
                                            )
                                            val repo = if (isFirebaseConfigured) {
                                                val db = FirebaseFirestore.getInstance(
                                                    app.getString(R.string.firestore_database_id)
                                                )
                                                LeaderboardRepository(db, Firebase.auth)
                                            } else {
                                                LeaderboardRepository(null, null)
                                            }
                                            AtcViewModel(
                                                leaderboardRepository = repo,
                                                prefsRepository = prefsRepository,
                                                roomDatabase = com.example.data.AtcRoomDatabase.getDatabase(app),
                                                currentUserId = activeUid,
                                                initialDisplayName = activeName,
                                                customNameOverride = hasCustomName
                                            )
                                        }
                                    }
                                )

                                val navController = rememberNavController()

                                val aircraftList by viewModel.aircraftList.collectAsStateWithLifecycle()
                                val selectedId by viewModel.selectedAircraftId.collectAsStateWithLifecycle()
                                val isSimRunning by viewModel.isSimulationRunning.collectAsStateWithLifecycle()
                                val selectedProtocol by viewModel.selectedProtocol.collectAsStateWithLifecycle()
                                val phraseologyResult by viewModel.phraseologyValidationResult.collectAsStateWithLifecycle()
                                val phraseologyAiState by viewModel.phraseologyAiState.collectAsStateWithLifecycle()
                                val decodedCustomMetar by viewModel.decodedCustomMetar.collectAsStateWithLifecycle()
                                val currentEmergencyScenario by viewModel.currentEmergencyScenario.collectAsStateWithLifecycle()
                                val emergencyEvalResult by viewModel.emergencyEvalResult.collectAsStateWithLifecycle()
                                val emergencyStrategyAiState by viewModel.emergencyStrategyAiState.collectAsStateWithLifecycle()
                                val emergencyAiState by viewModel.emergencyAiState.collectAsStateWithLifecycle()
                                val aiEmergencySimState by viewModel.aiEmergencySimState.collectAsStateWithLifecycle()
                                val quizScore by viewModel.quizScore.collectAsStateWithLifecycle()
                                val flightStrips by viewModel.flightStrips.collectAsStateWithLifecycle()
                                val displayName by viewModel.displayName.collectAsStateWithLifecycle()
                                val myEntry by viewModel.myLeaderboardEntry.collectAsStateWithLifecycle()
                                val leaderboardState by viewModel.leaderboardState.collectAsStateWithLifecycle()
                                val trainingLogsState by viewModel.trainingLogsState.collectAsStateWithLifecycle()
                                val lastPointsMessage by viewModel.lastPointsMessage.collectAsStateWithLifecycle()
                                val trainingSeconds by viewModel.trainingSeconds.collectAsStateWithLifecycle()
                                val emergencyScores by viewModel.emergencyScores.collectAsStateWithLifecycle()
                                val dailyActivity by viewModel.dailyActivity.collectAsStateWithLifecycle()
                                val towerSimState by viewModel.towerSimState.collectAsStateWithLifecycle()
                                val metarList by viewModel.metarList.collectAsStateWithLifecycle()
                                val weatherStations by viewModel.weatherStations.collectAsStateWithLifecycle()
                                val isWeatherRefreshing by viewModel.isWeatherRefreshing.collectAsStateWithLifecycle()
                                val weatherStatusText by viewModel.weatherStatusText.collectAsStateWithLifecycle()
                                val lastRadarVoiceFeedback by viewModel.lastRadarVoiceFeedback.collectAsStateWithLifecycle()
                                val roomPhraseologyStats by viewModel.roomPhraseologyStats.collectAsStateWithLifecycle()

                                val shownName = myEntry?.displayName?.takeIf { it.isNotBlank() } ?: displayName
                                val shownRank = myEntry?.rankTitle ?: "UTAM ATC"
                                val totalRating = myEntry?.totalScore ?: 0L

                                NavHost(navController = navController, startDestination = "dashboard") {
                                    composable("dashboard") {
                                        DashboardScreen(
                                            activeTrafficCount = aircraftList.size,
                                            emergencyCount = aircraftList.count { it.isEmergency },
                                            userDisplayName = shownName,
                                            userRankTitle = shownRank,
                                            totalRatingScore = totalRating,
                                            roomPhraseologyStats = roomPhraseologyStats,
                                            currentLanguage = selectedLanguage,
                                            onSelectLanguage = { lang -> viewModel.setLanguage(lang) },
                                            onNavigate = { route ->
                                                viewModel.clearPointsMessage()
                                                navController.navigate(route)
                                            }
                                        )
                                    }
                                    composable("radar") {
                                        RadarScreen(
                                            aircraftList = aircraftList,
                                            selectedId = selectedId,
                                            isSimulationRunning = isSimRunning,
                                            voiceFeedback = lastRadarVoiceFeedback,
                                            onSelectAircraft = { id -> viewModel.selectAircraft(id) },
                                            onToggleSimulation = { viewModel.toggleSimulation() },
                                            onResetTraffic = { viewModel.resetRadarTraffic() },
                                            onUpdateCommand = { h, a, s -> viewModel.updateAircraftCommand(h, a, s) },
                                            onDirectToPoint = { tx, ty, proc, alt ->
                                                viewModel.directToPoint(tx, ty, proc, alt)
                                            },
                                            onToggleEmergency = { id -> viewModel.toggleAircraftEmergency(id) },
                                            onVoiceCommand = { spoken -> viewModel.executeRadarVoiceCommand(spoken) },
                                            onActivateAshgabatScenario = { viewModel.activateAshgabatInboundScenario() },
                                            onBack = { navController.popBackStack() }
                                        )
                                    }
                                    composable("tower") {
                                        TowerSimScreen(
                                            state = towerSimState,
                                            pointsMessage = lastPointsMessage,
                                            onToggleRunning = { viewModel.toggleTowerSimulation() },
                                            onReset = { viewModel.resetTowerSimulation() },
                                            onSelectAircraft = { id -> viewModel.selectTowerAircraft(id) },
                                            onIssueAction = { id, act -> viewModel.issueTowerAction(id, act) },
                                            onSendLightGun = { id, sig -> viewModel.sendTowerLightGun(id, sig) },
                                            onToggleRunwayVehicle = { viewModel.toggleTowerRunwayVehicle() },
                                            onSpawnTraffic = { viewModel.spawnTowerTraffic() },
                                            onVoiceCommand = { spoken -> viewModel.executeTowerVoiceCommand(spoken) },
                                            onBack = { navController.popBackStack() }
                                        )
                                    }
                                    composable("quickref") {
                                        QuickReferenceScreen(
                                            onBack = { navController.popBackStack() }
                                        )
                                    }
                                    composable("radio") {
                                        RadioScreen(
                                            phraseologyDrills = viewModel.phraseologyDrills,
                                            quickDrills = viewModel.quickRadioDrills,
                                            selectedProtocol = selectedProtocol,
                                            validationResult = phraseologyResult,
                                            aiState = phraseologyAiState,
                                            pointsMessage = lastPointsMessage,
                                            onSelectProtocol = { viewModel.setProtocol(it) },
                                            onValidatePhraseology = { drill, input -> viewModel.validatePhraseology(drill, input) },
                                            onRequestAiReview = { drill, input -> viewModel.requestAiPhraseologyCheck(drill, input) },
                                            onClearValidation = { viewModel.clearPhraseologyValidation() },
                                            onBack = { navController.popBackStack() }
                                        )
                                    }
                                    composable("metar") {
                                        MetarScreen(
                                            metarList = metarList,
                                            weatherStations = weatherStations,
                                            isRefreshingWeather = isWeatherRefreshing,
                                            weatherSourceStatus = weatherStatusText,
                                            decodedCustomMetar = decodedCustomMetar,
                                            onRefreshLiveWeather = { viewModel.refreshLiveWeather() },
                                            onDecodeMetar = { raw -> viewModel.decodeCustomMetar(raw) },
                                            onBack = { navController.popBackStack() }
                                        )
                                    }
                                    composable("tools") {
                                        ToolsScreen(
                                            flightStrips = flightStrips,
                                            onCycleStripStatus = { id -> viewModel.cycleStripStatus(id) },
                                            onAddFlightStrip = { cs, type, route, rwy, fl ->
                                                viewModel.addFlightStrip(cs, type, route, rwy, fl)
                                            },
                                            onBack = { navController.popBackStack() }
                                        )
                                    }
                                    composable("emergency") {
                                        EmergencyScreen(
                                            currentScenario = currentEmergencyScenario,
                                            evalResult = emergencyEvalResult,
                                            strategyAiState = emergencyStrategyAiState,
                                            generatorAiState = emergencyAiState,
                                            aiSimState = aiEmergencySimState,
                                            pointsMessage = lastPointsMessage,
                                            onNextRandomScenario = { viewModel.nextRandomEmergency() },
                                            onEvaluateStrategy = { strategy -> viewModel.evaluateEmergencyStrategy(strategy) },
                                            onRequestAiEvaluation = { strategy -> viewModel.requestAiEmergencyEvaluation(strategy) },
                                            onGenerateTopicScenario = { topic -> viewModel.generateAiEmergency(topic) },
                                            onStartAiSim = { topic, role -> viewModel.startAiEmergencySimulator(topic, role) },
                                            onSubmitAiSimTurn = { text -> viewModel.submitAiEmergencyTransmission(text) },
                                            onResetAiSim = { viewModel.resetAiEmergencySimulator() },
                                            onClearResult = { viewModel.clearEmergencyResult() },
                                            onBack = { navController.popBackStack() }
                                        )
                                    }
                                    composable("quiz") {
                                        QuizScreen(
                                            questions = viewModel.quizQuestions,
                                            totalRatingScore = totalRating,
                                            sessionScore = quizScore,
                                            pointsMessage = lastPointsMessage,
                                            onQuestionAnswered = { q, isCorrect -> viewModel.recordQuizAnswer(q, isCorrect) },
                                            onBack = { navController.popBackStack() }
                                        )
                                    }
                                    composable("progress") {
                                        ProgressScreen(
                                            userDisplayName = shownName,
                                            rankTitle = shownRank,
                                            trainingSeconds = trainingSeconds,
                                            myEntry = myEntry,
                                            emergencyScores = emergencyScores,
                                            dailyActivity = dailyActivity,
                                            trainingLogsState = trainingLogsState,
                                            totalPhraseologyDrills = viewModel.phraseologyDrills.size,
                                            onNavigate = { route ->
                                                viewModel.clearPointsMessage()
                                                navController.navigate(route)
                                            },
                                            onBack = { navController.popBackStack() }
                                        )
                                    }
                                    composable("leaderboard") {
                                        LeaderboardScreen(
                                            currentUserId = viewModel.currentUserId,
                                            displayName = shownName,
                                            myEntry = myEntry,
                                            leaderboardState = leaderboardState,
                                            trainingLogsState = trainingLogsState,
                                            isFirebaseConfigured = isFirebaseConfigured,
                                            onSignInWithGoogle = { allowOfflineSession = false },
                                            onUpdateDisplayName = { newName, cb -> viewModel.updateDisplayName(newName, cb) },
                                            onSignOut = {
                                                if (isFirebaseConfigured) {
                                                    signOutFromApp(
                                                        credentialManager = credentialManager,
                                                        scope = scope
                                                    )
                                                } else {
                                                    allowOfflineSession = false
                                                }
                                            },
                                            onBack = { navController.popBackStack() }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
