import test from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import { fileURLToPath } from "node:url";
import { dirname, join } from "node:path";

import {
    contarPorClase,
    esAmbito,
    esSismoDeEcuador,
    etiquetaAmbito,
    filtrarPorAmbito,
    guardarAmbito,
    leerAmbito
} from "../assets/js/ambito.js";
import { AMBITO_POR_DEFECTO, CLAVE_AMBITO, TEXTO_SIN_SISMOS_ECUADOR } from "../assets/js/config.js";

const raiz = join(dirname(fileURLToPath(import.meta.url)), "..");
const leer = archivo => readFileSync(join(raiz, archivo), "utf8");

function memoriaLocal() {
    const datos = new Map();
    return {
        getItem: clave => (datos.has(clave) ? datos.get(clave) : null),
        setItem: (clave, valor) => datos.set(clave, String(valor)),
        removeItem: clave => datos.delete(clave),
        datos
    };
}

function conAlmacenamiento(almacen, fn) {
    const previo = globalThis.localStorage;
    globalThis.localStorage = almacen;
    try {
        return fn();
    } finally {
        if (previo === undefined) delete globalThis.localStorage;
        else globalThis.localStorage = previo;
    }
}

test("el ámbito por defecto es Ecuador y se persiste en sami.ambito", () => {
    assert.equal(AMBITO_POR_DEFECTO, "ecuador");
    assert.equal(CLAVE_AMBITO, "sami.ambito");

    const almacen = memoriaLocal();
    conAlmacenamiento(almacen, () => {
        assert.equal(leerAmbito(), "ecuador");
        assert.equal(guardarAmbito("mundo"), "mundo");
        assert.equal(almacen.datos.get("sami.ambito"), "mundo");
        assert.equal(leerAmbito(), "mundo");
    });
});

test("un valor inválido o un almacenamiento roto no rompen la lectura", () => {
    const almacen = memoriaLocal();
    almacen.setItem(CLAVE_AMBITO, "galapagos");

    conAlmacenamiento(almacen, () => {
        assert.equal(leerAmbito(), "ecuador");
        assert.equal(guardarAmbito("cualquiera"), "ecuador");
    });

    conAlmacenamiento({
        getItem() { throw new Error("modo privado"); },
        setItem() { throw new Error("modo privado"); }
    }, () => {
        assert.equal(leerAmbito(), "ecuador");
        assert.equal(guardarAmbito("mundo"), "mundo");
    });
});

test("esAmbito solo acepta ecuador y mundo", () => {
    assert.equal(esAmbito("ecuador"), true);
    assert.equal(esAmbito("mundo"), true);
    assert.equal(esAmbito("Ecuador"), false);
    assert.equal(esAmbito(null), false);
    assert.equal(etiquetaAmbito("mundo"), "Mundo");
    assert.equal(etiquetaAmbito("ecuador"), "Ecuador");
});

test("la heurística de Ecuador cubre texto, Galápagos y la caja continental", () => {
    assert.equal(esSismoDeEcuador({ lugar: "20 km de Muisne, Ecuador", lat: 0, lng: -80 }), true);
    assert.equal(esSismoDeEcuador({ lugar: "Islas Galápagos", lat: 0, lng: -90.5 }), true);
    assert.equal(esSismoDeEcuador({ lugar: "Cerca de la costa", lat: -2.1, lng: -80.9 }), true);

    // La coordenada cae en la caja, pero el lugar explícito es de un vecino.
    assert.equal(esSismoDeEcuador({ lugar: "Frontera, Colombia", lat: 0.5, lng: -78.5 }), false);
    assert.equal(esSismoDeEcuador({ lugar: "Piura, Perú", lat: -4.5, lng: -80 }), false);
    // Fuera de las cajas y sin texto de Ecuador.
    assert.equal(esSismoDeEcuador({ lugar: "Océano Pacífico", lat: 20, lng: -140 }), false);
    assert.equal(esSismoDeEcuador(null), false);
});

test("filtrarPorAmbito devuelve copia y respeta Ecuador por defecto", () => {
    const sismos = [
        { lugar: "Muisne, Ecuador", lat: 0.5, lng: -80 },
        { lugar: "Tokio, Japón", lat: 35.6, lng: 139.7 }
    ];

    const ecuador = filtrarPorAmbito(sismos, "ecuador");
    const mundo = filtrarPorAmbito(sismos, "mundo");

    assert.deepEqual(ecuador.map(s => s.lugar), ["Muisne, Ecuador"]);
    assert.equal(mundo.length, 2);
    assert.notEqual(mundo, sismos);
    assert.deepEqual(filtrarPorAmbito(null, "mundo"), []);
});

test("contarPorClase siempre devuelve las tres clases", () => {
    assert.deepEqual(contarPorClase([
        { clase: "rojo" }, { clase: "rojo" }, { clase: "verde" }, { clase: "otro" }
    ]), { rojo: 2, naranja: 0, verde: 1 });

    assert.deepEqual(contarPorClase(undefined), { rojo: 0, naranja: 0, verde: 0 });
});

test("el estado vacío de Ecuador es exactamente el texto de producto", () => {
    assert.equal(
        TEXTO_SIN_SISMOS_ECUADOR,
        "USGS no registra sismos en Ecuador en la última semana. El IGEPN puede tener más información."
    );
});

test("mapa y noticias ofrecen selector Ecuador/Mundo con Ecuador inicial", () => {
    for (const archivo of ["mapa-backend.html", "noticias.html"]) {
        const html = leer(archivo);
        assert.match(html, /id="selector-ambito"/, archivo + " debe tener selector de ámbito");
        assert.match(html, /data-ambito="ecuador"[^>]*aria-pressed="true"/, archivo);
        assert.match(html, /data-ambito="mundo"[^>]*aria-pressed="false"/, archivo);
    }

    const noticias = leer("noticias.html");
    assert.match(noticias, /USGS no registra sismos en Ecuador en la última semana\. El IGEPN puede tener más información\./);
    assert.match(noticias, /mapa-backend\.html#orion/);
});
