// ============================================================
// CONFIGURACIÓN (puedes ajustar estos valores)
// ============================================================

export const URL_USGS = "https://earthquake.usgs.gov/earthquakes/feed/v1.0/summary/all_week.geojson";
export const URL_API = "http://localhost:8081/api/sismos";
export const URL_API_FAMILIA = "http://localhost:8083";
export const URL_API_ALERTAS = "http://localhost:8084";
export const URL_API_ORION = "http://127.0.0.1:8085";
export const REFRESCO_MS = 60 * 1000;
export const UNA_HORA = 60 * 60 * 1000;
export const UN_DIA = 24 * UNA_HORA;
export const ZOOM_MAXIMO = 17;
export const ZOOM_MAX_NOMBRES = 13;
export const VELOCIDAD_GIRO = 3;
export const ZOOM_PARAR_GIRO = 4;

export const COLOR = { rojo: "#ff4136", naranja: "#ff9f1c", verde: "#2ecc71" };

// ============================================================
// ÁMBITO GEOGRÁFICO (Ecuador / Mundo)
// ============================================================
// Ecuador es el ámbito por defecto del producto; el backend conserva
// "mundo" como valor por defecto para no romper integraciones antiguas.
export const AMBITO_POR_DEFECTO = "ecuador";
export const CLAVE_AMBITO = "sami.ambito";

// Caja del Ecuador continental: [oeste, sur, este, norte].
export const CAJA_ECUADOR = { oeste: -81.2, sur: -5.1, este: -75.1, norte: 1.5 };
// Caja de Galápagos: los sismos del archipiélago también son de Ecuador.
export const CAJA_GALAPAGOS = { oeste: -92.5, sur: -1.6, este: -89.0, norte: 0.8 };

export const TEXTO_SIN_SISMOS_ECUADOR =
    "USGS no registra sismos en Ecuador en la última semana. El IGEPN puede tener más información.";
export const TEXTO_SIN_SISMOS_MUNDO =
    "USGS no registra sismos en la última semana.";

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
export const ALCANCE_ONDAS_KMS = 2000;  // solo se dibuja la onda de sismos con epicentro en este radio:
                                        // más lejos, el frente tarda decenas de minutos y el anillo cubre
                                        // medio globo (microsismos en Alaska pintaban el planeta entero)
export const KM_POR_GRADO = 111.32;     // longitud de 1° de arco sobre un meridiano
export const R_TIERRA_KMS = 6371;       // radio terrestre medio (haversine: distancia = R·c, c en radianes)

// Modo demo (SIMULACIÓN, siempre etiquetado)
export const DEMO_ARRIBA_S = 20;        // s hasta la llegada simulada del frente S
export const DEMO_MAGNITUD = 7.0;
export const DEMO_DISTANCIA_GRADOS = 5; // epicentro demo a ~5° de arco (~550 km)
export const DEMO_RUMBO_GRADOS = 135;   // hacia el sureste
export const GPS_TIMEOUT_MS = 10000;    // timeout de navigator.geolocation

// ============================================================
// M5: ALCANCE SÍSMICO (intensidad MMI) + SIMULADOR
// Modelo: Allen, Wald & Worden (2012), "Intensity attenuation for
// active crustal regions", J. Seismology 16:409-433 — el mismo IPE
// que usa USGS ShakeMap. Versión con distancia hipocentral (Rhypo),
// coeficientes verificados contra OpenQuake (AllenEtAl2012Rhypo).
// MMI(M,R) = c0 + c1·M + c2·ln(√(R²+r_m²)) + [R>50: c4·ln(R/50)]
// r_m = m1 + m2·e^(M−5); R en km, logaritmos naturales.
// Rango calibrado: Mw 5.0-7.9, MMI II-X (corteza activa).
// ============================================================
export const COEF_ALLEN2012 = { c0: 2.085, c1: 1.428, c2: -1.402, c4: 0.078, m1: -0.209, m2: 2.042 };
export const MAG_MAX_ALLEN = 7.9;       // saturar M arriba (tope del rango calibrado)
export const MAG_MIN_MODELO = 5.0;      // bajo el rango calibrado no se publican zonas (el IPE sobreestima M pequeña)
export const MAG_MIN_ANILLOS = 4.0;     // microsismos no pintan zonas de intensidad
export const UMBRALES_MMI = [7, 6, 5, 4, 2]; // VII muy fuerte → II sentido (orden interior→exterior)
export const RECIENTE_ALCANCE_MS = UNA_HORA; // solo sismos "ocurriendo ahora" (≤1 h)
export const TOL_INVERSION_KM = 0.05;   // precisión de la bisección de radios isosistas
export const R_HIPO_MAX_KM = 6000;      // cota superior de la bisección (M7.9 se siente hasta ~4200 km)
export const COLOR_MMI = { 7: "#ff4136", 6: "#ff7b1c", 5: "#ff9f1c", 4: "#ffd166", 2: "#8fbf9f" };
export const SIM_MAG_DEFECTO = 7.0;
export const SIM_PROF_DEFECTO = 10;
