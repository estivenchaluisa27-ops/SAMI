# sami-alertas

Microservicio **MS4 - Sistema de Alertas** de la plataforma SAMI.
Puerto **8084**. Arquitectura hexagonal (domain / application / infrastructure),
Spring Boot 4.1.1 y Java 17.

## Funcionalidad

- **Configuracion de umbrales** por region: una configuracion activa dispara
  cuando la magnitud alcanza o supera su umbral (rango valido 0.0 - 10.0).
- **Programacion de alertas** asociadas a un sismo de referencia, con magnitud,
  region y estado `PROGRAMADA`.
- **Envio y fallo** de alertas:
  - `marcarEnviada` -> `ENVIADA` y evento `AlertaEnviada`.
  - `marcarFallida` -> `FALLIDA`, incrementa intentos y evento `AlertaFallida`.
  - Maximo **tres reintentos**; una alerta enviada no se reenvia.
- Eventos de dominio persistidos primero y publicados despues.
- La rehidratacion desde la base de datos no genera eventos.

## Endpoints

| Metodo | Ruta | Descripcion |
| --- | --- | --- |
| GET | `/api/estado` | Salud del servicio |
| POST | `/api/alertas` | Programar alerta |
| GET | `/api/alertas` | Historial completo |
| GET | `/api/alertas/activas` | Alertas pendientes de envio |
| PUT | `/api/alertas/{id}/enviar` | Marcar alerta como enviada |
| POST | `/api/alertas/config` | Crear configuracion de umbral |
| GET | `/api/alertas/config` | Listar configuraciones |

## Ejecucion

```powershell
cd sami-uce/backend/sami-alertas/sami-alertas
.\mvnw.cmd spring-boot:run
```

El perfil por defecto usa H2 en memoria; configurar PostgreSQL via
`spring.datasource.*` no requiere cambios de codigo.

## Pruebas

```powershell
.\mvnw.cmd test
```

`DominioSinFrameworkTest` verifica que `domain` y `application` no importen
Spring, Jakarta Persistence, Hibernate ni JJWT.

## Estructura

```
com.sami.alertas
├── domain
│   ├── model        Alerta, ConfigAlerta y objetos de valor
│   ├── event        Eventos de dominio
│   ├── exception    Excepciones de negocio
│   └── port         Puertos de salida
├── application
│   └── service      Casos de uso (sin Spring)
└── infrastructure
    ├── config       Ensamblaje de beans
    ├── inbound/rest Controladores, DTOs y manejo de errores
    └── outbound     Persistencia JPA y publicacion de eventos
```
