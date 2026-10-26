// =====================================================
// PANELES: toast, errores, tarjeta de detalle y panel móvil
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

    const panel = document.getElementById("panel");
    const hoja = document.getElementById("detalle");
    if (esMovil()) panel.classList.remove("abierto");
    hoja.classList.add("visible");
    document.documentElement.style.setProperty("--alto-hoja", (esMovil() ? hoja.offsetHeight : 0) + "px");
}

// Oculta la tarjeta #detalle (la parte del mapa se maneja en mapa.js)
export function ocultarDetalle() {
    const hoja = document.getElementById("detalle");
    hoja.classList.remove("visible");
    document.documentElement.style.setProperty("--alto-hoja", "0px");
}

export function ocultarPanelMovil() {
    if (!esMovil()) return;
    document.getElementById("panel").classList.remove("abierto");
}

// Toggle del panel en móvil; cierra la tarjeta si el panel se abre encima
export function configurarPanelMovil(alCerrarTarjeta) {
    const panel = document.getElementById("panel");
    const hoja = document.getElementById("detalle");
    document.querySelector("#panel .cabecera").addEventListener("click", () => {
        if (!esMovil()) return;
        const abierto = panel.classList.toggle("abierto");
        document.getElementById("btn-panel").setAttribute("aria-expanded", String(abierto));
        if (abierto && hoja.classList.contains("visible")) alCerrarTarjeta();
    });
}
