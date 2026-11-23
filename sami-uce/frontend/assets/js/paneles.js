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

// Rellena la tarjeta #detalle y la muestra (parte DOM de "seleccionar").
// extra (M5): textos ya formateados por main.js + ETA inicial de la onda S.
export function mostrarDetalle(s, extra = {}) {
    document.getElementById("d-mag").textContent = Number(s.mag).toFixed(1);
    document.getElementById("d-lugar").textContent = s.lugar;
    document.getElementById("d-prof").textContent = Number(s.profundidad).toFixed(1) + " km";
    document.getElementById("d-hora").textContent = formatoHora(s.tiempo);
    document.getElementById("d-hace").textContent = textoHace(s.tiempo);

    const riesgo = riesgoReplicas(s.mag, s.tiempo);
    const elRiesgo = document.getElementById("d-riesgo");
    elRiesgo.textContent = riesgo.charAt(0).toUpperCase() + riesgo.slice(1);
    elRiesgo.className = "riesgo " + riesgo;

    document.getElementById("d-alcance").textContent = extra.alcanceTexto || "—";
    document.getElementById("d-mmi-usuario").textContent = extra.mmiTexto || "—";
    actualizarEtaDetalle(extra.etaSeg);

    document.getElementById("detalle").classList.add("visible");
}

// (M5) Cuenta regresiva de la onda S hacia el usuario (tick de 1 s).
// seg > 0 → aún no llega; seg ≤ 0 → ya pasó; null → sin ubicación.
export function actualizarEtaDetalle(seg) {
    const el = document.getElementById("d-eta");
    if (seg == null) { el.textContent = "—"; return; }
    el.textContent = seg > 0 ? "Llega en " + Math.ceil(seg) + " s" : "Ya pasó";
}

// Oculta la tarjeta #detalle (la parte del mapa se maneja en mapa.js)
export function ocultarDetalle() {
    document.getElementById("detalle").classList.remove("visible");
}

// (M5) Leyenda de intensidad MMI: visible solo cuando hay zonas dibujadas
export function setLeyendaVisible(visible) {
    document.getElementById("leyenda-mmi").classList.toggle("visible", !!visible);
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

// =====================================================
// M5: SIMULADOR DE ESCENARIOS (dentro de #panel)
// main.js aporta la lógica; aquí solo DOM + formato.
// =====================================================
export function configurarSimulador(acciones) {
    const mag = document.getElementById("sim-mag");
    const magNum = document.getElementById("sim-mag-num");
    const prof = document.getElementById("sim-prof");
    const profNum = document.getElementById("sim-prof-num");
    const modo = document.getElementById("sim-modo");
    const btnFijarEpi = document.getElementById("btn-fijar-epicentro");

    // Deslizador ↔ campo numérico sincronizados (con clamp al rango)
    function sincronizar(rango, numero, decimales) {
        rango.addEventListener("input", () => { numero.value = Number(rango.value).toFixed(decimales); });
        numero.addEventListener("change", () => {
            const v = Math.min(Number(numero.max), Math.max(Number(numero.min), Number(numero.value) || Number(numero.min)));
            numero.value = v.toFixed(decimales);
            rango.value = String(v);
        });
    }
    sincronizar(mag, magNum, 1);
    sincronizar(prof, profNum, 0);

    modo.addEventListener("change", () => {
        btnFijarEpi.hidden = modo.value !== "clic";
    });

    btnFijarEpi.addEventListener("click", () => {
        const activo = acciones.onFijarEpicentro();
        btnFijarEpi.setAttribute("aria-pressed", String(activo));
    });

    document.getElementById("btn-simular").addEventListener("click", () => {
        acciones.onSimular({ mag: Number(magNum.value), prof: Number(profNum.value), modo: modo.value });
    });
    document.getElementById("btn-detener-sim").addEventListener("click", () => acciones.onDetener());
}

export function setBotonFijarEpicentro(activo) {
    document.getElementById("btn-fijar-epicentro").setAttribute("aria-pressed", String(activo));
}

export function setSimActivo(activo) {
    document.getElementById("btn-detener-sim").hidden = !activo;
}

// datos: {mag, prof, saturado, zonas:[{etiqueta, radioEpiKm}], mmiTexto, etaSeg}
export function mostrarResultadosSim(datos) {
    const cont = document.getElementById("sim-resultados");
    cont.textContent = "";

    const titulo = document.createElement("strong");
    titulo.textContent = "SIMULACIÓN M" + datos.mag.toFixed(1) + " a " + Math.round(datos.prof) + " km";
    cont.appendChild(titulo);

    if (datos.zonas.length > 0) {
        const tabla = document.createElement("table");
        const cab = tabla.createTHead().insertRow();
        for (const t of ["Intensidad", "Radio (km)"]) {
            const th = document.createElement("th");
            th.textContent = t;
            cab.appendChild(th);
        }
        const cuerpo = tabla.createTBody();
        for (const z of datos.zonas) {
            const fila = cuerpo.insertRow();
            fila.insertCell().textContent = z.etiqueta;
            fila.insertCell().textContent = String(Math.round(z.radioEpiKm));
        }
        cont.appendChild(tabla);
    } else {
        const p = document.createElement("p");
        p.textContent = "Sin zonas de intensidad estimadas (M < 5.0 o sismo muy profundo).";
        cont.appendChild(p);
    }

    const mmi = document.createElement("p");
    mmi.textContent = "En tu ubicación: " + datos.mmiTexto;
    cont.appendChild(mmi);

    const eta = document.createElement("p");
    eta.id = "sim-eta";
    cont.appendChild(eta);
    actualizarEtaSim(datos.etaSeg);

    if (datos.saturado) {
        const nota = document.createElement("p");
        nota.className = "sim-nota";
        nota.textContent = "Magnitud saturada a 7.9 (tope del rango calibrado del modelo).";
        cont.appendChild(nota);
    }
}

export function actualizarEtaSim(seg) {
    const el = document.getElementById("sim-eta");
    if (!el) return;
    el.textContent = "Onda S: " + (seg == null ? "—" : seg > 0 ? "llega en " + Math.ceil(seg) + " s" : "ya pasó");
}

export function limpiarResultadosSim() {
    document.getElementById("sim-resultados").textContent = "";
}
