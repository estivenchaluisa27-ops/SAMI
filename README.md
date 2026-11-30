# SAMI

Sistema de Alerta y Monitoreo Inteligente — información sísmica para Ecuador. Repositorio del equipo (4 personas).

## Enlaces públicos

| Recurso | Enlace |
|---|---|
| GitHub | https://github.com/estivenchaluisa27-ops/SAMI |
| Confluence | https://uce-sami.atlassian.net/wiki/external/YzYyZmM4NDA1ZjgzNDE3ZDkyYWY1Yzk2ZmY3MDM0ZDM |
| Lenguaje ubicuo | https://uce-sami.atlassian.net/wiki/external/M2Y1OWMwYjQ1YmI4NDYzYjgzZGU2MTAyNzdlZTA3OTM |
| Reglas e invariantes | https://uce-sami.atlassian.net/wiki/external/YmI5NTY0NWFjYjQ5NDI5ZmE1Y2JhMjk0ZjVkZWY0NDc |
| Subdominios | https://uce-sami.atlassian.net/wiki/external/YzExYWFmOTJjODhiNDk2NmIzMTA3YzMwMDEzNTk0NDU |
| Contextos y mapa | https://uce-sami.atlassian.net/wiki/external/NDYxYTg0NjUxODhlNDM2ZmEyYzRlNDFjZTAwNWI3ZTI |
| Modelo táctico | https://uce-sami.atlassian.net/wiki/external/YzgwZjU3MWY4NjdhNDEwOGI5N2IyMzllZDZiZTk2NDU |
| Eventos de dominio | https://uce-sami.atlassian.net/wiki/external/NDI2YzUzZGU1MjlkNGIwNThiMTE1ZTRmMDg4YTFiZjc |
| Arquitectura | https://uce-sami.atlassian.net/wiki/external/MDNhMWMyZjBkNTFiNGNkMTg4OWJiMjdjYmU0NzE1MGI |
| Decisiones (ADR) | https://uce-sami.atlassian.net/wiki/external/ZTFjNzBjZTI0YjQ0NDFkZmJlZDkxM2ZmMDI2Zjc4NmI |
| Figma | https://www.figma.com/proto/eSoiigWBxyeVUU6OgDbmN3/SAMI-Prototipado?node-id=2-20&p=f&viewport=44%2C-938%2C0.78&t=WSXZUl3YIqyv2Fpt-1&scaling=min-zoom&content-scaling=fixed&starting-point-node-id=2%3A20&page-id=0%3A1 |

## Arquitectura

El backend se organiza en dos módulos por contexto: `sami-sismos` (Monitoreo Sísmico) y `sami-usuarios` (Identidad y Accesos). Cada módulo usa capas `domain`, `application` e `infrastructure`; el dominio no depende de Spring ni de JPA.

