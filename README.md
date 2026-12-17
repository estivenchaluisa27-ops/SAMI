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

El backend se organiza por contextos: `sami-sismos` (Monitoreo Sísmico), `sami-usuarios` (Identidad y Accesos), `sami-familia-sos` (Red de contactos), `sami-alertas` (Avisos) y `sami-orion` (Asistente). Cada módulo usa capas `domain`, `application` e `infrastructure`; el dominio no depende de Spring ni de JPA.

- [11 - Arquitectura](https://uce-sami.atlassian.net/wiki/external/MDNhMWMyZjBkNTFiNGNkMTg4OWJiMjdjYmU0NzE1MGI)
- [12 - Decisiones (ADR) — incluye el árbol de paquetes](https://uce-sami.atlassian.net/wiki/external/ZTFjNzBjZTI0YjQ0NDFkZmJlZDkxM2ZmMDI2Zjc4NmI)

## Modelo de dominio (DDD)

SAMI tiene varios contextos de backend —**Monitoreo Sísmico** (`sami-sismos`), **Identidad y Accesos** (`sami-usuarios`), **Red de contactos** (`sami-familia-sos`), **Avisos** (`sami-alertas`) y **Asistente** (`sami-orion`)— y un contexto de presentación, **Lectura y Riesgo** (`frontend`). El modelo táctico se implementa en el dominio, no en los controladores:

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

Verificación: `mvn -q test` pasa con **263 pruebas backend** —`sami-sismos` 48, `sami-usuarios` 37, `sami-familia-sos` 65, `sami-alertas` 42 y `sami-orion` 71— y `npm test` pasa con **66 pruebas en el frontend** (329 en total). El dominio se prueba con JUnit 5 puro: sin Spring, sin JPA y sin base de datos. Las pruebas de ORION usan puertos simulados y `MockRestServiceServer`: nunca llaman a la red real.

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

**Requisitos:** Java 17+, Maven, Node.js 18+ (pruebas y servidor estático del frontend), PowerShell (Windows). Por defecto arranca sin PostgreSQL: `sami-usuarios` usa **H2 en archivo** (`sami-uce/.run/data/usuarios`) para conservar las cuentas entre reinicios y los demás servicios usan H2 en memoria.

1. **Compilar los cinco módulos backend** (genera los `.jar`):
   ```powershell
   cd sami-uce/backend/sami-sismos/sami-sismos
   mvn -DskipTests package
   cd ../../sami-usuarios/sami-usuarios
   mvn -DskipTests package
   cd ../../sami-familia-sos/sami-familia-sos
   mvn -DskipTests package
   cd ../../sami-alertas/sami-alertas
   mvn -DskipTests package
   cd ../../sami-orion/sami-orion
   mvn -DskipTests package
   ```
2. **Arrancar todo** (sami-sismos `:8081`, sami-usuarios `:8082`, sami-familia-sos `:8083`, sami-alertas `:8084`, sami-orion `:8085`, frontend `:5500`; `sami-usuarios` con H2 en archivo y el resto en memoria). ORION es opcional: sin clave responde con datos de USGS.
   ```powershell
   cd sami-uce
   $env:SAMI_ORION_API_KEY="tu-clave-gratuita"   # opcional; solo en esta sesión
   .\run-local.ps1           # arranca los 6 procesos
   .\run-local.ps1 -Parar    # detiene los 6 procesos
   ```
   Abrir `http://localhost:5500`. El panel administrativo está en `http://localhost:5500/admin.html` y solo entra el rol `ADMINISTRADOR`. El script crea una cuenta local de demostración: `admin@sami.test` / `Admin123!` (no definir esas variables en producción). El secreto JWT se genera una sola vez en `sami-uce/.run/jwt.secret` (ignorado por Git) y se reutiliza en los siguientes arranques; si defines `SAMI_JWT_SECRET` en el entorno, ese valor tiene prioridad. Las cuentas se guardan en `sami-uce/.run/data/usuarios` y sobreviven al reinicio. El frontend se sirve con `frontend/serve.mjs` (Node), que entrega los `.js` como `text/javascript`: así no depende del registro MIME de Windows, que en algunos equipos los declara `text/plain` y deja el mapa en blanco.
3. **Pruebas** (build en verde; ver sección *Verificación*):
   ```powershell
   mvn -q test                                              # en cada módulo backend
   cd sami-uce/frontend ; npm test                          # Node nativo, sin framework
   ```
   **PostgreSQL local para `sami-usuarios`:** define las variables solo en la sesión de PowerShell (nunca escribas la contraseña en el repositorio, el README ni el código):
   ```powershell
   $env:SAMI_DB_URL="jdbc:postgresql://localhost:5432/sami_db"
   $env:SAMI_DB_USER="sami"
   $env:SAMI_DB_PASSWORD="tu-clave-local"   # solo en esta sesión
   $env:SAMI_JWT_SECRET="secreto-largo-aleatorio"   # opcional; si falta se usa .run/jwt.secret
   cd sami-uce ; .\run-local.ps1
   ```
   Con `SAMI_DB_URL` definida, `sami-usuarios` usa el driver PostgreSQL y `ddl-auto=update`; sin ella usa H2 en archivo. En despliegue, los demás servicios toman `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`, y todos usan `SAMI_JWT_SECRET` por variables de entorno. Contrato REST intacto (`docs/REQUERIMIENTOS-SAMI.md`, Confluence 11/12).

## Declaración de uso de IA

- Este proyecto **se desarrolló con asistencia de inteligencia artificial** (agente de programación) para modelado DDD, refactor a arquitectura hexagonal, redacción de pruebas, documentación y sincronización de Confluence/Figma. **Todo el código es revisado por el equipo** y entra a `main` por Pull Request con revisión; nada se publica sin verificación humana.
- **Los datos sísmicos NO son generados por IA.** Provienen de una **fuente verificable** (USGS) con referencia oficial **IGEPN**; los avisos son *preliminares*. SAMI no inventa eventos (RN-05) ni los modifica salvo corrección de la fuente (RN-06).
- El **riesgo de réplicas** es una **heurística orientativa**, **no** un modelo de IA ni una probabilidad, y **no** es pronóstico ni alerta oficial (RN-10, RN-12; nota RN-10 en Confluence 06).
- **ORION** ya está implementado en `sami-orion` como asistente de consulta. Responde primero con datos verificables de USGS (modo *Datos en vivo*) y solo usa un proveedor externo de IA cuando hay clave configurada (modo *IA*). No predice sismos, no inventa eventos y no guarda conversaciones. Si el proveedor falla, responde con datos. La autoridad oficial sigue siendo el **IGEPN**; SAMI no emite avisos oficiales.

## ORION: asistente con IA gratuita

`GET /api/orion/estado` y `POST /api/orion/chat` en el puerto **8085**. El servidor no guarda mensajes: el navegador conserva como máximo **6 turnos** de contexto y los reenvía. Cada mensaje admite **1–500 caracteres**; el límite es **20 peticiones por minuto por IP**. Los datos sísmicos vienen de `sami-sismos` (USGS, dato preliminar) y se envían a la IA dentro de un bloque `<DATOS>`; nunca se envían datos personales ni ubicaciones.

Para explicar cómo funciona SAMI, ORION recupera hasta 3 fragmentos de una base de conocimiento local en Markdown (`sami-orion/src/main/resources/conocimiento/ayuda-sami.md` y `emergencias-pendiente.md`) por puntuación de palabras clave en Java puro, y los envía en el bloque `<CONOCIMIENTO>` junto con el título, la fuente, la URL y la versión. El prompt exige citar el título y la fuente del fragmento consultado. Si no hay datos ni conocimiento relevante, responde exactamente: «No tengo información verificada sobre eso.». ORION es una pantalla propia (`orion.html`, como Noticias) accesible desde la pestaña Orión de la barra inferior compartida (`assets/js/navbar.js` y `assets/css/navbar.css`); el mapa ya no incluye el chat y `mapa-backend.html#orion` redirige a `orion.html`. La conversación se conserva por pestaña en `sessionStorage` (máximo 6 turnos) y nunca en el servidor.

Sin `SAMI_ORION_API_KEY`, ORION funciona en **modo datos**. La clave se configura solo en la sesión local y **nunca** se escribe en el repositorio, el código, las pruebas ni los logs:

```powershell
$env:SAMI_ORION_API_KEY="tu-clave-gratuita"
cd sami-uce
.\run-local.ps1
```

Proveedores gratuitos compatibles con OpenAI (no requieren tarjeta):

- **Groq** (valor por defecto): `SAMI_ORION_BASE_URL=https://api.groq.com/openai/v1`, `SAMI_ORION_MODELO=openai/gpt-oss-120b`.
- **Google AI Studio**: endpoint compatible OpenAI; al enviar datos, estos salen hacia el proveedor. No escribas datos personales.
- **OpenRouter**: usa únicamente modelos con sufijo `:free`.

La clave vive solo en `sami-orion`; el navegador nunca la recibe. Para CORS, el valor por defecto es `SAMI_ORION_CORS_ORIGENES=http://127.0.0.1:5500,http://localhost:5500` (nunca `*`).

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
- `sami-uce/backend/sami-orion/` — asistente ORION (puerto 8085, datos USGS + IA opcional)
- `sami-uce/frontend/assets/js/orion-chat.js` — lógica del chat del asistente (cliente API, límites, render, errores y persistencia en `sessionStorage`)
- `docs/DDD-MODELO-DOMINIO.md` — lenguaje ubicuo, contexto Asistente y `AmbitoGeografico`
