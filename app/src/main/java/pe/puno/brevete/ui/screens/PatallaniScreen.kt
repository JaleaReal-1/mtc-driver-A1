package pe.puno.brevete.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import pe.puno.brevete.circuit.Blinker
import pe.puno.brevete.circuit.Gear
import pe.puno.brevete.circuit.PATALLANI_CONES
import pe.puno.brevete.circuit.PATALLANI_STATIONS
import pe.puno.brevete.circuit.PatallaniSimEngine
import pe.puno.brevete.circuit.SimVehicleState
import pe.puno.brevete.circuit.TrafficLightColor
import pe.puno.brevete.data.db.CircuitAttemptEntity
import kotlin.math.PI

@Composable
fun PatallaniScreen(
    circuitHistory: List<CircuitAttemptEntity>,
    onSaveCircuitAttempt: (
        transmission: String,
        faultPoints: Int,
        passed: Boolean,
        durationSec: Int,
        stationsCompleted: Int,
        faultsSummary: String
    ) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Simulador 2D", "8 Estaciones", "Guía Paralelo")

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = selectedTab) {
            tabs.forEachIndexed { idx, title ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = { Text(title, fontWeight = FontWeight.Bold) }
                )
            }
        }

        when (selectedTab) {
            0 -> InteractivePatallaniSimTab(
                circuitHistory = circuitHistory,
                onSaveAttempt = onSaveCircuitAttempt
            )
            1 -> PatallaniStationsGuideTab()
            2 -> ParkingStepByStepTab()
        }
    }
}

