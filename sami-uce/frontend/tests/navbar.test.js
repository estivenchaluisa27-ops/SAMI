import test from "node:test";
import assert from "node:assert/strict";
import { readFileSync, existsSync } from "node:fs";
import { fileURLToPath } from "node:url";
import { dirname, join } from "node:path";

import {
    PESTANAS_BARRA,
    iniciarNavbar,
    puedeVerAdmin,
    resumenSesion
} from "../assets/js/navbar.js";

const raiz = join(dirname(fileURLToPath(import.meta.url)), "..");
const leer = archivo => readFileSync(join(raiz, archivo), "utf8");

class ElementoFalso {
    constructor(tag = "div") {
        this.tagName = tag;
        this.attrs = {};
        this.eventos = {};
        this.hidden = false;
        this.enfocado = false;
        this._texto = "";
        const clases = new Set();
        this.classList = {
            toggle: (nombre, activo) => {
                if (activo) clases.add(nombre);
                else clases.delete(nombre);
                return activo;
            },
            remove: nombre => clases.delete(nombre),
            contains: nombre => clases.has(nombre)
        };
    }

    get textContent() { return this._texto; }
    set textContent(valor) { this._texto = String(valor ?? ""); }
    setAttribute(nombre, valor) { this.attrs[nombre] = String(valor); }
    getAttribute(nombre) { return this.attrs[nombre] ?? null; }
    addEventListener(tipo, fn) { (this.eventos[tipo] ??= []).push(fn); }
    focus() { this.enfocado = true; }
    disparar(tipo, evento = {}) {
        for (const fn of this.eventos[tipo] || []) fn({ preventDefault() {}, ...evento });
    }
}

function crearDocumento() {
    const ids = new Map();
    const keydown = [];
    const doc = {
        getElementById: id => ids.get(id) ?? null,
        addEventListener: (tipo, fn) => { if (tipo === "keydown") keydown.push(fn); },
        presionarEscape() { for (const fn of keydown) fn({ key: "Escape" }); }
    };
    for (const id of ["btn-mas", "hoja-mas", "hoja-mas-fondo", "btn-cerrar-mas",
        "user-info", "user-nombre", "user-rol", "btn-admin", "btn-cerrar-sesion"]) {
        ids.set(id, new ElementoFalso());
    }
    doc.getElementById("hoja-mas").hidden = true;
    doc.getElementById("hoja-mas-fondo").hidden = true;
    doc.getElementById("user-info").hidden = true;
    doc.getElementById("btn-admin").hidden = true;
    return doc;
}

function crearAlmacen(datos) {
    const mapa = new Map(Object.entries(datos));
    return {
        getItem: clave => (mapa.has(clave) ? mapa.get(clave) : null),
        setItem: (clave, valor) => mapa.set(clave, String(valor)),
        removeItem: clave => mapa.delete(clave)
    };
}

function tokenConRol(rol) {
    const payload = Buffer.from(JSON.stringify({ rol, exp: 9999999999 })).toString("base64url");
    return "x." + payload + ".y";
}

function conSesion(datos, fn) {
    const previo = globalThis.localStorage;
    globalThis.localStorage = crearAlmacen(datos);
    try {
        return fn();
    } finally {
        if (previo === undefined) delete globalThis.localStorage;
        else globalThis.localStorage = previo;
    }
}

test("la barra compartida tiene las cinco pestañas y Emergencias deshabilitada", () => {
    assert.deepEqual(PESTANAS_BARRA.map(p => p.etiqueta), ["Mapa", "Orión", "Emergencias", "Noticias", "Más"]);
    const emergencias = PESTANAS_BARRA.find(p => p.id === "emergencias");
    assert.equal(emergencias.deshabilitada, true);
    assert.equal(emergencias.nota, "Próximamente");

    for (const archivo of ["mapa-backend.html", "noticias.html", "orion.html"]) {
        const html = leer(archivo);
        assert.match(html, /<nav id="barra-inferior" class="barra-inferior"/, archivo);
        for (const pestana of ["mapa", "orion", "emergencias", "noticias", "mas"]) {
            assert.match(html, new RegExp(`data-pestana="${pestana}"`), `${archivo}: falta ${pestana}`);
        }
        assert.match(html, /data-pestana="emergencias"[^>]*disabled/, archivo);
        assert.match(html, /data-pestana="emergencias"[\s\S]*?Próximamente[\s\S]*?<\/button>/, archivo);
        assert.match(html, /assets\/css\/navbar\.css/, archivo);
    }

    assert.ok(existsSync(join(raiz, "assets/css/navbar.css")));
    assert.ok(existsSync(join(raiz, "assets/js/navbar.js")));
    assert.match(leer("assets/js/main.js"), /from "\.\/navbar\.js"/);
    assert.match(leer("noticias.html"), /from "\.\/assets\/js\/navbar\.js"/);
    assert.match(leer("orion.html"), /from "\.\/assets\/js\/navbar\.js"/);
});

