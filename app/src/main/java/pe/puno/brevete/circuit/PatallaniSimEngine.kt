package pe.puno.brevete.circuit

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

enum class FaultSeverity(val label: String, val points: Int) {
    LEVE("Falta Leve", 15),
    GRAVE("Falta Grave", 30),
    MUY_GRAVE("Falta Muy Grave", 60)
}

data class CircuitFault(
    val severity: FaultSeverity,
    val description: String
)

data class PatallaniStation(
    val index: Int,
    val title: String,
    /** Normalized map coordinates (0f..1000f x 0f..680f) */
    val x: Float,
    val y: Float,
    val radius: Float,
    val instruction: String,
    val referenceTip: String
)

val PATALLANI_STATIONS = listOf(
    PatallaniStation(
        index = 0,
        title = "1. Partida y Verificación",
        x = 120f,
        y = 585f,
        radius = 52f,
        instruction = "Colócate el cinturón ANTES de avanzar, pon marcha D (o 1ª) y enciende direccional izquierda para salir.",
        referenceTip = "En Patallani el evaluador observa si ajustas espejos, cinturón y quitas freno de mano antes de mover un centímetro."
    ),
    PatallaniStation(
        index = 1,
        title = "2. Señal de PARE Oficial",
        x = 340f,
        y = 585f,
        radius = 48f,
        instruction = "Detén el vehículo a 0 km/h por completo antes de la línea blanca de PARE, cuenta 3 segundos y avanza.",
        referenceTip = "No basta bajar la velocidad ('sobreparar'): las ruedas deben quedar totalmente inmóviles (Falta Muy Grave -60 pts)."
    ),
    PatallaniStation(
        index = 2,
        title = "3. Curva + Reductor (Giba)",
        x = 830f,
        y = 440f,
        radius = 58f,
        instruction = "Activa direccional izquierda para tomar la curva norte y pasa el reductor de velocidad suavemente (< 20 km/h).",
        referenceTip = "En auto mecánico, pasa la giba en 1ª o 2ª controlada sin apagar el motor."
    ),
    PatallaniStation(
        index = 3,
        title = "4. Intersección Semaforizada",
        x = 640f,
        y = 300f,
        radius = 52f,
        instruction = "Observa la luz del semáforo central: si está en ROJO o ÁMBAR detente antes del crucero; cruza solo en VERDE.",
        referenceTip = "Cruzar en luz roja o bloquear el paso peatonal desaprueba automáticamente (-60 pts)."
    ),
    PatallaniStation(
        index = 4,
        title = "5. Óvalo / Rotonda Patallani",
        x = 330f,
        y = 300f,
        radius = 85f,
        instruction = "Ingresa rodeando el óvalo en sentido antihorario y activa tu direccional derecha al salir hacia el tramo superior.",
        referenceTip = "Recuerda que quien ya circula dentro del óvalo tiene prioridad de paso."
    ),
    PatallaniStation(
        index = 5,
        title = "6. Estacionamiento Diagonal",
        x = 380f,
        y = 105f,
        radius = 52f,
        instruction = "Ingresa con direccional derecha al cajón diagonal sin tocar conos, detente dentro y sal en RETROCESO (R) con luces de emergencia.",
        referenceTip = "Alinea tu espejo derecho con el primer bastón/cono del cajón antes de girar todo a la derecha."
    ),
    PatallaniStation(
        index = 6,
        title = "7. Estacionamiento Paralelo",
        x = 740f,
        y = 115f,
        radius = 54f,
        instruction = "Ubícate paralelo adelante del cajón, pon RETROCESO (R) con intermitentes, ingresa al cajón paralelo y detente centrado.",
        referenceTip = "Referencia clásica: poste trasero en ventanilla triangular → todo a la derecha; poste trasero en espejo izquierdo → endereza; poste delantero con espejo derecho → todo a la izquierda."
    ),
    PatallaniStation(
        index = 7,
        title = "8. Salida Final del Circuito",
        x = 900f,
        y = 585f,
        radius = 55f,
        instruction = "Sal del paralelo con direccional izquierda y dirígete a la caseta de salida final con direccional derecha.",
        referenceTip = "Mantén el cinturón puesto hasta apagar el vehículo en la zona de entrega."
    )
)

data class ConeObstacle(val x: Float, val y: Float)

val PATALLANI_CONES = listOf(
    // Diagonal bay cones (around x=380, y=105)
    ConeObstacle(335f, 70f),
    ConeObstacle(335f, 140f),
    ConeObstacle(425f, 70f),
    ConeObstacle(425f, 140f),
    // Parallel bay cones (around x=740, y=115)
    ConeObstacle(685f, 88f),
    ConeObstacle(685f, 142f),
    ConeObstacle(795f, 88f),
    ConeObstacle(795f, 142f)
)

enum class Gear(val label: String) {
    PARK_NEUTRAL("P/N"),
    DRIVE_1("D / 1ª"),
    GEAR_2("2ª"),
    REVERSE("R")
}

enum class Blinker {
    NONE, LEFT, RIGHT, HAZARD
}

