# ADR-0002: Hosting de datos y cómputo

- **Estado:** Propuesto
- **Fecha:** 2026-10-29
- **Decisores:** Equipo SAMI (4 personas), Product Owner y Scrum Master
- **Revisores:** Docente de la asignatura
- **Issue:** #N (reemplazar por el número real)
- **Relacionado:** ADR-0001

## Contexto

La arquitectura aprobada en ADR-0001 tiene 4 desplegables: `sami-gateway`, `sami-core`, `sami-ingest` y `sami-ai`, más PostgreSQL y Caddy. El frontend es una PWA estática que puede servirse desde CDN.

El equipo es de 4 personas, el plazo es de 8 semanas y no hay equipo de operaciones 24/7. El tráfico inicial será bajo, pero puede subir durante un sismo real. La plataforma debe responder con información verificada, no con alertas propias.

Restricciones y necesidades:

- HTTPS público y dominio propio.
- PostgreSQL con backups.
- Capacidad para 4 JVM + base de datos en 4 GB de RAM.
- Costo predecible de $5–10 mensuales.
- Demo local confiable si falla la red o el VPS.
- No almacenar datos personales sensibles en el MVP.
- Posibilidad de usar una VM de la UCE o créditos de GitHub Student Pack.

## Decisión

### Cómputo principal

Se usa un **VPS de 4 GB de RAM, 2 vCPU y 40+ GB SSD**, con Ubuntu 24.04 LTS.

Opciones, en orden de preferencia:

1. **VM de la UCE** si tiene al menos 4 GB de RAM, IP pública y permisos de Docker. Costo: $0.
2. **VPS de 4 GB** en una región US East/Miami para reducir latencia hacia Ecuador.
3. **Hetzner CX22 o equivalente** si la latencia medida desde Ecuador es aceptable.

La decisión de proveedor se cierra después de medir latencia real desde Ecuador. El objetivo es que la API responda en menos de 300 ms en condiciones normales.

### Runtime

- Docker Engine + Docker Compose.
- Caddy como reverse proxy y TLS automático.
- PostgreSQL 16 en contenedor con volumen persistente.
- 4 contenedores de aplicación: gateway, core, ingest y ai.
- Sin Kubernetes.
- Sin base de datos gestionada en la primera versión.
- Sin exponer PostgreSQL a Internet.

### Frontend

- Cloudflare Pages para la PWA estática.
- Dominio `app.<dominio>` para el frontend.
- Dominio `api.<dominio>` para el gateway.
- TLS y DNS gestionados con Cloudflare.
- Si no hay dominio propio, se usa el subdominio `*.pages.dev` para la demo.

### Backups

- `pg_dump` nocturno.
- Copia cifrada a Cloudflare R2 o Backblaze B2.
- Retención: 7 diarios, 4 semanales y 3 mensuales.
- Restauración de prueba una vez al mes.
- RPO objetivo: 24 horas.
- RTO objetivo: 2 horas.
- La clave de cifrado no se guarda en el VPS.

### Demo de respaldo

Si el VPS o la red fallan durante la presentación:

- Ejecutar Docker Compose en una laptop.
- Exponer el frontend local con Cloudflare Tunnel o un túnel equivalente.
- Usar datos ya ingestados o el fallback de USGS.
- El túnel es solo para demo, no para producción.

## Topología

```mermaid
flowchart TB
    U["Usuario"] --> CF["Cloudflare Pages<br/>PWA"]
    CF -->|HTTPS| CADDY["Caddy<br/>TLS + reverse proxy"]
    CADDY --> GW["sami-gateway"]
    GW --> CORE["sami-core"]
    GW --> AI["sami-ai"]
    ING["sami-ingest"] --> CORE
    CORE --> PG[("PostgreSQL 16")]
    ING --> PG
    AI --> PG
    PG --> BK["Backup nocturno<br/>R2 / B2"]
```

## Presupuesto de recursos

| Componente | Límite de RAM |
|---|---:|
| Sistema operativo + Caddy | 512 MB |
| `sami-gateway` | 256 MB |
| `sami-core` | 768 MB |
| `sami-ingest` | 512 MB |
| `sami-ai` | 512 MB |
| PostgreSQL | 1024 MB |
| Margen | ~512 MB |

Total aproximado: 4 GB.

Reglas:

- JVM con `-XX:MaxRAMPercentage=70`.
- Límites de memoria y CPU en Docker Compose.
- Swap de 2 GB como red de seguridad, no como solución permanente.
- Si se ejecuta un modelo de IA local, se requiere un VPS de 8 GB o más. En el MVP ORION usa API externa.

## Costos estimados

| Concepto | Costo mensual |
|---|---:|
| VPS 4 GB | $5–8 |
| Dominio | ~$1 |
| Backups R2/B2 | $0–1 |
| Cloudflare Pages | $0 |
| TLS con Caddy | $0 |
| **Total** | **~$6–10** |
| VM UCE | $0 |

El crédito de Claude/LLM es un costo aparte y no forma parte del hosting.

## Seguridad

- SSH solo con llaves; contraseñas deshabilitadas.
- UFW: permitir solo 22, 80 y 443.
- PostgreSQL sin puerto publicado.
- `fail2ban` y actualizaciones automáticas.
- Secretos en `.env` con permisos restringidos; nunca en Git.
- CORS limitado al dominio del frontend y a `localhost`.
- Rate limiting básico en el gateway o en Caddy.
- Backups cifrados.
- Rotación de tokens y contraseñas.
- Revisión de dependencias antes de cada release.

## Datos

