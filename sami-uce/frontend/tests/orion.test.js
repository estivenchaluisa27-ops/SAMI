import test from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import { fileURLToPath } from "node:url";
import { dirname, join } from "node:path";

import {
    AVISO_ORION,
    ERROR_CONEXION,
    ERROR_RESPUESTA,
    MAX_MENSAJE,
    MAX_TURNOS,
    SUGERENCIAS,
    construirPeticion,
    esHashOrion,
    iniciarOrion,
    normalizarRespuesta,
    recortarHistorial,
    textoModo,
    urlChat,
    urlEstado,
    validarMensaje
} from "../assets/js/orion.js";

const raiz = join(dirname(fileURLToPath(import.meta.url)), "..");

class ElementoFalso {
    constructor(tag) {
        this.tagName = tag;
        this.children = [];
        this.attrs = {};
        this.eventos = {};
        this.dataset = {};
        this.hidden = false;
        this.disabled = false;
        this.value = "";
        this.className = "";
        this.enfocado = false;
        this._texto = "";
    }

    get textContent() {
        if (this.children.length === 0) return this._texto;
        return this.children.map(hijo => hijo.textContent).join("");
    }

    set textContent(valor) {
        this._texto = String(valor ?? "");
        this.children = [];
    }

    get childNodes() {
        return this.children;
    }

    appendChild(hijo) {
        this.children.push(hijo);
        return hijo;
    }

    setAttribute(nombre, valor) {
        this.attrs[nombre] = String(valor);
    }

    getAttribute(nombre) {
        return this.attrs[nombre] ?? null;
    }

    addEventListener(tipo, fn) {
        (this.eventos[tipo] ??= []).push(fn);
    }

    focus() {
        this.enfocado = true;
    }

    disparar(tipo, evento = {}) {
        for (const fn of this.eventos[tipo] || []) {
            fn({ preventDefault() {}, ...evento });
        }
    }
}

function crearDocumento() {
    const doc = {
        ids: new Map(),
        selectores: new Map(),
        keydown: [],
        createElement: tag => new ElementoFalso(tag),
        getElementById(id) {
            return this.ids.get(id) ?? null;
        },
        querySelectorAll(selector) {
            return this.selectores.get(selector) ?? [];
        },
        addEventListener(tipo, fn) {
            if (tipo === "keydown") this.keydown.push(fn);
        },
        presionarEscape() {
            for (const fn of this.keydown) fn({ key: "Escape" });
        }
    };

    const panel = new ElementoFalso("aside");
    panel.hidden = true;
    doc.ids.set("orion", panel);

    for (const id of ["btn-orion", "orion-cerrar", "orion-mensajes", "orion-escribiendo",
        "orion-error", "orion-form", "orion-entrada", "orion-enviar", "orion-modo"]) {
        doc.ids.set(id, new ElementoFalso("div"));
    }
    doc.getElementById("orion-error").hidden = true;

    const sugerencias = SUGERENCIAS.map(texto => {
        const boton = new ElementoFalso("button");
        boton.dataset.sugerencia = texto;
        boton.textContent = texto;
        return boton;
    });
    doc.selectores.set("#orion-sugerencias [data-sugerencia]", sugerencias);

    return doc;
}

function respuestaOk(datos) {
    return { ok: true, status: 200, json: async () => datos };
}

function respuestaError(status, message) {
    return { ok: false, status, json: async () => ({ message }) };
}

function crearVentana(hash = "") {
    const eventos = {};
    const ventana = {
        location: { hash, pathname: "/mapa-backend.html", search: "" },
        history: {
            llamadas: [],
            replaceState(_estado, _titulo, url) {
                this.llamadas.push(String(url));
                const texto = String(url);
                const corte = texto.indexOf("#");
                ventana.location.hash = corte >= 0 ? texto.slice(corte) : "";
            }
        },
        addEventListener(tipo, fn) {
            (eventos[tipo] ??= []).push(fn);
        },
        cambiarHash(nuevo) {
            ventana.location.hash = nuevo;
            for (const fn of eventos.hashchange || []) fn({ type: "hashchange" });
        }
    };
    return ventana;
}