enum class TrafficLightColor {
    GREEN, AMBER, RED
}

data class SimVehicleState(
    val x: Float = 120f,
    val y: Float = 585f,
    /** Heading in radians; 0 = East (+x), -PI/2 = North (-y) */
    val headingRad: Float = 0f,
    /** Signed speed in world units/sec (100 units/s ~ 36 km/h) */
    val speed: Float = 0f,
    val steerInput: Float = 0f,
    val seatbeltOn: Boolean = false,
    val clutchPressed: Boolean = false,
    val isManualTransmission: Boolean = false,
    val gear: Gear = Gear.PARK_NEUTRAL,
    val blinker: Blinker = Blinker.NONE,
    val currentStation: Int = 0,
    val stoppedAtPare: Boolean = false,
    val enteredDiagonalInForward: Boolean = false,
    val backedOutDiagonal: Boolean = false,
    val parkedParallelInReverse: Boolean = false,
    val lightTimerSec: Float = 0f,
    val elapsedSec: Float = 0f,
    val faults: List<CircuitFault> = emptyList(),
    val hitConeIndices: Set<Int> = emptySet(),
    val movedWithoutSeatbeltLogged: Boolean = false,
    val missedPareLogged: Boolean = false,
    val fastBumpLogged: Boolean = false,
    val redLightLogged: Boolean = false,
    val finished: Boolean = false
) {
    val speedKmh: Int
        get() = (abs(speed) * 0.35f).toInt()

    val totalFaultPoints: Int
        get() = faults.sumOf { it.severity.points }

    val passed: Boolean
        get() = totalFaultPoints < 60

    val trafficLight: TrafficLightColor
        get() {
            val cycle = lightTimerSec % 14f
            return when {
                cycle < 6.5f -> TrafficLightColor.GREEN
                cycle < 8.5f -> TrafficLightColor.AMBER
                else -> TrafficLightColor.RED
            }
        }
}

object PatallaniSimEngine {
    const val WORLD_W = 1000f
    const val WORLD_H = 680f

