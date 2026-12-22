package pe.puno.brevete.data.model

enum class Topic(
    val code: String,
    val label: String,
    val shortLabel: String,
    val colorHex: Long
) {
    SENALES("SENALES", "Señales Verticales", "Señales", 0xFFDC2626),
    CIRCULACION("CIRCULACION", "Normas de Circulación", "Circulación", 0xFF0D3B66),
    DOCUMENTOS("DOCUMENTOS", "Documentos, Licencias y Sanciones", "Documentos", 0xFF7C3AED),
    PRIORIDAD("PRIORIDAD", "Prioridad de Paso", "Prioridad", 0xFFD97706),
    SEGURIDAD("SEGURIDAD", "Seguridad Vial", "Seguridad", 0xFF059669),
    MARCAS("MARCAS", "Marcas en el Pavimento", "Marcas", 0xFF2563EB),
    VELOCIDAD("VELOCIDAD", "Límites de Velocidad", "Velocidad", 0xFFEA580C),
    SEMAFOROS("SEMAFOROS", "Semáforos", "Semáforos", 0xFF16A34A),
    DEFINICIONES("DEFINICIONES", "Definiciones de Vía", "Definiciones", 0xFF475569);

    companion object {
        fun fromCode(code: String): Topic =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: CIRCULACION
    }
}

data class Question(
    val id: Int,
    val topic: Topic,
    val topicLabel: String,
    val signalCode: String,
    val statement: String,
    val options: List<String>,
    val correctIndex: Int,
    val image: String,
    val explanation: String,
    val tip: String,
    val isTrap: Boolean
)

enum class MasteryState(val label: String) {
    UNSEEN("No vista"),
    FAILED("Por reforzar"),
    LEARNING("En progreso"),
    MASTERED("Dominada")
}

data class ShuffledQuestion(
    val question: Question,
    /** Maps displayed option index (0..3) -> original option index (0..3) */
    val optionOrder: List<Int>
) {
    val displayedOptions: List<String>
        get() = optionOrder.map { question.options[it] }

    val displayedCorrectIndex: Int
        get() = optionOrder.indexOf(question.correctIndex)
}

enum class StudyFilter {
    ALL_200,
    BY_TOPIC,
    FAILED_ONLY,
    FAVORITES,
    TRAPS_ONLY,
    QUICK_15
}

data class TopicStat(
    val topic: Topic,
    val totalQuestions: Int,
    val seenQuestions: Int,
    val masteredQuestions: Int,
    val failedQuestions: Int,
    val accuracyPercent: Int
)

data class ReadinessSummary(
    val totalQuestions: Int = 200,
    val seenCount: Int = 0,
    val masteredCount: Int = 0,
    val failedCount: Int = 0,
    val learningCount: Int = 0,
    val totalExams: Int = 0,
    val passedExams: Int = 0,
    val bestScore: Int = 0,
    val last5AvgScore: Float = 0f,
    val consecutivePasses: Int = 0,
    val circuitAttempts: Int = 0,
    val circuitPasses: Int = 0,
    val readinessPercent: Int = 0,
    val verdictTitle: String = "Iniciando preparación",
    val verdictAdvice: String = "Rinde tu primer simulacro de 40 preguntas o empieza por Señales Verticales."
)

data class DrtcChecklistStep(
    val id: Int,
    val title: String,
    val subtitle: String,
    val details: String,
    val completed: Boolean = false
)

val DEFAULT_PUNO_STEPS = listOf(
    DrtcChecklistStep(
        id = 1,
        title = "1. Examen Médico Psicosomático",
        subtitle = "Centro médico autorizado por el MTC en Puno o Juliaca",
        details = "Lleva tu DNI vigente. Evalúan vista, audición, grupo sanguíneo, psicología y medicina general. Verifica que suban tu certificado al Sistema Nacional de Conductores con huella biométrica (vigencia: 6 meses)."
    ),
    DrtcChecklistStep(
        id = 2,
        title = "2. Pago por Derecho de Evaluación y Trámite",
        subtitle = "Banco de la Nación / Caja DRTC Puno (Jr. Lima / Sede DRTC)",
        details = "Realiza el pago según el TUPA vigente del Gobierno Regional de Puno (DRTC Puno) por derecho de examen de conocimientos, manejo y emisión de licencia Clase A-I, y agenda tu programación."
    ),
    DrtcChecklistStep(
        id = 3,
        title = "3. Examen de Conocimientos (Reglas MTC)",
        subtitle = "40 preguntas en 40 minutos — Mínimo 35 aciertos (87.5 %)",
        details = "Solo puedes fallar 5 preguntas como máximo. Llega 30 minutos antes con tu DNI físico original (sin celulares ni apuntes). Meta recomendada en esta app antes de ir: aprobar 3 simulacros seguidos con 37/40 o más."
    ),
    DrtcChecklistStep(
        id = 4,
        title = "4. Examen Práctico de Manejo en Patallani",
        subtitle = "Circuito Oficial DRTC Puno — Carretera Puno–Juliaca (Patallani)",
        details = "Lleva DNI y ficha/expediente. Puedes alquilar vehículo de práctica en los exteriores de Patallani para reconocer embrague/espejos antes de entrar. Recuerda: cinturón antes de arrancar, PARE total (3 seg), direccionales en cada giro/óvalo y cuidado con los conos en diagonal y paralelo (apruebas con menos de 60 puntos en contra)."
    ),
    DrtcChecklistStep(
        id = 5,
        title = "5. Emisión y Recojo de tu Brevete A-I",
        subtitle = "DRTC Puno (física) o Licencia Electrónica MTC",
        details = "Aprobados ambos exámenes, tramita la impresión de la licencia física en la DRTC Puno (o solicita la licencia electrónica si aplica). Recuerda que la A-I particular tiene vigencia inicial de 10 años si no registras sanciones graves."
    )
)
