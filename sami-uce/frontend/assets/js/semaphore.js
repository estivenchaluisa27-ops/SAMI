// =====================================================
// SEMÁFORO POR RECENCIA (M0: sin cambios semánticos)
// =====================================================
import { UNA_HORA, UN_DIA } from "./config.js";

export function clasificar(tiempoMs) {
    const edad = Date.now() - tiempoMs;
    if (edad <= UNA_HORA) return "rojo";
    if (edad <= UN_DIA) return "naranja";
    return "verde";
}

export function riesgoReplicas(magnitud, tiempoMs) {
    const horas = (Date.now() - tiempoMs) / UNA_HORA;
    if (magnitud >= 6 && horas <= 72) return "alto";
    if (magnitud >= 5 && horas <= 48) return "medio";
    if (magnitud >= 6) return "medio";
    return "bajo";
}
