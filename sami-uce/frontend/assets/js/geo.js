// =====================================================
// GEO: geometría esférica compartida (ondas y alcance)
// Módulo puro: sin DOM, sin MapLibre. Todo testeable por consola.
// =====================================================
import { VERTICES_ANILLO, R_TIERRA_KMS } from "./config.js";

// Distancia haversine entre dos puntos {lng, lat}, en km.
export function distanciaKm(a, b) {
    const rad = Math.PI / 180;
    const dLat = (b.lat - a.lat) * rad;
    const dLng = (b.lng - a.lng) * rad;
    const h = Math.sin(dLat / 2) ** 2 +
        Math.cos(a.lat * rad) * Math.cos(b.lat * rad) * Math.sin(dLng / 2) ** 2;
    const c = 2 * Math.atan2(Math.sqrt(h), Math.sqrt(1 - h)); // ángulo central en RADIANES
    return R_TIERRA_KMS * c;
}

// Longitud normalizada a [-180, 180).
export function normalizarLng(lng) {
    return ((lng + 180) % 360 + 360) % 360 - 180;
}

// Punto sobre la esfera a 'radioKm' del centro y rumbo 'rumboRad'
// (fórmula geodésica directa). Se usa en vez de sumar grados en latitud y
// longitud: la aproximación plana se rompía al crecer el radio o acercarse
// a los polos (llegaba a producir latitudes de +172° y longitudes de −373°,
// que MapLibre dibujaba como un haz de curvas cruzadas).
export function destino(centro, radioKm, rumboRad) {
    const ang = radioKm / R_TIERRA_KMS; // radio angular en radianes
    const lat1 = (centro.lat * Math.PI) / 180;
    const lng1 = (centro.lng * Math.PI) / 180;
    const lat2 = Math.asin(
        Math.sin(lat1) * Math.cos(ang) +
        Math.cos(lat1) * Math.sin(ang) * Math.cos(rumboRad)
    );
    const lng2 = lng1 + Math.atan2(
        Math.sin(rumboRad) * Math.sin(ang) * Math.cos(lat1),
        Math.cos(ang) - Math.sin(lat1) * Math.sin(lat2)
    );
    return [normalizarLng((lng2 * 180) / Math.PI), (lat2 * 180) / Math.PI];
}

// Anillo cerrado de 'radioKm' alrededor de centro {lng, lat}, o null si no se
// puede representar como polígono simple: radio de media esfera o más, anillo
// que cruza un polo, o anillo que cruza el antimeridiano (aquí los vértices
// saltan de +179° a −179° y el polígono daría la vuelta al globo).
export function anillo(centro, radioKm) {
    if (radioKm >= (Math.PI * R_TIERRA_KMS) / 2) return null;
    const ang = radioKm / R_TIERRA_KMS;
    if (Math.abs(centro.lat) * Math.PI / 180 + ang >= Math.PI / 2) return null;

    const pts = [];
    for (let i = 0; i < VERTICES_ANILLO; i++) {
        pts.push(destino(centro, radioKm, (2 * Math.PI * i) / VERTICES_ANILLO));
    }
    pts.push(pts[0].slice());

    const lngs = pts.map(p => p[0]);
    if (Math.max(...lngs) - Math.min(...lngs) > 180) return null;
    return pts;
}