test("Orión navega a orion.html en mapa, Noticias y ORION; cada página marca su pestaña activa", () => {
    for (const archivo of ["mapa-backend.html", "noticias.html", "orion.html"]) {
        const html = leer(archivo);
        assert.match(html, /data-pestana="orion"\s+href="orion\.html"/, archivo + " debe enlazar Orión a orion.html");
        assert.doesNotMatch(html, /mapa-backend\.html#orion/, archivo + " no debe usar el hash del panel flotante");
        assert.equal((html.match(/aria-current="page"/g) || []).length, 1,
            archivo + " debe marcar exactamente una pestaña activa");
    }

    assert.match(leer("mapa-backend.html"), /data-pestana="mapa"[^>]*aria-current="page"/);
    assert.match(leer("noticias.html"), /data-pestana="noticias"[^>]*aria-current="page"/);
    assert.match(leer("orion.html"), /data-pestana="orion"\s+href="orion\.html"\s+aria-current="page"/);
});

test("se eliminaron el botón flotante ORION, el botón SAMI y la barra antigua duplicada", () => {
    const mapa = leer("mapa-backend.html");
    assert.doesNotMatch(mapa, /id="btn-flotante"/);
    assert.doesNotMatch(mapa, /id="esquina"/);
    assert.doesNotMatch(mapa, /id="btn-orion"/);
    assert.doesNotMatch(mapa, /#btn-orion\s*\{[^}]*position:\s*fixed/);

    const noticias = leer("noticias.html");
    assert.doesNotMatch(noticias, /nav\.inferior/);
    assert.doesNotMatch(noticias, /class="inferior"/);
});

test("el selector de ámbito vive solo en Noticias fuera de Más y la leyenda Magnitud es plegable", () => {
    const noticias = leer("noticias.html");
    assert.ok(noticias.indexOf('id="selector-ambito"') < noticias.indexOf('id="hoja-mas"'),
        "noticias.html: el selector no puede estar dentro de la hoja Más");
    assert.match(noticias, /#selector-ambito\s*\{/);

    const mapa = leer("mapa-backend.html");
    assert.doesNotMatch(mapa, /selector-ambito/);
    assert.doesNotMatch(mapa, /data-ambito=/);
    assert.match(mapa, /<details id="tarjeta-magnitud"/);
    assert.match(mapa, /<summary>[\s\S]*?Magnitud/);
    assert.match(mapa, /id="btn-mi-ubicacion"[\s\S]*?Usar mi ubicación/);
    assert.match(mapa, /id="btn-fijar-clic"[\s\S]*?Fijar con clic/);

    const css = leer("assets/css/navbar.css");
    assert.match(css, /--z-mapa:\s*0/);
    assert.match(css, /--z-controles:\s*10/);
    assert.match(css, /--z-paneles:\s*20/);
    assert.match(css, /--z-barra:\s*50/);
    assert.match(css, /--z-modales:\s*60/);
    assert.doesNotMatch(css, /--z-chat/);
    for (const uso of ["var(--z-mapa)", "var(--z-controles)", "var(--z-paneles)", "var(--z-modales)"]) {
        assert.ok(mapa.includes(uso), "mapa debe usar " + uso);
    }
    assert.ok(css.includes("var(--z-barra)"), "navbar.css debe usar var(--z-barra)");
});

test("la barra es una píldora centrada de 520 px en escritorio y ancho completo en móvil", () => {
    const css = leer("assets/css/navbar.css");
    assert.match(css, /\.barra-inferior\s*\{[\s\S]*?width:\s*min\(520px,\s*calc\(100vw - 24px\)\)/);
    assert.match(css, /\.barra-inferior\s*\{[\s\S]*?left:\s*50%/);
    assert.match(css, /\.barra-inferior\s*\{[\s\S]*?transform:\s*translateX\(-50%\)/);
    assert.match(css, /--barra-alto:\s*56px/);
    assert.match(css, /\.barra-inferior\s*\{[\s\S]*?backdrop-filter:\s*blur/);
    assert.match(css, /\.barra-inferior\s*\{[\s\S]*?env\(safe-area-inset-bottom/);
    assert.match(css, /\.barra-inferior__item\s*\{[\s\S]*?min-height:\s*44px/);
    assert.match(css, /\.barra-inferior__item:focus-visible/);
    assert.match(css, /@media \(max-width: 700px\), \(max-height: 520px\)\s*\{[\s\S]*?\.barra-inferior\s*\{[\s\S]*?width:\s*100%/);
    assert.match(css, /stroke-width:\s*1\.5/);
    assert.match(css, /overflow-y:\s*auto/);
});

test("la atribución y el aviso de datos preliminares quedan encima de la barra", () => {
    const mapa = leer("mapa-backend.html");
    const aviso = mapa.match(/#aviso\s*\{[\s\S]*?\}/)[0];
    const credito = mapa.match(/#credito\s*\{[\s\S]*?\}/)[0];
    assert.match(aviso, /bottom:\s*calc\(var\(--barra-elevacion\)/);
    assert.match(credito, /bottom:\s*calc\(var\(--barra-elevacion\)/);
    assert.match(mapa, /Datos preliminares de USGS/);
    assert.match(mapa, /Esri/);

    const noticias = leer("noticias.html");
    assert.match(noticias, /body\s*\{\s*padding-bottom:\s*calc\(var\(--barra-elevacion\)/);
});

test("la hoja Más muestra sesión, ubicación y demo plegada; admin solo para ADMINISTRADOR", () => {
    const mapa = leer("mapa-backend.html");
    assert.match(mapa, /id="hoja-mas"/);
    assert.match(mapa, /id="user-info"/);
    assert.match(mapa, /id="user-nombre"/);
    assert.match(mapa, /id="user-rol"/);
    assert.match(mapa, /id="btn-cerrar-sesion"/);
    assert.match(mapa, /id="btn-mi-ubicacion"[\s\S]*?Usar mi ubicación/);
    assert.match(mapa, /id="btn-fijar-clic"[\s\S]*?Fijar con clic/);
    assert.match(mapa, /<details id="herramientas-demo"/);
    assert.match(mapa, /id="btn-probar-alerta"[\s\S]*?Probar alerta \(SIMULACIÓN\)/);
    assert.match(mapa, /id="simulador"/);
    assert.match(mapa, /id="btn-admin"[^>]*href="admin\.html"/);

    assert.equal(puedeVerAdmin("ADMINISTRADOR"), true);
    assert.equal(puedeVerAdmin("ESTUDIANTE"), false);
    assert.equal(puedeVerAdmin(null), false);
    assert.equal(resumenSesion("Ana", "ADMINISTRADOR"), "Hola, Ana · ADMINISTRADOR");
    assert.equal(resumenSesion("", ""), "Hola, Usuario · Sin rol");
});

test("iniciarNavbar abre y cierra Más con foco, Escape y sesión según el rol del JWT", () => {
    const doc = crearDocumento();
    const api = conSesion({
        sami_jwt: tokenConRol("ADMINISTRADOR"),
        sami_usuario: JSON.stringify({ nombre: "Ana", rol: "ESTUDIANTE" })
    }, () => iniciarNavbar({ documento: doc }));

    assert.equal(doc.getElementById("user-info").hidden, false);
    assert.equal(doc.getElementById("user-nombre").textContent, "Ana");
    assert.equal(doc.getElementById("user-rol").textContent, "ADMINISTRADOR");
    assert.equal(doc.getElementById("btn-admin").hidden, false);
    assert.equal(doc.getElementById("btn-admin").classList.contains("visible"), true);

    doc.getElementById("btn-mas").disparar("click");
    assert.equal(api.estado.abierto, true);
    assert.equal(doc.getElementById("hoja-mas").hidden, false);
    assert.equal(doc.getElementById("hoja-mas-fondo").hidden, false);
    assert.equal(doc.getElementById("btn-mas").getAttribute("aria-expanded"), "true");
    assert.equal(doc.getElementById("btn-cerrar-mas").enfocado, true);

    doc.presionarEscape();
    assert.equal(api.estado.abierto, false);
    assert.equal(doc.getElementById("hoja-mas").hidden, true);
    assert.equal(doc.getElementById("hoja-mas-fondo").hidden, true);
    assert.equal(doc.getElementById("btn-mas").getAttribute("aria-expanded"), "false");
    assert.equal(doc.getElementById("btn-mas").enfocado, true);

    const docEstudiante = crearDocumento();
    conSesion({
        sami_jwt: tokenConRol("ESTUDIANTE"),
        sami_usuario: JSON.stringify({ nombre: "Luis", rol: "ADMINISTRADOR" })
    }, () => iniciarNavbar({ documento: docEstudiante }));

    assert.equal(docEstudiante.getElementById("user-rol").textContent, "ESTUDIANTE");
    assert.equal(docEstudiante.getElementById("btn-admin").hidden, true);
    assert.equal(docEstudiante.getElementById("btn-admin").classList.contains("visible"), false);
});
