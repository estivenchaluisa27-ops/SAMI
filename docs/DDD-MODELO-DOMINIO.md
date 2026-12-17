# Modelo de dominio DDD — SAMI

Este documento es la fuente local del modelo de dominio. Cada término del glosario tiene un símbolo en el código, cada regla vive dentro del agregado que la protege y cada evento describe un hecho que ya ocurrió. La documentación pública equivalente está en Confluence:

- [05 - Lenguaje ubicuo](https://uce-sami.atlassian.net/wiki/external/M2Y1OWMwYjQ1YmI4NDYzYjgzZGU2MTAyNzdlZTA3OTM)
- [06 - Reglas de negocio e invariantes](https://uce-sami.atlassian.net/wiki/external/YmI5NTY0NWFjYjQ5NDI5ZmE1Y2JhMjk0ZjVkZWY0NDc)
- [07 - Subdominios](https://uce-sami.atlassian.net/wiki/external/YzExYWFmOTJjODhiNDk2NmIzMTA3YzMwMDEzNTk0NDU)
- [08 - Contextos y mapa](https://uce-sami.atlassian.net/wiki/external/NDYxYTg0NjUxODhlNDM2ZmEyYzRlNDFjZTAwNWI3ZTI)
- [09 - Modelo táctico](https://uce-sami.atlassian.net/wiki/external/YzgwZjU3MWY4NjdhNDEwOGI5N2IyMzllZDZiZTk2NDU)
- [10 - Eventos de dominio](https://uce-sami.atlassian.net/wiki/external/NDI2YzUzZGU1MjlkNGIwNThiMTE1ZTRmMDg4YTFiZjc)
- [11 - Arquitectura](https://uce-sami.atlassian.net/wiki/external/MDNhMWMyZjBkNTFiNGNkMTg4OWJiMjdjYmU0NzE1MGI)
- [12 - Decisiones (ADR)](https://uce-sami.atlassian.net/wiki/external/ZTFjNzBjZTI0YjQ0NDFkZmJlZDkxM2ZmMDI2Zjc4NmI)

---

## 1. Lenguaje ubicuo

El lenguaje ubicuo es el vocabulario del negocio, no una lista de clases. Para que no se quede en el documento, cada término se escribe igual en el código y en la conversación. Los nombres de dominio están en español; los DTO y los campos JSON conservan el contrato REST que ya consume el frontend.

| Término | Significado en el negocio | Símbolo en código | Contexto | Regla que protege |
|---|---|---|---|---|
| Sismo | Evento sísmico publicado por una fuente verificable, con magnitud, lugar, coordenada, profundidad e instante. | `Sismo` (`domain/model/Sismo.java`) | Monitoreo Sísmico | RN-01, RN-02, RN-05, RN-06 |
| Identificador de sismo | Código único con el que la fuente identifica un sismo. | `SismoId` | Monitoreo Sísmico | RN-01 |
| Magnitud | Energía liberada que reporta la fuente, en la escala publicada. No es intensidad. | `Magnitud` | Monitoreo Sísmico | RN-08 |
| Coordenada | Latitud y longitud del epicentro. | `Coordenada` | Monitoreo Sísmico | RN-07 |
| Profundidad | Distancia en kilómetros entre el hipocentro y la superficie. | `Profundidad` | Monitoreo Sísmico | RN-06 |
| Lugar | Descripción textual del epicentro; si la fuente no la envía, se usa «Ubicacion no disponible». | `Lugar` | Monitoreo Sísmico | RN-05 |
| Instante | Momento UTC en que ocurrió el sismo. | `Instant tiempo` dentro de `Sismo` | Monitoreo Sísmico | RN-07 |
| Ingesta | Ciclo que consulta la fuente, normaliza y reconcilia los sismos cada 60 segundos. | `SismoService.actualizar()` + `SismoScheduler` | Monitoreo Sísmico | RN-03 |
| Corrección | Cambio de datos de un sismo ya guardado, originado solo en la fuente. | `Sismo.actualizarCon(...)` | Monitoreo Sísmico | RN-02, RN-06 |
| Ventana semanal | Periodo de los últimos siete días que SAMI consulta y muestra. | `SismoService.VENTANA` | Monitoreo Sísmico | RN-09 |
| Ámbito geográfico | Selección **Ecuador / Mundo** que filtra lista, mapa y contadores. Ecuador es el valor inicial del producto; el backend conserva `mundo` como defecto compatible. Ecuador se decide en el dominio: lugar que termina en otro país (sin mencionar Ecuador) se descarta; si menciona Ecuador/Galápagos pertenece; si la coordenada cae en el polígono simplificado de Ecuador continental o Galápagos pertenece; resto no. El frontend no filtra. | `AmbitoGeografico`, `TerritorioEcuador`, `Poligono` (`domain/model/`); `AmbitoConsulta` en ORION | Monitoreo Sísmico / Asistente | — |
| Asistente | Diálogo que responde con datos verificables de USGS y, solo si hay clave, con IA. No guarda conversaciones ni predice sismos. | `OrionService`, `IntentRouter` | Asistente | — |
| Clase de sismo | Categoría visual derivada de la magnitud: verde, naranja o rojo. No se persiste. | `ClaseSismo` | Lectura y Riesgo | RN-08 |
| Antigüedad | Tiempo transcurrido desde el sismo, usado para la opacidad del mapa. No se persiste. | `AntiguedadSismo` | Lectura y Riesgo | RN-21 |
| Estado del servicio | Última actualización, último error y total de sismos guardados. | `SismoService.ultimaActualizacion()`, `ultimoError()`, `totalGuardados()` | Monitoreo Sísmico | RN-04, RN-13 |
| Usuario | Cuenta registrada, con nombre, email, hash de contraseña y rol. | `Usuario` (`domain/model/Usuario.java`) | Identidad y Accesos | RN-14 a RN-17 |
| Email | Identificador de acceso normalizado y único. | `Email` | Identidad y Accesos | RN-14 |
| Nombre visible | Nombre que se muestra al usuario. | `NombreUsuario` | Identidad y Accesos | RN-16 |
| Hash de contraseña | Forma irreversible en la que se guarda la contraseña. | `PasswordHash` | Identidad y Accesos | RN-15 |
| Rol | Perfil que determina lo que el usuario puede hacer: USUARIO, RESCATISTA o ADMINISTRADOR. | `Rol` | Identidad y Accesos | RN-16, RN-17 |
| Credenciales | Email y contraseña con los que se inicia sesión. | `Usuario.credencialesCoinciden(...)` + `PasswordHasherPort` | Identidad y Accesos | RN-18 |
| Acceso concedido | Hecho de que un usuario presentó credenciales válidas. | `AccesoConcedido` | Identidad y Accesos | RN-18 |
| Token JWT | Credencial firmada que se entrega tras el login y se presenta en endpoints protegidos. | `TokenPort` / `JwtService` | Identidad y Accesos | RN-18 |
| Publicador de eventos | Mecanismo que difunde los hechos del dominio después de persistirlos. | `PublicadorEventosPort` | Ambos contextos | — |

**Cómo se refleja en el código.**

- Los términos del negocio son los nombres de las clases, los métodos y las pruebas: `Sismo.registrar`, `Sismo.actualizarCon`, `Usuario.credencialesCoinciden`, `SismoService.actualizar`.
- Los objetos de valor son `record` inmutables; no hay *setters* ni constructores públicos que permitan saltarse la validación.
- Las fábricas se llaman `registrar` (hecho nuevo) y `rehidratar` (reconstrucción desde persistencia). El nombre distingue un cambio de negocio de una lectura.
- Las reglas no se llaman `validar()` en el controlador: viven en el constructor del objeto de valor o en el método del agregado que las posee.
- El controlador solo traduce HTTP; el adaptador solo traduce tecnología. Ninguno replica rangos de negocio.

---

## 2. Subdominios

| Subdominio | Tipo | Contexto delimitado | Módulo | Por qué |
|---|---|---|---|---|
| Lectura sísmica ciudadana | **Core** | Lectura y Riesgo | `frontend` | Es la propuesta de valor: convertir el dato técnico en una lectura comprensible en menos de 30 segundos. |
| Ingesta del catálogo sísmico | Soporte | Monitoreo Sísmico | `sami-sismos` | Sin datos no hay lectura, pero consultar y guardar USGS no diferencia a SAMI. |
| Resiliencia y estado del servicio | Soporte | Monitoreo Sísmico | `sami-sismos` | Protege la confianza cuando la fuente falla; es una necesidad común. |
| Identidad y acceso | Genérico | Identidad y Accesos | `sami-usuarios` | Registro, roles y tokens son un problema resuelto por el mercado. |
| Cartografía y globo 3D | Genérico | Lectura y Riesgo | `frontend` | MapLibre GL y el proveedor de imágenes ya lo resuelven. |
| Persistencia | Genérico | Ambos contextos | Adaptadores JPA | Guardar y consultar registros es una capacidad estándar. |

**Consecuencia de diseño.** El mayor esfuerzo se concentra en la lectura sísmica (core) y en la reconciliación de la ingesta (soporte). La identidad se configura con herramientas existentes; no se inventa un modelo de seguridad propio.

---

## 3. Context Map

### 3.1 Contextos delimitados

| Contexto | Tipo | Despliegue | Modelo propio | Datos que posee |
|---|---|---|---|---|
| Monitoreo Sísmico | Backend | `sami-sismos` · :8081 | `Sismo` y sus objetos de valor | Tabla `sismos` |
| Identidad y Accesos | Backend | `sami-usuarios` · :8082 | `Usuario` y sus objetos de valor | Tabla `usuarios` |
| Asistente | Backend | `sami-orion` · :8085 | `ConsultaSismos`, `TurnoChat`, `RespuestaOrion` | Sin persistencia de conversaciones |
| Lectura y Riesgo | Presentación | `frontend` · :5500 | Modelo de vista (JS) | `localStorage` para el JWT y `sami.noticias.ambito` |

### 3.2 Relaciones

```text
[USGS] --ACL: UsgsClient--> [Monitoreo Sísmico]
                                  |
                                  | Published Language:
                                  | GET /api/sismos, /api/sismos/{id}, /api/estado
                                  v
                         [Lectura y Riesgo (PWA)]
                                  ^
                                  | Published Language:
                                  | /api/auth/* + JWT + UsuarioDTO
                                  |
                        [Identidad y Accesos]

Monitoreo Sísmico  <-- Separate Ways -->  Identidad y Accesos
        \                                      /
         \-- infraestructura compartida: PostgreSQL, tablas separadas --/
```

| Origen → destino | Patrón | Contrato | Evidencia | Regla de frontera |
|---|---|---|---|---|
| USGS → Monitoreo Sísmico | **Anti-Corruption Layer** | GeoJSON traducido a `Sismo` | `UsgsClient`, `UsgsRespuesta` | El formato externo no entra al dominio. |
| Monitoreo Sísmico → Lectura y Riesgo | **Open Host Service + Published Language** | JSON de `SismoVista` y `RespuestaSismos` | `SismoController` | El frontend no importa clases del dominio. |
| Identidad y Accesos → Lectura y Riesgo | **Open Host Service + Published Language** | JSON de `UsuarioDTO`, `AuthResponse` y JWT | `AuthController`, `JwtAuthFilter` | El frontend no conoce `Usuario` ni `PasswordHash`. |
| Monitoreo Sísmico → Asistente | **Open Host Service + Published Language** | `GET /api/sismos?ambito=…&limite=…` | `SismosRestAdapter` | Solo se consume JSON; `sami-orion` no importa el dominio de sismos. |
| Asistente → Lectura y Riesgo | **Open Host Service + Published Language** | `POST /api/orion/chat`, `GET /api/orion/estado` | `OrionController`, `orion-chat.js` | El navegador nunca recibe la clave ni habla con el proveedor de IA. |
| Asistente → Proveedor de IA | **Anti-Corruption Layer** | Bloque `<DATOS>` + historial acotado | `OpenAiCompatibleChatProvider` | No salen datos personales; el dominio no depende del proveedor. |
| Monitoreo Sísmico ↔ Identidad y Accesos | **Separate Ways** | Sin llamadas ni imports | Dos `pom.xml`, dos paquetes raíz | Un cambio no obliga a recompilar el otro. |
| Lectura y Riesgo → ambos | **Conformist** | Consume el contrato publicado | `frontend/js/*` | Si el JSON cambia, se versiona el contrato. |
| Ambos → Persistencia | Infraestructura | Adaptadores JPA | `*PersistenceAdapter` | Tablas separadas; sin joins cruzados. |

### 3.3 Reglas de integración

- Ningún objeto de dominio cruza una frontera: solo DTO, JSON y tokens.
- `sami-sismos` no conoce `Usuario`; `sami-usuarios` no conoce `Sismo`.
- La base compartida es una decisión de infraestructura, no un *shared kernel*: no se comparten entidades ni tablas.
- La ACL de USGS absorbe cambios del GeoJSON; el contrato REST absorbe cambios internos.
- El contexto de presentación es *conformist* al contrato publicado.
- El **Asistente** no guarda conversaciones ni crea un modelo paralelo de sismos: consulta el contrato de Monitoreo Sísmico y resume. La IA es un adaptador reemplazable; sin clave, el caso de uso sigue respondiendo en modo datos.

### 3.4 Contexto Asistente (ORION)

| Elemento | Implementación |
|---|---|
| Caso de uso | `OrionService.responder(mensaje, historial, ambito)` |
| Enrutamiento determinista | `IntentRouter` (último, últimos N, más fuerte, conteo, consejo) |
| Contexto | `ConstructorContexto` arma `<DATOS>` con fecha/hora de Ecuador, 15 sismos locales, 10 más fuertes del mundo y conteos |
| Puertos | `SismosPort` (Monitoreo Sísmico) y `ChatProviderPort` (proveedor compatible OpenAI) |
| Adaptadores | `SismosRestAdapter` y `OpenAiCompatibleChatProvider` |
| Frontera de datos | Solo sismos y conteos; nunca datos personales ni ubicaciones del usuario |
| Persistencia | Ninguna: el servidor no guarda mensajes; el navegador acota el historial a 6 turnos |

---

## 4. Agregados

### 4.1 Agregado `Sismo`

**Raíz:** `Sismo`
**Identidad:** `SismoId`, el identificador público de la fuente.
**Frontera transaccional:** un sismo y sus objetos de valor. La ingesta guarda un lote de agregados, pero cada uno se valida y se corrige por separado.

| Invariante | Dónde se protege | Qué pasa si se viola |
|---|---|---|
| El id es obligatorio, se recorta y no supera 100 caracteres. | `SismoId` | `IllegalArgumentException` |
| La magnitud es finita y está entre -3.0 y 10.0. | `Magnitud` | `IllegalArgumentException` |
| La latitud está entre -90 y 90; la longitud entre -180 y 180. | `Coordenada` | `IllegalArgumentException` |
| La profundidad está entre -10 y 800 km. | `Profundidad` | `IllegalArgumentException` |
| El lugar vacío se reemplaza por «Ubicacion no disponible» y se limita a 300 caracteres. | `Lugar` | Nunca queda vacío |
| La hora es obligatoria. | Constructor privado de `Sismo` | `IllegalArgumentException` |
| Un sismo nuevo solo nace por `registrar(...)`. | `Sismo.registrar` | No hay constructor público |
| Una corrección conserva el id y solo ocurre si cambió algún dato. | `Sismo.actualizarCon(...)` | Devuelve `Optional.empty()` sin cambios |
| La clase y la antigüedad se derivan; no se persisten. | `Sismo.clase()`, `Sismo.antiguedad(...)` | Se recalculan en cada consulta |
| La rehidratación no genera eventos. | `Sismo.rehidratar(...)` | Lista de eventos vacía |
| Los eventos se publican después de persistir y luego se limpian. | `SismoService.actualizar()` | Si falla la persistencia, no se publica |

**Métodos de negocio.**

- `registrar(...)`: crea un sismo nuevo y registra `SismoRegistrado`.
- `rehidratar(...)`: reconstruye desde persistencia, sin eventos.
- `actualizarCon(...)`: aplica una corrección de la fuente; devuelve un `Sismo` nuevo con `SismoCorregido` o vacío si no hubo cambios.
- `clase()`: deriva `ClaseSismo` de la magnitud.
- `antiguedad(ahora)`: deriva `AntiguedadSismo` del instante y del momento de consulta.
- `eventosDominio()`: copia inmutable de los eventos pendientes.
- `limpiarEventos()`: la aplicación la invoca después de publicar.

**Por qué es un agregado y no una entidad anémica.** La magnitud, la coordenada, la profundidad y el lugar no pueden existir fuera de un sismo válido; la corrección no puede cambiar el id; la clase y la antigüedad no son datos editables. Todo eso se protege en un solo límite.

### 4.2 Agregado `Usuario`

**Raíz:** `Usuario`
**Identidad:** el `id` técnico lo asigna la persistencia; la identidad natural y única es el `Email`.
**Frontera transaccional:** una cuenta y sus objetos de valor.

| Invariante | Dónde se protege | Qué pasa si se viola |
|---|---|---|
| El nombre se recorta y tiene entre 2 y 100 caracteres. | `NombreUsuario` | `IllegalArgumentException` |
| El email se normaliza a minúsculas, sin espacios, con formato válido y máximo 200 caracteres. | `Email` | `IllegalArgumentException` |
| El hash es obligatorio, máximo 100 caracteres y su `toString()` no lo revela. | `PasswordHash` | `IllegalArgumentException` |
| El rol es obligatorio y pertenece al enum `Rol`. | Constructor privado de `Usuario` | `IllegalArgumentException` |
| La fecha de registro es obligatoria. | Constructor privado de `Usuario` | `IllegalArgumentException` |
| El registro público asigna siempre `USUARIO`. | `UsuarioService.registrar(...)` | No se puede elegir rol desde el JSON |
| La contraseña en claro nunca se guarda. | `PasswordHasherPort` + `PasswordHash` | Solo se persiste el hash |
| Las credenciales se verifican contra el hash. | `Usuario.credencialesCoinciden(...)` | `false` sin revelar cuál falló |
| Un acceso válido registra `AccesoConcedido`. | `credencialesCoinciden(...)` | Evento solo si coincide |
| La rehidratación no genera eventos. | `Usuario.rehidratar(...)` | Lista de eventos vacía |
| El listado por rol es solo para administradores. | `AuthController` + `@PreAuthorize` | 403 |

**Métodos de negocio.**

- `registrar(...)`: crea una cuenta nueva y registra `UsuarioRegistrado`.
- `rehidratar(...)`: reconstruye desde persistencia, sin eventos.
- `conId(...)`: devuelve una copia con el id asignado por la persistencia.
- `credencialesCoinciden(...)`: delega la comparación en `PasswordHasherPort` y registra `AccesoConcedido` si coincide.
- `esAdministrador()`: encapsula la comparación del rol.
- `eventosDominio()` / `limpiarEventos()`: mismo contrato que en `Sismo`.

**Por qué es un agregado.** El email, el hash y el rol forman una unidad de consistencia: no tiene sentido un usuario sin rol o con un hash inválido. La verificación de credenciales es comportamiento del agregado, no del controlador.

### 4.3 Límites entre agregados

- `Sismo` y `Usuario` no se referencian por objeto; viven en contextos distintos y no se cruzan.
- Dentro de cada contexto hay un solo agregado por transacción. La ingesta guarda un lote, pero cada `Sismo` es independiente.
- Las referencias externas son por identidad: `SismoId` y `Email`, no por punteros.

---

## 5. Objetos de valor

| Objeto de valor | Campos | Validación que protege | Se usa en |
|---|---|---|---|
| `SismoId` | `String valor` | No vacío, recortado, máximo 100. | `Sismo`, repositorio, eventos. |
| `Magnitud` | `double valor` | Finita, entre -3.0 y 10.0; umbrales 4.0 y 6.0. | `Sismo`, `ClaseSismo`. |
| `Coordenada` | `latitud`, `longitud` | Latitud [-90, 90]; longitud [-180, 180]. | `Sismo`, vista REST. |
| `Profundidad` | `kilometros` | Finita, entre -10 y 800. | `Sismo`, vista REST. |
| `Lugar` | `String valor` | Vacío → «Ubicacion no disponible»; máximo 300. | `Sismo`, vista REST. |
| `Email` | `String valor` | Minúsculas, sin espacios, formato válido, máximo 200. | `Usuario`, repositorio, eventos, JWT. |
| `NombreUsuario` | `String valor` | Recortado, entre 2 y 100. | `Usuario`. |
| `PasswordHash` | `String valor` | No vacío, máximo 100; `toString()` oculto. | `Usuario`, hasher. |

**Propiedades comunes.**

- Son `record`: inmutables y con igualdad por valor.
- Se autovalidan en el constructor compacto; no existe un estado inválido.
- No tienen identidad propia: dos `Magnitud(4.5)` son equivalentes.
- Evitan la obsesión por los primitivos: `Sismo` no recibe `double magnitud`, recibe `Magnitud`.

**Enumeraciones del dominio.**

| Tipo | Valores | Regla |
|---|---|---|
| `ClaseSismo` | `ROJO`, `NARANJA`, `VERDE` | Rojo ≥ 6.0; naranja 4.0–5.9; verde < 4.0. Se deriva, no se persiste. |
| `AntiguedadSismo` | `RECIENTE`, `DEL_DIA`, `ANTIGUA` | ≤ 1 h, ≤ 24 h, resto. Se deriva, no se persiste. |
| `Rol` | `USUARIO`, `RESCATISTA`, `ADMINISTRADOR` | El registro público crea `USUARIO`; solo `ADMINISTRADOR` lista usuarios. |

---

## 6. Eventos de dominio

| Evento | Contexto | Datos | Se origina en | Se publica desde |
|---|---|---|---|---|
| `SismoRegistrado` | Monitoreo Sísmico | `SismoId`, `Magnitud`, `tiempoSismo`, `ocurridoEn` | `Sismo.registrar(...)` | `SismoService.actualizar()`, después de `guardarTodos(...)` |
| `SismoCorregido` | Monitoreo Sísmico | `SismoId`, `Magnitud`, `tiempoSismo`, `ocurridoEn` | `Sismo.actualizarCon(...)` | `SismoService.actualizar()`, después de `guardarTodos(...)` |
| `UsuarioRegistrado` | Identidad y Accesos | `Email`, `Rol`, `ocurridoEn` | `Usuario.registrar(...)` | `UsuarioService.registrar()`, después de `guardar(...)` |
| `AccesoConcedido` | Identidad y Accesos | `Email`, `ocurridoEn` | `Usuario.credencialesCoinciden(...)` | `UsuarioService.login()`, después de emitir el token |

**Flujo de publicación.**

1. El agregado registra el evento en su lista interna al ejecutar la fábrica o el método de negocio.
2. La capa de aplicación persiste primero el agregado con su puerto de repositorio.
3. Si la persistencia fue correcta, la aplicación llama a `PublicadorEventosPort.publicar(...)`.
4. El adaptador `PublicadorEventosLogger` escribe los eventos en el log; mañana puede ser una cola o un bus sin tocar dominio ni aplicación.
5. La aplicación limpia la lista de eventos del agregado.

**Reglas.**

- Los eventos se nombran en pasado y son `record` inmutables.
- Rehidratar un agregado desde la base de datos **no** genera eventos: leer no es un cambio de negocio.
- Si la persistencia falla, no se publica nada.
- El dominio solo conoce `EventoDominio` y su lista; no conoce Spring, JPA ni el publicador concreto.
- Los eventos no se devuelven por REST ni sustituyen la respuesta del caso de uso.

---

## 7. Puertos y adaptadores

| Puerto | Contexto | Métodos | Adaptador |
|---|---|---|---|
| `FuenteSismosPort` | Monitoreo Sísmico | `obtenerSemana()` | `UsgsClient` (ACL) |
| `SismoRepositoryPort` | Monitoreo Sísmico | `buscarPorId(SismoId)`, `buscarDesde(Instant)`, `guardarTodos(List)`, `contar()` | `SismoPersistenceAdapter` |
| `PublicadorEventosPort` | Monitoreo Sísmico | `publicar(List<EventoDominio>)` | `PublicadorEventosLogger` |
| `UsuarioRepositoryPort` | Identidad y Accesos | `buscarPorEmail(Email)`, `buscarPorId(Long)`, `existePorEmail(Email)`, `guardar(Usuario)`, `listarTodos()` | `UsuarioPersistenceAdapter` |
| `PasswordHasherPort` | Identidad y Accesos | `hashear(String)`, `coincide(String, String)` | `BCryptPasswordHasher` |
| `TokenPort` | Identidad y Accesos | `generar(String, String)` | `JwtService` |
| `PublicadorEventosPort` | Identidad y Accesos | `publicar(List<EventoDominio>)` | `PublicadorEventosLogger` |

El dominio define los contratos; la infraestructura los implementa. La aplicación solo los usa. Por eso el dominio se prueba con JUnit sin Spring, sin JPA y sin base de datos.

---

## 8. Trazabilidad regla → código → prueba

| Regla | Se protege en | Prueba |
|---|---|---|
| RN-01 identidad única | `SismoId`, `SismoService.actualizar()`, `unique` en `sismos.id` | `SismoValueObjectsTest.elIdDelSismoNoPuedeQuedarVacio`, `SismoServiceTest.actualizarNoDuplicaUnSismoYaGuardado` |
| RN-02 corrección sin duplicar | `Sismo.actualizarCon(...)` | `SismoTest.actualizarConCambiosGeneraElEventoSismoCorregido`, `SismoTest.actualizarSinCambiosNoGeneraEvento`, `SismoServiceTest.actualizarCorrigeYPublicaSismoCorregido` |
| RN-03 ingesta cada 60 s | `SismoScheduler` (`sami.usgs.refresco-ms`) | `SismoSchedulerTest.elRefrescoPorDefectoEsSesentaSegundos`, `SismoSchedulerTest.laConfiguracionDeclaraSesentaSegundos` |
| RN-04 la fuente caída no borra | `SismoService.actualizar()` (catch) | `SismoServiceTest.siLaFuenteFallaConservaLosDatosYNoPublicaEventos`, `SismoServiceTest.estadoDelServicioReflejaElUltimoResultado` |
| RN-05 solo fuente verificable | `FuenteSismosPort`; no hay endpoint de alta manual | `SismoServiceTest.actualizarSoloGuardaSismosDeLaFuente`, `SismoServiceTest.actualizarGuardaNuevosYPublicaSismoRegistrado` |
| RN-06 solo la fuente corrige | `Sismo` sin setters; `actualizarCon` | `SismoTest.actualizarSinCambiosNoGeneraEvento`, `SismoTest.elAgregadoNoExponeSettersYConservaLaIdentidadAlCorregir` |
| RN-07 UTC | `Sismo.tiempo` es `Instant` | `SismoTest.elInstanteSeConservaEnUtcSinPerderPrecision`, `SismoTest.noSePuedeCrearUnSismoSinHora`; frontend `RN-07: el instante se muestra en hora de Ecuador` |
| RN-08 clase por magnitud | `ClaseSismo.de(...)` | `SismoTest.clasificaLaMagnitudEnRojoNaranjaVerde`, `SismoValueObjectsTest.laClaseSeDerivaDeLaMagnitudYSePuedeLeerPorEtiqueta`; frontend `RN-08: la clase se deriva de la magnitud en los límites` |
| RN-09 ventana de 7 días | `SismoService.VENTANA` | `SismoServiceTest.listarSoloDevuelveLosUltimosSieteDias` |
| RN-10 riesgo orientativo | Frontend (`riesgoReplicas`) | frontend `RN-10: el riesgo de réplicas respeta magnitud y tiempo` |
| RN-11 aviso preliminar | Frontend | frontend `RN-11: las vistas muestran el aviso preliminar y la referencia al IGEPN` |
| RN-12 riesgo no es pronóstico | Frontend | frontend `RN-12: el riesgo se rotula como orientativo y no como pronóstico`, `RN-12: el riesgo solo se expresa con categorías cualitativas` |
| RN-13 estado visible | `SismoService.ultimoError()`, `/api/estado` | `SismoServiceTest.estadoDelServicioReflejaElUltimoResultado`; frontend `RN-13: si fallan backend y USGS...`, `RN-13: la vista conserva los datos...` |
| RN-14 email único | `Email`, `existePorEmail`, `unique` en `usuarios.email` | `UsuarioServiceTest.rechazaUnEmailDuplicado`, `UsuarioValueObjectsTest.elEmailSeNormalizaYRechazaFormatosInvalidos`, `UsuarioServiceTest.buscarPorEmailNormalizaMayusculas` |
| RN-15 solo hash | `PasswordHash`, `PasswordHasherPort` | `UsuarioValueObjectsTest.elHashNoPuedeQuedarVacioNiExponerseEnTexto`, `BCryptPasswordHasherTest`, `UsuarioServiceTest.loginConPasswordIncorrectaLanzaCredencialesInvalidas` |
| RN-16 rol obligatorio y USUARIO por defecto | `Usuario.registrar(...)`, `Rol` | `UsuarioTest.registrarNormalizaYGeneraElEventoUsuarioRegistrado`, `UsuarioServiceTest.registraNormalizandoEmailYAsignandoRolUsuario`, `UsuarioValueObjectsTest.losRolesDelContextoSonLosTresDelNegocio`, `UsuarioTest.noSePuedeRegistrarSinFecha` |
| RN-17 solo admin lista | `AuthController` + `@PreAuthorize` | `AuthSecurityTest.sinTokenNoSePuedeListarUsuarios`, `AuthSecurityTest.unUsuarioAutenticadoNoPuedeListarUsuarios`, `AuthSecurityTest.unAdministradorPuedeListarUsuarios`, `UsuarioTest.soloElAdministradorTieneElRolPrivilegiado`, `UsuarioServiceTest.listarTodosDevuelveLosUsuariosRegistrados` |
| RN-18 JWT vigente | `JwtAuthFilter`, `SecurityConfig`, `JwtService`, `TokenPort` | `JwtServiceTest.generaYValidaUnTokenVigente`, `JwtServiceTest.rechazaUnTokenFirmadoConOtroSecreto`, `JwtServiceTest.rechazaUnTokenVencido`, `JwtServiceTest.rechazaUnTokenMalformado`, `AuthSecurityTest.unTokenInvalidoNoAutentica`, `UsuarioTest.credencialesCorrectasGeneranElEventoAccesoConcedido`, `UsuarioServiceTest.loginValidoDevuelveTokenYUsuario`, `UsuarioServiceTest.loginConPasswordIncorrectaLanzaCredencialesInvalidas`, `UsuarioServiceTest.loginConEmailInvalidoNoRevelaDetalles` |
| RN-19 sesión para el mapa | `SecurityConfig` | `AuthSecurityTest.sinTokenNoSePuedeListarUsuarios`; frontend `RN-19: el mapa exige una sesión vigente antes de arrancar`, `RN-19: sin token vigente no se abre el mapa` |
| RN-20 onda = alcance | Frontend | frontend `RN-20: el radio de la onda depende del tiempo y no de la magnitud`, `RN-20: el punto refuerza la magnitud y las zonas MMI usan su escala` |
| RN-21 antigüedad por opacidad | `AntiguedadSismo.de(...)` | `SismoTest.calculaLaAntiguedadEnTresBuckets`; frontend `RN-21: la antigüedad usa los cortes de 1 h y 24 h` |

---

## 9. Verificación

| Suite | Pruebas | Qué cubre |
|---|---|---|
| `SismoTest` | 8 | Clasificación, antigüedad, hora UTC, no setters, corrección y eventos. |
| `SismoValueObjectsTest` | 6 | Rangos y normalización de los objetos de valor sísmicos. |
| `SismoServiceTest` | 8 | Ingesta, corrección, fallo de fuente, unicidad, ventana 7 días y estado. |
| `SismoSchedulerTest` | 2 | Ingesta cada 60 s (RN-03). |
| `DominioSinFrameworkTest` | 1 | Dominio sísmico sin Spring/JPA/JJWT. |
| `UsuarioTest` | 7 | Registro, rehidratación, identidad, credenciales, rol y fecha. |
| `UsuarioValueObjectsTest` | 5 | Email, nombre, hash y roles. |
| `UsuarioServiceTest` | 9 | Registro, duplicado, login, eventos, perfil y listado. |
| `SamiUsuariosApplicationTests` | 1 | Carga del contexto Spring con adaptadores reales. |
| `AuthSecurityTest` | 4 | Endpoints protegidos, roles y token inválido (RN-17/18/19). |
| `JwtServiceTest` | 4 | Firma, vigencia y rechazo de JWT (RN-18). |
| `DominioSinFrameworkTest` (usuarios) | 1 | Dominio de identidad sin Spring/JPA/JJWT. |
| `BCryptPasswordHasherTest` | 3 | BCrypt: nunca texto plano, sal, coincidencia (RN-15). |

Comandos:

```powershell
cd sami-uce/backend/sami-sismos/sami-sismos
mvn -q test

cd sami-uce/backend/sami-usuarios/sami-usuarios
mvn -q test

cd sami-uce/frontend
npm test
```

**Resultado esperado:** 25 pruebas en `sami-sismos`, 34 en `sami-usuarios` y 13 en el frontend (72 en total), sin fallos. Los dominios se prueban con JUnit 5 puro: sin Spring, sin JPA y sin base de datos.

**Contrato REST intacto.** El refactor no cambió rutas, JSON ni códigos: `GET /api/sismos`, `GET /api/sismos/{id}`, `GET /api/estado`, `POST /api/auth/registro` (201), `POST /api/auth/login` (200), `GET /api/auth/perfil`, `GET /api/auth/usuarios`; errores 400/401/404 con `message`.

---

## 10. Evidencia en código

- Agregado `Sismo`: `sami-uce/backend/sami-sismos/sami-sismos/src/main/java/com/sami/sismos/domain/model/Sismo.java`
- Objetos de valor de sismos: mismo paquete `domain/model`
- Eventos de sismos: `.../domain/event`
- Puerto de eventos: `.../domain/port/PublicadorEventosPort.java`
- Adaptador de eventos: `.../infrastructure/outbound/events/PublicadorEventosLogger.java`
- Agregado `Usuario`: `sami-uce/backend/sami-usuarios/sami-usuarios/src/main/java/com/sami/usuarios/domain/model/Usuario.java`
- Objetos de valor de usuarios: mismo paquete `domain/model`
- Eventos de usuarios: `.../domain/event`
- Puerto y adaptador de eventos: `.../domain/port/PublicadorEventosPort.java`, `.../infrastructure/outbound/events/PublicadorEventosLogger.java`

**Regla de oro:** si una regla no se puede señalar en una clase del dominio y en una prueba, todavía no es parte del modelo.
