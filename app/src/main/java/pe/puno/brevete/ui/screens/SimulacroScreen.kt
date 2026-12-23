package pe.puno.brevete.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.OutlinedFlag
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import pe.puno.brevete.data.ExamEngine
import pe.puno.brevete.data.db.ExamAttemptEntity
import pe.puno.brevete.data.db.QuestionProgressEntity
import pe.puno.brevete.data.db.SavedExamSessionEntity
import pe.puno.brevete.ui.ActiveExamState
import pe.puno.brevete.ui.ExamPhase
import pe.puno.brevete.ui.components.AssetSignalImage
import pe.puno.brevete.ui.components.ExamSoundPlayer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SimulacroScreen(
    examState: ActiveExamState,
    savedExam: SavedExamSessionEntity?,
    examHistory: List<ExamAttemptEntity>,
    progressMap: Map<Int, QuestionProgressEntity>,
    onStartOfficial: () -> Unit,
    onStartSmart: () -> Unit,
    onResumeSaved: () -> Unit,
    onDiscardSaved: () -> Unit,
    onSelectOption: (Int) -> Unit,
    onConfirmAnswer: () -> Boolean?,
    onToggleSound: () -> Unit,
    onJumpQuestion: (Int) -> Unit,
    onToggleFlag: () -> Unit,
    onToggleFavorite: (Int) -> Unit,
    onSaveAndPause: () -> Unit,
    onAutoSave: () -> Unit,
    onFinishExam: () -> Unit,
    onDiscardActiveExam: () -> Unit,
    onExitResultsToLobby: () -> Unit
) {
    when (examState.phase) {
        ExamPhase.LOBBY -> ExamLobbyView(
            savedExam = savedExam,
            examHistory = examHistory,
            seenCount = progressMap.values.count { it.timesSeen > 0 },
            onStartOfficial = onStartOfficial,
            onStartSmart = onStartSmart,
            onResumeSaved = onResumeSaved,
            onDiscardSaved = onDiscardSaved
        )
        ExamPhase.IN_PROGRESS -> ExamInProgressView(
            state = examState,
            progressMap = progressMap,
            onSelectOption = onSelectOption,
            onConfirmAnswer = onConfirmAnswer,
            onToggleSound = onToggleSound,
            onJumpQuestion = onJumpQuestion,
            onToggleFlag = onToggleFlag,
            onToggleFavorite = onToggleFavorite,
            onSaveAndPause = onSaveAndPause,
            onAutoSave = onAutoSave,
            onFinishExam = onFinishExam,
            onDiscardExam = onDiscardActiveExam
        )
        ExamPhase.RESULTS -> ExamResultsView(
            state = examState,
            onRetryOfficial = onStartOfficial,
            onBackToLobby = onExitResultsToLobby
        )
    }
}

