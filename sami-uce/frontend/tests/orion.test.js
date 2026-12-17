import test from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import { fileURLToPath } from "node:url";
import { dirname, join } from "node:path";

import {
    AVISO_ORION,
    CLAVE_CONVERSACION,
    ERROR_CONEXION,
    ERROR_RESPUESTA,
    MAX_MENSAJE,
    MAX_TURNOS,
    SUGERENCIAS,
    construirPeticion,
    guardarConversacion,
    iniciarChatOrion,
    leerConversacion,
    normalizarRespuesta,
    recortarHistorial,
    textoModo,
    urlChat,
    urlEstado,
    validarMensaje
} from "../assets/js/orion-chat.js";

const raiz = join(dirname(fileURLToPath(import.meta.url)), "..");
const leer = archivo => readFileSync(join(raiz, archivo), "utf8");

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
        eventosDoc: {},
        createElement: tag => new ElementoFalso(tag),
        getElementById(id) {
            return this.ids.get(id) ?? null;
        },
        querySelectorAll(selector) {
            return this.selectores.get(selector) ?? [];
        },
        addEventListener(tipo, fn) {
            (this.eventosDoc[tipo] ??= []).push(fn);
        }
    };

    for (const id of ["orion", "orion-mensajes", "orion-escribiendo", "orion-error",
        "orion-form", "orion-entrada", "orion-enviar", "orion-modo"]) {
        doc.ids.set(id, new ElementoFalso("div"));
    }
    doc.getElementById("orion-error").hidden = true;
    doc.getElementById("orion-escribiendo").hidden = true;
    doc.getElementById("orion-modo").textContent = "Datos en vivo";

    const sugerencias = SUGERENCIAS.map(texto => {
        const boton = new ElementoFalso("button");
        boton.dataset.sugerencia = texto;
        boton.textContent = texto;
        return boton;
    });
    doc.selectores.set("#orion-sugerencias [data-sugerencia]", sugerencias);

    return doc;
}

function crearAlmacen(datos = {}) {
    const mapa = new Map(Object.entries(datos));
    return {
        datos: mapa,
        getItem: clave => (mapa.has(clave) ? mapa.get(clave) : null),
        setItem: (clave, valor) => mapa.set(clave, String(valor)),
        removeItem: clave => mapa.delete(clave)
    };
}

function respuestaOk(datos) {
    return { ok: true, status: 200, json: async () => datos };
}