- [11 - Arquitectura](https://uce-sami.atlassian.net/wiki/external/MDNhMWMyZjBkNTFiNGNkMTg4OWJiMjdjYmU0NzE1MGI)
- [12 - Decisiones (ADR) — incluye el árbol de paquetes](https://uce-sami.atlassian.net/wiki/external/ZTFjNzBjZTI0YjQ0NDFkZmJlZDkxM2ZmMDI2Zjc4NmI)

## Modelo de dominio (DDD)

SAMI tiene dos contextos delimitados de backend —**Monitoreo Sísmico** (`sami-sismos`) e **Identidad y Accesos** (`sami-usuarios`)— y un contexto de presentación, **Lectura y Riesgo** (`frontend`). El modelo táctico se implementa en el dominio, no en los controladores:

| Elemento | Monitoreo Sísmico | Identidad y Accesos |
|---|---|---|
| Agregado raíz | `Sismo` | `Usuario` |
| Objetos de valor | `SismoId`, `Magnitud`, `Coordenada`, `Profundidad`, `Lugar` | `Email`, `NombreUsuario`, `PasswordHash` |
| Eventos | `SismoRegistrado`, `SismoCorregido` | `UsuarioRegistrado`, `AccesoConcedido` |
| Puerto de eventos | `PublicadorEventosPort` → `PublicadorEventosLogger` | `PublicadorEventosPort` → `PublicadorEventosLogger` |

- El glosario está ligado a símbolos reales: [05 - Lenguaje ubicuo](https://uce-sami.atlassian.net/wiki/external/M2Y1OWMwYjQ1YmI4NDYzYjgzZGU2MTAyNzdlZTA3OTM).
- Cada regla y su prueba están en [06 - Reglas e invariantes](https://uce-sami.atlassian.net/wiki/external/YmI5NTY0NWFjYjQ5NDI5ZmE1Y2JhMjk0ZjVkZWY0NDc).
- Los límites y patrones de integración están en [08 - Contextos y mapa](https://uce-sami.atlassian.net/wiki/external/NDYxYTg0NjUxODhlNDM2ZmEyYzRlNDFjZTAwNWI3ZTI).
- Agregados, invariantes y objetos de valor están en [09 - Modelo táctico](https://uce-sami.atlassian.net/wiki/external/YzgwZjU3MWY4NjdhNDEwOGI5N2IyMzllZDZiZTk2NDU).
- La publicación después de persistir está en [10 - Eventos de dominio](https://uce-sami.atlassian.net/wiki/external/NDI2YzUzZGU1MjlkNGIwNThiMTE1ZTRmMDg4YTFiZjc).
- Documento local completo: [`docs/DDD-MODELO-DOMINIO.md`](docs/DDD-MODELO-DOMINIO.md).

Verificación: `mvn -q test` pasa con **25 pruebas en `sami-sismos`** y **34 en `sami-usuarios`** (59 en total); `npm test` pasa con **13 pruebas en el frontend** (72 en total). El dominio se prueba con JUnit 5 puro: sin Spring, sin JPA y sin base de datos. El contrato REST, los JSON y los códigos HTTP no cambiaron.

- Repo: https://github.com/estivenchaluisa27-ops/SAMI
- Project Scrum: https://github.com/users/estivenchaluisa27-ops/projects/1
- Vistas: `Tablero Sprint` (board) · `Backlog` (tabla) · `Roadmap`
- Sprints: campo `Sprint`, iteraciones de 14 días desde el 2026-10-20

## Equipo (completar)

| Rol | Responsable | GitHub |
|-----|-------------|--------|
| Product Owner | — | — |
| Scrum Master | — | — |
| Dev 1 | — | — |
| Dev 2 | — | — |

Ver issues fundacionales: #1 roles, #2 flujo ramas, #3 backlog Sprint 1, #4 ceremonias y DoD.

## Cómo ejecutar

**Requisitos:** Java 17+, Maven, Node.js (para pruebas del frontend), PowerShell (Windows). Por defecto arranca con **H2 en memoria**, sin PostgreSQL.

1. **Compilar ambos módulos backend** (genera los `.jar`):
   ```powershell
   cd sami-uce/backend/sami-sismos/sami-sismos
   mvn -DskipTests package
   cd ../../sami-usuarios/sami-usuarios
   mvn -DskipTests package
   ```
2. **Arrancar todo** (sami-sismos `:8081`, sami-usuarios `:8082`, frontend `:5500`, H2 en memoria):
   ```powershell
   cd sami-uce
   .\run-local.ps1           # arranca los 3 procesos
   .\run-local.ps1 -Parar    # detiene los 3
   ```
   Abrir `http://localhost:5500`. El script genera un `SAMI_JWT_SECRET` aleatorio de desarrollo; en despliegue inyectarlo por entorno (nunca en el repo) junto con `SPRING_DATASOURCE_PASSWORD`.
3. **Pruebas** (build en verde; ver sección *Verificación*):
   ```powershell
   mvn -q test                                              # en cada módulo backend
   cd sami-uce/frontend ; npm test                          # Node nativo, sin framework
   ```
   Producción con PostgreSQL: `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`, `SAMI_JWT_SECRET` por variables de entorno. Contrato REST intacto (`docs/REQUERIMIENTOS-SAMI.md`, Confluence 11/12).

## Declaración de uso de IA

- Este proyecto **se desarrolló con asistencia de inteligencia artificial** (agente de programación) para modelado DDD, refactor a arquitectura hexagonal, redacción de pruebas, documentación y sincronización de Confluence/Figma. **Todo el código es revisado por el equipo** y entra a `main` por Pull Request con revisión; nada se publica sin verificación humana.
- **Los datos sísmicos NO son generados por IA.** Provienen de una **fuente verificable** (USGS) con referencia oficial **IGEPN**; los avisos son *preliminares*. SAMI no inventa eventos (RN-05) ni los modifica salvo corrección de la fuente (RN-06).
- El **riesgo de réplicas** es una **heurística orientativa**, **no** un modelo de IA ni una probabilidad, y **no** es pronóstico ni alerta oficial (RN-10, RN-12; nota RN-10 en Confluence 06).
- Los módulos **ORION / alertas / IA** del plan original son **hoja de ruta**, **no** están implementados en el MVP. Si SAMI incorpore IA en el futuro, se documentará aquí y se re-evaluará (decisión D9 / RN-10).

## Correspondencia documento ↔ diseño ↔ código

Trazabilidad entre la documentación del dominio, el diseño y la implementación:

| Concepto | Documentación (dominio) | Diseño (Figma) | Código |
|---|---|---|---|
| Lenguaje ubicuo / glosario | `docs/DDD-MODELO-DOMINIO.md`, Confluence [05](https://uce-sami.atlassian.net/wiki/external/M2Y1OWMwYjQ1YmI4NDYzYjgzZGU2MTAyNzdlZTA3OTM) | [Figma SAMI UCE](https://www.figma.com/proto/eSoiigWBxyeVUU6OgDbmN3/SAMI-Prototipado?node-id=2-20&p=f&viewport=44%2C-938%2C0.78&t=WSXZUl3YIqyv2Fpt-1&scaling=min-zoom&content-scaling=fixed&starting-point-node-id=2%3A20&page-id=0%3A1) (etiquetas del producto) | `Sismo`, `Usuario`, `Rol`, `ClaseSismo`, `Magnitud`, `AntiguedadSismo`, `Email`, `NombreUsuario`, `PasswordHash` |
| Reglas RN-01…RN-21 + prueba | Confluence [06](https://uce-sami.atlassian.net/wiki/external/YmI5NTY0NWFjYjQ5NDI5ZmE1Y2JhMjk0ZjVkZWY0NDc) + `docs/DDD-MODELO-DOMINIO.md` §8 | estados/avisos del diseño (preliminar + IGEPN, no-pronóstico, antigüedad por opacidad, sesión) | `SismoService`, `UsuarioService`, `SecurityConfig`, `JwtAuthFilter`, frontend `semaphore.js`/`waves.js`/`alcance.js`/`session.js`, pruebas |
| Modelo táctico | Confluence [09](https://uce-sami.atlassian.net/wiki/external/YzgwZjU3MWY4NjdhNDEwOGI5N2IyMzllZDZiZTk2NDU) | componentes del diseño | `domain/model`, `domain/port`, adaptadores `infrastructure` |
| Arquitectura / ADR | Confluence [11](https://uce-sami.atlassian.net/wiki/external/MDNhMWMyZjBkNTFiNGNkMTg4OWJiMjdjYmU0NzE1MGI) / [12](https://uce-sami.atlassian.net/wiki/external/ZTFjNzBjZTI0YjQ0NDFkZmJlZDkxM2ZmMDI2Zjc4NmI) | pantallas y flujos | `sami-sismos`, `sami-usuarios`, `frontend` hexagonal |

- **Figma (diseño UI público):** https://www.figma.com/proto/eSoiigWBxyeVUU6OgDbmN3/SAMI-Prototipado?node-id=2-20&p=f&viewport=44%2C-938%2C0.78&t=WSXZUl3YIqyv2Fpt-1&scaling=min-zoom&content-scaling=fixed&starting-point-node-id=2%3A20&page-id=0%3A1 (enlace verificado HTTP 200; también en `docs/REQUERIMIENTOS-SAMI.md` y Confluence).
- **Coherencia documento-diseño-código:** la nomenclatura del dominio es la misma en Confluence, `docs/`, el modelo DDD y el código; el diseño respeta los avisos obligatorios (preliminar + IGEPN, RN-11; no-pronóstico, RN-12; antigüedad por opacidad, RN-21; onda=alcance, RN-20; sesión, RN-19). Verificación **a nivel de pantalla Figma ↔ componente** requiere acceso a la API de Figma; no se puede comprobar automáticamente aquí — pendiente de revisión visual con el equipo. **No se inventan nombres de frames** sin confirmarlos en el archivo.

## Flujo (resumen)

`main` siempre desplegable. Ramas cortas `feature/*`, `fix/*`, `chore/*`, `test/*` (1-3 días); rama por tarea, sin commits directos a `main`. PR con 1 review mínimo + CI verde + squash. Conventional Commits: `feat:`, `fix:`, `refactor:`, `test:`, `docs:`, `chore:`.

Detalle completo en `CONTRIBUTING.md`.

## Estructura

- `Plan/` — Plan Maestro PDF + mapa HTML (fuente del backlog)
- `CONTRIBUTING.md` — reglas de trabajo para 4 personas
