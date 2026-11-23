// =====================================================
// ALCANCE: intensidad sísmica y zonas de alcance (M5)
// Módulo puro: sin DOM, sin MapLibre. Todo testeable por consola.
// Modelo: Allen, Wald & Worden (2012), J. Seismology 16:409-433
// (IPE de USGS ShakeMap, versión hipocentral AllenEtAl2012Rhypo,
// coeficientes verificados contra la implementación de OpenQuake).
// MMI(M,R) = c0 + c1·M + c2·ln(√(R²+r_m²)) + [R>50: c4·ln(R/50)]
// con r_m = m1 + m2·e^(M−5) y R = distancia hipocentral en km.
// Los radios isosistas se obtienen invirtiendo la ecuación (bisección,
// monótona decreciente en R) y pasando de hipocentral a epicentral:
// R_epi = √(R_hipo² − prof²).
// =====================================================
import {
    COEF_ALLEN2012, MAG_MAX_ALLEN, MAG_MIN_MODELO, MAG_MIN_ANILLOS, UMBRALES_MMI,
    RECIENTE_ALCANCE_MS, TOL_INVERSION_KM, R_HIPO_MAX_KM, ALCANCE_ONDAS_KMS
} from "./config.js";
import { distanciaKm, anillo } from "./geo.js";

const ROMANOS = { 7: "VII", 6: "VI", 5: "V", 4: "IV", 2: "II" };

// Intensidad MMI estimada a distancia hipocentral rHipoKm (km).
// M > MAG_MAX_ALLEN se satura (tope del rango calibrado del modelo);
// M < 5 se extrapola hacia abajo: la intensidad cae y las zonas se encogen.
export function intensidadMMI(mag, rHipoKm) {
    const C = COEF_ALLEN2012;
    const mEff = Math.min(Number(mag), MAG_MAX_ALLEN);
    const r = Math.max(0.001, Number(rHipoKm) || 0);
    const rM = C.m1 + C.m2 * Math.exp(mEff - 5);
    let mmi = C.c0 + C.c1 * mEff + C.c2 * Math.log(Math.sqrt(r * r + rM * rM));
    if (r > 50) mmi += C.c4 * Math.log(r / 50); // atenuación anelástica lejana
    return mmi;
}

// Radio (hipocentral y epicentral, km) donde la intensidad cae al umbral MMI.
// null si la zona no alcanza la superficie (sismo profundo: la intensidad
// en el hipocentro ya es menor que el umbral) o si queda fuera de la cota.
export function radioParaMMI(mag, mmi, prof) {
    const h = Math.max(0, Number(prof) || 0);
    const rMin = Math.max(h, 0.001);
    if (intensidadMMI(mag, rMin) < mmi) return null;
    if (intensidadMMI(mag, R_HIPO_MAX_KM) >= mmi) return null;

    // Bisección: MMI decrece monónicamente con R (c2 < 0).
    let lo = rMin, hi = R_HIPO_MAX_KM;
    while (hi - lo > TOL_INVERSION_KM) {
        const medio = (lo + hi) / 2;
        if (intensidadMMI(mag, medio) >= mmi) lo = medio;
        else hi = medio;
    }
    const radioHipoKm = (lo + hi) / 2;
    return { radioHipoKm, radioEpiKm: Math.sqrt(Math.max(0, radioHipoKm ** 2 - h ** 2)) };
}

// Zonas de alcance de un evento: [{mmi, etiqueta, radioEpiKm, radioHipoKm}]
// ordenadas de mayor a menor intensidad (radios ascendentes). Las zonas que
// no alcanzan la superficie o miden < 0.5 km se descartan. Bajo M5 (fuera del
// rango calibrado del IPE) no se publican zonas: la extrapolación sobreestima.
export function radiosDeAlcance(evento) {
    if (Number(evento.mag) < MAG_MIN_MODELO) return [];
    const zonas = [];
    for (const mmi of UMBRALES_MMI) {
        const r = radioParaMMI(evento.mag, mmi, evento.profundidad);
        if (r && r.radioEpiKm >= 0.5) {
            zonas.push({ mmi, etiqueta: ROMANOS[mmi], radioEpiKm: r.radioEpiKm, radioHipoKm: r.radioHipoKm });
        }
    }
    return zonas;
}

// Intensidad MMI estimada en la posición del usuario (null sin ubicación).
export function mmiEnUsuario(evento, usuario) {
    if (!usuario) return null;
    const distKm = distanciaKm(usuario, { lng: evento.lng, lat: evento.lat });
    const prof = Math.max(0, Number(evento.profundidad) || 0);
    return intensidadMMI(evento.mag, Math.hypot(distKm, prof));
}

// ¿Se dibujan las zonas de este evento? Solo sismos "ocurriendo ahora":
// recientes (≤ RECIENTE_ALCANCE_MS), regionales (≤ ALCANCE_ONDAS_KMS) y
// con magnitud suficiente. El demo está exento de recencia: su tiempo de
// origen se retrocalcula y puede quedar a más de 1 h en escenarios lejanos.
export function alcanceRelevante(evento, usuario, ahoraMs) {
    if (!usuario) return false;
    if (Number(evento.mag) < MAG_MIN_ANILLOS) return false;
    if (evento.demo !== true && ahoraMs - evento.tiempo > RECIENTE_ALCANCE_MS) return false;
    return distanciaKm(usuario, { lng: evento.lng, lat: evento.lat }) <= ALCANCE_ONDAS_KMS;
}

// FeatureCollection de zonas de intensidad: disco interior (mayor MMI) y
// donuts entre radios sucesivos (agujero = zona interior, winding invertido
// como en waves.js). Properties numéricas: {id, demo: 1|0, mmi}.
export function anillosAlcanceGeoJSON(eventos, usuario, ahoraMs) {
    const features = [];
    if (!usuario) return { type: "FeatureCollection", features };

    for (const ev of eventos) {
        if (!alcanceRelevante(ev, usuario, ahoraMs)) continue;
        const zonas = radiosDeAlcance(ev);
        if (zonas.length === 0) continue;

        const centro = { lng: ev.lng, lat: ev.lat };
        const delEvento = [];
        let representable = true;
        for (let i = 0; i < zonas.length; i++) {
            const exterior = anillo(centro, zonas[i].radioEpiKm);
            if (!exterior) { representable = false; break; }
            const interior = i > 0 ? anillo(centro, zonas[i - 1].radioEpiKm) : null;
            if (i > 0 && !interior) { representable = false; break; }
            const geometry = interior
                ? { type: "Polygon", coordinates: [exterior, interior.reverse()] }
                : { type: "Polygon", coordinates: [exterior] };
            delEvento.push({
                type: "Feature",
                geometry,
                properties: { id: ev.id, demo: ev.demo === true ? 1 : 0, mmi: zonas[i].mmi }
            });
        }
        // Si alguna zona no es representable (polo/antimeridiano) se omite el
        // evento completo: medias zonas dibujadas darían una lectura falsa.
        if (representable) features.push(...delEvento);
    }

    return { type: "FeatureCollection", features };
}