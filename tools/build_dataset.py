"""Enriches the 200 official MTC A-I questions with topics, explanations, tips,
signal codes, and trap flags, then exports them + signal images into Android assets.
"""
import json
import os
import re
import shutil

HERE = os.path.dirname(os.path.abspath(__file__))
RAW_PATH = os.path.join(HERE, "out", "balotario_raw.json")
IMG_SRC = os.path.join(HERE, "out", "img")
ASSETS_DIR = os.path.join(HERE, "..", "app", "src", "main", "assets")
ASSETS_IMG = os.path.join(ASSETS_DIR, "signals")

VALID_TOPICS = {
    "SENALES",
    "CIRCULACION",
    "DOCUMENTOS",
    "PRIORIDAD",
    "SEGURIDAD",
    "MARCAS",
    "VELOCIDAD",
    "SEMAFOROS",
    "DEFINICIONES",
}

# Hand-verified topic + explanation + optional tip for each of the 200 questions.
# Format: id: (topic, signal_code, explanation, tip)
META = {
    1: ("CIRCULACION", "", "En la vía pública solo está permitido recoger o dejar pasajeros en los paraderos o lugares autorizados por la autoridad competente, sin obstaculizar la circulación.", "Solo embarca o desembarca en paraderos autorizados."),
    2: ("CIRCULACION", "", "Tanto conductores como peatones deben obedecer las señales y semáforos, pero las indicaciones del efectivo de la Policía Nacional asignado al tránsito prevalecen sobre cualquier dispositivo.", "Policía de tránsito manda sobre semáforos y señales."),
    3: ("SENALES", "R-6", "Según el Manual de Dispositivos de Control del Tránsito, la señal reglamentaria R-6 prohíbe girar a la izquierda e incluye implícitamente la prohibición de girar en U.", "R-6 prohíbe izquierda y también giro en U."),
    4: ("SENALES", "R-3", "La señal reglamentaria R-3 (flecha recta dentro de círculo rojo) obliga al conductor a circular únicamente de frente en la intersección.", "R-3 = dirección obligatoria de frente."),
    5: ("MARCAS", "", "La línea central amarilla separa sentidos opuestos; al ser discontinua (segmentada), permite cruzar al carril contrario para adelantar únicamente cuando sea seguro.", "Amarilla = doble sentido; discontinua = sí puedes adelantar con seguridad."),
    6: ("SEMAFOROS", "", "La luz ámbar advierte el cambio próximo a rojo: debes detenerte antes de la línea de parada salvo que estés tan cerca que frenar bruscamente sea peligroso.", "Ámbar = prevención y frenar antes de la intersección, nunca acelerar."),
    7: ("SEMAFOROS", "", "El Reglamento Nacional de Tránsito define los tres colores del semáforo exactamente como: rojo (detención), ámbar o amarillo (prevención) y verde (paso).", "Rojo: detención | Ámbar: prevención | Verde: paso."),
    8: ("SEMAFOROS", "", "Una flecha verde autoriza avanzar con precaución únicamente en el sentido que apunta la flecha y desde el carril asignado a ese giro.", "Flecha verde = solo ese giro y desde su carril."),
    9: ("SENALES", "R-53", "La señal R-53 ('No bloquear cruce') prohíbe ingresar o quedar detenido dentro del área de una intersección aun con luz verde si no hay espacio al otro lado.", "R-53 = no quedarse atrapado bloqueando el cruce."),
    10: ("SEMAFOROS", "", "La luz circular verde permite avanzar de frente o a la derecha, mientras que la flecha roja hacia la izquierda prohíbe expresamente girar en ese sentido.", "Respeta cada luz según la maniobra: flecha roja bloquea ese giro."),
    11: ("SEMAFOROS", "", "El semáforo en ámbar intermitente indica precaución con preferencia de paso (bajar velocidad y cruzar con cuidado); en cambio, el rojo intermitente equivale a un PARE.", "Ámbar intermitente = precaución con preferencia; Rojo intermitente = PARE."),
    12: ("SEMAFOROS", "", "Sí: la luz roja intermitente tiene exactamente el mismo valor legal que una señal de PARE, obligando a detener el vehículo por completo antes de reiniciar la marcha.", "Rojo intermitente = PARE total obligatorio."),
    13: ("CIRCULACION", "", "Para girar a la izquierda debes activar la direccional izquierda con anticipación (mínimo 20 m en ciudad) y ubicarte previamente en el carril extremo izquierdo.", "Giro a la izquierda = direccional + carril izquierdo con antelación."),
    14: ("CIRCULACION", "", "Todo cambio de carril exige primero señalizar con la luz direccional correspondiente, verificar por espejos y punto ciego una brecha segura y luego desplazarse.", "Espejo → Direccional → Brecha segura → Maniobra."),
    15: ("PRIORIDAD", "", "Los trenes o vehículos ferroviarios siempre gozan de prioridad absoluta en los cruces a nivel debido a su gran masa y distancia de frenado.", "El tren siempre tiene preferencia absoluta."),
    16: ("CIRCULACION", "", "Las órdenes del efectivo de la Policía de Tránsito prevalecen sobre las luces del semáforo y las señales viales (Art. 57 RNT). Si te ordena avanzar en rojo, debes avanzar con cuidado.", "La orden del policía supera a la luz roja del semáforo."),
    17: ("CIRCULACION", "", "El RNT prohíbe estacionar en curvas, intersecciones y frente a entradas de garajes o cuarteles/comisarías porque bloquea la visibilidad, el tránsito o salidas de emergencia.", "Prohibido estacionar en curvas, cruces y cocheras."),
    18: ("SENALES", "R-29", "La señal reglamentaria R-29 (corneta tachada en círculo rojo) prohíbe tocar la bocina o claxon en general en la zona señalizada (como hospitales o colegios).", "R-29 = prohibido el uso de la bocina (sin importar si es ciudad o carretera)."),
    19: ("DOCUMENTOS", "", "Conducir sin haber obtenido nunca licencia de conducir (infracción muy grave M03) conlleva multa de 50 % de la UIT e inhabilitación por 3 años para obtenerla.", "Infracción M03 (sin brevete) = multa + 3 años inhabilitado."),
    20: ("CIRCULACION", "", "Cuando otro conductor inicia la maniobra para adelantarte, estás obligado a mantener o moderar tu velocidad sin aumentarla para permitirle volver al carril con seguridad.", "Si te adelantan, jamás aceleres."),
    21: ("VELOCIDAD", "", "En el Perú rigen tanto límites máximos como límites mínimos de velocidad (la mitad del máximo de la vía) para evitar accidentes por exceso o por obstrucción.", "Debes respetar velocidad máxima y también mínima."),
    22: ("CIRCULACION", "", "En vías urbanas iluminadas durante la noche es obligatorio usar luces bajas para no encandilar a otros conductores ni peatones.", "Ciudad de noche = siempre luces bajas."),
    23: ("DOCUMENTOS", "", "El SOAT brinda cobertura médica e indemnizatoria inmediata tanto a los ocupantes del vehículo asegurado como a cualquier peatón o tercero afectado, sin investigar culpabilidad.", "SOAT cubre a ocupantes y también a terceros no ocupantes."),
    24: ("DOCUMENTOS", "", "Para circular por vías públicas terrestres es obligatorio contar con el SOAT vigente (o AFOCAT en transporte regional autorizado), no bastando un seguro privado común.", "El único seguro obligatorio universal para particulares es el SOAT."),
    25: ("PRIORIDAD", "", "Los vehículos de emergencia (ambulancias, bomberos, policía) solo tienen prioridad legal cuando accionan simultáneamente sus señales audibles (sirena) y visibles (circulina).", "Emergencia con prioridad = sirena + luces encendidas a la vez."),
    26: ("PRIORIDAD", "", "Ante una movilidad escolar detenida subiendo o bajando niños, debes detenerte por completo y esperar a que termine la operación por la alta imprevisibilidad infantil.", "Movilidad escolar dejando niños = detención total."),
    27: ("SEGURIDAD", "", "Los triángulos rojos reflectivos colocados en la calzada advierten con anticipación que más adelante hay un vehículo averiado o inmovilizado por emergencia.", "Triángulo rojo = vehículo inmovilizado en la vía."),
    28: ("SENALES", "P-22C", "La señal preventiva P-22C (fondo amarillo con flecha que incorpora un carril lateral) advierte la proximidad de un carril adicional en el mismo sentido.", "P-22C = se añade un carril adicional."),
    29: ("CIRCULACION", "", "Las luces intermitentes de emergencia (hazard) solo se usan al detenerse en zonas de riesgo, averías o maniobras peligrosas, nunca para girar ni circular de frente.", "Luces de emergencia = solo avería, parada peligrosa o riesgo."),
    30: ("PRIORIDAD", "", "En una intersección no señalizada entre dos vías de igual jerarquía, la vía de doble sentido tiene preferencia de paso sobre la vía de un solo sentido.", "Sin señales y misma categoría: doble sentido gana a un solo sentido."),
    31: ("PRIORIDAD", "R-1", "Frente a una señal de PARE (vertical u horizontal) es obligatorio detener las ruedas a cero km/h antes de la línea de parada, ceder el paso y recién avanzar.", "PARE = detención total (0 km/h), aunque no venga nadie."),
    32: ("SENALES", "P-1A / P-2A", "En la familia de curvas preventivas, P-1A (flecha en ángulo recto) advierte curva pronunciada a la derecha, mientras que P-2A (flecha arqueada) advierte curva suave a la derecha.", "P-1 = pronunciada (ángulo cerrado); P-2 = suave."),
    33: ("SENALES", "R-30F", "La señal R-30F muestra un límite de velocidad junto a una flecha curva, regulando la velocidad máxima permitida específicamente al tomar la curva.", "R-30F = velocidad máxima en curva."),
    34: ("CIRCULACION", "", "Para advertir reducción de velocidad o detención se usan las luces de freno/intermitentes y, si fallan (fuerza mayor), el brazo izquierdo doblado hacia abajo fuera de la ventana.", "Brazo izquierdo hacia abajo = frenar o detenerse."),
    35: ("PRIORIDAD", "", "En una intersección sin señales ni semáforos entre vías de igual categoría, si dos vehículos llegan al mismo tiempo, tiene preferencia el que se aproxima por la derecha del otro.", "Cruce sin señales y llegada simultánea: cede a tu derecha."),
    36: ("PRIORIDAD", "", "Si la llegada no es simultánea en una intersección sin señalizar, tiene prioridad de paso el vehículo que ya ingresó primero al área de la intersección.", "Quien ya entró primero al cruce no regulado tiene paso."),
    37: ("PRIORIDAD", "", "En un óvalo o rotonda, siempre tiene preferencia de paso el vehículo que ya se encuentra circulando dentro de ella frente al que intenta ingresar.", "Dentro del óvalo siempre tiene prioridad."),
    38: ("CIRCULACION", "", "Por regla general, todo adelantamiento a otro vehículo en movimiento se realiza por el carril izquierdo y luego se retorna al carril original con direccional.", "Se adelanta siempre por la izquierda."),
    39: ("SEGURIDAD", "", "Muchos medicamentos (como antihistamínicos o relajantes) provocan somnolencia y reducen los reflejos al igual que el alcohol; si sientes sueño, no debes conducir.", "Con sueño por medicamentos = prohibido manejar."),
    40: ("DOCUMENTOS", "", "Al conducir debes portar y mostrar cuando la PNP lo pida: DNI, Licencia vigente, Tarjeta de Identificación Vehicular (TIV/TIVE) y SOAT vigente (físico o electrónico) y CITV si aplica.", "Documentos básicos: DNI, Brevete, Tarjeta Vehicular y SOAT."),
    41: ("PRIORIDAD", "", "En cuestas estrechas donde solo cabe un vehículo, el que sube (asciende) tiene preferencia de paso porque arrancar en subida o retroceder hacia arriba/abajo es más riesgoso para él.", "En pendiente estrecha, el que SUBE tiene preferencia."),
    42: ("CIRCULACION", "", "La luz direccional debe encenderse con anticipación y mantenerse activa durante toda la maniobra de giro o cambio de carril hasta haberla terminado por completo.", "Señaliza antes y durante toda la maniobra."),
    43: ("CIRCULACION", "", "Circular en neutro ('en coche' o punto muerto) está prohibido porque pierdes el freno de motor y el control de tracción del vehículo, especialmente en bajadas.", "Jamás bajes ni conduzcas en neutro (infracción grave)."),
    44: ("CIRCULACION", "", "Si fallan las direccionales, las señales manuales con el brazo izquierdo son: hacia arriba en ángulo recto = giro a la derecha; extendido horizontal = izquierda; hacia abajo = frenar.", "Brazo izquierdo doblado hacia ARRIBA = giro a la DERECHA."),
    45: ("DOCUMENTOS", "", "Una licencia vencida carece de validez legal desde el día siguiente a su vencimiento (no existe período de gracia de 90 días para seguir manejando).", "Brevete vencido = prohibido conducir desde el día 1."),
    46: ("DOCUMENTOS", "", "En el Perú el sistema por puntos parte de cero y cada infracción firme SUMA puntos en contra en el récord del conductor (leves 1-20, graves 20-50, muy graves 50-100).", "En Perú las papeletas SUMAN puntos (empiezas en 0, tope 100)."),
    47: ("DOCUMENTOS", "", "Al acumular 100 puntos firmes en un lapso de 24 meses por primera vez, se aplica la suspensión de la licencia por 6 meses (1 año la segunda vez y cancelación definitiva la tercera).", "100 puntos en 24 meses (1.ª vez) = suspensión de licencia."),
    48: ("DEFINICIONES", "", "El RNT define 'carril' como la franja longitudinal en que puede estar dividida la calzada, con ancho suficiente para la circulación de una fila de vehículos.", "Carril = espacio de la calzada para una fila de vehículos."),
    49: ("MARCAS", "", "La línea de parada es la marca blanca transversal pintada antes de un cruce o paso peatonal que señala el límite exacto antes del cual debe detenerse el vehículo.", "Línea de parada = límite transversal donde debes frenar."),
    50: ("SENALES", "P-17A", "La señal preventiva P-17A muestra ambos bordes de la vía estrechándose simétricamente, advirtiendo una reducción del ancho de la calzada en ambos lados.", "P-17A = angostamiento de calzada a ambos lados."),
    51: ("MARCAS", "", "En la doble línea central mixta (una continua y otra discontinua), cada conductor obedece la línea más cercana a su carril: discontinua permite adelantar; continua lo prohíbe.", "Mira solo la línea pegada a tu carril."),
    52: ("DEFINICIONES", "", "La zona rígida (generalmente demarcada con sardinel pintado de amarillo) es el tramo de la vía donde está prohibido el estacionamiento de vehículos las 24 horas.", "Zona rígida = prohibido estacionar (sí se puede circular)."),
    53: ("CIRCULACION", "", "Cuando el efectivo policial de tránsito está de frente o de espaldas hacia tu carril equivale a luz roja (obligación de detenerse); si está de perfil equivale a luz verde.", "Policía de frente o espaldas = PARE; de perfil = pase."),
    54: ("VELOCIDAD", "", "Nota oficial del balotario MTC A-I: la respuesta registrada en el balotario vigente es 40 km/h para calles y jirones cuando no exista señalización específica.", "En el balotario oficial A-I: calles y jirones = 40 km/h."),
    55: ("VELOCIDAD", "", "Nota oficial del balotario MTC A-I: la respuesta registrada en el balotario vigente para avenidas sin señalización específica es 60 km/h.", "En el balotario oficial A-I: avenidas = 60 km/h."),
    56: ("VELOCIDAD", "", "En vías expresas urbanas sin señal específica, el límite máximo general del balotario oficial es de 80 km/h.", "Vías expresas urbanas = 80 km/h."),
    57: ("VELOCIDAD", "", "En zonas escolares y frente a hospitales, el límite máximo de velocidad establecido en el Reglamento y en el balotario oficial es de 30 km/h.", "Zona escolar u hospital = máximo 30 km/h."),
    58: ("VELOCIDAD", "", "En carreteras sin señalización específica, el límite máximo para automóviles, camionetas y motocicletas es de 100 km/h (90 km/h para buses y 80 km/h para carga).", "Carretera para autos y camionetas = 100 km/h."),
    59: ("VELOCIDAD", "", "El límite mínimo de velocidad tanto en ciudad como en carretera, salvo señal distinta, es exactamente la mitad de la velocidad máxima fijada para esa vía.", "Velocidad mínima = mitad de la máxima de esa vía."),
    60: ("DOCUMENTOS", "", "Conducir ebrio o drogado (o negarse al dosaje) y además participar en un accidente de tránsito (infracción M01) acarrea multa (100 % UIT), cancelación del brevete e inhabilitación definitiva.", "Ebriedad CON accidente (M01) = multa + cancelación e inhabilitación definitiva."),
    61: ("DOCUMENTOS", "", "Conducir superando el límite legal de alcohol (0.5 g/L para particulares) sin causar accidente (infracción M02) se sanciona con multa (50 % UIT) y suspensión de la licencia por 3 años.", "Ebriedad SIN accidente (M02) = multa + suspensión por 3 años."),
    62: ("DOCUMENTOS", "", "Una vez que un vehículo particular M1 cumple la antigüedad exigida, su Inspección Técnica Vehicular (CITV) debe renovarse con frecuencia anual (cada año).", "Vehículo particular pasa revisión técnica cada 1 año."),
    63: ("DOCUMENTOS", "", "Los automóviles particulares de categoría M1 (hasta 9 asientos) pasan su primera inspección técnica vehicular a partir del cuarto año contado desde el año siguiente al de fabricación.", "Auto particular M1: primera revisión al 4.° año; luego anual."),
    64: ("DOCUMENTOS", "", "El Seguro Obligatorio de Accidentes de Tránsito (SOAT) tiene una vigencia estándar de 1 año (12 meses) a nivel nacional.", "Vigencia del SOAT = 1 año."),
    65: ("SEGURIDAD", "", "Ante todo accidente de tránsito es obligatorio comunicar el siniestro de inmediato a la aseguradora del SOAT y dejar constancia en la comisaría PNP más cercana.", "Accidente = avisar al seguro (SOAT) + comisaría PNP más cercana."),
    66: ("DOCUMENTOS", "", "Las restricciones impresas en el brevete (como uso obligatorio de lentes correctores o vehículo automático) son de cumplimiento obligatorio; incumplirlas es infracción muy grave.", "Restricciones del brevete (ej. lentes) son obligatorias."),
    67: ("SENALES", "P-33A", "La señal preventiva P-33A (rombo amarillo con giba convexa) advierte la proximidad de un reductor de velocidad tipo resalto ('rompemuelles').", "P-33A = resalto o rompemuelles; P-34 = badén (hundimiento)."),
    68: ("SEGURIDAD", "", "Si tu vehículo sufre una falla mecánica en marcha, lo primero es encender las luces intermitentes de emergencia para alertar a los demás mientras te orillas a la berma.", "Avería en marcha = activa intermitentes de emergencia al instante."),
    69: ("CIRCULACION", "", "Está prohibido usar el claxon para avisar que vas a adelantar; para ello se utilizan las luces direccionales o un breve destello de luces (cambio de luces).", "No se usa bocina para adelantar; usa luces."),
    70: ("PRIORIDAD", "", "Una ambulancia que circula sin sirena y sin luces de emergencia encendidas no se encuentra en servicio de urgencia, por lo que circula como cualquier otro vehículo.", "Sin sirena ni circulina = no tiene prioridad especial."),
    71: ("SEMAFOROS", "", "Aunque tu semáforo cambie a verde, debes esperar a que los peatones o vehículos que quedaron rezagados del ciclo anterior terminen de despejar la intersección.", "Verde no da derecho a atropellar ni bloquear a quien aún despeja el cruce."),
    72: ("MARCAS", "", "Regla clave de demarcación horizontal: las líneas amarillas separan flujos en sentidos opuestos, mientras que las líneas blancas separan carriles que van en el mismo sentido.", "Amarillo = sentidos opuestos | Blanco = mismo sentido."),
    73: ("PRIORIDAD", "", "Los escolares merecen máxima protección como usuarios vulnerables: aunque crucen fuera del paso peatonal, el conductor debe detenerse y cederles el paso.", "Ante escolares cruzando, siempre para y cede el paso."),
    74: ("VELOCIDAD", "", "Al aproximarse a una zona escolar en horario de clases o actividad, es obligatorio reducir la velocidad a un máximo de 30 km/h.", "Zona escolar = bajar a 30 km/h."),
    75: ("SENALES", "", "Las señales reguladoras o de reglamentación (código R-, generalmente circulares con borde rojo) notifican obligaciones, limitaciones y prohibiciones cuyo incumplimiento es infracción.", "Reguladoras (R-) = prohíben, limitan u obligan."),
    76: ("SENALES", "", "Las señales preventivas (código P-, forma de rombo con fondo amarillo y símbolo negro) advierten con anticipación la existencia y naturaleza de un peligro en la vía.", "Preventivas (P-) = rombo amarillo que advierte peligro."),
    77: ("DOCUMENTOS", "", "Pasarse un PARE sin detenerse totalmente, arrojar objetos a la vía y tocar el claxon innecesariamente son todas infracciones sancionadas en el Reglamento Nacional de Tránsito.", "Las tres conductas son infracciones de tránsito."),
    78: ("PRIORIDAD", "R-2", "Ante una señal de CEDA EL PASO (R-2, triángulo invertido), debes reducir la velocidad, detenerte si vienen peatones o vehículos por la vía prioritaria y cederles el paso.", "CEDA EL PASO = baja velocidad y para solo si viene alguien."),
    79: ("CIRCULACION", "", "Está prohibido conducir sin SOAT, circular en retroceso salvo para estacionar o casos indispensables, y manejar un vehículo con una categoría de licencia que no le corresponde.", "Sin SOAT, en reversa injustificada o sin categoría = todo prohibido."),
    80: ("PRIORIDAD", "", "En todo paso peatonal (cebra) de una intersección no semaforizada, el peatón goza de prioridad absoluta y el conductor debe detener el vehículo para dejarlo cruzar.", "Peatón en crucero peatonal = detenerse y ceder el paso."),
    81: ("SEGURIDAD", "", "El cinturón de seguridad es obligatorio para conductor y copiloto, y también para todos los ocupantes de los asientos traseros cuando el vehículo los trae de fábrica o por norma.", "Cinturón obligatorio adelante y también atrás."),
    82: ("CIRCULACION", "", "En vías multicarril del mismo sentido, el tránsito lento debe mantenerse siempre en el carril derecho, dejando el carril izquierdo para circular a mayor velocidad o adelantar.", "Lento a la derecha; rápido o adelantamiento a la izquierda."),
    83: ("CIRCULACION", "", "Según el Art. 98 del RNT, el claxon o bocina solo puede emplearse de forma excepcional para evitar una situación peligrosa o accidente inminente.", "Bocina = únicamente para evitar un peligro inminente."),
    84: ("MARCAS", "", "Una línea blanca continua longitudinal prohíbe cambiar de carril o cruzarla, admitiendo solo excepciones justificadas (como esquivar un obstáculo inmovilizado o emergencia).", "Blanca continua = prohibido cambiar de carril salvo excepción de emergencia."),
    85: ("SEGURIDAD", "", "Un vehículo particular solo puede llevar tantas personas como asientos figuren en su Tarjeta de Identificación Vehicular, con la única excepción legal del texto del RNT sobre niños en brazos atrás.", "Máximo de pasajeros = asientos en la tarjeta vehicular."),
    86: ("SEGURIDAD", "", "Al cargar combustible en un grifo es obligatorio apagar el motor, luces y celulares, y abstenerse estrictamente de fumar tanto el conductor como los acompañantes.", "En el grifo: motor apagado y prohibido fumar."),
    87: ("SEGURIDAD", "", "Está terminantemente prohibido remolcar o llevar sujetos del vehículo a ciclistas, patinadores o motociclistas por el altísimo riesgo mortal de caída y aplastamiento.", "Jamás lleves a un ciclista sujetado de tu auto."),
    88: ("CIRCULACION", "", "Las carreras de velocidad en la vía pública ('piques') son una infracción muy grave; solo pueden realizarse en autódromos o circuitos cerrados autorizados oficialmente.", "Carreras solo en autódromos autorizados, nunca en calles."),
    89: ("DOCUMENTOS", "", "Circular con puertas/capot/maletera abiertos, entorpecer el carril izquierdo a baja velocidad o manejar con el motor apagado o en neutro constituyen infracciones al RNT.", "Puertas abiertas, lento a la izquierda o en neutro = todas infracciones."),
    90: ("MARCAS", "", "La señalización horizontal (marcas en el pavimento) cumple tres funciones esenciales: reglamentar la circulación, advertir peligros y guiar a los usuarios en la vía.", "Marcas en el pavimento: reglamentan, advierten y guían."),
    91: ("MARCAS", "", "Las demarcaciones de color azul en el pavimento complementan señales informativas especiales, como los espacios reservados para personas con movilidad reducida.", "Pavimento azul = zonas reservadas/informativas (ej. discapacidad)."),
    92: ("MARCAS", "", "Una línea central amarilla continua indica separación de sentidos opuestos con prohibición absoluta de cruzar al carril contrario para adelantar o girar.", "Amarilla continua = prohibido cruzar al carril opuesto."),
    93: ("MARCAS", "", "Las flechas oblicuas o inclinadas pintadas en el carril advierten que ese carril está por terminar o cerrarse, obligando a incorporarse con precaución al carril indicado (izquierdo).", "Flechas inclinadas en tu carril = cámbiate con cuidado hacia donde apuntan."),
    94: ("SEGURIDAD", "", "Todo conductor intervenido está legalmente obligado a someterse a la prueba de alcoholemia cuando la Policía de Tránsito lo solicite; negarse acarrea la máxima sanción.", "Negarse al alcoholímetro se sanciona igual o peor que dar positivo."),
    95: ("PRIORIDAD", "", "Detenerse por completo ante una señal de PARE aun cuando la vía transversal esté vacía NO es una infracción: al contrario, es exactamente la conducta correcta y obligatoria.", "Ojo con el 'NO es infracción': parar en PARE siempre es lo correcto."),
    96: ("PRIORIDAD", "", "Al salir de una cochera o inmueble privado hacia la calle, careces de preferencia: debes ceder el paso primero a los peatones de la vereda y luego a los vehículos de la calzada.", "Al salir de cochera, cedes paso a peatones y a vehículos."),
    97: ("MARCAS", "", "La línea blanca continua de borde de calzada delimita el carril derecho respecto a la berma; no debe cruzarse salvo detención por emergencia o avería.", "Línea blanca de borde = separa calzada de la berma (solo emergencia)."),
    98: ("CIRCULACION", "", "Con neblina nocturna debes encender las luces bajas junto con los faros rompenieblas; nunca uses luces altas porque las gotas de niebla reflejan el haz y te encandilan.", "En neblina: luces bajas + rompenieblas (jamás luces altas)."),
    99: ("MARCAS", "", "En el gráfico, el vehículo rojo tiene de su lado la línea amarilla continua del eje central, por lo que tiene prohibido cruzar al otro carril para adelantar al auto azul.", "Si de tu lado la línea amarilla es continua, no puedes adelantar."),
    100: ("SENALES", "R-17", "La señal reglamentaria R-17 (silueta frontal de automóvil dentro de círculo rojo tachado) prohíbe la circulación de toda clase de vehículos automotores.", "R-17 = prohibida la circulación de vehículos automotores."),
    101: ("SENALES", "R-4", "La señal R-4 ('No entre', círculo rojo con franja horizontal blanca) indica que la vía a la que pretendes ingresar es de sentido contrario y está prohibido entrar.", "R-4 = sentido contrario, prohibido ingresar."),
    102: ("SENALES", "P-36", "La señal preventiva P-36 (auto con huellas zigzagueantes sobre rombo amarillo) advierte que el pavimento puede tornarse resbaladizo o deslizante.", "P-36 = superficie deslizante."),
    103: ("SENALES", "R-14", "La señal reglamentaria R-14 ('Sentido de tránsito', flecha blanca sobre rectángulo negro/rojo) obliga a circular únicamente en el sentido que señala la flecha.", "R-14 = circular solo en el sentido de la flecha."),
    104: ("SENALES", "R-11A", "En la señal R-11a se observan tres carriles donde el izquierdo va en sentido contrario y los dos derechos tienen flecha hacia arriba, indicando que puedes usar los dos de la derecha.", "R-11a = vía de 3 carriles, dos habilitados a tu derecha."),
    105: ("SENALES", "R-30C", "La señal R-30c incluye una flecha diagonal de salida junto a '50 km/h', regulando la velocidad máxima obligatoria al tomar la rampa o vía de salida.", "R-30c = velocidad máxima de 50 km/h al salir de la vía."),
    106: ("SENALES", "R-5-4", "La señal R-5-4 muestra dos flechas curvas opuestas que no se entrecruzan, indicando giros tangentes a la izquierda permitidos en ambos sentidos de la intersección.", "R-5-4 = giros tangentes a la izquierda en ambos sentidos."),
    107: ("SENALES", "R-9", "La señal R-9 muestra la flecha en 'U' dentro de un círculo rojo SIN barra diagonal tachándola, por lo que autoriza expresamente el giro en U (R-10 es la que lo prohíbe).", "Sin línea diagonal roja = permitido (R-9 permite giro en U)."),
    108: ("SENALES", "R-5-2", "La señal reglamentaria de control de carril R-5-2 (flecha bifurcada de frente y a la izquierda) indica que desde ese carril puedes seguir de frente o voltear a la izquierda.", "R-5-2 = carril para seguir de frente o girar a la izquierda."),
    109: ("SENALES", "R-20", "La señal R-20 ('Peatones a la izquierda') obliga a los peatones en carreteras o vías sin vereda a caminar por el lado izquierdo, de frente al tránsito vehicular para verlo venir.", "R-20 = peatones deben caminar por la izquierda."),
    110: ("SENALES", "R-40", "La señal R-40 muestra un faro proyectando haces inclinados hacia abajo dentro de un círculo rojo, obligando a circular con las luces bajas encendidas.", "R-40 = obligación de circular con luces bajas."),
    111: ("SENALES", "R-48", "La señal reglamentaria R-48 delimita una zona reservada exclusivamente para operaciones de carga y descarga de mercancías.", "R-48 = zona de carga y descarga."),
    112: ("SENALES", "R-49", "La señal R-49 muestra dos autos separados por flechas horizontales entre ellos, ordenando mantener la distancia prudencial de seguridad respecto al vehículo que va delante.", "R-49 = mantener distancia de seguridad entre vehículos."),
    113: ("SENALES", "R-50", "En tramos angostos de un solo carril, la señal R-50 tiene la flecha roja en tu sentido y negra en el opuesto: indica que NO tienes preferencia y debes ceder el paso al frente.", "R-50: flecha roja de tu lado = tú esperas y cedes el paso."),
    114: ("SENALES", "R-5-1", "Toda señal con código 'R-' sin barra roja tachada (como R-5-1, carril exclusivo de giro a la izquierda) es una señal reglamentaria de obligación.", "Código R sin tachado = señal reglamentaria de obligación."),
    115: ("SENALES", "P-3A", "La señal preventiva P-3a (trazos en ángulos rectos primero a la derecha y luego a la izquierda) advierte una curva y contracurva pronunciada hacia la derecha.", "P-3a = curva y contracurva pronunciada a la derecha (ángulos rectos)."),
    116: ("SENALES", "P-5-1A", "La señal P-5-1a muestra tres o más curvas sucesivas iniciando hacia la izquierda, advirtiendo la proximidad de un camino sinuoso a la izquierda.", "P-5-1a = camino sinuoso que empieza hacia la izquierda."),
    117: ("SENALES", "P-61", "El delineador chevron P-61 (flecha negra sobre fondo amarillo) se instala en el borde exterior de una curva horizontal para guiar visualmente al conductor mientras la recorre.", "P-61 = delineador chevron dentro de una curva horizontal."),
    118: ("SENALES", "P-34", "La señal preventiva P-34 muestra una depresión cóncava en el perfil de la vía, advirtiendo la proximidad de un badén (a diferencia del resalto convexo P-33A).", "P-34 (hundido) = badén | P-33A (elevado) = resalto."),
    119: ("SENALES", "P-60", "Aunque su forma es rectangular con franjas diagonales amarillas y negras ('obstáculo'), lleva el código P-60 porque pertenece al grupo de señales preventivas.", "Empieza con 'P-' (P-60) = es señal preventiva."),
    120: ("SENALES", "P-46", "La serie de ciclistas tiene tres variantes: P-46 (solo bicicleta) indica presencia de ciclistas circulando en la vía; P-46a es proximidad a cruce y P-46b ubicación del cruce.", "Sin líneas = en la vía (P-46); 'a' = proximidad; 'b' = ubicación exacta."),
    121: ("SENALES", "P-46A", "La señal P-46a añade líneas segmentadas bajo la bicicleta en rombo amarillo, advirtiendo la proximidad (adelante) de un cruce de ciclovía.", "Sufijo 'a' (P-46a, P-48a, P-49a) = PROXIMIDAD al cruce."),
    122: ("SENALES", "P-46B", "La señal P-46b (color verde limón fluorescente o con líneas del cruce junto a la esquina) marca la ubicación exacta donde se encuentra el cruce de ciclistas.", "Sufijo 'b' (P-46b, P-48b, P-49b) = UBICACIÓN exacta del cruce."),
    123: ("SENALES", "P-48", "La señal P-48 (silueta de peatón sin líneas de cebra) advierte una zona con presencia constante de peatones en o junto a la vía.", "P-48 (sin rayas) = zona con presencia de peatones."),
    124: ("SENALES", "P-48A", "La señal P-48a (peatón caminando hacia líneas de cruce en rombo) advierte con anticipación la proximidad a un cruce peatonal.", "P-48a = proximidad a un cruce peatonal."),
    125: ("SENALES", "P-48B", "La señal P-48b se coloca exactamente en el punto del paso cebra para señalar a los conductores la ubicación precisa del cruce peatonal.", "P-48b = ubicación exacta del cruce peatonal."),
    126: ("SENALES", "P-49", "La señal P-49 (dos escolares caminando sin líneas de calzada) advierte que ingresas a una zona escolar, donde la velocidad máxima baja a 30 km/h.", "P-49 (sin líneas) = zona escolar."),
    127: ("SENALES", "P-49A", "La señal P-49a (dos escolares con líneas de paso) advierte anticipadamente la proximidad a un cruce escolar más adelante.", "P-49a = proximidad a un cruce escolar."),
    128: ("SENALES", "P-49B", "La señal P-49b indica el punto o ubicación exacta en la calzada donde los escolares realizan el cruce.", "P-49b = ubicación exacta de un cruce escolar."),
    129: ("SENALES", "P-50", "La señal preventiva P-50 (silueta de niño corriendo tras una pelota) advierte la cercanía de parques o áreas con niños jugando.", "P-50 = niños jugando."),
    130: ("SENALES", "P-51", "La señal preventiva P-51 (silueta de un tractor) advierte el tránsito o cruce frecuente de maquinaria agrícola lenta en la vía.", "P-51 = maquinaria agrícola en la vía."),
    131: ("SENALES", "P-53", "La señal preventiva P-53 (silueta de vacuno) es muy común en carreteras de Puno y advierte la posible presencia o cruce de animales domésticos/ganado en la vía.", "P-53 = animales en la vía."),
    132: ("SENALES", "P-55", "La señal preventiva P-55 (semáforo tricolor dentro de rombo amarillo) advierte con anticipación la proximidad de una intersección regulada por semáforo.", "P-55 = proximidad a un semáforo."),
    133: ("SENALES", "P-58", "La señal P-58 muestra un octágono rojo de PARE con una flecha hacia arriba dentro de un rombo amarillo: advierte que más adelante encontrarás una señal de PARE.", "P-58 = proximidad a una señal de PARE (prepara la frenada)."),
    134: ("SENALES", "P-59", "La señal P-59 muestra un triángulo invertido con flecha hacia arriba dentro de un rombo amarillo: advierte que más adelante encontrarás una señal de CEDA EL PASO.", "P-59 = proximidad a una señal de CEDA EL PASO."),
    135: ("SENALES", "P-41", "La señal preventiva P-41 (arco negro de entrada sobre rombo amarillo) advierte al conductor que se aproxima a un túnel (donde deberá encender luces bajas).", "P-41 = proximidad a un túnel."),
    136: ("SENALES", "P-45", "La señal preventiva P-45 (silueta de avión inclinado) advierte el vuelo de aviones a baja altura cerca de cabeceras de pista, para evitar sobresaltos por el ruido.", "P-45 = vuelo de aviones a baja altura."),
    137: ("SENALES", "P-52", "La señal preventiva P-52 (camión autobomba en rombo amarillo) advierte que te aproximas a una estación o salida de vehículos de bomberos.", "P-52 = proximidad a salida de vehículos de bomberos."),
    138: ("SENALES", "P-66", "La señal preventiva P-66 (manga de viento inclinada) advierte zonas expuestas a fuertes ráfagas de viento lateral que pueden desestabilizar el vehículo.", "P-66 (manga de viento) = ráfagas de viento lateral."),
    139: ("SENALES", "P-66A", "La señal preventiva P-66a (auto junto a duna/viento con arena sobre la pista) advierte que te acercas a un tramo con arenamiento en la calzada.", "P-66a = zona de arenamiento en la vía."),
    140: ("SENALES", "I-1A", "Esta señal informativa de preseñalización muestra un 'prohibido girar a la izquierda' en el cruce próximo y traza el recorrido alternativo (doblar antes a la derecha) para tomar esa avenida.", "Indica la ruta alternativa antes del cruce porque adelante no se puede girar a la izquierda."),
    141: ("SENALES", "I-1B", "Esta señal informativa tipo 'oreja' o vuelta a la manzana indica que para ir a la izquierda debes cruzar primero la intersección de frente y luego girar tres veces a la derecha alrededor de la cuadra.", "Cruza primero la intersección y da la vuelta a la manzana."),
    142: ("SENALES", "I-14", "La señal informativa de servicios generales I-14 (cama blanca con una cruz o letra H sobre fondo azul) indica la ubicación o cercanía de un hospital o centro médico.", "I-14 = Hospital (el hospedaje muestra solo una cama sin cruz)."),
    143: ("SENALES", "I-31", "La señal informativa I-31 indica la proximidad de una bahía o zona de detención/estacionamiento destinada exclusivamente para casos de emergencia en carretera.", "I-31 = proximidad de estacionamiento para emergencias."),
    144: ("SENALES", "I-9", "La señal informativa I-9 informa al conductor que está ingresando o circulando junto a una zona militar (donde suelen regir restricciones de parada o velocidad).", "I-9 = zona militar."),
    145: ("SENALES", "I-18", "La señal de servicios generales I-18 (llave inglesa negra sobre recuadro blanco con marco azul) indica la cercanía de un taller o servicio mecánico automotriz.", "I-18 (llave inglesa) = servicio mecánico."),
    146: ("SENALES", "I-19", "La señal de servicios generales I-19 (surtidor de gasolina) informa la cercanía de una estación de servicio o grifo de combustible.", "I-19 (surtidor) = cercanía a un grifo."),
    147: ("SENALES", "I-20", "La señal de servicios generales I-20 (neumático o llanta) informa la cercanía de un taller de reparación de neumáticos o llantería.", "I-20 (llanta) = cercanía a una llantería."),
    148: ("SENALES", "R-16A", "La señal R-16a muestra los dos autos de 'prohibido adelantar' en gris atravesados por una banda diagonal negra/gris, indicando el FIN de la prohibición de adelantar.", "Sufijo 'a' con franja negra/gris en R-16a = FIN de prohibido adelantar."),
    149: ("SEGURIDAD", "", "La conducción responsable en la vía pública se fundamenta en tres pilares: el valor supremo de la vida, el respeto a la integridad de los demás y el acatamiento a la autoridad.", "Vida + integridad de todos + respeto a la autoridad."),
    150: ("SEGURIDAD", "", "El Reglamento reconoce como usuarios vulnerables con protección prioritaria a peatones, niños, adultos mayores, personas con movilidad reducida y ciclistas.", "Usuarios vulnerables incluye peatones, niños, ancianos, discapacidad y ciclistas."),
    151: ("SENALES", "P-61", "Los paneles P-61 con puntas de flecha negras sobre fondo amarillo retroreflectivo son delineadores de curva horizontal que guían la trayectoria del conductor.", "P-61 = delineadores de curva que guían al conductor."),
    152: ("DOCUMENTOS", "", "La licencia particular Clase A - Categoría I habilita para conducir vehículos particulares de categorías M1 (sedán, SUV, hatchback), M2 particulares y N1 (pick-up/furgón liviano), nunca volquetes, buses ni motos.", "A-I = autos y camionetas particulares (ej. automóvil sedán)."),
    153: ("CIRCULACION", "", "Por regla debes llevar ambas manos en el volante, permitiéndose retirar una mano únicamente por el instante necesario para pasar cambios o accionar comandos del vehículo.", "Ambas manos al volante, salvo el instante de meter cambio o comando."),
    154: ("SEGURIDAD", "", "Según el RNT, todo conductor está legalmente OBLIGADO a SOMETERSE a las pruebas de alcoholemia o toxicológicas que requiera la Policía de Tránsito.", "Siempre OBLIGADO a SOMETERSE al dosaje/alcoholímetro."),
    155: ("DOCUMENTOS", "", "Si un conductor presenta una discapacidad física evidente que no consta en las restricciones de su brevete, la PNP lo interviene y la autoridad emisora dispone su reexaminación médica.", "Discapacidad no registrada en brevete = intervención PNP y reexaminación."),
    156: ("DOCUMENTOS", "", "Sí puede obtener licencia particular toda persona cuya discapacidad física pueda compensarse con prótesis, lentes, audífonos o adaptaciones del vehículo consignadas como restricción.", "Sí puede, con el corrector o adaptación indicada en restricciones."),
    157: ("DOCUMENTOS", "", "Excepcionalmente, los mayores de 16 años emancipados (por matrimonio o título oficial que les dé capacidad civil plena) pueden obtener licencia A-I conforme al Reglamento de Licencias.", "Mayores de 16 años con capacidad civil según el Reglamento de Licencias."),
    158: ("CIRCULACION", "", "Todos los usuarios de la vía pública (conductores, peatones y ciclistas) tienen el deber general de respetar los dispositivos de control de tránsito, a la PNP y las normas.", "Usuarios de la vía pública → dispositivos de control de tránsito."),
    159: ("CIRCULACION", "", "En el Perú NO es obligatorio llevar luces bajas las 24 horas en vías urbanas (esa obligación de día aplica en carreteras/red vial nacional); por eso la opción 'c' es la afirmación INCORRECTA.", "Ojo: pide la INCORRECTA. En ciudad no es obligatorio luces bajas de día."),
    160: ("VELOCIDAD", "", "La señalización específica instalada en la vía prevalece siempre sobre la regla general de velocidad: si en una avenida de 60 km/h hay una señal de 50 km/h, debes ir máximo a 50 km/h.", "La señal instalada en la vía manda sobre el límite general."),
    161: ("CIRCULACION", "", "Circular marcha atrás (en retroceso) está prohibido salvo cuando sea estrictamente indispensable para estacionar, incorporarse o salvar un obstáculo donde no se pueda girar.", "Retroceso = prohibido, salvo maniobra estrictamente justificada."),
    162: ("CIRCULACION", "", "De noche en carreteras sin iluminación es obligatorio usar luces altas para ver a distancia, cambiando obligatoriamente a luces bajas antes de cruzarse con otro vehículo para no deslumbrarlo.", "Carretera de noche: luz ALTA, y bajas al cruzarte con otro auto."),
    163: ("PRIORIDAD", "", "Los vehículos de emergencia en cumplimiento urgente de sus funciones están facultados a estacionarse excepcionalmente en zonas prohibidas si ello resulta imprescindible.", "Solo un vehículo de emergencia en servicio imprescindible puede estacionar ahí."),
    164: ("CIRCULACION", "", "En un lugar donde SÍ está permitido estacionar, un vehículo sin conductor pasa a considerarse legalmente abandonado tras permanecer más de 48 horas continuas (24 h en zonas rígidas y 1 h en vías rápidas).", "En lugar permitido = abandono a las 48 horas."),
    165: ("SEGURIDAD", "", "En vehículos particulares la carga transportada jamás debe sobresalir de las dimensiones laterales, delanteras ni posteriores de la carrocería.", "La carga no debe sobrepasar las dimensiones de la carrocería."),
    166: ("SEGURIDAD", "", "Todo motor a combustión emite gases, pero la norma prohíbe circular emitiendo contaminantes o humos en concentraciones que superen los Límites Máximos Permisibles (LMP).", "Prohibido emitir contaminantes por encima del límite máximo legal."),
    167: ("CIRCULACION", "", "Las municipalidades, el MTC o la PNP pueden restringir o cerrar temporal o permanentemente la circulación o el estacionamiento cuando obras, eventos o seguridad vial lo justifiquen.", "La autoridad puede restringir circulación o estacionamiento si se justifica."),
    168: ("CIRCULACION", "", "Al aproximarse otro vehículo de frente en una carretera de noche, debes bajar las luces de altas a bajas a una distancia prudencial para evitar cegar al conductor contrario.", "Auto de frente en carretera nocturna = cambia de altas a bajas."),
    169: ("CIRCULACION", "", "Para detener brevemente el vehículo debes orillarte en el mismo sentido del tránsito, pegado al carril derecho y encendiendo las luces intermitentes de emergencia.", "Detención = sentido de la vía + carril derecho + intermitentes."),
    170: ("SEGURIDAD", "", "Si ocurre un accidente con heridos o daños materiales, los conductores implicados deben detenerse, prestar auxilio y solicitar de inmediato la intervención de la Policía Nacional.", "En accidente con daños, solicita siempre intervención policial."),
    171: ("DOCUMENTOS", "", "Pregunta trampa con doble negación ('NO está obligado a'): como las opciones a, b y c SÍ son obligaciones reales del conductor, la respuesta correcta es 'Ninguna de las alternativas es correcta'.", "¡Trampa! Como a, b y c SÍ son obligatorias, marca 'Ninguna'."),
    172: ("DOCUMENTOS", "", "La Placa Única Nacional de Rodaje es el elemento oficial externo que autoriza al vehículo a circular e identifica legalmente al bien y a su propietario responsable.", "Identifica externamente al vehículo y autoriza su circulación = Placa de Rodaje."),
    173: ("SEGURIDAD", "", "Para comprobar ebriedad o consumo de drogas, el efectivo policial puede exigir pruebas de equilibrio/coordinación, soplar el alcoholímetro y/o pasar examen de sangre (dosaje etílico).", "La PNP puede exigir equilibrio, alcoholímetro y prueba de alcoholemia."),
    174: ("DOCUMENTOS", "", "Sí existe reincidencia en el RNT: cometer exactamente la misma infracción por segunda vez dentro de los 12 meses siguientes duplica el monto de la multa.", "Reincidencia = misma falta dentro de 12 meses → doble multa."),
    175: ("DOCUMENTOS", "", "El plazo de reincidencia previsto en el Reglamento Nacional de Tránsito para sancionar con el doble de la multa es dentro de los 12 meses desde que quedó firme la sanción anterior.", "Plazo de reincidencia en tránsito = 12 meses."),
    176: ("DOCUMENTOS", "", "Mientras una licencia está suspendida, el infractor está inhabilitado para realizar cualquier trámite de duplicado, revalidación o recategorización; por tanto, 'Ninguna es correcta'.", "Con licencia suspendida no puedes duplicar, revalidar ni recategorizar."),
    177: ("SENALES", "", "Dentro de las señales informativas (fondo azul con recuadro blanco), las 'señales de servicios generales' indican grifos, hospitales, talleres, restaurantes, hospedajes o teléfonos.", "Grifo, hospital, taller, hotel = señales de servicios generales."),
    178: ("DOCUMENTOS", "", "Tramitar maliciosamente un duplicado cuando tu brevete ha sido retenido o suspendido por la autoridad es una infracción muy grave que acarrea multa e inhabilitación.", "Pedir duplicado de brevete retenido = sí es infracción grave/muy grave."),
    179: ("MARCAS", "", "Las marcas pintadas sobre la pista conforman la señalización HORIZONTAL y sirven para REGLAMENTAR, encauzar y advertir la circulación vehicular y peatonal.", "Marcas en el pavimento = señalización horizontal para reglamentar."),
    180: ("DEFINICIONES", "", "Analogía vial: así como el ciclista circula por la ciclovía (y el peatón por la acera), el espacio de la vía destinado al conductor de un vehículo automotor es la calzada.", "Peatón → acera | Ciclista → ciclovía | Conductor → calzada."),
    181: ("SENALES", "P-15", "La señal preventiva P-15 (tres flechas curvas girando en círculo dentro de un rombo amarillo) advierte la proximidad de una intersección rotatoria (óvalo o rotonda).", "P-15 = proximidad a óvalo o rotonda."),
    182: ("SENALES", "P-31A", "La señal preventiva P-31a advierte al conductor la proximidad del final de la vía por donde circula.", "P-31a = proximidad del final de la vía."),
    183: ("MARCAS", "", "La línea de pare es la marca blanca ancha transversal pintada antes de una intersección con PARE que obliga a detener completamente el vehículo sin sobrepasar su inicio.", "Detención total transversal = línea de pare."),
    184: ("SEMAFOROS", "", "La definición completa del RNT precisa que los semáforos regulan el tránsito de vehículos motorizados, vehículos NO motorizados (como bicicletas) y también el tránsito peatonal.", "Elige la definición más completa: motorizados + NO motorizados + peatonal."),
    185: ("SEGURIDAD", "", "Tanto las distracciones cognitivas (preocupaciones) como las visuales/manuales (usar el celular o manipular la radio) desvían la atención y causan siniestros viales.", "Preocupaciones, celular y radio son todas distracciones peligrosas."),
    186: ("SEGURIDAD", "", "La somnolencia y el cansancio aumentan drásticamente el tiempo de reacción, reducen la concentración y provocan microsueños y decisiones lentas al volante.", "Somnolencia = reacciones y decisiones lentas que causan accidentes."),
    187: ("PRIORIDAD", "", "Cuando un vehículo gira a la derecha o izquierda en una intersección, el peatón que cruza la calzada transversal siempre tiene prioridad de paso sobre el vehículo que voltea.", "Al girar en una esquina, siempre cede primero el paso al peatón que cruza."),
    188: ("SEGURIDAD", "", "En la opción b los tres elementos son factores reales de riesgo que aumentan la probabilidad de choque: pista mojada (menor adherencia), llantas lisas y fatiga del conductor.", "Busca la opción donde LOS TRES factores aumenten el riesgo."),
    189: ("DEFINICIONES", "", "La berma es la franja lateral contigua a la calzada en carreteras, prohibida para circular normalmente y reservada solo para detenciones de emergencia y tránsito eventual de peatones.", "Costado de carretera para emergencias = berma."),
    190: ("DEFINICIONES", "", "La calzada (o pista) es la parte de la vía destinada a la circulación de vehículos y, eventualmente, al cruce transversal de peatones y animales.", "Parte de la vía donde circulan los vehículos = calzada."),
    191: ("DEFINICIONES", "", "La acera (comúnmente llamada vereda) es la parte longitudinal elevada de la vía urbana reservada exclusivamente para el tránsito de peatones.", "Parte de la vía exclusiva para peatones = acera (vereda)."),
    192: ("SENALES", "", "El tránsito se regula mediante dispositivos oficiales: las señales verticales (postes/carteles) y las señales horizontales (marcas en la calzada); la bocina NO es una señal reguladora.", "Regulan el tránsito: señales verticales + horizontales (la bocina NO)."),
    193: ("SEGURIDAD", "", "Todo vehículo en movimiento debe circular con todas sus puertas, el capot y la maletera completamente cerrados; llevar la maletera entreabierta constituye infracción.", "Puertas, capot y maletera siempre cerrados sin excepción."),
    194: ("CIRCULACION", "", "En vías urbanas (calles y avenidas), debes encender la luz direccional por lo menos 20 metros antes de iniciar un giro a la derecha, a la izquierda o en U.", "Direccional en ZONA URBANA = mínimo 20 metros antes."),
    195: ("CIRCULACION", "", "En carreteras, debido a la mayor velocidad de circulación, debes activar la luz direccional con mayor anticipación: por lo menos 30 metros antes de girar.", "Direccional en CARRETERA = mínimo 30 metros antes."),
    196: ("DOCUMENTOS", "", "No: la licencia Clase A Categoría I solo autoriza automóviles y camionetas particulares (M1, M2, N1). Para conducir motocicletas o trimotos se requiere licencia de Clase B (B-IIa/b/c).", "A-I NO permite manejar motos (motos usan Clase B)."),
    197: ("SENALES", "P-49", "En la ilustración de zona escolar se observan tanto carteles en postes (señalización vertical) como marcas pintadas sobre el asfalto 'ZONA ESCOLAR' y crucero (señalización horizontal).", "Carteles en poste = vertical + pintura en pista = horizontal."),
    198: ("MARCAS", "", "Las líneas canalizadoras son marcas en el pavimento que conforman y bordean las islas canalizadoras para encauzar de forma segura los giros y flujos en una intersección.", "Líneas canalizadoras → en una intersección."),
    199: ("MARCAS", "", "La cuadrícula o malla ortogonal amarilla pintada en el centro de un cruce prohíbe ingresar a la intersección si el tráfico adelante está detenido y corres riesgo de quedar bloqueándola.", "Malla amarilla en cruce = prohibido detenerse dentro de la intersección."),
    200: ("MARCAS", "", "En el gráfico se aprecia la transición de línea segmentada a doble línea amarilla continua antes de una pendiente/curva: justo donde empiezan las líneas amarillas continuas inicia la zona de prohibido adelantar.", "Donde empieza la línea amarilla continua empieza el 'prohibido adelantar'."),
}

