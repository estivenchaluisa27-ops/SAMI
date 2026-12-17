# SAMI — Especificación de Requerimientos (SRS)

- **Proyecto:** SAMI — Sistema de Alerta y Monitoreo Inteligente · Asistente IA: ORION
- **Institución:** Universidad Central del Ecuador (UCE) · FICA · Arquitectura de Software + Marcos de Desarrollo 2 · semestre oct-2026 → feb-2027
- **Equipo:** 4 personas (roles en §9.4) · **Documento:** revisión 1 · **Fecha:** 2026-10-19 · **Estado:** BORRADOR PARA CONSENSO DEL EQUIPO
- **Fuentes base:** `Plan/SAMI_Plan_Maestro.pdf` (9 pp.) · `docs/EVALUACION-SAMI.md` (rev. 4, verificación web en vivo) · prototipos `Plan/mapa-mejorado.html` y `mapa-movil.html`
- **Regla de oro del documento:** toda promesa aquí es verificable. Donde el plan original prometía algo imposible (p. ej. "infografía en 10 segundos"), este SRS registra la **corrección** y su razón.

Cómo leer: §4 (RF) y §5 (RNF) son el contrato; §6-§8 son la solución técnica y de diseño; §9 dice qué se construye primero; §10 lista los riesgos; los **Anexos C** contienen las decisiones que el equipo debe ratificar en reunión.

---

## 1. Resumen y estado

**Qué es SAMI.** Plataforma web (PWA) sísmica para Ecuador: mapa 3D interactivo con sismos globales (USGS) y locales (IGEPN), ficha de evento con hora local, compartir a WhatsApp/Telegram, infografía automática del evento, asistente ORION (texto y voz, español primero) y guía de emergencias. **Posicionamiento aprobado:** *"la primera plataforma universitaria de información sísmica integrada del Ecuador"*.

**Qué NO es SAMI.** No es un sistema de alerta temprana (EEW), no detecta sismos propios, no predice, y **no promete "10 segundos"**: las fuentes oficiales (IGEPN/USGS) publican minutos después de un sismo; el techo es físico, no tecnológico (ver `EVALUACION-SAMI.md` §5.1). Prometer velocidad imposible mata la credibilidad ante el primer sismo real.

**Estado del consenso:** las decisiones D1-D9 (Anexo C) reflejan las recomendaciones de la evaluación rev. 4 y el seguimiento posterior. Las marcadas *propuesta* requieren ratificación del equipo; las marcadas *pendiente sílabo* dependen de las herramientas obligatorias de la materia.

---

## 2. Introducción

### 2.1 Propósito

Este documento especifica **qué** se construirá (RF), **con qué calidad** (RNF), **cómo** (arquitectura), **con qué** (stack consensuado) y **con qué aspecto** (guía UI), con trazabilidad entre fases, sprints y criterios de aceptación. Es la fuente única para: (a) el equipo, (b) el profesor y (c) cualquier IA/asistente que colabore en el repositorio.

### 2.2 Alcance

- **En alcance (8 semanas, MVP):** PWA del mapa sísmico con fuentes USGS + IGEPN, ficha de evento, compartir, infografía SVG, ORION (texto; voz como Should), guía de emergencias, landing SEO en español, CI y despliegue free.
- **En alcance condicionado (fase 2 dentro del semestre):** localización familiar + SOS (requiere política de datos y consentimiento **antes** de codificar), reportes "¿lo sentiste?", notificaciones push configurables, réplicas con modelo Omori-Utsu.
- **Fuera de alcance (explícito):** alerta temprana propia, detección por sensores de teléfono, ML en el camino crítico, app nativa iOS/Android, API pública de SAMI, versión en inglés completa (i18n EN como Could).

### 2.3 Definiciones

| Término | Significado |
|---|---|
| Sismo / evento | Registro sísmico con hora, lat/lon, profundidad, magnitud y lugar |
| EEW | Earthquake Early Warning: alerta en segundos tras el origen (fuera de alcance) |
| Réplica | Sismo posterior al principal en la misma zona; modelable con Omori-Utsu |
| PWA | Progressive Web App: instalable, offline básico, sin tiendas |
| FCM | Firebase Cloud Messaging (push gratuito) |
| MoSCoW | Must / Should / Could / Won't — priorización del alcance |
| LOPDP | Ley Orgánica de Protección de Datos Personales (Ecuador) |
| ChatProvider | Interfaz que abstrae el proveedor LLM de ORION |

