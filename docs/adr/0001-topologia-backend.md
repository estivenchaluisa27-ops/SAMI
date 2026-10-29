# ADR-0001: Topología del backend

- **Estado:** Propuesto
- **Fecha:** 2026-10-29
- **Decisores:** Equipo SAMI (4 personas), Product Owner y Scrum Master
- **Revisores:** Docente de la asignatura
- **Issue:** #N (reemplazar por el número real)
- **Relacionado:** ADR-0002

## Contexto

SAMI es una plataforma web/PWA de información sísmica para Ecuador. El MVP incluye mapa interactivo, consulta de eventos, ficha de detalle, ORION (asistente con LLM) e infografía. Las fuentes principales son IGEPN (CSV no documentado) y USGS (GeoJSON).

El equipo es de 4 personas, el plazo es de 8 semanas y el presupuesto de infraestructura es de aproximadamente $5–10 mensuales.

El Plan Maestro propone 6 microservicios Spring Boot. La evaluación interna (`docs/EVALUACION-SAMI.md`) recomienda un monolito modular por tiempo y riesgo. Sin embargo, el sílabo exige microservicios. El problema no es “monolito o microservicios”, sino **cuál es el mínimo de microservicios que cumple el sílabo sin convertirse en un monolito distribuido**.

Restricciones:

- 4 personas y 8 semanas.
- Primer proyecto Spring Boot en producción para varios integrantes.
- VPS objetivo de 4 GB de RAM.
- Sin equipo de operaciones 24/7.
- La demo debe funcionar localmente si falla la red.

## Decisión

Se implementan **4 desplegables: 3 servicios de negocio + 1 API Gateway**.

| Desplegable | Responsabilidad | Persistencia | Expuesto a Internet |
|---|---|---|---|
| `sami-gateway` | Punto único de entrada, ruteo, CORS, límites básicos, request ID y validación de token interno | Ninguna | Sí, detrás de Caddy |
| `sami-core` | Catálogo canónico de eventos, consultas, filtros, ficha de detalle y futuras funciones de usuario | Schema `core` | Solo a través del gateway |
| `sami-ingest` | Adaptadores IGEPN/USGS, polling, normalización, deduplicación, salud de fuentes y outbox | Schema `ingest` | No |
| `sami-ai` | ORION, resúmenes, infografías y proveedor LLM abstraído | Schema `ai` | Solo a través del gateway |

El gateway **no es un microservicio de negocio**: es un componente de borde. Por eso la solución tiene 3 microservicios de negocio.

### Reglas de arquitectura

- **Sin Eureka:** Docker Compose resuelve los servicios por nombre (`sami-core`, `sami-ingest`, `sami-ai`). El gateway usa rutas estáticas.
- **Sin Kafka:** la comunicación es REST/JSON. La ingesta usa una tabla outbox y reintentos con backoff.
- **Sin Kubernetes:** el despliegue es Docker Compose.
- **Sin transacciones distribuidas:** consistencia eventual e idempotencia.
- **Sin acceso cruzado a tablas:** cada servicio accede solo a su schema.
- **Sin WebSockets en el MVP:** el frontend hace polling cada 60 segundos.
- **Sin microservicios de notificaciones, reportes o usuarios en el MVP:** esas funciones quedan como módulos internos de `sami-core` hasta que exista una necesidad medida.

### Flujo

```mermaid
flowchart LR
    FE["Frontend PWA<br/>Cloudflare Pages"] --> GW["sami-gateway<br/>API Gateway"]
    GW --> CORE["sami-core<br/>Eventos y API pública"]
    GW --> AI["sami-ai<br/>ORION / infografías"]
    ING["sami-ingest<br/>IGEPN + USGS"] -->|"REST interno + outbox"| CORE
    AI -->|"REST interno"| CORE
    CORE --> DB[("PostgreSQL<br/>core | ingest | ai")]
    ING --> DB
    AI --> DB
```

## Propiedad de datos

| Servicio | Schema | Datos que posee |
|---|---|---|
| `sami-core` | `core` | Eventos publicados, revisiones, usuarios/favoritos/reportes en fases futuras |
| `sami-ingest` | `ingest` | Respuestas crudas, eventos normalizados en staging, salud de fuentes, claves de deduplicación y outbox |
| `sami-ai` | `ai` | Conversaciones, caché y auditoría de ORION, si se persisten |
| `sami-gateway` | — | No persiste datos |

`sami-ingest` normaliza y envía el evento a `sami-core` mediante un endpoint interno idempotente. Si `sami-core` no está disponible, guarda el envío en `ingest.outbox` y reintenta. `sami-core` es el dueño del evento canónico publicado.

## Contratos iniciales

Públicos, a través del gateway:

- `GET /api/v1/events?from=&to=&minMagnitude=&source=`
- `GET /api/v1/events/{id}`
- `POST /api/v1/orion/chat`

Internos, solo en la red Docker:

- `POST /internal/v1/events/upsert`
- `GET /internal/v1/events/{id}`
- `GET /internal/v1/sources/health`

