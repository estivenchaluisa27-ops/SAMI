// =====================================================
// SEMÁFORO POR MAGNITUD (M2: el color significa magnitud)
// =====================================================
import { MAG_ROJO, MAG_NARANJA, UNA_HORA } from "./config.js";

export function clasePorMagnitud(mag) {
    if (mag >= MAG_ROJO) return "rojo";
    if (mag >= MAG_NARANJA) return "naranja";
    return "verde";
}

export function riesgoReplicas(magnitud, tiempoMs) {
    const horas = (Date.now() - tiempoMs) / UNA_HORA;
    if (magnitud >= 6 && horas <= 72) return "alto";
    if (magnitud >= 5 && horas <= 48) return "medio";
    if (magnitud >= 6) return "medio";
    return "bajo";
}