**Lenguaje ubicuo del dominio implementado.** Los términos del negocio se escriben igual en el código: `Sismo`, `SismoId`, `Magnitud`, `Coordenada`, `Profundidad`, `Lugar`, `ClaseSismo`, `AntiguedadSismo`, `Usuario`, `Email`, `NombreUsuario`, `PasswordHash` y `Rol`. Las reglas viven dentro del agregado que las protege, no en el controlador; los eventos se publican solo después de persistir. El glosario completo, con definición, símbolo, contexto e invariante, está en [`docs/DDD-MODELO-DOMINIO.md`](DDD-MODELO-DOMINIO.md) y en [05 - Lenguaje ubicuo](https://uce-sami.atlassian.net/wiki/external/M2Y1OWMwYjQ1YmI4NDYzYjgzZGU2MTAyNzdlZTA3OTM).

### 2.4 Referencias

1. `Plan/SAMI_Plan_Maestro.pdf` — visión, funcionalidades, stack, fases F1-F7, equipo.
2. `docs/EVALUACION-SAMI.md` rev. 4 — verificación free-tier, estudio competitivo, UI/UX, riesgos, recomendaciones.
3. Prototipos funcionales: `mapa-movil.html` (móvil, 927 líneas) y `Plan/mapa-mejorado.html` (escritorio).
4. USGS Earthquake API (GeoJSON, sin key) · IGEPN CSV `portal/eventos/www/events.csv` (indocumentado) · Firebase FCM · MapLibre GL JS v5.
5. Confluence público del proyecto: [05 - Lenguaje ubicuo](https://uce-sami.atlassian.net/wiki/external/M2Y1OWMwYjQ1YmI4NDYzYjgzZGU2MTAyNzdlZTA3OTM) · [07 - Subdominios](https://uce-sami.atlassian.net/wiki/external/YzExYWFmOTJjODhiNDk2NmIzMTA3YzMwMDEzNTk0NDU) · [08 - Contextos y mapa](https://uce-sami.atlassian.net/wiki/external/NDYxYTg0NjUxODhlNDM2ZmEyYzRlNDFjZTAwNWI3ZTI) · [09 - Modelo táctico](https://uce-sami.atlassian.net/wiki/external/YzgwZjU3MWY4NjdhNDEwOGI5N2IyMzllZDZiZTk2NDU) · [10 - Eventos de dominio](https://uce-sami.atlassian.net/wiki/external/NDI2YzUzZGU1MjlkNGIwNThiMTE1ZTRmMDg4YTFiZjc) · [11 - Arquitectura](https://uce-sami.atlassian.net/wiki/external/MDNhMWMyZjBkNTFiNGNkMTg4OWJiMjdjYmU0NzE1MGI) · [12 - Decisiones (ADR)](https://uce-sami.atlassian.net/wiki/external/ZTFjNzBjZTI0YjQ0NDFkZmJlZDkxM2ZmMDI2Zjc4NmI).
6. Diseño UI público: [Figma — SAMI UCE (Diseño UI)](https://www.figma.com/proto/eSoiigWBxyeVUU6OgDbmN3/SAMI-Prototipado?node-id=2-20&p=f&viewport=44%2C-938%2C0.78&t=WSXZUl3YIqyv2Fpt-1&scaling=min-zoom&content-scaling=fixed&starting-point-node-id=2%3A20&page-id=0%3A1).
7. Modelo de dominio local: [`docs/DDD-MODELO-DOMINIO.md`](DDD-MODELO-DOMINIO.md).

### 2.5 Supuestos y restricciones

| # | Supuesto / Restricción | Impacto |
|---|---|---|
| S1 | Sílabo aún no incorporado: el profesor puede exigir herramientas (¿Docker? ¿Kubernetes? ¿microservicios desplegados?) | Congela D1/D7 hasta confirmar |
| S2 | Equipo 3-4 personas en formación; experiencia previa del líder con Spring Boot + PostgreSQL + Thymeleaf + WebSockets | Favorece ese stack |
| S3 | Presupuesto: 100% free-tier **excepto Claude API** (único gasto aceptado); no registrar tarjetas antes del sílabo | Limita hosting a free |
| S4 | No hay GPU disponible: Stable Diffusion <10 s es inviable en free-tier | Fuerza infografía SVG/Canvas |
| S5 | IGEPN no tiene API documentada; el CSV es indocumentado y sus términos de "Descarga de Datos" (uso no lucrativo, no redistribuir, citar) exigen confirmación escrita antes de republicar en producción | Adapter con contrato + fallback USGS |
| S6 | USGS publica sismos en minutos; IGEPN publica preliminares ~3 min y revisados ~5-13 min | Prohíbe promesas de segundos |
| S7 | Ecuador sísmicamente activo; el público ya conoce el semáforo IGEPN. SAMI usa color por magnitud con umbral propio: verde <4,0 / naranja 4,0–5,9 / rojo ≥6,0 (rojo = más grave) | Semántica de color con convención local, umbral SAMI |
| S8 | Repo privado en cuenta `estivenchaluisa27-ops`; board Scrum de 4 personas con sprints de 14 días desde 2026-10-20 | Trazabilidad en §9 |

---

## 3. Descripción general

### 3.1 Contexto y problema

En Ecuador no existe una plataforma universitaria integrada de información sísmica moderna: hay datos oficiales (IGEPN, RENSIG, TERRAS 24/7) y canales de difusión (Telegram `@SismosVolcanesIGEPN`, app IGEPN de 2016), pero **no** una capa web/PWA que integre mapa interactivo + explicación con IA + infografía compartible + guía de emergencia, en español y con contexto local. Ese es el hueco — información y comprensión, no detección.

### 3.2 Usuarios

| Persona | Necesidades | Dolores actuales |
|---|---|---|
| Ciudadanía general (móvil) | "¿Acaba de temblar? ¿Qué tan fuerte? ¿Qué hago?" | Fuentes dispersas, lenguaje técnico, desinformación en redes |
| Familias con parientes en zonas de riesgo | Saber ubicación de contactos, avisar bienestar | WhatsApp caótico en emergencias |
| Personas mayores / poco técnicas | Guía clara paso a paso, voz | Sin guías locales simples |
| Comunidad UCE y medios | Información citable, rápida y verificable | Pierden tiempo armando datos dispersos |
| Administrador (equipo) | Operar fuentes, métricas, curaduría de noticias | — |

### 3.3 Diferenciación (lo que el estudio competitivo enseña)

1. **Falsos positivos = riesgo existencial** (caso Google/Ecuador feb-2025): SAMI **solo publica lo confirmado** por IGEPN/USGS; no emite alertas propias en el MVP.
2. **Los segundos tienen techo físico**: "minutos" es honesto.
3. **Lo local gana**: el valor está en español-EC, IGEPN, guía UCE — no en "más rápido".
4. **Reportes ciudadanos, compartir y PWA+push** son expectativa de la categoría (IGEPN 2016, LastQuake, EQN, QuakesPH).
5. **El LLM va fuera del camino crítico**: ORION explica; nunca decide ni alerta (patrón ALERTIX/EarthNet).
6. **Licencias**: MIT/Apache se reutilizan con atribución; AGPL contamina; sin licencia = prohibido (Anexo A).

### 3.4 Entorno operativo

Navegadores modernos (Chrome/Edge/Firefox/Safari últimos 2 años) en Android gama media (objetivo primario), iOS (con límites de background documentados), escritorio. Red móvil variable; la app debe funcionar con datos cacheados y degradar con gracia si una fuente cae. UI dark-first.

---

## 4. Requerimientos funcionales

Prioridad MoSCoW. Fase = F1-F7 del Plan Maestro (ajustadas); Sprint = propuesta §9.3 (S1: 20-oct→02-nov; S2: 03→16-nov; S3: 17→30-nov; S4: 01→14-dic).

### RF-01 — Plataforma base y PWA

| ID | Requerimiento | Prioridad | Fase | Criterio de aceptación |
|---|---|---|---|---|
| RF-0101 | App web servida por Spring Boot; el mapa es una página estática (HTML/CSS/JS vanilla) | Must | F1 | Carga en navegador local y en deploy free |
| RF-0102 | PWA instalable: manifest + iconos + service worker (shell + última data) | Must | F1 | Lighthouse PWA instalable; abrir offline muestra shell y último estado |
| RF-0103 | Estado de actualización visible: "Actualizado a las HH:MM" + hora de última sincronización por fuente | Must | F1 | Panel muestra hora local (es-EC, America/Guayaquil) |
| RF-0104 | Manejo de error de fuente: banner + reintento, sin pantalla rota | Must | F1 | Simular fuente caída (mock) y verificar banner + recuperación |
| RF-0105 | Responsive móvil primero: layout usable desde 360 px | Must | F1 | Checklist en 360/768/1280 px |
| RF-0106 | Tema oscuro único en MVP (tokens §8.2); claro como Could | Must | F1 | — |

### RF-02 — Mapa sísmico 3D

| ID | Requerimiento | Prioridad | Fase | Criterio de aceptación |
|---|---|---|---|---|
| RF-0201 | Globo terráqueo interactivo (MapLibre GL v5, `projection: globe`) con puntos de sismos | Must | F1 | Prototipo `mapa-movil.html` portado y funcionando con datos vivos |
| RF-0202 | Tamaño del punto interpolado por magnitud y zoom; tamaño de la onda (frentes P/S y zonas MMI) por alcance en km | Must | F1 | Expresiones `interpolate` visibles en 3 niveles de zoom; anillos crecen con el alcance |
| RF-0203 | Semántica visual: **color semántico = magnitud** (verde <4,0 / naranja 4,0–5,9 / rojo ≥6,0, rojo = más grave), **tamaño del punto = magnitud**, **tamaño de la onda = alcance** y **antigüedad = opacidad** del punto y del halo (≤1 h 1,0 · ≤24 h 0,55 · resto 0,25). Las zonas MMI usan su propia escala de intensidad (VII #FF4136 · VI #FF7B1C · V #FF9F1C · IV #FFD166 · II #8FBF9F), distinta de la del marcador | Must | F1 | Leyenda en panel; daltonismo cubierto por tamaño del punto y de la onda (nunca solo color) — decisión D4 |
| RF-0204 | Contadores por franja temporal (hoy / 24 h / semana) en panel de resumen | Must | F1 | Recalculan con cada actualización |
| RF-0205 | Clic (tolerancia táctil ±12 px) abre ficha del evento con anillo de selección | Must | F1 | Prueba manual en móvil y escritorio |
| RF-0206 | Geolocalización del usuario (Web Geolocation API, solo con permiso) + distancia al sismo más cercano | Must | F1 | Con permiso: marcador "mi ubicación" y distancia en km |
| RF-0207 | Filtros: fecha (desde/hasta) y magnitud mínima; fuente cuando el adapter IGEPN esté activo | Must | F1 | Filtros se reflejan en mapa y contadores |
| RF-0208 | Giro automático del globo que se detiene al interactuar o hacer zoom; `prefers-reduced-motion` acorta las transiciones de cámara pero no desactiva el giro | Should | F1 | El globo gira al abrir con movimiento reducido activo y se detiene con interacción o zoom |
| RF-0209 | Modo rendimiento móvil: si el globo degrada FPS en gama media, cambiar a proyección mercator automáticamente u ofrecerla | Should | F1 | Medición en dispositivo real; registro de la decisión |
| RF-0210 | Actualización sin recargar (SSE/WebSocket) para eventos nuevos | Should | F1/S3 | Evento nuevo aparece sin refresco manual |

### RF-03 — Fuentes de datos sísmicos

| ID | Requerimiento | Prioridad | Fase | Criterio de aceptación |
|---|---|---|---|---|
| RF-0301 | Adapter USGS (GeoJSON, sin key; polling 60 s recomendado) como fuente global | Must | F1 | Datos visibles + test de integración contra fixture real |
| RF-0302 | Adapter IGEPN: poll del CSV `portal/eventos/www/events.csv` (columnas lat/lon/mag/depth/time/status/id/place) como fuente Ecuador | Must | F1/S2 | Eventos IGEPN visibles; publicado solo `status` confirmed/reviewed |
| RF-0303 | Fallback: si IGEPN cae o cambia de esquema, Ecuador usa USGS y el panel lo indica | Must | S2 | Test de contrato detecta cambio de cabecera; degradación verificada |
| RF-0304 | Esquema común normalizado de evento (id, fuente, hora UTC, lat, lon, profundidad, magnitud, lugar, status, oficial) con deduplicación por origen | Must | S2 | Dos fuentes del mismo sismo no se pintan duplicadas (ventana ±300 km / ±120 s, patrón EQN) |
| RF-0305 | Atribución visible: "Sismos: USGS · IGEPN" y disclaimer de datos preliminares; IGEPN como referencia oficial en Ecuador | Must | F1 | Créditos en footer y ficha |
| RF-0306 | Salud de fuentes registrada (última sincronización, último evento, estado) y visible | Should | S2 | Endpoint `/api/estado` + indicador en panel |

### RF-04 — Ficha de evento y compartir

| ID | Requerimiento | Prioridad | Fase | Criterio de aceptación |
|---|---|---|---|---|
| RF-0401 | Ficha: magnitud grande, lugar, profundidad, hora local es-EC (America/Guayaquil), "hace X" | Must | F1 | `toLocaleString("es-EC")` verificado |
| RF-0402 | **Riesgo orientativo provisional (RN-10):** se mantiene la heurística de magnitud y tiempo del prototipo como referencia cualitativa, rotulada como no pronóstico; no se presenta como modelo validado ni probabilidad. Decisión pendiente: adoptar Omori-Utsu (RF-0404) o retirar el campo | Must | F1 | La ficha indica «orientativo, no pronóstico» y cita al IGEPN; sin cifras de probabilidad ni alerta |
| RF-0403 | Compartir evento: WhatsApp y Telegram primero + "copiar enlace" (Web Share API en móvil) | Must | S2 | Enlace profundo abre la ficha del evento |
| RF-0404 | Réplicas con modelo publicado (Omori-Utsu) — solo si se implementa el modelo; si no, no existe la función | Could | F2 | Sin modelo no hay UI |
| RF-0405 | Reporte "¿Lo sentiste?" (3 niveles) con mapa de reportes | Could | F2 | Patrón de categoría; fase 2 |

### RF-05 — ORION (asistente IA)

| ID | Requerimiento | Prioridad | Fase | Criterio de aceptación |
|---|---|---|---|---|
| RF-0501 | Chat de texto en español que responde sobre el sismo actual y qué hacer; contexto del evento seleccionado incluido en el prompt | Must | F3 | Preguntas de prueba responden con datos del evento |
| RF-0502 | Abstracción `ChatProvider`: producción = Claude API (único gasto); iteración = proveedor free; cambiar proveedor no toca la UI | Must | F3 | Dos implementaciones intercambiables por configuración |
| RF-0503 | La API key del LLM vive solo en el servidor; el navegador nunca la ve | Must | F3 | Inspección de red no muestra la key |
| RF-0504 | Modo emergencia: guía simplificada paso a paso durante un evento | Should | F3 | Flujo probado en demo |
| RF-0505 | Voz: lectura en voz alta con Web Speech API (TTS) en español | Should | F3 | Audio en Chrome/Edge/Android |
| RF-0506 | Guardas: ORION explica, no alerta ni predice; incluye disclaimers y deriva a fuentes oficiales | Must | F3 | Respuestas ante "¿va a haber otro sismo?" no afirman predicciones |
| RF-0507 | Límite de uso (rate limit) por sesión/IP para controlar el costo de Claude | Must | F3 | Prueba de límite superado |

### RF-06 — Infografía automática

| ID | Requerimiento | Prioridad | Fase | Criterio de aceptación |
|---|---|---|---|---|
| RF-0601 | Infografía del evento compuesta en servidor con SVG/Canvas (mapa + datos + marca SAMI UCE + atribución) en <2 s | Must | F4 | Endpoint devuelve SVG/PNG válido |
| RF-0602 | Auto-trigger por umbral configurable (p. ej. M≥4,5 en Ecuador o M≥6 global) + generación manual | Should | F4 | Evento de prueba dispara la generación |
| RF-0603 | Descarga y compartir de la infografía (WhatsApp/Telegram/guardar) | Must | F4 | Imagen descargable desde la ficha |
| RF-0604 | Sin promesas de tiempo: copy de la infografía no menciona "10 segundos"; muestra hora del evento y hora de generación | Must | F4 | Revisión de textos aprobada |
| RF-0605 | Stable Diffusion queda como "fase premium" futura (requiere GPU); no se implementa en MVP | Won't | — | Consta aquí para que nadie lo re-descubra |

### RF-07 — Emergencias

| ID | Requerimiento | Prioridad | Fase | Criterio de aceptación |
|---|---|---|---|---|
| RF-0701 | Guía ANTES / DURANTE / DESPUÉS, mochila de emergencia y primeros auxilios, en lenguaje simple | Must | F6 | Contenido revisado; accesible desde navegación principal |
| RF-0702 | Números de emergencia Ecuador (911, Cruz Roja, IGEPN) visibles | Must | F6 | Enlaces `tel:` funcionan en móvil |
| RF-0703 | Zonas seguras / hospitales: mapa de referencia con fuente declarada (OSM/Overpass u otra citable; no Esri productivo) | Should | F6 | Fuente y licencia documentadas |
| RF-0704 | Contenido crítico disponible offline (cache del service worker) | Should | F6 | Modo avión muestra la guía |

### RF-08 — Noticias y registros publicados

| ID | Requerimiento | Prioridad | Fase | Criterio de aceptación |
|---|---|---|---|---|
| RF-0801 | Feed automático de registros sísmicos desde `/api/sismos` (USGS), ordenado por fecha, con plantilla fija de flyer: magnitud, lugar, hora es-EC, profundidad, atribución y aviso preliminar/IGEPN. Sin IA ni generación de imágenes por evento | Must | F1 | `noticias.html` pinta cards con scroll infinito y texto determinista |
| RF-0802 | Noticias verificadas curadas de fuentes oficiales (IGEPN, SGR/gobierno) y medios aprobados; **sin** agregación abierta. Se presentan separadas del feed automático | Should | F6 | Lista de fuentes aprobada por el equipo y enlace a la fuente original |
| RF-0803 | Push FCM al suscribirse: umbral de magnitud y región configurables por el usuario | Should | S3/S4 | Notificación recibida en Android |
| RF-0804 | ORION resume la noticia verificada en lenguaje simple (bajo demanda); el feed automático no usa IA | Could | F6 | Resumen con enlace a la fuente original |

### RF-09 — Cuentas, roles y admin

| ID | Requerimiento | Prioridad | Fase | Criterio de aceptación |
|---|---|---|---|---|
| RF-0901 | Registro/login con Spring Security + BCrypt y JWT; vigencia 24 h configurable; el registro público crea `USUARIO` | Must | F1 | Token vencido redirige a `auth.html` |
| RF-0902 | Roles `USUARIO`, `RESCATISTA` y `ADMINISTRADOR` en el modelo; listado de usuarios solo para ADMINISTRADOR. Asignación de roles privilegiados queda como propuesta | Should | F2 | Acciones de admin restringidas; sin asignación pública de roles |
| RF-0903 | Acceso al mapa autenticado en móvil y web; el mapa es una sección/panel inferior tras el ingreso | Must | F1 | Sin sesión vigente se redirige a `auth.html` |

**Configuración de secretos (RN-18):** `sami.jwt.secret` se lee de `SAMI_JWT_SECRET` (obligatorio, ≥32 caracteres) y la vigencia de `SAMI_JWT_EXPIRATION_MS` (por defecto `86400000` ms = 24 h). La contraseña de PostgreSQL se lee de `SPRING_DATASOURCE_PASSWORD`. `run-local.ps1` define un secreto **solo de desarrollo**; en despliegue se inyectan como variables de entorno, nunca en el repositorio.

### RF-10 — Localización familiar y SOS (condicionado)

| ID | Requerimiento | Prioridad | Fase | Criterio de aceptación |
|---|---|---|---|---|
| RF-1001 | **Puerta legal previa:** política de datos + flujos de consentimiento escritos y revisados antes de la primera línea de tracking (LOPDP; reglas reforzadas para menores) | Must (gate) | F5 | Documento + flujo aprobados por el equipo |
| RF-1002 | Contactos de confianza con consentimiento mutuo; la ubicación solo la ven contactos aprobados | Should | F5/F2 | Prueba con 2 cuentas |
| RF-1003 | Ubicación en tiempo real con retención mínima (efímera; sin histórico por defecto) | Should | F5/F2 | Inspeccionar DB: sin trazas históricas |
| RF-1004 | Botón SOS que alerta a todos los contactos (con ubicación puntual) | Should | F5/F2 | Prueba end-to-end |
| RF-1005 | Revocación inmediata de consentimiento y borrado de datos del módulo | Must | F5/F2 | Flujo de borrado verificado |

### RF-11 — Distribución y SEO

| ID | Requerimiento | Prioridad | Fase | Criterio de aceptación |
|---|---|---|---|---|
| RF-1101 | Landing pública estática en español con JSON-LD (dataset/FAQ) orientada a "temblor en Ecuador hoy" (patrón QuakeGuard) — sin datos sensibles | Should | F6 | Rich results test pasa |
| RF-1102 | Canal de difusión Telegram tipo `@SismosSAMI` (después del MVP) | Could | F2 | Evaluar tras demo |
| RF-1103 | Licencia del repositorio definida (sugerencia MIT o Apache-2.0) + `NOTICE` si se reutiliza código de terceros | Must | S1 | Archivo `LICENSE` en el repo |

---

## 5. Requerimientos no funcionales

| ID | Categoría | Requerimiento | Verificación |
|---|---|---|---|
| RNF-01 | Rendimiento | Primera carga usable <3 s en 4G simulada (gama media Android); globo interactivo fluido (objetivo ≥30 FPS) | Lighthouse + dispositivo real con throttling |
| RNF-02 | Rendimiento | Infografía SVG generada <2 s server-side; polling USGS 60 s (recomendado por USGS), IGEPN 60-120 s | Medición en logs |
| RNF-03 | Costo | 0 USD/mes excepto Claude API; sin tarjetas registradas antes del sílabo | Revisión de cuentas |
| RNF-04 | Disponibilidad | Degradación con gracia por fuente; estado visible; sin pantallas rotas (best effort free-tier, sin SLA) | Pruebas de caída simulada (mock) |
| RNF-05 | Seguridad | HTTPS; BCrypt; validación de entrada; CORS restringido; rate limit en ORION; API keys solo en servidor (env vars) | Checklist + revisión de código |
| RNF-06 | Privacidad | LOPDP: consentimiento explícito, minimización (ubicación efímera), borrado a solicitud; sin tracking de terceros/ads en MVP | Documento de política + pruebas de flujo |
| RNF-07 | Legal-datos | IGEPN: confirmar por escrito términos antes de republicar en producción; atribución siempre; USGS/OSM citados | Correo a IGEPN + footer |
| RNF-08 | Accesibilidad | WCAG 2.1 AA: contraste verificado (rojo 5,7:1 · naranja 9,7:1 · verde 9,4:1 · texto suave 8,3:1 sobre `#050a14`); foco visible; `aria-live`; no depender solo del color; `prefers-reduced-motion` | axe/Lighthouse + revisión manual |
| RNF-09 | Usabilidad | Español-EC primero; fecha/hora local; lenguaje claro para adultos mayores; targets táctiles ≥44 px | Pruebas con usuario real |
| RNF-10 | Compatibilidad | Últimas 2 versiones Chrome/Edge/Firefox/Safari; Android gama media primario; límites iOS de background documentados | Matriz de pruebas |
| RNF-11 | Mantenibilidad | Arquitectura modular (módulos = futuros microservicios), código en español-EC en UI y inglés en código; linters; tests unitarios + contract test del CSV IGEPN | CI verde |
| RNF-12 | Interoperabilidad | REST/JSON documentado (OpenAPI); SSE/WebSocket para vivo; endpoints versionados `/api/…` | Swagger/OpenAPI publicado localmente |
| RNF-13 | Observabilidad | Logs estructurados de sincronización por fuente; métricas mínimas (últimas sync, errores, latencias) en panel admin | `/api/estado` + logs |
| RNF-14 | Trazabilidad de datos | Toda cifra mostrada lleva fuente + hora; disclaimers de dato preliminar junto a USGS/IGEPN | Revisión UI |
| RNF-15 | Escalabilidad académica | Diseño para decenas de usuarios concurrentes (demo); camino documentado a más (caché, CDN) sin rediseño | Documento de arquitectura §6 |

---

## 6. Arquitectura

### 6.1 Estilo y decisión base (D1, Anexo C)

**Decisión implementada:** **monolito modular por contexto delimitado**, materializado en **dos aplicaciones Spring Boot independientes** — `sami-sismos` (puerto 8081) y `sami-usuarios` (puerto 8082) — más un frontend estático. Cada aplicación usa **arquitectura hexagonal** con capas `domain`, `application` e `infrastructure`; la regla de dependencia es `infrastructure → application → domain` y el dominio no importa Spring, Jakarta Persistence ni JJWT. Razones: límites explícitos por contexto, despliegue y pruebas independientes, y menor costo operativo que una malla de microservicios; ningún referente del dominio usa 6 microservicios en MVP y free-tier no aguanta 6 JVMs 24/7.

- **Plan B (si el sílabo exige microservicios desplegados):** desplegar los módulos como servicios separados en **Oracle Cloud Always Free** (única excepción técnica verificada; tarjeta requerida, capacidad variable, riesgo de reclamación de instancias idle) o demostrar con `docker-compose` local + diagrama en la entrega.
- **Plan C (demo académica):** perfil `docker-compose` con los módulos levantados en local para la presentación.

**Evidencia y decisiones:** el árbol de paquetes real, las alternativas y las consecuencias están en el registro de arquitectura:

- [11 - Arquitectura](https://uce-sami.atlassian.net/wiki/external/MDNhMWMyZjBkNTFiNGNkMTg4OWJiMjdjYmU0NzE1MGI)
- [12 - Decisiones (ADR)](https://uce-sami.atlassian.net/wiki/external/ZTFjNzBjZTI0YjQ0NDFkZmJlZDkxM2ZmMDI2Zjc4NmI)

### 6.2 Modelo de dominio (DDD)

**Contextos delimitados.** El backend se divide en dos contextos con modelo propio; el frontend es un tercer contexto de presentación. Ningún objeto de dominio cruza una frontera: solo DTO, JSON y tokens.

| Contexto | Tipo | Módulo | Modelo propio | Datos que posee |
|---|---|---|---|---|
| Monitoreo Sísmico | Backend | `sami-sismos` · :8081 | Agregado `Sismo` | Tabla `sismos` |
| Identidad y Accesos | Backend | `sami-usuarios` · :8082 | Agregado `Usuario` | Tabla `usuarios` |
| Lectura y Riesgo | Presentación | `frontend` · :5500 | Modelo de vista JS | JWT en `localStorage` |

**Subdominios.** El core es la **lectura sísmica ciudadana** (frontend); la **ingesta del catálogo** y la **resiliencia del servicio** son subdominios de soporte (`sami-sismos`); la **identidad y el acceso**, la **cartografía** y la **persistencia** son genéricos.

**Agregados, objetos de valor y eventos.**

| Agregado | Identidad | Objetos de valor | Invariantes principales | Eventos |
|---|---|---|---|---|
| `Sismo` | `SismoId` (id de la fuente) | `Magnitud`, `Coordenada`, `Profundidad`, `Lugar` | Id, magnitud, coordenada, profundidad y hora obligatorios y válidos; la corrección conserva el id; clase y antigüedad derivadas, no persistidas. | `SismoRegistrado`, `SismoCorregido` |
| `Usuario` | `Long` técnico; `Email` como identidad natural única | `Email`, `NombreUsuario`, `PasswordHash`; enum `Rol` | Email normalizado y único; la contraseña en claro nunca se guarda; el registro público asigna `USUARIO`; las credenciales se verifican contra el hash. | `UsuarioRegistrado`, `AccesoConcedido` |

**Context Map.**

```text
[USGS] --ACL: UsgsClient--> [Monitoreo Sísmico]
                                  |
                                  | Published Language: /api/sismos, /api/estado
                                  v
                         [Lectura y Riesgo (PWA)]
                                  ^
                                  | Published Language: /api/auth/* + JWT
                                  |
                        [Identidad y Accesos]

Monitoreo Sísmico  <-- Separate Ways -->  Identidad y Accesos
        \                                      /
         \-- PostgreSQL compartido, tablas separadas --/
```

**Eventos.** El agregado registra el hecho; la aplicación persiste y solo después publica con `PublicadorEventosPort`. Rehidratar no genera eventos y un fallo de persistencia no publica nada. El adaptador académico es `PublicadorEventosLogger`; se puede sustituir por una cola o un bus sin tocar dominio ni aplicación.

**Trazabilidad.** Glosario término ↔ símbolo ↔ invariante, agregados, Context Map, eventos y reglas RN-01 a RN-21 en [`docs/DDD-MODELO-DOMINIO.md`](DDD-MODELO-DOMINIO.md). Páginas públicas: [05](https://uce-sami.atlassian.net/wiki/external/M2Y1OWMwYjQ1YmI4NDYzYjgzZGU2MTAyNzdlZTA3OTM) · [07](https://uce-sami.atlassian.net/wiki/external/YzExYWFmOTJjODhiNDk2NmIzMTA3YzMwMDEzNTk0NDU) · [08](https://uce-sami.atlassian.net/wiki/external/NDYxYTg0NjUxODhlNDM2ZmEyYzRlNDFjZTAwNWI3ZTI) · [09](https://uce-sami.atlassian.net/wiki/external/YzgwZjU3MWY4NjdhNDEwOGI5N2IyMzllZDZiZTk2NDU) · [10](https://uce-sami.atlassian.net/wiki/external/NDI2YzUzZGU1MjlkNGIwNThiMTE1ZTRmMDg4YTFiZjc).

### 6.3 Componentes

```
Cliente PWA (móvil/escritorio, frontend estático :5500)
  ├─ Mapa MapLibre v5 (globo) + capas sísmicas
  ├─ Panel resumen + filtros + ficha de evento + compartir
  ├─ Chat ORION (texto; TTS Web Speech)
  └─ Guía de emergencias (offline-cache)
        │ HTTPS/JSON
        ├──────────────────────────────┐
        ▼                              ▼
sami-sismos :8081                 sami-usuarios :8082
(hexagonal)                       (hexagonal)
  ├─ inbound/rest: SismoController   ├─ inbound/rest: AuthController, EstadoController
  ├─ application: SismoService       ├─ application: UsuarioService
  ├─ domain: Sismo + puertos         ├─ domain: Usuario, Rol + puertos
  ├─ outbound/usgs: UsgsClient       ├─ outbound/security: JWT + BCrypt
  ├─ outbound/persistence: JPA       ├─ outbound/persistence: JPA
  └─ scheduling: SismoScheduler      └─ config: SecurityConfig, JwtAuthFilter
        │ JPA                              │ JPA
        ▼                                  ▼
   Tabla sismos                       Tabla usuarios
        └────────── PostgreSQL 17 / H2 (demo) ──────────┘
```

Los módulos Alertas, ORION, Infografía y Noticias del plan original son **hoja de ruta**; el MVP entregado implementa Monitoreo Sísmico e Identidad y Accesos.

### 6.4 Modelo de datos (esqueleto)

| Entidad | Campos clave | Notas |
|---|---|---|
| `evento_sismico` | id, fuente, fuente_evento_id, hora_utc, lat, lon, profundidad_km, magnitud, lugar, status, es_oficial, actualizado_en | Dedupe; solo oficiales visibles |
| `fuente_salud` | fuente, ultima_sync, ultimo_evento, estado | RF-0306 |
| `usuario` | id, email, hash, rol, creado_en | F2 |
| `suscripcion_push` | token, umbral_mag, region, idioma, activo | FCM |
| `contacto_confianza` | usuario_id, contacto_id, estado, consentimiento_en | Gate legal F5 |
| `ubicacion_efimera` | usuario_id, lat, lon, ts, expira_en | Sin histórico |
| `noticia` | fuente, titulo, url, publicado_en, resumen_orion | Feed curado |
| `infografia` | evento_id, ruta_svg, generado_en | RF-06 |
| `reporte_sentido` | evento_id, usuario_id, nivel, ts | Fase 2 |

Retención: ubicación efímera con TTL corto; sin almacenar ubicaciones históricas por defecto (LOPDP).

**Implementado en el MVP:** tablas `sismos` (id de fuente, magnitud, lugar, latitud, longitud, profundidad, hora) y `usuarios` (id, nombre, email, hash, rol, fecha de registro). El resto del esqueleto es hoja de ruta.

### 6.5 API (mínimo)

| Endpoint | Método | Propósito |
|---|---|---|
| `/api/sismos?desde&hasta&magMin&fuente` | GET | Lista filtrada (GeoJSON-like) |
| `/api/sismos/{id}` | GET | Ficha de evento |
| `/api/sismos/cercanos?lat&lon&radioKm` | GET | Distancia al más cercano |
| `/api/estado` | GET | Salud de fuentes (RF-0306) |
| `/api/infografia/{eventoId}.svg` | GET | Infografía (RF-0601) |
| `/api/orion/chat` | POST | Chat con contexto del evento (RF-0501/0507) |
| `/api/push/suscribir` | POST | Suscripción FCM (RF-0803) |
| `/api/auth/*` | POST | Registro/login/me (F2) |
| `/api/stream/sismos` | SSE | Actualización viva (RF-0210) |

Contratos documentados con OpenAPI (springdoc); el adapter IGEPN lleva **test de contrato** que falla si cambia la cabecera del CSV (RNF-11).

**Implementado y verificado en el MVP:** `GET /api/sismos`, `GET /api/sismos/{id}`, `GET /api/estado`, `POST /api/auth/registro` (201), `POST /api/auth/login` (200), `GET /api/auth/perfil` y `GET /api/auth/usuarios`. Los errores de negocio responden 400, 401 o 404 con un campo `message`.

### 6.6 Despliegue (D7)

**Propuesta:** dos servicios web (`sami-sismos` y `sami-usuarios`) en **Render free** (512 MB / 0,1 CPU cada uno; sleep a los 15 min idle — aceptar cold start ~1 min en demo y documentarlo; keep-alive opcional con cron externo gratuito si el sílabo lo permite) + **PostgreSQL gestionada free en Neon o Supabase** (evitar Postgres free de Render: expira a los 30 días). CI con GitHub Actions (build + tests + lint). Docker multi-stage para portabilidad. **No** registrar tarjetas antes de confirmar el sílabo (S3).

---

## 7. Stack tecnológico (consenso)

| Capa | Elección | Versión / detalle | Descartes y razón |
|---|---|---|---|
| Frontend | **HTML/CSS/JS vanilla + PWA** (sin framework) | Service worker propio; sin build step | ❌ React (complejidad innecesaria para el MVP; el prototipo es vanilla); ❌ Thymeleaf para el mapa (solo si se usa en landing SEO o admin) |
| Mapa | **MapLibre GL JS** | v5, `projection: globe`; pinear versión exacta | ❌ Globe.gl (más pesado; el plan lo decía, el prototipo ya eligió MapLibre — unificar al prototipo) |
| Tiles/base | **OpenFreeMap / OSM dark** con atribución (propuesta); Esri solo como referencia académica no productiva | — | ❌ Esri World Imagery en producción (términos: no comercial, terceros, discontinuable — D6) |
| Backend | **Java 17 + Spring Boot 3.x + Maven** | Spring Web, Security, Data JPA, @Scheduled, WebSocket/SSE | ✅ Dominio previo del equipo (proyecto ganador anterior) |
| Auth | Spring Security + BCrypt; sesión multi-dispositivo | F2 | — |
| Base de datos | **PostgreSQL 17** + caché Caffeine | Neon/Supabase free; migraciones Flyway | ❌ Postgres free de Render (30 días); ❌ Firestore (cobro por lectura) |
| Sismos globales | **USGS API** (GeoJSON, sin key) | Polling 60 s; 20k eventos/consulta | — |
| Sismos Ecuador | **CSV IGEPN** (adapter con contrato) + fallback USGS | Solo `status` confirmed/reviewed; confirmar términos por escrito | ❌ Scraping HTML (frágil); ❌ "API IGEPN" (no existe) |
| ORION | **Claude API** tras `ChatProvider`; iteraciones con proveedor free | El único costo aceptado; LLM fuera del camino crítico | ❌ Gemini (descartado); ❌ modelos opencode free (fallan en el entorno hijo); sin hard-dependencia |
| Voz | Web Speech API (TTS; STT como Could) | Gratis, navegador | — |
| Infografía | **SVG/Canvas server-side** (<2 s) | Marca SAMI UCE + atribución | ❌ Stable Diffusion en MVP (GPU; HF free = 0 créditos — D3) |
| Push | **Firebase FCM** | Gratis (sin el tope "1M/mes" del plan) | — |
| Geocodificación/zonas seguras | OSM/Overpass (Should, F6) | Fuente declarada | ❌ datos propietarios |
| Hosting | **Render free (1 servicio) + Neon/Supabase** | Plan B: Oracle Always Free si sílabo exige N servicios | ❌ 6 JVMs en cualquier free-tier (D1) |
| CI/CD | GitHub Actions + Squash merge | Pipeline: build, tests, lint | — |
| Herramientas | Git/GitHub, GitHub Projects (Scrum 4), NetBeans 22 o VS Code, PgAdmin 4, Postman/Insomnia | — | — |
| Licencia del repo | Por definir: propuesta **MIT o Apache-2.0** + `NOTICE` | RF-1103 | ❌ AGPL heredada por copiar EarthNet; ❌ código sin licencia |

**Costos:** todo free-tier excepto Claude API. Riesgos de costo documentados en §10.

---

## 8. Guía de diseño UI (front)

### 8.1 Principios

Premium y urgente (no genérico), pero **calmado en emergencia**: la info primero, sin alarmismo. Móvil primero real (gama media Android). Toda cifra con fuente + hora. El diseño validado del prototipo se conserva; los cambios se listan como decisiones (D4).

### 8.2 Paleta (tokens verificados del prototipo — mantener)

| Token | Valor | Uso |
|---|---|---|
| `--fondo` | `#050a14` | Fondo base de la app |
| `--panel` | `rgba(8, 15, 30, 0.88)` + `blur(10-12px)` | Paneles glass (resumen, ficha) |
| `--borde` | `rgba(140, 170, 220, 0.2)` | Bordes y separadores |
| `--texto` | `#e8eefb` | Texto principal |
| `--texto-suave` | `#8fa0c0` | Texto secundario (8,3:1 sobre fondo ✔ AA) |
| `--rojo` | `#ff4136` | Sismos: magnitud ≥6,0 (más grave). Fuera del mapa: SOS (5,7:1 ✔) |
| `--naranja` | `#ff9f1c` | Sismos: magnitud 4,0–5,9 / atención (9,7:1 ✔) |
| `--verde` | `#2ecc71` | Sismos: magnitud <4,0 / ok (9,4:1 ✔) |
| Cielo globo | `#0b1e3a` / `#2a5a9c` | `sky-color` / `horizon-color` de MapLibre |
| Fondo globo | `#02060f` + `assets/fondo-universo.jpg` (ESO/S. Brunier, CC BY 4.0) | CSS estático de `#globo` con viñeta; la capa `fondo` de MapLibre queda transparente |

Semántica visual (D4): **color semántico = magnitud** (convención de semáforo familiar, umbral SAMI rojo ≥6,0) · **tamaño del punto = magnitud** · **tamaño de la onda = alcance (km)** · **antigüedad = opacidad** del punto y del halo (≤1 h 1,0 · ≤24 h 0,55 · resto 0,25). Las zonas MMI de alcance usan una escala propia de intensidad, no la paleta del marcador; aunque VII y V comparten hex, pertenecen a otra capa y no cambian la clase del sismo. Nunca depender solo del color: el tamaño del punto y de la onda aportan redundancia.

### 8.3 Tipografía

- Familia: `"Segoe UI", system-ui, -apple-system, Roboto, sans-serif` (como el prototipo). Sin webfonts externas en MVP (rendimiento).
- Cifras de datos: `font-variant-numeric: tabular-nums`; opcional mono (`ui-monospace`) para bloques técnicos (patrón QGM), como Should.
- Escala sugerida: magnitud en ficha 40-48 px bold; títulos 20-24 px; cuerpo 14-16 px; secundario 12-13 px. Mínimo táctil 44 px.

### 8.4 Componentes (inventario del prototipo a portar)

Panel de resumen colapsable (cabecera con mini-contadores + botón ▾) · leyenda de filas con contador por franja · estado "Actualizado a las HH:MM" · ayuda de interacción · ficha de detalle (aside/bottom-sheet móvil) con magnitud grande, lugar, profundidad, hora local, "hace", nota de fuente · aviso inferior de datos preliminares + IGEPN oficial · toast de feedback · banner de error con reintento · botón SOS (rojo, solo F5) · chat ORION · tarjeta de infografía · tarjetas de emergencias (contenido estático) · chips de filtro (fecha/magnitud/fuente).

Estados: selección con anillo; punto pulsante ≤1 h; hover/focus visibles; esqueleto de carga en panel; empty state "Sin sismos en el rango".

### 8.5 Bibliotecas y assets

| Necesidad | Elección | Nota |
|---|---|---|
| Mapa | MapLibre GL JS v5 (jsdelivr, pinear versión; evaluar self-host) | Prototipo ya lo usa |
| Iconos | SVG inline propios | Sin librería de iconos |
| CSS | Vanilla con variables CSS; sin framework | Tokens §8.2 |
| Animaciones | CSS (`pulse`, `fade`); respetar `prefers-reduced-motion` | Sin librerías |
| Voz | Web Speech API (nativo) | Chrome/Edge/Android; degradar sin él |
| Compartir | Web Share API con fallback a enlaces wa.me / t.me | RF-0403 |
| Push | Firebase JS SDK (FCM) | Solo con opt-in |
| PWA | manifest + service worker propios (modelo QuakesPH, MIT — atribuir) | RF-0102 |

### 8.6 Accesibilidad y copy

WCAG 2.1 AA (RNF-08): foco teclado visible, `aria-label`/`aria-live` en panel y ficha, alternativas textuales al mapa (los contadores y la ficha son la vía accesible), contraste ya verificado. Copy en español-EC, sin alarmismo ("Dato preliminar. Fuente: USGS. Información oficial en Ecuador: IGEPN."), disclaimer de IA en ORION ("ORION explica, no predice"), y **prohibido** el copy "10 segundos" / "más rápido que los medios".

---

## 9. Alcance MVP, fases y trazabilidad

### 9.1 Definición de MVP (demo académica)

Must completos: RF-01 (PWA), RF-02 (mapa completo), RF-03 (USGS; IGEPN si el contrato está verde), RF-0401-0403 (ficha + compartir), RF-05 (ORION texto + guardas; voz como Should), RF-06 (infografía SVG), RF-07 (emergencias 0701-0702), RF-0801 (feed de registros con plantilla), RF-0901/RF-0903 (login y mapa autenticado), RNF-01..09. **Should** (si el tiempo alcanza): notificaciones push, noticias verificadas (RF-0802), SEO, SSE, voz. **Fase 2 (semestre):** familia+SOS con gate legal, ¿lo sentiste?, Omori-Utsu, Telegram, i18n EN.

### 9.2 Mapa de fases (Plan Maestro ajustado)

| Fase | Semanas | Contenido (ajustado con evaluación) |
|---|---|---|
| F1 | 1-2 | MVP mapa: MapLibre globo, USGS, semántica visual D4 (color y tamaño del punto = magnitud; onda = alcance; opacidad = antigüedad), ficha, geolocalización, PWA s1, filtros fecha/magnitud |
| F2 | 2-3 | Auth y usuarios (Spring Security) |
| F3 | 3-4 | ORION: ChatProvider + Claude + guardas; voz Should |
| F4 | 4-5 | Infografía SVG + auto-trigger + compartir |
| F5 | 5-6 | Familia + SOS — **solo tras gate legal RF-1001** (evaluación: al final, no MVP) |
| F6 | 6-7 | Emergencias + noticias verificadas + landing SEO |
| F7 | 7-8 | Pulido responsive, pruebas con datos reales, demo, estrategia de medios (honesta) |

### 9.3 Trazabilidad con el board (sprints 14 días desde 2026-10-20)

| Sprint | Fechas | Foco | RF/Entregable |
|---|---|---|---|
| S1 | 20-oct → 02-nov | F1 + base | RF-01, RF-02, RF-03 (USGS), RF-0401/0402, LICENSE, CI |
| S2 | 03-nov → 16-nov | Fuentes + cuentas | RF-0302/0303/0304/0306, RF-0403, RF-09 |
| S3 | 17-nov → 30-nov | ORION + vivo | RF-05, RF-0210, inicio RF-08-0803 |
| S4 | 01-dic → 14-dic | Infografía + cierre MVP | RF-06, RF-07, RF-1101, burndown demo |
| S5-S6 | dic-ene | Fase 2 condicionada | RF-10 (gate legal), RF-0405, RF-0404, RF-1102 |

### 9.4 Equipo (del Plan Maestro; ratificar con nombres reales en README)

| Rol asignado (plan) | Foco según este SRS |
|---|---|
| Andrés Vinueza (líder) | Módulo Sismos + adapter USGS/IGEPN + integración + CI |
| Victor Cumbicus (probable) | Frontend: mapa, PWA, geolocalización, push |
| Integrante 3 | ORION + emergencias + voz |
| Integrante 4 (si se suma) | Cuentas/seguridad + infografía + testing/docs |

---

## 10. Riesgos y mitigaciones

| # | Riesgo | Prob. | Impacto | Mitigación |
|---|---|---|---|---|
| R1 | Sílabo exige herramientas desconocidas (Docker/K8s/microservicios desplegados) | Media | Alto | Congelar D1/D7 hasta confirmar; Plan B/C §6.1; no comprar ni registrar nada aún |
| R2 | Reputación: primer error de datos o promesa incumplida | Baja | Muy alto | Solo fuentes oficiales; nada de alertas propias; copy honesto (prohibido "10 s") |
| R3 | IGEPN: términos de datos o CSV cambia/cae | Media | Alto | Confirmación por escrito (acción §11); test de contrato; fallback USGS |
| R4 | Costo Claude API sin free-tier | Media | Medio | Rate limit, ChatProvider con proveedor free para iterar, presupuesto mínimo |
| R5 | Free-tier: cold start Render (sleep 15 min), DB expira (evitar Render Postgres) | Alta | Medio | Neon free; keep-alive opcional; demo calentada antes de presentar |
| R6 | Equipo incompleto o sobrecargado (3-4 personas, 2 materias) | Media | Alto | MoSCoW estricto; fases cortas; fase 2 condicionada, no bloqueante |
| R7 | Localización familiar: riesgo legal (LOPDP) y de batería/backend | Media | Alto | Gate legal RF-1001; ubicación efímera; fase tardía |
| R8 | Tiles/latencia en móvil gama media (globo pesado) | Media | Medio | RF-0209 modo rendimiento; medir antes de F7 |
| R9 | Falsos positivos percibidos por datos preliminares USGS/IGEPN | Media | Alto | `status` + disclaimers + "preliminar/revisado" visible |
| R10 | Licencias de terceros (copiar sin licencia) | Baja | Muy alto | Anexo A; `NOTICE`; revisar cada PR |

---

## 11. Acciones inmediatas

1. **Confirmar sílabo** y herramientas obligatorias → actualizar D1/D7 (Anexo C).
2. **Ratificar D1-D8** en la primera reunión de equipo (este documento es la base).
3. **Enviar correo al IGEPN** solicitando confirmación escrita de términos para republicar eventos (R3).
4. **Definir licencia del repo** (MIT/Apache-2.0) + crear `LICENSE` y `NOTICE`.
5. **Registrar equipo real** en README y asignar issues #1-#4 del board; crear issues por RF Must de S1.
6. **Congelar la semántica de color (D4)** y portar `mapa-movil.html` a la base del proyecto.
7. **Crear fixture de contrato IGEPN** y primer test de integración USGS (CI desde S1).

---

## Anexo A — Competidores y licencias (resumen de la evaluación)

| Referente | Qué enseña | Licencia/estado |
|---|---|---|
| Earthquake Network | Control de falsos positivos (1 FA/año); countdown; reportes | Cerrado |
| MyShake | Batería primero; medir latencia; ML en el teléfono | Cerrado |
| LastQuake | Personalización de notificaciones; bots; 37 idiomas | Cerrado |
| Google Android Alerts | Ecuador feb-2025: alertar sin confirmación quema confianza | Cerrado |
| EarthNet-EEW | Presupuestos de latencia; consenso; "nada de ML" crítico | **AGPL-3.0**: estudiar, no copiar |
| ALERTIX-AI | Arquitectura multi-amenaza con 0 APIs de pago; Omori-Utsu | Apache-2.0: reutilizable con atribución |
| QuakesPH | PWA vanilla completa, offline, accesible | MIT: reutilizable |
| Global-Quake-Monitor | Three.js/Globe.gl, panel con contadores | MIT: reutilizable |
| quakeguard / seismic-live | Growth: PWA+push+SEO | **Sin licencia: prohibido copiar** |

## Anexo B — Glosario sísmico mínimo

Magnitud (energía liberada; escala del evento), profundidad (km; someros = mayor sacudida superficial), epicentro (proyección en superficie), réplica (sismo posterior en la misma zona; modelo Omori-Utsu para su decaimiento), preliminar vs revisado (los datos se corrigen; IGEPN publica `status`), EEW (alerta en segundos — fuera de alcance), intensidad (efecto local; distinta de magnitud).

## Anexo C — Decisiones abiertas para consenso

| ID | Decisión | Propuesta (recomendada por la evaluación rev.4) | Estado |
|---|---|---|---|
| D1 | Arquitectura de despliegue | Monolito modular en 1 servicio; Plan B Oracle si el sílabo exige | *pendiente sílabo* |
| D2 | Biblioteca del mapa | MapLibre GL v5 (globo) — unificar documentos al prototipo; retirar Globe.gl | *propuesta* |
| D3 | Infografía | SVG/Canvas server-side (<2 s); Stable Diffusion "premium" fuera del MVP | *propuesta* |
| D4 | Semántica visual | Color y tamaño del punto = magnitud; onda = alcance; opacidad = antigüedad | *aplicada* |
| D5 | Frontend | Vanilla PWA sin framework (React descartado; Thymeleaf solo landing/admin) | *propuesta* |
| D6 | Tiles | OpenFreeMap/OSM con atribución; Esri solo referencia académica no productiva | *propuesta* |
| D7 | Hosting | Render free (1 servicio) + Neon/Supabase; sin tarjetas antes del sílabo | *pendiente sílabo* |
| D8 | Familia/SOS | Fase 2 con gate legal (RF-1001); no MVP | *propuesta* |
| D9 | Riesgo de réplicas | Heurística orientativa provisional (RN-10) en el MVP, rotulada como no pronóstico; Omori-Utsu o retirada según ratificación en fase 2 | *aplicada (provisional)* |

## Anexo D — Fuentes

- `Plan/SAMI_Plan_Maestro.pdf` (visión, stack, fases, equipo, prompt maestro).
- `docs/EVALUACION-SAMI.md` rev. 4 (todas las verificaciones web: USGS, IGEPN CSV, Esri, Render, Claude, HF, Oracle, licencias, Playwright).
- Prototipos `mapa-movil.html`, `Plan/mapa-mejorado.html` (tokens, componentes, capas MapLibre).
- IGEPN: https://www.igepn.edu.ec · CSV: https://www.igepn.edu.ec/portal/eventos/www/events.csv · Telegram: https://t.me/SismosVolcanesIGEPN
- USGS: https://earthquake.usgs.gov/earthquakes/feed/v1.0/geojson.php · FCM: https://firebase.google.com/docs/cloud-messaging · MapLibre: https://maplibre.org

---

*Fin de la revisión 1. Cambios posteriores requieren actualizar §9.3 (sprints) y el Anexo C.*
