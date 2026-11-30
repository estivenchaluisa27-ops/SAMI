# SAMI

Sistema de Alerta y Monitoreo Inteligente — información sísmica para Ecuador. Repositorio del equipo (4 personas).

## Enlaces públicos

| Recurso | Enlace |
|---|---|
| GitHub | https://github.com/estivenchaluisa27-ops/SAMI |
| Confluence | https://uce-sami.atlassian.net/wiki/external/YzYyZmM4NDA1ZjgzNDE3ZDkyYWY1Yzk2ZmY3MDM0ZDM |
| Arquitectura (ADR) | https://uce-sami.atlassian.net/wiki/external/ZTFjNzBjZTI0YjQ0NDFkZmJlZDkxM2ZmMDI2Zjc4NmI |
| Figma | https://www.figma.com/design/MNegEmwWz9h01d81VMUdYH/SAMI---UCE--Dise%C3%B1o-UI-?m=auto&t=QzyyIm3PS2yHKVm0-1 |

## Arquitectura

El backend se organiza en dos módulos por contexto: `sami-sismos` (Monitoreo Sísmico) y `sami-usuarios` (Identidad y Accesos). Cada módulo usa capas `domain`, `application` e `infrastructure`; el dominio no depende de Spring ni de JPA.

- [11 - Arquitectura](https://uce-sami.atlassian.net/wiki/external/MDNhMWMyZjBkNTFiNGNkMTg4OWJiMjdjYmU0NzE1MGI)
- [12 - Decisiones (ADR) — incluye el árbol de paquetes](https://uce-sami.atlassian.net/wiki/external/ZTFjNzBjZTI0YjQ0NDFkZmJlZDkxM2ZmMDI2Zjc4NmI)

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
