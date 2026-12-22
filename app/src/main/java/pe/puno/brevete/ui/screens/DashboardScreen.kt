package pe.puno.brevete.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import pe.puno.brevete.data.ExamEngine
import pe.puno.brevete.data.db.ExamAttemptEntity
import pe.puno.brevete.data.model.Topic
import pe.puno.brevete.ui.DashboardUiState

@Composable
fun DashboardScreen(
    state: DashboardUiState,
    onGoSimulacro: () -> Unit,
    onQuickPractice15: () -> Unit,
    onStudyTopic: (Topic) -> Unit,
    onStudyFailed: () -> Unit,
    onGoPatallani: () -> Unit
) {
    val r = state.readiness

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Hero Header Card: Readiness Index
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    ReadinessRing(percent = r.readinessPercent)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "LICENCIA A-I • DRTC PUNO",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFFFCD34D),
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = r.verdictTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = r.verdictAdvice,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.88f)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onGoSimulacro,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFF59E0B),
                            contentColor = Color(0xFF0F172A)
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Simulacro 40", fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = onGoPatallani,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White.copy(alpha = 0.16f),
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.DirectionsCar, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Patallani 2D", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // Quick 15 button + Errors shortcut
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            FilledTonalButton(
                onClick = onQuickPractice15,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Rápido 15 preg.", fontWeight = FontWeight.SemiBold)
            }
            if (r.failedCount > 0) {
                Button(
                    onClick = onStudyFailed,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Corregir ${r.failedCount} fallos", fontWeight = FontWeight.Bold)
                }
            }
        }

        // Coverage of the 200 questions
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Progreso del Balotario Oficial (200)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${r.seenCount} / ${r.totalQuestions} vistas",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }

                SegmentedMasteryBar(
                    mastered = r.masteredCount,
                    learning = r.learningCount,
                    failed = r.failedCount,
                    total = r.totalQuestions
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    LegendDot("Dominadas: ${r.masteredCount}", Color(0xFF059669))
                    LegendDot("En curso: ${r.learningCount}", Color(0xFF3B82F6))
                    LegendDot("Falladas: ${r.failedCount}", Color(0xFFDC2626))
                }
            }
        }

        // KPI Row: Exams & Patallani
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            KpiStatCard(
                label = "Mejor Simulacro",
                value = if (r.totalExams == 0) "—/40" else "${r.bestScore}/40",
                sub = "Mínimo MTC: 35/40",
                accent = if (r.bestScore >= 35) Color(0xFF059669) else MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f)
            )
            KpiStatCard(
                label = "Promedio últ. 5",
                value = if (r.totalExams == 0) "—" else "%.1f".format(r.last5AvgScore),
                sub = "Racha aprob.: ${r.consecutivePasses}",
                accent = Color(0xFFD97706),
                modifier = Modifier.weight(1f)
            )
            KpiStatCard(
                label = "Patallani Puno",
                value = "${r.circuitPasses}/${r.circuitAttempts}",
                sub = "Circuitos aprob.",
                accent = Color(0xFF7C3AED),
                modifier = Modifier.weight(1f)
            )
        }

        // Score Evolution Chart
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.AutoMirrored.Filled.TrendingUp, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Evolución de Notas en Simulacros (Meta ≥ 35)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (state.exams.isEmpty()) {
                    Text(
                        text = "Cuando completes tu primer simulacro de 40 preguntas verás aquí tu curva de progreso hacia los 35+ puntos.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    ExamBarChart(attempts = state.exams.take(10).reversed())
                }
            }
        }

        // Weakest / Priority Topics to reinforce
        val priorityTopics = state.topicStats
            .sortedWith(
                compareBy<pe.puno.brevete.data.model.TopicStat> {
                    if (it.seenQuestions == 0) 50 else it.accuracyPercent
                }.thenByDescending { it.totalQuestions }
            )
            .take(3)

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Temas prioritarios para reforzar hoy",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                priorityTopics.forEach { stat ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stat.topic.label, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                text = if (stat.seenQuestions == 0)
                                    "${stat.totalQuestions} preguntas en el balotario • Aún sin practicar"
                                else
                                    "Precisión: ${stat.accuracyPercent}% • Dominadas: ${stat.masteredQuestions}/${stat.totalQuestions}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        TextButton(onClick = { onStudyTopic(stat.topic) }) {
                            Text("Practicar", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReadinessRing(percent: Int) {
    Box(
        modifier = Modifier.size(86.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 9.dp.toPx()
            drawArc(
                color = Color.White.copy(alpha = 0.2f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            val ringColor = when {
                percent >= 85 -> Color(0xFF34D399)
                percent >= 55 -> Color(0xFFFBBF24)
                else -> Color(0xFF60A5FA)
            }
            drawArc(
                color = ringColor,
                startAngle = -90f,
                sweepAngle = 360f * (percent / 100f),
                useCenter = false,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "$percent%",
                color = Color.White,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Black
            )
            Text(
                text = "LISTO",
                color = Color.White.copy(alpha = 0.8f),
                style = MaterialTheme.typography.labelSmall
            )
        }
    }
}

@Composable
private fun SegmentedMasteryBar(mastered: Int, learning: Int, failed: Int, total: Int) {
    val safeTotal = total.coerceAtLeast(1).toFloat()
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(12.dp)
            .clip(RoundedCornerShape(6.dp))
    ) {
        drawRect(Color(0xFFE2E8F0))
        val wMastered = size.width * (mastered / safeTotal)
        val wLearning = size.width * (learning / safeTotal)
        val wFailed = size.width * (failed / safeTotal)
        var x = 0f
        if (wMastered > 0f) {
            drawRect(Color(0xFF059669), topLeft = Offset(x, 0f), size = Size(wMastered, size.height))
            x += wMastered
        }
        if (wLearning > 0f) {
            drawRect(Color(0xFF3B82F6), topLeft = Offset(x, 0f), size = Size(wLearning, size.height))
            x += wLearning
        }
        if (wFailed > 0f) {
            drawRect(Color(0xFFDC2626), topLeft = Offset(x, 0f), size = Size(wFailed, size.height))
        }
    }
}

@Composable
private fun LegendDot(text: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(9.dp)
                .background(color, CircleShape)
        )
        Spacer(Modifier.width(5.dp))
        Text(text = text, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun KpiStatCard(
    label: String,
    value: String,
    sub: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black, color = accent)
            Text(sub, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun ExamBarChart(attempts: List<ExamAttemptEntity>) {
    Column {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(130.dp)
        ) {
            val maxScore = 40f
            val passY = size.height * (1f - (ExamEngine.MIN_PASSING_SCORE / maxScore))
            // Dashed 35/40 passing threshold line
            drawLine(
                color = Color(0xFF059669),
                start = Offset(0f, passY),
                end = Offset(size.width, passY),
                strokeWidth = 2.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
            )

            val slot = size.width / attempts.size.coerceAtLeast(1)
            val barW = (slot * 0.55f).coerceAtMost(28.dp.toPx())
            attempts.forEachIndexed { i, att ->
                val h = size.height * (att.score.coerceIn(0, 40) / maxScore)
                val left = i * slot + (slot - barW) / 2f
                val barColor = if (att.passed) Color(0xFF059669) else Color(0xFFEF4444)
                drawRoundRect(
                    color = barColor,
                    topLeft = Offset(left, size.height - h),
                    size = Size(barW, h),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Últimos ${attempts.size} intento(s): " + attempts.joinToString(" → ") { "${it.score}/40" },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "--- Línea 35/40",
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF059669),
                fontWeight = FontWeight.Bold
            )
        }
    }
}
