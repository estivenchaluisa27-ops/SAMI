# Informe de reestructuración del mapa SAMI (M0–M4)

**Fecha**: 2026-10-25 · **Alcance**: `sami-uce/frontend` · **Estado**: entregado y verificado en vivo

## 1. Objetivo

Rediseñar la presentación de la información sísmica siguiendo un paradigma modular y mantenible (SOLID), reutilizando código, y corregir la semántica visual: **color semántico del marcador = magnitud**, **tamaño del punto = magnitud**, **tamaño de la onda = alcance**, **escala MMI propia para las zonas de intensidad**, **transparencia = antigüedad**. Sin cambios en el backend durante M0–M4; alineado después (ver §7).

## 2. Arquitectura de módulos

El JS inline de `mapa-backend.html` (monolito de ~400 líneas con lógica duplicada en `mapa-movil.html`) se extrajo a módulos ES servidos directamente por `python -m http.server` (sin build, sin bundler).

| Módulo | Responsabilidad | Principio |
|---|---|---|
| `assets/js/config.js` | Rangos del semáforo, opacidades, velocidades de onda, radios terrestres, umbrales de demo | **OCP**: cambiar rangos u opacidades no toca lógica |
| `assets/js/sismos-source.js` | Obtención de datos (backend → fallback USGS) con DTO normalizado | **SRP** + **DIP**: el mapa ignora el origen del dato |
| `assets/js/semaphore.js` | `clasePorMagnitud(mag)`, `bucketAntiguedad(t)` — funciones puras | **SRP** |
| `assets/js/waves.js` | Física pura: `distanciaKm`, `radioFrenteP/S`, `estadoOnda`, `anillosGeoJSON` | **SRP**: sin DOM ni MapLibre |
| `assets/js/usuario.js` | Geolocalización + persistencia localStorage + fijado manual | **ISP**: interfaz mínima |
| `assets/js/mapa.js` | Capas MapLibre, expresiones de pintura, marcador, interacción | **SRP**: solo mapa |
| `assets/js/paneles.js` | Panel colapsable, tarjeta de detalle, toast, controles | **SRP**: solo DOM/UI |
| `assets/js/main.js` | Orquestación: cargar → clasificar → pintar → vigilar ondas | Único punto que conoce a todos |

`config.js`, `semaphore.js`, `sismos-source.js` y `waves.js` quedan escritos para reutilización por `mapa-movil.html` (adopción diferida).

## 3. Incrementos y commits

| Incremento | Commit | Contenido |
|---|---|---|
| M0 | `4a10582` | Extracción a módulos ES, **cero cambio de comportamiento** (+479/−401) |
| M1 | `489e342` | Panel abajo-derecha colapsable + apilado con tarjeta de detalle |
| M2 | `5f97c76` | Semáforo por magnitud (rojo ≥6.0, naranja 4.0–5.9, verde <4.0) + leyenda arriba-izquierda |
| M3 | `eed864e` | Transparencia cronológica (≤1 h 1.0 · ≤24 h 0.55 · >24 h 0.25) recalculada cada 60 s |
| M4 | `4f50dda` | Ondas (frentes P/S) + ubicación del usuario + alerta + modo demo etiquetado (+569/−9) |

## 4. Evidencia de verificación (medida, no apreciada)

Sonda Playwright sobre `http://localhost:5500` con backend real en `:8081` (1 872 sismos):

- **M0**: 1 879 sismos de la fuente propia; clic → MapLibre dispara → selección → tarjeta de detalle (mag 4.9, zoom 4.5); 0 errores de consola.
- **M2**: igualdad numérica exacta entre API clasificada por umbral y leyenda: **9 rojos / 238 naranjas / 1625 verdes** (suma 1872 = 1872); `malasEnMuestra = 0` (todo punto renderizado tiene el color de su magnitud).
- **M3**: expresiones `step` presentes en el estilo (`sismos-punto` 1 / 0.55 / 0.25, `sismos-halo` 0.30 / 0.16 / 0.08); 144 features muestreadas, 0 inconsistencias entre `antiguedad` y el tiempo real.
- **M4**: `distKmDemo = 555.77 km` (5° de arco → 555.8 km teóricos); anillos **renderizados** (6 features, `demo=1 mag=7`); alerta a los 20 s: `radioS=570 > distKm=555.8`, clase `alerta` activa en el marcador, toast `"SIMULACIÓN: onda S de la prueba alcanzando tu ubicación"`; 0 errores de consola.
- **No regresión tras M4**: M1, M2 y M3 re-verificados con los mismos números y 0 errores.

## 5. Defectos encontrados y corregidos en la verificación

1. **`match` con etiqueta booleana** (`["match", ["get","demo"], true, …]`): MapLibre exige etiquetas número o cadena. Las 4 advertencias a los 40 ms impedían la carga completa del estilo (`getStyle()` → `undefined`, ninguna fuente existía). **Corrección**: `demo` viaja como `1`/`0` en las properties y las etiquetas son numéricas.
2. **Haversine con unidad equivocada**: `distanciaKm` multiplicaba el ángulo central en **radianes** por `KM_POR_GRADO` (111.32 km/**grado**), obviando el factor `180/π` → distancias 57.3× menores (9.71 km donde había 556 km). **Corrección**: `KM_POR_GRADO` fuera, `R_TIERRA_KMS = 6371` × ángulo central.
3. **Ubicación persistida no restaurada**: `obtenerUbicacion()` solo se llamaba desde el botón, así que tras recargar no había marcador pese a existir en localStorage. **Corrección**: nueva exportación `leerUbicacionGuardada()` (solo lectura, sin pedir permiso GPS) y restauración al arrancar en `main.js`.

## 6. Restricción física (declarada, no ocultada)

USGS **no expone tiempos de llegada de ondas**: el parámetro `includearrivals` del catálogo `fdsnws/event` figura como *NOT CURRENTLY IMPLEMENTED* en la documentación oficial. Por eso el alcance de la onda se calcula en el cliente a partir de hora de origen, profundidad y distancia, con velocidades de corteza (V_P ≈ 6.5 km/s, V_S ≈ 3.5 km/s).

Además, la latencia de publicación (minutos) implica que una onda «en curso» solo es físicamente real para eventos lejanos y grandes (M7 a 10 000 km ≈ 40 min de viaje S); para sismos cercanos el efecto es **demostrativo**. El modo demo está etiquetado como **SIMULACIÓN** en el botón, el nombre del evento y el toast, sin excepción.

## 7. Pendientes y límites conocidos

- **Adopción de módulos en `mapa-movil.html`**: diferida; los cuatro módulos reutilizables ya están preparados. El canon visual sí se aplicó directamente en el HTML (clasificación por magnitud, leyenda y ayuda).
- **Divergencia corregida**: el backend enviaba `clase` por recencia y el frontend la sobrescribía. Ahora `Sismo.clase()` devuelve la clase por magnitud y `SismoVista` envía además `antiguedad` (bucket 0/1/2); el frontend consume esos campos y solo calcula localmente como respaldo de despliegues antiguos.
- Sin selector de fecha/hora en el cliente para la demo (la simulación arranca en el instante de pulsar el botón).
- La alerta depende de que el navegador conceda geolocalización; sin permiso, el fijado manual por clic es la vía.