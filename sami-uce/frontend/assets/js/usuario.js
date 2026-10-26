// =====================================================
// USUARIO: ubicación (M4)
// Interfaz pequeña (ISP): solo persistencia + permiso del navegador.
// El MARCADOR visual del usuario lo añade mapa.js — este módulo no
// conoce MapLibre ni el DOM del mapa.
// =====================================================
import { GPS_TIMEOUT_MS } from "./config.js";

const CLAVE = "sami_ubicacion";

// Lee la ubicación guardada; null si no hay datos válidos {lng, lat, fuente}.
// Una entrada con fuente "pendiente" (sin coords) no cuenta como válida.
function leerGuardada() {
    try {
        const d = JSON.parse(localStorage.getItem(CLAVE) || "null");
        if (d && typeof d.lng === "number" && typeof d.lat === "number" && d.fuente) return d;
    } catch (e) {
        console.warn("Ubicación guardada corrupta, se ignora:", e);
    }
    return null;
}

// Devuelve la ubicación del usuario:
//  1) la guardada en localStorage ({lng, lat, fuente}), si existe;
//  2) si no, navigator.geolocation (alta precisión, timeout 10 s) → la
//     guarda con fuente "gps" y la devuelve;
//  3) si el usuario deniega, falla o no hay soporte → null, dejando
//     constancia en localStorage con fuente "pendiente".
export function obtenerUbicacion() {
    const guardada = leerGuardada();
    if (guardada) return Promise.resolve(guardada);

    if (!("geolocation" in navigator)) {
        localStorage.setItem(CLAVE, JSON.stringify({ fuente: "pendiente" }));
        return Promise.resolve(null);
    }

    return new Promise(resolver => {
        navigator.geolocation.getCurrentPosition(
            pos => {
                const u = {
                    lng: pos.coords.longitude,
                    lat: pos.coords.latitude,
                    fuente: "gps"
                };
                localStorage.setItem(CLAVE, JSON.stringify(u));
                resolver(u);
            },
            err => {
                console.warn("Geolocalización no disponible:", err.message);
                localStorage.setItem(CLAVE, JSON.stringify({ fuente: "pendiente" }));
                resolver(null);
            },
            { enableHighAccuracy: true, timeout: GPS_TIMEOUT_MS }
        );
    });
}

// Guarda una ubicación elegida manualmente en el mapa.
export function fijarManual(lngLat) {
    localStorage.setItem(CLAVE, JSON.stringify({
        lng: lngLat.lng,
        lat: lngLat.lat,
        fuente: "manual"
    }));
}

export function borrarUbicacion() {
    localStorage.removeItem(CLAVE);
}

// Solo lectura (sin pedir permiso GPS): para restaurar el marcador al arrancar.
export function leerUbicacionGuardada() {
    return leerGuardada();
}