    fun step(
        state: SimVehicleState,
        dt: Float,
        throttle: Boolean,
        brake: Boolean,
        steer: Float
    ): SimVehicleState {
        if (state.finished) return state

        val nextElapsed = state.elapsedSec + dt
        val nextLight = state.lightTimerSec + dt
        val newFaults = state.faults.toMutableList()
        var seatbeltLogged = state.movedWithoutSeatbeltLogged
        var missedPare = state.missedPareLogged
        var fastBump = state.fastBumpLogged
        var redLogged = state.redLightLogged
        val hitCones = state.hitConeIndices.toMutableSet()

        // Acceleration & max speed based on gear
        val maxForward = when (state.gear) {
            Gear.PARK_NEUTRAL -> 0f
            Gear.DRIVE_1 -> if (state.isManualTransmission) 62f else 95f
            Gear.GEAR_2 -> 105f
            Gear.REVERSE -> 0f
        }
        val maxReverse = if (state.gear == Gear.REVERSE) -52f else 0f

        var spd = state.speed
        if (brake || state.gear == Gear.PARK_NEUTRAL) {
            spd *= (1f - (4.8f * dt).coerceAtMost(0.9f))
            if (abs(spd) < 2f) spd = 0f
        } else if (throttle) {
            if (!state.seatbeltOn && !seatbeltLogged) {
                seatbeltLogged = true
                newFaults.add(CircuitFault(FaultSeverity.GRAVE, "Iniciar la marcha sin cinturón de seguridad (-30)"))
            }
            if (state.gear == Gear.REVERSE) {
                spd = (spd - 75f * dt).coerceAtLeast(maxReverse)
            } else {
                spd = (spd + 85f * dt).coerceAtMost(maxForward)
            }
        } else {
            // Natural rolling drag
            spd *= (1f - (1.8f * dt).coerceAtMost(0.5f))
            if (abs(spd) < 1.5f) spd = 0f
        }

        // Ackermann-like turn rate proportional to speed
        val turnRate = if (abs(spd) > 2f) {
            val dir = if (spd >= 0f) 1f else -1f
            steer * 1.65f * dir * (abs(spd) / 70f).coerceIn(0.35f, 1.15f)
        } else 0f

        val nextHeading = ((state.headingRad + turnRate * dt + PI.toFloat()) % (2f * PI.toFloat())) - PI.toFloat()
        val nx = (state.x + cos(nextHeading) * spd * dt).coerceIn(45f, WORLD_W - 45f)
        val ny = (state.y + sin(nextHeading) * spd * dt).coerceIn(45f, WORLD_H - 45f)

        // Cone collision check
        PATALLANI_CONES.forEachIndexed { idx, cone ->
            if (idx !in hitCones && hypot(nx - cone.x, ny - cone.y) < 22f) {
                hitCones.add(idx)
                newFaults.add(CircuitFault(FaultSeverity.MUY_GRAVE, "Derribar o pisar cono de estacionamiento (-60)"))
            }
        }

        // Station & rule progression
        var stIdx = state.currentStation
        var stoppedPare = state.stoppedAtPare
        var diagIn = state.enteredDiagonalInForward
        var diagOut = state.backedOutDiagonal
        var parIn = state.parkedParallelInReverse
        var done = false

        when (stIdx) {
            0 -> {
                // Departure checkpoint
                if (hypot(nx - 120f, ny - 585f) > 55f) {
                    if (state.blinker != Blinker.LEFT && state.blinker != Blinker.RIGHT) {
                        newFaults.add(CircuitFault(FaultSeverity.LEVE, "Salir de partida sin luz direccional (-15)"))
                    }
                    stIdx = 1
                }
            }
            1 -> {
                // PARE at (340, 585)
                val distPare = hypot(nx - 340f, ny - 585f)
                if (distPare < 52f && abs(spd) < 3f) {
                    stoppedPare = true
                }
                if (nx > 395f && ny > 520f) {
                    if (!stoppedPare && !missedPare) {
                        missedPare = true
                        newFaults.add(CircuitFault(FaultSeverity.MUY_GRAVE, "No detenerse por completo en señal de PARE (-60)"))
                    }
                    stIdx = 2
                }
            }
            2 -> {
                // Speed bump & left curve at (830, 440)
                val distBump = hypot(nx - 830f, ny - 440f)
                if (distBump < 56f) {
                    if ((abs(spd) * 0.35f) > 22f && !fastBump) {
                        fastBump = true
                        newFaults.add(CircuitFault(FaultSeverity.LEVE, "Pasar reductor de velocidad (giba) muy rápido (-15)"))
                    }
                    stIdx = 3
                }
            }
            3 -> {
                // Traffic light intersection at (640, 300)
                val distLight = hypot(nx - 640f, ny - 300f)
                if (distLight < 48f) {
                    if (state.trafficLight == TrafficLightColor.RED && abs(spd) > 5f && !redLogged) {
                        redLogged = true
                        newFaults.add(CircuitFault(FaultSeverity.MUY_GRAVE, "Cruzar intersección con semáforo en ROJO (-60)"))
                    }
                    if (state.trafficLight != TrafficLightColor.RED || redLogged) {
                        stIdx = 4
                    }
                }
            }
            4 -> {
                // Roundabout at (330, 300) -> exit towards upper lane (y < 235)
                val distOval = hypot(nx - 330f, ny - 300f)
                if (distOval < 95f && ny < 235f) {
                    if (state.blinker != Blinker.RIGHT && state.blinker != Blinker.LEFT) {
                        newFaults.add(CircuitFault(FaultSeverity.LEVE, "Salir del óvalo sin accionar luz direccional (-15)"))
                    }
                    stIdx = 5
                }
            }
            5 -> {
                // Diagonal parking at (380, 105): enter forward & stop, then reverse out
                val distDiag = hypot(nx - 380f, ny - 105f)
                if (!diagIn && distDiag < 44f && abs(spd) < 5f) {
                    diagIn = true
                } else if (diagIn && !diagOut && state.gear == Gear.REVERSE && distDiag > 52f) {
                    if (state.blinker != Blinker.HAZARD && state.blinker != Blinker.RIGHT) {
                        newFaults.add(CircuitFault(FaultSeverity.LEVE, "Retroceder en diagonal sin luces intermitentes (-15)"))
                    }
                    diagOut = true
                    stIdx = 6
                }
            }
            6 -> {
                // Parallel parking at (740, 115): enter in REVERSE or align & stop inside box
                val distPar = hypot(nx - 740f, ny - 115f)
                if (distPar < 44f && (state.gear == Gear.REVERSE || parIn)) {
                    parIn = true
                    if (abs(spd) < 4f) {
                        stIdx = 7
                    }
                }
            }
            7 -> {
                // Final exit at (900, 585)
                if (hypot(nx - 900f, ny - 585f) < 55f) {
                    if (state.blinker != Blinker.RIGHT && state.blinker != Blinker.HAZARD) {
                        newFaults.add(CircuitFault(FaultSeverity.LEVE, "Finalizar salida sin direccional derecha (-15)"))
                    }
                    done = true
                    stIdx = 8
                }
            }
        }

        return state.copy(
            x = nx,
            y = ny,
            headingRad = nextHeading,
            speed = spd,
            steerInput = steer,
            currentStation = stIdx,
            stoppedAtPare = stoppedPare,
            enteredDiagonalInForward = diagIn,
            backedOutDiagonal = diagOut,
            parkedParallelInReverse = parIn,
            lightTimerSec = nextLight,
            elapsedSec = nextElapsed,
            faults = newFaults,
            hitConeIndices = hitCones,
            movedWithoutSeatbeltLogged = seatbeltLogged,
            missedPareLogged = missedPare,
            fastBumpLogged = fastBump,
            redLightLogged = redLogged,
            finished = done
        )
    }

    /** Convenience autopilot angle towards active target for learners who tap "Guiar Auto" demo */
    fun headingToward(fromX: Float, fromY: Float, toX: Float, toY: Float): Float =
        atan2(toY - fromY, toX - fromX)
}
