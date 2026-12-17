// =====================================================
// SEMÁFORO POR MAGNITUD (M2: el color significa magnitud)
// =====================================================
import { MAG_ROJO, MAG_NARANJA, UNA_HORA, UN_DIA } from "./config.js";

export function clasePorMagnitud(mag) {
    if (mag >= MAG_ROJO) return "rojo";
    if (mag >= MAG_NARANJA) return "naranja";
    return "verde";
}

// (M3) Clasifica por antigüedad: 0 = ≤1h, 1 = ≤24h, 2 = >24h.
// Función pura: solo clasificación, sin DOM ni MapLibre.
export function bucketAntiguedad(tiempoMs, ahoraMs = Date.now()) {
    const edad = ahoraMs - tiempoMs;
    if (edad <= UNA_HORA) return 0;
    if (edad <= UN_DIA) return 1;
    return 2;
}

export function riesgoReplicas(magnitud, tiempoMs, ahoraMs = Date.now()) {
    const horas = (ahoraMs - tiempoMs) / UNA_HORA;
    if (magnitud >= 6 && horas <= 72) return "alto";
    if (magnitud >= 5 && horas <= 48) return "medio";
    if (magnitud >= 6) return "medio";
    return "bajo";
}

/** Conteo por clase de magnitud; siempre devuelve las tres claves. */
export function contarPorClase(sismos) {
    const conteo = { rojo: 0, naranja: 0, verde: 0 };
    for (const sismo of Array.isArray(sismos) ? sismos : []) {
        if (sismo && sismo.clase in conteo) conteo[sismo.clase]++;
    }
    return conteo;
}
