# Simulador MTC Perú — DRTC Puno (Licencia A-I)

Aplicación nativa para **Android** (`Kotlin` + `Jetpack Compose` + `Room SQLite`), 100 % offline, diseñada para aprobar a la primera el **Examen de Conocimientos (Reglas de Tránsito)** y el **Examen Práctico de Manejo en el Circuito de Patallani (DRTC Puno)** para la **Licencia Clase A – Categoría I**.

## Módulos Incluidos

1. **Progreso e Índice "¿Estoy Listo?" (`DashboardScreen`)**
   - Indicador ponderado de preparación (`0% – 100%`) combinando cobertura del balotario, promedio de los últimos 5 simulacros, racha de aprobados y prácticas en Patallani.
   - Barra segmentada de las **200 preguntas oficiales** (`Dominadas`, `En curso`, `Falladas`, `No vistas`).
   - Gráfico de evolución de notas con línea de corte oficial en **35 / 40**.
   - Detección automática de tus 3 temas más débiles con acceso directo a práctica.

2. **Simulacro Oficial de 40 Preguntas (`SimulacroScreen`)**
   - **Modo Oficial (Azar):** 40 preguntas sorteadas al azar de las 200, alternativas barajadas, **40:00 minutos** de cronómetro y mínimo **35 aciertos** para aprobar.
   - **Modo Inteligente (Cobertura 200/200):** Prioriza preguntas aún no vistas o falladas previamente.
   - Navegador rápido (`1..40`), marcador de dudas, marcador de favoritas y revisión completa con explicación normativa del RNT en cada pregunta.

3. **Modo Estudio + Flashcards + Audio TTS (`StudyScreen`)**
   - Práctica filtrada por los **9 bloques temáticos** del balotario oficial MTC A-I (`Señales Verticales`, `Normas de Circulación`, `Documentos, Licencias y Sanciones`, `Prioridad de Paso`, `Seguridad Vial`, `Marcas en el Pavimento`, `Límites de Velocidad`, `Semáforos`, `Definiciones de Vía`).
   - Mazos especiales: **Las 200 en orden**, **Solo mis errores**, **Preguntas Trampa MTC (26)** y **Favoritas**.
   - **Flashcards de Señales (`R-`, `P-`, `I-`)** con las **67 imágenes oficiales** extraídas del PDF del MTC y visor con zoom.
   - **Lectura por Voz (Text-to-Speech)** integrada para estudiar escuchando enunciados y explicaciones.

4. **Simulador del Circuito de Patallani — DRTC Puno (`PatallaniScreen`)**
   - **Simulador 2D Jugable:** Selección de auto **Automático** (`P / D / R`) o **Mecánico** (`N / 1ª / 2ª / R`), control de cinturón de seguridad, luces direccionales/intermitentes, volante y pedales táctiles, semáforo activo y conos en cajón diagonal y paralelo.
   - **Evaluador Oficial de Faltas MTC:** Califica en tiempo real Faltas Leves (`-15`), Graves (`-30`) y Muy Graves (`-60`), aprobando con menos de 60 puntos en contra.
   - **Guía de las 8 Estaciones de Patallani** y **Simulador Animado Paso a Paso de Estacionamiento en Paralelo**.

5. **Ruta del Trámite DRTC Puno (`PunoTramiteScreen`)**
   - Checklist persistente desde el Examen Médico Psicosomático hasta el recojo del brevete A-I en Puno.

## Estructura del Proyecto

- `app/src/main/assets/balotario_a1.json`: Banco completo de las 200 preguntas oficiales enriquecidas.
- `app/src/main/assets/signals/`: 67 imágenes oficiales de señales y gráficos viales del MTC.
- `app/src/main/java/pe/puno/brevete/`: Código fuente Android en Kotlin + Jetpack Compose + Room.
- `tools/parse_balotario.py` y `tools/build_dataset.py`: Pipeline reproducible de extracción y validación del PDF oficial del MTC.

## Compilación y Pruebas

```bash
gradle testDebugUnitTest assembleDebug assembleRelease
```

Los APK generados quedan listos para instalar directamente en cualquier celular Android 7.0+ (`minSdk 24`):
- `app/build/outputs/apk/release/app-release.apk`
- `app/build/outputs/apk/debug/app-debug.apk`