TOPIC_LABELS = {
    "SENALES": "Señales Verticales",
    "CIRCULACION": "Normas de Circulación",
    "DOCUMENTOS": "Documentos, Licencias y Sanciones",
    "PRIORIDAD": "Prioridad de Paso",
    "SEGURIDAD": "Seguridad Vial",
    "MARCAS": "Marcas en el Pavimento",
    "VELOCIDAD": "Límites de Velocidad",
    "SEMAFOROS": "Semáforos",
    "DEFINICIONES": "Definiciones de Vía",
}


def fix_text(s: str) -> str:
    # Fix official PDF encoding artifact where ¿...? was printed instead of quotes around CEDA EL PASO
    s = s.replace("¿CEDA EL PASO?", "\"CEDA EL PASO\"")
    s = s.replace("carretereras", "carreteras")
    return s.strip()


def detect_trap(q: dict, correct_idx: int) -> bool:
    ans_text = q["options"][correct_idx].lower()
    stmt = q["statement"].lower()
    if "ninguna de las alternativas" in ans_text:
        return True
    if "todas las alternativas son correctas" in ans_text or "todas son correctas" in ans_text:
        return True
    if "incorrecta" in stmt or "no es una infracción" in stmt or "no está obligado" in stmt:
        return True
    if re.search(r"\b(\d+\s*km/h|\d+\s*metros|\d+\s*horas|\d+\s*meses|\d+\s*años|100\s*puntos)\b", ans_text):
        return True
    return False