function respuestaError(status, message) {
    return { ok: false, status, json: async () => ({ message }) };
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

test("la petición lleva el mensaje aparte, historial acotado y Mundo por defecto", () => {
    const peticion = construirPeticion({
        mensaje: "  ¿Qué sismos hubo?  ",
        historial: [{ rol: "usuario", contenido: "Hola" }]
    });

    assert.equal(peticion.mensaje, "¿Qué sismos hubo?");
    assert.equal(peticion.ambito, "mundo");
    assert.equal(peticion.historial.length, 1);
    assert.equal(construirPeticion({ mensaje: "x", ambito: "ecuador" }).ambito, "ecuador");
    assert.equal(construirPeticion({ mensaje: "x", ambito: "otro" }).ambito, "ecuador");

    // ORION no lee el ámbito de Noticias guardado en localStorage.
    const previo = globalThis.localStorage;
    globalThis.localStorage = crearAlmacen({ "sami.noticias.ambito": "ecuador" });
    try {
        assert.equal(construirPeticion({ mensaje: "x" }).ambito, "mundo");
    } finally {
        if (previo === undefined) delete globalThis.localStorage;
        else globalThis.localStorage = previo;
    }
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

test("al abrir la pantalla enfoca la entrada, muestra el saludo y no registra Escape ni hashchange", () => {
    const doc = crearDocumento();
    const api = iniciarChatOrion({
        documento: doc,
        almacen: crearAlmacen(),
        fetch: async () => respuestaOk({})
    });

    assert.ok(api);
    const mensajes = doc.getElementById("orion-mensajes");
    assert.equal(mensajes.children.length, 1);
    assert.match(mensajes.children[0].textContent, /Hola, soy ORION/);
    assert.equal(doc.getElementById("orion-entrada").enfocado, true);

    // Escape no hace nada especial: no hay manejador de teclado ni de hash en ORION.
    assert.equal(doc.eventosDoc.keydown, undefined);
    assert.equal(doc.eventosDoc.hashchange, undefined);
    doc.getElementById("orion-entrada").disparar("keydown", { key: "Escape" });
    assert.equal(mensajes.children.length, 1);
    assert.equal(doc.getElementById("orion-entrada").enfocado, true);
});

test("enviar pinta burbujas, fuentes y aviso, conserva el historial y persiste la conversación", async () => {
    const doc = crearDocumento();
    const almacen = crearAlmacen();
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

    const api = iniciarChatOrion({ documento: doc, almacen, fetch: fetchFalso });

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

    const guardado = JSON.parse(almacen.datos.get(CLAVE_CONVERSACION));
    assert.equal(guardado.length, 4);
    assert.equal(guardado[0].rol, "usuario");
    assert.equal(guardado[1].rol, "asistente");
    assert.equal(guardado[1].modo, "datos");
    assert.equal(guardado[3].modo, "ia");
    assert.deepEqual(guardado[1].fuentes, ["USGS"]);
    assert.equal(guardado[1].aviso, AVISO_ORION);
});

test("la conversación sobrevive al volver a orion.html desde sessionStorage (máximo 6 turnos)", async () => {
    const almacen = crearAlmacen();
    const doc1 = crearDocumento();
    let respuestas = 0;

    const fetch1 = async () => {
        respuestas++;
        return respuestaOk({
            respuesta: "respuesta " + respuestas,
            modo: "datos",
            fuentes: ["USGS"],
            aviso: AVISO_ORION
        });
    };

    const api1 = iniciarChatOrion({ documento: doc1, almacen, fetch: fetch1 });
    for (let i = 1; i <= 4; i++) await api1.enviar("pregunta " + i);

    assert.equal(api1.estado.historial.length, MAX_TURNOS);
    const guardado = JSON.parse(almacen.datos.get(CLAVE_CONVERSACION));
    assert.equal(guardado.length, MAX_TURNOS);
    assert.equal(guardado.at(-1).contenido, "respuesta 4");
    assert.equal(guardado[0].contenido, "pregunta 2");

    // Segunda visita: misma pestaña (sessionStorage), documento nuevo.
    const doc2 = crearDocumento();
    const llamadas = [];
    const api2 = iniciarChatOrion({
        documento: doc2,
        almacen,
        fetch: async (url, opciones) => {
            llamadas.push(JSON.parse(opciones.body));
            return respuestaOk({ respuesta: "respuesta 5", modo: "ia", fuentes: ["USGS"] });
        }
    });

    const mensajes = doc2.getElementById("orion-mensajes");
    assert.match(mensajes.textContent, /pregunta 2/);
    assert.match(mensajes.textContent, /respuesta 4/);
    assert.doesNotMatch(mensajes.textContent, /Hola, soy ORION/);
    assert.equal(api2.estado.historial.length, MAX_TURNOS);
    assert.equal(api2.estado.conversacion.length, MAX_TURNOS);

    await api2.enviar("pregunta 5");
    assert.equal(llamadas[0].historial.length, MAX_TURNOS);
    assert.equal(doc2.getElementById("orion-modo").textContent, "IA");
});

test("un almacenamiento roto o datos inválidos no rompen el chat", () => {
    const roto = {
        getItem() { throw new Error("modo privado"); },
        setItem() { throw new Error("modo privado"); }
    };
    assert.deepEqual(leerConversacion(roto), []);
    assert.deepEqual(guardarConversacion([
        { rol: "usuario", contenido: "hola" },
        { rol: "asistente", contenido: "respuesta" }
    ], roto).length, 2);

    const invalido = crearAlmacen({ [CLAVE_CONVERSACION]: "{no es json" });
    assert.deepEqual(leerConversacion(invalido), []);
    const raro = crearAlmacen({
        [CLAVE_CONVERSACION]: JSON.stringify([
            { rol: "sistema", contenido: "x" },
            { rol: "usuario", contenido: "   " },
            { rol: "usuario", contenido: "válido" }
        ])
    });
    assert.deepEqual(leerConversacion(raro), [{ rol: "usuario", contenido: "válido" }]);
});

test("un fallo de red muestra un error amable y el botón Reintentar funciona", async () => {
    const doc = crearDocumento();
    const almacen = crearAlmacen();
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

    const api = iniciarChatOrion({ documento: doc, almacen, fetch: fetchFalso });
    await api.enviar("último sismo en Ecuador");

    const errorEl = doc.getElementById("orion-error");
    assert.equal(errorEl.hidden, false);
    assert.match(errorEl.textContent, new RegExp(ERROR_CONEXION.slice(0, 25)));
    assert.equal(api.estado.historial.length, 0);
    assert.equal(almacen.datos.get(CLAVE_CONVERSACION), undefined);

    const boton = errorEl.children.find(hijo => hijo.tagName === "button");
    assert.ok(boton, "el error debe ofrecer Reintentar");
    boton.disparar("click");
    await new Promise(resolver => setImmediate(resolver));

    assert.equal(intentos, 2);
    assert.equal(errorEl.hidden, true);
    assert.match(doc.getElementById("orion-mensajes").textContent, /Datos recuperados/);
    assert.equal(api.estado.historial.length, 2);
    assert.equal(JSON.parse(almacen.datos.get(CLAVE_CONVERSACION)).length, 2);
});

test("un 429 del servidor también se muestra con reintento", async () => {
    const doc = crearDocumento();
    const api = iniciarChatOrion({
        documento: doc,
        almacen: crearAlmacen(),
        fetch: async () => respuestaError(429, "Demasiadas solicitudes.")
    });

    await api.enviar("hola");

    const errorEl = doc.getElementById("orion-error");
    assert.equal(errorEl.hidden, false);
    assert.ok(errorEl.children.some(hijo => hijo.textContent === "Reintentar"));
});

test("el formulario envía con Enter y respeta el límite de la entrada", async () => {
    const doc = crearDocumento();
    const llamadas = [];
    const api = iniciarChatOrion({
        documento: doc,
        almacen: crearAlmacen(),
        fetch: async (url, opciones) => {
            llamadas.push(JSON.parse(opciones.body));
            return respuestaOk({ respuesta: "ok", modo: "datos", fuentes: ["USGS"] });
        }
    });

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

    const api = iniciarChatOrion({
        documento: doc,
        almacen: crearAlmacen(),
        fetch: async () => {
            llamadas++;
            return respuestaOk({
                respuesta: "respuesta " + llamadas,
                modo: "datos",
                fuentes: ["USGS"]
            });
        }
    });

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

test("un mensaje de más de 500 caracteres no se envía", async () => {
    const html = leer("orion.html");
    assert.match(html, /id="orion-entrada"[^>]*maxlength="500"/);

    const doc = crearDocumento();
    let llamadas = 0;
    const api = iniciarChatOrion({
        documento: doc,
        almacen: crearAlmacen(),
        fetch: async () => {
            llamadas++;
            return respuestaOk({ respuesta: "no debería llamarse" });
        }
    });

    await api.enviar("x".repeat(MAX_MENSAJE + 1));

    assert.equal(llamadas, 0);
    assert.equal(doc.getElementById("orion-error").hidden, false);
    assert.match(doc.getElementById("orion-error").textContent, /500/);
});

test("el chat usa textContent y nunca innerHTML", () => {
    for (const archivo of ["assets/js/orion-chat.js", "orion.html"]) {
        const fuente = leer(archivo);
        assert.doesNotMatch(fuente, /innerHTML/, archivo);
        assert.doesNotMatch(fuente, /insertAdjacentHTML/, archivo);
        assert.doesNotMatch(fuente, /document\.write/, archivo);
    }
});

test("orion.html es su propia pantalla: sin mapa, con barra compartida y Orión activa", () => {
    const html = leer("orion.html");

    assert.doesNotMatch(html, /maplibre/i);
    assert.doesNotMatch(html, /assets\/js\/mapa\.js/);
    assert.doesNotMatch(html, /assets\/js\/main\.js/);
    assert.doesNotMatch(html, /id="globo"/);
    assert.match(html, /assets\/css\/navbar\.css/);
    assert.match(html, /from "\.\/assets\/js\/orion-chat\.js"/);
    assert.match(html, /from "\.\/assets\/js\/navbar\.js"/);
    assert.match(html, /iniciarNavbar\(\{ pagina: "orion" \}\)/);
    assert.match(html, /<main id="orion"[^>]*class="orion"/);
    assert.match(html, /<h1>ORION<\/h1>/);
    assert.match(html, /id="orion-modo"[^>]*>Datos en vivo</);
    assert.match(html, /id="orion-volver"[^>]*href="mapa-backend\.html"[^>]*>Volver al mapa</);
    assert.match(html, /id="orion-mensajes"[^>]*aria-live="polite"/);
    assert.match(html, /id="orion-form"/);
    assert.match(html, /id="orion-entrada"/);
    assert.match(html, /id="orion-enviar"[^>]*>Enviar</);
    assert.match(html, /Último sismo en Ecuador/);
    assert.match(html, /Tres últimos sismos en Ecuador/);
    assert.match(html, /Sismo más fuerte de hoy en el mundo/);
    assert.match(html, /No escribas datos personales/);
    assert.match(html, /preliminares/i);
    assert.match(html, /IGEPN/);
    assert.match(html, /911/);

    assert.match(html, /<nav id="barra-inferior" class="barra-inferior"/);
    assert.match(html, /data-pestana="orion"\s+href="orion\.html"\s+aria-current="page"/);
    assert.match(html, /data-pestana="mapa"\s+href="mapa-backend\.html"/);
    assert.match(html, /data-pestana="noticias"\s+href="noticias\.html"/);
    assert.match(html, /data-pestana="mas"[^>]*id="btn-mas"/);
});

test("orion.html cumple el diseño adaptable: 100dvh, columna flex, 760px y campo 16px", () => {
    const html = leer("orion.html");

    assert.match(html, /height:\s*100dvh/);
    assert.match(html, /display:\s*flex/);
    assert.match(html, /flex-direction:\s*column/);
    assert.match(html, /\.orion\s*\{[\s\S]*?max-width:\s*760px/);
    assert.match(html, /\.orion-mensajes\s*\{[\s\S]*?flex:\s*1/);
    assert.match(html, /\.orion-mensajes\s*\{[\s\S]*?overflow-y:\s*auto/);
    assert.match(html, /\.orion-sugerencias\s*\{[\s\S]*?flex-wrap:\s*nowrap/);
    assert.match(html, /\.orion-sugerencias\s*\{[\s\S]*?overflow-x:\s*auto/);
    assert.match(html, /\.orion-sugerencias button\s*\{[\s\S]*?flex:\s*0 0 auto/);
    assert.match(html, /\.orion-form input\s*\{[\s\S]*?font-size:\s*16px/);
    assert.match(html, /padding-bottom:\s*calc\([^;]*env\(safe-area-inset-bottom/);
    assert.match(html, /padding:\s*calc\(14px \+ env\(safe-area-inset-top/);
    assert.match(html, /\.orion-form button:focus-visible/);
    assert.match(html, /\.orion-sugerencias button:focus-visible/);
});

test("mapa-backend.html ya no contiene el panel de ORION y redirige #orion a orion.html", () => {
    const html = leer("mapa-backend.html");

    assert.doesNotMatch(html, /id="orion"/);
    assert.doesNotMatch(html, /id="orion-mensajes"/);
    assert.doesNotMatch(html, /id="orion-form"/);
    assert.doesNotMatch(html, /id="orion-entrada"/);
    assert.doesNotMatch(html, /id="orion-cerrar"/);
    assert.doesNotMatch(html, /id="btn-orion"/);
    assert.doesNotMatch(html, /class="[^"]*\borion\b/);
    assert.doesNotMatch(html, /\.orion\s*\{/);
    assert.doesNotMatch(html, /\.orion-mensajes\s*\{/);
    assert.doesNotMatch(html, /assets\/js\/orion/);

    assert.match(html, /window\.location\.hash === "#orion"/);
    assert.match(html, /window\.location\.replace\("orion\.html"\)/);
    assert.match(html, /addEventListener\("hashchange", redirigirOrion\)/);
    assert.match(html, /data-pestana="orion"\s+href="orion\.html"/);

    const main = leer("assets/js/main.js");
    assert.doesNotMatch(main, /iniciarOrion/);
    assert.doesNotMatch(main, /orion\.js|orion-chat\.js/);
});
