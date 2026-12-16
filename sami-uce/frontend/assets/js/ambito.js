// =====================================================
// ÁMBITO GEOGRÁFICO: Ecuador / Mundo (estado de interfaz)
// =====================================================
// El frontend ya no decide si un sismo es de Ecuador: solo persiste la
// selección y la envía al backend. La única fuente de verdad del filtro es
// AmbitoGeografico + TerritorioEcuador (polígono) en sami-sismos, compartida
// por el mapa y por Noticias a través de sismos-source.js.
import {
    AMBITO_POR_DEFECTO,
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

/** Conteo por clase de magnitud; siempre devuelve las tres claves. */
export function contarPorClase(sismos) {
    const conteo = { rojo: 0, naranja: 0, verde: 0 };
    for (const sismo of Array.isArray(sismos) ? sismos : []) {
        if (sismo && sismo.clase in conteo) conteo[sismo.clase]++;
    }
    return conteo;
}