@Composable
private fun ExamLobbyView(
    savedExam: SavedExamSessionEntity?,
    examHistory: List<ExamAttemptEntity>,
    seenCount: Int,
    onStartOfficial: () -> Unit,
    onStartSmart: () -> Unit,
    onResumeSaved: () -> Unit,
    onDiscardSaved: () -> Unit
) {
    val fmt = remember { SimpleDateFormat("dd MMM HH:mm", Locale.getDefault()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Resume saved exam banner if present
        if (savedExam != null) {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFECFDF5)),
                border = BorderStroke(2.dp, Color(0xFF059669))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.PauseCircle,
                                contentDescription = null,
                                tint = Color(0xFF059669)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Examen guardado en pausa",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF065F46)
                            )
                        }
                        Surface(
                            color = Color(0xFF059669).copy(alpha = 0.14f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = savedExam.mode,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                color = Color(0xFF065F46),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Text(
                        text = "Guardado el ${fmt.format(Date(savedExam.savedAtMillis))} • Pregunta ${savedExam.currentIndex + 1}/40 • Tiempo restante: ${formatTime(savedExam.remainingSec)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF047857)
                    )

                    LinearProgressIndicator(
                        progress = { savedExam.confirmedCount / 40f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = Color(0xFF059669)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Confirmadas: ${savedExam.confirmedCount}/40",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF065F46)
                        )
                        Text(
                            text = "Aciertos hasta ahora: ${savedExam.correctSoFar}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF059669)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onResumeSaved,
                            modifier = Modifier.weight(1.4f),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669)),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Continuar examen", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = onDiscardSaved,
                            modifier = Modifier.weight(0.9f),
                            border = BorderStroke(1.dp, Color(0xFFDC2626)),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Descartar", color = Color(0xFFDC2626), fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "SIMULACRO OFICIAL MTC — A-I",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color(0xFFFCD34D),
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Examen de Conocimientos DRTC Puno",
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "40 preguntas sorteadas del balotario oficial de 200, 40 minutos de reloj y mínimo 35 aciertos. Al confirmar cada respuesta verás en verde la opción correcta con sonido y puedes pausar y guardar tu avance en cualquier momento.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.9f)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    RuleBadge("40 Preguntas", Modifier.weight(1f))
                    RuleBadge("40 Minutos", Modifier.weight(1f))
                    RuleBadge("Mín. 35/40", Modifier.weight(1f))
                }
                Spacer(Modifier.height(4.dp))
                Button(
                    onClick = onStartOfficial,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFF59E0B),
                        contentColor = Color(0xFF1E293B)
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Iniciar Simulacro Oficial (Azar)", fontWeight = FontWeight.Bold)
                }
            }
        }

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.Psychology,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "Simulacro Inteligente (Cobertura 200/200)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    "Arma un examen de 40 preguntas con reloj real, pero priorizando las preguntas que aún no has visto (${200 - seenCount} pendientes) y las que fallaste antes.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FilledTonalButton(
                    onClick = onStartSmart,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Iniciar Simulacro Inteligente (40 preg.)", fontWeight = FontWeight.SemiBold)
                }
            }
        }

        Text(
            text = "Historial reciente de simulacros (${examHistory.size})",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )

        if (examHistory.isEmpty()) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(
                    text = "Aún no has rendido simulacros. ¡Haz tu primer intento de 40 preguntas para medir tu nota base!",
                    modifier = Modifier.padding(16.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            examHistory.take(10).forEach { item ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(
                        1.dp,
                        if (item.passed) Color(0xFF10B981).copy(alpha = 0.4f) else Color(0xFFEF4444).copy(alpha = 0.4f)
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = if (item.passed) "APROBADO" else "DESAPROBADO",
                                    color = if (item.passed) Color(0xFF059669) else Color(0xFFDC2626),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = item.mode,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            }
                            Text(
                                text = "${fmt.format(Date(item.finishedAt))} • Tiempo: ${formatTime(item.durationSec)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "${item.score}/40",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (item.passed) Color(0xFF059669) else Color(0xFFDC2626)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RuleBadge(text: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = Color.White.copy(alpha = 0.14f),
        shape = RoundedCornerShape(10.dp)
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            color = Color.White,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun ExamInProgressView(
    state: ActiveExamState,
    progressMap: Map<Int, QuestionProgressEntity>,
    onSelectOption: (Int) -> Unit,
    onConfirmAnswer: () -> Boolean?,
    onToggleSound: () -> Unit,
    onJumpQuestion: (Int) -> Unit,
    onToggleFlag: () -> Unit,
    onToggleFavorite: (Int) -> Unit,
    onSaveAndPause: () -> Unit,
    onAutoSave: () -> Unit,
    onFinishExam: () -> Unit,
    onDiscardExam: () -> Unit
) {
    val sq = state.questions.getOrNull(state.currentIndex) ?: return
    val selected = state.answers[state.currentIndex]
    val isConfirmed = state.currentIndex in state.confirmedIndices
    val isFlagged = state.currentIndex in state.flaggedIndices
    val isFav = progressMap[sq.question.id]?.isFavorite == true

    var showGridSheet by remember { mutableStateOf(false) }
    var showSubmitConfirm by remember { mutableStateOf(false) }
    var showExitOptions by remember { mutableStateOf(false) }

    // Sound player for immediate audio feedback on answer confirmation
    val soundPlayer = remember { ExamSoundPlayer() }
    DisposableEffect(Unit) {
        onDispose { soundPlayer.release() }
    }

    // Auto-save exam whenever the app goes to background (e.g., incoming call or interruption)
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                onAutoSave()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val timerColor = when {
        state.remainingSec <= 300 -> Color(0xFFDC2626)
        state.remainingSec <= 600 -> Color(0xFFD97706)
        else -> MaterialTheme.colorScheme.primary
    }

    val confirmedCorrectCount = remember(state.confirmedIndices, state.answers, state.questions) {
        state.confirmedIndices.count { idx ->
            val qItem = state.questions.getOrNull(idx)
            qItem != null && state.answers[idx] == qItem.displayedCorrectIndex
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Top Exam Bar
        Surface(
            tonalElevation = 2.dp,
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { showExitOptions = true }) {
                            Icon(Icons.Default.Close, contentDescription = "Opciones de salida")
                        }
                        Surface(
                            color = timerColor.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Default.Timer,
                                    contentDescription = null,
                                    tint = timerColor,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = formatTime(state.remainingSec),
                                    color = timerColor,
                                    fontWeight = FontWeight.ExtraBold,
                                    style = MaterialTheme.typography.titleSmall
                                )
                            }
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onSaveAndPause) {
                            Icon(
                                Icons.Default.Save,
                                contentDescription = "Guardar y pausar examen",
                                tint = Color(0xFF059669)
                            )
                        }
                        IconButton(onClick = onToggleSound) {
                            Icon(
                                imageVector = if (state.soundEnabled) Icons.AutoMirrored.Filled.VolumeUp
                                else Icons.AutoMirrored.Filled.VolumeOff,
                                contentDescription = "Sonido de respuesta",
                                tint = if (state.soundEnabled) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = onToggleFlag) {
                            Icon(
                                imageVector = if (isFlagged) Icons.Default.Flag else Icons.Default.OutlinedFlag,
                                contentDescription = "Marcar duda",
                                tint = if (isFlagged) Color(0xFFD97706) else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { onToggleFavorite(sq.question.id) }) {
                            Icon(
                                imageVector = if (isFav) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                contentDescription = "Favorita",
                                tint = if (isFav) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { showGridSheet = true }) {
                            Icon(Icons.Default.GridView, contentDescription = "Mapa 1..40")
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Preg. ${state.currentIndex + 1}/${state.questions.size} (#${sq.question.id})",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Enviadas: ${state.confirmedIndices.size}/40 • Aciertos: $confirmedCorrectCount",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFF059669),
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(Modifier.height(4.dp))
                LinearProgressIndicator(
                    progress = { (state.currentIndex + 1f) / state.questions.size.coerceAtLeast(1) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp)
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                )
            }
        }

        // Question & Options Body
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                color = Color(sq.question.topic.colorHex).copy(alpha = 0.12f),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = sq.question.topic.label,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    color = Color(sq.question.topic.colorHex),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            Text(
                text = sq.question.statement,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )

            if (sq.question.image.isNotBlank()) {
                AssetSignalImage(
                    imageName = sq.question.image,
                    signalCode = sq.question.signalCode
                )
            }

            sq.displayedOptions.forEachIndexed { idx, optText ->
                val isSelected = selected == idx
                val isCorrectOption = idx == sq.displayedCorrectIndex
                val letter = ('A' + idx).toString()

                val containerColor = when {
                    isConfirmed && isCorrectOption -> Color(0xFFD1FAE5)
                    isConfirmed && isSelected && !isCorrectOption -> Color(0xFFFEE2E2)
                    isSelected -> MaterialTheme.colorScheme.primaryContainer
                    else -> MaterialTheme.colorScheme.surface
                }
                val borderColor = when {
                    isConfirmed && isCorrectOption -> Color(0xFF059669)
                    isConfirmed && isSelected && !isCorrectOption -> Color(0xFFDC2626)
                    isSelected -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.surfaceVariant
                }
                val badgeBg = when {
                    isConfirmed && isCorrectOption -> Color(0xFF059669)
                    isConfirmed && isSelected && !isCorrectOption -> Color(0xFFDC2626)
                    isSelected -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.surfaceVariant
                }
                val textColor = when {
                    isConfirmed && (isCorrectOption || isSelected) -> Color(0xFF0F172A)
                    else -> MaterialTheme.colorScheme.onSurface
                }

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = !isConfirmed) { onSelectOption(idx) },
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = containerColor),
                    border = BorderStroke(
                        width = if (isSelected || (isConfirmed && isCorrectOption)) 2.dp else 1.dp,
                        color = borderColor
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .background(badgeBg, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            when {
                                isConfirmed && isCorrectOption -> Icon(
                                    Icons.Default.Check,
                                    contentDescription = "Correcta",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                                isConfirmed && isSelected && !isCorrectOption -> Icon(
                                    Icons.Default.Close,
                                    contentDescription = "Incorrecta",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                                else -> Text(
                                    text = letter,
                                    color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = optText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = textColor,
                                fontWeight = if (isConfirmed && isCorrectOption) FontWeight.Bold else FontWeight.Normal
                            )
                            if (isConfirmed && isCorrectOption) {
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = "✓ Respuesta correcta oficial",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF059669),
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }
            }

            // Immediate Feedback Explanation Card once confirmed
            if (isConfirmed) {
                val answeredRight = selected == sq.displayedCorrectIndex
                val correctLetter = ('A' + sq.displayedCorrectIndex).toString()
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = if (answeredRight) Color(0xFFECFDF5) else Color(0xFFFEF2F2)
                    ),
                    border = BorderStroke(
                        1.dp,
                        if (answeredRight) Color(0xFF059669) else Color(0xFFDC2626)
                    ),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (answeredRight) Icons.Default.CheckCircle else Icons.Default.Cancel,
                                contentDescription = null,
                                tint = if (answeredRight) Color(0xFF059669) else Color(0xFFDC2626),
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (answeredRight) "¡Correcto!"
                                else "Incorrecto — La respuesta correcta es la letra $correctLetter",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (answeredRight) Color(0xFF065F46) else Color(0xFF991B1B)
                            )
                        }
                        Text(
                            text = sq.question.explanation,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF1E293B)
                        )
                        if (sq.question.tip.isNotBlank()) {
                            Text(
                                text = "💡 Tip: ${sq.question.tip}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }

        // Bottom Controls
        Surface(tonalElevation = 4.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { onJumpQuestion(state.currentIndex - 1) },
                    enabled = state.currentIndex > 0,
                    modifier = Modifier.weight(0.85f)
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("Anterior")
                }

                if (!isConfirmed) {
                    Button(
                        onClick = {
                            val result = onConfirmAnswer()
                            if (result != null && state.soundEnabled) {
                                if (result) soundPlayer.playCorrect() else soundPlayer.playIncorrect()
                            }
                        },
                        enabled = selected != null,
                        modifier = Modifier.weight(1.35f),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Enviar respuesta", fontWeight = FontWeight.Bold)
                    }
                } else if (state.currentIndex < state.questions.lastIndex) {
                    Button(
                        onClick = { onJumpQuestion(state.currentIndex + 1) },
                        modifier = Modifier.weight(1.35f)
                    ) {
                        Text("Siguiente", fontWeight = FontWeight.Bold)
                        Spacer(Modifier.width(4.dp))
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
                    }
                } else {
                    Button(
                        onClick = { showSubmitConfirm = true },
                        modifier = Modifier.weight(1.35f),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669))
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Finalizar examen", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    if (showGridSheet) {
        ModalBottomSheet(onDismissRequest = { showGridSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Navegador de Examen (1–40)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    TextButton(onClick = {
                        showGridSheet = false
                        showSubmitConfirm = true
                    }) {
                        Text("Entregar examen", fontWeight = FontWeight.Bold)
                    }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    state.questions.indices.forEach { i ->
                        val qItem = state.questions[i]
                        val confirmed = i in state.confirmedIndices
                        val answered = state.answers.containsKey(i)
                        val isRight = confirmed && state.answers[i] == qItem.displayedCorrectIndex
                        val flagged = i in state.flaggedIndices
                        val bg = when {
                            i == state.currentIndex -> MaterialTheme.colorScheme.primary
                            confirmed && isRight -> Color(0xFF059669)
                            confirmed && !isRight -> Color(0xFFDC2626)
                            flagged -> Color(0xFFF59E0B)
                            answered -> Color(0xFF3B82F6)
                            else -> MaterialTheme.colorScheme.surfaceVariant
                        }
                        val fg = if (i == state.currentIndex || confirmed || answered || flagged) Color.White
                        else MaterialTheme.colorScheme.onSurface
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(bg)
                                .clickable {
                                    onJumpQuestion(i)
                                    showGridSheet = false
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text("${i + 1}", color = fg, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (showSubmitConfirm) {
        val unanswered = state.questions.size - state.answers.size
        AlertDialog(
            onDismissRequest = { showSubmitConfirm = false },
            title = { Text("¿Entregar simulacro MTC?") },
            text = {
                Text(
                    if (unanswered > 0)
                        "Aún tienes $unanswered pregunta(s) sin responder (se contarán como incorrectas). ¿Deseas finalizar y calificar ahora?"
                    else
                        "Has respondido las 40 preguntas. ¿Deseas finalizar y ver tu calificación oficial?"
                )
            },
            confirmButton = {
                Button(onClick = {
                    showSubmitConfirm = false
                    onFinishExam()
                }) { Text("Calificar ahora") }
            },
            dismissButton = {
                TextButton(onClick = { showSubmitConfirm = false }) { Text("Seguir revisando") }
            }
        )
    }

    if (showExitOptions) {
        AlertDialog(
            onDismissRequest = { showExitOptions = false },
            title = { Text("¿Pausar o salir del examen?") },
            text = {
                Text("Puedes guardar tu avance y el reloj actual (${formatTime(state.remainingSec)}) para retomarlo más tarde exactamente donde te quedaste.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showExitOptions = false
                        onSaveAndPause()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669))
                ) {
                    Text("Guardar y pausar", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = {
                        showExitOptions = false
                        onDiscardExam()
                    }) {
                        Text("Descartar", color = MaterialTheme.colorScheme.error)
                    }
                    TextButton(onClick = { showExitOptions = false }) {
                        Text("Seguir")
                    }
                }
            }
        )
    }
}

@Composable
private fun ExamResultsView(
    state: ActiveExamState,
    onRetryOfficial: () -> Unit,
    onBackToLobby: () -> Unit
) {
    var filterErrorsOnly by remember { mutableStateOf(state.score < 40) }
    val bannerColor = if (state.passed) Color(0xFF059669) else Color(0xFFDC2626)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = bannerColor),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = if (state.passed) "¡SIMULACRO APROBADO!" else "SIMULACRO DESAPROBADO",
                    color = Color.White,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "${state.score} / 40",
                    color = Color.White,
                    style = MaterialTheme.typography.displayMedium,
                    fontWeight = FontWeight.Black
                )
                Text(
                    text = if (state.passed)
                        "Superaste el mínimo oficial de 35 aciertos • Tiempo: ${formatTime(state.usedSec)}"
                    else
                        "Te faltaron ${ExamEngine.MIN_PASSING_SCORE - state.score} acierto(s) para llegar a 35/40 • Tiempo: ${formatTime(state.usedSec)}",
                    color = Color.White.copy(alpha = 0.92f),
                    style = MaterialTheme.typography.bodyMedium
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onBackToLobby,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                        border = BorderStroke(1.dp, Color.White)
                    ) {
                        Text("Volver")
                    }
                    Button(
                        onClick = onRetryOfficial,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = bannerColor
                        )
                    ) {
                        Text("Nuevo Simulacro", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Filter toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Revisión con explicaciones",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            TextButton(onClick = { filterErrorsOnly = !filterErrorsOnly }) {
                Text(if (filterErrorsOnly) "Ver las 40 preguntas" else "Solo mis errores (${40 - state.score})")
            }
        }

        state.questions.forEachIndexed { idx, sq ->
            val sel = state.answers[idx] ?: -1
            val isCorrect = sel == sq.displayedCorrectIndex
            if (filterErrorsOnly && isCorrect) return@forEachIndexed

            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(
                    1.dp,
                    if (isCorrect) Color(0xFF10B981).copy(alpha = 0.5f) else Color(0xFFEF4444).copy(alpha = 0.6f)
                )
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Preg. ${idx + 1} (Balotario #${sq.question.id}) • ${sq.question.topic.shortLabel}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isCorrect) Color(0xFF059669) else Color(0xFFDC2626)
                        )
                        Text(
                            text = if (isCorrect) "✓ Correcta" else if (sel == -1) "Sin responder" else "✗ Incorrecta",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isCorrect) Color(0xFF059669) else Color(0xFFDC2626)
                        )
                    }
                    Text(sq.question.statement, fontWeight = FontWeight.SemiBold)
                    if (sq.question.image.isNotBlank()) {
                        AssetSignalImage(sq.question.image, sq.question.signalCode, maxHeight = 130.dp)
                    }
                    if (!isCorrect && sel in 0..3) {
                        Text(
                            text = "Tu respuesta: ${sq.displayedOptions[sel]}",
                            color = Color(0xFFDC2626),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Text(
                        text = "Respuesta oficial: ${sq.displayedOptions[sq.displayedCorrectIndex]}",
                        color = Color(0xFF059669),
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = sq.question.explanation,
                                style = MaterialTheme.typography.bodySmall
                            )
                            if (sq.question.tip.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "💡 Tip: ${sq.question.tip}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

fun formatTime(totalSec: Int): String {
    val m = totalSec / 60
    val s = totalSec % 60
    return "%02d:%02d".format(m, s)
}
