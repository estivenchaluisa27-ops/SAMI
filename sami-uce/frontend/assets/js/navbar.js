// =====================================================
// BARRA INFERIOR COMPARTIDA Y HOJA "MÁS"
// =====================================================
// Un solo módulo para mapa-backend.html y noticias.html:
// - Marca la pestaña activa y las acciones comunes.
// - Abre/cierra la hoja "Más" con fondos, Escape y foco accesible.
// - Muestra la sesión ("Hola, nombre · rol"), el enlace administrativo
//   solo para ADMINISTRADOR y el botón Cerrar sesión.
import { limpiarSesion, rolDelToken, tokenVigente } from "./session.js";

export const PESTANAS_BARRA = Object.freeze([
    { id: "mapa", etiqueta: "Mapa" },
    { id: "orion", etiqueta: "Orión" },
    { id: "emergencias", etiqueta: "Emergencias", deshabilitada: true, nota: "Próximamente" },
    { id: "noticias", etiqueta: "Noticias" },
    { id: "mas", etiqueta: "Más" }
]);

export function resumenSesion(nombre, rol) {
    const nombreLimpio = String(nombre ?? "").trim() || "Usuario";
    const rolLimpio = String(rol ?? "").trim() || "Sin rol";
    return `Hola, ${nombreLimpio} · ${rolLimpio}`;
}

export function puedeVerAdmin(rol) {
    return rol === "ADMINISTRADOR";
}

function leerSesionLocal() {
    try {
        const almacen = globalThis.localStorage;
        if (!almacen) return null;
        const token = almacen.getItem("sami_jwt");
        const guardado = almacen.getItem("sami_usuario");
        if (!tokenVigente(token) || !guardado) return null;
        const usuario = JSON.parse(guardado);
        const rol = rolDelToken(token) || usuario?.rol || "";
        return { nombre: usuario?.nombre || "", rol };
    } catch (e) {
        return null;
    }
}

export function iniciarNavbar(opciones = {}) {
    const doc = opciones.documento || globalThis.document;
    if (!doc) return null;

    const botonMas = doc.getElementById("btn-mas");
    const hoja = doc.getElementById("hoja-mas");
    const fondo = doc.getElementById("hoja-mas-fondo");
    const botonCerrarMas = doc.getElementById("btn-cerrar-mas");

    const estado = { abierto: false };

    function abrirMas() {
        if (!hoja) return;
        estado.abierto = true;
        hoja.hidden = false;
        if (fondo) fondo.hidden = false;
        if (botonMas) botonMas.setAttribute("aria-expanded", "true");
        if (botonCerrarMas && typeof botonCerrarMas.focus === "function") botonCerrarMas.focus();
    }

    function cerrarMas() {
        if (!hoja || !estado.abierto) return;
        estado.abierto = false;
        hoja.hidden = true;
        if (fondo) fondo.hidden = true;
        if (botonMas) {
            botonMas.setAttribute("aria-expanded", "false");
            if (typeof botonMas.focus === "function") botonMas.focus();
        }
    }

    function alternarMas() {
        if (estado.abierto) cerrarMas();
        else abrirMas();
    }

    if (botonMas) botonMas.addEventListener("click", alternarMas);
    if (botonCerrarMas) botonCerrarMas.addEventListener("click", cerrarMas);
    if (fondo) fondo.addEventListener("click", cerrarMas);
    if (doc.addEventListener) {
        doc.addEventListener("keydown", evento => {
            if (evento && evento.key === "Escape" && estado.abierto) cerrarMas();
        });
    }

    // Sesión y enlace administrativo (solo ADMINISTRADOR).
    const info = doc.getElementById("user-info");
    const nombreEl = doc.getElementById("user-nombre");
    const rolEl = doc.getElementById("user-rol");
    const btnAdmin = doc.getElementById("btn-admin");
    const btnCerrarSesion = doc.getElementById("btn-cerrar-sesion");

    const sesion = leerSesionLocal();
    if (sesion) {
        if (nombreEl) nombreEl.textContent = sesion.nombre;
        if (rolEl) rolEl.textContent = sesion.rol;
        if (info) info.hidden = false;
        if (btnAdmin) {
            const admin = puedeVerAdmin(sesion.rol);
            btnAdmin.hidden = !admin;
            if (typeof btnAdmin.classList?.toggle === "function") {
                btnAdmin.classList.toggle("visible", admin);
            }
        }
    } else if (btnAdmin) {
        btnAdmin.hidden = true;
        if (typeof btnAdmin.classList?.remove === "function") btnAdmin.classList.remove("visible");
    }

    if (btnCerrarSesion) {
        btnCerrarSesion.addEventListener("click", () => {
            if (typeof opciones.alCerrarSesion === "function") opciones.alCerrarSesion();
            else limpiarSesion();
        });
    }

    return {
        abrirMas,
        cerrarMas,
        alternarMas,
        estado
    };
}