@Composable
private fun InteractivePatallaniSimTab(
    circuitHistory: List<CircuitAttemptEntity>,
    onSaveAttempt: (String, Int, Boolean, Int, Int, String) -> Unit
) {
    var isManual by remember { mutableStateOf(false) }
    var simState by remember { mutableStateOf(SimVehicleState()) }
    var throttleHeld by remember { mutableStateOf(false) }
    var brakeHeld by remember { mutableStateOf(false) }
    var steerHeld by remember { mutableFloatStateOf(0f) }
    var savedCurrentRun by remember { mutableStateOf(false) }

    // 30 FPS physics loop
    LaunchedEffect(isManual, savedCurrentRun) {
        while (true) {
            delay(33L)
            simState = PatallaniSimEngine.step(
                state = simState.copy(isManualTransmission = isManual),
                dt = 0.033f,
                throttle = throttleHeld,
                brake = brakeHeld,
                steer = steerHeld
            )
            if (simState.finished && !savedCurrentRun) {
                savedCurrentRun = true
                onSaveAttempt(
                    if (isManual) "MECANICO" else "AUTOMATICO",
                    simState.totalFaultPoints,
                    simState.passed,
                    simState.elapsedSec.toInt(),
                    simState.currentStation,
                    if (simState.faults.isEmpty()) "Sin faltas (0 pts)"
                    else simState.faults.joinToString("; ") { it.description }
                )
            }
        }
    }

    val activeStation = PATALLANI_STATIONS.getOrNull(simState.currentStation.coerceAtMost(PATALLANI_STATIONS.lastIndex))

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Top HUD: Transmission + Points + Reset
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(
                    selected = !isManual,
                    onClick = {
                        isManual = false
                        simState = SimVehicleState(isManualTransmission = false)
                        savedCurrentRun = false
                    },
                    label = { Text("Automático") }
                )
                FilterChip(
                    selected = isManual,
                    onClick = {
                        isManual = true
                        simState = SimVehicleState(isManualTransmission = true)
                        savedCurrentRun = false
                    },
                    label = { Text("Mecánico") }
                )
            }

            Surface(
                color = if (simState.passed) Color(0xFFD1FAE5) else Color(0xFFFEE2E2),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(
                    text = "Faltas: -${simState.totalFaultPoints} / 60 pts",
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    color = if (simState.passed) Color(0xFF065F46) else Color(0xFF991B1B),
                    fontWeight = FontWeight.ExtraBold,
                    style = MaterialTheme.typography.labelLarge
                )
            }

            OutlinedButton(
                onClick = {
                    simState = SimVehicleState(isManualTransmission = isManual)
                    savedCurrentRun = false
                }
            ) {
                Icon(Icons.Default.Refresh, contentDescription = "Reiniciar", modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Reiniciar")
            }
        }

        // Current station instruction banner
        if (simState.finished) {
            val win = simState.passed
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (win) Color(0xFF059669) else Color(0xFFDC2626)
                ),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (win) "¡CIRCUITO PATALLANI APROBADO!" else "CIRCUITO DESAPROBADO (≥ 60 pts en contra)",
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "Puntos en contra: ${simState.totalFaultPoints} • Tiempo: ${formatTime(simState.elapsedSec.toInt())} • Guardado en tu progreso.",
                        color = Color.White.copy(alpha = 0.92f),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        } else if (activeStation != null) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text(
                        text = "Objetivo actual → ${activeStation.title}",
                        fontWeight = FontWeight.ExtraBold,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = activeStation.instruction,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }

        // 2D Top-Down Patallani Track Canvas
        Card(
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(2.dp, Color(0xFF334155))
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(PatallaniSimEngine.WORLD_W / PatallaniSimEngine.WORLD_H)
                    .background(Color(0xFFD9E6D5)) // Altiplano grass/earth tone
            ) {
                drawPatallaniCircuit(simState)
            }
        }

        // Dashboard Instruments: Seatbelt + Blinkers + Speedometer + Gears
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = { simState = simState.copy(seatbeltOn = !simState.seatbeltOn) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (simState.seatbeltOn) Color(0xFF059669) else Color(0xFFDC2626)
                ),
                modifier = Modifier.weight(1.1f),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(
                    text = if (simState.seatbeltOn) "✓ Cinturón" else "⚠ Cinturón",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            BlinkerBtn(
                label = "⬅ Izq",
                active = simState.blinker == Blinker.LEFT,
                onClick = {
                    val next = if (simState.blinker == Blinker.LEFT) Blinker.NONE else Blinker.LEFT
                    simState = simState.copy(blinker = next)
                },
                modifier = Modifier.weight(0.9f)
            )
            BlinkerBtn(
                label = "⚠ Emerg",
                active = simState.blinker == Blinker.HAZARD,
                onClick = {
                    val next = if (simState.blinker == Blinker.HAZARD) Blinker.NONE else Blinker.HAZARD
                    simState = simState.copy(blinker = next)
                },
                modifier = Modifier.weight(1f)
            )
            BlinkerBtn(
                label = "Der ➡",
                active = simState.blinker == Blinker.RIGHT,
                onClick = {
                    val next = if (simState.blinker == Blinker.RIGHT) Blinker.NONE else Blinker.RIGHT
                    simState = simState.copy(blinker = next)
                },
                modifier = Modifier.weight(0.9f)
            )
        }

        // Gear selector + Live Speed
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val availableGears = if (isManual) Gear.entries else listOf(Gear.PARK_NEUTRAL, Gear.DRIVE_1, Gear.REVERSE)
            availableGears.forEach { g ->
                val active = simState.gear == g
                val title = when {
                    g == Gear.DRIVE_1 && !isManual -> "D"
                    g == Gear.DRIVE_1 && isManual -> "1ª"
                    g == Gear.PARK_NEUTRAL && !isManual -> "P"
                    g == Gear.PARK_NEUTRAL && isManual -> "N"
                    else -> g.label
                }
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { simState = simState.copy(gear = g) },
                    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = title,
                        modifier = Modifier.padding(vertical = 10.dp),
                        color = if (active) Color.White else MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }
            Surface(
                color = Color(0xFF0F172A),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(
                    text = "${simState.speedKmh} km/h",
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    color = Color(0xFF38BDF8),
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }

        // Touch Driving Controls (Hold to steer / brake / accelerate)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            HoldControlPad(
                label = "◀ Timón Izq.",
                bgColor = Color(0xFF1E293B),
                onPressChanged = { pressed -> steerHeld = if (pressed) -1f else if (steerHeld < 0f) 0f else steerHeld },
                modifier = Modifier.weight(1f)
            )
            HoldControlPad(
                label = "Timón Der. ▶",
                bgColor = Color(0xFF1E293B),
                onPressChanged = { pressed -> steerHeld = if (pressed) 1f else if (steerHeld > 0f) 0f else steerHeld },
                modifier = Modifier.weight(1f)
            )
            HoldControlPad(
                label = "🛑 FRENO",
                bgColor = Color(0xFFB91C1C),
                onPressChanged = { brakeHeld = it },
                modifier = Modifier.weight(0.95f)
            )
            HoldControlPad(
                label = "⚡ ACELERAR",
                bgColor = Color(0xFF047857),
                onPressChanged = { throttleHeld = it },
                modifier = Modifier.weight(1.1f)
            )
        }

        // Live Evaluator Sheet (Faults committed)
        if (simState.faults.isNotEmpty()) {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFFFBEB)),
                border = BorderStroke(1.dp, Color(0xFFF59E0B)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Hoja del Evaluador DRTC Puno:",
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF92400E),
                        style = MaterialTheme.typography.labelLarge
                    )
                    simState.faults.forEach { f ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.Warning,
                                contentDescription = null,
                                tint = Color(0xFFDC2626),
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "${f.severity.label}: ${f.description}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF78350F)
                            )
                        }
                    }
                }
            }
        }

        if (circuitHistory.isNotEmpty()) {
            Text(
                text = "Últimas prácticas en Patallani (${circuitHistory.size})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            circuitHistory.take(4).forEach { att ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${if (att.passed) "APROBADO" else "DESAPROBADO"} • Auto ${att.transmission}",
                                fontWeight = FontWeight.Bold,
                                color = if (att.passed) Color(0xFF059669) else Color(0xFFDC2626),
                                style = MaterialTheme.typography.labelLarge
                            )
                            Text(
                                text = att.faultsSummary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "-${att.faultPoints} pts",
                            fontWeight = FontWeight.ExtraBold,
                            color = if (att.passed) Color(0xFF059669) else Color(0xFFDC2626)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BlinkerBtn(
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable { onClick() },
        color = if (active) Color(0xFFF59E0B) else MaterialTheme.colorScheme.surfaceVariant
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
            color = if (active) Color(0xFF0F172A) else MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
    }
}

@Composable
private fun HoldControlPad(
    label: String,
    bgColor: Color,
    onPressChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var pressed by remember { mutableStateOf(false) }
    Box(
        modifier = modifier
            .height(54.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (pressed) bgColor.copy(alpha = 0.72f) else bgColor)
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        pressed = true
                        onPressChanged(true)
                        tryAwaitRelease()
                        pressed = false
                        onPressChanged(false)
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = Color.White,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.ExtraBold
        )
    }
}

