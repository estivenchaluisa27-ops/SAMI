# SAMI — Evaluación crítica del plan

- **Fecha:** 2026-10-15 · **Revisión:** 4 (rev. 2: estudio competitivo + UI/UX; rev. 3: reverificación 2026-10-16; **rev. 4: verificación web en vivo 2026-10-19**)
- **Fuentes:** `Plan/SAMI_Plan_Maestro.pdf` (9 páginas), `Plan/mapa-mejorado.html` (prototipo funcional) y `mapa-movil.html` (raíz, MAPA 3D).
- **Método:** cada afirmación "gratis" se verificó contra fuentes primarias (docs oficiales, pricing vigente, sitio en vivo). Los proyectos similares se inspeccionaron vía GitHub API el 2026-10-15 y **re-verificados con el MCP de GitHub el 2026-10-16** (licencias leídas textualmente: MIT QGM/QuakesPH, Apache-2.0 ALERTIX, AGPL-3.0 EarthNet; sin licencia quakeguard/seismic-live; citas de DESIGN.md/README confirmadas verbatim). UI viva verificada con el **MCP de Playwright** el 2026-10-16 (QuakesPH, mapa IGEPN, sismo.app/science). **Re-verificación web en vivo el 2026-10-19** (lectura directa del código del mapa IGEPN y su CSV, términos Esri/IGEPN, pricing Render/HF/Claude API, Oracle Always Free): 1 claim corregido, 3 matizados, 2 hallazgos nuevos.

**Qué propone SAMI:** plataforma web sísmica (mapa 3D, asistente ORION con voz, infografía IA, localización familiar + SOS, emergencias, noticias) con 6 microservicios Spring Boot, equipo 3–4, 8 semanas. Base real: prototipo del mapa funcionando (MapLibre + USGS) y experiencia previa ganadora con ese stack. Eso es lo más sólido del plan.

