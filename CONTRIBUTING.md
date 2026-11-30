# Contribuir — SAMI (equipo 4)

## Ramas

- `main`: protegida, siempre verde.
- `feature/<tema>`, `fix/<tema>`, `chore/<tema>`, `test/<tema>`, `docs/<tema>`. Vida máxima 1-3 días. Borrar tras merge.

## Pull Requests

- 1 review aprobatorio mínimo (ideal 2 en cambios críticos).
- CI verde antes de merge. Squash merge por defecto.
- Descripción: qué cambia, por qué, cómo probar, issue que cierra (`Closes #N`).

## Commits

`feat:`, `fix:`, `refactor:`, `test:`, `docs:`, `chore:` + descripción del porqué.

## Tablero

Todo issue/PR va al Project `SAMI - Scrum Equipo 4`:

- `Backlog` → `Todo` → `In Progress` → review (PR) → `Done`
- Asignado + campo `Sprint` siempre. Sin asignado no se trabaja.

## Ceremonias (quincenal)

- Planning lunes (2h), daily async, Review + Retro viernes (1h + 45min).

## Definition of Done

- [ ] Tests pasan, lint limpio
- [ ] PR aprobado y mergeado a `main`
- [ ] Sin secretos en el diff (`git diff --staged | grep -i "password\|secret\|token"`)
- [ ] Issue en `Done` con `Sprint` asignado

## Agregar colaboradores

Settings → Collaborators → Add people (los 3 restantes como `Write`). Luego asignarles issues #1-#4.