- Una instancia de PostgreSQL 16.
- Schemas separados: `core`, `ingest` y `ai`.
- Un usuario de base de datos por servicio, con permisos solo sobre su schema.
- Migraciones con Flyway.
- Sin joins entre schemas.
- Sin datos personales en el MVP.
- Si se implementa SOS/familia en una fase futura: consentimiento explícito, retención definida, borrado, cifrado y revisión legal según la normativa ecuatoriana de protección de datos.

## Operación

- Healthchecks en todos los contenedores.
- `restart: unless-stopped`.
- Rotación de logs de Docker.
- Monitoreo externo con UptimeRobot o equivalente.
- Alerta de disco por encima del 80%.
- Despliegue manual inicial: `git pull` + `docker compose up -d --build`.
- GitHub Actions ejecuta build y tests; el despliegue automático puede añadirse después.
- Runbook con: reinicio, restauración, rotación de secretos y diagnóstico de disk full.

## Alternativas consideradas

### 1. Render free

Se descarta. Los servicios gratuitos duermen por inactividad y tienen cold starts de aproximadamente un minuto. Con 4 servicios, la experiencia durante un sismo sería inaceptable. Además, los límites de PostgreSQL gratuito y la falta de workers/cron gratuitos complican la ingesta.

### 2. Railway, Fly.io u otro PaaS

Son viables, pero tienen costos variables y límites que no se controlan. Se prefieren para una prueba puntual, no como hosting principal del MVP.

### 3. VM de la UCE

Es la mejor opción si existe: costo $0 y entorno controlado. No se elige como única opción porque no está garantizada, puede no tener IP pública y puede requerir trámites. Si aparece, se usa con el mismo Docker Compose.

### 4. Créditos de GitHub Student Pack

Sirven como puente para DigitalOcean, Azure u otro proveedor. No se usan como solución permanente porque los créditos se agotan.

### 5. PostgreSQL gestionado

Supabase, Neon u otro servicio gestionado reducen operación, pero los planes gratuitos pausan o limitan la base y añaden latencia. Se pueden evaluar más adelante; en el MVP se prefiere PostgreSQL en el mismo VPS.

### 6. Kubernetes

Se descarta por complejidad. Docker Compose es suficiente para 4 servicios y un equipo pequeño.

### 7. Serverless

Se descarta para el MVP por cold starts, polling persistente y complejidad de la demo local.

## Consecuencias

### Positivas

- Costo predecible y bajo.
- Control total del runtime y de la base de datos.
- Paridad entre local, demo y producción con Docker Compose.
- Backups fuera del VPS.
- Posibilidad de usar la VM de la UCE sin cambiar la arquitectura.
- La demo local con túnel reduce el riesgo de la presentación.

### Negativas y mitigaciones

- **Un solo VPS es un punto único de fallo.** Se mitiga con backups, runbook y demo local.
- **4 GB es ajustado.** Se usan límites, swap y monitoreo; si hace falta, se escala a 8 GB.
- **Operación manual.** El equipo debe aprender Docker, Caddy y restauración de backups.
- **Latencia hacia Ecuador.** Se mide antes de elegir región; si es alta, se cambia a US East/Miami.
- **Costo del proveedor.** Se elige un plan mensual y se configura alerta de gasto.
- **Seguridad.** El equipo es responsable de parches, SSH y secretos; se documenta el runbook.

## Criterios de aceptación

- `docker compose up -d` funciona en el VPS y en local.
- HTTPS válido en `app.<dominio>` y `api.<dominio>`.
- HTTP redirige a HTTPS.
- PostgreSQL no es accesible desde Internet.
- Los 4 servicios responden sus healthchecks.
- El endpoint público de eventos funciona a través del gateway.
- ORION responde o muestra un fallback si el LLM falla.
- Existe un backup fuera del VPS y se probó una restauración.
- La demo local con túnel funciona.
- La latencia desde Ecuador está medida y documentada.
- El costo mensual está dentro de $5–10.
- El equipo y el docente aprueban este ADR.

## Acciones pendientes

- [ ] Confirmar los números reales de los issues.
- [ ] Solicitar la VM de la UCE y verificar RAM, IP pública y permisos.
- [ ] Medir latencia desde Ecuador a las regiones candidatas.
- [ ] Confirmar dominio y cuenta de Cloudflare.
- [ ] Crear el `docker-compose.yml` y el `Caddyfile`.
- [ ] Configurar backups y probar una restauración.
- [ ] Documentar el runbook de operación.
- [ ] Actualizar el tablero del proyecto.
- [ ] No comprar el VPS hasta que el ADR esté aprobado.

## Preguntas abiertas

- ¿La UCE entrega una VM con al menos 4 GB y IP pública?
- ¿Qué dominio usará el proyecto?
- ¿Quién administra la cuenta de Cloudflare?
- ¿El equipo prefiere Hetzner, DigitalOcean u otro proveedor?
- ¿El docente exige un entorno de staging además de producción?

## Referencias

- ADR-0001: Topología del backend
- `docs/EVALUACION-SAMI.md`
- `Plan/SAMI_Plan_Maestro.pdf`
- Docker Compose: https://docs.docker.com/compose/
- Caddy: https://caddyserver.com/docs/
- Cloudflare Pages: https://developers.cloudflare.com/pages/
- Cloudflare R2: https://developers.cloudflare.com/r2/
- Backblaze B2: https://www.backblaze.com/b2/cloud-storage.html

## Historial

| Fecha | Cambio | Autor |
|---|---|---|
| 2026-10-29 | Versión inicial | Equipo SAMI |