**Contenido:** [1. Free-tier](#1-verificación-free-tier-reclamo-vs-realidad) · [2. Estudio competitivo](#2-estudio-competitivo-cómo-llegaron-qué-stack-qué-enseñan) · [3. El hueco ecuatoriano](#3-ecuador-lo-que-ya-existe-y-dónde-está-el-hueco) · [4. UI/UX → dirección SAMI](#4-uiux-de-la-competencia--dirección-de-diseño-para-sami) · [5. Riesgos](#5-riesgos-críticos-actualizado) · [6. Recomendaciones](#6-recomendaciones-actualizado) · [Fuentes](#fuentes)

## 1. Verificación free-tier: reclamo vs. realidad

| Reclamo del plan | Veredicto |
|---|---|
| USGS "gratis" | ✅ **Cierto.** Sin key, sin cuota; límite 20.000 eventos/consulta. Feeds GeoJSON actualizados cada minuto. Polling cada 60s es el uso recomendado. |
| IGEPN "API gratis" | ❌ **No existe API pública documentada.** Pero su mapa Esri carga un CSV plano: el código fuente del mapa (`mapasismos-esri-v2.php`) declara `CSV_URL = portal/eventos/www/events.csv` con `CSVLayer` de ArcGIS JS 4.29, sin API key (leído del fuente el 2026-10-19). El CSV responde en vivo: cabecera `latitude,longitude,mag,depth,time,status,id,place`, último evento 2026-10-18 (feed fresco; indocumentado: puede cambiar sin aviso). Es un target de ingesta mucho más robusto que el HTML. Ver recomendación 3. ⚠️ Ojo: los términos de "Descarga de Datos" del IGEPN restringen el uso a no lucrativo y prohíben redistribuir datos originales por Internet — repúblicar eventos exige confirmación escrita del IGEPN. |
| Claude API (ORION) | ✅ **Costo aceptado y presupuestado.** No hay free-tier: la doc oficial solo promete "una cantidad pequeña de créditos" iniciales de prueba; la cifra de ~$5/~14 días circula en fuentes secundarias y no consta en la doc oficial (tratar como aproximada). Es el único gasto que el equipo contempla; las primeras iteraciones se harán con modelos de APIs gratuitas. |
| Stable Diffusion "gratis" | ⚠️ **Engañoso.** El modelo es abierto, el cómputo no: generar en <10s exige GPU (benchmarks GPU 3,7–5,6 s; CPU free tarda minutos). HF actual (verificado 2026-10-19): el tier Free da **0 créditos/mes** de Inference Providers — hay que comprar (el "~$0.10/mes" quedó desactualizado); `hf-inference` es mayormente CPU desde jul-2025. GPU gratis existe en Spaces ZeroGPU, pero con cuota/cola → no garantiza <10s. Conclusión igual: sin GPU propia o budget, no hay "imagen en 10 segundos". |
| Firebase FCM "gratis hasta 1M/mes" | ✅ **Cierto y mejor:** FCM es gratis ilimitado (no existe ese tope de 1M). Ojo: Auth gratis hasta 50K usuarios, pero Firestore cobra por lectura — un spike de tráfico en un sismo real sí puede facturar. |
| Tiles satelitales Esri (prototipo) | ⚠️ **Uso gratuito = solo no comercial** (términos de Esri, verificados 2026-10-19): uso comercial exige licencia paga; Esri se reserva determinar si un uso es "no comercial" y puede descontinuar los servicios gratuitos de ArcGIS Online; World Imagery es imagery de terceros con restricciones adicionales. Para SAMI académico sin ingresos encaja; con patrocinios/publicidad se vuelve comercial → a producción con Carto/OSM o cuenta developer. El crédito en el footer está (bien). |
| Globe.gl, MapLibre, React, Spring, PostgreSQL | ✅ **Todo open-source real** (MIT/BSD/Apache). Sin riesgo. |
| Hosting de 6 microservicios Java | ❌ **El costo oculto.** El plan no dice dónde se despliega. Render free (verificado 2026-10-19): 512 MB / 0,1 CPU por servicio, sleep a los 15 min idle (cold start ~1 min: mata cualquier promesa de inmediatez), **750 instance-hours/mes** por workspace → 6 servicios 24/7 (~4.380 h) = suspensión garantizada; workers/cron no tienen plan gratis; y el **Postgres free expira a los 30 días**. Matiz: "ningún free-tier" es demasiado absoluto — Oracle Always Free (2 OCPU ARM + 12 GB) es la única excepción técnica, con tarjeta requerida, errores de capacidad y reclamación de instancias idle. Conclusión igual: 1 servicio + DB gestionada. |

## 2. Estudio competitivo: cómo llegaron, qué stack, qué enseñan

### 2.1 Competidores cerrados

**Earthquake Network / Sismo Detector — la referencia de alerta por smartphones**
- **Origen:** 2012 (Italia), Francesco Finazzi (Univ. de Bérgamo). Masa crítica de usuarios en ~5 meses; primera detección real mayo 2013 (M3,6 con 4 teléfonos a 23 km). Hoy: +25M participantes, +8.400 alertas enviadas, 8 idiomas; operado por Futura Innovation SRL.
- **Cómo funciona:** el teléfono solo mide cargando y quieto; ventanas de 3 s con gráfico de control de varianza; los triggers van a 9 servidores en Europa; **test de hipótesis con objetivo de 1 falsa alarma/año/país** (dato clave: solo ~1 de cada millón de triggers corresponde a un sismo real); alerta push por FCM ordenada por distancia, con **countdown a la onda S** y texto de intensidad esperada; los reportes "sentí el sismo" (3 niveles) pueden disparar una segunda alerta más amplia; supresión de duplicados (300 km / 120 s) y rechazo de tormentas consultando un servicio meteorológico.
- **Rendimiento documentado (M7,8 Turquía 2023):** detección 12,1 s tras el origen; alerta 0,68 s después de la detección; avisos útiles de hasta 58 s en zonas alejadas del epicentro.
- **Qué aprender:** (a) el problema real es el **control de falsos positivos** — estadística, no entusiasmo; (b) countdown + intensidad esperada es la UI que salva vidas; (c) los reportes de usuarios son señal operativa, no decoración.

**MyShake (UC Berkeley) — la referencia científica**
- **Origen:** Berkeley Seismology Lab + Deutsche Telekom; piloto 2014 (75 teléfonos); público 2016; +1,6M descargas; app oficial de alerta de California (CalOES/ShakeAlert).
- **Stack:** ANN en el propio teléfono (STA/LTA → 3 features → 5 neuronas); heartbeats ligeros en tiempo real y waveforms de 5 min solo con WiFi + carga; servidor: clustering **DBSCAN** (celdas de 10 km, ventana 20 s), random forest para magnitud, CNN para clasificar formas de onda (96,8 %). Distribución por Firebase; sincronización horaria NTP (se midió que un desfase de 5 s ⇒ 30 km de error de localización).
- **Qué aprender:** batería primero (patrón universal: monitorear **solo cargando**); medir la latencia extremo a extremo y publicarla; la diversidad de hardware (367 modelos de sensores) es un reto de ingeniería, no un detalle.

**LastQuake (EMSC) — la referencia de producto informativo**
- **Origen:** EMSC (ONG de 1975; federa 86 institutos de 57 países). Concepto propio: **"flashsourcing"** — un sismo se detecta por el pico de tráfico de gente buscando información (<2 min).
- **Producto:** app + bots (Twitter/Bluesky/Telegram/Messenger), **37 idiomas**, home con mapa interactivo, búsqueda por fecha/magnitud/región, guardados, **notificaciones configurables** (voz, magnitud mínima, distancia máxima), testimonios con fotos/videos y mapa de testimonios.
- **Qué aprender:** los reportes ciudadanos y la personalización de notificaciones **son el producto**; los bots dan alcance sin instalar nada.

**Google Android Earthquake Alerts — el competidor gratis e inevitable**
- Red de 2.000M+ teléfonos Android; **activo en Ecuador**.
- **Lección con evidencia (05-feb-2025):** falso positivo en Guayaquil — el sistema estimó el epicentro por densidad de teléfonos cuando el sismo real era profundo en Morona Santiago. El IGEPN tuvo que aclararlo públicamente: la red oficial sigue siendo la fuente confiable.
- **Qué aprender:** alertar sin confirmación oficial quema confianza. SAMI no debe prometer alertas propias, sino **información verificada y explicada**.

### 2.2 Open-source: qué estudiar, qué reutilizar, qué no

| Proyecto | Licencia | Stack | ¿Reutilizable? |
|---|---|---|---|
| `EarthNet-EEW/earthnet` | **AGPL-3.0** | Rust + Flutter + libp2p + ObsPy + TimescaleDB + Next.js | ⚠️ Estudiar sí; copiar código obliga a que **todo SAMI sea AGPL** |
| `0XSreekar/ALERTIX-AI` | Apache-2.0 | FastAPI, PostgreSQL+PostGIS, Redis Streams, docker-compose | ✅ Con atribución |
| `MehmetGulbahar/quakeguard` | **sin licencia** | Next.js 15, React 19, Leaflet, shadcn/Radix, web-push | ❌ No copiar (sin licencia = prohibido) |
| `juliusalfeche/quakesph` | MIT | Vanilla JS **PWA** (service worker + manifest) | ✅ |
| `Vor7reX/Global-Quake-Monitor` | MIT | Three.js + Globe.gl, vanilla | ✅ |
| `qbb84/seismic-live` | **sin licencia** | JS + docker-compose | ❌ No copiar |

- **EarthNet es lectura obligatoria del equipo** (aunque no se copie): es el open-source más cercano a SAMI y su `DESIGN.md` documenta: la **"verdad física rectora"** (los segundos de aviso tienen techo físico P-S, no tecnológico); presupuesto de latencia medido (**<1–2 s** pick→alerta, "nada en el camino crítico espera a la base de datos"); Android-first porque iOS no sostiene sockets en background (y FCM/APNs no bastan para <2 s); consenso por asociación de fases (N estaciones deben acordar un hipocentro) para matar falsos positivos; **"nada de ML en el camino de alerta"** (determinismo primero). Ya ingesta **284 estaciones públicas de 16 redes, incluyendo Ecuador**.
- **ALERTIX-AI enseña** una arquitectura real multi-amenaza con **cero APIs de pago**: ingesta async → Redis Streams → PostGIS; y usa **Omori-Utsu** (modelo publicado) para réplicas — exactamente lo que le falta a la fórmula inventada de SAMI. Su LLM va "con guardas" y solo explica, nunca decide.
- **QuakeGuard enseña growth:** PWA + push + **SEO estructurado** (JSON-LD de dataset/FAQ/noticias) apuntando a la pregunta que todos googlean ("¿acaba de temblar?" — en turco). **QuakesPH enseña** una PWA vanilla completa (offline, instalable, tema claro/oscuro, accesible, refresh 60 s, distancia al sismo más cercano) con licencia MIT — verificada en vivo con Playwright (2026-10-16): `manifest.json` servido, `theme-color #2c3e50`, fondo claro `#f5f6f7`, system-ui; mapa con **Leaflet** (no MapLibre).
- **Infraestructura de referencia (no reinventar):** SeisComP (lo usa el propio IGEPN), OpenQuake (GEM), Earthworm (USGS). SAMI no necesita nada de esto para el MVP; sí saber que existen.

### 2.3 Lecciones transversales (lo que SAMI debe heredar)

1. **Falsos positivos = riesgo existencial.** Todas las referencias invierten ahí: EQN con test estadístico (1 FA/año), EarthNet con consenso N-estaciones, MyShake con ML. Google mostró en Ecuador qué pasa cuando falla. Regla SAMI: **publicar solo lo confirmado por IGEPN/USGS**; cualquier "detección propia" queda para fases avanzadas y con consenso.
2. **Los segundos tienen techo físico.** Incluso la mejor red real (EQN/Turquía) tardó ~12 s en detectar y su alerta máxima llegó a 58 s solo en zonas lejanas. "10 segundos" como promesa de producto es insostenible; "minutos" es honesto.
3. **Reportes "¿lo sentiste?" son feature central** en EQN, MyShake, LastQuake… y **ya existían en la app del IGEPN de 2016**. Es una expectativa de la categoría, no un extra.
4. **Distribución multicanal:** bots/Telegram (LastQuake; el IGEPN ya tiene canal), push FCM gratis ilimitado (EQN/MyShake). La app sola no basta; en Ecuador WhatsApp/Telegram mandan.
5. **Batería primero:** patrón universal — monitorear solo con el teléfono cargando; subir datos pesados solo con WiFi.
6. **Medir latencias end-to-end y publicarlas.** MyShake monitorea la entrega real; EarthNet fija presupuesto medido. Sin números propios no hay credibilidad.
7. **El LLM va fuera del camino crítico:** ALERTIX lo usa "con guardas" solo para explicar; EarthNet prohíbe ML entre detección y alerta. Esto valida la interfaz `ChatProvider` de SAMI.
8. **Los productos que ganan son locales:** QuakeGuard (turco, fuentes turcas, SEO local), IGEPN (ecuatoriano). El mapa USGS solo ya está clonado en GitHub; el valor está en la capa local.
9. **PWA + push + offline** (QuakesPH, QuakeGuard) da alcance sin tiendas; iOS tiene límites de background que hay que aceptar y documentar.
10. **Licencias importan:** MIT/Apache se reutilizan con atribución; AGPL "contamina"; sin licencia = prohibido copiar. SAMI debe definir su propia licencia y respetar las ajenas.
11. **Ningún referente usa 6 microservicios para el MVP.** ALERTIX es un compose pequeño; QuakeGuard es una app Next; incluso EarthNet es "core + app + dashboard". Refuerza: monolito modular para 8 semanas.
12. **Nadie compite contra los datos oficiales:** todos agregan (USGS, EMSC, AFAD, Kandilli, CSN) y encima construyen UX. SAMI: IGEPN + USGS como fuentes, UX como valor.

## 3. Ecuador: lo que ya existe y dónde está el hueco

**Lo que ya existe (evidencia, 2026):**

| Qué | Detalle | Límite |
|---|---|---|
| App "Sismos Ecuador" (IGEPN, 2016) | Mapa con ubicación, **color por magnitud** (convención IGEPN verde <4; naranja 4–5,4; rojo >5,5; SAMI usa rojo ≥6,0), reportar, compartir, filtrar, noticias | UX de 2016; sin web moderna, sin IA |
| Canal Telegram `@SismosVolcanesIGEPN` (2019) | Difusión de reportes (~22.900 suscriptores, verificado 2026-10-19); `@SismosIGEPN` es contacto, no canal | Solo difusión, sin interacción |
| Web "Mapa Últimos Sismos" + portal de informes | Vista oficial preliminar y revisada; el mapa corre sobre **ArcGIS JS 4.29 + CSVLayer** alimentado por un CSV plano (`portal/eventos/www/events.csv`: lat/lon/mag/profundidad/hora/status/id/lugar, re-verificado en vivo el 2026-10-19 con la misma cabecera) | Sin interacción moderna; CSV indocumentado (usar con contrato + fallback USGS) |
| Google Android Earthquake Alerts | Activo en Ecuador | Falso positivo feb-2025 (Malvinas) |
| EcuAlerta (SGR / ECU 911) | Multi-amenaza institucional | No es sismología fina; registro por SMS/teléfono |
| Red oficial: RENSIG, Centro TERRAS 24/7, SeisComP | Reportes preliminares ~3 min; revisados ~5–13 min | — |

**Conclusión honesta:** Ecuador tiene **datos y canales oficiales**, pero **no una plataforma integrada moderna** (web/PWA + mapa interactivo + IA explicativa + infografía compartible + comunidad) con foco ecuatoriano. El hueco es real y angosto: información y comprensión, no detección.

**Reformulación del claim para la presentación:** *"la primera plataforma universitaria de información sísmica integrada del Ecuador"* — nunca "la primera app" (existe desde 2016) ni "más rápida que los medios" (físicamente falso).

## 4. UI/UX de la competencia → dirección de diseño para SAMI

### 4.1 Patrones que se repiten (con evidencia de código)

| Patrón | Quién lo usa | Evidencia |
|---|---|---|
| Mapa fullscreen oscuro + paneles translúcidos (glassmorphism) | QGM; SAMI prototipo | QGM: `#09090b`, panel `rgba(15,15,18,.85)` + `blur(16px)`; SAMI: `#050a14`, `rgba(8,15,30,.88)` + `blur(10-12px)` |
| **Color = magnitud** (semáforo ciudadano) | IGEPN (verde<4 / naranja 4–5,4 / rojo >5,5); SAMI (verde<4,0 / naranja 4,0–5,9 / rojo ≥6,0); QGM (crítico/moderado/menor) | Leyendas visibles; SAMI usa umbral propio |
| **Antigüedad = opacidad** (más reciente = más opaco) | SAMI refactor M3 | ≤1 h 1,0 · ≤24 h 0,55 · resto 0,25; nunca por color |
| Tamaño del punto = magnitud; tamaño de la onda = alcance | SAMI prototipo/refactor; QGM | `interpolate` en MapLibre; frentes P/S y zonas MMI en `waves.js`/`alcance.js` |
| Ficha de detalle con datos + **hora local** | SAMI prototipo (es-EC, Guayaquil); QuakesPH; QuakeGuard | `toLocaleString("es-EC", {timeZone:"America/Guayaquil"})` |
| Leyenda + contadores en panel | SAMI prototipo; QGM (events found / seismic peak) | HTML/CSS fuente |
| Filtros (fecha, magnitud, fuente) | QGM (fecha+magnitud), IGEPN app (magnitud), QuakesPH (5 épocas), QuakeGuard (fuente) | — |
| Reportes "¿lo sentiste?" | EQN, MyShake, LastQuake, IGEPN 2016 | — |
| Countdown + intensidad esperada | EQN, EarthNet | — |
| Notificaciones configurables (voz, mag mín., distancia) | LastQuake, EQN | — |
| PWA instalable + offline | QuakesPH, QuakeGuard | service worker + manifest |
| Tema claro/oscuro | QuakesPH (auto), QuakeGuard (class); QGM y SAMI: dark-first | — |
| Accesibilidad base | QuakesPH (`visually-hidden`); SAMI prototipo (`aria-label`, `aria-live`) | — |
| Multi-idioma | LastQuake (37), EQN (8); SAMI y QuakeGuard: idioma local primero | — |
| SEO estructurado (JSON-LD) | QuakeGuard | dataset/FAQ/news schema |
| Compartir evento | IGEPN app; SAMI: **pendiente** | — |

### 4.2 Paletas y tipografía reales (extraídas del código)

- **SAMI prototipo:** fondo `#050a14`; panel `rgba(8,15,30,.88)` con blur; borde `rgba(140,170,220,.2)`; texto `#e8eefb` / suave `#8fa0c0`; rojo `#ff4136`, naranja `#ff9f1c`, verde `#2ecc71`; cielo `#0b1e3a`; Segoe UI/system-ui; números tabulares.
- **Global-Quake-Monitor:** fondo `#09090b`; panel `rgba(15,15,18,.85)` + `blur(16px)`; borde `#27272a`; crítico `#9b061f`, moderado `#f59517`, menor `#00b4d8`; JetBrains Mono para datos.
- **QuakesPH:** claro `#f5f6f7` / oscuro `#121212`; acento `#2c3e50`; enlace `#0056b3`; system-ui; portada al 8 % de opacidad.
- **QuakeGuard:** tokens shadcn/ui (variables HSL), `darkMode: ["class"]`, contenedor 1400px.
- **Referencia ciudadana:** el semáforo del IGEPN (verde/naranja/rojo) es la convención que el público ecuatoriano ya reconoce.

### 4.3 Lo que SAMI ya hace bien (del prototipo)

Globo fullscreen con satélite + capa de nombres; panel de resumen con leyenda y contadores; ficha de detalle completa (magnitud grande, lugar, profundidad, **hora Ecuador**, "hace") con disclaimer de USGS + redirección a IGEPN; créditos de tiles visibles; tolerancia de clic ±12 px y selección con anillo; giro automático que se detiene al interactuar; radio de puntos interpolado por zoom y magnitud, ondas por alcance y opacidad por antigüedad; manejo de errores robusto (banner + reintento); accesibilidad básica (`aria-label`, `aria-live`); responsive móvil (ficha a ancho completo).

**Huecos del prototipo:** sin filtros (fecha/magnitud); sin compartir; sin "¿lo sentiste?"; sin PWA/manifest/offline; sin notificaciones; sin búsqueda; sin tipografía mono para datos; "riesgo de réplicas" con fórmula inventada; tiles Esri en zona gris; giro automático puede consumir batería en móvil.

### 4.4 Principios de UI propuestos (base para el consenso del equipo)

1. **Conservar** la base validada: mapa fullscreen oscuro MapLibre v5 (globo + satélite + nombres), paneles glass, ficha de detalle, disclaimers, es-EC/Guayaquil. En móvil, priorizar rendimiento (evaluar mercator si el globo pesa).
2. **Semántica visual coherente:** color semántico del punto = **magnitud** (SAMI: verde <4,0 / naranja 4,0–5,9 / rojo ≥6,0, rojo = más grave) con convención de semáforo familiar; **tamaño del punto** = magnitud; **tamaño de la onda** = alcance en km (frentes P/S y zonas MMI); **las zonas MMI usan su propia escala de intensidad**, distinta de la del marcador; **antigüedad** = opacidad del punto y del halo (≤1 h 1,0 · ≤24 h 0,55 · resto 0,25). Nunca depender solo del color (accesibilidad daltónica).
3. **Panel de resumen** = leyenda SAMI de magnitud (rojo ≥6,0 / naranja 4,0–5,9 / verde <4,0) + contadores por franja temporal (hoy/semana) + último evento + estado de actualización ("Actualizado a las HH:MM").
4. **Ficha de evento:** mantener estructura actual; conservar el **"riesgo de réplicas" como heurística orientativa provisional** (RN-10), siempre rotulado como no pronóstico, y decidir en fase 2 entre Omori-Utsu y retirar el campo; añadir **Compartir** (WhatsApp/Telegram primero) y "copiar enlace".
5. **Filtros MVP:** fecha (desde/hasta) + magnitud mínima; fuente (USGS/IGEPN) cuando el adapter esté listo.
6. **PWA desde el sprint 1 del MVP:** manifest + iconos + offline básico (shell + última data) siguiendo el modelo MIT de QuakesPH; instalable = alcance sin tiendas.
7. **Tipografía:** system-ui como ahora; mantener números tabulares; opcional mono para bloques técnicos (patrón QGM).
8. **Accesibilidad AA:** foco teclado visible, contraste verificado, `aria-live` ya presente; auditar antes de presentar.
9. **Voz de marca:** español primero, sin alarmismo; toda cifra con fuente + hora; IGEPN como referencia oficial visible.
10. **Regla legal/ética:** no copiar código de proyectos sin licencia; si se reutiliza MIT/Apache (QuakesPH, QGM, ALERTIX), añadir atribución en `NOTICE`.
11. **Mobile-first real:** la mayoría del público consultará desde el celular en un sismo; probar en gama media Android con red lenta (throttling).
12. **Nombre y jerarquía:** SAMI + "Sistema de Alerta y Monitoreo Inteligente" (ya en el panel); mantener consistencia en todo el producto.

## 5. Riesgos críticos (actualizado)

1. **La promesa de los 10 segundos es físicamente imposible.** USGS publica minutos después de detectar; IGEPN también tarda minutos; la mejor red mundial (EQN) tardó ~12 s solo en detectar. Reformular a "minutos": mantener "10 segundos" mata la credibilidad ante el primer sismo real.
2. **6 microservicios en 8 semanas con equipo en formación.** Los referentes del dominio no lo hacen ni en producción (app + core + dashboard). Sin Eureka/Kafka/Docker, "microservicios" = monolito distribuido con toda la latencia. Monolito modular desplegado como 1 servicio.
3. **El "riesgo de réplicas" del prototipo es una fórmula inventada** (`mag>=6 + horas`). O se calcula con un modelo publicado (**Omori-Utsu**, como ALERTIX-AI) o se elimina y se muestran solo magnitud/profundidad oficiales.

   **Seguimiento (2026-11-25):** se conserva la heurística como estimación orientativa provisional (RN-10 / decisión D9), rotulada como no pronóstico y sin cifras de probabilidad; la elección entre Omori-Utsu y retirada queda para ratificación en fase 2.
4. **Localización familiar en tiempo real** = módulo más caro en batería, backend (WebSockets siempre abiertos) y ley: la Ley de Protección de Datos de Ecuador exige consentimiento explícito y suma reglas para menores. Fase tardía, no MVP.
5. **Equipo + sílabo por confirmar.** No registrar tarjetas en ningún servicio antes del sílabo.
6. **Inconsistencia mapa:** el plan dice Globe.gl, el prototipo usa MapLibre (mejor decisión: más ligero). Unificar el documento al prototipo.
7. **Sección de skills irrelevante** para la presentación académica. Sacarla del documento para el profesor.
8. **Reputación por falsos positivos** (caso Google/Ecuador feb-2025): si SAMI comunica "alertas", la primera equivocación quema años de confianza. Regla: nada se publica sin confirmación oficial; ninguna alarma generada internamente.
9. **Licencias:** EarthNet es AGPL (copiar ⇒ SAMI entero AGPL) y ya cubre EEW técnico en LatAm; quakeguard y seismic-live no tienen licencia (prohibido copiar). SAMI debe definir su licencia antes de atraer colaboradores.
10. **Diferenciación frente a lo gratis:** Google, IGEPN app y EcuAlerta son gratis. SAMI se justifica por **contexto local + IA explicativa + comunidad + diseño moderno**, no por "alertar más rápido".

## 6. Recomendaciones (actualizado)

1. **ORION sobre Claude API con interfaz LLM abstraída** (`ChatProvider`): el modelo es el único costo que el equipo contempla pagar. Primeras iteraciones con modelos de APIs gratuitas para validar prompts y flujo; la interfaz permite cambiar de proveedor sin reescribir. El LLM fuera del camino crítico (patrón ALERTIX/EarthNet).
2. **Infografía MVP sin difusión:** componer la imagen en servidor con SVG/Canvas (mapa + datos + marca) en <2 s reales y gratis; Stable Diffusion queda como "fase premium".
3. **Fuente IGEPN = poll del CSV con contrato:** adapter `SismoSource` con el CSV del IGEPN como primario para Ecuador (`portal/eventos/www/events.csv`: lat/lon/mag/profundidad/hora/`status`/id/lugar; publicar solo `status` = confirmed/reviewed) y USGS como respaldo; test de contrato que alerte si el CSV cambia de esquema o deja de actualizarse. Sigue siendo indocumentado: si cae, degradar a USGS. Antes de republicar en producción, confirmar por escrito con el IGEPN los términos de Descarga de Datos (uso no lucrativo; prohíben redistribuir datos originales por Internet).
4. **Recortar el claim a "la primera plataforma universitaria de información sísmica integrada del Ecuador"** y orientar la historia de medios a lo local (IGEPN + español + UCE), no a velocidad imposible.
5. **Despliegue: 1 servicio + DB gestionada free** (servicio web + Postgres free); arquitectura modular para extraer microservicios si el sílabo los exige.
6. **Mover SOS/familia al final del cronograma** y agregar historia legal: consentimiento + política de datos antes de una línea de tracking.
7. **Réplicas: orientativo rotulado en MVP; Omori-Utsu o retirada en fase 2.** La heurística de RN-10 se mantiene solo como referencia cualitativa, nunca como probabilidad ni alerta.
8. **Distribución desde el MVP:** push FCM (gratis ilimitado) + botón compartir a WhatsApp/Telegram por evento; evaluar canal tipo `@SismosSAMI` después del MVP.
9. **SEO local en español** con JSON-LD ("temblor en Ecuador hoy") — patrón QuakeGuard, aplicado a Ecuador; es el canal de adquisición más barato que existe en esta categoría.
10. **"¿Lo sentiste?" en fase 2** con mapa de reportes (expectativa de la categoría desde 2016: la app del IGEPN ya lo tenía).
11. **Definir la licencia del repo SAMI** (sugerencia: MIT o Apache-2.0 para maximizar adopción académica) y crear `NOTICE` si se reutiliza código de terceros.

**Veredicto:** proyecto viable y bien arrancado (prototipo + stack dominado), pero debe **aceptar su terreno**: no es un sistema de alerta temprana —eso tiene techo físico y ya hay quien lo hace (Google, EQN, EarthNet)— sino **la capa de información, contexto y comprensión sísmica para Ecuador**. El hueco es real: datos oficiales existen, plataforma moderna integrada no. Con los ajustes de arriba (claims honestos, 1 servicio, riesgo orientativo rotulado y decisión de réplicas pendiente, PWA + compartir, licencias claras), el MVP de 8 semanas es realista, defendible ante el profesor y con un diferencial que los clones de GitHub no tienen: **lo ecuatoriano**.

## Fuentes

**Competidores cerrados**
- Earthquake Network: https://sismo.app/ · paper IEEE/arXiv: https://arxiv.org/abs/1601.04343 · rendimiento M7,8 Turquía 2023: https://www.nature.com/articles/s41598-024-55343-4
- MyShake: https://myshake.berkeley.edu/ · paper Science Advances 2016: https://www.science.org/doi/10.1126/sciadv.1501052 · fase 2 (SRL 2022): https://pubs.geoscienceworld.org/ssa/srl/article/93/3/1640
- LastQuake (EMSC): https://www.emsc-csem.org/Doc/How_it_works/ · paper ESC 2016: https://link.springer.com/article/10.1007/s10518-016-9975-7
- Google Android Earthquake Alerts en Ecuador + falso positivo feb-2025 (IGEPN): https://www.igepn.edu.ec/ · cobertura: https://support.google.com/android/answer/12129390

**Open-source (inspeccionados el 2026-10-15)**
- EarthNet-EEW: https://github.com/EarthNet-EEW/earthnet (AGPL-3.0; `DESIGN.md`)
- ALERTIX-AI: https://github.com/0XSreekar/ALERTIX-AI (Apache-2.0)
- QuakeGuard: https://github.com/MehmetGulbahar/quakeguard (sin licencia)
- QuakesPH: https://github.com/juliusalfeche/quakesph (MIT)
- Global-Quake-Monitor: https://github.com/Vor7reX/Global-Quake-Monitor (MIT)
- seismic-live: https://github.com/qbb84/seismic-live (sin licencia)
- Infraestructura de dominio: https://github.com/SeisComP/seiscomp · https://github.com/gem/oq-engine · https://github.com/usgs/earthworm

**Contexto Ecuador**
- IGEPN: https://www.igepn.edu.ec/ · app (2016): https://www.igepn.edu.ec/sismos-ecuador-app · Telegram: https://t.me/SismosVolcanesIGEPN · CSV de eventos: https://www.igepn.edu.ec/portal/eventos/www/events.csv (fuente del mapa: https://www.igepn.edu.ec/mapas-interactivos/mapasismos-esri-v2.php)
- SGR / ECU 911 (EcuAlerta): https://www.gestionderiesgos.gob.ec/ · https://www.ecu911.gob.ec/
