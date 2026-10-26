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
