// =====================================================
// SESIÓN (JWT): vigencia local y limpieza (RN-18 / HU-10)
// =====================================================

// El token emitido por sami-usuarios incluye `exp` (epoch segundos).
// Si no trae `exp` se acepta: el rechazo definitivo lo hace el filtro JWT.
function leerClaims(token) {
    if (!token) return null;
    try {
        const parte = token.split(".")[1];
        if (!parte) return null;
        const base64 = parte.replace(/-/g, "+").replace(/_/g, "/");
        const relleno = "=".repeat((4 - (base64.length % 4)) % 4);
        return JSON.parse(atob(base64 + relleno));
    } catch (e) {
        return null;
    }
}

export function tokenVigente(token) {
    const claims = leerClaims(token);
    return !!claims && (!claims.exp || Date.now() < claims.exp * 1000);
}

/** Rol firmado dentro del JWT (no el rol editable de localStorage). */
export function rolDelToken(token) {
    const claims = leerClaims(token);
    return claims && typeof claims.rol === "string" ? claims.rol : null;
}

export const MENSAJE_SESION_EXPIRADA = "Tu sesión expiró. Inicia sesión de nuevo.";
export const CLAVE_AVISO_SESION = "sami_aviso_sesion";

/**
 * Limpia la sesión local y vuelve al login. Si se indica un mensaje, la página
 * de login lo muestra una sola vez (por ejemplo, cuando la API responde 401).
 */
export function limpiarSesion(mensaje) {
    localStorage.removeItem("sami_jwt");
    localStorage.removeItem("sami_usuario");
    try {
        if (mensaje) {
            sessionStorage.setItem(CLAVE_AVISO_SESION, mensaje);
        } else {
            sessionStorage.removeItem(CLAVE_AVISO_SESION);
        }
    } catch (e) {
        // sessionStorage no disponible: el login simplemente no muestra el aviso.
    }
    if (!window.location.pathname.endsWith("auth.html")) {
        window.location.href = "auth.html";
    }
}

/**
 * Centraliza el tratamiento de un 401: cualquier endpoint que lo reciba debe
 * cerrar la sesión y volver al login con el aviso de sesión expirada.
 */
export function manejarNoAutorizado(respuesta, mensaje = MENSAJE_SESION_EXPIRADA) {
    if (!respuesta || respuesta.status !== 401) return false;
    limpiarSesion(mensaje);
    return true;
}
