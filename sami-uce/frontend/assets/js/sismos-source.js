// =====================================================
// FUENTE DE DATOS: backend primero, USGS como respaldo
// =====================================================
import { URL_API, URL_USGS } from "./config.js";
import { filtrarPorAmbito, leerAmbito } from "./ambito.js";
import { clasePorMagnitud } from "./semaphore.js";
import { manejarNoAutorizado } from "./session.js";

// Devuelve { sismos: [...], fuente: "nuestro servidor (MS1)" | "USGS directo", ambito }
export async function obtenerSismos(opciones = {}) {
    const ambito = opciones.ambito === "mundo" || opciones.ambito === "ecuador"
        ? opciones.ambito
        : leerAmbito();
    const limite = Number(opciones.limite);

    try {
        const url = new URL(URL_API);
        url.searchParams.set("ambito", ambito);
        if (Number.isInteger(limite) && limite > 0) {
            url.searchParams.set("limite", String(limite));
        }

        const r = await fetch(url.toString(), { cache: "no-store" });
        if (r.status === 401) {
            manejarNoAutorizado(r);
            throw new Error("sesión vencida");
        }
        if (r.status === 403) {
            throw new Error("acceso denegado");
        }
        if (!r.ok) throw new Error("el backend respondió " + r.status);
        const d = await r.json();
        const sismos = d.sismos.map(s => ({ ...s, clase: s.clase ?? clasePorMagnitud(s.mag) }));
        return {
            // El backend ya filtra por ámbito; el filtro local cubre despliegues
            // antiguos que todavía ignoran el parámetro.
            sismos: filtrarPorAmbito(sismos, ambito),
            fuente: "nuestro servidor (MS1)",
            ambito
        };
    } catch (e) {
        if (e.message === "sesión vencida") throw e;
        console.warn("Backend no disponible, se usa USGS directo:", e.message);
    }

    const respuesta = await fetch(URL_USGS);
    if (!respuesta.ok) throw new Error("USGS respondió " + respuesta.status);
    const datos = await respuesta.json();
    const sismos = datos.features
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
        }));
    return {
        sismos: filtrarPorAmbito(sismos, ambito),
        fuente: "USGS directo",
        ambito
    };
}
