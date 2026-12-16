// =====================================================
// ÁMBITO GEOGRÁFICO: Ecuador / Mundo
// =====================================================
// Misma heurística que el dominio de sami-sismos:
//   1) el lugar menciona Ecuador o Galápagos;
//   2) si termina en un país vecino (Colombia, Perú), no es de Ecuador;
//   3) la coordenada cae en la caja continental o en la de Galápagos.
// Se usa también con el respaldo directo a USGS, que no conoce `ambito`.
import {
    AMBITO_POR_DEFECTO,
    CAJA_ECUADOR,
    CAJA_GALAPAGOS,
    CLAVE_AMBITO
} from "./config.js";

export function esAmbito(valor) {
    return valor === "ecuador" || valor === "mundo";
}

/** Lee el ámbito persistido; cualquier valor inválido cae al valor por defecto. */
export function leerAmbito() {
    try {
        const valor = globalThis.localStorage?.getItem(CLAVE_AMBITO);
        return esAmbito(valor) ? valor : AMBITO_POR_DEFECTO;
    } catch {
        return AMBITO_POR_DEFECTO;
    }
}

export function guardarAmbito(valor) {
    const limpio = esAmbito(valor) ? valor : AMBITO_POR_DEFECTO;
    try {
        globalThis.localStorage?.setItem(CLAVE_AMBITO, limpio);
    } catch {
        // Almacenamiento no disponible (modo privado): se mantiene en memoria.
    }
    return limpio;
}

export function etiquetaAmbito(ambito) {
    return ambito === "mundo" ? "Mundo" : "Ecuador";
}

function normalizar(texto) {
    return String(texto || "")
        .normalize("NFD")
        .replace(/[\u0300-\u036f]/g, "")
        .toLowerCase();
}

function enCaja(lat, lng, caja) {
    return lat >= caja.sur && lat <= caja.norte
        && lng >= caja.oeste && lng <= caja.este;
}

/** Misma regla que AmbitoGeografico.esDeEcuador del backend. */
export function esSismoDeEcuador(sismo) {
    if (!sismo) return false;
    const lugar = normalizar(sismo.lugar);

    if (lugar.includes("ecuador") || lugar.includes("galapagos")) return true;

    const ultimo = lugar.split(",").pop().trim();
    if (ultimo.endsWith("colombia") || ultimo.endsWith("peru")) return false;

    const lat = Number(sismo.lat);
    const lng = Number(sismo.lng);
    if (!Number.isFinite(lat) || !Number.isFinite(lng)) return false;

    return enCaja(lat, lng, CAJA_ECUADOR) || enCaja(lat, lng, CAJA_GALAPAGOS);
}

export function filtrarPorAmbito(sismos, ambito = leerAmbito()) {
    const lista = Array.isArray(sismos) ? sismos : [];
    return ambito === "mundo" ? lista.slice() : lista.filter(esSismoDeEcuador);
}

/** Conteo por clase de magnitud; siempre devuelve las tres claves. */
export function contarPorClase(sismos) {
    const conteo = { rojo: 0, naranja: 0, verde: 0 };
    for (const sismo of Array.isArray(sismos) ? sismos : []) {
        if (sismo && sismo.clase in conteo) conteo[sismo.clase]++;
    }
    return conteo;
}