test("urlChat y urlEstado no duplican la barra final", () => {
    assert.equal(urlChat(), "http://127.0.0.1:8085/api/orion/chat");
    assert.equal(urlEstado(), "http://127.0.0.1:8085/api/orion/estado");
});

test("valida el mensaje antes de enviarlo (1–500 caracteres)", () => {
    assert.equal(MAX_MENSAJE, 500);
    assert.equal(validarMensaje("  hola  ").texto, "hola");
    assert.equal(validarMensaje("   ").ok, false);
    assert.equal(validarMensaje("x".repeat(501)).ok, false);
    assert.equal(validarMensaje("x".repeat(500)).ok, true);
});

test("el historial se acota a 6 turnos y descarta roles desconocidos", () => {
    assert.equal(MAX_TURNOS, 6);

    const turnos = Array.from({ length: 10 }, (_, i) => ({
        rol: i % 2 === 0 ? "usuario" : "asistente",
        contenido: " turno " + i + " "
    }));
    turnos.push({ rol: "sistema", contenido: "no permitido" });
    turnos.push({ rol: "usuario", contenido: "   " });

    const recortado = recortarHistorial(turnos);

    assert.equal(recortado.length, 6);
    assert.equal(recortado.at(-1).contenido, "turno 9");
    assert.ok(recortado.every(t => t.rol === "usuario" || t.rol === "asistente"));
    assert.deepEqual(recortarHistorial(null), []);
});

test("la petición lleva el mensaje aparte, historial acotado y ámbito", () => {
    const peticion = construirPeticion({
        mensaje: "  ¿Qué sismos hubo?  ",
        historial: [{ rol: "usuario", contenido: "Hola" }],
        ambito: "mundo"
    });

    assert.equal(peticion.mensaje, "¿Qué sismos hubo?");
    assert.equal(peticion.ambito, "mundo");
    assert.equal(peticion.historial.length, 1);
    assert.equal(construirPeticion({ mensaje: "x", ambito: "otro" }).ambito, "ecuador");
});

test("normaliza la respuesta y rechaza respuestas vacías", () => {
    const valida = normalizarRespuesta({
        respuesta: "  Hay 3 sismos.  ",
        modo: "ia",
        fuentes: ["USGS", " "],
        aviso: "Dato preliminar."
    });

    assert.equal(valida.ok, true);
    assert.equal(valida.respuesta, "Hay 3 sismos.");
    assert.equal(valida.modo, "ia");
    assert.deepEqual(valida.fuentes, ["USGS"]);
    assert.equal(valida.aviso, "Dato preliminar.");

    const vacia = normalizarRespuesta({ respuesta: "   " });
    assert.equal(vacia.ok, false);
    assert.equal(vacia.error, ERROR_RESPUESTA);

    const sinFuentes = normalizarRespuesta({ respuesta: "ok" });
    assert.deepEqual(sinFuentes.fuentes, ["USGS"]);
    assert.equal(sinFuentes.aviso, AVISO_ORION);
    assert.equal(textoModo("ia"), "IA");
    assert.equal(textoModo("datos"), "Datos en vivo");
});

test("abrir muestra el saludo, enfoca la entrada y cerrar con Escape devuelve el foco", () => {
    const doc = crearDocumento();
    const api = iniciarOrion({ documento: doc, fetch: async () => respuestaOk({}) });

    api.abrir();

    const panel = doc.getElementById("orion");
    const mensajes = doc.getElementById("orion-mensajes");
    assert.equal(panel.hidden, false);
    assert.equal(doc.getElementById("btn-orion").attrs["aria-expanded"], "true");
    assert.equal(mensajes.children.length, 1);
    assert.match(mensajes.children[0].textContent, /Hola, soy ORION/);
    assert.equal(doc.getElementById("orion-entrada").enfocado, true);

    doc.presionarEscape();

    assert.equal(panel.hidden, true);
    assert.equal(doc.getElementById("btn-orion").attrs["aria-expanded"], "false");
    assert.equal(doc.getElementById("btn-orion").enfocado, true);
});

