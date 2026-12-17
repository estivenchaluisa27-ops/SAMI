// =====================================================
// ORION: chat del asistente (datos en vivo + IA con respaldo)
// =====================================================
// El servidor no guarda conversaciones: el navegador conserva como máximo
// MAX_TURNOS mensajes y los reenvía como contexto. La clave del proveedor de
// IA vive solo en sami-orion; aquí nunca se maneja.
import { URL_API_ORION } from "./config.js";
import { leerAmbito } from "./ambito.js";
import { manejarNoAutorizado } from "./session.js";

export const MAX_MENSAJE = 500;
export const MAX_TURNOS = 6;
export const SUGERENCIAS = [
    "Último sismo en Ecuador",
    "Tres últimos sismos en Ecuador",
    "Sismo más fuerte de hoy en el mundo"
];

export const AVISO_ORION =
    "SAMI no emite avisos oficiales. La autoridad en Ecuador es el IGEPN. " +
    "En una emergencia llama al 911.";
export const AYUDA_ORION =
    "No escribas datos personales ni tu ubicación. ORION explica, no predice ni reemplaza un aviso oficial.";
export const SALUDO_ORION =
    "Hola, soy ORION. Puedo consultar los sismos de la última semana en Ecuador y en el mundo. " +
    "Elige una sugerencia o escribe tu pregunta.";
export const ERROR_CONEXION =
    "No pude conectar con ORION. Revisa que el servicio esté encendido e inténtalo de nuevo.";
export const ERROR_RESPUESTA =
    "ORION no devolvió una respuesta válida. Inténtalo de nuevo en unos segundos.";

function limpiarUrl(base) {
    return String(base || "").replace(/\/+$/, "");
}

export function urlChat() {
    return limpiarUrl(URL_API_ORION) + "/api/orion/chat";
}

export function urlEstado() {
    return limpiarUrl(URL_API_ORION) + "/api/orion/estado";
}

/** Valida el texto antes de enviarlo (1–500 caracteres). */
export function validarMensaje(texto) {
    const limpio = String(texto ?? "").trim();
    if (!limpio) {
        return { ok: false, error: "Escribe una pregunta antes de enviar." };
    }
    if (limpio.length > MAX_MENSAJE) {
        return { ok: false, error: `La pregunta no puede superar ${MAX_MENSAJE} caracteres.` };
    }
    return { ok: true, texto: limpio };
}

/** Convierte el historial local en turnos válidos, acotado a MAX_TURNOS. */
export function recortarHistorial(historial) {
    if (!Array.isArray(historial)) return [];
    return historial
        .filter(t => t && (t.rol === "usuario" || t.rol === "asistente"))
        .map(t => ({
            rol: t.rol,
            contenido: String(t.contenido ?? "").trim().slice(0, MAX_MENSAJE)
        }))
        .filter(t => t.contenido.length > 0)
        .slice(-MAX_TURNOS);
}

/**
 * Cuerpo exacto de POST /api/orion/chat. El mensaje actual no va dentro del
 * historial: el servidor lo recibe aparte y añade el contexto sísmico.
 */
export function construirPeticion({ mensaje, historial = [], ambito = leerAmbito() }) {
    return {
        mensaje: String(mensaje ?? "").trim(),
        historial: recortarHistorial(historial),
        ambito: ambito === "mundo" ? "mundo" : "ecuador"
    };
}

/** Normaliza la respuesta del servidor y rechaza respuestas vacías. */
export function normalizarRespuesta(datos) {
    const respuesta = typeof datos?.respuesta === "string" ? datos.respuesta.trim() : "";
    if (!respuesta) {
        return { ok: false, error: ERROR_RESPUESTA };
    }
    const fuentes = Array.isArray(datos.fuentes)
        ? datos.fuentes.filter(f => typeof f === "string" && f.trim()).map(f => f.trim())
        : ["USGS"];
    return {
        ok: true,
        respuesta,
        modo: datos.modo === "ia" ? "ia" : "datos",
        fuentes: fuentes.length ? fuentes : ["USGS"],
        aviso: typeof datos.aviso === "string" && datos.aviso.trim() ? datos.aviso.trim() : AVISO_ORION
    };
}

export function textoModo(modo) {
    return modo === "ia" ? "IA" : "Datos en vivo";
}

/** El hash #orion es la única señal de navegación que abre el chat. */
export function esHashOrion(hash) {
    return String(hash ?? "") === "#orion";
}

