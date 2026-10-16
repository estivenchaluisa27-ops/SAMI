# SAMI — Evaluación crítica del plan

- **Fecha:** 2026-10-16
- **Fuente:** `Plan/SAMI_Plan_Maestro.pdf` (9 páginas) + `Plan/mapa-mejorado.html` (prototipo funcional)
- **Método:** cada afirmación "gratis" se verificó contra fuentes primarias (docs oficiales, pricing vigente, schema GraphQL de GitHub); similares buscados en GitHub y web el mismo día.

**Qué propone:** plataforma web sísmica (mapa 3D, asistente ORION con voz, infografía IA, localización familiar + SOS, emergencias, noticias) con 6 microservicios Spring Boot, equipo 3–4, 8 semanas. Base real: prototipo del mapa funcionando (MapLibre + USGS) y experiencia previa ganadora con ese stack. Eso es lo más sólido del plan.

## 1. Verificación free-tier: reclamo vs. realidad

| Reclamo del plan | Veredicto |
|---|---|
| USGS "gratis" | ✅ **Cierto.** Sin key, sin cuota; límite 20.000 eventos/consulta. Feeds GeoJSON actualizados cada minuto. Polling cada 60s es el uso recomendado. |
| IGEPN "API gratis" | ❌ **No existe API pública.** Solo página HTML "Últimos Sismos". Integrarlo = scraping (frágil, puede romperse con cualquier rediseño). Es el hueco técnico más grande del plan. |
| Claude API (ORION) | ✅ **Costo aceptado y presupuestado.** No hay free-tier: solo ~$5 de prueba por única vez (~14 días). Es el único gasto que el equipo contempla; las primeras iteraciones se harán con modelos de APIs gratuitas. |
| Stable Diffusion "gratis" | ⚠️ **Engañoso.** El modelo es abierto, el cómputo no: generar en <10s exige GPU. HF Inference gratis hoy es ~$0.10/mes y sirve CPU; imagen/GPU se paga por segundo. Sin GPU propia o budget, no hay "imagen en 10 segundos". |
| Firebase FCM "gratis hasta 1M/mes" | ✅ **Cierto y mejor:** FCM es gratis ilimitado (no existe ese tope de 1M). Ojo con lo que el plan no dice: Auth gratis hasta 50K usuarios, pero Firestore cobra por lectura — un spike de tráfico en un sismo real sí puede facturar. |
| Tiles satelitales Esri (prototipo) | ⚠️ **Zona gris legal.** World Imagery exige licencia ArcGIS para varios usos; solo uso no-comercial con atribución está permitido. El crédito en el footer está (bien), pero para producción conviene Carto/OSM o cuenta developer de Esri. |
| Globe.gl, MapLibre, React, Spring, PostgreSQL | ✅ **Todo open-source real** (MIT/BSD/Apache). Sin riesgo. |
| Hosting de 6 microservicios Java | ❌ **El costo oculto.** El plan no dice dónde se despliega. Render free duerme los servicios (cold start de ~1 min: mata la promesa de "10 segundos"); workers/cron no tienen plan gratis. 6 JVMs no caben en ningún free-tier. |

## 2. Ya existen — y varios son open-source

**Competencia directa (cerrada):** Earthquake Network / Sismo Detector (20M+ descargas, detección por red de smartphones + chat de emergencia), MyShake (UC Berkeley + ShakeAlert, 1.6M descargas), apps USGS/IGEPN oficiales, LastQuake (EMSC).

**Open-source que se solapa con SAMI:**
- `Vor7reX/Global-Quake-Monitor` y `qbb84/seismic-live` — globo 3D + USGS, exactamente la Fase 1, ya hechos.
- `0XSreekar/ALERTIX-AI` — alerta multi-amenaza con SOS y **cero APIs de pago** (prueba de que ORION puede construirse sin Claude).
- `EarthNet-EEW/earthnet` — **alerta temprana sísmica open-source para Latinoamérica**, justo la región objetivo.
- Infra seria existente: SeisComP, OpenQuake (GEM), Earthworm del USGS.

**Implicación:** el mapa 3D con USGS **no es diferenciador** (hay clones en GitHub). El diferenciador real es el paquete localizado: IGEPN + español + guía de emergencias Ecuador + respaldo UCE.

## 3. Riesgos críticos (ordenados por daño)

1. **La promesa de los 10 segundos es físicamente imposible.** USGS publica minutos después de detectar; IGEPN también tarda minutos. Reformular a "minutos": mantener "10 segundos" mata la credibilidad ante el primer sismo real.
2. **6 microservicios en 8 semanas con equipo en formación.** Sin Eureka/Kafka/Docker en el plan, esos "microservicios" son un monolito distribuido con toda la latencia y ningún beneficio. Un monolito modular desplegado como 1 servicio es lo que cabe en el tiempo y en el free-tier.
3. **El "riesgo de réplicas" del prototipo es una fórmula inventada** (`mag>=6 + horas`). En una app de emergencias: o se calcula con un modelo publicado (Omori-Utsu) o se elimina y se muestra solo magnitud/profundidad oficiales.
4. **Localización familiar en tiempo real** = módulo más caro en batería, backend (WebSockets siempre abiertos) y ley: la Ley de Protección de Datos de Ecuador exige consentimiento explícito y suma reglas para menores. Material de fase tardía, no de MVP.
5. **Equipo + sílabo por confirmar.** No registrar tarjetas en ningún servicio antes del sílabo.
6. **Inconsistencia mapa:** el plan dice Globe.gl, el prototipo usa MapLibre (mejor decisión: más ligero). Unificar el documento al prototipo.
7. **Sección de skills irrelevante** para la presentación académica. Sacarla del documento para el profesor.

## 4. Recomendaciones (priorizadas)

1. **ORION sobre Claude API con interfaz LLM abstraída** (`ChatProvider`): el modelo es el único costo que el equipo contempla pagar. Primeras iteraciones con modelos de APIs gratuitas para validar prompts y flujo; la interfaz permite cambiar de proveedor sin reescribir.
2. **Infografía MVP sin difusión:** componer la imagen en servidor con SVG/Canvas (mapa + datos) en <2s reales y gratis; Stable Diffusion queda como "fase premium".
3. **Fuente IGEPN = scraper con contrato:** adapter `SismoSource` con USGS primario e IGEPN-scraper secundario + caché; si el HTML cambia, el sistema degrada a USGS en vez de caerse.
4. **Recortar el claim a "la primera infografía universitaria en minutos"** y orientar la historia de medios a lo local (IGEPN + español + UCE), no a la velocidad imposible.
5. **Despliegue: 1 servicio + DB gestionada free** (servicio web + Postgres free); arquitectura modular para extraer microservicios si el sílabo los exige.
6. **Mover SOS/familia al final del cronograma** y agregar historia legal: consentimiento + política de datos antes de una línea de código de tracking.

**Veredicto:** proyecto viable y bien arrancado (prototipo + stack dominado), pero el plan vende como gratis lo que no lo es, promete velocidad imposible y sobredimensiona arquitectura. Con los 6 ajustes, el MVP de 8 semanas es realista y defendible.