def main():
    raw = json.load(open(RAW_PATH, encoding="utf-8"))
    assert len(raw) == 200, f"Expected 200 questions, got {len(raw)}"
    assert set(META.keys()) == set(range(1, 201)), "META must cover 1..200"

    os.makedirs(ASSETS_IMG, exist_ok=True)
    enriched = []
    topic_counts = {}

    for item in raw:
        qid = item["id"]
        topic, sig_code, explanation, tip = META[qid]
        assert topic in VALID_TOPICS, f"Invalid topic {topic} for {qid}"
        correct_idx = ord(item["answer"]) - ord("a")
        assert 0 <= correct_idx <= 3, f"Bad answer on {qid}"

        opts = [fix_text(o) for o in item["options"]]
        stmt = fix_text(item["statement"])
        assert all(len(o) > 0 for o in opts), f"Empty option in {qid}"

        img_name = item.get("image", "")
        if img_name:
            src_img = os.path.join(IMG_SRC, img_name)
            assert os.path.exists(src_img), f"Missing image {src_img}"
            shutil.copy2(src_img, os.path.join(ASSETS_IMG, img_name))

        is_trap = detect_trap({"statement": stmt, "options": opts}, correct_idx)
        topic_counts[topic] = topic_counts.get(topic, 0) + 1

        enriched.append({
            "id": qid,
            "topic": topic,
            "topicLabel": TOPIC_LABELS[topic],
            "signalCode": sig_code,
            "statement": stmt,
            "options": opts,
            "correctIndex": correct_idx,
            "image": img_name,
            "explanation": explanation,
            "tip": tip,
            "isTrap": is_trap,
        })

    out_json = os.path.join(ASSETS_DIR, "balotario_a1.json")
    with open(out_json, "w", encoding="utf-8") as f:
        json.dump(enriched, f, ensure_ascii=False, indent=2)

    traps = sum(1 for x in enriched if x["isTrap"])
    imgs = sum(1 for x in enriched if x["image"])
    sigs = sum(1 for x in enriched if x["signalCode"])
    print(f"Exported {len(enriched)} questions -> {out_json}")
    print(f"Images: {imgs} | Signal codes: {sigs} | Trap questions: {traps}")
    print("Topic breakdown:", topic_counts)


if __name__ == "__main__":
    main()
