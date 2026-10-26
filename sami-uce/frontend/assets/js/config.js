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

// Umbrales de magnitud para el semáforo por MAGNITUD (M2)
// Referencia: MTU / Alaska Earthquake Center / USGS
export const MAG_ROJO = 6.0;    // M ≥ 6.0  → rojo (fuerte)
export const MAG_NARANJA = 4.0; // 4.0 ≤ M < 6.0 → naranja (moderado)
