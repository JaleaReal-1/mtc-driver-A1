package pe.puno.brevete.ui.screens

import android.speech.tts.TextToSpeech
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import pe.puno.brevete.data.db.QuestionProgressEntity
import pe.puno.brevete.data.model.StudyFilter
import pe.puno.brevete.data.model.Topic
import pe.puno.brevete.data.model.TopicStat
import pe.puno.brevete.ui.ActiveStudyState
import pe.puno.brevete.ui.StudyPhase
import pe.puno.brevete.ui.components.AssetSignalImage
import java.util.Locale

@Composable
fun StudyScreen(
    studyState: ActiveStudyState,
    topicStats: List<TopicStat>,
    progressMap: Map<Int, QuestionProgressEntity>,
    failedCount: Int,
    favoriteCount: Int,
    trapCount: Int,
    onStartStudy: (StudyFilter, Topic?) -> Unit,
    onStartFlashcards: () -> Unit,
    onAnswerQuestion: (Int) -> Unit,
    onNextQuestion: () -> Unit,
    onPrevQuestion: () -> Unit,
    onFlipFlashcard: () -> Unit,
    onMoveFlashcard: (Int) -> Unit,
    onToggleFavorite: (Int) -> Unit,
    onExitToHub: () -> Unit
) {
    when (studyState.phase) {
        StudyPhase.HUB -> StudyHubView(
            topicStats = topicStats,
            seenTotal = progressMap.values.count { it.timesSeen > 0 },
            failedCount = failedCount,
            favoriteCount = favoriteCount,
            trapCount = trapCount,
            onStartStudy = onStartStudy,
            onStartFlashcards = onStartFlashcards
        )
        StudyPhase.PRACTICE -> StudyPracticeView(
            state = studyState,
            progressMap = progressMap,
            onAnswer = onAnswerQuestion,
            onNext = onNextQuestion,
            onPrev = onPrevQuestion,
            onToggleFavorite = onToggleFavorite,
            onExit = onExitToHub
        )
        StudyPhase.FLASHCARDS -> SignalFlashcardsView(
            state = studyState,
            onFlip = onFlipFlashcard,
            onMove = onMoveFlashcard,
            onExit = onExitToHub
        )
    }
}

