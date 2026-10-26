// =====================================================
// PANELES: toast, errores, tarjeta de detalle y botón flotante
// =====================================================
import { riesgoReplicas } from "./semaphore.js";

const esMovil = () => window.matchMedia("(max-width: 700px), (max-height: 520px)").matches;

export function mostrarError(msg) {
    const el = document.getElementById("error-js");
    el.textContent = msg;
    el.style.display = "block";
}

export function toast(msg) {
    const t = document.getElementById("toast");
    t.textContent = msg;
    t.style.display = "block";
    clearTimeout(toast._t);
    toast._t = setTimeout(() => { t.style.display = "none"; }, 3500);
}

export function textoHace(tiempoMs) {
    const min = Math.floor((Date.now() - tiempoMs) / 60000);
    if (min < 1) return "menos de 1 min";
    if (min < 60) return min + " min";
    const horas = Math.floor(min / 60);
    if (horas < 24) return horas + " h " + (min % 60) + " min";
    const dias = Math.floor(horas / 24);
    return dias + (dias === 1 ? " día" : " días");
}

export function formatoHora(tiempoMs) {
    return new Date(tiempoMs).toLocaleString("es-EC", {
        timeZone: "America/Guayaquil",
        day: "2-digit", month: "short", hour: "2-digit", minute: "2-digit"
    });
}

// =====================================================
// PANEL COLAPSABLE (botón flotante abajo-derecha)
// =====================================================
function panelExpandido() {
    return document.getElementById("esquina").classList.contains("expandido");
}

export function expandirPanel(expandido) {
    document.getElementById("esquina").classList.toggle("expandido", expandido);
    document.getElementById("btn-flotante").setAttribute("aria-expanded", String(expandido));
}

// mapa.js lo invoca al abrir la tarjeta en móvil: colapsa el panel
export function ocultarPanelMovil() {
    if (!esMovil()) return;
    expandirPanel(false);
}

export function configurarPanelFlotante() {
    // En móvil el panel arranca colapsado (solo botón flotante)
    if (esMovil()) expandirPanel(false);
    document.getElementById("btn-flotante").addEventListener("click", () => {
        expandirPanel(!panelExpandido());
    });
}

// Rellena la tarjeta #detalle y la muestra (parte DOM de "seleccionar")
export function mostrarDetalle(s) {
    document.getElementById("d-mag").textContent = Number(s.mag).toFixed(1);
    document.getElementById("d-lugar").textContent = s.lugar;
    document.getElementById("d-prof").textContent = Number(s.profundidad).toFixed(1) + " km";
    document.getElementById("d-hora").textContent = formatoHora(s.tiempo);
    document.getElementById("d-hace").textContent = textoHace(s.tiempo);

    const riesgo = riesgoReplicas(s.mag, s.tiempo);
    const elRiesgo = document.getElementById("d-riesgo");
    elRiesgo.textContent = riesgo.charAt(0).toUpperCase() + riesgo.slice(1);
    elRiesgo.className = "riesgo " + riesgo;

    document.getElementById("detalle").classList.add("visible");
}

// Oculta la tarjeta #detalle (la parte del mapa se maneja en mapa.js)
export function ocultarDetalle() {
    document.getElementById("detalle").classList.remove("visible");
}

// =====================================================
// M4: CONTROLES DE UBICACIÓN Y MODO DEMO (dentro de #panel)
// main.js aporta las acciones (orquestación); aquí solo DOM + toasts.
// =====================================================
export function configurarControlesUbicacion(acciones) {
    const btnUbicacion = document.getElementById("btn-mi-ubicacion");
    const btnFijar = document.getElementById("btn-fijar-clic");
    const btnDemo = document.getElementById("btn-probar-alerta");

    btnUbicacion.addEventListener("click", async () => {
        btnUbicacion.disabled = true;
        const u = await acciones.onUsarMiUbicacion();
        btnUbicacion.disabled = false;
        if (!u) {
            toast("Permiso denegado. Activa 'Fijar con clic' y toca el mapa.");
        }
    });

    btnFijar.addEventListener("click", () => {
        const activo = acciones.onFijarClic();
        btnFijar.setAttribute("aria-pressed", String(activo));
    });

    btnDemo.addEventListener("click", () => acciones.onProbarAlerta());
}

// Refleja el estado del modo "fijar con clic" en su botón (mapa.js desactiva
// el modo por su cuenta tras el clic; main.js lo comunica por aquí).
export function setBotonFijarClic(activo) {
    document.getElementById("btn-fijar-clic").setAttribute("aria-pressed", String(activo));
}