test("enviar pinta burbujas, fuentes y aviso, y conserva el historial", async () => {
    const doc = crearDocumento();
    const llamadas = [];
    let modo = "datos";

    const fetchFalso = async (url, opciones) => {
        llamadas.push({ url: String(url), opciones });
        return respuestaOk({
            respuesta: "El último sismo fue M6.4 en Muisne.",
            modo,
            fuentes: ["USGS"],
            aviso: AVISO_ORION
        });
    };

    const api = iniciarOrion({ documento: doc, fetch: fetchFalso });
    api.abrir();

    await api.enviar("  Último sismo en Ecuador  ");
    modo = "ia";
    await api.enviar("¿Por qué tiembla?");

    assert.equal(llamadas.length, 2);
    assert.equal(llamadas[0].url, "http://127.0.0.1:8085/api/orion/chat");
    assert.equal(llamadas[0].opciones.method, "POST");
    assert.equal(llamadas[0].opciones.headers["Content-Type"], "application/json");

    const cuerpo = JSON.parse(llamadas[0].opciones.body);
    assert.equal(cuerpo.mensaje, "Último sismo en Ecuador");
    assert.equal(cuerpo.ambito, "mundo");
    assert.deepEqual(cuerpo.historial, []);

    const segundo = JSON.parse(llamadas[1].opciones.body);
    assert.equal(segundo.historial.length, 2);
    assert.equal(segundo.historial[0].rol, "usuario");
    assert.equal(segundo.historial[1].rol, "asistente");

    const mensajes = doc.getElementById("orion-mensajes");
    // saludo + 2 turnos de usuario + 2 respuestas + 4 bloques de fuente/aviso
    assert.equal(mensajes.children.length, 9);
    assert.equal(doc.getElementById("orion-modo").textContent, "IA");
    assert.equal(api.estado.historial.length, 4);
    assert.equal(doc.getElementById("orion-escribiendo").hidden, true);
    assert.equal(doc.getElementById("orion-entrada").disabled, false);
});

test("un fallo de red muestra un error amable y el botón Reintentar funciona", async () => {
    const doc = crearDocumento();
    let intentos = 0;

    const fetchFalso = async () => {
        intentos++;
        if (intentos === 1) throw new Error("sin conexión");
        return respuestaOk({
            respuesta: "Datos recuperados.",
            modo: "datos",
            fuentes: ["USGS"],
            aviso: AVISO_ORION
        });
    };

    const api = iniciarOrion({ documento: doc, fetch: fetchFalso });
    api.abrir();
    await api.enviar("último sismo en Ecuador");

    const errorEl = doc.getElementById("orion-error");
    assert.equal(errorEl.hidden, false);
    assert.match(errorEl.textContent, new RegExp(ERROR_CONEXION.slice(0, 25)));
    assert.equal(api.estado.historial.length, 0);

    const boton = errorEl.children.find(hijo => hijo.tagName === "button");
    assert.ok(boton, "el error debe ofrecer Reintentar");
    boton.disparar("click");
    await new Promise(resolver => setImmediate(resolver));

    assert.equal(intentos, 2);
    assert.equal(errorEl.hidden, true);
    assert.match(doc.getElementById("orion-mensajes").textContent, /Datos recuperados/);
    assert.equal(api.estado.historial.length, 2);
});

test("un 429 del servidor también se muestra con reintento", async () => {
    const doc = crearDocumento();
    const api = iniciarOrion({
        documento: doc,
        fetch: async () => respuestaError(429, "Demasiadas solicitudes.")
    });

    api.abrir();
    await api.enviar("hola");

    const errorEl = doc.getElementById("orion-error");
    assert.equal(errorEl.hidden, false);
    assert.ok(errorEl.children.some(hijo => hijo.textContent === "Reintentar"));
});

