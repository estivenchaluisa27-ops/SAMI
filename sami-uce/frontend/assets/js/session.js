// =====================================================
// SESIÓN (JWT): vigencia local y limpieza (RN-18 / HU-10)
// =====================================================

// El token emitido por sami-usuarios incluye `exp` (epoch segundos).
// Si no trae `exp` se acepta: el rechazo definitivo lo hace el filtro JWT.
export function tokenVigente(token) {
    if (!token) return false;
    try {
        const parte = token.split(".")[1];
        if (!parte) return false;
        const base64 = parte.replace(/-/g, "+").replace(/_/g, "/");
        const relleno = "=".repeat((4 - (base64.length % 4)) % 4);
        const claims = JSON.parse(atob(base64 + relleno));
        return !claims.exp || Date.now() < claims.exp * 1000;
    } catch (e) {
        return false;
    }
}

export function limpiarSesion() {
    localStorage.removeItem("sami_jwt");
    localStorage.removeItem("sami_usuario");
    if (!window.location.pathname.endsWith("auth.html")) {
        window.location.href = "auth.html";
    }
}