private fun DrawScope.drawPatallaniCircuit(state: SimVehicleState) {
    val sx = size.width / PatallaniSimEngine.WORLD_W
    val sy = size.height / PatallaniSimEngine.WORLD_H
    fun pt(x: Float, y: Float) = Offset(x * sx, y * sy)

    val asphalt = Color(0xFF334155)
    val roadW = 92f * sy
    val dash = PathEffect.dashPathEffect(floatArrayOf(14f * sx, 10f * sx), 0f)

    // Outer loop roads (Bottom straight, Right corridor, Top parking avenue, Left connector, Middle semaforo avenue)
    // Bottom road (Start -> PARE -> Exit)
    drawRoundRect(
        color = asphalt,
        topLeft = pt(60f, 540f),
        size = Size(890f * sx, 90f * sy),
        cornerRadius = CornerRadius(20f * sx, 20f * sy)
    )
    // Right vertical avenue (Bottom -> Giba -> Top)
    drawRoundRect(
        color = asphalt,
        topLeft = pt(785f, 80f),
        size = Size(95f * sx, 540f * sy),
        cornerRadius = CornerRadius(20f * sx, 20f * sy)
    )
    // Middle horizontal avenue (Semaforo -> Ovalo)
    drawRoundRect(
        color = asphalt,
        topLeft = pt(200f, 255f),
        size = Size(660f * sx, 90f * sy),
        cornerRadius = CornerRadius(16f * sx, 16f * sy)
    )
    // Top parking avenue (Ovalo exit -> Diagonal -> Parallel)
    drawRoundRect(
        color = asphalt,
        topLeft = pt(275f, 70f),
        size = Size(595f * sx, 95f * sy),
        cornerRadius = CornerRadius(18f * sx, 18f * sy)
    )
    // Vertical connector from Ovalo up to Top avenue
    drawRect(
        color = asphalt,
        topLeft = pt(285f, 120f),
        size = Size(90f * sx, 180f * sy)
    )

    // Roundabout (Óvalo) asphalt ring + central garden island
    drawCircle(
        color = asphalt,
        radius = 105f * sx,
        center = pt(330f, 300f)
    )
    drawCircle(
        color = Color(0xFF15803D),
        radius = 44f * sx,
        center = pt(330f, 300f)
    )
    drawCircle(
        color = Color(0xFFFACC15),
        radius = 45f * sx,
        center = pt(330f, 300f),
        style = Stroke(width = 3f * sx)
    )

    // Yellow center dashed markings
    drawLine(Color(0xFFFACC15), pt(90f, 585f), pt(920f, 585f), strokeWidth = 2.5f * sy, pathEffect = dash)
    drawLine(Color(0xFFFACC15), pt(832f, 120f), pt(832f, 560f), strokeWidth = 2.5f * sx, pathEffect = dash)
    drawLine(Color(0xFFFACC15), pt(435f, 300f), pt(800f, 300f), strokeWidth = 2.5f * sy, pathEffect = dash)

    // Station 2: White PARE Stop Line & red octagon marker
    drawLine(Color.White, pt(362f, 542f), pt(362f, 628f), strokeWidth = 5f * sx)
    drawCircle(Color(0xFFDC2626), radius = 14f * sx, center = pt(350f, 522f))

    // Station 3: Yellow Speed Bump (Giba)
    drawRect(
        color = Color(0xFFF59E0B),
        topLeft = pt(787f, 432f),
        size = Size(91f * sx, 14f * sy)
    )

    // Station 4: Traffic light box at (640, 232) + stop line
    drawLine(Color.White, pt(675f, 257f), pt(675f, 343f), strokeWidth = 4f * sx)
    drawRoundRect(
        color = Color(0xFF0F172A),
        topLeft = pt(612f, 214f),
        size = Size(58f * sx, 24f * sy),
        cornerRadius = CornerRadius(6f * sx, 6f * sy)
    )
    val tl = state.trafficLight
    drawCircle(
        color = if (tl == TrafficLightColor.RED) Color(0xFFEF4444) else Color(0xFF450A0A),
        radius = 7f * sx,
        center = pt(624f, 226f)
    )
    drawCircle(
        color = if (tl == TrafficLightColor.AMBER) Color(0xFFFBBF24) else Color(0xFF451A03),
        radius = 7f * sx,
        center = pt(641f, 226f)
    )
    drawCircle(
        color = if (tl == TrafficLightColor.GREEN) Color(0xFF22C55E) else Color(0xFF052E16),
        radius = 7f * sx,
        center = pt(658f, 226f)
    )

    // Diagonal & Parallel Parking white bay outlines
    drawRect(
        color = Color.White,
        topLeft = pt(335f, 72f),
        size = Size(90f * sx, 68f * sy),
        style = Stroke(width = 2.5f * sx)
    )
    drawRect(
        color = Color.White,
        topLeft = pt(685f, 88f),
        size = Size(110f * sx, 54f * sy),
        style = Stroke(width = 2.5f * sx)
    )

    // Orange Parking Cones
    PATALLANI_CONES.forEachIndexed { idx, c ->
        val hit = idx in state.hitConeIndices
        drawCircle(
            color = if (hit) Color(0xFFEF4444) else Color(0xFFFB923C),
            radius = 7.5f * sx,
            center = pt(c.x, c.y)
        )
        drawCircle(
            color = Color.White,
            radius = 3f * sx,
            center = pt(c.x, c.y)
        )
    }

    // Highlight current target checkpoint pulsing beacon
    val target = PATALLANI_STATIONS.getOrNull(state.currentStation)
    if (target != null && !state.finished) {
        drawCircle(
            color = Color(0xFF38BDF8).copy(alpha = 0.28f),
            radius = target.radius * sx,
            center = pt(target.x, target.y)
        )
        drawCircle(
            color = Color(0xFF0284C7),
            radius = target.radius * sx,
            center = pt(target.x, target.y),
            style = Stroke(width = 3f * sx)
        )
    }

    // Draw Student Vehicle (Top-down sedan A-I)
    val carCenter = pt(state.x, state.y)
    val deg = state.headingRad * 180f / PI.toFloat()
    rotate(degrees = deg, pivot = carCenter) {
        val carLen = 38f * sx
        val carWid = 20f * sy
        val topLeft = Offset(carCenter.x - carLen / 2f, carCenter.y - carWid / 2f)
        // Body
        drawRoundRect(
            color = Color(0xFF2563EB),
            topLeft = topLeft,
            size = Size(carLen, carWid),
            cornerRadius = CornerRadius(6f * sx, 6f * sy)
        )
        // Windshield (front is +x)
        drawRoundRect(
            color = Color(0xFFBAE6FD),
            topLeft = Offset(carCenter.x + 2f * sx, carCenter.y - carWid * 0.36f),
            size = Size(10f * sx, carWid * 0.72f),
            cornerRadius = CornerRadius(2f * sx, 2f * sy)
        )
        // Blinkers flash
        val flashOn = ((state.elapsedSec * 4f).toInt() % 2) == 0
        if (flashOn && (state.blinker == Blinker.LEFT || state.blinker == Blinker.HAZARD)) {
            drawCircle(
                color = Color(0xFFFACC15),
                radius = 4f * sx,
                center = Offset(carCenter.x + carLen / 2f, carCenter.y - carWid / 2f)
            )
        }
        if (flashOn && (state.blinker == Blinker.RIGHT || state.blinker == Blinker.HAZARD)) {
            drawCircle(
                color = Color(0xFFFACC15),
                radius = 4f * sx,
                center = Offset(carCenter.x + carLen / 2f, carCenter.y + carWid / 2f)
            )
        }
    }
}

