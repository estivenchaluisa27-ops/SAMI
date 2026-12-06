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

export function limpiarSesion() {
    localStorage.removeItem("sami_jwt");
    localStorage.removeItem("sami_usuario");
    if (!window.location.pathname.endsWith("auth.html")) {
        window.location.href = "auth.html";
    }
}
