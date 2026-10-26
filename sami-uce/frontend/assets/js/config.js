// ============================================================
// CONFIGURACIÓN (puedes ajustar estos valores)
// ============================================================

export const URL_USGS = "https://earthquake.usgs.gov/earthquakes/feed/v1.0/summary/all_week.geojson";
export const URL_API = "http://localhost:8081/api/sismos";
export const REFRESCO_MS = 60 * 1000;
export const UNA_HORA = 60 * 60 * 1000;
export const UN_DIA = 24 * UNA_HORA;
export const ZOOM_MAXIMO = 17;
export const ZOOM_MAX_NOMBRES = 13;
export const VELOCIDAD_GIRO = 3;
export const ZOOM_PARAR_GIRO = 4;

export const COLOR = { rojo: "#ff4136", naranja: "#ff9f1c", verde: "#2ecc71" };

// Opacidad por ANTIGÜEDAD (M3: la dimensión cronológica se expresa con transparencia)
export const OPACIDAD_RECIENTE = 1.0; // ≤ 1 hora → color pleno
export const OPACIDAD_DIA = 0.55;     // ≤ 24 horas → semitransparente
export const OPACIDAD_PASADO = 0.25;  // > 24 horas → muy transparente

// Derivadas: borde del punto (reciente nítido, pasado desvanecido) y halo/glow
export const OPACIDAD_STROKE_RECIENTE = 0.9;
export const OPACIDAD_STROKE_DIA = 0.55;
export const OPACIDAD_STROKE_PASADO = 0.45;
export const OPACIDAD_HALO_RECIENTE = 0.30;
export const OPACIDAD_HALO_DIA = 0.16;
export const OPACIDAD_HALO_PASADO = 0.08;

// Umbrales de magnitud para el semáforo por MAGNITUD (M2)
// Referencia: MTU / Alaska Earthquake Center / USGS
export const MAG_ROJO = 6.0;    // M ≥ 6.0  → rojo (fuerte)
export const MAG_NARANJA = 4.0; // 4.0 ≤ M < 6.0 → naranja (moderado)

// ============================================================
// M4: ONDAS SÍSMICAS + UBICACIÓN DEL USUARIO
// USGS no expone tiempos de llegada de ondas (includearrivals no
// está implementado en fdsnws): el alcance se calcula client-side
// con hora de origen + distancia, usando velocidades de corteza.
// La latencia de publicación es de minutos: una onda "en curso" es
// física real para eventos lejanos y grandes; para sismos cercanos
// es demostrativa (el PO aprobó física real + modo demo etiquetado).
// ============================================================
export const V_P_KMS = 6.5;             // velocidad de onda P (corteza), km/s
export const V_S_KMS = 3.5;             // velocidad de onda S (corteza), km/s
export const MARGEN_ALERTA_KMS = 50;    // banda donde el frente S "pasa" por el usuario
export const TICK_ONDAS_MS = 1000;      // frecuencia de actualización de ondas
export const VERTICES_ANILLO = 64;      // resolución del anillo poligonal
export const ANILLO_SUPERAR_KMS = 300;  // deja de dibujarse cuando el frente S supera al usuario por mucho
export const KM_POR_GRADO = 111.32;     // longitud de 1° de arco sobre un meridiano
export const R_TIERRA_KMS = 6371;       // radio terrestre medio (haversine: distancia = R·c, c en radianes)

// Modo demo (SIMULACIÓN, siempre etiquetado)
export const DEMO_ARRIBA_S = 20;        // s hasta la llegada simulada del frente S
export const DEMO_MAGNITUD = 7.0;
export const DEMO_DISTANCIA_GRADOS = 5; // epicentro demo a ~5° de arco (~550 km)
export const DEMO_RUMBO_GRADOS = 135;   // hacia el sureste
export const GPS_TIMEOUT_MS = 10000;    // timeout de navigator.geolocation
