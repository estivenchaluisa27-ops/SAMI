// =====================================================
// FUENTE DE DATOS: backend primero (filtra por ámbito), USGS de respaldo
// =====================================================
import { URL_API, URL_USGS, AMBITO_POR_DEFECTO } from "./config.js";
import { clasePorMagnitud } from "./semaphore.js";
import { manejarNoAutorizado } from "./session.js";

// Devuelve { sismos: [...], fuente: "nuestro servidor (MS1)" | "USGS directo", ambito }.
// La lista del backend se devuelve tal cual: el frontend no vuelve a decidir
// qué sismo pertenece a Ecuador (una sola fuente de verdad, mapa y Noticias).
// Sin ámbito explícito se consulta Mundo; este módulo no lee estado de ámbito.
export async function obtenerSismos(opciones = {}) {
    const ambito = opciones.ambito === "ecuador" || opciones.ambito === "mundo"
        ? opciones.ambito
        : AMBITO_POR_DEFECTO;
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
            sismos,
            fuente: "nuestro servidor (MS1)",
            ambito
        };
    } catch (e) {
        if (e.message === "sesión vencida") throw e;
        console.warn("Backend no disponible:", e.message);
        // El respaldo directo a USGS no conoce el ámbito Ecuador y el frontend
        // no debe decidirlo por su cuenta: en Ecuador el backend es obligatorio.
        if (ambito === "ecuador") {
            throw new Error(
                "No se pudo consultar el ámbito Ecuador en el servidor: " + e.message,
                { cause: e }
            );
        }
    }

    // Respaldo solo para Mundo: USGS entrega todos los eventos de la semana.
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
        sismos,
        fuente: "USGS directo",
        ambito
    };
}