test("el formulario envía con Enter y respeta el límite de la entrada", async () => {
    const doc = crearDocumento();
    const llamadas = [];
    const api = iniciarOrion({
        documento: doc,
        fetch: async (url, opciones) => {
            llamadas.push(JSON.parse(opciones.body));
            return respuestaOk({ respuesta: "ok", modo: "datos", fuentes: ["USGS"] });
        }
    });

    api.abrir();
    doc.getElementById("orion-entrada").value = "Tres últimos sismos en Ecuador";
    doc.getElementById("orion-form").disparar("submit");
    await new Promise(resolver => setImmediate(resolver));

    assert.equal(llamadas.length, 1);
    assert.equal(llamadas[0].mensaje, "Tres últimos sismos en Ecuador");
    assert.equal(doc.getElementById("orion-entrada").value, "");

    await api.enviar("   ");
    assert.equal(llamadas.length, 1);
    assert.equal(doc.getElementById("orion-error").hidden, false);
});

test("las sugerencias envían su pregunta y el historial no crece sin límite", async () => {
    const doc = crearDocumento();
    let llamadas = 0;

    const api = iniciarOrion({
        documento: doc,
        fetch: async () => {
            llamadas++;
            return respuestaOk({
                respuesta: "respuesta " + llamadas,
                modo: "datos",
                fuentes: ["USGS"]
            });
        }
    });

    api.abrir();
    for (let i = 0; i < 5; i++) {
        await api.enviar("pregunta " + i);
    }

    assert.equal(api.estado.historial.length, MAX_TURNOS);
    assert.equal(api.estado.historial.at(-1).rol, "asistente");

    const sugerencia = doc.querySelectorAll("#orion-sugerencias [data-sugerencia]")[0];
    sugerencia.disparar("click");
    await new Promise(resolver => setImmediate(resolver));

    assert.equal(llamadas, 6);
    assert.match(doc.getElementById("orion-mensajes").textContent, /respuesta 6/);
});

test("el chat usa textContent y nunca innerHTML", () => {
    const fuente = readFileSync(join(raiz, "assets/js/orion.js"), "utf8");

    assert.doesNotMatch(fuente, /innerHTML/);
    assert.doesNotMatch(fuente, /insertAdjacentHTML/);
    assert.doesNotMatch(fuente, /document\.write/);
});

test("el panel del mapa incluye ayuda, aria-live y las tres sugerencias", () => {
    const html = readFileSync(join(raiz, "mapa-backend.html"), "utf8");

    assert.match(html, /id="orion"[^>]*hidden/);
    assert.match(html, /aria-live="polite"/);
    assert.match(html, /No escribas datos personales/);
    assert.match(html, /Último sismo en Ecuador/);
    assert.match(html, /Tres últimos sismos en Ecuador/);
    assert.match(html, /Sismo más fuerte de hoy en el mundo/);
    assert.match(html, /911/);
    assert.match(html, /IGEPN/);
});

test("#orion abre al cargar y en hashchange; cerrar quita el hash sin recargar", () => {
    assert.equal(esHashOrion("#orion"), true);
    assert.equal(esHashOrion("#otro"), false);
    assert.equal(esHashOrion(""), false);

    const doc = crearDocumento();
    const ventana = crearVentana("#orion");
    const api = iniciarOrion({ documento: doc, ventana, fetch: async () => respuestaOk({}) });

    const panel = doc.getElementById("orion");
    assert.equal(api.estado.abierto, true);
    assert.equal(panel.hidden, false);
    assert.equal(doc.getElementById("orion-entrada").enfocado, true);

    doc.presionarEscape();

    assert.equal(api.estado.abierto, false);
    assert.equal(panel.hidden, true);
    assert.equal(ventana.location.hash, "");
    assert.equal(ventana.history.llamadas.at(-1), "/mapa-backend.html");
    assert.equal(doc.getElementById("btn-orion").enfocado, true);

    const doc2 = crearDocumento();
    const ventana2 = crearVentana("");
    const api2 = iniciarOrion({ documento: doc2, ventana: ventana2, fetch: async () => respuestaOk({}) });
    assert.equal(api2.estado.abierto, false);

    ventana2.cambiarHash("#orion");
    assert.equal(api2.estado.abierto, true);
    assert.equal(doc2.getElementById("orion").hidden, false);
    assert.equal(doc2.getElementById("orion-entrada").enfocado, true);

    ventana2.cambiarHash("");
    assert.equal(api2.estado.abierto, false);
    assert.equal(doc2.getElementById("orion").hidden, true);
});