@Composable
private fun StudyHubView(
    topicStats: List<TopicStat>,
    seenTotal: Int,
    failedCount: Int,
    favoriteCount: Int,
    trapCount: Int,
    onStartStudy: (StudyFilter, Topic?) -> Unit,
    onStartFlashcards: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Entrenamiento del Balotario A-I (200 Preguntas)",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "Estudia con respuesta y explicación normativa inmediata. Incluye modo audio (voz), tarjetas de señales y filtro de preguntas trampa.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        // Smart quick modes grid
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            QuickDeckCard(
                title = "Las 200 en orden",
                subtitle = "Vistas: $seenTotal / 200",
                accent = MaterialTheme.colorScheme.primary,
                onClick = { onStartStudy(StudyFilter.ALL_200, null) },
                modifier = Modifier.weight(1f)
            )
            QuickDeckCard(
                title = "Flashcards Señales",
                subtitle = "Códigos R-, P-, I-",
                accent = Color(0xFFDC2626),
                onClick = onStartFlashcards,
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            QuickDeckCard(
                title = "Solo mis errores",
                subtitle = if (failedCount > 0) "$failedCount por reforzar" else "0 pendientes",
                accent = Color(0xFFD97706),
                enabled = failedCount > 0,
                onClick = { onStartStudy(StudyFilter.FAILED_ONLY, null) },
                modifier = Modifier.weight(1f)
            )
            QuickDeckCard(
                title = "Preguntas Trampa",
                subtitle = "$trapCount preguntas clave",
                accent = Color(0xFF7C3AED),
                onClick = { onStartStudy(StudyFilter.TRAPS_ONLY, null) },
                modifier = Modifier.weight(1f)
            )
        }

        if (favoriteCount > 0) {
            FilledTonalButton(
                onClick = { onStartStudy(StudyFilter.FAVORITES, null) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.Bookmark, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Repasar mis Favoritas ($favoriteCount)", fontWeight = FontWeight.SemiBold)
            }
        }

        Spacer(Modifier.height(4.dp))
        Text(
            text = "Práctica por Bloques Oficiales (9 Temas)",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )

        topicStats.forEach { stat ->
            val accent = Color(stat.topic.colorHex)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onStartStudy(StudyFilter.BY_TOPIC, stat.topic) },
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .background(accent, CircleShape)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = stat.topic.label,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "${stat.totalQuestions} preg.",
                            style = MaterialTheme.typography.labelLarge,
                            color = accent,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    LinearProgressIndicator(
                        progress = { stat.masteredQuestions.toFloat() / stat.totalQuestions.coerceAtLeast(1) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = accent
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Vistas: ${stat.seenQuestions}/${stat.totalQuestions} • Dominadas: ${stat.masteredQuestions}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (stat.seenQuestions > 0) {
                            Text(
                                text = "Precisión: ${stat.accuracyPercent}%",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (stat.accuracyPercent >= 85) Color(0xFF059669) else Color(0xFFD97706)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickDeckCard(
    title: String,
    subtitle: String,
    accent: Color,
    enabled: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.clickable(enabled = enabled) { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (enabled) accent.copy(alpha = 0.1f) else MaterialTheme.colorScheme.surfaceVariant
        ),
        border = BorderStroke(1.dp, if (enabled) accent.copy(alpha = 0.35f) else Color.Transparent)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = if (enabled) accent else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun StudyPracticeView(
    state: ActiveStudyState,
    progressMap: Map<Int, QuestionProgressEntity>,
    onAnswer: (Int) -> Unit,
    onNext: () -> Unit,
    onPrev: () -> Unit,
    onToggleFavorite: (Int) -> Unit,
    onExit: () -> Unit
) {
    val sq = state.deck.getOrNull(state.currentIndex) ?: return
    val chosen = state.selectedDisplayedOption
    val answered = chosen != null
    val isFav = progressMap[sq.question.id]?.isFavorite == true

    // Optional Android Text-To-Speech for hands-free studying
    val context = LocalContext.current
    var ttsReady by remember { mutableStateOf(false) }
    val tts = remember {
        var instance: TextToSpeech? = null
        instance = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                instance?.language = Locale("es", "PE")
                ttsReady = true
            }
        }
        instance
    }
    DisposableEffect(Unit) {
        onDispose {
            tts.stop()
            tts.shutdown()
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(tonalElevation = 2.dp) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(onClick = onExit) {
                        Icon(Icons.Default.Close, contentDescription = "Volver")
                    }
                    Text(
                        text = state.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    if (ttsReady) {
                        IconButton(onClick = {
                            val textToRead = buildString {
                                append("Pregunta ${sq.question.id}. ")
                                append(sq.question.statement)
                                if (answered) {
                                    append(". Respuesta correcta: ")
                                    append(sq.displayedOptions[sq.displayedCorrectIndex])
                                    append(". Explicación: ")
                                    append(sq.question.explanation)
                                }
                            }
                            tts.speak(textToRead, TextToSpeech.QUEUE_FLUSH, null, "q_${sq.question.id}")
                        }) {
                            Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Escuchar audio")
                        }
                    }
                    IconButton(onClick = { onToggleFavorite(sq.question.id) }) {
                        Icon(
                            imageVector = if (isFav) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                            contentDescription = "Favorita",
                            tint = if (isFav) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Tarjeta ${state.currentIndex + 1} de ${state.deck.size} (Oficial #${sq.question.id})",
                        style = MaterialTheme.typography.labelMedium
                    )
                    Text(
                        text = "Aciertos sesión: ${state.sessionCorrect}/${state.sessionAnswered}",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFF059669),
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(Modifier.height(4.dp))
                LinearProgressIndicator(
                    progress = { (state.currentIndex + 1f) / state.deck.size.coerceAtLeast(1) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                if (sq.question.isTrap) {
                    Surface(
                        color = Color(0xFFFEF3C7),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.WarningAmber,
                                contentDescription = null,
                                tint = Color(0xFFB45309),
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "Pregunta Trampa",
                                color = Color(0xFFB45309),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            Text(
                text = sq.question.statement,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )

            if (sq.question.image.isNotBlank()) {
                AssetSignalImage(sq.question.image, sq.question.signalCode)
            }

            sq.displayedOptions.forEachIndexed { idx, optText ->
                val isCorrectOpt = idx == sq.displayedCorrectIndex
                val isChosenOpt = chosen == idx
                val containerColor = when {
                    !answered -> MaterialTheme.colorScheme.surface
                    isCorrectOpt -> Color(0xFFD1FAE5)
                    isChosenOpt -> Color(0xFFFEE2E2)
                    else -> MaterialTheme.colorScheme.surface
                }
                val borderColor = when {
                    !answered -> MaterialTheme.colorScheme.surfaceVariant
                    isCorrectOpt -> Color(0xFF059669)
                    isChosenOpt -> Color(0xFFDC2626)
                    else -> MaterialTheme.colorScheme.surfaceVariant
                }

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = !answered) { onAnswer(idx) },
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = containerColor),
                    border = BorderStroke(if (answered && (isCorrectOpt || isChosenOpt)) 2.dp else 1.dp, borderColor)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .background(
                                    when {
                                        !answered -> MaterialTheme.colorScheme.surfaceVariant
                                        isCorrectOpt -> Color(0xFF059669)
                                        isChosenOpt -> Color(0xFFDC2626)
                                        else -> MaterialTheme.colorScheme.surfaceVariant
                                    },
                                    CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = ('A' + idx).toString(),
                                color = if (answered && (isCorrectOpt || isChosenOpt)) Color.White
                                else MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = optText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (answered && (isCorrectOpt || isChosenOpt)) Color(0xFF0F172A)
                            else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            if (answered) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (chosen == sq.displayedCorrectIndex) "¡Correcto! Explicación normativa:"
                            else "Explicación normativa (Reglamento Nacional de Tránsito):",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = sq.question.explanation,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        if (sq.question.tip.isNotBlank()) {
                            Text(
                                text = "💡 Truco para recordar: ${sq.question.tip}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }

        Surface(tonalElevation = 4.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onPrev,
                    enabled = state.currentIndex > 0,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("Anterior")
                }
                Button(
                    onClick = onNext,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (state.currentIndex == state.deck.lastIndex) "Finalizar" else "Siguiente")
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
                }
            }
        }
    }
}

@Composable
private fun SignalFlashcardsView(
    state: ActiveStudyState,
    onFlip: () -> Unit,
    onMove: (Int) -> Unit,
    onExit: () -> Unit
) {
    val q = state.flashcards.getOrNull(state.flashcardIndex) ?: return

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onExit) {
                Icon(Icons.Default.Close, contentDescription = "Salir")
            }
            Text(
                text = "Señal ${state.flashcardIndex + 1} de ${state.flashcards.size}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Icon(Icons.Default.Style, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        }

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(vertical = 12.dp)
                .clickable { onFlip() },
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                if (q.signalCode.isNotBlank()) {
                    Surface(
                        color = Color(0xFFFEE2E2),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = "Código MTC: ${q.signalCode}",
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            color = Color(0xFFB91C1C),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                }
                if (q.image.isNotBlank()) {
                    AssetSignalImage(q.image, q.signalCode, maxHeight = 200.dp)
                    Spacer(Modifier.height(16.dp))
                }
                if (!state.flashcardFlipped) {
                    Text(
                        text = q.statement,
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.Center,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(16.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Flip, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Toca la tarjeta para revelar el significado",
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                } else {
                    Text(
                        text = q.options[q.correctIndex],
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color(0xFF059669),
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = q.explanation,
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (q.tip.isNotBlank()) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "💡 ${q.tip}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = { onMove(-1) },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                Spacer(Modifier.width(4.dp))
                Text("Anterior")
            }
            FilledTonalButton(
                onClick = onFlip,
                modifier = Modifier.weight(1f)
            ) {
                Text(if (state.flashcardFlipped) "Ocultar" else "Voltear")
            }
            Button(
                onClick = { onMove(1) },
                modifier = Modifier.weight(1f)
            ) {
                Text("Siguiente")
                Spacer(Modifier.width(4.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
            }
        }
    }
}
