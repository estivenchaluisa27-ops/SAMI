# sami-familia-sos

Microservicio **MS5 - Familia, consentimiento LOPDP y SOS** de la plataforma SAMI.
Puerto **8083**. Arquitectura hexagonal (domain / application / infrastructure),
Spring Boot 4.1.1 y Java 17.

## Funcionalidad

- Circulo familiar de hasta **tres miembros** por familia.
- Consentimiento de ubicacion **explicito y revocable** por miembro (LOPDP).
  Quien no otorga consentimiento no comparte ubicacion ni recibe alertas.
- Ubicacion compartida con **frescura derivada** del instante:
  - `RECIENTE` hasta 2 minutos (color verde).
  - `DEL_DIA` hasta 10 minutos (color ambar).
  - `ANTIGUA` mas de 10 minutos o sin ubicacion (color gris).
- **SOS en dos pasos anti-disparo**:
  1. `POST /api/sos` -> estado `PENDIENTE_CONFIRMACION`, devuelve
     `tokenConfirmacion`. No notifica a nadie.
  2. `POST /api/sos/{id}/confirmar` con el token -> estado `PENDIENTE`,
     notifica masivamente a los contactos con consentimiento y publica
     `SosConfirmado` + `SosActivado`.
- Atencion: `tomar` -> `EN_PROCESO` + `SosAtendido`; `cerrar` -> `ATENDIDO`.
- cancelacion solo antes de ser tomado (`PENDIENTE_CONFIRMACION` o `PENDIENTE`).
- Eventos de dominio persistidos primero y publicados despues.

## Endpoints

| Metodo | Ruta | Descripcion |
| --- | --- | --- |
| GET | `/api/estado` | Salud del servicio |
| POST | `/api/familias` | Crear familia |
| GET | `/api/familias/{id}` | Familia con miembros y frescura |
| POST | `/api/familias/{id}/miembros` | Agregar miembro (max. 3) |
| DELETE | `/api/familias/{id}/miembros/{miembroId}` | Eliminar miembro |
| PATCH | `/api/familias/{id}/miembros/{miembroId}/consentimiento` | Otorgar / revocar LOPDP |
| PUT | `/api/familias/{id}/miembros/{miembroId}/ubicacion` | Compartir ubicacion |
| POST | `/api/sos` | Primer paso anti-disparo |
| POST | `/api/sos/{id}/confirmar` | Segundo paso: notifica |
| GET | `/api/sos/activos` | SOS pendientes o en proceso |
| GET | `/api/sos/{id}` | Detalle de un SOS |
| PUT | `/api/sos/{id}/tomar` | Un rescatista toma el SOS |
| PUT | `/api/sos/{id}/cerrar` | Cerrar la atencion |
| PUT | `/api/sos/{id}/cancelar` | Cancelar antes de ser tomado |

## Ejecucion

```powershell
cd sami-uce/backend/sami-familia-sos/sami-familia-sos
.\mvnw.cmd spring-boot:run
```

El perfil por defecto usa H2 en memoria; configurar PostgreSQL via
`spring.datasource.*` no requiere cambios de codigo.

## Pruebas

```powershell
.\mvnw.cmd test
```

Las pruebas no levantan frameworks en el dominio: `DominioSinFrameworkTest`
verifica que `domain` y `application` no importen Spring, Jakarta Persistence,
Hibernate ni JJWT.

## Estructura

```
com.sami.familia
├── domain
│   ├── model        Familia, Miembro, Sos y objetos de valor
│   ├── event        Eventos de dominio
│   ├── exception    Excepciones de negocio
│   └── port         Puertos de salida
├── application
│   ├── service      Casos de uso (sin Spring)
│   └── result       Resultados de casos de uso
└── infrastructure
    ├── config       Ensamblaje de beans
    ├── inbound/rest Controladores, DTOs y manejo de errores
    └── outbound     Persistencia JPA, eventos y notificaciones
```