Reglas:

- JSON y UTF-8.
- Fechas en UTC, formato ISO-8601.
- IDs UUID.
- Versionado en la URL (`/api/v1`).
- OpenAPI 3.0 por servicio.
- `Idempotency-Key` en el upsert de eventos.
- Timeouts, reintentos y circuit breaker en llamadas internas.
- Solo se publican eventos con estado confirmado/revisado; los preliminares se almacenan, pero no se exponen por defecto.

## Consecuencias

### Positivas

- Cumple el requisito de microservicios del sílabo.
- Separa los tres riesgos principales: ingesta externa, lectura/API y LLM.
- Permite desplegar y escalar `sami-ai` o `sami-ingest` por separado.
- Mantiene el sistema pequeño: 4 JVM, no 6.
- El gateway centraliza CORS, ruteo y trazabilidad.
- La demo local sigue funcionando con Docker Compose.

### Negativas y mitigaciones

- **Más consumo de RAM que un monolito.** Se usan límites de memoria por contenedor y JVM con `MaxRAMPercentage`.
- **Mayor latencia por llamadas de red.** Son llamadas internas en la misma red Docker; se evitan cadenas largas.
- **Riesgo de monolito distribuido.** Se mitiga con límites claros, contratos y sin acceso cruzado a tablas.
- **Más complejidad operativa.** Docker Compose y healthchecks reducen la carga; no se añade Kubernetes.
- **Fallo parcial.** Si `sami-ai` cae, el mapa sigue funcionando y ORION muestra un fallback. Si `sami-ingest` cae, se muestran los últimos eventos con aviso de datos desactualizados.
- **Equipo aprendiendo.** Se priorizan contratos simples, pruebas de contrato y un solo repositorio.

## Alternativas consideradas

### 1. Monolito modular

Es la opción técnicamente más segura para 8 semanas y la que recomienda la evaluación interna. Se descarta porque el sílabo exige microservicios. Si el docente acepta un monolito modular, esta decisión debe revisarse antes de implementar.

### 2. Seis microservicios del Plan Maestro

Se descarta por costo operativo: 6 JVM no caben cómodamente en 4 GB, multiplican la configuración y el equipo no tiene tiempo para operar 6 servicios. Sería un monolito distribuido.

### 3. Dos servicios de negocio + gateway

Se descarta porque `sami-ai` tiene un perfil de fallo y escalado distinto: depende de un proveedor externo y puede degradarse sin afectar el mapa. Separarlo tiene valor real.

### 4. Funciones serverless

Se descarta para el MVP por cold starts, por el polling persistente de fuentes y porque complica la demo local. Podría evaluarse para tareas puntuales en el futuro.

### 5. Kubernetes

Se descarta por complejidad operativa. Docker Compose es suficiente para 4 servicios y un equipo de 4 personas.

## Criterios de aceptación

- `docker compose up` levanta gateway, core, ingest, ai y PostgreSQL.
- Solo el gateway es accesible desde fuera de la red Docker.
- El gateway enruta correctamente los endpoints públicos.
- `sami-ingest` consulta IGEPN y USGS, normaliza y reintenta si core falla.
- `sami-core` devuelve eventos y aplica filtros.
- `sami-ai` responde con un fallback si el proveedor LLM falla.
- Cada servicio expone `/actuator/health`.
- Existe OpenAPI para los endpoints públicos.
- No se usa Eureka, Kafka ni Kubernetes.
- El equipo y el docente aprueban este ADR.

## Notas de implementación

- Java 17 LTS y Spring Boot 3.x.
- Un repositorio con carpetas `services/sami-gateway`, `services/sami-core`, `services/sami-ingest`, `services/sami-ai` y `frontend/`.
- Cada servicio tiene su propio Dockerfile multi-stage.
- Flyway por schema; no se hacen joins entre schemas.
- Pruebas unitarias, de contrato y de integración con Testcontainers.
- GitHub Actions ejecuta build y tests; el despliegue inicial es manual.
- Logs JSON con request ID; sin stack completo de observabilidad en el MVP.
- Spring Cloud Gateway para el borde.
- `sami-ingest` usa `@Scheduled` cada 60 segundos.
- `sami-ai` usa una interfaz `ChatProvider` para poder cambiar de proveedor.

## Preguntas abiertas

- ¿El docente acepta 4 desplegables como cumplimiento de “microservicios”?
- ¿El equipo tiene experiencia previa con Spring Cloud Gateway?
- ¿Los issues reales de topología y hosting ya existen?
- ¿El sílabo exige exactamente 6 servicios o solo exige arquitectura de microservicios?

## Referencias

- `docs/EVALUACION-SAMI.md`
- `Plan/SAMI_Plan_Maestro.pdf`
- ADR-0002: Hosting de datos y cómputo
- Spring Cloud Gateway: https://spring.io/projects/spring-cloud-gateway
- Docker Compose: https://docs.docker.com/compose/

## Historial

| Fecha | Cambio | Autor |
|---|---|---|
| 2026-10-29 | Versión inicial | Equipo SAMI |