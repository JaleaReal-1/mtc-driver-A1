package pe.puno.brevete

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.viewmodel.compose.viewModel
import pe.puno.brevete.data.model.StudyFilter
import pe.puno.brevete.ui.BreveteViewModel
import pe.puno.brevete.ui.ExamPhase
import pe.puno.brevete.ui.StudyPhase
import pe.puno.brevete.ui.screens.DashboardScreen
import pe.puno.brevete.ui.screens.PatallaniScreen
import pe.puno.brevete.ui.screens.PunoTramiteScreen
import pe.puno.brevete.ui.screens.SimulacroScreen
import pe.puno.brevete.ui.screens.StudyScreen
import pe.puno.brevete.ui.theme.BrevetePunoTheme

private data class BottomTab(
    val label: String,
    val icon: ImageVector
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as BrevetePunoApp
        setContent {
            BrevetePunoTheme {
                val vm: BreveteViewModel = viewModel(factory = BreveteViewModel.Factory(app.repository))
                BreveteRootApp(vm)
            }
        }
    }
}

@Composable
private fun BreveteRootApp(vm: BreveteViewModel) {
    val dash by vm.dashboardState.collectAsState()
    val savedExam by vm.savedExamSession.collectAsState()
    val exam by vm.examState.collectAsState()
    val study by vm.studyState.collectAsState()

    var currentTab by rememberSaveable { mutableIntStateOf(0) }

    val tabs = listOf(
        BottomTab("Progreso", Icons.Default.Dashboard),
        BottomTab("Simulacro", Icons.AutoMirrored.Filled.Assignment),
        BottomTab("Estudio", Icons.AutoMirrored.Filled.MenuBook),
        BottomTab("Patallani", Icons.Default.DirectionsCar),
        BottomTab("Puno A-I", Icons.Default.Checklist)
    )

    // Hide bottom bar while actively taking a 40-min exam or active study session to maximize focus
    val hideBottomBar =
        (currentTab == 1 && exam.phase == ExamPhase.IN_PROGRESS) ||
            (currentTab == 2 && study.phase != StudyPhase.HUB)

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            if (!hideBottomBar) {
                NavigationBar {
                    tabs.forEachIndexed { idx, tab ->
                        NavigationBarItem(
                            selected = currentTab == idx,
                            onClick = { currentTab = idx },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (currentTab) {
                0 -> DashboardScreen(
                    state = dash,
                    onGoSimulacro = { currentTab = 1 },
                    onQuickPractice15 = {
                        vm.startStudySession(StudyFilter.QUICK_15)
                        currentTab = 2
                    },
                    onStudyTopic = { topic ->
                        vm.startStudySession(StudyFilter.BY_TOPIC, topic)
                        currentTab = 2
                    },
                    onStudyFailed = {
                        vm.startStudySession(StudyFilter.FAILED_ONLY)
                        currentTab = 2
                    },
                    onGoPatallani = { currentTab = 3 }
                )
                1 -> SimulacroScreen(
                    examState = exam,
                    savedExam = savedExam,
                    examHistory = dash.exams,
                    progressMap = dash.progressMap,
                    onStartOfficial = { vm.startExam(smartCoverage = false) },
                    onStartSmart = { vm.startExam(smartCoverage = true) },
                    onResumeSaved = vm::resumeSavedExam,
                    onDiscardSaved = vm::discardSavedExam,
                    onSelectOption = vm::selectExamOption,
                    onConfirmAnswer = vm::confirmCurrentExamAnswer,
                    onToggleSound = vm::toggleExamSound,
                    onJumpQuestion = vm::jumpToExamQuestion,
                    onToggleFlag = vm::toggleExamFlag,
                    onToggleFavorite = vm::toggleFavorite,
                    onSaveAndPause = vm::saveAndPauseExam,
                    onAutoSave = vm::autoSaveExamIfRunning,
                    onFinishExam = vm::finishExam,
                    onDiscardActiveExam = { vm.closeExamToLobby(discardSaved = true) },
                    onExitResultsToLobby = { vm.closeExamToLobby(discardSaved = false) }
                )
                2 -> StudyScreen(
                    studyState = study,
                    topicStats = dash.topicStats,
                    progressMap = dash.progressMap,
                    failedCount = dash.readiness.failedCount,
                    favoriteCount = dash.favoriteCount,
                    trapCount = dash.trapCount,
                    onStartStudy = vm::startStudySession,
                    onStartFlashcards = vm::startSignalFlashcards,
                    onAnswerQuestion = vm::answerStudyQuestion,
                    onNextQuestion = vm::nextStudyQuestion,
                    onPrevQuestion = vm::prevStudyQuestion,
                    onFlipFlashcard = vm::flipFlashcard,
                    onMoveFlashcard = vm::moveFlashcard,
                    onToggleFavorite = vm::toggleFavorite,
                    onExitToHub = vm::exitStudyToHub
                )
                3 -> PatallaniScreen(
                    circuitHistory = dash.circuits,
                    onSaveCircuitAttempt = vm::savePatallaniAttempt
                )
                4 -> PunoTramiteScreen(
                    steps = dash.checklist,
                    onToggleStep = vm::toggleChecklist,
                    onResetStats = vm::resetAllProgress
                )
            }
        }
    }
}