// =====================================================
// RENDER (funciones con `doc` inyectable para las pruebas)
// =====================================================
export function crearBurbuja(doc, turno) {
    const burbuja = doc.createElement("div");
    burbuja.className = "orion-burbuja orion-burbuja--" + (turno.rol === "usuario" ? "usuario" : "asistente");
    burbuja.textContent = turno.contenido;
    return burbuja;
}

export function pintarBurbuja(contenedor, turno, doc = globalThis.document) {
    const burbuja = crearBurbuja(doc, turno);
    contenedor.appendChild(burbuja);
    return burbuja;
}

/** Fuentes y aviso bajo cada respuesta (nunca dentro de la burbuja). */
export function pintarFuentes(contenedor, datos, doc = globalThis.document) {
    const fuentes = doc.createElement("div");
    fuentes.className = "orion-fuentes";
    fuentes.textContent = "Fuente: " + datos.fuentes.join(", ") + ". Dato preliminar.";
    contenedor.appendChild(fuentes);

    const aviso = doc.createElement("div");
    aviso.className = "orion-fuentes";
    aviso.textContent = datos.aviso;
    contenedor.appendChild(aviso);
    return fuentes;
}

export function pintarError(contenedor, texto, alReintentar, doc = globalThis.document) {
    contenedor.textContent = "";
    contenedor.hidden = false;
    const mensaje = doc.createElement("span");
    mensaje.textContent = texto;
    contenedor.appendChild(mensaje);

    if (typeof alReintentar === "function") {
        const boton = doc.createElement("button");
        boton.type = "button";
        boton.textContent = "Reintentar";
        boton.addEventListener("click", alReintentar);
        contenedor.appendChild(boton);
    }
    return contenedor;
}

export function pintarEscribiendo(elemento, visible) {
    if (!elemento) return;
    elemento.hidden = !visible;
}

