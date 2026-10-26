// =====================================================
// WAVES: física de ondas sísmicas (M4)
// Módulo puro: sin DOM, sin MapLibre. Todo testeable por consola.
// USGS no expone tiempos de llegada (includearrivals no implementado
// en fdsnws), así que el frente de onda se calcula client-side:
// hora de origen + distancia epicentro→usuario + velocidades de
// corteza (V_P ≈ 6.5 km/s, V_S ≈ 3.5 km/s).
// Nota de honestidad (aprobada por el PO): la latencia de publicación
// de USGS es de minutos, así que una onda "en curso" es físicamente
// real solo para eventos lejanos y grandes; para sismos cercanos el
// efecto es demostrativo.
// =====================================================
import {
    V_P_KMS, V_S_KMS, MARGEN_ALERTA_KMS,
    VERTICES_ANILLO, ANILLO_SUPERAR_KMS, KM_POR_GRADO, R_TIERRA_KMS
} from "./config.js";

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

// Radio (km) alcanzado por el frente de onda P en 'ahoraMs'.
export function radioFrenteP(evento, ahoraMs) {
    return Math.max(0, ((ahoraMs - evento.tiempo) / 1000) * V_P_KMS);
}

// Radio (km) alcanzado por el frente de onda S en 'ahoraMs'.
export function radioFrenteS(evento, ahoraMs) {
    return Math.max(0, ((ahoraMs - evento.tiempo) / 1000) * V_S_KMS);
}

// Estado de la onda de un evento respecto a la posición del usuario.
// pasoUsuarioS: el frente S está atravesando la posición del usuario AHORA
// (dentro de la banda MARGEN_ALERTA_KMS desde que llega hasta que pasa).
export function estadoOnda(evento, usuario, ahoraMs) {
    const distKm = usuario ? distanciaKm(usuario, { lng: evento.lng, lat: evento.lat }) : null;
    const radioP = radioFrenteP(evento, ahoraMs);
    const radioS = radioFrenteS(evento, ahoraMs);
    const pasoUsuarioS = distKm !== null &&
        distKm > 0 &&
        radioS >= distKm &&
        radioS <= distKm + MARGEN_ALERTA_KMS;
    return { distKm, radioP, radioS, pasoUsuarioS };
}

// Polígono circular de 'radioKm' alrededor de centro {lng, lat} con
// VERTICES_ANILLO vértices (anillo cerrado: el último punto repite el primero).
function circulo(centro, radioKm) {
    const cosLat = Math.max(0.01, Math.cos(centro.lat * Math.PI / 180)); // evita polos
    const dLat = radioKm / KM_POR_GRADO;
    const dLng = radioKm / (KM_POR_GRADO * cosLat);
    const pts = [];
    for (let i = 0; i < VERTICES_ANILLO; i++) {
        const a = (2 * Math.PI * i) / VERTICES_ANILLO;
        pts.push([centro.lng + dLng * Math.cos(a), centro.lat + dLat * Math.sin(a)]);
    }
    pts.push(pts[0].slice());
    return pts;
}

// FeatureCollection con un anillo (donut entre ambos frentes, con agujero
// interior = radio menor) por cada evento cuya onda siga expandiéndose.
// Necesita 'usuario': sin ubicación no hay contra qué medir el avance y no
// se dibuja nada. El anillo desaparece cuando el frente S supera al usuario
// por más de ANILLO_SUPERAR_KMS.
export function anillosGeoJSON(eventos, usuario, ahoraMs) {
    const features = [];
    if (!usuario) return { type: "FeatureCollection", features };

    for (const ev of eventos) {
        const radioS = radioFrenteS(ev, ahoraMs);
        if (radioS <= 0) continue;

        const distKm = distanciaKm(usuario, { lng: ev.lng, lat: ev.lat });
        if (radioS > distKm + ANILLO_SUPERAR_KMS) continue; // ya pasó de largo

        const centro = { lng: ev.lng, lat: ev.lat };
        const radioP = radioFrenteP(ev, ahoraMs);
        // El frente P siempre va delante del S (V_P > V_S), así que el borde
        // exterior es el radio mayor y el agujero interior el menor.
        const exterior = circulo(centro, Math.max(radioP, radioS));
        const interior = circulo(centro, Math.min(radioP, radioS));
        const geometry = radioS < 1
            ? { type: "Polygon", coordinates: [exterior] } // frente recién nacido: círculo pleno
            : { type: "Polygon", coordinates: [exterior, interior.reverse()] };

        features.push({
            type: "Feature",
            geometry,
            properties: { id: ev.id, demo: ev.demo === true ? 1 : 0, mag: ev.mag }
        });
    }

    return { type: "FeatureCollection", features };
}
