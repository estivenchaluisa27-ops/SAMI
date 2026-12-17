import test from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import { fileURLToPath } from "node:url";
import { dirname, join } from "node:path";

import {
    contarPorClase,
    esAmbito,
    etiquetaAmbito,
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

test("el ámbito por defecto es Mundo y se persiste en sami.ambito", () => {
    assert.equal(AMBITO_POR_DEFECTO, "mundo");
    assert.equal(CLAVE_AMBITO, "sami.ambito");

    const almacen = memoriaLocal();
    conAlmacenamiento(almacen, () => {
        assert.equal(leerAmbito(), "mundo");
        assert.equal(guardarAmbito("ecuador"), "ecuador");
        assert.equal(almacen.datos.get("sami.ambito"), "ecuador");
        assert.equal(leerAmbito(), "ecuador");
        assert.equal(guardarAmbito("mundo"), "mundo");
        assert.equal(leerAmbito(), "mundo");
    });
});

test("un valor inválido o un almacenamiento roto no rompen la lectura", () => {
    const almacen = memoriaLocal();
    almacen.setItem(CLAVE_AMBITO, "galapagos");

    conAlmacenamiento(almacen, () => {
        assert.equal(leerAmbito(), "mundo");
        assert.equal(guardarAmbito("cualquiera"), "mundo");
    });

    conAlmacenamiento({
        getItem() { throw new Error("modo privado"); },
        setItem() { throw new Error("modo privado"); }
    }, () => {
        assert.equal(leerAmbito(), "mundo");
        assert.equal(guardarAmbito("ecuador"), "ecuador");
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
    assert.match(leer("noticias.html"), /USGS no registra sismos en Ecuador en la última semana\. El IGEPN puede tener más información\./);
});

test("el frontend no decide Ecuador: no hay filtro geográfico ni cajas locales", () => {
    const fuentes = ["assets/js/ambito.js", "assets/js/sismos-source.js", "assets/js/config.js", "assets/js/mapa.js"];
    for (const archivo of fuentes) {
        const codigo = leer(archivo);
        assert.doesNotMatch(codigo, /esSismoDeEcuador|filtrarPorAmbito|CAJA_ECUADOR|CAJA_GALAPAGOS|enCaja/, archivo);
    }
});

test("mapa y noticias ofrecen selector Ecuador/Mundo con Mundo inicial", () => {
    for (const archivo of ["mapa-backend.html", "noticias.html"]) {
        const html = leer(archivo);
        assert.match(html, /id="selector-ambito"/, archivo + " debe tener selector de ámbito");
        assert.match(html, /data-ambito="ecuador"[^>]*aria-pressed="false"/, archivo);
        assert.match(html, /data-ambito="mundo"[^>]*aria-pressed="true"/, archivo);
    }

    const main = leer("assets/js/main.js");
    const noticias = leer("noticias.html");
    assert.match(main, /from "\.\/sismos-source\.js"/);
    assert.match(main, /obtenerSismos\(\{ ambito: ambitoConsulta \}\)/);
    assert.match(noticias, /from "\.\/assets\/js\/sismos-source\.js"/);
    assert.match(noticias, /obtenerSismos\(\{ ambito: ambitoConsulta \}\)/);
    assert.match(leer("noticias.html"), /data-pestana="orion"\s+href="orion\.html"/);
});
