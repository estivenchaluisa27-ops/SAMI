// =====================================================
// ORION: chat del asistente (datos en vivo + IA con respaldo)
// =====================================================
// El servidor no guarda conversaciones: el navegador conserva como máximo
// MAX_TURNOS mensajes por pestaña (sessionStorage) y los reenvía como contexto.
// La clave del proveedor de IA vive solo en sami-orion; aquí nunca se maneja.
// Esta pantalla (orion.html) no conoce el mapa ni el ámbito de Noticias.
import { URL_API_ORION } from "./config.js";
import { manejarNoAutorizado } from "./session.js";

export const MAX_MENSAJE = 500;
export const MAX_TURNOS = 6;
export const CLAVE_CONVERSACION = "sami.orion.conversacion";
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
 * ORION no lee el ámbito de Noticias: usa Mundo por defecto y el backend
 * detecta en la pregunta si se habla de Ecuador o del mundo.
 */
export function construirPeticion({ mensaje, historial = [], ambito = "mundo" }) {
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

// =====================================================
// CONVERSACIÓN EN sessionStorage (por pestaña, nunca en el servidor)
// =====================================================
function normalizarTurnoGuardado(turno) {
    if (!turno || (turno.rol !== "usuario" && turno.rol !== "asistente")) return null;
    const contenido = String(turno.contenido ?? "").trim().slice(0, MAX_MENSAJE);
    if (!contenido) return null;
    const limpio = { rol: turno.rol, contenido };
    if (turno.rol === "asistente") {
        const fuentes = Array.isArray(turno.fuentes)
            ? turno.fuentes.filter(f => typeof f === "string" && f.trim()).map(f => f.trim())
            : [];
        if (fuentes.length) limpio.fuentes = fuentes;
        if (typeof turno.aviso === "string" && turno.aviso.trim()) limpio.aviso = turno.aviso.trim();
        if (turno.modo === "ia" || turno.modo === "datos") limpio.modo = turno.modo;
    }
    return limpio;
}

/** Lee las últimas conversaciones guardadas en la pestaña (máximo MAX_TURNOS). */
export function leerConversacion(almacen = globalThis.sessionStorage) {
    try {
        const bruto = almacen?.getItem?.(CLAVE_CONVERSACION);
        if (!bruto) return [];
        const lista = JSON.parse(bruto);
        if (!Array.isArray(lista)) return [];
        return lista.map(normalizarTurnoGuardado).filter(Boolean).slice(-MAX_TURNOS);
    } catch (e) {
        return [];
    }
}

/** Guarda la conversación acotada a MAX_TURNOS; si el almacenamiento falla, sigue en memoria. */
export function guardarConversacion(turnos, almacen = globalThis.sessionStorage) {
    const limpios = (Array.isArray(turnos) ? turnos : [])
        .map(normalizarTurnoGuardado)
        .filter(Boolean)
        .slice(-MAX_TURNOS);
    try {
        almacen?.setItem?.(CLAVE_CONVERSACION, JSON.stringify(limpios));
    } catch (e) {
        // sessionStorage no disponible: la conversación vive solo en esta carga.
    }
    return limpios;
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
// PANTALLA ORION (orion.html)
// =====================================================
export function iniciarChatOrion(opciones = {}) {
    const doc = opciones.documento || globalThis.document;
    const mensajes = doc.getElementById("orion-mensajes");
    const formulario = doc.getElementById("orion-form");
    if (!mensajes || !formulario) return null;

    const escribiendo = doc.getElementById("orion-escribiendo");
    const errorEl = doc.getElementById("orion-error");
    const entrada = doc.getElementById("orion-entrada");
    const enviarBtn = doc.getElementById("orion-enviar");
    const modoEl = doc.getElementById("orion-modo");
    const almacen = opciones.almacen ?? globalThis.sessionStorage ?? null;

    const estado = {
        enviando: false,
        historial: [],
        ultimaPregunta: null,
        conversacion: []
    };

    const fetchFn = opciones.fetch || globalThis.fetch;
    const timeoutMs = Number(opciones.timeoutMs) > 0 ? Number(opciones.timeoutMs) : 25000;

    function pintarModo(modo) {
        if (modoEl) modoEl.textContent = textoModo(modo);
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

    function desplazarAlFinal() {
        try {
            if (typeof mensajes.scrollTo === "function") {
                mensajes.scrollTo({ top: mensajes.scrollHeight || 0, behavior: "auto" });
            } else if (typeof mensajes.scrollHeight === "number") {
                mensajes.scrollTop = mensajes.scrollHeight;
            }
        } catch (e) {
            // El scroll es solo estético.
        }
    }

    function enfocarEntrada() {
        if (entrada && typeof entrada.focus === "function") entrada.focus();
    }

    function restaurarConversacion() {
        const previa = leerConversacion(almacen);
        if (previa.length === 0) {
            pintarBurbuja(mensajes, { rol: "asistente", contenido: SALUDO_ORION }, doc);
            return;
        }
        for (const turno of previa) {
            pintarBurbuja(mensajes, turno, doc);
            if (turno.rol === "asistente") {
                pintarFuentes(mensajes, {
                    fuentes: turno.fuentes && turno.fuentes.length ? turno.fuentes : ["USGS"],
                    aviso: turno.aviso || AVISO_ORION
                }, doc);
            }
        }
        estado.conversacion = previa;
        estado.historial = recortarHistorial(previa);
        const ultimoModo = [...previa].reverse().find(t => t.rol === "asistente" && t.modo);
        if (ultimoModo) pintarModo(ultimoModo.modo);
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
            ambito: opciones.ambito
        });

        const anterior = estado.historial.slice();
        estado.ultimaPregunta = peticion.mensaje;
        pintarBurbuja(mensajes, { rol: "usuario", contenido: peticion.mensaje }, doc);
        desplazarAlFinal();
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
            desplazarAlFinal();

            estado.historial = recortarHistorial([
                ...anterior,
                { rol: "usuario", contenido: peticion.mensaje },
                { rol: "asistente", contenido: normal.respuesta }
            ]);
            estado.conversacion = guardarConversacion([
                ...estado.conversacion,
                { rol: "usuario", contenido: peticion.mensaje },
                {
                    rol: "asistente",
                    contenido: normal.respuesta,
                    fuentes: normal.fuentes,
                    aviso: normal.aviso,
                    modo: normal.modo
                }
            ], almacen);
        } catch (e) {
            const textoError = e && e.name === "AbortError"
                ? "ORION tardó demasiado en responder. Inténtalo de nuevo."
                : ERROR_CONEXION;
            mostrarError(textoError, () => enviar(estado.ultimaPregunta));
        } finally {
            if (temporizador) clearTimeout(temporizador);
            bloquear(false);
            enfocarEntrada();
        }
    }

    restaurarConversacion();
    desplazarAlFinal();

    formulario.addEventListener("submit", evento => {
        if (evento && typeof evento.preventDefault === "function") evento.preventDefault();
        enviar(entrada ? entrada.value : "");
    });

    for (const boton of doc.querySelectorAll("#orion-sugerencias [data-sugerencia]")) {
        boton.addEventListener("click", () => enviar(boton.dataset.sugerencia || boton.textContent));
    }

    // Al abrir la pantalla el foco va directo al campo de texto. Escape no hace nada especial.
    enfocarEntrada();

    return {
        enviar,
        estado,
        urlChat,
        enfocar: enfocarEntrada
    };
}