// =====================================================
// CABLEADO DEL PANEL
// =====================================================
export function iniciarOrion(opciones = {}) {
    const doc = opciones.documento || globalThis.document;
    const panel = doc.getElementById("orion");
    if (!panel) return null;

    const ventana = opciones.ventana || globalThis.window || globalThis;
    const botonAbrir = doc.getElementById("btn-orion");
    const botonCerrar = doc.getElementById("orion-cerrar");
    const mensajes = doc.getElementById("orion-mensajes");
    const escribiendo = doc.getElementById("orion-escribiendo");
    const errorEl = doc.getElementById("orion-error");
    const formulario = doc.getElementById("orion-form");
    const entrada = doc.getElementById("orion-entrada");
    const enviarBtn = doc.getElementById("orion-enviar");
    const modoEl = doc.getElementById("orion-modo");

    const estado = {
        abierto: false,
        enviando: false,
        historial: [],
        ultimaPregunta: null
    };

    const fetchFn = opciones.fetch || globalThis.fetch;
    const timeoutMs = Number(opciones.timeoutMs) > 0 ? Number(opciones.timeoutMs) : 25000;

    function hashActual() {
        const hash = ventana?.location?.hash;
        return typeof hash === "string" ? hash : "";
    }

    function quitarHashSinRecargar() {
        const loc = ventana?.location;
        if (!loc || !esHashOrion(loc.hash)) return;
        const ruta = String(loc.pathname || "") + String(loc.search || "");
        const historial = ventana?.history;
        if (historial && typeof historial.replaceState === "function") {
            try {
                historial.replaceState(null, "", ruta);
                return;
            } catch (e) {
                // En entornos sin History API se usa el fallback de abajo.
            }
        }
        try {
            loc.hash = "";
        } catch (e) {
            // El hash no es mutable en algunos documentos de prueba.
        }
    }

    function pintarModo(modo) {
        if (modoEl) modoEl.textContent = textoModo(modo);
    }

    function abrir() {
        if (estado.abierto) {
            if (entrada && typeof entrada.focus === "function") entrada.focus();
            return;
        }
        estado.abierto = true;
        panel.hidden = false;
        if (botonAbrir) botonAbrir.setAttribute("aria-expanded", "true");
        if (!mensajes.childNodes || mensajes.childNodes.length === 0) {
            pintarBurbuja(mensajes, { rol: "asistente", contenido: SALUDO_ORION }, doc);
        }
        if (entrada && typeof entrada.focus === "function") entrada.focus();
    }

    function cerrar() {
        if (!estado.abierto) return;
        estado.abierto = false;
        panel.hidden = true;
        if (botonAbrir) {
            botonAbrir.setAttribute("aria-expanded", "false");
            if (typeof botonAbrir.focus === "function") botonAbrir.focus();
        }
        quitarHashSinRecargar();
    }

    function alternar() {
        if (estado.abierto) cerrar();
        else abrir();
    }

    function sincronizarConHash() {
        if (esHashOrion(hashActual())) {
            abrir();
        } else if (estado.abierto) {
            cerrar();
        }
    }

    function limpiarError() {
        if (!errorEl) return;
        errorEl.hidden = true;
        errorEl.textContent = "";
    }

    function mostrarError(texto, reintentar) {
        if (!errorEl) return;
        pintarError(errorEl, texto, reintentar, doc);
    }

    function bloquear(bloqueado) {
        estado.enviando = bloqueado;
        if (entrada) entrada.disabled = bloqueado;
        if (enviarBtn) enviarBtn.disabled = bloqueado;
        pintarEscribiendo(escribiendo, bloqueado);
    }

    async function enviar(texto) {
        if (estado.enviando) return;
        const validacion = validarMensaje(texto);
        if (!validacion.ok) {
            mostrarError(validacion.error, null);
            return;
        }

        limpiarError();
        const peticion = construirPeticion({
            mensaje: validacion.texto,
            historial: estado.historial,
            ambito: leerAmbito()
        });

        const anterior = estado.historial.slice();
        estado.ultimaPregunta = peticion.mensaje;
        pintarBurbuja(mensajes, { rol: "usuario", contenido: peticion.mensaje }, doc);
        if (entrada) entrada.value = "";
        bloquear(true);

        const control = typeof AbortController === "function" ? new AbortController() : null;
        const temporizador = control ? setTimeout(() => control.abort(), timeoutMs) : null;

        try {
            const respuesta = await fetchFn(urlChat(), {
                method: "POST",
                headers: { "Content-Type": "application/json" },
                body: JSON.stringify(peticion),
                signal: control ? control.signal : undefined
            });
            if (respuesta.status === 401) {
                manejarNoAutorizado(respuesta);
                throw new Error("Sesión expirada o inválida");
            }
            const datos = await respuesta.json().catch(() => ({}));
            if (!respuesta.ok) {
                const detalle = typeof datos?.message === "string" ? datos.message : "";
                throw new Error(detalle || `ORION respondió ${respuesta.status}`);
            }

            const normal = normalizarRespuesta(datos);
            if (!normal.ok) throw new Error(normal.error);

            pintarBurbuja(mensajes, { rol: "asistente", contenido: normal.respuesta }, doc);
            pintarFuentes(mensajes, normal, doc);
            pintarModo(normal.modo);

            estado.historial = recortarHistorial([
                ...anterior,
                { rol: "usuario", contenido: peticion.mensaje },
                { rol: "asistente", contenido: normal.respuesta }
            ]);
        } catch (e) {
            const textoError = e && e.name === "AbortError"
                ? "ORION tardó demasiado en responder. Inténtalo de nuevo."
                : ERROR_CONEXION;
            mostrarError(textoError, () => enviar(estado.ultimaPregunta));
        } finally {
            if (temporizador) clearTimeout(temporizador);
            bloquear(false);
            if (entrada && typeof entrada.focus === "function") entrada.focus();
        }
    }

    if (botonAbrir) botonAbrir.addEventListener("click", alternar);
    if (botonCerrar) botonCerrar.addEventListener("click", cerrar);

    if (formulario) {
        formulario.addEventListener("submit", evento => {
            if (evento && typeof evento.preventDefault === "function") evento.preventDefault();
            enviar(entrada ? entrada.value : "");
        });
    }

    for (const boton of doc.querySelectorAll("#orion-sugerencias [data-sugerencia]")) {
        boton.addEventListener("click", () => enviar(boton.dataset.sugerencia || boton.textContent));
    }

    doc.addEventListener("keydown", evento => {
        if (evento && evento.key === "Escape" && estado.abierto) cerrar();
    });

    if (ventana && typeof ventana.addEventListener === "function") {
        ventana.addEventListener("hashchange", sincronizarConHash);
    }
    if (esHashOrion(hashActual())) abrir();

    return {
        abrir,
        cerrar,
        alternar,
        enviar,
        estado,
        urlChat,
        panel
    };
}
