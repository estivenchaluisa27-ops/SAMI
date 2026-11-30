// =====================================================
// FUENTE DE DATOS: backend primero, USGS como respaldo
// =====================================================
import { URL_API, URL_USGS } from "./config.js";
import { clasePorMagnitud } from "./semaphore.js";
import { limpiarSesion } from "./session.js";

// Devuelve { sismos: [...], fuente: "nuestro servidor (MS1)" | "USGS directo" }
export async function obtenerSismos() {
    try {
        const r = await fetch(URL_API, { cache: "no-store" });
        if (r.status === 401 || r.status === 403) {
            limpiarSesion();
            throw new Error("sesión vencida");
        }
        if (!r.ok) throw new Error("el backend respondió " + r.status);
        const d = await r.json();
        return {
            // El backend ya envía la clase calculada por magnitud (RN-08).
            // El cálculo local queda solo como respaldo si algún despliegue antiguo no la trae.
            sismos: d.sismos.map(s => ({ ...s, clase: s.clase ?? clasePorMagnitud(s.mag) })),
            fuente: "nuestro servidor (MS1)"
        };
    } catch (e) {
        if (e.message === "sesión vencida") throw e;
        console.warn("Backend no disponible, se usa USGS directo:", e.message);
    }

    const respuesta = await fetch(URL_USGS);
    if (!respuesta.ok) throw new Error("USGS respondió " + respuesta.status);
    const datos = await respuesta.json();
    return {
        sismos: datos.features
            .filter(f => f.properties.mag !== null && f.geometry && f.geometry.coordinates)
            .map(f => ({
                id: f.id,
                lat: f.geometry.coordinates[1],
                lng: f.geometry.coordinates[0],
                profundidad: f.geometry.coordinates[2],
                mag: f.properties.mag,
                lugar: f.properties.place || "Ubicación no disponible",
                tiempo: f.properties.time,
                clase: clasePorMagnitud(f.properties.mag)
            })),
        fuente: "USGS directo"
    };
}