test("el botón Orión del mapa alterna el panel sin navegar a otra página", () => {
    const doc = crearDocumento();
    const ventana = crearVentana("");
    const api = iniciarOrion({ documento: doc, ventana, fetch: async () => respuestaOk({}) });
    const boton = doc.getElementById("btn-orion");
    const panel = doc.getElementById("orion");

    boton.disparar("click");
    assert.equal(api.estado.abierto, true);
    assert.equal(panel.hidden, false);
    assert.equal(boton.getAttribute("aria-expanded"), "true");
    assert.equal(doc.getElementById("orion-entrada").enfocado, true);

    boton.disparar("click");
    assert.equal(api.estado.abierto, false);
    assert.equal(panel.hidden, true);
    assert.equal(boton.getAttribute("aria-expanded"), "false");
    assert.equal(ventana.history.llamadas.length, 0);
});

test("el botón cerrar de ORION quita el hash sin recargar y devuelve el foco", () => {
    const doc = crearDocumento();
    const ventana = crearVentana("#orion");
    const api = iniciarOrion({ documento: doc, ventana, fetch: async () => respuestaOk({}) });

    doc.getElementById("orion-cerrar").disparar("click");

    assert.equal(api.estado.abierto, false);
    assert.equal(doc.getElementById("orion").hidden, true);
    assert.equal(ventana.location.hash, "");
    assert.equal(ventana.history.llamadas.at(-1), "/mapa-backend.html");
    assert.equal(doc.getElementById("btn-orion").enfocado, true);
});

test("la entrada declara maxlength 500 y no envía mensajes que superen el límite", async () => {
    const html = readFileSync(join(raiz, "mapa-backend.html"), "utf8");
    assert.match(html, /id="orion-entrada"[^>]*maxlength="500"/);

    const doc = crearDocumento();
    const ventana = crearVentana("");
    let llamadas = 0;
    const api = iniciarOrion({
        documento: doc,
        ventana,
        fetch: async () => {
            llamadas++;
            return respuestaOk({ respuesta: "no debería llamarse" });
        }
    });

    api.abrir();
    await api.enviar("x".repeat(500 + 1));

    assert.equal(llamadas, 0);
    assert.equal(doc.getElementById("orion-error").hidden, false);
    assert.match(doc.getElementById("orion-error").textContent, /500/);
});

test("el panel ORION es fijo, accesible y adaptable a escritorio y móvil", () => {
    const html = readFileSync(join(raiz, "mapa-backend.html"), "utf8");
    const panel = html.match(/\.orion\s*\{[\s\S]*?\}/)[0];
    const chips = html.match(/\.orion-sugerencias\s*\{[\s\S]*?\}/)[0];
    const mensajes = html.match(/\.orion-mensajes\s*\{[\s\S]*?\}/)[0];
    const movil = html.match(/@media \(max-width: 700px\), \(max-height: 520px\)\s*\{[\s\S]*?\.orion\s*\{[\s\S]*?\}/)[0];

    assert.match(panel, /position:\s*fixed/);
    assert.match(panel, /width:\s*min\(420px,\s*calc\(100vw - 24px\)\)/);
    assert.match(panel, /bottom:\s*calc\(var\(--barra-elevacion\)/);
    assert.match(panel, /z-index:\s*var\(--z-chat\)/);
    assert.match(panel, /border-radius:\s*18px/);
    assert.match(panel, /box-shadow:/);
    assert.match(mensajes, /overflow-y:\s*auto/);
    assert.match(chips, /flex-wrap:\s*nowrap/);
    assert.match(chips, /overflow-x:\s*auto/);
    assert.match(movil, /top:\s*auto/);
    assert.match(movil, /height:\s*72vh/);
    assert.match(movil, /max-height:\s*72vh/);
    assert.match(movil, /var\(--barra-alto\)/);
    assert.match(html, /\.orion-cerrar:focus-visible/);
    assert.match(html, /\.orion-sugerencias button:focus-visible/);
    assert.match(html, /\.orion-form button:focus-visible/);
});
