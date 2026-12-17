# sami-orion

Microservicio **Asistente ORION** de SAMI. Puerto **8085**. Arquitectura
hexagonal (`domain` / `application` / `infrastructure`), Spring Boot 4.1.1,
Java 17 y `RestClient`. No usa Spring AI, LangChain4j ni bases vectoriales.

## Qué hace

- Responde **datos verificables** de sismos (último, últimos N, el más fuerte,
  conteos y recomendaciones básicas) sin llamar a un modelo.
- Usa un proveedor de IA **solo** cuando hace falta explicar algo y hay clave
  configurada. El prompt de sistema vive en `orion-system-prompt.txt`.
- Ante **falta de clave, timeout, 429 o 5xx** degrada a una respuesta con datos
  de USGS; nunca inventa sismos.
- **No guarda conversaciones**: el navegador envía como máximo 6 turnos de
  contexto y el servidor solo los usa durante la petición.
- Responde explicaciones sobre SAMI con una **base de conocimiento local** en
  Markdown; si no hay datos ni conocimiento relevante, responde exactamente
  `No tengo información verificada sobre eso.`.
- La clave **solo** se lee de `SAMI_ORION_API_KEY`; no se escribe en logs,
  respuestas ni código.

## Base de conocimiento

Los fragmentos verificados viven en `src/main/resources/conocimiento/*.md`:
`ayuda-sami.md` (colores y magnitud, mapa y ámbito, datos y fuentes, asistente)
y `emergencias-pendiente.md` (rutas de evacuación y zonas seguras, información
oficial). Cada archivo tiene encabezado `titulo`, `fuente`, `url` y `version`
(fecha), y cada sección `##` es un fragmento de 150 a 250 palabras.

Antes de llamar a la IA, `RecuperadorConocimiento` (Java puro, sin red ni
dependencias externas) puntúa las palabras clave de la consulta y selecciona
hasta **3** fragmentos. Se envían dentro del bloque `<CONOCIMIENTO>` con título,
sección, fuente, URL, versión y archivo; el prompt de sistema exige citar el
título y la fuente. Si no hay coincidencias relevantes, el servicio responde
directamente con la frase exacta sin llamar al proveedor. SAMI no inventa rutas
de evacuación, zonas seguras ni albergues: en emergencias recuerda llamar al
**911** y seguir las indicaciones del **IGEPN**.

## Endpoints

| Método | Ruta | Descripción |
| --- | --- | --- |
| GET | `/api/orion/estado` | Salud, modo de IA y modelo (sin clave) |
| POST | `/api/orion/chat` | Pregunta al asistente |

Petición:

```json
{
  "mensaje": "Último sismo en Ecuador",
  "historial": [
    { "rol": "usuario", "contenido": "Hola" },
    { "rol": "asistente", "contenido": "Hola, soy ORION." }
  ],
  "ambito": "ecuador"
}
```

- `mensaje`: obligatorio, 1–500 caracteres.
- `historial`: opcional, máximo 6 turnos; roles `usuario` o `asistente`.
- `ambito`: `ecuador` (por defecto) o `mundo`.

Respuesta:

```json
{
  "respuesta": "El último sismo registrado en Ecuador fue M6.4 en Muisne...",
  "modo": "datos",
  "fuentes": ["USGS"],
  "aviso": "Dato preliminar de USGS. SAMI no emite avisos oficiales: la autoridad en Ecuador es el IGEPN. En una emergencia llama al 911."
}
```

`modo` es `datos` o `ia`. Límite: **20 peticiones por minuto por IP** (en
memoria; responde 429 con `Retry-After`).

## Configuración

| Variable | Valor por defecto | Uso |
| --- | --- | --- |
| `SAMI_ORION_API_KEY` | vacío | Clave del proveedor; vacía = modo datos |
| `SAMI_ORION_BASE_URL` | `https://api.groq.com/openai/v1` | Base compatible con OpenAI |
| `SAMI_ORION_MODELO` | `openai/gpt-oss-120b` | Modelo a usar |
| `SAMI_ORION_CORS_ORIGENES` | `http://127.0.0.1:5500,http://localhost:5500` | Orígenes permitidos (nunca `*`) |
| `SAMI_ORION_SISMOS_URL` | `http://127.0.0.1:8081` | Servicio de sismos |

Timeouts: **5 s** de conexión y **20 s** de lectura.

### Proveedores gratuitos

- **Groq** (recomendado y valor por defecto): crear una clave gratuita en
  <https://console.groq.com/keys>. No requiere tarjeta.
- **Google AI Studio**: clave gratuita en <https://aistudio.google.com/apikey>.
  Base compatible OpenAI:
  `https://generativelanguage.googleapis.com/v1beta/openai`. **Aviso:** los
  datos del bloque `<DATOS>` se envían a Google; no escribas datos personales.
- **OpenRouter**: clave en <https://openrouter.ai/keys>. Usa **solo** modelos
  con sufijo `:free`; la base es `https://openrouter.ai/api/v1`.

Configura la clave solo en la sesión local:

```powershell
$env:SAMI_ORION_API_KEY="tu-clave-gratuita"
```

Nunca la escribas en el repositorio, en `application.properties`, en pruebas
ni en logs. `.env.example` documenta las variables sin valores reales.

## Ejecución

```powershell
cd sami-uce/backend/sami-orion/sami-orion
.\mvnw.cmd spring-boot:run
```

O desde la raíz de `sami-uce` con `.\run-local.ps1` (arranca también sismos,
usuarios, familia, alertas y el frontend).

## Pruebas

```powershell
.\mvnw.cmd test
```

**71 pruebas**, sin red real: dominio, router determinista, contexto, servicio,
recuperación de conocimiento y prompt, adaptadores HTTP con
`MockRestServiceServer`, rate limit y contrato REST con puertos simulados.

## Estructura

```
com.sami.orion
├── domain
│   ├── model        AmbitoConsulta, TurnoChat, SismoResumen, RespuestaOrion, FragmentoConocimiento
│   ├── exception    SismosNoDisponiblesException, ProveedorIaException
│   └── port         SismosPort, ChatProviderPort, ConocimientoPort
├── application
│   ├── model        IntencionConsulta, ContextoSismos
│   └── service      IntentRouter, ConstructorContexto, OrionService, RecuperadorConocimiento
├── infrastructure
│   ├── config       OrionProperties, ApplicationConfig, WebConfig (CORS)
│   ├── inbound/rest OrionController, LimitadorTasa, DTOs y errores
│   └── outbound     SismosRestAdapter, OpenAiCompatibleChatProvider, ConocimientoMarkdownAdapter
└── resources
    ├── conocimiento/ ayuda-sami.md, emergencias-pendiente.md
    └── orion-system-prompt.txt
```

## Límites conocidos

- El rate limit es en memoria y por instancia; se reinicia con el servicio.
- El modo IA depende de un proveedor externo: puede fallar y se degrada a datos.
- ORION explica y resume; **no predice sismos** y no reemplaza al IGEPN ni al 911.
- Los datos son **preliminares** de USGS; la autoridad oficial en Ecuador es el
  IGEPN.
