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
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.OutlinedFlag
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Psychology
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
import pe.puno.brevete.data.ExamEngine
import pe.puno.brevete.data.db.ExamAttemptEntity
import pe.puno.brevete.data.db.QuestionProgressEntity
import pe.puno.brevete.ui.ActiveExamState
import pe.puno.brevete.ui.ExamPhase
import pe.puno.brevete.ui.components.AssetSignalImage
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SimulacroScreen(
    examState: ActiveExamState,
    examHistory: List<ExamAttemptEntity>,
    progressMap: Map<Int, QuestionProgressEntity>,
    onStartOfficial: () -> Unit,
    onStartSmart: () -> Unit,
    onSelectOption: (Int) -> Unit,
    onJumpQuestion: (Int) -> Unit,
    onToggleFlag: () -> Unit,
    onToggleFavorite: (Int) -> Unit,
    onFinishExam: () -> Unit,
    onExitToLobby: () -> Unit
) {
    when (examState.phase) {
        ExamPhase.LOBBY -> ExamLobbyView(
            examHistory = examHistory,
            seenCount = progressMap.values.count { it.timesSeen > 0 },
            onStartOfficial = onStartOfficial,
            onStartSmart = onStartSmart
        )
        ExamPhase.IN_PROGRESS -> ExamInProgressView(
            state = examState,
            progressMap = progressMap,
            onSelectOption = onSelectOption,
            onJumpQuestion = onJumpQuestion,
            onToggleFlag = onToggleFlag,
            onToggleFavorite = onToggleFavorite,
            onFinishExam = onFinishExam,
            onCancelExam = onExitToLobby
        )
        ExamPhase.RESULTS -> ExamResultsView(
            state = examState,
            onRetryOfficial = onStartOfficial,
            onBackToLobby = onExitToLobby
        )
    }
}

@Composable
private fun ExamLobbyView(
    examHistory: List<ExamAttemptEntity>,
    seenCount: Int,
    onStartOfficial: () -> Unit,
    onStartSmart: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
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
                    text = "Réplica exacta del examen real: 40 preguntas sorteadas del balotario oficial de 200 preguntas, 40 minutos de tiempo máximo y mínimo 35 respuestas correctas para aprobar.",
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
            val fmt = remember { SimpleDateFormat("dd MMM HH:mm", Locale.getDefault()) }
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
    onJumpQuestion: (Int) -> Unit,
    onToggleFlag: () -> Unit,
    onToggleFavorite: (Int) -> Unit,
    onFinishExam: () -> Unit,
    onCancelExam: () -> Unit
) {
    val sq = state.questions.getOrNull(state.currentIndex) ?: return
    val selected = state.answers[state.currentIndex]
    val isFlagged = state.currentIndex in state.flaggedIndices
    val isFav = progressMap[sq.question.id]?.isFavorite == true

    var showGridSheet by remember { mutableStateOf(false) }
    var showSubmitConfirm by remember { mutableStateOf(false) }
    var showAbortConfirm by remember { mutableStateOf(false) }

    val timerColor = when {
        state.remainingSec <= 300 -> Color(0xFFDC2626)
        state.remainingSec <= 600 -> Color(0xFFD97706)
        else -> MaterialTheme.colorScheme.primary
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Top Exam Bar
        Surface(
            tonalElevation = 2.dp,
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(onClick = { showAbortConfirm = true }) {
                        Icon(Icons.Default.Close, contentDescription = "Salir")
                    }
                    Surface(
                        color = timerColor.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.Timer,
                                contentDescription = null,
                                tint = timerColor,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = formatTime(state.remainingSec),
                                color = timerColor,
                                fontWeight = FontWeight.ExtraBold,
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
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
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Pregunta ${state.currentIndex + 1} de ${state.questions.size} (Oficial #${sq.question.id})",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Respondidas: ${state.answers.size}/40",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(4.dp))
                LinearProgressIndicator(
                    progress = { (state.currentIndex + 1f) / state.questions.size.coerceAtLeast(1) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                )
            }
        }

        // Body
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
                val letter = ('A' + idx).toString()
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectOption(idx) },
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surface
                    ),
                    border = BorderStroke(
                        width = if (isSelected) 2.dp else 1.dp,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .background(
                                    if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                    CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = letter,
                                color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = optText,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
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
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("Anterior")
                }

                if (state.currentIndex < state.questions.lastIndex) {
                    Button(
                        onClick = { onJumpQuestion(state.currentIndex + 1) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Siguiente")
                        Spacer(Modifier.width(4.dp))
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
                    }
                } else {
                    Button(
                        onClick = { showSubmitConfirm = true },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669))
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Entregar", fontWeight = FontWeight.Bold)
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
                        val answered = state.answers.containsKey(i)
                        val flagged = i in state.flaggedIndices
                        val bg = when {
                            i == state.currentIndex -> MaterialTheme.colorScheme.primary
                            flagged -> Color(0xFFF59E0B)
                            answered -> Color(0xFF10B981)
                            else -> MaterialTheme.colorScheme.surfaceVariant
                        }
                        val fg = if (i == state.currentIndex || answered || flagged) Color.White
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

    if (showAbortConfirm) {
        AlertDialog(
            onDismissRequest = { showAbortConfirm = false },
            title = { Text("¿Salir del simulacro?") },
            text = { Text("Si sales ahora, este intento en curso no se guardará en tu historial.") },
            confirmButton = {
                TextButton(onClick = {
                    showAbortConfirm = false
                    onCancelExam()
                }) { Text("Salir", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showAbortConfirm = false }) { Text("Continuar examen") }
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
