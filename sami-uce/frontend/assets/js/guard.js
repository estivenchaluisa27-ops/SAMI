// =====================================================
// GUARD DE ADMINISTRADOR (panel administrativo)
// =====================================================
import { limpiarSesion, rolDelToken, tokenVigente } from "./session.js";

/** Devuelve el usuario guardado o null si el JSON es inválido. */
export function leerUsuario() {
    try {
        return JSON.parse(localStorage.getItem("sami_usuario") || "null");
    } catch {
        return null;
    }
}

/**
 * Exige una sesión vigente con rol ADMINISTRADOR.
 * Sin sesión: limpia y manda al login. Con rol distinto: vuelve al mapa.
 */
export function exigirAdmin() {
    const token = localStorage.getItem("sami_jwt");
    const usuario = leerUsuario();

    if (!token || !usuario || !tokenVigente(token)) {
        limpiarSesion();
        return false;
    }

    if (rolDelToken(token) !== "ADMINISTRADOR") {
        window.location.replace("mapa-backend.html");
        return false;
    }

    return true;
}
