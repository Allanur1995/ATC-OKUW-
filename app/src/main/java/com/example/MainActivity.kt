package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.ai.configureAppCheck
import com.example.ui.screens.*
import com.example.ui.theme.AtcBackground
import com.example.ui.theme.MyApplicationTheme
import com.example.viewmodel.AtcViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: AtcViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent before UI or Firebase operations
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = AtcBackground
                ) {
                    val navController = rememberNavController()

                    val aircraftList by viewModel.aircraftList.collectAsState()
                    val selectedId by viewModel.selectedAircraftId.collectAsState()
                    val isSimRunning by viewModel.isSimulationRunning.collectAsState()
                    val selectedProtocol by viewModel.selectedProtocol.collectAsState()
                    val phraseologyResult by viewModel.phraseologyValidationResult.collectAsState()
                    val phraseologyAiState by viewModel.phraseologyAiState.collectAsState()
                    val decodedCustomMetar by viewModel.decodedCustomMetar.collectAsState()
                    val emergencyAiState by viewModel.emergencyAiState.collectAsState()
                    val quizScore by viewModel.quizScore.collectAsState()
                    val flightStrips by viewModel.flightStrips.collectAsState()

                    NavHost(navController = navController, startDestination = "dashboard") {
                        composable("dashboard") {
                            DashboardScreen(
                                activeTrafficCount = aircraftList.size,
                                emergencyCount = aircraftList.count { it.isEmergency },
                                quizScore = quizScore,
                                onNavigate = { route -> navController.navigate(route) }
                            )
                        }
                        composable("radar") {
                            RadarScreen(
                                aircraftList = aircraftList,
                                selectedId = selectedId,
                                isSimulationRunning = isSimRunning,
                                onSelectAircraft = { id -> viewModel.selectAircraft(id) },
                                onToggleSimulation = { viewModel.toggleSimulation() },
                                onResetTraffic = { viewModel.resetRadarTraffic() },
                                onUpdateCommand = { h, a, s -> viewModel.updateAircraftCommand(h, a, s) },
                                onToggleEmergency = { id -> viewModel.toggleAircraftEmergency(id) },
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
                                onSelectProtocol = { viewModel.setProtocol(it) },
                                onValidatePhraseology = { drill, input -> viewModel.validatePhraseology(drill, input) },
                                onRequestAiReview = { drill, input -> viewModel.requestAiPhraseologyCheck(drill, input) },
                                onClearValidation = { viewModel.clearPhraseologyValidation() },
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable("metar") {
                            MetarScreen(
                                metarList = viewModel.metarList,
                                decodedCustomMetar = decodedCustomMetar,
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
                                aiState = emergencyAiState,
                                onGenerateScenario = { topic -> viewModel.generateAiEmergency(topic) },
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable("quiz") {
                            QuizScreen(
                                questions = viewModel.quizQuestions,
                                score = quizScore,
                                onCorrectAnswer = { viewModel.incrementQuizScore() },
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }
}
