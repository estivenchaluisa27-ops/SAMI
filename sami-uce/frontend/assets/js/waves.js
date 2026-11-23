// =====================================================
// WAVES: física de ondas sísmicas (M4)
// Módulo puro: sin DOM, sin MapLibre. Todo testeable por consola.
// USGS no expone tiempos de llegada (includearrivals no implementado
// en fdsnws), así que el frente de onda se calcula client-side:
// hora de origen + distancia HIPOCENTRAL + velocidades de corteza
// (V_P ≈ 6.5 km/s, V_S ≈ 3.5 km/s).
// La onda recorre la hipotenusa √(distEpicentral² + prof²): el frente
// superficial es √((v·t)² − prof²) y tarda prof/v s en emerger.
// Nota de honestidad (aprobada por el PO): la latencia de publicación
// de USGS es de minutos, así que una onda "en curso" es físicamente
// real solo para eventos lejanos y grandes; para sismos cercanos el
// efecto es demostrativo.
// =====================================================
import {
    V_P_KMS, V_S_KMS, MARGEN_ALERTA_KMS,
    ANILLO_SUPERAR_KMS, ALCANCE_ONDAS_KMS
} from "./config.js";
import { distanciaKm, anillo } from "./geo.js";

// Re-export: main.js y otros módulos importan distanciaKm desde aquí.
export { distanciaKm };

function profKm(evento) {
    return Math.max(0, Number(evento.profundidad) || 0);
}

// Radio SUPERFICIAL (km) del frente P en 'ahoraMs'. La onda viaja por la
// distancia hipocentral: mientras v·t < prof el frente aún no emerge (0).
export function radioFrenteP(evento, ahoraMs) {
    const recorrido = ((ahoraMs - evento.tiempo) / 1000) * V_P_KMS;
    return Math.sqrt(Math.max(0, recorrido ** 2 - profKm(evento) ** 2));
}

// Radio SUPERFICIAL (km) del frente S en 'ahoraMs'.
export function radioFrenteS(evento, ahoraMs) {
    const recorrido = ((ahoraMs - evento.tiempo) / 1000) * V_S_KMS;
    return Math.sqrt(Math.max(0, recorrido ** 2 - profKm(evento) ** 2));
}

// Estado de la onda de un evento respecto a la posición del usuario.
// pasoUsuarioS: el frente S está atravesando la posición del usuario AHORA
// (comparación hipocentral, dentro de la banda MARGEN_ALERTA_KMS).
// etaUsuarioS: segundos hasta que la onda S llegue al usuario (negativo = ya pasó).
export function estadoOnda(evento, usuario, ahoraMs) {
    const t = (ahoraMs - evento.tiempo) / 1000;
    const prof = profKm(evento);
    const distKm = usuario ? distanciaKm(usuario, { lng: evento.lng, lat: evento.lat }) : null;
    const distHipoKm = distKm !== null ? Math.hypot(distKm, prof) : null;
    const frenteHipoS = Math.max(0, t * V_S_KMS);
    const radioP = radioFrenteP(evento, ahoraMs);
    const radioS = radioFrenteS(evento, ahoraMs);
    const pasoUsuarioS = distHipoKm !== null &&
        distHipoKm > 0 &&
        frenteHipoS >= distHipoKm &&
        frenteHipoS <= distHipoKm + MARGEN_ALERTA_KMS;
    const etaUsuarioS = distHipoKm !== null ? distHipoKm / V_S_KMS - t : null;
    return { distKm, distHipoKm, frenteHipoS, radioP, radioS, pasoUsuarioS, etaUsuarioS };
}

// ¿La onda de este evento importa para este usuario AHORA? Solo entonces se
// dibuja el anillo y se avisa del paso del frente S:
//  · el sismo ya ocurrió (t > 0; con prof > 0 el frente tarda en emerger),
//  · el epicentro está en el alcance regional del usuario (ALCANCE_ONDAS_KMS),
//  · el frente S todavía no superó al usuario por más de ANILLO_SUPERAR_KMS.
// El alcance evita que microsismos a 9 000 km (olas en tránsito para el globo
// entero) pinten anillos por todo el planeta: la onda se muestra para el
// sismo que está ocurriendo en la región, que es lo que el usuario puede leer.
export function ondaRelevante(evento, usuario, ahoraMs) {
    if (!usuario) return false;
    const t = (ahoraMs - evento.tiempo) / 1000;
    if (t <= 0) return false;
    const distKm = distanciaKm(usuario, { lng: evento.lng, lat: evento.lat });
    if (distKm > ALCANCE_ONDAS_KMS) return false;
    const distHipoKm = Math.hypot(distKm, profKm(evento));
    return t * V_S_KMS <= distHipoKm + ANILLO_SUPERAR_KMS;
}

// FeatureCollection con un anillo (donut entre ambos frentes, con agujero
// interior = radio menor) por cada evento cuya onda sea relevante para el
// usuario (ver ondaRelevante). Sin ubicación no hay contra qué medir el avance
// y no se dibuja nada.
export function anillosGeoJSON(eventos, usuario, ahoraMs) {
    const features = [];
    if (!usuario) return { type: "FeatureCollection", features };

    for (const ev of eventos) {
        if (!ondaRelevante(ev, usuario, ahoraMs)) continue;

        const centro = { lng: ev.lng, lat: ev.lat };
        const radioS = radioFrenteS(ev, ahoraMs);
        const radioP = radioFrenteP(ev, ahoraMs);
        // Fase pre-emergencia: el frente P aún no rompe la superficie.
        if (radioP < 1) continue;
        // El frente P siempre va delante del S (V_P > V_S), así que el borde
        // exterior es el radio mayor y el agujero interior el menor.
        const exterior = anillo(centro, Math.max(radioP, radioS));
        if (!exterior) continue; // geometría no representable: no se dibuja
        const interior = radioS < 1
            ? null // frente S recién nacido: círculo pleno
            : anillo(centro, Math.min(radioP, radioS));
        if (radioS >= 1 && !interior) continue;
        const geometry = interior
            ? { type: "Polygon", coordinates: [exterior, interior.reverse()] }
            : { type: "Polygon", coordinates: [exterior] };

        features.push({
            type: "Feature",
            geometry,
            properties: { id: ev.id, demo: ev.demo === true ? 1 : 0, mag: ev.mag }
        });
    }

    return { type: "FeatureCollection", features };
}