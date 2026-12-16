// =====================================================
// ROTACIÓN AUTOMÁTICA DEL GLOBO (lógica pura, sin DOM)
// =====================================================
// La rotación corre a grados por segundo constantes, no por fotograma:
// el bucle del mapa solo aporta el tiempo transcurrido. Arrastrar, tocar,
// hacer zoom, mover la cámara o elegir Ecuador la detienen de forma
// permanente hasta recargar o volver a elegir Mundo.
import { VELOCIDAD_GIRO, ZOOM_PARAR_GIRO } from "./config.js";

export const EVENTO_ROTACION = Object.freeze({
    ELEGIR_MUNDO: "elegir-mundo",
    ELEGIR_ECUADOR: "elegir-ecuador",
    INTERACCION: "interaccion",
    MOVER_CAMARA: "mover-camara",
    RECARGAR: "recargar"
});

/**
 * Devuelve si la rotación queda activa tras un evento.
 * Solo elegir Mundo (o recargar la página) la reanuda; cualquier interacción,
 * movimiento de cámara o elegir Ecuador la detiene de forma permanente.
 */
export function decidirRotacion(activa, evento) {
    if (evento === EVENTO_ROTACION.ELEGIR_MUNDO || evento === EVENTO_ROTACION.RECARGAR) {
        return true;
    }
    if (evento === EVENTO_ROTACION.ELEGIR_ECUADOR
        || evento === EVENTO_ROTACION.INTERACCION
        || evento === EVENTO_ROTACION.MOVER_CAMARA) {
        return false;
    }
    return Boolean(activa);
}

/**
 * Decide si toca rotar en este fotograma: rotación activa, zoom menor que 4
 * y sin preferencia de movimiento reducido.
 */
export function debeRotar({ activa = false, zoom = 0, reducido = false } = {}) {
    return Boolean(activa)
        && !reducido
        && Number.isFinite(zoom)
        && zoom < ZOOM_PARAR_GIRO;
}

/**
 * Siguiente longitud tras deltaSegundos a velocidad grados/segundo.
 * Independiente de FPS porque solo depende del tiempo transcurrido.
 * Mantiene la longitud en el rango [-180, 180).
 */
export function siguienteLongitud(longitud, deltaSegundos, velocidad = VELOCIDAD_GIRO) {
    const base = Number.isFinite(longitud) ? longitud : 0;
    const segundos = Number.isFinite(deltaSegundos) && deltaSegundos > 0 ? deltaSegundos : 0;
    const grados = (Number.isFinite(velocidad) ? velocidad : VELOCIDAD_GIRO) * segundos;
    return ((((base - grados + 180) % 360) + 360) % 360) - 180;
}
