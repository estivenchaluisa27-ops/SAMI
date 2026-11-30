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
| Figma | https://www.figma.com/design/MNegEmwWz9h01d81VMUdYH/SAMI---UCE--Dise%C3%B1o-UI-?m=auto&t=QzyyIm3PS2yHKVm0-1 |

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

## Flujo (resumen)

`main` siempre desplegable. Ramas cortas `feature/*`, `fix/*` (1-3 días). PR con 1 review mínimo. Commits `feat:`, `fix:`, `docs:`, `chore:`.

Detalle completo en `CONTRIBUTING.md`.

## Estructura

- `Plan/` — Plan Maestro PDF + mapa HTML (fuente del backlog)
- `CONTRIBUTING.md` — reglas de trabajo para 4 personas