@Composable
private fun PatallaniStationsGuideTab() {
    var selectedIdx by remember { mutableIntStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Mapa de las 8 Estaciones — Patallani (DRTC Puno)",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "Ubicado en la carretera Puno–Juliaca (sector Patallani). Toca cada estación para estudiar qué evalúa el jurado y cómo evitar perder puntos.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        PATALLANI_STATIONS.forEach { st ->
            val selected = st.index == selectedIdx
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { selectedIdx = st.index },
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surface
                ),
                border = BorderStroke(
                    width = if (selected) 2.dp else 1.dp,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = st.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = st.instruction,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.75f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "🎯 Tip Patallani: ${st.referenceTip}",
                            modifier = Modifier.padding(8.dp),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        // Official MTC Faults Table summary
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            shape = RoundedCornerShape(14.dp)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Escala Oficial de Calificación Práctica MTC (A-I)",
                    fontWeight = FontWeight.ExtraBold,
                    style = MaterialTheme.typography.titleSmall
                )
                Text("• Falta Muy Grave (-60 pts — Desaprueba al instante): Chocar o derribar un cono, no detenerse en PARE, pasarse luz roja, subirse al sardinel o invadir carril contrario.", style = MaterialTheme.typography.bodySmall)
                Text("• Falta Grave (-30 pts — Máximo 1 permitida): No ponerse el cinturón de seguridad, pisar línea continua o soltar ambas manos del volante.", style = MaterialTheme.typography.bodySmall)
                Text("• Falta Leve (-15 pts — Máximo 3 permitidas): Olvidar encender luces direccionales o intermitentes, apagar el motor al arrancar o demora excesiva en estacionamiento.", style = MaterialTheme.typography.bodySmall)
                Text("✓ Apruebas el examen de manejo en Patallani terminando con MENOS de 60 puntos en contra.", fontWeight = FontWeight.Bold, color = Color(0xFF059669), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun ParkingStepByStepTab() {
    var progress by remember { mutableFloatStateOf(0f) }

    val stepTitle: String
    val stepDesc: String
    val wheelText: String
    when {
        progress < 0.25f -> {
            stepTitle = "Paso 1: Posición inicial paralela"
            stepDesc = "Avanza paralelo a unos 40–50 cm de los conos externos y detente cuando el cono/bastón delantero derecho quede alineado con el respaldo trasero de tu auto. Enciende luces de emergencia y pon RETROCESO (R)."
            wheelText = "Timón: gira TODO a la DERECHA (1.5 vueltas)"
        }
        progress < 0.55f -> {
            stepTitle = "Paso 2: Ingreso en diagonal a 45°"
            stepDesc = "Retrocede muy despacio con el timón todo a la derecha hasta que por tu espejo retrovisor IZQUIERDO veas aparecer completo el segundo cono trasero (fondo interior del cajón)."
            wheelText = "Timón: ENDEREZA las llantas (1.5 vueltas a la izq.)"
        }
        progress < 0.85f -> {
            stepTitle = "Paso 3: Contra-giro e ingreso del frente"
            stepDesc = "Retrocede recto hasta que tu espejo derecho llegue a la altura del cono delantero exterior; en ese punto gira TODO el timón a la IZQUIERDA para meter la trompa al cajón sin tocar el cono."
            wheelText = "Timón: gira TODO a la IZQUIERDA"
        }
        else -> {
            stepTitle = "Paso 4: Centrado final en el cajón"
            stepDesc = "Cuando el auto quede paralelo al sardinel, endereza las llantas, avanza 20 cm en D/1ª para quedar centrado entre los 4 conos y coloca P (o Neutro + freno de mano) esperando la orden del evaluador."
            wheelText = "✓ Maniobra completada sin tocar conos"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "Simulador Paso a Paso: Estacionamiento en Paralelo",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "Desliza la barra o usa los botones para visualizar la trayectoria exacta del vehículo, el ángulo del timón y las referencias de espejos con los 4 conos.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Card(
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(2.dp, Color(0xFF334155))
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .background(Color(0xFF334155))
            ) {
                // Curb & parallel parking box
                val boxLeft = size.width * 0.42f
                val boxTop = size.height * 0.14f
                val boxW = size.width * 0.44f
                val boxH = size.height * 0.34f

                drawRect(Color(0xFF94A3B8), topLeft = Offset(0f, 0f), size = Size(size.width, boxTop))
                drawRect(
                    color = Color.White,
                    topLeft = Offset(boxLeft, boxTop),
                    size = Size(boxW, boxH),
                    style = Stroke(width = 3.dp.toPx())
                )

                // 4 cones of the parallel box
                val cones = listOf(
                    Offset(boxLeft, boxTop + 6f),
                    Offset(boxLeft + boxW, boxTop + 6f),
                    Offset(boxLeft, boxTop + boxH),
                    Offset(boxLeft + boxW, boxTop + boxH)
                )
                cones.forEach { c ->
                    drawCircle(Color(0xFFFB923C), radius = 8.dp.toPx(), center = c)
                    drawCircle(Color.White, radius = 3.dp.toPx(), center = c)
                }

                // Interpolate vehicle position & angle along S-curve
                val startX = boxLeft + boxW * 0.58f
                val startY = boxTop + boxH + size.height * 0.23f
                val endX = boxLeft + boxW * 0.50f
                val endY = boxTop + boxH * 0.52f

                val t = progress.coerceIn(0f, 1f)
                val cx = startX + (endX - startX) * t - (sin(t * PI).toFloat() * boxW * 0.12f)
                val cy = startY + (endY - startY) * (t * t * (3f - 2f * t))
                val angleDeg = when {
                    t < 0.2f -> -15f * (t / 0.2f)
                    t < 0.65f -> -15f - 25f * ((t - 0.2f) / 0.45f)
                    else -> -40f * (1f - ((t - 0.65f) / 0.35f))
                }

                val carW = boxW * 0.62f
                val carH = boxH * 0.62f
                rotate(degrees = angleDeg, pivot = Offset(cx, cy)) {
                    drawRoundRect(
                        color = Color(0xFF38BDF8),
                        topLeft = Offset(cx - carW / 2f, cy - carH / 2f),
                        size = Size(carW, carH),
                        cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                    )
                    drawRoundRect(
                        color = Color(0xFF0F172A),
                        topLeft = Offset(cx + carW * 0.08f, cy - carH * 0.36f),
                        size = Size(carW * 0.2f, carH * 0.72f),
                        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                    )
                }
            }
        }

        Slider(
            value = progress,
            onValueChange = { progress = it },
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(0f to "Paso 1", 0.38f to "Paso 2", 0.70f to "Paso 3", 1f to "Paso 4").forEach { (p, lbl) ->
                OutlinedButton(
                    onClick = { progress = p },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(lbl, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                }
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            shape = RoundedCornerShape(14.dp)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = stepTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = stepDesc,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Surface(
                    color = Color(0xFF0D3B66),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFFFCD34D), modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = wheelText,
                            color = Color.White,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

private fun sin(rad: Double): Double = kotlin.math.sin(rad)
